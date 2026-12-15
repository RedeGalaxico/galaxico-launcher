package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.armadura.Desenho;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void galaxico$equipamento(LivingEntity entidade, LivingEntityRenderState estado, float parcial, CallbackInfo ci) {
        Desenho.extrair(entidade, estado);
        var modelo=((LivingEntityRenderer<?,?,?>)(Object)this).getModel();
        br.com.galaxico.cliente.anim.mobs.Passada.extrair(entidade,estado,modelo.root());
    }

    // A mão precisa da mesma pose final usada depois pelo ModelFeatureRenderer.
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V",shift=At.Shift.AFTER))
    private void galaxico$passada(LivingEntityRenderState estado,com.mojang.blaze3d.vertex.PoseStack pose,
        net.minecraft.client.renderer.SubmitNodeCollector fila,net.minecraft.client.renderer.state.level.CameraRenderState camera,CallbackInfo ci) {
        var modelo=((LivingEntityRenderer<?,?,?>)(Object)this).getModel();
        br.com.galaxico.cliente.anim.mobs.Bones.finalizar(modelo.root(),estado);
    }
}
