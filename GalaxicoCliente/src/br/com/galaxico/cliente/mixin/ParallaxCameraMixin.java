package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.ParallaxZoom;
import br.com.galaxico.cliente.jetpack.VisualSupercruzeiro;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class ParallaxCameraMixin {
    @Inject(method = "calculateFov(F)F", at = @At("RETURN"), cancellable = true)
    private void galaxico$zoomWhileAiming(float partialTicks, CallbackInfoReturnable<Float> callback) {
        float original = callback.getReturnValueF();
        float zoomed = ParallaxZoom.fov(VisualSupercruzeiro.fov((Camera)(Object)this,original), partialTicks);
        if (zoomed != original) callback.setReturnValue(zoomed);
    }
}
