package br.com.galaxico.cliente.xaero.mixin;

import br.com.galaxico.cliente.xaero.SemMapa;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O minimapa e os textos dele. */
@Pseudo
@Mixin(targets = "xaero.hud.render.HudRenderer", remap = false)
abstract class MinimapaMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$espaco(CallbackInfo volta) {
        if (SemMapa.agora()) { volta.cancel(); }
    }
}
