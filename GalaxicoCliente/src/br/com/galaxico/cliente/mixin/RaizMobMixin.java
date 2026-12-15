package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Bones;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ModelPart.class)
abstract class RaizMobMixin implements Bones.Dados {
    @Unique private Bones galaxico$rig;
    public Bones galaxico$ossos() { return galaxico$rig; }
    public void galaxico$ossos(Bones rig) { galaxico$rig=rig; }
}
