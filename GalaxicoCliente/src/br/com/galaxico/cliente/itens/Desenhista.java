package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.anim.PrimeiraPessoa;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** Desenha um .gxi: malha por osso com textura, camada emissiva sem sombra, brilho por osso, locators e mãos em primeira pessoa. */
public final class Desenhista implements SpecialModelRenderer<Quadro> {
    public static final Desenhista INSTANCIA = new Desenhista();
    private static final Matrix4f TEMP = new Matrix4f(), TEMP2 = new Matrix4f();
    private static final Vector3f V = new Vector3f();

    private Desenhista() {}

    @Override public Quadro extractArgument(ItemStack pilha) { return null; }
    @Override public void getExtents(Consumer<Vector3fc> saida) { }

    @Override
    public void submit(Quadro q, PoseStack pilha, SubmitNodeCollector fila, int luz, int camada, boolean brilhoEncanto, int contorno) {
        if (q == null || q.g == null) return;
        var g = q.g;
        pilha.pushPose();
        boolean propria = q.primeira && q.inst != null && Pegada.propria(g.id) && Pegada.aplicar(q,pilha);
        if (!propria && q.manual != null) {
            var b = q.inst != null ? q.inst.bracos : null;
            if (g.ossoFp >= 0 && q.inst != null && q.primeira) {
                // 1ª pessoa própria: descarta golpe, uso, besta e tridente do jogo e parte da mão em repouso;
                // o osso virtual __fp (px da vista: x à direita, y para cima, z para trás; graus XYZ) move o item
                boolean mapaNaDireita=!q.maoPrincipal&&Troca.principal.mostraArco();
                float s = q.maoDireita||mapaNaDireita ? 1 : -1;
                pilha.last().set(PrimeiraPessoa.poseBase());
                Troca.pose(pilha,q.maoDireita,(q.maoPrincipal?Troca.principal:Troca.outra).baixa);
                if(!q.inst.duasMaos&&!q.inst.emUso)PrimeiraPessoa.passo(pilha,s);
                pilha.translate(.56f*s,-.52f,-.72f);
                var f = q.inst.fim;
                int o = g.ossoFp * 9;
                pilha.translate(f[o + 3] / 16 * s, f[o + 4] / 16, f[o + 5] / 16);
                pilha.last().rotate(new org.joml.Quaternionf().rotationXYZ(f[o] * Gxi.RAD, f[o + 1] * Gxi.RAD * s, f[o + 2] * Gxi.RAD * s));
            } else {
                // a camada veio com NO_TRANSFORM (só -0,5): desfaz, aplica os ajustes de arms.first e depois o display
                pilha.translate(.5f, .5f, .5f);
            }
            if (b != null && b.temPrimeira) {
                float w = q.inst.pesoBraco > 0 ? q.inst.pesoBraco : 1;
                float sinal = q.maoDireita ? 1 : -1;
                if (b.fpTrans != null) pilha.translate(b.fpTrans[0] * w * sinal, b.fpTrans[1] * w, b.fpTrans[2] * w);
                if (b.fpRot != null) pilha.last().rotate(new org.joml.Quaternionf().rotationXYZ(b.fpRot[0] * w * Gxi.RAD,
                    b.fpRot[1] * w * Gxi.RAD * sinal, b.fpRot[2] * w * Gxi.RAD * sinal));
            }
            q.manual.apply(q.canhoto, pilha.last());
        }
        pilha.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (q.terceira && g.ossoTp >= 0 && q.inst != null && !g.id.equals("arco_de_paralaxe") && !g.id.equals("arco_oficina") && !g.id.equals("mapa") && !g.id.equals("bussola") && !g.id.equals("recuperacao") && !g.id.equals("relogio")) {
            // __tp: gira o item em torno da mão só em 3ª pessoa (px e graus XYZ no espaço do modelo)
            var f = q.inst.fim;
            int o = g.ossoTp * 9, mao = g.locator("mao_principal");
            float px = mao >= 0 ? g.locPos[mao * 3] : 8, py = mao >= 0 ? g.locPos[mao * 3 + 1] : 8, pz = mao >= 0 ? g.locPos[mao * 3 + 2] : 8;
            float s = q.canhoto ? -1 : 1;
            pilha.translate(px + f[o + 3] * s, py + f[o + 4], pz + f[o + 5]);
            pilha.last().rotate(new org.joml.Quaternionf().rotationXYZ(f[o] * Gxi.RAD, f[o + 1] * Gxi.RAD * s, f[o + 2] * Gxi.RAD * s));
            pilha.translate(-px, -py, -pz);
        }
        if(g.id.equals("corte_ion")&&q.modeloIon!=null)q.inst.corte.desenhar(q,pilha,fila,luz);
        else desenhar(q, q.ossos, pilha, fila, luz, camada, brilhoEncanto);
        if(q.cartografia)Folha.desenhar(q,pilha,fila,luz);
        if (q.registrar && q.inst != null) {
            Efeitos.registrar(q.inst, pilha.last().pose(), q.primeira);
            if (q.primeira) maos(q, pilha, fila, luz);
        }
        pilha.popPose();
    }

