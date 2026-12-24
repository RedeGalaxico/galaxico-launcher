package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.IconesGuardados;
import net.minecraft.client.gui.render.GuiItemAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Folha de ícones da interface: limita quantas vezes por segundo um ícone animado é refeito. */
@Mixin(GuiItemAtlas.class)
abstract class IconesMixin {
    @ModifyArg(method = "getOrUpdate", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/render/DynamicAtlasAllocator;getOrAllocate(Ljava/lang/Object;Z)Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$Slot;"))
    private boolean galaxico$refazer(Object chave, boolean animado) {
        return IconesGuardados.refazer(chave, animado);
    }
}
