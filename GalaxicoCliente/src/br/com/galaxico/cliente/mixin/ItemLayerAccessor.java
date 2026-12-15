package br.com.galaxico.cliente.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface ItemLayerAccessor {
    @Accessor("argumentForSpecialRendering") Object galaxico$argumento();
    @Accessor("particleMaterial") Material.Baked galaxico$particula();
}
