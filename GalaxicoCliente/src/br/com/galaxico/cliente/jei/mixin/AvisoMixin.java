package br.com.galaxico.cliente.jei.mixin;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O servidor do Galáxico manda as próprias receitas por outro canal: o aviso em inglês do JEI a cada entrada estaria errado. */
@Pseudo
@Mixin(targets = "mezz.jei.library.startup.JeiStarter", remap = false)
abstract class AvisoMixin {
    @Inject(method = "writeChatMessage", at = @At("HEAD"), cancellable = true, require = 0)
    private static void galaxico$aviso(Minecraft jogo, Component texto, CallbackInfo volta) {
        if (ClientPlayNetworking.canSend(Identifier.fromNamespaceAndPath("jei", "recipe_transfer"))) volta.cancel();
    }
}
