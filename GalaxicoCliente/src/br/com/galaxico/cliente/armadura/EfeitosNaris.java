package br.com.galaxico.cliente.armadura;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/** Somente efeitos visuais. Coordenadas GXA nas juntas depois da pose e da simulação do tecido. */
public final class EfeitosNaris {
    static final Identifier WHITE=Identifier.fromNamespaceAndPath("galaxico","textures/jetpacks/branco.png");
    record Bocal(String nome,float x,float y,float z,int tipo,int rgb) {}
    interface Ponto { void emitir(float x,float y,float z,float largura,float altura,int cor); }
    static final java.util.Map<String,Bocal[]> catalogo=new java.util.HashMap<>();
    static Bocal[] emissores(String id){
        return catalogo.computeIfAbsent(id,k->switch(k){
            case "naris_8" -> new Bocal[]{new Bocal("rightFoot",-5.8f,21.5f,0.58f,0,0xffffff),new Bocal("leftFoot",5.8f,21.5f,0.58f,0,0xffffff)};
            case "naris_9" -> new Bocal[]{new Bocal("leftDrape",7.85f,-5.78f,0.09f,1,0xffffff)};
            case "naris_10" -> new Bocal[]{new Bocal("rightForearm",-7.08f,12.44f,-3.78f,2,0xffffff)};
            case "ferrum_8" -> new Bocal[]{new Bocal("rightForearm",-6.37f,13.38f,-1.95f,3,0x5deaff),new Bocal("rightForearm",-8.28f,13.38f,-1.95f,3,0x5deaff),new Bocal("leftForearm",6.37f,13.38f,-1.95f,3,0x5deaff),new Bocal("leftForearm",8.28f,13.38f,-1.95f,3,0x5deaff)};
            case "ferrum_9" -> new Bocal[]{new Bocal("armorBody",-5.03f,-2.42f,5.43f,4,0xff951c),new Bocal("armorBody",5.03f,-2.42f,5.43f,4,0xff951c)};
            case "ferrum_10" -> new Bocal[]{new Bocal("armorRightArm",-10.13f,-1.12f,0.65f,5,0xcaeafa),new Bocal("armorLeftArm",10.13f,-1.12f,0.65f,5,0xcaeafa)};
            case "viridia_8" -> new Bocal[]{new Bocal("armorBody",-10.4f,0.51f,2.39f,6,0xc7f64b),new Bocal("armorBody",10.4f,0.51f,2.39f,6,0xc7f64b)};
            case "viridia_9" -> new Bocal[]{new Bocal("armorRightArm",-8.85f,-1.73f,0.02f,7,0xffd34e),new Bocal("armorLeftArm",8.85f,-1.73f,0.02f,7,0xffd34e)};
            case "viridia_10" -> new Bocal[]{new Bocal("rightForearm",-9.08f,6.79f,-2.16f,8,0x51e4ff),new Bocal("leftForearm",9.08f,6.79f,-2.16f,8,0x51e4ff)};
            case "aurea_8" -> new Bocal[]{new Bocal("rightForearm",-10.13f,8.07f,-0.68f,9,0x81f9f2),new Bocal("leftForearm",10.13f,8.07f,-0.68f,9,0x81f9f2)};
            case "aurea_9" -> new Bocal[]{new Bocal("armorRightArm",-9.86f,0.34f,0.0f,10,0xffdc72),new Bocal("armorLeftArm",9.86f,0.34f,0.0f,10,0xffdc72)};
            case "aurea_10" -> new Bocal[]{new Bocal("rightFoot",-5.23f,21.65f,-1.52f,11,0xffc374),new Bocal("rightFoot",-5.92f,23.48f,-3.42f,11,0xfff0da),new Bocal("leftFoot",5.23f,21.65f,-1.52f,11,0xffc374),new Bocal("leftFoot",5.92f,23.48f,-3.42f,11,0xfff0da)};
            case "pelagia_8" -> new Bocal[]{new Bocal("armorHead",0.0f,-9.54f,-7.74f,12,0xffca67),new Bocal("armorRightArm",-9.85f,-1.47f,-1.37f,12,0xffcc71),new Bocal("armorLeftArm",9.85f,-1.47f,-1.37f,12,0xffcc71)};
            case "pelagia_9" -> new Bocal[]{new Bocal("rightForearm",-10.76f,8.56f,-0.84f,13,0x74fbea),new Bocal("leftForearm",10.76f,8.56f,-0.84f,13,0x74fbea)};
            case "pelagia_10" -> new Bocal[]{new Bocal("armorRightArm",-9.04f,-6.42f,-0.2f,14,0xff90c8),new Bocal("armorRightArm",-10.3f,-3.47f,0.81f,14,0xbfefff),new Bocal("armorLeftArm",9.04f,-6.42f,-0.2f,14,0xff90c8),new Bocal("armorLeftArm",10.3f,-3.47f,0.81f,14,0xbfefff)};
            case "ignea_8" -> new Bocal[]{new Bocal("armorRightArm",-10.55f,-1.45f,-0.97f,15,0xff8626),new Bocal("armorRightArm",-10.55f,-1.45f,0.97f,15,0x423233),new Bocal("armorLeftArm",10.55f,-1.45f,-0.97f,15,0xff8626),new Bocal("armorLeftArm",10.55f,-1.45f,0.97f,15,0x423233)};
            case "ignea_9" -> new Bocal[]{new Bocal("rightForearm",-10.93f,6.74f,0.0f,16,0xffbe53),new Bocal("rightForearm",-10.93f,7.98f,0.0f,16,0xffbe53),new Bocal("rightForearm",-10.93f,9.22f,0.0f,16,0xffbe53),new Bocal("leftForearm",10.93f,6.74f,0.0f,16,0xffbe53),new Bocal("leftForearm",10.93f,7.98f,0.0f,16,0xffbe53),new Bocal("leftForearm",10.93f,9.22f,0.0f,16,0xffbe53)};
            case "ignea_10" -> new Bocal[]{new Bocal("rightFoot",-5.59f,22.91f,-1.35f,17,0xff950b),new Bocal("rightFoot",-2.34f,22.91f,3.86f,17,0xffb31a),new Bocal("leftFoot",5.59f,22.91f,-1.35f,17,0xff950b),new Bocal("leftFoot",2.34f,22.91f,3.86f,17,0xffb31a)};
            case "umbra_8" -> new Bocal[]{new Bocal("rightForearm",-10.84f,8.5f,0.0f,18,0xd18aff),new Bocal("leftForearm",10.84f,8.5f,0.0f,18,0xd18aff)};
            case "umbra_9" -> new Bocal[]{new Bocal("armorBody",-11.46f,-5.95f,-0.52f,19,0xffd577),new Bocal("armorBody",-11.46f,-4.84f,0.63f,19,0xffae38),new Bocal("armorBody",-11.46f,-3.7299999999999995f,-0.17f,19,0xffbf58)};
            case "umbra_10" -> new Bocal[]{new Bocal("rightForearm",-9.88f,8.51f,-0.12f,20,0xce78ff),new Bocal("leftForearm",9.88f,8.51f,-0.12f,20,0xce78ff)};
            case "aster_8" -> new Bocal[]{new Bocal("rightForearm",-10.07f,5.72f,0.0f,21,0x65efff),new Bocal("leftForearm",10.07f,5.72f,0.0f,21,0x65efff)};
            case "aster_9" -> new Bocal[]{new Bocal("armorRightArm",-7.85f,-2.31f,0.0f,22,0x8affa8),new Bocal("armorLeftArm",7.85f,-2.31f,0.0f,22,0x8affa8)};
            case "aster_10" -> new Bocal[]{new Bocal("rightForearm",-9.87f,7.4f,0.0f,23,0xcffaff),new Bocal("leftForearm",9.87f,7.4f,0.0f,23,0xcffaff)};
            default -> new Bocal[0];
        });
    }
    private static final int[] Q={0,1,2,3};
    public static void enviar(Modelo modelo,int slot, Matrix4f[] ossos,PoseStack pilha,SubmitNodeCollector fila,float tempo,float[] estado) {
        Bocal[] bocais=emissores(modelo.id);
        for(var b:bocais) for(int i=0;i<ossos.length;i++){
            if(ossos[i]==null || !b.nome.equals(modelo.ossos[i].nome())||modelo.ossos[i].peca()!=slot)continue;
            var osso=ossos[i];
            fila.order(3).submitCustomGeometry(pilha,RenderTypes.entityTranslucent(WHITE),(pose,out)->{
                var m=pose.pose().mul(osso,new Matrix4f());
                float escala=(float)Math.sqrt(m.m00()*m.m00()+m.m01()*m.m01()+m.m02()*m.m02());
                particulas(b,tempo,estado,(x,y,z,w,h,c)->{
                    float cx=m.m00()*x+m.m10()*y+m.m20()*z+m.m30();
                    float cy=m.m01()*x+m.m11()*y+m.m21()*z+m.m31();
                    float cz=m.m02()*x+m.m12()*y+m.m22()*z+m.m32();
                    for(int k:Q)out.addVertex(cx+(k==0||k==3?-w:w)*escala,cy+(k<2?-h:h)*escala,cz,c,.5f,.5f,OverlayTexture.NO_OVERLAY,15728880,0,0,1);
                });
            });
            break;
        }
    }
    static float ciclo(float n){return n-(float)Math.floor(n);}
    static int cor(int rgb,float a){return rgb | (Math.min(255,Math.max(0,(int)(255*a)))<<24);}
    static void particulas(Bocal b,float t,float[] estado,Ponto out) {
        float x=b.x,y=b.y,z=b.z;
        float corrida=estado==null?0:estado[estado.length-3],queda=estado==null?0:estado[estado.length-2],pouso=estado==null?0:estado[estado.length-1];
        float energia=Math.min(1,.67f*corrida+queda+pouso);
        float fase=t*.17f+x*.43f+y*.31f;
        int corBase=b.tipo==0?0x47ebff:b.tipo==1?0xffd563:b.tipo==2?0xff8429:b.rgb;
        float pulso=.55f+.45f*(float)Math.sin(fase);
        float halo=.21f+.09f*pulso+.12f*energia;
        out.emitir(x,y,z,halo*1.43f,halo*1.43f,cor(corBase,.12f+.13f*energia));
        out.emitir(x,y,z,halo,.076f,cor(corBase,.66f+.3f*pulso));
        out.emitir(x,y,z,.063f,halo,cor(0xfff6dc,.4f+.4f*pulso));
        if(b.tipo==0){
            float lado=x<0?-1:1;
            float forca=.15f+energia*(.85f+.22f*(float)Math.sin(t*.76f+lado*.3f));
            if(energia<.05f)return;
            for(int i=0;i<16;i++){
                float f=ciclo(t*.135f+i*.618f),s=(1-f)*.21f+.035f;
                float dist=f*(.8f+3.1f*forca);
                out.emitir(x+lado*dist,y+dist*.68f,z+.18f*(float)Math.sin(i*15)*f,s,s,cor(i%3==1?0xc0ffff:0x29e8f5,energia*(1-f)));
            }
            if(pouso<.03f)return; for(int i=0;i<7;i++){
                float f=ciclo(t*.06f+i*.143f);
                out.emitir(x+lado*(1.1f+f*4.3f),23.55f-.48f*(float)Math.sin(3.14*f),z+f*(float)Math.cos(i*19),.12f,.12f,cor(0xdcc6a8,.85f*pouso*(1-f)));
            }
        }else if(b.tipo==1){
            float carga=ciclo(t/31);
            out.emitir(x,y,z,.24f,.24f,cor(0xffd654,.62f+.3f*(float)Math.sin(t*.45f)));
            if(carga>.54f)return;
            for(int j=0;j<2;j++)for(int i=0;i<14;i++){
                float f=i/14f,oscil=.22f*(float)Math.sin(4*i+Math.floor(t*1.8)+j);
                out.emitir(x+f*(2.7f-j),y-f*(1.4f+j)+oscil*f,z+(j-.5f)*f,.103f,.087f,cor(i%3==1?0xffef96:0xffad30,1-carga*1.65f));
            }
            for(int i=0;i<7;i++){
                float f=ciclo(t*.084f+i*.14f);
                out.emitir(x+(float)Math.sin(46*i)*2*f,y-3*f,z+f*(float)Math.cos(i),.095f,.095f,cor(0xffcd50,1-f));
            }
        }else if(b.tipo>=3){
            float side=x<0?-1:1;
            for(int j=0;j<16;j++){
                float f=ciclo(t*(.022f+.004f*(b.tipo%5))+j*.618034f);
                float a=fase+j*2.4f+f*.67f, sn=(float)Math.sin(a), cs=(float)Math.cos(a);
                float u=0,v=0,w=0,h=.105f, width=.10f;
                switch(b.tipo){
                  case 3 -> { u=sn*(.32f+f*.41f);v=(1-f)*3.1f;w=cs*f; width=.15f;h=.07f+.13f*f; }
                  case 4 -> { u=sn*f*1.3f;v=-4.8f*f;w=f*cs;h=.26f*(1-f)+.06f; }
                  case 5 -> { u=side*f*3;v=-2*f*f+sn*.25f;w=cs*f;h=width=.08f+.28f*f; }
                  case 6 -> { u=side*(sn+.8f)*f;v=3.3f*f;w=cs; width=.18f; }
                  case 7 -> { u=sn*1.6f*f;v=-2.9f*f;w=cs*1.6f*f; }
                  case 8 -> { u=sn*1.1f;v=-2.7f*f;w=cs*1.1f; }
                  case 9 -> { u=side*3.2f*f;v=.35f*(float)Math.sin(f*10+t*.08f);w=-f; }
                  case 10 -> { u=side*3.5f*f;v=(j%3-1)*f;w=-f; width=.24f; }
                  case 11 -> { u=sn*(1+f*1.7f);v=-2.2f*f;w=cs*(1+f*1.7f); width=.16f; }
                  case 12 -> { u=side*2*f;v=f+sn*f*.6f;w=-3*f;h=.18f; }
                  case 13 -> { float ang=(j-7.5f)*.18f;u=side*(float)Math.cos(ang)*2.6f*ciclo(t*.04f);v=(float)Math.sin(ang)*2.6f*ciclo(t*.04f);w=-.3f; }
                  case 14 -> { u=.6f*sn;v=-3.3f*f;w=cs;h=width=.08f+.07f*f; }
                  case 15 -> { u=side*1.6f*f+sn*f;v=-3*f;w=cs*f;h=.13f; }
                  case 16 -> { u=side*.4f*f;v=sn*(1+f*.4f);w=cs*(1+f*.4f);width=.18f; }
                  case 17 -> { u=side*f*1.3f;v=Math.min(23.86f-y,3*f*f);w=cs*f;h=.17f; }
                  case 18 -> { u=side*f*2.35f;v=(j%5-2)*.5f*f;w=-1.7f*f; }
                  case 19 -> { u=-4.3f*f;v=(.37f*sn+(j%3-1)*.4f)*f;w=cs*f; width=.31f; }
                  case 20 -> { u=side*(.78f+f*.8f);v=3*f;w=(j%2-.5f)*(1.65f-f);h=.19f; }
                  case 21 -> { u=side*(.36f+(j%3)*.38f);v=-f*(1.8f+(j%3)*.67f);w=-.55f;h=.24f; }
                  case 22 -> { float a2=j*.898f+t*.05f;float roseta=.51f+.44f*(float)Math.cos(5*a2);u=side*1.25f+(float)Math.cos(a2)*roseta;v=-1.8f+(float)Math.sin(a2)*roseta;w=.1f; }
                  case 23 -> { u=sn*2.1f;v=cs*.67f;w=cs*1.2f; width=.14f; }
                }
                int rgb=b.tipo==10 ? (j%3==0?0xff9991:j%3==1?0x96ffe1:0xc39aff) : b.rgb;
                if(b.tipo==3 && j%3!=0)rgb=j%2==0?0x5c6781:0xa6aab7;
                if(b.tipo==4 && j%4==0){rgb=0x57463c;h=width=.16f+f*.17f;}
                if(b.tipo==6 || b.tipo==7){u+=sn*.45f;v+=cs*.5f;width=.07f+.14f*Math.abs(cs);h=.17f;}
                if(b.tipo==9){v+=j%4==0?-.24f:0;h=width=j%4==0?.16f:.072f;}
                if(b.tipo==14 || b.tipo==5){w+=sn*.25f;u+=side*f*.63f;}
                if(b.tipo==15 && rgb==0x423233){width=h=.16f+.19f*f;v*=1.3f;}
                if(b.tipo==17){rgb=f<.28f?0xffdb52:f<.56f?0xf9610e:f<.82f?0x9d3422:0x412933;width=.15f;h=.22f-f*.135f;}
                if(b.tipo==23){float phi=t*.085f+j*.3927f;u=side*.8f+2.1f*(float)Math.sin(phi);v=.87f*(float)Math.cos(phi)+u*.28f;w=1.6f*(float)Math.cos(phi);}
                float op=.98f*(1-f*f);
                if(b.tipo==11)op*=.62f+.38f*energia;
                if(b.tipo==17)op*=.28f+.72f*energia;
                if(b.tipo==5||b.tipo==7||b.tipo==16||b.tipo==19)op*=.22f+.78f*pulso;
                float realce=1.04f+.28f*energia;
                float px=x+u*realce,py=y+v,pz=z+w+f*corrida*.49f;
                out.emitir(px,py,pz,width*realce,h*realce,cor(rgb,op));
                if(j%5==0 && b.tipo!=17 && rgb!=0x423233 && b.tipo!=3){
                    float luz=(.5f+.5f*sn)*op;
                    out.emitir(px,py,pz,width*2.12f,h*2.12f,cor(rgb,.24f*luz));
                    out.emitir(px,py,pz,.047f,.22f,cor(0xfffbed,.94f*luz));
                    out.emitir(px,py,pz,.22f,.047f,cor(0xfffbed,.94f*luz));
                }
                if(b.tipo==20){
                    float dist=.5f+.43f*pulso;
                    float dy=(j%4-1.5f)*.47f;
                    out.emitir(x+side*dist,y+.35f+(j<8?dy:j<12?-.71f:.71f),z+(j<8?(j<4?-.71f:.71f):dy),.095f,.13f,cor(b.rgb,.44f+.33f*pulso));
                }
            }
        }else{
            for(int i=0;i<18;i++){
                float f=ciclo(t*.11f+i*.618f);
                float r=.067f+.062f*(1-f);
                out.emitir(x+1.65f*f*(float)Math.sin(i*67),y+4.7f*f*f+f,z-f*(.5f+(float)Math.cos(i*14)),r,r*(1.6f+f),cor(i%4==1?0xffe09b:0xff822d,1-f*f));
            }
            for(int i=0;i<6;i++){
                float f=ciclo(t*.045f+i/6f),r=.12f+f*.22f;
                out.emitir(x-.3f-f+.22f*(float)Math.sin(f*8+t*.12f),y-2.7f*f,z-.4f,r,r,cor(0xb4ada7,.4f*(1-f)));
            }
        }
    }
}

