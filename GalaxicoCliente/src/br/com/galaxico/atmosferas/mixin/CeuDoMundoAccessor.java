package br.com.galaxico.atmosferas.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
interface CeuDoMundoAccessor {
    @Accessor("levelRenderState")
    LevelRenderState galaxico$estado();

    @Accessor("skyRenderer")
    SkyRenderer galaxico$ceu();
}
