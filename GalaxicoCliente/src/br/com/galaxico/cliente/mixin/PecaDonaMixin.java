package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.PecaExibida;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.*;

@Mixin(Display.ItemDisplay.class)
abstract class PecaDonaMixin implements PecaExibida.Dona {
    @Unique private PecaExibida gxPeca;
    @Override public PecaExibida gx$peca() { return gxPeca; }
    @Override public void gx$peca(PecaExibida p) { gxPeca = p; }
}
