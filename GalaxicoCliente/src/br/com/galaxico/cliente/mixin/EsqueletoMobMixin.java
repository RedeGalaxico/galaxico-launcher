package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Juntas;
import br.com.galaxico.cliente.itens.Mobs;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkeletonModel.class)
abstract class EsqueletoMobMixin {
    @Inject(method="translateToHand(Lnet/minecraft/client/renderer/entity/state/SkeletonRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void galaxico$mao(SkeletonRenderState estado,net.minecraft.world.entity.HumanoidArm lado,
                              com.mojang.blaze3d.vertex.PoseStack pilha,CallbackInfo ci) {
        var modelo=(SkeletonModel<?>)(Object)this;
        br.com.galaxico.cliente.anim.Esqueleto.antebraco(modelo.getArm(lado),pilha);
    }

    @Inject(method="createDefaultSkeletonMesh", at=@At("TAIL"))
    private static void galaxico$juntas(PartDefinition raiz, CallbackInfo ci) {
        Juntas.dividir(raiz);
    }

    @ModifyArg(method="createSingleModelDualBodyLayer", index=0,
        at=@At(value="INVOKE",target="Lnet/minecraft/client/model/geom/builders/LayerDefinition;create(Lnet/minecraft/client/model/geom/builders/MeshDefinition;II)Lnet/minecraft/client/model/geom/builders/LayerDefinition;"))
    private static MeshDefinition galaxico$roupa(MeshDefinition malha) {
        Juntas.dividir(malha.getRoot());
        return malha;
    }

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/SkeletonRenderState;)V", at=@At("TAIL"))
    private void galaxico$esqueleto(SkeletonRenderState s, CallbackInfo ci) {
        Mobs.humanoide((SkeletonModel<?>)(Object)this,s);
        if (s.entityType==net.minecraft.world.entity.EntityTypes.SKELETON)
            br.com.galaxico.cliente.anim.mobs.Skeleton.aplicar((SkeletonModel<?>)(Object)this,s);
    }
}
