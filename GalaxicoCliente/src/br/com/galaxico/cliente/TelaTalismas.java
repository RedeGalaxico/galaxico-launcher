package br.com.galaxico.cliente;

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

/** Árvore, bolsa e Bancada de Talismãs dos talismãs. O servidor confere e faz tudo; aqui só se desenha e se pede. */
public final class TelaTalismas extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "talismas"));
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
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaTalismas x ? x : null;
                switch (j.get("t").getAsString()) {
                    case "lista" -> { if (t != null && t.mesa == j.get("mesa").getAsBoolean()) t.ler(j); else if (j.has("abre")) mc.gui.setScreen(new TelaTalismas(j)); }
                    case "aviso" -> { if (t != null) t.avisar(j.get("m").getAsString(), j.get("ok").getAsBoolean()); }
                    default -> { }
                }
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("Os talismãs não puderam ser lidos", e); }
        });
    }
    private static void enviar(String s) { if (ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); }

    static final String[] ROMANO = {"", "I", "II", "III"}; static final int[] PEDE = {0, 0, 8, 4}, CUSTO = {0, 0, 5, 15};
    private record Chefe(String nome, String estado, boolean feito) { }
    private record Linha(String id, String nome, String planeta, String planetaNome, int cor, String resumo, String regra, boolean ativo, String[] efeito, int[] bolsa, int[] solto, List<Chefe> chefes, int recarga, String busca) {
        int maior() { for (int n = 3; n > 0; n--) if (bolsa[n] > 0) return n; return 0; }
        int tem(int n) { return bolsa[n] + solto[n]; }
        String modelo(int n) { return "galaxico_talismas:talisma_" + id + "_" + n; }
    }
    private final List<Linha> todas = new ArrayList<>(); private List<Linha> lista = List.of();
    private final Map<String, Integer> alturas = new HashMap<>(); private final Rolagem esquerda = new Rolagem(), direita = new Rolagem();
    private final boolean mesa; private String sel = "", aviso = ""; private boolean avisoBom; private long avisoAte, lido, pediu;
    private int marca, xp, max, antigos, contratos, nivel = 1; private boolean esperando;

    private TelaTalismas(JsonObject j) { super(Component.literal(j.get("mesa").getAsBoolean() ? "Bancada de Talismãs" : "Talismãs")); mesa = j.get("mesa").getAsBoolean(); ler(j); }

    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private void ler(JsonObject j) {
        marca = j.get("k").getAsInt(); xp = j.get("xp").getAsInt(); max = j.get("max").getAsInt(); antigos = j.get("ant").getAsInt(); contratos = j.get("contr").getAsInt(); lido = System.currentTimeMillis(); esperando = false; todas.clear();
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); var ef = new String[4]; var q = new int[4]; var so = new int[4]; for (int n = 1; n < 4; n++) { ef[n] = o.getAsJsonArray("ef").get(n - 1).getAsString(); q[n] = o.getAsJsonArray("q").get(n - 1).getAsInt(); so[n] = o.getAsJsonArray("s").get(n - 1).getAsInt(); }
            var ch = new ArrayList<Chefe>(); for (var x : o.getAsJsonArray("ch")) { var c = x.getAsJsonObject(); ch.add(new Chefe(s(c, "n"), s(c, "e"), c.get("f").getAsBoolean())); }
            todas.add(new Linha(s(o, "i"), s(o, "n"), s(o, "p"), s(o, "pn"), 0xff000000 | o.get("c").getAsInt(), s(o, "r"), s(o, "g"), o.get("a").getAsBoolean(), ef, q, so, ch, o.has("rec") ? o.get("rec").getAsInt() : 0, normal(s(o, "n") + " " + s(o, "pn") + " " + s(o, "r") + " " + String.join(" ", ch.stream().map(Chefe::nome).toList()))));
        }
        if (j.has("abre")) {
            busca.setLength(0); esquerda.zerar(); direita.zerar(); sel = s(j, "foco");
            // Na mesa, começa pela primeira união que já dá para fazer.
            if (sel.isEmpty() && mesa) for (var l : todas) for (int n = 2; n < 4 && sel.isEmpty(); n++) if (l.tem(n - 1) >= PEDE[n]) { sel = l.id; nivel = n; }
        }
        filtrar(); if (j.has("abre") && nivel == 1 && atual() != null) nivel = mesa ? 2 : Math.max(1, atual().maior());
    }
    private void avisar(String m, boolean bom) { aviso = m; avisoBom = bom; avisoAte = System.currentTimeMillis() + 5000; if (!bom || !m.startsWith("Você uniu")) Sons.tocar(bom ? "conclui" : "negado"); // a união tem som próprio na mesa
        esperando = false; }
    private Linha atual() { for (var l : lista) if (l.id.equals(sel)) return l; return null; }
    private void filtrar() {
        String q = normal(busca.toString()); lista = todas.stream().filter(l -> nota(normal(l.nome), l.busca, q) >= 0).toList();
        if (lista.isEmpty() && !q.isEmpty()) lista = todas.stream().filter(l -> quase(l.busca, q)).toList();
        if (!lista.isEmpty() && atual() == null) sel = lista.getFirst().id;
    }
    private void escolher(Linha l) { if (l.id.equals(sel)) return; sel = l.id; nivel = mesa ? l.tem(2) >= PEDE[3] ? 3 : 2 : Math.max(1, l.maior()); direita.zerar(); }
    /** Um pedido por vez, sempre com a marca da última lista: clique repetido não vale duas vezes. */
    private void pedir(String o, String resto) { if (esperando && System.currentTimeMillis() - pediu < 2000) return; esperando = true; pediu = System.currentTimeMillis(); enviar((o + " " + marca + " " + resto).strip()); }
    private void podeUnir(Linha l) { if (mesa && nivel > 1 && l.tem(nivel - 1) >= PEDE[nivel] && xp >= CUSTO[nivel]) pedir("unir", l.id + " " + nivel); }

    @Override void digitou() { esquerda.zerar(); filtrar(); }
    @Override String vazio() { return "Buscar talismã"; }
    @Override public void removed() { enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        int n = 0; for (var l : todas) if (l.ativo) n++; String v = pw >= 400 ? "Ativos " + n + " de " + max + "  Nível " + xp : n + "/" + max + "  Nv " + xp; int w = font.width(v) + 14;
        MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, v, dir - w + 7, py + 14, MARFIM, false);
        if (sob(dir - w, py + 9, w, 17)) dica = "Ativos: " + n + " de " + max + "\nSeus níveis de experiência: " + xp + ".\nContratos nesta semana: " + Math.min(6, contratos) + " de 6.";
        return dir - w - 5;
    }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, l = pw - 20, h = py + ph - 10 - y, le = Math.clamp(pw * 36 / 100, 106, 196), xd = x + le + 5, ld = l - le - 5;
        int solto = 0; for (var t : todas) for (int n = 1; n < 4; n++) solto += t.solto[n]; int baixo = solto > 0 || antigos > 0 ? 21 : 0;
        coluna(g, esquerda, x, y, le, h - baixo, ini -> cartoes(g, x, ini, le - 4));
        if (solto > 0) botao(g, x, y + h - 18, le - 4, 18, "Guardar " + solto + " na bolsa", CHEIO, MARFIM, () -> pedir("guardar", ""));
        else if (antigos > 0) { botao(g, x, y + h - 18, le - 4, 18, "Trocar antigos", COMUM, OURO, () -> pedir("antigos", "")); if (sob(x, y + h - 18, le - 4, 18)) dica = "Trocar antigos\nOs talismãs de antes não funcionam mais. Cada um vira experiência."; }
        MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6); var c = atual(); if (c == null) { texto(g, "Nada encontrado.", xd + 9, y + 10, ld - 18, NEVOA); return; }
        ficha(g, c, xd + 9, y + 8, ld - 18, h - 15);
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        int ini = y;
        for (var l : lista) {
            alturas.put(l.id, y - ini); boolean s = l.id.equals(sel), e = sob(x, y, w, 27); int m = l.maior();
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 27, 5); g.item(figura(l.modelo(Math.max(1, m))), x + 5, y + 5);
            int tx = x + 25, q = w - 31; String n = l.nome.replaceFirst("^Talismã d[aoe] ", "");
            if (l.ativo) { MapaMissoes.sprite(g, MapaMissoes.BRILHO, tx + q - 3, y + 9, 6, MapaMissoes.alfa(MENTA, .8f)); g.fill(tx + q - 5, y + 7, tx + q - 1, y + 11, MENTA); }
            escrever(g, n, tx, y + 5, q - 9, m > 0 ? l.cor : NEVOA);
            boolean da = false; for (int k = 2; k < 4; k++) da |= l.tem(k - 1) >= PEDE[k];
            escrever(g, da ? "Dá para unir" : m == 0 ? l.planetaNome : (l.ativo ? "Ativo, nível " : "Nível ") + ROMANO[m], tx, y + 15, q, da ? OURO : l.ativo ? MENTA : APAGADO);
            if (e) dica = l.nome + "\n" + l.resumo + ".\n" + l.planetaNome;
            zona(x, y, w, 27, () -> escolher(l)); y += 28;
        }
        return y;
    }

    // ---- Árvore da linha -------------------------------------------------------

    private void ficha(GuiGraphicsExtractor g, Linha l, int x, int y, int w, int h) {
        escrever(g, l.nome, x, y, w, l.cor); MapaMissoes.sprite(g, MapaMissoes.arte(l.planeta), 96, x + 5, y + 15, 5, -1); escrever(g, l.planetaNome + ", " + l.resumo.substring(0, 1).toLowerCase(Locale.ROOT) + l.resumo.substring(1), x + 13, y + 11, w - 13, NEVOA);
        int liga = Math.clamp(w / 7, 18, 34), nw = (w - 2 * liga) / 3, ny = y + 24, nh = 47;
        for (int n = 1; n < 4; n++) {
            int a = x + (n - 1) * (nw + liga), k = n; boolean tem = l.bolsa[n] > 0, s = n == nivel, e = sob(a, ny, nw, nh), vale = l.ativo && l.maior() == n;
            if (n > 1) {
                boolean da = l.tem(n - 1) >= PEDE[n]; int cor = tem || l.maior() > n ? l.cor : da ? OURO : 0xff35505a, ly = ny + 22; g.fill(a - liga + 1, ly, a - 1, ly + 2, cor); for (int i = 0; i < 3; i++) g.fill(a - 2 - i, ly - i, a - 1 - i, ly + 2 + i, cor);
                String f = PEDE[n] + "x"; g.text(font, f, a - liga + (liga - font.width(f)) / 2, ly - 11, da ? OURO : NEVOA, false);
            }
            if (vale) MapaMissoes.sprite(g, MapaMissoes.BRILHO, a + nw / 2f, ny + 18, 24, MapaMissoes.alfa(l.cor, .5f));
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", a, ny, nw, nh, 5);
            g.item(figura(l.modelo(n)), a + nw / 2 - 8, ny + 6); if (!tem) g.fill(a + nw / 2 - 9, ny + 5, a + nw / 2 + 9, ny + 23, 0x90091418);
            String t = ROMANO[n]; g.text(font, t, a + (nw - font.width(t)) / 2, ny + 25, s ? OURO : tem ? l.cor : APAGADO, false); String q = vale ? "ativo" : "tem " + l.bolsa[n]; if (font.width(q) > nw - 4) q = "" + l.bolsa[n]; g.text(font, q, a + (nw - font.width(q)) / 2, ny + 35, vale ? MENTA : tem ? MARFIM : APAGADO, false);
            if (e) dica = l.nome + " " + ROMANO[n] + "\n" + l.efeito[n] + "\nNa bolsa: " + l.bolsa[n] + (l.solto[n] > 0 ? ". No inventário: " + l.solto[n] : "") + ".";
            zona(a, ny, nw, nh, () -> { nivel = k; direita.zerar(); });
        }
        int by = y + h - 18, ty = ny + nh + 5; boolean diz = System.currentTimeMillis() < avisoAte;
        coluna(g, direita, x, ty, w + 4, by - 4 - ty, ini -> {
            int ly = ini; if (diz) ly = texto(g, aviso, x, ly, w, avisoBom ? MENTA : PERIGO) + 3;
            ly = texto(g, l.efeito[nivel], x, ly, w, MARFIM); ly = texto(g, l.regra, x, ly + 1, w, NEVOA) + 4;
            int rec = (int) Math.max(0, l.recarga - (System.currentTimeMillis() - lido) / 1000); if (l.recarga > 0) ly = texto(g, rec > 0 ? "Recarregando: " + rec / 60 + " min " + rec % 60 + " s." : "Pronto.", x, ly, w, rec > 0 ? OURO : MENTA) + 4;
            if (nivel > 1) {
                int p = nivel - 1, falta = PEDE[nivel] - l.tem(p); ly = texto(g, "UNIÃO", x, ly, w, CIANO) + 1;
                ly = texto(g, PEDE[nivel] + " de nível " + ROMANO[p] + ": você tem " + l.tem(p) + (falta > 0 ? ", " + (falta == 1 ? "falta 1." : "faltam " + falta + ".") : "."), x, ly, w, falta > 0 ? NEVOA : MENTA);
                ly = texto(g, CUSTO[nivel] + " níveis de experiência: você tem " + xp + ".", x, ly, w, xp < CUSTO[nivel] ? NEVOA : MENTA);
                if (!mesa) ly = texto(g, "Feita na Bancada de Talismãs, que sai da Bancada de Montagem.", x, ly, w, NEVOA); ly += 4;
            }
            ly = texto(g, nivel > 1 ? "DE ONDE VEM O NÍVEL I" : "DE ONDE VEM", x, ly, w, CIANO) + 1;
            for (var c : l.chefes) { ly = texto(g, c.nome, x, ly, w, MARFIM); ly = texto(g, c.estado, x + 6, ly, w - 6, c.feito ? APAGADO : MENTA) + 1; }
            ly = texto(g, "Última missão de lugares e última de fauna em " + l.planetaNome + ", uma vez cada.", x, ly, w, NEVOA) + 1;
            return texto(g, "Seis contratos na semana: " + Math.min(6, contratos) + " de 6. Vem o do planeta em que você entregar o sexto.", x, ly, w, NEVOA) + 2;
        });
        int m = (w - 2) / 2; boolean une = mesa && nivel > 1, da = une && l.tem(nivel - 1) >= PEDE[nivel] && xp >= CUSTO[nivel];
        int ativos = 0; for (var t : todas) if (t.ativo) ativos++; boolean livre = l.ativo || l.maior() > 0 && ativos < max;
        botao(g, x, by, m, 18, l.ativo ? "Desativar" : "Ativar", l.ativo || une ? COMUM : CHEIO, MARFIM, livre ? () -> pedir(l.ativo ? "tirar" : "usar", l.id) : null);
        if (sob(x, by, m, 18) && !livre) dica = l.maior() == 0 ? "Você ainda não tem este talismã." : "Já há três ativos. Desative um primeiro.";
        int bx = x + m + 2, bw = w - m - 2;
        if (une) { botao(g, bx, by, bw, 18, "Unir", CHEIO, MARFIM, da ? () -> podeUnir(l) : null); if (sob(bx, by, bw, 18)) dica = "Unir em " + ROMANO[nivel] + "\n" + PEDE[nivel] + " de nível " + ROMANO[nivel - 1] + " e " + CUSTO[nivel] + " níveis de experiência. Os talismãs do inventário também contam."; }
        else botao(g, bx, by, bw, 18, "Retirar", COMUM, MARFIM, l.bolsa[nivel] > 0 ? () -> pedir("retirar", l.id + " " + nivel) : null);
    }

    // ---- Teclado ---------------------------------------------------------------

    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); var l = atual();
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) && !lista.isEmpty()) {
            int i = 0; for (int n = 0; n < lista.size(); n++) if (lista.get(n).id.equals(sel)) i = n;
            i = Math.floorMod(i + (k == InputConstants.KEY_DOWN ? 1 : -1), lista.size()); escolher(lista.get(i)); mostrar(esquerda, alturas.getOrDefault(sel, 0), 28); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_LEFT || k == InputConstants.KEY_RIGHT) { nivel = Math.clamp(nivel + (k == InputConstants.KEY_RIGHT ? 1 : -1), 1, 3); direita.zerar(); Sons.tocar("aba"); return true; }
        if (k == InputConstants.KEY_RETURN && l != null) {
            Sons.tocar("toque"); if (mesa && nivel > 1) podeUnir(l); else pedir(l.ativo ? "tirar" : "usar", l.id); return true;
        }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { direita.alvo = Math.clamp(direita.alvo + (k == InputConstants.KEY_PAGEDOWN ? 60 : -60), 0, direita.max); return true; }
        return super.keyPressed(e);
    }
}
