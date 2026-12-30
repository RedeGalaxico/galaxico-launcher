package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jei.Atalhos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Mapa de missões: a história na horizontal, com ramos para cima e para baixo. O servidor manda os dados e confere cada ação. */
public final class MapaMissoes extends Screen {
    static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff7d8d94;
    private static final int FUNDO = 0xff05080f, PAINEL = 0xf00a121b, BORDA = 0xff24414d;
    static final Identifier BRILHO = id("brilho"), DISCO = id("disco"), ANEL = id("anel");
    private static final Pattern CHAVE = Pattern.compile("\\{([a-z0-9_.]+)}");
    static final Map<String, Integer> CORES = Map.of("naris", 0x48dbf1, "ferrum", 0xff9a4d, "viridia", 0x8df06a, "aurea", 0xffd257,
        "pelagia", 0x5aa2ff, "ignea", 0xff6250, "umbra", 0xb98bff, "aster", 0xfff1d5, "espaco", 0xa9c4d0, "todos", 0xf0a8ff);
    static final Map<String, String> PLANETAS = Map.of("naris", "Náris", "ferrum", "Ferrum", "viridia", "Virídia", "aurea", "Áurea",
        "pelagia", "Pelágia", "ignea", "Ígnea", "umbra", "Umbra", "aster", "Aster", "espaco", "Espaço", "todos", "Todos os planetas");
    static final int BLOQUEADA = 0, ABERTA = 1, FEITA = 2, TOPO = 34, BASE = 48;
    static final Identifier LOGO = Identifier.fromNamespaceAndPath("galaxico", "carregamento/logo.png"), CEU = id("ceu");
    private static final List<String> ORDEM = List.of("naris", "ferrum", "viridia", "aurea", "pelagia", "ignea", "umbra", "aster");
    /** Tamanho do mapa, tirado dos pontos que o servidor manda. */
    private int mapaX = 5400, mapaY = 540;

