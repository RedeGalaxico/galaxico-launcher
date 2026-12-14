package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(PartDefinition.class)
public interface PartDefinitionAccessor {
    @Accessor("cubes") List<CubeDefinition> galaxico$caixas();
    @Accessor("partPose") PartPose galaxico$pose();
}
