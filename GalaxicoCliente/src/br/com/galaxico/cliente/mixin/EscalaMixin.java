package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.Telas;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(Minecraft.class)
abstract class EscalaMixin {
    @ModifyArg(method = "resizeGui", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setGuiScale(I)V"))
    private int galaxico$escala(int original) { return Telas.escala(original); }
}
