package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.itens.SabreModelo.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Corte de Íon em malha própria: qualquer empunhadura com qualquer cristal. Mesmo cálculo do Visualizador (nucleo.js). */
final class SabreNovo {
    private static final Identifier BRANCO=Identifier.fromNamespaceAndPath("galaxico","textures/jetpacks/branco.png");
    private static final float RAD=(float)Math.PI/180,VOLTA=(float)Math.PI*2,T_ENCAIXE=1.9f,T_LIGA=1.3f,T_DESLIGA=1.1f,T_RASTRO=.27f,GRAO_TAM=1.8f,GRAO_TAXA=1.6f,BOCA=7.677f;
    private static final Map<String,Identifier> SPRITES=new HashMap<>();
    private static final float[][] SEM_COR={{255,255,255},{200,200,200},{140,140,140},{90,90,90}};

    /** O que o item mostra. cristal nulo: empunhadura vazia. */
    record Par(SabreModelo punho,SabreModelo cristal){}
    /** Nulo: não é sabre, ou tem uma cor que não é de nenhum cristal, e segue no modelo do pacote. */
    static Par par(ItemStack pilha){
        if(pilha==null||pilha.isEmpty())return null;
        var punho=SabreModelo.punho(pilha.get(DataComponents.ITEM_MODEL));
        if(punho==null)return null;
        var cmd=pilha.get(DataComponents.CUSTOM_MODEL_DATA);
        Integer cor=cmd==null?null:cmd.getColor(0);
        if(cor==null)return new Par(punho,null);
        var cristal=SabreModelo.cristal(cor);
        return cristal==null?null:new Par(punho,cristal);
    }

    // ------------------------------------------------------------------ estado
    /** C continua valendo enquanto o cristal retirado sai da janela. */
    SabreModelo P,C;
    boolean serve,cristal,ligado,local;
    float enc,lig,forca,pulso=-1,clarao,carga,espera,tempo,nivelAntes,solAntes,gesto;
    int conta;
    long desenhado;
    private boolean visto;
    private float resto;
    private final float[] pano=new float[2],velPano=new float[2];
    private final Map<SabreModelo,float[]> fases=new HashMap<>();
    private final List<Grao> graos=new ArrayList<>();
    private final Random sorte=new Random(7);

    static float suave(float a,float b,float x){float t=Math.clamp((x-a)/Math.max(1e-4f,b-a),0,1);return t*t*(3-2*t);}
    private static float mis(float t,float a,float b){return a+(b-a)*t;}
    private static float ir(float a,float b,float v){return a<b?Math.min(b,a+v):Math.max(b,a-v);}

    void reiniciar(){visto=false;ligado=false;lig=forca=clarao=carga=espera=nivelAntes=0;pulso=-1;conta=0;graos.clear();rastro.clear();}

    /** nivel: 0 a 1, os estágios da lâmina vindos do servidor. gesto: força do golpe na tela. */
    void avancar(Contexto c,float nivel,float gesto,float dt){
        var par=par(c.pilha);
        serve=par!=null;
        if(!serve)return;
        P=par.punho;
        dt=Math.min(dt,.1f);
        tempo+=dt;
        local=c.dono==Minecraft.getInstance().player;
        cristal=par.cristal!=null;
        if(!visto){visto=true;enc=cristal?1:0;lig=cristal&&nivel>=1?1:0;}
        else if(cristal&&C!=null&&C!=par.cristal&&enc>0)enc=0;
        if(cristal)C=par.cristal;
        float antes=enc;
        if(cristal||lig<=0)enc=ir(enc,cristal?1:0,dt/T_ENCAIXE);
        if(local){
            if(antes<.95f&&enc>=.95f)SabreSom.tocar("encaixe",.8f);
            if(antes>=1&&enc<1)SabreSom.tocar("retira",.7f);
        }
        if(nivel>nivelAntes)ligado=true;
        if(nivel<nivelAntes||nivel<=0)ligado=false;
        nivelAntes=nivel;
        boolean alvo=ligado&&cristal;
        // O servidor abre a lâmina em 0,4 s. Aqui ela tem o próprio tempo, e um golpe no meio da subida apressa o fim.
        lig=ir(lig,alvo?1:0,alvo?dt/T_LIGA*(gesto>.1f?4:1):dt/T_DESLIGA);
        forca+=((alvo?1:0)-forca)*(1-Math.exp(-dt*(alvo?11:6)));
        if(!alvo&&forca<.004f)forca=0;
        clarao=Math.max(0,clarao-dt*3.2f);
        // A carga acompanha a subida do som. A onda sai no estouro.
        if(carga>0){carga-=dt;clarao=Math.max(clarao,.55f*(1-carga/.33f));if(carga<=0){pulso=0;clarao=1;}}
        if(pulso>=0){pulso+=dt/.75f;if(pulso>=1){pulso=-1;conta=0;}}
        if(espera>0&&pulso<0&&carga<=0){espera-=dt;if(espera<=0)conta=0;}
        if(lig<=0)conta=0;
        float sol=(gesto-solAntes)/Math.max(dt,.001f)*.22f;solAntes=gesto;this.gesto=gesto;
        float brisa=.7f*(float)Math.sin(tempo*1.7)+.4f*(float)Math.sin(tempo*2.9+1);
        for(int passos=Math.max(1,(int)Math.ceil(dt/.012f)),n=0;n<passos;n++)for(int i=0;i<2;i++){
            float d=dt/passos,f=-(pano[i]-brisa*(1+i)*1.6f)*(70-22*i)-velPano[i]*(5.2f-i)+Math.clamp(sol,-1,1)*(560+260*i);
            velPano[i]+=f*d;pano[i]=Math.clamp(pano[i]+velPano[i]*d,-62,62);
        }
        fase(P,dt);if(C!=null)fase(C,dt);
        resto+=dt;
        while(resto>=.05f){resto-=.05f;for(var g:graos)g.andar();graos.removeIf(g->g.idade>=g.vida);pedidos=Math.min(3,pedidos+1);}
        if(local&&forca>.05f)SabreSom.zumbir(this);
    }
    private int pedidos;

