package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerTabOverlay.class)
abstract class TabMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void galaxico$painel(GuiGraphicsExtractor g, int largura, Scoreboard placar, Objective obj, CallbackInfo ci) {
        // O editor já mostra o painel: evita desenhar duas vezes.
        if (Minecraft.getInstance().gui.screen() instanceof EditorHuds && TabHud.ativo(Minecraft.getInstance())
            || TabHud.desenhar(g, ((TabAccessor) this).galaxico$jogadores(), (PlayerTabOverlay) (Object) this)) ci.cancel();
    }
}
