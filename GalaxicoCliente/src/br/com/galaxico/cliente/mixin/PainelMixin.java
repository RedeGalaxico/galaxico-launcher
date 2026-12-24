package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.HudCabine;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.*;

@Mixin(BossHealthOverlay.class)
abstract class PainelMixin {
    @Shadow @Final private Map<UUID,LerpingBossEvent> events;
    @Unique private HudCabine.Resultado galaxico$instrumentos;

    @Inject(method="extractRenderState",at=@At("HEAD"))
    private void galaxico$cabine(GuiGraphicsExtractor g,CallbackInfo ci) {
        galaxico$instrumentos=HudCabine.extrair(g,br.com.galaxico.cliente.Barras.filtrar(events.values()));
    }

    @ModifyConstant(method="extractRenderState",constant=@Constant(intValue=12))
    private int galaxico$margem(int valor) {
        return galaxico$instrumentos==null?br.com.galaxico.cliente.Barras.margem(valor):galaxico$instrumentos.base();
    }

    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> galaxico$demais(Map<UUID,LerpingBossEvent> mapa) {
        return galaxico$instrumentos==null?br.com.galaxico.cliente.Barras.filtrar(mapa.values()):galaxico$instrumentos.outras();
    }
}
