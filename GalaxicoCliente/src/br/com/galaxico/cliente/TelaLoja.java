package br.com.galaxico.cliente;

import br.com.galaxico.cliente.itens.Vitrine;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** A loja do servidor. Preço, saldo, limite e espaço são conferidos pelo servidor em cada compra e venda. */
public final class TelaLoja extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "loja"));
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
                var j = abrir(d.bruto); var mc = Minecraft.getInstance();
                if (j.has("itens")) mc.gui.setScreen(new TelaLoja(j)); else if (mc.gui.screen() instanceof TelaLoja t) t.mudou(j);
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("A loja não pôde ser lida", e); }
        });
    }

    private record Categoria(String nome, String icone) { }
    private static final class Item {
        int n, cat, tem, resta, limite; double compra, venda; ItemStack pilha; String nome, busca, trava;
    }
    private static final int NA_MOCHILA = -1, COMPRAR = 0, VENDER = 1;
    private static final DecimalFormat NUMERO = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
    private final List<Categoria> categorias = new ArrayList<>();
    private final List<Item> itens = new ArrayList<>();
    private List<Item> lista = List.of();
    private final Rolagem esquerda = new Rolagem(), meio = new Rolagem(), direita = new Rolagem();
    private double saldo;
    private int aba, cat, colunas = 1, qtd = 1;
    private Item sel;
    private boolean esperando;
    private String aviso = ""; private int avisoCor; private long avisoAte, tudoAte, trocou;

    private TelaLoja(JsonObject j) {
        super(Component.translatable("galaxico.loja.titulo"));
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (var e : j.getAsJsonArray("categorias")) { var o = e.getAsJsonObject(); categorias.add(new Categoria(o.get("nome").getAsString(), o.get("icone").getAsString())); }
        for (var e : j.getAsJsonArray("itens")) {
            var o = e.getAsJsonObject(); var i = new Item(); i.n = itens.size(); i.cat = o.get("c").getAsInt();
            i.compra = o.has("p") ? o.get("p").getAsDouble() : 0; i.venda = o.has("v") ? o.get("v").getAsDouble() : 0; i.limite = o.has("l") ? o.get("l").getAsInt() : 0;
            i.trava = o.has("trava") ? o.get("trava").getAsString() : "";
            i.pilha = o.has("s") ? ItemStack.CODEC.parse(ops, o.get("s")).result().orElse(ItemStack.EMPTY) : figura(o.get("i").getAsString());
            i.nome = i.pilha.getHoverName().getString(); i.busca = normal(i.nome + " " + o.get("b").getAsString() + " " + categorias.get(i.cat).nome); itens.add(i);
        }
        aba = j.get("aba").getAsInt(); cat = aba == VENDER ? NA_MOCHILA : 0; busca.append(j.get("busca").getAsString());
        mudou(j); filtrar(true);
    }
    private void mudou(JsonObject j) {
        esperando = false; saldo = j.get("saldo").getAsDouble();
        var t = j.getAsJsonArray("tem"); var r = j.getAsJsonArray("resta"); for (int k = 0; k < itens.size(); k++) { itens.get(k).tem = t.get(k).getAsInt(); itens.get(k).resta = r.get(k).getAsInt(); }
        if (j.has("erro")) avisar(j.get("erro").getAsString(), PERIGO, "negado");
        else if (j.has("feito")) {
            int n = j.get("n").getAsInt(), q = j.get("qtd").getAsInt(); String f = j.get("feito").getAsString(), v = dinheiro(j.get("valor").getAsDouble());
            avisar(n < 0 ? t("vendeu.tudo", q, v) : t(f, q, itens.get(n).nome, v), MENTA, "conclui"); qtd = 1;
        }
        // Vendendo da mochila, o que acabou sai da lista na hora.
        if (sel != null) filtrar(false);
    }
    private void avisar(String s, int cor, String som) { aviso = s; avisoCor = cor; avisoAte = System.currentTimeMillis() + 6000; Sons.tocar(som); }
    private static String t(String k, Object... a) { return I18n.get("galaxico.loja." + k, a); }
    private static String dinheiro(double v) { return "$ " + NUMERO.format(v); }
    private double preco(Item i) { return aba == COMPRAR ? i.compra : i.venda; }

    private void filtrar(boolean inicio) {
        String q = normal(busca.toString());
        var base = itens.stream().filter(i -> preco(i) > 0 && (!q.isEmpty() || cat == NA_MOCHILA ? cat != NA_MOCHILA || !q.isEmpty() || i.tem > 0 : i.cat == cat)).toList();
        if (!q.isEmpty()) {
            var nota = new HashMap<Item, Integer>(); for (var i : base) { int n = nota(normal(i.nome), i.busca, q); if (n >= 0) nota.put(i, n); }
            if (nota.isEmpty()) for (var i : base) if (quase(i.busca, q)) nota.put(i, quase(normal(i.nome), q) ? 4 : 5);
            base = base.stream().filter(nota::containsKey).sorted(Comparator.comparingInt(nota::get)).toList();
        }
        lista = base; if (inicio) { meio.zerar(); escolher(lista.isEmpty() ? null : lista.getFirst()); } else if (!lista.contains(sel)) escolher(lista.isEmpty() ? null : lista.getFirst());
    }
    private void escolher(Item i) { if (sel != i) { Vitrine.endireitar(); trocou = System.currentTimeMillis(); } sel = i; qtd = 1; direita.zerar(); }
    private void trocarAba(int a) { aba = a; cat = a == VENDER ? NA_MOCHILA : 0; tudoAte = 0; filtrar(true); Sons.tocar("aba"); }
    private int maximo(Item i) {
        if (aba == VENDER) return Math.max(0, Math.min(i.tem, i.resta));
        int cabe = 0, pilha = i.pilha.getMaxStackSize(); var inv = minecraft.player.getInventory();
        for (int k = 0; k < 36; k++) { var s = inv.getItem(k); if (s.isEmpty()) cabe += pilha; else if (ItemStack.isSameItemSameComponents(s, i.pilha)) cabe += Math.max(0, pilha - s.getCount()); }
        return (int) Math.min(cabe, Math.floor(saldo / i.compra + 1e-9));
    }
    private void enviar(String s) {
        if (esperando || !ClientPlayNetworking.canSend(Dados.TIPO)) return;
        esperando = true; ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8)));
    }

    @Override void digitou() { filtrar(true); }
    @Override String vazio() { return t("buscar"); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        String s = dinheiro(saldo); int w = font.width(s) + 14; MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, s, dir - w + 7, py + 14, MENTA, false);
        if (sob(dir - w, py + 9, w, 17)) dica = t("saldo"); return dir - w - 5;
    }
    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11; boolean largo = pw >= 400;
        int le = largo ? Math.clamp(pw * 24 / 100, 104, 130) : 44, ld = Math.clamp(pw * 34 / 100, 116, 180), lm = pw - 20 - le - ld - 10, meia = (le - 6) / 2;
        botao(g, x, y, meia, 18, t(largo ? "comprar" : "c"), aba == COMPRAR ? SELECIONADO : COMUM, aba == COMPRAR ? OURO : NEVOA, () -> trocarAba(COMPRAR));
        botao(g, x + meia + 2, y, meia, 18, t(largo ? "vender" : "v"), aba == VENDER ? SELECIONADO : COMUM, aba == VENDER ? OURO : NEVOA, () -> trocarAba(VENDER));
        int base = y + h - (aba == VENDER ? 21 : 0);
        coluna(g, esquerda, x, y + 21, le, base - y - 21, ini -> trilho(g, x, ini, le - 4, largo));
        if (aba == VENDER) venderTudo(g, x, base + 2, le - 4);
        int xm = x + le + 5, xd = xm + lm + 5;
        coluna(g, meio, xm, y, lm, h, ini -> grade(g, xm, ini, lm - 4, y, h));
        MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6);
        if (sel == null) texto(g, t(!busca.isEmpty() ? "nada" : cat == NA_MOCHILA ? "mochila.vazia" : "nada"), xd + 9, y + 10, ld - 18, NEVOA);
        else ficha(g, sel, xd + 8, y + 8, ld - 16, h - 16);
        if (System.currentTimeMillis() < avisoAte) {
            g.nextStratum(); var ls = font.split(Component.literal(aviso), Math.min(300, pw - 40)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = xm + (lm - l) / 2, ay = y + h - 6 - ls.size() * 10; ax = Math.max(px + 14, ax);
            MapaMissoes.moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 14, 6); for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, avisoCor, false);
        }
    }
    private int trilho(GuiGraphicsExtractor g, int x, int y, int w, boolean largo) {
        for (int i = aba == VENDER ? NA_MOCHILA : 0; i < categorias.size(); i++) {
            int n = i; if (i >= 0 && itens.stream().noneMatch(k -> k.cat == n && preco(k) > 0)) continue;
            String nome = i < 0 ? t("mochila") : categorias.get(i).nome; boolean s = busca.isEmpty() && i == cat, e = sob(x, y, w, 20);
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 20, 5); g.item(figura(i < 0 ? "minecraft:chest" : categorias.get(i).icone), largo ? x + 3 : x + w / 2 - 8, y + 2);
            if (largo) escrever(g, nome, x + 22, y + 6, w - 26, s ? MARFIM : e ? -1 : NEVOA); else if (e) dica = nome;
            zona(x, y, w, 20, () -> { cat = n; busca.setLength(0); tudoAte = 0; filtrar(true); }); y += 21;
        }
        return y;
    }
    /** Vende o que está à vista na lista: a mochila toda ou só a categoria. O primeiro clique mostra o valor, o segundo confirma. */
    private void venderTudo(GuiGraphicsExtractor g, int x, int y, int w) {
        double soma = 0; int n = 0; for (var i : itens) if (i.venda > 0 && (cat == NA_MOCHILA || i.cat == cat)) { int q = Math.min(i.tem, i.resta); n += q; soma += Math.floor(q * i.venda * 100 + 1e-6) / 100; }
        boolean confirma = System.currentTimeMillis() < tudoAte; int k = n;
        botao(g, x, y, w, 18, confirma ? t("confirmar", dinheiro(soma)) : t("vender.tudo"), confirma ? CHEIO : COMUM, OURO, n == 0 || !busca.isEmpty() ? null : () -> { if (confirma) { tudoAte = 0; enviar("t " + cat); } else tudoAte = System.currentTimeMillis() + 6000; });
        if (sob(x, y, w, 18)) dica = k == 0 ? t("mochila.vazia") : t(cat == NA_MOCHILA ? "vender.tudo.fala" : "vender.tudo.cat", k, dinheiro(soma)) + "\n" + t("vender.tudo.aviso");
    }
    private int grade(GuiGraphicsExtractor g, int x, int y, int w, int topo, int h) {
        colunas = Math.max(2, w / 46); int cw = w / colunas, ch = 42;
        for (int k = 0; k < lista.size(); k++) {
            var i = lista.get(k); int cx = x + k % colunas * cw, cy = y + k / colunas * ch; if (cy > topo + h || cy + ch < topo) continue;
            boolean s = i == sel, e = sob(cx, cy, cw - 2, ch - 2), falta = aba == COMPRAR ? !i.trava.isEmpty() || i.compra > saldo : Math.min(i.tem, i.resta) == 0;
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", cx, cy, cw - 2, ch - 2, 5); g.item(i.pilha, cx + (cw - 2) / 2 - 8, cy + 6);
            if (!i.trava.isEmpty() && aba == COMPRAR) MapaMissoes.sprite(g, MapaMissoes.arte("cadeado"), 8, cx + cw - 9, cy + 7, 4, OURO);
            if (aba == VENDER && i.tem > 0) { String q = i.tem > 999 ? "999+" : "" + i.tem; g.text(font, q, cx + cw - 6 - font.width(q), cy + 4, MARFIM, true); }
            String p = NUMERO.format(preco(i)); p = cabe(p, cw - 6); g.text(font, p, cx + (cw - 2 - font.width(p)) / 2, cy + 27, falta ? APAGADO : aba == COMPRAR ? OURO : MENTA, false);
            if (e) dica = i.nome; zona(cx, cy, cw - 2, ch - 2, () -> escolher(i));
        }
        return y + Math.ceilDiv(lista.size(), colunas) * ch;
    }
    private void ficha(GuiGraphicsExtractor g, Item i, int x, int y, int w, int h) {
        int max = maximo(i), base = y + h - 80, lado = Math.clamp(base - y - 62, 26, 76); boolean livre = aba == VENDER || i.trava.isEmpty();
        MapaMissoes.sprite(g, MapaMissoes.arte("brilho"), x + w / 2f, y + lado / 2f + 2, lado * .62f, aba == COMPRAR ? 0x55ffbe53 : 0x5578f5b1);
        float cresce = Math.min(1, (System.currentTimeMillis() - trocou) / 160f); BancadaTela.aoVivo(g, i.pilha, x + w / 2f, y + lado / 2f + 2, lado * (.8f + .2f * cresce));
        int topo = y + lado + 6;
        coluna(g, direita, x, topo, w + 4, base - topo - 3, ini -> {
            int ly = texto(g, i.nome, x, ini, w, OURO) + 2;
            if (i.compra > 0) { linha(g, t("preco.compra"), dinheiro(i.compra), x, ly, w, MARFIM); ly += 11; }
            if (i.venda > 0) { linha(g, t("preco.venda"), dinheiro(i.venda), x, ly, w, MENTA); ly += 11; }
            linha(g, t("tem"), NUMERO.format(i.tem), x, ly, w, NEVOA); ly += 11;
            if (aba == VENDER) { linha(g, t("resta"), i.resta + " / " + i.limite, x, ly, w, i.resta == 0 ? PERIGO : NEVOA); if (sob(x, ly, w, 10)) dica = t("resta.fala"); ly += 11; }
            if (!livre) ly = texto(g, i.trava, x, ly + 2, w, OURO);
            return ly;
        });
        qtd = Math.clamp(qtd, 1, Math.max(1, max)); int q = qtd, by = base;
        g.fill(x, by - 1, x + w, by, 0xff1c5b55); by += 4;
        botao(g, x, by, 18, 17, "-", COMUM, MARFIM, q > 1 ? () -> qtd-- : null); botao(g, x + w - 18, by, 18, 17, "+", COMUM, MARFIM, q < max ? () -> qtd++ : null);
        String n = "" + q; g.text(font, n, x + (w - font.width(n)) / 2, by + 5, MARFIM, false); by += 20;
        int[] ops = {1, 16, 64, max}; int bw = (w - 6) / 4;
        for (int k = 0; k < 4; k++) { int v = ops[k]; botao(g, x + k * (bw + 2), by, bw, 15, k == 3 ? t("max") : "" + v, v == q && k < 3 ? SELECIONADO : COMUM, NEVOA, max > 0 && v <= max ? () -> qtd = v : null); }
        by += 18; linha(g, t("total"), dinheiro(Math.floor(q * preco(i) * 100 + 1e-6) / 100), x, by + 1, w, aba == COMPRAR ? OURO : MENTA); by += 13;
        String motivo = !livre ? t("travado") : max > 0 ? t(aba == COMPRAR ? "comprar" : "vender") : aba == COMPRAR ? t(i.compra > saldo ? "sem.saldo" : "sem.espaco") : t(i.tem == 0 ? "sem.item" : "sem.limite");
        botao(g, x, by, w, 21, motivo, CHEIO, MENTA, livre && max > 0 && !esperando ? () -> enviar((aba == COMPRAR ? "c " : "v ") + i.n + " " + qtd) : null);
    }
    private void linha(GuiGraphicsExtractor g, String a, String b, int x, int y, int w, int c) { int bw = font.width(b); escrever(g, a, x, y, w - bw - 4, NEVOA); g.text(font, b, x + w - bw, y, c, false); }

    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (sel != null && e.x() > px + pw * .66) Vitrine.arrastar(dx, dy); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = lista.indexOf(sel), p = switch (e.key()) { case InputConstants.KEY_DOWN -> colunas; case InputConstants.KEY_UP -> -colunas; case InputConstants.KEY_LEFT -> -1; case InputConstants.KEY_RIGHT -> 1; default -> 0; };
        if (p != 0 && k >= 0) { if (k + p >= 0 && k + p < lista.size()) { escolher(lista.get(k + p)); mostrar(meio, (k + p) / colunas * 42, 42); Sons.foco(); } return true; }
        if (e.key() == InputConstants.KEY_TAB) { trocarAba(1 - aba); return true; }
        return super.keyPressed(e);
    }
}
