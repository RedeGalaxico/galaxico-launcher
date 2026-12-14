package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CubeDeformation.class)
public interface CubeDeformationAccessor {
    @Accessor("growX") float galaxico$x();
    @Accessor("growY") float galaxico$y();
    @Accessor("growZ") float galaxico$z();
}
