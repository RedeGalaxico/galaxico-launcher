package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.armadura.Vestido;
import br.com.galaxico.cliente.armadura.Modelo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Peça de Ferrum no referencial do antebraço. A palma fica junto ao fim da manga (Y local 10). */
public final class ManoplaVestida {
    public static boolean corresponde(ItemStack pilha) {
        if(pilha==null||pilha.isEmpty())return false;
        var id=pilha.get(DataComponents.ITEM_MODEL);
        return id!=null&&id.getNamespace().equals("ferrum")&&id.getPath().startsWith("manopla_");
    }
    static void aplicar(AvatarRenderState s,int lado,ItemStack item,Matrix4f ante,PoseStack pilha,SubmitNodeCollector fila,int luz){
        var mc=Minecraft.getInstance();
        ItemStackRenderState objeto=new ItemStackRenderState();
        mc.getItemModelResolver().appendItemLayers(objeto,item,ItemDisplayContext.NONE,mc.level,null,0);
        var v=(Vestido)s;
        boolean rig=v.galaxico$pecas()[Modelo.PEITO]!=null||v.galaxico$itens()[Modelo.PEITO]!=null;
        boolean peito=rig||!s.chestEquipment.isEmpty();
        float largura=rig?1.035f:peito?1.01f:.82f;
        float altura=rig?1.16f:peito?1.15f:.92f;
        float sinal=lado==0?1f:-1f;
        boolean fino=s.skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM;
        float centro=(fino&&!rig?.5f:1f)*-sinal;
        // A peça abraça a manga de Y=4.4 até a ponta da mão. O cristal fica no dorso.
        pilha.pushPose();
        pilha.mulPose(new Matrix4f(ante).translate(centro,8.77f,0).rotateX((float)Math.PI/2)
            .scale(-sinal*largura,-altura,.665f).translate(0,.375f,0).scale(16));
        objeto.submit(pilha,fila,luz,OverlayTexture.NO_OVERLAY,0);
        pilha.popPose();
    }
    public static void corpo(HumanoidModel<?> boneco,PoseStack pilha,SubmitNodeCollector fila,int luz,HumanoidRenderState estado){
        if(!(estado instanceof AvatarRenderState s)||s.isSpectator)return;
        for(int lado=0;lado<2;lado++){
            var item=lado==0?s.rightHandItemStack:s.leftHandItemStack;
            if(!corresponde(item))continue;
            var braco=lado==0?boneco.rightArm:boneco.leftArm;
            pilha.pushPose();
            boneco.root().translateAndRotate(pilha);
            braco.translateAndRotate(pilha);
            Esqueleto.antebraco(braco,pilha);
            aplicar(s,lado,item,new Matrix4f().scaling(1f/16),pilha,fila,luz);
            pilha.popPose();
        }
    }
}
