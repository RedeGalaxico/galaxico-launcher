package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.armadura.Vestido;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Inject(method="translateToHand(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void galaxico$maoMob(HumanoidRenderState s, net.minecraft.world.entity.HumanoidArm lado,
                                com.mojang.blaze3d.vertex.PoseStack pilha, CallbackInfo ci) {
        if (!(s instanceof AvatarRenderState))
            br.com.galaxico.cliente.itens.Mobs.mao(s,((HumanoidModel<?>)(Object)this).getArm(lado),pilha);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void galaxico$animar(HumanoidRenderState estado, CallbackInfo ci) {
        if (estado instanceof AvatarRenderState avatar) {
            var modelo = (HumanoidModel<?>) (Object) this;
            Esqueleto.aplicar(modelo, avatar, ((Vestido) avatar).galaxico$pose());
            br.com.galaxico.cliente.anim.PoseCompartilhada.aplicar(modelo, avatar);
        } else {
            var modelo = (HumanoidModel<?>) (Object) this;
            // Estes dois modelos ainda sobrescrevem os braços depois de super.setupAnim.
            if (!(modelo instanceof net.minecraft.client.model.monster.skeleton.SkeletonModel)
                    && !(modelo instanceof net.minecraft.client.model.monster.piglin.PiglinModel))
                br.com.galaxico.cliente.itens.Mobs.humanoide(modelo,estado);
        }
    }
}
