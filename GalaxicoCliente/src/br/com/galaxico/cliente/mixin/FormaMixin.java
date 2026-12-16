package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Compartilhamento;
import net.minecraft.client.resources.model.cuboid.*;
import net.minecraft.client.resources.model.geometry.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(targets="net.minecraft.client.resources.model.cuboid.CuboidModel$Deserializer")
abstract class FormaMixin {
    @Inject(method="getElements",at=@At("RETURN"),cancellable=true)
    private void gxForma(CallbackInfoReturnable<UnbakedGeometry> ci){
        var valor=ci.getReturnValue();
        var usado=Compartilhamento.forma(valor);
        if(usado!=valor)ci.setReturnValue(usado);
    }
}
