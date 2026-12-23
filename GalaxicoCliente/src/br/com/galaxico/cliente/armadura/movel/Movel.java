package br.com.galaxico.cliente.armadura.movel;

import br.com.galaxico.cliente.armadura.Modelo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Liga uma armadura Tier 1 ao jogador: recebe o movimento do Animador, posa os ossos móveis e desenha as partículas. */
public final class Movel {
    private static final Identifier BRANCO = Identifier.fromNamespaceAndPath("galaxico", "textures/jetpacks/branco.png");
    /** Brilho suave em volta de cada partícula, como no visualizador. Com shader, o próprio pacote faz o halo. */
    private static final Identifier HALO = Identifier.fromNamespaceAndPath("galaxico", "textures/efeitos/halo.png");
    private static final double ALCANCE = 2;
    private static final double GRAU = 180 / Math.PI, LONGE2 = 1024, DETALHE2 = 576;
    private static final Map<Modelo, Movel> PARADOS = new WeakHashMap<>();

    public final Modelo modelo;
    private final Especial e;
    private final double[][] reais;
    private double espera, batida, faseAntes;
    private long antes;

    // Os retângulos das partículas valem por alguns milésimos: o corpo os leva junto e o rastro fica parado no mundo.
    private static final boolean SEMPRE = Boolean.getBoolean("galaxico.otimizacao.armadurasInteiras");
    private long feitas;
    private int pecasFeitas, corteFeito;
    private double[] rastroFeito;

    private Movel(Modelo modelo, Especial e) {
        this.modelo = modelo;
        this.e = e;
        var nomes = new String[modelo.ossos.length];
        var pivos = new double[nomes.length][];
        for (int i = 0; i < nomes.length; i++) { var o = modelo.ossos[i]; nomes[i] = o.nome(); pivos[i] = new double[]{o.x(), o.y(), o.z()}; }
        e.ossos(nomes, pivos);
        reais = new double[nomes.length][];
    }

    public static boolean existe(String id) { return nova(id) != null; }

    public static Movel criar(Modelo modelo) {
        var e = nova(modelo.id);
        return e == null ? null : new Movel(modelo, e);
    }

    /** Suportes de armadura e mobs não têm Animador: usam um movimento em repouso, comum a todos do mesmo modelo. */
    public static Movel parado(Modelo modelo) {
        var m = PARADOS.computeIfAbsent(modelo, Movel::criar);
        if (m == null) return null;
        long agora = System.nanoTime();
        double dt = Math.min(.1, (agora - m.antes) / 1e9);
        if (dt > .004) {
            m.antes = agora;
            m.e.m_tempo += dt;
            m.e.m_relogio += dt * 1.5;
            m.e.avancar(dt);
        }
        return m;
    }

    public static void esquecer() { PARADOS.clear(); }

    /** Um quadro do Animador. v: valores da Pose; alt: blocos até o chão; batida: velocidade ao tocar o chão neste quadro, ou 0. */
    public void mover(float dt, float tempo, float relogio, float corrida, float flutua, float inercia, float descida, float pouso, float vf, float vr, float vy,
                      float giro, float fase, float pAnda, float pCorre, float pAr, float noAr, float[] v, double alt, boolean chao, float batida) {
        e.m_tempo = tempo; e.m_relogio = relogio; e.m_corrida = corrida; e.m_flutua = flutua; e.m_inercia = inercia; e.m_descida = descida; e.m_pouso = pouso;
        e.m_vf = vf; e.m_vr = vr; e.m_vy = vy; e.m_giro = giro; e.m_fase = fase; e.m_pAnda = pAnda; e.m_pCorre = pCorre; e.m_pAr = pAr; e.m_noAr = noAr;
        for (int i = 0; i < e.m_v.length; i++) e.m_v[i] = v[i];
        e.alt = alt; e.chao = chao;
        e.vel = new double[]{-vr / Contas.METRO, -vy / Contas.METRO, -vf / Contas.METRO};
        this.batida = Math.max(this.batida, batida);
        if (fase < faseAntes - .5) e.m_voltas++;
        faseAntes = fase;
        espera = Math.min(.1, espera + dt);
        e.avancar(dt);
    }

