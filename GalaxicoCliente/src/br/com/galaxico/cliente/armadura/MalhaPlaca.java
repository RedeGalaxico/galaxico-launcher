package br.com.galaxico.cliente.armadura;

import br.com.galaxico.cliente.jetpack.FrotaGpu;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL43C;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Armaduras com shaders ligados. A malha fica na placa de vídeo já com os atributos do Iris, e um cálculo na própria placa
 * a põe na pose do quadro. O processador só envia uma matriz por osso; o desenho segue pelo caminho normal do Iris.
 * Sem suporte da placa, ou se algo falhar, vale o emissor comum.
 */
public final class MalhaPlaca {
    /** Vértice de entidade do Iris: posição, cor, UV, camada, luz, normal, entidade, centro da UV e tangente. */
    private static final int PALAVRAS = 14, OSSOS = 110;
    private static final long LIMITE_MALHAS = 160L << 20;
    private static final int VERTICES = (128 << 20) / (PALAVRAS * 4);

    private record Chave(Modelo modelo, int peca, com.mojang.renderpearl.api.vertex.VertexFormat formato) {}
    private static final class Malha { GpuBuffer dados; int vertices; long uso; }
    private record Pedido(Malha malha, int destino, float[] matrizes, int claridade, int camada, int entidade, int item) {}
    private static final class Trecho {
        final RenderType tipo;
        final PreparedRenderType preparado;
        final GpuBuffer saida;
        final int inicio;
        int vertices;
        Trecho(RenderType tipo, PreparedRenderType preparado, GpuBuffer saida, int inicio, int vertices) { this.tipo = tipo; this.preparado = preparado; this.saida = saida; this.inicio = inicio; this.vertices = vertices; }
    }
    /** Desenhos de um grupo do jogo, na fase em que ele seria desenhado. */
    public static final class Grupo {
        private final List<Trecho> trechos = new ArrayList<>();
        public void desenhar(RenderPass passo) {
            var indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            for (var t : trechos) t.preparado.drawFromBuffer(new StagedVertexBuffer.ExecuteInfo(t.saida, null, indices.type(), t.inicio, 0, t.vertices / 4 * 6, PrimitiveTopology.QUADS), passo);
        }
    }

    private static final Map<Chave, Malha> MALHAS = new HashMap<>();
    private static final List<Pedido> PEDIDOS = new ArrayList<>();
    private static final MethodHandle ENTIDADE, BLOCO, ITEM;
    private static boolean desligado = Boolean.getBoolean("galaxico.otimizacao.armadurasInteiras");
    private static Grupo aberto;
    private static GpuBuffer saida;
    private static int capacidade, usados, pedidosNoQuadro;
    private static long bytes, quadro;
    private static int programa, uMatrizes, uConta, uAtributos, ligacao;

    static {
        MethodHandle entidade = null, bloco = null, item = null;
        try {
            var tipo = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
            var estado = tipo.getField("INSTANCE").get(null);
            var olhar = MethodHandles.publicLookup();
            var inteiro = MethodType.methodType(int.class);
            entidade = olhar.findVirtual(tipo, "getCurrentRenderedEntity", inteiro).bindTo(estado);
            bloco = olhar.findVirtual(tipo, "getCurrentRenderedBlockEntity", inteiro).bindTo(estado);
            item = olhar.findVirtual(tipo, "getCurrentRenderedItem", inteiro).bindTo(estado);
        } catch (Throwable ausente) {
            desligado = true;
        }
        ENTIDADE = entidade; BLOCO = bloco; ITEM = item;
    }

    private MalhaPlaca() {}

