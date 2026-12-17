package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.DiarioVisual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogListDialogScreen;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O Minecraft pode soltar e recentralizar o mouse ao substituir o diálogo do servidor. */
@Mixin(Gui.class)
abstract class CursorDiarioMixin {
    @Unique private double galaxico$x, galaxico$y;
    @Unique private long galaxico$ate;

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void galaxico$antesDaTroca(Screen proxima, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        Screen atual = ((Gui)(Object)this).screen();
        if (atual != null) galaxico$ate = 0;
        if (atual instanceof DialogListDialogScreen && DiarioVisual.ehDiario(atual)
                && mc.isWindowActive() && (proxima == null || proxima instanceof DialogListDialogScreen)) {
            galaxico$x = mc.mouseHandler.xpos();
            galaxico$y = mc.mouseHandler.ypos();
            galaxico$ate = System.nanoTime() + 350_000_000L;
        }
    }

    @Inject(method = "setScreen", at = @At("RETURN"))
    private void galaxico$aposTroca(Screen proxima, CallbackInfo ci) {
        if (proxima == null || galaxico$ate == 0) return;
        boolean recente = System.nanoTime() < galaxico$ate;
        galaxico$ate = 0;
        if (!recente || !(proxima instanceof DialogListDialogScreen) || !DiarioVisual.ehDiario(proxima)) return;
        var mc = Minecraft.getInstance();
        var w = mc.getWindow();
        if (!mc.isWindowActive() || mc.gui.screen() != proxima || galaxico$x < 0 || galaxico$y < 0
                || galaxico$x >= w.getScreenWidth() || galaxico$y >= w.getScreenHeight()) return;
        SDLMouse.SDL_WarpMouseInWindow(w.handle(), (float)galaxico$x, (float)galaxico$y);
    }
}
