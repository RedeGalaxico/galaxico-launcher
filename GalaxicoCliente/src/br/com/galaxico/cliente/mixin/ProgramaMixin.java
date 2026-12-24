package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.jetpack.ItensGpu;
import br.com.galaxico.cliente.jetpack.ProgramaLocal;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="net.minecraft.client.renderer.ShaderManager$Configs")
abstract class ProgramaMixin {
    @Inject(method="getShader",at=@At("HEAD"),cancellable=true)
    private void gxLocal(Identifier id,ShaderType tipo,CallbackInfoReturnable<String> ci){
        if(tipo==ShaderType.VERTEX && ProgramaLocal.ID.equals(id))
            ci.setReturnValue(ProgramaLocal.fonte(((ShaderSource)(Object)this).getShader(ProgramaLocal.BASE,tipo)));
        else if(tipo==ShaderType.VERTEX && ItensGpu.ID.equals(id))
            ci.setReturnValue(ItensGpu.fonte(((ShaderSource)(Object)this).getShader(ItensGpu.BASE,tipo)));
    }
}
