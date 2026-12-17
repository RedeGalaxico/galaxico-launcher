package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.DiarioVisual;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.screens.dialog.DialogListDialogScreen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DialogScreen.class)
abstract class DiarioMixin {
    @Shadow private ScrollableLayout bodyScroll;
    @Shadow private Button warningButton;

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void galaxico$alinharDiario(CallbackInfo ci) {
        if ((Object) this instanceof DialogListDialogScreen tela)
            DiarioVisual.centralizar(bodyScroll, warningButton, tela.height);
    }
}
