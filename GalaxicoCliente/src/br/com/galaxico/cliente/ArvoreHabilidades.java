package br.com.galaxico.cliente;

import static br.com.galaxico.cliente.MapaMissoes.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Árvore de habilidades: o jogador no centro e uma habilidade em cada ramo. A distância do centro é o nível. O servidor manda os dados e os textos. */
public final class ArvoreHabilidades extends Screen {
    private static final int BLOQUEADO = 0, PROXIMO = 1, LIBERADO = 2;
    private static final float ZOOM = 2.2f;
    private static final int[] TONS = {MARFIM, NEVOA, MENTA, OURO, CIANO, APAGADO};
    private static final Pattern CHAVE = Pattern.compile("\\{([a-z0-9_.]+)}");
    private static final Map<String, ItemStack> ICONES = new HashMap<>();

    // ---- Rede ----------------------------------------------------------------

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "habilidades"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> receber(d.bruto));
    }
    private static void enviar(String s) { if (ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); }

    private static void receber(byte[] bruto) {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            var j = JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(z.readNBytes(1 << 22)), StandardCharsets.UTF_8)).getAsJsonObject();
            var mc = Minecraft.getInstance();
            var atual = mc.gui.screen() instanceof ArvoreHabilidades a ? a : null;
            switch (texto(j, "t")) {
                case "arvore" -> {
                    boolean abre = j.get("abre").getAsBoolean();
                    if (atual == null) {
                        if (!abre) return;
                        atual = new ArvoreHabilidades(); atual.arvore(j); mc.gui.setScreen(atual); Sons.tocar("diario_abre");
                    } else if (atual.arvore(j)) Sons.tocar("diario_conclui");
                }
                case "ficha" -> { if (atual != null) atual.ficha(j); }
                default -> { }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("A árvore de habilidades não pôde ser lida", e);
        }
    }
    private static String texto(JsonObject j, String k) { return j.has(k) ? j.get(k).getAsString() : ""; }
    /** {chave} vira o nome do bloco ou item no idioma de quem joga. */
    private static String traduzir(String t) { return CHAVE.matcher(t).replaceAll(m -> Matcher.quoteReplacement(I18n.get(m.group(1)))); }
    private static ItemStack icone(String id) { return ICONES.computeIfAbsent(id, k -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(k)))); }

    // ---- Estado --------------------------------------------------------------

    private static final class No {
        String id, nome, tipo, pai, resumo, icone; Ramo ramo; int estado, x, y, nivel;
        int raio() { return switch (tipo) { case "eu" -> 24; case "habilidade" -> 19; case "atributo" -> 14; case "efeito", "atributo_h" -> 11; case "marco" -> 9; default -> 7; }; }
        String forma() { return switch (tipo) { case "eu", "atributo", "atributo_h" -> "guia"; case "habilidade", "efeito" -> "principal"; default -> "ponte"; }; }
        int cor() { return ramo != null ? ramo.cor : tipo.equals("eu") ? 0x48dbf1 : 0x78f5b1; }
    }
    private static final class Ramo { String id, nome, icone; int cor, nivel, max; float parte; }
    private record Botao(int x, int y, int w, int h, String nome, String dica, int cor, Runnable acao, Identifier icone, boolean segura) {
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    /** Uma linha pronta da lateral. barra >= 0 desenha a barra; ir leva a outro ponto. */
    private record Linha(FormattedCharSequence texto, int cor, int recuo, int altura, float barra, String ir) { }

    private final Map<String, No> nos = new LinkedHashMap<>();
    private final List<Ramo> ramos = new ArrayList<>();
    private final List<int[]> aneis = new ArrayList<>(), rotulos = new ArrayList<>();
    private final List<Botao> botoes = new ArrayList<>();
    private String escolhido = "eu", focado = "", som = "";
    private JsonObject ficha;
    private int soma, teto, limX = 100, limY = 100, miniX, miniY, miniL, miniA, zoomX, zoomL;
    private float camX, camY, alvoX, alvoY, zoom = .5f, alvoZoom = .5f, rola, maxRola;
    private boolean arrastando, moveu, deslizando, noMinimapa, noZoom, lateralFechada, posto;
    private Runnable segurando;
    private double apertoX, apertoY;
    private int mouseX, mouseY;

    private ArvoreHabilidades() { super(Component.literal("Árvore de habilidades")); }

    /** true quando alguma habilidade subiu de nível com a tela aberta. */
    private boolean arvore(JsonObject j) {
        var antes = new HashMap<String, Integer>(); for (var r : ramos) antes.put(r.id, r.nivel);
        nos.clear(); ramos.clear(); aneis.clear(); limX = limY = 100;
        soma = j.get("soma").getAsInt(); teto = j.get("teto").getAsInt();
        var porId = new HashMap<String, Ramo>(); boolean subiu = false;
        for (var e : j.getAsJsonArray("hab")) {
            var o = e.getAsJsonObject(); var r = new Ramo();
            r.id = texto(o, "i"); r.nome = texto(o, "n"); r.icone = texto(o, "ic"); r.cor = o.get("c").getAsInt(); r.nivel = o.get("v").getAsInt(); r.max = o.get("m").getAsInt(); r.parte = o.get("p").getAsFloat();
            subiu |= r.nivel > antes.getOrDefault(r.id, r.nivel); ramos.add(r); porId.put(r.id, r);
        }
        for (var e : j.getAsJsonArray("aneis")) { var a = e.getAsJsonArray(); aneis.add(new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()}); }
        for (var e : j.getAsJsonArray("nos")) {
            var o = e.getAsJsonObject(); var n = new No();
            n.id = texto(o, "i"); n.nome = texto(o, "n"); n.tipo = texto(o, "t"); n.pai = texto(o, "p"); n.resumo = traduzir(texto(o, "r")); n.icone = texto(o, "ic"); n.ramo = porId.get(texto(o, "h"));
            n.estado = o.get("e").getAsInt(); n.x = o.get("x").getAsInt(); n.y = o.get("y").getAsInt(); n.nivel = o.has("l") ? o.get("l").getAsInt() : 0;
            limX = Math.max(limX, Math.abs(n.x)); limY = Math.max(limY, Math.abs(n.y)); nos.put(n.id, n);
        }
        if (j.get("abre").getAsBoolean()) { escolhido = texto(j, "foco"); posto = false; lateralFechada = false; }
        return subiu;
    }
    private void ficha(JsonObject j) {
        // Uma resposta atrasada não troca o ponto que o jogador acabou de escolher.
        if (!texto(j, "i").equals(escolhido)) return;
        ficha = j;
    }
    private void escolher(String id, boolean leva) {
        var n = nos.get(id); if (n == null) return;
        if (!id.equals(escolhido)) { rola = 0; ficha = null; }
        escolhido = id; lateralFechada = false; enviar("no " + id);
        if (leva) mostrar(n);
    }
    private void mostrar(No n) {
        alvoX = n.x; alvoY = n.y;
        // A habilidade aparece com o começo do ramo, onde estão os primeiros benefícios.
        if (n.tipo.equals("habilidade")) { alvoX *= 1.4f; alvoY *= 1.4f; alvoZoom = Math.max(alvoZoom, .8f); }
        deslizando = true;
    }

    private int painelL() { return lateralFechada ? 0 : Math.clamp(width * 40 / 100, 184, 264); }
    private int colunaL() { return width - painelL() >= 380 ? 104 : 30; }
    private int esq() { return colunaL() + 6; }
    private int dir() { return width - painelL(); }
    private int chao() { return height - BASE; }
    private float zoomMin() { return Math.min(.5f, Math.min((dir() - esq() - 20) / (limX * 2f + 60), (chao() - TOPO - 16) / (limY * 2f + 60))); }
    private float telaX(float x) { return (esq() + dir()) / 2f + (x - camX) * zoom; }
    private float telaY(float y) { return (TOPO + chao()) / 2f + (y - camY) * zoom; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { Sons.tocar("diario_fecha"); enviar("fechou"); }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { }

    // ---- Desenho -------------------------------------------------------------

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        botoes.clear(); rotulos.clear(); mouseX = mx; mouseY = my;
        if (!posto) {
            posto = true; var n = nos.getOrDefault(escolhido, nos.get("eu")); alvoZoom = Math.max(zoomMin(), n.tipo.equals("eu") ? .42f : .8f);
            mostrar(n); camX = alvoX; camY = alvoY; zoom = alvoZoom * .8f;
        }
        if (segurando != null) segurando.run();
        float passo = 1 - (float) Math.pow(.72, Math.min(4, dt));
        alvoZoom = Math.clamp(alvoZoom, zoomMin(), ZOOM);
        if (deslizando) {
            camX += (alvoX - camX) * passo; camY += (alvoY - camY) * passo;
            if (Math.abs(alvoX - camX) + Math.abs(alvoY - camY) < .3f) deslizando = false;
        }
        zoom += (alvoZoom - zoom) * passo;
        ceu(g);
        var sob = naMoldura(mx, my) ? null : perto(mx, my);
        arvore(g, sob);
        g.nextStratum();
        topo(g); coluna(g); navegacao(g);
        if (painelL() > 0) lateral(g);
        g.nextStratum();
        for (var b : botoes) botao(g, b, b.sob(mx, my));
        focar(sob != null ? sob.id : "");
        if (sob != null && !arrastando) { g.nextStratum(); balao(g, sob, mx, my); }
        for (var b : botoes) if (b.sob(mx, my) && !b.dica.isBlank()) { g.nextStratum(); dica(g, b.dica, mx, my); }
    }
    private void focar(String f) {
        if (f.isEmpty()) for (var b : botoes) if (b.sob(mouseX, mouseY)) f = b.nome + b.x + "," + b.y;
        if (!f.equals(focado)) { focado = f; if (!f.isEmpty() && !arrastando) Sons.foco(); }
    }

    private void ceu(GuiGraphicsExtractor g) {
        int ox = Math.floorMod(Math.round(-camX * .18f * Math.min(1, zoom + .3f)), 512), oy = Math.floorMod(Math.round(-camY * .18f), 256);
        for (int x = ox - 512; x < width; x += 512) for (int y = oy - 256; y < height; y += 256)
            g.blit(RenderPipelines.GUI_TEXTURED, CEU, x, y, 0f, 0f, 512, 256, 512, 256, 512, 256, -1);
        g.enableScissor(0, TOPO, width, height);
        // Um clarão da cor de cada habilidade marca a região do ramo.
        for (var n : nos.values()) if (n.tipo.equals("habilidade")) sprite(g, BRILHO, telaX(n.x * 2.6f), telaY(n.y * 2.6f), 430 * zoom, alfa(n.cor(), n.estado == LIBERADO ? .20f : .10f));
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

    private void traco(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float grossura, int cor) {
        float dx = x2 - x1, dy = y2 - y1, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < .5f) return;
        g.pose().pushMatrix();
        g.pose().translate(x1, y1); g.pose().rotate((float) Math.atan2(dy, dx)); g.pose().scale(l / 100f, grossura / 10f);
        g.fill(0, -5, 100, 5, cor);
        g.pose().popMatrix();
    }
    /** Pontinhos na ligação. Nas liberadas, uma luz caminha do centro para fora. */
    private void contas(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, int cor, float t) {
        float l = (float) Math.hypot(x2 - x1, y2 - y1), vao = Math.max(6, 11 * zoom);
        if (zoom < .4f || l < vao * 2) return;
        int n = Math.min(60, Math.round(l / vao)); float m = zoom > 1.25f ? 1.5f : 1, luz = t % 2.4f / 2.4f * (n + 3);
        for (int i = 1; i < n; i++) {
            float k = i / (float) n; boolean acesa = t > 0 && Math.abs(i - luz) < .8f;
            g.pose().pushMatrix(); g.pose().translate(x1 + (x2 - x1) * k, y1 + (y2 - y1) * k); g.pose().scale(acesa ? m * 1.6f : m, acesa ? m * 1.6f : m);
            g.fill(-1, -1, 1, 1, acesa ? -1 : 0xff000000 | cor);
            g.pose().popMatrix();
        }
    }

    private void arvore(GuiGraphicsExtractor g, No sob) {
        int limite = dir();
        float t = System.currentTimeMillis() % 100000 / 1000f + .01f, pulso = .5f + .5f * (float) Math.sin(t * 2.6f), z = Math.clamp(zoom, .45f, 1.5f);
        g.enableScissor(0, TOPO, width, height);
        // Anéis de nível.
        for (var a : aneis) {
            int q = Math.max(48, Math.round((a[1] + a[2]) * zoom / 7));
            for (int i = 0; i < q; i++) {
                double w = i * Math.PI * 2 / q; float x = telaX((float) Math.cos(w) * a[1]), y = telaY((float) Math.sin(w) * a[2]);
                if (x > 0 && x < limite && y > TOPO && y < chao()) g.fill(Math.round(x), Math.round(y), Math.round(x) + 1, Math.round(y) + 1, 0x70518591);
            }
        }
        for (var n : nos.values()) {
            var a = nos.get(n.pai); if (a == null) continue;
            float x1 = telaX(a.x), y1 = telaY(a.y), x2 = telaX(n.x), y2 = telaY(n.y);
            if (Math.max(x1, x2) < 0 || Math.min(x1, x2) > limite || Math.max(y1, y2) < 0 || Math.min(y1, y2) > height) continue;
            boolean tronco = n.tipo.equals("marco") || n.tipo.equals("habilidade"); float forca = tronco ? 1 : .7f;
            if (n.estado == BLOQUEADO) { traco(g, x1, y1, x2, y2, 1.1f * forca * z, alfa(misturar(0x2c3d47, n.cor(), .20f), .9f)); contas(g, x1, y1, x2, y2, misturar(0x3f545f, n.cor(), .30f), 0); continue; }
            boolean feito = n.estado == LIBERADO;
            traco(g, x1, y1, x2, y2, 6f * forca * z, alfa(n.cor(), feito ? .16f : .08f + .08f * pulso));
            traco(g, x1, y1, x2, y2, 1.7f * forca * z, alfa(misturar(n.cor(), 0xffffff, feito ? .2f : 0), feito ? .85f : .4f));
            contas(g, x1, y1, x2, y2, misturar(n.cor(), 0xffffff, .45f), feito ? t : 0);
        }
        g.nextStratum();
        for (var n : nos.values()) {
            float x = telaX(n.x), y = telaY(n.y), r = n.raio() * Math.clamp(zoom, .19f, 2f);
            if (x < -40 || x > limite + 40 || y < -40 || y > height + 40) continue;
            if (n == sob) r *= 1.18f;
            String f = n.forma();
            switch (n.estado) {
                case LIBERADO -> {
                    sprite(g, BRILHO, x, y, r * 2.4f, alfa(n.cor(), .5f));
                    sprite(g, arte("corpo_" + f), 32, x, y, r + 1, 0xff04090c);
                    // Com ícone, o miolo fica escuro para o desenho aparecer.
                    if (n.icone.isEmpty() || r < 5.5f) sprite(g, arte("cheio_" + f), 32, x, y, r, alfa(misturar(n.cor(), 0xffffff, .10f), 1));
                    else { sprite(g, arte("corpo_" + f), 32, x, y, r, alfa(misturar(0x0b1b21, n.cor(), .38f), 1)); sprite(g, arte("traco_" + f), 32, x, y, r, alfa(misturar(n.cor(), 0xffffff, .35f), 1)); }
                }
                case PROXIMO -> {
                    sprite(g, BRILHO, x, y, r * (2.1f + .8f * pulso), alfa(n.cor(), .22f + .30f * pulso));
                    sprite(g, arte("corpo_" + f), 32, x, y, r + 1, 0xff04090c);
                    sprite(g, arte("corpo_" + f), 32, x, y, r, alfa(misturar(0x0b1b21, n.cor(), .10f + .12f * pulso), 1));
                    sprite(g, arte("traco_" + f), 32, x, y, r, alfa(misturar(n.cor(), 0xffffff, .30f), 1));
                    if (n.icone.isEmpty()) sprite(g, DISCO, x, y, r * .22f, -1);
                }
                default -> {
                    sprite(g, arte("corpo_" + f), 32, x, y, r, 0xff0a151b);
                    sprite(g, arte("traco_" + f), 32, x, y, r, alfa(misturar(0x33454f, n.cor(), .30f), 1));
                    if (n.icone.isEmpty() && n.tipo.equals("marco") && zoom > .9f) sprite(g, arte("cadeado"), 8, x, y, 4 * Math.min(1.3f, zoom), alfa(misturar(0x5a6d77, n.cor(), .30f), 1));
                }
            }
            if (n.id.equals(escolhido)) sprite(g, ANEL, x, y, Math.max(6, r * 1.5f), MARFIM);
        }
        g.nextStratum();
        for (var n : nos.values()) if (!n.icone.isEmpty() && !n.tipo.equals("eu")) {
            float x = telaX(n.x), y = telaY(n.y), r = n.raio() * Math.clamp(zoom, .19f, 2f), e = r / 10.5f;
            if (r < 5.5f || x < -20 || x > limite + 20 || y < TOPO - 20 || y > chao() + 20) continue;
            g.pose().pushMatrix(); g.pose().translate(x - 8 * e, y - 8 * e); g.pose().scale(e, e); g.item(icone(n.icone), 0, 0); g.pose().popMatrix();
        }
        g.nextStratum();
        // Bloqueados escurecem por cima do ícone.
        for (var n : nos.values()) if (n.estado == BLOQUEADO && !n.icone.isEmpty()) {
            float r = n.raio() * Math.clamp(zoom, .19f, 2f); if (r >= 5.5f) sprite(g, arte("corpo_" + n.forma()), 32, telaX(n.x), telaY(n.y), r * .82f, 0x9006090e);
        }
        if (nos.get("eu") instanceof No eu && minecraft.player != null) {
            int r = Math.round(eu.raio() * Math.clamp(zoom, .19f, 2f) * .95f);
            if (r >= 5) net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, minecraft.player.getSkin(), Math.round(telaX(0)) - r / 2, Math.round(telaY(0)) - r / 2, r);
        }
        // Nomes: do mais importante para o menos. Um nome que cobriria outro espera o zoom.
        rotular(nos.get(escolhido), true);
        for (String tipo : List.of("eu", "habilidade", "efeito", "atributo", "atributo_h", "marco")) for (var n : nos.values()) if (n.tipo.equals(tipo)) nome(g, n);
        for (var a : aneis) for (int lado = -1; lado <= 1; lado += 2) if (zoom > .28f) {
            float e = Math.clamp(zoom * .7f, .55f, .9f), w = font.width("Nível " + a[0]) * e, x = telaX(0), y = telaY(a[2] * lado);
            // Entre dois ramos, onde o rótulo não cobre pontos.
            if (y > TOPO + 4 && y < chao() - 12 && livre(x - w / 2, y - 4, w, 9 * e)) linha(g, "Nível " + a[0], x, y - 4, e, 0xb0a9c4d0);
        }
        g.disableScissor();
    }
    private void rotular(No n, boolean so) { if (n == null) return; float r = n.raio() * Math.clamp(zoom, .19f, 2f); rotulos.add(new int[]{Math.round(telaX(n.x) - r), Math.round(telaY(n.y) - r), Math.round(r * 2), Math.round(r * 2)}); }
    private boolean livre(float x, float y, float w, float h) {
        for (var q : rotulos) if (x < q[0] + q[2] && x + w > q[0] && y < q[1] + q[3] && y + h > q[1]) return false;
        rotulos.add(new int[]{Math.round(x), Math.round(y), Math.round(w), Math.round(h)}); return true;
    }
    private void linha(GuiGraphicsExtractor g, String t, float x, float y, float e, int cor) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(e, e);
        int w = font.width(t); g.fill(-w / 2 - 2, -1, w / 2 + 2, 9, 0x9005080f); g.text(font, t, -w / 2, 0, cor, true); g.pose().popMatrix();
    }
    private void nome(GuiGraphicsExtractor g, No n) {
        float x = telaX(n.x), y = telaY(n.y);
        if (x < -80 || x > dir() + 80 || y < TOPO - 20 || y > chao() + 20) return;
        boolean grande = n.tipo.equals("eu") || n.tipo.equals("habilidade"), escolha = n.id.equals(escolhido);
        float desde = switch (n.tipo) { case "eu", "habilidade" -> .2f; case "atributo" -> .4f; case "efeito", "atributo_h" -> .7f; default -> .72f; };
        if (zoom < desde && !(escolha && zoom > .4f)) return;
        float r = n.raio() * Math.clamp(zoom, .19f, 2f), e = grande ? Math.clamp(zoom * 1.5f, .75f, 1.6f) : Math.clamp(zoom * .85f, .6f, 1f);
        int cor = n.estado == BLOQUEADO ? APAGADO : n.estado == PROXIMO ? OURO : MARFIM;
        if (n.tipo.equals("marco")) {
            // O número do nível fica ao lado do ponto, para não disputar lugar com o tronco.
            String t = "" + n.nivel; float w = font.width(t) * e, lado = r + w / 2 + 3;
            if (livre(x + lado - w / 2, y - 4 * e, w, 9 * e)) linha(g, t, x + lado, y - 4 * e, e, cor);
            return;
        }
        var ls = grande ? List.of(n.nome) : quebrar(n.nome, 78);
        if (n.tipo.equals("habilidade")) ls = List.of(n.nome, "Nível " + n.ramo.nivel);
        float w = 0; for (String l : ls) w = Math.max(w, font.width(l) * e);
        float h = ls.size() * 9 * e, ty = y + r * 1.12f + 2;
        if (!livre(x - w / 2, ty, w, h)) { ty = y - r * 1.12f - h - 1; if (!livre(x - w / 2, ty, w, h)) return; }
        for (int i = 0; i < ls.size(); i++) linha(g, ls.get(i), x, ty + i * 9 * e, e, n.tipo.equals("habilidade") ? i == 0 ? 0xff000000 | n.cor() : NEVOA : cor);
    }
    private List<String> quebrar(String t, int w) {
        var r = new ArrayList<String>(); String l = "";
        for (String p : t.split(" ")) { String q = l.isEmpty() ? p : l + " " + p; if (!l.isEmpty() && font.width(q) > w) { r.add(l); l = p; } else l = q; }
        r.add(l); return r;
    }

    private void topo(GuiGraphicsExtractor g) {
        moldura(g, "painel", -3, -5, width + 6, TOPO + 3, 16);
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, 8, 3, 0f, 0f, 92, 23, 1024, 256, 1024, 256, -1);
        int dir = width - 8, x = 108;
        for (var aba : List.of("Ranking", "Meus atributos")) {
            int w = font.width(aba) + 14; if (dir - w < x) break;
            dir -= w;
            botoes.add(new Botao(dir, 6, w - 2, 17, aba, "", CIANO, () -> {
                som = "diario_pagina";
                if (aba.equals("Ranking")) { enviar("ranking"); minecraft.gui.setScreen(null); } else escolher("eu", true);
            }, null, false));
        }
        String t = "Habilidades: nível total " + soma + " de " + teto; int livre = dir - x - 10;
        if (livre < font.width(t)) { t = "Nível total " + soma; if (livre < font.width(t)) return; }
        int l = Math.min(livre, 200), blocos = l / 5, cheios = soma == 0 ? 0 : Math.max(1, blocos * soma / Math.max(1, teto));
        g.text(font, t, x, 6, MARFIM, false);
        for (int i = 0; i < blocos; i++) g.fill(x + i * 5, 18, x + i * 5 + 4, 23, i < cheios ? i % 2 == 0 ? MENTA : 0xff47d19a : 0xff12302f);
    }

    /** Coluna das habilidades: nível, caminho até o próximo e atalho para o ramo. */
    private void coluna(GuiGraphicsExtractor g) {
        if (ramos.isEmpty()) return;
        int w = colunaL(), h = Math.min(chao() - TOPO - 6, ramos.size() * 25 + 16), y0 = TOPO + 3, passo = (h - 14) / ramos.size();
        moldura(g, "caixa", 3, y0, w, h, 8);
        for (int i = 0; i < ramos.size(); i++) {
            var r = ramos.get(i); int y = y0 + 7 + i * passo, bw = w - 10, bh = passo - 1; boolean largo = bw > 40, s = mouseX >= 8 && mouseX < 8 + bw && mouseY >= y && mouseY < y + bh;
            boolean sel = nos.get(escolhido) instanceof No n && n.ramo == r;
            if (sel || s) moldura(g, sel ? "botao_sel" : "botao_sob", 8, y, bw, bh, 5);
            float e = Math.min(1, (bh - 2) / 16f); g.pose().pushMatrix(); g.pose().translate(largo ? 11 : 8 + bw / 2f - 8 * e, y + bh / 2f - 8 * e); g.pose().scale(e, e); g.item(icone(r.icone), 0, 0); g.pose().popMatrix();
            String dica = r.nome + "\n" + (r.nivel >= r.max ? "Nível " + r.nivel + ", o máximo" : "Nível " + r.nivel + ", " + (int) (r.parte * 100) + "% para o " + (r.nivel + 1));
            botoes.add(new Botao(8, y, bw, bh, " ", dica, 0, () -> { som = "diario_planeta"; escolher("h:" + r.id, true); }, null, false));
            if (!largo) continue;
            boolean duas = bh >= 19; int ty = y + (duas ? 3 : (bh - 8) / 2), cor = 0xff000000 | r.cor; String v = "" + r.nivel; int vl = font.width(v);
            String nome = r.nome; if (font.width(nome) > bw - 27 - vl - 5) nome = font.plainSubstrByWidth(nome, bw - 27 - vl - 11) + "…";
            g.text(font, nome, 30, ty, sel ? MARFIM : cor, false); g.text(font, v, 8 + bw - 5 - vl, ty, r.nivel > 0 ? MARFIM : APAGADO, false);
            if (!duas) continue;
            int l = bw - 27, f = Math.round(l * Math.clamp(r.parte, 0, 1));
            g.fill(30, y + bh - 7, 30 + l, y + bh - 4, 0xff03090c); g.fill(30, y + bh - 7, 30 + f, y + bh - 4, cor);
        }
    }

    private void andar(float dx, float dy) {
        if (!deslizando) { alvoX = camX; alvoY = camY; }
        alvoX = Math.clamp(alvoX + dx / zoom, -limX, limX); alvoY = Math.clamp(alvoY + dy / zoom, -limY, limY); deslizando = true;
    }
    private void aproximar(float f) { alvoZoom = Math.clamp(alvoZoom * f, zoomMin(), ZOOM); }

    private void navegacao(GuiGraphicsExtractor g) {
        int x0 = 3, l = dir() - 6, y0 = chao() + 2, h = BASE - 5, b = 17, y = y0 + (h - b) / 2, fim = x0 + l - 9;
        moldura(g, "painel", x0, y0, l, h, 14);
        zoomL = l > 430 ? 58 : l > 330 ? 40 : 0;
        botoes.add(new Botao(fim - b, y, b, b, "", "Ver a árvore inteira", MENTA, () -> { alvoZoom = zoomMin(); alvoX = alvoY = 0; deslizando = true; }, arte("tudo"), false));
        botoes.add(new Botao(fim - b * 2 - 2, y, b, b, "", "Ir para o ponto escolhido (Espaço)", OURO, this::irEscolhido, arte("alvo"), false));
        int zx = fim - b * 2 - 8 - b;
        botoes.add(new Botao(zx, y, b, b, "", "Aproximar (rodinha ou +)", MENTA, () -> aproximar(1.035f), arte("mais"), true));
        zoomX = zx - zoomL - 2;
        if (zoomL > 0) {
            g.fill(zoomX + 1, y + 7, zoomX + zoomL - 1, y + 10, 0xff12302f);
            int px = zoomX + 3 + Math.round(Math.clamp((float) (Math.log(zoom / zoomMin()) / Math.log(ZOOM / zoomMin())), 0, 1) * (zoomL - 6));
            g.fill(zoomX + 1, y + 7, px, y + 10, 0xff47d19a);
            moldura(g, noZoom ? "botao_sel" : "botao_cheio", px - 3, y + 2, 7, 13, 3);
        }
        botoes.add(new Botao(zoomX - b - 2, y, b, b, "", "Afastar (rodinha ou −)", MENTA, () -> aproximar(1 / 1.035f), arte("menos"), true));
        miniX = x0 + 9; miniY = y0 + 6; miniA = h - 12; miniL = Math.min(96, zoomX - b - 10 - miniX);
        if (miniL < 50) { miniL = 0; return; }
        g.fill(miniX, miniY, miniX + miniL, miniY + miniA, 0xff03090c); g.outline(miniX, miniY, miniL, miniA, 0xff164a47);
        g.enableScissor(miniX + 1, miniY + 1, miniX + miniL - 1, miniY + miniA - 1);
        for (var n : nos.values()) {
            int x = miniPx(n.x), yy = miniPy(n.y);
            g.fill(x, yy, x + 1, yy + 1, 0xff000000 | (n.estado == BLOQUEADO ? misturar(0x22323a, n.cor(), .30f) : n.estado == LIBERADO ? n.cor() : misturar(n.cor(), 0xffffff, .5f)));
        }
        float mw = (dir() - esq()) / 2f / zoom, mh = (chao() - TOPO) / 2f / zoom;
        int ax = Math.max(miniX + 1, miniPx(camX - mw)), ay = Math.max(miniY + 1, miniPy(camY - mh)), bx = Math.min(miniX + miniL - 1, miniPx(camX + mw)), by = Math.min(miniY + miniA - 1, miniPy(camY + mh));
        if (bx > ax + 2 && by > ay + 2) { g.fill(ax, ay, bx, by, 0x20fff0d6); g.outline(ax, ay, bx - ax, by - ay, 0xfffff0d6); }
        g.disableScissor();
        // Legenda dos estados no espaço que sobra.
        int lx = miniX + miniL + 9, sobra = zoomX - b - 8 - lx;
        String[] nomes = {"Liberado", "Próximo", "Bloqueado"}; int[] cores = {MENTA, OURO, APAGADO};
        if (sobra >= font.width("Bloqueado") + 10) for (int i = 0; i < 3; i++) { sprite(g, arte((i == 0 ? "cheio_" : "traco_") + "ponte"), 32, lx + 4, miniY + 5 + i * 10, 4, cores[i]); g.text(font, nomes[i], lx + 11, miniY + 1 + i * 10, cores[i], false); }
    }
    private int miniPx(float x) { return miniX + miniL / 2 + Math.round(x / (limX * 2f + 40) * (miniL - 6)); }
    private int miniPy(float y) { return miniY + miniA / 2 + Math.round(y / (limY * 2f + 40) * (miniA - 4)); }
    private void irMini(double mx, double my) {
        alvoX = Math.clamp((float) (mx - miniX - miniL / 2f) / (miniL - 6) * (limX * 2f + 40), -limX, limX);
        alvoY = Math.clamp((float) (my - miniY - miniA / 2f) / (miniA - 4) * (limY * 2f + 40), -limY, limY); deslizando = true;
    }
    private void puxarZoom(double mx) { alvoZoom = zoomMin() * (float) Math.pow(ZOOM / zoomMin(), Math.clamp((mx - zoomX - 3) / (zoomL - 6), 0d, 1d)); }
    private void irEscolhido() { var n = nos.get(escolhido); if (n == null) return; alvoZoom = Math.max(1, alvoZoom); lateralFechada = false; mostrar(n); }

    private void dica(GuiGraphicsExtractor g, String t, int mx, int my) {
        var ls = font.split(Component.literal(t), 190); int w = 0; for (var l : ls) w = Math.max(w, font.width(l));
        int h = ls.size() * 10 + 13, x = Math.clamp(mx + 10, 2, Math.max(2, width - w - 18)), y = my + 14 + h > height ? Math.max(2, my - h - 6) : my + 14;
        moldura(g, "caixa", x, y, w + 16, h, 6);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), x + 8, y + 7 + i * 10, MARFIM, false);
    }
    private void balao(GuiGraphicsExtractor g, No n, int mx, int my) {
        String estado = switch (n.tipo) {
            case "eu" -> "Resumo dos seus atributos"; case "atributo" -> "Atributo"; case "habilidade" -> "Habilidade";
            default -> (n.estado == LIBERADO ? "Liberado" : n.estado == PROXIMO ? "Próximo" : "Bloqueado") + " · " + n.ramo.nome + " " + n.nivel;
        };
        var rs = n.resumo.isEmpty() ? List.<FormattedCharSequence>of() : font.split(Component.literal(n.resumo), 180);
        int w = Math.max(font.width(n.nome), font.width(estado)); for (var l : rs) w = Math.max(w, font.width(l));
        w += 38; int h = 34 + rs.size() * 10, x = Math.clamp(mx + 12, 2, Math.max(2, width - w - 2)), y = Math.clamp(my + 12, TOPO, Math.max(TOPO, height - h - 2));
        moldura(g, "caixa", x, y, w, h, 6);
        g.fill(x + 6, y + 6, x + 8, y + h - 6, 0xff000000 | n.cor());
        sprite(g, arte((n.estado == LIBERADO ? "cheio_" : "traco_") + n.forma()), 32, x + 19, y + h / 2f, 8, 0xff000000 | n.cor());
        g.text(font, n.nome, x + 31, y + 8, MARFIM, false);
        g.text(font, estado, x + 31, y + 19, n.estado == LIBERADO ? MENTA : n.estado == PROXIMO ? OURO : APAGADO, false);
        for (int i = 0; i < rs.size(); i++) g.text(font, rs.get(i), x + 31, y + 30 + i * 10, CIANO, false);
    }
    private void botao(GuiGraphicsExtractor g, Botao b, boolean sob) {
        if (b.nome.equals(" ")) return; // só a área de clique
        moldura(g, sob ? "botao_sob" : "botao", b.x, b.y, b.w, b.h, 5);
        if (b.icone != null) { sprite(g, b.icone, 8, b.x + b.w / 2f, b.y + b.h / 2f, 4, sob ? -1 : 0xff000000 | b.cor); return; }
        g.text(font, b.nome, b.x + (b.w - font.width(b.nome)) / 2, b.y + (b.h - 8) / 2, sob ? -1 : 0xff000000 | b.cor, false);
    }

    // ---- Lateral -------------------------------------------------------------

    private void juntar(List<Linha> r, String t, int cor, int recuo, int w, String ir) {
        for (var l : font.split(Component.literal(traduzir(t)), w - recuo)) r.add(new Linha(l, cor, recuo, 10, -1, ir));
    }
    private void lateral(GuiGraphicsExtractor g) {
        int l = painelL(), x = width - l, w = l - 32; var no = nos.get(escolhido); if (no == null) return;
        int cor = 0xff000000 | no.cor(), estado = ficha != null ? ficha.get("e").getAsInt() : no.estado;
        moldura(g, "painel", x, TOPO + 3, l - 3, height - TOPO - 6, 16);
        botoes.add(new Botao(width - 23, TOPO + 9, 13, 13, "", "Esconder os detalhes", NEVOA, () -> lateralFechada = true, arte("fechar"), false));
        sprite(g, BRILHO, x + 22, TOPO + 23, 20, alfa(cor, .4f));
        sprite(g, arte("corpo_" + no.forma()), 32, x + 22, TOPO + 23, 12, 0xff04090c);
        sprite(g, arte((estado == LIBERADO && no.icone.isEmpty() ? "cheio_" : "traco_") + no.forma()), 32, x + 22, TOPO + 23, 11, cor);
        if (!no.icone.isEmpty()) { g.pose().pushMatrix(); g.pose().translate(x + 15, TOPO + 16); g.pose().scale(.875f, .875f); g.item(icone(no.icone), 0, 0); g.pose().popMatrix(); }
        int y = TOPO + 13;
        for (var linha : font.split(Component.literal(ficha == null ? no.nome : texto(ficha, "n")), w - 42)) { g.text(font, linha, x + 38, y, MARFIM, true); y += 10; }
        if (ficha == null) return;
        g.text(font, font.plainSubstrByWidth(texto(ficha, "k"), w - 28), x + 38, y + 1, cor, false);
        y = Math.max(y + 13, TOPO + 38);
        String et = texto(ficha, "s"); int ce = estado == LIBERADO ? MENTA : estado == PROXIMO ? OURO : APAGADO;
        g.fill(x + 10, y + 4, x + l - 13, y + 5, 0xff1c5b55);
        int ew = font.width(et) + (estado == PROXIMO ? 0 : 11) + 10, ex = x + (l - 3 - ew) / 2;
        g.fill(ex, y, ex + ew, y + 9, 0xff081419);
        if (estado != PROXIMO) sprite(g, arte(estado == LIBERADO ? "certo" : "cadeado"), 8, ex + 9, y + 4.5f, 4, ce);
        g.text(font, et, ex + ew - 5 - font.width(et), y + 1, ce, false);
        y += 13;
        var r = new ArrayList<Linha>();
        for (var e : ficha.getAsJsonArray("c")) {
            var o = e.getAsJsonObject(); int c = TONS[o.has("c") ? Math.clamp(o.get("c").getAsInt(), 0, TONS.length - 1) : 0]; String ir = texto(o, "ir");
            switch (texto(o, "k")) {
                case "s" -> { r.add(new Linha(null, 0, 0, 4, -1, "")); r.add(new Linha(Component.literal(texto(o, "x")).getVisualOrderText(), CIANO, 0, 13, -1, "")); }
                case "b" -> { r.add(new Linha(null, 0, 0, 9, o.get("p").getAsFloat(), "")); juntar(r, texto(o, "x"), MARFIM, 0, w, ""); r.add(new Linha(null, 0, 0, 3, -1, "")); }
                case "l" -> {
                    // Título em cima e o valor embaixo, com recuo. A seta mostra que dá para clicar.
                    juntar(r, texto(o, "a") + (ir.isEmpty() ? "" : " →"), c, 0, w, ir); juntar(r, texto(o, "x"), NEVOA, 8, w, ir); r.add(new Linha(null, 0, 0, 3, -1, ""));
                }
                default -> { juntar(r, texto(o, "x"), c, 0, w, ""); r.add(new Linha(null, 0, 0, 4, -1, "")); }
            }
        }
        rolar(g, r, x + 12, y, w, height - 17, cor);
    }
    private void rolar(GuiGraphicsExtractor g, List<Linha> r, int x, int y, int w, int base, int cor) {
        int total = 0; for (var l : r) total += l.altura;
        int visivel = Math.max(1, base - y); maxRola = Math.max(0, total - visivel); rola = Math.clamp(rola, 0, maxRola);
        g.enableScissor(x - 2, y, x + w + 8, base);
        float yy = y - rola;
        for (var l : r) {
            int ly = Math.round(yy); yy += l.altura;
            if (ly <= y - 20 || ly >= base) continue;
            int topo = Math.max(y, ly - 1), fundo = Math.min(base, ly + l.altura - 1);
            if (!l.ir.isEmpty() && fundo > topo) {
                if (mouseX >= x - 2 && mouseX < x + w && mouseY >= topo && mouseY < fundo) g.fill(x - 2, topo, x + w, fundo, 0x30ffffff);
                botoes.add(new Botao(x - 2, topo, w + 2, fundo - topo, " ", "", 0, () -> { som = "diario_no"; escolher(l.ir, true); }, null, false));
            }
            if (l.barra >= 0) {
                int blocos = w / 5, cheios = Math.round(blocos * l.barra); if (l.barra > 0) cheios = Math.max(1, cheios); if (l.barra < 1) cheios = Math.min(blocos - 1, cheios);
                for (int i = 0; i < blocos; i++) g.fill(x + i * 5, ly, x + i * 5 + 4, ly + 5, i < cheios ? i % 2 == 0 ? cor : 0xff000000 | misturar(cor & 0xffffff, 0, .2f) : 0xff12302f);
            }
            if (l.texto != null) g.text(font, l.texto, x + l.recuo, ly, l.cor, false);
        }
        g.disableScissor();
        if (maxRola > 0) {
            int h = Math.max(14, visivel * visivel / total), by = y + Math.round((visivel - h) * rola / maxRola);
            g.fill(x + w + 4, y, x + w + 6, base, 0x40ffffff); g.fill(x + w + 4, by, x + w + 6, by + h, CIANO);
        }
    }

    // ---- Comandos ------------------------------------------------------------

    private boolean naMoldura(double mx, double my) { return my < TOPO || my >= chao() || mx >= dir() || mx < esq(); }
    private No perto(double mx, double my) {
        No melhor = null; double d = Double.MAX_VALUE;
        for (var n : nos.values()) {
            double q = Math.hypot(telaX(n.x) - mx, telaY(n.y) - my);
            if (q < Math.max(5, n.raio() * zoom * 1.25) && q < d) { d = q; melhor = n; }
        }
        return melhor;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (int i = botoes.size() - 1; i >= 0; i--) if (botoes.get(i).sob(e.x(), e.y())) {
            var b = botoes.get(i); som = "toque"; if (b.segura) segurando = b.acao;
            b.acao.run(); Sons.tocar(som); return true;
        }
        if (miniL > 0 && e.x() >= miniX && e.x() < miniX + miniL && e.y() >= miniY && e.y() < miniY + miniA) { noMinimapa = true; irMini(e.x(), e.y()); return true; }
        if (zoomL > 0 && e.x() >= zoomX && e.x() < zoomX + zoomL && e.y() >= chao() + 10 && e.y() < height - 10) { noZoom = true; puxarZoom(e.x()); return true; }
        if (naMoldura(e.x(), e.y())) return true;
        arrastando = true; moveu = false; apertoX = e.x(); apertoY = e.y();
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double ax, double ay) {
        if (noMinimapa) { irMini(e.x(), e.y()); return true; }
        if (noZoom) { puxarZoom(e.x()); return true; }
        if (!arrastando) return false;
        if (!moveu && Math.hypot(e.x() - apertoX, e.y() - apertoY) < 3) return true;
        moveu = true; deslizando = false;
        camX = Math.clamp(camX - (float) ax / zoom, -limX, limX); camY = Math.clamp(camY - (float) ay / zoom, -limY, limY);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        segurando = null; noMinimapa = noZoom = false;
        if (!arrastando) return false;
        arrastando = false; var n = moveu ? null : perto(e.x(), e.y());
        if (n != null) { Sons.tocar(n.estado == BLOQUEADO ? "diario_trancado" : "diario_no"); escolher(n.id, false); }
        return true;
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy == 0) return false;
        if (mx >= dir() && painelL() > 0) { rola = Math.clamp(rola - (float) sy * 20, 0, maxRola); return true; }
        float antes = alvoZoom; alvoZoom = Math.clamp(alvoZoom * (float) Math.pow(1.18, sy), zoomMin(), ZOOM);
        // O ponto sob o mouse continua sob o mouse.
        float cx = (esq() + dir()) / 2f, cy = (TOPO + chao()) / 2f, bx = deslizando ? alvoX : camX, by = deslizando ? alvoY : camY;
        alvoX = Math.clamp(bx + (float) (mx - cx) * (1 / antes - 1 / alvoZoom), -limX, limX); alvoY = Math.clamp(by + (float) (my - cy) * (1 / antes - 1 / alvoZoom), -limY, limY);
        deslizando = true;
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); var o = minecraft.options;
        if (k == InputConstants.KEY_SPACE) { irEscolhido(); Sons.tocar("diario_no"); return true; }
        if (k == InputConstants.KEY_LEFT || o.keyLeft.matches(e)) { andar(-60, 0); return true; }
        if (k == InputConstants.KEY_RIGHT || o.keyRight.matches(e)) { andar(60, 0); return true; }
        if (k == InputConstants.KEY_UP || o.keyUp.matches(e)) { andar(0, -60); return true; }
        if (k == InputConstants.KEY_DOWN || o.keyDown.matches(e)) { andar(0, 60); return true; }
        if (k == InputConstants.KEY_EQUALS || k == InputConstants.KEY_ADD) { aproximar(1.2f); return true; }
        if (k == InputConstants.KEY_MINUS) { aproximar(1 / 1.2f); return true; }
        if (o.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
