package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;

/** Clique escolhe, arrastar move com ímã, a rodinha ou o canto muda o tamanho. A caixa mostra, oculta e ajusta as bancadas. Salva ao fechar. */
public final class EditorHuds extends Screen {
    private static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff5c6b71;
    // Os números dos botões mudaram no 26.3 (o esquerdo é 1): usar sempre as constantes do jogo.
    static final int ESQUERDO = InputConstants.MOUSE_BUTTON_LEFT, DIREITO = InputConstants.MOUSE_BUTTON_RIGHT;
    private static final float IMA = 5;
    private static final int LARGO = 300, COLUNA = 97, LINHA = 13;

    private final Screen anterior;
    private Huds escolhido, pego, apontado;
    private boolean esticando, moveu, levandoCaixa;
    /** A caixa sempre volta visível: nada disto é salvo. */
    private boolean painel = true, bancadas, soEdicao, isolado;
    private int rolagem;
    private final List<Telas.Tela> telas = Telas.conhecidas();
    private Telas.Tela telaEscolhida;
    private float dx, dy, inicioX, inicioY, caixaX = .5f, caixaY = .5f;
    private Float guiaX, guiaY;

    private record Botao(int x, int y, int w, int a, Component texto, int cor, Runnable acao) {
        Botao(int x, int y, int w, Component texto, int cor, Runnable acao) { this(x, y, w, 14, texto, cor, acao); }
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + a; }
    }
    private final List<Botao> botoes = new ArrayList<>();

    public EditorHuds(Screen anterior) { super(Component.translatable("galaxico.huds.titulo")); this.anterior = anterior; previas(); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(anterior); }
    @Override public void removed() { Huds.NA_EDICAO.clear(); Huds.COM_PREVIA.clear(); Huds.salvar(); }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { g.fill(0, 0, width, height, 0x50050a0e); }

    private static Component t(String chave) { return Component.translatable("galaxico.huds." + chave); }
    private static Component nome(Huds h) { return t("nome." + h.name().toLowerCase(Locale.ROOT)); }

    // ---- Caixa de ferramentas -------------------------------------------------

    private static final int LISTA_Y = 84, ALTO = 193, TELAS_Y = 36, TELAS_N = 10, TELAS_LINHA = 14;

    private int caixaL() { return Math.min(LARGO, width - 4); }
    private int caixaA() { return ALTO; }
    private int esquerda() { return Math.round(caixaX * Math.max(0, width - caixaL())); }
    private int topo() { return Math.round(caixaY * Math.max(0, height - caixaA())); }
    private boolean naCaixa(double mx, double my) { return painel && mx >= esquerda() && mx < esquerda() + caixaL() && my >= topo() && my < topo() + caixaA(); }

    private int botao(int x, int y, Component texto, int cor, Runnable acao) {
        int w = Math.max(16, font.width(texto) + 10);
        botoes.add(new Botao(x, y, w, texto, cor, acao));
        return x + w + 3;
    }
    private void direita(int fim, int y, Component texto, int cor, Runnable acao) { botao(fim - Math.max(16, font.width(texto) + 10), y, texto, cor, acao); }

    private void montar() {
        botoes.clear();
        if (!painel) return;
        int x0 = esquerda() + 6, fim = esquerda() + caixaL() - 6, y = topo();
        direita(fim, y + 3, t("painel.esconder"), OURO, () -> painel = false);
        int x = botao(x0, y + 19, t("aba.elementos"), bancadas ? NEVOA : MENTA, () -> bancadas = false);
        botao(x, y + 19, t("aba.bancadas"), bancadas ? MENTA : NEVOA, () -> bancadas = true);
        direita(fim, y + 19, t("concluir"), OURO, this::onClose);
        if (bancadas) { montarTelas(x0, fim, y); return; }
        x = x0 + font.width(t("modo")) + 5;
        x = botao(x, y + 35, t("modo.jogo"), soEdicao ? NEVOA : MENTA, () -> soEdicao = false);
        botao(x, y + 35, t("modo.edicao"), soEdicao ? OURO : NEVOA, () -> soEdicao = true);
        x = botao(x0, y + 51, t("ocultar.tudo"), MARFIM, this::ocultarTudo);
        x = botao(x, y + 51, t("exibir.tudo"), MARFIM, this::exibirTudo);
        botao(x, y + 51, t("so.este"), escolhido == null ? APAGADO : isolado ? OURO : MARFIM, () -> { if (isolado) exibirNaEdicao(); else if (escolhido != null) isolar(escolhido); });
        if (escolhido != null) {
            var h = escolhido;
            direita(fim, y + 67, t("voltar"), MARFIM, () -> { h.redefinir(); Huds.NA_EDICAO.remove(h); });
            x = fim - font.width(t("voltar")) - 13;
            var troca = t(h.some() ? "mostrar" : "ocultar");
            direita(x, y + 67, troca, h.some() ? MENTA : MARFIM, () -> alternar(h));
            x -= font.width(troca) + 13;
            direita(x, y + 67, Component.literal("+"), MARFIM, () -> passo(h, .05f));
            direita(x - 19, y + 67, Component.literal("−"), MARFIM, () -> passo(h, -.05f));
        }
        x = botao(x0, y + 163, t(Huds.ima ? "ima.sim" : "ima.nao"), Huds.ima ? MENTA : NEVOA, () -> Huds.ima ^= true);
        botao(x, y + 163, t(Huds.caminho ? "caminho.sim" : "caminho.nao"), Huds.caminho ? MENTA : NEVOA, () -> Huds.caminho ^= true);
        direita(fim, y + 163, t("redefinir"), MARFIM, () -> {
            for (var h : Huds.values()) h.redefinir();
            exibirNaEdicao(); Telas.TAMANHOS.clear(); Huds.caminho = true;
        });
    }

    // ---- Aba das bancadas -----------------------------------------------------

    private void montarTelas(int x0, int fim, int y) {
        rolagem = Math.clamp(rolagem, 0, Math.max(0, telas.size() - TELAS_N));
        for (int i = 0; i < TELAS_N && i + rolagem < telas.size(); i++) {
            var tela = telas.get(i + rolagem); String k = tela.chave(); int ly = y + TELAS_Y + i * TELAS_LINHA, n = Telas.tamanho(k);
            boolean proprio = Telas.TAMANHOS.containsKey(k);
            botoes.add(new Botao(x0 + 116, ly, 14, 13, Component.literal("−"), n > 1 ? MARFIM : APAGADO, () -> { telaEscolhida = tela; Telas.escolher(k, -1); }));
            botoes.add(new Botao(x0 + 146, ly, 14, 13, Component.literal("+"), n < Telas.limite() ? MARFIM : APAGADO, () -> { telaEscolhida = tela; Telas.escolher(k, 1); }));
            if (proprio) botoes.add(new Botao(x0 + 163, ly, 14, 13, Component.literal("×"), OURO, () -> { telaEscolhida = tela; Telas.escolher(k, 0); }));
        }
        botao(x0, y + 177, t("telas.padrao"), Telas.TAMANHOS.isEmpty() ? APAGADO : MARFIM, () -> { Telas.TAMANHOS.clear(); Huds.salvar(); });
    }
    private Telas.Tela linhaTela(double mx, double my) {
        int x = esquerda() + 5, y = topo() + TELAS_Y;
        if (!painel || !bancadas || mx < x || mx > x + 180 || my < y || my >= y + TELAS_N * TELAS_LINHA) return null;
        int i = (int) ((my - y) / TELAS_LINHA) + rolagem;
        return i < telas.size() ? telas.get(i) : null;
    }
    private void caixaTelas(GuiGraphicsExtractor g, int mx, int my) {
        int x = esquerda() + 6, y = topo(), fim = esquerda() + caixaL() - 6; var em = linhaTela(mx, my);
        for (int i = 0; i < TELAS_N && i + rolagem < telas.size(); i++) {
            var tela = telas.get(i + rolagem); int ly = y + TELAS_Y + i * TELAS_LINHA;
            if (tela == em || tela.equals(telaEscolhida)) g.fill(x - 2, ly, x + 179, ly + 13, tela == em ? 0x4048dbf1 : 0x2048dbf1);
            boolean proprio = Telas.TAMANHOS.containsKey(tela.chave());
            g.text(font, cortar(tela.nome(), 113), x, ly + 3, proprio ? MENTA : MARFIM, false);
            g.centeredText(font, "" + Telas.tamanho(tela.chave()), x + 138, ly + 3, proprio ? MENTA : NEVOA);
        }
        if (telas.size() > TELAS_N) { // posição na lista
            int alto = TELAS_N * TELAS_LINHA - 1, h = Math.max(12, alto * TELAS_N / telas.size()), ty = y + TELAS_Y + (alto - h) * rolagem / (telas.size() - TELAS_N);
            g.fill(x + 181, y + TELAS_Y, x + 183, y + TELAS_Y + alto, 0xff14282e); g.fill(x + 181, ty, x + 183, ty + h, CIANO);
        }
        // Miniatura da tela inteira com a bancada na proporção verdadeira.
        int px = x + 188, pl = fim - px, pa = Math.min(90, Math.round(pl * height / (float) width)), py = y + TELAS_Y;
        g.fill(px, py, px + pl, py + pa, 0xff0b1216); g.outline(px, py, pl, pa, 0xff35474c);
        var s = em != null ? em : telaEscolhida;
        if (s == null) { g.textWithWordWrap(font, t("telas.dica"), px, py + pa + 5, pl, NEVOA, false); return; }
        float k = Telas.tamanho(s.chave()) * pl / (float) minecraft.getWindow().getWidth();
        int w = Math.min(pl - 2, Math.round(s.l() * k)), a = Math.min(pa - 2, Math.round(s.a() * k)), cx = px + pl / 2, cy = py + pa / 2;
        g.fill(cx - w / 2, cy - a / 2, cx - w / 2 + w, cy - a / 2 + a, 0xff29464e); g.outline(cx - w / 2, cy - a / 2, w, a, MENTA);
        boolean proprio = Telas.TAMANHOS.containsKey(s.chave());
        g.textWithWordWrap(font, Component.literal(s.nome()), px, py + pa + 5, pl, MARFIM, false);
        g.text(font, Component.translatable("galaxico.telas.tamanho").append(" " + Telas.tamanho(s.chave()) + "/" + Telas.limite()), px, py + pa + 28, proprio ? MENTA : NEVOA, false);
        if (!proprio) g.text(font, t("telas.igual"), px, py + pa + 39, NEVOA, false);
    }
    /** O contorno da bancada no tamanho em que ela vai abrir. */
    private void contorno(GuiGraphicsExtractor g, int mx, int my) {
        var s = linhaTela(mx, my); if (s == null) s = telaEscolhida;
        if (!painel || !bancadas || s == null) return;
        float k = Telas.tamanho(s.chave()) / (float) minecraft.getWindow().getGuiScale();
        int w = Math.round(s.l() * k), a = Math.round(s.a() * k), x = (width - w) / 2, y = (height - a) / 2;
        g.fill(x, y, x + w, y + a, 0x6029464e); g.outline(x, y, w, a, MENTA);
    }
    private String cortar(String s, int px) { return font.width(s) <= px ? s : font.plainSubstrByWidth(s, px - 6).stripTrailing() + "…"; }

    // ---- Mostrar e ocultar ----------------------------------------------------

    /** Ocultar segue o modo escolhido; mostrar desfaz o que estiver escondendo. */
    private void alternar(Huds h) {
        isolado = false;
        if (h.some()) { h.oculto = false; Huds.NA_EDICAO.remove(h); }
        else if (soEdicao) Huds.NA_EDICAO.add(h);
        else h.oculto = true;
    }
    private void ocultarTudo() {
        isolado = false;
        for (var h : Huds.values()) if (soEdicao) { if (!h.oculto) Huds.NA_EDICAO.add(h); } else h.oculto = true;
        if (!soEdicao) Huds.NA_EDICAO.clear();
    }
    private void exibirTudo() {
        exibirNaEdicao();
        if (!soEdicao) for (var h : Huds.values()) h.oculto = false;
    }
    private void exibirNaEdicao() { isolado = false; Huds.NA_EDICAO.clear(); }
    private void isolar(Huds alvo) {
        isolado = true; Huds.NA_EDICAO.clear();
        for (var h : Huds.values()) if (h != alvo) Huds.NA_EDICAO.add(h);
    }
    /** Com "Só este" ligado, escolher outro na lista troca o elemento isolado. */
    private void escolher(Huds h) { escolhido = h; if (isolado && h != null) isolar(h); }

    private Huds naLista(double mx, double my) {
        int x = esquerda() + 5, y = topo() + LISTA_Y;
        if (!painel || bancadas || mx < x || my < y || mx >= x + COLUNA * 3) return null;
        int i = (int) ((my - y) / LINHA) * 3 + (int) ((mx - x) / COLUNA);
        return i < Huds.values().length ? Huds.values()[i] : null;
    }

    private static int corEstado(Huds h) { return h.oculto ? APAGADO : h.some() ? OURO : MENTA; }
    private void marca(GuiGraphicsExtractor g, int x, int y, int cor, boolean cheia) { g.outline(x, y, 8, 8, cor); if (cheia) g.fill(x + 2, y + 2, x + 6, y + 6, cor); }

    private void caixa(GuiGraphicsExtractor g, int mx, int my) {
        montar();
        if (!painel) { // discreta, mas sempre lá
            var d = t("painel.dica"); int w = font.width(d) + 8, y = height - 16; // canto livre, ao lado da barra de itens
            g.fill(4, y, 4 + w, y + 12, 0xb014282e); g.text(font, d, 8, y + 2, 0xffb9cdd3, false);
            return;
        }
        int x = esquerda(), y = topo(), l = caixaL(), a = caixaA();
        g.fill(x, y, x + l, y + a, 0xff1a2227); g.fill(x, y, x + l, y + 2, CIANO);
        g.text(font, title, x + 6, y + 6, MENTA, false);
        if (bancadas) caixaTelas(g, mx, my); else caixaElementos(g, mx, my, x, y, l);
        for (var b : botoes) {
            boolean em = b.sob(mx, my);
            g.fill(b.x, b.y, b.x + b.w, b.y + b.a, em ? 0xff24414a : 0xff14282e);
            g.outline(b.x, b.y, b.w, b.a, em ? CIANO : 0xff35474c);
            g.centeredText(font, b.texto, b.x + b.w / 2, b.y + 3, em ? MARFIM : b.cor);
        }
    }
    private void caixaElementos(GuiGraphicsExtractor g, int mx, int my, int x, int y, int l) {
        g.text(font, t("modo"), x + 6, y + 38, MARFIM, false);
        if (escolhido != null) g.text(font, cortar(nome(escolhido).getString() + " · " + Math.round(escolhido.escala * 100) + "%", 124), x + 6, y + 70, corEstado(escolhido), false);
        else g.text(font, t("dica.escolher"), x + 6, y + 70, NEVOA, false);
        var em = naLista(mx, my);
        for (var h : Huds.values()) {
            int cx = x + 5 + h.ordinal() % 3 * COLUNA, cy = y + LISTA_Y + h.ordinal() / 3 * LINHA;
            if (h == em || h == escolhido) g.fill(cx, cy, cx + COLUNA - 2, cy + LINHA - 1, h == em ? 0x4048dbf1 : 0x2048dbf1);
            marca(g, cx + 2, cy + 2, corEstado(h), !h.some());
            g.text(font, cortar(nome(h).getString(), COLUNA - 16), cx + 13, cy + 2, h.some() ? corEstado(h) : h == escolhido ? CIANO : MARFIM, false);
        }
        int lx = x + 7;
        String[] estados = {"estado.visivel", "estado.edicao", "estado.jogo"}; int[] cores = {MENTA, OURO, APAGADO};
        for (int i = 0; i < 3; i++) { marca(g, lx, y + 151, cores[i], i == 0); g.text(font, t(estados[i]), lx + 11, y + 151, NEVOA, false); lx += font.width(t(estados[i])) + 21; }
        g.text(font, cortar(t("dica.ajustar").getString(), l - 12), x + 6, y + 181, NEVOA, false);
    }

    // ---- Painéis --------------------------------------------------------------

    /** Quais elementos não estão na tela e precisam da prévia. O jogo deixa de desenhar esses por trás do editor. */
    private static void previas() {
        Huds.COM_PREVIA.clear();
        for (var h : Huds.values()) if (!Amostras.real(h)) Huds.COM_PREVIA.add(h);
        Huds.AMBIENTE.barras = Huds.COM_PREVIA.contains(Huds.AMBIENTE) ? 2 : Huds.AMBIENTE.barras;
        for (var h : new Huds[] {Huds.MISSAO, Huds.CHEFES}) if (Huds.COM_PREVIA.contains(h)) h.barras = 1;
    }

    private void tab(GuiGraphicsExtractor g, boolean soMedir) {
        if (!Amostras.real(Huds.TAB)) { TabHud.amostra(g, soMedir); return; }
        var jogadores = minecraft.gui.hud.getTabList();
        TabHud.desenhar(g, ((br.com.galaxico.cliente.mixin.TabAccessor) jogadores).galaxico$jogadores(), jogadores, soMedir);
    }

    private void medir() {
        for (var h : Huds.values()) {
            if (h == Huds.TAB) continue; // o painel mede a si mesmo
            var n = h.lugar(width, height);
            h.colocar(n[0], n[1], n[2], n[3], width, height);
        }
    }

    private static boolean dentro(Huds h, double mx, double my) { return mx >= h.x && my >= h.y && mx <= h.x + h.w && my <= h.y + h.h; }

    /** O já escolhido tem preferência; depois, o menor sob o mouse: um painel grande não esconde um pequeno. */
    private Huds sob(double mx, double my) {
        if (escolhido != null && !escolhido.some() && dentro(escolhido, mx, my)) return escolhido;
        Huds melhor = null;
        for (var h : Huds.values())
            if (!h.some() && dentro(h, mx, my) && (melhor == null || h.w * h.h < melhor.w * melhor.h)) melhor = h;
        return melhor;
    }
    private static boolean canto(Huds h, double mx, double my) {
        return h != null && !h.some() && Math.abs(mx - (h.x + h.w)) <= 6 && Math.abs(my - (h.y + h.h)) <= 6;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var mc = Minecraft.getInstance();
        previas();
        tab(g, true);
        medir();
        g.nextStratum();
        boolean livre = pego == null && !levandoCaixa;
        apontado = !livre ? pego : naCaixa(mx, my) ? naLista(mx, my) : canto(escolhido, mx, my) ? escolhido : sob(mx, my);
        for (var h : Huds.COM_PREVIA) if (h != Huds.TAB && !h.some()) Amostras.desenhar(g, h);
        if (!Huds.COM_PREVIA.contains(Huds.ITENS) && !Huds.ITENS.some() && !mc.gameMode.getPlayerMode().isSurvival()) {
            var i = Huds.ITENS; // o criativo esconde a experiência
            g.pose().pushMatrix(); g.pose().translate(i.x, i.y); g.pose().scale(i.escala, i.escala);
            Amostras.experiencia(g, 0, 36); g.pose().popMatrix();
        }
        g.nextStratum();
        // O TAB é grande: aparece inteiro só quando está sendo ajustado.
        if (!Huds.TAB.some() && (apontado == Huds.TAB || escolhido == Huds.TAB)) { tab(g, false); g.nextStratum(); }
        for (var h : Huds.values()) if (h != apontado && h != escolhido) moldura(g, h);
        if (escolhido != null && escolhido != apontado) moldura(g, escolhido);
        if (apontado != null) moldura(g, apontado);
        if (guiaX != null) g.verticalLine(Math.min(width - 1, Math.round(guiaX)), -1, height, OURO);
        if (guiaY != null) g.horizontalLine(0, width, Math.min(height - 1, Math.round(guiaY)), OURO);
        contorno(g, mx, my);
        g.nextStratum();
        // Some enquanto um painel é movido, para não atrapalhar.
        if (pego == null) caixa(g, mx, my);
        super.extractRenderState(g, mx, my, dt);
    }

    private void moldura(GuiGraphicsExtractor g, Huds h) {
        boolean e = h == escolhido, a = e || h == apontado;
        if (h.some() && !a) return;
        int x = Math.round(h.x), y = Math.round(h.y), w = Math.round(h.w), alt = Math.round(h.h);
        int cor = h.some() ? APAGADO : e ? OURO : CIANO;
        if (a) g.fill(x, y, x + w, y + alt, 0x2048dbf1);
        g.outline(x, y, w, alt, a ? cor : 0x6048dbf1);
        if (e && !h.some()) g.fill(x + w - 4, y + alt - 4, x + w + 1, y + alt + 1, OURO);
        if (!a && h != Huds.TAB) return; // o nome só aparece sob o mouse ou no escolhido
        String s = nome(h).getString() + (h.some() ? " · " + t(h.oculto ? "oculto" : "oculto.edicao").getString() : h.escala == 1 ? "" : " · " + Math.round(h.escala * 100) + "%");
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
            var tela = linhaTela(mx, my);
            if (tela != null) { clique(); telaEscolhida = tela; return true; }
            var h = naLista(mx, my);
            if (h != null) {
                clique();
                boolean marca = (mx - esquerda() - 5) % COLUNA < 12;
                if (marca) alternar(h); else escolher(h);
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
        if (direito) { alternar(h); return true; }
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
            if (h == pego || h.some() || h == Huds.TAB || h.barra() && !h.visivel()) continue;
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
        if (bancadas && pego == null && naCaixa(mx, my)) { rolagem -= (int) Math.signum(sy) * 2; montar(); return true; }
        medir();
        var h = pego != null ? pego : naCaixa(mx, my) ? escolhido : sob(mx, my);
        if (h == null || h.some()) return false;
        escolhido = h;
        passo(h, sy > 0 ? .05f : -.05f);
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_SPACE) { painel ^= true; levandoCaixa = false; return true; }
        var h = escolhido;
        if (h != null && !h.some() && (e.isLeft() || e.isRight() || e.isUp() || e.isDown())) {
            medir();
            float n = e.hasControlDown() ? 10 : 1;
            h.mover(h.x + (e.isLeft() ? -n : e.isRight() ? n : 0), h.y + (e.isUp() ? -n : e.isDown() ? n : 0), width, height);
            return true;
        }
        if (h != null && (e.key() == InputConstants.KEY_H || e.key() == InputConstants.KEY_DELETE)) { alternar(h); return true; }
        return super.keyPressed(e);
    }
}
