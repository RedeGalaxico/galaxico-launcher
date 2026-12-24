package br.com.galaxico.cliente;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Armadura, vida e fome chegam numa linha só, com o aviso no fim. Aqui a linha é dividida para mover cada parte. */
public final class Vitais {
    private static final String CHAVE = "galaxico.hud.forja.vitais";
    private static long visto;
    private Vitais() {}

    static boolean ativos() { return System.nanoTime() - visto < 1_500_000_000L; }
    /** Placas do servidor: as que estão na tela ou, no criativo, as que voltarão a aparecer. */
    static boolean cartas() {
        var modo = Minecraft.getInstance().gameMode;
        return ativos() || modo != null && !modo.canHurtPlayer() && Amostras.vitais();
    }
    public static boolean eh(Component c) {
        boolean sim = c != null && c.getContents() instanceof TranslatableContents t && t.getKey().equals(CHAVE)
            && t.getArgs().length > 1 && t.getArgs()[1] instanceof Component && "%2$s".equals(I18nBruto.de(CHAVE));
        if (sim) visto = System.nanoTime();
        return sim;
    }

    private static boolean placa(Component c, int n) {
        for (var s : c.getSiblings())
            if (s.getContents() instanceof TranslatableContents t && t.getKey().equals("galaxico.hud.forja.placa." + n)) return true;
        return false;
    }

    /** Devolve false quando nada foi movido ou o formato mudou: o jogo desenha a linha original. */
    public static boolean desenhar(GuiGraphicsExtractor g, Component mensagem) {
        if (Huds.ARMADURA.intacto() && Huds.VIDA.intacto() && Huds.FOME.intacto() && Huds.AVISOS.intacto()) return false;
        var linha = (Component) ((TranslatableContents) mensagem.getContents()).getArgs()[1];
        var partes = linha.getSiblings();
        int um = -1, dois = -1;
        for (int i = 0; i < partes.size(); i++) { if (placa(partes.get(i), 1)) um = i; if (placa(partes.get(i), 2)) dois = i; }
        if (um < 2 || dois != um + 2) return false;
        var estilo = linha.getStyle().applyTo(mensagem.getStyle());
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 72;
        parte(g, Huds.ARMADURA, estilo, partes.subList(0, um - 1), x, y);
        parte(g, Huds.VIDA, estilo, partes.subList(um, um + 1), x + 62, y);
        parte(g, Huds.FOME, estilo, partes.subList(dois, dois + 1), x + 124, y);
        if (dois + 1 < partes.size()) parte(g, Huds.AVISOS, estilo, partes.subList(dois + 1, partes.size()), x + 182, y);
        return true;
    }
    private static void parte(GuiGraphicsExtractor g, Huds hud, Style estilo, List<Component> partes, int x, int y) {
        var c = Component.empty().withStyle(estilo);
        partes.forEach(c::append);
        hud.abrir(g);
        try { g.text(Minecraft.getInstance().font, c, x, y, -1); } finally { hud.fechar(g); }
    }
    private static final class I18nBruto {
        static String de(String k) { return net.minecraft.locale.Language.getInstance().getOrDefault(k); }
    }
}
