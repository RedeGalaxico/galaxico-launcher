package br.com.galaxico.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Arrastar move, a rodinha ou o canto muda o tamanho e o botão direito volta ao original. Salva ao fechar. */
public final class EditorHuds extends Screen {
    private static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53;
    private static final float IMA = 5;
    private final Screen anterior;
    private Huds pego;
    private float caixaX = .5f, caixaY = -1;
    private boolean levandoCaixa;
    private boolean esticando;
    private float dx, dy;
    private Float guiaX, guiaY;

    public EditorHuds(Screen anterior) { super(Component.translatable("galaxico.huds.titulo")); this.anterior = anterior; }

    @Override protected void init() {
        int y = topo() + 66;
        addRenderableWidget(Button.builder(Component.translatable("galaxico.huds.redefinir"), b -> { for (var h : Huds.values()) h.redefinir(); Telas.TAMANHOS.clear(); }).bounds(meio() - 102, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("galaxico.huds.concluir"), b -> onClose()).bounds(meio() + 2, y, 100, 20).build());
    }
    private int topo() { return caixaY < 0 ? Math.max(4, height - 200) : Math.round(caixaY * Math.max(0, height - 94)); }
    private int meio() { int l = meiaLargura(); return l + Math.round(caixaX * Math.max(0, width - 2 * l)); }
    private int meiaLargura() {
        int w = 212;
        for (var k : new String[] {"ajuda1", "ajuda2", "ajuda3"}) w = Math.max(w, font.width(Component.translatable("galaxico.huds." + k)));
        return w / 2 + 12;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(anterior); }
    @Override public void removed() { Huds.salvar(); }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x50050a0e); }

    private void tab(GuiGraphicsExtractor g, boolean soMedir) {
        var lista = minecraft.gui.hud.getTabList();
        TabHud.desenhar(g, ((br.com.galaxico.cliente.mixin.TabAccessor) lista).galaxico$jogadores(), lista, soMedir);
    }

    private void medir() {
        for (var h : Huds.values()) {
            if (h == Huds.TAB && h.visivel()) continue; // o painel mede a si mesmo
            var n = h.lugar(width, height);
            h.colocar(n[0], n[1], n[2], n[3], width, height);
        }
    }

    /** O menor sob o mouse ganha: um painel grande não esconde um pequeno. */
    private Huds sob(double mx, double my) {
        Huds melhor = null;
        for (var h : Huds.values())
            if (mx >= h.x && my >= h.y && mx <= h.x + h.w && my <= h.y + h.h && (melhor == null || h.w * h.h < melhor.w * melhor.h)) melhor = h;
        return melhor;
    }
    private static boolean canto(Huds h, double mx, double my) {
        return h != null && Math.abs(mx - (h.x + h.w)) <= 7 && Math.abs(my - (h.y + h.h)) <= 7;
    }
    private Huds cantoSob(double mx, double my) {
        for (var h : Huds.values()) if (canto(h, mx, my)) return h;
        return null;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var mc = Minecraft.getInstance();
        boolean tab = TabHud.ativo(mc) && mc.getConnection() != null;
        if (tab) tab(g, true);
        medir();
        g.nextStratum();
        var alvo = pego != null ? pego : cantoSob(mx, my) != null ? cantoSob(mx, my) : sob(mx, my);
        // O TAB é grande: aparece inteiro só quando está sendo ajustado.
        if (tab && alvo == Huds.TAB) { tab(g, false); g.nextStratum(); }
        for (var h : Huds.values()) {
            boolean a = h == alvo;
            int x = Math.round(h.x), y = Math.round(h.y), w = Math.round(h.w), alt = Math.round(h.h);
            if (a || h != Huds.TAB && h != Huds.PLACAR) g.fill(x, y, x + w, y + alt, a ? 0x2048dbf1 : 0x1448dbf1);
            g.outline(x, y, w, alt, a ? CIANO : 0x8048dbf1);
            g.fill(x + w - 4, y + alt - 4, x + w + 1, y + alt + 1, a ? OURO : 0xc048dbf1);
            String s = h.nome + (h.escala == 1 ? "" : " · " + Math.round(h.escala * 100) + "%");
            int lw = font.width(s) + 6, ly = y >= 12 ? y - 11 : y + alt + 12 <= height ? y + alt + 1 : y + 1, lx = Math.clamp(x, 0, Math.max(0, width - lw));
            if (h == Huds.AVISOS || h == Huds.ITENS) { lx = x + w + 3; ly = y + (alt - 11) / 2; }
            // Caixas pequenas e vizinhas mostram o nome só sob o mouse.
            if (!a && w < lw - 4 && h != Huds.AVISOS) continue;
            g.fill(lx, ly, lx + lw, ly + 11, a ? 0xf214282e : 0xb0121b20);
            g.text(font, s, lx + 3, ly + 2, a ? 0xfffff1d5 : 0xffb9cdd3, false);
        }
        if (guiaX != null) g.verticalLine(Math.round(guiaX), 0, height, OURO);
        if (guiaY != null) g.horizontalLine(0, width, Math.round(guiaY), OURO);
        g.nextStratum();
        int cy = topo() + 28, l = meiaLargura() * 2, x = meio() - l / 2;
        g.fill(x, cy - 28, x + l, cy + 66, 0xf21a2227); g.fill(x, cy - 28, x + l, cy - 26, CIANO);
        g.centeredText(font, title, meio(), cy - 20, MENTA);
        g.centeredText(font, Component.translatable("galaxico.huds.ajuda1"), meio(), cy - 5, 0xfffff1d5);
        g.centeredText(font, Component.translatable("galaxico.huds.ajuda2"), meio(), cy + 7, 0xffb9cdd3);
        g.centeredText(font, Component.translatable("galaxico.huds.ajuda3"), meio(), cy + 19, 0xffb9cdd3);
        super.extractRenderState(g, mx, my, dt);
    }

    private boolean noAviso(double mx, double my) { return Math.abs(mx - meio()) <= meiaLargura() && my >= topo() && my <= topo() + 94; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (super.mouseClicked(e, duplo)) return true;
        if (noAviso(e.x(), e.y())) {
            levandoCaixa = e.button() == 0; dx = (float) e.x() - meio(); dy = (float) e.y() - topo();
            return true;
        }
        medir();
        var c = cantoSob(e.x(), e.y()); var h = c != null ? c : sob(e.x(), e.y());
        if (h == null) return false;
        if (e.button() == 1) { h.redefinir(); return true; }
        if (e.button() != 0) return false;
        pego = h; esticando = c != null; dx = (float) e.x() - h.x; dy = (float) e.y() - h.y;
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double mx, double my) {
        if (levandoCaixa) {
            int l = meiaLargura();
            caixaX = Math.clamp(((float) e.x() - dx - l) / Math.max(1, width - 2 * l), 0f, 1f);
            caixaY = Math.clamp(((float) e.y() - dy) / Math.max(1, height - 94), 0f, 1f);
            rebuildWidgets();
            return true;
        }
        if (pego == null) return super.mouseDragged(e, mx, my);
        guiaX = guiaY = null;
        if (esticando) {
            float w0 = pego.w / pego.escala, h0 = pego.h / pego.escala, x = pego.x, y = pego.y;
            escalar(pego, (float) Math.max((e.x() - x) / w0, (e.y() - y) / h0), x, y);
            return true;
        }
        float x = (float) e.x() - dx, y = (float) e.y() - dy;
        float cx = (width - pego.w) / 2, cy = (height - pego.h) / 2;
        if (Math.abs(x - cx) < IMA) { x = cx; guiaX = width / 2f; } else if (Math.abs(x) < IMA) x = 0; else if (Math.abs(width - pego.w - x) < IMA) x = width - pego.w;
        if (Math.abs(y - cy) < IMA) { y = cy; guiaY = height / 2f; } else if (Math.abs(y) < IMA) y = 0; else if (Math.abs(height - pego.h - y) < IMA) y = height - pego.h;
        pego.mover(x, y, width, height);
        return true;
    }

    private void escalar(Huds h, float nova, float x, float y) {
        float antes = h.escala, w0 = h.w / antes, h0 = h.h / antes;
        nova = Math.clamp(Math.round(nova * 20) / 20f, Huds.MIN, Math.max(Huds.MIN, Math.min(Huds.MAX, Math.min(width / w0, height / h0))));
        h.escala = nova; h.w = w0 * nova; h.h = h0 * nova;
        h.mover(x, y, width, height);
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (levandoCaixa) { levandoCaixa = false; return true; }
        if (pego != null) { pego = null; guiaX = guiaY = null; Huds.salvar(); return true; }
        return super.mouseReleased(e);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        medir();
        var h = pego != null ? pego : noAviso(mx, my) ? null : sob(mx, my);
        if (h == null || sy == 0) return false;
        float nova = h.escala + (sy > 0 ? .05f : -.05f), k = Math.clamp(nova, Huds.MIN, Huds.MAX) / h.escala;
        escalar(h, nova, h.x + h.w * (1 - k) / 2, h.y + h.h * (1 - k) / 2); // cresce a partir do centro
        return true;
    }
}
