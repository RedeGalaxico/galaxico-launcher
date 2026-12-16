package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.FontePng;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets="net.minecraft.client.gui.font.providers.BitmapProvider$Definition")
abstract class FonteMixin {
    @Redirect(method="load",at=@At(value="INVOKE",
        target="Lcom/mojang/blaze3d/platform/NativeImage;read(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private NativeImage gxLer(InputStream fluxo)throws IOException{return FontePng.ler(fluxo);}
    @Inject(method="load",at=@At("RETURN"))
    private void gxMedida(CallbackInfoReturnable<?> ci){FontePng.concluir();}
}
