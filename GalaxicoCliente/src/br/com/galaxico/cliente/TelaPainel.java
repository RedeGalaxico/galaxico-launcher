package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Base da ajuda e da loja: painel do mapa de missões, busca sempre pronta para escrever, colunas que rolam. */
abstract class TelaPainel extends Screen {
    static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff7d8d94, PERIGO = 0xffff7d6b;
    static final int COMUM = 0, CHEIO = 1, SELECIONADO = 2, TOPO = 34;

    /** Área que responde ao clique. O desenho já foi feito por quem a criou. */
    private record Zona(int x, int y, int w, int h, Runnable acao) { boolean sob(double a, double b) { return a >= x && a < x + w && b >= y && b < y + h; } }
    /** Uma coluna que rola com a roda do mouse, em pixels. */
    static final class Rolagem { float pos, alvo; int max, x, y, w, h; void zerar() { pos = alvo = 0; } }

    private final List<Zona> zonas = new ArrayList<>();
    private final List<Rolagem> colunas = new ArrayList<>();
    private int corteTopo = -1, corteBase;
    private boolean focado;
    final StringBuilder busca = new StringBuilder();
    int mx, my, px, py, pw, ph;
    String dica;

    TelaPainel(Component titulo) { super(titulo); }

    static JsonObject abrir(byte[] bruto) throws IOException {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            return JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(z.readNBytes(4 << 20)), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    static String normal(String s) { return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", " ").strip(); }
    /** 0 a 3, do mais ao menos parecido; -1 quando não combina. Aceita uma letra errada em palavras de quatro letras ou mais. */
    static int nota(String titulo, String tudo, String q) {
        if (q.isEmpty()) return 0;
        if (titulo.equals(q)) return 0;
        if (titulo.startsWith(q)) return 1;
        var termos = q.split(" "); String b = " " + tudo;
        if (Arrays.stream(termos).allMatch(t -> b.contains(" " + t))) return (" " + titulo).contains(" " + termos[0]) ? 1 : 2;
        return Arrays.stream(termos).allMatch(b::contains) ? 3 : -1;
    }
    static boolean quase(String tudo, String q) {
        return Arrays.stream(q.split(" ")).allMatch(t -> tudo.contains(t) || t.length() > 3 && Arrays.stream(tudo.split(" ")).anyMatch(p -> perto(p, t)));
    }
    private static boolean perto(String p, String t) {
        if (p.length() > t.length() + 1) p = p.substring(0, t.length());
        if (Math.abs(p.length() - t.length()) > 1) return false;
        int i = 0; while (i < p.length() && i < t.length() && p.charAt(i) == t.charAt(i)) i++;
        String a = p.substring(i), b = t.substring(i);
        return a.isEmpty() || b.isEmpty() || a.substring(1).equals(b.substring(1)) || a.substring(1).equals(b) || b.substring(1).equals(a)
            || a.length() > 1 && b.length() > 1 && a.charAt(0) == b.charAt(1) && a.charAt(1) == b.charAt(0) && a.substring(2).equals(b.substring(2));
    }
    private static final Map<String, ItemStack> FIGURAS = new HashMap<>();
    static ItemStack figura(String id) {
        return FIGURAS.computeIfAbsent(id, k -> {
            var i = Identifier.tryParse(k); if (i == null) return ItemStack.EMPTY;
            if (i.getNamespace().equals("minecraft")) return new ItemStack(BuiltInRegistries.ITEM.getValue(i));
            var s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, i); return s;
        });
    }

    // ---- Desenho ----

    abstract void miolo(GuiGraphicsExtractor g);
    abstract void digitou();
    /** Depois do título, na barra de cima. Devolve onde a busca pode terminar. */
    abstract int cabecalho(GuiGraphicsExtractor g, int direita);
    abstract String vazio();
    int larguraMaxima() { return 560; }
    int alturaMaxima() { return 312; }
    /** Telas curtas não têm o campo de busca. */
    boolean buscavel() { return true; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        this.mx = mx; this.my = my; zonas.clear(); colunas.clear(); dica = null;
        g.fill(0, 0, width, height, 0xa005080f);
        pw = Math.min(larguraMaxima(), width - 8); ph = Math.min(alturaMaxima(), height - 8); px = (width - pw) / 2; py = (height - ph) / 2;
        MapaMissoes.moldura(g, "painel", px, py, pw, ph, 16);
        String t = title.getString(); g.text(font, t, px + 15, py + 14, MARFIM, true);
        int dir = px + pw - 27; botao(g, dir, py + 9, 17, 17, "", COMUM, MARFIM, this::onClose);
        MapaMissoes.sprite(g, MapaMissoes.arte("fechar"), 8, dir + 8.5f, py + 17.5f, 4, NEVOA);
        dir = cabecalho(g, dir - 5);
        int bx = px + 15 + font.width(t) + 10; if (buscavel()) campo(g, bx, py + 9, dir - bx);
        g.fill(px + 10, py + TOPO - 3, px + pw - 10, py + TOPO - 2, 0xff1c5b55);
        for (var r : colunas) r.max = 0;
        miolo(g);
        if (dica != null) balao(g, dica);
    }
    private void campo(GuiGraphicsExtractor g, int x, int y, int w) {
        MapaMissoes.moldura(g, "botao_sel", x, y, w, 17, 5);
        String s = busca.toString(); boolean nada = s.isEmpty();
        int lim = w - 24; while (font.width(s) > lim && !s.isEmpty()) s = s.substring(1);
        g.text(font, nada ? cabe(vazio(), lim) : s, x + 7, y + 5, nada ? APAGADO : MARFIM, false);
        if (System.currentTimeMillis() / 500 % 2 == 0) g.fill(x + 7 + (nada ? 0 : font.width(s) + 1), y + 4, x + 8 + (nada ? 0 : font.width(s) + 1), y + 13, MENTA);
        if (!nada) { MapaMissoes.sprite(g, MapaMissoes.arte("fechar"), 8, x + w - 9, y + 8.5f, 3, sob(x + w - 17, y, 17, 17) ? -1 : NEVOA); zona(x + w - 17, y, 17, 17, () -> { busca.setLength(0); digitou(); }); }
    }
    boolean sob(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h && (corteTopo < 0 || my >= corteTopo && my < corteBase); }
    void zona(int x, int y, int w, int h, Runnable r) {
        if (corteTopo >= 0) { int a = Math.max(y, corteTopo), b = Math.min(y + h, corteBase); if (b <= a) return; y = a; h = b - a; }
        zonas.add(new Zona(x, y, w, h, r));
    }
    String cabe(String t, int w) { return font.width(t) <= w ? t : font.plainSubstrByWidth(t, Math.max(0, w - 6)) + "…"; }
    void escrever(GuiGraphicsExtractor g, String t, int x, int y, int w, int c) { g.text(font, cabe(t, w), x, y, c, false); }
    /** Parágrafo; devolve a linha seguinte. */
    int texto(GuiGraphicsExtractor g, String t, int x, int y, int w, int c) { for (var l : font.split(Component.literal(t), w)) { g.text(font, l, x, y, c, false); y += 10; } return y; }
    void botao(GuiGraphicsExtractor g, int x, int y, int w, int h, String t, int tipo, int cor, Runnable r) {
        boolean s = r != null && sob(x, y, w, h);
        MapaMissoes.moldura(g, tipo == CHEIO && r != null ? s ? "botao_cheio_sob" : "botao_cheio" : tipo == SELECIONADO ? "botao_sel" : s ? "botao_sob" : "botao", x, y, w, h, 5);
        String q = cabe(t, w - 6); g.text(font, q, x + (w - font.width(q)) / 2, y + (h - 8) / 2 + (h % 2), r == null && tipo != SELECIONADO ? APAGADO : tipo == CHEIO ? 0xff06251d : s ? -1 : cor, false);
        if (r != null) zona(x, y, w, h, r);
    }
    /** Desenha dentro de uma coluna que rola. O conteúdo devolve a altura que ocupou. */
    void coluna(GuiGraphicsExtractor g, Rolagem r, int x, int y, int w, int h, java.util.function.IntUnaryOperator desenho) {
        r.x = x; r.y = y; r.w = w; r.h = h; r.alvo = Math.clamp(r.alvo, 0, Math.max(0, r.max)); r.pos += (r.alvo - r.pos) * .5f; if (Math.abs(r.alvo - r.pos) < .6f) r.pos = r.alvo;
        int ini = y - Math.round(r.pos);
        g.enableScissor(x, y, x + w, y + h); corteTopo = y; corteBase = y + h;
        int alto = desenho.applyAsInt(ini) - ini; corteTopo = -1; g.disableScissor();
        r.max = Math.max(0, alto - h); r.alvo = Math.min(r.alvo, r.max); colunas.add(r);
        if (r.max > 0) { int b = Math.max(12, h * h / alto), p = y + Math.round((h - b) * r.pos / r.max); g.fill(x + w - 2, y, x + w - 1, y + h, 0x30ffffff); g.fill(x + w - 2, p, x + w - 1, p + b, CIANO); }
    }
    static void mostrar(Rolagem r, int y, int alto) { if (y < r.alvo) r.alvo = Math.max(0, y); else if (y + alto > r.alvo + r.h) r.alvo = y + alto - r.h; }
    private void balao(GuiGraphicsExtractor g, String t) {
        g.nextStratum(); var ls = font.split(Component.literal(t), 190); int w = 0; for (var l : ls) w = Math.max(w, font.width(l));
        int h = ls.size() * 10 + 13, x = Math.clamp(mx + 10, 2, Math.max(2, width - w - 18)), y = my + 14 + h > height ? Math.max(2, my - h - 6) : my + 14;
        MapaMissoes.moldura(g, "caixa", x, y, w + 16, h, 6);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), x + 8, y + 7 + i * 10, i == 0 ? MARFIM : NEVOA, false);
    }

    // ---- Comandos ----

    @Override protected void init() { super.init(); if (!focado) { focado = true; minecraft.textInputManager().startTextInput(this); } }
    @Override public void removed() { if (focado) { focado = false; minecraft.textInputManager().stopTextInput(this); } super.removed(); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (int i = zonas.size() - 1; i >= 0; i--) if (zonas.get(i).sob(e.x(), e.y())) { Sons.tocar("toque"); zonas.get(i).acao.run(); return true; }
        return true;
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (var r : colunas) if (mx >= r.x && mx < r.x + r.w && my >= r.y && my < r.y + r.h) { r.alvo = Math.clamp(r.alvo - (float) sy * 26, 0, r.max); return true; }
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (!buscavel()) return true;
        String c = e.codepointAsString();
        if (busca.length() < 40 && !c.equals("§") && !Character.isISOControl(c.codePointAt(0)) && !(busca.isEmpty() && c.isBlank())) { busca.append(c); digitou(); }
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_BACKSPACE) { if (!busca.isEmpty()) { busca.setLength(e.hasControlDown() ? 0 : busca.offsetByCodePoints(busca.length(), -1)); digitou(); } return true; }
        return super.keyPressed(e);
    }
    @Override public boolean isPauseScreen() { return false; }
}
