package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import org.spongepowered.asm.mixin.*;
/** As barras do topo trazem nave, jetpack, ambiente, missão e chefes. Cada grupo movido é desenhado à parte. */
@Mixin(BossHealthOverlay.class)
abstract class BarrasMixin {
    @Shadow @Final private Map<UUID, LerpingBossEvent> events;
    @WrapMethod(method = "extractRenderState")
    private void galaxico$grupos(GuiGraphicsExtractor g, Operation<Void> original) {
        try {
            for (var grupo : Barras.separar(events.values())) {
                if (grupo != null) grupo.abrir(g);
                try { Barras.atual(grupo); original.call(g); } finally { if (grupo != null) grupo.fechar(g); }
            }
        } finally { Barras.fim(); }
    }
}
