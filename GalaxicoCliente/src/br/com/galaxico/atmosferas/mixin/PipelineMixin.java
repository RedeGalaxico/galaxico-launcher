package br.com.galaxico.atmosferas.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderPipelines.class)
public interface PipelineMixin {
    @Invoker("register")
    static RenderPipeline galaxico$registrar(RenderPipeline pipeline){throw new AssertionError();}
}
