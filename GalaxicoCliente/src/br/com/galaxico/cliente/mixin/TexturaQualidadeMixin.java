package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.TexturasQualidade;
import br.com.galaxico.cliente.TexturasProntas;
import br.com.galaxico.cliente.jetpack.Qualidade;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureContents.class)
abstract class TexturaQualidadeMixin {
    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private static void gxJato(ResourceManager gerente, Identifier id, CallbackInfoReturnable<TextureContents> retorno)
            throws java.io.IOException {
        String caminho = id.getPath();
        if (!id.getNamespace().equals("galaxico") || !caminho.endsWith(".png")) return;
        boolean traje = caminho.startsWith("textures/armaduras/");
        if (!traje && !caminho.startsWith("textures/jetpacks/")) return;
        String nivel = Qualidade.texturas(traje ? "armaduras" : "itens");
        if (nivel.equals("alta") || gxPreparada(gerente, id)) return;
        var local = Identifier.fromNamespaceAndPath("galaxico", (traje ? "armadura-res/" : "jetpack-res/") + nivel
            + "/" + caminho.substring(caminho.lastIndexOf('/') + 1));
        if (gerente.getResource(local).isPresent()) retorno.setReturnValue(TextureContents.load(gerente, local));
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method="load", at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private static com.mojang.blaze3d.platform.NativeImage gxPainel(java.io.InputStream fluxo,
            ResourceManager gerente, Identifier id) throws java.io.IOException {
        if (gxPreparada(gerente, id)) return com.mojang.blaze3d.platform.NativeImage.read(fluxo);
        return br.com.galaxico.cliente.HudQualidade.lerGui(fluxo,id);
    }

    @Inject(method = "load", at = @At("RETURN"), cancellable = true)
    private static void gxImagem(ResourceManager gerente, Identifier id, CallbackInfoReturnable<TextureContents> retorno) {
        var original = retorno.getReturnValue();
        if (original == null || !id.getPath().endsWith(".png") || !TexturasQualidade.ativa(id)
                || gxPreparada(gerente, id)) return;
        var menor = TexturasQualidade.reduzir(id, original.image());
        if (menor != original.image()) retorno.setReturnValue(new TextureContents(menor, original.metadata()));
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean gxPreparada(ResourceManager gerente, Identifier id) {
        return gerente.getResource(id).map(r -> TexturasProntas.preparada(r.sourcePackId())).orElse(false);
    }
}
