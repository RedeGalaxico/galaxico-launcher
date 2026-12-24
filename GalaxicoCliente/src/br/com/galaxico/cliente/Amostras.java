package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.HudCabine;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;

/** Prévia de cada HUD no editor, com a mesma arte e os mesmos textos do servidor. Só aparece se o verdadeiro não estiver na tela. */
final class Amostras {
    private static final String INTERFACE = "galaxico_interface:", PROPULSAO = "galaxico_propulsao:";
    private static final String CHEFE = "bars/v4/matriarca_de_silica/p1";
    private static final int MARFIM = 0xfff1d5, NEVOA = 0xa9bdc6, CIANO = 0x48dbf1, MENTA = 0x78f5b1, OURO = 0xffbe53, LILAS = 0xacb7f0;
    private Amostras() {}

    private static String bruto(String chave) { return Language.getInstance().getOrDefault(chave); }
    /** O pacote do servidor já traduz a linha dos vitais para a arte. */
    static boolean vitais() { return "%2$s".equals(bruto("galaxico.hud.forja.vitais")); }
    private static boolean tem(String chave) { return Language.getInstance().has(chave); }

    /** O HUD verdadeiro está sendo desenhado agora? Aviso, título e chat somem sozinhos: no editor valem sempre pela prévia. */
    static boolean real(Huds h) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return false;
        if (h == Huds.TAB) return TabHud.ativo(mc) && mc.getConnection() != null;
        if (mc.gui.hud.isHidden()) return false;
        boolean vivo = mc.gameMode.canHurtPlayer();
        return switch (h) {
            case PLACAR -> PlacarHud.vivo();
            case NAVE, JETPACK, AMBIENTE, MISSAO, CHEFES -> h.visivel();
            case ARMADURA -> Vitais.ativos() || vivo && mc.player.getArmorValue() > 0;
            case VIDA -> Vitais.ativos() || vivo;
            case FOME -> Vitais.ativos() || vivo && !(mc.player.getVehicle() instanceof net.minecraft.world.entity.LivingEntity);
            case ITENS -> !mc.player.isSpectator();
            case EFEITOS -> mc.player.getActiveEffects().stream().anyMatch(e -> e.showIcon());
            default -> false;
        };
    }

    /** Desenha nas coordenadas originais do HUD e aplica o lugar e o tamanho escolhidos. */
    static void desenhar(GuiGraphicsExtractor g, Huds h) {
        var n = h.natural(g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(h.x, h.y); g.pose().scale(h.escala, h.escala); g.pose().translate(-n[0], -n[1]);
        try { pintar(g, h, Math.round(n[0]), Math.round(n[1]), Math.round(n[2]), Math.round(n[3])); }
        finally { g.pose().popMatrix(); }
    }

    private static void pintar(GuiGraphicsExtractor g, Huds h, int x, int y, int w, int a) {
        var mc = Minecraft.getInstance(); var fonte = mc.font;
        switch (h) {
            case PLACAR -> PlacarHud.amostra(g, x, y, w, a);
            case TAB -> {}
            case NAVE -> HudCabine.amostra(g);
            case JETPACK -> jetpack(g, x + w / 2, y);
            case AMBIENTE -> {
                leitura(g, x + w / 2, y + 2, "clima.green.12", "Náris · 24 °C", "Clima estável");
                leitura(g, x + w / 2, y + 21, "ar.blue.16", "Oxigênio 80%", "Reserva 8 min");
            }
            case MISSAO -> missao(g, x + w / 2, y + 2);
            case CHEFES -> chefe(g, x + w / 2, y + 2);
            case ARMADURA -> {
                if (Vitais.cartas()) carta(g, 0, x, y, "14", "/20", 35, 0xb9cafa);
                else for (int i = 0; i < 10; i++) sprite(g, i < 7 ? "hud/armor_full" : "hud/armor_empty", x + i * 8, y, 9, 9);
            }
            case VIDA -> {
                if (Vitais.cartas()) carta(g, 1, x, y, "18", "/20", 45, 0xf59d83);
                else for (int i = 0; i < 10; i++) { sprite(g, "hud/heart/container", x + i * 8, y, 9, 9); if (i < 9) sprite(g, "hud/heart/full", x + i * 8, y, 9, 9); }
            }
            case FOME -> {
                if (Vitais.cartas()) carta(g, 2, x, y, "16", "/20", 40, 0xffca77);
                else for (int i = 0; i < 10; i++) { int fx = x + 72 - i * 8; sprite(g, "hud/food_empty", fx, y, 9, 9); if (i < 8) sprite(g, "hud/food_full", fx, y, 9, 9); }
            }
            case ITENS -> { sprite(g, "hud/hotbar", x, y + a - 22, 182, 22); sprite(g, "hud/hotbar_selection", x - 1, y + a - 23, 24, 23); experiencia(g, x, y + a); }
            case EFEITOS -> {
                String[] bons = {"speed", "haste", "night_vision", "regeneration"}, maus = {"slowness", "poison"};
                for (int i = 0; i < 4; i++) efeito(g, bons[i], x + w - 25 * (i + 1), y + 1);
                for (int i = 0; i < 2; i++) efeito(g, maus[i], x + w - 25 * (i + 1), y + 27);
            }
            case AVISOS -> {
                var t = Component.translatable("galaxico.huds.amostra.aviso");
                var c = vitais() ? com(t.getString(), INTERFACE + "forja_aviso_texto", 0xd9c8b1) : t;
                g.text(fonte, c, x + (w - fonte.width(c)) / 2, linhaAviso(y), -1);
            }
            case TITULO -> {
                grande(g, Component.literal("Náris"), x + w / 2, y + 5, 4, 0xffffbe53);
                grande(g, Component.translatable("galaxico.huds.amostra.subtitulo"), x + w / 2, y + 55, 2, 0xfffff1d5);
            }
            case CHAT -> {
                g.fill(x, y, x + w, y + a, 0x80000000);
                for (int i = 0; i < a / 9; i++) {
                    var t = Component.translatable("galaxico.huds.amostra.chat." + i % 5);
                    g.text(fonte, fonte.plainSubstrByWidth(t.getString(), w - 8), x + 4, y + i * 9 + 1, i % 5 == 0 ? 0xff48dbf1 : 0xffffffff);
                }
            }
        }
    }
    /** Os dois tipos de aviso usam a mesma linha de texto da barra de ação. */
    private static int linhaAviso(int y) { return y + 6; }

    /** No criativo a barra de itens aparece sem a experiência: a prévia completa o que falta. */
    static void experiencia(GuiGraphicsExtractor g, int x, int base) {
        sprite(g, "hud/experience_bar_background", x, base - 29, 182, 5);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.parse("hud/experience_bar_progress"), 182, 5, 0, 0, x, base - 29, 110, 5);
        var f = Minecraft.getInstance().font; int tx = x + 91 - f.width("27") / 2, ty = base - 35;
        g.text(f, "27", tx + 1, ty, 0xff000000, false); g.text(f, "27", tx - 1, ty, 0xff000000, false);
        g.text(f, "27", tx, ty + 1, 0xff000000, false); g.text(f, "27", tx, ty - 1, 0xff000000, false);
        g.text(f, "27", tx, ty, 0xff80ff20, false);
    }

    private static void sprite(GuiGraphicsExtractor g, String s, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.parse(s), x, y, w, h); }
    private static void efeito(GuiGraphicsExtractor g, String s, int x, int y) { sprite(g, "hud/effect_background", x, y, 24, 24); sprite(g, "mob_effect/" + s, x + 3, y + 3, 18, 18); }
    private static void grande(GuiGraphicsExtractor g, Component t, int cx, int y, int k, int cor) {
        var f = Minecraft.getInstance().font;
        g.pose().pushMatrix(); g.pose().translate(cx, y); g.pose().scale(k, k);
        g.text(f, t, -f.width(t) / 2, 0, cor); g.pose().popMatrix();
    }

    // ---- Barras do topo: o mesmo texto que os plugins montam ------------------

    private static Style estilo(String fonte, int cor) { return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.parse(fonte))).withColor(cor).withShadowColor(0); }
    private static MutableComponent com(String t, String fonte, int cor) { return Component.literal(t).withStyle(estilo(fonte, cor)); }
    private static MutableComponent chave(String k, String fonte, Object... campos) { return Component.translatable(k, campos).withStyle(estilo(fonte, 0xffffff)); }
    /** Espaços de 2^k pixels das fontes do pacote. */
    private static String espaco(int px) {
        var s = new StringBuilder();
        for (int k = 8; k >= 0; k--) while (px >= 1 << k) { s.append((char) (0xf800 + k)); px -= 1 << k; }
        return s.toString();
    }
    private static MutableComponent coluna(String t, String fonte, int cor, int px) {
        int largura = Minecraft.getInstance().font.width(com(t, fonte, cor));
        return com(t + espaco(px - largura), fonte, cor);
    }
    private static void barra(GuiGraphicsExtractor g, Component c, int cx, int y) { var f = Minecraft.getInstance().font; g.text(f, c, cx - f.width(c) / 2, y, -1); }
    /** Sem o pacote do servidor: texto e barra comuns, como o jogo mostraria. */
    private static void simples(GuiGraphicsExtractor g, String t, int cx, int y) {
        barra(g, Component.literal(t), cx, y);
        sprite(g, "boss_bar/purple_background", cx - 91, y + 9, 182, 5);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.parse("boss_bar/purple_progress"), 182, 5, 0, 0, cx - 91, y + 9, 130, 5);
    }

    private static void leitura(GuiGraphicsExtractor g, int cx, int y, String tipo, String um, String dois) {
        String k = "galaxico.hud.leitura." + tipo;
        if (!tem(k)) { simples(g, um + " · " + dois, cx, y); return; }
        barra(g, chave(k, INTERFACE + "leitura", coluna(um, INTERFACE + "leitura_primaria", MARFIM, 156), coluna(dois, INTERFACE + "leitura_secundaria", 0xa8c8c5, 156)), cx, y);
    }

    private static void jetpack(GuiGraphicsExtractor g, int cx, int y) {
        String topo = "galaxico.motor.topo.impulso.on", fim = "galaxico.motor.fim.", f = PROPULSAO + "instrumentos";
        String[] faixa = {"combustivel.15", "integridade.18", "velocidade.12"}, valor = {"300/400 u", "92%", "64 km/h"};
        int[] cor = {CIANO, LILAS, OURO};
        if (!tem(topo)) { simples(g, "Jetpack · 300/400 u", cx, y + 2); return; }
        var a = Component.empty().append(chave(topo, f)); var b = Component.empty().append(chave(fim + "impulso.on", f));
        for (int i = 0; i < 3; i++) {
            a.append(chave("galaxico.motor.regua." + faixa[i], f, coluna(valor[i], PROPULSAO + "leituras", cor[i], 47)));
            b.append(chave(fim + faixa[i], f));
        }
        barra(g, a, cx, y + 2); barra(g, b, cx, y + 21);
    }

    private static void missao(GuiGraphicsExtractor g, int cx, int y) {
        String acao = "Fale com Pipo", longe = " · 18 m", placar = "1/3", nome = "Primeiros passos", placa = INTERFACE + "leitura", um = INTERFACE + "leitura_primaria";
        if (!"%2$s".equals(bruto("galaxico.hud.forja.clima_central"))) { simples(g, acao + longe + " · " + nome, cx, y); return; }
        var f = Minecraft.getInstance().font;
        int livre = 156 - f.width(com(acao, um, MARFIM)) - f.width(com(longe, um, MARFIM)) - f.width(com(placar, um, MARFIM));
        var c = Component.empty().append(com("\ueb00\ue900", INTERFACE + "cartoes", 0xffffff))
            .append(com("\ueb20\ue800\ueb21\ue800\ueaf0" + (char) (0xeb40 + 7) + "\ue800\ueaf1\ue801", placa, 0xffffff))
            .append(com(acao, um, MARFIM)).append(com(longe + espaco(livre) + placar, um, CIANO)).append(com("\ue802", placa, 0xffffff))
            .append(coluna(nome, INTERFACE + "leitura_secundaria", 0xb8ccd4, 156)).append(com("\ue803", placa, 0xffffff));
        barra(g, c, cx, y);
    }

    private static void chefe(GuiGraphicsExtractor g, int cx, int y) {
        if (Minecraft.getInstance().getResourceManager().getResource(Identifier.parse("galaxico_bosses:font/" + CHEFE + ".json")).isEmpty()) {
            simples(g, "Matriarca de Sílica · Fase 1", cx, y); return;
        }
        char e = '\ue0f0'; var t = new StringBuilder();
        for (char c : new char[] {'\ue020', '\ue030', '\ue031', '\ue061', '\ue047', '\ue042', '\ue04a', '\ue063'}) t.append(c).append(e); // 72%
        t.append('\ue0f1').append('\ue070').append(e);
        for (int i = 0; i < 25; i++) t.append((char) (0xe000 + Math.clamp(108 - i * 6, 0, 6))).append(e);
        t.append('\ue064').append(e).append('\ue021').append(e);
        barra(g, com(t.toString(), "galaxico_bosses:" + CHEFE, 0xffffff), cx, y);
    }

    /** Uma das três placas da linha de vitais (armadura, vida, fome). */
    private static void carta(GuiGraphicsExtractor g, int n, int x, int y, String valor, String teto, int cheio, int cor) {
        String arte = INTERFACE + "forja_vitais"; int largura = 6 * valor.length() + 4 * teto.length();
        var c = Component.empty().append(chave("galaxico.hud.forja.placa." + n, arte)).append(desvio(-59))
            .append(Component.translatable("galaxico.hud.forja.rotulo." + n).withStyle(estilo(arte, cor))).append(desvio(4 - 59))
            .append(com("" + (char) (0xeb10 + cheio), arte, cor)).append(desvio(16 - 4 - 51))
            .append(com(valor, INTERFACE + "forja_numeros", MARFIM)).append(com(teto, INTERFACE + "forja_numeros_compactos", NEVOA)).append(desvio(42 - largura));
        g.text(Minecraft.getInstance().font, c, x, y - 7, -1);
    }
    private static MutableComponent desvio(int px) { return px == 0 ? Component.empty() : com("" + (char) (0xe300 + px), INTERFACE + "forja_vitais", 0xffffff); }

    /** Gente de mentira para a lista de jogadores: {nick, cargo, planeta, cor do cargo}. */
    static final List<String[]> TURMA = List.of(new String[] {"Pipo", "ADMIN", "Náris", "ffbe53"}, new String[] {"Lina", "VIP", "Virídia", "ff9f7a"},
        new String[] {"Orion", "PLAYER", "Ferrum", "b9cdd3"}, new String[] {"Vega", "PLAYER", "Pelágia", "b9cdd3"});
}
