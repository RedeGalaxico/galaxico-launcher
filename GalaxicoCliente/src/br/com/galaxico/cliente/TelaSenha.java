package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

/**
 * A tela de senha do servidor (diálogo do nLogin, antes de entrar no mundo) com o visual do Galáxico.
 * Os campos e botões do diálogo continuam existindo fora da tela: os daqui só escrevem e clicam neles.
 */
final class TelaSenha {
    /** O título vem do messages_en.yml do nLogin e começa assim. Outros diálogos ficam como o jogo desenha. */
    static final String MARCA = "Galáxico · ";
    private static final int LARGURA = 262, CAMPO = 19;

    private TelaSenha() {}

    static void iniciar() {
        ScreenEvents.AFTER_INIT.register((mc, tela, l, a) -> {
            if (!(tela instanceof DialogScreen<?> d) || !d.getTitle().getString().startsWith(MARCA)) return;
            // Mudar o tamanho da janela passa por aqui de novo com as nossas peças já no lugar.
            if (d.children().stream().anyMatch(Fundo.class::isInstance)) return;
            var folhas = new ArrayList<AbstractWidget>(); juntar(d.children(), folhas);
            var campos = folhas.stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
            var botoes = folhas.stream().filter(b -> b instanceof Button && !(b instanceof SpriteIconButton) && !(b instanceof ImageButton)
                && !b.getMessage().getString().isBlank()).map(Button.class::cast).toList();
            if (campos.isEmpty() || campos.size() > 2 || botoes.isEmpty()) return;
            var textos = folhas.stream().filter(MultiLineTextWidget.class::isInstance).map(AbstractWidget::getMessage)
                .filter(t -> !t.getString().isBlank() && !t.getString().equals(d.getTitle().getString())).toList();
            new Montagem(d, campos, botoes, textos).colocar();
        });
    }
    private static void juntar(List<? extends GuiEventListener> de, List<AbstractWidget> para) {
        for (var f : de) if (f instanceof ContainerEventHandler c) juntar(c.children(), para); else if (f instanceof AbstractWidget w) para.add(w);
    }

    private static final class Montagem {
        final DialogScreen<?> tela; final String titulo; final List<Component> textos;
        final List<Campo> campos = new ArrayList<>(); final List<Botao> botoes = new ArrayList<>();
        final Botao olho; boolean visivel;

        Montagem(DialogScreen<?> tela, List<EditBox> campos, List<Button> botoes, List<Component> textos) {
            this.tela = tela; this.textos = textos; titulo = tela.getTitle().getString().substring(MARCA.length());
            for (var c : campos) this.campos.add(new Campo(this, c));
            // O primeiro é o que envia a senha; os outros recuperam a senha ou saem.
            for (int i = 0; i < botoes.size(); i++) { var b = botoes.get(i); this.botoes.add(new Botao(b.getMessage(), i == 0, b::onPress)); }
            olho = new Botao(Component.translatable("galaxico.senha.mostrar"), false, e -> mostrar()) {
                // Quem clica aqui continua digitando no campo em que estava.
                @Override public boolean shouldTakeFocusAfterInteraction() { return false; }
            };
        }
        void mostrar() { visivel = !visivel; olho.setMessage(Component.translatable(visivel ? "galaxico.senha.ocultar" : "galaxico.senha.mostrar")); }
        void colocar() {
            var partes = Screens.getWidgets(tela);
            for (var p : List.copyOf(partes)) partes.remove(p);
            partes.add(new Fundo(this)); partes.addAll(campos); partes.add(olho); partes.addAll(botoes);
            tela.setFocused(campos.getFirst());
        }
        boolean iguais() { return campos.size() < 2 || campos.get(0).getValue().equals(campos.get(1).getValue()); }
        boolean pronto() { return campos.stream().noneMatch(c -> c.getValue().isEmpty()) && iguais(); }
        void enter(Campo c, KeyEvent e) {
            int i = campos.indexOf(c);
            if (i + 1 < campos.size() && campos.get(i + 1).getValue().isEmpty()) tela.setFocused(campos.get(i + 1));
            else if (pronto()) botoes.getFirst().onPress(e);
        }
    }

