package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.ItensChao;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStackRenderState.class)
abstract class CaixaChaoMixin {
    @Shadow private AABB cachedModelBoundingBox;

    @Inject(method = "getModelBoundingBox", at = @At("HEAD"), cancellable = true)
    private void gxCaixaChao(CallbackInfoReturnable<AABB> ci) {
        if (cachedModelBoundingBox != null) return;
        var caixa = ItensChao.caixa((ItemStackRenderState) (Object) this);
        if (caixa != null) ci.setReturnValue(cachedModelBoundingBox = caixa);
    }
}
