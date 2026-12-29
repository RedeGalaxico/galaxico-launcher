package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.Sons;
import br.com.galaxico.cliente.itens.SabreSom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class SabreSomMixin {
    @Inject(method="handleSoundEvent",at=@At("HEAD"),cancellable=true)
    private void galaxico$sabre(ClientboundSoundPacket pacote,CallbackInfo ci){
        if(!Minecraft.getInstance().isSameThread())return;
        if(Sons.broca(pacote.getSound().value().location(),pacote.getX(),pacote.getY(),pacote.getZ())){ci.cancel();return;}
        if(Sons.trocar(pacote.getSound().value().location(),pacote.getSource()==net.minecraft.sounds.SoundSource.MASTER)){ci.cancel();return;}
        if(SabreSom.trocar(pacote.getSound().value().location(),pacote.getVolume(),pacote.getX(),pacote.getY(),pacote.getZ()))ci.cancel();
    }
    @Inject(method="handleSoundEntityEvent",at=@At("HEAD"),cancellable=true)
    private void galaxico$bancada(ClientboundSoundEntityPacket pacote,CallbackInfo ci){
        if(Minecraft.getInstance().isSameThread()&&Sons.trocar(pacote.getSound().value().location(),pacote.getSource()==net.minecraft.sounds.SoundSource.MASTER))ci.cancel();
    }
}
