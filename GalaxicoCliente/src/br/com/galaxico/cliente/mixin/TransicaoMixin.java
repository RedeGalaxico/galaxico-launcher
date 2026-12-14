package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.itens.Troca;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItems.class)
abstract class TransicaoMixin {
    @Shadow private ItemStack mainHandItem;
    @Shadow private ItemStack offHandItem;
    @Unique private ItemStack galaxico$principal,galaxico$outra;
    @Inject(method="extractRenderState",at=@At("HEAD"))
    private void galaxico$antes(LocalPlayer p,float parcial,FirstPersonHandsAndItemsRenderState s,CallbackInfo ci){
        galaxico$principal=mainHandItem;galaxico$outra=offHandItem;
        mainHandItem=Troca.principal.apresentar(p,p.getMainHandItem());
        offHandItem=Troca.outra.apresentar(p,p.getOffhandItem());
    }
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void galaxico$depois(LocalPlayer p,float parcial,FirstPersonHandsAndItemsRenderState s,CallbackInfo ci){
        mainHandItem=galaxico$principal;offHandItem=galaxico$outra;
        s.mainHandHeight=s.oldMainHandHeight=1;
        s.offHandHeight=s.oldOffHandHeight=1;
    }
}
