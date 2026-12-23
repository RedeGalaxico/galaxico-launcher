package br.com.galaxico.cliente.armadura;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Entrega as faces de uma peça de uma vez pela interface de escrita do Sodium, opcional. Com shaders o Iris completa os
 * atributos dele em bloco, em vez de vértice por vértice. Sem Sodium, ou se algo falhar, vale o emissor comum.
 */
final class EmBloco {
    private static final int VERTICE = 36, FACE = 23;
    private static final MethodHandle ACHAR, ENVIAR;
    private static boolean desligado = Boolean.getBoolean("galaxico.otimizacao.armadurasInteiras");
    private static long memoria;
    private static int capacidade;

    static {
        MethodHandle achar = null, enviar = null;
        try {
            var api = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter");
            var olhar = MethodHandles.publicLookup();
            achar = olhar.findStatic(api, "tryOf", MethodType.methodType(api, VertexConsumer.class)).asType(MethodType.methodType(Object.class, VertexConsumer.class));
            enviar = olhar.findVirtual(api, "push", MethodType.methodType(void.class, MemoryStack.class, long.class, int.class, VertexFormat.class))
                .asType(MethodType.methodType(void.class, Object.class, MemoryStack.class, long.class, int.class, VertexFormat.class));
            if (DefaultVertexFormat.ENTITY.getVertexSize() != VERTICE) achar = null;
        } catch (Throwable ausente) {
            achar = null;
        }
        ACHAR = achar;
        ENVIAR = enviar;
    }

    private EmBloco() {}

    /** Falso quando nada foi escrito e o emissor comum deve desenhar. Só na linha de desenho. */
    static boolean desenhar(VertexConsumer saida, Matrix4f pose, Matrix4f[] ossos, int[] quais, float[][] faces, int claridade, int camada) {
        if (ACHAR == null || desligado) return false;
        Object destino;
        try {
            destino = (Object) ACHAR.invokeExact(saida);
        } catch (Throwable e) {
            desligado = true;
            return false;
        }
        if (destino == null) return false;
        int total = 0;
        for (int i : quais) if (ossos[i] != null) total += faces[i].length / FACE * 4;
        if (total == 0) return true;
        if (total > capacidade) {
            capacidade = Math.max(total, 1 << 14);
            memoria = MemoryUtil.nmemReallocChecked(memoria, (long) capacidade * VERTICE);
        }
        long p = memoria;
        var m = new Matrix4f();
        for (int i : quais) if (ossos[i] != null) p = escrever(p, pose.mul(ossos[i], m), faces[i], claridade, camada);
        try (var pilha = MemoryStack.stackPush()) {
            ENVIAR.invokeExact(destino, pilha, memoria, total, DefaultVertexFormat.ENTITY);
            return true;
        } catch (Throwable e) {
            desligado = true;
            System.err.println("[Galáxico] escrita em bloco indisponível: " + e);
            return false;
        }
    }

    private static long escrever(long p, Matrix4f m, float[] d, int claridade, int camada) {
        float a = m.m00(), b = m.m01(), c = m.m02(), e = m.m10(), f = m.m11(), g = m.m12();
        float h = m.m20(), i = m.m21(), j = m.m22(), tx = m.m30(), ty = m.m31(), tz = m.m32();
        for (int q = 0; q < d.length; q += FACE) {
            float nx = d[q], ny = d[q + 1], nz = d[q + 2];
            float x = a * nx + e * ny + h * nz, y = b * nx + f * ny + i * nz, z = c * nx + g * ny + j * nz;
            float n = 127 / (float) Math.sqrt(x * x + y * y + z * z + 1e-12f);
            int normal = (int) (x * n) & 255 | ((int) (y * n) & 255) << 8 | ((int) (z * n) & 255) << 16;
            for (int v = q + 3; v < q + FACE; v += 5, p += VERTICE) {
                float px = d[v], py = d[v + 1], pz = d[v + 2];
                MemoryUtil.memPutFloat(p, a * px + e * py + h * pz + tx);
                MemoryUtil.memPutFloat(p + 4, b * px + f * py + i * pz + ty);
                MemoryUtil.memPutFloat(p + 8, c * px + g * py + j * pz + tz);
                MemoryUtil.memPutInt(p + 12, -1);
                MemoryUtil.memPutFloat(p + 16, d[v + 3]);
                MemoryUtil.memPutFloat(p + 20, d[v + 4]);
                MemoryUtil.memPutInt(p + 24, camada);
                MemoryUtil.memPutInt(p + 28, claridade);
                MemoryUtil.memPutInt(p + 32, normal);
            }
        }
        return p;
    }
}
