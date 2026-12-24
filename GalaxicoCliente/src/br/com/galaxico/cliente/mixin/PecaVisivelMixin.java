package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.PecaExibida;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelExtractor.class)
abstract class PecaVisivelMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void gxFora(Entity ent, Frustum camera, double x, double y, double z, float parcial, long tempo, CallbackInfoReturnable<Boolean> ci) {
        if (ent instanceof Display.ItemDisplay peca && PecaExibida.fora(peca, camera, parcial)) ci.setReturnValue(false);
    }
}
