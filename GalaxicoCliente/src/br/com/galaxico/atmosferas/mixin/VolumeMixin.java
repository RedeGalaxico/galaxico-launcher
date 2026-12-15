package br.com.galaxico.atmosferas.mixin;

import br.com.galaxico.atmosferas.*;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class VolumeMixin {
    @Shadow @Final private LevelRenderState levelRenderState;
    @Unique private Nuvens galaxico$volume;
    @Inject(method="render",at=@At("HEAD"))
    private void galaxico$prepararVolume(CallbackInfo ci){
        Estado e=(Estado)(Object)levelRenderState.skyRenderState;
        if(e.galaxico$planeta()==null)return;
        if(galaxico$volume==null)galaxico$volume=new Nuvens();
        galaxico$volume.preparar(e.galaxico$planeta(),e.galaxico$clima());
    }
    @Inject(method="executeSolid",at=@At("RETURN"))
    private void galaxico$desenharVolume(ChunkSectionsToRender terreno,FeatureRenderDispatcher.PreparedFrame cena,RenderPass pass,CallbackInfo ci){
        Estado e=(Estado)(Object)levelRenderState.skyRenderState;
        if(galaxico$volume!=null&&e.galaxico$planeta()!=null)
            galaxico$volume.desenhar(pass,e.galaxico$planeta(),e.galaxico$clima());
    }
    @Inject(method="close",at=@At("HEAD"))
    private void galaxico$liberarVolume(CallbackInfo ci){
        if(galaxico$volume!=null){galaxico$volume.close();galaxico$volume=null;}
    }
}