    /** Acerto confirmado pelo servidor. O terceiro em até sete segundos solta o pulso. */
    boolean acertar(){
        if(pulso>=0||carga>0)return false;
        conta++;espera=7;
        if(conta<3)return false;
        carga=.33f;
        return true;
    }

    private void fase(SabreModelo m,float dt){
        var f=fases.computeIfAbsent(m,k->new float[k.d.mov.length]);
        for(int i=0;i<f.length;i++){
            var v=m.d.mov[i];float k=valor(v.v);
            if("pistao".equals(v.t))f[i]+=mis(k,v.hz0,v.hz1)*dt;
            else if("gira".equals(v.t))f[i]+=mis(k,v.v0,v.v1)/360*dt;
            f[i]-=(float)Math.floor(f[i]);
        }
    }
    private float valor(String n){
        return switch(n==null?"":n){
            case "trava" -> suave(.02f,.24f,enc)*(1-suave(.78f,.97f,enc));
            case "cristal" -> enc>.97f?1:0;
            case "pulso" -> pulso<0?0:1-pulso;
            case "pano" -> 1;
            default -> forca;
        };
    }
    /** O plasma nunca recua: o comprimento é a soma de uma velocidade sempre positiva, com arrancadas e freadas de tamanhos diferentes. */
    private float comp(){
        if(lig<=0)return 0;
        if(lig>=1)return 1;
        return lig-.3f*(float)Math.sin(VOLTA*3*lig)/(VOLTA*3)-.08f*(float)Math.sin(VOLTA*5*lig)/(VOLTA*5);
    }
    private float velocidade(){return 1-.3f*(float)Math.cos(VOLTA*3*lig)-.08f*(float)Math.cos(VOLTA*5*lig);}
    /** Quanto a lâmina incha: some com ela parada e cresce nas arrancadas. */
    private float instavel(){return Math.min(1,6*lig*(1-lig))*(.3f+.38f*velocidade());}

    // ------------------------------------------------------------------ ossos e luzes
    private static Matrix4f giro(Matrix4f m,float x,float y,float z){return m.rotateZYX(z*RAD,y*RAD,x*RAD);}
    private Matrix4f encaixe(){
        var s=P.d.soquete;var c=C.d.centro;
        float f=1-suave(.16f,.74f,enc),lado=1-suave(.1f,.42f,enc),a=1-suave(0,.34f,enc),k=s.k*suave(0,.1f,enc);
        var m=new Matrix4f().translate(s.p[0]+s.vem[0]*lado,s.p[1]+s.vem[1]*f*a+s.desce*suave(.74f,.92f,enc)+(float)Math.sin(tempo*2.4)*.25f*lado,s.p[2]+s.vem[2]*f);
        return giro(m,0,s.giro+150*a,8*a).scale(k).translate(-c[0],-c[1],-c[2]);
    }
    private Matrix4f[] ossos(SabreModelo m,Matrix4f base){
        var d=m.d;var v=new float[d.ossos.length*6];var fs=fases.get(m);
        for(int k=0;k<d.mov.length;k++){
            var q=d.mov[k];int r=q.o*6;float x=valor(q.v);
            switch(q.t){
                case "abre" -> {float f=suave(q.de,q.ate,x);soma(v,r,q.r,f);soma(v,r+3,q.p,f);}
                case "pistao" -> {float f=(float)Math.sin(((fs==null?0:fs[k])+q.fase)*VOLTA)*mis(x,q.amp0,q.amp1);soma(v,r,q.r,f);soma(v,r+3,q.p,f);}
                case "gira" -> soma(v,r,q.eixo,(fs==null?0:fs[k])*360);
                case "pano" -> soma(v,r,q.r,pano[q.i]/10);
                case "treme" -> {float a=q.a*x;v[r]+=a*(float)Math.sin(tempo*71+k);v[r+2]+=a*(float)Math.sin(tempo*97+k*4.7);}
                default -> {}
            }
        }
        var s=new Matrix4f[d.ossos.length];
        for(int i=0;i<s.length;i++){
            var o=d.ossos[i];int r=i*6;
            s[i]=new Matrix4f(o.pai<0?base:s[o.pai]).translate(o.p[0]+v[r+3],o.p[1]+v[r+4],o.p[2]+v[r+5]);
            giro(s[i],v[r],v[r+1],v[r+2]).translate(-o.p[0],-o.p[1],-o.p[2]);
        }
        return s;
    }
    private static void soma(float[] v,int em,float[] a,float f){if(a!=null)for(int i=0;i<3;i++)v[em+i]+=a[i]*f;}
    private float[] brilhos(SabreModelo m){
        var b=new float[m.faces.length];
        for(int i=0;i<b.length;i++){
            var z=m.luz[i];
            if(z==null){b[i]=1;continue;}
            float on=mis(.5f+.5f*(float)Math.sin((tempo*z.hz+z.fase)*VOLTA),z.min,1);
            float x=switch(z.v==null?"":z.v){
                case "lamp" -> (conta>z.n||pulso>=0?1:(enc>.97f?1:0)*(.3f+.16f*on)+forca*.12f)+clarao;
                case "corre" -> {
                    if(enc<=.97f)yield 0;
                    float w=(tempo*.8f-z.n*.16f)%1;if(w<0)w++;
                    float g=pulso<0?0:Math.clamp(1.6f-Math.abs(pulso*1.6f-z.n*.2f)*4,0,1);
                    yield .1f+forca*(.38f+.5f*(float)Math.pow(1-w,3))+g;
                }
                case "cristal" -> enc>.97f?.34f+.2f*on+forca*.5f+clarao*.4f:0;
                case "ativo" -> on*(.88f+.12f*forca)+clarao*.3f+.1f*forca;
                default -> forca*on;
            };
            b[i]=Math.clamp(x,0,1);
        }
        return b;
    }