    /** Espaço, logo, painel e textos. Também põe os campos e botões no lugar a cada quadro, para acompanhar a janela. */
    private static final class Fundo extends AbstractWidget {
        private final Montagem m;
        Fundo(Montagem m) { super(0, 0, 0, 0, m.tela.getTitle()); this.m = m; active = false; }
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
            var font = Minecraft.getInstance().font;
            int tw = g.guiWidth(), th = g.guiHeight(), w = Math.min(LARGURA, tw - 8), util = w - 28;
            var linhas = new ArrayList<net.minecraft.util.FormattedCharSequence>(); for (var t : m.textos) linhas.addAll(font.split(t, util));
            while (!linhas.isEmpty() && font.width(linhas.getLast()) == 0) linhas.removeLast();
            int h = 36 + linhas.size() * 11 + 5 + m.campos.size() * (CAMPO + 16) + 15 + 34;
            int logo = Math.clamp(th - h - 18, 0, 74), y = Math.max(2, (th - h - logo - (logo > 0 ? 8 : 0)) / 2);
            Carregamento.cena(g, -1, logo >= 24 ? y + logo / 2 : -1, logo * 4);
            if (logo >= 24) y += logo + 8;
            int x = (tw - w) / 2, ex = x + 14;
            MapaMissoes.moldura(g, "painel", x, y, w, h, 16);
            g.text(font, m.titulo, ex, y + 13, TelaPainel.MARFIM, true);
            g.fill(x + 10, y + 27, x + w - 10, y + 28, 0xff1c5b55);
            int ly = y + 35;
            for (var l : linhas) { g.text(font, l, ex, ly, TelaPainel.NEVOA, false); ly += 11; }
            ly += 5;
            for (var c : m.campos) {
                g.text(font, c.getMessage(), ex, ly, c.isFocused() ? TelaPainel.MENTA : TelaPainel.NEVOA, false);
                c.setRectangle(util, CAMPO, ex, ly + 11); ly += CAMPO + 16;
            }
            // Aviso à esquerda e "mostrar" à direita, na mesma linha.
            int ow = font.width(m.olho.getMessage()) + 12; m.olho.setRectangle(ow, 14, ex + util - ow, ly - 2);
            boolean dois = m.campos.size() == 2 && !m.campos.get(1).getValue().isEmpty();
            if (dois) g.text(font, Component.translatable(m.iguais() ? "galaxico.senha.iguais" : "galaxico.senha.diferentes"), ex, ly + 1, m.iguais() ? TelaPainel.MENTA : TelaPainel.PERIGO, false);
            ly += 17;
            m.botoes.getFirst().active = m.pronto();
            int n = m.botoes.size(), vao = 4, livre = util - vao * (n - 1), outros = 0;
            int[] ls = new int[n];
            for (int i = 1; i < n; i++) { ls[i] = Math.max(48, font.width(m.botoes.get(i).getMessage()) + 14); outros += ls[i]; }
            ls[0] = Math.max(60, livre - outros);
            for (int i = 0, bx = ex; i < n; bx += ls[i++] + vao) m.botoes.get(i).setRectangle(ls[i], 21, bx, ly);
        }
        @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) { return false; }
        @Override protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }

    /** Campo de senha: mostra bolinhas e repassa o texto para o campo do diálogo. */
    private static final class Campo extends EditBox {
        private final Montagem m;
        Campo(Montagem m, EditBox original) {
            super(Minecraft.getInstance().font, 0, 0, 200, CAMPO, original.getMessage());
            this.m = m; setBordered(false); setMaxLength(256); setValue(original.getValue());
            // O diálogo tem limite próprio de tamanho: o que ele cortar é cortado aqui também.
            setResponder(v -> { original.setValue(v); if (!original.getValue().equals(v)) setValue(original.getValue()); });
        }
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
            var font = Minecraft.getInstance().font; int x = getX(), y = getY(), lim = width - 16;
            MapaMissoes.moldura(g, isFocused() ? "botao_sel" : isHovered() ? "botao_sob" : "botao", x, y, width, height, 5);
            String t = m.visivel ? getValue() : "•".repeat(getValue().length());
            int c = Math.min(getCursorPosition(), t.length()), ini = 0;
            while (ini < c && font.width(t.substring(ini, c)) > lim) ini++;
            String v = font.plainSubstrByWidth(t.substring(ini), lim); int tx = x + 8, ty = y + (height - 8) / 2;
            if (isFocused() && !getHighlighted().isEmpty()) g.fill(tx - 1, ty - 2, tx + font.width(v) + 1, ty + 10, 0xff1f7a5b);
            g.text(font, v, tx, ty, TelaPainel.MARFIM, false);
            if (isFocused() && System.currentTimeMillis() / 500 % 2 == 0) { int cx = tx + font.width(t.substring(ini, c)); g.fill(cx, ty - 1, cx + 1, ty + 9, TelaPainel.MENTA); }
        }
        // O jogo calcula o lugar do clique pela largura das letras, que aqui viram bolinhas.
        @Override public void onClick(MouseButtonEvent e, boolean duplo) { moveCursorToEnd(false); if (duplo) setHighlightPos(0); }
        @Override protected void onDrag(MouseButtonEvent e, double dx, double dy) { }
        @Override public boolean keyPressed(KeyEvent e) {
            if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) { m.enter(this, e); return true; }
            // Com a senha escondida, copiar ou recortar a revelaria.
            if (!m.visivel && (e.isCopy() || e.isCut())) return true;
            return super.keyPressed(e);
        }
    }

    private static class Botao extends Button {
        private final boolean cheio;
        Botao(Component t, boolean cheio, OnPressTecla r) { super(0, 0, 60, 21, t, b -> { }, DEFAULT_NARRATION); this.cheio = cheio; acao = r; }
        interface OnPressTecla { void apertar(net.minecraft.client.input.InputWithModifiers e); }
        private final OnPressTecla acao;
        @Override public void onPress(net.minecraft.client.input.InputWithModifiers e) { if (active) acao.apertar(e); }
        @Override public void playDownSound(SoundManager s) { Sons.tocar("toque"); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            var font = Minecraft.getInstance().font; boolean s = active && isHoveredOrFocused();
            MapaMissoes.moldura(g, cheio && active ? s ? "botao_cheio_sob" : "botao_cheio" : s ? "botao_sob" : "botao", getX(), getY(), width, height, 5);
            int cor = !active ? TelaPainel.APAGADO : cheio ? 0xff06251d : s ? -1 : TelaPainel.MARFIM;
            g.text(font, getMessage(), getX() + (width - font.width(getMessage())) / 2, getY() + (height - 8) / 2 + height % 2, cor, false);
        }
    }
}