    /** Pose dos ossos móveis. partes: as 6 partes do boneco em unidades do modelo; juntas em radianos; pano: 4 valores por tecido. */
    public void posar(Matrix4f[] partes, float[] juntas, float[] pano) {
        e.iniciar();
        e.limparPose();
        var a = new Vector3f();
        for (var o : modelo.ossos) {
            if (o.pai() < 0) {
                var m = partes[o.ancora().ordinal()];
                m.getEulerAnglesZYX(a);
                var r = new double[]{a.x * GRAU, a.y * GRAU, a.z * GRAU};
                m.transformPosition(o.x(), o.y(), o.z(), a);
                e.poe(o.nome(), r, new double[]{a.x - o.x(), a.y - o.y(), a.z - o.z()});
            } else if (o.junta() != Modelo.Junta.NENHUMA) {
                int j = o.junta().ordinal() - 1;
                e.poe(o.nome(), new double[]{(j < 6 ? juntas[j] : juntas[j - 6] / 2) * GRAU, 0, 0}, null);
            }
        }
        for (int i = 0; i < modelo.tecidos.length; i++) {
            boolean ha = pano != null;
            e.poe(modelo.ossos[modelo.tecidos[i].osso()].nome(), new double[]{ha ? pano[i * 4] * GRAU : 0, ha ? pano[i * 4 + 1] * GRAU : 0, ha ? pano[i * 4 + 2] * GRAU : 0}, null);
        }
        e.quadro();
        for (int i = 0; i < reais.length; i++) {
            var o = modelo.ossos[i];
            var g = e.pose(i);
            double[] pai = o.pai() < 0 ? null : reais[o.pai()];
            if (g == null || g.r == null && g.t == null) { reais[i] = pai; continue; }
            if (g.r == null) g.r = new double[3];
            var m = Contas.loc(new double[]{o.x(), o.y(), o.z()}, g);
            reais[i] = pai == null ? m : Contas.mul(pai, m);
        }
    }

    /** Giro (radianos) e deslocamento de um osso móvel em saida[0..5]; falso quando ele só acompanha o pai. */
    public boolean osso(int i, float[] saida) {
        var g = e.pose(i);
        if (g == null || g.r == null && g.t == null) return false;
        for (int k = 0; k < 3; k++) { saida[k] = g.r == null ? 0 : (float) (g.r[k] / GRAU); saida[3 + k] = g.t == null ? 0 : (float) g.t[k]; }
        return true;
    }

    private static double[] linhas(Matrix4f m) {
        return new double[]{m.m00(), m.m10(), m.m20(), m.m30(), m.m01(), m.m11(), m.m21(), m.m31(), m.m02(), m.m12(), m.m22(), m.m32()};
    }

    /** Partículas no corpo inteiro. pecas: bits das peças vestidas deste modelo; raiz: unidades do modelo para o espaço da pilha. */
    public void desenhar(int pecas, Matrix4f raiz, PoseStack pilha, SubmitNodeCollector fila, HumanoidRenderState corpo) {
        for (int i = 0; i < reais.length; i++) e.matrizes[i] = (pecas >> modelo.ossos[i].peca() & 1) != 0 ? reais[i] : null;
        if (!acesa()) return;
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.mainCamera();
        var cam = camera.position();
        var base = pilha.last().pose();
        var F = linhas(new Matrix4f(base).mul(raiz));
        var centro = Contas.ap(F, new double[]{0, 6, 0});
        double d2 = Contas.pe(centro, centro);
        boolean mundo = Math.abs(cam.x + base.m30() - corpo.x) < 3 && Math.abs(cam.y + base.m31() - corpo.y) < 4 && Math.abs(cam.z + base.m32() - corpo.z) < 3;
        if (mundo && d2 > LONGE2) return;
        boolean proprio = this != PARADOS.get(modelo);
        long agora = System.nanoTime(), validade = SEMPRE || !mundo || !proprio ? 0 : d2 < 144 ? 0 : d2 < DETALHE2 ? 12_000_000L : 24_000_000L;
        if (validade > 0 && feitas != 0 && agora - feitas < validade && pecas == pecasFeitas) {
            double[] J = rastroFeito == null ? null : rastroFeito.clone();
            if (J != null) { J[3] -= cam.x; J[7] -= cam.y; J[11] -= cam.z; }
            enviar(pilha, fila, F, J, corteFeito, d2 < 256);
            return;
        }
        double[] dir = {1, 0, 0}, cima = {0, F[5] > 0 ? -1 : 1, 0}, olho = null;
        if (mundo) {
            var l = camera.leftVector(); var u = camera.upVector();
            dir = new double[]{-l.x(), -l.y(), -l.z()}; cima = new double[]{u.x(), u.y(), u.z()};
            olho = Contas.un(Contas.esc(centro, -1));
        }
        e.limpar();
        olhar(F, dir, cima, olho);
        boolean longe = mundo && d2 > DETALHE2;
        if (longe) for (int i = 0; i < e.cfg.ossos().length; i++) e.estrela(e.fonte(i).p, .8, e.tom(.2), Math.min(.85, (LONGE2 - d2) / 420));
        else e.perto();
        int corte = e.total;
        double[] J = null;
        if (mundo && corpo instanceof AvatarRenderState av && proprio) {
            double tam = .9375 / 16 * Math.max(.05, av.scale * av.ageScale), g = Math.toRadians(180 - av.bodyRot), c = Math.cos(g), s = Math.sin(g);
            J = new double[]{-c * tam, 0, s * tam, corpo.x, 0, -tam, 0, corpo.y + 24.016 * tam, s * tam, 0, c * tam, corpo.z};
            var W = F.clone();
            W[3] += cam.x; W[7] += cam.y; W[11] += cam.z;
            e.graos(espera, W, J, batida);
            if (espera > 0) { espera = 0; batida = 0; }
            if (!longe) {
                olhar(J, dir, cima, olho);
                e.rastro(J);
            }
            rastroFeito = J.clone();
            J[3] -= cam.x; J[7] -= cam.y; J[11] -= cam.z;
        } else rastroFeito = null;
        corteFeito = corte; pecasFeitas = pecas; feitas = validade > 0 ? agora : 0;
        enviar(pilha, fila, F, J, corte, d2 < 256);
    }

