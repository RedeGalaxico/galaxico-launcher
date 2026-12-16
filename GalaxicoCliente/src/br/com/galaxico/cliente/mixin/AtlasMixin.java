package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.AtlasCompacto;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(SpriteLoader.class)
abstract class AtlasMixin {
    @Shadow @Final private Identifier location;

    @Redirect(method="stitch",at=@At(value="NEW", target="net/minecraft/client/renderer/texture/Stitcher"))
    private Stitcher<SpriteContents> gxAtlas(int w,int h,int mip,int filtro){
        String id=location.toString();
        if(mip==0 && !Boolean.getBoolean("galaxico.otimizacao.atlasOriginal") &&
           (id.equals("minecraft:textures/atlas/items.png") || id.equals("minecraft:textures/atlas/blocks.png")))
            return new AtlasCompacto(w,h,mip,filtro,id);
        return new Stitcher<>(w,h,mip,filtro);
    }
}
