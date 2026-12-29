package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Sons;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Os botões dos diálogos do servidor usam o mesmo clique das outras telas do Galáxico. */
@Mixin(AbstractWidget.class)
abstract class CliqueMixin {
    @Inject(method = "playButtonClickSound", at = @At("HEAD"), cancellable = true)
    private static void galaxico$clique(SoundManager sons, CallbackInfo ci) {
        if (Sons.nossaTela()) { Sons.clique(); ci.cancel(); }
    }
}
