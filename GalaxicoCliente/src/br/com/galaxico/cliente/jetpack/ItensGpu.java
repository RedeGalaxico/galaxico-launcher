package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.CompatibilidadeGrafica;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.lang.invoke.*;
import java.nio.ByteBuffer;
import java.util.*;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

/**
 * Itens opacos comuns (bancadas, personagens, enfeites). As faces de cada modelo vão uma vez para a placa e cada quadro só
 * leva posição, luz e cores. Usa apenas vértices e instâncias do OpenGL 3.3, que o jogo já exige: sem buffer de textura,
 * sem instância inicial e sem computação. O que não couber nessa regra segue pelo desenho original.
 */
public final class ItensGpu {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("galaxico", "core/itens");
    public static final Identifier BASE = Identifier.withDefaultNamespace("core/item");
    /** Trechos do programa do jogo que são trocados. Se um deles faltar ou se repetir, vale o desenho original. */
    private static final String[] ENTRADAS = {
        "layout(location = 0) in vec3 Position;", "layout(location = 1) in vec4 Color;", "layout(location = 2) in vec2 UV0;",
        "layout(location = 3) in ivec2 UV1;", "layout(location = 4) in ivec2 UV2;", "layout(location = 6) in vec3 Normal;", "void main() {"};
    private static volatile boolean semFonte;
    private static final int VERTICE = 32, INSTANCIA = 128, CORES = 4, TINTA_LIVRE = 15;
    private static final int BLOCO = 4 << 20;
    private static final long LIMITE = 96L << 20, POR_QUADRO = 4L << 20;

    private static final Map<Object, Malha> malhas = new IdentityHashMap<>();
    private static final Map<RenderPipeline, RenderPipeline> receitas = new IdentityHashMap<>();
    private static final List<GpuBuffer> blocos = new ArrayList<>();
    private static final ArrayDeque<GpuBuffer> livres = new ArrayDeque<>();
    private static final List<GpuBuffer> emUso = new ArrayList<>();
    private static GpuBuffer aberto;
    private static int ocupado;
    private static long bytes, enviados, registrado, tentar, desenhos, itens, quadros;
    private static int geracao;
    private static boolean desligado, original;
    private static MethodHandle marcar;
    static {
        try {
            var api = Class.forName("net.caffeinemc.mods.sodium.api.texture.SpriteUtil");
            marcar = MethodHandles.publicLookup().findVirtual(api, "markSpriteActive", MethodType.methodType(void.class, TextureAtlasSprite.class))
                .bindTo(api.getField("INSTANCE").get(null));
        } catch (Throwable semSodium) { marcar = null; }
    }

    private record Parte(RenderType tipo, GpuBuffer gpu, int base, int indices) {}
    private static final class Malha {
        final List<Parte> partes = new ArrayList<>();
        TextureAtlasSprite[] animados = {};
        boolean serve;
        long marcado = -1;
    }
    private static final class Passada {
        final PreparedRenderType tipo;
        final CompiledRenderPipeline programa;
        final List<Parte> partes = new ArrayList<>();
        int[] primeiro = new int[64], quantos = new int[64];
        Passada(PreparedRenderType t, CompiledRenderPipeline p) { tipo = t; programa = p; }
        void juntar(Parte p, int i) {
            int n = partes.size();
            if (n > 0 && partes.get(n - 1) == p && primeiro[n - 1] + quantos[n - 1] == i) { quantos[n - 1]++; return; }
            if (n == primeiro.length) { primeiro = Arrays.copyOf(primeiro, n * 2); quantos = Arrays.copyOf(quantos, n * 2); }
            partes.add(p); primeiro[n] = i; quantos[n] = 1;
        }
    }
    /** O que saiu da lista original e como desenhar. */
    public static final class Lote {
        public final List<Object> restantes = new ArrayList<>();
        private final Map<RenderType, Passada> passadas = new LinkedHashMap<>();
        private GpuBuffer instancias;
        public void desenhar(RenderPass pass) {
            for (var a : passadas.values()) {
                var auto = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                pass.setPipeline(a.programa);
                var corte = a.tipo.scissorState();
                if (corte.enabled()) pass.enableScissor(corte.x(), corte.y(), corte.width(), corte.height());
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", a.tipo.dynamicTransforms());
                for (var t : a.tipo.textures()) pass.setUniform(t.name(), t.textureView(), t.sampler());
                GpuBuffer atual = null;
                for (int i = 0; i < a.partes.size(); i++) {
                    var p = a.partes.get(i);
                    if (atual != p.gpu) {
                        atual = p.gpu;
                        pass.setVertexBuffer(0, atual.slice());
                        var info = new StagedVertexBuffer.ExecuteInfo(atual, null, auto.type(), 0, 0, p.indices, PrimitiveTopology.QUADS);
                        pass.setIndexBuffer(info.indexBuffer(), info.indexType());
                    }
                    pass.setVertexBuffer(1, instancias.slice((long) a.primeiro[i] * INSTANCIA, (long) a.quantos[i] * INSTANCIA));
                    pass.drawIndexed(p.indices, a.quantos[i], 0, p.base, 0);
                    desenhos++;
                }
            }
        }
    }

