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
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void galaxico$animar(HumanoidRenderState estado, CallbackInfo ci) {
        if (estado instanceof AvatarRenderState avatar) {
            Esqueleto.aplicar((HumanoidModel<?>) (Object) this, avatar, ((Vestido) avatar).galaxico$pose());
        }
    }
}
