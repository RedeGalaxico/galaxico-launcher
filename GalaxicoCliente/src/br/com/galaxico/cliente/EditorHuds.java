package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;

/** Clique escolhe, arrastar move com ímã, a rodinha ou o canto muda o tamanho. A lista mostra e oculta. Salva ao fechar. */
public final class EditorHuds extends Screen {
    private static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff5c6b71;
    // Os números dos botões mudaram no 26.3 (o esquerdo é 1): usar sempre as constantes do jogo.
    static final int ESQUERDO = InputConstants.MOUSE_BUTTON_LEFT, DIREITO = InputConstants.MOUSE_BUTTON_RIGHT;
    private static final float IMA = 5;
    private static final int LARGO = 300, COLUNA = 97, LINHA = 13;

    private final Screen anterior;
    private Huds escolhido, pego, apontado;
    private boolean esticando, moveu, levandoCaixa, lista;
    private float dx, dy, inicioX, inicioY, caixaX = .5f, caixaY = .5f;
    private Float guiaX, guiaY;

    private record Botao(int x, int y, int w, Component texto, int cor, Runnable acao) {
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + 14; }
    }
    private final List<Botao> botoes = new ArrayList<>();

    public EditorHuds(Screen anterior) { super(Component.translatable("galaxico.huds.titulo")); this.anterior = anterior; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(anterior); }
    @Override public void removed() { Huds.salvar(); }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x50050a0e); }

    private static Component t(String chave) { return Component.translatable("galaxico.huds." + chave); }
    private static Component nome(Huds h) { return t("nome." + h.name().toLowerCase(Locale.ROOT)); }

    // ---- Caixa de ferramentas -------------------------------------------------

    private int caixaL() { return Math.min(LARGO, width - 4); }
    private int caixaA() { return 70 + (lista ? 6 + (Huds.values().length + 2) / 3 * LINHA : 0); }
    private int esquerda() { return Math.round(caixaX * Math.max(0, width - caixaL())); }
    private int topo() { return Math.round(caixaY * Math.max(0, height - caixaA())); }
    private boolean naCaixa(double mx, double my) { return mx >= esquerda() && mx < esquerda() + caixaL() && my >= topo() && my < topo() + caixaA(); }

    private int botao(int x, int y, Component texto, int cor, Runnable acao) {
        int w = Math.max(16, font.width(texto) + 10);
        botoes.add(new Botao(x, y, w, texto, cor, acao));
        return x + w + 3;
    }

    private void montar() {
        botoes.clear();
        int x0 = esquerda() + 6, y = topo(), x = x0;
        if (escolhido != null) {
            var h = escolhido;
            String s = nome(h).getString() + " · " + Math.round(h.escala * 100) + "%";
            x = x0 + Math.max(110, font.width(s) + 6);
            x = botao(x, y + 18, Component.literal("−"), MARFIM, () -> passo(h, -.05f));
            x = botao(x, y + 18, Component.literal("+"), MARFIM, () -> passo(h, .05f));
            x = botao(x, y + 18, t(h.oculto ? "mostrar" : "ocultar"), h.oculto ? MENTA : MARFIM, () -> h.oculto ^= true);
            botao(x, y + 18, t("voltar"), MARFIM, h::redefinir);
        }
        botao(x0, y + 35, t(Huds.caminho ? "caminho.sim" : "caminho.nao"), Huds.caminho ? MENTA : NEVOA, () -> Huds.caminho ^= true);
        x = botao(x0, y + 52, t("lista").copy().append(lista ? " −" : " +"), lista ? MENTA : MARFIM, () -> lista ^= true);
        x = botao(x, y + 52, t(Huds.ima ? "ima.sim" : "ima.nao"), Huds.ima ? MENTA : NEVOA, () -> Huds.ima ^= true);
        botao(x, y + 52, t("redefinir"), MARFIM, () -> { for (var h : Huds.values()) h.redefinir(); Telas.TAMANHOS.clear(); Huds.caminho = true; });
        int w = font.width(t("concluir")) + 10;
        botoes.add(new Botao(esquerda() + caixaL() - 6 - w, y + 52, w, t("concluir"), OURO, this::onClose));
    }

    private Huds naLista(double mx, double my) {
        int x = esquerda() + 5, y = topo() + 71;
        if (!lista || mx < x || my < y || mx >= x + COLUNA * 3) return null;
        int i = (int) ((my - y) / LINHA) * 3 + (int) ((mx - x) / COLUNA);
        return i < Huds.values().length ? Huds.values()[i] : null;
    }

    private void caixa(GuiGraphicsExtractor g, int mx, int my) {
        montar();
        int x = esquerda(), y = topo(), l = caixaL(), a = caixaA();
        g.fill(x, y, x + l, y + a, 0xf21a2227); g.fill(x, y, x + l, y + 2, CIANO);
        g.text(font, title, x + 6, y + 6, MENTA, false);
        var dica = t(escolhido == null ? "dica.mover" : "dica.ajustar");
        int livre = l - 18 - font.width(title);
        if (font.width(dica) <= livre) g.text(font, dica, x + l - 6 - font.width(dica), y + 6, NEVOA, false);
        if (escolhido != null) g.text(font, nome(escolhido).getString() + " · " + Math.round(escolhido.escala * 100) + "%", x + 6, y + 21, escolhido.oculto ? APAGADO : CIANO, false);
        else g.text(font, t("dica.escolher"), x + 6, y + 21, MARFIM, false);
        for (var b : botoes) {
            boolean em = b.sob(mx, my);
            g.fill(b.x, b.y, b.x + b.w, b.y + 14, em ? 0xff24414a : 0xff14282e);
            g.outline(b.x, b.y, b.w, 14, em ? CIANO : 0xff35474c);
            g.centeredText(font, b.texto, b.x + b.w / 2, b.y + 3, em ? MARFIM : b.cor);
        }
        if (!lista) return;
        var em = naLista(mx, my);
        for (var h : Huds.values()) {
            int cx = x + 5 + h.ordinal() % 3 * COLUNA, cy = y + 71 + h.ordinal() / 3 * LINHA;
            if (h == em || h == escolhido) g.fill(cx, cy, cx + COLUNA - 2, cy + LINHA - 1, h == em ? 0x4048dbf1 : 0x2048dbf1);
            g.outline(cx + 2, cy + 2, 8, 8, h.oculto ? APAGADO : MENTA);
            if (!h.oculto) g.fill(cx + 4, cy + 4, cx + 8, cy + 8, MENTA);
            g.text(font, font.plainSubstrByWidth(nome(h).getString(), COLUNA - 16), cx + 13, cy + 2, h.oculto ? APAGADO : h == escolhido ? CIANO : MARFIM, false);
        }
    }

    // ---- Painéis --------------------------------------------------------------

    private void tab(GuiGraphicsExtractor g, boolean soMedir) {
        var jogadores = minecraft.gui.hud.getTabList();
        TabHud.desenhar(g, ((br.com.galaxico.cliente.mixin.TabAccessor) jogadores).galaxico$jogadores(), jogadores, soMedir);
    }

    private void medir() {
        for (var h : Huds.values()) {
            if (h == Huds.TAB && h.visivel()) continue; // o painel mede a si mesmo
            var n = h.lugar(width, height);
            h.colocar(n[0], n[1], n[2], n[3], width, height);
        }
    }

    private static boolean dentro(Huds h, double mx, double my) { return mx >= h.x && my >= h.y && mx <= h.x + h.w && my <= h.y + h.h; }

    /** O já escolhido tem preferência; depois, o menor sob o mouse: um painel grande não esconde um pequeno. */
    private Huds sob(double mx, double my) {
        if (escolhido != null && !escolhido.oculto && dentro(escolhido, mx, my)) return escolhido;
        Huds melhor = null;
        for (var h : Huds.values())
            if (!h.oculto && dentro(h, mx, my) && (melhor == null || h.w * h.h < melhor.w * melhor.h)) melhor = h;
        return melhor;
    }
    private static boolean canto(Huds h, double mx, double my) {
        return h != null && !h.oculto && Math.abs(mx - (h.x + h.w)) <= 6 && Math.abs(my - (h.y + h.h)) <= 6;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var mc = Minecraft.getInstance();
        boolean tab = TabHud.ativo(mc) && mc.getConnection() != null;
        if (tab) tab(g, true);
        medir();
        g.nextStratum();
        boolean livre = pego == null && !levandoCaixa;
        apontado = !livre ? pego : naCaixa(mx, my) ? naLista(mx, my) : canto(escolhido, mx, my) ? escolhido : sob(mx, my);
        // O TAB é grande: aparece inteiro só quando está sendo ajustado.
        if (tab && !Huds.TAB.oculto && (apontado == Huds.TAB || escolhido == Huds.TAB)) { tab(g, false); g.nextStratum(); }
        for (var h : Huds.values()) if (h != apontado && h != escolhido) moldura(g, h);
        if (escolhido != null && escolhido != apontado) moldura(g, escolhido);
        if (apontado != null) moldura(g, apontado);
        if (guiaX != null) g.verticalLine(Math.min(width - 1, Math.round(guiaX)), -1, height, OURO);
        if (guiaY != null) g.horizontalLine(0, width, Math.min(height - 1, Math.round(guiaY)), OURO);
        g.nextStratum();
        // Some enquanto um painel é movido, para não atrapalhar.
        if (pego == null) caixa(g, mx, my);
        super.extractRenderState(g, mx, my, dt);
    }

    private void moldura(GuiGraphicsExtractor g, Huds h) {
        boolean e = h == escolhido, a = e || h == apontado;
        if (h.oculto && !a) return;
        int x = Math.round(h.x), y = Math.round(h.y), w = Math.round(h.w), alt = Math.round(h.h);
        int cor = h.oculto ? APAGADO : e ? OURO : CIANO;
        if (a) g.fill(x, y, x + w, y + alt, 0x2048dbf1);
        g.outline(x, y, w, alt, a ? cor : 0x6048dbf1);
        if (e && !h.oculto) g.fill(x + w - 4, y + alt - 4, x + w + 1, y + alt + 1, OURO);
        if (!a) return; // o nome só aparece sob o mouse ou no escolhido
        String s = nome(h).getString() + (h.oculto ? " · " + t("oculto").getString() : h.escala == 1 ? "" : " · " + Math.round(h.escala * 100) + "%");
        int lw = font.width(s) + 6, ly = y >= 12 ? y - 11 : y + alt + 12 <= height ? y + alt + 1 : y + 1, lx = Math.clamp(x, 0, Math.max(0, width - lw));
        g.fill(lx, ly, lx + lw, ly + 11, 0xf214282e);
        g.text(font, s, lx + 3, ly + 2, MARFIM, false);
    }

    // ---- Mouse e teclado ------------------------------------------------------

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        double mx = e.x(), my = e.y();
        boolean esquerdo = e.button() == ESQUERDO, direito = e.button() == DIREITO;
        if (!esquerdo && !direito) return false;
        if (naCaixa(mx, my)) {
            if (!esquerdo) return true;
            montar();
            for (var b : botoes) if (b.sob(mx, my)) { clique(); b.acao.run(); return true; }
            var h = naLista(mx, my);
            if (h != null) {
                clique();
                boolean marca = (mx - esquerda() - 5) % COLUNA < 12;
                if (marca) h.oculto ^= true;
                escolhido = h;
                return true;
            }
            levandoCaixa = true; dx = (float) mx - esquerda(); dy = (float) my - topo();
            return true;
        }
        medir();
        boolean c = canto(escolhido, mx, my);
        var h = c ? escolhido : sob(mx, my);
        escolhido = h;
        if (h == null) return true;
        if (direito) { h.oculto = true; return true; }
        pego = h; esticando = c; moveu = false;
        inicioX = (float) mx; inicioY = (float) my; dx = inicioX - h.x; dy = inicioY - h.y;
        return true;
    }
    private void clique() {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double ax, double ay) {
        float mx = (float) e.x(), my = (float) e.y();
        if (levandoCaixa) {
            caixaX = Math.clamp((mx - dx) / Math.max(1, width - caixaL()), 0f, 1f);
            caixaY = Math.clamp((my - dy) / Math.max(1, height - caixaA()), 0f, 1f);
            return true;
        }
        if (pego == null) return false;
        if (!moveu && Math.hypot(mx - inicioX, my - inicioY) < 2) return true; // um clique tremido não tira do lugar
        moveu = true; guiaX = guiaY = null;
        if (esticando) {
            float w0 = pego.w / pego.escala, h0 = pego.h / pego.escala;
            escalar(pego, Math.max((mx - pego.x) / w0, (my - pego.y) / h0), pego.x, pego.y);
            return true;
        }
        float x = mx - dx, y = my - dy;
        if (Huds.ima != minecraft.hasControlDown()) { // Ctrl inverte o ímã enquanto segurado
            var r = encaixar(x, pego.w, true); x += r[0]; if (r[1] >= 0) guiaX = r[1];
            r = encaixar(y, pego.h, false); y += r[0]; if (r[1] >= 0) guiaY = r[1];
        }
        pego.mover(x, y, width, height);
        return true;
    }

    /** Procura o alinhamento mais próximo das bordas e do centro, com a tela e com os outros painéis. Devolve {ajuste, linha}. */
    private float[] encaixar(float p, float tamanho, boolean horizontal) {
        float tela = horizontal ? width : height;
        float[] melhor = {0, -1}; float perto = IMA;
        var linhas = new ArrayList<Float>(List.of(0f, tela / 2, tela));
        for (var h : Huds.values()) {
            if (h == pego || h.oculto || h == Huds.TAB || h.barra() && !h.visivel()) continue;
            float a = horizontal ? h.x : h.y, s = horizontal ? h.w : h.h;
            linhas.add(a); linhas.add(a + s / 2); linhas.add(a + s);
        }
        for (float linha : linhas) for (int k = 0; k < 3; k++) {
            float d = linha - (p + tamanho * k / 2);
            if (Math.abs(d) < perto) { perto = Math.abs(d); melhor = new float[] {d, linha}; }
        }
        return melhor;
    }

    private void passo(Huds h, float quanto) {
        medir();
        float nova = Math.clamp(h.escala + quanto, Huds.MIN, Huds.MAX), k = nova / h.escala;
        escalar(h, nova, h.x + h.w * (1 - k) / 2, h.y + h.h * (1 - k) / 2); // cresce a partir do centro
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
        return false;
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy == 0) return false;
        medir();
        var h = pego != null ? pego : naCaixa(mx, my) ? escolhido : sob(mx, my);
        if (h == null || h.oculto) return false;
        escolhido = h;
        passo(h, sy > 0 ? .05f : -.05f);
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        var h = escolhido;
        if (h != null && !h.oculto && (e.isLeft() || e.isRight() || e.isUp() || e.isDown())) {
            medir();
            float n = e.hasControlDown() ? 10 : 1;
            h.mover(h.x + (e.isLeft() ? -n : e.isRight() ? n : 0), h.y + (e.isUp() ? -n : e.isDown() ? n : 0), width, height);
            return true;
        }
        if (h != null && (e.key() == InputConstants.KEY_H || e.key() == InputConstants.KEY_DELETE)) { h.oculto ^= true; return true; }
        return super.keyPressed(e);
    }
}
