package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.mixin.ModelosAccessor;
import br.com.galaxico.cliente.mixin.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.geometry.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Peças de modelos no mundo (moradores, bichos, chefes, bancadas, enfeites). O jogo monta de novo o modelo de cada uma a cada
 * quadro e nem confere se está na tela quando a entidade não informa tamanho. Aqui o modelo parado é guardado até a peça mudar,
 * e o tamanho real dele diz se aparece na câmera. Só Java: não depende da placa de vídeo.
 */
public final class PecaExibida {
    public interface Dona { PecaExibida gx$peca(); void gx$peca(PecaExibida p); }

    private static final double FOLGA = 1;
    private static final Map<Chave, Juntas> JUNTAS = new HashMap<>();
    private static boolean original, costas;

    /** Estado com uma camada só e a posição do modelo já calculada. */
    private static final class Pronto extends ItemStackRenderState {
        Matrix4f ajuste;
        Matrix3f normal;
        boolean normaisCertas;
        ItemQuads[] faces;
        Plano[] planos;
        Corte[] cortes;
        int[][] cores;
        double tamanho;
        FoilType brilho;
        ItemDisplayContext contexto;
    }
    /** Mesmo modelo, mesma visão e mesma repetição de cores: as faces prontas servem para todas as peças iguais. */
    private record Chave(ItemModel modelo, ItemDisplayContext contexto, IntArrayList cores) {}
    private record Juntas(ItemQuads[] faces, Plano[] planos, double tamanho) {}
    /** Para onde cada face olha: normal e distância, quatro números por face. Normal zero é face que nunca se corta. */
    private record Plano(float[] n) {}
    /** Último corte de uma peça. Enquanto as mesmas faces estiverem de frente, a lista é a mesma. */
    private static final class Corte { long[] vistas; ItemQuads faces; }
    /** Folga, em blocos, para o balanço da câmera ao andar, que não aparece na posição da peça. */
    private static final float BALANCO = .35f;
    /** A placa recebe até quatro cores por grupo. Modelos com mais cores viram mais grupos. */
    private static final int CORES = 4, FACES_GUARDADAS = 600_000, FACES_POR_QUADRO = 60_000;
    /** Com ele a luz sai da posição dos pontos. O jogo puro usa só as seis direções, que não servem para faces giradas. */
    private static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");
    private static int guardadas, prontasAgora, camadasAntes, camadasDepois;

    private final ItemStack pilha;
    private final ItemDisplayContext contexto;
    private final Identifier id;
    private final ItemModel modelo;
    private final ItemStackRenderState estado;
    private double tamanho = -1, alcance;
    private Object transformacao, lista;
    /** O jogo troca a lista inteira ao recarregar, então basta comparar a lista e não procurar cada modelo a cada quadro. */
    private static Object modelosAgora;

    private PecaExibida(Display.ItemDisplay.ItemRenderState r, Identifier id, ItemModel modelo, ItemStackRenderState estado) {
        pilha = r.itemStack(); contexto = r.itemTransform(); this.id = id; this.modelo = modelo; this.estado = estado;
    }

    public static void quadro() { original = Boolean.getBoolean("galaxico.otimizacao.itensOriginais"); costas = !Boolean.getBoolean("galaxico.otimizacao.costas.nao") && !Shaders.sombra(); prontasAgora = 0; modelosAgora = modelos(); }

    private static Object modelos() { return ((ModelosAccessor) Minecraft.getInstance().getModelManager()).gx$modelos(); }

    /** Devolve o modelo já montado, ou nulo quando a peça depende do momento e precisa do caminho normal. */
    public static ItemStackRenderState estado(Display.ItemDisplay ent, Display.ItemDisplay.ItemRenderState r, Consumer<ItemStackRenderState> montar) {
        if (original) return null;
        var dona = (Dona) ent;
        var p = dona.gx$peca();
        // Uma peça em movimento ganha outro registro a cada pacote, mas o item continua o mesmo.
        if (p != null && p.igual(r) && (p.modelo == null || vale(p))) return p.estado;
        var pilha = r.itemStack();
        var id = pilha.isEmpty() ? null : pilha.get(DataComponents.ITEM_MODEL);
        var modelo = id == null ? null : Minecraft.getInstance().getModelManager().getItemModel(id);
        // Itens animados do mod nunca são guardados. A opção pode mudar a qualquer momento.
        if (modelo == null || !fixo(modelo, 0) || Itens3D.proprio(id)) {
            dona.gx$peca(new PecaExibida(r, null, null, null));
            return null;
        }
        var estado = new ItemStackRenderState();
        montar.accept(estado);
        // Muitos modelos novos de uma vez esperam o próximo quadro. Assim chegar a um lugar cheio não causa engasgo.
        if (prontasAgora > FACES_POR_QUADRO) return estado;
        estado = juntar(modelo, estado);
        dona.gx$peca(new PecaExibida(r, id, modelo, estado));
        return estado;
    }

