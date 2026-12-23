package br.com.galaxico.cliente.armadura.movel;

/** Contas usadas pelos movimentos das armaduras: vetores, giros z·y·x em graus, matrizes 3x4 por linhas e quatérnios. */
class Contas {
    static final double RAD = Math.PI / 180, METRO = .9375 / 16;

    /** Pose de um osso: giro em graus e deslocamento em unidades do modelo. */
    static final class Giro {
        double[] r, t;
        Giro(double[] r, double[] t) { this.r = r; this.t = t; }
    }

    static double clamp(double x, double a, double b) { return x < a ? a : x > b ? b : x; }
    static double mix(double a, double b, double t) { return a + (b - a) * t; }
    static double suave(double x) { x = clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    static double ou(double a, double b) { return a != 0 && a == a ? a : b; }
    static boolean vdd(double a) { return a != 0 && a == a; }
    static double hip(double a, double b) { return Math.sqrt(a * a + b * b); }
    static double hip(double a, double b, double c) { return Math.sqrt(a * a + b * b + c * c); }

    private static final String[] NUMEROS = new String[64];
    static { for (int i = 0; i < NUMEROS.length; i++) NUMEROS[i] = Integer.toString(i); }
    static String n(double x) { int i = (int) x; return i >= 0 && i < NUMEROS.length ? NUMEROS[i] : Integer.toString(i); }

    // vetores
    static double[] som(double[] a, double[] b, double k) { return new double[]{a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k}; }
    static double[] men(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    static double[] esc(double[] a, double k) { return new double[]{a[0] * k, a[1] * k, a[2] * k}; }
    static double pe(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] vx(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    static double[] un(double[] a) { return esc(a, 1 / ou(hip(a[0], a[1], a[2]), 1)); }

    // matrizes 3x4
    static double[] mul(double[] a, double[] b) {
        var m = new double[12];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++)
            m[i * 4 + j] = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j] + (j == 3 ? a[i * 4 + 3] : 0);
        return m;
    }
    static double[] giro(double[] r) {
        double a = Math.cos(r[0] * RAD), b = Math.sin(r[0] * RAD), c = Math.cos(r[1] * RAD), d = Math.sin(r[1] * RAD), e = Math.cos(r[2] * RAD), f = Math.sin(r[2] * RAD);
        return new double[]{e * c, e * d * b - f * a, e * d * a + f * b, 0, f * c, f * d * b + e * a, f * d * a - e * b, 0, -d, c * b, c * a, 0};
    }
    static double[] ap(double[] m, double[] p) {
        return new double[]{m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + m[3], m[4] * p[0] + m[5] * p[1] + m[6] * p[2] + m[7], m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]};
    }
    static double[] vet(double[] m, double[] p) {
        return new double[]{m[0] * p[0] + m[1] * p[1] + m[2] * p[2], m[4] * p[0] + m[5] * p[1] + m[6] * p[2], m[8] * p[0] + m[9] * p[1] + m[10] * p[2]};
    }
    /** Inversa de giro e deslocamento, com escala uniforme. */
    static double[] inv(double[] m) {
        double k = 1 / (m[0] * m[0] + m[4] * m[4] + m[8] * m[8]);
        if (Math.abs(k - 1) < 1e-9) k = 1;
        var r = new double[]{m[0] * k, m[4] * k, m[8] * k, 0, m[1] * k, m[5] * k, m[9] * k, 0, m[2] * k, m[6] * k, m[10] * k, 0};
        var t = vet(r, new double[]{m[3], m[7], m[11]});
        r[3] = -t[0]; r[7] = -t[1]; r[11] = -t[2];
        return r;
    }
    static double[] euler(double[] m) {
        return new double[]{Math.atan2(m[9], m[10]) / RAD, Math.asin(clamp(-m[8], -1, 1)) / RAD, Math.atan2(m[4], m[0]) / RAD};
    }
    /** Matriz local de um osso com pivô p. */
    static double[] loc(double[] p, Giro q) {
        var m = giro(q.r);
        var d = vet(m, p);
        for (int i = 0; i < 3; i++) m[i * 4 + 3] = p[i] + (q.t == null ? 0 : q.t[i]) - d[i];
        return m;
    }
    static double[] osso(double[] p, Giro q) { return loc(p, q); }
    static double[] osso0(Giro q) {
        var m = giro(q.r);
        if (q.t != null) { m[3] = q.t[0]; m[7] = q.t[1]; m[11] = q.t[2]; }
        return m;
    }
    /** Menor giro que leva a direção a até b. */
    static double[] levaDir(double[] a, double[] b) {
        a = un(a); b = un(b);
        double c = pe(a, b), k = 1 / Math.max(.02, 1 + c);
        var v = vx(a, b);
        return new double[]{c + v[0] * v[0] * k, v[0] * v[1] * k - v[2], v[0] * v[2] * k + v[1], 0, v[0] * v[1] * k + v[2], c + v[1] * v[1] * k, v[1] * v[2] * k - v[0], 0,
            v[0] * v[2] * k - v[1], v[1] * v[2] * k + v[0], c + v[2] * v[2] * k, 0};
    }