    // ------------------------------------------------------------------ desenho
    /** pilha em 1/16 de bloco, no espaço do modelo do pacote (centro 8, 8, 8). */
    void desenhar(PoseStack pilha,SubmitNodeCollector fila,int luz,boolean primeira,boolean registrar,float sobe,boolean tela){
        if(P==null)return;
        var P=this.P;var C=this.C;
        var cores=C==null?SEM_COR:C.d.cores;
        float k=P.d.escala;
        pilha.pushPose();
        pilha.last().pose().translate(8,BOCA+sobe,8).scale(-k,-k,k);
        pilha.last().normal().rotateZ((float)Math.PI);
        var id=new Matrix4f();
        peca(P,ossos(P,id),brilhos(P),cores[2],pilha,fila,luz);
        Matrix4f[] oc=null;
        if(enc>.01f&&C!=null){oc=ossos(C,encaixe());peca(C,oc,brilhos(C),C.d.cores[2],pilha,fila,luz);}
        var pose=new Matrix4f(pilha.last().pose());
        float comp=comp();
        if(comp>.004f){
            var olho=new Matrix4f(pose).invert().transformPosition(new Vector3f(0,0,tela?1000:0));
            float t=tempo,pu=pulso,cl=clarao,in=instavel();
            boolean escura=C!=null&&C.d.escura;
            // Com shaders, a mão sai antes da água e a luz não grava profundidade: a água do fundo cobria a lâmina.
            // O lado de trás do feixe, opaco, marca o lugar dele. As camadas de luz continuam iguais, à frente.
            if(!tela&&!Shaders.sombra()&&Shaders.ligado())
                fila.order(1).submitCustomGeometry(pilha,RenderTypes.entityCutout(BRANCO),(m,saida)->new Feixe(saida,m.pose(),P.d.lamina,cores,comp,t,pu,cl,in).fundo(olho,escura));
            // O pacote de shaders soma a luz por cima do miolo translúcido; sólido, ele continua negro.
            if(escura&&!tela&&!Shaders.sombra()&&Shaders.ligado())
                fila.order(1).submitCustomGeometry(pilha,RenderTypes.entityCutout(BRANCO),(m,saida)->new Feixe(saida,m.pose(),P.d.lamina,cores,comp,t,pu,cl,in).corpo(.86f,P.d.lamina.comp/40,0,1,3.4f,3,-9));
            fila.order(2).submitCustomGeometry(pilha,RenderTypes.eyes(BRANCO),(m,saida)->new Feixe(saida,m.pose(),P.d.lamina,cores,comp,t,pu,cl,in).tudo(olho,escura));
            // A luz só clareia o fundo. O miolo negro do Eclipse precisa cobrir, por isso vai em outra passada.
            if(escura)fila.order(3).submitCustomGeometry(pilha,RenderTypes.entityTranslucentEmissive(BRANCO),(m,saida)->new Feixe(saida,m.pose(),P.d.lamina,cores,comp,t,pu,cl,in).miolo());
        }
        if(registrar)rastro(P,cores,pose,fila,primeira,comp);
        if(registrar)particulas(P,C,ossos(P,id),oc,pose,fila,primeira,comp);
        pilha.popPose();
    }

    /** O cristal fora do punho, no centro do quadro (17 unidades viram 16 px). */
    /** Peça parada para a vitrine das bancadas. punho nulo: só o cristal. */
    static SabreNovo exposto(SabreModelo punho,SabreModelo cristal,boolean aceso){
        var s=new SabreNovo();s.P=punho;s.C=cristal;s.cristal=cristal!=null;s.enc=s.cristal?1:0;
        if(aceso&&s.cristal){s.ligado=true;s.lig=s.forca=1;}
        return s;
    }
    /** Caixa da peça como desenhar() e cristalSolto() a põem, já com a vista. Conta a lâmina acesa. */
    void medir(Matrix4f vista,Vector3f a,Vector3f b){
        var m=P!=null?P:C;var c=m.d.centro;float k=P!=null?P.d.escala:.9f;
        var pose=new Matrix4f(vista).translate(8,P!=null?BOCA:8,8).scale(-k,-k,k);
        if(P==null)pose.translate(-c[0],-c[1],-c[2]);
        var v=new Vector3f();
        if(P!=null&&lig>.5f)for(int i=0;i<2;i++){pose.transformPosition(v.set(P.d.lamina.p[0],P.d.lamina.p[1]-i*P.d.lamina.comp,P.d.lamina.p[2]));a.min(v);b.max(v);}
        var ossos=ossos(m,new Matrix4f());
        for(int i=0;i<ossos.length;i++){
            var o=pose.mul(ossos[i],new Matrix4f());var f=m.faces[i];
            for(int q=0;q<f.length;q+=SabreModelo.QUAD)for(int e=q+4;e<q+SabreModelo.QUAD;e+=5){o.transformPosition(v.set(f[e],f[e+1],f[e+2]));a.min(v);b.max(v);}
        }
    }

