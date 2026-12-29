package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** O /help. O servidor manda só os comandos que o cargo de quem abriu pode executar naquele momento. */
public final class TelaAjuda extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "ajuda"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> {
            try { Minecraft.getInstance().gui.setScreen(new TelaAjuda(abrir(d.bruto))); }
            catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("A ajuda não pôde ser lida", e); }
        });
    }

    private record Categoria(String nome, String icone, String resumo, boolean equipe) { }
    private record Comando(int cat, String uso, String descricao, String tecla, String alias, boolean executa, int inicio, String busca) {
        String comeco() { int i = uso.length(); for (char c : new char[] {'<', '['}) { int k = uso.indexOf(c); if (k > 0) i = Math.min(i, k); } return uso.substring(0, i).stripTrailing(); }
        boolean completa() { return comeco().length() < uso.length(); }
    }
    private final List<Categoria> categorias = new ArrayList<>();
    private final List<Comando> comandos = new ArrayList<>();
    private List<Comando> lista = List.of();
    private final Rolagem esquerda = new Rolagem(), meio = new Rolagem(), direita = new Rolagem();
    private int cat = 0, sel;

    private TelaAjuda(JsonObject j) {
        super(Component.translatable("galaxico.ajuda.titulo"));
        for (var e : j.getAsJsonArray("categorias")) { var o = e.getAsJsonObject(); categorias.add(new Categoria(o.get("nome").getAsString(), o.get("icone").getAsString(), o.get("resumo").getAsString(), o.get("equipe").getAsBoolean())); }
        for (var e : j.getAsJsonArray("comandos")) { var o = e.getAsJsonObject(); comandos.add(new Comando(o.get("c").getAsInt(), o.get("uso").getAsString(), o.get("d").getAsString(),
            o.has("t") ? o.get("t").getAsString() : "", o.has("a") ? o.get("a").getAsString() : "", o.has("x"), o.has("i") ? o.get("i").getAsInt() : -1, o.get("b").getAsString())); }
        busca.append(j.get("busca").getAsString()); filtrar();
    }
    private static String t(String k, Object... a) { return I18n.get("galaxico.ajuda." + k, a); }

    /** Escrevendo na busca, o resultado vem de todas as categorias. */
    private void filtrar() {
        String q = normal(busca.toString()); sel = 0; meio.zerar(); direita.zerar();
        if (q.isEmpty()) { lista = cat == 0 ? comandos.stream().filter(TelaAjuda::noComeco).sorted(Comparator.comparingInt(c -> c.inicio < 0 ? 99 : c.inicio)).toList() : comandos.stream().filter(c -> c.cat == cat).toList(); return; }
        var nota = new HashMap<Comando, Integer>(); for (var c : comandos) { int n = nota(normal(c.uso), c.busca, q); if (n >= 0) nota.put(c, n); }
        if (nota.isEmpty()) for (var c : comandos) if (quase(c.busca, q)) nota.put(c, quase(normal(c.uso), q) ? 4 : 5);
        lista = comandos.stream().filter(nota::containsKey).sorted(Comparator.comparingInt((Comando c) -> nota.get(c)).thenComparing(c -> categorias.get(c.cat).equipe)).toList();
    }
    /** Começar reúne o essencial; na busca, cada comando conta só na própria categoria. */
    private static boolean noComeco(Comando c) { return c.cat == 0 || c.inicio >= 0; }
    @Override void digitou() { filtrar(); }
    @Override String vazio() { return t("buscar"); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) { return dir; }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11; boolean largo = pw >= 400;
        int le = largo ? Math.clamp(pw * 25 / 100, 108, 138) : 26, ld = Math.clamp(pw * 35 / 100, 118, 200), lm = pw - 20 - le - ld - 10;
        coluna(g, esquerda, x, y, le, h, ini -> trilho(g, x, ini, le - 4, largo));
        int xm = x + le + 5, xd = xm + lm + 5;
        coluna(g, meio, xm, y, lm, h, ini -> cartoes(g, xm, ini, lm - 4));
        MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6);
        if (!lista.isEmpty()) ficha(g, lista.get(Math.clamp(sel, 0, lista.size() - 1)), xd + 9, y + 9, ld - 18, h - 18);
        else texto(g, t("nada"), xd + 9, y + 10, ld - 18, NEVOA);
    }
    private int trilho(GuiGraphicsExtractor g, int x, int y, int w, boolean largo) {
        boolean buscando = !busca.isEmpty(), equipe = false;
        for (int i = 0; i < categorias.size(); i++) {
            var c = categorias.get(i); int n = i;
            if (c.equipe && !equipe) { equipe = true; if (largo) { g.text(font, t("equipe"), x + 2, y + 4, OURO, false); y += 15; } else { g.fill(x + 3, y + 1, x + w - 3, y + 2, OURO); y += 5; } }
            boolean s = !buscando && i == cat, e = sob(x, y, w, 20);
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 20, 5); g.item(figura(c.icone), x + 3, y + 2);
            long total = comandos.stream().filter(k -> buscando ? k.cat == n && lista.contains(k) : n == 0 ? noComeco(k) : k.cat == n).count();
            if (largo) { String q = "" + total; int qw = font.width(q); escrever(g, c.nome, x + 22, y + 6, w - 28 - qw, s ? MARFIM : e ? -1 : buscando && total == 0 ? APAGADO : NEVOA); g.text(font, q, x + w - 5 - qw, y + 6, total == 0 ? APAGADO : MENTA, false); }
            if (e) dica = c.nome + "\n" + c.resumo;
            zona(x, y, w, 20, () -> { cat = n; busca.setLength(0); filtrar(); }); y += 21;
        }
        return y;
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        g.text(font, cabe(busca.isEmpty() ? categorias.isEmpty() ? "" : categorias.get(cat).resumo : lista.size() == 1 ? t("achou1") : t("achou", lista.size()), w), x + 2, y + 2, CIANO, false); y += 14;
        for (int i = 0; i < lista.size(); i++, y += 27) {
            if (y > py + ph || y + 27 < py) continue;
            var c = lista.get(i); int n = i; boolean s = i == sel, e = sob(x, y, w, 26);
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 26, 5);
            uso(g, c, x + 6, y + 5, w - 12, s || e); escrever(g, c.descricao, x + 6, y + 15, w - 12, s ? NEVOA : APAGADO);
            zona(x, y, w, 26, () -> { sel = n; direita.zerar(); });
        }
        return y;
    }
    /** Comando em dourado, o que a pessoa completa em ciano. */
    private void uso(GuiGraphicsExtractor g, Comando c, int x, int y, int w, boolean forte) {
        String a = cabe(c.comeco(), w); g.text(font, a, x, y, forte ? OURO : MARFIM, false);
        int aw = font.width(a) + 4; if (c.completa() && w - aw > 12) escrever(g, c.uso.substring(c.comeco().length()).strip(), x + aw, y, w - aw, CIANO);
    }
    private void ficha(GuiGraphicsExtractor g, Comando c, int x, int y, int w, int h) {
        int base = y + h - (c.executa ? 39 : 19);
        coluna(g, direita, x, y, w + 4, base - y - 4, ini -> {
            int ly = ini; var k = categorias.get(c.cat);
            g.item(figura(k.icone), x, ly); escrever(g, k.nome, x + 20, ly + 5, w - 20, CIANO); ly += 21;
            ly = texto(g, c.uso, x, ly, w, OURO) + 4;
            ly = texto(g, c.descricao, x, ly, w, MARFIM) + 5;
            if (c.uso.contains("<")) ly = texto(g, t("obrigatorio"), x, ly, w, NEVOA) + 2;
            if (c.uso.contains("[")) ly = texto(g, t("opcional"), x, ly, w, NEVOA) + 2;
            if (!c.tecla.isEmpty()) { g.text(font, t("atalho"), x, ly + 3, MENTA, false); ly = texto(g, c.tecla, x, ly + 14, w, NEVOA) + 2; }
            if (!c.alias.isEmpty()) { g.text(font, t("tambem"), x, ly + 3, MENTA, false); ly = texto(g, c.alias, x, ly + 14, w, NEVOA) + 2; }
            return ly;
        });
        if (c.executa) { botao(g, x, base, w, 18, t("executar"), CHEIO, MENTA, () -> usar(c)); base += 21; }
        botao(g, x, base, w, 18, t("escrever"), c.executa ? COMUM : CHEIO, MARFIM, () -> chat(c));
    }
    private void usar(Comando c) { String s = c.comeco().substring(1); var con = minecraft.player.connection; onClose(); con.sendCommand(s); }
    private void chat(Comando c) { minecraft.gui.setScreen(new ChatScreen(c.comeco() + (c.completa() ? " " : ""), false)); }

    @Override public boolean keyPressed(KeyEvent e) {
        int n = lista.size();
        if (n > 0 && (e.key() == InputConstants.KEY_DOWN || e.key() == InputConstants.KEY_UP)) {
            sel = Math.floorMod(sel + (e.key() == InputConstants.KEY_DOWN ? 1 : -1), n); direita.zerar(); mostrar(meio, sel == 0 ? 0 : 14 + sel * 27, 27); Sons.foco(); return true;
        }
        if (e.key() == InputConstants.KEY_TAB && !categorias.isEmpty()) { busca.setLength(0); cat = Math.floorMod(cat + (e.hasShiftDown() ? -1 : 1), categorias.size()); filtrar(); Sons.tocar("aba"); return true; }
        if (n > 0 && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER)) { var c = lista.get(sel); if (c.executa) usar(c); else chat(c); return true; }
        return super.keyPressed(e);
    }
}
