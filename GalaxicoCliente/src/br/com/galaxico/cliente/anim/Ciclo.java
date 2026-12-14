package br.com.galaxico.cliente.anim;

/**
 * Ciclo de perna desenhado à mão: 16 chaves por volta, do contato do calcanhar em diante. A forma vem das chaves; o ritmo vem do chão,
 * porque a fase avança no passo em que o pé apoiado recua. tests/ciclos.py desenha e mede estas mesmas chaves.
 */
final class Ciclo {
    /** Metros de um pixel do boneco (escala 0,9375). */
    static final float METRO = .9375f / 16;
    static final Ciclo ANDAR = new Ciclo(.47f, 11.4f, .5f, .23f,
        new float[]{40, 35, 27, 17, 6, -6, -18, -28, -32, -26, -10, 10, 27, 38, 43, 43},
        new float[]{4, 11, 15, 13, 9, 6, 6, 11, 24, 42, 56, 58, 47, 29, 11, 3},
        new float[]{.35f, .9f, 1, 1, 1, 1, .8f, .35f, .1f, .1f, .2f, .35f, .5f, .5f, .4f, .3f});
    static final Ciclo CORRER = new Ciclo(.33f, 10.85f, .3f, .42f,
        new float[]{41, 37, 28, 13, -7, -26, -37, -36, -24, -2, 22, 43, 56, 60, 56, 48},
        new float[]{18, 40, 57, 61, 50, 31, 24, 46, 78, 102, 110, 102, 82, 56, 31, 18},
        new float[]{.6f, 1, 1, 1, .8f, .3f, 0, 0, 0, .1f, .2f, .3f, .4f, .5f, .5f, .5f});
    static final Ciclo FURTIVO = new Ciclo(.5f, 10.45f, .15f, .2f,
        new float[]{51, 48, 44, 39, 33, 26, 18, 9, 0, -3, 7, 22, 38, 50, 55, 54},
        new float[]{32, 43, 53, 60, 65, 68, 69, 68, 68, 76, 86, 91, 86, 70, 50, 36},
        new float[]{.6f, 1, 1, 1, 1, 1, .9f, .7f, .4f, .2f, .2f, .4f, .6f, .7f, .7f, .6f});

    /** Parte da volta com o pé no chão, altura média do quadril, sobe e desce e fase em que o quadril está mais alto. */
    final float apoio, altura, onda, topo;
    private final float[] coxa, joelho, sola;

    private Ciclo(float apoio, float altura, float onda, float topo, float[] coxa, float[] joelho, float[] sola) {
        this.apoio = apoio; this.altura = altura; this.onda = onda; this.topo = topo;
        this.coxa = coxa; this.joelho = joelho; this.sola = sola;
    }

    private static float em(float[] k, float g) {
        int n = k.length;
        float p = (g - (float) Math.floor(g)) * n;
        int i = (int) p % n;
        float t = p - (int) p, a = k[(i + n - 1) % n], b = k[i], c = k[(i + 1) % n], d = k[(i + 2) % n];
        return b + .5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
    }

    /** Em velocidade alta o pé fica menos tempo no chão: estica o balanço e encurta o apoio sem mudar a forma. */
    private float tempo(float g, float novoApoio) {
        g -= (float) Math.floor(g);
        return g < novoApoio ? g * apoio / novoApoio : apoio + (g - novoApoio) * (1 - apoio) / (1 - novoApoio);
    }

    float coxa(float g, float novoApoio) { return em(coxa, tempo(g, novoApoio)); }
    float joelho(float g, float novoApoio) { return Math.max(0, em(joelho, tempo(g, novoApoio))); }
    float sola(float g, float novoApoio) { return Math.clamp(em(sola, tempo(g, novoApoio)), 0, 1); }

    /** Descida do quadril, com a amplitude das pernas em forca (1 = chaves originais). */
    float descida(float fase, float forca) {
        return (12 - altura - onda * (float) Math.cos(4 * Math.PI * (fase - topo))) * forca * forca;
    }
}
