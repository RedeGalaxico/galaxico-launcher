package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.monster.piglin.PiglinModel;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PiglinModel.class)
abstract class PiglinMobMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/PiglinRenderState;)V", at=@At("TAIL"))
    private void galaxico$piglinmob(PiglinRenderState s, CallbackInfo ci) {
        br.com.galaxico.cliente.itens.Mobs.humanoide((PiglinModel)(Object)this,s);
    }
}
