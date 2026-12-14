package br.com.galaxico.cliente.itens;

import java.util.ArrayList;
import java.util.List;

/** Expressão de `progress`: números, use_ticks, swing, cooldown, stroke (fase do golpe de mineração do plugin),
 *  + - * / ( ) e min/max/clamp. Resultado limitado a 0..1. */
abstract class Expr {
    abstract float valor(Contexto c);

    float progresso(Contexto c) {
        float v = valor(c);
        return Float.isFinite(v) ? Math.clamp(v, 0, 1) : 0;
    }

    static Expr ler(String texto) {
        var l = new Leitor(texto);
        var e = l.soma();
        if (l.i < l.t.size()) throw new IllegalArgumentException("progress: sobra em '" + texto + "'");
        return e;
    }

    private static final class Leitor {
        final List<String> t = new ArrayList<>();
        int i;

        Leitor(String s) {
            for (int p = 0; p < s.length(); ) {
                char c = s.charAt(p);
                if (Character.isWhitespace(c)) { p++; continue; }
                int q = p;
                if (Character.isDigit(c) || c == '.') { while (q < s.length() && (Character.isDigit(s.charAt(q)) || s.charAt(q) == '.')) q++; }
                else if (Character.isLetter(c) || c == '_') { while (q < s.length() && (Character.isLetterOrDigit(s.charAt(q)) || s.charAt(q) == '_')) q++; }
                else q++;
                t.add(s.substring(p, q));
                p = q;
            }
        }

        String olhar() { return i < t.size() ? t.get(i) : ""; }
        String tirar() { return i < t.size() ? t.get(i++) : ""; }

        Expr soma() {
            var a = prod();
            while (olhar().equals("+") || olhar().equals("-")) {
                boolean mais = tirar().equals("+");
                var x = a; var y = prod();
                a = mais ? new Expr() { float valor(Contexto c) { return x.valor(c) + y.valor(c); } }
                    : new Expr() { float valor(Contexto c) { return x.valor(c) - y.valor(c); } };
            }
            return a;
        }

        Expr prod() {
            var a = un();
            while (olhar().equals("*") || olhar().equals("/")) {
                boolean vezes = tirar().equals("*");
                var x = a; var y = un();
                a = vezes ? new Expr() { float valor(Contexto c) { return x.valor(c) * y.valor(c); } }
                    : new Expr() { float valor(Contexto c) { float d = y.valor(c); return d == 0 ? 0 : x.valor(c) / d; } };
            }
            return a;
        }

        Expr un() {
            var k = tirar();
            switch (k) {
                case "-": { var x = un(); return new Expr() { float valor(Contexto c) { return -x.valor(c); } }; }
                case "(": { var x = soma(); tirar(); return x; }
                case "use_ticks": return new Expr() { float valor(Contexto c) { return c.tiquesUso; } };
                case "swing": return new Expr() { float valor(Contexto c) { return c.progressoGolpe; } };
                case "cooldown": return new Expr() { float valor(Contexto c) { return c.progressoRecarga; } };
                case "stroke": return new Expr() { float valor(Contexto c) { return c.faseGolpe < 0 ? 1 : c.faseGolpe; } };
                case "crossbow_pull": return new Expr() { float valor(Contexto c) { return c.puxaBesta; } };
                case "fall_distance": return new Expr() { float valor(Contexto c) { return c.queda; } };
                case "min", "max", "clamp": {
                    tirar();
                    var args = new ArrayList<Expr>();
                    args.add(soma());
                    while (olhar().equals(",")) { tirar(); args.add(soma()); }
                    tirar();
                    var a = args.toArray(new Expr[0]);
                    return new Expr() {
                        float valor(Contexto c) {
                            float r = a[0].valor(c);
                            if (k.equals("clamp")) return a.length >= 3 ? Math.clamp(r, a[1].valor(c), a[2].valor(c)) : r;
                            for (int j = 1; j < a.length; j++) r = k.equals("min") ? Math.min(r, a[j].valor(c)) : Math.max(r, a[j].valor(c));
                            return r;
                        }
                    };
                }
                default: {
                    float n = Float.parseFloat(k);
                    return new Expr() { float valor(Contexto c) { return n; } };
                }
            }
        }
    }
}
