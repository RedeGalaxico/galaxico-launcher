package br.com.galaxico.cliente.itens;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

/** A mesma curva de aproximação para a objetiva, os cotovelos, a máscara e o zoom. */
public final class Luneta {
    public static final float TIQUES=9;
    public interface Dados { Luneta galaxico$luneta(); }
    public boolean montada;
    public final Matrix4f centro=new Matrix4f();
    public final Vector3f palma=new Vector3f(),apoio=new Vector3f();
    public float avancou;
    public static boolean propria(ItemStack pilha){
        return "luneta".equals(Itens3D.idModelo(pilha));
    }
    public static boolean preparando(Player p){
        return p==Minecraft.getInstance().player&&p.getUsedItemHand()==net.minecraft.world.InteractionHand.MAIN_HAND
            &&propria(p.getUseItem())&&p.getTicksUsingItem(Itens3D.parcial())<TIQUES;
    }
    static float suave(float t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
    public void calcular(HumanoidModel<?> m,AvatarRenderState s){
        montada=propria(s.getMainHandItemStack());
        if(!montada)return;
        int sinal=s.mainArm==HumanoidArm.RIGHT?1:-1;
        float t=Itens3D.faseLuneta(s.id);
        avancou=suave(t);
        float curso=2.46f*suave((t-.065f)/.67f);
        var cabeca=m.head;
        var olhar=new Quaternionf().rotationZYX(cabeca.zRot,cabeca.yRot,cabeca.xRot);
        var ponto=olhar.transform(new Vector3f(-1.89f*sinal,-3.52f,-4.16f)).add(cabeca.x,cabeca.y,cabeca.z);
        var ombro=sinal==1?m.rightArm:m.leftArm;
        var mira=new Quaternionf(olhar).rotateZ((float)Math.PI);
        var q=new Quaternionf().rotationYXZ(.88f*sinal,-.14f,.09f*sinal).rotateZ((float)Math.PI);
        q.slerp(mira,suave(t/.90f));
        var ocular=new Vector3f(ombro.x+1.32f*sinal,ombro.y+6.36f,ombro.z-3.18f);
        ocular.lerp(ponto,avancou).add(-.48f*sinal*(float)Math.sin(Math.PI*avancou),0,-3.76f*(float)Math.sin(Math.PI*avancou));
        // O 0 do ItemStackRenderState é o centro do modelo. O último aro fica a 7,03 px dele.
        float escala=.714f;
        centro.translationRotateScale(ocular,q,new Vector3f(escala)).translate(0,0,-7.03f-curso);
        centro.transformPosition(palma.set(1.46f*sinal,-1.62f,2.02f+curso));
        centro.transformPosition(apoio.set(-1.93f*sinal,-1.86f,-1.86f));
    }
}