    private static final String FONTE = """
        #version 430 core
        layout(local_size_x = 64) in;
        layout(std430) readonly buffer GxMalha { uint malha[]; };
        layout(std430) writeonly buffer GxSaida { uint saida[]; };
        uniform vec4 matrizes[330];
        uniform ivec2 conta;       // vértices, primeiro vértice na saída
        uniform ivec4 atributos;   // luz, camada, entidade, item
        const uint P = 14u;
        vec3 abre(uint v) { return vec3(bitfieldExtract(int(v), 0, 8), bitfieldExtract(int(v), 8, 8), bitfieldExtract(int(v), 16, 8)); }
        uint fecha(vec3 v, uint resto) {
            float n = dot(v, v);
            ivec3 k = ivec3(n > 0.0 ? v * (127.0 / sqrt(n)) : vec3(0.0));
            return uint(k.x & 255) | uint(k.y & 255) << 8 | uint(k.z & 255) << 16 | (resto & 0xff000000u);
        }
        void main() {
            uint i = gl_GlobalInvocationID.x;
            if (i >= uint(conta.x)) return;
            uint a = i * P, b = (i + uint(conta.y)) * P, marca = malha[a + 6u];
            int o = int(marca & 1023u) * 3;
            vec4 x = matrizes[o], y = matrizes[o + 1], z = matrizes[o + 2];
            vec4 p = vec4(uintBitsToFloat(malha[a]), uintBitsToFloat(malha[a + 1u]), uintBitsToFloat(malha[a + 2u]), 1.0);
            vec3 n = abre(malha[a + 8u]), t = abre(malha[a + 13u]);
            saida[b] = floatBitsToUint(dot(x, p));
            saida[b + 1u] = floatBitsToUint(dot(y, p));
            saida[b + 2u] = floatBitsToUint(dot(z, p));
            saida[b + 3u] = malha[a + 3u];
            saida[b + 4u] = malha[a + 4u];
            saida[b + 5u] = malha[a + 5u];
            saida[b + 6u] = uint(atributos.y);
            saida[b + 7u] = (marca & 1024u) != 0u ? 15728880u : uint(atributos.x);
            saida[b + 8u] = fecha(vec3(dot(x.xyz, n), dot(y.xyz, n), dot(z.xyz, n)), malha[a + 8u]);
            saida[b + 9u] = uint(atributos.z);
            saida[b + 10u] = uint(atributos.w);
            saida[b + 11u] = malha[a + 11u];
            saida[b + 12u] = malha[a + 12u];
            saida[b + 13u] = fecha(vec3(dot(x.xyz, t), dot(y.xyz, t), dot(z.xyz, t)), malha[a + 13u]);
        }
        """;

    public static void quadro() {
        quadro++;
        usados = 0;
        if (saida != null && !FrotaGpu.comShader()) { FrotaGpu.liberar(saida); saida = null; capacidade = 0; limpar(); }
        if (quadro % 60 == 0) MALHAS.values().removeIf(m -> { if (quadro - m.uso < 600) return false; soltar(m); return true; });
        if (quadro % 600 == 0 && pedidosNoQuadro > 0) System.out.println("[GX_PLACA] malhas=" + MALHAS.size() + " bytes=" + bytes + " saida=" + (long) capacidade * PALAVRAS * 4 + " pecas=" + pedidosNoQuadro);
        pedidosNoQuadro = 0;
    }

    public static void limpar() {
        MALHAS.values().forEach(MalhaPlaca::soltar);
        MALHAS.clear();
    }
    private static void soltar(Malha m) { if (m.dados != null) { bytes -= m.dados.size(); FrotaGpu.liberar(m.dados); } }

    /** Início da preparação de um grupo de geometria do jogo. */
    public static void abrir() { aberto = desligado || !FrotaGpu.comShader() || Boolean.getBoolean("galaxico.otimizacao.semPlaca") ? null : new Grupo(); }

    public static Grupo fechar() {
        var g = aberto;
        aberto = null;
        if (g == null || g.trechos.isEmpty()) return null;
        try {
            calcular();
            int maior = 0;
            for (var t : g.trechos) maior = Math.max(maior, t.vertices / 4 * 6);
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(maior);
            return g;
        } catch (RuntimeException | LinkageError e) {
            falha(e);
            return null;
        }
    }

