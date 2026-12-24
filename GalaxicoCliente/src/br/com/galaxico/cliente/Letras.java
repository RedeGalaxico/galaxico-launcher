package br.com.galaxico.cliente;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Fontes do placar em tamanho exato de pixel da tela. Cada letra vai uma vez para a textura e recebe a cor ao desenhar. */
final class Letras {
    private static final int LADO = 512;
    private static final Map<String, Letras> USADAS = new HashMap<>();
    private static int serie;
    private record Letra(int u, int v, int w, float avanco) {}

    private final Font fonte;
    private final int alto, base;
    private final Identifier id;
    private final DynamicTexture tx;
    private final Map<Integer, Letra> letras = new HashMap<>();
    private int cx = 1, cy = 1;
    private boolean suja;

    private Letras(Font f, int tamanho) {
        fonte = f.deriveFont((float) tamanho);
        var g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        var m = g.getFontMetrics(fonte);
        base = m.getAscent() + 1; alto = base + m.getDescent() + 1;
        g.dispose();
        id = Identifier.parse("galaxico:letras/" + serie++);
        tx = new DynamicTexture("Letras Galáxico", LADO, LADO, true);
        Minecraft.getInstance().getTextureManager().register(id, tx);
    }

    /** Só no início do quadro, antes de qualquer desenho com estas texturas. */
    static void arrumar() {
        if (USADAS.size() <= 24) return;
        USADAS.values().forEach(l -> Minecraft.getInstance().getTextureManager().release(l.id));
        USADAS.clear();
    }

    static Letras de(boolean pixel, int tamanho) {
        int t = Math.clamp(tamanho, 5, 96);
        return USADAS.computeIfAbsent((pixel ? "p" : "b") + t, k ->
            new Letras(pixel ? PlacarHud.sinal() : new Font("Bahnschrift", Font.BOLD, t), t));
    }

    private Letra letra(int c) {
        var pronta = letras.get(c);
        if (pronta != null) return pronta;
        var f = fonte.canDisplay(c) ? fonte : new Font(Font.DIALOG, Font.BOLD, fonte.getSize());
        String s = new String(Character.toChars(c));
        var medida = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        medida.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        medida.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        float avanco = (float) medida.getFontMetrics(f).getStringBounds(s, medida).getWidth();
        medida.dispose();
        int w = Math.min((int) Math.ceil(avanco) + 4, LADO - 2);
        if (cx + w >= LADO) { cx = 1; cy += alto + 1; }
        Letra nova;
        if (cy + alto >= LADO) nova = new Letra(0, 0, 0, avanco); // textura cheia: mantém o espaço da letra
        else {
            var foto = new BufferedImage(w, alto, BufferedImage.TYPE_INT_ARGB);
            var g = foto.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(f); g.setColor(Color.WHITE); g.drawString(s, 1, base); g.dispose();
            var pix = tx.getPixels();
            for (int y = 0; y < alto; y++) for (int x = 0; x < w; x++) pix.setPixel(cx + x, cy + y, foto.getRGB(x, y) >>> 24 == 0 ? 0 : foto.getRGB(x, y) | 0xffffff);
            nova = new Letra(cx, cy, w, avanco); cx += w + 1; suja = true;
        }
        letras.put(c, nova);
        return nova;
    }

    float largura(String s) { float w = 0; for (int c : s.codePoints().toArray()) w += letra(c).avanco; return w; }

    String cortar(String s, float max) {
        if (largura(s) <= max) return s;
        while (!s.isEmpty() && largura(s + "…") > max) s = s.substring(0, s.offsetByCodePoints(s.length(), -1));
        return s + "…";
    }

    /** Centraliza na vertical em y pela altura das maiúsculas. cores: uma por caractere, ou uma só para todos. */
    float desenhar(GuiGraphicsExtractor g, String s, float x, float y, int... cores) {
        int topo = Math.round(y + fonte.getSize2D() * .36f) - base, i = 0;
        var pontos = s.codePoints().toArray();
        for (int c : pontos) letra(c);
        if (suja) { tx.upload(); suja = false; }
        for (int c : pontos) {
            var l = letra(c);
            if (l.w > 0 && !Character.isWhitespace(c))
                g.blit(RenderPipelines.GUI_TEXTURED, id, Math.round(x) - 1, topo, l.u, l.v, l.w, alto, l.w, alto, LADO, LADO, 0xff000000 | cores[Math.min(i, cores.length - 1)]);
            x += l.avanco; i++;
        }
        return x;
    }
}