    void cristalSolto(PoseStack pilha,SubmitNodeCollector fila,int luz){
        float k=.9f;var c=C.d.centro;
        pilha.pushPose();
        pilha.last().pose().translate(8,8,8).scale(-k,-k,k).translate(-c[0],-c[1],-c[2]);
        pilha.last().normal().rotateZ((float)Math.PI);
        peca(C,ossos(C,new Matrix4f()),brilhos(C),C.d.cores[2],pilha,fila,luz);
        pilha.popPose();
    }

    private static void peca(SabreModelo m,Matrix4f[] ossos,float[] b,float[] tinta,PoseStack pilha,SubmitNodeCollector fila,int luz){
        fila.submitCustomGeometry(pilha,RenderTypes.entityCutout(m.textura),(p,s)->malha(m,p.pose(),s,ossos,b,tinta,luz,0));
        fila.order(1).submitCustomGeometry(pilha,RenderTypes.eyes(m.textura),(p,s)->malha(m,p.pose(),s,ossos,b,tinta,luz,1));
        boolean vidro=false;
        for(var f:m.faces)for(int q=0;q<f.length&&!vidro;q+=SabreModelo.QUAD)vidro=f[q]==2;
        if(vidro)fila.order(5).submitCustomGeometry(pilha,RenderTypes.entityTranslucent(m.textura),(p,s)->malha(m,p.pose(),s,ossos,b,tinta,luz,2));
    }
    /** passada 0: opaco. 1: só as luzes. 2: vidro. */
    private static void malha(SabreModelo modelo,Matrix4f pose,VertexConsumer saida,Matrix4f[] ossos,float[] brilho,float[] tinta,int claridade,int passada){
        var m=new Matrix4f();
        for(int i=0;i<ossos.length;i++){
            pose.mul(ossos[i],m);
            float b=brilho[i];var d=modelo.faces[i];
            for(int q=0;q<d.length;q+=SabreModelo.QUAD){
                int tipo=(int)d[q];boolean aceso=tipo==1||tipo==3;
                if((tipo==2)!=(passada==2)||passada==1&&(!aceso||b<.02f))continue;
                int cor=-1,luz=claridade;
                if(aceso){
                    float l=tipo==1?Math.min(1,.3f+.75f*b):Math.min(1,.16f+.95f*b);
                    float r=l,g=l,z=l;
                    if(tipo==3){r=l*(tinta[0]/255*.75f+.25f*b);g=l*(tinta[1]/255*.75f+.25f*b);z=l*(tinta[2]/255*.75f+.25f*b);}
                    int a=passada==1?(int)(255*b):255;
                    cor=a<<24|(int)(255*r)<<16|(int)(255*g)<<8|(int)(255*z);
                    if(passada==1||b>.35f)luz=LightCoordsUtil.FULL_BRIGHT;
                }
                float nx=d[q+1],ny=d[q+2],nz=d[q+3];
                float x=m.m00()*nx+m.m10()*ny+m.m20()*nz,y=m.m01()*nx+m.m11()*ny+m.m21()*nz,z=m.m02()*nx+m.m12()*ny+m.m22()*nz;
                float n=1/(float)Math.sqrt(x*x+y*y+z*z+1e-12f);
                for(int v=q+4;v<q+SabreModelo.QUAD;v+=5){
                    float px=d[v],py=d[v+1],pz=d[v+2];
                    saida.addVertex(m.m00()*px+m.m10()*py+m.m20()*pz+m.m30(),m.m01()*px+m.m11()*py+m.m21()*pz+m.m31(),
                        m.m02()*px+m.m12()*py+m.m22()*pz+m.m32(),cor,d[v+3],d[v+4],OverlayTexture.NO_OVERLAY,luz,x*n,y*n,z*n);
                }
            }
        }
    }

    // ------------------------------------------------------------------ lâmina
    private static int hash(int x,int y,int z){
        int h=x*374761393+y*668265263+z*1274126177;h=(h^h>>>13)*1103515245;return (h^h>>>16)&0xffff;
    }
    private static float ruido(int x,float y,int s){
        int i=(int)Math.floor(y);float k=y-i;k=k*k*(3-2*k);
        return (hash(x,i,s)*(1-k)+hash(x,i+1,s)*k)/65535;
    }
    private static float[] mis(float[] a,float[] b,float t){return new float[]{a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t};}

