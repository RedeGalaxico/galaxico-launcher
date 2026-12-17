package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.ImagemFria;
import br.com.galaxico.cliente.CompatibilidadeGrafica;
import java.util.List;
import java.util.zip.Deflater;
import net.minecraft.client.renderer.texture.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(TextureAtlas.class)
abstract class LotesMixin {
    @Shadow private List<TextureAtlasSprite> sprites;
    @Shadow private int maxMipLevel;
    @Shadow private void uploadInitialContents(){throw new AssertionError();}
    @Shadow private void uploadAnimationFrames(){throw new AssertionError();}
    @Unique private boolean gx$emLotes;

    @Redirect(method="uploadInitialContents",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/texture/TextureAtlas;uploadAnimationFrames()V"))
    private void gxAnimar(TextureAtlas atlas){
        if(!gx$emLotes) uploadAnimationFrames();
    }

    @Redirect(method="upload",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/texture/TextureAtlas;uploadInitialContents()V"))
    private void gxEnviar(TextureAtlas atlas){
        var id=atlas.location();
        if(CompatibilidadeGrafica.ativa() || maxMipLevel!=0 || !(TextureAtlas.LOCATION_ITEMS.equals(id) || TextureAtlas.LOCATION_BLOCKS.equals(id))){
            uploadInitialContents();
            return;
        }
        var todos=sprites;
        var z=new Deflater(1);
        byte[] buffer=new byte[1<<20];
        int lotes=0;
        long poupados=0;
        boolean repetir = false;
        gx$emLotes=true;
        try {
            for(int inicio=0,fim=0;inicio<todos.size();inicio=fim){
                long bytes=0;
                while(fim<todos.size() && bytes<(32L<<20) && fim-inicio<512){
                    var s=todos.get(fim++).contents();
                    if(!s.isAnimated()) bytes+=4L*s.width()*s.height();
                }
                if(bytes==0) continue;
                sprites=todos.subList(inicio,fim);
                uploadInitialContents();
                lotes++;
                for(var s:sprites) poupados+=((ImagemFria)(Object)s.contents()).gx$guardar(z,buffer);
            }
        } catch (RuntimeException | LinkageError falha) {
            CompatibilidadeGrafica.falha("envio do atlas em lotes", falha);
            repetir = true;
        } finally {
            sprites=todos;
            gx$emLotes=false;
            z.end();
        }
        if (repetir) {
            for (var sprite : todos) ((ImagemFria)(Object)sprite.contents()).gx$restaurar();
            uploadInitialContents();
            return;
        }
        uploadAnimationFrames();
        System.out.println("[GX_RAM] "+id+" lotes="+lotes+" bytesLiberados="+poupados);
    }
}
