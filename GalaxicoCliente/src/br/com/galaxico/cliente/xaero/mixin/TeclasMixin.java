package br.com.galaxico.cliente.xaero.mixin;

import br.com.galaxico.cliente.xaero.SemMapa;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Teclas do minimapa. */
@Pseudo
@Mixin(targets = "xaero.hud.controls.key.KeyMappingTickHandler", remap = false)
abstract class TeclasMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$espaco(CallbackInfo volta) {
        if (SemMapa.agora()) { SemMapa.esquecer(); volta.cancel(); }
    }
}
