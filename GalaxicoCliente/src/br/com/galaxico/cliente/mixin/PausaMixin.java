package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.EditorHuds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PauseScreen.class)
abstract class PausaMixin extends Screen {
    @Shadow public abstract boolean showsPauseMenu();
    private PausaMixin() { super(Component.empty()); }
    @Inject(method = "init", at = @At("RETURN"))
    private void galaxico$huds(CallbackInfo ci) {
        if (showsPauseMenu()) addRenderableWidget(Button.builder(Component.translatable("galaxico.huds.botao"),
            b -> Minecraft.getInstance().gui.setScreen(new EditorHuds(this))).bounds(6, height - 26, 90, 20).build());
    }
}
