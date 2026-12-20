package br.com.galaxico.cliente.mixin;
import net.minecraft.client.gui.*;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Hud.class)
abstract class PlacarMixin{
 @Inject(method="extractScoreboardSidebar",at=@At("HEAD"),cancellable=true)
 private void gxPlacar(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci){
  if(br.com.galaxico.cliente.PlacarHud.desenhar(g))ci.cancel();
 }
}