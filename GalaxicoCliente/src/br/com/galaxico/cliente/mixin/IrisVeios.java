package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.BrilhoMineral;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="net.irisshaders.iris.shaderpack.include.IncludeGraph",remap=false)
public abstract class IrisVeios {
    @Inject(method="readFile",at=@At("RETURN"),cancellable=true,require=0,remap=false)
    private static void galaxico$minerios(Path path,CallbackInfoReturnable<String> result){
        String before=result.getReturnValue();
        String after=BrilhoMineral.shader(path,before);
        if(before!=after)result.setReturnValue(after);
    }
}
