package br.com.galaxico.cliente.armadura.movel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Peças móveis e partículas de uma armadura num jogador. As classes geradas dizem como cada osso se move e o que se desenha;
 * aqui ficam o estado do movimento, a pose dos ossos, os grãos do rastro e a lista de retângulos. Não depende do Minecraft.
 * Unidades do modelo: 1/16 de bloco, y para baixo, -Z à frente. "mundo" é o espaço fixo onde o rastro fica para trás.
 */
abstract class Especial extends Contas {
    record Cfg(String[] ossos, double[][] pontos, double[][] direcoes, double[][] cores, double[][] nucleo,
               double porSParado, double porBloco, double maxPorS, double[] vida, double heranca, double[] saida, double freio, double sobe, double[] tamanho,
               int estrelaACada, double riscoS, double riscoMax, int maxVivos, double pousoMinimo, int pousoPorFonte, double[] pousoVelocidade, double[] pousoVida) {}
    record Nasce(double[] d, double[] de) {}
    static final class Fonte { double[] p, d, u; }
    /** Grão do rastro. p, v e l são refeitos a cada quadro no referencial do jogador; os campos m* ficam no mundo. */
    static final class Grao {
        double[] p, v, l;
        final double[] mp, mv, ml;
        double t;
        final double vida, r, s;
        final boolean e;
        Grao(double[] mp, double[] mv, double[] ml, double vida, double r, boolean e, double s) { this.mp = mp; this.mv = mv; this.ml = ml; this.vida = vida; this.r = r; this.e = e; this.s = s; }
    }

    final Cfg cfg;
    Mangueira[] mangueiras;

    // estado do movimento (nomes do simulador)
    double m_tempo, m_relogio, m_corrida, m_flutua, m_inercia, m_descida, m_pouso, m_vf, m_vr, m_vy, m_giro, m_fase, m_pAnda, m_pCorre, m_pAr, m_noAr, m_abre, m_manual, m_voltas;
    final double[] m_v = new double[25];
    /** altura dos pés sobre o chão, em blocos */
    double alt;
    boolean chao = true;
    private double passoDt;

    // desenho: direção até a câmera e eixos da tela
    double[] x_d, x_r, x_u, x_p, x_c;
    double x_t, x_op, x_h;
    double yaw;
    double[] vel = new double[3];

    Especial(Cfg cfg) { this.cfg = cfg; resto = new double[cfg.ossos.length]; }

    protected abstract void passo(double dt);
    protected abstract void quadro();
    protected abstract Nasce nasce(Fonte f, double i);
    protected abstract void perto();
    protected boolean grao(Grao g) { return false; }

    final void avancar(double dt) {
        if (dt <= 0) return;
        for (int n = Math.max(1, (int) Math.ceil(dt * 60 - .01)), k = n; k > 0; k--) { passoDt = dt / n; passo(passoDt); }
    }
    private boolean iniciada;
    /** Várias armaduras criam seu estado no primeiro passo. O primeiro quadro pode chegar antes dele, com dt 0. */
    final void iniciar() {
        if (iniciada) return;
        iniciada = true;
        avancar(1e-4);
    }
    final double ap2(double a, double b, double t) { return a + (b - a) * (1 - Math.exp(-t * passoDt)); }
    /** Quanto a coxa empurra um pano de trás: 1 direita, -1 esquerda. */
    final double empurraTras(double perna) {
        int g = perna > 0 ? 17 : 21;
        return clamp(Math.max(0, Math.max(-m_v[g] - m_v[0], (m_v[g + 3] - m_v[g]) * .35)) * .9, 0, 88);
    }

    // ---- ossos
    private String[] nomes = {};
    private double[][] pivos;
    private final Map<String, Integer> indices = new HashMap<>();
    private final Map<String, Giro> poses = new HashMap<>();
    double[][] matrizes;
    private int[] ossoDaFonte;
    private static final double[] LONGE = {1, 0, 0, 1e7, 0, 1, 0, 1e7, 0, 0, 1, 1e7};

