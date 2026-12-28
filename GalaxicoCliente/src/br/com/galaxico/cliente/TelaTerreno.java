package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Tela do Marco de Colônia, com a mesma arte e paleta do mapa de missões. O servidor manda os dados e confere cada ação. */
public final class TelaTerreno extends Screen {
    private static final int CIANO = 0xff48dbf1, MENTA = 0xff78f5b1, OURO = 0xffffbe53, MARFIM = 0xfffff1d5, NEVOA = 0xffb9cdd3, APAGADO = 0xff7d8d94, PERIGO = 0xffff7d6b;
    private static final Map<String, String> PLANETAS = Map.of("naris", "Náris", "ferrum", "Ferrum", "viridia", "Virídia", "aurea", "Áurea",
        "pelagia", "Pelágia", "ignea", "Ígnea", "umbra", "Umbra", "aster", "Aster");
    private static Identifier arte(String n) { return Identifier.fromNamespaceAndPath("galaxico", "textures/mapa/" + n + ".png"); }

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "terreno"));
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
        ClientReceiveMessageEvents.GAME.register((texto, sobreposto) -> {
            if (!sobreposto && Minecraft.getInstance().gui.screen() instanceof TelaTerreno t) { t.aviso = texto; t.avisoAte = System.currentTimeMillis() + 5000; }
        });
    }

    private static void receber(byte[] bruto) {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            var j = JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(z.readNBytes(1 << 20)), StandardCharsets.UTF_8)).getAsJsonObject();
            var mc = Minecraft.getInstance();
            var tela = mc.gui.screen() instanceof TelaTerreno t ? t : null;
            // Uma atualização que chega depois de a pessoa fechar a tela não a reabre.
            if (tela == null) { if (!j.get("abrir").getAsBoolean()) return; tela = new TelaTerreno(); tela.ler(j); mc.gui.setScreen(tela); }
            else tela.ler(j);
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("A tela do terreno não pôde ser lida", e);
        }
    }

    private record Marco(int id, int nivel, String mundo, int x, int z, int pago, boolean parede, List<int[]> area,
        List<Pessoa> pessoas, int visita, boolean novo, boolean pvp, boolean pvpMuda, boolean hostis, boolean pacificos, boolean aberta, String nome, String saudacao, Map<String, Boolean> regras) { }
    /** pode = -1: bloqueado. */
    private record Pessoa(String nome, int pode) { }
    private static final String[] ABAS = {"terreno", "pessoas", "regras"}, ACOES = {"quebrar", "colocar", "baus", "portas", "bancadas", "animais"}, CARGOS = {"visitante", "morador", "construtor", "socio", "bloqueado"};
    private static final String[] GRUPOS = {"jogadores", "mobs", "ambiente"};
    private static final String[][] REGRAS = {{"pvp", "dano", "entrada"}, {"hostis", "entram", "pacificos", "mexem"}, {"fogo", "explosoes"}};
    private static final int[] PODE = {8, 60, 59, 63, -1}, COR_CARGO = {NEVOA, CIANO, OURO, MENTA, PERIGO};
    private record Botao(int x, int y, int w, int h, String nome, String icone, int cor, int tipo, Runnable acao) {
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private static final int COMUM = 0, CHEIO = 1, SELECIONADO = 2;

    private final List<Marco> marcos = new ArrayList<>();
    private final List<Botao> botoes = new ArrayList<>();
    /** Campos de texto: convite, nome do terreno e boas-vindas. */
    private final StringBuilder[] textos = {new StringBuilder(), new StringBuilder(), new StringBuilder()};
    private static final int[] LIMITE = {16, 28, 60};
    private int campo = -1, aba;
    private String pessoa = "*", dica;
    private int limite, total, custo, sel, rolaLista, rolaAmigos, listaX, listaL;
    private long soltarAte, avisoAte;
    private Component aviso;

    private TelaTerreno() { super(Component.translatable("galaxico.terreno.titulo")); }

    private void ler(JsonObject j) {
        int antes = marcos.isEmpty() ? -1 : atual().id;
        limite = j.get("limite").getAsInt(); total = j.get("total").getAsInt(); custo = j.get("custo").getAsInt();
        marcos.clear();
        for (var e : j.getAsJsonArray("marcos")) {
            var o = e.getAsJsonObject(); var a = o.getAsJsonArray("a"); var area = new ArrayList<int[]>();
            for (int i = 0; i + 1 < a.size(); i += 2) area.add(new int[]{a.get(i).getAsInt(), a.get(i + 1).getAsInt()});
            var amigos = new ArrayList<Pessoa>(); boolean novo = o.has("podem");
            for (int i = 0; i < o.getAsJsonArray("amigos").size(); i++) amigos.add(new Pessoa(o.getAsJsonArray("amigos").get(i).getAsString(), novo ? o.getAsJsonArray("podem").get(i).getAsInt() : 63));
            // Só aparecem as regras que o servidor conhece.
            var regras = new HashMap<String, Boolean>(); for (var gr : REGRAS) for (var k : gr) { String c = k.equals("entrada") ? "aberta" : k; if (o.has(c)) regras.put(k, o.get(c).getAsBoolean()); }
            marcos.add(new Marco(o.get("id").getAsInt(), o.get("nivel").getAsInt(), o.get("m").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(),
                o.get("pago").getAsInt(), o.get("parede").getAsBoolean(), area, amigos, novo ? o.get("visita").getAsInt() : 0, novo, liga(o, "pvp", false), liga(o, "pvpMuda", false),
                liga(o, "hostis", true), liga(o, "pacificos", true), liga(o, "aberta", true), novo ? o.get("titulo").getAsString() : "", novo ? o.get("saudacao").getAsString() : "", regras));
        }
        int quero = j.get("abrir").getAsBoolean() ? j.get("sel").getAsInt() : antes;
        sel = 0; for (int i = 0; i < marcos.size(); i++) if (marcos.get(i).id == quero) sel = i;
        if (antes != quero) soltarAte = 0;
        if (marcos.isEmpty() && minecraft != null) onClose();
    }
    private static boolean liga(JsonObject o, String k, boolean padrao) { return o.has(k) ? o.get(k).getAsBoolean() : padrao; }
    private Marco atual() { return marcos.get(Math.clamp(sel, 0, marcos.size() - 1)); }
    private void escolher(int i) { largar(); sel = Math.floorMod(i, marcos.size()); rolaAmigos = 0; soltarAte = 0; pessoa = "*"; }
    /** Pelo canal do mod: um comando por clique conta como spam e derruba quem clica rápido. */
    private void comando(String c) {
        if (minecraft.player == null) return;
        if (ClientPlayNetworking.canSend(Dados.TIPO)) ClientPlayNetworking.send(new Dados((atual().id + " " + c).getBytes(StandardCharsets.UTF_8)));
        else minecraft.player.connection.sendCommand("terreno marco " + atual().id + " " + c);
    }
    private static String t(String k, Object... a) { return I18n.get("galaxico.terreno." + k, a); }

    // ---- Desenho -------------------------------------------------------------

    /** Moldura em nove partes: os cantos não esticam. Mesma medida do mapa de missões. */
    private static void moldura(GuiGraphicsExtractor g, String nome, int x, int y, int w, int h, int c) {
        var t = arte(nome); int m = 48 - c * 2;
        int[] px = {x, x + c, x + w - c}, pw = {c, w - c * 2, c}, py = {y, y + c, y + h - c}, ph = {c, h - c * 2, c}, u = {0, c, 48 - c}, s = {c, m, c};
        for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) if (pw[i] > 0 && ph[k] > 0)
            g.blit(RenderPipelines.GUI_TEXTURED, t, px[i], py[k], u[i], u[k], pw[i], ph[k], s[i], s[k], 48, 48, -1);
    }
    private static void figura(GuiGraphicsExtractor g, String nome, int lado, int x, int y, int tam, int cor) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(tam / (float) lado, tam / (float) lado);
        g.blit(RenderPipelines.GUI_TEXTURED, arte(nome), 0, 0, 0f, 0f, lado, lado, lado, lado, cor); g.pose().popMatrix();
    }
    private String cabe(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - 6) + "…"; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        botoes.clear(); dica = null;
        g.fill(0, 0, width, height, 0xa005080f);
        if (marcos.isEmpty()) return;
        var m = atual();
        int w = Math.min(424, width - 8), h = Math.min(244, height - 8), x = (width - w) / 2, y = (height - h) / 2;
        moldura(g, "painel", x, y, w, h, 16);
        g.text(font, t("titulo"), x + 15, y + 12, MARFIM, true);
        g.text(font, cabe(t("total", total, limite), w - 150), x + 15, y + 23, CIANO, false);
        // Barra segmentada, como a da História no mapa.
        int bl = Math.min(100, w - 210), bx = x + w - 36 - bl;
        if (bl > 30) for (int i = 0; i * 5 < bl - 3; i++) g.fill(bx + i * 5, y + 15, bx + i * 5 + 4, y + 21, i * 5 * limite < total * (bl - 3) ? MENTA : 0xff123037);
        botoes.add(new Botao(x + w - 27, y + 10, 16, 16, "", "fechar", MARFIM, COMUM, this::onClose));
        g.fill(x + 10, y + 35, x + w - 10, y + 36, 0xff1c5b55);

        int topo = y + 42, base = y + h - 32, by = y + h - 28;
        lista(g, x + 10, topo, listaL = Math.clamp(w * 28 / 100, 84, 112), y + h - 13);
        int dx = listaX + listaL + 12, dl = x + w - 12 - dx, tl = (dl - 6) / 3;
        for (int i = 0; i < 3; i++) { int n = i; botoes.add(new Botao(dx + i * (tl + 3), topo, tl, 16, t("aba." + ABAS[i]), null, MARFIM, i == aba ? SELECIONADO : COMUM, () -> { largar(); aba = n; })); }
        topo += 23;
        if (aba == 0) terreno(g, m, dx, topo, dl, base, by);
        else {
            if (aba == 1) pessoas(g, m, dx, topo, dl, base, mx, my); else regras(g, m, dx, topo, dl, mx, my);
            if (dica != null) { var ls = font.split(Component.literal(dica), dl); for (int i = 0; i < Math.min(2, ls.size()); i++) g.text(font, ls.get(i), dx + 1, by - 1 + i * 10, NEVOA, false); }
            else if (marcos.size() > 1) botoes.add(new Botao(dx, by, dl, 17, t("copiar"), null, MENTA, COMUM, () -> { largar(); comando("copiar"); }));
        }

        for (var b : botoes) botao(g, b, b.sob(mx, my));
        if (aviso != null && System.currentTimeMillis() < avisoAte) {
            g.nextStratum();
            var ls = font.split(aviso, Math.min(300, width - 30)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = (width - l) / 2, alto = ls.size() * 10 + 15;
            // Abaixo do painel quando há espaço. Sem espaço, no rodapé: nunca em cima dos botões que a pessoa está usando.
            int ay = height - y - h >= alto + 4 ? y + h + 11 : aba == 0 ? y + h - 40 - ls.size() * 10 : y + h - 10 - ls.size() * 10;
            moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 15, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, -1, false);
        }
    }

    private void lista(GuiGraphicsExtractor g, int x, int y, int w, int base) {
        listaX = x; int cabem = Math.max(1, (base - y) / 26);
        rolaLista = Math.clamp(rolaLista, 0, Math.max(0, marcos.size() - cabem));
        for (int i = rolaLista; i < Math.min(marcos.size(), rolaLista + cabem); i++) {
            int n = i; botoes.add(new Botao(x, y + (i - rolaLista) * 26, w, 24, "#" + i, null, MARFIM, i == sel ? SELECIONADO : COMUM, () -> escolher(n)));
        }
        if (marcos.size() > cabem) barra(g, x + w + 3, y, cabem * 26 - 2, rolaLista, cabem, marcos.size());
    }
    private static void barra(GuiGraphicsExtractor g, int x, int y, int alto, int pula, int cabem, int todos) {
        int b = Math.max(8, alto * cabem / todos), p = y + (alto - b) * pula / (todos - cabem);
        g.fill(x, y, x + 2, y + alto, 0x40ffffff); g.fill(x, p, x + 2, p + b, CIANO);
    }

    /** Vista de cima, um quadrado por chunk: o marco escolhido, os outros da pessoa e onde ela está. */
    private void mapa(GuiGraphicsExtractor g, Marco m, int x, int y, int lado) {
        moldura(g, "caixa", x, y, lado, lado, 6);
        int cel = Math.max(4, (lado - 12) / 11), meio = 11 * cel, ox = x + (lado - meio) / 2, oy = y + (lado - meio) / 2;
        int x0 = 1 << 30, x1 = -x0, z0 = x0, z1 = -x0;
        for (var c : m.area) { x0 = Math.min(x0, c[0]); x1 = Math.max(x1, c[0]); z0 = Math.min(z0, c[1]); z1 = Math.max(z1, c[1]); }
        int cx = Math.floorDiv(x0 + x1, 2) - 5, cz = Math.floorDiv(z0 + z1, 2) - 5;
        g.enableScissor(ox, oy, ox + meio + 1, oy + meio + 1);
        for (int i = 0; i <= 11; i++) { g.fill(ox + i * cel, oy, ox + i * cel + 1, oy + meio + 1, 0xff10303a); g.fill(ox, oy + i * cel, ox + meio + 1, oy + i * cel + 1, 0xff10303a); }
        for (var o : marcos) if (o != m && o.mundo.equals(m.mundo)) for (var c : o.area) celula(g, ox + (c[0] - cx) * cel, oy + (c[1] - cz) * cel, cel, 0x5048dbf1, 0xff2a8fa3);
        for (var c : m.area) celula(g, ox + (c[0] - cx) * cel, oy + (c[1] - cz) * cel, cel, 0x9048d49a, MENTA);
        int px = ox + Math.floorDiv((m.x - cx * 16) * cel, 16), pz = oy + Math.floorDiv((m.z - cz * 16) * cel, 16);
        g.fill(px - 1, pz - 1, px + 3, pz + 3, 0xff06251d); g.fill(px, pz, px + 2, pz + 2, MARFIM);
        var p = minecraft.player;
        if (p != null && minecraft.level.dimension().identifier().getPath().equals("galaxico_" + m.mundo)) {
            int jx = ox + (int) Math.floor((p.getX() / 16 - cx) * cel), jz = oy + (int) Math.floor((p.getZ() / 16 - cz) * cel);
            g.fill(jx - 2, jz - 2, jx + 3, jz + 3, 0xff241603); g.fill(jx - 1, jz - 1, jx + 2, jz + 2, OURO);
        }
        g.disableScissor();
    }
    private static void celula(GuiGraphicsExtractor g, int x, int y, int l, int cor, int borda) {
        g.fill(x, y, x + l + 1, y + l + 1, cor);
        g.fill(x, y, x + l + 1, y + 1, borda); g.fill(x, y + l, x + l + 1, y + l + 1, borda); g.fill(x, y, x + 1, y + l + 1, borda); g.fill(x + l, y, x + l + 1, y + l + 1, borda);
    }

    private void terreno(GuiGraphicsExtractor g, Marco m, int x, int topo, int dl, int base, int by) {
        int mapa = Math.clamp(Math.min(base - topo - 1, dl * 52 / 100), 60, 132);
        mapa(g, m, x, topo, mapa);
        int tx = x + mapa + 9, tl = x + dl - tx, ly = topo + 1;
        for (var q : font.split(Component.literal(m.nome.isEmpty() ? t("marco", sel + 1) : m.nome), tl)) { g.text(font, q, tx, ly, OURO, false); ly += 10; if (ly > topo + 20) break; }
        ly += 3; int lado = (int) Math.round(Math.sqrt(m.area.size()));
        for (String s : new String[]{PLANETAS.getOrDefault(m.mundo, m.mundo), "X " + m.x + "  Z " + m.z, t(lado == 1 ? "abrange1" : "abrange", lado, lado)}) { g.text(font, cabe(s, tl), tx, ly, s.startsWith("X ") ? NEVOA : MARFIM, false); ly += 11; }
        ly += 5;
        // Resumo do que está valendo, para não precisar abrir as outras abas.
        if (m.novo) for (var s : new String[]{t(m.pvp ? "res.pvp" : "res.sempvp"), t(Boolean.FALSE.equals(m.regras.get("dano")) ? "res.semdano" : "res.dano"), t(m.aberta ? "res.aberta" : "res.fechada"), t(m.pessoas.size() == 1 ? "res.pessoa" : "res.pessoas", m.pessoas.size())}) {
            boolean alerta = m.pvp && s.equals(t("res.pvp")); g.fill(tx, ly + 2, tx + 4, ly + 6, alerta ? PERIGO : MENTA); g.text(font, cabe(s, tl - 8), tx + 8, ly, alerta ? PERIGO : NEVOA, false); ly += 11; }
        if (ly + 8 < base) for (var q : font.split(Component.literal(t(custo == 1 ? "custo1" : "custo", custo)), tl)) { if (ly + 8 > base) break; g.text(font, q, tx, ly + 4, APAGADO, false); ly += 10; }
        int bw = (dl - 6) / 2;
        botoes.add(new Botao(x, by, bw, 17, t(m.parede ? "esconder" : "mostrar"), null, MENTA, CHEIO, () -> { boolean abre = !m.parede; comando("area"); if (abre) onClose(); }));
        boolean confirma = System.currentTimeMillis() < soltarAte;
        botoes.add(new Botao(x + bw + 6, by, dl - bw - 6, 17, t(confirma ? "confirmar" : "soltar", m.pago), null, PERIGO, confirma ? SELECIONADO : COMUM, () -> {
            soltarAte = confirma ? 0 : System.currentTimeMillis() + 14000; comando("soltar"); }));
    }

    private static int cargo(int pode) { for (int i = 0; i < PODE.length; i++) if (PODE[i] == pode) return i; return -1; }

    /** À esquerda, quem está na lista; à direita, o cargo e as ações de quem foi escolhido. */
    private void pessoas(GuiGraphicsExtractor g, Marco m, int x, int y, int dl, int base, int mx, int my) {
        int w = dl * 40 / 100, px = x + w + 9, pl = x + dl - px;
        var ls = new ArrayList<Pessoa>(); ls.add(new Pessoa("*", m.visita)); ls.addAll(m.pessoas);
        var quem = ls.stream().filter(q -> q.nome.equalsIgnoreCase(pessoa)).findFirst().orElse(ls.getFirst());
        int cy = base - 17, cabem = Math.max(1, (cy - y - 2) / 15);
        rolaAmigos = Math.clamp(rolaAmigos, 0, Math.max(0, ls.size() - cabem));
        for (int i = rolaAmigos; i < Math.min(ls.size(), rolaAmigos + cabem); i++) {
            var q = ls.get(i); int c = cargo(q.pode), ly = y + (i - rolaAmigos) * 15; boolean todos = q.nome.equals("*");
            botoes.add(new Botao(x, ly, w, 14, "%" + (todos ? t("visitantes") : q.nome), null, todos ? CIANO : c < 0 ? MARFIM : COR_CARGO[c], q == quem ? SELECIONADO : COMUM, () -> { largar(); pessoa = q.nome; }));
        }
        if (ls.size() > cabem) barra(g, x + w + 2, y, cabem * 15 - 1, rolaAmigos, cabem, ls.size());
        campo(0, x, cy, w - 19, t("nome")); botoes.add(new Botao(x + w - 17, cy, 17, 16, "+", null, MENTA, COMUM, this::convidar));
        if (sobre(x, cy, w, 16, mx, my)) dica = t("dica.convidar");

        boolean todos = quem.nome.equals("*"); int c = cargo(quem.pode), ly = y, bw = (pl - 4) / 2;
        g.text(font, cabe(todos ? t("visitantes") : quem.nome, pl), px, ly, OURO, false); ly += 11;
        if (todos) { for (var q : font.split(Component.literal(t("visitantes.fala")), pl)) { g.text(font, q, px, ly, NEVOA, false); ly += 10; } ly += 4; }
        else if (m.novo) {
            for (int i = 0; i < 6; i++) {
                int n = i, bx = px + i % 2 * (bw + 4), yb = ly + i / 2 * 16;
                if (i < 5) { botoes.add(new Botao(bx, yb, bw, 15, t("cargo." + CARGOS[i]), null, COR_CARGO[i], i == c ? SELECIONADO : COMUM, () -> { largar(); comando("cargo " + quem.nome + " " + CARGOS[n]); }));
                    if (sobre(bx, yb, bw, 15, mx, my)) dica = t("cargo." + CARGOS[i] + ".fala"); }
                else botoes.add(new Botao(bx, yb, bw, 15, t("tirar"), null, PERIGO, COMUM, () -> { largar(); comando("remover " + quem.nome); pessoa = "*"; }));
            }
            ly += 52;
        } else { botoes.add(new Botao(px, ly, pl, 15, t("tirar"), null, PERIGO, COMUM, () -> comando("remover " + quem.nome))); return; }
        g.text(font, cabe(t(todos ? "podem" : c < 0 ? "ajustado" : "pode"), pl), px, ly, CIANO, false); ly += 11;
        for (int i = 0; i < 6; i++) {
            int n = i, bx = px + i % 2 * (bw + 4), yb = ly + i / 2 * 16; boolean on = quem.pode >= 0 && (quem.pode >> i & 1) != 0;
            botoes.add(new Botao(bx, yb, bw, 15, (on ? "!" : "?") + t("acao." + ACOES[i]), null, on ? MENTA : APAGADO, COMUM, () -> { largar(); comando("pode " + quem.nome + " " + ACOES[n]); }));
            if (sobre(bx, yb, bw, 15, mx, my)) dica = t("acao." + ACOES[i] + ".fala");
        }
    }
    private void regras(GuiGraphicsExtractor g, Marco m, int x, int y, int dl, int mx, int my) {
        boolean paz = !m.pvp && !m.hostis && Boolean.FALSE.equals(m.regras.get("entram")) && Boolean.FALSE.equals(m.regras.get("dano"));
        int ly = y, col = (dl - 6) / 2, dir = x + col + 6;
        if (m.regras.containsKey("dano")) {
            botoes.add(new Botao(x, ly, dl, 17, (paz ? "!" : "?") + t("regra.paz"), null, paz ? MENTA : NEVOA, paz ? SELECIONADO : COMUM, () -> { largar(); comando("regra paz"); }));
            if (sobre(x, ly, dl, 17, mx, my)) dica = t("regra.paz.fala");
            ly += 20;
        }
        // Jogadores e ambiente à esquerda, mobs à direita: tudo à vista, sem rolar.
        int fim = grupo(g, m, 0, x, ly, col, mx, my); fim = grupo(g, m, 2, x, fim + 2, col, mx, my);
        ly = Math.max(fim, grupo(g, m, 1, dir, ly, dl - col - 6, mx, my)) + 3;
        int nl = dl * 42 / 100;
        campo(1, x, ly, nl, t("titulo.vazio")); campo(2, x + nl + 4, ly, dl - nl - 4, t("saudacao.vazio"));
        if (sobre(x, ly, nl, 16, mx, my)) dica = t("titulo.fala"); else if (sobre(x + nl + 4, ly, dl - nl - 4, 16, mx, my)) dica = t("saudacao.fala");
    }
    private int grupo(GuiGraphicsExtractor g, Marco m, int gr, int x, int y, int w, int mx, int my) {
        if (Arrays.stream(REGRAS[gr]).noneMatch(m.regras::containsKey)) return y;
        g.text(font, t("grupo." + GRUPOS[gr]), x + 1, y, CIANO, false); y += 10;
        for (var k : REGRAS[gr]) {
            var v = m.regras.get(k); if (v == null) continue;
            boolean muda = k.equals("pvp") && m.pvpMuda, risco = k.equals("pvp") || k.equals("mexem") || gr == 2;
            botoes.add(new Botao(x, y, w, 15, (v ? "!" : "?") + t("regra." + k) + (muda ? " " + t("mudando") : ""), null, muda ? OURO : v ? risco ? PERIGO : MENTA : APAGADO, COMUM, () -> { largar(); comando("regra " + k); }));
            if (sobre(x, y, w, 15, mx, my)) dica = t("regra." + k + ".fala");
            y += 16;
        }
        return y;
    }
    private static boolean sobre(int x, int y, int w, int h, int mx, int my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void campo(int n, int x, int y, int w, String vazio) {
        boolean foco = campo == n; String s = foco || n == 0 ? textos[n].toString() : n == 1 ? atual().nome : atual().saudacao, m = s;
        if (foco) { if (System.currentTimeMillis() / 500 % 2 == 0) m += "_"; while (font.width(m) > w - 12 && m.length() > 1) m = m.substring(1); }
        boolean nada = s.isEmpty() && !foco;
        botoes.add(new Botao(x, y, w, 16, "@" + (nada ? vazio : m), null, nada ? APAGADO : MARFIM, foco ? SELECIONADO : COMUM, () -> focar(n)));
    }
    /** O jogo só entrega letras a quem pede: sem isto o campo ganha foco e nada é escrito. */
    private void teclado(boolean sim) { var t = minecraft.textInputManager(); if (sim) t.startTextInput(this); else t.stopTextInput(this); }
    private void solta() { if (campo >= 0) { campo = -1; teclado(false); } }
    @Override public void removed() { solta(); super.removed(); }
    private void focar(int n) { if (campo == n) return; largar(); campo = n; teclado(true); if (n > 0) { textos[n].setLength(0); textos[n].append(n == 1 ? atual().nome : atual().saudacao); } }
    /** Sair de um campo já grava o que foi escrito. */
    private void largar() {
        int n = campo; solta(); if (n < 1 || marcos.isEmpty()) return;
        String s = textos[n].toString().strip(); if (!s.equals(n == 1 ? atual().nome : atual().saudacao)) comando((n == 1 ? "nome " : "boasvindas ") + s);
    }
    private void convidar() {
        if (textos[0].isEmpty()) { focar(0); return; }
        pessoa = textos[0].toString(); comando("convidar " + pessoa); textos[0].setLength(0); solta(); rolaAmigos = 999;
    }

    private void botao(GuiGraphicsExtractor g, Botao b, boolean sob) {
        moldura(g, b.tipo == CHEIO ? sob ? "botao_cheio_sob" : "botao_cheio" : b.tipo == SELECIONADO ? "botao_sel" : sob ? "botao_sob" : "botao", b.x, b.y, b.w, b.h, 5);
        if (b.icone != null) { figura(g, b.icone, 8, b.x + (b.w - 8) / 2, b.y + (b.h - 8) / 2, 8, sob ? -1 : b.cor); return; }
        if (b.nome.startsWith("#")) {
            var m = marcos.get(Integer.parseInt(b.nome.substring(1)));
            if (PLANETAS.containsKey(m.mundo)) figura(g, m.mundo, 96, b.x + 1, b.y + 1, 22, -1);
            g.text(font, cabe(m.nome.isEmpty() ? t("marco", Integer.parseInt(b.nome.substring(1)) + 1) : m.nome, b.w - 30), b.x + 25, b.y + 4, b.tipo == SELECIONADO ? OURO : MARFIM, false);
            g.text(font, cabe(m.x + ", " + m.z, b.w - 30), b.x + 25, b.y + 13, NEVOA, false);
            return;
        }
        if (b.nome.startsWith("!") || b.nome.startsWith("?")) { // chave liga e desliga
            boolean on = b.nome.startsWith("!"); int cx = b.x + 4, cy = b.y + (b.h - 7) / 2;
            g.fill(cx, cy, cx + 13, cy + 7, on ? 0xff000000 | (b.cor & 0xfefefe) >> 1 : 0xff18262c); g.fill(on ? cx + 7 : cx + 1, cy + 1, on ? cx + 12 : cx + 6, cy + 6, b.cor);
            g.text(font, cabe(b.nome.substring(1), b.w - 21), b.x + 19, b.y + (b.h - 7) / 2, sob ? -1 : on ? MARFIM : NEVOA, false); return;
        }
        boolean campo = b.nome.startsWith("@") || b.nome.startsWith("%"); String s = cabe(campo ? b.nome.substring(1) : b.nome, b.w - 8);
        g.text(font, s, campo ? b.x + 5 : b.x + (b.w - font.width(s)) / 2, b.y + (b.h - 7) / 2, b.tipo == CHEIO ? 0xff06251d : sob ? -1 : b.cor, false);
    }

    // ---- Comandos ------------------------------------------------------------

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        int antes = campo;
        for (int i = botoes.size() - 1; i >= 0; i--) if (botoes.get(i).sob(e.x(), e.y())) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
            botoes.get(i).acao.run(); return true;
        }
        if (antes >= 0) largar();
        return true;
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int d = sy > 0 ? -1 : 1;
        if (mx < listaX + listaL + 8) rolaLista += d; else rolaAmigos += d;
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (campo < 0) return false;
        String c = e.codepointAsString();
        if (textos[campo].length() + c.length() <= LIMITE[campo] && (campo == 0 ? c.matches("[A-Za-z0-9_.]") : !c.equals("§") && !Character.isISOControl(c.codePointAt(0)))) textos[campo].append(c);
        return true;
    }
    @Override public void onClose() { largar(); super.onClose(); }
    @Override public boolean keyPressed(KeyEvent e) {
        if (campo >= 0) {
            if (e.key() == InputConstants.KEY_BACKSPACE) { var s = textos[campo]; if (!s.isEmpty()) s.setLength(s.offsetByCodePoints(s.length(), -1)); return true; }
            if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) { if (campo == 0) convidar(); else largar(); return true; }
            if (e.key() == InputConstants.KEY_ESCAPE) { solta(); return true; }
            return true;
        }
        if (e.key() == InputConstants.KEY_TAB) { largar(); aba = (aba + 1) % 3; return true; }
        if (!marcos.isEmpty() && (e.key() == InputConstants.KEY_LEFT || e.key() == InputConstants.KEY_UP)) { escolher(sel - 1); return true; }
        if (!marcos.isEmpty() && (e.key() == InputConstants.KEY_RIGHT || e.key() == InputConstants.KEY_DOWN)) { escolher(sel + 1); return true; }
        if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
    @Override public boolean isPauseScreen() { return false; }
}
