package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Diario3D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FocusableTextWidget.class)
abstract class RetratoMixin {
    @Unique private String galaxico$retrato;
    @Inject(method="<init>",at=@At("RETURN"))
    private void galaxico$identificar(CallbackInfo ci){
        galaxico$retrato=Diario3D.preparar((FocusableTextWidget)(Object)this);
    }
    @Inject(method="extractWidgetRenderState",at=@At("RETURN"))
    private void galaxico$desenhar(GuiGraphicsExtractor g,int x,int y,float tick,CallbackInfo ci){
        Diario3D.desenhar(galaxico$retrato,(FocusableTextWidget)(Object)this,g,x);
    }
}
