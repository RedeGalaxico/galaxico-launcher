package br.com.galaxico.cliente.xaero.mixin;

import br.com.galaxico.cliente.xaero.SemMapa;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A tecla M abre as rotas da nave, e não o mapa-múndi. */
@Pseudo
@Mixin(targets = "xaero.map.controls.ControlsHandler", remap = false)
abstract class MapaMundiMixin {
    @Inject(method = "keyDown", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$espaco(CallbackInfo volta) {
        if (SemMapa.agora()) { volta.cancel(); }
    }
}