    private static void falha(Throwable e) {
        desligado = true;
        PEDIDOS.clear();
        System.err.println("[GX_PLACA] Armaduras de volta ao emissor comum: " + e);
    }

    /** Chamado no lugar do emissor. Falso quando a peça deve ser emitida vértice a vértice. */
    static boolean pedir(Modelo modelo, int peca, RenderType tipo, Matrix4f pose, Matrix4f[] ossos, int claridade, int camada) {
        if (aberto == null || desligado || tipo.sortOnUpload() || ossos.length > OSSOS) return false;
        try {
            if (!pronta()) return false;
            var chave = new Chave(modelo, peca, tipo.format());
            var malha = MALHAS.get(chave);
            if (malha == null) MALHAS.put(chave, malha = montar(modelo, peca, tipo));
            malha.uso = quadro;
            if (malha.dados == null) return false;
            if (!reservar(malha.vertices)) return false;
            var m = new float[ossos.length * 12];
            var t = new Matrix4f();
            for (int i = 0; i < ossos.length; i++) {
                if (ossos[i] == null) continue;   // zeros: a peça escondida vira um ponto
                pose.mul(ossos[i], t);
                int k = i * 12;
                m[k] = t.m00(); m[k + 1] = t.m10(); m[k + 2] = t.m20(); m[k + 3] = t.m30();
                m[k + 4] = t.m01(); m[k + 5] = t.m11(); m[k + 6] = t.m21(); m[k + 7] = t.m31();
                m[k + 8] = t.m02(); m[k + 9] = t.m12(); m[k + 10] = t.m22(); m[k + 11] = t.m32();
            }
            int entidade = (int) ENTIDADE.invokeExact() & 0xffff | (int) BLOCO.invokeExact() << 16, item = (int) ITEM.invokeExact() & 0xffff;
            PEDIDOS.add(new Pedido(malha, usados, m, claridade, camada, entidade, item));
            var ultimo = aberto.trechos.isEmpty() ? null : aberto.trechos.getLast();
            if (ultimo != null && ultimo.tipo == tipo && ultimo.saida == saida && ultimo.inicio + ultimo.vertices == usados) ultimo.vertices += malha.vertices;
            else aberto.trechos.add(new Trecho(tipo, tipo.prepare(), saida, usados, malha.vertices));
            usados += malha.vertices;
            pedidosNoQuadro++;
            return true;
        } catch (Throwable e) {
            falha(e);
            return false;
        }
    }

    private static boolean reservar(int vertices) {
        if (usados + vertices <= capacidade) return true;
        int nova = Math.max(capacidade * 2, 1 << 17);
        while (nova < usados + vertices) nova *= 2;
        nova = Math.min(nova, VERTICES);
        if (nova <= capacidade || nova < vertices) return false;
        if (saida != null) {
            calcular();
            FrotaGpu.liberar(saida);
        }
        long tamanho = (long) nova * PALAVRAS * 4;
        saida = RenderSystem.getDevice().createBuffer(() -> "Galaxico / armaduras na pose", GpuBuffer.USAGE_VERTEX, tamanho);
        capacidade = nova;
        usados = 0;
        return true;
    }

    private static Malha montar(Modelo modelo, int peca, RenderType tipo) {
        var saida = new Malha();
        try (var arena = new ByteBufferBuilder(1 << 20)) {
            var escritor = new BufferBuilder(arena, PrimitiveTopology.QUADS, tipo.format());
            modelo.emRepouso(escritor, peca);
            try (var malha = escritor.build()) {
                if (malha == null || malha.drawState().format().getVertexSize() != PALAVRAS * 4) return saida;
                var dados = malha.vertexBuffer();
                if (bytes + dados.remaining() > LIMITE_MALHAS) return saida;
                saida.vertices = dados.remaining() / (PALAVRAS * 4);
                saida.dados = RenderSystem.getDevice().createBuffer(() -> "Galaxico / armadura em repouso", GpuBuffer.USAGE_VERTEX, dados);
                bytes += saida.dados.size();
            }
        }
        return saida;
    }

