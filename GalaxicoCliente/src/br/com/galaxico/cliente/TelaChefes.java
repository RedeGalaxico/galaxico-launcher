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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Os chefes de cada planeta. O servidor manda só o que o jogador pode saber e confere cada pedido de luta ou de prêmio. */
public final class TelaChefes extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "chefes"));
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
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaChefes x ? x : null;
                switch (j.get("t").getAsString()) {
                    case "lista" -> { if (t != null) t.ler(j); else if (j.has("abre")) mc.gui.setScreen(new TelaChefes(j)); }
                    case "aviso" -> { if (t != null) t.avisar(j.get("x").getAsString(), j.get("ok").getAsBoolean()); }
                    case "fecha" -> { if (t != null) t.onClose(); }
                    default -> { }
                }
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("Os chefes não puderam ser lidos", e); }
        });
    }
    private static boolean enviar(String s) {
        if (!ClientPlayNetworking.canSend(Dados.TIPO)) return false;
        ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); return true;
    }

    private record Premio(String nome, String icone, boolean registro) { }
    private record Grupo(String raridade, String chance, List<Premio> itens) { }
    private record Pedido(String texto, boolean feito) { }
    private static final class Chefe {
        String id, nome, planeta, planetaNome, impede, impedeSemLuta, onde, dificuldade, semana, lugar, busca; int estado, nivel, vida, vitorias; boolean desafia, semLuta, venceu, presente; long volta;
        List<String> grupo = List.of(); List<Premio> primeira = List.of(), semanal = List.of(), esperando = List.of(); final List<Grupo> drops = new ArrayList<>(); final List<Pedido> pede = new ArrayList<>();
        int cor() { return 0xff000000 | MapaMissoes.CORES.getOrDefault(planeta, 0xfff1d5); }
    }
    private static final int LARGO = 256, ALTO = 160, MINI = 48;
    private static final Map<String, Boolean> RETRATOS = new HashMap<>();
    private final List<Chefe> chefes = new ArrayList<>();
    private final Map<String, Integer> alturas = new HashMap<>();
    private List<Chefe> lista = List.of();
    private final Rolagem esquerda = new Rolagem(), direita = new Rolagem();
    private String sel = "", aviso = "", dia = "", fora = "", confirmando = "", jogadores = "1";
    private int avisoCor; private long avisoAte, esperaAte, vira;

    private TelaChefes(JsonObject j) { super(Component.literal("Chefes")); ler(j); }

    private void ler(JsonObject j) {
        long agora = System.currentTimeMillis(); chefes.clear(); vira = agora + j.get("vira").getAsLong(); dia = s(j, "dia"); fora = s(j, "fora");
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); var c = new Chefe(); chefes.add(c);
            c.id = s(o, "i"); c.nome = s(o, "n"); c.planeta = s(o, "p"); c.planetaNome = s(o, "pn"); c.impede = s(o, "nao"); c.impedeSemLuta = s(o, "nsl"); c.onde = s(o, "onde"); c.dificuldade = s(o, "dn"); c.semana = s(o, "s"); c.lugar = s(o, "xyz");
            c.estado = n(o, "e"); c.nivel = n(o, "d"); c.vida = n(o, "vida"); c.vitorias = n(o, "vz"); c.desafia = b(o, "de"); c.semLuta = b(o, "sl"); c.venceu = b(o, "v"); c.presente = b(o, "pres"); c.volta = o.has("prox") ? agora + o.get("prox").getAsLong() : 0;
            c.primeira = premios(o, "p1"); c.semanal = premios(o, "ps"); c.esperando = premios(o, "esp");
            if (o.has("grupo")) { var g = new ArrayList<String>(); for (var x : o.getAsJsonArray("grupo")) g.add(x.getAsString()); c.grupo = g; }
            if (o.has("req")) for (var x : o.getAsJsonArray("req")) c.pede.add(new Pedido(s(x.getAsJsonObject(), "x"), b(x.getAsJsonObject(), "ok")));
            if (o.has("drops")) for (var x : o.getAsJsonArray("drops")) c.drops.add(new Grupo(s(x.getAsJsonObject(), "r"), s(x.getAsJsonObject(), "c"), premios(x.getAsJsonObject(), "l")));
            c.busca = normal(c.nome + " " + c.planetaNome);
        }
        if (j.has("abre")) {
            busca.setLength(0); confirmando = ""; direita.zerar(); String daqui = Minecraft.getInstance().level == null ? "" : Minecraft.getInstance().level.dimension().identifier().getPath().replace("galaxico_", "");
            sel = j.has("foco") ? s(j, "foco") : chefes.stream().filter(c -> c.planeta.equals(daqui)).findFirst().or(() -> chefes.stream().findFirst()).map(c -> c.id).orElse("");
        }
        filtrar();
        // A situação mudou enquanto a pergunta estava na tela: volta para os detalhes.
        var c = atual(); if (!confirmando.isEmpty() && (c == null || !(confirmando.equals("desafiar") ? c.impede : c.impedeSemLuta).isEmpty())) confirmando = "";
    }
    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private static int n(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsInt() : 0; }
    private static boolean b(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }
    private static List<Premio> premios(JsonObject o, String k) { var r = new ArrayList<Premio>(); if (o.has(k)) for (var e : o.getAsJsonArray(k)) { var x = e.getAsJsonObject(); r.add(new Premio(s(x, "n"), s(x, "ic"), b(x, "r"))); } return r; }
    private Chefe atual() { for (var c : chefes) if (c.id.equals(sel)) return c; return null; }

    private void filtrar() {
        String q = normal(busca.toString());
        lista = q.isEmpty() ? List.copyOf(chefes) : chefes.stream().filter(c -> nota(normal(c.nome), c.busca, q) >= 0).toList();
        if (lista.isEmpty() && !q.isEmpty()) lista = chefes.stream().filter(c -> quase(c.busca, q)).toList();
        if (!lista.isEmpty() && lista.stream().noneMatch(c -> c.id.equals(sel))) escolher(lista.getFirst());
    }
    private void escolher(Chefe c) { if (c.id.equals(sel)) return; sel = c.id; confirmando = ""; direita.zerar(); }
    private void avisar(String x, boolean ok) { esperaAte = 0; aviso = x; avisoCor = ok ? MENTA : PERIGO; avisoAte = System.currentTimeMillis() + 5000; Sons.tocar(ok ? "conclui" : "negado"); }
    /** Se a resposta se perder, o botão volta depois de três segundos. */
    private boolean esperando() { return System.currentTimeMillis() < esperaAte; }
    private void pedir(String s) { if (!esperando() && enviar(s)) esperaAte = System.currentTimeMillis() + 3000; }
    private void perguntar(Chefe c, String acao) {
        String nao = acao.equals("desafiar") ? c.impede : c.impedeSemLuta; if (!nao.isEmpty()) { avisar(nao, false); return; }
        confirmando = acao; if (!c.grupo.contains(jogadores)) jogadores = c.grupo.isEmpty() ? "1" : c.grupo.getFirst(); direita.zerar();
    }
    private void confirmar(Chefe c) { pedir(confirmando + " " + c.id + (confirmando.equals("desafiar") ? " " + jogadores : "")); }

    static String tempo(long ms) {
        long m = Math.max(1, (ms + 59_999) / 60_000), h = m / 60, d = h / 24; m %= 60; h %= 24;
        return d > 0 ? d + (d == 1 ? " dia" : " dias") + (h > 0 ? " e " + h + " h" : "") : h > 0 ? h + " h" + (m > 0 ? " e " + m + " min" : "") : m + " min";
    }
    private static long resta(long ate) { return Math.max(0, ate - System.currentTimeMillis()); }
    private static String situacao(Chefe c) {
        if (c.estado == 0) return "Não alcançado";
        if (!c.esperando.isEmpty()) return "Prêmio esperando";
        if (c.presente) return "Presente agora";
        if (resta(c.volta) > 0) return "Volta em " + tempo(resta(c.volta));
        if (c.venceu) return c.semana.equals("livre") ? "Prêmio disponível" : "Vencido";
        return c.estado == 1 ? "Bloqueado" : "Não vencido";
    }
    private static int tom(Chefe c) { return c.estado == 0 || c.estado == 1 && !c.venceu ? APAGADO : !c.esperando.isEmpty() ? OURO : c.presente || c.venceu ? MENTA : NEVOA; }

    @Override void digitou() { filtrar(); }
    @Override String vazio() { return "Buscar chefe ou planeta"; }
    @Override public void removed() { enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        if (chefes.isEmpty()) return dir;
        long v = chefes.stream().filter(c -> c.venceu).count(); String t = pw >= 360 ? "Vencidos " + v + " de " + chefes.size() : v + "/" + chefes.size(); int w = font.width(t) + 14;
        MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, t, dir - w + 7, py + 14, v == chefes.size() ? MENTA : MARFIM, false);
        if (sob(dir - w, py + 9, w, 17)) dica = "Chefes vencidos: " + v + " de " + chefes.size() + "\nOs prêmios da semana renovam em " + tempo(resta(vira)) + ", " + dia + ".";
        return dir - w - 5;
    }

    // ---- Desenho ---------------------------------------------------------------

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11, le = Math.clamp(pw * 36 / 100, 112, 196), xd = x + le + 5, ld = pw - 20 - le - 5;
        coluna(g, esquerda, x, y, le, h, ini -> cartoes(g, x, ini, le - 4));
        MapaMissoes.moldura(g, "caixa", xd, y, ld, h, 6); var c = atual();
        if (lista.isEmpty() || c == null) texto(g, !fora.isEmpty() ? fora : "Nada encontrado.", xd + 9, y + 10, ld - 18, NEVOA);
        else ficha(g, c, xd + 9, y + 8, ld - 18, h - 15);
        if (System.currentTimeMillis() < avisoAte) {
            g.nextStratum(); var ls = font.split(Component.literal(aviso), Math.min(260, pw - 40)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = px + (pw - l) / 2, ay = py + TOPO + 9; MapaMissoes.moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 14, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, avisoCor, false);
        }
    }
    private static Identifier arquivo(String id) { return Identifier.fromNamespaceAndPath("galaxico", "textures/chefes/" + id + ".png"); }
    /** Chefe novo sem imagem no mod usa o símbolo do planeta. */
    private static boolean temRetrato(String id) { return RETRATOS.computeIfAbsent(id, k -> Minecraft.getInstance().getResourceManager().getResource(arquivo(k)).isPresent()); }
    private static void imagem(GuiGraphicsExtractor g, String id, int lw, int lh, float x, float y, float w, int cor) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(w / lw, w / lw);
        g.blit(RenderPipelines.GUI_TEXTURED, arquivo(id), 0, 0, 0f, 0f, lw, lh, lw, lh, cor); g.pose().popMatrix();
    }
    private void mini(GuiGraphicsExtractor g, Chefe c, int x, int y, int l) {
        MapaMissoes.sprite(g, MapaMissoes.BRILHO, x + l / 2f, y + l / 2f, l * .6f, MapaMissoes.alfa(c.cor(), c.estado == 0 ? .15f : .4f));
        if (temRetrato(c.id + "_p")) imagem(g, c.id + "_p", MINI, MINI, x, y, l, c.estado == 0 ? 0xff0d181e : -1); else planeta(g, c, x + l / 2f, y + l / 2f, l * .42f);
    }
    private static void planeta(GuiGraphicsExtractor g, Chefe c, float x, float y, float r) {
        if (MapaMissoes.PLANETAS.containsKey(c.planeta)) MapaMissoes.sprite(g, MapaMissoes.arte(c.planeta), 96, x, y, r, c.estado == 0 ? 0xff465058 : -1); else MapaMissoes.sprite(g, MapaMissoes.DISCO, x, y, r * .6f, c.cor());
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        int ini = y; String grupo = "";
        for (var c : lista) {
            if (!grupo.equals(c.planeta)) { grupo = c.planeta; g.text(font, cabe(c.planetaNome.toUpperCase(Locale.ROOT), w - 2), x + 2, y + 3, c.cor(), false); y += 14; }
            alturas.put(c.id, y - ini); MapaMissoes.moldura(g, c.id.equals(sel) ? "botao_sel" : sob(x, y, w, 27) ? "botao_sob" : "botao", x, y, w, 27, 5);
            mini(g, c, x + 3, y + 2, 23); int tx = x + 29, l = w - 34; boolean preso = c.estado < 2 && !c.venceu;
            escrever(g, c.nome, tx, y + 5, l, c.estado == 0 ? APAGADO : MARFIM); escrever(g, situacao(c), tx, y + 15, l - (preso ? 10 : 0), tom(c));
            if (preso) MapaMissoes.sprite(g, MapaMissoes.arte("cadeado"), 8, tx + l - 4, y + 18, 4, APAGADO);
            zona(x, y, w, 27, () -> escolher(c)); y += 28;
        }
        return y;
    }
    private int secao(GuiGraphicsExtractor g, String t, int x, int y, int w) { return texto(g, t, x, y + 4, w, CIANO) + 2; }
    private int itens(GuiGraphicsExtractor g, List<Premio> l, int x, int y, int w, int cor) {
        for (var p : l) {
            // Registro não é item: fica marcado no diário e libera algo da história.
            if (p.registro) MapaMissoes.sprite(g, MapaMissoes.arte("certo"), 8, x + 8, y + 8, 4, CIANO); else g.item(figura(p.icone), x, y);
            int ls = font.split(Component.literal(p.nome), w - 20).size(), fim = texto(g, p.nome, x + 20, y + (ls == 1 ? 4 : 0), w - 20, cor); if (p.registro && sob(x, y, w, 16)) dica = p.nome + "\nFica registrado na sua campanha. Não ocupa espaço no inventário."; y = Math.max(y + 17, fim + 2);
        }
        return y;
    }
    private void ficha(GuiGraphicsExtractor g, Chefe c, int x, int y, int w, int h) {
        escrever(g, c.nome, x, y, w, c.cor()); escrever(g, c.planetaNome + ", " + situacao(c).toLowerCase(Locale.ROOT), x, y + 10, w, tom(c)); g.fill(x, y + 21, x + w, y + 22, 0xff1c5b55);
        int topo = y + 25, base = y + h; if (!confirmando.isEmpty()) { pergunta(g, c, x, topo, w, base); return; }
        if (c.desafia || c.semLuta) {
            base -= 20; int m = c.desafia && c.semLuta ? (w - 2) / 2 : w;
            if (c.desafia) acao(g, x, base, m, "Desafiar", CHEIO, c.impede, () -> perguntar(c, "desafiar"));
            if (c.semLuta) acao(g, x + w - m, base, m, "Sem luta", COMUM, c.impedeSemLuta, () -> perguntar(c, "alternativa"));
        }
        if (!c.esperando.isEmpty()) { base -= 21; botao(g, x, base, w, 19, esperando() ? "Aguarde" : "Resgatar prêmio", c.impede.isEmpty() ? COMUM : CHEIO, OURO, esperando() ? null : () -> pedir("resgatar " + c.id)); }
        int alto = base - topo - 3;
        coluna(g, direita, x, topo, w + 4, alto, ini -> {
            int rw = Math.min(w - 8, Math.min(200, Math.max(80, alto * 60 / 100 * LARGO / ALTO))), rh = rw * ALTO / LARGO, rx = x + (w - rw) / 2;
            MapaMissoes.sprite(g, MapaMissoes.BRILHO, x + w / 2f, ini + rh / 2f, rh * .75f, MapaMissoes.alfa(c.cor(), c.estado == 0 ? .12f : .32f));
            if (temRetrato(c.id)) imagem(g, c.id, LARGO, ALTO, rx, ini, rw, c.estado == 0 ? 0xff0d181e : -1); else planeta(g, c, x + w / 2f, ini + rh / 2f, rh * .4f);
            int ly = ini + rh + 5;
            if (c.estado == 0) return texto(g, c.impede, x, ly, w, PERIGO) + 2;
            if (!c.impede.isEmpty() && c.desafia) ly = texto(g, c.impede, x, ly, w, c.estado == 1 ? PERIGO : OURO) + 2;
            if (!c.esperando.isEmpty()) ly = itens(g, c.esperando, x, secao(g, "ESPERANDO VOCÊ", x, ly, w), w, OURO);
            ly = texto(g, c.onde, x, secao(g, "ONDE", x, ly, w), w, MARFIM);
            if (!c.lugar.isEmpty()) { botao(g, x, ly + 2, Math.min(w, 110), 16, "Copiar local", COMUM, CIANO, () -> { minecraft.keyboardHandler.setClipboard(c.lugar); avisar("Local copiado: " + c.lugar, true); }); ly += 21; }
            if (c.presente) ly = texto(g, "O chefe está no lugar agora.", x, ly, w, MENTA); else if (resta(c.volta) > 0) ly = texto(g, "Volta em " + tempo(resta(c.volta)) + ".", x, ly, w, OURO);
            if (!c.lugar.isEmpty()) ly = texto(g, "Na área dele, qualquer jogador pode lutar e ganhar os drops.", x, ly + 1, w, NEVOA);
            if (c.nivel > 0) {
                ly = secao(g, "DIFICULDADE", x, ly, w); int cor = c.nivel == 1 ? MENTA : c.nivel == 2 ? OURO : c.nivel == 3 ? 0xffff9a4d : PERIGO;
                for (int i = 0; i < 4; i++) g.fill(x + i * 11, ly + 1, x + i * 11 + 9, ly + 6, i < c.nivel ? cor : 0xff12302f);
                ly = texto(g, c.dificuldade + (c.vida > 0 ? ", " + c.vida + " de vida" : ""), x + 48, ly, w - 48, cor);
                if (c.grupo.size() > 1) ly = texto(g, "De " + c.grupo.getFirst() + " a " + c.grupo.getLast() + " jogadores. Com mais gente, ele tem mais vida.", x, ly + 1, w, NEVOA);
            }
            if (!c.pede.isEmpty()) {
                ly = secao(g, "PARA DESAFIAR", x, ly, w);
                for (var p : c.pede) { MapaMissoes.sprite(g, MapaMissoes.arte(p.feito ? "certo" : "cadeado"), 8, x + 4, ly + 4, 4, p.feito ? MENTA : APAGADO); ly = texto(g, "Concluir " + p.texto + " no diário", x + 12, ly, w - 12, p.feito ? MENTA : MARFIM) + 2; }
                ly = texto(g, "Estar em " + c.planetaNome + ", em um lugar aberto.", x, ly, w, NEVOA);
            }
            if (!c.primeira.isEmpty()) ly = itens(g, c.primeira, x, secao(g, c.venceu ? "PRIMEIRA VITÓRIA, JÁ RECEBIDA" : "PRIMEIRA VITÓRIA", x, ly, w), w, c.venceu ? APAGADO : MARFIM);
            if (!c.semanal.isEmpty()) {
                ly = secao(g, "UMA VEZ POR SEMANA", x, ly, w); boolean livre = c.semana.equals("livre");
                String t = !c.venceu ? "Vale a partir da semana seguinte à primeira vitória." : livre ? "Disponível. Vença de novo em até " + tempo(resta(vira)) + "." : "Já recebido. Renova em " + tempo(resta(vira)) + ", " + dia + ".";
                ly = itens(g, c.semanal, x, texto(g, t, x, ly, w, livre ? MENTA : c.venceu ? OURO : NEVOA) + 2, w, livre ? MARFIM : NEVOA);
            }
            for (var d : c.drops) { ly = secao(g, d.raridade.toUpperCase(Locale.ROOT) + (d.chance.isEmpty() ? "" : ", " + d.chance), x, ly, w); if (!d.chance.isEmpty() && d.itens.size() > 1) ly = texto(g, "Um destes:", x, ly, w, NEVOA) + 1; ly = itens(g, d.itens, x, ly, w, MARFIM); }
            if (c.vitorias > 0) ly = texto(g, c.vitorias == 1 ? "Você já venceu este chefe 1 vez." : "Você já venceu este chefe " + c.vitorias + " vezes.", x, ly + 4, w, NEVOA);
            return ly + 2;
        });
    }
    /** Impedido, o botão fica apagado e explica o motivo ao passar o mouse e ao clicar. */
    private void acao(GuiGraphicsExtractor g, int x, int y, int w, String t, int tipo, String nao, Runnable r) {
        botao(g, x, y, w, 19, t, tipo, CIANO, nao.isEmpty() && !esperando() ? r : null);
        if (!nao.isEmpty()) { if (sob(x, y, w, 19)) dica = nao; zona(x, y, w, 19, r); }
    }
    private void pergunta(GuiGraphicsExtractor g, Chefe c, int x, int y, int w, int base) {
        boolean luta = confirmando.equals("desafiar"); int n = luta && c.grupo.size() > 1 ? c.grupo.size() : 0;
        coluna(g, direita, x, y, w + 4, base - y - 43 - (n > 0 ? 34 : 0), ini -> {
            int ly = texto(g, luta ? "Desafiar " + c.nome + "?" : "Resolver " + c.nome + " sem luta?", x, ini + 2, w, MARFIM) + 4;
            ly = texto(g, luta ? "O chefe aparece onde você está agora. Escolha um lugar aberto e plano e prepare seu equipamento antes." : "Só para um jogador. Siga os pontos luminosos e fique agachado em cada um. A área em volta precisa ser firme e aberta.", x, ly, w, OURO) + 4;
            return (luta ? texto(g, "Para ganhar o prêmio, acerte o chefe em pelo menos dois ciclos de ataque.", x, ly, w, NEVOA) : ly) + 2;
        });
        if (n > 0) {
            int by = base - 74, m = (w - (n - 1) * 2) / n; g.text(font, "Jogadores na luta", x, by, CIANO, false);
            for (int i = 0; i < n; i++) { String q = c.grupo.get(i); boolean s = q.equals(jogadores); botao(g, x + i * (m + 2), by + 11, i == n - 1 ? w - i * (m + 2) : m, 17, q, s ? SELECIONADO : COMUM, s ? OURO : NEVOA, () -> jogadores = q); }
        }
        botao(g, x, base - 40, w, 19, esperando() ? "Aguarde" : luta ? "Começar a luta" : "Começar", CHEIO, MENTA, esperando() ? null : () -> confirmar(c));
        botao(g, x, base - 19, w, 19, "Voltar", COMUM, MARFIM, () -> confirmando = "");
    }

    // ---- Teclado ---------------------------------------------------------------

    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key(); var c = atual();
        if (k == InputConstants.KEY_ESCAPE && !confirmando.isEmpty()) { confirmando = ""; direita.zerar(); Sons.tocar("toque"); return true; }
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) && !lista.isEmpty()) {
            int i = 0; for (int n = 0; n < lista.size(); n++) if (lista.get(n).id.equals(sel)) i = n;
            i = Math.floorMod(i + (k == InputConstants.KEY_DOWN ? 1 : -1), lista.size()); escolher(lista.get(i)); mostrar(esquerda, i == 0 ? 0 : alturas.getOrDefault(sel, 0), 28); Sons.foco(); return true;
        }
        if ((k == InputConstants.KEY_LEFT || k == InputConstants.KEY_RIGHT) && confirmando.equals("desafiar") && c != null && c.grupo.size() > 1) {
            jogadores = c.grupo.get(Math.floorMod(c.grupo.indexOf(jogadores) + (k == InputConstants.KEY_RIGHT ? 1 : -1), c.grupo.size())); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { direita.alvo = Math.clamp(direita.alvo + (k == InputConstants.KEY_PAGEDOWN ? 60 : -60), 0, direita.max); return true; }
        if ((k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) && !lista.isEmpty() && c != null && c.estado > 0) {
            if (!confirmando.isEmpty()) confirmar(c); else if (!c.esperando.isEmpty()) pedir("resgatar " + c.id); else if (c.desafia) perguntar(c, "desafiar"); else return true;
            Sons.tocar("toque"); return true;
        }
        return super.keyPressed(e);
    }
}