    private ItensGpu() {}

    public static Lote preparar(List<?> lista, boolean ordenado) {
        if (desligado || original || ordenado || lista.isEmpty() || CompatibilidadeGrafica.ativa() || FrotaGpu.comShader() || !RenderSystem.isOnRenderThread()) return null;
        Lote lote = null;
        ByteBuffer dados = null;
        try {
            int n = 0;
            for (int k = 0; k < lista.size(); k++) {
                Object o = lista.get(k);
                Malha m = null;
                if (o instanceof ItemFeatureRenderer.Submit s && s.outlineColor() == 0 && s.foilType() == ItemStackRenderState.FoilType.NONE) {
                    m = malha(s.quads());
                    if (m != null && !m.serve) m = null;
                    if (m != null && !abrir(lote == null ? lote = new Lote() : lote, m)) m = null;
                }
                if (m == null) {
                    if (lote == null) lote = new Lote();
                    lote.restantes.add(o);
                    continue;
                }
                if (dados == null) dados = MemoryUtil.memAlloc((lista.size() - k) * INSTANCIA);
                escrever(MemoryUtil.memAddress0(dados) + (long) n * INSTANCIA, (ItemFeatureRenderer.Submit) o);
                for (var p : m.partes) lote.passadas.get(p.tipo).juntar(p, n);
                if (marcar != null && m.marcado != quadros) { m.marcado = quadros; for (var a : m.animados) marcar.invoke(a); }
                n++;
            }
            if (n == 0) return null;
            dados.limit(n * INSTANCIA);
            lote.passadas.values().removeIf(a -> a.partes.isEmpty());
            lote.instancias = instancias(dados);
            int maior = 0;
            for (var a : lote.passadas.values()) for (var p : a.partes) maior = Math.max(maior, p.indices);
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(maior);
            itens += n;
            return lote;
        } catch (Throwable e) {
            falha("preparo", e);
            return null;
        } finally {
            if (dados != null) MemoryUtil.memFree(dados);
        }
    }

    /** O Sodium só anima a textura que alguém avisa que está à vista. */
    public static void avisar(TextureAtlasSprite[] animados) throws Throwable {
        if (marcar != null) for (var a : animados) marcar.invoke(a);
    }

    /** Só este desenho é desligado; o resto do mod continua como estava. */
    public static void falha(String etapa, Throwable e) {
        if (!desligado) System.err.println("[GX_ITENS] Voltando ao desenho original (" + etapa + "): " + e);
        desligado = true;
    }

    private static boolean abrir(Lote lote, Malha m) {
        for (var p : m.partes) if (!lote.passadas.containsKey(p.tipo)) {
            var pronto = p.tipo.prepare();
            var programa = programa(pronto.pipeline());
            if (programa == null) return false;
            lote.passadas.put(p.tipo, new Passada(pronto, programa));
        }
        return true;
    }