    // giros 3x3
    static double[] giroXYZ(double x, double y, double z) {
        var m = giro(new double[]{x, y, z});
        return new double[]{m[0], m[1], m[2], m[4], m[5], m[6], m[8], m[9], m[10]};
    }
    static double[] giro3(double[] r) { return giroXYZ(r[0], r[1], r[2]); }
    static double[] vezes(double[] a, double[] b) {
        var m = new double[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) m[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        return m;
    }
    static double[] volta(double[] m) { return new double[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]}; }
    static double[] leva3(double[] m, double[] p) {
        return new double[]{m[0] * p[0] + m[1] * p[1] + m[2] * p[2], m[3] * p[0] + m[4] * p[1] + m[5] * p[2], m[6] * p[0] + m[7] * p[1] + m[8] * p[2]};
    }
    static double[] euler3(double[] m) {
        return new double[]{Math.atan2(m[7], m[8]) / RAD, Math.asin(clamp(-m[6], -1, 1)) / RAD, Math.atan2(m[3], m[0]) / RAD};
    }
    /** O mesmo giro, só que parte k do ângulo. */
    static double[] parte3(double[] m, double k) {
        double g = Math.acos(clamp((m[0] + m[4] + m[8] - 1) / 2, -1, 1));
        if (g < 1e-4) return new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        double q = ou(2 * Math.sin(g), 1e-6), x = (m[7] - m[5]) / q, y = (m[2] - m[6]) / q, z = (m[3] - m[1]) / q, C = Math.cos(g * k), S = Math.sin(g * k), t = 1 - C;
        return new double[]{t * x * x + C, t * x * y - S * z, t * x * z + S * y, t * x * y + S * z, t * y * y + C, t * y * z - S * x, t * x * z - S * y, t * y * z + S * x, t * z * z + C};
    }

    // quatérnios (w, x, y, z)
    static double[] qm(double[] a, double[] b) {
        return new double[]{a[0] * b[0] - a[1] * b[1] - a[2] * b[2] - a[3] * b[3], a[0] * b[1] + a[1] * b[0] + a[2] * b[3] - a[3] * b[2],
            a[0] * b[2] - a[1] * b[3] + a[2] * b[0] + a[3] * b[1], a[0] * b[3] + a[1] * b[2] - a[2] * b[1] + a[3] * b[0]};
    }
    static double[] qi(double[] a) { return new double[]{a[0], -a[1], -a[2], -a[3]}; }
    static double[] deE(double[] r) {
        double x = r[0] * RAD / 2, y = r[1] * RAD / 2, z = r[2] * RAD / 2;
        return qm(qm(new double[]{Math.cos(z), 0, 0, Math.sin(z)}, new double[]{Math.cos(y), 0, Math.sin(y), 0}), new double[]{Math.cos(x), Math.sin(x), 0, 0});
    }
    static double[] praE(double[] q) {
        double w = q[0], x = q[1], y = q[2], z = q[3];
        return new double[]{Math.atan2(2 * (y * z + w * x), 1 - 2 * (x * x + y * y)) / RAD, Math.asin(clamp(2 * (w * y - x * z), -1, 1)) / RAD, Math.atan2(2 * (x * y + w * z), 1 - 2 * (y * y + z * z)) / RAD};
    }
    static double[] parteQ(double[] q, double k) {
        double s = q[0] < 0 ? -1 : 1, a = Math.acos(Math.min(1, q[0] * s)), n = Math.sin(a);
        if (n < 1e-5) return new double[]{1, 0, 0, 0};
        double f = Math.sin(a * k) / n * s;
        return new double[]{Math.cos(a * k), q[1] * f, q[2] * f, q[3] * f};
    }
    static double[] giraQ(double[] q, double[] p) {
        var r = qm(qm(q, new double[]{0, p[0], p[1], p[2]}), qi(q));
        return new double[]{r[1], r[2], r[3]};
    }

    /** Mangueira de gomos rígidos distribuídos sobre uma curva entre uma ponta presa e outra que se move. */
    static final class Mangueira {
        private static final int K = 28;
        final int n, tipo;
        final String[] nomes;
        private final double[] a, ta, b, tb;
        private final double h, comprimento, distancia;
        private final double[][] p0;
        private final double[][][] f0;

