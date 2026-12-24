package br.com.galaxico.cliente;

import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;

/** Tamanho próprio de cada bancada, baú e diário. Usa a escala inteira do jogo, que mantém arte, itens e mouse exatos. */
public final class Telas {
    static final Map<String, Integer> TAMANHOS = new TreeMap<>();
    /** Escala escolhida nas opções do jogo, que continua valendo para os HUDs atrás da tela. */
    private static int normal = 1;
    private static boolean noHud;

    private Telas() {}

    static String chave(Screen s) {
        if (s instanceof DialogScreen<?>) {
            if (DiarioVisual.ehDiario(s)) return "Diário";
            return "Painel " + limpo(s.getTitle().getString());
        }
        if (!(s instanceof AbstractContainerScreen<?>)) return null;
        String nome = limpo(s.getTitle().getString());
        // Baús e bancadas dos plugins usam a mesma classe: o título diz qual é.
        if (s instanceof ContainerScreen || s instanceof ShulkerBoxScreen) return nome.isEmpty() ? "Baú" : nome;
        return s.getClass().getSimpleName();
    }

    /** Sem os glifos da arte, sem números e sem a subpágina: "Forja · Melhorias" usa o tamanho de "Forja". */
    static String limpo(String t) {
        var b = new StringBuilder();
        t.codePoints().filter(c -> Character.getType(c) != Character.PRIVATE_USE && !Character.isDigit(c)
            && !Character.isISOControl(c)).forEach(b::appendCodePoint);
        String r = b.toString(); int p = r.indexOf('·');
        if (p > 0 && !r.substring(0, p).isBlank()) r = r.substring(0, p);
        return r.replaceAll("\\s+", " ").strip();
    }

    private static int maximo(Minecraft mc) { return mc.getWindow().calculateScale(0, mc.isEnforceUnicode()); }

    /** Chamado sempre que o jogo define a escala da interface. */
    public static int escala(int original) {
        normal = original;
        var mc = Minecraft.getInstance();
        String k = mc.gui == null || mc.gui.screen() == null ? null : chave(mc.gui.screen());
        Integer t = k == null ? null : TAMANHOS.get(k);
        return t == null ? original : Math.clamp(t, 1, Math.max(1, maximo(mc)));
    }

    /** Depois de abrir, trocar ou fechar uma tela. */
    public static void ajustar() {
        if (TAMANHOS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        int original = mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
        if (escala(original) != mc.getWindow().getGuiScale()) mc.resizeGui();
    }

    public static boolean compensar() { return Minecraft.getInstance().getWindow().getGuiScale() != normal && normal > 0; }
    public static float fator() { return normal / (float) Minecraft.getInstance().getWindow().getGuiScale(); }
    public static void hud(boolean ligado) { noHud = ligado; }
    /** Largura ou altura da interface vista pelos HUDs. */
    public static int medida(int atual, boolean largura) {
        if (!noHud) return atual;
        var w = Minecraft.getInstance().getWindow();
        return (int) Math.ceil((largura ? w.getWidth() : w.getHeight()) / (double) normal);
    }

    static void iniciar() {
        ScreenEvents.AFTER_INIT.register((mc, tela, l, a) -> {
            String k = chave(tela);
            if (k == null || mc.player == null) return;
            var partes = Screens.getWidgets(tela);
            if (partes.stream().noneMatch(p -> p instanceof Controle)) partes.add(new Controle(k));
        });
    }

    private static void mudar(String k, int passo) {
        var mc = Minecraft.getInstance();
        if (passo == 0) TAMANHOS.remove(k);
        else TAMANHOS.put(k, Math.clamp(mc.getWindow().getGuiScale() + passo, 1, Math.max(1, maximo(mc))));
        Huds.salvar();
        mc.resizeGui();
    }

    /** Fica no canto da tela aberta: − tamanho +. O botão direito volta ao tamanho das opções. */
    private static final class Controle extends AbstractWidget {
        private final String chave;
        Controle(String chave) {
            super(0, 4, 92, 14, Component.translatable("galaxico.telas.tamanho"));
            this.chave = chave;
        }
        @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
            var mc = Minecraft.getInstance();
            setX(g.guiWidth() - width - 4); setY(g.guiHeight() - height - 4);
            int x = getX(), y = getY(), zona = isMouseOver(mx, my) ? mx < x + 16 ? -1 : mx >= x + width - 16 ? 1 : 0 : 9;
            int atual = mc.getWindow().getGuiScale();
            g.fill(x, y, x + width, y + height, 0xe614282e);
            g.outline(x, y, width, height, isHovered() ? 0xff48dbf1 : 0xff35474c);
            g.centeredText(mc.font, "−", x + 8, y + 3, atual <= 1 ? 0xff5c6b71 : zona == -1 ? 0xffffbe53 : 0xfffff1d5);
            g.centeredText(mc.font, "+", x + width - 8, y + 3, atual >= maximo(mc) ? 0xff5c6b71 : zona == 1 ? 0xffffbe53 : 0xfffff1d5);
            g.centeredText(mc.font, Component.translatable("galaxico.telas.tamanho").append(" " + atual), x + width / 2, y + 3,
                TAMANHOS.containsKey(chave) ? 0xff78f5b1 : 0xffb9cdd3);
        }
        @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
            if (!visible || !isMouseOver(e.x(), e.y())) return false;
            if (e.button() == EditorHuds.DIREITO) mudar(chave, 0);
            else if (e.button() == EditorHuds.ESQUERDO && e.x() < getX() + 16) mudar(chave, -1);
            else if (e.button() == EditorHuds.ESQUERDO && e.x() >= getX() + width - 16) mudar(chave, 1);
            return true;
        }
        // Fora do Tab e das setas: não rouba o teclado das bancadas.
        @Override public boolean isFocused() { return false; }
        @Override protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }
}
