package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/** Fogo do bocal: blocos de pixel em camadas. O padrão tem corpo e núcleo; os cosméticos somam capa, losangos de choque, anéis, espiral e halo. */
final class FogoJato {
    /** Bocal já no espaço da câmera. x, y, z: eixos do osso com o tamanho de 1/16 de bloco; y aponta para a saída. */
    record Bico(Vector3f base, Vector3f x, Vector3f y, Vector3f z, Vector3f curva, float w, float d, int lados, float comp, int semente) {}

    private final VertexConsumer saida;
    private final JatoModelo.Fogo f;
    private final float forca, arranque, tempo;
    private final int detalhe;
    /** Na interface não há câmera na origem: a placa descarta as faces de trás pela ordem dos cantos. */
    private final boolean tela;
    private final float fundo = shader() ? .13f : 0;
    private final Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f(), e = new Vector3f(), n = new Vector3f(), t1 = new Vector3f();

    FogoJato(VertexConsumer saida, JatoModelo.Fogo f, float forca, float arranque, float tempo, int detalhe, boolean tela) {
        this.saida = saida; this.f = f; this.forca = forca; this.arranque = arranque; this.tempo = tempo; this.detalhe = detalhe; this.tela = tela;
    }

    static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return ((h ^ h >>> 16) & 0xffff) / 65535f;
    }

    private static java.lang.reflect.Method comShader;
    private static Object iris;
    private static boolean procurou;

    /** Com shader as luzes já estouram sozinhas: o fogo usa tons mais fundos para não virar branco. */
    static boolean shader() {
        if (!procurou) {
            procurou = true;
            try {
                var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance").invoke(null);
                comShader = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError semIris) { comShader = null; }
        }
        try { return comShader != null && (boolean) comShader.invoke(iris); } catch (ReflectiveOperationException erro) { return false; }
    }

    private static float ruido(int x, float y, int s) {
        int i = (int) Math.floor(y);
        float k = y - i;
        k = k * k * (3 - 2 * k);
        return hash(x, i, s) * (1 - k) + hash(x, i + 1, s) * k;
    }

    private int cor(float t, float alfa, int semente) {
        t = Math.max(0, t) + fundo * (1 - Math.clamp(t, 0, 1));
        float q = Math.clamp(t, 0, .9999f) * 3;
        int i = (int) q;
        float k = q - i;
        var p = f.cores[i];
        var s = f.cores[i + 1];
        float r = p[0] + (s[0] - p[0]) * k, g = p[1] + (s[1] - p[1]) * k, z = p[2] + (s[2] - p[2]) * k;
        if (f.prisma && t > .12f) { // cada bocal percorre o espectro frio defasado do vizinho
            double h = tempo * 1.1 + semente * 1.57 + t * 2.4;
            float m = Math.min(.6f, t * .9f);
            r += ((float) (165 + 90 * Math.sin(h)) - r) * m;
            g += ((float) (185 + 65 * Math.sin(h + 2.1)) - g) * m;
            z += (255 - z) * m;
        }
        if (fundo > 0) { r *= .82f; g *= .78f; z *= .84f; }
        return (int) (Math.clamp(alfa, 0, 1) * 255) << 24 | (int) r << 16 | (int) g << 8 | (int) z;
    }

    private void quad(Vector3f p, Vector3f q, Vector3f r, Vector3f s, int cor, boolean doisLados) {
        q.sub(p, n).cross(r.sub(p, t1));
        if (n.lengthSquared() < 1e-14f) s.sub(p, t1).cross(r.sub(p, n), n).negate();
        n.normalize();
        if (tela) {
            v(p, cor); v(q, cor); v(r, cor); v(s, cor);
            if (doisLados) { n.negate(); v(s, cor); v(r, cor); v(q, cor); v(p, cor); }
            return;
        }
        boolean frente = n.x * p.x + n.y * p.y + n.z * p.z < 0; // a câmera está na origem
        if (!frente && !doisLados) return;
        if (frente) { v(p, cor); v(q, cor); v(r, cor); v(s, cor); }
        else { n.negate(); v(s, cor); v(r, cor); v(q, cor); v(p, cor); }
    }

    private void v(Vector3f p, int cor) {
        saida.addVertex(p.x, p.y, p.z, cor, .5f, .5f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_BRIGHT, n.x, n.y, n.z);
    }

    private Vector3f centro(Bico k, float t, float comp, Vector3f em) {
        float s = t * t * (1.6f - .6f * t), oscila = .22f * t * k.w * .5f;
        return em.set(k.base).fma(t * comp, k.y).fma(s, k.curva)
            .fma(oscila * (float) Math.sin(tempo * 13 - t * 5 + k.semente * 2), k.x).fma(oscila * (float) Math.cos(tempo * 11 - t * 4 + k.semente), k.z);
    }

    /** Ponto do contorno do bocal: u de 0 a 1 ao redor. */
    private static void contorno(int lados, float u, float[] em) {
        float p = u * lados;
        int i = (int) Math.floor(p);
        float k = p - i, r = 1 / (float) Math.cos(Math.PI / lados);
        double a0 = (i + .5) / lados * Math.PI * 2, a1 = (i + 1.5) / lados * Math.PI * 2;
        em[0] = r * (float) (Math.cos(a0) * (1 - k) + Math.cos(a1) * k);
        em[1] = r * (float) (Math.sin(a0) * (1 - k) + Math.sin(a1) * k);
    }

    private float raio(float t) {
        float r = (.84f + .13f * (float) Math.sin(Math.PI * Math.min(1, t * 2.6f))) * (1 - .82f * (float) Math.pow(t, 1.7));
        if (f.losangos > 0) r *= 1 - .13f * (float) Math.cos(t * f.losangos * Math.PI * 2 / .8) * (1 - t);
        return r * f.raio;
    }

    private void tubo(Bico k, float escala, float comp, float alfa, float t0, float t1c, float vazio, int camada) {
        int porLado = k.lados == 4 ? Math.max(2, Math.round((k.w + k.d) / 2 * escala / (detalhe > 1 ? 1.5f : .85f))) : detalhe > 1 || k.w * escala < 3 ? 1 : 2;
        int col = k.lados * porLado, lin = Math.clamp((int) (comp / (detalhe > 1 ? 1.9f : .95f)), 2, 26);
        var px = new float[col + 1][2];
        for (int i = 0; i <= col; i++) contorno(k.lados, (float) (i % col) / col, px[i]);
        var alto = new Vector3f[col + 1];
        var baixo = new Vector3f[col + 1];
        for (int i = 0; i <= col; i++) { alto[i] = new Vector3f(); baixo[i] = new Vector3f(); }
        anel(k, 0, comp, escala, px, alto);
        var limite = new float[col];
        for (int i = 0; i < col; i++) limite[i] = 1 - f.rasga * .62f * ruido(i, tempo * f.vel * 6 + i * .37f, k.semente * 31 + camada);
        for (int j = 0; j < lin; j++) {
            float t = (j + .5f) / lin;
            anel(k, (j + 1f) / lin, comp, escala, px, baixo);
            for (int i = 0; i < col; i++) {
                float q = t / limite[i];
                if (q > 1) continue;
                float m = ruido(i, j * .62f - tempo * f.vel * 24, k.semente * 17 + camada * 5);
                if (m < vazio || q > .7f && m < (q - .7f) / .3f * .95f) continue;
                quad(alto[i], baixo[i], baixo[i + 1], alto[i + 1], cor(t0 + (t1c - t0) * q + .36f * (m - .5f), alfa * (1 - .45f * q), k.semente), false);
            }
            for (int i = 0; i <= col; i++) alto[i].set(baixo[i]);
        }
    }

    private void anel(Bico k, float t, float comp, float escala, float[][] px, Vector3f[] em) {
        centro(k, t, comp, a);
        float r = raio(t) * escala;
        for (int i = 0; i < em.length; i++) em[i].set(a).fma(px[i][0] * k.w / 2 * r, k.x).fma(px[i][1] * k.d / 2 * r, k.z);
    }

    void desenhar(Bico k) {
        float vida = (.13f + .87f * (float) Math.pow(forca, .85)) * Math.min(1, forca * 14) + arranque * .45f;
        if (vida < .02f) return;
        float treme = 1 + .07f * (float) Math.sin(tempo * 31 + k.semente * 1.7) + .05f * (float) Math.sin(tempo * 47 + k.semente);
        float comp = k.comp * f.comp * vida * treme, brasa = Math.min(1, .45f + forca * .75f + arranque);
        if (f.halo > 0 && detalhe < 3) halo(k, brasa);
        if (f.capa > 0 && detalhe < 2) tubo(k, 1.24f, comp * 1.04f, .5f * f.capa * brasa, .45f, 1, .6f, 3);
        tubo(k, 1, comp, .9f * brasa, .18f, 1, 0, 1);
        if (detalhe < 3) tubo(k, .52f, comp * .62f, brasa, -.08f, .26f, 0, 2);
        if (detalhe > 1) return;
        for (int i = 0; i < f.losangos; i++) losango(k, (i + .45f) / f.losangos * .78f, comp, forca);
        for (int i = 0; i < f.aneis; i++) pulso(k, i, comp);
        for (int i = 0; i < f.helice; i++) espiral(k, i, comp);
    }

    private void losango(Bico k, float t, float comp, float força) {
        if (força < .3f) return;
        float pulsa = .82f + .18f * (float) Math.sin(tempo * 38 - t * 9), r = raio(t) * .62f * pulsa * Math.min(1, (força - .3f) * 2.5f), alto = comp * .055f + .5f;
        var topo = centro(k, t, comp, new Vector3f());
        var meio = new Vector3f(topo);
        var fim = new Vector3f(topo).fma(alto, k.y);
        topo.fma(-alto, k.y);
        int cor = (int) (255 * (.95f - t * .35f)) << 24 | 0xffffff;
        var q = new float[2];
        for (int i = 0; i < 4; i++) {
            contorno(4, (i + .5f) / 4, q);
            var p1 = new Vector3f(meio).fma(q[0] * k.w / 2 * r, k.x).fma(q[1] * k.d / 2 * r, k.z);
            contorno(4, (i + 1.5f) / 4, q);
            var p2 = new Vector3f(meio).fma(q[0] * k.w / 2 * r, k.x).fma(q[1] * k.d / 2 * r, k.z);
            quad(topo, p1, p2, topo, cor, true);
            quad(p1, fim, fim, p2, cor, true);
        }
    }

    private void pulso(Bico k, int i, float comp) {
        float p = tempo * 1.5f * f.vel + (float) i / f.aneis + k.semente * .13f;
        p -= (float) Math.floor(p);
        float alfa = Math.min(1, p * 8) * (float) Math.pow(1 - p, 1.3) * .85f * Math.min(1, forca * 1.6f), r = raio(p) * 1.08f + .42f * p, alto = .5f;
        if (alfa < .03f) return;
        centro(k, p, comp, a);
        int col = k.lados == 4 ? 12 : 16, cor = cor(.12f + p * .6f, alfa, k.semente);
        var q = new float[2];
        for (int j = 0; j < col; j++) {
            if (hash(j, (int) (tempo * 9), i) < p * .5f) continue;
            contorno(k.lados, (float) j / col, q);
            b.set(a).fma(q[0] * k.w / 2 * r, k.x).fma(q[1] * k.d / 2 * r, k.z);
            contorno(k.lados, (float) ((j + 1) % col) / col, q);
            c.set(a).fma(q[0] * k.w / 2 * r, k.x).fma(q[1] * k.d / 2 * r, k.z);
            quad(new Vector3f(b).fma(-alto, k.y), new Vector3f(b).fma(alto, k.y), new Vector3f(c).fma(alto, k.y), new Vector3f(c).fma(-alto, k.y), cor, true);
        }
    }

    private void espiral(Bico k, int i, float comp) {
        int passos = 22;
        float lado = .46f;
        for (int j = 1; j < passos; j++) {
            float t = (float) j / passos, g = (float) ((i / (double) f.helice + t * 1.5 - tempo * 1.7 * f.vel) * Math.PI * 2), r = raio(t) * 1.16f + .1f;
            centro(k, t, comp, a).fma((float) Math.cos(g) * k.w / 2 * r, k.x).fma((float) Math.sin(g) * k.d / 2 * r, k.z);
            // cubinho: duas faces cruzadas bastam
            float s = lado * (1 - t * .5f);
            int cor = cor(.05f + t * .7f, (1 - t) * .95f * Math.min(1, forca * 1.8f), k.semente + i);
            for (int l = 0; l < 2; l++) {
                var eixo = l == 0 ? k.x : k.z;
                quad(new Vector3f(a).fma(-s, eixo).fma(-s, k.y), new Vector3f(a).fma(-s, eixo).fma(s, k.y), new Vector3f(a).fma(s, eixo).fma(s, k.y), new Vector3f(a).fma(s, eixo).fma(-s, k.y), cor, true);
            }
        }
    }

    private void halo(Bico k, float brasa) {
        a.set(k.base).fma(k.comp * 1.2f, k.y);
        var paraCamera = tela ? new Vector3f(0, 0, 1) : new Vector3f(a).negate().normalize();
        var lado = new Vector3f(paraCamera).cross(0, 1, 0);
        if (lado.lengthSquared() < 1e-4f) lado.set(1, 0, 0);
        lado.normalize(k.y.length());
        var cima = new Vector3f(lado).cross(paraCamera);
        float pulsa = 1 + .06f * (float) Math.sin(tempo * 23 + k.semente);
        for (int i = 0; i < 5; i++) {
            float r = Math.max(k.w, k.d) * (1.2f - i * .17f) * pulsa * (.6f + .4f * forca), s = r * .42f;
            int cor = cor(.5f - i * .08f, (.03f + i * .012f) * f.halo * brasa, k.semente);
            // cruz de três faixas: um círculo em pixels
            faixa(lado, cima, -s, s, -r, r, cor);
            faixa(lado, cima, -r, -s, -s, s, cor);
            faixa(lado, cima, s, r, -s, s, cor);
        }
    }

    private void faixa(Vector3f x, Vector3f y, float x0, float x1, float y0, float y1, int cor) {
        quad(new Vector3f(a).fma(x0, x).fma(y0, y), new Vector3f(a).fma(x1, x).fma(y0, y), new Vector3f(a).fma(x1, x).fma(y1, y), new Vector3f(a).fma(x0, x).fma(y1, y), cor, true);
    }
}