    private static boolean pronta() {
        if (programa != 0) return true;
        var c = GL.getCapabilities();
        if (c.glDispatchCompute == 0 || c.glMemoryBarrier == 0 || c.glShaderStorageBlockBinding == 0) { falha(new UnsupportedOperationException("placa sem cálculo geral")); return false; }
        int s = GL43C.glCreateShader(GL43C.GL_COMPUTE_SHADER);
        GL43C.glShaderSource(s, FONTE);
        GL43C.glCompileShader(s);
        String erro = GL43C.glGetShaderi(s, GL43C.GL_COMPILE_STATUS) == 0 ? GL43C.glGetShaderInfoLog(s) : null;
        int p = GL43C.glCreateProgram();
        if (erro == null) {
            GL43C.glAttachShader(p, s);
            GL43C.glLinkProgram(p);
            if (GL43C.glGetProgrami(p, GL43C.GL_LINK_STATUS) == 0) erro = GL43C.glGetProgramInfoLog(p);
        }
        GL43C.glDeleteShader(s);
        if (erro != null) { GL43C.glDeleteProgram(p); falha(new IllegalStateException(erro)); return false; }
        uMatrizes = GL43C.glGetUniformLocation(p, "matrizes");
        uConta = GL43C.glGetUniformLocation(p, "conta");
        uAtributos = GL43C.glGetUniformLocation(p, "atributos");
        // As últimas posições ficam longe das usadas pelos pacotes de shaders.
        ligacao = GL43C.glGetInteger(GL43C.GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS) - 2;
        GL43C.glShaderStorageBlockBinding(p, GL43C.glGetProgramResourceIndex(p, GL43C.GL_SHADER_STORAGE_BLOCK, "GxMalha"), ligacao);
        GL43C.glShaderStorageBlockBinding(p, GL43C.glGetProgramResourceIndex(p, GL43C.GL_SHADER_STORAGE_BLOCK, "GxSaida"), ligacao + 1);
        programa = p;
        System.out.println("[GX_PLACA] Armaduras calculadas na placa de vídeo");
        return true;
    }

    private static void calcular() {
        if (PEDIDOS.isEmpty()) return;
        int antes = GL43C.glGetInteger(GL43C.GL_CURRENT_PROGRAM);
        GL43C.glMemoryBarrier(GL43C.GL_VERTEX_ATTRIB_ARRAY_BARRIER_BIT | GL43C.GL_SHADER_STORAGE_BARRIER_BIT);
        GL43C.glUseProgram(programa);
        GL43C.glBindBufferBase(GL43C.GL_SHADER_STORAGE_BUFFER, ligacao + 1, ((GlBuffer) saida).handle());
        for (var p : PEDIDOS) {
            GL43C.glBindBufferBase(GL43C.GL_SHADER_STORAGE_BUFFER, ligacao, ((GlBuffer) p.malha.dados).handle());
            GL43C.glUniform4fv(uMatrizes, p.matrizes);
            GL43C.glUniform2i(uConta, p.malha.vertices, p.destino);
            GL43C.glUniform4i(uAtributos, p.claridade, p.camada, p.entidade, p.item);
            GL43C.glDispatchCompute((p.malha.vertices + 63) / 64, 1, 1);
        }
        PEDIDOS.clear();
        GL43C.glMemoryBarrier(GL43C.GL_VERTEX_ATTRIB_ARRAY_BARRIER_BIT);
        GL43C.glBindBufferBase(GL43C.GL_SHADER_STORAGE_BUFFER, ligacao, 0);
        GL43C.glBindBufferBase(GL43C.GL_SHADER_STORAGE_BUFFER, ligacao + 1, 0);
        GL43C.glUseProgram(antes);
    }
}
