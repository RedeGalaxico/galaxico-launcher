package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
/** Aplica a posição e o tamanho escolhidos aos HUDs do próprio jogo. */
@Mixin(Hud.class)
abstract class HudsMixin {
    @Shadow private Component overlayMessageString;
    @Shadow private int overlayMessageTime;

    @Unique private static void galaxico$em(Huds hud, GuiGraphicsExtractor g, Runnable original) {
        hud.abrir(g);
        try { original.run(); } finally { hud.fechar(g); }
    }

    /** Com uma bancada em outro tamanho, os HUDs atrás dela continuam iguais. */
    @WrapMethod(method = "extractRenderState")
    private void galaxico$todos(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) {
        if (!Telas.compensar()) { o.call(g, dt); return; }
        float k = Telas.fator();
        g.pose().pushMatrix(); g.pose().scale(k, k); Telas.hud(true);
        try { o.call(g, dt); } finally { Telas.hud(false); g.pose().popMatrix(); }
    }

    @WrapMethod(method = "extractEffects") private void galaxico$efeitos(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) { galaxico$em(Huds.EFEITOS, g, () -> o.call(g, dt)); }
    @WrapMethod(method = "extractTitle") private void galaxico$titulo(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) { galaxico$em(Huds.TITULO, g, () -> o.call(g, dt)); }
    @WrapMethod(method = "extractHotbarAndDecorations") private void galaxico$itens(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) {
        Huds.guardarBase(g);
        try { galaxico$em(Huds.ITENS, g, () -> o.call(g, dt)); } finally { Huds.soltarBase(); }
    }
    // Com o chat aberto ele volta ao lugar original: os cliques nas mensagens usam essas coordenadas.
    @WrapMethod(method = "extractChat") private void galaxico$chat(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) {
        if (Minecraft.getInstance().gui.screen() instanceof ChatScreen) o.call(g, dt); else galaxico$em(Huds.CHAT, g, () -> o.call(g, dt));
    }
    @WrapMethod(method = "extractOverlayMessage") private void galaxico$avisos(GuiGraphicsExtractor g, DeltaTracker dt, Operation<Void> o) {
        if (overlayMessageTime > 0 && Vitais.eh(overlayMessageString)) {
            if (!Vitais.desenhar(g, overlayMessageString)) o.call(g, dt);
        } else galaxico$em(Huds.AVISOS, g, () -> o.call(g, dt));
    }

    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractArmor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIII)V"))
    private void galaxico$armadura(GuiGraphicsExtractor g, Player p, int a, int b, int c, int d, Operation<Void> o) { galaxico$em(Huds.ARMADURA, g, () -> o.call(g, p, a, b, c, d)); }
    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
    private void galaxico$vida(Hud h, GuiGraphicsExtractor g, Player p, int a, int b, int c, int d, float e, int f, int i, int j, boolean k, Operation<Void> o) { galaxico$em(Huds.VIDA, g, () -> o.call(h, g, p, a, b, c, d, e, f, i, j, k)); }
    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractFood(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;II)V"))
    private void galaxico$fome(Hud h, GuiGraphicsExtractor g, Player p, int a, int b, Operation<Void> o) { galaxico$em(Huds.FOME, g, () -> o.call(h, g, p, a, b)); }
    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractAirBubbles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;III)V"))
    private void galaxico$ar(Hud h, GuiGraphicsExtractor g, Player p, int a, int b, int c, Operation<Void> o) { galaxico$em(Huds.FOME, g, () -> o.call(h, g, p, a, b, c)); }
}