    /**
     * Junta as camadas de uma peça. Alguns bichos e naves têm uma camada por face, centenas por peça, e o jogo trata cada uma
     * em separado. A posição de cada camada vai para as próprias faces, com a mesma ordem, textura, cor e luz.
     */
    private static ItemStackRenderState juntar(ItemModel modelo, ItemStackRenderState e) {
        var a = (ItemEstadoAccessor) e;
        int n = a.gx$usadas();
        if (n < 1) return e;
        var camadas = a.gx$camadas();
        var base = (CamadaItemAccessor) camadas[0];
        boolean iguais = true, esquerda = a.gx$contexto().leftHand();
        for (int i = 0; i < n; i++) {
            var c = (CamadaItemAccessor) camadas[i];
            if (c.gx$especial() != null || c.gx$brilho() != base.gx$brilho()) return e;
            iguais &= c.gx$ajuste().equals(base.gx$ajuste()) && c.gx$posicao().equals(base.gx$posicao());
        }
        if (!iguais) {
            if (!SODIUM) return e;
            // Uma camada espelhada inverteria a luz da face.
            for (int i = 0; i < n; i++) if (!(lugar((CamadaItemAccessor) camadas[i], esquerda).determinant3x3() > 1e-12f)) return e;
        }
        // Cada cor diferente ganha um número, pela ordem em que aparece.
        var numeros = new Int2IntLinkedOpenHashMap();
        numeros.defaultReturnValue(-1);
        var usos = new IntArrayList(n);
        for (int i = 0; i < n; i++) {
            var cores = cores((CamadaItemAccessor) camadas[i]);
            for (int k = 0; k < cores.size(); k++) {
                int cor = cores.getInt(k), numero = numeros.get(cor);
                if (numero < 0) numeros.put(cor, numero = numeros.size());
                usos.add(numero);
            }
            usos.add(-1);
        }
        int grupos = Math.max(1, (numeros.size() + CORES - 1) / CORES);
        var chave = new Chave(modelo, a.gx$contexto(), usos);
        var juntas = JUNTAS.get(chave);
        if (juntas == null) {
            var faces = faces(camadas, n, usos, grupos, iguais, esquerda);
            juntas = new Juntas(faces, Arrays.stream(faces).map(PecaExibida::plano).toArray(Plano[]::new), tamanho(e));
            JUNTAS.put(chave, juntas);
            camadasAntes += n; camadasDepois += grupos;
        }
        var r = new Pronto();
        ((ItemEstadoAccessor) (Object) r).gx$contexto(a.gx$contexto());
        if (e.isAnimated()) r.setAnimated();
        r.setOversizedInGui(e.isOversizedInGui());
        r.faces = juntas.faces;
        r.planos = juntas.planos;
        r.cortes = new Corte[grupos];
        r.tamanho = juntas.tamanho;
        r.cores = new int[grupos][];
        var todas = numeros.keySet().toIntArray();
        for (int g = 0; g < grupos; g++) {
            r.cores[g] = Arrays.copyOfRange(todas, g * CORES, Math.min(todas.length, (g + 1) * CORES));
            var c = r.newLayer();
            c.setQuads(r.faces[g]);
            c.setFoilType(base.gx$brilho());
            if (iguais) { c.setItemTransform(base.gx$posicao()); c.setLocalTransform(base.gx$ajuste()); }
            c.setUsesBlockLight(base.gx$luz());
            c.setParticleMaterial(base.gx$material());
            for (int cor : r.cores[g]) c.tintLayers().add(cor);
        }
        var pose = new PoseStack().last();
        pose.rotate(Axis.YP, (float) Math.PI);
        if (iguais) { base.gx$posicao().apply(esquerda, pose); pose.mulPose(base.gx$ajuste()); }
        r.ajuste = pose.pose();
        r.normal = pose.normal();
        r.normaisCertas = ((PoseAccessor) (Object) pose).gx$certas();
        r.brilho = base.gx$brilho();
        r.contexto = a.gx$contexto();
        return r;
    }

