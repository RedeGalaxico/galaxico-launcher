package br.com.galaxico.cliente.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteContents.class)
public interface ImagemSprite {
    @Accessor("originalImage") NativeImage galaxico$imagem();
    @Accessor("additionalMetadata") java.util.List<net.minecraft.server.packs.metadata.MetadataSectionType.WithValue<?>> galaxico$dados();
}
