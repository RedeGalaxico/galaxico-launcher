package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Tela do Marco de Colônia, com a mesma arte e paleta do mapa de missões. O servidor manda os dados e confere cada ação. */
public final class TelaTerreno extends Screen {
    private static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff7d8d94, PERIGO = 0xffff7d6b;
    private static final Map<String, String> PLANETAS = Map.of("naris", "Náris", "ferrum", "Ferrum", "viridia", "Virídia", "aurea", "Áurea",
        "pelagia", "Pelágia", "ignea", "Ígnea", "umbra", "Umbra", "aster", "Aster");
    private static Identifier arte(String n) { return Identifier.fromNamespaceAndPath("galaxico", "textures/mapa/" + n + ".png"); }

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "terreno"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }

    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> receber(d.bruto));
        ClientReceiveMessageEvents.GAME.register((texto, sobreposto) -> {
            if (!sobreposto && Minecraft.getInstance().gui.screen() instanceof TelaTerreno t) { t.aviso = texto; t.avisoAte = System.currentTimeMillis() + 5000; }
        });
    }

    private static void receber(byte[] bruto) {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            var j = JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(z.readNBytes(1 << 20)), StandardCharsets.UTF_8)).getAsJsonObject();
            var mc = Minecraft.getInstance();
            var tela = mc.gui.screen() instanceof TelaTerreno t ? t : null;
            // Uma atualização que chega depois de a pessoa fechar a tela não a reabre.
            if (tela == null) { if (!j.get("abrir").getAsBoolean()) return; tela = new TelaTerreno(); tela.ler(j); mc.gui.setScreen(tela); }
            else tela.ler(j);
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("A tela do terreno não pôde ser lida", e);
        }
    }

    private record Marco(int id, int nivel, String mundo, int x, int z, int pago, boolean parede, List<int[]> area, List<String> amigos) { }
    private record Botao(int x, int y, int w, int h, String nome, String icone, int cor, int tipo, Runnable acao) {
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private static final int COMUM = 0, CHEIO = 1, SELECIONADO = 2;

    private final List<Marco> marcos = new ArrayList<>();
    private final List<Botao> botoes = new ArrayList<>();
    private final StringBuilder nome = new StringBuilder();
    private int limite, total, custo, sel, rolaLista, rolaAmigos, listaX, listaL;
    private boolean escrevendo;
    private long soltarAte, avisoAte;
    private Component aviso;

    private TelaTerreno() { super(Component.translatable("galaxico.terreno.titulo")); }

    private void ler(JsonObject j) {
        int antes = marcos.isEmpty() ? -1 : atual().id;
        limite = j.get("limite").getAsInt(); total = j.get("total").getAsInt(); custo = j.get("custo").getAsInt();
        marcos.clear();
        for (var e : j.getAsJsonArray("marcos")) {
            var o = e.getAsJsonObject(); var a = o.getAsJsonArray("a"); var area = new ArrayList<int[]>();
            for (int i = 0; i + 1 < a.size(); i += 2) area.add(new int[]{a.get(i).getAsInt(), a.get(i + 1).getAsInt()});
            var amigos = new ArrayList<String>(); o.getAsJsonArray("amigos").forEach(q -> amigos.add(q.getAsString()));
            marcos.add(new Marco(o.get("id").getAsInt(), o.get("nivel").getAsInt(), o.get("m").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(),
                o.get("pago").getAsInt(), o.get("parede").getAsBoolean(), area, amigos));
        }
        int quero = j.get("abrir").getAsBoolean() ? j.get("sel").getAsInt() : antes;
        sel = 0; for (int i = 0; i < marcos.size(); i++) if (marcos.get(i).id == quero) sel = i;
        if (antes != quero) soltarAte = 0;
        if (marcos.isEmpty() && minecraft != null) onClose();
    }
    private Marco atual() { return marcos.get(Math.clamp(sel, 0, marcos.size() - 1)); }
    private void escolher(int i) { sel = Math.floorMod(i, marcos.size()); rolaAmigos = 0; soltarAte = 0; escrevendo = false; }
    private void comando(String c) { if (minecraft.player != null) minecraft.player.connection.sendCommand("terreno marco " + atual().id + " " + c); }
    private static String t(String k, Object... a) { return I18n.get("galaxico.terreno." + k, a); }

    // ---- Desenho -------------------------------------------------------------

    /** Moldura em nove partes: os cantos não esticam. Mesma medida do mapa de missões. */
    private static void moldura(GuiGraphicsExtractor g, String nome, int x, int y, int w, int h, int c) {
        var t = arte(nome); int m = 48 - c * 2;
        int[] px = {x, x + c, x + w - c}, pw = {c, w - c * 2, c}, py = {y, y + c, y + h - c}, ph = {c, h - c * 2, c}, u = {0, c, 48 - c}, s = {c, m, c};
        for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) if (pw[i] > 0 && ph[k] > 0)
            g.blit(RenderPipelines.GUI_TEXTURED, t, px[i], py[k], u[i], u[k], pw[i], ph[k], s[i], s[k], 48, 48, -1);
    }
    private static void figura(GuiGraphicsExtractor g, String nome, int lado, int x, int y, int tam, int cor) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(tam / (float) lado, tam / (float) lado);
        g.blit(RenderPipelines.GUI_TEXTURED, arte(nome), 0, 0, 0f, 0f, lado, lado, lado, lado, cor); g.pose().popMatrix();
    }
    private String cabe(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - 6) + "…"; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        botoes.clear();
        g.fill(0, 0, width, height, 0xa005080f);
        if (marcos.isEmpty()) return;
        var m = atual();
        int w = Math.min(400, width - 8), h = Math.min(238, height - 8), x = (width - w) / 2, y = (height - h) / 2;
        moldura(g, "painel", x, y, w, h, 16);
        g.text(font, t("titulo"), x + 15, y + 12, MARFIM, true);
        g.text(font, cabe(t("total", total, limite), w - 150), x + 15, y + 23, CIANO, false);
        // Barra segmentada, como a da História no mapa.
        int bl = Math.min(100, w - 210), bx = x + w - 36 - bl;
        if (bl > 30) for (int i = 0; i * 5 < bl - 3; i++) g.fill(bx + i * 5, y + 15, bx + i * 5 + 4, y + 21, i * 5 * limite < total * (bl - 3) ? MENTA : 0xff123037);
        botoes.add(new Botao(x + w - 27, y + 10, 16, 16, "", "fechar", MARFIM, COMUM, this::onClose));
        g.fill(x + 10, y + 35, x + w - 10, y + 36, 0xff1c5b55);

        int topo = y + 42, base = y + h - 32;
        lista(g, x + 10, topo, listaL = Math.clamp(w * 30 / 100, 84, 122), y + h - 13);
        int dx = listaX + listaL + 14, dl = x + w - 12 - dx;
        int mapa = Math.clamp(Math.min(base - topo, dl * 46 / 100), 60, 132);
        mapa(g, m, dx, topo, mapa);
        if (base - topo - mapa >= 14) g.text(font, cabe(t(custo == 1 ? "custo1" : "custo", custo), mapa), dx + 2, topo + mapa + 5, NEVOA, false);
        int tx = dx + mapa + 9, tl = x + w - 12 - tx;
        g.text(font, cabe(t("marco", sel + 1), tl), tx, topo, OURO, false);
        g.text(font, cabe(PLANETAS.getOrDefault(m.mundo, m.mundo), tl), tx, topo + 11, MARFIM, false);
        g.text(font, cabe("X " + m.x + "  Z " + m.z, tl), tx, topo + 22, NEVOA, false);
        int lado = (int) Math.round(Math.sqrt(m.area.size()));
        g.text(font, cabe(t(lado == 1 ? "abrange1" : "abrange", lado, lado), tl), tx, topo + 33, NEVOA, false);
        amigos(g, m, tx, topo + 49, tl, base);

        int by = y + h - 28, bw = (dl - 6) / 2;
        botoes.add(new Botao(dx, by, bw, 17, t(m.parede ? "esconder" : "mostrar"), null, MENTA, CHEIO, () -> { boolean abre = !m.parede; comando("area"); if (abre) onClose(); }));
        boolean confirma = System.currentTimeMillis() < soltarAte;
        botoes.add(new Botao(dx + bw + 6, by, dl - bw - 6, 17, t(confirma ? "confirmar" : "soltar", m.pago), null, PERIGO, confirma ? SELECIONADO : COMUM, () -> {
            soltarAte = confirma ? 0 : System.currentTimeMillis() + 14000; comando("soltar"); }));

        for (var b : botoes) botao(g, b, b.sob(mx, my));
        if (aviso != null && System.currentTimeMillis() < avisoAte) {
            g.nextStratum();
            var ls = font.split(aviso, Math.min(300, width - 30)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = (width - l) / 2, ay = Math.max(4, y + h - 40 - ls.size() * 10);
            moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 15, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, -1, false);
        }
    }

    private void lista(GuiGraphicsExtractor g, int x, int y, int w, int base) {
        listaX = x; int cabem = Math.max(1, (base - y) / 26);
        rolaLista = Math.clamp(rolaLista, 0, Math.max(0, marcos.size() - cabem));
        for (int i = rolaLista; i < Math.min(marcos.size(), rolaLista + cabem); i++) {
            int n = i; botoes.add(new Botao(x, y + (i - rolaLista) * 26, w, 24, "#" + i, null, MARFIM, i == sel ? SELECIONADO : COMUM, () -> escolher(n)));
        }
        if (marcos.size() > cabem) barra(g, x + w + 3, y, cabem * 26 - 2, rolaLista, cabem, marcos.size());
    }
    private static void barra(GuiGraphicsExtractor g, int x, int y, int alto, int pula, int cabem, int todos) {
        int b = Math.max(8, alto * cabem / todos), p = y + (alto - b) * pula / (todos - cabem);
        g.fill(x, y, x + 2, y + alto, 0x40ffffff); g.fill(x, p, x + 2, p + b, CIANO);
    }

    /** Vista de cima, um quadrado por chunk: o marco escolhido, os outros da pessoa e onde ela está. */
    private void mapa(GuiGraphicsExtractor g, Marco m, int x, int y, int lado) {
        moldura(g, "caixa", x, y, lado, lado, 6);
        int cel = Math.max(4, (lado - 12) / 11), meio = 11 * cel, ox = x + (lado - meio) / 2, oy = y + (lado - meio) / 2;
        int x0 = 1 << 30, x1 = -x0, z0 = x0, z1 = -x0;
        for (var c : m.area) { x0 = Math.min(x0, c[0]); x1 = Math.max(x1, c[0]); z0 = Math.min(z0, c[1]); z1 = Math.max(z1, c[1]); }
        int cx = Math.floorDiv(x0 + x1, 2) - 5, cz = Math.floorDiv(z0 + z1, 2) - 5;
        g.enableScissor(ox, oy, ox + meio + 1, oy + meio + 1);
        for (int i = 0; i <= 11; i++) { g.fill(ox + i * cel, oy, ox + i * cel + 1, oy + meio + 1, 0xff10303a); g.fill(ox, oy + i * cel, ox + meio + 1, oy + i * cel + 1, 0xff10303a); }
        for (var o : marcos) if (o != m && o.mundo.equals(m.mundo)) for (var c : o.area) celula(g, ox + (c[0] - cx) * cel, oy + (c[1] - cz) * cel, cel, 0x5048dbf1, 0xff2a8fa3);
        for (var c : m.area) celula(g, ox + (c[0] - cx) * cel, oy + (c[1] - cz) * cel, cel, 0x9048d49a, MENTA);
        int px = ox + Math.floorDiv((m.x - cx * 16) * cel, 16), pz = oy + Math.floorDiv((m.z - cz * 16) * cel, 16);
        g.fill(px - 1, pz - 1, px + 3, pz + 3, 0xff06251d); g.fill(px, pz, px + 2, pz + 2, MARFIM);
        var p = minecraft.player;
        if (p != null && minecraft.level.dimension().identifier().getPath().equals("galaxico_" + m.mundo)) {
            int jx = ox + (int) Math.floor((p.getX() / 16 - cx) * cel), jz = oy + (int) Math.floor((p.getZ() / 16 - cz) * cel);
            g.fill(jx - 2, jz - 2, jx + 3, jz + 3, 0xff241603); g.fill(jx - 1, jz - 1, jx + 2, jz + 2, OURO);
        }
        g.disableScissor();
    }
    private static void celula(GuiGraphicsExtractor g, int x, int y, int l, int cor, int borda) {
        g.fill(x, y, x + l + 1, y + l + 1, cor);
        g.fill(x, y, x + l + 1, y + 1, borda); g.fill(x, y + l, x + l + 1, y + l + 1, borda); g.fill(x, y, x + 1, y + l + 1, borda); g.fill(x + l, y, x + l + 1, y + l + 1, borda);
    }

    private void amigos(GuiGraphicsExtractor g, Marco m, int x, int y, int w, int base) {
        g.text(font, cabe(t("amigos"), w), x, y, CIANO, false);
        // Campo para convidar, sempre no pé da coluna.
        int cy = base - 17;
        String mostra = nome.isEmpty() && !escrevendo ? t("nome") : nome + (escrevendo && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        botoes.add(new Botao(x, cy, w - 20, 16, "@" + mostra, null, nome.isEmpty() && !escrevendo ? APAGADO : MARFIM, escrevendo ? SELECIONADO : COMUM, () -> escrevendo = true));
        botoes.add(new Botao(x + w - 17, cy, 17, 16, "+", null, MENTA, COMUM, this::convidar));
        int cabem = Math.max(1, (cy - y - 13) / 13);
        rolaAmigos = Math.clamp(rolaAmigos, 0, Math.max(0, m.amigos.size() - cabem));
        if (m.amigos.isEmpty()) { if (cy - y >= 24) g.text(font, cabe(t("ninguem"), w), x, y + 13, APAGADO, false); return; }
        for (int i = rolaAmigos; i < Math.min(m.amigos.size(), rolaAmigos + cabem); i++) {
            String a = m.amigos.get(i); int ly = y + 12 + (i - rolaAmigos) * 13;
            g.text(font, cabe(a, w - 22), x, ly + 2, MARFIM, false);
            botoes.add(new Botao(x + w - 17, ly, 12, 12, "", "fechar", PERIGO, COMUM, () -> comando("remover " + a)));
        }
        if (m.amigos.size() > cabem) barra(g, x + w - 2, y + 12, cabem * 13 - 1, rolaAmigos, cabem, m.amigos.size());
    }
    private void convidar() {
        if (nome.isEmpty()) { escrevendo = true; return; }
        comando("convidar " + nome); nome.setLength(0); escrevendo = false;
    }

    private void botao(GuiGraphicsExtractor g, Botao b, boolean sob) {
        moldura(g, b.tipo == CHEIO ? sob ? "botao_cheio_sob" : "botao_cheio" : b.tipo == SELECIONADO ? "botao_sel" : sob ? "botao_sob" : "botao", b.x, b.y, b.w, b.h, 5);
        if (b.icone != null) { figura(g, b.icone, 8, b.x + (b.w - 8) / 2, b.y + (b.h - 8) / 2, 8, sob ? -1 : b.cor); return; }
        if (b.nome.startsWith("#")) {
            var m = marcos.get(Integer.parseInt(b.nome.substring(1)));
            if (PLANETAS.containsKey(m.mundo)) figura(g, m.mundo, 96, b.x + 1, b.y + 1, 22, -1);
            g.text(font, cabe(t("marco", Integer.parseInt(b.nome.substring(1)) + 1), b.w - 30), b.x + 25, b.y + 4, b.tipo == SELECIONADO ? OURO : MARFIM, false);
            g.text(font, cabe(m.x + ", " + m.z, b.w - 30), b.x + 25, b.y + 13, NEVOA, false);
            return;
        }
        boolean campo = b.nome.startsWith("@"); String s = cabe(campo ? b.nome.substring(1) : b.nome, b.w - 8);
        g.text(font, s, campo ? b.x + 5 : b.x + (b.w - font.width(s)) / 2, b.y + (b.h - 7) / 2, b.tipo == CHEIO ? 0xff06251d : sob ? -1 : b.cor, false);
    }

    // ---- Comandos ------------------------------------------------------------

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        escrevendo = false;
        for (int i = botoes.size() - 1; i >= 0; i--) if (botoes.get(i).sob(e.x(), e.y())) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
            botoes.get(i).acao.run(); return true;
        }
        return true;
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int d = sy > 0 ? -1 : 1;
        if (mx < listaX + listaL + 8) rolaLista += d; else rolaAmigos += d;
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (!escrevendo) return false;
        String c = e.codepointAsString();
        if (nome.length() < 16 && c.matches("[A-Za-z0-9_.]")) nome.append(c);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (escrevendo) {
            if (e.key() == InputConstants.KEY_BACKSPACE) { if (!nome.isEmpty()) nome.setLength(nome.length() - 1); return true; }
            if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) { convidar(); return true; }
            if (e.key() == InputConstants.KEY_ESCAPE) { escrevendo = false; return true; }
            return true;
        }
        if (!marcos.isEmpty() && (e.key() == InputConstants.KEY_LEFT || e.key() == InputConstants.KEY_UP)) { escolher(sel - 1); return true; }
        if (!marcos.isEmpty() && (e.key() == InputConstants.KEY_RIGHT || e.key() == InputConstants.KEY_DOWN)) { escolher(sel + 1); return true; }
        if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
    @Override public boolean isPauseScreen() { return false; }
}
