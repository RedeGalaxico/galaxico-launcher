package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Golpe;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemDisplayEntityRenderState.class)
abstract class GolpeEstadoMixin implements Golpe.Marca {
    @Unique private boolean gxGolpe;
    @Override public boolean gx$golpe() { return gxGolpe; }
    @Override public void gx$golpe(boolean sim) { gxGolpe = sim; }
}
