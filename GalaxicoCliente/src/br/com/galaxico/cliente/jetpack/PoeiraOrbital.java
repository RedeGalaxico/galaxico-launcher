package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Grãos locais, fixos em uma malha no espaço. A exposição de cada traço depende da
 * distância de voo medida no servidor. Girar a cabeça não cria velocidade. */
final class PoeiraOrbital {
    private static final Identifier ESPACO = Identifier.fromNamespaceAndPath("galaxico","espaco_vazio");
    private static final float PASSO=4.8f;
    private static final int ALCANCE=6;
    private static final int[] PALETA={0x9bd4ff,0x9beaff,0xdbf0ff,0xf1fbff,0x8bb5ef,0xbbfafa,0xd9d6ff,0xffd7a8};
    private static final float[] GRAOS = new float[16*16*16*4];
    static {
        var rand=new java.util.SplittableRandom(0x6f7262697461L);
        for(int i=0;i<GRAOS.length;i++)GRAOS[i]=(float)rand.nextDouble();
    }
    private static float suave(float x){
        x=Math.clamp(x,0f,1f);
        return x*x*(3-2*x);
    }

    static void desenhar(LevelRenderContext ctx,double dx,double dy,double dz){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || !mc.level.getBiome(mc.player.blockPosition()).is(ESPACO))return;
        double passo=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(br.com.galaxico.atmosferas.Orbita.velocidadeCruzeiro()>=0)return;
        if(!(passo>.12 && passo<7))return;
        float k=suave(((float)passo-.12f)/1.96f);
        var cam=ctx.levelState().cameraRenderState.pos;
        var frente=new Vector3f(mc.gameRenderer.mainCamera().forwardVector());
        float escala=(.20f+.91f*k);
        float vx=(float)dx*escala,vy=(float)dy*escala,vz=(float)dz*escala;
        // Desenhar antes do vidro (ordem 2), que grava a profundidade da cabine.
        ctx.submitNodeCollector().order(1).submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucent(AgulhaCliente.WHITE),(pose,out)->{
            Matrix4f m=pose.pose();
            float ox=(float)(Math.floor(cam.x/PASSO)*PASSO-cam.x);
            float oy=(float)(Math.floor(cam.y/PASSO)*PASSO-cam.y);
            float oz=(float)(Math.floor(cam.z/PASSO)*PASSO-cam.z);
            int ix=(int)Math.floor(cam.x/PASSO),iy=(int)Math.floor(cam.y/PASSO),iz=(int)Math.floor(cam.z/PASSO);
            var a=new Vector3f();var b=new Vector3f();var n=new Vector3f();var ponto=new Vector3f();
            for(int i=-ALCANCE;i<=ALCANCE;i++)for(int j=-ALCANCE;j<=ALCANCE;j++)for(int l=-ALCANCE;l<=ALCANCE;l++){
                int index=(((ix+i)&15)<<10)|(((iy+j)&15)<<6)|(((iz+l)&15)<<2);
                float r=GRAOS[index+3];
                float x=ox+PASSO*(i+GRAOS[index]),y=oy+PASSO*(j+GRAOS[index+1]),z=oz+PASSO*(l+GRAOS[index+2]);
                float d2=x*x+y*y+z*z;
                if(d2<14 || d2>27*27)continue;
                float f=frente.x*x+frente.y*y+frente.z*z;
                if(f<1 || f*f<d2*.095f)continue;
                float d=(float)Math.sqrt(d2);
                float borda=1-f*f/d2;
                float alfa=suave((d-3.8f)/3.5f)*suave((27-d)/8)*suave(borda/.16f)
                    *suave((k-.42f*r)/.55f)*(.23f+.57f*r);
                if(alfa<.025f)continue;
                // Vetor de voo em coordenadas do mundo. A cauda aponta para a posição anterior
                // do grão na imagem. A câmera do piloto pode olhar em qualquer direção.
                float h=.52f+.80f*r;
                m.transformPosition(a.set(x,y,z));
                m.transformPosition(b.set(x+h*vx,y+h*vy,z+h*vz));
                n.set(b).sub(a).cross(a);
                if(n.lengthSquared()<1e-8f)continue;
                n.normalize((.018f+.026f*r)*(.78f+.28f*k));
                int cor=PALETA[(int)(GRAOS[index+1]*7.999f)];
                faixa(out,a,b,n,ponto,cor,alfa);
                n.mul(2.8f);
                faixa(out,a,b,n,ponto,cor,alfa*.13f);
            }
        });
    }
    private static void faixa(VertexConsumer out,Vector3f a,Vector3f b,Vector3f n,Vector3f p,int cor,float alpha){
        int ponta=(Math.clamp((int)(255*alpha),0,255)<<24)|cor;
        vertice(out,p.set(a).add(n),ponta);
        vertice(out,p.set(a).sub(n),ponta);
        vertice(out,p.set(b).fma(-.20f,n),cor);
        vertice(out,p.set(b).fma(.20f,n),cor);
    }
    private static void vertice(VertexConsumer out,Vector3f p,int cor){
        out.addVertex(p.x,p.y,p.z,cor,.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,.92f,.392f);
    }
}