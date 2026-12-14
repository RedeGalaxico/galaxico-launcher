package br.com.galaxico.cliente.itens;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Seletores `when` do SPEC, combinados com E lógico. Seletor desconhecido nunca casa (o validador avisa antes). */
final class Seletor {
    interface Teste { boolean ok(Contexto c); }

    static final Seletor SEMPRE = new Seletor(new Teste[0]);
    final Teste[] testes;
    final boolean pedeCorpo;

    private Seletor(Teste[] testes) { this(testes, false); }
    private Seletor(Teste[] testes, boolean corpo) { this.testes = testes; this.pedeCorpo = corpo; }

    boolean ok(Contexto c) {
        for (var t : testes) if (!t.ok(c)) return false;
        return true;
    }

    static Seletor de(JsonObject w) {
        if (w == null || w.isEmpty()) return SEMPRE;
        var l = new ArrayList<Teste>();
        boolean corpo = false;
        for (var e : w.entrySet()) {
            var t = teste(e.getKey(), e.getValue());
            l.add(t == null ? c -> false : t);
            corpo |= switch (e.getKey()) { case "swing", "using", "use_ticks", "blocking", "sneaking", "sprinting", "fishing", "hand", "perspective" -> true; default -> false; };
        }
        return new Seletor(l.toArray(new Teste[0]), corpo);
    }

    private static boolean bool(JsonElement v) { return v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean() && v.getAsBoolean(); }

    private static Teste faixa(JsonElement v, java.util.function.ToDoubleFunction<Contexto> valor) {
        if (!v.isJsonObject()) return null;
        var o = v.getAsJsonObject();
        double min = o.has("min") ? o.get("min").getAsDouble() : -Double.MAX_VALUE, max = o.has("max") ? o.get("max").getAsDouble() : Double.MAX_VALUE;
        return c -> { double x = valor.applyAsDouble(c); return x >= min && x <= max; };
    }

    private static Teste teste(String k, JsonElement v) {
        switch (k) {
            case "swing": { boolean q = bool(v); return c -> c.golpe == q; }
            case "using": { boolean q = bool(v); return c -> c.usando == q; }
            case "charged": { boolean q = bool(v); return c -> c.carregada == q; }
            case "blocking": { boolean q = bool(v); return c -> c.bloqueando == q; }
            case "sneaking": { boolean q = bool(v); return c -> c.agachado == q; }
            case "sprinting": { boolean q = bool(v); return c -> c.correndo == q; }
            case "in_water": { boolean q = bool(v); return c -> c.naAgua == q; }
            case "on_ground": { boolean q = bool(v); return c -> c.noChao == q; }
            case "cooldown": { boolean q = bool(v); return c -> c.recarga == q; }
            case "fishing": { boolean q = bool(v); return c -> c.pescando == q; }
            case "use_ticks": return faixa(v, c -> c.usando ? c.tiquesUso : -1);
            case "riding": { boolean q = bool(v); return c -> c.montado == q; }
            case "blocked_hit": { boolean q = bool(v); return c -> (c.desdeBloqueio < 7) == q; }
            case "since_blocked": return faixa(v, c -> c.desdeBloqueio);
            case "spin_attack": { boolean q = bool(v); return c -> c.giroLanca == q; }
            case "fall_distance": return faixa(v, c -> c.queda);
            case "charge_type": { String q = v.getAsString(); return c -> q.equals(c.tipoCarga); }
            case "damage_ratio": return faixa(v, c -> c.desgaste);
            case "hand": { boolean principal = "main".equals(v.getAsString()); return c -> c.comCorpo && c.maoPrincipal == principal; }
            case "perspective": { boolean primeira = "first".equals(v.getAsString()); return c -> c.primeira == primeira; }
            case "item_state": { String q = v.getAsString(); return c -> q.equals(c.estadoDoItem()); }
            case "context": {
                var nomes = new ArrayList<String>();
                if (v.isJsonArray()) for (var x : v.getAsJsonArray()) nomes.add(x.getAsString()); else nomes.add(v.getAsString());
                return c -> {
                    String n = Gxi.nomeDisplay(c.ctx);
                    for (var x : nomes) if (x.equals(n) || x.equals("hand") && !n.equals("none") && n.contains("person")
                        || x.equals("firstperson") && c.primeira || x.equals("thirdperson") && n.startsWith("thirdperson")) return true;
                    return false;
                };
            }
            case "item_model": {
                var id = Identifier.tryParse(v.getAsJsonObject().get("equals").getAsString());
                return c -> id != null && id.equals(c.itemModel);
            }
            case "custom_model_data.strings", "custom_model_data.flags", "custom_model_data.floats": return cmd(k.substring(18), v.getAsJsonObject());
            case "custom_data": return dados(v.getAsJsonObject());
            case "not": {
                var s = de(v.getAsJsonObject());
                return c -> !s.ok(c);
            }
            default: return null;
        }
    }

    private static Teste cmd(String tipo, JsonObject o) {
        if (o.has("contains")) {
            var q = o.get("contains").getAsJsonPrimitive();
            return switch (tipo) {
                case "strings" -> c -> c.cmd != null && c.cmd.strings().contains(q.getAsString());
                case "flags" -> c -> c.cmd != null && c.cmd.flags().contains(q.getAsBoolean());
                default -> c -> c.cmd != null && c.cmd.floats().contains(q.getAsFloat());
            };
        }
        int i = o.has("index") ? o.get("index").getAsInt() : 0;
        if (o.has("equals")) {
            var q = o.get("equals").getAsJsonPrimitive();
            return switch (tipo) {
                case "strings" -> c -> c.cmd != null && q.getAsString().equals(c.cmd.getString(i));
                case "flags" -> c -> c.cmd != null && Boolean.valueOf(q.getAsBoolean()).equals(c.cmd.getBoolean(i));
                default -> c -> c.cmd != null && c.cmd.getFloat(i) != null && c.cmd.getFloat(i) == q.getAsFloat();
            };
        }
        float min = o.has("min") ? o.get("min").getAsFloat() : -Float.MAX_VALUE, max = o.has("max") ? o.get("max").getAsFloat() : Float.MAX_VALUE;
        return c -> {
            if (c.cmd == null) return false;
            var x = c.cmd.getFloat(i);
            return x != null && x >= min && x <= max;
        };
    }

    private static Teste dados(JsonObject o) {
        var caminho = o.get("path").getAsString().split("\\.");
        JsonPrimitive igual = o.has("equals") && o.get("equals").isJsonPrimitive() ? o.get("equals").getAsJsonPrimitive() : null;
        boolean existe = !o.has("exists") || bool(o.get("exists"));
        return c -> {
            Tag t = buscar(c.dados(), caminho);
            if (igual == null) return (t != null) == existe;
            if (t == null) return false;
            if (igual.isBoolean()) return t.asBoolean().orElse(t.asNumber().map(n -> n.intValue() != 0).orElse(false)) == igual.getAsBoolean();
            if (igual.isNumber()) return t.asNumber().map(n -> n.doubleValue() == igual.getAsDouble()).orElse(false);
            return t.asString().map(igual.getAsString()::equals).orElse(false);
        };
    }

    private static Tag buscar(CompoundTag raiz, String[] caminho) {
        Tag t = raiz;
        for (var parte : caminho) {
            if (!(t instanceof CompoundTag ct)) return null;
            t = ct.get(parte);
            if (t == null) return null;
        }
        return t;
    }

    static List<String> chaves() { return List.of(); }
}
