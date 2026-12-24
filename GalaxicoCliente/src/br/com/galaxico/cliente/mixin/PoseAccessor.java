package br.com.galaxico.cliente.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PoseStack.Pose.class)
public interface PoseAccessor {
    @Accessor("trustedNormals") boolean gx$certas();
    @Accessor("trustedNormals") void gx$certas(boolean v);
}
