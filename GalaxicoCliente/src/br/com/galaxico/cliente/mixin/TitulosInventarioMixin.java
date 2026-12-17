package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.TitulosInventario;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Somente as quatro implementações que desenham legendas nativas #404040. */
@Mixin({AbstractContainerScreen.class,InventoryScreen.class,CreativeModeInventoryScreen.class,MerchantScreen.class})
abstract class TitulosInventarioMixin {
    @Redirect(method="extractLabels",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
    private void galaxico$legenda(GuiGraphicsExtractor g, Font font, Component original, int x, int y, int cor, boolean sombra) {
        if (cor != 0xff404040 || sombra || !TitulosInventario.desenhar(this,g,font,original,x,y))
            g.text(font,original,x,y,cor,sombra);
    }
}
