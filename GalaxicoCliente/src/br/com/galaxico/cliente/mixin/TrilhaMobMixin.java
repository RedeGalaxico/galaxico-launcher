package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Passada;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Mob.class)
abstract class TrilhaMobMixin implements Passada.Dono {
    @Unique private Passada galaxico$odometro;
    public Passada galaxico$trilha() {
        if (galaxico$odometro==null) galaxico$odometro=new Passada((Mob)(Object)this);
        return galaxico$odometro;
    }
}
