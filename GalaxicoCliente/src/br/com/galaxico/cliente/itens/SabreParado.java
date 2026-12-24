package br.com.galaxico.cliente.itens;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** A mesma peça na mochila, no chão e nas molduras, sem animação. */
final class SabreParado implements SpecialModelRenderer<SabreParado.Pose>{
    record Pose(SabreNovo sabre,boolean tela,float sobe,boolean soCristal){}
    private record Chave(SabreModelo punho,SabreModelo cristal,boolean aceso,boolean tela){}
    private static final Map<Chave,Pose> POSES=new HashMap<>();
    static void esquecer(){POSES.clear();}
    /** Mochila, chão e molduras do sabre; e a empunhadura ou o cristal soltos em qualquer lugar, inclusive na mão. */
    static boolean desenhar(net.minecraft.client.renderer.item.ItemStackRenderState estado,ItemStack pilha,ItemDisplayContext c,net.minecraft.resources.Identifier modelo){
        if(modelo==null||c==ItemDisplayContext.NONE)return false;
        boolean mao=c==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||c==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND||c==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||c==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,tela=c==ItemDisplayContext.GUI;
        var solto=SabreModelo.cristal(modelo);
        boolean montado=modelo.getPath().startsWith("ion_sabres/");
        SabreNovo.Par par=null;
        if(solto==null&&(!montado||!mao&&c!=ItemDisplayContext.HEAD))par=SabreNovo.par(pilha);
        if(solto==null&&par==null)return false;
        boolean aceso=par!=null&&par.cristal()!=null&&aceso(pilha);
        var pose=solto!=null?pose(null,solto,false,tela):pose(par.punho(),par.cristal(),aceso,tela);
        float cabe=par==null?1:Math.min(1,43/par.punho().altura);
        var peca=estado.newLayer();
        peca.clear();
        peca.setUsesBlockLight(true);
        peca.setItemTransform(solto!=null?solto(c):mao?punhoNaMao(c):transformacao(c,aceso,cabe));
        peca.setExtents(() -> caixa(aceso));
        peca.setupSpecialModel(INSTANCIA,pose);
        estado.appendModelIdentityElement(pose);
        return true;
    }
    private static ItemTransform punhoNaMao(ItemDisplayContext c){
        boolean primeira=c==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||c==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        return primeira?new ItemTransform(new Vector3f(0,24,-12),new Vector3f(.06f,.2f,.07f),new Vector3f(.8f,.8f,.8f))
            :new ItemTransform(new Vector3f(),new Vector3f(0,.16f,.06f),new Vector3f(.6f,.6f,.6f));
    }
    private static ItemTransform solto(ItemDisplayContext c){
        Vector3f r=new Vector3f(),t=new Vector3f();float e;
        switch(c){
            case GUI -> {r.set(14,24,0);e=.82f;}
            case GROUND -> {t.set(0,.19f,0);e=.45f;}
            case FIRST_PERSON_LEFT_HAND,FIRST_PERSON_RIGHT_HAND -> {r.set(0,24,8);t.set(.06f,.2f,.07f);e=.5f;}
            case THIRD_PERSON_LEFT_HAND,THIRD_PERSON_RIGHT_HAND -> {t.set(0,.19f,.06f);e=.42f;}
            default -> {r.set(0,180,0);e=.9f;}
        }
        return new ItemTransform(r,t,new Vector3f(e,e,e));
    }
    static final SabreParado INSTANCIA=new SabreParado();
    private static final Vector3fc[] CAIXA={new Vector3f(.2f,-.1f,.2f),new Vector3f(.8f,.75f,.8f)};
    private static final Vector3fc[] CAIXA_ACESA={new Vector3f(.2f,-.1f,.2f),new Vector3f(.8f,1.6f,.8f)};

    static boolean aceso(ItemStack p){
        var c=p.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        var n=c==null?null:c.getFloat(0);
        return n!=null&&n>=4;
    }
    private static Pose pose(SabreModelo punho,SabreModelo cristal,boolean aceso,boolean tela){
        return POSES.computeIfAbsent(new Chave(punho,cristal,aceso,tela),k->{
            var s=new SabreNovo();
            s.P=punho;s.C=cristal;s.cristal=cristal!=null;s.enc=s.cristal?1:0;
            if(aceso){s.ligado=true;s.lig=s.forca=1;}
            // Apagada, a peça fica no meio do quadro. Acesa, desce para abrir espaço para a lâmina.
            return new Pose(s,tela,punho==null?0:aceso?-4.4f:.32f+punho.meio*punho.d.escala,punho==null);
        });
    }
    static Vector3fc[] caixa(boolean aceso){return aceso?CAIXA_ACESA:CAIXA;}
    static ItemTransform transformacao(ItemDisplayContext c,boolean aceso,float cabe){
        float e;Vector3f r=new Vector3f(),t=new Vector3f();
        switch(c){
            case GUI -> {r.set(aceso?0:12,aceso?0:-28,-45);e=aceso?.62f:1.5f*cabe;}
            case GROUND -> {t.set(0,.19f,0);e=.55f;}
            default -> {r.set(0,180,0);e=aceso?.6f:1.2f;}
        }
        return new ItemTransform(r,t,new Vector3f(e,e,e));
    }
    @Override public Pose extractArgument(ItemStack p){return null;}
    @Override public void getExtents(Consumer<Vector3fc> s){}
    @Override public void submit(Pose q,PoseStack p,SubmitNodeCollector fila,int luz,int camada,boolean encanto,int contorno){
        if(q==null)return;
        p.pushPose();p.scale(1/16f,1/16f,1/16f);
        if(q.soCristal)q.sabre.cristalSolto(p,fila,luz);else q.sabre.desenhar(p,fila,luz,false,false,q.sobe,q.tela);
        p.popPose();
    }
}