    /** Envia as passadas: base (textura), emissiva (PNG _e e faces emissive) e brilho dos ossos com glow. */
    static void desenhar(Quadro q, Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila, int luz, int camada, boolean encanto) {
        var g = q.g;
        var tipo = encanto ? RenderTypes.armorCutoutNoCullGlint(g.textura) : RenderTypes.entityCutout(g.textura);
        net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer original = (pose, saida) -> {
            for (int i = 0; i < ossos.length; i++) emitir(saida, pose.pose(), ossos[i], g.quads[i], luz, camada, "agua_lab".equals(g.ossoNome[i])?0xff429aff:-1);
            if (g.temLuz) for (int i = 0; i < ossos.length; i++) emitir(saida, pose.pose(), ossos[i], g.quadsLuz[i], LightCoordsUtil.FULL_BRIGHT, camada, -1);
        };
        fila.submitCustomGeometry(pilha,tipo,encanto?original:new br.com.galaxico.cliente.jetpack.Instancias(g,ossos,g.quads,g.temLuz?g.quadsLuz:null,g.ossoNome,luz,camada,original));
        // segunda passada só com as luzes: é a que os shaders reconhecem como emissiva
        if (g.emissiva != null) fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(g.emissiva), (pose, saida) -> {
            for (int i = 0; i < ossos.length; i++) {
                emitir(saida, pose.pose(), ossos[i], g.quads[i], LightCoordsUtil.FULL_BRIGHT, camada, -1);
                emitir(saida, pose.pose(), ossos[i], g.quadsLuz[i], LightCoordsUtil.FULL_BRIGHT, camada, -1);
            }
        });
        if (g.temLuz) fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(g.textura), (pose, saida) -> {
            for (int i = 0; i < ossos.length; i++) emitir(saida, pose.pose(), ossos[i], g.quadsLuz[i], LightCoordsUtil.FULL_BRIGHT, camada, -1);
        });
        // faces translúcidas (campos de energia): passada própria, sempre acesas, depois do opaco
        if (g.temTransl) fila.order(2).submitCustomGeometry(pilha, RenderTypes.entityTranslucentEmissive(g.textura), (pose, saida) -> {
            for (int i = 0; i < ossos.length; i++) emitir(saida, pose.pose(), ossos[i], g.quadsTransl[i], LightCoordsUtil.FULL_BRIGHT, camada, -1);
        });
        var brilho = q.brilho;
        boolean algum = false;
        for (float b : brilho) if (b > .01f) { algum = true; break; }
        if (algum) fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(g.textura), (pose, saida) -> {
            for (int i = 0; i < ossos.length; i++) {
                float b = Math.clamp(brilho[i], 0, 1);
                if (b <= .01f) continue;
                int c = q.brilhoCor[i];
                int cor = 0xFF000000 | (int) (((c >> 16) & 255) * b) << 16 | (int) (((c >> 8) & 255) * b) << 8 | (int) ((c & 255) * b);
                emitir(saida, pose.pose(), ossos[i], g.quads[i], LightCoordsUtil.FULL_BRIGHT, camada, cor);
            }
        });
    }

    static void emitir(VertexConsumer saida, Matrix4f pose, Matrix4f osso, float[] d, int luz, int camada, int cor) {
        if (d.length == 0) return;
        var m = pose.mul(osso, TEMP2);
        float a = m.m00(), b = m.m01(), c = m.m02(), e = m.m10(), f = m.m11(), g = m.m12();
        float h = m.m20(), i = m.m21(), j = m.m22(), tx = m.m30(), ty = m.m31(), tz = m.m32();
        for (int q = 0; q < d.length; q += Gxi.QUAD) {
            float nx = d[q], ny = d[q + 1], nz = d[q + 2];
            float x = a * nx + e * ny + h * nz, y = b * nx + f * ny + i * nz, z = c * nx + g * ny + j * nz;
            float n = 1 / (float) Math.sqrt(x * x + y * y + z * z + 1e-12f);
            x *= n; y *= n; z *= n;
            for (int v = q + 3; v < q + Gxi.QUAD; v += 5) {
                float px = d[v], py = d[v + 1], pz = d[v + 2];
                saida.addVertex(a * px + e * py + h * pz + tx, b * px + f * py + i * pz + ty, c * px + g * py + j * pz + tz,
                    cor, d[v + 3], d[v + 4], camada, luz, x, y, z);
            }
        }
    }

    /** Posição de um locator no espaço da pilha atual (já com a escala de 1/16). */
    static Vector3f locator(Gxi g, Matrix4f[] ossos, Matrix4f pose, int loc, Vector3f saida) {
        int o = g.locOsso[loc];
        saida.set(g.locPos[loc * 3], g.locPos[loc * 3 + 1], g.locPos[loc * 3 + 2]);
        if (o >= 0) ossos[o].transformPosition(saida);
        return pose.transformPosition(saida);
    }

    /** Mãos em primeira pessoa presas aos locators (mao_principal e, em duas mãos, mao_secundaria). */
    private static void maos(Quadro q, PoseStack pilha, SubmitNodeCollector fila, int luz) {
        var mc = Minecraft.getInstance();
        if (!Opcoes.primeiraPessoa || mc.player == null || q.inst.entidade != mc.player.getId()) return;
        var g = q.g;
        var b = q.inst.bracos;
        int lado = q.maoPrincipal&&(g.id.equals("arco_de_paralaxe")||g.id.equals("arco_oficina"))?1:q.maoDireita ? 0 : 1;
        if(!q.maoPrincipal&&Troca.principal.mostraArco())lado=0;
        q.inst.ladoSegura=lado;
        if(g.id.equals("vara_oficina")||g.id.equals("vara_abissal")){
            var ponta=q.inst.linhaLocal;
            locator(g,q.ossos,pilha.last().pose(),g.locator("ponta"),ponta);
            PrimeiraPessoa.poseBase().pose().invert(new Matrix4f()).transformPosition(ponta);
        }
        int anc = b != null && b.fpMaoAncora >= 0 ? b.fpMaoAncora : g.locator("mao_principal");
        if(g.id.equals("mapa")&&lado==1)anc=g.locator("apoio_e");
        boolean ve = b != null && b.fpMaoVisivel >= 0 ? b.fpMaoVisivel == 1 : anc >= 0;
        var pose = pilha.last().pose();
        boolean canico=g.id.equals("vara_oficina")||g.id.equals("vara_abissal");
        q.inst.maoE=false;
        q.inst.maoD=false;
        if(ve && anc>=0){
            var palma=locator(g,q.ossos,pose,anc,new Vector3f());
            if(g.id.equals("tesoura_liquens")){
                var eixo=locator(g,q.ossos,pose,g.locator("pivo"),new Vector3f());
                palma.lerp(eixo,.3f);
                palma.add(PrimeiraPessoa.poseBase().pose().transformDirection(new Vector3f(lado==0?.061f:-.061f,.01f,0)));
            }
            q.inst.maoD=PrimeiraPessoa.segurar(lado,palma,fila,luz,q.inst.duasMaos,canico,Pegada.propria(g.id));
        }
        if(q.maoPrincipal && b!=null && b.fpOutraVisivel==1 && b.fpOutraAncora>=0 && q.inst.duasMaos){
            int outro=g.id.equals("mapa")&&lado==1?g.locator("apoio_d"):b.fpOutraAncora;
            if(Pegada.arco(g.id))outro=g.locator("mao_secundaria");
            if(outro<0 || outro>=g.locOsso.length)return;
            var alvo=locator(g,q.ossos,pose,outro,new Vector3f());
            if(g.id.equals("arco_de_paralaxe")||g.id.equals("arco_oficina"))
                alvo.add(PrimeiraPessoa.poseBase().pose().transformDirection(new Vector3f(.027f,-.035f,-.006f)));
            if(g.modelo.equals("vanilla_crossbow")){
                // No encaixe do projétil os dedos seguem a peça. Na volta o punho passa por baixo.
                int contato=g.locOsso[outro];
                float curso=contato<0?0:Pegada.curva(q.inst.fim[9*contato+5]/3.5f);
                alvo.add(PrimeiraPessoa.poseBase().pose().transformDirection(new Vector3f(-.055f+.08f*curso,-.078f+.057f*curso,0)));
            }else if(Pegada.besta(g.id))alvo.add(PrimeiraPessoa.poseBase().pose().transformDirection(new Vector3f(-.065f,-.048f,0)));
            float u=q.inst.apoio;
            if(Pegada.arco(g.id))u*=Pegada.curva((q.inst.levantar-.32f)/.55f);
            if(Pegada.propria(g.id))u*=1-Troca.principal.baixa;
            var de=PrimeiraPessoa.poseBase().pose().transformPosition(PrimeiraPessoa.repouso(1-lado));
            q.inst.maoE=PrimeiraPessoa.segurar(1-lado,de.lerp(alvo,u*u*(3-2*u)),fila,luz,true);
        }
    }

    /** Peça vestida: cada osso preso à parte do corpo (attach) ou à parte padrão do lugar. */
    public static void vestir(Quadro q, Matrix4f[] partes, PoseStack pilha, SubmitNodeCollector fila, int luz, int camada, boolean encanto) {
        var g = q.g;
        if (g.vestir == null) return;
        int n = g.ossoNome.length;
        if (q.vestidos.length != n) { q.vestidos = new Matrix4f[n]; for (int i = 0; i < n; i++) q.vestidos[i] = new Matrix4f(); }
        int padrao = switch (g.vestir.lugar()) { case 0 -> 0; default -> 1; };
        for (int i = 0; i < n; i++) {
            // sobe até o primeiro osso com attach
            int parte = padrao;
            for (int o = i, k = 0; o >= 0 && k < 64; o = g.pai[o], k++) if (g.ancoraOsso[o] >= 0) { parte = g.ancoraOsso[o]; break; }
            var base = partes[parte];
            if (base == null) base = partes[1];
            var ajuste=parte>=6?g.encaixes[parte-6]:g.vestir.ajuste();
            q.vestidos[i].set(base).mul(ajuste).mul(q.ossos[i]);
        }
        desenhar(q, q.vestidos, pilha, fila, luz, camada, encanto);
    }
}
