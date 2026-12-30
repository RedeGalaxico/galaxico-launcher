package br.com.galaxico.cliente;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** As coleções de cada planeta: progresso, marcos, prêmios e ranking. O servidor conta, entrega e manda os textos prontos. */
public final class TelaColecoes extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "colecoes"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> {
            try {
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaColecoes x ? x : null;
                switch (j.get("t").getAsString()) {
                    case "lista" -> { if (t != null) t.ler(j); else if (j.has("abre")) mc.gui.setScreen(new TelaColecoes(j)); }
                    case "top" -> { if (t != null) t.tops.put(j.get("i").getAsString(), j); }
                    default -> { }
                }
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("As coleções não puderam ser lidas", e); }
        });
    }
    private static void enviar(String s) { if (ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); }

    private record Planeta(String id, String nome, String texto, int cor, List<List<String>> premios) { }
    /** estado: 0 não alcançado, 1 alcançado com algo a receber, 2 recebido. */
    private record Colecao(String id, Planeta planeta, String nome, String icone, String tipo, String como, long valor, int marco, long[] metas, int[] estado, String busca) {
        boolean completa() { return marco >= metas.length; }
        long de() { return marco == 0 ? 0 : metas[marco - 1]; }
        float parte() { return completa() ? 1 : Math.clamp((valor - de()) / (float) (metas[marco] - de()), 0, 1); }
        boolean falta() { for (int e : estado) if (e == 1) return true; return false; }
    }
    private final List<Planeta> planetas = new ArrayList<>();
    private final List<Colecao> todas = new ArrayList<>();
    private final Map<String, JsonObject> tops = new HashMap<>();
    private final Map<String, Integer> alturas = new HashMap<>();
    private List<Colecao> lista = List.of();
    private final Rolagem esquerda = new Rolagem(), direita = new Rolagem();
    private String planeta = "", sel = ""; private boolean ranking, geral;

    private TelaColecoes(JsonObject j) { super(Component.literal("Coleções")); ler(j); }

    private void ler(JsonObject j) {
        var antes = new HashMap<String, Integer>(); for (var c : todas) antes.put(c.id, c.marco);
        planetas.clear(); todas.clear(); var por = new HashMap<String, Planeta>(); boolean subiu = false;
        for (var e : j.getAsJsonArray("pl")) {
            var o = e.getAsJsonObject(); var pr = new ArrayList<List<String>>(); for (var x : o.getAsJsonArray("pr")) pr.add(textos(x.getAsJsonArray()));
            var p = new Planeta(s(o, "i"), s(o, "n"), s(o, "f"), 0xff000000 | o.get("c").getAsInt(), pr); planetas.add(p); por.put(p.id, p);
        }
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); var p = por.get(s(o, "p")); var r = o.getAsJsonArray("r"); var st = o.getAsJsonArray("e"); var metas = new long[r.size()]; var es = new int[r.size()];
            for (int i = 0; i < metas.length; i++) { metas[i] = r.get(i).getAsLong(); es[i] = st.get(i).getAsInt(); }
            var c = new Colecao(s(o, "i"), p, s(o, "n"), s(o, "ic"), s(o, "g"), s(o, "como"), o.get("v").getAsLong(), o.get("m").getAsInt(), metas, es, normal(s(o, "n") + " " + p.nome + " " + s(o, "g") + " " + s(o, "como")));
            subiu |= c.marco > antes.getOrDefault(c.id, c.marco); todas.add(c);
        }
        if (j.has("abre")) {
            busca.setLength(0); tops.clear(); ranking = j.has("top"); geral = !j.has("foco"); sel = s(j, "foco"); esquerda.zerar(); direita.zerar();
            planeta = j.has("planeta") ? s(j, "planeta") : planetas.isEmpty() ? "" : planetas.getFirst().id;
            for (var c : todas) if (c.id.equals(sel)) planeta = c.planeta.id;
        }
        filtrar(); if (subiu) Sons.tocar("conclui"); if (j.has("abre") && ranking) pedirTop();
    }
    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private static List<String> textos(JsonArray a) { var r = new ArrayList<String>(); for (var e : a) r.add(e.getAsString()); return r; }
    private static String numero(long n) { return String.format(Locale.of("pt", "BR"), "%,d", n); }
    private Colecao atual() { for (var c : lista) if (c.id.equals(sel)) return c; return null; }

    /** Com busca, a lista passa por todos os planetas. */
    private void filtrar() {
        String q = normal(busca.toString());
        lista = todas.stream().filter(c -> q.isEmpty() ? c.planeta.id.equals(planeta) : nota(normal(c.nome), c.busca, q) >= 0).toList();
        if (lista.isEmpty() && !q.isEmpty()) lista = todas.stream().filter(c -> quase(c.busca, q)).toList();
        if (!lista.isEmpty() && atual() == null) escolher(lista.getFirst());
    }
    private void escolher(Colecao c) { if (c.id.equals(sel)) return; sel = c.id; direita.zerar(); if (ranking && !geral) pedirTop(); }
    private void irPara(Planeta p) { busca.setLength(0); if (!p.id.equals(planeta)) esquerda.zerar(); planeta = p.id; filtrar(); }
    private void trocarAba(boolean r) { if (r == ranking) return; ranking = r; direita.zerar(); if (r) pedirTop(); }
    private void trocarGeral(boolean g) { if (g == geral) return; geral = g; direita.zerar(); pedirTop(); }
    private void pedirTop() { enviar("top " + (geral ? "" : sel)); }

    @Override void digitou() { esquerda.zerar(); filtrar(); }
    @Override String vazio() { return "Buscar coleção"; }
    @Override public void removed() { enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        int tem = 0, total = 0; for (var c : todas) { tem += c.marco; total += c.metas.length; }
        String v = pw >= 360 ? "Marcos " + numero(tem) + " de " + numero(total) : numero(tem); int w = font.width(v) + 14;
        MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, v, dir - w + 7, py + 14, MARFIM, false);
        if (sob(dir - w, py + 9, w, 17)) dica = "Marcos alcançados: " + numero(tem) + " de " + numero(total) + "\nSoma de todos os planetas.";
        return dir - w - 5;
    }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, l = pw - 20; planetas(g, x, y, l); y += 23;
        int h = py + ph - 10 - y, le = Math.clamp(pw * 36 / 100, 106, 196), xd = x + le + 5, ld = l - le - 5, yl = y;
        coluna(g, esquerda, x, y, le, h, ini -> cartoes(g, x, ini, le - 4));
        int m = (ld - 2) / 2;
        botao(g, xd, y, m, 18, "Marcos", ranking ? COMUM : SELECIONADO, ranking ? NEVOA : OURO, () -> trocarAba(false)); botao(g, xd + m + 2, y, ld - m - 2, 18, "Ranking", ranking ? SELECIONADO : COMUM, ranking ? OURO : NEVOA, () -> trocarAba(true));
        int yd = yl + 21, hd = h - 21; MapaMissoes.moldura(g, "caixa", xd, yd, ld, hd, 6); var c = atual();
        if (c == null) texto(g, todas.isEmpty() ? "Nenhuma coleção aberta no momento." : "Nada encontrado.", xd + 9, yd + 10, ld - 18, NEVOA);
        else if (ranking) ranking(g, c, xd + 9, yd + 8, ld - 18, hd - 15);
        else ficha(g, c, xd + 9, yd + 8, ld - 18, hd - 15);
    }
    /** Uma aba por planeta. Sem largura para o nome, fica o ícone e o nome aparece na dica. */
    private void planetas(GuiGraphicsExtractor g, int x, int y, int w) {
        int n = planetas.size(); if (n == 0) return; boolean buscando = !busca.isEmpty();
        for (int i = 0; i < n; i++) {
            var p = planetas.get(i); int a = x + (w + 2) * i / n, b = x + (w + 2) * (i + 1) / n - 2, l = b - a; boolean s = !buscando && p.id.equals(planeta), e = sob(a, y, l, 20), nome = l >= 23 + font.width(p.nome);
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", a, y, l, 20, 5); int c = nome ? 19 + font.width(p.nome) : 16, ix = a + (l - c) / 2;
            MapaMissoes.sprite(g, MapaMissoes.arte(p.id), 96, ix + 8, y + 10, 8, s || e ? -1 : 0xffb0bcc0); if (nome) g.text(font, p.nome, ix + 19, y + 6, s ? p.cor : e ? -1 : NEVOA, false);
            if (e) { int t = 0, m = 0; for (var q : todas) if (q.planeta == p) { t += q.marco; m += q.metas.length; } dica = p.nome + "\n" + p.texto + "\nMarcos: " + t + " de " + m; }
            zona(a, y, l, 20, () -> irPara(p));
        }
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        int ini = y; String grupo = null; boolean buscando = !busca.isEmpty();
        for (var c : lista) {
            String novo = buscando ? c.planeta.nome : c.tipo;
            if (!novo.equals(grupo)) { grupo = novo; escrever(g, grupo.toUpperCase(Locale.ROOT), x + 2, y + 3, w - 2, CIANO); y += 14; }
            alturas.put(c.id, y - ini); boolean s = c.id.equals(sel), e = sob(x, y, w, 27); int cor = c.planeta.cor;
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 27, 5); g.item(figura(c.icone), x + 5, y + 5);
            int tx = x + 25, l = w - 31; String n = "" + c.marco; int nw = font.width(n);
            escrever(g, c.nome, tx, y + 5, l - nw - 4, c.marco > 0 || c.valor > 0 ? cor : NEVOA); g.text(font, n, tx + l - nw, y + 5, c.falta() ? OURO : c.completa() ? MENTA : MARFIM, false);
            g.fill(tx, y + 18, tx + l, y + 21, 0xff03090c); g.fill(tx, y + 18, tx + Math.round(l * c.parte()), y + 21, c.completa() ? MENTA : cor);
            if (e && font.width(c.nome) > l - nw - 4) dica = c.nome;
            zona(x, y, w, 27, () -> escolher(c)); y += 28;
        }
        return y;
    }

    // ---- Marcos ----------------------------------------------------------------

    /** Bloquinhos como os das outras telas. Vazio só no zero e cheio só no fim. */
    private void barra(GuiGraphicsExtractor g, int x, int y, int w, float p, int cor) {
        int n = w / 5, c = Math.round(n * p); if (p > 0) c = Math.max(1, c); if (p < 1) c = Math.min(n - 1, c);
        for (int i = 0; i < n; i++) g.fill(x + i * 5, y, x + i * 5 + 4, y + 5, i < c ? i % 2 == 0 ? cor : 0xff000000 | MapaMissoes.misturar(cor & 0xffffff, 0, .2f) : 0xff12302f);
    }
    private void ficha(GuiGraphicsExtractor g, Colecao c, int x, int y, int w, int h) {
        int cor = c.planeta.cor, total = c.metas.length;
        MapaMissoes.sprite(g, MapaMissoes.BRILHO, x + 9, y + 9, 15, MapaMissoes.alfa(cor, .45f)); g.item(figura(c.icone), x + 1, y + 1);
        escrever(g, c.nome, x + 24, y, w - 24, cor); escrever(g, c.completa() ? "Completa" : "Marco " + c.marco + " de " + total, x + 24, y + 10, w - 24, c.completa() ? MENTA : NEVOA);
        g.fill(x, y + 21, x + w, y + 22, 0xff1c5b55); int topo = y + 25;
        coluna(g, direita, x, topo, w + 4, y + h - topo, ini -> {
            int ly = texto(g, c.como, x, ini, w, MARFIM) + 4;
            barra(g, x, ly, w, c.parte(), c.completa() ? MENTA : cor); ly += 8;
            ly = texto(g, c.completa() ? "Você juntou " + numero(c.valor) + "." : numero(c.valor) + " de " + numero(c.metas[c.marco]) + " para o marco " + (c.marco + 1), x, ly, w, NEVOA) + 2;
            if (c.falta()) ly = texto(g, "Falta entregar parte de um prêmio. Abra espaço no inventário. Ele chega em até um minuto.", x, ly + 2, w, OURO) + 2;
            // O que interessa agora vem primeiro. O que já foi recebido fica no fim.
            for (int grupo = 0; grupo < 3; grupo++) {
                boolean titulo = false;
                for (int i = 0; i < total; i++) {
                    int e = c.estado[i]; if (grupo != (e == 1 ? 0 : e == 0 ? 1 : 2)) continue;
                    if (!titulo) { titulo = true; ly = texto(g, grupo == 0 ? "A RECEBER" : grupo == 1 ? "PRÓXIMOS MARCOS" : "JÁ RECEBIDOS", x, ly + 4, w, CIANO) + 2; }
                    int tom = e == 2 ? MENTA : e == 1 || i == c.marco ? OURO : MARFIM; String st = numero(c.metas[i]); int sw = font.width(st);
                    escrever(g, "Marco " + (i + 1), x, ly, w - sw - 4, tom); g.text(font, st, x + w - 2 - sw, ly, tom, false);
                    String ganha = String.join(", ", i < c.planeta.premios.size() ? c.planeta.premios.get(i) : List.of());
                    String chave = ganha.contains("Chave comum") ? "comum" : ganha.contains("Chave rara") ? "rara" : ganha.contains("Chave épica") ? "epica" : "";
                    int desvio = chave.isEmpty() ? 6 : 23, alto = ly + 11; if (desvio == 23) g.item(figura("galaxico_capsulas:chave_" + chave), x + 4, alto - 1);
                    ly = Math.max(desvio == 23 ? alto + 16 : 0, texto(g, ganha, x + desvio, alto, w - desvio - 2, e == 2 ? APAGADO : NEVOA)) + 4;
                }
            }
            return ly;
        });
    }

    // ---- Ranking ---------------------------------------------------------------

    private void ranking(GuiGraphicsExtractor g, Colecao c, int x, int y, int w, int h) {
        int m = (w - 2) / 2;
        botao(g, x, y, m, 16, "Geral", geral ? SELECIONADO : COMUM, geral ? OURO : NEVOA, () -> trocarGeral(true)); botao(g, x + m + 2, y, w - m - 2, 16, c.nome, geral ? COMUM : SELECIONADO, geral ? NEVOA : OURO, () -> trocarGeral(false));
        var j = tops.get(geral ? "" : c.id); int topo = y + 21;
        coluna(g, direita, x, topo, w + 4, y + h - topo, ini -> {
            int ly = texto(g, geral ? "Marcos somados de todos os planetas." : "Quem mais juntou: " + c.planeta.nome + ", " + c.nome + ".", x, ini, w, CIANO) + 3;
            if (j == null) return texto(g, "Carregando.", x, ly, w, NEVOA);
            var l = j.getAsJsonArray("l"); if (l.isEmpty()) return texto(g, "Ninguém apareceu aqui ainda.", x, ly, w, NEVOA);
            for (var e : l) {
                var o = e.getAsJsonObject(); int p = o.get("p").getAsInt(); boolean eu = o.get("eu").getAsBoolean(); String v = numero(o.get("v").getAsLong()); int vw = font.width(v);
                if (eu) g.fill(x - 2, ly - 1, x + w, ly + 11, 0x3078f5b1);
                String q = p + "."; g.text(font, q, x + 14 - font.width(q), ly + 1, p <= 3 ? OURO : NEVOA, false); escrever(g, o.get("n").getAsString(), x + 19, ly + 1, w - 25 - vw, eu ? MENTA : MARFIM); g.text(font, v, x + w - 2 - vw, ly + 1, eu ? MENTA : NEVOA, false); ly += 13;
            }
            int p = j.get("p").getAsInt();
            if (p > l.size()) ly = texto(g, "Você está em " + numero(p) + "º, com " + numero(j.get("v").getAsLong()) + ".", x, ly + 4, w, MENTA);
            else if (p == 0) ly = texto(g, "Você ainda não aparece aqui. O ranking é refeito de tempos em tempos.", x, ly + 4, w, NEVOA);
            return ly;
        });
    }

    // ---- Teclado ---------------------------------------------------------------

    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == InputConstants.KEY_ESCAPE && ranking) { trocarAba(false); Sons.tocar("toque"); return true; }
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) && !lista.isEmpty()) {
            int i = 0; for (int n = 0; n < lista.size(); n++) if (lista.get(n).id.equals(sel)) i = n;
            i = Math.floorMod(i + (k == InputConstants.KEY_DOWN ? 1 : -1), lista.size()); escolher(lista.get(i)); mostrar(esquerda, i == 0 ? 0 : alturas.getOrDefault(sel, 0), 28); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_LEFT || k == InputConstants.KEY_RIGHT) {
            if (ranking) trocarGeral(k == InputConstants.KEY_LEFT);
            else if (!planetas.isEmpty()) { int i = 0; for (int n = 0; n < planetas.size(); n++) if (planetas.get(n).id.equals(planeta)) i = n; irPara(planetas.get(Math.floorMod(i + (k == InputConstants.KEY_RIGHT ? 1 : -1), planetas.size()))); }
            Sons.tocar("aba"); return true;
        }
        if (k == InputConstants.KEY_TAB) { trocarAba(!ranking); Sons.tocar("aba"); return true; }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { direita.alvo = Math.clamp(direita.alvo + (k == InputConstants.KEY_PAGEDOWN ? 60 : -60), 0, direita.max); return true; }
        return super.keyPressed(e);
    }
}
