package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.BancadaTela;
import br.com.galaxico.cliente.Mira;
import br.com.galaxico.cliente.Telas;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Gui.class)
abstract class TrocaTelaMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void galaxico$segurar(Screen tela, CallbackInfo ci) {
        if (tela == null && BancadaTela.segurar()) { ci.cancel(); return; }
        Mira.antes(tela);
    }
    @Inject(method = "setScreen", at = @At("RETURN"))
    private void galaxico$tamanho(Screen tela, CallbackInfo ci) { Telas.ajustar(); Mira.depois(tela); }
}