    private static void escrever(long b, ItemFeatureRenderer.Submit s) {
        var pose = s.pose();
        var m = pose.pose();
        var n = pose.normal();
        int luz = s.lightCoords(), camada = s.overlayCoords();
        linha(b, m.m00(), m.m01(), m.m02(), camada & 65535);
        linha(b + 16, m.m10(), m.m11(), m.m12(), camada >>> 16);
        linha(b + 32, m.m20(), m.m21(), m.m22(), luz & 65535);
        linha(b + 48, m.m30(), m.m31(), m.m32(), luz >>> 16);
        linha(b + 64, n.m00(), n.m01(), n.m02(), 0);
        linha(b + 80, n.m10(), n.m11(), n.m12(), 0);
        linha(b + 96, n.m20(), n.m21(), n.m22(), 0);
        int[] t = s.tintLayers();
        for (int i = 0; i < CORES; i++) MemoryUtil.memPutInt(b + 112 + i * 4L, i < t.length ? t[i] : -1);
    }
    private static void linha(long b, float x, float y, float z, float w) {
        MemoryUtil.memPutFloat(b, x); MemoryUtil.memPutFloat(b + 4, y); MemoryUtil.memPutFloat(b + 8, z); MemoryUtil.memPutFloat(b + 12, w);
    }

