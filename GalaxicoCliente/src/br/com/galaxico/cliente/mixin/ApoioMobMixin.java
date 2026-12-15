package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Bones;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
abstract class ApoioMobMixin {
    @Inject(method="prepareModel",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V",shift=At.Shift.AFTER))
    private void galaxico$apoio(ModelFeatureRenderer.Submit<?> envio,CallbackInfo ci) {
        if (envio.state() instanceof LivingEntityRenderState s)
            Bones.finalizar(envio.model().root(),s);
    }
}
