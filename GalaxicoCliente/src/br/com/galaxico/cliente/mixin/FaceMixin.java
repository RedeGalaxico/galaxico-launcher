package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Compartilhamento;
import net.minecraft.client.resources.model.cuboid.*;
import net.minecraft.client.resources.model.geometry.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(targets="net.minecraft.client.resources.model.cuboid.CuboidFace$Deserializer")
abstract class FaceMixin {
    @Inject(method="deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/resources/model/cuboid/CuboidFace;",at=@At("RETURN"),cancellable=true)
    private void gxFace(CallbackInfoReturnable<CuboidFace> ci){
        var valor=ci.getReturnValue();
        var usado=Compartilhamento.face(valor);
        if(usado!=valor)ci.setReturnValue(usado);
    }
}
