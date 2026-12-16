package br.com.galaxico.cliente.jetpack;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

/** Telemetria no referencial do casco. Não depende da orientação da câmera. */
public final class Instrumentos {
    static final int BRANCO=0xffe6fcff, OURO=0xffffc256, CIANO=0xff51efff,
        AZUL=0xff18649e, TERRA=0xff93502d, FUNDO=0xff041420, MOLDURA=0xff264858;
    static final String[] CARDINAL={"N","NE","L","SE","S","SO","O","NO"};
    public record Leitura(int kmh, boolean re, float rumo, float altura, float direita, float cima) {
        int graus(){return Math.floorMod(Math.round(rumo),360);}
        String ponto(){return CARDINAL[Math.round(rumo/45)&7];}
        int pitch(){return (int)Math.round(Math.toDegrees(Math.asin(Math.clamp(altura,-1,1))));}
    }
    static Leitura ler(Quaternionf q, int fase, double horizontal, float subida, float motor, float ultimo) {
        Vector3f frente=q.transform(new Vector3f(0,0,-1));
        // Vertical exata não tem azimute, então conservar o último rumo válido.
        double rumo=Math.hypot(frente.x,frente.z)<.0001?ultimo:
                (360+Math.toDegrees(Math.atan2(frente.x,-frente.z)))%360;
        double virtual=br.com.galaxico.atmosferas.Orbita.velocidadeCruzeiro();
        int kmh=fase==0?0:(int)Math.round(3.6*(virtual>=0?virtual:Math.hypot(horizontal,subida)));
        return new Leitura(kmh,kmh>0&&motor<-.05f,(float)rumo,frente.y,
                q.transform(new Vector3f(1,0,0)).y,q.transform(new Vector3f(0,1,0)).y);
    }
    static Leitura local(){
        var p=Minecraft.getInstance().player;
        if(p==null||!p.isPassenger()||p.isSpectator())return null;
        var a=AgulhaCliente.find(p.getId());
        if(a!=null)return a.instrumentos;
        var v=VagaLumeCliente.find(p.getId());
        return v==null?null:v.instrumentos;
    }

