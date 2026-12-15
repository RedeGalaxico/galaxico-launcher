package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Mobs;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemMobMixin {
    @Inject(method="submitArmWithItem", at=@At("HEAD"), cancellable=true)
    private void galaxico$arco(ArmedEntityRenderState s, ItemStackRenderState estado, ItemStack item,
            HumanoidArm lado, PoseStack pilha, SubmitNodeCollector fila, int luz, CallbackInfo ci) {
        if (!(s instanceof SkeletonRenderState) || lado!=s.mainArm || estado.isEmpty()) return;
        var arco=Mobs.arco(estado);
        if (arco==null) return;
        pilha.pushPose();
        pilha.scale(1/16f,1/16f,1/16f);
        pilha.mulPose(arco.matriz);
        pilha.scale(16,16,16);
        estado.submit(pilha,fila,luz,OverlayTexture.NO_OVERLAY,s.outlineColor);
        pilha.popPose();
        ci.cancel();
    }
}
