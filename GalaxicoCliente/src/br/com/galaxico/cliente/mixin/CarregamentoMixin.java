package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.Carregamento;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
abstract class CarregamentoMixin {
    @Shadow private float currentProgress;
    private static final String BLIT="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V";
    @Inject(method="registerTextures",at=@At("HEAD"))
    private static void galaxico$texturas(TextureManager t,CallbackInfo ci){Carregamento.registrar(t);}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Ljava/util/function/IntSupplier;getAsInt()I"))
    private int galaxico$ceu(IntSupplier original){return Carregamento.CEU;}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",ordinal=0,target=BLIT))
    private void galaxico$cena(GuiGraphicsExtractor g,RenderPipeline p,Identifier i,int x,int y,float u,float v,int w,int h,int sw,int sh,int tw,int th,int cor){Carregamento.cena(g,cor);}
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",ordinal=1,target=BLIT))
    private void galaxico$metade(GuiGraphicsExtractor g,RenderPipeline p,Identifier i,int x,int y,float u,float v,int w,int h,int sw,int sh,int tw,int th,int cor){}
    @Inject(method="extractProgressBar",at=@At("HEAD"),cancellable=true)
    private void galaxico$barra(GuiGraphicsExtractor g,int x0,int y0,int x1,int y1,float a,CallbackInfo ci){Carregamento.barra(g,currentProgress,a);ci.cancel();}
}
