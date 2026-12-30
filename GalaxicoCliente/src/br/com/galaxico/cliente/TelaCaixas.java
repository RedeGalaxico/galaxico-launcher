package br.com.galaxico.cliente;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** As cápsulas do servidor. O sorteio já chega feito e gravado; a animação só mostra o resultado, e pular não muda nada. */
public final class TelaCaixas extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "caixas"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }
    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> {
            try {
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaCaixas x ? x : null;
                switch (j.get("t").getAsString()) {
                    case "lista" -> { if (t != null) t.ler(j); else if (j.has("abre")) mc.gui.setScreen(new TelaCaixas(j)); }
                    case "abriu" -> { if (t != null) t.abriu(j); }
                    case "aviso" -> { if (t != null) t.avisar(j.get("x").getAsString(), j.get("ok").getAsBoolean()); }
                    default -> { }
                }
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("As cápsulas não puderam ser lidas", e); }
        });
    }
    private static boolean enviar(String s) {
        if (!ClientPlayNetworking.canSend(Dados.TIPO)) return false;
        ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); return true;
    }

    /** extra: a chance, a missão que libera ou, no resultado, o aviso de que ficou guardado. */
    private record Premio(String nome, String icone, String extra, boolean travado) { }
    private record Caminho(String texto, boolean feito) { }
    private static final class Capsula { String id, nome, icone; int cor, chaves; boolean perto; final List<Premio> premios = new ArrayList<>(); final List<Caminho> como = new ArrayList<>(); }

    /** Provisórios até a gravação dos sons de sons.md: caixa_abre_<cápsula> e caixa_premio_<cápsula>. */
    private static final Map<String, String> ABRE = Map.of("comum", "caixa_abre_comum", "rara", "caixa_abre_rara", "epica", "caixa_abre_epica"), PREMIO = Map.of("comum", "caixa_premio_comum", "rara", "caixa_premio_rara", "epica", "caixa_premio_epica");
    private static final long GIRO = 1700, CADA = 230;
    private static final int PASSO = 26, FITA = 34;
    private final List<Capsula> capsulas = new ArrayList<>();
    private final Rolagem esquerda = new Rolagem(), direita = new Rolagem();
    private String sel = "comum", planeta = "", aviso = "", doResultado = "";
    private int guardados, maximo = 10, avisoCor, ultimo; private long avisoAte, esperaAte, inicio;
    private boolean caminhos;
    /** Vazio quando não há resultado na tela. */
    private List<Premio> saiu = List.of(); private boolean parou;
    /** Uma fita por prêmio. Todas rolam juntas e param uma depois da outra. */
    private final List<List<Premio>> fitas = new ArrayList<>(); private int paradas;

    private TelaCaixas(JsonObject j) { super(Component.literal("Cápsulas")); ler(j); }

    private void ler(JsonObject j) {
        capsulas.clear(); planeta = j.get("pl").getAsString(); guardados = j.get("gu").getAsInt(); maximo = j.get("max").getAsInt();
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); var c = new Capsula(); c.id = o.get("i").getAsString(); c.nome = o.get("n").getAsString(); c.icone = o.get("ic").getAsString(); c.cor = 0xff000000 | o.get("c").getAsInt(); c.chaves = o.get("k").getAsInt(); c.perto = o.get("perto").getAsBoolean();
            for (var x : o.getAsJsonArray("l")) { var q = x.getAsJsonObject(); c.premios.add(new Premio(q.get("n").getAsString(), q.get("i").getAsString(), q.get("p").getAsString(), false)); }
            for (var x : o.getAsJsonArray("tr")) { var q = x.getAsJsonObject(); c.premios.add(new Premio(q.get("n").getAsString(), q.get("i").getAsString(), q.get("m").getAsString(), true)); }
            for (var x : o.getAsJsonArray("como")) { var q = x.getAsJsonObject(); c.como.add(new Caminho(q.get("x").getAsString(), q.get("ok").getAsBoolean())); }
            capsulas.add(c);
        }
        if (j.has("abre")) { busca.setLength(0); caminhos = false; saiu = List.of(); direita.zerar(); if (j.has("foco")) sel = j.get("foco").getAsString(); else capsulas.stream().filter(c -> c.chaves > 0).findFirst().ifPresent(c -> sel = c.id); }
    }
    private void abriu(JsonObject j) {
        esperaAte = 0; avisoAte = 0; doResultado = j.get("c").getAsString(); var l = new ArrayList<Premio>();
        for (var e : j.getAsJsonArray("l")) { var o = e.getAsJsonObject(); l.add(new Premio(o.get("n").getAsString(), o.get("i").getAsString(), o.get("g").getAsBoolean() ? "Guardado: falta espaço" : "", false)); }
        saiu = l; parou = false; ultimo = -1; paradas = 0; inicio = System.currentTimeMillis(); direita.zerar(); fitas.clear(); Sons.tocar(ABRE.getOrDefault(doResultado, "abre"));
        var c = achar(doResultado); var livres = c == null ? l : c.premios.stream().filter(p -> !p.travado).toList(); var possiveis = livres.isEmpty() ? l : livres; var r = new Random();
        for (var p : l) { var fita = new ArrayList<Premio>(); for (int i = 0; i < FITA + 12; i++) fita.add(i == FITA ? p : possiveis.get(r.nextInt(possiveis.size()))); fitas.add(fita); }
    }
    private Capsula achar(String id) { for (var c : capsulas) if (c.id.equals(id)) return c; return null; }
    private long duracao() { return saiu.size() == 1 ? GIRO : GIRO + CADA * (saiu.size() - 1) + 450; }
    private boolean girando() { return !saiu.isEmpty() && !parou; }
    private void parar() { if (parou) return; parou = true; Sons.tocar(PREMIO.getOrDefault(doResultado, "conclui")); }
    private void avisar(String x, boolean ok) { esperaAte = 0; aviso = x; avisoCor = ok ? MENTA : PERIGO; avisoAte = System.currentTimeMillis() + 5000; Sons.tocar(ok ? "conclui" : "negado"); }
    /** Se a resposta se perder, os botões voltam depois de três segundos. */
    private boolean esperando() { return System.currentTimeMillis() < esperaAte; }
    private String impede(Capsula c) { return c.chaves == 0 ? "Você não tem chaves desta cápsula." : !c.perto ? "Chegue perto da cápsula, no spawn de um planeta." : ""; }
    private void agir(Capsula c, int n) {
        if (c == null || esperando()) return; String i = impede(c);
        if (!i.isEmpty()) { avisar(i, false); return; }
        if (enviar("abrir " + c.id + " " + Math.clamp(n, 1, Math.min(maximo, c.chaves)))) esperaAte = System.currentTimeMillis() + 3000;
    }
    private void escolher(String id) { if (id.equals(sel) && saiu.isEmpty()) return; sel = id; voltar(); }
    private void voltar() { saiu = List.of(); direita.zerar(); }
    private void trocarAba(boolean c) { caminhos = c; direita.zerar(); }

    @Override void digitou() { if (saiu.isEmpty()) { caminhos = false; direita.zerar(); } }
    @Override String vazio() { return "Buscar prêmio"; }
    @Override public void removed() { enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        if (guardados == 0) return dir;
        String v = pw >= 360 ? "Retirar guardados: " + guardados : "Guardados " + guardados; int w = Math.min(font.width(v) + 14, pw / 3);
        botao(g, dir - w, py + 9, w, 17, v, COMUM, OURO, girando() ? null : () -> enviar("guardados"));
        if (sob(dir - w, py + 9, w, 17)) dica = "Prêmios guardados\nLibere espaço no inventário e clique para retirar.";
        return dir - w - 5;
    }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11, le = Math.clamp(pw * 32 / 100, 100, 170), xd = x + le + 5, ld = pw - 20 - le - 5;
        coluna(g, esquerda, x, y, le, h, ini -> cartoes(g, x, ini, le - 4)); var c = achar(sel);
        if (c == null) return;
        if (!saiu.isEmpty()) { MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6); resultado(g, xd + 9, y + 8, ld - 18, h - 15); }
        else {
            int m = (ld - 2) / 2;
            botao(g, xd, y, m, 18, "Prêmios", caminhos ? COMUM : SELECIONADO, caminhos ? NEVOA : OURO, () -> trocarAba(false)); botao(g, xd + m + 2, y, ld - m - 2, 18, "Como conseguir", caminhos ? SELECIONADO : COMUM, caminhos ? OURO : NEVOA, () -> trocarAba(true));
            MapaMissoes.moldura(g, "caixa", xd, y + 21, ld, h - 21, 6); ficha(g, c, xd + 9, y + 29, ld - 18, h - 36);
        }
        if (System.currentTimeMillis() < avisoAte) {
            g.nextStratum(); var ls = font.split(Component.literal(aviso), Math.min(260, pw - 40)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = px + (pw - l) / 2, ay = py + TOPO + 9; MapaMissoes.moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 14, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, avisoCor, false);
        }
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        for (var c : capsulas) {
            boolean s = c.id.equals(sel), e = sob(x, y, w, 36); MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 36, 5);
            if (c.chaves > 0) MapaMissoes.sprite(g, MapaMissoes.BRILHO, x + 16, y + 18, 15, MapaMissoes.alfa(c.cor, .45f));
            g.item(figura(c.icone), x + 8, y + 10); escrever(g, font.width(c.nome) <= w - 35 ? c.nome : c.nome.replace("Cápsula ", "").replace("é", "É").replace("comum", "Comum").replace("rara", "Rara"), x + 30, y + 8, w - 35, c.cor);
            escrever(g, c.chaves == 0 ? "Sem chaves" : c.chaves == 1 ? "1 chave" : c.chaves + " chaves", x + 46, y + 20, w - 51, c.chaves > 0 ? MARFIM : APAGADO);
            g.item(figura("galaxico_capsulas:chave_" + c.id), x + 28, y + 16);
            if (!girando()) zona(x, y, w, 36, () -> escolher(c.id)); y += 38;
        }
        return texto(g, "Prêmios de " + planeta + ". Eles mudam conforme o planeta em que você está.", x + 3, y + 4, w - 6, NEVOA) + 2;
    }
    private void ficha(GuiGraphicsExtractor g, Capsula c, int x, int y, int w, int h) {
        int base = y + h - 20; String q = normal(busca.toString());
        coluna(g, direita, x, y, w + 4, base - y - 3, ini -> {
            int ly = ini;
            if (caminhos) {
                ly = texto(g, "Cada marco vale uma vez, e a chave chega sozinha. Os contratos recomeçam toda segunda-feira.", x, ly, w, MARFIM) + 4;
                for (var p : c.como) { g.fill(x, ly + 2, x + 4, ly + 6, p.feito ? MENTA : 0xff28585a); ly = texto(g, p.texto, x + 9, ly, w - 9, p.feito ? MENTA : NEVOA) + 3; }
                return ly;
            }
            boolean achou = false, titulo = false;
            for (var p : c.premios) {
                if (!q.isEmpty() && nota(normal(p.nome), normal(p.nome), q) < 0) continue; achou = true;
                if (p.travado && !titulo) { titulo = true; ly = texto(g, "AINDA NÃO SAEM PARA VOCÊ", x, ly + 4, w, CIANO) + 2; }
                ly = linha(g, p, x, ly, w);
            }
            return achou ? ly : texto(g, "Nada encontrado.", x, ly, w, NEVOA);
        });
        botoes(g, c, x, base, w, "Abrir");
    }
    private int linha(GuiGraphicsExtractor g, Premio p, int x, int y, int w) {
        g.item(figura(p.icone), x, y);
        if (p.travado) { g.fill(x, y, x + 16, y + 16, 0xa005080f); escrever(g, p.nome, x + 21, y, w - 23, APAGADO); int f = texto(g, p.extra, x + 21, y + 10, w - 23, APAGADO); return Math.max(y + 19, f + 3); }
        int e = font.width(p.extra); escrever(g, p.nome, x + 21, y + 4, w - 27 - e, MARFIM); g.text(font, p.extra, x + w - 3 - e, y + 4, OURO, false);
        if (font.width(p.nome) > w - 27 - e && sob(x, y, w, 18)) dica = p.nome; return y + 19;
    }
    private void botoes(GuiGraphicsExtractor g, Capsula c, int x, int y, int w, String verbo) {
        String i = impede(c); boolean pode = i.isEmpty() && !esperando(); int n = Math.min(maximo, c.chaves);
        int m = n > 1 ? (w - 3) / 2 : w;
        botao(g, x, y, m, 19, esperando() ? "Aguarde" : n > 1 ? "Abrir 1" : verbo, CHEIO, MENTA, pode ? () -> agir(c, 1) : null);
        if (n > 1) botao(g, x + m + 3, y, w - m - 3, 19, "Abrir " + n, COMUM, MENTA, pode ? () -> agir(c, n) : null);
        if (!i.isEmpty() && sob(x, y, w, 19)) dica = i;
    }

    // ---- Resultado ----------------------------------------------------------------

    private void resultado(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        long t = System.currentTimeMillis() - inicio; if (!parou && t >= duracao()) parar();
        var c = achar(doResultado); if (c == null) return; int base = y + h - 20;
        g.item(figura(c.icone), x, y); escrever(g, c.nome, x + 21, y + 4, w - 21, c.cor); g.fill(x, y + 20, x + w, y + 21, 0xff1c5b55);
        if (saiu.size() == 1) unico(g, x, y + 26, w, base - y - 30, t, c);
        else if (!parou) varias(g, x, y + 25, w, base - y - 28, t, c);
        else coluna(g, direita, x, y + 26, w + 4, base - y - 30, ini -> { int ly = ini; for (var p : saiu) ly = ganho(g, p, x, ly, w); return ly; });
        if (!parou) { botao(g, x, base, w, 19, "Pular", COMUM, MARFIM, this::parar); return; }
        if (c.chaves == 0) { botao(g, x, base, w, 19, "Voltar", CHEIO, MENTA, this::voltar); return; }
        int m = Math.min(70, w / 3); botao(g, x, base, m, 19, "Voltar", COMUM, MARFIM, this::voltar); botoes(g, c, x + m + 3, base, w - m - 3, "Abrir outra");
    }
    /** Posição da fita: corre e freia até o prêmio. */
    private static float volta(long t, long giro) { float a = 1 - Math.clamp(t / (giro - 250f), 0, 1); return FITA * (1 - a * a * a); }
    private void rolar(GuiGraphicsExtractor g, List<Premio> fita, int x, int cy, int w, int meia, float pos) {
        int cx = x + w / 2, meio = Math.round(pos), lados = w / PASSO / 2 + 2;
        g.fill(x, cy - meia, x + w, cy + meia, 0xff07141b); g.enableScissor(x, cy - meia, x + w, cy + meia);
        for (int i = Math.max(0, meio - lados); i < Math.min(fita.size(), meio + lados + 1); i++) g.item(figura(fita.get(i).icone), Math.round(cx - 8 + (i - pos) * PASSO), cy - 8);
        g.disableScissor();
    }
    private void varias(GuiGraphicsExtractor g, int x, int y, int w, int h, long t, Capsula c) {
        int n = fitas.size(), cols = n > 5 || h / n < 20 ? 2 : 1, linhas = Math.ceilDiv(n, cols), alto = Math.min(34, h / linhas), lw = (w - 4 * (cols - 1)) / cols, prontas = 0; float primeira = -1;
        int meia = Math.clamp((alto - 4) / 2, 8, 14); y += (h - alto * linhas) / 2;
        for (int i = 0; i < n; i++) {
            long giro = GIRO + CADA * i; int lx = x + i % cols * (lw + 4), cy = y + i / cols * alto + alto / 2, cx = lx + lw / 2; var p = saiu.get(i);
            if (t >= giro) {
                prontas++; float brilho = Math.clamp(1 - (t - giro) / 600f, .15f, 1); g.fill(lx, cy - meia, lx + lw, cy + meia, 0xff0b2229); g.fill(lx, cy - meia, lx + 2, cy + meia, c.cor);
                MapaMissoes.sprite(g, MapaMissoes.BRILHO, lx + 15, cy, 13, MapaMissoes.alfa(c.cor, brilho)); g.item(figura(p.icone), lx + 7, cy - 8); escrever(g, p.nome, lx + 28, cy - 4, lw - 31, MARFIM); continue;
            }
            float pos = volta(t, giro); if (primeira < 0) primeira = pos; rolar(g, fitas.get(i), lx, cy, lw, meia, pos);
            g.fill(cx - 11, cy - meia, cx + 11, cy - meia + 1, c.cor); g.fill(cx - 11, cy + meia - 1, cx + 11, cy + meia, c.cor);
        }
        int meio = Math.round(primeira);
        if (prontas > paradas) { paradas = prontas; Sons.foco(); } else if (paradas == 0 && meio != ultimo) { ultimo = meio; Sons.foco(); }
    }
    private int ganho(GuiGraphicsExtractor g, Premio p, int x, int y, int w) {
        g.item(figura(p.icone), x, y); boolean s = !p.extra.isEmpty(); escrever(g, p.nome, x + 21, y + (s ? 0 : 4), w - 23, MARFIM); if (s) escrever(g, p.extra, x + 21, y + 9, w - 23, OURO); return y + 19;
    }
    private void unico(GuiGraphicsExtractor g, int x, int y, int w, int h, long t, Capsula c) {
        int cy = y + Math.max(14, Math.min(h / 2 - 12, 48)), cx = x + w / 2; var p = saiu.getFirst();
        if (!parou) {
            float pos = volta(t, GIRO); int meio = Math.round(pos);
            if (meio != ultimo) { ultimo = meio; Sons.foco(); }
            rolar(g, fitas.getFirst(), x, cy, w, 14, pos); g.fill(cx - 13, cy - 16, cx + 13, cy - 14, c.cor); g.fill(cx - 13, cy + 14, cx + 13, cy + 16, c.cor); return;
        }
        MapaMissoes.sprite(g, MapaMissoes.BRILHO, cx, cy, 26, MapaMissoes.alfa(c.cor, .6f)); g.item(figura(p.icone), cx - 8, cy - 8); int ly = cy + 20;
        for (var l : font.split(Component.literal(p.nome), w)) { g.text(font, l, cx - font.width(l) / 2, ly, MARFIM, false); ly += 10; }
        if (!p.extra.isEmpty()) for (var l : font.split(Component.literal(p.extra), w)) { g.text(font, l, cx - font.width(l) / 2, ly + 2, OURO, false); ly += 10; }
    }

    // ---- Comandos -----------------------------------------------------------------

    /** Durante a animação, qualquer clique dentro do painel pula. */
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (girando() && e.button() == InputConstants.MOUSE_BUTTON_LEFT && e.y() > py + TOPO) { parar(); return true; }
        return super.mouseClicked(e, duplo);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); boolean enter = k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER;
        if (girando()) { if (enter || k == InputConstants.KEY_SPACE || k == InputConstants.KEY_ESCAPE) parar(); return true; }
        if (k == InputConstants.KEY_ESCAPE && (!saiu.isEmpty() || caminhos)) { if (!saiu.isEmpty()) voltar(); else trocarAba(false); Sons.tocar("toque"); return true; }
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) && !capsulas.isEmpty()) {
            int i = 0; for (int n = 0; n < capsulas.size(); n++) if (capsulas.get(n).id.equals(sel)) i = n;
            i = Math.floorMod(i + (k == InputConstants.KEY_DOWN ? 1 : -1), capsulas.size()); escolher(capsulas.get(i).id); mostrar(esquerda, i * 38, 36); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_TAB) { if (saiu.isEmpty()) { trocarAba(!caminhos); Sons.tocar("aba"); } return true; }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { direita.alvo = Math.clamp(direita.alvo + (k == InputConstants.KEY_PAGEDOWN ? 60 : -60), 0, direita.max); return true; }
        if (enter) { Sons.tocar("toque"); var c = achar(saiu.isEmpty() ? sel : doResultado); if (!saiu.isEmpty() && c != null && c.chaves == 0) voltar(); else agir(c, e.hasShiftDown() ? maximo : 1); return true; }
        return super.keyPressed(e);
    }
}
