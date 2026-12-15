package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import br.com.galaxico.cliente.anim.PassosMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(QuadrupedModel.class)
abstract class QuadrupedeMixin {
    @Shadow @Final protected ModelPart head;
    @Shadow @Final protected ModelPart rightHindLeg;
    @Shadow @Final protected ModelPart leftHindLeg;
    @Shadow @Final protected ModelPart rightFrontLeg;
    @Shadow @Final protected ModelPart leftFrontLeg;
    @Shadow @Final protected ModelPart body;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V", at=@At("TAIL"))
    private void galaxico$quadrupede(LivingEntityRenderState s, CallbackInfo ci) {
        PassosMobs.quatro(s,head,body,rightHindLeg,leftHindLeg,rightFrontLeg,leftFrontLeg);
    }
}