    // Mesmos instrumentos na malha 3D e no HUD. Espaço lógico de 100 x 64.
    static abstract class Tela {
        abstract void bloco(float x,float y,float w,float h,int cor);
        void camada(int z){}
        private static final String DIGITOS="0123456789NLESOKMH/+-°R";
        private static final int[][] FONTE={
            {14,17,17,17,17,17,14},{4,12,4,4,4,4,14},{14,17,1,2,4,8,31},
            {30,1,1,14,1,1,30},{2,6,10,18,31,2,2},{31,16,16,30,1,1,30},
            {14,16,16,30,17,17,14},{31,1,2,4,8,8,8},{14,17,17,14,17,17,14},
            {14,17,17,15,1,1,14},{17,25,25,21,19,19,17},{16,16,16,16,16,16,31},
            {31,16,16,30,16,16,31},{15,16,16,14,1,1,30},{14,17,17,17,17,17,14},
            {17,18,20,24,20,18,17},{17,27,21,21,17,17,17},{17,17,17,31,17,17,17},
            {1,1,2,4,8,16,16},{0,4,4,31,4,4,0},{0,0,0,31,0,0,0},
            {6,9,9,6,0,0,0},{30,17,17,30,20,18,17}
        };
        void texto(String s,float cx,float y,float tam,int cor){
            float left=cx-(6*s.length()-1)*tam/2;
            for(int i=0;i<s.length();i++){
                int d=DIGITOS.indexOf(s.charAt(i));if(d<0)continue;
                for(int j=0;j<7;j++){
                    int mask=FONTE[d][j];
                    for(int x=0;x<5;){
                        if((mask&(16>>x))==0){x++;continue;}
                        int x0=x++;
                        while(x<5&&(mask&(16>>x))!=0)x++;
                        bloco(left+(6*i+x0)*tam,y+j*tam,(x-x0)*tam,tam,cor);
                    }
                }
            }
        }
        void painel(Leitura d,int coluna) {
            camada(0);bloco(0,0,100,64,FUNDO);
            if(coluna==1){horizonte(d);return;}
            camada(1);bloco(0,0,100,1.5f,MOLDURA);bloco(0,62,100,2,MOLDURA);
            if(coluna==0)velocidade(d);else bussola(d);
        }
        void velocidade(Leitura d) {
            int c=d.re?0xffff8b68:OURO;
            texto(d.re?"R KM/H":"KM/H",50,5,1.55f,c);
            texto(Integer.toString(d.kmh),50,d.kmh>=10000?23:20,d.kmh>=10000?2.95f:d.kmh>=1000?3.56f:4.15f,BRANCO);
            int segmentos=ReguaOrbital.segmentos(d.kmh,System.nanoTime());
            for(int i=0;i<18;i++){
                float h=i%3==0?8:5;
                bloco(6+i*5,59-h,3.6f,h,i<segmentos?c:MOLDURA);
            }
        }
        void bussola(Leitura d) {
            int n=d.graus();
            String s=(n<10?"00":n<100?"0":"")+n;
            texto(s,46,18,3.85f,BRANCO);
            texto("°",85,18,2.6f,CIANO);
            texto(d.ponto(),50,4,1.55f,CIANO);
            for(int i=-5;i<=5;i++){
                int base=(int)(d.rumo/10)+i;
                float x=50+(base*10-d.rumo)*1.05f;
                if(x<3||x>96)continue;
                bloco(x,50,1.55f,base%3==0?9:5,base%9==0?OURO:CIANO);
            }
            camada(2);bloco(45,46,10,2,OURO);bloco(48.6f,48,2.8f,11,OURO);
        }
        void horizonte(Leitura d){
            // Céu onde a direção projetada tem componente vertical positiva.
            // A base local preserva a rolagem e a passagem pela vertical.
            float nx=d.direita, ny=-d.cima, z=d.altura;
            final float foco=55;
            camada(1);
            // Cortar pelo eixo dominante evita divisões instáveis.
            if(Math.abs(ny)>=Math.abs(nx)){
                for(int x=0;x<100;x++){
                    float corte=Math.abs(ny)<.0001f?(z>=0?64:0):
                        Math.clamp(32-((x-49.5f)*nx+foco*z)/ny,0,64);
                    boolean alto=ny<=0||Math.abs(ny)<.0001f;
                    if(corte>0)bloco(x,0,1,corte,alto?AZUL:TERRA);
                    if(corte<64)bloco(x,corte,1,64-corte,alto?TERRA:AZUL);
                }
            }else{
                for(int y=0;y<64;y++){
                    float corte=Math.clamp(50-((y-31.5f)*ny+foco*z)/nx,0,100);
                    if(corte>0)bloco(0,y,corte,1,nx<0?AZUL:TERRA);
                    if(corte<100)bloco(corte,y,100-corte,1,nx<0?TERRA:AZUL);
                }
            }
            camada(2);
            float modulo=(float)Math.hypot(nx,ny);
            if(modulo>.0001f){
                nx/=modulo;ny/=modulo;
                float altura=(float)Math.toDegrees(Math.atan2(z,modulo));
                for(int marca=-80;marca<=80;marca+=10){
                    float dif=marca-altura;if(Math.abs(dif)>48)continue;
                    float desloc=foco*(float)Math.tan(Math.toRadians(dif));
                    int tamanho=marca==0?62:marca%20==0?13:7;
                    float peso=marca==0?1.85f:1.25f;
                    for(int i=-tamanho;i<=tamanho;i++){
                        if(marca!=0&&(Math.abs(i)<3||marca<0&&Math.abs(i)%5==0))continue;
                        float x=50+nx*desloc-ny*i,y=32+ny*desloc+nx*i;
                        if(x>=1&&x<=99&&y>=1&&y<=63)
                            bloco(x-peso/2,y-peso/2,peso,peso,marca==0?BRANCO:0xffc2e0e7);
                    }
                }
                // Triângulo branco aponta para o céu inclusive com o casco invertido.
                float r=Math.min(40/Math.max(.01f,Math.abs(nx)),25/Math.max(.01f,Math.abs(ny)));
                for(int j=0;j<5;j++)for(int i=-j;i<=j;i++)
                    bloco(49+nx*(r-j)-ny*i,31+ny*(r-j)+nx*i,1.8f,1.8f,BRANCO);
            }
            camada(3);
            for(int i=0;i<2;i++){
                int c=i==0?FUNDO:0xffffdd59;float b=i==0?1.4f:0;
                camada(3+i);
                for(int x:new int[]{12,63})bloco(x-b,30-b,25+2*b,3+2*b,c);
                for(int x:new int[]{34,63})bloco(x-b,31-b,3+2*b,7+2*b,c);
                bloco(48-b,30-b,4+2*b,4+2*b,c);
            }
            int p=d.pitch();
            camada(5);bloco(31,49,38,14,FUNDO);
            camada(6);texto((p>0?"+":"")+p+"°",50,51,1.43f,BRANCO);
        }
    }
    static final class Superficie extends Tela {
        final Matrix4f m;
        final VertexConsumer out;
        final float nx,ny,nz;
        float z;
        Superficie(Matrix4f matriz, VertexConsumer vertices,float largura,float altura){
            m=matriz.translate(-largura*.5f,altura*.5f,0).scale(largura/100,-altura/64,1);
            out=vertices;
            // Luz própria, independente da atitude do casco.
            nx=0;ny=1;nz=0;
        }
        @Override void camada(int i){z=i*.0028f;}
        void vert(float x,float y,int c){
            out.addVertex(m.m00()*x+m.m10()*y+m.m20()*z+m.m30(),m.m01()*x+m.m11()*y+m.m21()*z+m.m31(),
                m.m02()*x+m.m12()*y+m.m22()*z+m.m32(),c,.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,nx,ny,nz);
        }
        @Override void bloco(float x,float y,float w,float h,int cor){
            vert(x,y,cor);vert(x,y+h,cor);vert(x+w,y+h,cor);vert(x+w,y,cor);
        }
    }
    // Ajustes locais da malha da cabine. Manetes animados, banco e câmera conservam
    // seus pivôs. Fazer a transformação no carregamento evita custo por quadro.
    static void ajustar(int id,float[][][] skin) {
        for(float[][] pass:skin){
            float[] a=pass[2];
            for(int j=0;j<a.length;j+=24){
                boolean mover=true;
                float sinal=Math.signum(a[j+4]);
                for(int t=j+4;t<j+24;t+=5){
                    float x=a[t],y=a[t+1],z=a[t+2];
                    if(id<=2){
                        mover &= Math.abs(x)<2.34f&&y>10.46f&&y<14.08f&&z> -13.84f&&z< -10.30f
                            && !(id==1&&Math.abs(x)<1.4f&&z< -13.55f);
                    }else if(id==3){
                        mover &= Math.abs(x)<3.10f&&y>10.45f&&y<15.76f&&z> -12.41f&&z< -10.51f;
                    }else{
                        float dx=x-sinal*3.546f,dz=z+14.511f;
                        mover &= Math.abs(.573576f*dx-sinal*.819152f*dz)<2.04f
                                &&Math.abs(.819152f*sinal*dx+.573576f*dz)<.61f&&Math.abs(y-15.427f)<1.27f;
                    }
                }
                if(!mover)continue;
                for(int t=j+4;t<j+24;t+=5){
                    if(id<=3){
                        float ancora=id==3?11.95f:id==2?10.70f:11.1f;
                        a[t+1]=ancora+(a[t+1]-ancora)*(id==3?.68f:id==2?.42f:.40f);
                    }else{
                        float dx=a[t]-sinal*3.546f,dz=a[t+2]+14.511f;
                        float lx=(.573576f*dx-sinal*.819152f*dz)*.775f;
                        float lz=.819152f*sinal*dx+.573576f*dz;
                        a[t]=sinal*3.22f+.965926f*lx+sinal*.258819f*lz;
                        a[t+2]=-14.511f-sinal*.258819f*lx+.965926f*lz;
                    }
                }
                if(id==4){
                    float x=a[j],z=a[j+2];
                    a[j]=.766044f*x-sinal*.642788f*z;
                    a[j+2]=sinal*.642788f*x+.766044f*z;
                }
            }
        }
    }
    // O conjunto de visores da Vaga-Lume é o mesmo nas oito cabines.
    // Aplique a mesma transformação às caixas, às molduras e às leituras.
    static void encaixarVaga(float[][][] skin){
        for(float[][] pass:skin){
            float[] a=pass[16];
            for(int j=0;j<a.length;j+=24){
                boolean tela=true;
                for(int t=j+4;t<j+24;t+=5){
                    float x=a[t],y=a[t+1],z=a[t+2];
                    tela &= Math.abs(x)<6.60f&&y>15.55f&&y<18.26f&&z> -30.49f&&z< -28.4f;
                }
                if(!tela)continue;
                for(int t=j+4;t<j+24;t+=5){
                    a[t]*=.61f;
                    a[t+1]=17.76f+(a[t+1]-17.10f)*.78f;
                    a[t+2]+=.055f;
                }
            }
        }
    }
    static void desenhar(LevelRenderContext ctx,Matrix4f raiz,Leitura d,boolean vaga,int id,int lado){
        ctx.submitNodeCollector().order(2).submitCustomGeometry(ctx.poseStack(),RenderTypes.entityCutout(AgulhaCliente.WHITE),(pose,out)->{
            Matrix4f base=pose.pose().mul(raiz,new Matrix4f());
            for(int k=0;k<3;k++){
                int s=k-1;
                Matrix4f m=new Matrix4f(base);
                float w,h;
                if(vaga&&lado!=0){
                    m.translate(lado*4.18f+s*1.64f,17.48f,-20.45f).rotateX(-.18f);w=1.56f;h=1.11f;
                    // Repetidor dos bancos laterais preso ao console.
                    var dock=new Superficie(new Matrix4f(m).translate(0,0,-.05f),out,1.66f,1.26f);
                    if(s==lado){
                        dock.bloco(35,50,30,110,0xff26222a);
                        dock.camada(1);
                        dock.bloco(39,55,4,102,0xff4c4c56);
                    }
                    dock.camada(2);dock.bloco(0,0,100,64,0xff252532);
                    dock.camada(3);dock.bloco(1,1,98,1,MOLDURA);
                    dock.bloco(2,62,12,1,CIANO);dock.bloco(86,62,12,1,CIANO);
                }else if(vaga){
                    m.translate(0,17.76f,.055f).scale(.61f,.78f,1)
                        .translate(s*4.43f,0,-29.06f).rotateX((float)Math.toRadians(-20)).translate(0,0,.241f);
                    w=3.66f;h=1.79f;
                }else if(id==4){
                    if(s==0){m.translate(0,13.38f,-11.86f);w=3.51f;h=2.18f;}
                    else{
                        m.translate(s*3.06f,15.57f,-14.511f).rotateY((float)Math.toRadians(s*15)).translate(0,0,.62f);
                        w=2.70f;h=1.77f;
                    }
                }else if(id==3){
                    m.translate(s*2.21f,14.66f,-15.34f);w=s==0?2.30f:2.02f;h=1.66f;
                }else if(id==2){
                    m.translate(s*2.64f,13.04f,-13.63f);w=s==0?2.74f:2.47f;h=1.89f;
                }else if(id==1&&s==0){
                    m.translate(0,13.46f,-13.56f);w=2.45f;h=2.27f;
                }else{
                    m.translate(s*2.78f,12.98f,-13.95f);w=2.24f;h=1.68f;
                }
                if(!vaga&&(id==3||id==4&&s==0||id==1&&s==0)){
                    int tom=id==3?0xffab69f0:id==4?0xff399dea:0xff23d2d4;
                    var aro=new Superficie(new Matrix4f(m).translate(0,0,-.018f),out,w+.13f,h+.16f);
                    aro.bloco(0,0,100,64,0xff131929);
                    aro.camada(1);
                    for(int i:new int[]{0,88}){
                        aro.bloco(i,0,12,1.5f,tom);aro.bloco(i,62.5f,12,1.5f,tom);
                    }
                }
                new Superficie(m,out,w,h).painel(d,k);
            }
        });
    }
}

