package br.com.galaxico.cliente.mixin;

import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemDisplayEntityRenderState.class)
public interface PecaEstadoAccessor {
    @Mutable @Accessor("item") void gx$item(ItemStackRenderState item);
}