    /** Partículas dos braços em primeira pessoa: ossos já no espaço da câmera, nulos fora do braço desenhado. */
    public void primeiraPessoa(Matrix4f[] ossos, PoseStack pilha, SubmitNodeCollector fila) {
        feitas = 0;
        // o referencial das partículas tem y para baixo; o da câmera, para cima
        var vira = new Matrix4f().scaling(16, -16, -16);
        for (int i = 0; i < ossos.length; i++) e.matrizes[i] = ossos[i] == null ? null : linhas(new Matrix4f(vira).mul(ossos[i]));
        if (!acesa()) return;
        var F = linhas(new Matrix4f(pilha.last().pose()).scale(1 / 16f, -1 / 16f, -1 / 16f));
        e.limpar();
        olhar(F, new double[]{1, 0, 0}, new double[]{0, 1, 0}, null);
        e.perto();
        // só o que nasce junto do braço: jatos no chão e coroas de pouso não têm lugar aqui
        for (int q = 0; q < e.total; q++) {
            int i = q * Especial.CAMPOS;
            double menor = 1e9;
            for (int f = 0; f < e.cfg.ossos().length; f++) {
                var p = e.fonte(f).p;
                menor = Math.min(menor, Contas.hip(p[0] - e.quads[i], p[1] - e.quads[i + 1], p[2] - e.quads[i + 2]));
            }
            if (menor > 9) e.quads[i + 12] = 0; else e.quads[i + 12] *= .8f;
        }
        enviar(pilha, fila, F, null, e.total, true);
    }

    private boolean acesa() {
        for (int i = 0; i < e.cfg.ossos().length; i++) { int o = e.ossoDaFonte(i); if (o >= 0 && e.matrizes[o] != null) return true; }
        return false;
    }

    /** Eixos da tela e direção até a câmera no referencial de m. */
    private void olhar(double[] m, double[] dir, double[] cima, double[] olho) {
        var volta = Contas.inv(m);
        double[] r = Contas.un(Contas.vet(volta, dir)), u = Contas.un(Contas.vet(volta, cima)), d = Contas.vx(r, u);
        if (olho != null) {
            d = Contas.un(Contas.vet(volta, olho));
            r = Contas.un(Contas.som(r, d, -Contas.pe(r, d)));
            u = Contas.vx(d, r);
        }
        e.olhar(d, r, u);
    }

