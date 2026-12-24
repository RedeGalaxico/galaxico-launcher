package br.com.galaxico.cliente.mixin;

import org.spongepowered.asm.mixin.injection.ModifyVariable;
import br.com.galaxico.cliente.AtlasCompacto;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(SpriteLoader.class)
abstract class AtlasMixin {
    @Shadow @Final private Identifier location;
    @Shadow @Final private int maxSupportedTextureSize;

    @ModifyVariable(method="stitch",at=@At("HEAD"),argsOnly=true)
    private java.util.List<SpriteContents> gxCaber(java.util.List<SpriteContents> lista,java.util.List<SpriteContents> igual,int mip,java.util.concurrent.Executor fila){
        return br.com.galaxico.cliente.AtlasCompacto.caber(location.toString(),lista,br.com.galaxico.cliente.TexturasQualidade.limiteTextura(maxSupportedTextureSize),mip);
    }

    @Redirect(method="stitch",at=@At(value="NEW", target="net/minecraft/client/renderer/texture/Stitcher"))
    private Stitcher<SpriteContents> gxAtlas(int w,int h,int mip,int filtro){
        w=br.com.galaxico.cliente.TexturasQualidade.limiteTextura(w);
        h=br.com.galaxico.cliente.TexturasQualidade.limiteTextura(h);
        String id=location.toString();
        if(mip==0 && !Boolean.getBoolean("galaxico.otimizacao.atlasOriginal") &&
           (id.equals("minecraft:textures/atlas/items.png") || id.equals("minecraft:textures/atlas/blocks.png")))
            return new AtlasCompacto(w,h,mip,filtro,id);
        return new Stitcher<>(w,h,mip,filtro);
    }
}
