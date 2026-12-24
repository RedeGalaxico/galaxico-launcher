package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.mixin.CamadaItemAccessor;
import br.com.galaxico.cliente.mixin.ItemEstadoAccessor;
import br.com.galaxico.cliente.mixin.ItemLayerAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.*;

/**
 * Itens caídos no chão. A cada quadro o jogo mede de novo o modelo inteiro de cada item só para saber a altura dele, e desenha
 * até cinco cópias por pilha. Aqui a medida é guardada (o resultado é o mesmo) e, de longe, pilhas de modelos pesados usam
 * menos cópias. De perto nada muda. Só Java: vale com e sem shaders.
 */
public final class ItensChao {
    /** Modelos menores que isto são medidos pelo jogo. */
    private static final int MINIMO = 32;
    /** Distância ao quadrado e quantas faces a pilha pode somar a partir dela. O primeiro exemplar sempre aparece. */
    private static final double PERTO = 8 * 8, MEIO = 14 * 14, LONGE = 22 * 22;
    private static final int FACES_PERTO = 9000, FACES_MEIO = 3000, FACES_LONGE = 1200;

    private record Medida(ItemTransform posicao, Matrix4f ajuste, boolean canhota, float[] caixa) {}
    /** A chave é a lista de cantos do modelo. Ao recarregar os pacotes ela some sozinha. */
    private static final Map<Vector3fc[], List<Medida>> MEDIDAS = new WeakHashMap<>();

    private ItensChao() {}

    private static boolean original() { return Boolean.getBoolean("galaxico.otimizacao.chaoOriginal"); }

    /** Tamanho do item no chão, igual ao que o jogo calcula, ou nulo para o jogo calcular. */
    public static AABB caixa(ItemStackRenderState estado) {
        var a = (ItemEstadoAccessor) estado;
        if (a.gx$contexto() != ItemDisplayContext.GROUND || original() || !Minecraft.getInstance().isSameThread()) return null;
        return limites(estado);
    }

    /** Caixa do item na posição em que ele está sendo desenhado (chão ou mão), ou nulo se não há o que medir. */
    public static AABB limites(ItemStackRenderState estado) {
        var a = (ItemEstadoAccessor) estado;
        boolean canhota = a.gx$contexto().leftHand();
        var camadas = a.gx$camadas();
        float x0 = Float.POSITIVE_INFINITY, y0 = x0, z0 = x0, x1 = Float.NEGATIVE_INFINITY, y1 = x1, z1 = x1;
        for (int i = 0, n = a.gx$usadas(); i < n; i++) {
            var camada = (CamadaItemAccessor) camadas[i];
            var cantos = camada.gx$cantos().get();
            if (cantos.length == 0) continue;
            float[] c = medida(cantos, camada.gx$posicao(), camada.gx$ajuste(), canhota);
            x0 = java.lang.Math.min(x0, c[0]); y0 = java.lang.Math.min(y0, c[1]); z0 = java.lang.Math.min(z0, c[2]);
            x1 = java.lang.Math.max(x1, c[3]); y1 = java.lang.Math.max(y1, c[4]); z1 = java.lang.Math.max(z1, c[5]);
        }
        return x0 <= x1 ? new AABB(x0, y0, z0, x1, y1, z1) : null;
    }

    private static float[] medida(Vector3fc[] cantos, ItemTransform posicao, Matrix4f ajuste, boolean canhota) {
        if (cantos.length < MINIMO) return medir(cantos, posicao, ajuste, canhota);
        var lista = MEDIDAS.computeIfAbsent(cantos, k -> new ArrayList<>(1));
        for (var m : lista) if (m.canhota == canhota && (m.posicao == posicao || m.posicao.equals(posicao)) && m.ajuste.equals(ajuste)) return m.caixa;
        // Um ajuste que muda a cada quadro não pode encher a memória.
        if (lista.size() >= 4) lista.clear();
        var m = new Medida(posicao, new Matrix4f(ajuste), canhota, medir(cantos, posicao, ajuste, canhota));
        lista.add(m);
        return m.caixa;
    }

    private static float[] medir(Vector3fc[] cantos, ItemTransform posicao, Matrix4f ajuste, boolean canhota) {
        var pose = new PoseStack().last();
        posicao.apply(canhota, pose);
        pose.mulPose(ajuste);
        var m = pose.pose();
        var v = new Vector3f();
        float[] c = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY};
        for (var p : cantos) {
            v.set(p).mulPosition(m);
            c[0] = java.lang.Math.min(c[0], v.x); c[1] = java.lang.Math.min(c[1], v.y); c[2] = java.lang.Math.min(c[2], v.z);
            c[3] = java.lang.Math.max(c[3], v.x); c[4] = java.lang.Math.max(c[4], v.y); c[5] = java.lang.Math.max(c[5], v.z);
        }
        return c;
    }

    /** Pilhas pesadas mostram menos cópias quando estão longe da câmera. */
    public static void copias(ItemEntityRenderState r) {
        if (r.count <= 1 || original()) return;
        var olho = Minecraft.getInstance().gameRenderer.mainCamera().position();
        double x = r.x - olho.x, y = r.y - olho.y, z = r.z - olho.z, d = x * x + y * y + z * z;
        if (d < PERTO) return;
        int faces = faces(r.item);
        if (faces > 0) r.count = limite(r.count, faces, d);
    }

    static int limite(int copias, int faces, double distancia2) {
        if (distancia2 < PERTO) return copias;
        int total = distancia2 < MEIO ? FACES_PERTO : distancia2 < LONGE ? FACES_MEIO : FACES_LONGE;
        return java.lang.Math.clamp(total / faces, 1, copias);
    }

    private static int faces(ItemStackRenderState estado) {
        var a = (ItemEstadoAccessor) estado;
        var camadas = a.gx$camadas();
        int total = 0;
        for (int i = 0, n = a.gx$usadas(); i < n; i++) {
            total += ((CamadaItemAccessor) camadas[i]).gx$faces().all().size();
            if (((ItemLayerAccessor) camadas[i]).galaxico$argumento() instanceof Quadro q && q.g != null)
                for (var osso : q.g.quads) total += osso.length / Gxi.QUAD;
        }
        return total;
    }
}
