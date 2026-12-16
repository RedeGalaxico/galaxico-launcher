package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.atmosferas.Fluxo;
import br.com.galaxico.atmosferas.Orbita;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Duas profundidades de poeira persistente, desenhadas uma vez por quadro antes do vidro. */
public final class RastrosOrbitais {
    private static final int[] CORES={0x96d4ff,0x9beaff,0xdbf0ff,0xe8f8ff,0x91c4ff,0xbbfafa,0xc9cfff,0xffdcb4};
    private static final float[] GRAOS=new float[32*32*32*4];
    static {
        var sorteio=new java.util.SplittableRandom(0x6f7262697461L);
        for(int i=0;i<GRAOS.length;i++)GRAOS[i]=sorteio.nextFloat();
    }
    public static void iniciar(){LevelRenderEvents.COLLECT_SUBMITS.register(RastrosOrbitais::desenhar);}
    private static float suave(float x){
        x=Math.clamp(x,0f,1f);
        return x*x*(3-2*x);
    }
    private static void desenhar(LevelRenderContext ctx){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||!Orbita.espaco(mc.level.dimension().identifier()))return;
        var q=Fluxo.quadro(System.nanoTime());
        if(q==null)return;
        var frente=new Vector3f(mc.gameRenderer.mainCamera().forwardVector());
        var olho=ctx.levelState().cameraRenderState.pos.subtract(
            mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
        ctx.submitNodeCollector().order(1).submitCustomGeometry(ctx.poseStack(),RenderTypes.entityTranslucent(AgulhaCliente.WHITE),(pose,out)->{
            Matrix4f m=pose.pose();
            camada(q,m,frente,out,olho,false);
            camada(q,m,frente,out,olho,true);
        });
    }
    private static void camada(Fluxo.Quadro q,Matrix4f m,Vector3f frente,VertexConsumer out,net.minecraft.world.phys.Vec3 olho,boolean perto){
        // Uma translação para as duas malhas. A diferença aparente vem da profundidade.
        float passo=perto?4.15f:27f;
        double px=(q.x()+olho.x)/passo,py=(q.y()+olho.y)/passo,pz=(q.z()+olho.z)/passo;
        int ix=(int)Math.floor(px),iy=(int)Math.floor(py),iz=(int)Math.floor(pz);
        float ox=(float)(ix-px),oy=(float)(iy-py),oz=(float)(iz-pz);
        float k=(float)q.intensidade(),raio=5*passo;
        float v=(float)Math.sqrt(q.vx()*q.vx()+q.vy()*q.vy()+q.vz()*q.vz());
        float tempo=(perto?.053f:.038f)/(1+v*.0011f);
        float vx=(float)(q.vx()*tempo),vy=(float)(q.vy()*tempo),vz=(float)(q.vz()*tempo);
        var a=new Vector3f();var b=new Vector3f();var n=new Vector3f();var p=new Vector3f();var c=new Vector3f();
        for(int i=-5;i<=5;i++)for(int j=-5;j<=5;j++)for(int l=-5;l<=5;l++){
            int u=(((ix+i+(perto?0:13))&31)<<12)|(((iy+j)&31)<<7)|(((iz+l)&31)<<2);
            float x=passo*(ox+i+GRAOS[u]),y=passo*(oy+j+GRAOS[u+1]),z=passo*(oz+l+GRAOS[u+2]);
            float d2=x*x+y*y+z*z;
            if(d2<(perto?16:64*64)||d2>raio*raio)continue;
            float f=frente.x*x+frente.y*y+frente.z*z;
            if(f<1||f*f<d2*.095f)continue;
            float d=(float)Math.sqrt(d2),borda=1-f*f/d2,r=GRAOS[u+3];
            float fade=suave((raio-d)/(1.55f*passo))*(perto?suave((d-passo)/(passo*.86f)):suave((d-64)/20));
            float intensidade=suave((k-.25f*r)/.56f);
            float alfa=fade*intensidade*suave((borda-.003f)/.13f)*(perto?.48f+.47f*r:.37f+.40f*r);
            if(alfa<.032f)continue;
            float h=.51f+.77f*r;
            m.transformPosition(a.set(x,y,z));
            m.transformPosition(b.set(x+h*vx,y+h*vy,z+h*vz));
            n.set(b).sub(a).cross(a);
            if(n.lengthSquared()<1e-8f)continue;
            n.normalize((perto?.020f+.019f*r:.058f+.044f*r)*(.83f+.17f*k));
            int cor=CORES[(int)(GRAOS[u+1]*8)];
            faixa(out,a,b,n,p,cor,alfa);
            if(perto){
                c.set(a).lerp(b,.21f);
                n.mul(.71f);
                faixa(out,a,c,n,p,0xe4faff,alfa*.76f);
                n.mul(4.1f);
                faixa(out,a,b,n,p,cor,alfa*.17f);
            }
        }
    }
    private static void faixa(VertexConsumer out,Vector3f a,Vector3f b,Vector3f n,Vector3f p,int cor,float alfa){
        int ponta=((int)(255*alfa)<<24)|cor;
        vertice(out,p.set(a).add(n),ponta);
        vertice(out,p.set(a).sub(n),ponta);
        vertice(out,p.set(b).fma(-.12f,n),cor);
        vertice(out,p.set(b).fma(.12f,n),cor);
    }
    private static void vertice(VertexConsumer out,Vector3f p,int cor){
        out.addVertex(p.x,p.y,p.z,cor,.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,.92f,.392f);
    }
}
