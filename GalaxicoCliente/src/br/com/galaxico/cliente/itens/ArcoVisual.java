package br.com.galaxico.cliente.itens;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

/** Pose em terceira pessoa. Cada estado de renderização tem a própria matriz. */
public final class ArcoVisual {
    public final Vector3f esquerda=new Vector3f(),direita=new Vector3f();
    public final Matrix4f matriz=new Matrix4f();
    private final Vector3f tmp=new Vector3f(),pivo=new Vector3f();
    private final Quaternionf corpo=new Quaternionf(),olhar=new Quaternionf();
    public float peso, extensao;
    private static float curva(float t){
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }
    // O centro entre as coxas permanece no eixo da cintura. O passo mantém o
    // deslocamento do joelho e do tornozelo no sentido em que o jogador anda.
    private void virarBase(HumanoidModel<?> m,AvatarRenderState s,float fase,float giro){
        var pose=((br.com.galaxico.cliente.armadura.Vestido)s).galaxico$pose();
        if(pose==null || pose.peso<=0)return;
        float chao=curva(pose.v[br.com.galaxico.cliente.anim.Pose.CHAO])*pose.peso;
        float anda=curva(pose.v[br.com.galaxico.cliente.anim.Pose.PASSADA]);
        if(chao<.001f)return;
        float ang=Math.clamp(giro,-1.39f*fase,1.39f*fase)*chao*(.958f-.28f*anda);
        var e=m.leftLeg;var d=m.rightLeg;
        float x=(e.x+d.x)*.5f, z=(e.z+d.z)*.5f;
        float dx=(e.x-d.x)*.5f,dz=(e.z-d.z)*.5f;
        float c=(float)Math.cos(ang),sn=(float)Math.sin(ang);
        float px=dx*c+dz*sn, pz=dz*c-dx*sn;
        e.x=x+px;e.z=z+pz;
        d.x=x-px;d.z=z-pz;
        // As origens giram juntas. Os pés abrem levemente, sem cruzar na marcha.
        float apoio=fase*chao*(1-anda)*(s.isCrouching?.5f:1);
        perna(e,ang,anda,apoio,-1);
        perna(d,ang,anda,apoio,1);
    }
    private void perna(net.minecraft.client.model.geom.ModelPart parte,float ang,float anda,float apoio,int lado){
        // Compor a rotação em torno da vertical preserva a flexão original do joelho.
        olhar.rotationZYX(parte.zRot,parte.yRot,parte.xRot)
             .rotateLocalY(ang*(1-.41f*anda))
             .rotateZ(.048f*lado*apoio)
             .rotateY(.105f*lado*apoio+.10f*ang*anda);
        olhar.getEulerAnglesZYX(tmp);
        parte.setRotation(tmp.x,tmp.y,tmp.z);
    }
    boolean calcular(HumanoidModel<?> m,AvatarRenderState s,ItemStack item){
        var i=Itens3D.naMao(s.id);
        if(i==null||i.g==null||!Troca.arco(item)||i.g.ossoBracoD<0)return false;
        if(!i.g.id.equals("arco_de_paralaxe")&&!i.g.id.equals("arco_oficina"))return false;
        return calcular(m,s,i,1,0);
    }

