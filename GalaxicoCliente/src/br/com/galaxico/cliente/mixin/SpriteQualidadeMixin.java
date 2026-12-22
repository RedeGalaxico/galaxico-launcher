package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.TexturasQualidade;
import br.com.galaxico.cliente.TexturasProntas;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SpriteResourceLoader.class)
interface SpriteQualidadeMixin {
    @Redirect(method = "lambda$create$0", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private static NativeImage gxImagem(InputStream arquivo, Set<?> secoes, Identifier id, Resource recurso) throws IOException {
        if (id.getNamespace().equals("ecoitems") && id.getPath().startsWith("block/veio_de_"))
            return br.com.galaxico.cliente.BrilhoMineral.recortar(id.getPath(), NativeImage.read(arquivo));
        if (TexturasProntas.preparada(recurso.sourcePackId())) {
            NativeImage png = NativeImage.read(arquivo);
            if (recurso.sourcePackId().startsWith("galaxico_camadas_itens_"))
                return TexturasQualidade.compactarItem(id, png);
            return png;
        }
        boolean reduzir = TexturasQualidade.ativa(id)
            && recurso.metadata().getSection(AnimationMetadataSection.TYPE).isEmpty();
        NativeImage imagem = br.com.galaxico.cliente.HudQualidade.lerGui(arquivo,id);
        return reduzir ? TexturasQualidade.reduzir(id, imagem) : imagem;
    }
}
