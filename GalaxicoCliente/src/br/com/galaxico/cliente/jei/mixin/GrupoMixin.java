package br.com.galaxico.cliente.jei.mixin;

import br.com.galaxico.cliente.jei.Receitas;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O JEI trata todo item com a mesma base como o mesmo ingrediente: um minério feito sobre papel aparecia na receita do livro.
 * O servidor recusa item personalizado em receita comum, então cada um forma o próprio grupo.
 */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.ingredients.ItemStackHelper", remap = false)
abstract class GrupoMixin {
    @Inject(method = "getGroupingUid(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$grupo(ItemStack item, CallbackInfoReturnable<Object> volta) {
        String id = Receitas.id(item);
        if (id != null) volta.setReturnValue("galaxico:" + id);
    }

    @Inject(method = "getGroupingUid(Lmezz/jei/api/ingredients/ITypedIngredient;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$grupoTipado(mezz.jei.api.ingredients.ITypedIngredient<ItemStack> item, CallbackInfoReturnable<Object> volta) {
        String id = Receitas.id(item.getIngredient());
        if (id != null) volta.setReturnValue("galaxico:" + id);
    }
}
