package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.FontePng;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(targets="net.minecraft.client.gui.font.providers.BitmapProvider$ImageDataHolder")
abstract class GlifoMixin {
    @Shadow @Final @Mutable private NativeImage image;
    @Unique private byte[] gx$png;

    @Inject(method="<init>",at=@At("RETURN"))
    private void gxSalvar(CallbackInfo ci){gx$png=FontePng.capturar(image);}

    @Inject(method="gpuData",at=@At("HEAD"))
    private void gxUsar(CallbackInfoReturnable<?> ci){
        if(gx$png!=null && image.isClosed())try{
            image=NativeImage.read(gx$png);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    @Inject(method="gpuData",at=@At("RETURN"))
    private void gxSoltar(CallbackInfoReturnable<?> ci){
        if(gx$png!=null){
            // O buffer da GPU mantém os pixels. O glifo só consulta largura e altura.
            image.close();
            gx$png=null;
        }
    }
}
