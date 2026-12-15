package br.com.galaxico.cliente.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.List;
import java.util.Map;

@Mixin(ModelPart.class)
public interface MalhaAccessor {
    @Accessor("cubes") List<ModelPart.Cube> galaxico$cubos();
    @Accessor("children") Map<String,ModelPart> galaxico$filhos();
}
