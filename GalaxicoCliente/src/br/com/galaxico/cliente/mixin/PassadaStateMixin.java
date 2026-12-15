package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Passada;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class PassadaStateMixin implements Passada.Dados {
    @Unique private final Passada.Quadro galaxico$passo=new Passada.Quadro();
    public Passada.Quadro galaxico$passada() { return galaxico$passo; }
}
