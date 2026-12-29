package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.jei.JadeGalaxico;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Faz o nome da mineradora aparecer também quando a mira passa pela broca, onde não há bloco. */
@Pseudo
@Mixin(targets = "snownee.jade.overlay.RayTracing", remap = false)
abstract class JadeAlvo {
    @Inject(method = "getTarget", at = @At("RETURN"), cancellable = true, require = 0)
    private void galaxico$alvo(CallbackInfoReturnable<HitResult> ci) {
        if (ci.getReturnValue() != null) return;
        var alvo = JadeGalaxico.alvo(null);
        if (alvo != null) ci.setReturnValue(alvo);
    }
}