        /** tipo: 0 curva simples, 1 contorna a cintura, 2 mantém o comprimento. */
        Mangueira(String nome, int n, double[] a, double[] ta, double[] b, double[] tb, double h, int tipo) {
            this.n = n; this.a = a; this.ta = ta; this.b = b; this.tb = tb; this.h = h; this.tipo = tipo;
            nomes = new String[n];
            for (int i = 0; i < n; i++) nomes[i] = nome + "_" + i;
            var c = curva(a, b, tb, h);
            comprimento = c.soma[K];
            distancia = dist(b, a);
            p0 = nos(c);
            f0 = eixos(p0);
        }
        private record Curva(double[][] q, double[] soma) {}
        private static double dist(double[] x, double[] y) { return hip(x[0] - y[0], x[1] - y[1], x[2] - y[2]); }
        private double[] fora(double[] p) {
            if (tipo != 1 || p[1] < 0 || p[1] > 12.6) return p;
            double f = Math.pow(Math.pow(p[0] / 4.85, 6) + Math.pow(p[2] / 2.95, 6), 1 / 6.0);
            if (f >= 1) return p;
            double k = 1 / Math.max(f, .45);
            return new double[]{p[0] * k, p[1], p[2] * k};
        }
        private Curva curva(double[] A, double[] B, double[] T, double h) {
            var p1 = som(A, ta, h);
            var p2 = som(B, T, -h);
            var q = new double[K + 1][];
            var c = new double[K + 1];
            for (int i = 0; i <= K; i++) {
                double t = i / (double) K, u = 1 - t, x = u * u * u, y = 3 * u * u * t, z = 3 * u * t * t, w = t * t * t;
                q[i] = fora(new double[]{A[0] * x + p1[0] * y + p2[0] * z + B[0] * w, A[1] * x + p1[1] * y + p2[1] * z + B[1] * w, A[2] * x + p1[2] * y + p2[2] * z + B[2] * w});
                if (i > 0) c[i] = c[i - 1] + dist(q[i], q[i - 1]);
            }
            return new Curva(q, c);
        }
        private double[][] nos(Curva c) {
            double s = c.soma[K];
            var p = new double[n + 1][];
            for (int k = 0, i = 0; k <= n; k++) {
                double x = s * k / n;
                while (i < K - 1 && c.soma[i + 1] < x) i++;
                double f = (x - c.soma[i]) / ou(c.soma[i + 1] - c.soma[i], 1);
                p[k] = som(esc(c.q[i], 1 - f), c.q[i + 1], f);
            }
            return p;
        }
        private double[][][] eixos(double[][] p) {
            var y = ta;
            var x = un(vx(y, new double[]{0, 0, 1}));
            var f = new double[n][][];
            for (int k = 0; k < n; k++) {
                var d = un(men(p[k + 1], p[k]));
                var e = vx(y, d);
                double s = hip(e[0], e[1], e[2]), c = pe(y, d);
                if (s > 1e-6) { var v = esc(e, 1 / s); x = som(som(esc(x, c), vx(v, x), s), v, pe(v, x) * (1 - c)); }
                y = d;
                f[k] = new double[][]{x, y, vx(x, y)};
            }
            return f;
        }
        /** M leva a ponta B ao espaço da ponta A; dA desloca a ponta presa. */
        void mover(Especial dono, double[] M, double[] dA) {
            var A = dA == null ? a : som(a, dA, 1);
            var B = ap(M, b);
            var T = vet(M, tb);
            Curva c;
            if (tipo == 0) c = curva(A, B, T, h);
            else if (tipo == 1) c = curva(A, B, T, h + (1.1 - h) * suave((dist(B, A) - distancia) / 4.6));
            else {
                double x = .35, y = 7;
                for (int i = 0; i < 13; i++) { double m = (x + y) / 2; if (curva(A, B, T, m).soma[K] < comprimento) x = m; else y = m; }
                c = curva(A, B, T, (x + y) / 2);
            }
            var p = nos(c);
            var f = eixos(p);
            for (int k = 0; k < n; k++) dono.poe(nomes[k], entre(f[k], f0[k]), men(p[k], p0[k]));
        }
        private static double soma(double[][] A, double[][] B, int i, int j) { return A[0][i] * B[0][j] + A[1][i] * B[1][j] + A[2][i] * B[2][j]; }
        private static double[] entre(double[][] A, double[][] B) {
            return new double[]{Math.atan2(soma(A, B, 2, 1), soma(A, B, 2, 2)) / RAD, Math.asin(clamp(-soma(A, B, 2, 0), -1, 1)) / RAD, Math.atan2(soma(A, B, 1, 0), soma(A, B, 0, 0)) / RAD};
        }
    }
}
