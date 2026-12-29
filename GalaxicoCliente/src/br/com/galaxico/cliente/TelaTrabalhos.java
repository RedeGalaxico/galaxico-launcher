package br.com.galaxico.cliente;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Os trabalhos do servidor. O servidor manda níveis, pagamentos e preços já escritos, e confere cada pedido de entrar ou sair. */
public final class TelaTrabalhos extends TelaPainel {
    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "trabalhos"));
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
                var j = abrir(d.bruto); var mc = Minecraft.getInstance(); var t = mc.gui.screen() instanceof TelaTrabalhos x ? x : null;
                switch (j.get("t").getAsString()) {
                    case "lista" -> { if (t != null) t.ler(j); else if (j.has("abre")) mc.gui.setScreen(new TelaTrabalhos(j)); }
                    case "top" -> { if (t != null) t.tops.put(j.get("i").getAsString(), j); }
                    case "aviso" -> { if (t != null) t.avisar(j.get("x").getAsString(), j.get("ok").getAsBoolean()); }
                    default -> { }
                }
            } catch (Exception e) { LoggerFactory.getLogger("Galaxico").warn("Os trabalhos não puderam ser lidos", e); }
        });
    }
    private static boolean enviar(String s) {
        if (!ClientPlayNetworking.canSend(Dados.TIPO)) return false;
        ClientPlayNetworking.send(new Dados(s.getBytes(StandardCharsets.UTF_8))); return true;
    }

    private record Degrau(int nivel, List<String> textos) { }
    private static final class Trabalho {
        String id, nome, icone, faz, dica, xp, entrada, saida, impede, consequencia, busca; int cor, nivel, max; float parte; long preco; boolean ativo, liberado;
        List<String> como, paga; final List<Degrau> proximos = new ArrayList<>();
        String estado() { return ativo ? "Trabalhando" : liberado ? "Disponível" : "Bloqueado"; }
        int tom() { return ativo ? MENTA : liberado ? OURO : APAGADO; }
    }
    private final List<Trabalho> trabalhos = new ArrayList<>();
    private final Map<String, JsonObject> tops = new HashMap<>();
    private final Map<String, Integer> alturas = new HashMap<>();
    private List<Trabalho> lista = List.of();
    private final Rolagem esquerda = new Rolagem(), direita = new Rolagem();
    private String sel = "", saldo = "", hora = "", aviso = "";
    private int usadas, vagas, avisoCor; private long avisoAte, esperaAte;
    private boolean ranking, geral, confirmando, temRanking;

    private TelaTrabalhos(JsonObject j) { super(Component.literal("Trabalhos")); ler(j); }

    private void ler(JsonObject j) {
        var antes = new HashMap<String, Integer>(); for (var t : trabalhos) antes.put(t.id, t.nivel);
        var velho = atual(); trabalhos.clear(); boolean subiu = false;
        usadas = j.get("usadas").getAsInt(); vagas = j.get("vagas").getAsInt(); saldo = j.has("saldo") ? j.get("saldo").getAsString() : ""; hora = s(j, "hora"); temRanking = j.get("rank").getAsBoolean();
        for (var e : j.getAsJsonArray("l")) {
            var o = e.getAsJsonObject(); var t = new Trabalho();
            t.id = s(o, "i"); t.nome = s(o, "n"); t.icone = "minecraft:" + s(o, "ic"); t.faz = s(o, "faz"); t.dica = s(o, "dica"); t.xp = s(o, "xp"); t.entrada = s(o, "pe"); t.saida = s(o, "ps"); t.impede = s(o, "nao"); t.consequencia = s(o, "cons");
            t.cor = 0xff000000 | o.get("c").getAsInt(); t.nivel = o.get("v").getAsInt(); t.max = o.get("m").getAsInt(); t.parte = o.get("p").getAsFloat(); t.preco = o.get("k").getAsLong(); t.ativo = o.get("a").getAsBoolean(); t.liberado = o.get("l").getAsBoolean();
            t.como = textos(o.getAsJsonArray("como")); t.paga = textos(o.getAsJsonArray("paga"));
            for (var x : o.getAsJsonArray("prox")) t.proximos.add(new Degrau(x.getAsJsonObject().get("v").getAsInt(), textos(x.getAsJsonObject().getAsJsonArray("x"))));
            t.busca = normal(t.nome + " " + t.faz + " " + String.join(" ", t.como)); subiu |= t.nivel > antes.getOrDefault(t.id, t.nivel); trabalhos.add(t);
        }
        // Os seus primeiro, na ordem do servidor.
        trabalhos.sort(Comparator.comparing(t -> !t.ativo));
        if (j.has("abre")) {
            busca.setLength(0); confirmando = false; ranking = temRanking && j.has("top"); geral = !j.has("foco"); tops.clear();
            sel = j.has("foco") ? j.get("foco").getAsString() : trabalhos.isEmpty() ? "" : trabalhos.getFirst().id; direita.zerar();
        }
        filtrar();
        // Preço ou situação diferente do que estava na pergunta: a confirmação volta ao começo.
        var novo = atual(); if (confirmando && (novo == null || velho == null || novo.ativo != velho.ativo || novo.preco != velho.preco || !novo.impede.isEmpty() || !novo.consequencia.equals(velho.consequencia))) confirmando = false;
        if (subiu) Sons.tocar("conclui");
        if (j.has("abre") && ranking) pedirTop();
    }
    private static String s(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private static List<String> textos(JsonArray a) { var r = new ArrayList<String>(); for (var e : a) r.add(e.getAsString()); return r; }
    private Trabalho atual() { for (var t : trabalhos) if (t.id.equals(sel)) return t; return null; }

    private void filtrar() {
        String q = normal(busca.toString());
        lista = q.isEmpty() ? List.copyOf(trabalhos) : trabalhos.stream().filter(t -> nota(normal(t.nome), t.busca, q) >= 0).toList();
        if (lista.isEmpty() && !q.isEmpty()) lista = trabalhos.stream().filter(t -> quase(t.busca, q)).toList();
        if (!lista.isEmpty() && lista.stream().noneMatch(t -> t.id.equals(sel))) escolher(lista.getFirst());
    }
    private void escolher(Trabalho t) { if (t.id.equals(sel)) return; sel = t.id; confirmando = false; direita.zerar(); if (ranking && !geral) pedirTop(); }
    private void trocarAba(boolean r) { if (r == ranking || r && !temRanking) return; ranking = r; confirmando = false; direita.zerar(); if (r) pedirTop(); }
    private void trocarGeral(boolean g) { if (g == geral) return; geral = g; direita.zerar(); pedirTop(); }
    private void pedirTop() { enviar("top " + (geral ? "" : sel)); }
    private void avisar(String x, boolean ok) { esperaAte = 0; aviso = x; avisoCor = ok ? MENTA : PERIGO; avisoAte = System.currentTimeMillis() + 5000; Sons.tocar(ok ? "conclui" : "negado"); }
    /** Se a resposta se perder, o botão volta depois de três segundos. */
    private boolean esperando() { return System.currentTimeMillis() < esperaAte; }
    private void agir(Trabalho t) {
        if (esperando()) return;
        if (!t.impede.isEmpty()) { avisar(t.impede, false); return; }
        // Sair sempre pergunta; entrar só quando há custo.
        if (!confirmando && (t.ativo || !t.consequencia.isEmpty())) { confirmando = true; direita.zerar(); return; }
        confirmando = false; if (enviar((t.ativo ? "sair " : "entrar ") + t.id + " " + t.preco)) esperaAte = System.currentTimeMillis() + 3000;
    }

    @Override void digitou() { filtrar(); }
    @Override String vazio() { return "Buscar trabalho"; }
    @Override public void removed() { enviar("fechou"); super.removed(); }
    @Override int cabecalho(GuiGraphicsExtractor g, int dir) {
        if (!saldo.isEmpty() && pw >= 400) {
            int w = font.width(saldo) + 14; MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, saldo, dir - w + 7, py + 14, MENTA, false);
            if (sob(dir - w, py + 9, w, 17)) dica = "Seu dinheiro"; dir -= w + 5;
        }
        String v = pw >= 360 ? "Vagas " + usadas + " de " + vagas : usadas + "/" + vagas; int w = font.width(v) + 14;
        MapaMissoes.moldura(g, "caixa", dir - w, py + 9, w, 17, 5); g.text(font, v, dir - w + 7, py + 14, usadas >= vagas ? OURO : MARFIM, false);
        if (sob(dir - w, py + 9, w, 17)) dica = "Vagas usadas: " + usadas + " de " + vagas + "\nSó os trabalhos em que você está pagam.";
        return dir - w - 5;
    }

    @Override void miolo(GuiGraphicsExtractor g) {
        int x = px + 10, y = py + TOPO + 1, h = ph - TOPO - 11, le = Math.clamp(pw * 36 / 100, 106, 196), xd = x + le + 5, ld = pw - 20 - le - 5;
        coluna(g, esquerda, x, y, le, h, ini -> cartoes(g, x, ini, le - 4));
        if (temRanking) {
            int m = (ld - 2) / 2;
            botao(g, xd, y, m, 18, "Detalhes", ranking ? COMUM : SELECIONADO, ranking ? NEVOA : OURO, () -> trocarAba(false)); botao(g, xd + m + 2, y, ld - m - 2, 18, "Ranking", ranking ? SELECIONADO : COMUM, ranking ? OURO : NEVOA, () -> trocarAba(true));
        }
        int yd = temRanking ? y + 21 : y, hd = y + h - yd; MapaMissoes.moldura(g, "caixa", xd, yd, ld, hd, 6);
        var t = atual();
        if (lista.isEmpty()) texto(g, trabalhos.isEmpty() ? "Nenhum trabalho aberto no momento." : "Nada encontrado.", xd + 9, yd + 10, ld - 18, NEVOA);
        else if (ranking) ranking(g, t, xd + 9, yd + 8, ld - 18, hd - 15);
        else if (t != null) ficha(g, t, xd + 9, yd + 8, ld - 18, hd - 15);
        if (System.currentTimeMillis() < avisoAte) {
            g.nextStratum(); var ls = font.split(Component.literal(aviso), Math.min(260, pw - 40)); int l = 0; for (var q : ls) l = Math.max(l, font.width(q));
            int ax = px + (pw - l) / 2, ay = py + TOPO + 9; MapaMissoes.moldura(g, "caixa", ax - 9, ay - 8, l + 18, ls.size() * 10 + 14, 6);
            for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), ax, ay + i * 10, avisoCor, false);
        }
    }
    private int cartoes(GuiGraphicsExtractor g, int x, int y, int w) {
        int ini = y; Boolean grupo = null;
        for (var t : lista) {
            if (grupo == null || grupo != t.ativo) { grupo = t.ativo; g.text(font, cabe(t.ativo ? "SEUS TRABALHOS" : "OUTROS TRABALHOS", w - 2), x + 2, y + 3, CIANO, false); y += 14; }
            alturas.put(t.id, y - ini); boolean s = t.id.equals(sel), e = sob(x, y, w, 27);
            MapaMissoes.moldura(g, s ? "botao_sel" : e ? "botao_sob" : "botao", x, y, w, 27, 5); g.item(figura(t.icone), x + 5, y + 5);
            int tx = x + 25, l = w - 31; String n = t.liberado ? "" + t.nivel : ""; int nw = font.width(n);
            escrever(g, t.nome, tx, y + 5, l - nw - 4, t.liberado ? t.cor : APAGADO); g.text(font, n, tx + l - nw, y + 5, t.ativo ? MARFIM : NEVOA, false);
            if (t.liberado) { g.fill(tx, y + 18, tx + l, y + 21, 0xff03090c); g.fill(tx, y + 18, tx + Math.round(l * Math.clamp(t.parte, 0, 1)), y + 21, t.ativo ? t.cor : 0xff000000 | MapaMissoes.misturar(t.cor & 0xffffff, 0x0a151b, .45f)); }
            else { MapaMissoes.sprite(g, MapaMissoes.arte("cadeado"), 8, tx + l - 4, y + 9, 4, APAGADO); escrever(g, "Bloqueado", tx, y + 16, l, APAGADO); }
            zona(x, y, w, 27, () -> escolher(t)); y += 28;
        }
        return y;
    }

    // ---- Detalhes --------------------------------------------------------------

    private int secao(GuiGraphicsExtractor g, String t, int x, int y, int w) { return texto(g, t, x, y + 4, w, CIANO) + 2; }
    private int paragrafos(GuiGraphicsExtractor g, List<String> l, int x, int y, int w, int cor) { for (String s : l) y = texto(g, inteiro(s, w), x, y, w, cor) + 2; return y; }
    /** Quebra as linhas sem separar o cifrão do valor. */
    private String inteiro(String t, int w) {
        var r = new StringBuilder(); String linha = "";
        for (String p : t.split(" (?<!\\$ )")) { String q = linha.isEmpty() ? p : linha + " " + p; if (!linha.isEmpty() && font.width(q) > w) { r.append(linha).append('\n'); linha = p; } else linha = q; }
        return r + linha;
    }
    /** Bloquinhos como os das outras telas. Vazio só no zero e cheio só no fim. */
    private void barra(GuiGraphicsExtractor g, int x, int y, int w, float p, int cor) {
        int n = w / 5, c = Math.round(n * Math.clamp(p, 0, 1)); if (p > 0) c = Math.max(1, c); if (p < 1) c = Math.min(n - 1, c);
        for (int i = 0; i < n; i++) g.fill(x + i * 5, y, x + i * 5 + 4, y + 5, i < c ? i % 2 == 0 ? cor : 0xff000000 | MapaMissoes.misturar(cor & 0xffffff, 0, .2f) : 0xff12302f);
    }
    private void ficha(GuiGraphicsExtractor g, Trabalho t, int x, int y, int w, int h) {
        MapaMissoes.sprite(g, MapaMissoes.BRILHO, x + 9, y + 9, 15, MapaMissoes.alfa(t.cor, .45f)); g.item(figura(t.icone), x + 1, y + 1);
        String e = t.estado(); escrever(g, t.nome, x + 24, y, w - 24, t.cor); g.text(font, e, x + 24, y + 10, t.tom(), false);
        g.fill(x, y + 21, x + w, y + 22, 0xff1c5b55);
        int base = y + h - (confirmando ? 0 : 20), topo = y + 25;
        if (confirmando) { confirmar(g, t, x, topo, w, base); return; }
        coluna(g, direita, x, topo, w + 4, base - topo - 3, ini -> {
            int ly = texto(g, t.faz, x, ini, w, MARFIM) + 4;
            if (!t.impede.isEmpty()) ly = texto(g, inteiro(t.impede, w), x, ly, w, PERIGO) + 4;
            if (t.liberado) {
                if (t.ativo && !hora.isEmpty()) {
                    int hy = texto(g, "Nesta hora: " + hora, x, ly, w, OURO); if (sob(x, ly, w, hy - ly)) dica = "Limite de ganho por hora, somando todos os trabalhos."; ly = hy + 4;
                }
                escrever(g, "Nível " + t.nivel + " de " + t.max, x, ly, w, MARFIM); ly += 11; barra(g, x, ly, w, t.parte, t.cor); ly += 8; ly = texto(g, t.xp, x, ly, w, NEVOA);
            }
            if (!t.paga.isEmpty()) ly = paragrafos(g, t.paga, x, secao(g, t.ativo ? "PAGA AGORA" : "QUANTO PAGA", x, ly, w), w, MENTA);
            if (!t.como.isEmpty()) ly = paragrafos(g, t.como, x, secao(g, "COMO GANHAR", x, ly, w), w, NEVOA);
            if (!t.proximos.isEmpty()) {
                ly = secao(g, "PRÓXIMAS RECOMPENSAS", x, ly, w);
                for (var d : t.proximos) { g.text(font, "Nível " + d.nivel, x, ly, OURO, false); ly = paragrafos(g, d.textos, x + 6, ly + 10, w - 6, NEVOA) + 1; }
            }
            if (!t.entrada.isEmpty() || !t.saida.isEmpty()) {
                ly = secao(g, "ENTRAR E SAIR", x, ly, w);
                ly = texto(g, "Entrar: " + (t.entrada.isEmpty() ? "de graça" : t.entrada), x, ly, w, NEVOA); ly = texto(g, "Sair: " + (t.saida.isEmpty() ? "de graça" : t.saida), x, ly, w, NEVOA);
            }
            if (!t.dica.isEmpty()) ly = texto(g, t.dica, x, secao(g, "DICA", x, ly, w), w, NEVOA);
            return ly + 2;
        });
        String preco = t.ativo ? t.saida : t.entrada, nome = (t.ativo ? "Sair" : "Entrar") + (preco.isEmpty() ? "" : " por " + preco);
        boolean pode = t.impede.isEmpty() && !esperando();
        botao(g, x, base, w, 19, esperando() ? "Aguarde" : nome, t.ativo ? COMUM : CHEIO, t.ativo ? PERIGO : MENTA, pode ? () -> agir(t) : null);
        if (!t.impede.isEmpty() && sob(x, base, w, 19)) dica = t.impede;
    }
    private void confirmar(GuiGraphicsExtractor g, Trabalho t, int x, int y, int w, int base) {
        coluna(g, direita, x, y, w + 4, base - y - 43, ini -> {
            int ly = texto(g, t.ativo ? "Sair do trabalho " + t.nome + "?" : "Entrar no trabalho " + t.nome + "?", x, ini + 2, w, MARFIM) + 4;
            ly = texto(g, inteiro(t.consequencia, w), x, ly, w, OURO) + (t.consequencia.isEmpty() ? -8 : 4);
            if (t.ativo) ly = texto(g, t.consequencia.contains("perde o nível") ? "Você para de receber por ele na hora." : "Você para de receber por ele na hora. Seu nível fica guardado.", x, ly, w, NEVOA);
            return ly + 2;
        });
        botao(g, x, base - 40, w, 19, t.ativo ? "Confirmar saída" : "Confirmar entrada", t.ativo ? COMUM : CHEIO, t.ativo ? PERIGO : MENTA, () -> agir(t));
        botao(g, x, base - 19, w, 19, "Voltar", COMUM, MARFIM, () -> confirmando = false);
    }

    // ---- Ranking ---------------------------------------------------------------

    private void ranking(GuiGraphicsExtractor g, Trabalho t, int x, int y, int w, int h) {
        int m = (w - 2) / 2;
        botao(g, x, y, m, 16, "Geral", geral ? SELECIONADO : COMUM, geral ? OURO : NEVOA, () -> trocarGeral(true)); botao(g, x + m + 2, y, w - m - 2, 16, t.nome, geral ? COMUM : SELECIONADO, geral ? NEVOA : OURO, () -> trocarGeral(false));
        var j = tops.get(geral ? "" : t.id); int topo = y + 21;
        coluna(g, direita, x, topo, w + 4, y + h - topo, ini -> {
            int ly = texto(g, geral ? "Soma dos níveis de todos os trabalhos." : "Maiores níveis neste trabalho.", x, ini, w, CIANO) + 3;
            if (j == null) return texto(g, "Carregando.", x, ly, w, NEVOA);
            var l = j.getAsJsonArray("l"); if (l.isEmpty()) return texto(g, "Ninguém passou do nível inicial ainda.", x, ly, w, NEVOA);
            for (var e : l) {
                var o = e.getAsJsonObject(); int p = o.get("p").getAsInt(); boolean eu = o.get("eu").getAsBoolean(); String v = o.get("v").getAsString(); int vw = font.width(v);
                if (eu) g.fill(x - 2, ly - 1, x + w, ly + 11, 0x3078f5b1);
                String q = p + "."; g.text(font, q, x + 14 - font.width(q), ly + 1, p <= 3 ? OURO : NEVOA, false); escrever(g, o.get("n").getAsString(), x + 19, ly + 1, w - 25 - vw, eu ? MENTA : MARFIM); g.text(font, v, x + w - 2 - vw, ly + 1, eu ? MENTA : NEVOA, false); ly += 13;
            }
            if (j.get("p").getAsInt() > l.size()) ly = texto(g, "Você está em " + j.get("p").getAsInt() + "º, com nível " + j.get("v").getAsInt() + ".", x, ly + 4, w, MENTA);
            else if (j.get("p").getAsInt() == 0) ly = texto(g, "Você aparece aqui quando passar do nível inicial.", x, ly + 4, w, NEVOA);
            return ly;
        });
    }

    // ---- Teclado ---------------------------------------------------------------

    @Override public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == InputConstants.KEY_ESCAPE && (confirmando || ranking)) { if (confirmando) confirmando = false; else trocarAba(false); direita.zerar(); Sons.tocar("toque"); return true; }
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) && !lista.isEmpty()) {
            int i = 0; for (int n = 0; n < lista.size(); n++) if (lista.get(n).id.equals(sel)) i = n;
            i = Math.floorMod(i + (k == InputConstants.KEY_DOWN ? 1 : -1), lista.size()); escolher(lista.get(i)); mostrar(esquerda, i == 0 ? 0 : alturas.getOrDefault(sel, 0), 28); Sons.foco(); return true;
        }
        if (k == InputConstants.KEY_TAB) { if (temRanking) { trocarAba(!ranking); Sons.tocar("aba"); } return true; }
        if (ranking && (k == InputConstants.KEY_LEFT || k == InputConstants.KEY_RIGHT)) { trocarGeral(k == InputConstants.KEY_LEFT); Sons.tocar("aba"); return true; }
        if (k == InputConstants.KEY_PAGEUP || k == InputConstants.KEY_PAGEDOWN) { direita.alvo = Math.clamp(direita.alvo + (k == InputConstants.KEY_PAGEDOWN ? 60 : -60), 0, direita.max); return true; }
        if ((k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) && !ranking && !lista.isEmpty() && atual() != null) { Sons.tocar("toque"); agir(atual()); return true; }
        return super.keyPressed(e);
    }
}