    final void ossos(String[] nomes, double[][] pivos) {
        this.nomes = nomes; this.pivos = pivos;
        indices.clear();
        for (int i = 0; i < nomes.length; i++) indices.put(nomes[i], i);
        matrizes = new double[nomes.length][];
        ossoDaFonte = new int[cfg.ossos.length];
        for (int i = 0; i < ossoDaFonte.length; i++) ossoDaFonte[i] = indices.getOrDefault(cfg.ossos[i], -1);
    }
    final int indice(String nome) { return indices.getOrDefault(nome, -1); }
    final double[] pivo(String nome) { int i = indice(nome); return i < 0 ? new double[3] : pivos[i]; }
    final void poe(String nome, double[] r, double[] t) {
        var g = poses.get(nome);
        if (g == null) poses.put(nome, new Giro(r, t)); else { g.r = r; g.t = t; }
    }
    final Giro pega(String nome) {
        var g = poses.computeIfAbsent(nome, k -> new Giro(null, null));
        if (g.r == null) g.r = new double[3];
        return g;
    }
    final Giro pose(int osso) { return poses.get(nomes[osso]); }
    final void limparPose() { for (var g : poses.values()) { g.r = null; g.t = null; } }
    final void mangueira(double k, double[] M, double[] dA) { mangueiras[(int) k].mover(this, M, dA); }

    final double[] matriz(String nome) { int i = indice(nome); return i < 0 || matrizes[i] == null ? LONGE : matrizes[i]; }
    final double[] matrizFonte(int i) { int o = ossoDaFonte[i]; return o < 0 || matrizes[o] == null ? LONGE : matrizes[o]; }
    final int ossoDaFonte(int i) { return ossoDaFonte[i]; }
    final Fonte fonte(int i) {
        var f = new Fonte();
        var m = matrizFonte(i);
        f.p = ap(m, cfg.pontos[i]); f.d = vet(m, cfg.direcoes[i]); f.u = new double[]{m[1], m[5], m[9]};
        return f;
    }

    // ---- lista de retângulos: centro, dois meios eixos, cor e opacidade
    static final int CAMPOS = 13;
    float[] quads = new float[CAMPOS * 256];
    int total;
    private int grupo = -1;
    private final List<double[]> grupos = new ArrayList<>();

    final void quad(double[] p, double[] a, double[] b, double[] c, double op) {
        if (!(op > .04) || Math.abs(p[0]) > 4000 || Math.abs(p[1]) > 4000 || Math.abs(p[2]) > 4000) return;
        int i = total * CAMPOS;
        if (i + CAMPOS > quads.length) quads = Arrays.copyOf(quads, quads.length * 2);
        var q = quads;
        for (int k = 0; k < 3; k++) { q[i + k] = (float) p[k]; q[i + 3 + k] = (float) a[k]; q[i + 6 + k] = (float) b[k]; q[i + 9 + k] = (float) c[k]; }
        q[i + 12] = (float) op;
        total++;
    }
    final void pt(double[] p, double h, double[] c, double op) { quad(p, esc(x_r, h), esc(x_u, h), c, op); }
    final void estrela(double[] p, double h, double[] c, double op) {
        pt(p, h * 1.5, c, .12 * op);
        quad(p, esc(x_r, h * 1.5), esc(x_u, h * .2), c, .8 * op);
        quad(p, esc(x_r, h * .2), esc(x_u, h * 1.7), c, .8 * op);
        pt(p, h * .45, cfg.nucleo[0], op);
    }
    final double[] tom(double t) {
        int a = t < .35 ? 0 : 1;
        double k = t < .35 ? t / .35 : (t - .35) / .65;
        var x = cfg.cores[a]; var y = cfg.cores[a + 1];
        return new double[]{mix(x[0], y[0], k), mix(x[1], y[1], k), mix(x[2], y[2], k)};
    }
    /** Abre um grupo de retângulos na profundidade z; ordena() põe os grupos de trás para a frente. */
    final void marca(double z) { if (grupo < 0) grupo = total; grupos.add(new double[]{z, total}); }
    final void ordena() {
        if (grupo < 0) return;
        for (int i = 0; i < grupos.size(); i++) grupos.set(i, new double[]{grupos.get(i)[0], grupos.get(i)[1], i + 1 < grupos.size() ? grupos.get(i + 1)[1] : total});
        grupos.sort((a, b) -> Double.compare(a[0], b[0]));
        var novo = new float[(total - grupo) * CAMPOS];
        int em = 0;
        for (var g : grupos) { int n = (int) (g[2] - g[1]) * CAMPOS; System.arraycopy(quads, (int) g[1] * CAMPOS, novo, em, n); em += n; }
        System.arraycopy(novo, 0, quads, grupo * CAMPOS, novo.length);
        grupo = -1;
        grupos.clear();
    }
    /** Lasca de ferrita: cubinho alongado escuro com contorno claro; a, b e c são os meios eixos. */
    final void lasca(double[] p, double[] a, double[] b, double[] c, double op, double brilho) {
        double[][] n = {a, b, c}, e = {b, c, a}, f = {c, a, b}, centro = new double[3][];
        var v = new double[3]; var y = new double[3];
        for (int i = 0; i < 3; i++) {
            double k = pe(n[i], x_d) < 0 ? -1 : 1, l = ou(hip(n[i][0], n[i][1], n[i][2]), 1);
            centro[i] = som(p, n[i], k); v[i] = pe(n[i], x_d) * k / l; y[i] = -n[i][1] * k / l;
        }
        double[] borda = {mix(96, 58, brilho), mix(102, 150, brilho), mix(108, 164, brilho)};
        for (int i = 0; i < 3; i++) if (v[i] > .05) quad(centro[i], cresce(e[i]), cresce(f[i]), borda, op);
        for (int i = 0; i < 3; i++) if (v[i] > .05) {
            double k = .62 + .5 * Math.max(0, y[i]) + .22 * v[i];
            quad(som(centro[i], x_d, .03), esc(e[i], .86), esc(f[i], .8), new double[]{46 * k, 50 * k, 56 * k}, op);
        }
    }
    private static double[] cresce(double[] v) { return esc(v, 1 + .034 / ou(hip(v[0], v[1], v[2]), 1)); }

