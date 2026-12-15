package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Bones;
import net.minecraft.client.model.geom.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityModelSet.class)
abstract class MalhaMobMixin {
    @Inject(method="bakeLayer",at=@At("RETURN"),cancellable=true)
    private void galaxico$malha(ModelLayerLocation id, CallbackInfoReturnable<ModelPart> ci) {
        var original=ci.getReturnValue();
        var montado=Bones.preparar(id,original);
        if (montado!=original) ci.setReturnValue(montado);
    }
}
