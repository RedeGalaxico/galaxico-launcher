package br.com.galaxico.cliente;

import com.google.gson.*;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Posição e tamanho dos HUDs escolhidos pelo jogador. Guarda frações da tela livre: vale para qualquer resolução. */
public enum Huds {
    PLACAR("Placar"), TAB("Lista de jogadores"), NAVE("Painel da nave"), JETPACK("Jetpack"), AMBIENTE("Clima e oxigênio"),
    MISSAO("Missão do diário"), CHEFES("Chefes"), ARMADURA("Armadura"), VIDA("Vida"), FOME("Fome"), ITENS("Itens e experiência"),
    EFEITOS("Efeitos"), AVISOS("Avisos"), TITULO("Títulos"), CHAT("Chat");

    public static final float MIN = .5f, MAX = 2f;
    public final String nome;
    /** Fração da área livre (0 a 1). Negativo = lugar original. */
    float fx = -1, fy = -1, escala = 1;
    /** Escolhido no editor para não aparecer. */
    boolean oculto;
    /** Só enquanto o editor está aberto, nunca salvos: escondidos para ver melhor e trocados pela prévia. */
    static final java.util.EnumSet<Huds> NA_EDICAO = java.util.EnumSet.noneOf(Huds.class), COM_PREVIA = java.util.EnumSet.noneOf(Huds.class);
    /** Alinhamento automático do editor. */
    static boolean ima = true;
    /** Pontos no mundo que levam até o objetivo do diário. */
    public static boolean caminho = true;
    /** Última área ocupada na tela, em unidades da interface. */
    float x, y, w, h;
    long visto;
    /** Só nas barras do topo: quantas há e onde a primeira aparece. */
    int barras = 1; float topo = -1;
    private static final java.util.EnumSet<Huds> MEDIDOS = java.util.EnumSet.noneOf(Huds.class);
    private static org.joml.Matrix3x2f base;

    boolean barra() { return ordinal() >= NAVE.ordinal() && ordinal() <= CHEFES.ordinal(); }
    static boolean novo(Huds h) { return MEDIDOS.contains(h); }
    static void marcar(Huds h) { MEDIDOS.add(h); h.visto = System.nanoTime(); }
    static void fimDaMedida() { MEDIDOS.clear(); }
    /** Vida e fome ficam dentro da barra de itens: cada uma parte da tela limpa, sem herdar o ajuste dos itens. */
    public static void guardarBase(GuiGraphicsExtractor g) { base = new org.joml.Matrix3x2f(g.pose()); }
    public static void soltarBase() { base = null; }

    Huds(String nome) { this.nome = nome; }

    boolean padrao() { return fx < 0 && fy < 0 && escala == 1 && !oculto; }
    /** Escondido agora, de vez ou só na edição. */
    boolean some() { return oculto || NA_EDICAO.contains(this); }
    /** O verdadeiro não aparece: escondido ou trocado pela prévia do editor. */
    private boolean fora() { return some() || COM_PREVIA.contains(this); }
    /** Pode ser desenhado direto pelo jogo, sem nenhum ajuste. */
    boolean intacto() { return padrao() && !fora(); }
    void redefinir() { fx = fy = -1; escala = 1; oculto = false; }
    boolean visivel() { return System.nanoTime() - visto < 250_000_000L; }

    private static float fracao(float escolhida, float natural, float tamanho, float tela) {
        if (escolhida >= 0) return escolhida;
        float livre = tela - tamanho;
        return livre <= 0 ? .5f : Math.clamp(natural / livre, 0f, 1f);
    }

    /** Recebe o lugar original sem escala e atualiza a área final. Ampliar mantém o painel preso ao mesmo lado da tela. */
    void colocar(float nx, float ny, float nw, float nh, float largura, float altura) {
        w = nw * escala; h = nh * escala;
        x = fracao(fx, nx, nw, largura) * (largura - w);
        y = fracao(fy, ny, nh, altura) * (altura - h);
    }

    void mover(float px, float py, float largura, float altura) {
        fx = largura - w <= 0 ? .5f : Math.clamp(px / (largura - w), 0f, 1f);
        fy = altura - h <= 0 ? .5f : Math.clamp(py / (altura - h), 0f, 1f);
    }

    /** Lugar original dos HUDs do jogo. */
    float[] natural(int l, int a) {
        return switch (this) {
            case PLACAR -> { float s = PlacarHud.escala(l, a); int w = Math.round(129 * s), h = Math.round(204 * s); yield new float[] {l - w - 8, (a - h) / 2, w, h}; }
            case TAB -> new float[] {(l - 240) / 2f, 10, 240, 130};
            case NAVE -> emY(barraEm(l, 242, br.com.galaxico.cliente.jetpack.HudCabine.altura()), 4);
            case JETPACK -> barraEm(l, 214, 46);
            case AMBIENTE, MISSAO -> barraEm(l, 214, 19 * barras + 1);
            case CHEFES -> barraEm(l, 214, 19 * barras + 4);
            case ARMADURA -> Vitais.cartas() ? new float[] {l / 2 - 91, a - 65, 58, 23} : new float[] {l / 2 - 91, a - 49, 81, 9};
            case VIDA -> Vitais.cartas() ? new float[] {l / 2 - 29, a - 65, 58, 23} : new float[] {l / 2 - 91, a - 39, 81, 9};
            case FOME -> Vitais.cartas() ? new float[] {l / 2 + 33, a - 65, 58, 23} : new float[] {l / 2 + 10, a - 39, 81, 9};
            case EFEITOS -> new float[] {l - 102, 0, 102, 52};
            case ITENS -> new float[] {l / 2f - 91, a - 36, 182, 36};
            case AVISOS -> new float[] {l / 2f - 100, a - 78, 200, 13};
            case TITULO -> new float[] {l / 2f - 100, a / 2f - 45, 200, 74};
            case CHAT -> new float[] {0, a - 130, Math.min(330, l), 90};
        };
    }

