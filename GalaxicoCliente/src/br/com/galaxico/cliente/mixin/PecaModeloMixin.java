package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Golpe;
import br.com.galaxico.cliente.itens.PecaExibida;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisplayRenderer.ItemDisplayRenderer.class)
abstract class PecaModeloMixin {
    @Redirect(method = "extractRenderState(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;F)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForNonLiving(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/Entity;)V"))
    private void gxGuardado(ItemModelResolver resolvedor, ItemStackRenderState destino, ItemStack pilha, ItemDisplayContext ctx, Entity ent,
                            Display.ItemDisplay peca, ItemDisplayEntityRenderState estado, float parcial) {
        var pronto = PecaExibida.estado(peca, peca.itemRenderState(), e -> resolvedor.updateForNonLiving(e, pilha, ctx, ent));
        if (pronto != null) ((PecaEstadoAccessor) estado).gx$item(pronto);
        else resolvedor.updateForNonLiving(destino, pilha, ctx, ent);
    }

    @Inject(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V", at = @At("HEAD"), cancellable = true)
    private void gxPronto(ItemDisplayEntityRenderState estado, PoseStack pilha, SubmitNodeCollector fila, int luz, float parcial, CallbackInfo ci) {
        if (PecaExibida.desenhar(estado.item, pilha, fila, luz, Golpe.camada(estado), estado.outlineColor)) ci.cancel();
    }
}
