package br.com.galaxico.cliente;

import br.com.galaxico.cliente.itens.Vitrine;
import static br.com.galaxico.cliente.MapaMissoes.*;

import br.com.galaxico.cliente.jei.Atalhos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.JsonOps;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/**
 * As bancadas na mesma moldura do mapa de missões. O servidor manda a cena anotada (textos, toques, ícones e o produto)
 * e cada clique volta com a chave do toque; quem confere materiais, travas e resultado continua sendo a bancada.
 */
public final class BancadaTela extends Screen {
    private static final String MINERADORA = "galaxico_mineradora_66", MELHORIA = "galaxico_melhoria_66";
    private static final int CORAL = 0xffff7d6b, BARRA = 38;
    private static final Pattern QTD = Pattern.compile("(.*)(?: · |: )(\\d+)(?:/(\\d+)| no inventário, (\\d+) necessária\\(s\\))(?: · (.*))?", Pattern.DOTALL);
    private static final Pattern MATERIAL = Pattern.compile("ficha/(?:.*/)?material/(?:[a-z0-9]+/)?(\\d+)");
    private static final List<String> FORA = List.of("/material/", "/emp/", "/cristal/", "/look/", "/medidor/", "/comp/", "/valor/", "prontos", "/secao", "/opcao/",
        "/peca/", "/avaria/", "/recibo/", "/tanque/", "/grade/", "ficha/hex", "ficha/ad/", "/comb/", "/int/", "/plaqueta/", "/chip/", "/mao/", "ficha/aviso", "/preco",
        "/grande", "/pontos", "/legenda", "/escopo/", "/dep/", "kicker", "/nome", "/tag", "/tipo", "/conjunto", "/reparar/dur");

    // ---- Rede ----------------------------------------------------------------

