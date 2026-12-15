package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IllagerModel.class)
abstract class InvasorMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightArm;
    @Shadow @Final private ModelPart leftArm;
    @Shadow @Final private ModelPart rightLeg;
    @Shadow @Final private ModelPart leftLeg;

    @Inject(method="translateToHand(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void galaxico$maoInvasor(IllagerRenderState s, net.minecraft.world.entity.HumanoidArm lado,
                                    com.mojang.blaze3d.vertex.PoseStack pilha, CallbackInfo ci) {
        br.com.galaxico.cliente.itens.Mobs.mao(s,lado==net.minecraft.world.entity.HumanoidArm.RIGHT?rightArm:leftArm,pilha);
    }

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;)V", at=@At("TAIL"))
    private void galaxico$invasor(IllagerRenderState s, CallbackInfo ci) {
        br.com.galaxico.cliente.itens.Mobs.invasor(s,head,rightArm,leftArm,rightLeg,leftLeg);
    }
}
