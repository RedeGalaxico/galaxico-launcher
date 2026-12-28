package br.com.galaxico.cliente;

import static br.com.galaxico.cliente.MapaMissoes.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Rotas orbitais no estilo do mapa de missões. O servidor manda os corpos e uma chave para marcar cada um. */
public final class RotasTela extends Screen {
    private static final int BASE = 40;

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "rotas"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> {
            try (var z = new GZIPInputStream(new ByteArrayInputStream(d.bruto))) {
                var t = new RotasTela(JsonParser.parseString(new String(z.readNBytes(1 << 20), StandardCharsets.UTF_8)).getAsJsonObject());
                Minecraft.getInstance().gui.setScreen(t); Sons.tocar("diario_abre");
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("O mapa de rotas não pôde ser lido", e); }
        });
    }

    private record Corpo(String id, String nome, double x, double y, double z, int raio, int entrada, String chave, String distancia, double metros) {
        int cor() { return 0xff000000 | CORES.getOrDefault(id, 0x9fc6d4); }
        boolean arte() { return PLANETAS.containsKey(id) && !id.equals("espaco"); }
    }
    private record Zona(float x, float y, float w, float h, Runnable acao) { boolean sob(double a, double b) { return a >= x && a < x + w && b >= y && b < y + h; } }

    private final List<Corpo> corpos = new ArrayList<>();
    private final List<Zona> zonas = new ArrayList<>();
    private final String fechar, marcado, casa;
    private final boolean conhecido, espaco;
    private final double ox, oz;
    private final long aberta = System.currentTimeMillis();
    private Corpo foco;
    private boolean avisado;
    private float zoom = 1, px, py, rola;
    private int mx, my;

    private RotasTela(JsonObject j) {
        super(Component.translatable("galaxico.rotas.titulo"));
        fechar = j.get("s").getAsString(); marcado = j.has("a") ? j.get("a").getAsString() : ""; casa = j.has("h") ? j.get("h").getAsString() : "";
        espaco = j.get("e").getAsBoolean(); conhecido = j.has("x"); ox = conhecido ? j.get("x").getAsDouble() : 0; oz = conhecido ? j.get("z").getAsDouble() : 0;
        for (var e : j.getAsJsonArray("b")) {
            var o = e.getAsJsonObject();
            corpos.add(new Corpo(o.get("i").getAsString(), o.get("n").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(),
                o.get("r").getAsInt(), o.get("e").getAsInt(), o.get("k").getAsString(), o.has("d") ? o.get("d").getAsString() : "", o.has("m") ? o.get("m").getAsDouble() : -1));
        }
        String f = j.get("f").getAsString();
        foco = corpos.stream().filter(c -> c.id.equals(f)).findFirst().orElse(corpos.getFirst());
    }

    private static void mandar(String chave) {
        var rede = Minecraft.getInstance().getConnection(); var id = Identifier.tryParse(chave);
        if (rede != null && id != null) rede.send(new ServerboundCustomClickActionPacket(id, Optional.empty()));
    }
    private void marcar() { avisado = true; Sons.tocar("toque", 1, .82f); mandar(foco.chave); minecraft.gui.setScreen(null); }
    private void escolher(Corpo c) { if (c != foco) { foco = c; Sons.tocar("aba"); } }
    /** Usado pelo teste automático. */
    static boolean escolher(String id) {
        if (!(Minecraft.getInstance().gui.screen() instanceof RotasTela t)) return false;
        for (var c : t.corpos) if (c.id.equals(id)) { t.escolher(c); return true; }
        return false;
    }
    static boolean marcarFoco() { if (!(Minecraft.getInstance().gui.screen() instanceof RotasTela t)) return false; t.marcar(); return true; }
    @Override public void removed() { if (!avisado) { avisado = true; Sons.tocar("toque", .8f, .7f); mandar(fechar); } }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int x, int y, float dt) { }

    // ---- Entrada -------------------------------------------------------------

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        for (int i = zonas.size() - 1; i >= 0; i--) if (zonas.get(i).sob(e.x(), e.y())) { zonas.get(i).acao.run(); return true; }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (e.x() < esquerda() || e.x() > width - direita()) return false;
        px += (float) dx; py += (float) dy; limitar(); return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (x < esquerda()) { rola = Math.max(0, rola - (float) sy * 18); return true; }
        if (x > width - direita()) return false;
        float antes = zoom; zoom = Math.clamp(zoom * (sy > 0 ? 1.18f : 1 / 1.18f), 1, 6);
        float cx = (esquerda() + width - direita()) / 2f, cy = (TOPO + height) / 2f, k = zoom / antes;
        px = (float) (x - cx) * (1 - k) + px * k; py = (float) (y - cy) * (1 - k) + py * k; limitar(); return true;
    }
    private void limitar() { float l = (width - esquerda() - direita()) / 2f * (zoom - 1) + 20, a = (height - TOPO) / 2f * (zoom - 1) + 20; px = Math.clamp(px, -l, l); py = Math.clamp(py, -a, a); }
    @Override public boolean keyPressed(KeyEvent e) {
        int i = corpos.indexOf(foco), n = corpos.size();
        if (e.key() == InputConstants.KEY_DOWN || e.key() == InputConstants.KEY_RIGHT) { escolher(corpos.get((i + 1) % n)); return true; }
        if (e.key() == InputConstants.KEY_UP || e.key() == InputConstants.KEY_LEFT) { escolher(corpos.get((i + n - 1) % n)); return true; }
        if (e.key() == InputConstants.KEY_RETURN) { marcar(); return true; }
        if (e.key() == InputConstants.KEY_M || minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    // ---- Desenho -------------------------------------------------------------

    private int esquerda() { return Math.clamp(width * 24 / 100, 112, 186); }
    private int direita() { return Math.clamp(width * 28 / 100, 136, 212); }
    private String t(String k, Object... v) { return I18n.get("galaxico.rotas." + k, v); }
    private String cabe(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, Math.max(0, w - 6)) + "…"; }
    private boolean sob(float x, float y, float w, float h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private static void ponto(GuiGraphicsExtractor g, float x, float y, float r, int c) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(r, r); g.fill(-1, -1, 1, 1, c); g.pose().popMatrix(); }
    private static void circulo(GuiGraphicsExtractor g, float x, float y, float r, float passo, float giro, float grosso, int c) {
        int n = Math.clamp(Math.round(r * 6.283f / passo), 12, 260);
        for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n + giro; ponto(g, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, grosso, c); }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        this.mx = mx; this.my = my; zonas.clear();
        float s = (System.currentTimeMillis() - aberta) / 1000f, entra = Math.clamp(s / .42f, 0f, 1f); entra = 1 - (1 - entra) * (1 - entra) * (1 - entra);
        int deriva = Math.floorMod(Math.round(-s * 3), 512);
        for (int x = deriva - 512; x < width; x += 512) for (int y = 0; y < height; y += 256) g.blit(RenderPipelines.GUI_TEXTURED, CEU, x, y, 0f, 0f, 512, 256, 512, 256, 512, 256, -1);
        g.enableScissor(esquerda(), TOPO, width - direita(), height); mapa(g, s, entra); g.disableScissor();
        g.nextStratum();
        mover(g, 0, -(1 - entra) * 40, () -> topo(g)); mover(g, -(1 - entra) * esquerda(), 0, () -> lista(g)); mover(g, (1 - entra) * direita(), 0, () -> ficha(g));
    }
    private static void mover(GuiGraphicsExtractor g, float x, float y, Runnable r) { g.pose().pushMatrix(); g.pose().translate(x, y); r.run(); g.pose().popMatrix(); }

    private void mapa(GuiGraphicsExtractor g, float s, float entra) {
        int a = esquerda(), b = width - direita(); float cx = (a + b) / 2f + px, cy = (TOPO + height) / 2f - 9 + py;
        double x0 = 1e18, x1 = -1e18, z0 = 1e18, z1 = -1e18;
        for (var c : corpos) { x0 = Math.min(x0, c.x); x1 = Math.max(x1, c.x); z0 = Math.min(z0, c.z); z1 = Math.max(z1, c.z); }
        if (conhecido) { x0 = Math.min(x0, ox); x1 = Math.max(x1, ox); z0 = Math.min(z0, oz); z1 = Math.max(z1, oz); }
        double mxw = (x0 + x1) / 2, mzw = (z0 + z1) / 2;
        // Os dois eixos usam a mesma escala: a direção no mapa é a direção do voo.
        double k = Math.min((b - a - 74) / Math.max(1, x1 - x0), (height - TOPO - 96) / Math.max(1, z1 - z0)) * zoom * (.86 + .14 * entra);
        float passo = 32 * zoom;
        for (float x = cx % passo; x < width; x += passo) g.fill(Math.round(x), TOPO, Math.round(x) + 1, height, 0x1448dbf1);
        for (float y = cy % passo; y < height; y += passo) g.fill(a, Math.round(y), b, Math.round(y) + 1, 0x1448dbf1);
        float r = Math.clamp((b - a) / 22f, 9f, 17f) * (float) Math.sqrt(zoom);
        float hx = cx + (float) ((ox - mxw) * k), hy = cy + (float) ((oz - mzw) * k);
        if (conhecido) for (var c : corpos) {
            boolean ativo = c.id.equals(marcado);
            if (c.id.equals(casa) || !ativo && c != foco) continue;
            float x = cx + (float) ((c.x - mxw) * k), y = cy + (float) ((c.z - mzw) * k), l = (float) Math.hypot(x - hx, y - hy), corre = s * 14 % 7;
            int cor = ativo ? MENTA : CIANO;
            for (float q = r * 1.4f + corre; q < l - r * 1.5f; q += 7) { float u = q / l; ponto(g, hx + (x - hx) * u, hy + (y - hy) * u, ativo ? 1.4f : 1f, alfa(cor, .35f + .6f * u)); }
        }
        g.nextStratum();
        for (var c : corpos) {
            float x = cx + (float) ((c.x - mxw) * k), y = cy + (float) ((c.z - mzw) * k); boolean sel = c == foco, em = sob(x - r - 3, y - r - 3, r * 2 + 6, r * 2 + 6);
            float q = r * (sel ? 1.25f : em ? 1.12f : 1);
            sprite(g, BRILHO, x, y, q * 2.3f, alfa(c.cor(), sel ? .75f : .4f));
            if (c.arte()) sprite(g, arte(c.id), 96, x, y, q, -1); else sprite(g, DISCO, x, y, q, c.cor());
            if (sel) circulo(g, x, y, q * 1.45f, 5, s * .5f, 1, alfa(CIANO, .9f));
            if (c.id.equals(marcado)) circulo(g, x, y, q * 1.7f, 9, -s * .4f, 1.4f, MENTA);
            String d = c.id.equals(casa) ? t("aqui") : c.distancia; int ny = Math.round(y + q * (sel ? 1.55f : 1.15f)) + 3;
            g.text(font, c.nome, Math.round(x) - font.width(c.nome) / 2, ny, sel ? MARFIM : NEVOA, true);
            if (!d.isEmpty() && (sel || em || zoom > 1.6f)) g.text(font, d, Math.round(x) - font.width(d) / 2, ny + 10, c.id.equals(casa) ? MENTA : OURO, true);
            zonas.add(new Zona(x - r - 3, y - r - 3, r * 2 + 6, r * 2 + 6, () -> escolher(c)));
        }
        if (conhecido && casa.isEmpty()) {
            // A nave no Espaço: um pulso no ponto em que ela está.
            float p = s % 1.6f / 1.6f; circulo(g, hx, hy, 4 + 14 * p, 4, 0, 1, alfa(MARFIM, .8f * (1 - p)));
            sprite(g, BRILHO, hx, hy, 9, alfa(CIANO, .9f)); sprite(g, arte("alvo"), 8, hx, hy, 5, MARFIM);
            g.text(font, t("nave"), Math.round(hx) - font.width(t("nave")) / 2, Math.round(hy) + 9, MARFIM, true);
        }
    }

    private void topo(GuiGraphicsExtractor g) {
        moldura(g, "painel", -3, -5, width + 6, TOPO + 3, 16);
        sprite(g, BRILHO, 14, 14, 12, alfa(CIANO, .8f)); sprite(g, arte("cheio_frota"), 32, 14, 14, 6, CIANO);
        g.text(font, title, 24, 10, MARFIM, false);
        int x = width - 25; boolean s = sob(x, 6, 17, 17);
        moldura(g, s ? "botao_sob" : "botao", x, 6, 17, 17, 5); sprite(g, arte("fechar"), 8, x + 8.5f, 14.5f, 4, s ? -1 : NEVOA); zonas.add(new Zona(x, 6, 17, 17, this::onClose));
        String a = marcado.isEmpty() ? t("sem_rota") : t("rota", corpos.stream().filter(c -> c.id.equals(marcado)).map(Corpo::nome).findFirst().orElse(marcado));
        int l = x - 34 - font.width(title); a = cabe(a, l); g.text(font, a, x - 8 - font.width(a), 10, marcado.isEmpty() ? APAGADO : MENTA, false);
    }

    private void lista(GuiGraphicsExtractor g) {
        int l = esquerda(), y0 = TOPO + 3, h = height - y0 - 3, x = 11, w = l - 19;
        moldura(g, "painel", 3, y0, l - 3, h, 16); g.text(font, t("destinos"), x + 2, y0 + 12, CIANO, false);
        int topo = y0 + 25, vis = h - 34, al = Math.clamp(vis / Math.max(1, corpos.size()), 21, 30); rola = Math.clamp(rola, 0, Math.max(0, corpos.size() * al - vis));
        g.enableScissor(4, topo, l - 2, topo + vis);
        for (int i = 0; i < corpos.size(); i++) {
            var c = corpos.get(i); int y = topo + i * al - Math.round(rola); if (y + al < topo || y > topo + vis) continue;
            boolean sel = c == foco, s = sob(x, y, w, al - 1) && my >= topo && my < topo + vis;
            moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, w, al - 1, 5);
            float my2 = y + (al - 1) / 2f;
            if (c.arte()) sprite(g, arte(c.id), 96, x + 12, my2, 7, -1); else sprite(g, DISCO, x + 12, my2, 6, c.cor());
            String d = c.id.equals(casa) ? t("aqui") : c.distancia; boolean duas = al >= 25 && !d.isEmpty(); int dw = duas ? 0 : font.width(d) + 4;
            g.text(font, cabe(c.nome, w - 32 - dw), x + 24, Math.round(my2) - (duas ? 9 : 4), sel ? MARFIM : s ? -1 : NEVOA, false);
            g.text(font, d, duas ? x + 24 : x + w - dw - 2, Math.round(my2) + (duas ? 1 : -4), c.id.equals(casa) ? MENTA : sel ? OURO : APAGADO, false);
            if (c.id.equals(marcado)) sprite(g, arte("certo"), 8, x + w - 9, Math.round(my2) - (duas ? 5 : 9) + .5f, 4, MENTA);
            float a = Math.max(y, topo), b = Math.min(y + al - 1, topo + vis); if (b > a) zonas.add(new Zona(x, a, w, b - a, () -> escolher(c)));
        }
        g.disableScissor();
    }

    private void ficha(GuiGraphicsExtractor g) {
        int l = direita(), x = width - l, y0 = TOPO + 3, h = height - y0 - 3, w = l - 28, tx = x + 12;
        moldura(g, "painel", x, y0, l - 3, h, 16);
        var c = foco; boolean aqui = c.id.equals(casa), ativo = c.id.equals(marcado); int cor = c.cor(), base = height - BASE;
        int r = Math.clamp((h - 190) / 2, 0, 40), y = y0 + 12;
        if (r >= 16) {
            float cx = x + (l - 3) / 2f, cy = y + r + 4; sprite(g, BRILHO, cx, cy, r * 1.9f, alfa(cor, .55f));
            if (c.arte()) sprite(g, arte(c.id + "_g"), 256, cx, cy, r, -1); else sprite(g, DISCO, cx, cy, r, cor);
            circulo(g, cx, cy, r * 1.22f, 6, System.currentTimeMillis() % 60000 / 1500f, 1, alfa(cor, .8f)); y += r * 2 + 18;
        }
        g.text(font, cabe(c.nome, w), tx, y, MARFIM, true); y += 12; g.fill(tx - 2, y, tx + w + 1, y + 1, alfa(cor, .7f)); y += 7;
        if (aqui) y = linha(g, t("distancia"), t("aqui"), MENTA, tx, y, w); else if (!c.distancia.isEmpty()) y = linha(g, t("distancia"), c.distancia, OURO, tx, y, w);
        y = linha(g, "X", "" + Math.round(c.x), MARFIM, tx, y, w); y = linha(g, "Y", "" + Math.round(c.y), MARFIM, tx, y, w); y = linha(g, "Z", "" + Math.round(c.z), MARFIM, tx, y, w);
        y = linha(g, t("entrada"), t("blocos", c.entrada), MENTA, tx, y, w) + 5;
        for (var q : font.split(Component.literal(t(aqui ? "dica.aqui" : espaco ? "dica.espaco" : conhecido ? "dica.solo" : "dica.fora")), w)) { if (y + 9 > base - 4) break; g.text(font, q, tx, y, NEVOA, false); y += 10; }
        boolean s = sob(tx - 2, base, w + 4, 22);
        moldura(g, ativo ? s ? "botao_sob" : "botao" : s ? "botao_cheio_sob" : "botao_cheio", tx - 2, base, w + 4, 22, 5);
        String n = t(ativo ? "limpar" : "marcar"); g.text(font, n, tx + w / 2 - font.width(n) / 2, base + 7, ativo ? s ? -1 : CIANO : 0xff06251d, false);
        zonas.add(new Zona(tx - 2, base, w + 4, 22, this::marcar));
    }
    private int linha(GuiGraphicsExtractor g, String a, String b, int cor, int x, int y, int w) { g.text(font, cabe(a, w - font.width(b) - 6), x, y, NEVOA, false); g.text(font, b, x + w - font.width(b), y, cor, false); return y + 12; }
}
