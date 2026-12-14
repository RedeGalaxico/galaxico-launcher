package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Bloqueios;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Evento 29 (escudo bloqueou um golpe): o servidor envia a todos; os itens 3D reagem com o seletor blocked_hit. */
@Mixin(LivingEntity.class)
abstract class BloqueioMixin {
    @Inject(method = "handleEntityEvent(B)V", at = @At("HEAD"))
    private void galaxico$bloqueio(byte evento, CallbackInfo ci) {
        if (evento == 29) Bloqueios.registrar((LivingEntity) (Object) this);
    }
}
