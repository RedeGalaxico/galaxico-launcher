package br.com.galaxico.cliente.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStateAccessor {
    @Accessor("activeLayerCount") int galaxico$camadas();
    @Accessor("activeLayerCount") void galaxico$camadas(int quantas);
    @Accessor("layers") ItemStackRenderState.LayerRenderState[] galaxico$lista();
}