    private static Malha malha(List<BakedQuad> faces) {
        var m = malhas.get(faces);
        if (m != null) return m;
        // Um modelo novo pode esperar o próximo quadro. Assim chegar a um lugar cheio não causa engasgo.
        long tamanho = faces.size() * 4L * VERTICE;
        if (enviados > 0 && enviados + tamanho > POR_QUADRO) return null;
        if (bytes + tamanho > LIMITE || malhas.size() > 20000) { limpar(); if (tamanho > LIMITE / 2) return null; }
        m = new Malha();
        malhas.put(faces, m);
        var porTipo = new LinkedHashMap<RenderType, List<BakedQuad>>();
        var animados = new LinkedHashSet<TextureAtlasSprite>();
        for (var q : faces) {
            var info = q.materialInfo();
            var tipo = info.itemRenderType();
            if (info.isTinted() && info.tintIndex() >= CORES || tipo.sortOnUpload() || tipo.primitiveTopology() != PrimitiveTopology.QUADS || tipo.format() != DefaultVertexFormat.ENTITY) return m;
            porTipo.computeIfAbsent(tipo, k -> new ArrayList<>()).add(q);
            if (info.sprite() != null && info.sprite().contents().isAnimated()) animados.add(info.sprite());
        }
        var cor = new QuadInstance();
        cor.setColor(-1); cor.setLightCoords(0); cor.setOverlayCoords(0);
        var parada = new PoseStack().last();
        for (var e : porTipo.entrySet()) {
            var lista = e.getValue();
            int n = lista.size() * 4;
            ByteBuffer saida = MemoryUtil.memAlloc(n * VERTICE);
            // O próprio escritor do jogo monta a face parada. Normais e cores ficam iguais com e sem Sodium.
            try (var arena = new ByteBufferBuilder(n * DefaultVertexFormat.ENTITY.getVertexSize())) {
                var escritor = new BufferBuilder(arena, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
                for (var q : lista) escritor.putBakedQuad(parada, q, cor);
                try (var pronta = escritor.buildOrThrow()) {
                    var d = pronta.vertexBuffer();
                    int o = d.position();
                    if (d.remaining() != n * 36) return m;
                    for (int v = 0; v < n; v++, o += 36) {
                        var info = lista.get(v >> 2).materialInfo();
                        saida.putFloat(d.getFloat(o)).putFloat(d.getFloat(o + 4)).putFloat(d.getFloat(o + 8));
                        saida.putInt(d.getInt(o + 12));
                        saida.putFloat(d.getFloat(o + 16)).putFloat(d.getFloat(o + 20));
                        saida.put(d.get(o + 32)).put(d.get(o + 33)).put(d.get(o + 34)).put((byte) 0);
                        saida.putInt((info.isTinted() && info.tintIndex() >= 0 ? info.tintIndex() : TINTA_LIVRE) | info.lightEmission() << 8);
                    }
                }
                saida.flip();
                m.partes.add(enviar(e.getKey(), saida, n));
            } finally { MemoryUtil.memFree(saida); }
        }
        m.animados = animados.toArray(TextureAtlasSprite[]::new);
        m.serve = !m.partes.isEmpty();
        return m;
    }

    private static Parte enviar(RenderType tipo, ByteBuffer dados, int vertices) {
        int n = dados.remaining();
        if (aberto == null || ocupado + n > aberto.size()) {
            long t = Math.max(BLOCO, n);
            aberto = RenderSystem.getDevice().createBuffer(() -> "Galaxico / itens", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, t);
            blocos.add(aberto);
            ocupado = 0;
            bytes += t;
        }
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(aberto.slice(ocupado, n), dados);
        var p = new Parte(tipo, aberto, ocupado / VERTICE, vertices / 4 * 6);
        ocupado += n;
        enviados += n;
        return p;
    }

    private static GpuBuffer instancias(ByteBuffer dados) {
        int n = dados.remaining();
        GpuBuffer b = null;
        for (var it = livres.iterator(); it.hasNext(); ) { var x = it.next(); if (x.size() >= n) { b = x; it.remove(); break; } }
        if (b == null) b = RenderSystem.getDevice().createBuffer(() -> "Galaxico / posicoes de itens", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, Math.max(8192, Integer.highestOneBit(n) * 2));
        emUso.add(b);
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(b.slice(0, n), dados);
        return b;
    }

    /** Uma tabela só é reaproveitada quando a placa termina o quadro que a usou. */
    static Runnable recolher() {
        if (emUso.isEmpty()) return null;
        var lote = List.copyOf(emUso);
        emUso.clear();
        int atual = geracao;
        return () -> { for (var b : lote) if (atual == geracao && livres.size() < 48) livres.add(b); else b.close(); };
    }

    static void quadro() {
        enviados = 0;
        quadros++;
        br.com.galaxico.cliente.itens.PecaExibida.quadro();
        original = Boolean.getBoolean("galaxico.otimizacao.itensOriginais");
        long agora = System.nanoTime();
        if (itens > 0 && agora - registrado > 60_000_000_000L) { registrado = agora; registro(); }
    }

    static void registro() {
        System.out.println("[GX_ITENS] modelos=" + malhas.size() + " bytes=" + bytes + " itens=" + itens + " desenhos=" + desenhos + " original=" + (desligado || original) + " " + br.com.galaxico.cliente.itens.PecaExibida.registro());
    }

    static void limpar() {
        br.com.galaxico.cliente.itens.PecaExibida.limpar();
        malhas.clear();
        blocos.forEach(FrotaGpu::liberar);
        blocos.clear();
        livres.forEach(GpuBuffer::close);
        livres.clear();
        receitas.clear();
        aberto = null;
        ocupado = 0;
        bytes = 0;
        tentar = 0;
        semFonte = false;
        geracao++;
    }

    public static String fonte(String base) {
        if (base == null) return null;
        base = base.replace("\r\n", "\n");
        for (var trecho : ENTRADAS) if (base.indexOf(trecho) < 0 || base.indexOf(trecho) != base.lastIndexOf(trecho)) {
            semFonte = true;
            System.out.println("[GX_ITENS] Programa de itens diferente do padrão, falta: " + trecho);
            return null;
        }
        return base
            .replace("layout(location = 0) in vec3 Position;", "layout(location = 0) in vec3 gxPos;")
            .replace("layout(location = 1) in vec4 Color;", "layout(location = 1) in vec4 gxCor;")
            .replace("layout(location = 3) in ivec2 UV1;", "layout(location = 3) in ivec4 gxN;")
            .replace("layout(location = 4) in ivec2 UV2;", "layout(location = 4) in int gxInfo;")
            .replace("layout(location = 6) in vec3 Normal;", """
                layout(location = 5) in vec4 gxX;
                layout(location = 6) in vec4 gxY;
                layout(location = 7) in vec4 gxZ;
                layout(location = 8) in vec4 gxT;
                layout(location = 9) in vec4 gxNx;
                layout(location = 10) in vec4 gxNy;
                layout(location = 11) in vec4 gxNz;
                layout(location = 12) in vec4 gxCor0;
                layout(location = 13) in vec4 gxCor1;
                layout(location = 14) in vec4 gxCor2;
                layout(location = 15) in vec4 gxCor3;
                vec3 Position, Normal;
                vec4 Color;
                ivec2 UV1, UV2;
                """)
            .replace("void main() {", """
                void main() {
                    Position = gxX.xyz * gxPos.x + gxY.xyz * gxPos.y + gxZ.xyz * gxPos.z + gxT.xyz;
                    vec3 gxM = vec3(gxN.xyz) / 127.0;
                    Normal = gxNx.xyz * gxM.x + gxNy.xyz * gxM.y + gxNz.xyz * gxM.z;
                    Normal *= 1.0 / sqrt(dot(Normal, Normal) + 1e-12);
                    int gxTinta = gxInfo & 255;
                    int gxBrilho = gxInfo >> 8;
                    Color = gxCor;
                    if (gxTinta == 0) Color *= gxCor0.bgra;
                    else if (gxTinta == 1) Color *= gxCor1.bgra;
                    else if (gxTinta == 2) Color *= gxCor2.bgra;
                    else if (gxTinta == 3) Color *= gxCor3.bgra;
                    UV1 = ivec2(vec2(gxX.w, gxY.w) + 0.5);
                    UV2 = ivec2(vec2(gxZ.w, gxT.w) + 0.5);
                    if (gxBrilho > 0) UV2 = max((UV2 >> 4) & 15, ivec2(gxBrilho)) << 4;
                """);
    }

    private static CompiledRenderPipeline programa(RenderPipeline p) {
        if (semFonte) return null;
        long agora = System.nanoTime();
        if (tentar != 0 && agora < tentar) return null;
        var receita = receitas.get(p);
        if (receita == null) {
            if (!BASE.equals(p.getShaders().get(ShaderType.VERTEX)) || p.getVertexFormatBinding(0) != DefaultVertexFormat.ENTITY) return null;
            var v = VertexFormat.builder(0).addAttribute("gxPos", GpuFormat.RGB32_FLOAT).addAttribute("gxCor", GpuFormat.RGBA8_UNORM)
                .addAttribute("UV0", GpuFormat.RG32_FLOAT).addAttribute("gxN", GpuFormat.RGBA8_SINT).addAttribute("gxInfo", GpuFormat.R32_SINT).build();
            var i = VertexFormat.builder(1);
            for (var nome : new String[]{"gxX", "gxY", "gxZ", "gxT", "gxNx", "gxNy", "gxNz"}) i.addAttribute(nome, GpuFormat.RGBA32_FLOAT);
            for (int c = 0; c < CORES; c++) i.addAttribute("gxCor" + c, GpuFormat.RGBA8_UNORM);
            var inst = i.build();
            if (v.getVertexSize() != VERTICE || inst.getVertexSize() != INSTANCIA) throw new IllegalStateException("Formato " + v.getVertexSize() + "/" + inst.getVertexSize());
            var b = RenderPipeline.builder().withLocation(ID).withVertexShader(ID).withFragmentShader(p.getShaders().get(ShaderType.FRAGMENT))
                .withCull(p.isCull()).withPolygonMode(p.getPolygonMode()).withVertexBinding(0, v).withVertexBinding(1, inst)
                .withPrimitiveTopology(p.getPrimitiveTopology()).withDepthStencilState(p.getDepthStencilState());
            for (var f : p.getShaderDefines().flags()) b.withShaderDefine(f);
            for (var kv : p.getShaderDefines().values().entrySet()) b.withShaderDefine(kv.getKey(), Float.parseFloat(kv.getValue()));
            for (var l : p.getBindGroupLayouts()) b.withBindGroupLayout(l);
            for (int c = 0; c < p.getColorTargetStates().size(); c++) b.withColorTargetState(c, p.getColorTargetStates().get(c));
            receitas.put(p, receita = b.build());
        }
        var pronto = RenderSystem.getCompiledPipelineNullable(receita);
        if (pronto == null) {
            if (tentar == 0) System.out.println("[GX_ITENS] Programa indisponível, usando o desenho original");
            tentar = agora + 1_000_000_000L;
        } else tentar = 0;
        return pronto;
    }
}
