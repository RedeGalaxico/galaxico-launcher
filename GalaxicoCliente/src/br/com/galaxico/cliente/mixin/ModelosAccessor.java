package br.com.galaxico.cliente.mixin;

import java.util.Map;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModelManager.class)
public interface ModelosAccessor {
    @Accessor("bakedItemStackModels") Map<?, ?> gx$modelos();
}
