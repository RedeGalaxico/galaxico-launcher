package br.com.galaxico.cliente;

import java.awt.image.BufferedImage;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Lista de jogadores com a arte do placar. Ordem, cargos e planetas chegam prontos do servidor. */
public final class TabHud {
    private static final int FUNDO = 0xf21a2227, TOPO = 0xf214282e, LINHA = 0xff29464e, CIANO = 0xff48dbf1, MENTA = 0xff78f5b1,
        OURO = 0xffffbe53, CLARO = 0xfff1d5 | 0xff000000, CINZA = 0xffb9cdd3, CARTAO = 0xff202c32, EU = 0xff1f3a38;
    /** Medidas na escala da arte do placar (3 pontos por unidade da interface). */
    private static final int LARGO = 372, ALTO = 50, VAO = 8, MARGEM = 20, CABECA = 100, PE = 50, TITULO = 34;
    private static final Identifier ICONES = Identifier.parse("galaxico:placar_icones");
    private static DynamicTexture icones;
    private static int nIcone;
    private static boolean falha;

    private record Linha(PlayerInfo info, String nick, String cargo, int[] cores, String planeta, int grupo) {}
    private static final String[] GRUPOS = {"EQUIPE", "VIPS", "JOGADORES"};
    private static final int[] TINTAS = {0xffbe53, 0xff9f7a, 0x48dbf1};

    private TabHud() {}

    static void esquecerIcones() { icones = null; }

    private static void prepararIcones() throws Exception {
        if (icones != null) return;
        BufferedImage folha = PlacarHud.folha();
        nIcone = folha.getWidth() / 24;
        var tx = new DynamicTexture("Ícones do placar", folha.getWidth(), folha.getHeight(), true);
        for (int y = 0; y < folha.getHeight(); y++) for (int x = 0; x < folha.getWidth(); x++) tx.getPixels().setPixel(x, y, folha.getRGB(x, y));
        tx.upload();
        Minecraft.getInstance().getTextureManager().register(ICONES, tx);
        icones = tx;
    }

    private static int corPlaneta(String p) {
        return switch (p) {
            case "Náris" -> 0xb9b2f5; case "Ferrum" -> 0xe39a6b; case "Virídia" -> 0x7fe08a; case "Áurea" -> 0xffd36b;
            case "Pelágia" -> 0x5fb4ff; case "Ígnea" -> 0xff7a5c; case "Umbra" -> 0xb57bff; case "Aster" -> 0x8fe8f0;
            default -> 0xb9cdd3;
        };
    }

    private static Linha ler(PlayerInfo info, Component nome) {
        var texto = new StringBuilder(); var cores = new ArrayList<Integer>();
        nome.visit((estilo, parte) -> {
            int cor = estilo.getColor() == null ? 0xfff1d5 : estilo.getColor().getValue();
            parte.codePoints().forEach(c -> { texto.appendCodePoint(c); cores.add(cor); });
            return Optional.empty();
        }, Style.EMPTY);
        String t = texto.toString(), nick = info.getProfile().name();
        int i = t.lastIndexOf(nick);
        if (i < 0) return new Linha(info, t.strip(), "", new int[] {0xfff1d5}, "", 2);
        // Cargo sem os enfeites das pontas (✦ ›), com a cor de cada letra para manter a animação.
        int a = 0, b = i;
        while (a < b && !Character.isLetterOrDigit(t.charAt(a))) a++;
        while (b > a && !Character.isLetterOrDigit(t.charAt(b - 1))) b--;
        String cargo = t.substring(a, b);
        int ini = t.codePointCount(0, a), n = cargo.codePointCount(0, cargo.length());
        var tinta = new int[Math.max(1, n)]; tinta[0] = 0xb9cdd3;
        for (int k = 0; k < n; k++) tinta[k] = cores.get(ini + k);
        String resto = t.substring(i + nick.length()); int ponto = resto.lastIndexOf('•');
        String k = cargo.toLowerCase(Locale.ROOT);
        int grupo = k.contains("vip") ? 1 : k.isEmpty() || k.equals("player") ? 2 : 0;
        return new Linha(info, nick, cargo.toUpperCase(Locale.ROOT), tinta, ponto < 0 ? "" : resto.substring(ponto + 1).strip(), grupo);
    }

