package br.com.galaxico.atmosferas.mixin;

import br.com.galaxico.atmosferas.Transicao;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class ReentradaMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private RenderTarget mainRenderTarget;
    @Shadow @Final private CrossFrameResourcePool resourcePool;
    @Unique private static final Identifier[] galaxico$filtros={
        Identifier.fromNamespaceAndPath("galaxico_atmosferas","bruma1"),
        Identifier.fromNamespaceAndPath("galaxico_atmosferas","bruma3"),
        Identifier.fromNamespaceAndPath("galaxico_atmosferas","bruma6")
    };
    // Só a cena 3D. O painel de voo, os menus e a mira permanecem legíveis.
    @Inject(method="renderLevel",at=@At("RETURN"))
    private void galaxico$entrada(CallbackInfo ci){
        float f=Transicao.intensidade();
        if(f<.12f)return;
        var filtro=galaxico$filtros[f<.38f?0:f<.72f?1:2];
        var cadeia=minecraft.getShaderManager().getPostChain(filtro,LevelTargetBundle.MAIN_TARGETS);
        if(cadeia!=null)cadeia.process(mainRenderTarget,resourcePool);
    }
}
