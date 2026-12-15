package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.mobs.Bones;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Model.class)
abstract class MovimentoMobMixin {
    // Após resetPose. As subclasses continuam responsáveis pelos pivôs originais.
    @Inject(method="setupAnim(Ljava/lang/Object;)V",at=@At("TAIL"))
    private void galaxico$movimento(Object estado, CallbackInfo ci) {
        if (estado instanceof LivingEntityRenderState s) {
            var raiz=((Model<?>)(Object)this).root();
            var rig=((Bones.Dados)(Object)raiz).galaxico$ossos();
            if (rig!=null) rig.animar(raiz,s);
        }
    }
}
