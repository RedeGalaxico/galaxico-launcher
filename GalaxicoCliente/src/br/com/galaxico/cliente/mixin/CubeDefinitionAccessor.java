package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.core.Direction;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(CubeDefinition.class)
public interface CubeDefinitionAccessor {
    @Accessor("origin") Vector3fc galaxico$origem();
    @Accessor("dimensions") Vector3fc galaxico$tamanho();
    @Accessor("grow") CubeDeformation galaxico$folga();
    @Accessor("mirror") boolean galaxico$espelho();
    @Accessor("texCoord") UVPair galaxico$uv();
    @Accessor("texScale") UVPair galaxico$escala();
    @Accessor("visibleFaces") Set<Direction> galaxico$faces();
}
