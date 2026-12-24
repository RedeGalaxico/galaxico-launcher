package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.itens.Itens3D;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ponto único de troca do desenho do item: mão (1ª e 3ª pessoa), chão, moldura, cabeça, GUI e itens em voo. */
@Mixin(ItemModelResolver.class)
abstract class ItemResolverMixin {
    @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
    private void galaxico$itens3d(ItemStackRenderState estado, ItemStack pilha, ItemDisplayContext ctx, Level mundo, ItemOwner dono, int semente, CallbackInfo ci) {
        if((ctx==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||ctx==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
            &&br.com.galaxico.cliente.anim.ManoplaVestida.corresponde(pilha)
            &&dono!=null&&dono.asLivingEntity() instanceof net.minecraft.world.entity.player.Player){ci.cancel();return;}
        if (br.com.galaxico.cliente.itens.Vitrine.trocar((ItemModelResolver) (Object) this, estado, pilha, ctx, mundo, dono, semente)) { ci.cancel(); return; }
        if (Itens3D.substituir((ItemModelResolver) (Object) this, estado, pilha, ctx, mundo, dono, semente)) ci.cancel();
    }
}