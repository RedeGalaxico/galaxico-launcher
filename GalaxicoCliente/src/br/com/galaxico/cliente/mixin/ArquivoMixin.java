package br.com.galaxico.cliente.mixin;

import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import br.com.galaxico.cliente.IndicePacotes;

@Mixin(FilePackResources.class)
abstract class ArquivoMixin {
    @Shadow @Final private String prefix;
    @Redirect(method="listResources", at=@At(value="INVOKE",target="Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> gxListar(ZipFile zip,PackType tipo,String ns,String caminho,PackResources.ResourceOutput saida){
        if(!prefix.isEmpty()||tipo!=PackType.CLIENT_RESOURCES||
           !((PackResources)(Object)this).packId().startsWith("galaxico_oficial_"))return zip.entries();
        return IndicePacotes.listar(zip,ns);
    }
}