    // ---- rastro
    final List<Grao> vivos = new ArrayList<>();
    private final double[] resto;
    private double[][] fontesAntes;
    private double[] lugarAntes;
    private int nascidos;
    private long semente = 9173;
    final double sorte() { return (semente = semente * 16807 % 2147483647) / 2147483647.0; }
    private double entre(double[] a) { return a[0] + (a[1] - a[0]) * sorte(); }
    final double[] lugar() { return new double[]{0, -alt / METRO, 0}; }

    /** Anda com os grãos e solta novos. modelo e jogador levam ao mundo o referencial da malha e o do jogador em pé. batida: m/s ao tocar o chão, ou 0. */
    final void graos(double dt, double[] modelo, double[] jogador, double batida) {
        if (dt <= 0) return;
        double k = Math.exp(-cfg.freio * dt), sobe = cfg.sobe / METRO * cfg.freio * dt, passaro = 24.2 + alt / METRO;
        for (var g : vivos) {
            g.t += dt;
            for (int c = 0; c < 3; c++) g.mv[c] = g.mv[c] * k - (c == 0 ? jogador[1] : c == 1 ? jogador[5] : jogador[9]) * sobe;
            for (int c = 0; c < 3; c++) g.mp[c] += g.mv[c] * dt;
            if (chao && (g.mp[1] - jogador[7]) / jogador[5] > passaro) { g.mp[1] = jogador[7] + passaro * jogador[5]; g.mv[1] = 0; }
        }
        vivos.removeIf(g -> g.t >= g.vida);
        int n = cfg.ossos.length;
        double escala = hip(jogador[0], jogador[4], jogador[8]), rapidez = hip(m_vy, m_vf, m_vr);
        double[] lugar = {jogador[3], jogador[7], jogador[11]};
        boolean salto = lugarAntes != null && hip(lugar[0] - lugarAntes[0], lugar[1] - lugarAntes[1], lugar[2] - lugarAntes[2]) > 130 * escala;
        if (salto) vivos.clear();
        var agora = new double[n][];
        var fontes = new Fonte[n];
        for (int i = 0; i < n; i++) if (matrizFonte(i) != LONGE) { fontes[i] = fonte(i); agora[i] = ap(modelo, fontes[i].p); }
        double[] centro = ap(jogador, new double[]{0, alt / METRO, 0});
        for (int i = 0; i < n; i++) {
            if (fontes[i] == null) { resto[i] = 0; continue; }
            resto[i] += Math.min(cfg.maxPorS, cfg.porSParado + cfg.porBloco * rapidez) * dt;
            while (resto[i] >= 1) {
                resto[i]--;
                if (vivos.size() >= cfg.maxVivos * n) break;
                double u = sorte();
                var x = nasce(fontes[i], i);
                var antes = salto || fontesAntes == null || fontesAntes[i] == null ? null : fontesAntes[i];
                double[] o = antes == null ? agora[i].clone() : new double[]{mix(antes[0], agora[i][0], u), mix(antes[1], agora[i][1], u), mix(antes[2], agora[i][2], u)};
                double sv = entre(cfg.saida) / METRO;
                var de = vet(modelo, x.de);
                for (int c = 0; c < 3; c++) o[c] += de[c];
                var a = vet(modelo, esc(x.d, sv));
                var b = vet(jogador, new double[]{vel[0] * cfg.heranca + (sorte() - .5) * 5, vel[1] * cfg.heranca + (sorte() - .5) * 5, vel[2] * cfg.heranca + (sorte() - .5) * 5});
                nascer(o, som(a, b, 1), centro, entre(cfg.vida), entre(cfg.tamanho));
            }
        }
        if (batida > cfg.pousoMinimo) for (int i = 0; i < n; i++) if (fontes[i] != null) for (int q = 0; q < cfg.pousoPorFonte; q++) {
            double a = (q + sorte()) / cfg.pousoPorFonte * Math.PI * 2, s = entre(cfg.pousoVelocidade) / METRO;
            var v = vet(jogador, new double[]{Math.cos(a) * s, -s * .25 * sorte(), Math.sin(a) * s});
            nascer(agora[i].clone(), v, centro, entre(cfg.pousoVida), entre(cfg.tamanho) * 1.2);
        }
        fontesAntes = agora;
        lugarAntes = lugar;
    }
    private void nascer(double[] p, double[] v, double[] l, double vida, double r) { vivos.add(new Grao(p, v, l, vida, r, nascidos++ % cfg.estrelaACada == 0, sorte())); }

