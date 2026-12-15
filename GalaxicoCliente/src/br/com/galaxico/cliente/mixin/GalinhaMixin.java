package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import br.com.galaxico.cliente.anim.PassosMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdultChickenModel.class)
abstract class GalinhaMixin {
    @Shadow @Final private ModelPart head;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;)V", at=@At("TAIL"))
    private void galaxico$galinha(ChickenRenderState s, CallbackInfo ci) {
        if (!PassosMobs.ativo(s)) return;
        float fase=s.walkAnimationPos*1.3324f, v=PassosMobs.velocidade(s);
        head.z-=.64f*v*PassosMobs.seno(fase);
        head.y+=.33f*v*PassosMobs.seno(fase-1.1f);
        head.xRot+=.054f*v*PassosMobs.seno(fase)+.018f*PassosMobs.seno(s.ageInTicks*.16f);
    }
}
