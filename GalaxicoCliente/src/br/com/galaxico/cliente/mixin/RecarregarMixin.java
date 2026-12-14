package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.GalaxicoCliente;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(Minecraft.class)
abstract class RecarregarMixin {
    @Inject(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
    private void galaxico$reler(CallbackInfoReturnable<CompletableFuture<Void>> volta) {
        GalaxicoCliente.recarregar();
    }
}
