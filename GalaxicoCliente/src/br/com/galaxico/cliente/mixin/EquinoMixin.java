package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractEquineModel.class)
abstract class EquinoMixin {
    @Shadow @Final protected ModelPart rightHindLeg;
    @Shadow @Final protected ModelPart leftHindLeg;
    @Shadow @Final protected ModelPart rightFrontLeg;
    @Shadow @Final protected ModelPart leftFrontLeg;
    @Shadow @Final protected ModelPart body;
    @Shadow @Final protected ModelPart headParts;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/EquineRenderState;)V",at=@At("TAIL"))
    private void galaxico$trote(EquineRenderState s,CallbackInfo ci) {
        if (!PassosMobs.ativo(s) || s.standAnimation>0 || !rightHindLeg.hasChild("gx_joelho")) return;
        float v=PassosMobs.velocidade(s), fase=s.walkAnimationPos*.6662f;
        float peso=.29f*v*PassosMobs.seno(2*fase-1.57f);
        body.y+=peso;
        headParts.y+=peso*(1-s.eatAnimation);
        PassosMobs.casco(rightHindLeg);
        PassosMobs.casco(leftHindLeg);
        PassosMobs.casco(rightFrontLeg);
        PassosMobs.casco(leftFrontLeg);
    }
}
