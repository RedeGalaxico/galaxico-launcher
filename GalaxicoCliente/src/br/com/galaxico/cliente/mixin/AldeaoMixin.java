package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import br.com.galaxico.cliente.anim.PassosMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerModel.class)
abstract class AldeaoMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart arms;
    @Shadow @Final private ModelPart rightLeg;
    @Shadow @Final private ModelPart leftLeg;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)V", at=@At("TAIL"))
    private void galaxico$aldeao(VillagerRenderState s, CallbackInfo ci) {
        if (!PassosMobs.ativo(s)) return;
        float fase=s.walkAnimationPos*.6662f, v=PassosMobs.velocidade(s);
        float lado=v*PassosMobs.seno(fase);
        float sobe=.13f*PassosMobs.seno(.087f*s.ageInTicks)+.33f*v*PassosMobs.seno(2*fase);
        arms.y+=sobe;
        arms.zRot+=.052f*lado;
        if (!s.isUnhappy) {
            head.y+=sobe*.72f;
            head.zRot-=.04f*lado;
        }
        rightLeg.y-=.71f*Math.max(0,lado);
        leftLeg.y-=.71f*Math.max(0,-lado);
    }
}
