package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.Telas;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(GuiGraphicsExtractor.class)
abstract class MedidaMixin {
    @ModifyReturnValue(method = "guiWidth", at = @At("RETURN")) private int galaxico$l(int v) { return Telas.medida(v, true); }
    @ModifyReturnValue(method = "guiHeight", at = @At("RETURN")) private int galaxico$a(int v) { return Telas.medida(v, false); }
}
