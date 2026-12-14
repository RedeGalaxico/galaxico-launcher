package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.itens.Luneta;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Player.class)
abstract class LunetaMixin {
    @Inject(method="isScoping()Z",at=@At("RETURN"),cancellable=true)
    private void galaxico$esperarOcular(CallbackInfoReturnable<Boolean> ci){
        if(ci.getReturnValueZ()&&Luneta.preparando((Player)(Object)this))ci.setReturnValue(false);
    }
}