package br.com.galaxico.cliente.mixin;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.function.Supplier;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import org.joml.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface CamadaItemAccessor {
    @Accessor("quads") ItemQuads gx$faces();
    @Accessor("usesBlockLight") boolean gx$luz();
    @Accessor("particleMaterial") Material.Baked gx$material();
    @Accessor("itemTransform") ItemTransform gx$posicao();
    @Accessor("localTransform") Matrix4f gx$ajuste();
    @Accessor("foilType") ItemStackRenderState.FoilType gx$brilho();
    @Accessor("tintLayers") IntList gx$cores();
    @Accessor("specialRenderer") SpecialModelRenderer<?> gx$especial();
    @Accessor("extents") Supplier<Vector3fc[]> gx$cantos();
}
