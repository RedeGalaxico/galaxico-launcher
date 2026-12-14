package br.com.galaxico.cliente.mixin;
import br.com.galaxico.cliente.itens.Troca;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import br.com.galaxico.cliente.itens.Luneta;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerItemInHandLayer.class)
abstract class ArcoEsquerdoMixin {
    @Inject(method="submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",at=@At("HEAD"),cancellable=true)
    private void galaxico$olho(AvatarRenderState s,ItemStackRenderState estado,ItemStack item,HumanoidArm lado,PoseStack pilha,SubmitNodeCollector fila,int luz,CallbackInfo ci){
        if(estado.isEmpty())return;
        var tubo=((Luneta.Dados)s).galaxico$luneta();
        var folha=((br.com.galaxico.cliente.itens.Folha.Dados)s).galaxico$folha();
        boolean mapa=folha.ativa&&(br.com.galaxico.cliente.itens.Folha.propria(item)||br.com.galaxico.cliente.itens.Folha.instrumento(item));
        boolean outra=folha.arco?!Troca.arco(item):lado!=s.mainArm;
        boolean arco=folha.arco&&Troca.arco(item);
        boolean secundaria=outra&&(folha.mapaSecundario&&br.com.galaxico.cliente.itens.Folha.propria(item)
                ||folha.instrumentoSecundario&&br.com.galaxico.cliente.itens.Folha.instrumento(item));
        if(!arco&&!secundaria&&(outra||!mapa&&(!tubo.montada||!Luneta.propria(item))))return;
        pilha.pushPose();
        pilha.scale(1/16f,1/16f,1/16f);
        pilha.mulPose(arco?folha.postura.matriz:outra?folha.centroSecundario:mapa?folha.centro:tubo.centro);
        pilha.scale(16,16,16);
        estado.submit(pilha,fila,luz,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,s.outlineColor);
        pilha.popPose();
        ci.cancel();
    }
    @ModifyVariable(method="submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",at=@At("HEAD"),argsOnly=true)
    private HumanoidArm galaxico$segurarEsquerda(HumanoidArm lado,AvatarRenderState s){
        return s.mainArm==HumanoidArm.RIGHT&&Troca.arco(s.getMainHandItemStack())?lado.getOpposite():lado;
    }
}
