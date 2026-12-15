package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.monster.spider.SpiderModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import br.com.galaxico.cliente.anim.PassosMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpiderModel.class)
abstract class AranhaMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightHindLeg;
    @Shadow @Final private ModelPart leftHindLeg;
    @Shadow @Final private ModelPart rightFrontLeg;
    @Shadow @Final private ModelPart leftFrontLeg;
    @Shadow @Final private ModelPart rightMiddleHindLeg;
    @Shadow @Final private ModelPart leftMiddleHindLeg;
    @Shadow @Final private ModelPart rightMiddleFrontLeg;
    @Shadow @Final private ModelPart leftMiddleFrontLeg;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V", at=@At("TAIL"))
    private void galaxico$aranha(LivingEntityRenderState s, CallbackInfo ci) {
        if (!PassosMobs.ativo(s)) return;
        float fase=s.walkAnimationPos*.6662f, v=PassosMobs.velocidade(s);
        head.y+=.12f*PassosMobs.seno(s.ageInTicks*.13f)+.29f*v*PassosMobs.seno(2*fase);
        head.zRot+=.045f*v*PassosMobs.seno(fase);
        PassosMobs.par(rightHindLeg,leftHindLeg,fase,v);
        PassosMobs.par(rightMiddleHindLeg,leftMiddleHindLeg,fase+1.57f,v);
        PassosMobs.par(rightMiddleFrontLeg,leftMiddleFrontLeg,fase+3.14f,v);
        PassosMobs.par(rightFrontLeg,leftFrontLeg,fase+4.71f,v);
        apoiar(rightHindLeg,leftHindLeg,2*fase,v);
        apoiar(rightMiddleHindLeg,leftMiddleHindLeg,2*fase+2.90f,v);
        apoiar(rightMiddleFrontLeg,leftMiddleFrontLeg,2*fase-.48f,v);
        apoiar(rightFrontLeg,leftFrontLeg,2*fase+2.42f,v);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void apoiar(ModelPart d,ModelPart e,float fase,float v) {
        br.com.galaxico.cliente.anim.mobs.Spider.apoiar(d,-1,fase,v);
        br.com.galaxico.cliente.anim.mobs.Spider.apoiar(e,1,fase,v);
    }
}
