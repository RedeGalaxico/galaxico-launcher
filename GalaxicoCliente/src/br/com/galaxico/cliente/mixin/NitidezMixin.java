package br.com.galaxico.cliente.mixin;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
/** Item grande ampliado na interface: o jogo desenha no tamanho original e estica a imagem. Aqui ele já nasce no tamanho final, com o dobro de pontos para suavizar as bordas. */
@Mixin(PictureInPictureRenderer.class)
abstract class NitidezMixin {
    @Unique private boolean gx$ampliado;
    @ModifyVariable(method = "prepare", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int gx$resolucao(int escala, PictureInPictureRenderState s) {
        gx$ampliado = false;
        if (!(s instanceof OversizedItemRenderState o)) return escala;
        var p = o.guiItemRenderState().pose(); float z = (float) Math.hypot(p.m00(), p.m01());
        if (z < 1.25f) return escala;
        gx$ampliado = true;
        int lado = Math.max(1, Math.max(s.x1() - s.x0(), s.y1() - s.y0()));
        return Math.max(escala, Math.min(escala * (int) Math.ceil(z * 2), 2048 / lado));
    }
    /** Desenhado maior, o item também fica mais fundo: sem alargar o alcance da câmera ele some cortado. */
    @ModifyConstant(method = "prepareTexturesAndProjection", constant = {@Constant(floatValue = -1000f), @Constant(floatValue = 1000f)})
    private float gx$alcance(float z) { return gx$ampliado ? z * 64 : z; }
    @ModifyArg(method = "blitTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
    private FilterMode gx$suave(FilterMode m) { return gx$ampliado ? FilterMode.LINEAR : m; }
}
