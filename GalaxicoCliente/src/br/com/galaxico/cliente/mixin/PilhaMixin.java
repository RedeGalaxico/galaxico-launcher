package br.com.galaxico.cliente.mixin;

import java.util.function.Consumer;
import net.minecraft.server.packs.repository.*;
import net.minecraft.client.resources.ClientPackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import br.com.galaxico.cliente.Pilha;

@Mixin(BuiltInPackSource.class)
abstract class PilhaMixin {
    @Inject(method="loadPacks",at=@At("TAIL"))
    private void gxOficial(Consumer<Pack> destino,CallbackInfo ci) {
        if ((Object)this instanceof ClientPackSource) Pilha.adicionar(destino);
    }
}
