package br.com.galaxico.cliente.jei.mixin;

import br.com.galaxico.cliente.jei.Receitas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Fogos de artifício têm busca própria no JEI: sem isto, um pó do Galáxico feito sobre pólvora aparecia neles. */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.crafting.FireworkStarRecipeManagerPlugin", remap = false)
abstract class FogosMixin {
    @Inject(method = "getRecipesForInput", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxico$entrada(mezz.jei.api.ingredients.ITypedIngredient<?> item, CallbackInfoReturnable<List<?>> volta) {
        if (item.getItemStack().map(Receitas::id).isPresent()) volta.setReturnValue(List.of());
    }
}
