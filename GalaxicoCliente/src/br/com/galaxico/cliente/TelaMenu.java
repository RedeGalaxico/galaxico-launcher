package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Os menus simples do servidor (contadores, registros, catálogo de equipamentos, bolsa de campo) no painel novo. O servidor manda textos e chaves; o clique devolve a chave. */
public final class TelaMenu extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "menu"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> {
            try {
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaMenu x ? x : null;
                if (j.get("t").getAsString().equals("fecha")) { if (t != null) { t.avisado = true; mc.gui.setScreen(null); } return; }
                var n = new TelaMenu(j); if (t != null) { t.avisado = true; if (t.nome.equals(n.nome)) for (int i = 0; i < 3; i++) { n.rolagens[i].pos = t.rolagens[i].pos; n.rolagens[i].alvo = t.rolagens[i].alvo; n.rolagens[i].max = t.rolagens[i].max; } }
                mc.gui.setScreen(n);
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("O menu não pôde ser lido", e); }
        });
    }

    /** liga: 1 ligado, 0 desligado, -1 quando não é uma chave de ligar. */
    private record Peca(String tipo, int coluna, int linha, String texto, String valor, String chave, String dica, String icone, boolean ativo, int liga) { }
    private final List<Peca> abas = new ArrayList<>(), rodape = new ArrayList<>(); private final List<List<Peca>> colunas = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private final Rolagem[] rolagens = {new Rolagem(), new Rolagem(), new Rolagem()};
    private final String nome, sair; private boolean avisado; private long esperaAte;

    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private TelaMenu(JsonObject j) {
        super(Component.literal(s(j, "n"))); nome = s(j, "n"); sair = s(j, "sair");
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); String t = s(o, "k"), x = s(o, "x"), v = s(o, "v"); int c = o.has("c") ? Math.clamp(o.get("c").getAsInt(), 0, 2) : 2;
            // "Vida · 20/20" vira nome à esquerda e valor à direita.
            if (t.equals("linha") && v.isEmpty()) { int i = x.indexOf(" · "); if (i > 0 && x.indexOf(" · ", i + 3) < 0) { v = x.substring(i + 3); x = x.substring(0, i); } }
            var p = new Peca(t, c, o.has("r") ? o.get("r").getAsInt() : 0, x, v, s(o, "id"), s(o, "d"), s(o, "i"), o.has("s") && o.get("s").getAsBoolean(), o.has("on") ? o.get("on").getAsBoolean() ? 1 : 0 : -1);
            switch (t) { case "aba" -> abas.add(p); case "rodape" -> rodape.add(p); default -> colunas.get(c).add(p); }
        }
        for (var l : colunas) l.sort(Comparator.comparingInt(Peca::linha)); rodape.sort(Comparator.comparingInt(Peca::linha));
    }

    private void mandar(Peca p) {
        if (System.currentTimeMillis() < esperaAte) return; esperaAte = System.currentTimeMillis() + 1500; clicar(p.chave);
    }
    private static void clicar(String chave) {
        var rede = Minecraft.getInstance().getConnection(); var id = Identifier.tryParse(chave);
        if (rede != null && id != null) rede.send(new ServerboundCustomClickActionPacket(id, Optional.empty()));
    }
    @Override public void removed() { if (!avisado) { avisado = true; clicar(sair); } super.removed(); }

    @Override boolean buscavel() { return false; }
    @Override void digitou() { }
    @Override String vazio() { return ""; }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) { return dir; }
    private boolean duplo() { return !colunas.get(1).isEmpty(); }
    @Override int larguraMaxima() { return duplo() || abas.size() > 2 ? 420 : 320; }
    private static int altura(List<Peca> l) { int h = 0, antes = 0; for (var p : l) { h += p.tipo.equals("linha") ? 13 : 23; if (p.linha > antes + 1) h += 6; antes = p.linha; } return h; }
    @Override int alturaMaxima() { return Math.clamp(TOPO + 18 + (abas.isEmpty() ? 0 : 23) + altura(colunas.get(2)) + Math.max(altura(colunas.get(0)), altura(colunas.get(1))) + 18 + (rodape.isEmpty() ? 0 : 25), 130, 312); }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 2, w = pw - 20, fim = py + ph - 10;
        if (!abas.isEmpty()) {
            int m = (w - 2 * (abas.size() - 1)) / abas.size(), ax = x;
            for (var a : abas) { botao(g, ax, y, m, 19, a.texto, a.ativo ? SELECIONADO : COMUM, a.ativo ? OURO : NEVOA, a.chave.isEmpty() ? null : () -> mandar(a)); ax += m + 2; }
            y += 23;
        }
        if (!rodape.isEmpty()) {
            fim -= 20; int m = Math.min(110, (w - 3 * (rodape.size() - 1)) / rodape.size()), ax = x;
            for (var a : rodape) { botao(g, ax, fim, m, 19, a.texto, a.ativo ? CHEIO : COMUM, a.ativo ? MENTA : MARFIM, a.chave.isEmpty() ? null : () -> mandar(a)); ax += m + 3; }
            fim -= 5;
        }
        var geral = colunas.get(2); boolean lados = !colunas.get(0).isEmpty() || duplo();
        if (!geral.isEmpty()) { int h = lados ? Math.min(altura(geral) + 14, (fim - y) / 2) : fim - y; quadro(g, 2, x, y, w, h); y += h + 4; }
        if (!lados) return;
        if (!duplo()) { quadro(g, 0, x, y, w, fim - y); return; }
        int m = (w - 4) / 2; quadro(g, 0, x, y, m, fim - y); quadro(g, 1, x + m + 4, y, w - m - 4, fim - y);
    }
    private void quadro(GuiGraphicsExtractor g, int c, int x, int y, int w, int h) {
        MapaMissoes.moldura(g, "caixa", x, y, w, h, 6);
        coluna(g, rolagens[c], x + 7, y + 7, w - 12, h - 13, ini -> {
            int ly = ini, antes = 0;
            for (var p : colunas.get(c)) { if (p.linha > antes + 1) ly += 6; antes = p.linha; ly = peca(g, p, x + 7, ly, w - 17); }
            return ly;
        });
    }
    private int peca(GuiGraphicsExtractor g, Peca p, int x, int y, int w) {
        if (p.tipo.equals("linha")) {
            if (p.valor.isEmpty()) return texto(g, p.texto, x + 1, y + 1, w - 2, MARFIM) + 2;
            int v = Math.min(font.width(p.valor), w * 6 / 10); escrever(g, p.texto, x + 1, y + 1, w - v - 6, NEVOA); escrever(g, p.valor, x + w - v - 1, y + 1, v + 1, MARFIM); return y + 13;
        }
        boolean pode = !p.chave.isEmpty(), e = sob(x, y, w, 21); MapaMissoes.moldura(g, e && pode ? "botao_sob" : p.liga == 1 ? "botao_sel" : "botao", x, y, w, 21, 5);
        int tx = x + 8, dir = x + w - 8;
        if (!p.icone.isEmpty()) { g.item(figura(p.icone), x + 4, y + 2); tx = x + 24; }
        if (p.liga >= 0) {
            g.fill(tx, y + 6, tx + 18, y + 15, 0xff07141b); g.fill(tx + 1, y + 7, tx + 17, y + 14, p.liga == 1 ? 0xff1f7a5b : 0xff24343c);
            int b = p.liga == 1 ? tx + 10 : tx + 2; g.fill(b, y + 8, b + 6, y + 13, p.liga == 1 ? MENTA : APAGADO); tx += 24;
        }
        if (!p.valor.isEmpty()) { int v = font.width(p.valor); g.text(font, p.valor, dir - v, y + 7, OURO, false); dir -= v + 6; }
        escrever(g, p.texto, tx, y + 7, dir - tx, e && pode ? -1 : pode || p.liga >= 0 || !p.icone.isEmpty() ? MARFIM : APAGADO);
        if (e && !p.dica.isEmpty()) dica = p.dica;
        if (pode) zona(x, y, w, 21, () -> mandar(p));
        return y + 23;
    }
}