    record Dados(byte[] bruto) implements CustomPacketPayload {
        static final Type<Dados> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "bancada"));
        static final StreamCodec<FriendlyByteBuf, Dados> CODEC = new StreamCodec<>() {
            @Override public Dados decode(FriendlyByteBuf b) { var v = new byte[b.readableBytes()]; b.readBytes(v); return new Dados(v); }
            @Override public void encode(FriendlyByteBuf b, Dados d) { b.writeBytes(d.bruto); }
        };
        @Override public Type<Dados> type() { return TIPO; }
    }

    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(Dados.TIPO, Dados.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Dados.TIPO, (d, c) -> receber(d.bruto));
        // Quem sai do JEI sem voltar para a bancada (desconectou, outra tela abriu) também encerra a sessão dela.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var b = atras; if (b == null || mc.gui.screen() == b || Atalhos.doJei(mc.gui.screen()) || mc.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmLinkScreen) return;
            atras = null; b.encerrar();
        });
        // A recusa da campanha ("conclua a missão tal") vai para o chat, que fica atrás da tela: repete no rodapé.
        ClientReceiveMessageEvents.GAME.register((texto, sobreposto) -> {
            if (!sobreposto && Minecraft.getInstance().gui.screen() instanceof BancadaTela b && System.currentTimeMillis() < b.clicado + 4000) {
                b.recado = texto.getString().replaceAll("§.", ""); b.recadoAte = System.currentTimeMillis() + 8000;
            }
        });
    }

    private static void receber(byte[] bruto) {
        try (var z = new GZIPInputStream(new ByteArrayInputStream(bruto))) {
            var j = JsonParser.parseString(new String(z.readNBytes(1 << 22), StandardCharsets.UTF_8)).getAsJsonObject();
            var mc = Minecraft.getInstance();
            var tela = mc.gui.screen() instanceof BancadaTela b ? b : atras;
            switch (j.get("t").getAsString()) {
                case "cena" -> {
                    if (tela == null) { tela = new BancadaTela(); tela.ler(j); mc.gui.setScreen(tela); Sons.tocar(tela.tema() + "_abre"); }
                    else tela.ler(j);
                    tela.quadro(j);
                }
                case "quadro" -> { if (tela != null) tela.quadro(j); }
                case "fecha" -> { if (tela != null) { if (tela.trocar()) return; tela.avisado = true; if (mc.gui.screen() == tela) mc.gui.setScreen(null); } }
                default -> { }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Galaxico").warn("A tela da bancada não pôde ser lida", e);
        }
    }

    // ---- Cena ----------------------------------------------------------------

    private record Toque(String ref, String dica, String chave) {
        boolean vivo() { return !chave.isEmpty(); }
        String linha() { int i = dica.indexOf('\n'); return i < 0 ? dica : dica.substring(0, i); }
    }
    /** Área clicável do quadro atual. */
    private record Zona(int x, int y, int w, int h, String chave, String dica, ItemStack item, String ref) {
        boolean sob(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }
    private interface Desenho { void em(GuiGraphicsExtractor g, int x, int y, int w); }
    /** tipo: 1 é uma medida e 2 um cartão, que podem dividir a linha quando falta altura. precisa: largura mínima. */
    private record Bloco(int altura, Desenho desenho, int tipo, int precisa) { Bloco(int altura, Desenho desenho) { this(altura, desenho, 0, 0); } }
    /** Aperto da ficha: 0 folgado; 1 junta medidas; 2 junta cartões e intervalos; 3 encurta parágrafos; 4 deixa só ícone e quantidade nos materiais; 5 tira o que o título já diz e encosta as linhas. */
    private int aperto;
    /** Reorganiza os blocos até tudo caber na altura, sem rolagem. Só uma janela pequena demais ainda rola. */
    private List<Bloco> caber(java.util.function.Supplier<List<Bloco>> fonte, int w, int altura) {
        List<Bloco> r = List.of();
        for (aperto = 0; aperto <= 5; aperto++) { r = juntarBlocos(fonte.get(), w); if (r.stream().mapToInt(Bloco::altura).sum() <= altura) break; }
        aperto = Math.min(aperto, 5); return r;
    }
    private List<Bloco> juntarBlocos(List<Bloco> bs, int w) {
        if (aperto == 0) return bs;
        var r = new ArrayList<Bloco>();
        for (int i = 0; i < bs.size(); i++) {
            var b = bs.get(i); int n = b.tipo == 1 ? 2 : b.tipo == 2 && aperto >= 2 ? aperto >= 4 && b.precisa > 0 ? aperto == 5 ? 5 : 3 : 2 : 1, lado = (w - (n - 1) * 6) / n, q = 1;
            if (b.tipo == 0 && b.altura <= 5 && aperto >= 2) { r.add(new Bloco(2, b.desenho)); continue; }
            while (q < n && i + q < bs.size() && bs.get(i + q).tipo == b.tipo) q++;
            if (b.tipo == 1) for (int k = 0; k < q; k++) if (bs.get(i + k).precisa > lado) q = 1;
            if (n == 1 || q == 1 && b.tipo == 1) { r.add(b); continue; }
            var linha = List.copyOf(bs.subList(i, i + q)); i += q - 1;
            r.add(new Bloco(linha.stream().mapToInt(Bloco::altura).max().getAsInt(), (g, x, y, l) -> { for (int k = 0; k < linha.size(); k++) linha.get(k).desenho.em(g, x + k * (lado + 6), y, lado); }));
        }
        return r;
    }

    private final Map<String, Toque> toques = new LinkedHashMap<>();
    private final Map<String, String> textos = new LinkedHashMap<>();
    private final Map<String, Integer> cores = new HashMap<>(), artes = new LinkedHashMap<>();
    private final List<String> icones = new ArrayList<>();
    private final Set<String> usados = new HashSet<>();
    private final List<Zona> zonas = new ArrayList<>();
    private static final Map<String, ItemStack> ITENS = new HashMap<>();
    private ItemStack visor = ItemStack.EMPTY;
    private String nome = "", sair = "", bancada = "", rolando = "";
    private int cor = 0xff48dbf1, mx, my, corteTopo = -1, corteBase;
    private float carga, cargaVista, rola, rolaMax;
    private boolean avisado;
    private long selo, espera, aberta = System.currentTimeMillis();
    /** Momentos das animações: troca de produto, recusa e clique. */
    private long trocado, negado, apertado;
    /** Último instante com carga. Entre a carga cheia e o carimbo passam alguns quadros vazios. */
    private long ligada;
    private String produtoVisto = "", focado = "", apertada = "";
    private float forca, giro, zoom = 1, zoomVisto = 1;
    /** Área do produto: esquerda, topo, direita e base. */
    private final int[] palco = new int[4];
    private boolean girando;
    private boolean noPalco(double x, double y) { return x >= palco[0] && x < palco[2] && y >= palco[1] && y < palco[3]; }
    private boolean seloAntes;
    /** Máquina que produz sozinha: parte pronta quando a cena chegou e duração de cada unidade (0 = parada). */
    private float prodParte = -1; private int prodMs; private long prodLido;
    private final List<Integer> pecas = new ArrayList<>();

    private String tema() { String t = bancada.replaceFirst("^galaxico_", "").replaceFirst("_66$", "").replace("estaleiro", "hangar").replace("terminal", "hangar").replace("jetpack", "oficina").replace("mineradora", "ferramentas"); return Sons.BANCADAS.contains(t) ? t : "montagem"; }
    boolean recente() { return System.currentTimeMillis() - aberta < 1500; }
    void negar() { negado = System.currentTimeMillis(); Sons.tocar("negado"); }
    /** 0 → 1 desde o instante dado, com chegada suave. */
    private static float suave(long desde, float ms) { float k = Math.clamp((System.currentTimeMillis() - desde) / ms, 0f, 1f); return 1 - (1 - k) * (1 - k) * (1 - k); }
    /** Passa um pouco do ponto e volta, como uma peça que encaixa. */
    private static float encaixe(long desde, float ms) { float k = Math.clamp((System.currentTimeMillis() - desde) / ms, 0f, 1f) - 1; return 1 + 2.2f * k * k * k + 1.2f * k * k; }

    private BancadaTela() { super(Component.translatable("galaxico.bancada.titulo")); }

    private void ler(JsonObject j) {
        trocando = 0;
        toques.clear(); textos.clear(); cores.clear(); artes.clear(); icones.clear();
        nome = j.get("n").getAsString(); sair = j.has("s") ? j.get("s").getAsString() : "";
        bancada = sair.contains(":") ? sair.substring(0, sair.indexOf(':')) : "";
        for (var e : j.getAsJsonArray("x")) { var a = e.getAsJsonArray(); String r = a.get(0).getAsString(); textos.merge(r, a.get(1).getAsString(), (v, n) -> r.contains("/comp/") ? v.replace("»", "").strip() + " → " + n : r.contains("/chip/") ? v + "\t" + n : v + n); cores.put(r, 0xff000000 | a.get(2).getAsInt()); }
        for (var e : j.getAsJsonArray("h")) { var a = e.getAsJsonArray(); String r = a.get(0).getAsString(); toques.put(r, new Toque(r, a.get(1).getAsString(), a.get(2).getAsString())); }
        for (var e : j.has("a") ? j.getAsJsonArray("a") : new JsonArray()) { var a = e.getAsJsonArray(); artes.put(a.get(0).getAsString(), 0xff000000 | a.get(1).getAsInt()); }
        for (var e : j.getAsJsonArray("i")) icones.add(e.getAsString());
        prodMs = 0; prodParte = -1;
        for (var a : artes.keySet()) if (a.startsWith("producao/")) { var q = a.split("/"); prodParte = numero(q[1]) / 1000f; prodMs = numero(q[2]); prodLido = System.currentTimeMillis(); }
        cor = cores.getOrDefault("l/nome", cores.getOrDefault("b/nome", CIANO));
        var antes = visor;
        visor = ItemStack.EMPTY;
        if (j.has("v") && minecraft().level != null)
            visor = ItemStack.CODEC.parse(minecraft().level.registryAccess().createSerializationContext(JsonOps.INSTANCE), j.get("v")).result().orElse(ItemStack.EMPTY);
        String agora = ativa("aba/") + "|" + texto("ficha/nome", "ficha/planeta/nome", "ficha/grupo/nome");
        // No trabalho o servidor esvazia o visor da tela antiga; aqui o produto continua no palco.
        if (agora.equals(rolando) && semPeca(visor) && !semPeca(antes)) visor = antes;
        if (!agora.equals(rolando)) { rola = 0; rolaE = 0; rolando = agora; }
        String p = String.valueOf(visor.get(DataComponents.ITEM_MODEL)) + "|" + rolando;
        if (!p.equals(produtoVisto)) { produtoVisto = p; trocado = System.currentTimeMillis(); zoom = 1; Vitrine.endireitar(); }
    }

    private static boolean semPeca(ItemStack s) { var m = s.get(DataComponents.ITEM_MODEL); return s.isEmpty() || m != null && m.getPath().contains("vazio"); }

    private static Minecraft minecraft() { return Minecraft.getInstance(); }

    private void quadro(JsonObject j) {
        espera = 0;
        String c = j.get("c").getAsString();
        carga = c.isEmpty() ? 0 : numero(c.substring(c.lastIndexOf('/') + 1)) / 100f;
        boolean pronto = !j.get("k").getAsString().isEmpty();
        // O carimbo vem em vários quadros seguidos: a festa começa só no primeiro.
        if (pronto && !seloAntes) { selo = System.currentTimeMillis(); if (!j.get("k").getAsString().equals("carimbo/encanto")) Sons.tocar(tema() + "_pronto"); }
        seloAntes = pronto;
        if (pronto) ligada = 0; else if (carga > 0) ligada = System.currentTimeMillis();
        Sons.trabalhar(tema(), pronto ? 0 : carga);
    }

    private static int numero(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; } }
    private String texto(String... refs) { for (var r : refs) if (textos.containsKey(r)) return textos.get(r); return ""; }
    private String ativa(String inicio) { for (var t : toques.values()) if (t.ref.startsWith(inicio) && !t.vivo()) return t.ref; return ""; }
    private List<Toque> serie(String inicio) { return toques.values().stream().filter(t -> t.ref.startsWith(inicio) && t.ref.substring(inicio.length()).matches("\\d+")).toList(); }
    private static int indice(Toque t) { return numero(t.ref.substring(t.ref.lastIndexOf('/') + 1)); }
    private boolean arte(String inicio, String fim) { for (var a : artes.keySet()) if (a.startsWith(inicio) && a.endsWith(fim)) return true; return false; }

    private static final Set<String> HANGAR = Set.of("nave", "reparar", "abastecer", "recolher", "sem_nave");
    private ItemStack icone(int slot) { return modelo(slot >= 0 && slot < icones.size() ? icones.get(slot) : ""); }
    /** Os ícones da Bancada de Hangar vêm no mod; os do pacote do servidor ficam para quem joga sem ele. */
    private static ItemStack modelo(String m) {
        if (m.isEmpty()) return ItemStack.EMPTY;
        if (m.startsWith("galaxico_bancadas:hangar/") && HANGAR.contains(m.substring(25))) m = "galaxico:hangar/" + m.substring(25);
        return ITENS.computeIfAbsent(m, k -> { var s = new ItemStack(Items.PAPER); 
            // "eco:x" é só um rótulo da tela antiga; a arte desses materiais fica no pacote dos equipamentos.
            var i = Identifier.tryParse(k.startsWith("eco:") ? "galaxicoequipamentos:materiais/" + k.substring(4) : k); if (i != null) s.set(DataComponents.ITEM_MODEL, i); return s; });
    }
    /** Onde começam os ícones dos materiais em cada bancada. */
    private int baseMateriais() {
        String modo = icones.isEmpty() ? "" : icones.getFirst();
        return switch (bancada) {
            case "galaxico_laminas_66" -> modo.startsWith("montar") ? 11 : 7;
            case "galaxico_forja_66" -> modo.equals("forjar-planeta") ? 5 : modo.startsWith("forjar") ? 4 : 9;
            case "galaxico_ferramentas_66" -> modo.startsWith("fabricar") ? 26 : 12;
            case "galaxico_armamentos_66" -> modo.startsWith("fabricar") ? 13 : 10;
            case "galaxico_terminal_66" -> 15;
            case "galaxico_hangar_66" -> artes.keySet().stream().anyMatch(a -> a.startsWith("ficha/cinco/")) ? 16 : 11;
            case MINERADORA, MELHORIA -> 30;
            case "galaxico_oficina_66" -> 6;
            case "galaxico_acabamentos_66" -> 7;
            default -> 1;
        };
    }

    // ---- Cliques -------------------------------------------------------------

    /** Usado também pelo teste automático. */
    static boolean tocar(String ref) {
        if (!(minecraft().gui.screen() instanceof BancadaTela b)) return false;
        var t = b.toques.get(ref);
        if (t == null || !t.vivo()) return false;
        b.clicar(t.chave); return true;
    }
    private String recado = ""; private long recadoAte, clicado;
    private void clicar(String chave) {
        if (chave.isEmpty()) return;
        String ref = ""; for (var t : toques.values()) if (t.chave.equals(chave)) { ref = t.ref; break; }
        // Fechar não depende de resposta: a tela sai na hora e avisa o servidor.
        if (ref.equals("fechar")) { onClose(); return; }
        // Página do site: o jogo pede confirmação e volta para esta tela. Só vale o endereço do Galáxico.
        if (chave.startsWith("https://")) {
            if (!chave.startsWith("https://redegalaxico.com.br/")) return;
            Sons.tocar("toque"); atras = this;
            var uri = java.net.URI.create(chave); var mc = minecraft();
            // ESC e "Não" voltam para a bancada; o ESC do jogo fecharia tudo e deixaria a bancada aberta no servidor.
            mc.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmLinkScreen(sim -> { if (sim) com.mojang.blaze3d.Blaze3D.openUri(uri); mc.gui.setScreen(this); }, uri, true) {
                @Override public void onClose() { mc.gui.setScreen(BancadaTela.this); }
            });
            return;
        }
        // As chaves mudam a cada cena: o clique feito antes da resposta espera a próxima. Repetir o mesmo botão não conta duas vezes.
        if (System.currentTimeMillis() < espera) { if (!ref.equals(ultimo)) guardar(ref); return; }
        clicado = System.currentTimeMillis(); espera = clicado + 500; recadoAte = 0; pendente = ""; ultimo = ref;
        apertada = chave; apertado = clicado;
        if (ref.startsWith("aba/")) Sons.tocar("aba"); else Sons.tocar("toque", 1, ref.contains("primario") ? .82f : 1);
        mandar(chave);
    }
    private String pendente = "", ultimo = ""; private long pendenteAte, trocando;
    private void guardar(String ref) { pendente = ref; pendenteAte = System.currentTimeMillis() + 2500; apertado = System.currentTimeMillis(); }
    private void retomar() {
        if (pendente.isEmpty()) return;
        var t = System.currentTimeMillis() < pendenteAte ? toques.get(pendente) : null;
        if (t == null) pendente = ""; else if (t.vivo()) { pendente = ""; clicar(t.chave); }
    }
    /** Trocar de aba fecha uma sessão no servidor e abre outra: a tela fica aberta entre as duas. */
    private boolean trocar() {
        if (!ultimo.startsWith("aba/") || System.currentTimeMillis() - clicado > 2000) return false;
        trocando = System.currentTimeMillis(); return true;
    }
    /** O servidor também fecha o contêiner ao trocar de aba; esse fechamento não pode derrubar a tela nem soltar o mouse. */
    public static boolean segurar() { return minecraft().gui.screen() instanceof BancadaTela b && b.trocando > 0; }
    private static void mandar(String chave) {
        var rede = minecraft().getConnection(); var id = Identifier.tryParse(chave);
        if (rede != null && id != null) rede.send(new ServerboundCustomClickActionPacket(id, Optional.empty()));
    }
    @Override public void onClose() { trocando = 0; super.onClose(); }
    private void encerrar() { Sons.parar(); if (!avisado) { avisado = true; if (!sair.isEmpty()) mandar(sair); } }
    @Override public void removed() {
        solta();
        if (atras == this) return;
        // A caixa do código de cor é um Dialog que o próprio terminal abriu: ele continua valendo no servidor.
        if (bancada.equals("galaxico_terminal_66")) minecraft().schedule(() -> { if (minecraft().gui.screen() instanceof net.minecraft.client.gui.screens.dialog.DialogScreen<?>) Sons.parar(); else if (minecraft().gui.screen() != this) { Sons.tocar("fecha"); encerrar(); } });
        else { Sons.tocar("fecha"); encerrar(); }
    }
    @Override public void added() { super.added(); if (atras == this) atras = null; }
    /** A bancada fechou no servidor enquanto o JEI estava na frente. */
    @Override public void tick() { super.tick();
        if (trocando > 0 && System.currentTimeMillis() - trocando > 1500) { trocando = 0; avisado = true; }
        if (avisado) minecraft.gui.setScreen(null); else retomar();
    }

    // ---- JEI -----------------------------------------------------------------

    /** A bancada que espera atrás do JEI. Ela continua aberta no servidor. */
    private static BancadaTela atras;
    private ItemStack real(int slot, String nome, boolean exato) { return Atalhos.achar(slot >= 0 && slot < icones.size() ? icones.get(slot) : "", nome, exato); }
    private Zona naMira(double x, double y) { for (int i = zonas.size() - 1; i >= 0; i--) if (zonas.get(i).sob(x, y)) return zonas.get(i); return null; }
    private boolean consultar(ItemStack s, boolean usos) {
        if (s.isEmpty()) return false;
        atras = this;
        Atalhos.abrir(s, usos);
        if (minecraft.gui.screen() == this) {
            atras = null; recado = I18n.get(usos ? "galaxico.bancada.sem_usos" : "galaxico.bancada.sem_receita", s.getHoverName().getString()); recadoAte = System.currentTimeMillis() + 5000;
        }
        return true;
    }
    private static String atalhos() {
        String r = Atalhos.teclaReceita(), u = Atalhos.teclaUsos();
        return (r.isEmpty() ? "" : I18n.get("galaxico.bancada.tecla_receita", r)) + (r.isEmpty() || u.isEmpty() ? "" : " · ") + (u.isEmpty() ? "" : I18n.get("galaxico.bancada.tecla_usos", u));
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int x, int y, float dt) { }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (int i = zonas.size() - 1; i >= 0; i--) { var z = zonas.get(i); if (!z.sob(e.x(), e.y())) continue;
            if (z.chave.startsWith("qtd:")) { ajustar(switch (z.chave) { case "qtd:menos" -> celulas - (e.hasShiftDown() ? 10 : 1); case "qtd:mais" -> celulas + (e.hasShiftDown() ? 10 : 1); default -> celulasMax; }); return true; }
            if (z.chave.startsWith("nick:")) { if (z.chave.equals("nick:+") && !nick.isEmpty()) convidar(); else focar(); return true; }
            solta();
            if (!z.chave.isEmpty()) { clicar(z.chave); return true; }
            if (z.ref.equals("fechar")) { onClose(); return true; }
            // Só vale guardar quando a cena inteira está travada; sozinho, um toque sem chave é a opção já escolhida.
            if (!z.ref.isEmpty() && toques.values().stream().noneMatch(Toque::vivo)) { guardar(z.ref); return true; }
        }
        solta();
        girando = noPalco(e.x(), e.y());
        if (girando && duplo) { zoom = 1; Vitrine.endireitar(); }
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!girando) return super.mouseDragged(e, dx, dy);
        Vitrine.arrastar(dx, dy); return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { girando = false; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (sy == 0) return false;
        if (celulasMax > 0 && x >= celulasArea[0] && x < celulasArea[2] && y >= celulasArea[1] && y < celulasArea[3]) { ajustar(celulas + (sy > 0 ? 1 : -1)); return true; }
        if (noPalco(x, y)) { zoom = Math.clamp(zoom * (float) Math.pow(1.18, sy), .6f, 4); return true; }
        if (x >= width - direita()) { rola = Math.clamp(rola - (float) sy * 20, 0, rolaMax); return true; }
        if (x < esquerda() && artes.containsKey("acesso/lista")) { rolaP -= sy > 0 ? 1 : -1; return true; }
        if (x < esquerda() && artes.containsKey("servicos/unico")) { rolaE = Math.clamp(rolaE - (float) sy * 20, 0, rolaMaxE); return true; }
        if (x < esquerda()) { var t = passo("b/", sy < 0); if (t == null) t = passo("base/pager/", sy < 0); if (t != null) clicar(t.chave); }
        return true;
    }
    private Toque passo(String inicio, boolean frente) {
        for (var t : toques.values()) if (t.ref.startsWith(inicio) && t.ref.endsWith(frente ? "/proxima" : "/anterior") && t.vivo()) return t;
        return null;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (nickFoco) {
            if (e.key() == InputConstants.KEY_BACKSPACE) { if (!nick.isEmpty()) nick.setLength(nick.length() - 1); }
            else if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) convidar();
            else if (e.key() == InputConstants.KEY_ESCAPE) solta();
            return true;
        }
        int jei = Atalhos.tecla(InputConstants.getKey(e));
        if (jei > 0) { var z = naMira(mx, my); if (z != null && consultar(z.item, jei == 2)) return true; }
        if (celulasMax > 0 && digitar(e.key())) return true;
        if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    // ---- Mineradora: quem tem acesso ----------------------------------------

    /** Lista e convite como na tela do Marco de Colônia: nomes em cima, campo do nick embaixo. */
    private final StringBuilder nick = new StringBuilder(); private boolean nickFoco; private int rolaP;
    private void focar() { if (!nickFoco) { nickFoco = true; Sons.tocar("toque"); minecraft.textInputManager().startTextInput(this); } }
    private void solta() { if (nickFoco) { nickFoco = false; minecraft.textInputManager().stopTextInput(this); } }
    private void convidar() {
        var t = toques.get("acesso/convidar"); if (t == null || nick.isEmpty()) return;
        // O id do clique só aceita minúsculas; o servidor acha a pessoa assim mesmo.
        mandar(bancada + ":convidar/" + nick.toString().toLowerCase(Locale.ROOT)); Sons.tocar("toque"); nick.setLength(0); solta(); rolaP = 999;
    }
    @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
        if (!nickFoco) return super.charTyped(e);
        String c = e.codepointAsString(); if (nick.length() < 16 && c.matches("[A-Za-z0-9_.]")) nick.append(c);
        return true;
    }
    private void acesso(GuiGraphicsExtractor g, int x, int y, int w, int fim) {
        var ps = serie("acesso/p/"); for (var t : ps) usados.add(t.ref); usados.add("acesso/convidar");
        cabeca(g, x, y, w, rotulo("acesso"), ps.isEmpty() ? "" : String.valueOf(ps.size()), null, null); y += 17;
        int cy = fim - 17, cabem = Math.max(1, (cy - y - 3) / 26);
        rolaP = Math.clamp(rolaP, 0, Math.max(0, ps.size() - cabem));
        if (ps.isEmpty()) for (var q : font.split(Component.literal(rotulo("acesso_vazio")), w - 4)) { g.text(font, q, x + 2, y + 4, APAGADO, false); y += 10; }
        for (int i = rolaP; i < Math.min(ps.size(), rolaP + cabem); i++) {
            var t = ps.get(i); int yy = y + (i - rolaP) * 26; boolean sel = !t.vivo(), s = sob(x, yy, w - 1, 25);
            moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, yy, w - 1, 25, 5);
            escrever(g, t.linha(), x + 7, yy + 4, w - 16, sel ? MARFIM : s ? -1 : NEVOA); escrever(g, texto(t.ref), x + 7, yy + 13, w - 16, cores.getOrDefault(t.ref, cor));
            zona(x, yy, w - 1, 25, t, "", ItemStack.EMPTY);
        }
        if (ps.size() > cabem) { int alto = cabem * 26 - 1, bh = Math.max(8, alto * cabem / ps.size()), by = y + (alto - bh) * rolaP / (ps.size() - cabem); g.fill(x + w, y, x + w + 1, y + alto, 0x30ffffff); g.fill(x + w, by, x + w + 1, by + bh, cor); }
        var c = toques.get("acesso/convidar"); if (c == null) return;
        String v = nick.toString(); if (nickFoco && System.currentTimeMillis() / 500 % 2 == 0) v += "_"; while (font.width(v) > w - 32 && v.length() > 1) v = v.substring(1);
        boolean nada = nick.isEmpty() && !nickFoco;
        moldura(g, nickFoco ? "botao_sel" : sob(x, cy, w - 19, 17) ? "botao_sob" : "botao", x, cy, w - 19, 17, 5);
        g.text(font, nada ? cabe(I18n.get("galaxico.terreno.nome"), w - 30) : v, x + 6, cy + 5, nada ? APAGADO : MARFIM, false);
        zona(x, cy, w - 19, 17, "nick:campo", c.dica);
        botao(g, x + w - 18, cy, 17, 17, "+", new Toque("acesso/mais", c.dica, "nick:+"), false, false);
    }

    // ---- Mineradora: quantas células colocar ---------------------------------

    /** A escolha fica só na tela; o servidor recebe o número junto com o clique e confere de novo. */
    private int celulas = 1, celulasMax; private long celulasTecla; private final int[] celulasArea = new int[4];
    private void ajustar(int n) { n = Math.clamp(n, 1, Math.max(1, celulasMax)); if (n != celulas) Sons.tocar("toque"); celulas = n; }
    /** Os números do teclado escrevem a quantidade; depois de uma pausa, começam um número novo. */
    private boolean digitar(int tecla) {
        int d = tecla >= InputConstants.KEY_0 && tecla <= InputConstants.KEY_9 ? tecla - InputConstants.KEY_0 : tecla >= InputConstants.KEY_NUMPAD0 && tecla <= InputConstants.KEY_NUMPAD9 ? tecla - InputConstants.KEY_NUMPAD0 : -1;
        if (tecla == InputConstants.KEY_BACKSPACE) ajustar(celulas / 10);
        else if (d < 0) return false;
        else ajustar((System.currentTimeMillis() - celulasTecla < 1200 ? celulas * 10 : 0) + d);
        celulasTecla = System.currentTimeMillis();
        return true;
    }
    private void abastecer(GuiGraphicsExtractor g, Toque t, int cx, int y, int w) {
        celulas = Math.clamp(celulas, 1, celulasMax);
        boolean largo = w >= 210; int bq = 36, bt = largo ? 40 : 0, ba = Math.min(96, w - 38 - bq - bt - 6), x = cx - (38 + bq + bt + ba) / 2;
        celulasArea[0] = x; celulasArea[1] = y; celulasArea[2] = x + 38 + bq + bt + ba; celulasArea[3] = y + 17;
        String dica = rotulo("celulas_dica");
        botao(g, x, y, 17, 17, "-", new Toque("qtd/menos", dica, celulas > 1 ? "qtd:menos" : ""), false, false);
        botao(g, x + 19, y, bq - 2, 17, String.valueOf(celulas), new Toque("qtd/valor", dica, "qtd:max"), false, true);
        botao(g, x + 19 + bq, y, 17, 17, "+", new Toque("qtd/mais", dica, celulas < celulasMax ? "qtd:mais" : ""), false, false);
        if (largo) botao(g, x + 38 + bq, y, bt - 2, 17, rotulo("celulas_tudo"), new Toque("qtd/tudo", rotulo("celulas_tudo_dica"), celulas < celulasMax ? "qtd:max" : ""), false, false);
        botao(g, x + 38 + bq + bt, y, ba, 17, rotulo("abastecer") + " " + celulas, new Toque(t.ref, t.dica, t.chave.isEmpty() ? "" : t.chave + "/" + celulas), true, false);
    }

    // ---- Desenho -------------------------------------------------------------

    private int esquerda() { return Math.clamp(width * 28 / 100, 134, 224); }
    private int direita() { return Math.clamp(width * 36 / 100, 172, 262); }
    private int chao() { return height - BARRA; }
    private int tom(float claro) { return 0xff000000 | misturar(0x0a121b, cor, claro); }

    private void zona(int x, int y, int w, int h, String chave, String dica) { zona(x, y, w, h, chave, dica, ItemStack.EMPTY); }
    private void zona(int x, int y, int w, int h, String chave, String dica, ItemStack item) {
        if (corteTopo >= 0) { int a = Math.max(y, corteTopo), b = Math.min(y + h, corteBase); if (b <= a) return; y = a; h = b - a; }
        zonas.add(new Zona(x, y, w, h, chave, dica, item, chave.isEmpty() ? pedido : ""));
    }
    /** Toque da próxima zona sem chave: durante uma animação o servidor trava as chaves, e o clique espera a volta delas. */
    private String pedido = "";
    private void zona(int x, int y, int w, int h, Toque t) { zona(x, y, w, h, t, t.dica, ItemStack.EMPTY); }
    private void zona(int x, int y, int w, int h, Toque t, String dica, ItemStack item) { usados.add(t.ref); pedido = t.ref; zona(x, y, w, h, t.chave, dica, item); pedido = ""; }
    private boolean sob(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h && (corteTopo < 0 || my >= corteTopo && my < corteBase); }
    private String cabe(String t, int w) { return font.width(t) <= w ? t : font.plainSubstrByWidth(t, Math.max(0, w - 6)) + "…"; }
    private void escrever(GuiGraphicsExtractor g, String t, int x, int y, int w, int c) { g.text(font, cabe(t, w), x, y, c, false); }
    private void meio(GuiGraphicsExtractor g, String t, int cx, int y, int w, int c) { t = cabe(t, w); g.text(font, t, cx - font.width(t) / 2, y, c, false); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        this.mx = mx; this.my = my; zonas.clear(); usados.clear();
        boolean trabalha = System.currentTimeMillis() - ligada < 700;
        if (carga > 0) cargaVista += (carga - cargaVista) * Math.min(1, dt * .35f); else if (!trabalha) cargaVista = 0;
        forca += ((trabalha ? 1 : 0) - forca) * Math.min(1, dt * .25f);
        giro += dt / 20f * (1 + forca * 9); zoomVisto += (zoom - zoomVisto) * Math.min(1, dt * .45f); if (Math.abs(zoom - zoomVisto) < .004f) zoomVisto = zoom;
        Arrays.fill(palco, 0);
        fundo(g);
        // Na abertura, cada parte entra pela sua borda e o produto cresce no meio.
        float e = 1 - suave(aberta, 420);
        painel(g, 0, -e * 40, () -> topo(g));
        painel(g, -e * esquerda(), 0, () -> lateral(g));
        painel(g, e * direita(), 0, () -> ficha(g));
        painel(g, 0, e * BARRA, () -> rodape(g));
        long n = System.currentTimeMillis() - negado;
        painel(g, n < 350 ? (float) Math.sin(n / 18d) * 5 * (1 - n / 350f) : 0, 0, () -> centro(g));
        var z = naMira(mx, my);
        String f = z == null ? "" : z.chave;
        if (!f.equals(focado)) { focado = f; if (!f.isEmpty() && e < .05f) Sons.foco(); }
        if (z != null && z.chave.equals(apertada) && System.currentTimeMillis() - apertado < 220) {
            g.nextStratum(); g.fill(z.x + 1, z.y + 1, z.x + z.w - 1, z.y + z.h - 1, alfa(0xffffff, .30f * (1 - (System.currentTimeMillis() - apertado) / 220f)));
        }
        if (z != null) {
            String d = z.dica;
            if (!z.item.isEmpty()) d = (d.isBlank() ? z.item.getHoverName().getString() : d) + "\n" + atalhos();
            // No palco os atalhos ficam escritos embaixo: um balão cobriria a peça que está sendo girada.
            if (!d.isBlank() && (z.item.isEmpty() || !z.dica.isEmpty() || !noPalco(mx, my))) { g.nextStratum(); dica(g, d); }
        }
    }

    private static void painel(GuiGraphicsExtractor g, float dx, float dy, Runnable desenho) {
        g.pose().pushMatrix(); g.pose().translate(dx, dy); desenho.run(); g.pose().popMatrix();
    }

    private void fundo(GuiGraphicsExtractor g) {
        float t = (System.currentTimeMillis() - aberta) / 1000f; int ox = Math.floorMod(Math.round(-t * 3), 512);
        for (int x = ox - 512; x < width; x += 512) for (int y = 0; y < height; y += 256) g.blit(RenderPipelines.GUI_TEXTURED, CEU, x, y, 0f, 0f, 512, 256, 512, 256, 512, 256, -1);
        var sorte = new Random(66);
        for (int i = 0; i < 60; i++) {
            int x = Math.floorMod(Math.round(sorte.nextInt(3000) - t * (2 + i % 5)), width), y = sorte.nextInt(3000) % height;
            float a = .3f + .4f * (float) Math.sin(t * 1.4 + i * 1.7);
            if (a > .05f) g.fill(x, y, x + 1, y + 1, alfa(i % 3 == 0 ? cor : 0xfff0d6, a));
        }
    }

    private void topo(GuiGraphicsExtractor g) {
        moldura(g, "painel", -3, -5, width + 6, TOPO + 3, 16);
        var f = toques.get("fechar"); int dir = width - 8;
        if (f != null) { dir -= 17; botao(g, dir, 6, 17, 17, "", f, false, false); sprite(g, MapaMissoes.arte("fechar"), 8, dir + 8.5f, 14.5f, 4, NEVOA); dir -= 6; }
        var abas = toques.values().stream().filter(t -> t.ref.startsWith("aba/")).toList();
        int soma = 0; for (var a : abas) soma += font.width(a.dica) + 16;
        int minimo = Math.min(font.width(nome) + 30, 150), livre = dir - 14 - minimo;
        float aperto = soma > livre ? livre / (float) soma : 1;
        int x = dir - Math.min(soma, livre);
        escrever(g, nome, 24, 10, x - 30, MARFIM);
        sprite(g, BRILHO, 14, 14, 12, alfa(cor, .8f)); sprite(g, MapaMissoes.arte("cheio_principal"), 32, 14, 14, 6, cor);
        for (var a : abas) { int w = Math.round((font.width(a.dica) + 16) * aperto); botao(g, x, 6, w - 2, 17, a.dica, a, false, !a.vivo()); x += w; }
    }

    /** Botão da moldura; o texto cortado aparece inteiro na dica. */
    private void botao(GuiGraphicsExtractor g, int x, int y, int w, int h, String t, Toque toque, boolean cheio, boolean sel) {
        boolean s = sob(x, y, w, h) && toque.vivo();
        moldura(g, cheio ? s ? "botao_cheio_sob" : "botao_cheio" : sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, w, h, 5);
        meio(g, t, x + w / 2, y + (h - 8) / 2, w - 6, cheio ? 0xff06251d : sel ? MARFIM : toque.vivo() ? s ? -1 : cor : APAGADO);
        usados.add(toque.ref);
        zona(x, y, w, h, toque, toque.dica.equals(t) && font.width(t) <= w - 6 ? "" : toque.dica, ItemStack.EMPTY);
    }
    private void seta(GuiGraphicsExtractor g, int x, int y, String arte, Toque t) {
        if (t == null) return;
        boolean s = sob(x, y, 14, 13) && t.vivo();
        moldura(g, s ? "botao_sob" : "botao", x, y, 14, 13, 5); sprite(g, MapaMissoes.arte(arte), 8, x + 7, y + 6.5f, 4, t.vivo() ? s ? -1 : cor : 0xff33454f);
        zona(x, y, 14, 13, t.vivo() ? t : new Toque(t.ref, "", ""));
    }

    // ---- Coluna da esquerda: categorias e itens ----

    private void lateral(GuiGraphicsExtractor g) {
        int l = esquerda(), y0 = TOPO + 3, h = chao() - y0 - 2;
        moldura(g, "painel", 3, y0, l - 3, h, 16);
        int x = 11, w = l - 19, y = y0 + 9;
        boolean trilho = !toques.containsKey("l/anterior");
        var cats = serie(trilho ? "trilho/cat/" : "l/");
        var itens = serie("b/"); int base = 63, colunas = 6;
        if (itens.isEmpty()) { itens = serie("base/slot/"); base = 8; }
        boolean grade = !itens.isEmpty() || toques.containsKey("b/anterior"), conjunto = !grade && !serie("ficha/emp/").isEmpty();
        int cel = Math.min(32, w / colunas), precisa = grade && base == 63 && bancada.equals("galaxico_laminas_66") ? 48 + 5 * cel : grade ? 18 + Math.max(3, Math.ceilDiv(itens.size(), colunas)) * cel : conjunto ? 40 + 3 * cel : 0;
        if (bancada.equals("galaxico_jetpack_66")) { dorso(g, x, y, w); return; }
        if (artes.containsKey("acesso/lista")) { acesso(g, x, y, w, y0 + h - 9); return; }
        solta();
        if (artes.containsKey("servicos/unico")) {
            // Bloco fora da rolagem não é desenhado, mas o botão dele continua sendo desta coluna.
            for (var t : toques.values()) if (t.ref.startsWith("servicos/")) usados.add(t.ref);
            int fim = y0 + h - 9, vis = fim - y, soma = 0; var bs = caber(() -> servicos(w), w, vis); for (var b : bs) soma += b.altura;
            rolaMaxE = Math.max(0, soma - vis); rolaE = Math.clamp(rolaE, 0, rolaMaxE);
            g.enableScissor(4, y, l - 1, fim); corteTopo = y; corteBase = fim; float yy = y - rolaE;
            for (var b : bs) { if (yy + b.altura > y && yy < fim) b.desenho.em(g, x, Math.round(yy), w); yy += b.altura; }
            corteTopo = -1; g.disableScissor();
            if (rolaMaxE > 0) { int bh = Math.max(14, vis * vis / soma), by = y + Math.round((vis - bh) * rolaE / rolaMaxE); g.fill(l - 5, y, l - 4, y + vis, 0x30ffffff); g.fill(l - 5, by, l - 4, by + bh, cor); }
            return;
        }
        if (!cats.isEmpty() || toques.containsKey("l/anterior")) {
            String t = trilho ? textos.containsKey("ficha/niveis/secao") ? texto("ficha/niveis/secao") : I18n.get("galaxico.bancada.categorias") : maiuscula(textos.getOrDefault("l/nome", "")), p = textos.getOrDefault("l/pag", "");
            cabeca(g, x, y, w, t, p, toques.get(trilho ? "pagina/projetos/anterior" : "l/anterior"), toques.get(trilho ? "pagina/projetos/proxima" : "l/proxima"));
            y += 17;
            boolean lista = chao() - 10 - y - precisa >= cats.size() * 26;
            if (cats.isEmpty()) { escrever(g, I18n.get("galaxico.bancada.vazio"), x + 3, y + 6, w, APAGADO); y += 24; }
            int n = 0;
            for (var c : cats) {
                int cw = lista ? w : w / 3, cx = lista ? x : x + n * cw, cy = lista ? y + n * 26 : y; n++; int ch = lista ? 25 : 22;
                boolean sel = !c.vivo(), s = sob(cx, cy, cw - 1, ch);
                moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", cx, cy, cw - 1, ch, 5);
                boolean guarda = bancada.equals("galaxico_terminal_66") && !trilho && artes.containsKey("carcaca/aba/garagem");
                g.item(guarda ? modelo(indice(c) == 0 ? "galaxico:hangar/guardadas" : "galaxico:hangar/resgate") : icone(trilho ? 1 + indice(c) : 60 + indice(c)), lista ? cx + 4 : cx + cw / 2 - 8, cy + (ch - 16) / 2);
                if (lista) {
                    String d = c.linha(), porc = textos.getOrDefault(c.ref, ""); boolean peca = porc.endsWith("%");
                    // Numa peça, o nome inteiro fica em cima; o lugar dela e o estado ficam embaixo.
                    d = d.replaceFirst(" · (Clique|clique).*", "");
                    if (peca) d = d.replaceFirst(" · " + porc + "$", "").replaceFirst(" · (\\p{Lu}[\\p{Lu} ]+)$", "");
                    int k = peca ? d.length() : d.indexOf(" · "); if (peca) d += " · " + porc;
                    int nw = cw - 28;
                    if (k > 0) { escrever(g, d.substring(0, k), cx + 24, cy + 4, nw, sel ? MARFIM : s ? -1 : NEVOA); escrever(g, d.substring(k + 3), cx + 24, cy + 13, nw, peca ? misturado(porc) : APAGADO); }
                    else escrever(g, d, cx + 24, cy + 9, nw, sel ? MARFIM : s ? -1 : NEVOA);
                }
                zona(cx, cy, cw - 1, ch, c, c.dica, real(trilho ? 1 + indice(c) : 60 + indice(c), c.linha(), true));
            }
            y += lista ? cats.size() * 26 + 3 : cats.isEmpty() ? 0 : 26;
        }
        // Lâminas: empunhaduras, cristais e peças em partes separadas. A ordem dos índices vem do Laminas66.
        if (grade && base == 63 && bancada.equals("galaxico_laminas_66") && !icones.isEmpty() && icones.getFirst().startsWith("montar-2")) {
            // Montar: só o que está no inventário. Casas 0 a 10 são empunhaduras e 11 a 17, cristais.
            var ant = toques.get("b/anterior"); var pro = toques.get("b/proxima"); x += (w - cel * colunas) / 2;
            for (int k = 0; k < 2; k++) {
                int de = k * 11, ate = k == 0 ? 11 : 18, n = 0; String t = I18n.get("galaxico.bancada." + (k == 0 ? "empunhaduras" : "cristais"));
                if (k == 0) cabeca(g, x - 2, y, cel * colunas + 2, t, textos.getOrDefault("b/pag", ""), ant, pro); else g.text(font, t, x, y + 3, cor, false);
                y += 17;
                for (var c : itens) {
                    int i = indice(c); if (i < de || i >= ate) continue;
                    var q = java.util.regex.Pattern.compile(" · (\\d+) no inventário").matcher(c.linha());
                    celula(g, x + n % colunas * cel, y + n / colunas * cel, cel, c, base + i, q.find() ? q.group(1) : "", 0); n++;
                }
                if (n == 0) { escrever(g, I18n.get("galaxico.bancada.sem_" + (k == 0 ? "empunhaduras" : "cristais")), x, y + 4, cel * colunas, APAGADO); y += 20; }
                else y += Math.ceilDiv(n, colunas) * cel + 5;
            }
        } else if (grade && base == 63 && bancada.equals("galaxico_laminas_66") && itens.size() > 10 && textos.getOrDefault("b/pag", "").equals("1/1")) {
            usados.add("b/anterior"); usados.add("b/proxima");
            int linhas = 3 + Math.ceilDiv(itens.size() - 10, colunas); cel = Math.clamp((chao() - 10 - y - 48) / linhas, 17, cel); x += (w - cel * colunas) / 2;
            int[] inicio = {0, 3, 10, 64}; String[] nomes = {"empunhaduras", "cristais", "pecas"};
            for (int k = 0; k < 3; k++) {
                int de = inicio[k], ate = inicio[k + 1], fim = 0;
                g.text(font, I18n.get("galaxico.bancada." + nomes[k]), x, y + 2, cor, false); y += 13;
                for (var t : itens) {
                    int i = indice(t); if (i < de || i >= ate) continue;
                    var marca = artes.get("b/" + i + "/marca"); fim = (i - de) / colunas + 1;
                    celula(g, x + (i - de) % colunas * cel, y + (i - de) / colunas * cel, cel, t, base + i, "", marca != null && marca == cor ? MENTA : 0);
                }
                y += fim * cel + 3;
            }
        } else if (grade) {
            var ant = toques.get("b/anterior"); var pro = toques.get("b/proxima");
            for (var t : toques.values()) if (t.ref.startsWith("base/pager/")) { if (t.ref.endsWith("anterior")) ant = t; else pro = t; }
            String t = maiuscula(textos.getOrDefault("b/nome", "")).replaceFirst("^Gar (?=\\d)", "Garagem ");
            if (t.isEmpty()) for (var c : cats) if (!c.vivo()) t = c.linha().split(" · ")[0];
            cabeca(g, x, y, w, t.isEmpty() ? I18n.get("galaxico.bancada.itens") : t, textos.getOrDefault("b/pag", ""), ant, pro); y += 17;
            int linhas = Math.max(3, Math.ceilDiv(itens.size(), colunas)); x += (w - cel * colunas) / 2;
            for (int i = 0; i < linhas * colunas; i++) celula(g, x + i % colunas * cel, y + i / colunas * cel, cel, null, 0, "", 0);
            for (var t2 : itens) {
                int i = indice(t2); if (i >= linhas * colunas) continue;
                Integer marca = artes.get("b/" + i + "/marca");
                boolean pronto = marca != null ? marca == cor : base == 8 && !artes.containsKey("base/marca/" + i + "/falta") && arte("base/marca/" + i + "/", "");
                celula(g, x + i % colunas * cel, y + i / colunas * cel, cel, t2, base + i, textos.getOrDefault(t2.ref + "/qtd", ""), pronto ? MENTA : 0);
            }
        } else if (conjunto) {
            var emp = serie("ficha/emp/"); var cri = serie("ficha/cristal/"); x += (w - cel * colunas) / 2;
            g.text(font, I18n.get("galaxico.bancada.empunhaduras"), x, y + 2, cor, false); y += 14;
            for (var t : emp) celula(g, x + indice(t) * cel, y, cel, t, 1 + indice(t), textos.getOrDefault(t.ref + "/tem", ""), 0);
            y += cel + 4; g.text(font, I18n.get("galaxico.bancada.cristais"), x, y + 2, cor, false); y += 14;
            for (var t : cri) celula(g, x + indice(t) % colunas * cel, y + indice(t) / colunas * cel, cel, t, 4 + indice(t), textos.getOrDefault(t.ref + "/qtd", ""), 0);
        }
    }
    private static String maiuscula(String s) { return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT); }
    private static int misturado(String porc) { int v = numero(porc.replace("%", "")); return v > 60 ? MENTA : v > 25 ? OURO : CORAL; }
    private void cabeca(GuiGraphicsExtractor g, int x, int y, int w, String t, String pag, Toque ant, Toque pro) {
        boolean setas = ant != null && ant.vivo() || pro != null && pro.vivo();
        int fim = x + w;
        if (setas) { seta(g, fim - 14, y, "direita", pro); fim -= 15; if (!pag.isEmpty()) { int pw = font.width(pag); g.text(font, pag, fim - pw - 3, y + 3, NEVOA, false); fim -= pw + 6; } seta(g, fim - 14, y, "esquerda", ant); fim -= 16; }
        else { if (ant != null) usados.add(ant.ref); if (pro != null) usados.add(pro.ref); }
        escrever(g, t, x + 2, y + 3, fim - x - 4, cor);
    }
    private void celula(GuiGraphicsExtractor g, int x, int y, int c, Toque t, int slot, String qtd, int ponto) {
        if (t == null) { g.fill(x + 1, y + 1, x + c - 1, y + c - 1, 0x60070d13); g.outline(x + 1, y + 1, c - 2, c - 2, 0x60233a44); return; }
        boolean sel = artes.containsKey(t.ref + "/ativo") || artes.containsKey(t.ref + "/ativa") || !t.vivo(), s = sob(x, y, c, c);
        moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, c, c, 5);
        g.item(icone(slot), x + (c - 16) / 2, y + (c - 16) / 2);
        if (artes.containsKey(t.ref + "/preso")) { g.nextStratum(); g.fill(x + 2, y + 2, x + c - 3, y + c - 3, 0x9006090e); sprite(g, MapaMissoes.arte("cadeado"), 8, x + c - 7, y + c - 7, 4, NEVOA); }
        if (ponto != 0) { g.fill(x + c - 6, y + 2, x + c - 2, y + 6, 0xff04090c); g.fill(x + c - 5, y + 3, x + c - 3, y + 5, ponto); }
        if (!qtd.isEmpty()) { g.nextStratum(); g.text(font, qtd, x + c - 2 - font.width(qtd), y + c - 9, qtd.equals("0") ? APAGADO : MENTA, true); }
        zona(x, y, c, c, t, t.dica, real(slot, t.linha(), false));
    }

    // ---- Coluna da direita: a ficha ----

    private void ficha(GuiGraphicsExtractor g) {
        int l = direita(), x = width - l, y0 = TOPO + 3, base = chao() - 2;
        moldura(g, "painel", x, y0, l - 3, base - y0, 16);
        int w = l - 30, tx = x + 12, y = y0 + 11;
        String titulo = texto("ficha/nome", "ficha/planeta/nome", "ficha/grupo/nome"), k = "";
        for (var e : textos.entrySet()) if (e.getKey().startsWith("ficha/") && (e.getKey().contains("kicker") || e.getKey().endsWith("/tag") || e.getKey().endsWith("/tipo")) && !k.equals(e.getValue())) k += (k.isEmpty() ? "" : " · ") + e.getValue();
        if (!k.isEmpty()) { escrever(g, k, tx, y, w, cor); y += 11; }
        for (var r : font.split(Component.literal(titulo), w)) { g.text(font, r, tx, y, MARFIM, true); y += 10; }
        if (!titulo.isEmpty()) g.fill(x + 10, y + 2, x + l - 13, y + 3, tom(.45f)); y += 7;
        int alto = base - 9 - y; var bs = caber(() -> blocos(w), w, alto);
        if (titulo.isEmpty() && bs.isEmpty()) { int ly = (y0 + base) / 2 - 10; for (var r : font.split(Component.translatable("galaxico.bancada.escolha"), w - 20)) { g.text(font, r, tx + (w - font.width(r)) / 2, ly, APAGADO, false); ly += 10; } return; }
        int total = 0; for (var b : bs) total += b.altura;
        int visivel = base - 9 - y; rolaMax = Math.max(0, total - visivel); rola = Math.clamp(rola, 0, rolaMax);
        g.enableScissor(x + 4, y, x + l - 6, base - 9); corteTopo = y; corteBase = base - 9;
        float yy = y - rola;
        for (var b : bs) { if (yy + b.altura > y && yy < base) b.desenho.em(g, tx, Math.round(yy), w); yy += b.altura; }
        corteTopo = -1; g.disableScissor();
        if (rolaMax > 0) { int h = Math.max(14, visivel * visivel / total), by = y + Math.round((visivel - h) * rola / rolaMax); g.fill(x + l - 13, y, x + l - 11, y + visivel, 0x30ffffff); g.fill(x + l - 13, by, x + l - 11, by + h, cor); }
    }

    private void paragrafo(List<Bloco> r, String t, int c, int w) {
        var ls = font.split(Component.literal(t), w); 
        if (aperto >= 3 && ls.size() > 1) r.add(new Bloco(10, (g, x, y, q) -> { escrever(g, t, x, y, q, c); zona(x, y, q, 10, "", t); }));
        else for (var s : ls) r.add(new Bloco(10, (g, x, y, q) -> g.text(font, s, x, y, c, false)));
        r.add(new Bloco(4, (g, x, y, q) -> { }));
    }
    private void secao(List<Bloco> r, String t, String lado, int corLado) {
        int sobe = aperto >= 5 ? 2 : 0;
        r.add(new Bloco(aperto >= 5 ? 11 : 15, (g, x, y0, w) -> {
            int y = y0 - sobe, lw = font.width(lado); g.text(font, t, x, y + 3, cor, false);
            if (!lado.isEmpty()) g.text(font, lado, x + w - lw, y + 3, corLado, false);
            int a = x + font.width(t) + 5, b = x + w - lw - (lw > 0 ? 5 : 0); if (b > a) g.fill(a, y + 7, b, y + 8, tom(.30f));
        }));
    }
    private void medida(List<Bloco> r, String t, String v, float parte, int c) {
        r.add(new Bloco(parte >= 0 ? aperto >= 5 ? 15 : 17 : aperto >= 5 ? 10 : 12, (g, x, y, w) -> {
            escrever(g, t, x, y + 1, w - font.width(v) - 6, NEVOA); g.text(font, v, x + w - font.width(v), y + 1, c, false);
            if (parte >= 0) { g.fill(x, y + 11, x + w, y + 14, 0xff0b1c22); g.fill(x, y + 11, x + Math.round(w * Math.clamp(parte, 0f, 1f)), y + 14, c); }
        }, 1, font.width(t) + font.width(v) + 7));
    }
    private static String rotulo(String chave) { return I18n.get("galaxico.bancada." + chave); }

    private List<Bloco> blocos(int w) {
        var r = new ArrayList<Bloco>(); var resto = new LinkedHashMap<String, String>(); var conjunto = new StringBuilder(); int corConjunto = NEVOA;
        for (var e : textos.entrySet()) {
            String ref = e.getKey();
            if (!ref.startsWith("ficha/")) continue;
            if (ref.contains("/conjunto")) { conjunto.append(conjunto.isEmpty() ? "" : " ").append(e.getValue()); continue; }
            if (FORA.stream().anyMatch(ref::contains)) continue;
            resto.merge(ref.replaceAll("/\\d+$", ""), e.getValue(), (a, b) -> a + " " + b);
        }
        if (!conjunto.isEmpty() && (aperto < 5 || !bancada.equals("galaxico_hangar_66"))) paragrafo(r, conjunto.toString(), corConjunto, w);
        hangar(r, w);
        // Melhorias
        var us = serie("u/"); if (us.isEmpty()) us = serie("ficha/mel/opcao/");
        if (!us.isEmpty()) {
            secao(r, rotulo("melhorias"), "", 0);
            for (var u : us) {
                boolean sel = u.ref.startsWith("u/") ? !artes.containsKey(u.ref + "/miolo") : artes.containsKey(u.ref + "/ativa");
                int n = 0, feitos = 0; while (textos.containsKey(u.ref + "/" + n)) { if ((cores.get(u.ref + "/" + n) & 0xffffff) == 0x090e14) feitos++; n++; }
                int niveis = n, tem = feitos;
                r.add(new Bloco(20, (g, x, y, q) -> {
                    boolean s = sob(x, y, q, 18) && u.vivo();
                    moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, q, 18, 5);
                    int fim = x + q - 7;
                    for (int i = niveis - 1; i >= 0; i--) { fim -= 7; g.fill(fim, y + 6, fim + 5, y + 12, i < tem ? cor : 0xff31505c); }
                    escrever(g, u.linha(), x + 7, y + 5, fim - x - 10, sel ? MARFIM : u.vivo() ? s ? -1 : NEVOA : APAGADO);
                    zona(x, y, q, 18, u);
                }, 2, 0));
            }
            for (var u : us) if (u.ref.startsWith("u/") ? !artes.containsKey(u.ref + "/miolo") : artes.containsKey(u.ref + "/ativa")) {
                int i = u.dica.indexOf('\n'); if (i > 0) { r.add(new Bloco(3, (g, x, y, q) -> { })); paragrafo(r, u.dica.substring(i + 1).replaceAll("\nNível.*", "").replace(" · Disponível", "").strip(), MARFIM, w); }
            }
        }
        // Aparências
        var looks = serie("ficha/apa/look/"); int baseLook = 9;
        if (looks.isEmpty()) { looks = serie("ficha/aparencia/look/"); baseLook = 6; }
        if (!looks.isEmpty()) {
            secao(r, rotulo("aparencias"), "", 0);
            for (var t : looks) {
                int slot = baseLook + indice(t); boolean sel = artes.containsKey(t.ref + "/ativo");
                String nm = juntar(t.ref + "/nome"), vs = juntar(t.ref + "/versao");
                r.add(new Bloco(27, (g, x, y, q) -> {
                    boolean s = sob(x, y, q, 25) && t.vivo();
                    moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, q, 25, 5); g.item(icone(slot), x + 5, y + 4);
                    escrever(g, nm, x + 26, y + 4, q - 32, sel ? MARFIM : s ? -1 : NEVOA);
                    escrever(g, vs, x + 26, y + 13, q - 32, vs.contains("BLOQUEAD") ? APAGADO : cor);
                    zona(x, y, q, 25, t);
                }, 2, 0));
            }
            var a = toques.get("ficha/apa/pagina/anterior"); var p = toques.get("ficha/apa/pagina/proxima");
            if (a != null || p != null) r.add(new Bloco(17, (g, x, y, q) -> { seta(g, x + q / 2 - 16, y + 1, "esquerda", a); seta(g, x + q / 2 + 2, y + 1, "direita", p); }));
            for (var t : serie("ficha/apa/escopo/")) {
                boolean sel = artes.containsKey(t.ref + "/ativo");
                r.add(new Bloco(19, (g, x, y, q) -> botao(g, x, y, q, 17, t.linha(), t, false, sel)));
            }
        }
        // Integridade
        String grande = texto("ficha/man/grande", "ficha/reparar/grande");
        if (!grande.isEmpty()) {
            secao(r, rotulo("integridade"), "", 0);
            int v = numero(grande.replace("%", "")), c = misturado(grande);
            medida(r, texto("ficha/man/pontos").isEmpty() ? juntar("ficha/reparar/dur") : texto("ficha/man/pontos"), grande, v / 100f, c);
            String lg = texto("ficha/man/legenda", "ficha/reparar/legenda"); if (!lg.isEmpty()) paragrafo(r, lg, c, w);
        }
        for (var a : artes.keySet()) if (a.startsWith("ficha/tr/cargas/")) { int n = numero(a.substring(16)); medida(r, rotulo("cargas"), n + " / 4", n / 4f, cor); }
        // Números
        String modulo = ""; for (var a : artes.keySet()) if (a.startsWith("ficha/calibrar/comparacao/")) modulo = a.substring(26);
        boolean abriu = false;
        for (var e : List.copyOf(textos.entrySet())) {
            String ref = e.getKey(), id;
            if (ref.startsWith("ficha/planeta/medidor/")) id = "traje." + indiceDe(ref);
            else if (ref.startsWith("ficha/fabricar/medidor/")) id = "jato." + indiceDe(ref);
            else if (ref.matches("ficha/calibrar/comp/\\d")) id = "comp." + modulo + "." + indiceDe(ref);
            else if (ref.startsWith("ficha/extrair/valor/")) id = "extrair." + indiceDe(ref);
            else if (ref.matches("base/dano(/bloqueada)?/valor/\\d")) id = "dano." + indiceDe(ref);
            else continue;
            if (!abriu) { secao(r, rotulo("numeros"), "", 0); abriu = true; }
            float parte = -1; String b = "ficha/fabricar/barra/" + indiceDe(ref) + "/";
            for (var a : artes.keySet()) if (ref.startsWith("ficha/fabricar/medidor/") && a.startsWith(b)) parte = numero(a.substring(b.length())) / 20f;
            String v = e.getValue();
            medida(r, rotulo(id), v, parte, cores.getOrDefault(ref, MARFIM));
        }
        if (abriu) r.add(new Bloco(3, (g, x, y, q) -> { }));
        // Materiais
        var mats = toques.values().stream().filter(t -> MATERIAL.matcher(t.ref).matches()).toList();
        if (!mats.isEmpty()) {
            String prontos = ""; int cp = CORAL;
            for (var e : textos.entrySet()) if (e.getKey().endsWith("prontos")) { var m = Pattern.compile("(\\d+) de (\\d+).*").matcher(e.getValue()); prontos = m.matches() ? m.group(1) + " / " + m.group(2) : e.getValue(); cp = cores.get(e.getKey()); }
            secao(r, textos.containsKey("ficha/secao") ? texto("ficha/secao") : rotulo(bancada.contains("laminas") && !icones.isEmpty() && icones.getFirst().startsWith("extrair") ? "devolve" : "materiais"), prontos, cp);
            int b = baseMateriais(); pecas.clear();
            for (var t : mats) {
                var m = QTD.matcher(t.dica); boolean tem = m.matches();
                String nm = tem ? m.group(1) : t.dica.replace(" · volta ao inventário", ""), origem = tem && m.group(5) != null ? m.group(5) : "";
                int ha = tem ? numero(m.group(2)) : 0, quer = tem ? numero(m.group(3) != null ? m.group(3) : m.group(4)) : 0; boolean ok = !tem || ha >= quer;
                String q = tem ? Math.min(ha, 999) + " / " + quer : ""; int slot = b + indice(t);
                var nl = font.split(Component.literal(nm), w - 32 - font.width(q)); boolean duas = origem.isEmpty() && nl.size() > 1;
                int al = origem.isEmpty() && !duas ? 19 : 23;
                r.add(new Bloco(al + 1, (g, x, y, l) -> {
                    boolean s = sob(x, y, l, al);
                    g.fill(x, y, x + l, y + al, s ? 0xc0142832 : 0x90081318); g.fill(x, y, x + 2, y + al, ok ? MENTA : CORAL);
                    g.item(icone(slot), l < 34 ? x + 3 : x + 5, l < 34 ? y : y + al / 2 - 8);
                    if (!pecas.contains(slot)) pecas.add(slot);
                    if (l < 34) {
                        String c = q.replace(" ", ""); g.nextStratum(); g.text(font, c, Math.max(x + 2, x + l - font.width(c)), y + al - 8, ok ? MENTA : CORAL, true);
                        zona(x, y, l, al, "", nm + "\n" + q, real(slot, nm, false)); return;
                    }
                    if (l < 130) {
                        int qx = l < 80 ? x + 24 : x + 26, qy = l < 80 ? y + al / 2 - 3 : y + al / 2 + 1;
                        if (l >= 80) escrever(g, nm, x + 26, y + al / 2 - 8, l - 29, ok ? MARFIM : NEVOA);
                        g.text(font, l < 80 ? q.replace(" ", "") : q, qx, qy, ok ? MENTA : CORAL, false);
                        zona(x, y, l, al, "", origem.isEmpty() ? nm : nm + "\n" + origem, real(slot, nm, false)); return;
                    }
                    int qw = font.width(q); if (duas) for (int i = 0; i < 2; i++) g.text(font, nl.get(i), x + 26, y + 3 + i * 10, ok ? MARFIM : NEVOA, false);
                    else escrever(g, nm, x + 26, y + (origem.isEmpty() ? 6 : 3), l - 32 - qw, ok ? MARFIM : NEVOA);
                    if (!origem.isEmpty()) escrever(g, origem, x + 26, y + 13, l - 32 - qw, APAGADO);
                    g.text(font, q, x + l - 4 - qw, y + al / 2 - 3, ok ? MENTA : CORAL, false);
                    zona(x, y, l, al, "", font.width(nm) > l - 32 - qw && (!duas || nl.size() > 2) ? nm : "", real(slot, nm, false));
                }, 2, 1));
            }
            r.add(new Bloco(4, (g, x, y, q) -> { }));
        }
        for (int i = 0; i < 2; i++) { String t = juntar("ficha/rota/dep/" + i); if (!t.isBlank()) { secao(r, rotulo("rota." + i), "", 0); paragrafo(r, t, MARFIM, w); } }
        if (!resto.isEmpty() && !mats.isEmpty()) secao(r, rotulo("sobre"), "", 0);
        for (var e : resto.values()) paragrafo(r, e, NEVOA, w);
        return r;
    }
    /** Seções do terminal do hangar, da fabricação de peças e do painel do jetpack. */
    private void hangar(List<Bloco> r, int w) {
        boolean term = bancada.equals("galaxico_terminal_66"), jato = bancada.equals("galaxico_jetpack_66");
        if (!term && !jato && !bancada.equals("galaxico_hangar_66") && !MINERADORA.equals(bancada) && !MELHORIA.equals(bancada)) return;
        for (var a : artes.keySet()) {
            // Avisos que na tela antiga eram parte do desenho.
            String k = a.startsWith("ficha/vazio/") ? a.substring(12) : a.startsWith("ficha/garagem/vazio/") ? "garagem." + a.substring(20) : a.startsWith("ficha/pin/vazio/") ? a.substring(16)
                : a.equals("ficha/integridade") && toques.containsKey("acoes/primario/reparar") && !toques.containsKey("ficha/opcao/0") ? "inteira" : a.equals("ficha/recolher/devolve") || a.equals("ficha/resgate/devolve") || a.equals("ficha/garagem/devolve") ? a.substring(6).replace('/', '.') : "";
            if (k.isEmpty()) continue;
            String aviso = rotulo("hangar." + k); if (!aviso.startsWith("galaxico.")) paragrafo(r, aviso, NEVOA, w);
        }
        if (artes.keySet().stream().anyMatch(a -> a.startsWith("ficha/controles/"))) {
            secao(r, rotulo("hangar.controles"), "", 0);
            boolean mod = artes.containsKey("ficha/controles/1");
            String[][] c = mod ? new String[][] {{"key.galaxico.jetpack_motor", "motor"}, {"key.galaxico.jetpack_hover", "pairar"}, {"key.jump", "subir"}} : new String[][] {{"key.jump", "subir"}};
            for (var v : c) medida(r, rotulo("hangar.tecla." + v[1]), tecla(v[0]), -1, cor);
            if (mod) { r.add(new Bloco(4, (g, x, y, q) -> { })); paragrafo(r, I18n.get("galaxico.bancada.hangar.tecla.painel", tecla("key.sneak"), tecla("key.galaxico.jetpack_motor")), NEVOA, w); }
        }
        if (jato) {
            if (textos.containsKey("ficha/comb/valor")) {
                secao(r, rotulo("hangar.voo"), "", 0);
                for (int i = 0; i < 2; i++) {
                    String n = i == 0 ? "comb" : "int"; int cheios = 0; for (var a : artes.keySet()) if (a.startsWith("ficha/seg/" + i + "/")) cheios++;
                    medida(r, rotulo("hangar." + n), texto("ficha/" + n + "/valor") + texto("ficha/" + n + "/unidade"), cheios / 20f, cores.getOrDefault("ficha/" + n + "/valor", cor));
                    paragrafo(r, texto("ficha/" + n + "/pe/e"), APAGADO, w);
                }
                medida(r, rotulo("hangar.reserva"), texto("ficha/comb/pe/d").replaceFirst("^Reserva ", ""), -1, cores.getOrDefault("ficha/comb/pe/d", MARFIM));
                for (int i = 0; i < 3; i++) { String n = texto("ficha/plaqueta/" + i + "/nota"); medida(r, rotulo("hangar.plaqueta." + i), texto("ficha/plaqueta/" + i + "/valor"), -1, cores.getOrDefault("ficha/plaqueta/" + i + "/valor", MARFIM)); if (!n.isEmpty()) paragrafo(r, n, APAGADO, w); }
            }
            String av = juntar("ficha/aviso"); if (!av.isEmpty()) paragrafo(r, av, artes.containsKey("ficha/aviso/coral") ? CORAL : artes.containsKey("ficha/aviso/ambar") ? OURO : NEVOA, w);
            for (var e : textos.entrySet()) if (e.getKey().startsWith("ficha/mao/")) paragrafo(r, e.getValue(), e.getKey().endsWith("nome") ? MARFIM : NEVOA, w);
            return;
        }
        // Projetos da família, na fabricação de peças
        var projetos = serie("ficha/look/");
        if (projetos.size() > 1 || toques.containsKey("pagina/projetos/proxima")) {
            if (aperto < 5) secao(r, rotulo("hangar.projetos"), "", 0);
            // Grade de ícones: o nome do escolhido já é o título da ficha, e o dos outros aparece ao passar o mouse.
            int cel = Math.min(28, w / Math.min(8, Math.max(6, projetos.size()))), porLinha = w / cel;
            r.add(new Bloco(Math.ceilDiv(projetos.size(), porLinha) * cel, (g, x, y, q) -> {
                for (int i = 0; i < projetos.size(); i++) {
                    var t = projetos.get(i); int cx = x + i % porLinha * cel, cy = y + i / porLinha * cel, l = cel - 1;
                    boolean sel = artes.containsKey(t.ref + "/ativo"), preso = artes.containsKey(t.ref + "/cadeado"), pronto = artes.containsKey(t.ref + "/pronto"), s = sob(cx, cy, l, l) && t.vivo();
                    moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", cx, cy, l, l, 5); g.item(icone(3 + indice(t)), cx + (l - 16) / 2, cy + (l - 16) / 2);
                    if (preso || pronto) { g.nextStratum(); sprite(g, MapaMissoes.arte(preso ? "cadeado" : "certo"), 8, cx + l - 6, cy + l - 6, 4, preso ? NEVOA : MENTA); }
                    zona(cx, cy, l, l, t);
                }
            }));
            paginas(r, "pagina/projetos"); r.add(new Bloco(4, (g, x, y, q) -> { }));
        }
        // Números do berço e comparação das peças
        if (term && textos.containsKey("ficha/medidor/0")) {
            secao(r, rotulo("numeros"), "", 0);
            for (int i = 0; i < 4; i++) { String v = texto("ficha/medidor/" + i); medida(r, rotulo("hangar.medidor." + i), v.replace("/", " / "), i == 0 ? numero(v.replace("%", "")) / 100f : i == 1 ? fracao(v) : -1, cores.getOrDefault("ficha/medidor/" + i, MARFIM)); }
        }
        if (textos.keySet().stream().anyMatch(a -> a.matches("ficha/comp/\\d+/valor"))) {
            secao(r, rotulo("hangar.troca"), "", 0);
            for (int i = 0; i < 6; i++) if (textos.containsKey("ficha/comp/" + i + "/valor")) medida(r, frase(texto("ficha/comp/" + i + "/rotulo")), texto("ficha/comp/" + i + "/valor"), -1, corFinal("ficha/comp/" + i + "/valor"));
            r.add(new Bloco(4, (g, x, y, q) -> { }));
        }
        var chips = textos.entrySet().stream().filter(e -> e.getKey().startsWith("ficha/chip/")).toList();
        if (!chips.isEmpty()) { secao(r, rotulo("numeros"), "", 0); for (var e : chips) { var v = e.getValue().split("\t", 2); medida(r, v[0], v.length > 1 ? v[1] : "", -1, corFinal(e.getKey())); } r.add(new Bloco(4, (g, x, y, q) -> { })); }
        // Peças instaladas
        if (textos.keySet().stream().anyMatch(a -> a.startsWith("ficha/peca/"))) {
            secao(r, rotulo("hangar.pecas"), texto("ficha/montagem/encaixes").replace("ENCAIXES", "").strip(), MARFIM);
            for (int i = 0; i < 10; i++) if (textos.containsKey("ficha/peca/" + i + "/nome")) peca(r, i, juntar("ficha/peca/" + i + "/nome"), frase(texto("ficha/peca/" + i + "/rotulo")), texto("ficha/peca/" + i + "/pct"));
        }
        // Reparo
        if (term && !texto("ficha/grande").isEmpty()) {
            secao(r, rotulo("integridade"), "", 0);
            medida(r, rotulo("hangar.pior"), texto("ficha/grande"), numero(texto("ficha/grande").replace("%", "")) / 100f, misturado(texto("ficha/grande")));
            for (int i = 0; i < 12; i++) if (textos.containsKey("ficha/avaria/" + i + "/nome")) medida(r, texto("ficha/avaria/" + i + "/nome"), texto("ficha/avaria/" + i + "/pct"), -1, misturado(texto("ficha/avaria/" + i + "/pct")));
            paginas(r, "pagina/avarias");
            r.add(new Bloco(4, (g, x, y, q) -> { }));
        }
        for (var t : serie("ficha/opcao/")) {
            boolean sel = artes.containsKey(t.ref + "/ativa"); String nota = juntar(t.ref + "/dica"), preco = texto(t.ref + "/preco");
            r.add(new Bloco(27, (g, x, y, q) -> {
                boolean s = sob(x, y, q, 25) && t.vivo(); int pw = font.width(preco);
                moldura(g, sel ? "botao_sel" : s ? "botao_sob" : "botao", x, y, q, 25, 5);
                escrever(g, t.linha().split(" · ")[0], x + 7, y + 4, q - 18 - pw, sel ? MARFIM : t.vivo() ? s ? -1 : NEVOA : APAGADO); g.text(font, preco, x + q - 6 - pw, y + 4, cores.getOrDefault(t.ref + "/preco", OURO), false);
                escrever(g, nota, x + 7, y + 13, q - 14, APAGADO); zona(x, y, q, 25, "", t.linha() + "\n" + nota); zona(x, y, q, 25, new Toque(t.ref, t.linha() + "\n" + nota, t.chave));
            }));
        }
        for (String q : new String[] {"reparo", "resgate"}) if (textos.containsKey("ficha/recibo/" + q + "/0")) { secao(r, rotulo("hangar.recibo"), "", 0); for (int i = 0; i < 3; i++) medida(r, rotulo("hangar.recibo." + i), texto("ficha/recibo/" + q + "/" + i), -1, cores.getOrDefault("ficha/recibo/" + q + "/" + i, MARFIM)); }
        for (String q : new String[] {"recolher", "garagem"}) if (textos.containsKey("ficha/grade/" + q + "/0")) { secao(r, rotulo("hangar.nave"), "", 0); for (int i = 0; i < 6; i++) if (textos.containsKey("ficha/grade/" + q + "/" + i)) medida(r, rotulo("hangar." + q + "." + i), texto("ficha/grade/" + q + "/" + i), -1, cores.getOrDefault("ficha/grade/" + q + "/" + i, MARFIM)); }
        // Tanque
        if (textos.containsKey("ficha/tanque/antes")) {
            int tem = 0, ganho = 0; for (var a : artes.keySet()) if (a.startsWith("ficha/tanque/barra/")) tem++; else if (a.startsWith("ficha/tanque/ganho/")) ganho++;
            int a0 = tem, a1 = ganho; secao(r, rotulo("hangar.comb"), "", 0);
            medida(r, rotulo("hangar.agora"), texto("ficha/tanque/antes"), a0 / 10f, cor); medida(r, rotulo("hangar.depois"), texto("ficha/tanque/depois").replace("» ", ""), (a0 + a1) / 10f, cores.getOrDefault("ficha/tanque/depois", MENTA));
            r.add(new Bloco(4, (g, x, y, q) -> { })); secao(r, rotulo("hangar.celulas"), texto("ficha/tanque/prontos"), cores.getOrDefault("ficha/tanque/prontos", MARFIM));
            String nm = texto("ficha/tanque/celula/nome"), qt = texto("ficha/tanque/celula/qtd");
            r.add(new Bloco(23, (g, x, y, q) -> { g.fill(x, y, x + q, y + 20, 0x90081318); g.fill(x, y, x + 2, y + 20, cor); g.item(icone(17), x + 5, y + 2); escrever(g, nm, x + 26, y + 6, q - 34 - font.width(qt), MARFIM); g.text(font, qt, x + q - 4 - font.width(qt), y + 6, NEVOA, false); }));
        }
        // Pintura
        var tintas = serie("ficha/cor/");
        if (!tintas.isEmpty()) {
            secao(r, rotulo("hangar.cores"), "", 0); int lado = Math.min(24, w / 8);
            r.add(new Bloco(Math.ceilDiv(tintas.size(), 8) * lado + 4, (g, x, y, q) -> { for (var t : tintas) { int i = indice(t), cx = x + i % 8 * lado, cy = y + i / 8 * lado; boolean s = sob(cx, cy, lado, lado), sel = artes.containsKey(t.ref);
                g.fill(cx + 1, cy + 1, cx + lado - 1, cy + lado - 1, sel ? 0xffffffff : s ? cor : 0xff1d333c); g.fill(cx + 2, cy + 2, cx + lado - 2, cy + lado - 2, 0xff04090c); g.fill(cx + 3, cy + 3, cx + lado - 3, cy + lado - 3, 0xff000000 | hex(t.dica)); zona(cx, cy, lado, lado, t); } }));
            var livre = toques.get("ficha/hex/previa"); var orig = toques.get("ficha/hex/original");
            if (livre != null) r.add(new Bloco(20, (g, x, y, q) -> botao(g, x, y, q, 18, I18n.get("galaxico.bancada.hangar.hex", texto("ficha/hex")), livre, false, false)));
            if (orig != null) r.add(new Bloco(23, (g, x, y, q) -> botao(g, x, y, q, 18, rotulo("hangar.original"), orig, false, false)));
            for (int i = 0; i < 2; i++) { int k = i; Integer am = artes.get("ficha/ad/" + i + "/amostra"); String v = juntar("ficha/ad/" + i);
                r.add(new Bloco(16, (g, x, y, q) -> { String n = rotulo(k == 0 ? "hangar.agora" : "hangar.depois"); int nw = font.width(n); g.text(font, n, x, y + 3, NEVOA, false); int fx = x + nw + 6; if (am != null) { g.fill(fx, y + 1, fx + 12, y + 13, 0xff04090c); g.fill(fx + 1, y + 2, fx + 11, y + 12, am); fx += 16; } escrever(g, v, fx, y + 3, x + q - fx, MARFIM); })); }
        }
    }
    private void paginas(List<Bloco> r, String ref) {
        var a = toques.get(ref + "/anterior"); var p = toques.get(ref + "/proxima"); if (a != null) usados.add(a.ref); if (p != null) usados.add(p.ref);
        if (a != null && a.vivo() || p != null && p.vivo()) r.add(new Bloco(17, (g, x, y, q) -> { seta(g, x + q / 2 - 16, y + 1, "esquerda", a); seta(g, x + q / 2 + 2, y + 1, "direita", p); }));
    }
    private static int hex(String dica) { int i = dica.lastIndexOf('#'); return i < 0 || i + 7 > dica.length() ? 0x808080 : Integer.parseInt(dica.substring(i + 1, i + 7), 16); }
    private static float fracao(String v) { var p = v.split("/"); int b = p.length > 1 ? numero(p[1].strip()) : 0; return b < 1 ? 0 : numero(p[0].strip()) / (float) b; }
    private static String frase(String s) { return s.isEmpty() || !s.equals(s.toUpperCase(Locale.ROOT)) ? s : maiuscula(s); }
    private int corFinal(String ref) { return cores.getOrDefault(ref, MARFIM); }
    private static String tecla(String nome) { for (var k : minecraft().options.keyMappings) if (k.getName().equals(nome)) return k.getTranslatedKeyMessage().getString(); return "?"; }
    private void peca(List<Bloco> r, int i, String nome, String lugar, String pct) {
        r.add(new Bloco(24, (g, x, y, q) -> {
            g.fill(x, y, x + q, y + 22, sob(x, y, q, 22) ? 0xc0142832 : 0x90081318); g.fill(x, y, x + 2, y + 22, misturado(pct)); g.item(icone(5 + i), x + 5, y + 3); int pw = font.width(pct);
            if (q < 130) { escrever(g, nome, x + 26, y + 3, q - 29, MARFIM); g.text(font, pct, x + 26, y + 12, misturado(pct), false); zona(x, y, q, 22, "", nome + "\n" + lugar, real(5 + i, nome, false)); return; }
            escrever(g, nome, x + 26, y + 3, q - 32 - pw, MARFIM); escrever(g, lugar, x + 26, y + 12, q - 32 - pw, APAGADO); g.text(font, pct, x + q - 4 - pw, y + 7, misturado(pct), false);
            zona(x, y, q, 22, "", font.width(nome) > q - 32 - pw ? nome : "", real(5 + i, nome, false));
        }, 2, 0));
    }
    private float rolaE, rolaMaxE;
    /** Berço em uma aba só: reparo, tanque e garagem, cada um com o estado e os botões dele. */
    private List<Bloco> servicos(int w) {
        var r = new ArrayList<Bloco>();
        String pior = texto("servicos/reparo/pior");
        if (!pior.isEmpty()) {
            titulo(r, "reparar", rotulo("servicos.reparo"), pior, misturado(pior), numero(pior.replace("%", "")) / 100f);
            paragrafo(r, texto("servicos/reparo/fala"), cores.getOrDefault("servicos/reparo/fala", NEVOA), w);
            for (int i = 0; i < 2; i++) {
                var m = texto("servicos/reparo/material/" + i).split("\t", 2); if (m.length < 2) continue;
                int c = cores.getOrDefault("servicos/reparo/material/" + i, MARFIM), slot = baseMateriais() + i;
                r.add(new Bloco(20, (g, x, y, q) -> {
                    g.fill(x, y, x + q, y + 18, 0x90081318); g.fill(x, y, x + 2, y + 18, c); g.item(icone(slot), x + 4, y + 1);
                    escrever(g, m[0], x + 23, y + 5, q - 30 - font.width(m[1]), MARFIM); g.text(font, m[1], x + q - 4 - font.width(m[1]), y + 5, c, false);
                    zona(x, y, q, 18, "", m[0], real(slot, m[0], false));
                }, 2, 0));
            }
            servico(r, w, "reparo/materiais", "reparo/pagar");
        }
        String uf = texto("servicos/tanque/valor");
        if (!uf.isEmpty()) {
            titulo(r, "abastecer", rotulo("servicos.tanque"), uf, cores.getOrDefault("servicos/tanque/valor", cor), fracao(uf.replace(" UF", "")));
            paragrafo(r, texto("servicos/tanque/fala"), cores.getOrDefault("servicos/tanque/fala", NEVOA), w);
            servico(r, w, "tanque/uma", "tanque/tudo");
        }
        titulo(r, "recolher", rotulo("servicos.garagem"), "", 0, -1);
        paragrafo(r, texto("servicos/garagem/fala"), cores.getOrDefault("servicos/garagem/fala", NEVOA), w);
        servico(r, w, "garagem/guardar", "garagem/abrir");
        return r;
    }
    private void titulo(List<Bloco> r, String arte, String nome, String valor, int c, float parte) {
        r.add(new Bloco(parte < 0 ? 22 : 24, (g, x, y, w) -> {
            g.item(modelo("galaxico:hangar/" + arte), x, y + 1);
            escrever(g, nome, x + 20, y + 5, w - 24 - font.width(valor), cor); g.text(font, valor, x + w - font.width(valor), y + 5, c, false);
            if (parte >= 0) { g.fill(x + 20, y + 16, x + w, y + 19, 0xff0b1c22); g.fill(x + 20, y + 16, x + 20 + Math.round((w - 20) * Math.clamp(parte, 0f, 1f)), y + 19, c); }
            else g.fill(x + 20, y + 16, x + w, y + 17, tom(.30f));
        }));
    }
    /** Um ou dois botões. Preso continua clicável: o servidor responde o motivo na barra de baixo. */
    private void servico(List<Bloco> r, int w, String... refs) {
        var bs = new ArrayList<Toque>(); for (var ref : refs) { var t = toques.get("servicos/" + ref); if (t != null) bs.add(t); }
        if (bs.isEmpty()) { r.add(new Bloco(5, (g, x, y, q) -> { })); return; }
        boolean lado = bs.stream().allMatch(t -> font.width(t.linha()) + 8 <= w / bs.size() - 2); int n = lado ? bs.size() : 1;
        r.add(new Bloco(Math.ceilDiv(bs.size(), n) * 19 + 7, (g, x, y, q) -> {
            for (int i = 0; i < bs.size(); i++) {
                var t = bs.get(i); int bw = q / n, bx = x + i % n * bw, by = y + i / n * 19, lw = i % n == n - 1 ? q - i % n * bw : bw - 2;
                boolean preso = artes.containsKey(t.ref + "/preso"), s = sob(bx, by, lw, 17);
                moldura(g, s ? "botao_sob" : "botao", bx, by, lw, 17, 5); meio(g, t.linha(), bx + lw / 2, by + 5, lw - 6, preso ? APAGADO : s ? -1 : cor);
                zona(bx, by, lw, 17, t, preso || font.width(t.linha()) > lw - 6 ? t.dica : "", ItemStack.EMPTY);
            }
        }));
    }

    /** Painel do jetpack: o que está nas costas e as cápsulas. */
    private void dorso(GuiGraphicsExtractor g, int x, int y, int w) {
        var d = toques.get("trilho/dorso"); var c = toques.get("trilho/carga"); if (d == null) return;
        usados.add(d.ref); boolean cheio = artes.containsKey("trilho/dorso/cheio"); int k = d.dica.lastIndexOf(" · ");
        g.text(font, rotulo("hangar.costas"), x + 2, y + 3, cor, false); y += 17; moldura(g, "botao", x, y, w, 30, 5);
        if (cheio) g.item(icone(1), x + 7, y + 7);
        int tx = x + (cheio ? 29 : 8); String nome = cheio && k > 0 ? d.dica.substring(0, k) : d.dica, pct = cheio && k > 0 ? d.dica.substring(k + 3) : "";
        escrever(g, nome, tx, y + (pct.isEmpty() ? 11 : 6), x + w - tx - 5, cheio ? MARFIM : APAGADO); if (!pct.isEmpty()) g.text(font, pct, tx, y + 17, misturado(pct), false);
        zona(x, y, w, 30, "", "", cheio ? real(1, nome, false) : ItemStack.EMPTY); y += 38;
        if (c == null) return; usados.add(c.ref); String n = texto("trilho/capsulas");
        g.text(font, rotulo("hangar.capsulas"), x + 2, y + 3, cor, false); y += 17; moldura(g, "botao", x, y, w, 22, 5);
        g.item(CAPSULA.computeIfAbsent("", q -> { var s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("galaxicoequipamentos", "tecnologia/fuel_capsule")); return s; }), x + 6, y + 3);
        escrever(g, n + " " + rotulo("hangar.inventario"), x + 27, y + 7, w - 32, cores.getOrDefault("trilho/capsulas", MARFIM)); zona(x, y, w, 22, "", c.dica);
    }
    private static final Map<String, ItemStack> CAPSULA = new HashMap<>();
    private static int indiceDe(String ref) { return numero(ref.substring(ref.lastIndexOf('/') + 1)); }
    /** Junta um texto que a cena dividiu em linhas. */
    private String juntar(String ref) {
        var s = new StringBuilder();
        for (var e : textos.entrySet()) if (e.getKey().equals(ref) || e.getKey().startsWith(ref + "/")) s.append(s.isEmpty() ? "" : " ").append(e.getValue());
        return s.toString();
    }

    // ---- Centro: o produto ----

    private void centro(GuiGraphicsExtractor g) {
        int a = esquerda(), b = width - direita(), w = b - a, topo = TOPO + 6, base = chao() - 4; float cx = (a + b) / 2f;
        var rota = toques.values().stream().filter(t -> t.ref.startsWith("ficha/rota/no/")).toList();
        String cima = texto("leitura/se"), lado = texto("leitura/sd"), baixo = texto("leitura/ie");
        int y = topo + 4;
        meio(g, cima.isEmpty() || lado.isEmpty() ? cima + lado : cima + " · " + lado, Math.round(cx), y, w - 8, NEVOA);
        if (!rota.isEmpty()) { rota(g, rota, a + 6, topo + 18, w - 12, base - topo - 20); return; }
        celulasMax = MINERADORA.equals(bancada) ? numero("0" + texto("base/abastecer/max")) : 0;
        var tanque = celulasMax > 0 ? toques.get("base/abastecer") : null;
        if (tanque == null) celulasMax = 0; else usados.add(tanque.ref);
        var extras = new ArrayList<Toque>();
        for (var t : toques.values()) if (t.ref.startsWith("base/") && !usados.contains(t.ref) && !t.ref.startsWith("base/slot/") && !t.ref.startsWith("base/pager/") && (t.vivo() || !t.ref.startsWith("base/origem/"))) extras.add(t);
        // Nada que o servidor ofereça pode ficar sem botão, mesmo o que esta tela ainda não conhece.
        for (var t : toques.values()) if (t.vivo() && !usados.contains(t.ref) && !extras.contains(t) && !t.ref.startsWith("ficha/") && !t.ref.startsWith("u/")) extras.add(t);
        // Sem jetpack nas costas não há o que ligar ou guardar: a ficha já diz o que fazer.
        if (bancada.equals("galaxico_jetpack_66")) extras.removeIf(e -> !e.vivo() || !artes.containsKey("trilho/dorso/cheio"));
        if (!extras.isEmpty()) {
            int porLinha = Math.max(1, Math.min(extras.size(), w / 50)), linhas = Math.ceilDiv(extras.size(), porLinha), bw = Math.min(110, (w - 10) / porLinha), ey = base - linhas * 19;
            for (int i = 0; i < extras.size(); i++) {
                var t = extras.get(i); int nl = Math.min(porLinha, extras.size() - i / porLinha * porLinha);
                boolean canal = t.ref.startsWith("base/canal/"), preso = artes.containsKey(t.ref + "/bloqueado") || artes.containsKey(t.ref + "/off");
                int bx = Math.round(cx - nl * bw / 2f) + i % porLinha * bw, by = ey + i / porLinha * 19;
                botao(g, bx, by, bw - 2, 17, curto(t), preso ? new Toque(t.ref, t.dica, "") : t, false, canal ? artes.containsKey(t.ref + "/ativo") : !t.vivo() && !preso);
                // A tinta de cada canal no pé do botão: faixa inteira para a escolha nova, curta para a que já está na nave.
                Integer tinta = canal && !preso ? artes.get(t.ref + "/amostra") : null;
                if (tinta != null) { int fx = artes.containsKey(t.ref + "/nova") ? 4 : (bw - 2) / 2 - 5; g.fill(bx + fx, by + 13, bx + bw - 2 - fx, by + 15, tinta); }
            }
            base = ey - 2;
        }
        if (tanque != null) { base -= 19; abastecer(g, tanque, Math.round(cx), base, w - 10); base -= 2; }
        if (!baixo.isEmpty()) { base -= 12; meio(g, baixo, Math.round(cx), base, w - 8, cor); }
        float cy = (topo + 14 + base) / 2f, r = Math.min(w / 2f - 10, (base - topo - 18) / 2f), t = (System.currentTimeMillis() - aberta) / 1000f;
        if (r < 14) return;
        float brilho = System.currentTimeMillis() - selo < 900 ? 1 - (System.currentTimeMillis() - selo) / 900f : 0;
        r *= .7f + .3f * suave(aberta, 520);
        sprite(g, BRILHO, cx, cy, r * 1.5f, alfa(cor, .28f + .12f * (float) Math.sin(t * 1.8) + .3f * brilho + .1f * forca));
        // Palco: três elipses com luzes em volta do produto.
        for (int k = 0; k < 3; k++) {
            float rx = r * (1.02f - k * .20f), ry = rx * .26f, py = cy + r * .60f; int n = 40 - k * 8;
            for (int i = 0; i < n; i++) {
                double an = i * Math.PI * 2 / n + giro * (k % 2 == 0 ? .12 : -.18);
                float px = cx + (float) Math.cos(an) * rx, pz = py + (float) Math.sin(an) * ry;
                boolean luz = i % (n / 4) == 0; ponto(g, px, pz, luz ? 1.5f : .75f, alfa(luz ? misturar(cor, 0xffffff, .4f) : cor, (Math.sin(an) > 0 ? .85f : .35f) * (luz ? 1 : .7f)));
            }
        }
        if (prodParte >= 0) {
            float feito = prodMs > 0 ? (prodParte + (System.currentTimeMillis() - prodLido) / (float) prodMs) % 1 : prodParte;
            for (int i = 0; i < 72; i++) { double an = i * Math.PI / 36 - Math.PI / 2; ponto(g, cx + (float) Math.cos(an) * r * .98f, cy + (float) Math.sin(an) * r * .98f, 1.2f, i < feito * 72 ? cor : 0x40ffffff); }
            // Lascas e poeira saindo do pé da máquina enquanto ela perfura.
            float raio = r; if (prodMs > 0) particulas(g, 22, 1.1f, t, (i, v, k) -> { int l = i % 2 * 2 - 1; ponto(g, cx + l * raio * (.22f + .5f * k) * (.5f + acaso(i, v, 9)), cy + raio * (.55f - (.5f + .5f * acaso(i, v, 10)) * k + .9f * k * k), 1.5f * (1 - k * .5f), alfa(misturar(cor, 0xffd27a, acaso(i, v, 11)), .8f * (1 - k))); });
        }
        if (cargaVista > .01f || brilho > 0) {
            int n = 72; float parte = brilho > 0 ? 1 : cargaVista, raio = r * (.98f + brilho * .12f);
            for (int i = 0; i < n; i++) { double an = i * Math.PI * 2 / n - Math.PI / 2; ponto(g, cx + (float) Math.cos(an) * raio, cy + (float) Math.sin(an) * raio, 1.2f, i < n * parte ? alfa(brilho > 0 ? 0x78f5b1 : cor, brilho > 0 ? brilho : 1) : 0x40ffffff); }
        }
        g.nextStratum();
        // No Hangar a grade de baixo escolhe a nave; a peça do palco é a do título da ficha.
        if (bancada.equals("galaxico_hangar_66")) { int q = Math.round(r * 1.1f); zona(Math.round(cx) - q / 2, Math.round(cy) - q / 2, q, q, "", "", real(15, texto("ficha/nome"), true)); }
        else for (var p : serie("b/")) if (!p.vivo() && toques.containsKey("b/0")) { int q = Math.round(r * 1.1f); zona(Math.round(cx) - q / 2, Math.round(cy) - q / 2, q, q, "", "", real(63 + indice(p), p.linha(), false)); break; }
        float troca = encaixe(trocado, 340), salto = System.currentTimeMillis() - selo < 500 ? (float) Math.sin((System.currentTimeMillis() - selo) / 500f * Math.PI) * .16f : 0;
        float treme = forca * cargaVista * 1.4f, tx = treme * (float) Math.sin(t * 71), ty = treme * (float) Math.cos(t * 83);
        onda(g, cx, cy, r, trocado, 380, cor, .45f);
        palco[0] = a; palco[1] = topo + 14; palco[2] = b; palco[3] = Math.round(base);
        g.enableScissor(a, topo + 14, b, Math.round(base));
        produto(g, cx + tx, cy - r * .06f + (float) Math.sin(t * 1.6) * 1.5f + ty, r * 1.25f * zoomVisto * Math.max(.05f, .55f + .45f * troca + salto));
        g.disableScissor();
        if (noPalco(mx, my)) {
            meio(g, rotulo("girar"), Math.round(cx), Math.round(base) - 10, w - 8, APAGADO);
            var z = naMira(mx, my); if (z != null && !z.item.isEmpty() && r > 60) meio(g, atalhos(), Math.round(cx), Math.round(base) - 20, w - 8, APAGADO);
        }
        if (forca > .02f || brilho > 0) { g.nextStratum(); trabalho(g, cx, cy, r, t); }
        if (System.currentTimeMillis() - selo < 1300) festa(g, cx, cy, r);
        if (System.currentTimeMillis() - negado < 350) sprite(g, BRILHO, cx, cy, r * 1.3f, alfa(CORAL, .5f * (1 - (System.currentTimeMillis() - negado) / 350f)));
    }

    // ---- Animações do trabalho ----

    /** Anel de luz que se abre a partir do centro. */
    private void onda(GuiGraphicsExtractor g, float cx, float cy, float r, long desde, float ms, int c, float forte) {
        float k = (System.currentTimeMillis() - desde) / ms;
        if (k < 0 || k >= 1) return;
        float raio = r * (.25f + .85f * (1 - (1 - k) * (1 - k)));
        for (int i = 0; i < 48; i++) { double a = i * Math.PI / 24; ponto(g, cx + (float) Math.cos(a) * raio, cy + (float) Math.sin(a) * raio, 1.3f, alfa(c, forte * (1 - k))); }
    }

    /** Número fixo entre 0 e 1 para cada partícula e volta, sem guardar estado. */
    private static float acaso(int i, int volta, int sal) { int h = i * 374761393 + volta * 668265263 + sal * 1274126177; h = (h ^ h >>> 13) * 1103515245; return ((h ^ h >>> 16) & 0xffff) / 65535f; }

    private void trabalho(GuiGraphicsExtractor g, float cx, float cy, float r, float t) {
        float f = forca, base = cy + r * .60f;
        // As peças da receita giram em volta e entram no produto conforme a carga sobe.
        if (cargaVista > .01f && !pecas.isEmpty()) for (int i = 0; i < pecas.size(); i++) {
            float parte = Math.clamp(cargaVista * pecas.size() * .9f - i * .8f, 0f, 1f);
            if (parte >= 1) continue;
            double a = i * Math.PI * 2 / pecas.size() + giro * .22 + parte * 3; float d = r * .95f * (1 - parte * parte), s = Math.min(1.1f, r / 60f) * (1 - .7f * parte);
            float px = cx + (float) Math.cos(a) * d, py = cy + (float) Math.sin(a) * d * .55f;
            sprite(g, BRILHO, px, py, 13 * s, alfa(cor, .5f * f));
            g.pose().pushMatrix(); g.pose().translate(px, py); g.pose().scale(s, s); g.item(icone(pecas.get(i)), -8, -8); g.pose().popMatrix();
        }
        switch (tema()) {
            case "laminas" -> {
                // Feixe de íons subindo pelo produto, com arcos em volta.
                float larg = 1.5f + 2.5f * cargaVista;
                for (int i = 0; i < 26; i++) { float y = base - (base - cy + r * .85f) * i / 25f; ponto(g, cx + (float) Math.sin(i * .9 + t * 22) * larg, y, 1.6f, alfa(i % 4 == 0 ? 0xffffff : cor, .75f * f)); }
                for (int k = 0; k < 2; k++) for (int i = 0; i < 16; i++) { double a = i * .22 + t * (k == 0 ? 5 : -4); ponto(g, cx + (float) Math.cos(a) * r * .62f, cy + (float) Math.sin(a) * r * (.2f + .35f * k), 1.2f, alfa(misturar(cor, 0xffffff, .5f), f * i / 16f)); }
            }
            case "forja" -> {
                // Brasas sobem e, a cada martelada, saem faíscas.
                particulas(g, 26, 1.5f, t, (i, v, k) -> { float x = cx + (acaso(i, v, 1) - .5f) * r * 1.5f + (float) Math.sin(k * 6 + i) * 4; ponto(g, x, base - k * r * 1.35f, 1.4f * (1 - k * .5f), alfa(misturar(0xff5a1e, 0xffd27a, 1 - k), f * (1 - k))); });
                batida(g, cx, cy + r * .28f, r, t, .75f, .08f, 0xffc34d, f);
                float quente = Math.max(0, 1 - (((t - .08f) % .75f + .75f) % .75f) * 4);
                sprite(g, BRILHO, cx, cy + r * .1f, r * .9f, alfa(0xff7a2a, f * (.25f + .45f * quente)));
            }
            case "ferramentas" -> {
                // Esmeril: faíscas tangentes saindo dos dois lados.
                particulas(g, 34, .55f, t, (i, v, k) -> { int l = i % 2 * 2 - 1; float vx = (.35f + acaso(i, v, 2) * .8f) * r, vy = (acaso(i, v, 3) - .75f) * r; ponto(g, cx + l * (r * .30f + vx * k), cy + vy * k + r * .8f * k * k, 1.2f * (1 - k * .4f), alfa(misturar(0xff9a3c, 0xffffff, 1 - k), f * (1 - k))); });
            }
            case "armamentos" -> {
                // Quatro garras fecham no alvo.
                float d = r * (.98f - .42f * cargaVista); int m = Math.round(r * .22f);
                for (int q = 0; q < 4; q++) { int sx = q % 2 * 2 - 1, sy = q / 2 * 2 - 1; for (int i = 0; i <= m; i += 2) { ponto(g, cx + sx * (d - i), cy + sy * d * .8f, 1.3f, alfa(cor, .9f * f)); ponto(g, cx + sx * d, cy + sy * (d * .8f - i), 1.3f, alfa(cor, .9f * f)); } }
                float y = cy + (float) Math.sin(t * 5) * r * .6f;
                for (int i = -20; i <= 20; i++) ponto(g, cx + i / 20f * r * .7f, y, .9f, alfa(CORAL, f * (1 - Math.abs(i) / 21f)));
            }
            case "oficina" -> {
                // Jato saindo por baixo do produto.
                particulas(g, 44, .5f, t, (i, v, k) -> { float x = (acaso(i, v, 4) - .5f) * r * (.16f + .55f * k); ponto(g, cx + x, cy + r * .22f + k * r * .75f, 2.4f * (1 - k * .6f), alfa(k < .3f ? 0xffffff : k < .6f ? cor : 0x3a6cff, f * (1 - k) * (.5f + .5f * cargaVista))); });
                sprite(g, BRILHO, cx, cy + r * .35f, r * .55f, alfa(cor, f * (.35f + .25f * (float) Math.sin(t * 40))));
            }
            case "acabamentos" -> {
                // Névoa de tinta em espiral, trocando de cor.
                for (int i = 0; i < 54; i++) { double a = i * .33 + t * 3.2; float d = r * (.25f + .7f * i / 54f), tom = (i / 54f + t * .4f) % 1; ponto(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d * .7f, 1.7f, alfa(java.awt.Color.HSBtoRGB(tom, .45f, 1) & 0xffffff, f * .75f)); }
            }
            case "hangar" -> {
                // Varredura de estaleiro: uma linha sobe e desce medindo a peça.
                float y = cy + (float) Math.sin(t * 2.4) * r * .75f;
                for (int i = -30; i <= 30; i++) ponto(g, cx + i / 30f * r * .95f, y, i % 5 == 0 ? 1.6f : 1f, alfa(i % 5 == 0 ? 0xffffff : cor, f * (1 - Math.abs(i) / 34f)));
                batida(g, cx, y, r, t, .75f, .2f, 0x9fe8ff, f);
            }
            default -> batida(g, cx, cy + r * .2f, r, t, .5f, .1f, 0xffe08a, f);
        }
    }

    private interface Particula { void em(int i, int volta, float k); }
    private static void particulas(GuiGraphicsExtractor g, int n, float vida, float t, Particula p) {
        for (int i = 0; i < n; i++) { float q = t / vida + i / (float) n; int v = (int) q; p.em(i, v, q - v); }
    }
    /** Golpe repetido no compasso do som de trabalho. */
    private static void batida(GuiGraphicsExtractor g, float cx, float cy, float r, float t, float passo, float atraso, int c, float f) {
        float q = (t - atraso) / passo; int v = (int) Math.floor(q); float k = (q - v) * passo / .4f;
        if (k >= 1) return;
        for (int i = 0; i < 20; i++) {
            double a = -Math.PI * acaso(i, v, 5); float d = r * (.25f + .7f * acaso(i, v, 6)) * k;
            ponto(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d + r * .45f * k * k, 1.4f * (1 - k * .5f), alfa(misturar(c, 0xffffff, 1 - k), f * (1 - k)));
        }
    }

    /** Peça pronta: clarão, duas ondas e centelhas que caem. */
    private void festa(GuiGraphicsExtractor g, float cx, float cy, float r) {
        float k = (System.currentTimeMillis() - selo) / 1300f;
        if (k < .25f) sprite(g, BRILHO, cx, cy, r * 1.6f, alfa(0xffffff, .75f * (1 - k * 4)));
        onda(g, cx, cy, r * 1.05f, selo, 520, 0xffffff, .9f);
        onda(g, cx, cy, r * 1.15f, selo + 130, 700, MENTA, .8f);
        int v = (int) (selo & 0xffff);
        for (int i = 0; i < 46; i++) {
            double a = Math.PI * 2 * i / 46 + acaso(i, v, 7); float d = r * (.35f + .85f * acaso(i, v, 8)) * (1 - (1 - k) * (1 - k));
            int c = i % 3 == 0 ? OURO : i % 3 == 1 ? MENTA : cor;
            ponto(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d + r * .5f * k * k, 1.8f * (1 - k * .6f), alfa(c, 1 - k));
        }
    }
    private static void ponto(GuiGraphicsExtractor g, float x, float y, float r, int c) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(r, r); g.fill(-1, -1, 1, 1, c); g.pose().popMatrix(); }
    private static String curto(Toque t) {
        String d = t.linha();
        if (t.ref.startsWith("base/frente/")) return d.substring(d.lastIndexOf(' ') + 1);
        if (t.ref.startsWith("base/marcha/")) return d.substring(d.lastIndexOf(" · ") + 3);
        if (t.ref.startsWith("base/canal/")) return d.split(" · ")[0];
        if (t.ref.equals("base/abastecer") || t.ref.equals("base/guardar")) return rotulo(t.ref.substring(5));
        if (t.ref.equals("jato/um") || t.ref.equals("jato/tudo")) return rotulo(t.ref.replace('/', '.'));
        if (t.ref.equals("base/acesa")) return I18n.get("galaxico.bancada.acender");
        if (t.ref.equals("base/apagada")) return I18n.get("galaxico.bancada.apagar");
        return d;
    }

    /** O modelo do visor nasce deslocado para o octógono da tela antiga; aqui ele volta para o centro. */
    private void produto(GuiGraphicsExtractor g, float cx, float cy, float lado) {
        var m = visor.get(DataComponents.ITEM_MODEL);
        if (visor.isEmpty() || m != null && m.getPath().contains("vazio")) {
            int grande = switch (bancada) { case "galaxico_terminal_66" -> icone(20).isEmpty() ? 18 : 20; case "galaxico_hangar_66" -> 15; case "galaxico_jetpack_66" -> 3; default -> -1; };
            if (grande > 0) {
                var s = icone(grande); if (s.isEmpty()) return;
                var im = s.get(DataComponents.ITEM_MODEL);
                if (im != null && im.getNamespace().equals("galaxico") && im.getPath().startsWith("hangar/")) { sprite(g, Identifier.fromNamespaceAndPath("galaxico", "textures/item/" + im.getPath() + ".png"), 64, cx, cy, lado * .34f, -1); return; }
                aoVivo(g, s, cx, cy, lado); return;
            }
            for (var t : serie("b/")) if (!t.vivo()) {
                aoVivo(g, icone(63 + indice(t)), cx, cy, lado); return;
            }
            // Bancada de Ferramentas: a prateleira tem outro nome e começa no ícone 8.
            for (var t : serie("base/slot/")) if (!t.vivo()) { aoVivo(g, icone(8 + indice(t)), cx, cy, lado); return; }
            return;
        }
        // Nave do hangar: o mod monta a mesma que voa, com a terciária. Sem os modelos no item, fica a do pacote.
        if (m != null && m.getPath().endsWith("/nave66") && br.com.galaxico.cliente.jetpack.NaveVitrine.serve(visor.get(DataComponents.CUSTOM_MODEL_DATA))) {
            var nave = visor.copy(); nave.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("galaxico_bancada_66_hangar", "nave66"));
            aoVivo(g, nave, cx, cy, lado); return;
        }
        if (m == null || !m.getNamespace().equals("galaxico_visor_66")) { aoVivo(g, visor, cx, cy, lado); return; }
        float e = lado / 58;
        g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().scale(e, e);
        g.pose().translate(VISOR_X, VISOR_Y);
        g.item(visor, 0, 0); g.pose().popMatrix();
    }
    /** Item sem peça de visor (os Marcos de Colônia, por exemplo): gira o próprio modelo dele. */
    static void aoVivo(GuiGraphicsExtractor g, ItemStack item, float cx, float cy, float lado) {
        var m = item.get(DataComponents.ITEM_MODEL); if (m == null) return;
        var s = item.copy(); s.set(DataComponents.ITEM_MODEL, Vitrine.modelo(m)); float e = lado / 58;
        g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().scale(e, e); g.item(s, -8, -8); g.pose().popMatrix();
    }
    private static final float VISOR_X = 74.5f, VISOR_Y = 122f;

    /** Rota de montagem no desenho do mapa: mesa comum, Montagem e as sete estações. */
    private void rota(GuiGraphicsExtractor g, List<Toque> nos, int x, int y, int w, int h) {
        var fim = new ArrayList<Toque>(); Toque mesa = null, montagem = null;
        for (var t : nos) { if (t.ref.endsWith("/mesa")) mesa = t; else if (t.ref.endsWith("/montagem")) montagem = t; else fim.add(t); }
        float cy = y + h / 2f, x1 = x + 12, x2 = x + Math.max(44, w * .30f), x3 = x + Math.max(80, w * .52f), passo = h / (float) Math.max(1, fim.size());
        linha(g, x1, cy, x2, cy, true);
        for (int i = 0; i < fim.size(); i++) { float ny = y + passo * (i + .5f); linha(g, x2, cy, x3, ny, !estadoNo(fim.get(i)).equals("bloqueada")); }
        g.nextStratum();
        if (mesa != null) no(g, mesa, x1, cy, 8, 0, "");
        if (montagem != null) no(g, montagem, x2, cy, 11, 0, "");
        for (int i = 0; i < fim.size(); i++) no(g, fim.get(i), x3, y + passo * (i + .5f), 8, Math.round(x + w - x3 - 12), fim.get(i).dica.replaceFirst("^(Bancada|Forja|Oficina|Ateliê) d[eo] ", ""));
    }
    private String estadoNo(Toque t) { for (var a : artes.keySet()) if (a.startsWith(t.ref + "/")) return a.substring(t.ref.length() + 1).split("/")[0]; return "montada"; }
    private void linha(GuiGraphicsExtractor g, float a, float b, float c, float d, boolean viva) {
        int n = Math.max(2, Math.round((float) Math.hypot(c - a, d - b) / 5)); float luz = System.currentTimeMillis() % 1800 / 1800f * n;
        for (int i = 0; i <= n; i++) ponto(g, a + (c - a) * i / n, b + (d - b) * i / n, viva && Math.abs(i - luz) < 1 ? 1.5f : .8f, viva ? Math.abs(i - luz) < 1 ? -1 : cor : 0xff33454f);
    }
    private void no(GuiGraphicsExtractor g, Toque t, float x, float y, float r, int lw, String t2) {
        String e = estadoNo(t); boolean sel = !t.vivo() && !t.ref.endsWith("/mesa"), s = sob(Math.round(x - r - 2), Math.round(y - r - 2), Math.round(r * 2 + 4) + lw, Math.round(r * 2 + 4));
        int c = e.equals("montada") ? MENTA : e.equals("pronta") ? OURO : e.equals("bloqueada") ? APAGADO : cor;
        String forma = t.ref.endsWith("/montagem") ? "principal" : "ponte"; if (s) r *= 1.15f;
        sprite(g, BRILHO, x, y, r * 2.2f, alfa(c, .4f)); sprite(g, MapaMissoes.arte("corpo_" + forma), 32, x, y, r + 1, 0xff04090c);
        sprite(g, MapaMissoes.arte((e.equals("montada") ? "cheio_" : "traco_") + forma), 32, x, y, r, c);
        if (sel) sprite(g, ANEL, x, y, r * 1.5f, MARFIM);
        if (!t2.isEmpty()) escrever(g, t2, Math.round(x + r + 6), Math.round(y) - 4, lw, sel ? MARFIM : s ? -1 : c);
        zona(Math.round(x - r - 2), Math.round(y - r - 2), Math.round(r * 2 + 4) + lw, Math.round(r * 2 + 4), t);
    }

    // ---- Barra de baixo ----

    private void rodape(GuiGraphicsExtractor g) {
        int y = chao(), h = BARRA - 3;
        moldura(g, "painel", 3, y, width - 6, h, 14);
        int fim = width - 12; Toque p = null, dev = null;
        for (var t : toques.values()) {
            if (t.ref.startsWith("acoes/") && t.ref.contains("primario")) p = t;
            else if (t.ref.startsWith("acoes/") && t.ref.contains("secundario") || t.ref.equals("acoes/estado") || t.ref.equals("estado")) dev = t;
        }
        if (dev != null) usados.add(dev.ref);
        if (p != null) {
            boolean livre = false; for (var a : artes.keySet()) if (a.startsWith("acoes/") && a.endsWith("/livre") && !a.contains("devolver")) livre = true;
            int bw = Math.clamp(font.width(p.dica) + 30, 110, Math.max(110, width * 34 / 100)), bh = 21, by = y + (h - bh) / 2; fim -= bw;
            if (livre) botao(g, fim, by, bw, bh, p.dica, p, true, false);
            else {
                boolean s = sob(fim, by, bw, bh); moldura(g, s ? "botao_sob" : "botao", fim, by, bw, bh, 5);
                sprite(g, MapaMissoes.arte("cadeado"), 8, fim + 11, by + bh / 2f, 4, APAGADO); meio(g, p.dica, fim + bw / 2 + 6, by + 7, bw - 26, APAGADO);
                zona(fim, by, bw, bh, p, "", ItemStack.EMPTY);
            }
            if (cargaVista > .01f) { int cw = Math.round((bw - 8) * cargaVista); g.fill(fim + 4, by + bh - 5, fim + bw - 4, by + bh - 3, 0xff04090c); g.fill(fim + 4, by + bh - 5, fim + 4 + cw, by + bh - 3, OURO); }
            fim -= 5;
        }
        if (dev != null && dev.vivo()) { int bw = Math.min(font.width(dev.dica) + 14, 120); fim -= bw; botao(g, fim, y + (h - 21) / 2, bw, 21, dev.dica, dev, false, false); fim -= 5; }
        var s = new StringBuilder(); int c = NEVOA;
        for (var e : textos.entrySet()) if (e.getKey().contains("estado/")) { if (s.isEmpty()) c = cores.get(e.getKey()); s.append(s.isEmpty() ? "" : " ").append(e.getValue()); }
        if (System.currentTimeMillis() < recadoAte) { s = new StringBuilder(recado); c = OURO; }
        int w = fim - 28; var ls = font.split(Component.literal(s.toString()), w); int n = Math.min(ls.size(), 2), ty = y + (h - n * 10) / 2 + 1;
        g.fill(11, y + 9, 13, y + h - 9, c);
        for (int i = 0; i < n; i++) g.text(font, ls.get(i), 18, ty + i * 10, c, false);
        if (ls.size() > 2) g.text(font, "…", 18 + font.width(ls.get(1)) + 1, ty + 10, c, false);
        if (ls.size() > 2) zona(11, y + 4, w, h - 8, "", s.toString());
    }

    private void dica(GuiGraphicsExtractor g, String t) {
        var ls = font.split(Component.literal(t), 190); int w = 0; for (var l : ls) w = Math.max(w, font.width(l));
        int h = ls.size() * 10 + 13, x = Math.clamp(mx + 10, 2, Math.max(2, width - w - 18)), y = my + 14 + h > height ? Math.max(2, my - h - 6) : my + 14;
        moldura(g, "caixa", x, y, w + 16, h, 6);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), x + 8, y + 7 + i * 10, i == 0 ? MARFIM : NEVOA, false);
    }
}
