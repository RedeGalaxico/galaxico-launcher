package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.Pilha;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** O servidor espera poucos segundos pela confirmação da pilha. Num PC lento ele oferece tudo de novo: responde sem baixar o que já está ativo. */
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class PacoteMixin {
    @Shadow public abstract void send(Packet<?> pacote);
    @Inject(method = "handleResourcePackPush", at = @At("HEAD"), cancellable = true)
    private void galaxico$jaTenho(ClientboundResourcePackPushPacket p, CallbackInfo ci) {
        if (!Pilha.jaTenho(p.url(), p.hash())) return;
        for (var a : new ServerboundResourcePackPacket.Action[] {ServerboundResourcePackPacket.Action.ACCEPTED,
                ServerboundResourcePackPacket.Action.DOWNLOADED, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED})
            send(new ServerboundResourcePackPacket(p.id(), a));
        System.out.println("[GX_CACHE] Parte já carregada, download dispensado " + p.hash());
        ci.cancel();
    }
}
