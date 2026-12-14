package br.com.galaxico.cliente.anim;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.HashMap;

// O pulso, o ombro e a mão livre têm tempos distintos nas duas câmeras.
final class GestoFerrum {
    record Acao(int modo, long inicio, Vec3 mira, boolean continua,boolean repetido){}
    static final HashMap<Integer,Acao> ativos=new HashMap<>();
    static void receber(int id,int cod,Vec3 mira,long agora){
        if(cod<0||cod==1||cod>6)return;
        ativos.values().removeIf(a->agora-a.inicio>1400000000L);
        if(ativos.size()>=256&&!ativos.containsKey(id))return;
        var old=ativos.get(id);
        boolean segue=old!=null&&old.continua&&agora-old.inicio<800000000L;
        ativos.put(id,new Acao(cod==6?0:cod,agora,mira,cod==6,segue));
    }
    static float ease(float t,float a,float b){ return FerrumFX.smooth((t-a)/(b-a)); }
    static float arco(float t,float a,float b,float c){return ease(t,a,b)*(1-ease(t,b,c));}
    static GestoFerrum pose(AvatarRenderState s){
        var a=ativos.get(s.id);
        if(a==null)return null;
        float t=(System.nanoTime()-a.inicio)*1e-9f;
        float fim=switch(a.modo){case 0->a.continua?.84f:.55f;case 2->.88f;case 3->.81f;case 4->.67f;default->.74f;};
        if(t>=fim){ativos.remove(s.id);return null;}
        boolean right=s.mainArm==HumanoidArm.RIGHT;
        var item=right?s.rightHandItemStack:s.leftHandItemStack;
        if(!ManoplaVestida.corresponde(item)||!item.get(DataComponents.ITEM_MODEL).getPath().startsWith("manopla_"+(a.modo==5?3:a.modo)))return null;
        return new GestoFerrum(a,t,fim);
    }
    final float peso,corpo,livre;
    final Vec3 mira;
    float x,y,z,rot,apoioX,apoioY,apoioZ,apoioRot,inclina,gira,lado,joelho,direcao;
    private GestoFerrum(Acao a,float t,float fim){
        mira=a.mira;
        boolean serie=a.modo==0&&a.repetido;
        float entrada=a.modo==0?.092f:.148f;
        float recuo=a.continua?.63f:fim-.30f;
        peso=(serie?1:ease(t,0,entrada))*(1-ease(t,recuo,fim-.036f));
        corpo=(serie?1:ease(t,.018f,entrada+.06f))*(1-ease(t,recuo+.035f,fim));
        livre=(serie?1:ease(t,.037f,entrada+.085f))*(1-ease(t,recuo-.027f,fim-.02f));
        switch(a.modo){
            case 0 -> {
                float kick=arco(t,.057f,.132f,.284f),ajuste=arco(t,.18f,.304f,.49f);
                x=.255f+.046f*kick;y=-.179f+.077f*kick-.027f*ajuste;z=-1.355f+.157f*kick-.03f*ajuste;
                rot=-.085f-.22f*kick+.046f*ajuste;
                apoioX=.28f-.064f*kick;apoioY=-.317f+.048f*kick;apoioZ=-1.12f+.07f*kick;apoioRot=.41f;
                inclina=.137f-.117f*kick;gira=.238f-.126f*kick;lado=.045f;joelho=.092f;direcao=1;
            }
            case 2 -> {
                float sweep=ease(t,.097f,.516f),read=ease(t,.47f,.729f),up=arco(t,.1f,.318f,.61f);
                x=.464f-.33f*sweep+.135f*read;y=-.265f+.104f*up-.038f*read;z=-1.21f-.138f*up+.186f*read;
                rot=.27f-.68f*sweep-.26f*read;
                apoioX=.428f-.201f*sweep;apoioY=-.406f+.133f*sweep;apoioZ=-.964f-.158f*sweep;apoioRot=.25f+.28f*sweep;
                inclina=.119f+.081f*up;gira=-.19f+.467f*sweep;lado=.071f-.164f*sweep;joelho=.108f;direcao=.64f;
            }
            case 3 -> {
                float baixo=ease(t,.095f,.329f),trava=arco(t,.26f,.35f,.57f);
                x=.194f+.137f*baixo;y=-.139f-.245f*baixo-.071f*trava;z=-.951f-.285f*baixo;
                rot=-.74f+.61f*baixo;
                apoioX=.138f+.341f*baixo;apoioY=-.253f-.12f*baixo;apoioZ=-1.041f+.155f*baixo;apoioRot=.63f-.51f*baixo;
                inclina=.134f+.294f*baixo+.117f*trava;gira=.177f+.067f*trava;lado=.11f;joelho=.22f+.23f*baixo;
            }
            case 5 -> {
                float chama=ease(t,.074f,.349f),rebote=arco(t,.318f,.46f,.665f);
                x=.444f-.328f*chama+.108f*rebote;y=-.348f+.186f*chama-.08f*rebote;z=-1.33f+.363f*chama-.112f*rebote;
                rot=.195f-.904f*chama;
                apoioX=.465f-.29f*chama;apoioY=-.357f+.052f*chama;apoioZ=-1.26f+.269f*chama;apoioRot=.72f*chama;
                inclina=.27f-.401f*chama+.19f*rebote;gira=-.18f+.456f*chama;lado=-.052f;joelho=.18f+.188f*rebote;
            }
            default -> {
                float lanca=ease(t,.068f,.24f),abre=arco(t,.16f,.305f,.52f);
                x=.392f-.2f*lanca+.091f*abre;y=-.357f+.174f*lanca+.082f*abre;z=-.946f-.402f*lanca+.042f*abre;
                rot=-.63f+.794f*lanca+.157f*abre;
                apoioX=.22f+.288f*lanca;apoioY=-.297f-.133f*lanca;apoioZ=-1.11f+.18f*lanca;apoioRot=.42f-.61f*lanca;
                inclina=-.071f+.26f*lanca;gira=-.147f+.419f*lanca;lado=.09f*abre;joelho=.139f;direcao=.86f;
            }
        }
    }
    float primeira(Vector3f mao,Vector3f rumo,float sinal,boolean principal){
        float px=principal?x:apoioX,py=principal?y:apoioY,pz=principal?z:apoioZ,w=principal?peso:livre;
        // Abre espaço para a mira e para o marcador circular do Eco até com o peitoral equipado.
        if(principal&&direcao>0){
            float ler=1-ease(direcao,.67f,.82f);
            px+=.089f-.029f*ler;
            py-=.04f+.052f*ler;
        }
        mao.lerp(new Vector3f(px*sinal,py,pz),w);
        rumo.lerp(new Vector3f((px-.57f)*sinal*1.17f,(py+.51f)*.94f,-1f).normalize(),w).normalize();
        return w*(principal?rot:apoioRot);
    }
}