    private record Feixe(VertexConsumer saida,Matrix4f m,Lamina l,float[][] cores,float k,float tempo,float pulso,float clarao,float instavel){
        private static final float[] NEGRO={5,5,9},ROXO={34,32,52};
        void tudo(Vector3f olho,boolean escura){
            float comp=l.comp*k,L=l.meia;
            var a=ponto(0,0,0);var b=ponto(0,comp,0);
            var s=new Vector3f(b).sub(a).cross(new Vector3f(olho).sub(a)).normalize();
            float tr=.94f+.06f*(float)Math.sin(tempo*37)+.04f*(float)Math.sin(tempo*23)+instavel*(.12f+.16f*(float)Math.sin(tempo*29));
            for(int i=9;i>=0;i--)faixa(s,(1.15f+i*.3f)*tr,(escura?1:.35f)+i*.38f,cores[2],.075f*(float)Math.pow(1-i/10f,.8)*(1+clarao*.8f+instavel*.45f));
            float onda=pulso>=0?pulso*1.25f:-9;
            // Contorno claro da lâmina escura, por trás do miolo.
            if(escura){faixa(s,1.22f*tr,1.15f,cores[0],.5f);faixa(s,1.06f*tr,.8f,cores[0],1);}
            else{
                corpo(.6f,l.comp/40,0,1,3.4f,0,onda);
                corpo(.98f,l.comp/56,0,.36f,3,1,onda);
                corpo(1.2f,l.comp/60,.74f,.42f,2.6f,2,onda);
            }
            for(int i=0;i<8;i++){
                float g=i/8f*VOLTA+tempo*2.2f,h=L*1.05f,y=1.4f+1.5f*ruido(i,tempo*7,5);
                float x0=(float)Math.cos(g)*h,z0=(float)Math.sin(g)*h,x1=(float)Math.cos(g+.5)*h,z1=(float)Math.sin(g+.5)*h;
                quad(ponto(x0,-.3f,z0),ponto(x1,-.3f,z1),ponto(x1*.9f,y,z1*.9f),ponto(x0*.9f,y,z0*.9f),cores[1],.6f);
            }
            if(pulso>=0)for(int r=0;r<3;r++){
                float y=(pulso*1.25f-r*.09f)*l.comp;if(y<0||y>comp)continue;
                float h=L*(1.7f+pulso*1.5f-r*.25f),al=(1-pulso)*(1-r*.28f);
                int[] cx={-1,1,1,-1},cz={-1,-1,1,1};
                for(int i=0;i<4;i++){int j=(i+1)%4;quad(ponto(cx[i]*h,y-.55f,cz[i]*h),ponto(cx[j]*h,y-.55f,cz[j]*h),ponto(cx[j]*h,y+.55f,cz[j]*h),ponto(cx[i]*h,y+.55f,cz[i]*h),cores[r>0?1:0],al);}
            }
        }
        /** Só as faces do contorno que olham para longe da câmera. */
        void fundo(Vector3f olho,boolean escura){
            float comp=l.comp*k,L=l.meia*1.2f,passo=l.comp/40;int n=Math.max(2,(int)Math.ceil(comp/passo));
            float[] cor=escura?NEGRO:new float[]{cores[2][0]*.8f,cores[2][1]*.8f,cores[2][2]*.8f};
            var A=anel(L*raio(0,comp,l.meia*2.6f),0);
            for(int j=0;j<n;j++){
                float y=Math.min(comp,(j+1)*passo);
                var B=anel(L*raio(y,comp,l.meia*2.6f),y);
                var eixo=ponto(0,y-passo*.5f,0);
                for(int i=0;i<8;i++){
                    int z=(i+1)%8;
                    var fora=new Vector3f(A[i]).add(A[z]).mul(.5f).sub(eixo);fora.y=0;
                    if(fora.dot(new Vector3f(olho).sub(A[i]))>0)continue;
                    // Os dois sentidos: o descarte de faces do jogo escolhe o que olha para a câmera.
                    quad(A[i],A[z],B[z],B[i],cor,1);quad(B[i],B[z],A[z],A[i],cor,1);
                }
                A=B;
            }
        }
        void miolo(){
            float onda=pulso>=0?pulso*1.25f:-9;
            corpo(.86f,l.comp/40,0,1,3.4f,3,onda);
            corpo(1.04f,l.comp/60,.8f,.5f,7,4,onda);
        }
        /** Faixa virada para a câmera que afina junto com a ponta. w: meia largura. e: quanto passa da ponta. Os dois em meias larguras da lâmina. */
        private void faixa(Vector3f lado,float w,float e,float[] cor,float al){
            float comp=l.comp*k,L=l.meia,fim=comp+L*e,cp=L*(3.4f+e),y0=0,a=largura(0,fim,cp,w*L);
            for(int i=0;i<=9;i++){
                float y1=mis(i/9f,Math.max(0,fim-cp),fim),b=largura(y1,fim,cp,w*L);
                if(y1<=y0)continue;
                var A=ponto(0,y0,0);var B=ponto(0,y1,0);
                quad(new Vector3f(A).fma(-a,lado),new Vector3f(A).fma(a,lado),new Vector3f(B).fma(b,lado),new Vector3f(B).fma(-b,lado),cor,al);
                y0=y1;a=b;
            }
        }
        private static float largura(float y,float fim,float cp,float w){return w*(float)Math.pow(Math.clamp((fim-y)/cp,0,1),.7);}
        private Vector3f ponto(float x,float y,float z){return new Vector3f(l.p[0]+x,l.p[1]-y,l.p[2]+z);}
        private void corpo(float es,float passo,float vaz,float al,float ponta,int tom,float onda){
            float comp=l.comp*k,L=l.meia;int n=Math.max(2,(int)Math.ceil(comp/passo));
            var A=anel(es*L*raio(0,comp,L*ponta),0);
            for(int j=0;j<n;j++){
                float y=Math.min(comp,(j+1)*passo);
                var B=anel(es*L*raio(y,comp,L*ponta),y);
                for(int i=0;i<8;i++){
                    int z=(i+1)%8;float r=ruido(i,j*.55f-tempo*9,(int)(es*10));
                    if(r<vaz)continue;
                    float[] c=switch(tom){
                        case 0 -> mis(mis(cores[0],cores[1],Math.clamp(r*.7f-.12f,0,1)),new float[]{255,255,255},Math.clamp(1-Math.abs(y/l.comp-onda)*7,0,1));
                        case 3 -> mis(mis(NEGRO,ROXO,Math.clamp(r*1.3f-.45f,0,1)),cores[0],Math.clamp(1-Math.abs(y/l.comp-onda)*7,0,1));
                        case 4 -> cores[1];
                        case 1 -> mis(cores[1],cores[2],Math.clamp(.35f+r*.65f+(i%2==1?.12f:0),0,1));
                        default -> mis(cores[1],cores[2],Math.clamp((r-.7f)*3,0,1));
                    };
                    quad(A[i],A[z],B[z],B[i],c,al);
                }
                A=B;
            }
        }
        private float raio(float y,float comp,float ponta){
            float f=(comp-y)/ponta,r=f>=1?1:y>=comp?.02f:Math.max(.02f,(float)Math.pow(f,.7));
            if(instavel<=0)return r;
            // Ondas de plasma subindo pela lâmina e uma cabeça inchada empurrando a ponta.
            float cabeca=(comp-y)/(l.meia*3.2f)-.8f;
            return r*(1+instavel*(.2f*(float)Math.sin(y*.62f-tempo*27)+.13f*(float)Math.sin(y*1.45f-tempo*44)+.42f*(float)Math.exp(-cabeca*cabeca*2)));
        }
        private Vector3f[] anel(float h,float y){
            float c=h*.38f;
            return new Vector3f[]{ponto(c,y,h),ponto(-c,y,h),ponto(-h,y,c),ponto(-h,y,-c),ponto(-c,y,-h),ponto(c,y,-h),ponto(h,y,-c),ponto(h,y,c)};
        }
        private void quad(Vector3f a,Vector3f b,Vector3f c,Vector3f d,float[] rgb,float al){
            int cor=(int)(255*Math.clamp(al,0,1))<<24|(int)rgb[0]<<16|(int)rgb[1]<<8|(int)rgb[2];
            var t=new Vector3f();
            for(var p:new Vector3f[]{a,b,c,d}){m.transformPosition(p,t);saida.addVertex(t.x,t.y,t.z,cor,.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,1,0);}
        }
    }

