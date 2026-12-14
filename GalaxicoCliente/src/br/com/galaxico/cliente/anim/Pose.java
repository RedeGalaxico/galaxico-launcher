package br.com.galaxico.cliente.anim;

/**
 * Pose do corpo em graus e pixels. Convenções: frente positiva; "fora" afasta o membro do corpo; cotovelo e joelho só dobram no positivo.
 */
public final class Pose {
    // tronco, quadril e cabeça
    public static final int INCLINA = 0, GIRO = 1, TOMBO = 2, LADO = 3, ALTURA = 4, AVANCO = 5, CABECA = 6, CABECA_TOMBO = 7, CHAO = 8;
    // membros: direito em BRACO/PERNA, esquerdo em +4
    public static final int BRACO = 9, PERNA = 17, FRENTE = 0, FORA = 1, TORCE = 2, DOBRA = 3;
    // mãos em primeira pessoa: posição, direção do antebraço e torção (direita, depois esquerda)
    public static final int MAO = 25, MAO_TAM = 7;
    /** Quanto o quadril baixa para os pés tocarem o chão (pixels). */
    public static final int DESCE = MAO + 2 * MAO_TAM;
    /** Por pé: quanto a sola se aplaina com o chão (0 a 1) e quantos graus a ponta estica. */
    public static final int SOLA = DESCE + 1, PONTA = SOLA + 2;
    /** Por braço com item: 1 = o braço segue esta pose; 0 = pose original do jogo (golpe e uso). Não entra na mistura. */
    public static final int SEGURA = PONTA + 2;
    /** Balanço do item em primeira pessoa: deslocamento lateral, vertical (blocos) e rolagem em graus. */
    public static final int BALANCO = SEGURA + 2;
    public static final int PASSADA = BALANCO + 3, AVANCO_MAO = PASSADA + 1, CORRIDA = AVANCO_MAO + 1, TAMANHO = CORRIDA + 1;

    public final float[] v = new float[TAMANHO];
    /** 1 = pose do mod; 0 = pose original do jogo. */
    public float peso;

    public Pose zerar() { java.util.Arrays.fill(v, 0); return this; }

    public Pose copiar(Pose outra) {
        System.arraycopy(outra.v, 0, v, 0, TAMANHO);
        peso = outra.peso;
        return this;
    }

    public Pose misturar(Pose outra, float quanto) {
        if (quanto <= 0) return this;
        for (int i = 0; i < TAMANHO; i++) v[i] += (outra.v[i] - v[i]) * quanto;
        return this;
    }

    public Pose tronco(float inclina, float giro, float tombo, float chao) {
        v[INCLINA] = inclina; v[GIRO] = giro; v[TOMBO] = tombo; v[CHAO] = chao;
        return this;
    }

    public Pose braco(int lado, float frente, float fora, float torce, float dobra) { return membro(BRACO + lado * 4, frente, fora, torce, dobra); }
    public Pose perna(int lado, float frente, float fora, float torce, float dobra) { return membro(PERNA + lado * 4, frente, fora, torce, dobra); }

    public Pose pes(float sola, float ponta) { return pe(0, sola, ponta).pe(1, sola, ponta); }

    public Pose pe(int lado, float sola, float ponta) {
        v[SOLA + lado] = sola; v[PONTA + lado] = ponta;
        return this;
    }

    private Pose membro(int i, float frente, float fora, float torce, float dobra) {
        v[i] = frente; v[i + 1] = fora; v[i + 2] = torce; v[i + 3] = dobra;
        return this;
    }

    /** x positivo afasta a mão do centro da tela dos dois lados. */
    public Pose mao(int lado, float x, float y, float z, float dx, float dy, float dz, float torce) {
        int i = MAO + lado * MAO_TAM;
        v[i] = x; v[i + 1] = y; v[i + 2] = z; v[i + 3] = dx; v[i + 4] = dy; v[i + 5] = dz; v[i + 6] = torce;
        return this;
    }
}