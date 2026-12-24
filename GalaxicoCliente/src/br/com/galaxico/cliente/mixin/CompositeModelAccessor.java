package br.com.galaxico.cliente.mixin;

import java.util.List;
import net.minecraft.client.renderer.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CompositeModel.class)
public interface CompositeModelAccessor {
    @Accessor("models") List<ItemModel> gx$partes();
}
