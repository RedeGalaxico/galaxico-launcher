package br.com.galaxico.atmosferas.mixin;

import br.com.galaxico.atmosferas.Orbita;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class VooMixin {
    // No Espaço o Purpur decide quando retirar os assentos e as peças da nave.
    @Inject(method="onBelowWorld",at=@At("HEAD"),cancellable=true)
    private void galaxico$preservarAssento(CallbackInfo ci){
        var mundo=((Entity)(Object)this).level();
        if(mundo.isClientSide()&&Orbita.espaco(mundo.dimension().identifier()))ci.cancel();
    }
}
