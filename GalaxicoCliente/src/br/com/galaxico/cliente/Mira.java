package br.com.galaxico.cliente;

import br.com.galaxico.cliente.mixin.MouseAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;

/** Algumas trocas de tela fecham uma e abrem outra logo depois. O jogo levaria o mouse para o meio; aqui ele volta para onde estava. */
public final class Mira {
    private static double x, y; private static long quando;
    private Mira() { }
    private static boolean nossa(Screen s) { return s != null && (s.getClass().getName().startsWith("br.com.galaxico") || s instanceof DialogScreen<?>); }
    public static void antes(Screen nova) {
        var mc = Minecraft.getInstance();
        if (nova != null || mc.gui == null || !nossa(mc.gui.screen())) return;
        var m = (MouseAccessor) mc.mouseHandler; x = m.galaxico$x(); y = m.galaxico$y(); quando = System.currentTimeMillis();
    }
    public static void depois(Screen nova) {
        if (nova == null || quando == 0) return;
        var mc = Minecraft.getInstance();
        if (nossa(nova) && System.currentTimeMillis() - quando < 1500 && mc.isWindowActive()) {
            InputConstants.releaseMouse(mc.getWindow(), x, y);
            var m = (MouseAccessor) mc.mouseHandler; m.galaxico$x(x); m.galaxico$y(y);
        }
        quando = 0;
    }
}