    /** Desenho em pixels da tela a partir das medidas da arte. */
    private record Tela(GuiGraphicsExtractor g, float f) {
        int p(float v) { return Math.round(v * f); }
        void bloco(float x, float y, float w, float h, int cor) {
            int a = p(x), b = p(y); g.fill(a, b, Math.max(a + 1, p(x + w)), Math.max(b + 1, p(y + h)), cor);
        }
        Letras letras(boolean pixel, float t) { return Letras.de(pixel, Math.max(5, p(t))); }
        float largura(String s, boolean pixel, float t) { return letras(pixel, t).largura(s) / f; }
        void texto(String s, float x, float y, float t, boolean pixel, int... cor) { letras(pixel, t).desenhar(g, s, x * f, y * f, cor); }
        void direita(String s, float x, float y, float t, boolean pixel, int cor) { texto(s, x - largura(s, pixel, t), y, t, pixel, cor); }
        void icone(int n, float x, float y, float lado, int cor) {
            g.blit(RenderPipelines.GUI_TEXTURED, ICONES, p(x), p(y), 0f, (18 + 9 * n) * nIcone, p(lado), p(lado), 9 * nIcone, 9 * nIcone, 24 * nIcone, 63 * nIcone, cor);
        }
    }

    public static boolean ativo(Minecraft mc) {
        if (falha || mc.player == null || mc.level == null) return false;
        var obj = mc.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR);
        return obj != null && "gx_placar".equals(obj.getName());
    }

    public static boolean desenhar(GuiGraphicsExtractor g, List<PlayerInfo> jogadores, PlayerTabOverlay lista) { return desenhar(g, jogadores, lista, false); }

    /** soMedir: calcula a área ocupada sem desenhar, para o editor. */
    static boolean desenhar(GuiGraphicsExtractor g, List<PlayerInfo> jogadores, PlayerTabOverlay lista, boolean soMedir) {
        var mc = Minecraft.getInstance();
        if (!ativo(mc)) return false;
        if (Huds.TAB.some() && !soMedir) return true;
        try {
            prepararIcones(); Letras.arrumar();
            pintar(g, mc, jogadores.stream().limit(80).map(i -> ler(i, lista.getNameForDisplay(i))).toList(), jogadores.size(), soMedir);
            return true;
        } catch (Exception | LinkageError e) { falha = true; e.printStackTrace(); return false; }
    }

    /** Prévia do editor quando o servidor não mandou o placar. */
    static void amostra(GuiGraphicsExtractor g, boolean soMedir) {
        var mc = Minecraft.getInstance();
        if (falha || mc.player == null) return;
        try {
            prepararIcones(); Letras.arrumar();
            if (turma == null) {
                turma = new ArrayList<>();
                turma.add(new Linha(new PlayerInfo(mc.player.getGameProfile(), false), mc.player.getGameProfile().name(), "PLAYER", new int[] {0xb9cdd3}, "Náris", 2));
                for (var p : Amostras.TURMA) turma.add(new Linha(new PlayerInfo(new com.mojang.authlib.GameProfile(UUID.nameUUIDFromBytes(p[0].getBytes()), p[0]), false), p[0], p[1],
                    new int[] {Integer.parseInt(p[3], 16)}, p[2], p[1].equals("VIP") ? 1 : p[1].equals("PLAYER") ? 2 : 0));
            }
            pintar(g, mc, turma, turma.size(), soMedir);
        } catch (Exception | LinkageError e) { falha = true; e.printStackTrace(); }
    }
    private static List<Linha> turma;

    private static void pintar(GuiGraphicsExtractor g, Minecraft mc, List<Linha> linhas, int total, boolean soMedir) {
        double gs = mc.getWindow().getGuiScale();
        float telaL = g.guiWidth(), telaA = g.guiHeight();
        int maior = 0; var porGrupo = new ArrayList<List<Linha>>();
        for (int i = 0; i < 3; i++) { int k = i; var l = linhas.stream().filter(x -> x.grupo == k).toList(); porGrupo.add(l); maior = Math.max(maior, l.size()); }
        int colunas = linhas.size() > 45 ? 4 : linhas.size() > 24 ? 3 : maior > 1 || linhas.size() > 5 ? 2 : 1;
        int altura = CABECA + 12 + PE;
        for (var l : porGrupo) if (!l.isEmpty()) altura += TITULO + (l.size() + colunas - 1) / colunas * (ALTO + VAO) + 4;
        int largura = Math.max(560, MARGEM * 2 + colunas * LARGO + (colunas - 1) * VAO);
        int coluna = (largura - MARGEM * 2 - (colunas - 1) * VAO) / colunas;

        // Mesma proporção do placar. Encolhe só se não couber na tela.
        float natural = Math.min(1f / 3, Math.min((telaL - 12) / largura, (telaA - 16) / altura));
        var hud = Huds.TAB;
        float teto = Math.min(Huds.MAX, Math.min(telaL / (largura * natural), telaA / (altura * natural)));
        float pedida = hud.escala; hud.escala = Math.min(pedida, teto);
        hud.colocar((telaL - largura * natural) / 2, 8, largura * natural, altura * natural, telaL, telaA);
        float f = (float) (natural * hud.escala * gs);
        hud.escala = pedida; hud.visto = System.nanoTime();
        if (soMedir) return;

        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate((float) (Math.round(hud.x * gs) / gs), (float) (Math.round(hud.y * gs) / gs));
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        var t = new Tela(g, f);

        // Moldura, com os cantos recortados do placar
        t.bloco(6, 6, largura, altura, 0x99000000);
        t.bloco(4, 0, largura - 8, altura, FUNDO); t.bloco(0, 4, 4, altura - 8, FUNDO); t.bloco(largura - 4, 4, 4, altura - 8, FUNDO);
        t.bloco(4, 4, largura - 8, CABECA - 4, TOPO); t.bloco(4, altura - PE, largura - 8, PE - 4, TOPO);
        t.bloco(4, 0, largura - 8, 4, 0xff3c5058); t.bloco(4, altura - 4, largura - 8, 4, 0xff10181c);
        t.bloco(0, 4, 4, altura - 8, 0xff2a3b42); t.bloco(largura - 4, 4, 4, altura - 8, 0xff10181c);

        // Cabeçalho
        int dy = 12;
        g.blit(RenderPipelines.GUI_TEXTURED, ICONES, t.p(MARGEM), t.p(dy + 2), 0f, 0f, t.p(96), t.p(72), 24 * nIcone, 18 * nIcone, 24 * nIcone, 63 * nIcone, -1);
        t.texto("GALÁXICO", 131, dy + 29, 42, true, 0x05090b); t.texto("GALÁXICO", 128, dy + 25, 42, true, 0xfff1d5);
        String[] v = PlacarHud.valores();
        t.texto(v == null ? "" : v[0].replace(" ", "   ·   "), 129, dy + 62, 20, false, 0xc2d7dd);
        String online = v == null ? total + "" : v[6];
        float dir = largura - MARGEM - 4;
        t.direita(online, dir, dy + 28, 30, false, 0x78f5b1);
        t.icone(2, dir - t.largura(online, false, 30) - 40, dy + 13, 30, -1);
        t.direita("online", dir, dy + 62, 20, false, 0xb9cdd3);
        t.bloco(4, CABECA, largura - 8, 4, LINHA);
        t.bloco(4, CABECA, 26, 4, CIANO); t.bloco(34, CABECA, 9, 4, CIANO);
        t.bloco(largura - 30, CABECA, 26, 4, CIANO); t.bloco(largura - 43, CABECA, 9, 4, CIANO);

        float y = CABECA + 12;
        for (int i = 0; i < 3; i++) {
            var l = porGrupo.get(i); if (l.isEmpty()) continue;
            t.texto(GRUPOS[i], MARGEM + 4, y + 15, 21, true, TINTAS[i]);
            float fim = MARGEM + 4 + t.largura(GRUPOS[i], true, 21) + 12;
            String n = "" + l.size();
            t.direita(n, largura - MARGEM - 4, y + 15, 20, false, TINTAS[i]);
            t.bloco(fim, y + 14, largura - MARGEM - 16 - t.largura(n, false, 20) - fim, 3, LINHA);
            y += TITULO;
            for (int k = 0; k < l.size(); k++) cartao(t, mc, l.get(k), MARGEM + k % colunas * (coluna + VAO), y + k / colunas * (ALTO + VAO), coluna);
            y += (l.size() + colunas - 1) / colunas * (ALTO + VAO) + 4;
        }

        // Rodapé
        float py = altura - PE;
        t.bloco(4, py, largura - 8, 3, LINHA);
        float meio = py + 25;
        String site = "redegalaxico.com.br"; float lw = t.largura(site, false, 21);
        t.texto(site, (largura - lw) / 2, meio, 21, false, 0x48dbf1);
        if (v != null) { t.icone(4, MARGEM + 2, meio - 12, 24, -1); t.texto(v[8], MARGEM + 34, meio, 20, false, 0xfff1d5); }
        var eu = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (eu != null) {
            t.direita(eu.getLatency() + " ms", dir, meio, 20, false, corPing(eu.getLatency()));
            sinal(t, dir - t.largura(eu.getLatency() + " ms", false, 20) - 32, meio + 8, eu.getLatency());
        }
        g.pose().popMatrix();
    }

    private static int corPing(int ms) { return ms < 0 ? 0x5c6b71 : ms < 120 ? 0x78f5b1 : ms < 250 ? 0xffbe53 : 0xff7388; }

    private static void sinal(Tela t, float x, float base, int ms) {
        int cheias = ms < 0 ? 0 : ms < 80 ? 4 : ms < 150 ? 3 : ms < 300 ? 2 : 1;
        for (int i = 0; i < 4; i++) t.bloco(x + i * 6, base - 5 - i * 4, 4, 5 + i * 4, i < cheias ? 0xff000000 | corPing(ms) : 0xff35474c);
    }

    private static void cartao(Tela t, Minecraft mc, Linha l, float x, float y, float w) {
        boolean eu = l.info.getProfile().id().equals(mc.player.getUUID());
        t.bloco(x, y, w, ALTO, eu ? EU : CARTAO);
        t.bloco(x, y, 5, ALTO, 0xff000000 | (l.cargo.isEmpty() ? 0x35474c : l.cores[l.cores.length / 2]));
        float lado = 36, fx = x + 14, fy = y + 7;
        t.bloco(fx - 3, fy - 3, lado + 6, lado + 6, 0xff35474c); t.bloco(fx - 1.5f, fy - 1.5f, lado + 3, lado + 3, 0xff050a0e);
        PlayerFaceExtractor.extractRenderState(t.g, l.info.getSkin(), t.p(fx), t.p(fy), t.p(lado));
        float dir = x + w - 12, tx = fx + lado + 14;
        sinal(t, dir - 22, y + 21, l.info.getLatency());
        float livre = dir - 34 - tx;
        var letras = t.letras(false, 22);
        t.texto(letras.cortar(l.nick, livre * t.f), tx, l.cargo.isEmpty() ? y + 25 : y + 14, 22, false, 0xfff1d5);
        float limite = dir;
        if (!l.planeta.isEmpty()) {
            t.direita(l.planeta, dir, y + 36, 17, false, corPlaneta(l.planeta));
            limite = dir - t.largura(l.planeta, false, 17) - 10;
        }
        if (!l.cargo.isEmpty()) {
            var p = t.letras(false, 18);
            t.texto(p.cortar(l.cargo, (limite - tx) * t.f), tx, y + 36, 18, false, l.cores);
        }
    }
}
