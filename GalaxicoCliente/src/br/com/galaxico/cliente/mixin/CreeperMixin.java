package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.monster.creeper.CreeperModel;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import br.com.galaxico.cliente.anim.PassosMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreeperModel.class)
abstract class CreeperMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightHindLeg;
    @Shadow @Final private ModelPart leftHindLeg;
    @Shadow @Final private ModelPart rightFrontLeg;
    @Shadow @Final private ModelPart leftFrontLeg;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/CreeperRenderState;)V", at=@At("TAIL"))
    private void galaxico$creeper(CreeperRenderState s, CallbackInfo ci) {
        PassosMobs.quatro(s,head,null,rightHindLeg,leftHindLeg,rightFrontLeg,leftFrontLeg);
    }
}
