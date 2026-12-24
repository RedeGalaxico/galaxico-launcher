package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.armadura.Modelo;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Estado vivo do jetpack de um jogador: força do motor, calor, fase de cada peça e direção dos bocais. */
public final class Jato {
    static final int DESLIGADO = 0, ARMADO = 1, PAIRANDO = 2, IMPULSO = 3;
    private static final float[] FORCA = {0, .12f, .55f, 1};
    private static final float VOLTA = (float) (Math.PI * 2);

    JatoModelo modelo;
    int estado;
    float forca, calor, arranque, tempo;
    /** Velocidade no mundo, em blocos por segundo. */
    final Vector3f vel = new Vector3f();
    /** Bocais no mundo no último quadro desenhado. */
    Vec3[] bocas = new Vec3[0];
    Vector3f[] saidas = new Vector3f[0];
    /** Emissores e eixos do tronco no mundo, no último quadro desenhado. */
    Vec3[] fontes = new Vec3[0];
    Vector3f[] rumos = new Vector3f[0];
    final Vector3f ex = new Vector3f(1, 0, 0), ey = new Vector3f(0, -1, 0), ez = new Vector3f(0, 0, 1);
    long desenhado;
    Vec3 posicaoDesenhada;
    private float[] fases = new float[0];
    private float gx, gz, vgx, vgz;
    private long antes;

    void usar(JatoModelo novo, int novoEstado) {
        if (modelo != novo) {
            modelo = novo;
            fases = new float[novo.d.mov.length];
            bocas = new Vec3[0];
            fontes = new Vec3[0];
            desenhado = 0;
            posicaoDesenhada = null;
        }
        estado = novoEstado;
    }

    void ligou() { arranque = 1; }

    private static float ir(float de, float para, float ritmo, float dt) { return de + (para - de) * (1 - (float) Math.exp(-ritmo * dt)); }

    /** Motor parado no lugar, fora do corpo: só o ritmo das peças e do fogo. */
    void avancarParado() {
        long agora = System.nanoTime();
        float dt = antes == 0 ? 0 : Math.clamp((agora - antes) / 1e9f, 0, .1f);
        antes = agora;
        ritmo(dt);
        pecas(dt);
    }

    private void ritmo(float dt) {
        float alvo = FORCA[estado];
        forca = ir(forca, alvo, alvo > forca ? 10 : 5, dt);
        if (alvo == 0 && forca < .004f) forca = 0;
        calor = ir(calor, Math.min(1, alvo * 1.25f), alvo > calor ? 3.2f : .7f, dt);
        arranque = Math.max(0, arranque - dt * 2.6f);
        tempo += dt;
    }

    void avancar(Avatar av, float corpo) {
        long agora = System.nanoTime();
        float dt = antes == 0 ? 0 : Math.clamp((agora - antes) / 1e9f, 0, .1f);
        antes = agora;
        if (Minecraft.getInstance().isPaused()) return;
        ritmo(dt);
        double mx = (av.getX() - av.xo) * 20, my = (av.getY() - av.yo) * 20, mz = (av.getZ() - av.zo) * 20;
        if (mx * mx + my * my + mz * mz > 90 * 90 || av.isPassenger()) mx = my = mz = 0;
        float k = 1 - (float) Math.exp(-11 * dt);
        vel.lerp(new Vector3f((float) mx, (float) my, (float) mz), k);
        // os bocais empurram contra o movimento pedido; mola leve para não parecer solda
        float y = corpo * Mth.DEG_TO_RAD, s = (float) Math.sin(y), c = (float) Math.cos(y);
        float frente = -s * vel.x + c * vel.z, direita = -c * vel.x - s * vel.z;
        float px = -Math.clamp(frente / 8, -1, 1) + .1f * (float) Math.sin(tempo * 2.1), pz = -Math.clamp(direita / 7, -1, 1) + .1f * (float) Math.sin(tempo * 2.9 + 1);
        for (int i = 0; i < 3; i++) {
            float h = dt / 3;
            vgx += ((px - gx) * 120 - vgx * 13) * h;
            vgz += ((pz - gz) * 120 - vgz * 13) * h;
            gx += vgx * h;
            gz += vgz * h;
        }
        pecas(dt);
    }

