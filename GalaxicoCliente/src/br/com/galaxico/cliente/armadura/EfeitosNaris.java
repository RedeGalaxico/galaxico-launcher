package br.com.galaxico.cliente.armadura;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import java.lang.invoke.*;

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
        enviar(modelo,slot,ossos,pilha,fila,tempo,estado,null);
    }
    static void enviar(Modelo modelo,int slot,Matrix4f[] ossos,PoseStack pilha,SubmitNodeCollector fila,
                       float tempo,float[] estado,net.minecraft.client.renderer.entity.state.HumanoidRenderState corpo) {

        Bocal[] bocais=emissores(modelo.id);
        if(bocais.length==0 || sombra())return;
        var mc=net.minecraft.client.Minecraft.getInstance();
        var cam=mc.gameRenderer.mainCamera().position();
        var dono=corpo instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState av && mc.level!=null ? mc.level.getEntity(av.id):null;
        var base=pilha.last().pose();
        boolean mundo=dono!=null && Math.abs(cam.x+base.m30()-corpo.x)<3 && Math.abs(cam.y+base.m31()-corpo.y)<4 && Math.abs(cam.z+base.m32()-corpo.z)<3;
        double px=mundo?corpo.x:0,py=mundo?corpo.y:0,pz=mundo?corpo.z:0;
        var camera=mc.gameRenderer.mainCamera();
        var l=camera.leftVector();
        var u=camera.upVector();
        float lx=mundo?-l.x():1, ly=mundo?-l.y():0, lz=mundo?-l.z():0;
        float ux=mundo?u.x():0, uy=mundo?u.y():1, uz=mundo?u.z():0;
        for(var b:bocais) for(int i=0;i<ossos.length;i++){
            if(ossos[i]==null || !b.nome.equals(modelo.ossos[i].nome())||modelo.ossos[i].peca()!=slot)continue;
            var osso=ossos[i];
            if(corpo==null && mc.player!=null && mc.player.getDeltaMovement().lengthSqr()>.001)return;
            boolean fonte=tom(b)!=0x423233 && (b.tipo!=16||b.y==7.98f);
            Trilha trilha=mundo ? trilhas.computeIfAbsent(dono,k->new java.util.HashMap<>()).computeIfAbsent(b,k->new Trilha()):null;
            fila.order(3).submitCustomGeometry(pilha,RenderTypes.entityTranslucentEmissive(WHITE),(pose,out)->{
                var m=pose.pose().mul(osso,new Matrix4f());
                float escala=(float)Math.sqrt(m.m00()*m.m00()+m.m01()*m.m01()+m.m02()*m.m02());
                float d2=m.m30()*m.m30()+m.m31()*m.m31()+m.m32()*m.m32();
                if(d2>1024)return;
                Ponto plano=(cx,cy,cz,w,h,c)->{
                    if((c>>>24)<12)return;
                    for(int k:Q){
                        float a=k==0||k==3?-w:w, bAlt=k<2?-h:h;
                        out.addVertex(cx+a*lx+bAlt*ux,cy+a*ly+bAlt*uy,cz+a*lz+bAlt*uz,c,.5f,.5f,OverlayTexture.NO_OVERLAY,15728880,0,0,1);
                    }
                };
                Ponto pontos=(x,y,z,w,h,c)->{
                    if((c>>>24)<12)return;
                    float cx=m.m00()*x+m.m10()*y+m.m20()*z+m.m30();
                    float cy=m.m01()*x+m.m11()*y+m.m21()*z+m.m31();
                    float cz=m.m02()*x+m.m12()*y+m.m22()*z+m.m32();
                    plano.emitir(cx,cy,cz,w*escala,h*escala,c);
                };
                if(mundo){

                    if(trilha!=null){
                        var v=m.transformPosition(b.x,b.y,b.z,new org.joml.Vector3f());
                        boolean andando=trilha.avancar(tempo,px,py,pz,cam.x+v.x,cam.y+v.y,cam.z+v.z);
                        if(fonte && trilha.n>0){
                            Ponto tela=(x,y,z,w,h,c)->{
                                if((c>>>24)<12)return;
                                plano.emitir(x/16,y/16,z/16,w/16,h/16,c);
                            };
                            trilha.desenhar(tela,b,tempo,cam.x,cam.y,cam.z,d2<144);
                        }
                        if(andando)return;
                    }
                }
                // A menos de 1,25 bloco (incluindo os punhos) mantém a silhueta discreta.
                if(d2<1.5625f)particulas(b,tempo,estado,pontos);
                else if(d2>256){
                    int tinta=tom(b);
                    estrela(pontos,b.x,b.y,b.z,.72f,tinta,Math.min(.84f,(1024-d2)/420f));
                }else{
                    particulas(b,tempo,estado,pontos,true,Math.min(1,(144-d2)/80f));
                }
            });
            break;
        }
    }
    private static final MethodHandle SOMBRA;

    static {
        MethodHandle h = null;
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var instancia = api.getMethod("getInstance").invoke(null);
            h = MethodHandles.publicLookup().findVirtual(api, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(instancia);
        } catch (Throwable ignorado) {
            // sem Iris: nunca há passada de sombra
        }
        SOMBRA = h;
    }



    static boolean sombra() {
        if (SOMBRA == null) return false;
        try {
            return (boolean) SOMBRA.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }
    // Referências fracas para não reter jogadores nem dimensões descarregadas.
    private static final java.util.WeakHashMap<Object,java.util.Map<Bocal,Trilha>> trilhas=new java.util.WeakHashMap<>();
    static final class Trilha {
        static final int N=24;
        final double[] x=new double[N], y=new double[N], z=new double[N];
        final float[] hora=new float[N];
        double ax,ay,az;
        int inicio,n;
        float ultimo=-100,emitiu=-100,movimento=-100;
        boolean avancar(float t,double px,double py,double pz,double bx,double by,double bz){
            float dt=t-ultimo;
            double dx=px-ax,dy=py-ay,dz=pz-az, d=dx*dx+dy*dy+dz*dz;
            // Interpolação repetida ou ligeiramente atrasada não apaga o caminho.
            if(dt<=0 && dt>-2 && d<=4)return ultimo-movimento<.65f;
            if(dt<0||dt>=11||d>4){
                inicio=n=0;
                movimento=emitiu=t-100;
            }else if(dt>0 && d>.000016*dt*dt){
                movimento=t;
                if(t-emitiu>=.49f){
                    x[inicio]=bx;y[inicio]=by;z[inicio]=bz;hora[inicio]=t;
                    inicio=(inicio+1)%N;
                    n=Math.min(N,n+1);
                    emitiu=t;
                }
            }
            ax=px;ay=py;az=pz;ultimo=t;
            while(n>0 && t-hora[(inicio+N-n)%N]>=11)n--;
            return t-movimento<.65f;
        }
        void desenhar(Ponto tela,Bocal b,float t,double cx,double cy,double cz,boolean perto){
            int corBase=tom(b);
            for(int k=0;k<n;k++){
                int i=(inicio+N-1-k)%N;
                float idade=(Math.max(t,ultimo)-hora[i])/11f;
                float f=1-idade;
                float u=(float)((x[i]-cx)*16),v=(float)((y[i]-cy)*16),w=(float)((z[i]-cz)*16);
                float r=(.78f+.48f*sen(2.4f*i)*sen(2.4f*i))*(.5f+.5f*f);
                if(perto && i%3==0)estrela(tela,u,v,w,r,corBase,f);
                else tela.emitir(u,v,w,r*.46f,r*.46f,cor(i%3==2?claro(corBase):corBase,(float)Math.sqrt(f)));
                if(perto && i%2==0){
                    float a=hora[i]*2.4f;
                    float h=switch(b.tipo){case 6,7,8 -> -1.6f;case 12,13,14 -> 3.6f;default -> 1.6f;};
                    tela.emitir(u+cos(a)*idade*2,v+h*idade,w+sen(a)*idade*2,r*.32f,r*.32f,cor(claro(corBase),f));
                }
            }
        }
    }
    static float ciclo(float n){return n-(float)Math.floor(n);}
    static int cor(int rgb,float a){return rgb | (Math.min(255,Math.max(0,(int)(255*a)))<<24);}
    static int tom(Bocal b){return b.tipo==0?0x47ebff:b.tipo==1?0xffd563:b.tipo==2?0xff8429:b.rgb;}
    static void particulas(Bocal b,float t,float[] estado,Ponto out) {
        particulas(b,t,estado,out,false,0);
    }
    static void particulas(Bocal b,float t,float[] estado,Ponto out,boolean destaque,float intensidade) {
        float x=b.x,y=b.y,z=b.z;
        float corrida=estado==null?0:estado[estado.length-3],queda=estado==null?0:estado[estado.length-2],pouso=estado==null?0:estado[estado.length-1];
        float energia=Math.min(1,.67f*corrida+queda+pouso);
        float fase=t*.17f+x*.43f+y*.31f;
        int corBase=tom(b);
        float pulso=.55f+.45f*(float)Math.sin(fase);
        float halo=.21f+.09f*pulso+.12f*energia;
        out.emitir(x,y,z,halo*1.43f,halo*1.43f,cor(corBase,.12f+.13f*energia));
        out.emitir(x,y,z,halo,.076f,cor(corBase,.66f+.3f*pulso));
        out.emitir(x,y,z,.063f,halo,cor(0xfff6dc,.4f+.4f*pulso));
        if(!destaque && b.tipo>=18 && b.tipo<=20){
            OpticaUmbra.desenhar(b,t,energia,out);
            return;
        }
        if(destaque && corBase!=0x423233){
            float r=.76f+.23f*pulso+.25f*energia;
            estrela(out,x+(x<0?-.34f:.34f),y,z,r,corBase,.91f);
            if(intensidade>0 && (b.tipo!=16 || b.y==7.98f)){
                Ponto camada=intensidade>=1 ? out : (px,py,pz,w,h,c)->
                    out.emitir(px,py,pz,w,h,cor(c&0xffffff,(c>>>24)*intensidade/255f));
                detalhe(b,t,energia,fase,corBase,camada);
            }
        }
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
                if(destaque){v*=1.2f;width*=1.25f;h*=1.25f;}
                if(b.tipo==11)op*=.62f+.38f*energia;
                if(b.tipo==17)op*=.28f+.72f*energia;
                if(b.tipo==5||b.tipo==7||b.tipo==16||b.tipo==19)op*=.22f+.78f*pulso;
                float realce=(destaque?1.39f:1.04f)+.28f*energia;
                float px=x+u*realce,py=y+v,pz=z+w+f*corrida*.49f;
                out.emitir(px,py,pz,width*realce,h*realce,cor(rgb,op));
                if(intensidade<=0 && j%5==0 && b.tipo!=17 && rgb!=0x423233 && b.tipo!=3){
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
    // Luzes de perto usam o mesmo pixel branco do jetpack. A malha acompanha a junta.
    static float sen(float n){return (float)Math.sin(n);}
    static float cos(float n){return (float)Math.cos(n);}
    static int claro(int rgb) {return 0x808080+((rgb&0xfefefe)>>>1);}
    static void estrela(Ponto p,float x,float y,float z,float r,int tinta,float op){
        if(op<.06f)return;
        p.emitir(x,y,z,1.24f*r,1.24f*r,cor(tinta,.14f*op));
        p.emitir(x,y,z,1.46f*r,.37f*r,cor(tinta,.23f*op));
        p.emitir(x,y,z,.37f*r,1.57f*r,cor(tinta,.23f*op));
        p.emitir(x,y,z,r*.53f,r*.53f,cor(tinta,op));
        p.emitir(x,y,z,r,r*.18f,cor(claro(tinta),.88f*op));
        p.emitir(x,y,z,r*.18f,1.25f*r,cor(0xfff9ee,op));
        p.emitir(x,y,z,.29f*r,.29f*r,cor(0xffffff,op));
    }
    static void detalhe(Bocal b,float t,float energia,float fase,int tinta,Ponto p){
        float l=b.x<0?-1:1, x=b.x+l*.68f,y=b.y,z=b.z;
        float ritmo=t*(.074f+energia*.033f)+b.y*.26f;
        float brilho=.91f+.09f*sen(fase);
        int tipo=b.tipo;
        // Turbinas, arcos voltaicos, metal líquido e fagulhas das fornalhas.
        if(tipo<=5 || tipo==15 || tipo==17){
            if(tinta==0x423233)return;
            boolean bota=tipo==0||tipo==17;
            for(int j=0;j<3;j++){
                float a=ritmo+j*2.0944f;
                float f=ciclo(t*(tipo==1?.046f:.039f)+j/3f+b.y*.13f);
                for(int i=0;i<7;i++){
                    float u=f-i*.052f;
                    if(u<=0)break;
                    float v=1-i/7f, raio=u*(2.4f+energia*1.4f);
                    float dx=raio*(.98f+sen(a)*.66f),dy=-u*4.6f,dz=cos(a)*raio;
                    switch(tipo){
                        case 0,17 -> {dx=raio*1.5f;dy=tipo==0?u*.9f-.5f:-2.9f*sen(u*3.14f);dz+=u*(2.2f+energia*3.6f);}
                        case 1 -> {dx=u*4.6f;dy+=sen(32*u+a)*.38f;dz=cos(a)*u;}
                        case 2,3 -> {dy=u*3.6f-1.3f*sen(u*3.14f);dz-=1.8f*u;dx+=.45f*sen(a+u*5);}
                        case 4,15 -> {dy*=1.42f;dx+=u*sen(u*7+a)*.77f;dz+=.8f*u;}
                        case 5 -> {dx+=u*2;dy=-u*u*2.4f;}
                    }
                    float px=x+l*dx,py=bota?Math.min(23.1f,y+dy):y+dy,pz=z+dz;
                    float op=(1-f*f*f)*(.78f+.22f*v);
                    int c=tipo==17||tipo==15||tipo==4?(i<3?0xffbc36:0xff4916):tinta;
                    if(i==0)estrela(p,px,py,pz,.69f+.26f*energia,c,op);
                    else p.emitir(px,py,pz,.07f+.16f*v,.10f+.19f*v,cor(c,op*v));
                }
            }
            return;
        }
        // Virídia: folhas bicolores, pólen dourado e espirais de seiva.
        if(tipo<=8){
            for(int i=0;i<6;i++){
                float f=ciclo(t*.021f+i/6f+b.x*.021f),a=i*2.4f+f*4.7f;
                float px=x+l*(.65f+2.9f*f+1.15f*sen(a)),py=y+(tipo==6?1:-1)*f*4.9f,pz=z+cos(a)*1.4f;
                float r=(.23f+.23f*Math.abs(cos(a)))*sen(f*3.14159f);
                if(tipo==6){
                    p.emitir(px,py,pz,r,r*.55f,cor(0x42d755,.95f));
                    p.emitir(px-.5f*r,py+.6f*r,pz,r*.6f,r*.45f,cor(0x139367,.97f));
                    p.emitir(px+.6f*r,py-.6f*r,pz,r*.7f,r*.45f,cor(0xf9ff86,.96f));
                }else estrela(p,px,py,pz,r*1.7f,tinta,brilho);
            }
            return;
        }
        // Pelágia: bolhas com borda e reflexo deslocado.
        if(tipo==12||tipo==14){
            for(int j=0;j<4;j++){
                float f=ciclo(t*.024f+j*.25f+b.y*.4f),a=f*6.28f+j*1.9f;
                float px=x+l*(.62f+f*2.1f+sen(a)*.56f),py=y-f*4.6f,pz=z-.65f+cos(a)*.8f;
                float r=(.34f+.35f*f)*sen(f*3.14f);
                int c=cor(j%2==0?0x16c4fc:tinta,.84f*(1-f*f));
                for(int k=-1;k<=1;k+=2){
                    p.emitir(px+k*r,py,pz,r*.21f,r*.7f,c);
                    p.emitir(px,py+k*r,pz,r*.7f,r*.21f,c);
                }
                p.emitir(px,py,pz,r*.82f,r*.82f,cor(tinta,.16f));
                p.emitir(px-.56f*r,py-.58f*r,pz,r*.32f,r*.32f,cor(0xf2ffff,.93f));
            }
            return;
        }
        // Áurea, Umbra e Aster: órbitas inclinadas, prismas e constelações.
        for(int j=0;j<2;j++){
            float sinal=j==0?1:-1;
            for(int i=0;i<12;i++){
                float a=ritmo*1.55f+j*3.14159f-i*.19f, ca=cos(a),sa=sen(a);
                float u=1-i/12f,r=2.3f+.45f*energia;
                float dx=1.3f+r*ca,dy=r*sa,dz=.65f*sa;
                int c=j==0?tinta:claro(tinta);
                switch(tipo){
                    case 9 -> {dx+=1;dy=sa*ca*2.35f;dz=sa*1.35f;}
                    case 10 -> {dx=1.55f+ca*1.8f;dy=-1.1f+sa*2.35f;dz=ca;c=j==0?0xffce6b:0xa6fbff;}
                    case 11 -> {dx=.35f+ca*r*1.26f;dy=-1.12f+.72f*sa;dz=sa*r*1.26f;}
                    case 13 -> {dx=ca*r*.68f+1.6f;dy=sa*3.2f;dz=sa*1.55f;}
                    case 16 -> {dx=.95f+ca*.75f;dy=sa*2.5f;dz=ca*2.3f;c=j==0?0xff7222:0xffdb64;}
                    case 18 -> {dx=1.7f+ca*r;dy=sa*1.7f;dz=sa*1.2f;c=j==0?0xfd7bff:0x9e85ff;}
                    case 19 -> {dx=2.65f+ca*2.4f;dy=sa*.85f;dz=sa*1.7f;}
                    case 20 -> {dx=1.18f+ca*.81f;dy=sa*2.5f;dz=ca*2.5f;}
                    case 21 -> {dx=1.45f+sa;dy=-1.5f+ca*2.8f;dz=sa*1.38f;}
                    case 22 -> {float petalo=1.55f+.68f*cos(5*a);dx=1.4f+ca*petalo;dy=-1.9f+sa*petalo;dz=.27f*sa;}
                    case 23 -> {dx=1.75f+ca*4.25f;dy=sa*1.2f+ca*1.35f*sinal;dz=sa*2.1f;c=j==0?0x19deff:0xb064ff;}
                }
                float px=x+l*dx,py=y+dy,pz=z+dz;
                if(i==0)estrela(p,px,py,pz,.99f+.25f*energia,c,brilho);
                else p.emitir(px,py,pz,.12f+.19f*u,.10f+.17f*u,cor(c,brilho*(.18f+.8f*u)));
            }
        }
    }
}
