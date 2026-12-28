package br.com.galaxico.cliente.xaero.mixin;

import br.com.galaxico.cliente.xaero.SemMapa;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Os marcos do Xaero desenhados no mundo. */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.element.render.world.MinimapElementWorldRendererHandler", remap = false)
abstract class MarcosMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$espaco(CallbackInfo volta) {
        if (SemMapa.agora()) { volta.cancel(); }
    }
}
