package br.com.galaxico.cliente.mixin;

import java.util.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** O índice espacial só aceita uma entrada por retângulo. O mapa por nome fica intacto. */
@Pseudo
@Mixin(targets="net.caffeinemc.mods.sodium.client.render.texture.SodiumSpriteFinderImpl",remap=false)
abstract class RegioesMixin {
    @Redirect(method="<init>", at=@At(value="INVOKE",target="Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<TextureAtlasSprite> gxRegioes(Map<?,TextureAtlasSprite> mapa){
        var posicoes=new HashMap<Long,TextureAtlasSprite>();
        var unicos=new ArrayList<TextureAtlasSprite>(mapa.size());
        for(var s:mapa.values()){
            long chave=((long)Float.floatToRawIntBits(s.getU0())<<32)|(Float.floatToRawIntBits(s.getV0())&0xffffffffL);
            var primeiro=posicoes.putIfAbsent(chave,s);
            if(primeiro==null||primeiro.getU1()!=s.getU1()||primeiro.getV1()!=s.getV1()||
                s.contents().isAnimated()||primeiro.contents().isAnimated())unicos.add(s);
        }
        return unicos;
    }
}
