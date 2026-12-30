package br.com.galaxico.cliente;

import br.com.galaxico.cliente.itens.Vitrine;
import com.mojang.blaze3d.platform.InputConstants;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** O catálogo de /ecoitems gui. A tela só pede; o servidor confere a permissão e o item em cada pedido. */
public final class TelaCatalogo extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "catalogo"));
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
            var mc = Minecraft.getInstance(); var v = d.bruto; if (v.length < 2) return;
            try {
                if (v[0] == 1) { var nova = new TelaCatalogo(ler(v)); if (mc.gui.screen() instanceof TelaCatalogo t) t.trocada = true; mc.gui.setScreen(nova); }
                else if (v[0] == 2 && mc.gui.screen() instanceof TelaCatalogo t) t.avisar(new String(v, 2, v.length - 2, StandardCharsets.UTF_8), v[1] == 1);
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("O catálogo não pôde ser lido", e); }
        });
    }
    private static void enviar(String s) { if (ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); }

    private record Item(String id, ItemStack pilha, String nome, String busca) { }
    private record Categoria(String nome, ItemStack icone, List<Item> itens) { }
    private static List<Categoria> ler(byte[] v) throws IOException {
        byte[] bruto; try (var z = new GZIPInputStream(new ByteArrayInputStream(v, 1, v.length - 1))) { bruto = z.readNBytes(1 << 25); }
        var b = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bruto), Minecraft.getInstance().getConnection().registryAccess()); var r = new ArrayList<Categoria>();
        for (int n = b.readVarInt(); n > 0; n--) {
            String nome = b.readUtf(); var icone = ItemStack.OPTIONAL_STREAM_CODEC.decode(b); var l = new ArrayList<Item>();
            for (int k = b.readVarInt(); k > 0; k--) {
                String id = b.readUtf(); var s = ItemStack.OPTIONAL_STREAM_CODEC.decode(b); String t = s.getHoverName().getString();
                l.add(new Item(id, s, t, normal(t + " " + id + " " + nome)));
            }
            r.add(new Categoria(nome, icone, l));
        }
        return r;
    }

    private static final int CELA = 22, CARTAO = 24;
    /** Onde a tela parou, para reabrir no mesmo lugar. */
    private static String ultima = "";
    private final List<Categoria> categorias;
    private final Rolagem esquerda = new Rolagem(), meio = new Rolagem(), direita = new Rolagem();
    private List<Item> lista = List.of();
    private Categoria atual; private Item sel; private int quantos = 1, colunas = 1, avisoCor; private String aviso = ""; private long avisoAte, esperaAte;

    private TelaCatalogo(List<Categoria> l) {
        super(Component.literal("Catálogo")); categorias = l; if (l.isEmpty()) return;
        atual = l.getFirst(); for (var c : l) if (c.nome.equals(ultima)) atual = c; filtrar();
    }

    /** Com busca, a grade passa por todas as categorias, da mais parecida à menos. */
    private void filtrar() {
        String q = normal(busca.toString());
        if (q.isEmpty()) lista = atual == null ? List.of() : atual.itens;
        else {
            var notas = new HashMap<Item, Integer>(); var l = new ArrayList<Item>();
            for (var c : categorias) for (var i : c.itens) { int n = nota(normal(i.nome), i.busca, q); if (n >= 0) { notas.put(i, n); l.add(i); } }
            if (l.isEmpty()) { for (var c : categorias) for (var i : c.itens) if (quase(i.busca, q)) l.add(i); }
            else l.sort(Comparator.comparing(notas::get));
            lista = l;
        }
        if (!lista.contains(sel)) escolher(lista.isEmpty() ? null : lista.getFirst());
    }
    private void escolher(Item i) { if (i == sel) return; Vitrine.endireitar(); trocou = System.currentTimeMillis(); sel = i; quantos = 1; direita.zerar(); }
    private void irPara(Categoria c) { busca.setLength(0); atual = c; ultima = c.nome; meio.zerar(); filtrar(); escolher(lista.isEmpty() ? null : lista.getFirst()); }
    private Categoria dona(Item i) { for (var c : categorias) if (c.itens.contains(i)) return c; return null; }
    private int maximo() { return sel == null ? 1 : sel.pilha.getMaxStackSize(); }
    private void mudar(int n) { quantos = Math.clamp(n, 1, maximo()); }
    /** Se a resposta se perder, o botão volta depois de um segundo. */
    private boolean esperando() { return System.currentTimeMillis() < esperaAte; }
    private void pegar() { if (sel == null || esperando()) return; esperaAte = System.currentTimeMillis() + 1000; enviar("pegar " + sel.id + " " + quantos); }
    private void avisar(String x, boolean ok) { esperaAte = 0; aviso = x; avisoCor = ok ? MENTA : PERIGO; avisoAte = System.currentTimeMillis() + 2500; Sons.tocar(ok ? "conclui" : "negado"); }

    @Override void digitou() { meio.zerar(); filtrar(); }
    @Override String vazio() { return "Buscar em todos os itens"; }
    /** Outra igual entrou no lugar: para o servidor, a tela continua aberta. */
    private boolean trocada;
    @Override public void removed() { if (!trocada) enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        String v = lista.size() == 1 ? "1 item" : lista.size() + " itens"; int w = font.width(v) + 14;
        MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, v, dir - w + 7, py + 14, MARFIM, false); return dir - w - 5;
    }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11, l = pw - 20;
        // Janela estreita: as categorias ficam só com o ícone e o nome aparece na dica.
        boolean nomes = pw >= 400; int le = nomes ? Math.clamp(l * 30 / 100, 118, 170) : 31, ld = Math.clamp(l * 30 / 100, 108, 164), xm = x + le + 5, lm = l - le - ld - 10, xd = xm + lm + 5;
        coluna(g, esquerda, x, y, le, h, ini -> cartoes(g, x, ini, le - 4, nomes));
        MapaMissoes.moldura(g, "caixa", xm, y, lm, h, 6); grade(g, xm + 6, y + 6, lm - 12, h - 12);
        MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6); if (sel != null) ficha(g, xd + 8, y + 7, ld - 16, h - 14);
        if (System.currentTimeMillis() < avisoAte) {
            g.nextStratum(); var ls = font.split(Component.literal(aviso), Math.min(260, pw - 40)); int w = 0; for (var q : ls) w = Math.max(w, font.width(q));
            int ax = px + (pw - w) / 2, ay = py + TOPO + 9; MapaMissoes.moldura(g, "caixa", ax - 9, ay - 8, w + 18, ls.size() * 10 + 14, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, avisoCor, false);
        }
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w, boolean nomes) {
        boolean buscando = !busca.isEmpty();
        for (var c : categorias) {
            boolean s = !buscando && c == atual, e = sob(x, y, w, CARTAO - 1); MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, CARTAO - 1, 5);
            g.item(c.icone, nomes ? x + 4 : x + (w - 16) / 2, y + 3);
            if (nomes) {
                // Nome longo ocupa duas linhas em vez de ser cortado.
                var ls = font.split(Component.literal(c.nome), w - 29); int n = Math.min(2, ls.size()), ty = y + (n == 1 ? 8 : 3);
                for (int i = 0; i < n; i++) g.text(font, ls.get(i), x + 25, ty + i * 9, s ? OURO : e ? -1 : MARFIM, false);
            }
            if (e) dica = c.nome + "\n" + (c.itens.size() == 1 ? "1 item" : c.itens.size() + " itens");
            zona(x, y, w, CARTAO - 1, () -> irPara(c)); y += CARTAO;
        }
        return y;
    }
    private void grade(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (lista.isEmpty()) { texto(g, "Nada encontrado.", x + 3, y + 3, w - 6, NEVOA); return; }
        int n = colunas = Math.max(1, (w - 4) / CELA), sobra = (w - 4 - n * CELA) / 2;
        coluna(g, meio, x, y, w, h, ini -> {
            for (int i = 0; i < lista.size(); i++) {
                int cx = x + sobra + i % n * CELA, cy = ini + i / n * CELA; if (cy + CELA <= y || cy >= y + h) continue;
                var it = lista.get(i); boolean e = sob(cx, cy, CELA, CELA); MapaMissoes.moldura(g, it == sel ? "botao_sel" : e ? "botao_sob" : "botao", cx, cy, CELA - 1, CELA - 1, 5);
                g.item(it.pilha, cx + 2, cy + 2); if (e) dica = it.nome;
                zona(cx, cy, CELA, CELA, () -> escolher(it));
            }
            return ini + (lista.size() + n - 1) / n * CELA;
        });
    }
    private void ficha(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int max = maximo(), base = y + h - 19, fim = max > 1 ? base - 20 : base, lado = Math.clamp(h * 34 / 100, 40, 84); float cx = x + w / 2f, cy = y + lado / 2f;
        MapaMissoes.sprite(g, MapaMissoes.BRILHO, cx, cy, lado * .55f, MapaMissoes.alfa(CIANO, .28f));
        float cresce = Math.min(1, (System.currentTimeMillis() - trocou) / 160f);
        BancadaTela.aoVivo(g, sel.pilha, cx, cy, lado * (.8f + .2f * cresce));
        previaX = x; previaY = y; previaL = w; previaA = lado; if (sob(x, y, w, lado)) dica = "Arraste para girar";
        int topo = y + lado + 5;
        coluna(g, direita, x, topo, w + 4, fim - topo - 4, ini -> {
            int ly = ini; for (var l : font.split(sel.pilha.getHoverName(), w)) { g.text(font, l, x, ly, MARFIM, false); ly += 10; }
            var c = busca.isEmpty() ? null : dona(sel); if (c != null) ly = texto(g, c.nome, x, ly, w, CIANO);
            ly += 3; var lore = sel.pilha.get(DataComponents.LORE);
            if (lore != null) for (var t : lore.lines()) for (var l : font.split(t, w)) { g.text(font, l, x, ly, NEVOA, false); ly += 10; }
            return ly;
        });
        if (max > 1) {
            int m = 18, t = Math.min(34, w / 3); botao(g, x, base - 20, m, 17, "-", COMUM, MARFIM, quantos > 1 ? () -> mudar(quantos - 1) : null);
            String q = "" + quantos; int cw = w - m * 2 - t - 6; MapaMissoes.moldura(g, "caixa", x + m + 2, base - 20, cw, 17, 5); g.text(font, q, x + m + 2 + (cw - font.width(q)) / 2, base - 15, OURO, false);
            botao(g, x + m + cw + 4, base - 20, m, 17, "+", COMUM, MARFIM, quantos < max ? () -> mudar(quantos + 1) : null);
            botao(g, x + w - t, base - 20, t, 17, quantos == max ? "1" : "" + max, COMUM, MARFIM, () -> mudar(quantos == max ? 1 : max));
            if (sob(x, base - 20, w, 17)) dica = "Quantidade\nRode a roda do mouse aqui para mudar.";
        }
        botao(g, x, base, w, 19, esperando() ? "Aguarde" : "Pegar", CHEIO, MENTA, esperando() ? null : this::pegar);
        quantidadeX = x; quantidadeY = max > 1 ? base - 20 : -100; quantidadeL = w;
    }
    private int quantidadeX, quantidadeY = -100, quantidadeL, previaX, previaY = -1000, previaL, previaA; private long trocou; private boolean girando;

    // ---- Comandos -----------------------------------------------------------------

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        girando = sel != null && e.x() >= previaX && e.x() < previaX + previaL && e.y() >= previaY && e.y() < previaY + previaA;
        if (girando) { if (duplo) Vitrine.endireitar(); return true; }
        return super.mouseClicked(e, duplo);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (girando) { Vitrine.arrastar(dx, dy); return true; } return super.mouseDragged(e, dx, dy); }
    @Override public boolean mouseReleased(MouseButtonEvent e) { girando = false; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sel != null && mx >= quantidadeX && mx < quantidadeX + quantidadeL && my >= quantidadeY && my < quantidadeY + 17) { int antes = quantos; mudar(quantos + (int) Math.signum(sy)); if (antes != quantos) Sons.foco(); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        int passo = k == InputConstants.KEY_LEFT ? -1 : k == InputConstants.KEY_RIGHT ? 1 : k == InputConstants.KEY_UP ? -colunas : k == InputConstants.KEY_DOWN ? colunas : 0;
        if (passo != 0) {
            if (lista.isEmpty()) return true;
            int i = Math.clamp(lista.indexOf(sel) + passo, 0, lista.size() - 1); escolher(lista.get(i)); mostrar(meio, i / colunas * CELA, CELA); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_TAB && !categorias.isEmpty()) {
            int i = Math.floorMod(categorias.indexOf(atual) + (e.hasShiftDown() ? -1 : 1), categorias.size()); irPara(categorias.get(i)); mostrar(esquerda, i * CARTAO, CARTAO); Sons.tocar("aba"); return true;
        }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { meio.alvo = Math.clamp(meio.alvo + (k == InputConstants.KEY_PAGEDOWN ? 1 : -1) * CELA * 4, 0, meio.max); return true; }
        if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) { Sons.tocar("toque"); pegar(); return true; }
        return super.keyPressed(e);
    }
}
