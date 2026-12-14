package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Esqueleto;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O item na mão acompanha o antebraço quando o cotovelo dobra. */
@Mixin(PlayerModel.class)
abstract class MaoDoItemMixin {
    @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
        at = @At("TAIL"))
    private void galaxico$antebraco(AvatarRenderState estado, HumanoidArm lado, PoseStack pilha, CallbackInfo ci) {
        var modelo = (PlayerModel) (Object) this;
        Esqueleto.antebraco(lado == HumanoidArm.RIGHT ? modelo.rightArm : modelo.leftArm, pilha);
    }
}