    boolean calcular(HumanoidModel<?> m, AvatarRenderState s, Instancia i, int lado, float passo){
        var g=i.g;
        int a=g.locator("mao_principal"),b=g.locator("mao_secundaria");
        if(a<0||b<0)return false;
        float k=g.escalaTerceira;
        float levantar=curva(i.levantar);
        var local=net.minecraft.client.Minecraft.getInstance().player;
        float troca=s!=null&&local!=null&&s.id==local.getId()?Troca.principal.baixa:0;
        float u=levantar*(1-troca);
        // Ao se virar, o ombro esquerdo avança e o direito recua.
        // O rosto e a direção da câmera não acompanham o giro do torso.
        float giro=m.head.yRot+lado*1.035f-m.body.yRot;
        float virada=curva((u-.045f)/.92f);
        // Manter a raiz do tronco no quadril, inclusive no agachamento.
        corpo.rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot).transform(pivo.set(0,12,0));
        float delta=virada*(float)Math.atan2(Math.sin(giro),Math.cos(giro));
        m.body.yRot+=delta;
        corpo.rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot);
        if(virada>0){
            corpo.transform(tmp.set(0,12,0));
            pivo.sub(tmp);
            m.body.setPos(m.body.x+pivo.x,m.body.y+pivo.y,m.body.z+pivo.z);
            m.head.setPos(m.head.x+pivo.x,m.head.y+pivo.y,m.head.z+pivo.z);
            if(s!=null)virarBase(m,s,virada,delta);
            corpo.transform(tmp.set(5,2,0)).add(m.body.x,m.body.y,m.body.z);
            m.leftArm.x+=(tmp.x-m.leftArm.x)*virada;
            m.leftArm.y+=(tmp.y-m.leftArm.y)*virada;
            m.leftArm.z+=(tmp.z-m.leftArm.z)*virada;
            corpo.transform(tmp.set(-5,2,0)).add(m.body.x,m.body.y,m.body.z);
            m.rightArm.x+=(tmp.x-m.rightArm.x)*virada;
            m.rightArm.y+=(tmp.y-m.rightArm.y)*virada;
            m.rightArm.z+=(tmp.z-m.rightArm.z)*virada;
        }
        olhar.rotationZYX(0,m.head.yRot,m.head.xRot);
        float balanco=passo;
        if(s instanceof br.com.galaxico.cliente.armadura.Vestido){
            var pose=((br.com.galaxico.cliente.armadura.Vestido)s).galaxico$pose();
            if(pose!=null)balanco=pose.v[br.com.galaxico.cliente.anim.Pose.AVANCO_MAO];
        }
        esquerda.set(lado*(7.85f+troca*.8f),10.75f+troca*1.2f+balanco*5,-3.2f+troca*2.0f+balanco*21);
        corpo.transform(esquerda);
        tmp.set(lado*-1.92f,.72f,-15.5f);
        olhar.transform(tmp);
        esquerda.lerp(tmp,u).add(m.body.x,m.body.y,m.body.z);
        // Respeita o comprimento dos segmentos do modelo em inclinações e giros extremos.
        var ombro=lado>0?m.leftArm:m.rightArm;
        tmp.set(esquerda).sub(ombro.x,ombro.y,ombro.z);
        extensao=curva((u-.46f)/.50f);
        float limite=s==null?9.6498f:10.9998f;
        float alcance=Math.min(limite-.06f,tmp.length());
        if (s==null && br.com.galaxico.cliente.Opcoes.animacoes)
            alcance=Math.min(alcance,limite-.44f-1.6f*Math.abs(passo));
        alcance+=(limite-alcance)*extensao;
        if(tmp.lengthSquared()>.01f)esquerda.set(tmp.normalize(alcance)).add(ombro.x,ombro.y,ombro.z);
        corpo.rotateY(lado*.13f).rotateX(1.41f+.12f*troca-.72f*balanco).rotateZ(lado*-.12f).slerp(olhar,u)
              .rotateY(-1.5707963f).rotateX(3.14159265f);
        pivo.set(g.locPos[3*a]-8,g.locPos[3*a+1]-8,g.locPos[3*a+2]-8);
        matriz.translationRotateScale(esquerda,corpo,tmp.set(k)).translate(-pivo.x,-pivo.y,-pivo.z);
        direita.set(g.locPos[3*b],g.locPos[3*b+1],g.locPos[3*b+2]);
        int osso=g.locOsso[b];
        if(osso>=0)i.ossos[osso].transformPosition(direita);
        if(s==null)direita.add(-8,-8,-8);
        else direita.add(-9.24f,-9.36f,-6.69f);
        matriz.transformPosition(direita);
        peso=curva(i.apoio)*curva((i.levantar-.32f)/.55f)*(1-troca);
        if(s==null && peso>0 && i.emUso){
            // No início a corda ainda está longe. Recuar o conjunto mantém os dois
            // pontos dentro do alcance, sem esticar o antebraço nem mover a flecha sozinha.
            var outro=lado>0?m.rightArm:m.leftArm;
            tmp.set(direita).sub(outro.x,outro.y,outro.z);
            float comprimento=tmp.length();
            if(comprimento>9.6f){
                tmp.mul((9.6f/comprimento-1)*peso);
                esquerda.add(tmp);
                direita.add(tmp);
                matriz.translateLocal(tmp.x,tmp.y,tmp.z);
            }
        }
        return true;
    }
}
