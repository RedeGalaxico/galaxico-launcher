package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jetpack.Cabine;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class OlharCabineMixin {
    @Inject(method="turn(DD)V",at=@At("HEAD"))
    private void galaxico$olharLocal(double rumo,double elevacao,CallbackInfo ci){
        Cabine.girar((Entity)(Object)this,rumo*.15,elevacao*.15);
    }
}
