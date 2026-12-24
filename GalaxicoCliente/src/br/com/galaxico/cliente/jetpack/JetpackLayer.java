package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class JetpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier BRANCO = Identifier.fromNamespaceAndPath("galaxico", "textures/jetpacks/branco.png");

    public JetpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    private static Matrix4f parte(Matrix4f raiz, ModelPart p) {
        var r = p.getInitialPose();
        return new Matrix4f(raiz).translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale).translate(-r.x(), -r.y(), -r.z());
    }

    @Override public void submit(PoseStack pilha, SubmitNodeCollector fila, int claridade, AvatarRenderState avatar, float giro, float mira) {
        var jato = ((JetpackClient.State) avatar).galaxico$jato();
        if (jato == null || jato.modelo == null) return;
        var modelo = jato.modelo;
        var raiz = getParentModel().root();
        var base = new Matrix4f().scaling(1 / 16f).translate(raiz.x, raiz.y, raiz.z).rotateZYX(raiz.zRot, raiz.yRot, raiz.xRot).scale(raiz.xScale, raiz.yScale, raiz.zScale);
        var ossos = jato.matrizes(parte(base, getParentModel().body), ((JetpackClient.State) avatar).galaxico$medida());
        desenhar(jato, ossos, pilha, fila, claridade, LivingEntityRenderer.getOverlayCoords(avatar, 0), avatar);
    }

    /** avatar: nulo fora do corpo. */
    static void desenhar(Jato jato, Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila, int claridade, int camada, AvatarRenderState avatar) {
        var modelo = jato.modelo;
        var brilhos = new float[ossos.length];
        for (int i = 0; i < brilhos.length; i++) brilhos[i] = modelo.quente[i] ? jato.calor : jato.brilho(modelo.luzDoOsso[i]);
        fila.submitCustomGeometry(pilha, RenderTypes.entityCutout(modelo.textura), (pose, saida) -> malha(modelo, pose.pose(), saida, ossos, brilhos, claridade, camada, false));
        fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(modelo.textura), (pose, saida) -> malha(modelo, pose.pose(), saida, ossos, brilhos, claridade, camada, true));
        fogo(jato, modelo, ossos, pilha, fila, avatar);
    }

    private static void malha(JatoModelo modelo, Matrix4f pose, VertexConsumer saida, Matrix4f[] ossos, float[] brilhos, int claridade, int camada, boolean soLuz) {
        var m = new Matrix4f();
        for (int i = 0; i < ossos.length; i++) {
            boolean quente = modelo.quente[i];
            float b = brilhos[i];
            pose.mul(ossos[i], m);
            var d = modelo.faces[i];
            for (int q = 0; q < d.length; q += JatoModelo.QUAD) {
                boolean aceso = d[q] > 0 || quente;
                if (soLuz && (!aceso || b < .02f)) continue;
                int cor = -1, luz = claridade;
                if (aceso) {
                    // frio: metal escuro; quente: aceso por inteiro
                    float f = quente ? .1f + .9f * b : .35f + .65f * b;
                    int c = (int) (255 * f);
                    cor = soLuz ? (int) (b * 255) << 24 | 0xffffff : 0xff000000 | c << 16 | c << 8 | c;
                    if (soLuz || b > .5f) luz = LightCoordsUtil.FULL_BRIGHT;
                }
                float nx = d[q + 1], ny = d[q + 2], nz = d[q + 3];
                float x = m.m00() * nx + m.m10() * ny + m.m20() * nz, y = m.m01() * nx + m.m11() * ny + m.m21() * nz, z = m.m02() * nx + m.m12() * ny + m.m22() * nz;
                float n = 1 / (float) Math.sqrt(x * x + y * y + z * z + 1e-12f);
                for (int v = q + 4; v < q + JatoModelo.QUAD; v += 5) {
                    float px = d[v], py = d[v + 1], pz = d[v + 2];
                    saida.addVertex(m.m00() * px + m.m10() * py + m.m20() * pz + m.m30(), m.m01() * px + m.m11() * py + m.m21() * pz + m.m31(),
                        m.m02() * px + m.m12() * py + m.m22() * pz + m.m32(), cor, d[v + 3], d[v + 4], camada, luz, x * n, y * n, z * n);
                }
            }
        }
    }

    private static void fogo(Jato jato, JatoModelo modelo, Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila, AvatarRenderState avatar) {
        var bocais = modelo.d.bocais;
        var bicos = new FogoJato.Bico[bocais.length];
        var camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        // fora do mundo (inventário) a pilha não parte da câmera: não guarda posição nem dobra a chama
        var origem = pilha.last().pose().getTranslation(new Vector3f());
        boolean mundo = avatar != null && Math.abs(camera.x + origem.x - avatar.x) < 3 && Math.abs(camera.y + origem.y - avatar.y) < 4 && Math.abs(camera.z + origem.z - avatar.z) < 3;
        var bocas = new Vec3[bocais.length];
        var saidas = new Vector3f[bocais.length];
        for (int i = 0; i < bocais.length; i++) {
            var b = bocais[i];
            var m = pilha.last().pose().mul(ossos[b.o], new Matrix4f());
            var p = m.transformPosition(new Vector3f(b.p[0], b.p[1], b.p[2]));
            Vector3f x = m.transformDirection(new Vector3f(1, 0, 0)), y = m.transformDirection(new Vector3f(0, 1, 0)), z = m.transformDirection(new Vector3f(0, 0, 1));
            var curva = new Vector3f();
            if (mundo) {
                // o gás sai a uns 13 blocos por segundo: a ponta fica para trás do corpo
                float alcance = modelo.d.fogo.comp * b.esc * jato.forca / 16;
                curva.set(jato.vel).mul(-alcance / 13);
                var ao = new Vector3f(y).normalize();
                curva.fma(-Math.min(0, curva.dot(ao)) * .8f, ao);
                if (curva.length() > alcance * .75f) curva.normalize(alcance * .75f);
                bocas[i] = new Vec3(camera.x + p.x, camera.y + p.y, camera.z + p.z);
                saidas[i] = new Vector3f(y).normalize();
            }
            bicos[i] = new FogoJato.Bico(p, x, y, z, curva, b.w, b.d, b.n, b.esc, i);
        }
        if (mundo) {
            jato.bocas = bocas;
            jato.saidas = saidas;
            jato.emissores(pilha.last().pose(), ossos, camera);
            jato.posicaoDesenhada = new Vec3(avatar.x, avatar.y, avatar.z);
            jato.desenhado = System.nanoTime();
        }
        if (jato.forca <= 0 && jato.arranque <= 0) return;
        double longe = avatar == null ? 0 : avatar.distanceToCameraSq;
        int detalhe = longe < 20 * 20 ? 1 : longe < 48 * 48 ? 2 : 3;
        float forca = jato.forca, arranque = jato.arranque, tempo = jato.tempo;
        fila.order(2).submitCustomGeometry(pilha, RenderTypes.eyes(BRANCO), (pose, saida) -> {
            var chama = new FogoJato(saida, modelo.d.fogo, forca, arranque, tempo, detalhe, !mundo);
            for (var bico : bicos) chama.desenhar(bico);
        });
    }
}