    private void pecas(float dt) {
        for (int i = 0; i < fases.length; i++) {
            var v = modelo.d.mov[i];
            if (forca < .02f) continue;
            // somada aos poucos: mudar a rotação do motor não faz a peça saltar
            if (v.t.equals("pistao")) fases[i] += Mth.lerp(forca, v.hz0, v.hz1) * dt;
            else if (v.t.equals("gira")) fases[i] += Mth.lerp(forca, v.v0, v.v1) / 360 * dt;
            fases[i] -= (float) Math.floor(fases[i]);
        }
    }

    private static float suave(float a, float b, float x) {
        float t = Math.clamp((x - a) / Math.max(1e-4f, b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void soma(float[] m, int em, float[] v, float f) {
        if (v == null) return;
        for (int i = 0; i < 3; i++) m[em + i] += v[i] * f;
    }

    /** Matriz de cada osso a partir da matriz do tronco. medida: costas, peito e ombro da armadura. */
    Matrix4f[] matrizes(Matrix4f tronco, float[] medida) {
        var d = modelo.d;
        var v = new float[d.ossos.length * 6];
        for (int k = 0; k < d.mov.length; k++) {
            var m = d.mov[k];
            int r = m.o * 6, p = r + 3;
            switch (m.t) {
                case "abre" -> { float f = suave(m.de, m.ate, forca); soma(v, r, m.r, f); soma(v, p, m.p, f); }
                case "pistao" -> {
                    float f = forca < .02f ? 0 : (float) Math.sin((fases[k] + m.fase) * VOLTA) * Mth.lerp(forca, m.amp0, m.amp1);
                    soma(v, r, m.r, f);
                    soma(v, p, m.p, f);
                }
                case "gira" -> soma(v, r, m.eixo, fases[k] * 360);
                case "treme" -> {
                    float a = m.a * Math.min(1.4f, forca * forca + arranque * .8f);
                    v[r] += a * .6f * (float) Math.sin(tempo * 71 + k * 2.1);
                    v[r + 1] += a * .4f * (float) Math.sin(tempo * 89 + k);
                    v[r + 2] += a * .6f * (float) Math.sin(tempo * 97 + k * 4.7);
                }
                case "gimbal" -> {
                    float f = suave(.02f, .3f, forca) * m.a;
                    v[r] -= gx * f;
                    if (!m.soX) v[r + 2] += gz * f;
                }
                default -> { }
            }
        }
        var base = new Matrix4f(tronco).translate(0, 0, medida[0] - d.costas);
        var saida = new Matrix4f[d.ossos.length];
        for (int i = 0; i < saida.length; i++) {
            var o = d.ossos[i];
            var pai = o.pai < 0 ? base : saida[o.pai];
            int r = i * 6;
            if (i == d.alcas) {
                float fundo = (medida[0] + medida[1] + .3f) / d.frente, alto = (medida[2] + .75f - 14) / 11;
                saida[i] = new Matrix4f(pai).translate(o.p[0], o.p[1], o.p[2]).scale(1, alto, fundo).translate(-o.p[0], -o.p[1], -o.p[2]);
            } else if (v[r] == 0 && v[r + 1] == 0 && v[r + 2] == 0 && v[r + 3] == 0 && v[r + 4] == 0 && v[r + 5] == 0) saida[i] = pai;
            else saida[i] = new Matrix4f(pai).translate(o.p[0] + v[r + 3], o.p[1] + v[r + 4], o.p[2] + v[r + 5])
                    .rotateZYX(v[r + 2] * Mth.DEG_TO_RAD, v[r + 1] * Mth.DEG_TO_RAD, v[r] * Mth.DEG_TO_RAD).translate(-o.p[0], -o.p[1], -o.p[2]);
        }
        return saida;
    }

    /** Brilho de uma luz do painel, de 0 a 1. */
    float brilho(JatoModelo.Luz luz) {
        if (luz == null) return 1;
        float liga = .3f + .7f * Math.min(1, forca * 8 + arranque), onda = .5f + .5f * (float) Math.sin((tempo * luz.hz * (1 + forca * 1.5f) + luz.fase) * VOLTA);
        return liga * Mth.lerp(onda, luz.min, 1);
    }

    /** Reposiciona os emissores desenhados no último quadro para o tick corrente. */
    Vec3 deslocamentoEmissao(Avatar dono) {
        Vec3 deslocamento = deslocamentoEmissao(posicaoDesenhada, dono.position(), System.nanoTime() - desenhado);
        if (deslocamento != null) return deslocamento;
        estimar(dono);
        return Vec3.ZERO;
    }

    static Vec3 deslocamentoEmissao(Vec3 desenhada, Vec3 atual, long idade) {
        if (desenhada == null || idade > 120_000_000L) return null;
        var deslocamento = atual.subtract(desenhada);
        // Em um teleporte, o tronco e a orientação precisam de uma pose nova.
        return deslocamento.lengthSqr() <= 4 ? deslocamento : null;
    }

    /** Reconstitui a pose das saídas quando o corpo não aparece na câmera. */
    void estimar(Avatar av) {
        posicaoDesenhada = null;
        var peito = av.getItemBySlot(EquipmentSlot.CHEST);
        var armadura = Modelo.doItem(peito, Modelo.PEITO);
        var medida = armadura != null ? JatoModelo.medida(armadura.id) : peito.isEmpty() ? JatoModelo.PELE : JatoModelo.COMUM;
        float u = .9375f / 16;
        float y = av.yBodyRot * Mth.DEG_TO_RAD;
        var tronco = new Matrix4f().translation(0, 24 * u - (av.isCrouching() ? .12f : 0), 0)
            .rotateY(-y).scale(u, -u, -u);
        var ossos = matrizes(tronco, medida);
        var base = av.position();
        var bocais = modelo.d.bocais;
        bocas = new Vec3[bocais.length];
        saidas = new Vector3f[bocais.length];
        for (int i = 0; i < bocais.length; i++) {
            var bocal = bocais[i];
            var osso = ossos[bocal.o];
            var ponto = osso.transformPosition(new Vector3f(bocal.p[0], bocal.p[1], bocal.p[2]));
            bocas[i] = base.add(ponto.x, ponto.y, ponto.z);
            saidas[i] = osso.transformDirection(new Vector3f(0, 1, 0)).normalize();
        }
        emissores(new Matrix4f(), ossos, base);
    }

    /** Atualiza emissores e eixos locais a partir da pose renderizada ou estimada. */
    void emissores(Matrix4f base, Matrix4f[] ossos, Vec3 origem) {
        if (modelo.d.unicas.length == 0) return;
        var corpo = base.mul(ossos[0], new Matrix4f());
        corpo.transformDirection(ex.set(1, 0, 0)).normalize();
        corpo.transformDirection(ey.set(0, 1, 0)).normalize();
        corpo.transformDirection(ez.set(0, 0, 1)).normalize();
        var emissores = modelo.d.emissores;
        if (fontes.length != emissores.length) {
            fontes = new Vec3[emissores.length];
            rumos = new Vector3f[emissores.length];
        }
        for (int i = 0; i < emissores.length; i++) {
            var emissor = emissores[i];
            var osso = base.mul(ossos[emissor.o], new Matrix4f());
            var ponto = osso.transformPosition(new Vector3f(emissor.p[0], emissor.p[1], emissor.p[2]));
            fontes[i] = origem.add(ponto.x, ponto.y, ponto.z);
            var rumo = rumos[i];
            if (rumo == null) rumo = new Vector3f();
            rumos[i] = osso.transformDirection(rumo.set(emissor.dir[0], emissor.dir[1], emissor.dir[2])).normalize();
        }
    }
}