    private void enviar(PoseStack pilha, SubmitNodeCollector fila, double[] F, double[] J, int corte, boolean halo) {
        if (e.total == 0) return;
        var pontos = new float[e.total * 12];
        var cores = new int[e.total];
        int n = 0;
        for (int q = 0; q < e.total; q++) {
            var m = q < corte ? F : J;
            var x = e.quads;
            int i = q * Especial.CAMPOS, op = (int) (255 * Math.min(1, x[i + 12]));
            if (op < 10) continue;
            for (int k = 0; k < 3; k++) {
                double a = m[k * 4], b = m[k * 4 + 1], c = m[k * 4 + 2];
                float p = (float) (a * x[i] + b * x[i + 1] + c * x[i + 2] + m[k * 4 + 3]);
                float s = (float) (a * x[i + 3] + b * x[i + 4] + c * x[i + 5]), t = (float) (a * x[i + 6] + b * x[i + 7] + c * x[i + 8]);
                pontos[n * 12 + k] = p - s - t; pontos[n * 12 + 3 + k] = p + s - t; pontos[n * 12 + 6 + k] = p + s + t; pontos[n * 12 + 9 + k] = p - s + t;
            }
            cores[n++] = op << 24 | canal(x[i + 9]) << 16 | canal(x[i + 10]) << 8 | canal(x[i + 11]);
        }
        int total = n;
        if (total == 0) return;
        if (halo && !br.com.galaxico.cliente.jetpack.FrotaGpu.comShader()) halos(pilha, fila, F, J, corte);
        fila.order(3).submitCustomGeometry(pilha, RenderTypes.entityTranslucentEmissive(BRANCO), (pose, saida) -> {
            for (int q = 0; q < total; q++) for (int v = 0; v < 4; v++) {
                int i = q * 12 + v * 3;
                saida.addVertex(pontos[i], pontos[i + 1], pontos[i + 2], cores[q], .5f, .5f, OverlayTexture.NO_OVERLAY, 15728880, 0, 0, 1);
            }
        });
    }
    private void halos(PoseStack pilha, SubmitNodeCollector fila, double[] F, double[] J, int corte) {
        var pontos = new float[e.total * 12];
        var cores = new int[e.total];
        int n = 0;
        var x = e.quads;
        for (int q = 0; q < e.total; q++) {
            int i = q * Especial.CAMPOS;
            double la = Math.sqrt(x[i + 3] * x[i + 3] + x[i + 4] * x[i + 4] + x[i + 5] * x[i + 5]), lb = Math.sqrt(x[i + 6] * x[i + 6] + x[i + 7] * x[i + 7] + x[i + 8] * x[i + 8]);
            if (la < 1e-6 || lb < 1e-6) continue;
            int op = (int) (255 * .48 * Math.min(1, x[i + 12]) * (1 - Math.exp(-7 * la * lb)));
            if (op < 4) continue;
            var m = q < corte ? F : J;
            double ka = 1 + ALCANCE / la, kb = 1 + ALCANCE / lb;
            for (int k = 0; k < 3; k++) {
                double a = m[k * 4], b = m[k * 4 + 1], c = m[k * 4 + 2];
                float p = (float) (a * x[i] + b * x[i + 1] + c * x[i + 2] + m[k * 4 + 3]);
                float s = (float) ((a * x[i + 3] + b * x[i + 4] + c * x[i + 5]) * ka), t = (float) ((a * x[i + 6] + b * x[i + 7] + c * x[i + 8]) * kb);
                pontos[n * 12 + k] = p - s - t; pontos[n * 12 + 3 + k] = p + s - t; pontos[n * 12 + 6 + k] = p + s + t; pontos[n * 12 + 9 + k] = p - s + t;
            }
            cores[n++] = op << 24 | canal(x[i + 9]) << 16 | canal(x[i + 10]) << 8 | canal(x[i + 11]);
        }
        int total = n;
        if (total == 0) return;
        fila.order(2).submitCustomGeometry(pilha, RenderTypes.entityTranslucentEmissive(HALO), (pose, saida) -> {
            for (int q = 0; q < total; q++) for (int v = 0; v < 4; v++) {
                int i = q * 12 + v * 3;
                saida.addVertex(pontos[i], pontos[i + 1], pontos[i + 2], cores[q], v == 1 || v == 2 ? 1 : 0, v > 1 ? 1 : 0, OverlayTexture.NO_OVERLAY, 15728880, 0, 0, 1);
            }
        });
    }
    private static int canal(float c) { return Math.max(0, Math.min(255, Math.round(c))); }

    private static Especial nova(String id) {
        return switch (id) {
            case "naris_8" -> new Piloto();
            case "naris_9" -> new Rastreador();
            case "naris_10" -> new MestreQueda();
            case "ferrum_8" -> new Magnetista();
            case "ferrum_9" -> new AltoForno();
            case "ferrum_10" -> new Socorrista();
            case "viridia_8" -> new MestreCopa();
            case "viridia_9" -> new Micelio();
            case "viridia_10" -> new RioVivo();
            case "aurea_8" -> new Cartografo();
            case "aurea_9" -> new Lapidador();
            case "aurea_10" -> new Dunas();
            case "pelagia_8" -> new Faroleiro();
            case "pelagia_9" -> new Voz();
            case "pelagia_10" -> new Recife();
            case "ignea_8" -> new Caldeira();
            case "ignea_9" -> new Nucleo();
            case "ignea_10" -> new Lava();
            case "umbra_8" -> new Optico();
            case "umbra_9" -> new Farol();
            case "umbra_10" -> new Topografo();
            case "aster_8" -> new Arquivista();
            case "aster_9" -> new Curador();
            case "aster_10" -> new Concordancia();
            default -> null;
        };
    }
}
