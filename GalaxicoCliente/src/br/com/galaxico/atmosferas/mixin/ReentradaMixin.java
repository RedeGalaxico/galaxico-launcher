package br.com.galaxico.atmosferas.mixin;

import br.com.galaxico.atmosferas.Bruma;
import br.com.galaxico.atmosferas.CeuOrbital;
import br.com.galaxico.atmosferas.Estado;
import br.com.galaxico.atmosferas.Transicao;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Optional;
import java.util.OptionalDouble;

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
    @Unique private static final String galaxico$renderNivel="Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V";
    // Não modifique as preferências salvas nem as nuvens de outros servidores.
    @Redirect(method="extractOptions",at=@At(value="INVOKE",target="Lnet/minecraft/client/Options;getCloudStatus()Lnet/minecraft/client/CloudStatus;"))
    private net.minecraft.client.CloudStatus galaxico$nuvens(net.minecraft.client.Options opcoes){
        if(minecraft.level!=null){
            var id=minecraft.level.dimension().identifier();
            if(br.com.galaxico.atmosferas.Orbita.espaco(id)||br.com.galaxico.atmosferas.Planeta.resolver(id)!=null)
                return net.minecraft.client.CloudStatus.OFF;
        }
        return opcoes.getCloudStatus();
    }
    @Inject(method="renderLevel",at=@At(value="INVOKE",target=galaxico$renderNivel))
    private void galaxico$atualizarAtmosfera(CallbackInfo ci){
        var nivel=(CeuDoMundoAccessor)minecraft.levelRenderer;
        var estado=(Estado)(Object)nivel.galaxico$estado().skyRenderState;
        Transicao.atualizar(estado.galaxico$orbita(),estado.galaxico$planeta());
    }
    // O Iris finaliza os shaders dentro de LevelRenderer.render, antes deste ponto.
    @Inject(method="renderLevel",at=@At(value="INVOKE",shift=At.Shift.AFTER,
        target=galaxico$renderNivel))
    private void galaxico$fundoComShader(CallbackInfo ci){
        if(!CeuOrbital.shaderAtivo()||!mainRenderTarget.hasDepth())return;
        var nivel=(CeuDoMundoAccessor)minecraft.levelRenderer;
        var estado=nivel.galaxico$estado();
        var vista=((Estado)(Object)estado.skyRenderState).galaxico$orbita();
        if(vista==null)return;
        var pilha=RenderSystem.getModelViewStack();
        pilha.pushMatrix().mul(estado.cameraRenderState.viewRotationMatrix);
        try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            ()->"Galaxico · fundo orbital",mainRenderTarget.getColorTextureView(),Optional.empty(),
            mainRenderTarget.getDepthTextureView(),OptionalDouble.empty())){
            ((CeuOrbital.Camada)(Object)nivel.galaxico$ceu()).galaxico$desenharFundoOrbital(pass,vista);
        }finally{
            pilha.popMatrix();
        }
    }
    // Só a cena 3D. O painel de voo, os menus e a mira permanecem legíveis.
    @Inject(method="renderLevel",at=@At("RETURN"))
    private void galaxico$entrada(CallbackInfo ci){
        float f=Transicao.intensidade();
        if(f>=.12f){
            var filtro=galaxico$filtros[f<.38f?0:f<.72f?1:2];
            var cadeia=minecraft.getShaderManager().getPostChain(filtro,LevelTargetBundle.MAIN_TARGETS);
            if(cadeia!=null)cadeia.process(mainRenderTarget,resourcePool);
        }
        var mundo=Transicao.atmosferaVisivel();
        if(mundo==null)return;
        try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            ()->"Galaxico · atmosfera de entrada",mainRenderTarget.getColorTextureView(),Optional.empty())){
            Bruma.cena(pass,mundo,f);
        }
    }
}
