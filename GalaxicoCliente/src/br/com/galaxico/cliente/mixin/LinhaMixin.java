package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.itens.Itens3D;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(FishingHookRenderer.class)
abstract class LinhaMixin {
    @Inject(method="getPlayerHandPos",at=@At("HEAD"),cancellable=true)
    private void galaxico$ponta(Player p,float golpe,float parcial,CallbackInfoReturnable<Vec3> ci){
        var ponta=Itens3D.pontaDaVara(p);
        if(ponta!=null)ci.setReturnValue(ponta);
    }
}