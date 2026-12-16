package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Compartilhamento;
import net.minecraft.client.resources.model.cuboid.*;
import net.minecraft.client.resources.model.geometry.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(FaceBakery.class)
abstract class QuadMixin {
    @Inject(method="bakeQuad(Lnet/minecraft/client/resources/model/ModelBaker$Interner;Lorg/joml/Vector3fc;Lorg/joml/Vector3fc;Lnet/minecraft/client/resources/model/cuboid/CuboidFace$UVs;Lcom/mojang/math/Quadrant;Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;Lnet/minecraft/core/Direction;Lnet/minecraft/client/renderer/block/dispatch/ModelState;Lnet/minecraft/client/resources/model/cuboid/CuboidRotation;)Lnet/minecraft/client/resources/model/geometry/BakedQuad;",at=@At("RETURN"),cancellable=true)
    private static void gxQuad(CallbackInfoReturnable<BakedQuad> ci){
        var valor=ci.getReturnValue();
        var usado=Compartilhamento.quad(valor);
        if(usado!=valor)ci.setReturnValue(usado);
    }
}