    private static float[] barraEm(int l, float w, float h) { w = Math.min(w, l - 4); return new float[] {(l - w) / 2f, 1, w, h}; }

    private static float[] emY(float[] n, float y) { n[1] = y; return n; }

    /** Onde o editor mostra o HUD ainda no lugar original. As barras ausentes ficam lado a lado para não se cobrirem. */
    float[] lugar(int l, int a) {
        var n = natural(l, a);
        if (!barra()) return n;
        if (visivel() && topo >= 0) n[1] = topo;
        else {
            if (this == NAVE) return n;
            float meio = l / 2f; boolean esquerda = this == JETPACK || this == MISSAO, segundo = this == MISSAO || this == CHEFES;
            if (l >= 690) { // cabe dos dois lados da nave
                n[0] = esquerda ? meio - 127 - n[2] : meio + 127;
                n[1] = !segundo ? 1 : esquerda ? 50 : 42;
                return n;
            }
            // Tela estreita: embaixo da nave e das barras de verdade que estiverem no centro.
            float y = 6 + br.com.galaxico.cliente.jetpack.HudCabine.altura();
            for (var h : values()) if (h.barra() && h.visivel() && h.padrao() && h.topo >= 0) y = Math.max(y, h.topo + h.natural(l, a)[3] + 2);
            if (l >= 432) { n[0] = esquerda ? meio - 2 - n[2] : meio + 2; n[1] = y + (!segundo ? 0 : esquerda ? 49 : 41); }
            else n[1] = y + switch (this) { case JETPACK -> 0; case MISSAO -> 48; case AMBIENTE -> 69; default -> 109; };
        }
        return n;
    }

    /** Move o que o jogo desenhar em seguida. Sempre em par com {@link #fechar}. */
    public void abrir(GuiGraphicsExtractor g) {
        var n = natural(g.guiWidth(), g.guiHeight());
        colocar(n[0], n[1], n[2], n[3], g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        if (base != null && this != ITENS) g.pose().set(base);
        // Oculto vai para fora da tela: o que o jogo mede e desenha dentro dele continua funcionando.
        if (fora()) { g.pose().translate(-30000, 0); return; }
        if (padrao()) return;
        g.pose().translate(x, y);
        g.pose().scale(escala, escala);
        g.pose().translate(-n[0], -n[1]);
    }
    public void fechar(GuiGraphicsExtractor g) { g.pose().popMatrix(); }

    private static Path arquivo() { return FabricLoader.getInstance().getConfigDir().resolve("galaxico-huds.json"); }

    private static float numero(JsonObject o, String k, float padrao, float min, float max) {
        try {
            float v = o.get(k).getAsFloat();
            return Float.isFinite(v) ? Math.clamp(v, min, max) : padrao;
        } catch (RuntimeException e) { return padrao; }
    }

    public static void carregar() {
        try {
            if (!Files.exists(arquivo())) return;
            var json = JsonParser.parseString(Files.readString(arquivo())).getAsJsonObject();
            if (json.get("telas") instanceof JsonObject telas) for (var k : telas.keySet()) Telas.TAMANHOS.put(k, Math.round(numero(telas, k, 1, 1, 20)));
            if (json.get("ima") instanceof JsonPrimitive v && v.isBoolean()) ima = v.getAsBoolean();
            if (json.get("caminho") instanceof JsonPrimitive v && v.isBoolean()) caminho = v.getAsBoolean();
            for (var hud : values()) {
                if (!(json.get(hud.name().toLowerCase()) instanceof JsonObject o)) continue;
                hud.fx = numero(o, "x", -1, -1, 1); hud.fy = numero(o, "y", -1, -1, 1);
                hud.escala = numero(o, "escala", 1, MIN, MAX);
                hud.oculto = o.get("oculto") instanceof JsonPrimitive v && v.isBoolean() && v.getAsBoolean();
            }
        } catch (Exception erro) { System.err.println("[Galáxico] config/galaxico-huds.json ignorado: " + erro); }
    }

    static void salvar() {
        var json = new JsonObject();
        for (var hud : values()) {
            if (hud.padrao()) continue;
            var o = new JsonObject();
            o.addProperty("x", hud.fx); o.addProperty("y", hud.fy); o.addProperty("escala", hud.escala);
            if (hud.oculto) o.addProperty("oculto", true);
            json.add(hud.name().toLowerCase(), o);
        }
        if (!ima) json.addProperty("ima", false);
        if (!caminho) json.addProperty("caminho", false);
        var telas = new JsonObject();
        Telas.TAMANHOS.forEach(telas::addProperty);
        if (!Telas.TAMANHOS.isEmpty()) json.add("telas", telas);
        try {
            Files.createDirectories(arquivo().getParent());
            Files.writeString(arquivo(), new GsonBuilder().setPrettyPrinting().create().toJson(json));
        } catch (Exception erro) { System.err.println("[Galáxico] não salvei os HUDs: " + erro); }
    }
}
