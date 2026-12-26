package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Golpe;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;

/** Mobs de modelo próprio ficam vermelhos ao levar dano, como os do jogo. */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$ItemDisplayRenderer")
abstract class GolpeMixin {
    @Unique private int gxCamada;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;F)V", at = @At("TAIL"))
    private void gxMarcar(Display.ItemDisplay peca, ItemDisplayEntityRenderState estado, float parcial, CallbackInfo ci) {
        var atual = peca.itemRenderState();
        ((Golpe.Marca) estado).gx$golpe(atual != null && Golpe.marcado(atual.itemStack()));
    }

    @Inject(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V", at = @At("HEAD"))
    private void gxLer(ItemDisplayEntityRenderState estado, PoseStack pose, SubmitNodeCollector fila, int luz, float parcial, CallbackInfo ci) {
        gxCamada = Golpe.camada(estado);
    }

    @ModifyArg(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"), index = 3)
    private int gxAvermelhar(int camada) { return gxCamada == OverlayTexture.NO_OVERLAY ? camada : gxCamada; }
}
