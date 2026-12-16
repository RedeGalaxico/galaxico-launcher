package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.ImagemFria;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import java.util.zip.*;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(SpriteContents.class)
abstract class PixelsMixin implements ImagemFria {
    @Shadow @Final @Mutable private NativeImage originalImage;
    @Shadow private NativeImage[] byMipLevel;
    @Unique private volatile byte[] gx$rgba;

    @Override public synchronized int gx$guardar(Deflater z, byte[] buffer) {
        NativeImage img=originalImage;
        SpriteContents sprite=(SpriteContents)(Object)this;
        if(gx$rgba!=null || sprite.isAnimated() || img.isClosed() ||
           byMipLevel.length!=1 || byMipLevel[0]!=img || img.format()!=NativeImage.Format.RGBA ||
           img.getWidth()!=sprite.width() || img.getHeight()!=sprite.height()) return 0;
        var pixels=img.getPixelBytes();
        int n=pixels.remaining();
        if(n<16384) return 0;
        z.reset();
        try {
            z.setInput(pixels);
            z.finish();
            int size=z.deflate(buffer,0,Math.min(n/3,buffer.length));
            if(!z.finished()) return 0;
            gx$rgba=Arrays.copyOf(buffer,size);
        } finally { z.reset(); }
        img.close();
        return n-gx$rgba.length;
    }

    @Override public void gx$restaurar() {
        if(gx$rgba==null) return;
        synchronized(this) {
            if(gx$rgba==null) return;
            var img=new NativeImage(originalImage.getWidth(),originalImage.getHeight(),false);
            var z=new Inflater();
            try {
                z.setInput(gx$rgba);
                var out=img.getPixelBytes();
                int esperado=out.remaining();
                if(z.inflate(out)!=esperado || !z.finished()) throw new DataFormatException();
                originalImage=byMipLevel[0]=img;
                gx$rgba=null;
            } catch(DataFormatException e) {
                img.close();
                throw new IllegalStateException("Dados de imagem inválidos",e);
            } finally { z.end(); }
        }
    }
    @Inject(method={"isTransparent","computeTransparency"},at=@At("HEAD"))
    private void gxLer(CallbackInfoReturnable<?> ci){gx$restaurar();}
    @Inject(method={"uploadFirstFrame","increaseMipLevel"},at=@At("HEAD"))
    private void gxCarregar(CallbackInfo ci){gx$restaurar();}
    @Inject(method="close",at=@At("HEAD"))
    private void gxLiberar(CallbackInfo ci){gx$rgba=null;}
}
