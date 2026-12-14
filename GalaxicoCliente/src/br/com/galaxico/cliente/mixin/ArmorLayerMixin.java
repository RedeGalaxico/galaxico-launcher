package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.armadura.Desenho;
import br.com.galaxico.cliente.armadura.Vestido;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
abstract class ArmorLayerMixin<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    protected ArmorLayerMixin(RenderLayerParent<S, M> dono) { super(dono); }

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
        at = @At("HEAD"))
    private void galaxico$vestir(PoseStack pilha, SubmitNodeCollector fila, int luz, HumanoidRenderState estado, float yaw, float pitch, CallbackInfo ci) {
        Desenho.vestir(getParentModel(), pilha, fila, luz, estado);
    }

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void galaxico$semPecaPlana(PoseStack pilha, SubmitNodeCollector fila, ItemStack item, EquipmentSlot lugar, int luz,
                                       HumanoidRenderState estado, CallbackInfo ci) {
        int i = Desenho.indice(lugar);
        if (i >= 0 && !estado.isBaby && (((Vestido) estado).galaxico$pecas()[i] != null || ((Vestido) estado).galaxico$itens()[i] != null)) ci.cancel();
    }
}