    private static final Set<String> PLANETARIO = Set.of("principal", "ponte", "cadeia", "mundo", "frota", "guia", "ramo", "licao");
    private static final Map<String, Identifier> ARTE = new HashMap<>();
    static Identifier arte(String n) { return ARTE.computeIfAbsent(n, MapaMissoes::id); }

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath("galaxico", "textures/mapa/" + n + ".png"); }

    // ---- Rede ----------------------------------------------------------------

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "missoes"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }

    /** Vazio: só avisa ao servidor que esta versão sabe mostrar os moradores em 3D. */
    record Sinal() implements CustomPacketPayload {
        static final Type<Sinal> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "moradores"));
        static final StreamCodec<FriendlyByteBuf, Sinal> CODEC = new StreamCodec<>() {
            @Override public Sinal decode(FriendlyByteBuf b) { b.skipBytes(b.readableBytes()); return new Sinal(); }
            @Override public void encode(FriendlyByteBuf b, Sinal s) { }
        };
        @Override public Type<Sinal> type() { return TIPO; }
    }

    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Sinal.TIPO, Sinal.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Sinal.TIPO, (d, c) -> { });
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> receber(d.bruto));
        ClientReceiveMessageEvents.GAME.register((texto, sobreposto) -> {
            // O texto da barra de ação é o painel de vida e não interessa aqui.
            if (!sobreposto && Minecraft.getInstance().gui.screen() instanceof MapaMissoes m) { m.aviso = texto; m.avisoAte = System.currentTimeMillis() + 5000; }
        });
    }

    private static void receber(byte[] bruto) {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            var j = JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(z.readNBytes(1 << 22)), StandardCharsets.UTF_8)).getAsJsonObject();
            var mc = Minecraft.getInstance();
            var atual = mc.gui.screen() instanceof MapaMissoes m ? m : null;
            switch (texto(j, "t")) {
                case "mapa" -> {
                    boolean nova = atual == null;
                    if (nova) { atual = new MapaMissoes(); mc.gui.setScreen(atual); }
                    boolean terminou = atual.mapa(j);
                    if (terminou) Sons.tocar("diario_conclui"); else if (nova) Sons.tocar("diario_abre");
                }
                case "no" -> { if (atual != null) atual.detalhe(j); }
                case "tela" -> {
                    if (atual == null) { atual = new MapaMissoes(); mc.gui.setScreen(atual); Sons.tocar("diario_abre"); }
                    atual.pagina = j; atual.povo = null; atual.rolaPagina = 0;
                }
                case "moradores" -> {
                    if (atual == null) { atual = new MapaMissoes(); mc.gui.setScreen(atual); }
                    atual.moradores(j);
                }
                // A missão avançou com o mapa fechado.
                case "som" -> {
                    CONCLUIDAS.add(texto(j, "i"));
                    if (System.currentTimeMillis() - festejou > 1500) { festejou = System.currentTimeMillis(); Sons.tocar(texto(j, "n")); }
                }
                default -> { }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("O mapa de missões não pôde ser lido", e);
        }
    }

    private static String texto(JsonObject j, String k) { return j.has(k) ? j.get(k).getAsString() : ""; }
    /** O servidor manda {chave} no lugar do nome de um item comum, para sair no idioma de quem joga. */
    private static String traduzir(String t) { return CHAVE.matcher(t).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(I18n.get(m.group(1)))); }

    // ---- Estado --------------------------------------------------------------

    private static final class No {
        String id, nome, cat, mundo, ramo; int estado, x, y, itens; List<String> pais = new ArrayList<>();
        boolean tronco() { return cat.equals("principal") || cat.equals("ponte") || cat.equals("guia"); }
        int raio() { return cat.equals("principal") || cat.equals("guia") ? 14 : cat.equals("ponte") ? 12 : 9; }
        String forma() { return PLANETARIO.contains(cat) ? cat : "cadeia"; }
        int cor() { return CORES.getOrDefault(mundo, 0xa9c4d0); }
    }
    private record Botao(int x, int y, int w, int h, String nome, String dica, int cor, boolean cheio, Runnable acao, Identifier icone, boolean sel, boolean segura) {
        Botao(int x, int y, int w, int h, String nome, String dica, int cor, boolean cheio, Runnable acao) { this(x, y, w, h, nome, dica, cor, cheio, acao, null, false, false); }
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private record Linha(FormattedCharSequence texto, int cor, int recuo, ItemStack item, int altura, String dica, String eco) {
        Linha(FormattedCharSequence texto, int cor, int recuo, ItemStack item, int altura) { this(texto, cor, recuo, item, altura, "", ""); }
    }
    private record Selo(String mundo, int x, int y, int feitas, int total, int centro, int inicio, int de, int ate) { }

    private final Map<String, No> nos = new LinkedHashMap<>();
    private final List<Selo> selos = new ArrayList<>();
    private final List<Botao> botoes = new ArrayList<>();
    private String foco = "", mundo = "", escolhido = "";
    private JsonObject detalhe, pagina;
    private Component aviso;
    private long avisoAte;
    /** A posição fica guardada entre uma abertura e outra na mesma sessão. */
    private static float zoomSalvo = 1;
    private float camX, camY, alvoX, alvoY, zoom = zoomSalvo, alvoZoom = zoomSalvo, rolaDetalhe, rolaPagina, maxDetalhe, maxPagina;
    private boolean arrastando, moveu, iniciado, deslizando, noMinimapa, noZoom, lateralFechada;
    private Runnable segurando;
    private int miniX, miniY, miniL, miniA, zoomX, zoomY, zoomL;
    private double apertoX, apertoY;

    private MapaMissoes() { super(Component.translatable("galaxico.mapa.titulo")); }

    /** Missões já concluídas na última vez que o mapa chegou, para festejar as novas. */
    private static final Set<String> CONCLUIDAS = new HashSet<>();
    private static boolean conhecidas; private static long festejou;
    private int mouseX, mouseY; private String dicaItem = "", ecoItem = "", nomeItem = "", focado = "", som = "";

    /** true quando há missão concluída desde a última abertura. */
    private boolean mapa(JsonObject j) {
        nos.clear(); selos.clear(); pagina = null; povo = null;
        foco = texto(j, "foco"); mundo = texto(j, "mundo");
        for (var e : j.getAsJsonArray("nos")) {
            var o = e.getAsJsonObject(); var n = new No();
            n.id = texto(o, "i"); n.nome = texto(o, "n"); n.cat = texto(o, "c"); n.mundo = texto(o, "m"); n.ramo = texto(o, "r");
            n.estado = o.get("e").getAsInt(); n.x = o.get("x").getAsInt(); n.y = o.get("y").getAsInt();
            n.itens = o.has("u") ? o.get("u").getAsInt() : 0;
            for (var p : o.getAsJsonArray("p")) n.pais.add(p.getAsString());
            nos.put(n.id, n);
        }
        mapaX = 400; mapaY = 200;
        for (var n : nos.values()) { mapaX = Math.max(mapaX, n.x); mapaY = Math.max(mapaY, Math.abs(n.y) + 60); }
        boolean nova = false; int antes = CONCLUIDAS.size();
        for (var n : nos.values()) if (n.estado == FEITA) nova |= CONCLUIDAS.add(n.id);
        // Outro personagem ou servidor: a lista antiga não vale.
        if (CONCLUIDAS.removeIf(i -> nos.get(i) == null || nos.get(i).estado != FEITA)) nova = false;
        nova &= conhecidas && CONCLUIDAS.size() - antes <= 3; conhecidas = true;
        for (var w : ORDEM) {
            int soma = 0, qtd = 0, topo = Integer.MAX_VALUE, base = Integer.MIN_VALUE, f = 0, t = 0, centro = 0, de = Integer.MAX_VALUE, ate = Integer.MIN_VALUE; No atual = null;
            for (var n : nos.values()) if (n.mundo.equals(w)) {
                t++; if (n.estado == FEITA) f++;
                topo = Math.min(topo, n.y); base = Math.max(base, n.y);
                if (n.cat.equals("principal")) {
                    soma += n.x; centro += n.y; qtd++; de = Math.min(de, n.x); ate = Math.max(ate, n.x);
                    // Ir até o planeta leva à etapa em que o jogador está nele.
                    if (atual == null || atual.estado == FEITA && n.x > atual.x) atual = n;
                    else if (n.estado != FEITA && n.x < atual.x && atual.estado != FEITA) atual = n;
                }
            }
            if (qtd > 0) selos.add(new Selo(w, soma / qtd, w.equals("aurea") || w.equals("umbra") ? base + 62 : topo - 62, f, t, centro / qtd, atual.x, de, ate));
        }
        return nova;
    }

    private void detalhe(JsonObject j) {
        boolean novo = !texto(j, "i").equals(escolhido);
        detalhe = j; escolhido = texto(j, "i"); pagina = null; povo = null; lateralFechada = false;
        if (novo) rolaDetalhe = 0;
        if (novo || !iniciado) centrar(nos.get(escolhido), !iniciado);
        iniciado = true;
    }

    private int painelL() { return detalhe == null || lateralFechada ? 0 : Math.clamp(width * 40 / 100, 184, 264); }
    /** Com pouco espaço, a coluna dos planetas mostra só os ícones. */
    private int colunaL() { return width - painelL() >= 390 ? 92 : 30; }
    private int esq() { return colunaL() + 6; }
    private int dir() { return width - painelL(); }
    private int chao() { return height - BASE; }
    private float zoomMin() { return Math.min(.3f, (dir() - esq() - 24) / (mapaX + 160f)); }

    private void centrar(No n, boolean agora) {
        if (n == null) return;
        alvoX = n.x; alvoY = n.y; deslizando = true;
        if (agora) { camX = alvoX; camY = alvoY; }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { zoomSalvo = alvoZoom; figuras.soltar(); if (!consultando) Sons.tocar("diario_fecha"); }
    @Override public void added() { super.added(); consultando = false; }

    // ---- JEI -----------------------------------------------------------------

    /** O JEI está na frente e volta para este mapa ao fechar. */
    private boolean consultando;
    private ItemStack real() { return ecoItem.isEmpty() ? ItemStack.EMPTY : Atalhos.achar("eco:" + ecoItem, nomeItem.replaceFirst("^[0-9]+× ", ""), false); }
    private boolean consultar(boolean usos) {
        var s = real();
        if (s.isEmpty()) return false;
        consultando = true;
        Atalhos.abrir(s, usos);
        if (minecraft.gui.screen() == this) {
            consultando = false;
            aviso = Component.translatable(usos ? "galaxico.bancada.sem_usos" : "galaxico.bancada.sem_receita", s.getHoverName()); avisoAte = System.currentTimeMillis() + 5000;
        }
        return true;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { }

    /** Pelo canal do mod: um comando por clique conta como spam. */
    private void comando(String c) {
        if (minecraft.player == null) return;
        if (c.matches("(diario|oficio)( .*)?") && ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados(c.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        else minecraft.player.connection.sendCommand(c);
    }

    // ---- Desenho -------------------------------------------------------------

    private float telaX(float x) { return (esq() + dir()) / 2f + (x - camX) * zoom; }
    private float telaY(float y) { return (TOPO + chao()) / 2f + (y - camY) * zoom; }

    static int alfa(int rgb, float a) { return Math.round(Math.clamp(a, 0f, 1f) * 255) << 24 | rgb & 0xffffff; }
    static int misturar(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return r;
    }

    static void sprite(GuiGraphicsExtractor g, Identifier t, float x, float y, float r, int cor) { sprite(g, t, 64, x, y, r, cor); }
    static void sprite(GuiGraphicsExtractor g, Identifier t, int lado, float x, float y, float r, int cor) {
        g.pose().pushMatrix();
        g.pose().translate(x - r, y - r);
        g.pose().scale(r * 2f / lado, r * 2f / lado);
        g.blit(RenderPipelines.GUI_TEXTURED, t, 0, 0, 0f, 0f, lado, lado, lado, lado, cor);
        g.pose().popMatrix();
    }

    /** Moldura em nove partes: os cantos não esticam, então a pixel art fica igual em qualquer tamanho. */
    static void moldura(GuiGraphicsExtractor g, String nome, int x, int y, int w, int h, int c) {
        var t = arte(nome); int m = 48 - c * 2;
        int[] px = {x, x + c, x + w - c}, pw = {c, w - c * 2, c}, py = {y, y + c, y + h - c}, ph = {c, h - c * 2, c}, u = {0, c, 48 - c}, s = {c, m, c};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) if (pw[i] > 0 && ph[j] > 0)
            g.blit(RenderPipelines.GUI_TEXTURED, t, px[i], py[j], u[i], u[j], pw[i], ph[j], s[i], s[j], 48, 48, -1);
    }

    private void traco(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float grossura, int cor) {
        float dx = x2 - x1, dy = y2 - y1, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < .5f) return;
        g.pose().pushMatrix();
        g.pose().translate(x1, y1);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.pose().scale(l / 100f, grossura / 10f);
        g.fill(0, -5, 100, 5, cor);
        g.pose().popMatrix();
    }

    private void rotulo(GuiGraphicsExtractor g, String t, float x, float y, float escala, int cor) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(escala, escala);
        g.text(font, t, -font.width(t) / 2, 0, cor, true);
        g.pose().popMatrix();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        botoes.clear(); mouseX = mx; mouseY = my; dicaItem = ecoItem = nomeItem = "";
        boolean mapa = !nos.isEmpty(), livre = pagina == null && povo == null;
        if (!mapa) g.fill(0, 0, width, height, 0xa005080f);
        else {
            if (segurando != null) segurando.run();
            float passo = 1 - (float) Math.pow(.72, Math.min(4, dt));
            alvoZoom = Math.clamp(alvoZoom, zoomMin(), 2.2f);
            if (deslizando) {
                camX += (alvoX - camX) * passo; camY += (alvoY - camY) * passo;
                if (Math.abs(alvoX - camX) + Math.abs(alvoY - camY) < .3f) deslizando = false;
            }
            zoom += (alvoZoom - zoom) * passo;
            ceu(g);
            var sob = livre && !naMoldura(mx, my) ? perto(mx, my) : null;
            arvore(g, sob);
            g.nextStratum();
            topo(g);
            planetas(g);
            navegacao(g);
            if (painelL() > 0) lateral(g);
            g.nextStratum();
            for (var b : botoes) botao(g, b, livre && b.sob(mx, my));
            focar(sob != null ? sob.id : null);
            if (sob != null && !arrastando) { g.nextStratum(); balao(g, sob, mx, my); }
        }
        if (!livre) dicaItem = ecoItem = "";
        if (!ecoItem.isEmpty() && Atalhos.ativo()) {
            // Só promete a receita quando o JEI conhece o item.
            String t = Atalhos.teclaReceita();
            if (!t.isEmpty() && !real().isEmpty()) dicaItem += "\n" + I18n.get("galaxico.bancada.tecla_receita", t);
        }
        if (povo != null) { g.nextStratum(); botoes.clear(); povo(g); g.nextStratum(); for (var b : botoes) botao(g, b, b.sob(mx, my)); }
        else if (pagina != null) { g.nextStratum(); botoes.clear(); pagina(g); g.nextStratum(); for (var b : botoes) botao(g, b, b.sob(mx, my)); }
        for (var b : botoes) if (b.sob(mx, my) && !b.dica.isBlank() && !b.dica.equals(b.nome)) { g.nextStratum(); dica(g, b.dica, mx, my); }
        if (!dicaItem.isEmpty()) { g.nextStratum(); dica(g, dicaItem, mx, my); }
        if (aviso != null && System.currentTimeMillis() < avisoAte) {
            g.nextStratum();
            var ls = font.split(aviso, Math.min(300, width - 30));
            int w = 0; for (var l : ls) w = Math.max(w, font.width(l));
            int x = (width - w) / 2, y = height - (mapa ? BASE : 10) - 14 - ls.size() * 10;
            moldura(g, "caixa", x - 9, y - 8, w + 18, ls.size() * 10 + 15, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), x, y + i * 10, -1, false);
        }
    }

    /** Um toque baixo quando o mouse entra em um ponto ou botão. */
    private void focar(String ponto) {
        String f = ponto == null ? "" : ponto;
        if (f.isEmpty()) for (var b : botoes) if (b.sob(mouseX, mouseY)) f = b.nome + b.x + "," + b.y;
        if (!f.equals(focado)) { focado = f; if (!f.isEmpty() && !arrastando) Sons.foco(); }
    }

    private void ceu(GuiGraphicsExtractor g) {
        // O céu e as estrelas andam mais devagar que os pontos e dão profundidade ao arrastar.
        int ox = Math.floorMod(Math.round(-camX * .18f * Math.min(1, zoom + .3f)), 512), oy = Math.floorMod(Math.round(-camY * .18f), 256);
        for (int x = ox - 512; x < width; x += 512) for (int y = oy - 256; y < height; y += 256)
            g.blit(RenderPipelines.GUI_TEXTURED, CEU, x, y, 0f, 0f, 512, 256, 512, 256, 512, 256, -1);
        g.enableScissor(0, TOPO, width, height);
        if (zoom >= .3f) for (var s : selos) {
            float x = telaX(s.x), y = telaY(s.centro), r = 300 * zoom;
            if (x + r * 1.6f < 0 || x - r * 1.6f > width) continue;
            sprite(g, BRILHO, x, y, r * 1.7f, alfa(CORES.get(s.mundo), .22f));
            sprite(g, arte(s.mundo + "_g"), 256, x, y, r, s.feitas > 0 || s.mundo.equals(mundo) ? 0xff465058 : 0xff283036);
        }
        var sorte = new Random(59);
        for (int i = 0; i < 70; i++) {
            float fundo = .25f + sorte.nextFloat() * .3f;
            int x = Math.floorMod(Math.round(sorte.nextInt(4000) - camX * fundo * zoom), width + 4) - 2, y = Math.floorMod(Math.round(sorte.nextInt(3000) - camY * fundo * zoom), height + 4) - 2;
            float a = .35f + .45f * (float) Math.sin(System.currentTimeMillis() / 800d + i * 1.7);
            int cor = i % 9 == 0 ? 0xffbe55 : i % 4 == 0 ? 0x7cf8b5 : 0xfff0d6;
            if (a <= .05f) continue;
            g.fill(x, y, x + 1, y + 1, alfa(cor, a));
            if (i % 11 == 0 && a > .55f) { g.fill(x - 1, y, x + 2, y + 1, alfa(cor, a * .5f)); g.fill(x, y - 1, x + 1, y + 2, alfa(cor, a * .5f)); }
        }
        g.disableScissor();
    }

    private void arvore(GuiGraphicsExtractor g, No sob) {
        int limite = dir();
        float t = System.currentTimeMillis() % 100000 / 1000f, pulso = .5f + .5f * (float) Math.sin(t * 2.6f);
        g.enableScissor(0, TOPO, width, height);
        for (var n : nos.values()) for (var p : n.pais) {
            var a = nos.get(p);
            if (a == null) continue;
            float x1 = telaX(a.x), y1 = telaY(a.y), x2 = telaX(n.x), y2 = telaY(n.y);
            if (Math.max(x1, x2) < 0 || Math.min(x1, x2) > limite || Math.max(y1, y2) < 0 || Math.min(y1, y2) > height) continue;
            float forca = n.tronco() ? 1 : .7f, z = Math.clamp(zoom, .45f, 1.5f);
            if (n.estado == BLOQUEADA) { traco(g, x1, y1, x2, y2, 1.1f * forca * z, alfa(misturar(0x2c3d47, n.cor(), .20f), .9f)); contas(g, x1, y1, x2, y2, misturar(0x3f545f, n.cor(), .30f), 0); continue; }
            boolean feita = n.estado == FEITA;
            traco(g, x1, y1, x2, y2, 6f * forca * z, alfa(n.cor(), feita ? .16f : .08f + .08f * pulso));
            traco(g, x1, y1, x2, y2, 1.7f * forca * z, alfa(misturar(n.cor(), 0xffffff, feita ? .2f : 0), feita ? .85f : .5f));
            contas(g, x1, y1, x2, y2, misturar(n.cor(), 0xffffff, .45f), t);
        }
        g.nextStratum();
        for (var n : nos.values()) {
            float x = telaX(n.x), y = telaY(n.y), r = n.raio() * Math.clamp(zoom, .19f, 2f);
            if (x < -40 || x > limite + 40 || y < -40 || y > height + 40) continue;
            boolean sel = n.id.equals(escolhido);
            if (n == sob) r *= 1.18f;
            String f = n.forma();
            switch (n.estado) {
                case FEITA -> {
                    sprite(g, BRILHO, x, y, r * 2.6f, alfa(n.cor(), .55f));
                    sprite(g, arte("corpo_" + f), 32, x, y, r + 1, 0xff04090c);
                    sprite(g, arte("cheio_" + f), 32, x, y, r, alfa(misturar(n.cor(), 0xffffff, .10f), 1));
                }
                case ABERTA -> {
                    sprite(g, BRILHO, x, y, r * (2.4f + .9f * pulso), alfa(n.cor(), .30f + .35f * pulso));
                    sprite(g, arte("corpo_" + f), 32, x, y, r + 1, 0xff04090c);
                    sprite(g, arte("corpo_" + f), 32, x, y, r, alfa(misturar(0x0b1b21, n.cor(), .16f + .16f * pulso), 1));
                    sprite(g, arte("traco_" + f), 32, x, y, r, alfa(misturar(n.cor(), 0xffffff, .30f), 1));
                    sprite(g, DISCO, x, y + (f.equals("mundo") ? r * .22f : 0), r * .20f, 0xffffffff);
                }
                default -> {
                    sprite(g, arte("corpo_" + f), 32, x, y, r, 0xff0a151b);
                    sprite(g, arte("traco_" + f), 32, x, y, r, alfa(misturar(0x33454f, n.cor(), .30f), 1));
                    if (n.tronco() && zoom > .7f) sprite(g, arte("cadeado"), 8, x, y, 4 * Math.min(1.4f, zoom), alfa(misturar(0x5a6d77, n.cor(), .30f), 1));
                }
            }
            if (sel) sprite(g, ANEL, x, y, Math.max(6, r * 1.5f), MARFIM);
            if (n.id.equals(foco) && n.estado != FEITA) {
                float ay = y - Math.max(6, r * 1.55f) - 3 - 3 * pulso;
                for (int i = 0; i < 6; i++) g.fill(Math.round(x) - i - 1, Math.round(ay) - i - 1, Math.round(x) + i + 2, Math.round(ay) - i + 1, 0xff04090c);
                for (int i = 0; i < 5; i++) g.fill(Math.round(x) - i, Math.round(ay) - i, Math.round(x) + i + 1, Math.round(ay) - i + 1, OURO);
            }
        }
        g.nextStratum();
        for (var n : nos.values()) {
            float x = telaX(n.x), y = telaY(n.y);
            if (x < -80 || x > limite + 80 || y < -20 || y > height + 20) continue;
            boolean nota = n.id.equals(escolhido) || n.id.equals(foco);
            boolean opcional = (n.cat.equals("ramo") || n.cat.equals("licao")) && (zoom >= 1.45f || nota && zoom > .5f);
            if (n.tronco() && (zoom >= .92f || nota && zoom > .5f) || opcional) {
                var ls = font.split(Component.literal(n.nome), 84);
                float e = opcional ? Math.clamp(zoom * .4f, .55f, .8f) : Math.clamp(zoom * .62f, .6f, 1f), ly = y + n.raio() * Math.min(zoom, 2f) * 1.25f + 3;
                boolean acima = n.cat.equals("ponte") && n.id.endsWith("_p1") && !n.mundo.equals("aurea") && !n.mundo.equals("umbra");
                if (acima) ly = y - n.raio() * Math.min(zoom, 2f) * 1.3f - ls.size() * 9 * e - 2;
                int cor = n.estado == BLOQUEADA ? APAGADO : n.id.equals(foco) ? OURO : MARFIM;
                for (int i = 0; i < ls.size(); i++) {
                    g.pose().pushMatrix(); g.pose().translate(x, ly + i * 9 * e); g.pose().scale(e, e);
                    int w = font.width(ls.get(i));
                    g.fill(-w / 2 - 2, -1, w / 2 + 2, 9, 0x9005080f);
                    g.text(font, ls.get(i), -w / 2, 0, cor, true); g.pose().popMatrix();
                }
            }
            if (!n.ramo.isEmpty() && zoom >= .62f && !(n.cat.equals("licao") && opcional)) {
                // O nome do ramo acompanha a linha, entre o tronco e o primeiro ponto.
                float e = Math.clamp(zoom * .55f, .5f, .9f);
                boolean cima = n.pais.isEmpty() || nos.get(n.pais.getFirst()) == null || n.y < nos.get(n.pais.getFirst()).y;
                int w = font.width(n.ramo);
                float ry = cima ? y + 9 * zoom : y - 9 * zoom - 9 * e;
                g.pose().pushMatrix(); g.pose().translate(x, ry); g.pose().scale(e, e);
                g.fill(-w / 2 - 2, -1, w / 2 + 2, 9, 0xa005080f);
                g.text(font, n.ramo, -w / 2, 0, alfa(misturar(n.cor(), 0xffffff, .25f), n.estado == BLOQUEADA ? .62f : 1), false);
                g.pose().popMatrix();
            }
        }
        for (var s : selos) {
            float x = telaX(s.x), y = telaY(s.y), e = Math.clamp(zoom * 1.9f, 1f, 2f);
            int cor = 0xff000000 | CORES.get(s.mundo);
            String n = PLANETAS.get(s.mundo), q = s.feitas + " / " + s.total;
            if (zoom < .3f) {
                // De longe, cada planeta vira a placa do seu trecho.
                boolean baixo = s.mundo.equals("aurea") || s.mundo.equals("umbra");
                y += baixo ? 12 : -8;
                sprite(g, BRILHO, x, baixo ? y + 27 : y - 27, 26, alfa(cor, .35f));
                sprite(g, arte(s.mundo), 96, x, baixo ? y + 27 : y - 27, 24, s.feitas > 0 || s.mundo.equals(mundo) ? -1 : 0xff8a979d);
            }
            rotulo(g, n, x, y - 9 * e, e, cor);
            rotulo(g, q, x, y + 2, Math.max(.75f, e * .5f), alfa(misturar(cor, 0x9fb3bb, .4f), 1));
        }
        g.disableScissor();
    }

    /** Pontinhos ao longo da ligação. Nas liberadas, uma luz caminha no sentido da história. */
    private void contas(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, int cor, float t) {
        float l = (float) Math.hypot(x2 - x1, y2 - y1), vao = Math.max(6, 11 * zoom);
        if (zoom < .4f || l < vao * 2) return;
        int n = Math.min(60, Math.round(l / vao)); float m = zoom > 1.25f ? 1.5f : 1, luz = t % 2.4f / 2.4f * (n + 3);
        for (int i = 1; i < n; i++) {
            float k = i / (float) n, x = x1 + (x2 - x1) * k, y = y1 + (y2 - y1) * k;
            boolean acesa = t > 0 && Math.abs(i - luz) < .8f;
            g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(acesa ? m * 1.6f : m, acesa ? m * 1.6f : m);
            g.fill(-1, -1, 1, 1, acesa ? -1 : 0xff000000 | cor);
            g.pose().popMatrix();
        }
    }

    private void topo(GuiGraphicsExtractor g) {
        moldura(g, "painel", -3, -5, width + 6, TOPO + 3, 16);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, 8, 3, 0f, 0f, 92, 23, 1024, 256, 1024, 256, -1);
        int dir = width - 8, x = 108;
        for (var aba : List.of("opcoes", "ajuda", "contrato", "moradores", "licoes")) {
            String nome = I18n.get("galaxico.mapa.aba." + aba);
            int w = font.width(nome) + 14;
            if (dir - w < x) break;
            dir -= w;
            botoes.add(new Botao(dir, 6, w - 2, 17, nome, "", CIANO, false, () -> { som = "diario_pagina"; comando("diario aba " + aba); }));
        }
        int feitas = 0, total = 0;
        for (var n : nos.values()) if (n.cat.equals("principal")) { total++; if (n.estado == FEITA) feitas++; }
        String historia = I18n.get("galaxico.mapa.historia", feitas, total);
        int livre = dir - x - 10;
        if (livre < font.width(historia)) return;
        int l = Math.min(livre, 170);
        g.text(font, historia, x, 6, MARFIM, false);
        // Barra em blocos, como a da tela de carregamento.
        int blocos = l / 5, cheios = feitas == 0 ? 0 : Math.max(1, blocos * feitas / Math.max(1, total));
        for (int i = 0; i < blocos; i++) g.fill(x + i * 5, 18, x + i * 5 + 4, 23, i < cheios ? i % 2 == 0 ? MENTA : 0xff47d19a : 0xff12302f);
    }

    /** Coluna dos planetas: mostra o progresso de cada um e leva até ele. */
    private void planetas(GuiGraphicsExtractor g) {
        int w = colunaL(), h = Math.min(chao() - TOPO - 6, ORDEM.size() * 25 + 16), y0 = TOPO + 3, passo = (h - 14) / ORDEM.size();
        moldura(g, "caixa", 3, y0, w, h, 8);
        for (int i = 0; i < ORDEM.size(); i++) {
            String id = ORDEM.get(i); int y = y0 + 7 + i * passo;
            var s = selos.stream().filter(q -> q.mundo.equals(id)).findFirst().orElse(null);
            if (s == null) continue;
            boolean perto = camX > s.de - 90 && camX < s.ate + 90 && selos.stream().noneMatch(q -> q != s && camX > q.de - 90 && camX < q.ate + 90 && Math.abs(camY - q.centro) < Math.abs(camY - s.centro));
            String cheio = PLANETAS.get(id) + " · " + I18n.get("galaxico.mapa.missoes", s.feitas, s.total) + (id.equals(mundo) ? "\n" + I18n.get("galaxico.mapa.aqui") : "");
            botoes.add(new Botao(8, y, w - 10, passo - 1, id, cheio, 0, false, () -> irPlaneta(id), arte(id), perto, false));
        }
    }
    private void irPlaneta(String m) {
        som = "diario_planeta";
        for (var s : selos) if (s.mundo.equals(m)) { alvoX = s.inicio; alvoY = s.centro; alvoZoom = Math.clamp((dir() - esq()) / 820f, .5f, 1.1f); deslizando = true; }
    }

    private void andar(float dx, float dy) {
        if (!deslizando) { alvoX = camX; alvoY = camY; }
        alvoX = Math.clamp(alvoX + dx / zoom, 0, mapaX); alvoY = Math.clamp(alvoY + dy / zoom, -mapaY, mapaY); deslizando = true;
    }
    private void aproximar(float f) { alvoZoom = Math.clamp(alvoZoom * f, zoomMin(), 2.2f); }

    /** Barra de baixo: setas, mapa pequeno com a área visível e o zoom. */
    private void navegacao(GuiGraphicsExtractor g) {
        int x0 = 3, l = dir() - 6, y0 = chao() + 2, h = BASE - 5;
        moldura(g, "painel", x0, y0, l, h, 14);
        int b = 17, y = y0 + (h - b) / 2;
        botoes.add(new Botao(x0 + 9, y, b, b, "", I18n.get("galaxico.mapa.nav.esquerda"), MENTA, false, () -> andar(-9, 0), arte("esquerda"), false, true));
        zoomL = l > 430 ? 58 : l > 330 ? 40 : 0;
        int fim = x0 + l - 9;
        botoes.add(new Botao(fim - b, y, b, b, "", I18n.get("galaxico.mapa.nav.tudo"), MENTA, false, () -> { alvoZoom = zoomMin(); alvoX = mapaX / 2f; alvoY = 0; deslizando = true; }, arte("tudo"), false, false));
        botoes.add(new Botao(fim - b * 2 - 2, y, b, b, "", I18n.get("galaxico.mapa.nav.atual"), OURO, false, this::irAtual, arte("alvo"), false, false));
        int zx = fim - b * 2 - 8 - b;
        botoes.add(new Botao(zx, y, b, b, "", I18n.get("galaxico.mapa.nav.mais"), MENTA, false, () -> aproximar(1.035f), arte("mais"), false, true));
        zoomX = zx - zoomL - 2; zoomY = y;
        if (zoomL > 0) {
            g.fill(zoomX + 1, y + 7, zoomX + zoomL - 1, y + 10, 0xff12302f);
            float k = (float) (Math.log(zoom / zoomMin()) / Math.log(2.2f / zoomMin()));
            int px = zoomX + 3 + Math.round(Math.clamp(k, 0, 1) * (zoomL - 6));
            g.fill(zoomX + 1, y + 7, px, y + 10, 0xff47d19a);
            moldura(g, noZoom ? "botao_sel" : "botao_cheio", px - 3, y + 2, 7, 13, 3);
        }
        botoes.add(new Botao(zoomX - b - 2, y, b, b, "", I18n.get("galaxico.mapa.nav.menos"), MENTA, false, () -> aproximar(1 / 1.035f), arte("menos"), false, true));
        int seta = zoomX - b * 2 - 8;
        botoes.add(new Botao(seta, y, b, b, "", I18n.get("galaxico.mapa.nav.direita"), MENTA, false, () -> andar(9, 0), arte("direita"), false, true));
        miniX = x0 + 9 + b + 4; miniL = seta - 4 - miniX; miniY = y0 + 6; miniA = h - 12;
        if (miniL < 50) { miniL = 0; return; }
        g.fill(miniX, miniY, miniX + miniL, miniY + miniA, 0xff03090c);
        g.outline(miniX, miniY, miniL, miniA, 0xff164a47);
        g.enableScissor(miniX + 1, miniY + 1, miniX + miniL - 1, miniY + miniA - 1);
        for (var n : nos.values()) {
            int x = miniPx(n.x), yy = miniPy(n.y), m = n.tronco() ? 2 : 1;
            int cor = n.estado == BLOQUEADA ? misturar(0x22323a, n.cor(), .30f) : n.estado == FEITA ? n.cor() : misturar(n.cor(), 0xffffff, .5f);
            g.fill(x, yy, x + m, yy + m, 0xff000000 | cor);
        }
        var f = nos.get(foco);
        if (f != null && System.currentTimeMillis() % 1000 < 650) g.fill(miniPx(f.x) - 1, miniPy(f.y) - 1, miniPx(f.x) + 3, miniPy(f.y) + 3, OURO);
        float mw = (dir() - esq()) / 2f / zoom, mh = (chao() - TOPO) / 2f / zoom;
        int ax = Math.max(miniX + 1, miniPx(camX - mw)), ay = Math.max(miniY + 1, miniPy(camY - mh)), bx = Math.min(miniX + miniL - 1, miniPx(camX + mw)), by = Math.min(miniY + miniA - 1, miniPy(camY + mh));
        if (bx > ax + 2 && by > ay + 2) { g.fill(ax, ay, bx, by, 0x20fff0d6); g.outline(ax, ay, bx - ax, by - ay, 0xfffff0d6); }
        g.disableScissor();
    }
    private int miniPx(float x) { return miniX + 5 + Math.round(Math.max(-1000, x) / mapaX * (miniL - 12)); }
    private int miniPy(float y) { return miniY + miniA / 2 + Math.round(y / (mapaY * 2f) * (miniA - 4)); }
    private void irMini(double mx, double my) {
        alvoX = Math.clamp((float) (mx - miniX - 5) / (miniL - 12) * mapaX, 0, mapaX);
        alvoY = Math.clamp((float) (my - miniY - miniA / 2f) / (miniA - 4) * mapaY * 2, -mapaY, mapaY); deslizando = true;
    }
    private void puxarZoom(double mx) { alvoZoom = zoomMin() * (float) Math.pow(2.2f / zoomMin(), Math.clamp((mx - zoomX - 3) / (zoomL - 6), 0d, 1d)); }
    private void irAtual() {
        var n = nos.get(foco); if (n == null) n = nos.get(escolhido);
        if (n == null) return;
        alvoZoom = Math.max(1, alvoZoom); centrar(n, false); comando("diario no " + n.id);
    }

    private void dica(GuiGraphicsExtractor g, String t, int mx, int my) {
        var ls = font.split(Component.literal(t), 190);
        int w = 0; for (var l : ls) w = Math.max(w, font.width(l));
        int h = ls.size() * 10 + 13, x = Math.clamp(mx + 10, 2, Math.max(2, width - w - 18)), y = my + 14 + h > height ? Math.max(2, my - h - 6) : my + 14;
        moldura(g, "caixa", x, y, w + 16, h, 6);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), x + 8, y + 7 + i * 10, MARFIM, false);
    }

    private void balao(GuiGraphicsExtractor g, No n, int mx, int my) {
        String estado = I18n.get("galaxico.mapa.estado." + n.estado) + " · " + PLANETAS.getOrDefault(n.mundo, ""), libera = n.itens > 0 ? I18n.get("galaxico.mapa.libera", n.itens) : "";
        int w = Math.max(font.width(n.nome), Math.max(font.width(estado), font.width(libera))) + 38, h = libera.isEmpty() ? 34 : 45;
        int x = Math.clamp(mx + 12, 2, Math.max(2, width - w - 2)), y = Math.clamp(my + 12, TOPO, Math.max(TOPO, height - h - 2));
        moldura(g, "caixa", x, y, w, h, 6);
        g.fill(x + 6, y + 6, x + 8, y + h - 6, 0xff000000 | n.cor());
        sprite(g, arte((n.estado == FEITA ? "cheio_" : "traco_") + n.forma()), 32, x + 19, y + h / 2f, 8, 0xff000000 | n.cor());
        g.text(font, n.nome, x + 31, y + 8, MARFIM, false);
        g.text(font, estado, x + 31, y + 19, n.estado == FEITA ? MENTA : n.estado == ABERTA ? OURO : APAGADO, false);
        if (!libera.isEmpty()) g.text(font, libera, x + 31, y + 30, CIANO, false);
    }

    private void botao(GuiGraphicsExtractor g, Botao b, boolean sob) {
        int cor = 0xff000000 | b.cor;
        if (b.nome.equals(" ")) return; // só a área de clique: quem chamou já desenhou
        if (CORES.containsKey(b.nome)) { linhaPlaneta(g, b, sob); return; }
        moldura(g, b.cheio ? sob ? "botao_cheio_sob" : "botao_cheio" : b.sel ? "botao_sel" : sob ? "botao_sob" : "botao", b.x, b.y, b.w, b.h, 5);
        if (b.icone != null) { sprite(g, b.icone, 8, b.x + b.w / 2f, b.y + b.h / 2f, 4, sob ? -1 : cor); return; }
        String t = b.nome;
        if (font.width(t) > b.w - 8) t = font.plainSubstrByWidth(t, b.w - 14) + "…";
        g.text(font, t, b.x + (b.w - font.width(t)) / 2, b.y + (b.h - 8) / 2, b.cheio ? 0xff06251d : sob ? -1 : cor, false);
    }

    private void linhaPlaneta(GuiGraphicsExtractor g, Botao b, boolean sob) {
        var s = selos.stream().filter(q -> q.mundo.equals(b.nome)).findFirst().orElseThrow();
        int cor = 0xff000000 | CORES.get(b.nome); boolean largo = b.w > 40;
        if (b.sel || sob) moldura(g, b.sel ? "botao_sel" : "botao_sob", b.x, b.y, b.w, b.h, 5);
        float r = Math.min(b.h, 24) * .62f;
        sprite(g, b.icone, 96, b.x + (largo ? 12 : b.w / 2f), b.y + b.h / 2f, r, s.feitas > 0 || b.nome.equals(mundo) ? -1 : 0xff8a979d);
        if (!largo) return;
        boolean duas = b.h >= 20; int ty = b.y + (duas ? 3 : (b.h - 8) / 2);
        g.text(font, PLANETAS.get(b.nome), b.x + 25, ty, b.sel ? MARFIM : cor, false);
        if (!duas) return;
        int l = b.w - 32, f = Math.round(l * s.feitas / (float) Math.max(1, s.total));
        if (s.feitas > 0) f = Math.max(1, f);
        g.fill(b.x + 25, b.y + b.h - 7, b.x + 25 + l, b.y + b.h - 4, 0xff03090c);
        g.fill(b.x + 25, b.y + b.h - 7, b.x + 25 + f, b.y + b.h - 4, cor);
        if (b.nome.equals(mundo)) g.fill(b.x + b.w - 8, ty + 2, b.x + b.w - 5, ty + 5, OURO);
    }

    private void juntar(List<Linha> r, String t, int cor, int recuo, int largura) {
        for (var par : traduzir(t).split("\n")) {
            boolean ponto = par.startsWith("• ");
            boolean primeira = true;
            for (var l : font.split(Component.literal(ponto ? par.substring(2) : par), largura - recuo - (ponto ? 8 : 0))) {
                if (ponto && primeira) r.add(new Linha(Component.literal("•").getVisualOrderText(), CIANO, recuo, null, 0));
                r.add(new Linha(l, cor, recuo + (ponto ? 8 : 0), null, 10));
                primeira = false;
            }
            r.add(new Linha(null, 0, 0, null, 4));
        }
    }

    private void secao(List<Linha> r, String chave) { r.add(new Linha(null, 0, 0, null, 4)); r.add(new Linha(Component.translatable("galaxico.mapa." + chave).getVisualOrderText(), CIANO, 0, null, 13)); }

    private static final Map<String, ItemStack> ICONES = new HashMap<>();
    private static ItemStack icone(JsonObject o) {
        return ICONES.computeIfAbsent(texto(o, "i") + "|" + texto(o, "m"), k -> {
            var s = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(texto(o, "i"))));
            var m = Identifier.tryParse(texto(o, "m"));
            if (m != null && !texto(o, "m").isEmpty()) s.set(DataComponents.ITEM_MODEL, m);
            return s;
        });
    }

    private void lateral(GuiGraphicsExtractor g) {
        int l = painelL(), x = width - l, w = l - 32;
        var no = nos.get(escolhido);
        int cor = no == null ? CIANO : 0xff000000 | no.cor(), estado = detalhe.has("e") ? detalhe.get("e").getAsInt() : no == null ? 0 : no.estado;
        moldura(g, "painel", x, TOPO + 3, l - 3, height - TOPO - 6, 16);
        botoes.add(new Botao(width - 23, TOPO + 9, 13, 13, "", I18n.get("galaxico.mapa.nav.esconder"), NEVOA, false, () -> lateralFechada = true, arte("fechar"), false, false));
        sprite(g, BRILHO, x + 22, TOPO + 23, 20, alfa(cor, .4f));
        String forma = no == null ? "principal" : no.forma();
        sprite(g, arte("corpo_" + forma), 32, x + 22, TOPO + 23, 11, 0xff04090c);
        sprite(g, arte((estado == FEITA ? "cheio_" : "traco_") + forma), 32, x + 22, TOPO + 23, 10, cor);
        int y = TOPO + 13;
        for (var linha : font.split(Component.literal(texto(detalhe, "n")), w - 42)) { g.text(font, linha, x + 38, y, MARFIM, true); y += 10; }
        String k = texto(detalhe, "k"), et = I18n.get("galaxico.mapa.estado." + estado);
        g.text(font, font.plainSubstrByWidth(k, w - 28), x + 38, y + 1, cor, false);
        y = Math.max(y + 13, TOPO + 38);
        int ce = estado == FEITA ? MENTA : estado == ABERTA ? OURO : APAGADO;
        g.fill(x + 10, y + 4, x + l - 13, y + 5, 0xff1c5b55);
        int ew = font.width(et) + (estado == ABERTA ? 0 : 11) + 10, ex = x + (l - 3 - ew) / 2;
        g.fill(ex, y, ex + ew, y + 9, 0xff081419);
        if (estado != ABERTA) sprite(g, arte(estado == FEITA ? "certo" : "cadeado"), 8, ex + 9, y + 4.5f, 4, ce);
        g.text(font, et, ex + ew - 5 - font.width(et), y + 1, ce, false);
        y += 13;
        int base = height - 13;
        if (detalhe.has("op")) base = acoes(detalhe.getAsJsonArray("op"), detalhe.get("s").getAsInt(), x + 9, l - 21, base, 3);
        var r = new ArrayList<Linha>();
        juntar(r, texto(detalhe, "x"), MARFIM, 0, w);
        lista(r, "antes", "antes", w);
        var ob = detalhe.has("o") ? detalhe.getAsJsonArray("o") : new JsonArray();
        if (!ob.isEmpty()) {
            secao(r, "objetivos");
            for (var e : ob) {
                var o = e.getAsJsonObject(); boolean ok = o.get("ok").getAsBoolean();
                r.add(new Linha(Component.literal(ok ? "✔" : "◇").getVisualOrderText(), ok ? MENTA : OURO, 0, null, 0));
                juntar(r, texto(o, "n"), ok ? MENTA : OURO, 11, w);
                if (o.has("d")) { r.removeLast(); juntar(r, texto(o, "d"), NEVOA, 11, w); }
                if (o.has("it")) for (var q : o.getAsJsonArray("it")) {
                    var i = q.getAsJsonObject(); boolean tem = i.has("ok") && i.get("ok").getAsBoolean();
                    item(r, i, tem ? MENTA : MARFIM, w, tem ? "✔ " : "");
                }
            }
        }
        if (detalhe.has("fim") && !texto(detalhe, "fim").isBlank()) { secao(r, "fim"); juntar(r, texto(detalhe, "fim"), NEVOA, 0, w); }
        if (detalhe.has("premio")) { secao(r, "premio"); juntar(r, texto(detalhe, "premio"), MENTA, 0, w); }
        var itens = detalhe.has("itens") ? detalhe.getAsJsonArray("itens") : new JsonArray();
        if (!itens.isEmpty()) {
            // As peças intermediárias vão para o fim: o que interessa primeiro é o item pronto.
            var prontos = new JsonArray(); var componentes = new JsonArray();
            for (var e : itens) (e.getAsJsonObject().has("g") ? componentes : prontos).add(e);
            if (!prontos.isEmpty()) { secao(r, estado == FEITA ? "liberou" : "desbloqueia"); itens(r, prontos, estado == FEITA ? MARFIM : NEVOA, w); }
            if (!componentes.isEmpty()) { secao(r, "componentes"); itens(r, componentes, APAGADO, w); }
        }
        var achar = detalhe.has("achar") ? detalhe.getAsJsonArray("achar") : new JsonArray();
        if (!achar.isEmpty()) { secao(r, "achar"); itens(r, achar, MARFIM, w); }
        maxDetalhe = rolar(g, r, x + 12, y, w, base - 4, rolaDetalhe);
        rolaDetalhe = Math.clamp(rolaDetalhe, 0, maxDetalhe);
    }

    /** Cada item com o ícone. Com o mouse em cima: para que serve e, pela tecla do JEI, a receita. */
    private void itens(List<Linha> r, JsonArray itens, int cor, int w) {
        juntar(r, I18n.get("galaxico.mapa.mouse"), APAGADO, 0, w);
        for (var e : itens) item(r, e.getAsJsonObject(), cor, w, "");
    }
    private void item(List<Linha> r, JsonObject o, int cor, int w, String marca) {
        String n = traduzir(texto(o, "n")), linha = marca + n;
        String corte = font.width(linha) > w - 24 ? font.plainSubstrByWidth(linha, w - 30) + "…" : linha;
        r.add(new Linha(Component.literal(corte).getVisualOrderText(), cor, 22, icone(o), 18, n + (o.has("d") ? "\n" + traduzir(texto(o, "d")) : ""), texto(o, "e")));
    }

    private void lista(List<Linha> r, String chave, String titulo, int w) {
        if (!detalhe.has(chave) || detalhe.getAsJsonArray(chave).isEmpty()) return;
        secao(r, titulo);
        for (var e : detalhe.getAsJsonArray(chave)) juntar(r, "• " + e.getAsString(), OURO, 0, w);
    }

    /** Desenha as linhas com rolagem e devolve o máximo que dá para rolar. */
    private float rolar(GuiGraphicsExtractor g, List<Linha> r, int x, int y, int w, int base, float rola) {
        int total = 0; for (var l : r) total += l.altura;
        int visivel = Math.max(1, base - y);
        float max = Math.max(0, total - visivel);
        rola = Math.clamp(rola, 0, max);
        g.enableScissor(x - 2, y, x + w + 8, base);
        float yy = y - rola;
        for (var l : r) {
            if (yy > y - 20 && yy < base) {
                int ly = Math.round(yy);
                if (!l.dica.isEmpty() && mouseX >= x - 2 && mouseX < x + w && mouseY >= Math.max(y, ly) && mouseY < Math.min(base, ly + l.altura)) { dicaItem = l.dica; ecoItem = l.eco; nomeItem = l.dica.split("\n")[0]; g.fill(x - 2, ly - 1, x + w, ly + l.altura - 1, 0x30ffffff); }
                if (l.item != null) g.item(l.item, x, ly);
                if (l.texto != null) g.text(font, l.texto, x + l.recuo, ly + (l.item != null ? 4 : 0), l.cor, false);
            }
            yy += l.altura;
        }
        g.disableScissor();
        if (max > 0) {
            int h = Math.max(14, visivel * visivel / total), by = y + Math.round((visivel - h) * rola / max);
            g.fill(x + w + 4, y, x + w + 6, base, 0x40ffffff);
            g.fill(x + w + 4, by, x + w + 6, by + h, CIANO);
        }
        return max;
    }

    /** Botões de baixo para cima; a ação principal fica cheia e por último. Devolve onde o texto termina. */
    private int acoes(JsonArray op, int serie, int x, int w, int base, int maxLinhas) {
        var ordem = new ArrayList<Integer>();
        for (int i = 0; i < op.size(); i++) ordem.add(i);
        int principal = -1;
        for (int i : ordem) { int c = op.get(i).getAsJsonObject().get("c").getAsInt(); if (c == 0x55ff55 || principal < 0 && c != 0xaaaaaa && c != 0x555555 && c != 0xffffff) principal = i; }
        int y = base;
        var resto = new ArrayList<>(ordem); resto.remove((Integer) principal);
        if (principal >= 0) {
            y -= 18;
            botoes.add(opcao(op.get(principal).getAsJsonObject(), serie, principal, x, y, w, 16, true));
        }
        int linhas = Math.min(maxLinhas, (resto.size() + 1) / 2);
        for (int l = linhas - 1; l >= 0; l--) {
            y -= 18;
            boolean par = l * 2 + 1 < resto.size();
            for (int c = 0; c < (par ? 2 : 1); c++) {
                int i = resto.get(l * 2 + c), bw = par ? (w - 3) / 2 : w;
                botoes.add(opcao(op.get(i).getAsJsonObject(), serie, i, x + c * (bw + 3), y, bw, 16, false));
            }
        }
        return y - 2;
    }

    private static int tom(int c) { return switch (c) { case 0x55ff55 -> MENTA; case 0xffff55, 0xffaa00 -> OURO; case 0xff5555 -> 0xffff7d6b; case 0xaaaaaa, 0x555555 -> NEVOA; case 0xffffff -> MARFIM; case 0xff55ff -> 0xffd8a6ff; default -> CIANO; }; }

    private Botao opcao(JsonObject o, int serie, int i, int x, int y, int w, int h, boolean cheio) {
        String cmd = texto(o, "cmd"); boolean fecha = o.get("f").getAsBoolean();
        String nome = traduzir(texto(o, "n")), dica = traduzir(texto(o, "d"));
        if (font.width(nome) > w - 6) dica = nome + (dica.isBlank() || dica.equals(nome) ? "" : "\n" + dica);
        return new Botao(x, y, w, h, nome, dica, tom(o.get("c").getAsInt()), cheio, () -> {
            som = cmd.matches("diario (seguir|guiar) .*") ? "diario_seguir" : cmd.matches("diario (escolher|concluir|assinar|entregar|mundo)\\b.*") ? "diario_escolha" : cmd.isEmpty() || cmd.startsWith("diario ") ? "diario_pagina" : "toque";
            if (fecha) minecraft.gui.setScreen(null);
            comando(cmd.isEmpty() ? "diario tela " + serie + " " + i : cmd);
        });
    }

    private void pagina(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, nos.isEmpty() ? 0x30000000 : 0xb005080f);
        if (pagina.has("npc")) { conversa(g); return; }
        int w = Math.min(350, width - 12), h = Math.min(310, height - 12), x = (width - w) / 2;
        var op = pagina.getAsJsonArray("op"); int serie = pagina.get("s").getAsInt();
        String volta = volta();
        // A janela tem a altura do que mostra.
        var medida = new ArrayList<Linha>(); int corpo = 0;
        for (var e : pagina.getAsJsonArray("x")) juntar(medida, texto(e.getAsJsonObject(), "x"), 0, 0, w - 36);
        for (var l : medida) corpo += l.altura;
        h = Math.min(h, 41 + corpo + 2 + (op.size() + 1) / 2 * 18 + (volta.isEmpty() ? 14 : 34));
        int y = (height - h) / 2;
        moldura(g, "painel", x, y, w, h, 16);
        g.text(font, font.plainSubstrByWidth(texto(pagina, "n"), w - 48), x + 15, y + 12, MARFIM, true);
        g.text(font, font.plainSubstrByWidth(texto(pagina, "k"), w - 48), x + 15, y + 23, CIANO, false);
        g.fill(x + 10, y + 35, x + w - 10, y + 36, 0xff1c5b55);
        fecharCanto(x + w - 27, y + 10);
        x += 4; w -= 8; y += 5; h -= 14;
        int base = y + h - (volta.isEmpty() ? 4 : 24);
        if (!volta.isEmpty()) {
            int bw = Math.max(80, font.width(volta) + 16);
            botoes.add(new Botao(x + 8, base + 2, bw, 16, volta, "", NEVOA, false, () -> comando("diario tela " + serie + " " + op.size())));
        }
        var r = new ArrayList<Linha>();
        for (var e : pagina.getAsJsonArray("x")) { var o = e.getAsJsonObject(); juntar(r, texto(o, "x"), tom(o.get("c").getAsInt()), 0, w - 28); }
        int texto = 0; for (var l : r) texto += l.altura;
        int colunas = 2, linhas = (op.size() + colunas - 1) / colunas, listaH = linhas * 18;
        int espaco = base - (y + 36), textoH = Math.min(texto, Math.max(espaco - listaH, espaco * 45 / 100));
        rolar(g, r, x + 10, y + 36, w - 28, y + 36 + textoH, texto > textoH ? rolaPagina : 0);
        int ly = y + 36 + textoH + 2, visiveis = Math.max(1, (base - ly) / 18), pula = 0;
        maxPagina = Math.max(Math.max(0, texto - textoH), Math.max(0, linhas - visiveis) * 18);
        rolaPagina = Math.clamp(rolaPagina, 0, maxPagina);
        pula = Math.min(Math.max(0, linhas - visiveis), Math.round(rolaPagina / 18));
        for (int i = pula * colunas; i < Math.min(op.size(), (pula + visiveis) * colunas); i++) {
            int bw = (w - 23) / colunas;
            botoes.add(opcao(op.get(i).getAsJsonObject(), serie, i, x + 8 + i % colunas * (bw + 3), ly + (i / colunas - pula) * 18, bw, 16, false));
        }
        if (linhas > visiveis) {
            int alto = visiveis * 18 - 2, b = Math.max(10, alto * visiveis / linhas);
            g.fill(x + w - 6, ly, x + w - 4, ly + alto, 0x40ffffff);
            g.fill(x + w - 6, ly + (alto - b) * pula / (linhas - visiveis), x + w - 4, ly + (alto - b) * pula / (linhas - visiveis) + b, CIANO);
        }
    }

    /** O X volta ao mapa. Sem mapa por trás, fecha. */
    private void fecharCanto(int x, int y) { botoes.add(new Botao(x, y, 14, 14, "", I18n.get(nos.isEmpty() ? "galaxico.mapa.fechar" : "galaxico.mapa.voltar"), NEVOA, false, this::voltarMapa, arte("fechar"), false, false)); }
    /** "Diário" leva ao mapa, igual ao X: com o mapa aberto o botão seria repetido. */
    private String volta() { String v = pagina.has("v") ? texto(pagina, "v") : ""; return v.equals("Diário") && !nos.isEmpty() ? "" : v; }

    /** Conversa: o morador de corpo inteiro à esquerda, a fala e as respostas à direita. */
    private void conversa(GuiGraphicsExtractor g) {
        String id = texto(pagina, "npc"), volta = volta(); var op = pagina.getAsJsonArray("op"); int serie = pagina.get("s").getAsInt(), cor = 0xff000000 | CORES.getOrDefault(mundo, CIANO);
        int w = Math.min(410, width - 12), fig = Math.clamp(w * 34 / 100, 84, 138), dl = w - fig - 28;
        var r = new ArrayList<Linha>();
        for (var e : pagina.getAsJsonArray("x")) { var o = e.getAsJsonObject(); juntar(r, texto(o, "x"), tom(o.get("c").getAsInt()), 0, dl - 24); }
        int fala = 0; for (var l : r) fala += l.altura;
        int n = op.size() + (volta.isEmpty() ? 0 : 1), h = Math.min(Math.max(196, 44 + fala + 18 + n * 20 + 12), height - 12), x = (width - w) / 2, y = (height - h) / 2;
        moldura(g, "painel", x, y, w, h, 16);
        // Morador
        figX = x + 11; figY = y + 11; figL = fig; figA = h - 22;
        moldura(g, "caixa", figX, figY, figL, figA, 8);
        g.enableScissor(figX + 3, figY + 3, figX + figL - 3, figY + figA - 3);
        float cx = figX + figL / 2f, pe = figY + figA - 14;
        sprite(g, BRILHO, cx, figY + figA * .5f, figL * .8f, alfa(cor, .34f));
        for (int k = 0; k < 2; k++) for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20 + System.currentTimeMillis() / (k == 0 ? 5200d : -3800d); float raio = figL * (.40f - k * .09f);
            int px = Math.round(cx + (float) Math.cos(a) * raio), py = Math.round(pe + (float) Math.sin(a) * raio * .2f); g.fill(px, py, px + 1, py + 1, alfa(cor, i % 10 == 0 ? 1 : .5f));
        }
        if (!figuras.corpo(g, id, figX, figY + 3, figL, figA - 8, -1)) rotulo(g, "···", cx, figY + figA / 2f, 2, cor);
        g.disableScissor();
        // Nome, fala e respostas
        int dx = x + fig + 19, topo = y + 41, base = y + h - 13;
        g.text(font, font.plainSubstrByWidth(texto(pagina, "n"), dl - 24), dx + 1, y + 14, cor, true);
        g.text(font, font.plainSubstrByWidth(texto(pagina, "k"), dl - 24), dx + 1, y + 25, NEVOA, false);
        g.fill(dx, y + 36, x + w - 12, y + 37, 0xff1c5b55);
        fecharCanto(x + w - 27, y + 12);
        int cabem = Math.clamp((base - topo - Math.min(fala + 18, (base - topo) * 45 / 100)) / 20, 1, Math.max(1, n)), ry = base - cabem * 20 + 2, caixa = Math.min(fala + 14, ry - topo - 4);
        moldura(g, "caixa", dx, topo, dl, caixa, 6);
        int sobra = Math.max(0, fala - (caixa - 14)); maxPagina = Math.max(sobra, Math.max(0, n - cabem) * 20); rolaPagina = Math.clamp(rolaPagina, 0, maxPagina);
        rolar(g, r, dx + 9, topo + 7, dl - 24, topo + caixa - 6, sobra > 0 ? Math.min(rolaPagina, sobra) : 0);
        int pula = Math.min(Math.max(0, n - cabem), Math.round(rolaPagina / 20));
        for (int i = pula; i < Math.min(n, pula + cabem); i++) {
            int by = ry + (i - pula) * 20;
            if (i == op.size()) botoes.add(new Botao(dx, by, dl, 18, volta, "", NEVOA, false, () -> comando("diario tela " + serie + " " + op.size())));
            else botoes.add(opcao(op.get(i).getAsJsonObject(), serie, i, dx, by, dl, 18, op.get(i).getAsJsonObject().get("c").getAsInt() == 0x55ff55));
        }
        if (n > cabem) { int a = cabem * 20 - 2, b = Math.max(10, a * cabem / n), p = ry + (a - b) * pula / (n - cabem); g.fill(dx + dl + 2, ry, dx + dl + 4, ry + a, 0x40ffffff); g.fill(dx + dl + 2, p, dx + dl + 4, p + b, CIANO); }
    }

    private void voltarMapa() { if (nos.isEmpty()) onClose(); else { pagina = null; povo = null; som = "diario_pagina"; } }

    // ---- Moradores -----------------------------------------------------------

    private static final List<String> LUGARES = List.of("naris", "ferrum", "viridia", "aurea", "pelagia", "ignea", "umbra", "aster", "espaco");
    private final Morador3D figuras = new Morador3D();
    private JsonObject povo;
    private String planeta = "", morador = "";
    private boolean girando; private int figX, figY, figL, figA;

    private void moradores(JsonObject j) {
        povo = j; pagina = null; rolaPagina = 0;
        String m = texto(j, "mundo"), sel = texto(j, "sel");
        if (!sel.isEmpty()) for (var o : gente("")) if (texto(o, "i").equals(sel)) m = texto(o, "w");
        planeta = LUGARES.contains(m) ? m : "naris"; morador = sel; primeiro();
        Sons.tocar("morador");
    }
    private List<JsonObject> gente(String w) {
        var r = new ArrayList<JsonObject>();
        for (var e : povo.getAsJsonArray("l")) { var o = e.getAsJsonObject(); if (w.isEmpty() || texto(o, "w").equals(w)) r.add(o); }
        return r;
    }
    private static boolean sim(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }
    private void primeiro() {
        var l = gente(planeta);
        if (l.stream().anyMatch(o -> texto(o, "i").equals(morador))) return;
        morador = l.isEmpty() ? "" : texto(l.stream().filter(o -> sim(o, "c")).findFirst().orElse(l.getFirst()), "i");
    }

    private void povo(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, nos.isEmpty() ? 0x60000000 : 0xc005080f);
        int w = Math.min(470, width - 10), h = Math.min(330, height - 10), x = (width - w) / 2, y = (height - h) / 2;
        moldura(g, "painel", x, y, w, h, 16);
        int todos = 0, vistos = 0; for (var o : gente("")) { todos++; if (sim(o, "c")) vistos++; }
        g.text(font, I18n.get("galaxico.mapa.aba.moradores"), x + 15, y + 11, MARFIM, true);
        String conta = I18n.get("galaxico.mapa.povo.conta", vistos, todos);
        g.text(font, conta, x + w - 34 - font.width(conta), y + 11, CIANO, false);
        botoes.add(new Botao(x + w - 27, y + 8, 14, 14, "", I18n.get("galaxico.mapa.fechar"), NEVOA, false, this::voltarMapa, arte("fechar"), false, false));
        // Planetas: ícone, nome e quantos moradores já são conhecidos.
        int aw = (w - 22) / LUGARES.size(), ay = y + 25, ah = 32;
        for (int i = 0; i < LUGARES.size(); i++) {
            String p = LUGARES.get(i); int ax = x + 11 + i * aw, cor = 0xff000000 | CORES.get(p); boolean sel = p.equals(planeta), s = mouseX >= ax && mouseX < ax + aw - 1 && mouseY >= ay && mouseY < ay + ah;
            var l = gente(p); long q = l.stream().filter(o -> sim(o, "c")).count();
            moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", ax, ay, aw - 1, ah, 5);
            if (p.equals("espaco")) { sprite(g, BRILHO, ax + aw / 2f, ay + 10, 9, cor); sprite(g, DISCO, ax + aw / 2f, ay + 10, 2, -1); }
            else sprite(g, arte(p), 96, ax + aw / 2f, ay + 11, 9, q > 0 || p.equals(mundo) ? -1 : 0xff8a979d);
            rotulo(g, q + "/" + l.size(), ax + aw / 2f, ay + 21, 1, q == l.size() ? MENTA : sel ? MARFIM : cor);
            botoes.add(new Botao(ax, ay, aw - 1, ah, " ", PLANETAS.get(p), 0, false, () -> { som = "diario_planeta"; planeta = p; primeiro(); rolaPagina = 0; }));
        }
        int topo = ay + ah + 5, base = y + h - 11, ex = x + 11, el = Math.clamp(w * 36 / 100, 112, 170), cor = 0xff000000 | CORES.get(planeta);
        // Lista do planeta escolhido.
        var lista = gente(planeta); int alt = Math.clamp((base - topo) / Math.max(1, lista.size()), 26, 40), cabe = Math.max(1, (base - topo) / alt);
        maxPagina = Math.max(0, lista.size() - cabe) * 18; rolaPagina = Math.clamp(rolaPagina, 0, maxPagina); int pula = Math.round(rolaPagina / 18);
        for (int i = pula; i < Math.min(lista.size(), pula + cabe); i++) {
            var o = lista.get(i); String id = texto(o, "i"); int cy = topo + (i - pula) * alt; boolean c = sim(o, "c"), sel = id.equals(morador), s = mouseX >= ex && mouseX < ex + el && mouseY >= cy && mouseY < cy + alt - 1;
            moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", ex, cy, el, alt - 1, 5);
            int lado = alt - 5; g.enableScissor(ex + 3, cy + 2, ex + 3 + lado, cy + alt - 3);
            sprite(g, BRILHO, ex + 3 + lado / 2f, cy + 2 + lado / 2f, lado * .7f, alfa(cor, c ? .55f : .2f));
            figuras.rosto(g, id, ex + 3, cy + 2, lado, c ? -1 : 0xff0d181e);
            g.disableScissor();
            String n = c ? texto(o, "n") : "???"; int tx = ex + lado + 8, tl = el - lado - 13;
            g.text(font, font.width(n) > tl ? font.plainSubstrByWidth(n, tl - 6) + "…" : n, tx, cy + (alt >= 32 ? alt / 2 - 10 : alt / 2 - 5), c ? sel ? -1 : MARFIM : APAGADO, false);
            if (alt >= 32) {
                String q = !c ? I18n.get("galaxico.mapa.povo.novo") : o.get("q").getAsInt() == 0 ? "" : I18n.get("galaxico.mapa.povo.pedidos", o.get("p").getAsInt(), o.get("q").getAsInt());
                g.text(font, font.plainSubstrByWidth(q, tl), tx, cy + alt / 2 + 1, c ? cor : APAGADO, false);
            }
            if (sim(o, "s")) g.fill(ex + el - 7, cy + 5, ex + el - 4, cy + 8, OURO);
            botoes.add(new Botao(ex, cy, el, alt - 1, " ", "", 0, false, () -> { if (!id.equals(morador)) som = c ? "morador" : "diario_trancado"; morador = id; }));
        }
        // Quem está escolhido: modelo em tempo real e o que se sabe dele.
        var o = lista.stream().filter(q -> texto(q, "i").equals(morador)).findFirst().orElse(null);
        if (o == null) return;
        boolean c = sim(o, "c"), aqui = sim(o, "a"); int dx = ex + el + 6, dl = x + w - 11 - dx;
        moldura(g, "caixa", dx, topo, dl, base - topo, 8);
        var r = new ArrayList<Linha>();
        if (c) {
            juntar(r, texto(o, "d"), MARFIM, 0, dl - 24);
            if (o.has("l")) juntar(r, texto(o, "l") + (planeta.equals("espaco") ? "" : ", " + PLANETAS.get(planeta)), NEVOA, 0, dl - 24);
        } else juntar(r, o.has("m") ? I18n.get("galaxico.mapa.povo.missao", texto(o, "m")) : I18n.get("galaxico.mapa.povo.converse"), NEVOA, 0, dl - 24);
        int th = 0; for (var l : r) th += l.altura;
        int rodape = aqui ? 20 : 0, ty = base - 6 - rodape - th;
        figX = dx + 4; figY = topo + 4; figL = dl - 8; figA = ty - 16 - figY;
        g.enableScissor(figX, figY, figX + figL, figY + figA);
        float cx = figX + figL / 2f, pe = figY + figA - 7;
        sprite(g, BRILHO, cx, figY + figA * .5f, figA * .75f, alfa(cor, c ? .34f : .15f));
        for (int k = 0; k < 2; k++) for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20 + System.currentTimeMillis() / (k == 0 ? 5200d : -3800d); float raio = figA * (.30f - k * .07f);
            int px = Math.round(cx + (float) Math.cos(a) * raio), py = Math.round(pe + (float) Math.sin(a) * raio * .2f); g.fill(px, py, px + 1, py + 1, alfa(cor, i % 10 == 0 ? 1 : .5f));
        }
        if (!figuras.corpo(g, morador, figX, figY, figL, figA, c ? -1 : 0xff0d181e)) rotulo(g, "···", cx, figY + figA / 2f, 2, cor);
        g.disableScissor();
        rotulo(g, c ? texto(o, "n") : "???", cx, ty - 14, 1.25f, c ? cor : APAGADO);
        rolar(g, r, dx + 12, ty, dl - 24, ty + th + 1, 0);
        if (aqui) {
            int bw = (dl - 19) / 2; String id = morador;
            botoes.add(new Botao(dx + 8, base - 23, bw, 16, I18n.get("galaxico.mapa.povo.caminho"), "", CIANO, false, () -> { som = "diario_seguir"; minecraft.gui.setScreen(null); comando("diario guiar " + id); }));
            botoes.add(new Botao(dx + 11 + bw, base - 23, bw, 16, I18n.get("galaxico.mapa.povo.conversar"), "", MENTA, true, () -> { som = "morador"; minecraft.gui.setScreen(null); comando("diario conversar " + id); }));
        }
    }
    private boolean naFigura(double mx, double my) { return (povo != null || pagina != null && pagina.has("npc")) && mx >= figX && mx < figX + figL && my >= figY && my < figY + figA; }

    // ---- Comandos ------------------------------------------------------------

    private boolean naMoldura(double mx, double my) { return my < TOPO || my >= chao() || mx >= dir() || mx < esq(); }

    private No perto(double mx, double my) {
        No melhor = null; double d = Double.MAX_VALUE;
        for (var n : nos.values()) {
            double q = Math.hypot(telaX(n.x) - mx, telaY(n.y) - my);
            if (q < Math.max(7, n.raio() * zoom * 1.4) && q < d) { d = q; melhor = n; }
        }
        return melhor;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (int i = botoes.size() - 1; i >= 0; i--) if (botoes.get(i).sob(e.x(), e.y())) {
            var b = botoes.get(i);
            som = "toque";
            if (b.segura) segurando = b.acao;
            b.acao.run(); Sons.tocar(som); return true;
        }
        if (naFigura(e.x(), e.y())) { girando = true; return true; }
        if (povo != null) return true;
        if (pagina != null || nos.isEmpty()) return true;
        if (miniL > 0 && e.x() >= miniX && e.x() < miniX + miniL && e.y() >= miniY && e.y() < miniY + miniA) { noMinimapa = true; irMini(e.x(), e.y()); return true; }
        if (zoomL > 0 && e.x() >= zoomX && e.x() < zoomX + zoomL && e.y() >= zoomY && e.y() < zoomY + 17) { noZoom = true; puxarZoom(e.x()); return true; }
        if (naMoldura(e.x(), e.y())) return true;
        arrastando = true; moveu = false; apertoX = e.x(); apertoY = e.y();
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double ax, double ay) {
        if (girando) { figuras.arraste -= (float) ax * .022f; return true; }
        if (noMinimapa) { irMini(e.x(), e.y()); return true; }
        if (noZoom) { puxarZoom(e.x()); return true; }
        if (!arrastando) return false;
        if (!moveu && Math.hypot(e.x() - apertoX, e.y() - apertoY) < 3) return true;
        moveu = true; deslizando = false;
        camX = Math.clamp(camX - (float) ax / zoom, 0, mapaX); camY = Math.clamp(camY - (float) ay / zoom, -mapaY, mapaY);
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        segurando = null; noMinimapa = noZoom = girando = false;
        if (!arrastando) return false;
        arrastando = false;
        var n = moveu ? null : perto(e.x(), e.y());
        if (n != null) {
            Sons.tocar(n.estado == BLOQUEADA ? "diario_trancado" : "diario_no");
            comando("diario no " + n.id);
        }
        return true;
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy == 0) return false;
        if (naFigura(mx, my)) { figuras.zoom = Math.clamp(figuras.zoom * (float) Math.pow(1.12, sy), 1, 2.6f); return true; }
        if (pagina != null || povo != null) { rolaPagina = Math.clamp(rolaPagina - (float) sy * 18, 0, maxPagina); return true; }
        if (mx >= dir() && painelL() > 0) { rolaDetalhe = Math.clamp(rolaDetalhe - (float) sy * 20, 0, maxDetalhe); return true; }
        float antes = alvoZoom;
        alvoZoom = Math.clamp(alvoZoom * (float) Math.pow(1.18, sy), zoomMin(), 2.2f);
        // O ponto sob o mouse continua sob o mouse.
        float cx = (esq() + dir()) / 2f, cy = (TOPO + chao()) / 2f;
        float bx = deslizando ? alvoX : camX, by = deslizando ? alvoY : camY;
        alvoX = bx + (float) (mx - cx) * (1 / antes - 1 / alvoZoom); alvoY = by + (float) (my - cy) * (1 / antes - 1 / alvoZoom);
        deslizando = true;
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (!ecoItem.isEmpty()) { int jei = Atalhos.tecla(InputConstants.getKey(e)); if (jei > 0 && consultar(jei == 2)) return true; }
        if (e.key() == InputConstants.KEY_ESCAPE && (pagina != null || povo != null)) { voltarMapa(); Sons.tocar("diario_pagina"); return true; }
        if (!nos.isEmpty() && pagina == null && povo == null) {
            int k = e.key(); var o = minecraft.options;
            if (k == InputConstants.KEY_SPACE) { irAtual(); Sons.tocar("diario_no"); return true; }
            if (k == InputConstants.KEY_LEFT || o.keyLeft.matches(e)) { andar(-60, 0); return true; }
            if (k == InputConstants.KEY_RIGHT || o.keyRight.matches(e)) { andar(60, 0); return true; }
            if (k == InputConstants.KEY_UP || o.keyUp.matches(e)) { andar(0, -60); return true; }
            if (k == InputConstants.KEY_DOWN || o.keyDown.matches(e)) { andar(0, 60); return true; }
            if (k == InputConstants.KEY_EQUALS || k == InputConstants.KEY_ADD) { aproximar(1.2f); return true; }
            if (k == InputConstants.KEY_MINUS) { aproximar(1 / 1.2f); return true; }
        }
        if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
