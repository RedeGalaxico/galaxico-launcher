package br.com.galaxico.atmosferas;

import br.com.galaxico.atmosferas.mixin.PipelineMixin;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Fundo do Espaço sobre a saída do Iris. A profundidade do mundo protege a geometria da cena. */
public final class CeuOrbital {
    static final DepthStencilState FUNDO = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    private static final MethodHandle SHADER_ATIVO = localizarIris();
    private static RenderPipeline galaxia;

    private CeuOrbital() {}

    private static MethodHandle localizarIris() {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var instancia = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup()
                .findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class))
                .bindTo(instancia);
        } catch (ReflectiveOperationException | LinkageError semIris) {
            return null;
        }
    }

    public static boolean shaderAtivo() {
        if (SHADER_ATIVO == null) return false;
        try {
            return (boolean) SHADER_ATIVO.invokeExact();
        } catch (RuntimeException | LinkageError erro) {
            return false;
        } catch (Throwable erro) {
            throw new IllegalStateException("Falha ao consultar o Iris", erro);
        }
    }

    static void inicializar() {
        var shader = Identifier.fromNamespaceAndPath("galaxico_atmosferas", "core/galaxia");
        galaxia = PipelineMixin.galaxico$registrar(RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("galaxico", "pipeline/galaxia"))
            .withVertexShader(shader).withFragmentShader(shader)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(FUNDO)
            .withCull(false)
            .build());
    }

    public static void desenhar(RenderPass pass) {
        pass.setPipeline(RenderSystem.getCompiledPipeline(galaxia));
        RenderSystem.bindDefaultUniforms(pass);
        var matriz = new Matrix4f(RenderSystem.getModelViewStack());
        pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(matriz, new Vector4f(1)));
        pass.draw(3, 1, 0, 0);
    }

    public interface Camada {
        void galaxico$desenharFundoOrbital(RenderPass pass, Orbita.Vista vista);
    }
}
