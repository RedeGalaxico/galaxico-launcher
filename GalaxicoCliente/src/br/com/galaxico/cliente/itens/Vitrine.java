package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.armadura.Desenho;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.movel.Movel;
import br.com.galaxico.cliente.jetpack.JatoVitrine;
import br.com.galaxico.cliente.jetpack.NaveVitrine;
import br.com.galaxico.cliente.mixin.CamadaItemAccessor;
import br.com.galaxico.cliente.mixin.ItemEstadoAccessor;
import br.com.galaxico.cliente.mixin.ItemStateAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Visor das bancadas. O pacote só consegue mostrar uma imagem ou uma versão da peça feita de retângulos. Com o mod, armaduras e
 * jetpacks aparecem ali com a mesma malha que vai no corpo, girando devagar e com o motor no estado escolhido na Oficina. Sabres,
 * empunhaduras e cristais usam a malha da mão. Todo o resto gira o próprio modelo do item, então item novo ou refeito aparece certo
 * sem nenhum arquivo a mais. O mouse gira, inclina e aproxima: {@link #arrastar}.
 */
public final class Vitrine implements SpecialModelRenderer<Vitrine.Peca> {
    private static final Vitrine INSTANCIA = new Vitrine();
    private static final Pattern CAMINHO = Pattern.compile(
        "(?:visor|estado/([a-z0-9_]+))/galaxicoequipamentos/(?:jetpack/(ignea|umbra|aster)(?:_v(\\d+))?|([a-z]+)(?:/v(\\d+))?/(helmet|chestplate|leggings|boots))");
    /** galaxico:vitrine/<namespace>/<caminho>: o item sem peça de visor, no modelo em uso. */
    private static final String AO_VIVO = "vitrine/";
    /** Itens do hangar que mostram a nave inteira. */
    private static final java.util.Set<String> NAVES = java.util.Set.of("nave66", "pintura66");
    private static final Pattern LAMINA = Pattern.compile("(?:visor|estado/(acesa|apagada)_([a-z]+))/ecoitems/((?:[a-z0-9_]+/)*[a-z0-9_]+)");
    /** Largura e altura da área do visor, em blocos: as mesmas 58 unidades das peças do pacote. */
    private static final float AREA = 58 / 16f;
    private static final List<String> PECAS = List.of("helmet", "chestplate", "leggings", "boots");
    private static final Map<Object, Peca> PRONTAS = new HashMap<>();
    /** Uma volta a cada seis segundos. */
    private static final double VOLTA = 6e9;
    private static ItemStack desvio;
    /** Câmera do visor: voltas já dadas, inclinação a mais, em radianos, e até quando o giro automático espera o mouse. */
    private static double voltas;
    private static float inclina, ritmo = 1;
    private static long visto, espera;

    /** Movimento do mouse em pixels da interface. */
    public static void arrastar(double dx, double dy) {
        voltas += dx * .012 / (Math.PI * 2);
        inclina = Math.clamp(inclina + (float) dy * .012f, -1.3f, 1.3f);
        ritmo = 0;
        espera = System.nanoTime() + 1_500_000_000L;
    }
    public static void endireitar() { inclina = 0; ritmo = 1; espera = 0; }
    private static double fase() {
        long agora = System.nanoTime();
        double dt = Math.min(.1e9, agora - visto);
        visto = agora;
        if (agora > espera) ritmo += (1 - ritmo) * (float) Math.min(1, dt / 5e8);
        voltas += dt / VOLTA * ritmo;
        return voltas - Math.floor(voltas);
    }

    /** Ângulos medidos por volta. Entre dois deles o centro é interpolado. */
    private static final int ANGULOS = 24;

    /** centro e lado: onde a peça do pacote fica no visor. meios: centro da silhueta em cada ângulo da volta. */
    static final class Peca {
        Modelo armadura;
        int lugar;
        JatoVitrine jato;
        SabreNovo sabre;
        NaveVitrine nave;
        ItemStackRenderState item;
        /** Desfaz a pose que o pacote deu ao item, para ele girar em pé. */
        final Matrix4f base = new Matrix4f();
        final Vector3f centro = new Vector3f();
        final Vector3f[] meios = new Vector3f[ANGULOS];
        float lado, escala, largura;
        Vector3fc[] pontos;
    }

    private Vitrine() {}

    public static void esquecer() { PRONTAS.clear(); }

    public static boolean trocar(ItemModelResolver resolvedor, ItemStackRenderState estado, ItemStack pilha, ItemDisplayContext ctx,
                                 Level mundo, ItemOwner dono, int semente) {
        if (ctx != ItemDisplayContext.GUI || pilha == desvio || pilha.isEmpty()) return false;
        var id = pilha.get(DataComponents.ITEM_MODEL);
        if (id == null || !id.getNamespace().startsWith("galaxico")) return false;
        if (id.getNamespace().equals("galaxico") && id.getPath().startsWith(AO_VIVO)) return aoVivo(resolvedor, estado, pilha, id, mundo, dono, semente);
        if (!id.getNamespace().equals("galaxico_visor_66") || id.getPath().contains("vazio")) return false;
        var propria = PRONTAS.containsKey(id) ? PRONTAS.get(id) : criar(id);
        if (propria == null || propria.armadura != null && !Opcoes.armaduras3d) {
            var chave = chave(pilha, id);
            propria = PRONTAS.get(chave);
            if (propria == null) PRONTAS.put(chave, propria = doPacote(resolvedor, pilha, id, mundo, dono, semente));
        }
        var peca = propria;
        var acesso = (ItemStateAccessor) estado;
        int antes = acesso.galaxico$camadas();
        desvio = pilha;
        try {
            resolvedor.appendItemLayers(estado, pilha, ctx, mundo, dono, semente);
        } finally {
            desvio = null;
        }
        // A primeira camada só marca a área do visor. Sem ela ou sem a peça, o pacote é outro e fica como está.
        if (acesso.galaxico$camadas() < antes + 2) return true;
        if (peca.lado == 0 && !medir((ItemEstadoAccessor) estado, antes, peca)) return true;
        acesso.galaxico$camadas(antes + 1);
        var camada = estado.newLayer();
        camada.clear();
        camada.setUsesBlockLight(true);
        camada.setItemTransform(ItemTransform.NO_TRANSFORM);
        camada.setExtents(() -> peca.pontos);
        camada.setupSpecialModel(INSTANCIA, peca);
        estado.appendModelIdentityElement(peca);
        estado.setAnimated();
        return true;
    }

    /** O modelo que a tela pede para um item sem peça de visor. */
    public static Identifier modelo(Identifier item) { return Identifier.fromNamespaceAndPath("galaxico", AO_VIVO + item.getNamespace() + "/" + item.getPath()); }

    private static boolean aoVivo(ItemModelResolver resolvedor, ItemStackRenderState estado, ItemStack pilha, Identifier id, Level mundo, ItemOwner dono, int semente) {
        var chave = chave(pilha, id);
        var peca = PRONTAS.get(chave);
        if (peca == null) {
            var partes = id.getPath().substring(AO_VIVO.length()).split("/", 2);
            var item = pilha.copy();
            item.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(partes[0], partes[1]));
            var nave = NAVES.contains(partes[1]) ? NaveVitrine.de(pilha.get(DataComponents.CUSTOM_MODEL_DATA)) : null;
            if (nave == null) peca = doItem(resolvedor, item, mundo, semente);
            else {
                peca = new Peca();
                peca.nave = nave;
                peca.escala = 1 / enquadrar(peca, 1.12f, 1);
                // Cada combinação experimentada vira uma peça nova; as antigas não voltam.
                PRONTAS.values().removeIf(p -> p != null && p.nave != null);
            }
            peca.centro.set(.5f);
            peca.lado = (peca.nave != null ? 1.3f : .9f) * AREA;
            peca.pontos = new Vector3fc[]{new Vector3f(.5f - AREA * .75f), new Vector3f(.5f + AREA * .75f)};
            PRONTAS.put(chave, peca);
        }
        var ultima = peca;
        var camada = estado.newLayer();
        camada.clear();
        camada.setUsesBlockLight(true);
        camada.setItemTransform(ItemTransform.NO_TRANSFORM);
        camada.setExtents(() -> ultima.pontos);
        camada.setupSpecialModel(INSTANCIA, ultima);
        estado.appendModelIdentityElement(ultima);
        estado.setAnimated();
        estado.setOversizedInGui(true);
        return true;
    }

    /** O mesmo modelo muda com a pintura da nave e com o lado do motor. */
    private static Object chave(ItemStack pilha, Identifier id) {
        return java.util.Arrays.asList(id, pilha.get(DataComponents.CUSTOM_MODEL_DATA), pilha.get(DataComponents.DYED_COLOR));
    }

    /** Peças de nave usam o visor do pacote, que já traz a pintura; os outros itens, o modelo de verdade. */
    private static Peca doPacote(ItemModelResolver resolvedor, ItemStack pilha, Identifier id, Level mundo, ItemOwner dono, int semente) {
        var partes = id.getPath().replaceFirst("^(visor|estado/[^/]+)/", "").split("/", 2);
        if (partes.length == 2 && !partes[1].startsWith("hangar/") && !partes[0].startsWith("galaxico_bancada")) {
            var original = partes[0].equals("eco") ? Identifier.fromNamespaceAndPath("galaxicoequipamentos", "materiais/" + partes[1]) : Identifier.fromNamespaceAndPath(partes[0], partes[1]);
            if (net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(original.withPath(c -> "items/" + c + ".json")).isPresent()) {
                var item = pilha.copy();
                item.set(DataComponents.ITEM_MODEL, original);
                return doItem(resolvedor, item, mundo, semente);
            }
        }
        var p = new Peca();
        p.item = new ItemStackRenderState();
        var antes = desvio;
        desvio = pilha;
        try { resolvedor.appendItemLayers(p.item, pilha, ItemDisplayContext.GUI, mundo, dono, semente); } finally { desvio = antes; }
        var camadas = (ItemEstadoAccessor) p.item;
        // A primeira camada só marca a área do visor.
        if (camadas.gx$usadas() > 0) camadas.gx$camadas()[0].clear();
        return pronta(p);
    }

    /** Sem dono: em nome do jogador, todos os itens 3D do mod dividiriam uma pose só, e cada peça guardada viraria a última montada. */
    private static Peca doItem(ItemModelResolver resolvedor, ItemStack item, Level mundo, int semente) {
        var p = new Peca();
        p.item = new ItemStackRenderState();
        resolvedor.appendItemLayers(p.item, item, ItemDisplayContext.FIXED, mundo, null, semente);
        return pronta(p);
    }

    private static Peca pronta(Peca p) {
        var camadas = (ItemEstadoAccessor) p.item;
        // Cada osso pode ter o próprio giro; a pose do conjunto é a que mais se repete.
        var votos = new HashMap<List<Integer>, Integer>();
        int melhor = 0;
        for (int i = 0; i < camadas.gx$usadas(); i++) {
            camadas.gx$camadas()[i].setItemTransform(ItemTransform.NO_TRANSFORM);
            var c = (CamadaItemAccessor) camadas.gx$camadas()[i];
            if (c.gx$faces().all().isEmpty()) continue;
            var q = new Matrix4f(c.gx$ajuste()).getNormalizedRotation(new org.joml.Quaternionf());
            if (q.w < 0) q.mul(-1);
            int n = votos.merge(List.of(Math.round(q.x * 100), Math.round(q.y * 100), Math.round(q.z * 100), Math.round(q.w * 100)), 1, Integer::sum);
            if (n > melhor) { melhor = n; p.base.rotation(q.invert()); }
        }
        p.escala = 1 / enquadrar(p, 1.12f, 1);
        return p;
    }

    /** Lado do quadro que contém a peça em toda a volta. */
    private static float enquadrar(Peca p, float folgaAltura, float folgaLargura) {
        float altura = medirVolta(p);
        return Math.max(1e-3f, Math.max(altura * folgaAltura, p.largura * folgaLargura));
    }

    private static Peca criar(Identifier id) {
        Peca p = null;
        var s = LAMINA.matcher(id.getPath());
        if (s.matches()) {
            var item = Identifier.fromNamespaceAndPath("ecoitems", s.group(3));
            var solto = SabreModelo.cristal(item);
            var punho = SabreModelo.punho(item);
            if (solto != null || punho != null) {
                p = new Peca();
                p.sabre = SabreNovo.exposto(punho, solto != null ? solto : s.group(2) == null ? null : SabreModelo.cristal(s.group(2)), "acesa".equals(s.group(1)));
                p.escala = 1 / enquadrar(p, 1, .92f);
            }
            PRONTAS.put(id, p);
            return p;
        }
        var m = CAMINHO.matcher(id.getPath());
        if (m.matches()) try {
            var nova = new Peca();
            var a = new Vector3f(Float.MAX_VALUE);
            var b = new Vector3f(-Float.MAX_VALUE);
            float[] raio = {0};
            if (m.group(2) != null) {
                int fogo = m.group(1) != null && m.group(1).matches("fogo[0-3]") ? m.group(1).charAt(4) - '0' : 0;
                nova.jato = JatoVitrine.de(m.group(2), m.group(3) == null ? 1 : Integer.parseInt(m.group(3)), fogo);
                nova.jato.medir(new Matrix4f(), a, b);
            } else {
                nova.lugar = PECAS.indexOf(m.group(6));
                nova.armadura = Modelo.carregar(m.group(4) + "_" + (m.group(5) == null ? "1" : m.group(5)));
                if (nova.armadura != null) nova.armadura.medir(nova.lugar, ossos(nova), a, b);
            }
            if (a.x < b.x) {
                float altura = medirVolta(nova);
                float largura = (float) Math.hypot(b.x - a.x, b.z - a.z);
                // Cabe no visor em qualquer ponto da volta, e a base para acima da placa "Bloqueado".
                nova.escala = 1 / Math.max(altura * 1.16f, largura * .94f);
                p = nova;
            }
        } catch (RuntimeException falha) {
            System.err.println("[Galáxico] visor " + id + ": " + falha);
        }
        PRONTAS.put(id, p);
        return p;
    }

    /** Uma peça assimétrica anda de lado quando gira em torno do meio da caixa. O centro da silhueta de cada ângulo corrige isso. Devolve a maior altura vista na volta. */
    private static float medirVolta(Peca p) {
        float altura = 0;
        p.largura = 0;
        for (int i = 0; i < ANGULOS; i++) {
            var a = new Vector3f(Float.MAX_VALUE);
            var b = new Vector3f(-Float.MAX_VALUE);
            var vista = vista(p, i / (double) ANGULOS);
            if (p.jato != null) p.jato.medir(vista, a, b);
            else if (p.nave != null) p.nave.medir(vista, a, b);
            else if (p.sabre != null) p.sabre.medir(vista.scale(1 / 16f, new Matrix4f()), a, b);
            else if (p.item != null) medirItem(p.item, vista, a, b);
            else {
                var ossos = ossos(p);
                var vistos = new Matrix4f[ossos.length];
                for (int o = 0; o < ossos.length; o++) if (ossos[o] != null) vistos[o] = vista.mul(ossos[o], new Matrix4f());
                p.armadura.medir(p.lugar, vistos, a, b);
            }
            if (a.x > b.x) { a.set(0); b.set(1); }
            altura = Math.max(altura, b.y - a.y);
            p.largura = Math.max(p.largura, b.x - a.x);
            p.meios[i] = a.add(b).mul(.5f);
        }
        return altura;
    }

    /** Os eixos do boneco têm Y para baixo e a frente em -Z. A armadura começa de frente e o jetpack mostra o motor. */
    private static Matrix4f vista(Peca p, double fase) {
        float volta = (float) (fase * Math.PI * 2);
        // Sabre deitado na diagonal, girando em torno do próprio eixo; cristal e demais itens de pé, vistos um pouco de cima.
        if (p.sabre != null && p.sabre.P != null) return new Matrix4f().rotateX(.15f).rotateZ((float) -Math.PI / 4).rotateY(volta);
        if (p.nave != null) return new Matrix4f().rotateX(.42f).rotateY(volta + .5f);
        if (p.sabre != null || p.item != null) return new Matrix4f().rotateX(p.item != null ? .42f : .2f).rotateY(volta + .5f).mul(p.base);
        return new Matrix4f().rotateX(.2f).rotateY((float) (fase * Math.PI * 2 + (p.jato == null ? Math.PI : 0) + .5)).rotateZ((float) Math.PI);
    }

    /** A camada invisível do pacote marca a área do visor. A peça ocupa a parte livre dela, e a profundidade vem da peça do pacote. */
    private static boolean medir(ItemEstadoAccessor estado, int area, Peca p) {
        var fundo = caixa(estado, area + 1, estado.gx$usadas());
        var visor = caixa(estado, area, area + 1);
        if (fundo == null || visor == null) return false;
        p.centro.set((visor[0].x + visor[1].x) / 2, (visor[0].y + visor[1].y) / 2, (fundo[0].z + fundo[1].z) / 2);
        p.lado = (p.item != null ? .8f : .64f) * Math.min(visor[1].x - visor[0].x, visor[1].y - visor[0].y);
        // Folga em volta: inclinada pelo mouse, a peça ocupa mais do que na volta normal.
        var meia = new Vector3f(visor[1]).sub(visor[0]).mul(.25f);
        p.pontos = new Vector3fc[]{visor[0].sub(meia), visor[1].add(meia)};
        return p.lado > 0;
    }

    /** As camadas desenham meio bloco para trás, como em qualquer item. */
    private static void medirItem(ItemStackRenderState item, Matrix4f vista, Vector3f a, Vector3f b) {
        var e = (ItemEstadoAccessor) item;
        var v = new Vector3f();
        for (int i = 0; i < e.gx$usadas(); i++) {
            var c = (CamadaItemAccessor) e.gx$camadas()[i];
            var ajuste = new Matrix4f(vista).translate(-.5f, -.5f, -.5f).mul(c.gx$ajuste());
            for (var q : c.gx$faces().all()) for (int k = 0; k < 4; k++) { ajuste.transformPosition(q.position(k), v); a.min(v); b.max(v); }
            if (c.gx$especial() != null) for (var q : c.gx$cantos().get()) { ajuste.transformPosition(q, v); a.min(v); b.max(v); }
        }
    }

    private static Vector3f[] caixa(ItemEstadoAccessor estado, int de, int ate) {
        var a = new Vector3f(Float.MAX_VALUE);
        var b = new Vector3f(-Float.MAX_VALUE);
        var v = new Vector3f();
        for (int i = de; i < ate; i++) {
            var c = (CamadaItemAccessor) estado.gx$camadas()[i];
            for (var q : c.gx$faces().all()) for (int k = 0; k < 4; k++) {
                c.gx$ajuste().transformPosition(q.position(k), v);
                a.min(v);
                b.max(v);
            }
        }
        return a.x < b.x ? new Vector3f[]{a, b} : null;
    }

    private static final Matrix4f[] CORPO = {new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f()};

    private static Matrix4f[] ossos(Peca p) {
        var juntas = new float[6];
        Movel movel = null;
        if (p.armadura.movel && (movel = Movel.parado(p.armadura)) != null) movel.posar(CORPO, juntas, null);
        return p.armadura.matrizes(p.lugar, CORPO, juntas, null, System.nanoTime() / 50_000_000L % 100_000, null, movel);
    }

    @Override public Peca extractArgument(ItemStack pilha) { return null; }
    @Override public void getExtents(Consumer<Vector3fc> saida) { }

    @Override
    public void submit(Peca p, PoseStack pilha, SubmitNodeCollector fila, int luz, int camada, boolean encanto, int contorno) {
        if (p == null) return;
        double fase = fase();
        pilha.pushPose();
        pilha.translate(p.centro.x, p.centro.y, p.centro.z);
        int i = (int) (fase * ANGULOS);
        var meio = p.meios[i].lerp(p.meios[(i + 1) % ANGULOS], (float) (fase * ANGULOS - i), new Vector3f());
        pilha.mulPose(new Matrix4f().scale(p.lado * p.escala).rotateX(inclina).translate(meio.negate()).mul(vista(p, fase)));
        if (p.jato != null) p.jato.desenhar(pilha, fila, luz, camada);
        else if (p.nave != null) p.nave.desenhar(pilha, fila, luz);
        else if (p.item != null) p.item.submit(pilha, fila, luz, camada, contorno);
        else if (p.sabre != null) {
            p.sabre.tempo = System.nanoTime() % 1_000_000_000_000L / 1e9f;
            pilha.scale(1 / 16f, 1 / 16f, 1 / 16f);
            if (p.sabre.P == null) p.sabre.cristalSolto(pilha, fila, luz);
            else p.sabre.desenhar(pilha, fila, luz, false, false, 0, true);
        }
        else Desenho.enviar(p.armadura, p.lugar, ossos(p), pilha, fila, luz, camada, encanto);
        pilha.popPose();
    }
}