    /** Retângulos do rastro no referencial do jogador em pé. */
    final void rastro(double[] jogador) {
        var volta = inv(jogador);
        yaw = Math.atan2(jogador[2], jogador[0]);
        double[] d = x_d, r = x_r, u = x_u, L = lugar();
        for (var g : vivos) {
            double t = g.t / g.vida;
            var p = ap(volta, g.mp);
            g.p = new double[]{p[0] + L[0], p[1] + L[1], p[2] + L[2]};
            g.v = vet(volta, g.mv);
            g.l = ap(volta, g.ml);
            double op = Math.min(1, g.t * 14) * Math.sqrt(1 - t), h = g.r * (1 - .55 * t);
            var c = tom(t);
            x_p = p; x_t = t; x_op = op; x_h = h; x_c = c;
            if (grao(g)) continue;
            var vr = men(g.v, vel);
            double s = pe(vr, r), w = pe(vr, u), m = hip(s, w), R = Math.min(cfg.riscoMax, m * cfg.riscoS);
            if (R > h * 1.6) {
                double[] ex = {(r[0] * s + u[0] * w) / m, (r[1] * s + u[1] * w) / m, (r[2] * s + u[2] * w) / m}, ey = {(u[0] * s - r[0] * w) / m, (u[1] * s - r[1] * w) / m, (u[2] * s - r[2] * w) / m};
                quad(p, esc(ex, R), esc(ey, h * .75), c, op * .8);
                pt(som(p, ex, -R * .8), h * .7, cfg.nucleo[1], op);
            } else if (g.e) estrela(p, h * 1.5, c, op);
            else pt(p, h, c, op);
        }
    }
    final void olhar(double[] d, double[] r, double[] u) { x_d = d; x_r = r; x_u = u; }
    final void limpar() { total = 0; grupo = -1; grupos.clear(); }
}