    private static ItemQuads[] faces(ItemStackRenderState.LayerRenderState[] camadas, int n, IntArrayList usos, int grupos, boolean iguais, boolean esquerda) {
        List<List<BakedQuad>> listas = new ArrayList<>();
        for (int g = 0; g < grupos; g++) listas.add(new ArrayList<>());
        var materiais = new HashMap<BakedQuad.MaterialInfo, BakedQuad.MaterialInfo[]>();
        int uso = 0, total = 0;
        for (int i = 0; i < n; i++) {
            var c = (CamadaItemAccessor) camadas[i];
            var ajuste = iguais ? null : lugar(c, esquerda);
            int cores = cores(c).size();
            for (var q : c.gx$faces().all()) {
                var info = q.materialInfo();
                int indice = info.tintIndex(), numero = indice >= 0 && indice < cores ? usos.getInt(uso + indice) : -1;
                int grupo = numero < 0 ? 0 : numero / CORES, novo = numero < 0 ? -1 : numero % CORES;
                if (novo != indice) {
                    var trocas = materiais.computeIfAbsent(info, k -> new BakedQuad.MaterialInfo[CORES + 1]);
                    if (trocas[novo + 1] == null) trocas[novo + 1] = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(),
                        info.itemGlintRenderType(), info.itemGlintSpecialRenderType(), novo, info.shadeDirectionOverride(), info.lightEmission());
                    info = trocas[novo + 1];
                }
                if (!iguais || info != q.materialInfo()) q = new BakedQuad(ponto(ajuste, q.position0(), iguais), ponto(ajuste, q.position1(), iguais),
                    ponto(ajuste, q.position2(), iguais), ponto(ajuste, q.position3(), iguais),
                    q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(), q.direction(), info);
                listas.get(grupo).add(q);
                total++;
            }
            uso += cores + 1;
        }
        prontasAgora += total;
        if ((guardadas += total) > FACES_GUARDADAS) { JUNTAS.clear(); guardadas = total; }
        return listas.stream().map(ItemQuads::split).toArray(ItemQuads[]::new);
    }

    /** Posição completa de uma camada. Os corpos do servidor trazem a rotação de cada grupo de caixas no campo de exibição. */
    private static Matrix4f lugar(CamadaItemAccessor c, boolean esquerda) {
        var pose = new PoseStack().last();
        c.gx$posicao().apply(esquerda, pose);
        pose.mulPose(c.gx$ajuste());
        return new Matrix4f(pose.pose());
    }

    private static Vector3fc ponto(Matrix4f m, Vector3fc p, boolean igual) { return igual ? p : m.transformPosition(p, new Vector3f()); }

    private static double tamanho(ItemStackRenderState e) {
        var c = e.getModelBoundingBox();
        double x = Math.max(Math.abs(c.minX), Math.abs(c.maxX)), y = Math.max(Math.abs(c.minY), Math.abs(c.maxY)), z = Math.max(Math.abs(c.minZ), Math.abs(c.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Mesmo pedido de desenho do jogo, sem refazer a conta de posição que nunca muda. */
    public static boolean desenhar(ItemStackRenderState estado, PoseStack pilha, SubmitNodeCollector fila, int luz, int camada, int contorno) {
        if (!(estado instanceof Pronto p)) return false;
        pilha.pushPose();
        var pose = pilha.last();
        pose.pose().mul(p.ajuste);
        pose.normal().mul(p.normal);
        if (!p.normaisCertas) ((PoseAccessor) (Object) pose).gx$certas(false);
        var m = pose.pose();
        float volume = m.determinant3x3();
        // Peça encolhida até sumir, como as bocas que não estão em uso.
        if (Math.abs(volume) < 1e-12f) { pilha.popPose(); return true; }
        // A câmera está na origem. Uma peça espelhada troca a frente pelas costas e fica como está.
        Vector3f olho = null;
        float folga = 0;
        if (costas && contorno == 0 && volume > 0 && !Shaders.sombra()) {
            olho = m.invertAffine(new Matrix4f()).transformPosition(new Vector3f());
            float x = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02(), y = m.m10() * m.m10() + m.m11() * m.m11() + m.m12() * m.m12(),
                z = m.m20() * m.m20() + m.m21() * m.m21() + m.m22() * m.m22();
            folga = BALANCO / (float) Math.sqrt(Math.min(x, Math.min(y, z)));
        }
        for (int g = 0; g < p.faces.length; g++) {
            var faces = olho == null ? p.faces[g] : frente(p, g, olho, folga);
            if (!faces.isEmpty()) fila.submitItem(pilha, p.contexto, luz, camada, contorno, p.cores[g], faces, p.brilho);
        }
        pilha.popPose();
        return true;
    }

    /**
     * Tira as faces de costas para a câmera. A placa de vídeo já as descartava, mas só depois de o processador montar cada uma.
     * Só entram os materiais em que ela descarta mesmo, então a imagem não muda.
     */
    private static ItemQuads frente(Pronto p, int g, Vector3f olho, float folga) {
        var inteiras = p.faces[g];
        var todas = inteiras.all();
        int n = todas.size();
        if (n == 0) return inteiras;
        var plano = p.planos[g].n;
        var vistas = new long[(n + 63) >> 6];
        int quantas = 0;
        for (int i = 0, k = 0; i < n; i++, k += 4) {
            float nx = plano[k], ny = plano[k + 1], nz = plano[k + 2];
            if (nx == 0 && ny == 0 && nz == 0 || nx * olho.x + ny * olho.y + nz * olho.z - plano[k + 3] > -folga) {
                vistas[i >> 6] |= 1L << i;
                quantas++;
            }
        }
        if (quantas == n) return inteiras;
        var c = p.cortes[g];
        if (c != null && Arrays.equals(c.vistas, vistas)) return c.faces;
        var lista = new ArrayList<BakedQuad>(quantas);
        for (int i = 0; i < n; i++) if ((vistas[i >> 6] >>> i & 1) != 0) lista.add(todas.get(i));
        if (c == null) p.cortes[g] = c = new Corte();
        c.vistas = vistas;
        c.faces = inteiras.translucent().isEmpty() ? new ItemQuads(lista, lista, List.of()) : ItemQuads.split(lista);
        return c.faces;
    }

    private static Plano plano(ItemQuads q) {
        var todas = q.all();
        var r = new float[todas.size() * 4];
        for (int i = 0; i < todas.size(); i++) {
            var f = todas.get(i);
            if (!f.materialInfo().itemRenderType().pipeline().isCull()) continue;
            var o = f.position0();
            var n = f.position1().sub(o, new Vector3f()).cross(f.position2().sub(o, new Vector3f()));
            if (!(n.lengthSquared() > 1e-14f)) continue;
            n.normalize();
            // Face torta não tem uma frente só.
            if (Math.abs(f.position3().sub(o, new Vector3f()).dot(n)) > 1e-3f) continue;
            r[i * 4] = n.x; r[i * 4 + 1] = n.y; r[i * 4 + 2] = n.z; r[i * 4 + 3] = n.dot(o);
        }
        return new Plano(r);
    }

    private static IntList cores(CamadaItemAccessor c) { return c.gx$cores() == null ? IntList.of() : c.gx$cores(); }

    public static void limpar() { JUNTAS.clear(); guardadas = 0; }

    public static String registro() { return "pecas=" + JUNTAS.size() + " faces=" + guardadas + " camadas=" + camadasAntes + "->" + camadasDepois; }

    private boolean igual(Display.ItemDisplay.ItemRenderState r) { return r != null && r.itemStack() == pilha && r.itemTransform() == contexto; }

    /** Recarregar recursos ou trocar a qualidade cria outro modelo com o mesmo nome. */
    private static boolean vale(PecaExibida p) {
        if (p.lista == modelosAgora) return true;
        if (Minecraft.getInstance().getModelManager().getItemModel(p.id) != p.modelo) return false;
        p.lista = modelos();
        return true;
    }

    private static boolean fixo(ItemModel m, int nivel) {
        if (m.getClass() == CuboidItemModelWrapper.class) return true;
        if (nivel > 4 || m.getClass() != CompositeModel.class) return false;
        for (var parte : ((CompositeModelAccessor) m).gx$partes()) if (!fixo(parte, nivel + 1)) return false;
        return true;
    }

    /** Verdadeiro só quando a peça inteira, com folga, está fora da câmera. */
    public static boolean fora(Display.ItemDisplay ent, Frustum camera, float parcial) {
        if (original || ent.affectedByCulling() || ent.tickCount == 0) return false;
        var p = ((Dona) ent).gx$peca();
        var r = ent.renderState();
        if (p == null || r == null || p.modelo == null || !p.igual(ent.itemRenderState()) || ent.getCustomName() != null) return false;
        if (p.transformacao != r) {
            p.transformacao = r;
            p.alcance = p.alcance(r);
        }
        if (p.alcance < 0) return false;
        double a = p.alcance, x = Mth.lerp(parcial, ent.xOld, ent.getX()), y = Mth.lerp(parcial, ent.yOld, ent.getY()), z = Mth.lerp(parcial, ent.zOld, ent.getZ());
        if (camera.isVisible(new AABB(x - a, y - a, z - a, x + a, y + a, z + a))) return false;
        // O jogo guarda o andamento da animação aqui. Sem isto ela pularia ao voltar para a tela.
        ent.calculateInterpolationProgress(parcial);
        return true;
    }

    private double alcance(Display.RenderState r) {
        if (r.shadowRadius().get(0) > 0 || r.shadowRadius().get(1) > 0) return -1;
        if (tamanho < 0) tamanho = estado instanceof Pronto p ? p.tamanho : tamanho(estado);
        double maior = 0;
        for (int i = 0; i < 2; i++) {
            var t = r.transformation().get(i);
            var e = t.scale();
            maior = Math.max(maior, t.translation().length() + tamanho * Math.max(Math.abs(e.x()), Math.max(Math.abs(e.y()), Math.abs(e.z()))));
        }
        return Double.isFinite(maior) ? maior + FOLGA : -1;
    }
}