    // ------------------------------------------------------------------ rastro
    /** Um corte da lâmina: base e ponta, e a hora. Na 1ª pessoa no espaço da câmera, fora dela no mundo. */
    private record Corte(double[] p,long hora){float tamanho(){double x=p[3]-p[0],y=p[4]-p[1],z=p[5]-p[2];return (float)Math.sqrt(x*x+y*y+z*z);}}
    private final java.util.ArrayDeque<Corte> rastro=new java.util.ArrayDeque<>();
    private boolean rastroNaMao;
    private void rastro(SabreModelo P,float[][] cores,Matrix4f pose,SubmitNodeCollector fila,boolean primeira,float comp){
        if(primeira!=rastroNaMao){rastro.clear();rastroNaMao=primeira;}
        long agora=System.nanoTime();
        while(!rastro.isEmpty()&&agora-rastro.peekFirst().hora>T_RASTRO*1e9f)rastro.pollFirst();
        var cam=primeira?net.minecraft.world.phys.Vec3.ZERO:Minecraft.getInstance().gameRenderer.mainCamera().position();
        if(gesto>.06f&&comp>.9f){
            var l=P.d.lamina;
            var a=pose.transformPosition(new Vector3f(l.p[0],l.p[1]-l.comp*.12f,l.p[2]));var b=pose.transformPosition(new Vector3f(l.p[0],l.p[1]-l.comp*.99f,l.p[2]));
            // Quadros muito próximos só atualizam o último corte, para o rastro ter sempre poucos pedaços.
            if(rastro.size()>1&&agora-rastro.peekLast().hora<5_000_000L)rastro.pollLast();
            rastro.addLast(new Corte(new double[]{a.x+cam.x,a.y+cam.y,a.z+cam.z,b.x+cam.x,b.y+cam.y,b.z+cam.z},agora));
        }
        if(rastro.size()<2||!Itens3D.efeitosLigados())return;
        var c=rastro.toArray(new Corte[0]);
        // A camada com corpo aparece também contra o céu e o chão claros, onde só a luz some.
        boolean escura=C!=null&&C.d.escura;
        fila.order(1).submitCustomGeometry(new PoseStack(),RenderTypes.entityTranslucentEmissive(BRANCO),(m,s)->fita(s,c,cam,agora,escura?new float[][]{{5,5,9},{5,5,9}}:new float[][]{cores[3],cores[2]},escura?.3f:.1f,.62f,1.4f));
        fila.order(2).submitCustomGeometry(new PoseStack(),RenderTypes.eyes(BRANCO),(m,s)->fita(s,c,cam,agora,new float[][]{escura?cores[0]:cores[3],escura?cores[0]:cores[2]},escura?0:.05f,escura?.95f:.6f,escura?14:1.4f));
    }
    private static void fita(VertexConsumer s,Corte[] c,net.minecraft.world.phys.Vec3 cam,long agora,float[][] cores,float base,float ponta,float curva){
            float[] antes=null;float alAntes=0;
            for(int i=0;i+1<c.length;i++)for(int n=i==0?0:1;n<=6;n++){
                float t=n/6f,al=Math.clamp(1-(agora-c[i].hora-(c[i+1].hora-c[i].hora)*t)/(T_RASTRO*1e9f),0,1);
                var q=new float[6];
                for(int k=0;k<6;k++){
                    double p0=c[Math.max(0,i-1)].p[k],p1=c[i].p[k],p2=c[i+1].p[k],p3=c[Math.min(c.length-1,i+2)].p[k];
                    q[k]=(float)(.5*(2*p1+(p2-p0)*t+(2*p0-5*p1+4*p2-p3)*t*t+(3*p1-p0-3*p2+p3)*t*t*t)-(k%3==0?cam.x:k%3==1?cam.y:cam.z));
                }
                // A curva encurta a lâmina entre dois quadros distantes. Devolver o comprimento faz a ponta andar em arco mesmo com poucos quadros.
                float vx=q[3]-q[0],vy=q[4]-q[1],vz=q[5]-q[2],k=mis(t,c[i].tamanho(),c[i+1].tamanho())/Math.max(1e-4f,(float)Math.sqrt(vx*vx+vy*vy+vz*vz));
                q[3]=q[0]+vx*k;q[4]=q[1]+vy*k;q[5]=q[2]+vz*k;
                if(antes!=null)for(int j=0;j<8;j++)pedaco(s,antes,q,(float)Math.pow(alAntes,1.4),(float)Math.pow(al,1.4),j/8f,(j+1)/8f,cores,base,ponta,curva);
                antes=q;alAntes=al;
            }
    }
    private static void pedaco(VertexConsumer s,float[] a,float[] b,float alA,float alB,float u,float w,float[][] cores,float base,float ponta,float curva){
        float[][] v={em(a,u),em(b,u),em(b,w),em(a,w)};
        var A=new Vector3f(v[0]);var n=new Vector3f(v[2]).sub(A).cross(new Vector3f(v[3]).sub(new Vector3f(v[1])));
        boolean vira=n.dot(A)>0;
        for(int i=0;i<4;i++){
            int k=vira?3-i:i;float y=k<2?u:w,al=(k==0||k==3?alA:alB)*(base+ponta*(float)Math.pow(y,curva));
            var c=mis(cores[0],cores[1],Math.min(1,y*1.3f));
            s.addVertex(v[k][0],v[k][1],v[k][2],(int)(255*al)<<24|(int)c[0]<<16|(int)c[1]<<8|(int)c[2],.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,1,0);
        }
    }
    private static float[] em(float[] q,float t){return new float[]{q[0]+(q[3]-q[0])*t,q[1]+(q[4]-q[1])*t,q[2]+(q[5]-q[2])*t};}

