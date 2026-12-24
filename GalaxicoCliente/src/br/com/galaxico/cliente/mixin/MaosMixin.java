package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.PrimeiraPessoa;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import br.com.galaxico.cliente.itens.Troca;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class MaosMixin {
    @Unique private boolean galaxico$balancou;
    @org.spongepowered.asm.mixin.injection.Redirect(method="submitArmWithItem",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private boolean galaxico$folha(ItemStack item,net.minecraft.core.component.DataComponentType<?> tipo){
        if(tipo==net.minecraft.core.component.DataComponents.MAP_ID&&br.com.galaxico.cliente.itens.Folha.propria(item))return false;
        return item.has(tipo);
    }

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void galaxico$segundaMao(float parcial,PoseStack pilha,SubmitNodeCollector fila,PlayerRenderState jogador,
            FirstPersonHandsAndItemsRenderState maos,CallbackInfo ci) {
        PrimeiraPessoa.iniciarQuadro(pilha,jogador.avatarRenderState,Troca.arco(maos.mainHandItem));
        if (maos.offHandItem.isEmpty() || maos.mainHandItem.isEmpty() || maos.isScoping) return;
        if (br.com.galaxico.cliente.itens.Itens3D.temModelo(maos.mainHandItem))
            maos.handRenderSelection=FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_BOTH_HANDS;
    }

    @Inject(method="submitHandsWithItems",at=@At("RETURN"))
    private void galaxico$repouso(float parcial,PoseStack pilha,SubmitNodeCollector fila,PlayerRenderState jogador,
            FirstPersonHandsAndItemsRenderState maos,CallbackInfo ci) {
        if(!maos.isScoping&&!br.com.galaxico.cliente.jetpack.AgulhaCliente.local()
            &&(!maos.mainHandItem.is(net.minecraft.world.item.Items.FILLED_MAP)||br.com.galaxico.cliente.itens.Folha.propria(maos.mainHandItem)))PrimeiraPessoa.concluir(jogador.avatarRenderState,fila,maos.mainHandItem,maos.offHandItem);
    }
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void galaxico$maosVazias(PlayerRenderState jogador, FirstPersonHandsAndItemsRenderState maos, float parcial, float pitch,
                                     InteractionHand mao, float golpe, ItemStack item, float escondido, PoseStack pilha,
                                     SubmitNodeCollector fila, int luz, CallbackInfo ci) {
        if(br.com.galaxico.cliente.jetpack.AgulhaCliente.local()){galaxico$balancou=false;ci.cancel();return;}
        // itens 3D prendem as mãos aos locators no espaço desta chamada
        PrimeiraPessoa.base(pilha, jogador.avatarRenderState, escondido);
        galaxico$balancou = false;
        if (maos.isScoping || jogador.avatarRenderState == null) return;
        boolean principal = mao == InteractionHand.MAIN_HAND;
        if(!principal && br.com.galaxico.cliente.itens.Itens3D.ocupaOutra(jogador.avatarRenderState.id,maos.mainHandItem)){
            ci.cancel();return;
        }
        if(PrimeiraPessoa.manopla(jogador.avatarRenderState,principal,item,golpe,escondido,pilha,fila,luz)){ci.cancel();return;}
        if (item.isEmpty()) {
            if(br.com.galaxico.cliente.Opcoes.primeiraPessoa) ci.cancel();
        } else if (PrimeiraPessoa.comMao(jogador.avatarRenderState, item)) {
            pilha.pushPose();
            galaxico$balancou = true;
            Troca.pose(pilha,principal==(jogador.avatarRenderState.mainArm==net.minecraft.world.entity.HumanoidArm.RIGHT),(principal?Troca.principal:Troca.outra).baixa);
            if(!principal&&Troca.arco(maos.mainHandItem)&&jogador.avatarRenderState.mainArm==net.minecraft.world.entity.HumanoidArm.RIGHT)pilha.translate(.806f,0,0);
            PrimeiraPessoa.posicionar(jogador.avatarRenderState, principal, item, pilha);
        }
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void galaxico$maoNoItem(PlayerRenderState jogador, FirstPersonHandsAndItemsRenderState maos, float parcial, float pitch,
                                    InteractionHand mao, float golpe, ItemStack item, float escondido, PoseStack pilha,
                                    SubmitNodeCollector fila, int luz, CallbackInfo ci) {
        PrimeiraPessoa.maoNoItem(jogador.avatarRenderState, mao == InteractionHand.MAIN_HAND, item,
            mao == InteractionHand.MAIN_HAND ? maos.mainHandRenderState : maos.offHandRenderState, pilha, fila, luz);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void galaxico$fimDoBalanco(PlayerRenderState jogador, FirstPersonHandsAndItemsRenderState maos, float parcial, float pitch,
                                       InteractionHand mao, float golpe, ItemStack item, float escondido, PoseStack pilha,
                                       SubmitNodeCollector fila, int luz, CallbackInfo ci) {
        if (galaxico$balancou) pilha.popPose();
        galaxico$balancou = false;
    }
}
