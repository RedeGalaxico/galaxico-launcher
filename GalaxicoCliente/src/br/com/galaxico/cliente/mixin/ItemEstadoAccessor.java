package br.com.galaxico.cliente.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemEstadoAccessor {
    @Accessor("layers") ItemStackRenderState.LayerRenderState[] gx$camadas();
    @Accessor("activeLayerCount") int gx$usadas();
    @Accessor("displayContext") ItemDisplayContext gx$contexto();
    @Accessor("displayContext") void gx$contexto(ItemDisplayContext c);
}