    // ------------------------------------------------------------------ partículas
    /** Vivem sempre no mundo: quem anda ou vira deixa as partículas para trás, também na 1ª pessoa. */
    private static final class Grao{
        final Unica u;final float[][] cores;double x,y,z,cx,cy,cz;float vx,vy,vz,k,r,escala,roll,gira,faseG;int idade,vida,q0;
        Grao(Unica u,float[][] cores){this.u=u;this.cores=cores;}
        void andar(){
            idade++;vy-=u.gravidade*k;cx+=vx;cy+=vy;cz+=vz;vx*=u.atrito;vy*=u.atrito;vz*=u.atrito;roll+=gira;
            cx+=Math.cos(idade*.3+faseG)*u.balanco*k;x=cx;y=cy;z=cz;
            if(u.orbita!=null){double a=faseG+idade*u.orbita.vel,q=Math.min(1,idade/6f)*r;x+=Math.cos(a)*q;z+=Math.sin(a)*q;}
        }
    }
    private void particulas(SabreModelo P,SabreModelo C,Matrix4f[] op,Matrix4f[] oc,Matrix4f pose,SubmitNodeCollector fila,boolean primeira,float comp){
        var camera=Minecraft.getInstance().gameRenderer.mainCamera();var cam=camera.position();
        // A mão já vem nos eixos do mundo, com centro na câmera, mas com campo de visão fixo de 70°. "mundo" ajusta a largura e a altura da vista ao campo do cenário e "tela" desfaz.
        var mundo=new Matrix4f();
        if(primeira){float f=(float)(Math.tan(Math.toRadians(Math.clamp(camera.getFov(),5,150))/2)/Math.tan(Math.toRadians(35)));mundo.rotation(camera.rotation()).scale(f,f,1).rotate(new org.joml.Quaternionf(camera.rotation()).conjugate());}
        var frente=camera.rotation().transform(new Vector3f(0,0,-1));
        var tela=new Matrix4f(mundo).invert();
        var solto=new Matrix4f(mundo).mul(pose);
        float k0=pose.transformDirection(new Vector3f(1,0,0)).length();
        for(;pedidos>0;pedidos--){
            solta(P,op,solto,cam,comp,k0);
            if(oc!=null&&enc>.2f)solta(C,oc,solto,cam,comp,k0);
        }
        if(graos.isEmpty()||!Itens3D.efeitosLigados())return;
        var por=new HashMap<Identifier,List<float[]>>();
        float parte=Math.clamp(resto/.05f,0,1);
        for(var g:graos){
            var u=g.u;float k=Math.clamp((g.idade+parte)/g.vida,0,1),perto=1;
            var em=tela.transformPosition(new Vector3f((float)(g.x+g.vx*parte-cam.x),(float)(g.y+g.vy*parte-cam.y),(float)(g.z+g.vz*parte-cam.z)));
            if(primeira){
                // Some antes de encostar no olho, senão vira uma mancha na tela.
                if(em.dot(frente)<.08f)continue;
                perto=Math.clamp((em.length()-.18f)/.22f,0,1);if(perto<=0)continue;
            }
            int quadro=u.sorteia?g.q0:Math.min(u.quadros-1,(int)(k*u.quadros));
            float t=mis(k,u.tam[0],u.tam.length>1?u.tam[1]:u.tam[0])*GRAO_TAM*g.escala*(u.pisca>0?.6f+.4f*Math.abs((float)Math.sin(g.idade*u.pisca+g.faseG)):1);
            float al=Math.min(1,k*8+.25f)*Math.min(1,(1-k)*2.2f)*u.alfa*perto;
            float q=Math.min(k,.999f)*(g.cores.length-1);int i=(int)q;
            var c=mis(g.cores[i],g.cores[Math.min(i+1,g.cores.length-1)],q-i);
            por.computeIfAbsent(SPRITES.computeIfAbsent(u.nome+"_"+quadro,n->Identifier.fromNamespaceAndPath("galaxico_sabres","textures/particulas/"+n+".png")),n->new ArrayList<>())
                .add(new float[]{em.x,em.y,em.z,t,g.roll,c[0],c[1],c[2],al});
        }
        // Duas camadas: a primeira dá corpo contra o céu e o chão claros, a segunda acende.
        por.forEach((sprite,l)->{
            fila.order(4).submitCustomGeometry(new PoseStack(),RenderTypes.entityTranslucentEmissive(sprite),(m,s)->graosEm(s,l));
            fila.order(5).submitCustomGeometry(new PoseStack(),RenderTypes.eyes(sprite),(m,s)->graosEm(s,l));
        });
    }
    private static void graosEm(VertexConsumer s,List<float[]> l){
        for(var g:l){
            var f=new Vector3f(g[0],g[1],g[2]).normalize();
            var r=new Vector3f(f).cross(0,1,0).normalize();var u=new Vector3f(r).cross(f);
            float co=(float)Math.cos(g[4])*g[3],si=(float)Math.sin(g[4])*g[3];
            int cor=(int)(255*Math.min(1,g[8]))<<24|(int)g[5]<<16|(int)g[6]<<8|(int)g[7];
            for(int v=0;v<4;v++){
                float a=v==0||v==3?-1:1,b=v<2?-1:1,x=a*co-b*si,y=a*si+b*co;
                s.addVertex(g[0]+r.x*x+u.x*y,g[1]+r.y*x+u.y*y,g[2]+r.z*x+u.z*y,cor,v==0||v==3?0:1,v<2?1:0,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,1,0);
            }
        }
    }
    private void solta(SabreModelo m,Matrix4f[] ossos,Matrix4f pose,net.minecraft.world.phys.Vec3 cam,float comp,float k0){
        for(int i=0;i<m.emissor.length&&graos.size()<140;i++){
            var u=m.d.unicas[i];var e=m.emissor[i];
            if(e==null)continue;
            float x=switch(u.quando==null?"":u.quando){
                case "ligado" -> forca;
                case "sempre" -> 1;
                case "golpe" -> gesto>.5f&&comp>.9f?1:0;
                case "pulso" -> pulso>=0&&pulso<.5f?1:0;
                case "encaixe" -> enc>.86f&&enc<.99f?1:0;
                default -> Math.max(.3f,forca);
            },q=u.taxa*GRAO_TAXA*x;
            if(x<=.02f)continue;
            int n=(int)q+(sorte.nextFloat()<q%1?1:0);
            for(;n>0;n--){
                var t=new Matrix4f(pose).mul(ossos[e.o]);
                float k=k0*ossos[e.o].transformDirection(new Vector3f(1,0,0)).length(),f=e.ate==null?0:sorte.nextFloat()*("lamina".equals(e.nome)?comp:1);
                var p=new Vector3f(e.p[0],e.p[1],e.p[2]);
                if(e.ate!=null)p.lerp(new Vector3f(e.ate[0],e.ate[1],e.ate[2]),f);
                t.transformPosition(p);
                var d=t.transformDirection(new Vector3f(e.dir[0],e.dir[1],e.dir[2]));
                var g=new Grao(u,u.cristal&&C!=null?C.d.cores:u.cores);
                g.x=g.cx=cam.x+p.x+s()*e.raio*k;g.y=g.cy=cam.y+p.y+s()*e.raio*k;g.z=g.cz=cam.z+p.z+s()*e.raio*k;g.k=k;
                if(u.orbita!=null)g.r=u.orbita.raio*(.8f+.4f*sorte.nextFloat())*k;
                g.vx=d.x*u.sopro+s()*u.leque*k;g.vy=d.y*u.sopro+s()*u.leque*k;g.vz=d.z*u.sopro+s()*u.leque*k;
                g.escala=(.8f+.4f*sorte.nextFloat())*k;g.faseG=sorte.nextFloat()*6.28f;g.roll=u.reto?0:g.faseG;
                g.gira=u.gira*(sorte.nextBoolean()?1:-1);g.vida=Math.round(mis(sorte.nextFloat(),u.vida[0],u.vida[1]));g.q0=sorte.nextInt(u.quadros);
                graos.add(g);
            }
        }
    }
    private float s(){return sorte.nextFloat()*2-1;}
}
