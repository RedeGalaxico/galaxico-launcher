package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.component.CustomModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;

/** Nave parada no visor do hangar, com a mesma malha, as mesmas texturas e as quatro cores do voo. */
public final class NaveVitrine {
    // Ordem das peças no item do visor (ShipPaintPreview) e nas malhas.
    private static final List<String> VISOR = List.of("cabine", "fuselagem", "casco", "aletas", "pouso", "tanque", "navegacao", "carga", "motor_E", "motor_D", "quilha", "regulador");
    private static final List<String> VAGA = List.of("cabine", "casco", "fuselagem", "motor_E", "motor_D", "aletas", "pouso", "navegacao", "tanque", "carga");
    private static final List<String> AGULHA = List.of("casco", "cabine", "quilha", "regulador", "motor_E", "motor_D");
    private static final List<String> VAGAS = List.of("galaxico_vaga_lume", "galaxico_vaga_lume_ferrum", "galaxico_vaga_lume_pelagia", "galaxico_vaga_lume_ignea", "galaxico_vaga_lume_umbra", "galaxico_vaga_lume_aurea", "galaxico_vaga_lume_viridia", "galaxico_vaga_lume_aster");
    private static final List<String> AGULHAS = List.of("galaxico_agulha_de_rota", "galaxico_agulha_mare", "galaxico_agulha_brasa", "galaxico_agulha_fase", "galaxico_agulha_farol");
    /** 2 naves de 12 peças com 3 camadas e 2 amostras; a terciária das doze peças vem depois. */
    private static final int TERCIARIA = 74;

    private record Modelo(int id, Identifier textura, Identifier cinza, float[][][] faces) {}

    private final boolean vaga;
    private final int[] pecas;
    private final int[][] cores;
    private final Matrix4f[] ossos;

    private NaveVitrine(boolean vaga, int[] pecas, int[][] cores, Matrix4f[] ossos) {
        this.vaga = vaga; this.pecas = pecas; this.cores = cores; this.ossos = ossos;
    }

    public static boolean serve(CustomModelData d) { return d != null && d.strings().size() >= 25 && (d.strings().getFirst().equals("vaga_lume") || d.strings().getFirst().equals("agulha_de_rota")); }

    /** null quando o item não traz os modelos (servidor antigo ou outra nave): o visor usa o modelo do pacote. */
    public static NaveVitrine de(CustomModelData d) {
        if (!serve(d)) return null;
        boolean vaga = d.strings().getFirst().equals("vaga_lume");
        var ordem = vaga ? VAGA : AGULHA;
        var modelos = vaga ? VAGAS : AGULHAS;
        var pecas = new int[ordem.size()];
        var cores = new int[ordem.size()][4];
        for (int i = 0; i < pecas.length; i++) {
            int v = VISOR.indexOf(ordem.get(i));
            pecas[i] = modelos.indexOf(d.strings().get(13 + v));
            if (pecas[i] < 0) return null;
            for (int c = 0; c < 4; c++) {
                int k = c == 3 ? TERCIARIA + v : v * 3 + c;
                Integer cor = Boolean.TRUE.equals(d.getBoolean(k)) ? d.getColor(k) : null;
                cores[i][c] = cor == null ? -1 : cor & 0xffffff;
            }
        }
        if (vaga) VagaLumeCliente.load(); else AgulhaCliente.load();
        var ossos = new Matrix4f[vaga ? VagaLumeCliente.N + 4 : AgulhaCliente.N + 2];
        Arrays.setAll(ossos, i -> new Matrix4f());
        if (vaga) VagaLumeCliente.Hull.suspension(new Matrix4f(), ossos, 0, 0);
        else {
            for (int b = 0; b < AgulhaCliente.N; b++) ossos[b].set(AgulhaCliente.GEAR[0][b]);
            AgulhaCliente.Hull.suspension(new Matrix4f(), ossos, 0);
        }
        return new NaveVitrine(vaga, pecas, cores, ossos);
    }

    private Modelo modelo(int id) {
        if (vaga) { var m = VagaLumeCliente.models[id]; return new Modelo(id, m.texture, m.gray, m.skin); }
        var m = AgulhaCliente.models[id]; return new Modelo(id, m.texture, m.gray, m.skin);
    }
    private int peca(int osso) { return vaga ? VagaLumeCliente.Hull.slot(osso) : AgulhaCliente.Hull.slot(osso); }

    /** Caixa da nave parada, vista por {@code vista}. */
    public void medir(Matrix4f vista, Vector3f a, Vector3f b) {
        var m = new Matrix4f(); var v = new Vector3f();
        for (int id : Arrays.stream(pecas).distinct().toArray()) {
            var faces = modelo(id).faces[0];
            for (int o = 0; o < faces.length; o++) {
                if (pecas[peca(o)] != id) continue;
                vista.mul(ossos[o], m);
                // Uma face em cada quatro basta para o contorno.
                for (int j = 0; j < faces[o].length; j += 96) for (int k = j + 4; k < j + 24; k += 5) { m.transformPosition(faces[o][k], faces[o][k + 1], faces[o][k + 2], v); a.min(v); b.max(v); }
            }
        }
    }

    public void desenhar(PoseStack pilha, SubmitNodeCollector fila, int luz) {
        for (int id : Arrays.stream(pecas).distinct().toArray()) {
            var m = modelo(id);
            for (int t = 0; t < 2; t++) {
                boolean tinta = t == 1;
                var textura = tinta ? m.cinza : m.textura;
                fila.submitCustomGeometry(pilha, RenderTypes.entityCutout(textura), (pose, saida) -> malha(m, 0, tinta, pose.pose(), saida, luz));
                fila.order(1).submitCustomGeometry(pilha, RenderTypes.eyes(textura), (pose, saida) -> malha(m, 1, tinta, pose.pose(), saida, LightCoordsUtil.FULL_BRIGHT));
                fila.order(2).submitCustomGeometry(pilha, RenderTypes.entityTranslucent(textura), (pose, saida) -> malha(m, 2, tinta, pose.pose(), saida, luz));
            }
        }
    }

    private void malha(Modelo modelo, int lado, boolean tinta, Matrix4f pose, VertexConsumer saida, int luz) {
        var m = new Matrix4f();
        var faces = modelo.faces[lado];
        for (int o = 0; o < faces.length; o++) {
            int peca = peca(o);
            if (pecas[peca] != modelo.id) continue;
            var d = faces[o];
            pose.mul(ossos[o], m);
            for (int j = 0; j < d.length; j += 24) {
                int canal = (int) d[j + 3], rgb = canal < 0 ? -1 : cores[peca][canal];
                if (tinta != (rgb != -1)) continue;
                float nx = d[j], ny = d[j + 1], nz = d[j + 2];
                float ax = m.m00() * nx + m.m10() * ny + m.m20() * nz, ay = m.m01() * nx + m.m11() * ny + m.m21() * nz, az = m.m02() * nx + m.m12() * ny + m.m22() * nz;
                float n = 1 / (float) Math.sqrt(ax * ax + ay * ay + az * az + 1e-12f);
                int cor = (lado == 2 ? 0xbd000000 : 0xff000000) | rgb & 0xffffff;
                for (int v = j + 4; v < j + 24; v += 5) {
                    float x = d[v], y = d[v + 1], z = d[v + 2];
                    saida.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
                        cor, d[v + 3], d[v + 4], OverlayTexture.NO_OVERLAY, luz, ax * n, ay * n, az * n);
                }
            }
        }
    }
}
