package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.armadura.Desenho;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.movel.Movel;
import br.com.galaxico.cliente.jetpack.JatoVitrine;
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
 * jetpacks aparecem ali com a mesma malha que vai no corpo, girando devagar e com o motor no estado escolhido na Oficina.
 */
public final class Vitrine implements SpecialModelRenderer<Vitrine.Peca> {
    private static final Vitrine INSTANCIA = new Vitrine();
    private static final Pattern CAMINHO = Pattern.compile(
        "(?:visor|estado/([a-z0-9_]+))/galaxicoequipamentos/(?:jetpack/(ignea|umbra|aster)(?:_v(\\d+))?|([a-z]+)(?:/v(\\d+))?/(helmet|chestplate|leggings|boots))");
    private static final List<String> PECAS = List.of("helmet", "chestplate", "leggings", "boots");
    private static final Map<Identifier, Peca> PRONTAS = new HashMap<>();
    /** Uma volta a cada seis segundos. */
    private static final double VOLTA = 6e9;
    private static ItemStack desvio;

    /** Ângulos medidos por volta. Entre dois deles o centro é interpolado. */
    private static final int ANGULOS = 24;

    /** centro e lado: onde a peça do pacote fica no visor. meios: centro da silhueta em cada ângulo da volta. */
    static final class Peca {
        Modelo armadura;
        int lugar;
        JatoVitrine jato;
        final Vector3f centro = new Vector3f();
        final Vector3f[] meios = new Vector3f[ANGULOS];
        float lado, escala;
        Vector3fc[] pontos;
    }

    private Vitrine() {}

    public static void esquecer() { PRONTAS.clear(); }

    public static boolean trocar(ItemModelResolver resolvedor, ItemStackRenderState estado, ItemStack pilha, ItemDisplayContext ctx,
                                 Level mundo, ItemOwner dono, int semente) {
        if (ctx != ItemDisplayContext.GUI || pilha == desvio || pilha.isEmpty()) return false;
        var id = pilha.get(DataComponents.ITEM_MODEL);
        if (id == null || !id.getNamespace().startsWith("galaxico_") || !id.getPath().contains("/galaxicoequipamentos/")) return false;
        var peca = PRONTAS.containsKey(id) ? PRONTAS.get(id) : criar(id);
        if (peca == null || peca.armadura != null && !Opcoes.armaduras3d) return false;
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
        if (peca.lado == 0 && !medir((ItemEstadoAccessor) estado, antes, peca)) { PRONTAS.put(id, null); return true; }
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

    private static Peca criar(Identifier id) {
        Peca p = null;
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
        for (int i = 0; i < ANGULOS; i++) {
            var a = new Vector3f(Float.MAX_VALUE);
            var b = new Vector3f(-Float.MAX_VALUE);
            var vista = vista(p, i / (double) ANGULOS);
            if (p.jato != null) p.jato.medir(vista, a, b);
            else {
                var ossos = ossos(p);
                var vistos = new Matrix4f[ossos.length];
                for (int o = 0; o < ossos.length; o++) if (ossos[o] != null) vistos[o] = vista.mul(ossos[o], new Matrix4f());
                p.armadura.medir(p.lugar, vistos, a, b);
            }
            altura = Math.max(altura, b.y - a.y);
            p.meios[i] = a.add(b).mul(.5f);
        }
        return altura;
    }

    /** Os eixos do boneco têm Y para baixo e a frente em -Z. A armadura começa de frente e o jetpack mostra o motor. */
    private static Matrix4f vista(Peca p, double fase) {
        return new Matrix4f().rotateX(.2f).rotateY((float) (fase * Math.PI * 2 + (p.jato == null ? Math.PI : 0) + .5)).rotateZ((float) Math.PI);
    }

    /** A camada invisível do pacote marca a área do visor. A peça ocupa a parte livre dela, e a profundidade vem da peça do pacote. */
    private static boolean medir(ItemEstadoAccessor estado, int area, Peca p) {
        var fundo = caixa(estado, area + 1, estado.gx$usadas());
        var visor = caixa(estado, area, area + 1);
        if (fundo == null || visor == null) return false;
        p.centro.set((visor[0].x + visor[1].x) / 2, (visor[0].y + visor[1].y) / 2, (fundo[0].z + fundo[1].z) / 2);
        p.lado = .64f * Math.min(visor[1].x - visor[0].x, visor[1].y - visor[0].y);
        p.pontos = new Vector3fc[]{visor[0], visor[1]};
        return p.lado > 0;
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
        double fase = System.nanoTime() % (long) VOLTA / VOLTA;
        pilha.pushPose();
        pilha.translate(p.centro.x, p.centro.y, p.centro.z);
        int i = (int) (fase * ANGULOS);
        var meio = p.meios[i].lerp(p.meios[(i + 1) % ANGULOS], (float) (fase * ANGULOS - i), new Vector3f());
        pilha.mulPose(new Matrix4f().scale(p.lado * p.escala).translate(meio.negate()).mul(vista(p, fase)));
        if (p.jato != null) p.jato.desenhar(pilha, fila, luz, camada);
        else Desenho.enviar(p.armadura, p.lugar, ossos(p), pilha, fila, luz, camada, encanto);
        pilha.popPose();
    }
}
