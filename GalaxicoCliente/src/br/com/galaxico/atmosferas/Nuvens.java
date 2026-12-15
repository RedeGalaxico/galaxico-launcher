package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import java.util.EnumMap;

public final class Nuvens implements AutoCloseable {
    private static final int LONG=64,LAT=18,FACES=LONG*LAT;
    private static final Identifier CIRROS=textura("cirros");
    private static Identifier textura(String nome){
        return Identifier.fromNamespaceAndPath("galaxico_atmosferas","textures/atmosfera/"+nome+".png");
    }
    private final GpuBuffer vertices;
    private final EnumMap<Planeta,Identifier> bancos=new EnumMap<>(Planeta.class);
    public record Clima(CloudStatus modo,float y,float vento,float sol,float chuva){}
    public Nuvens(){
        for(var p:Planeta.values())bancos.put(p,textura(p.nome));
        var formato=DefaultVertexFormat.POSITION_TEX;
        try(var mem=ByteBufferBuilder.exactlySized(FACES*4*formato.getVertexSize())){
            var b=new BufferBuilder(mem,PrimitiveTopology.QUADS,formato);
            for(int i=0;i<LONG;i++)for(int j=0;j<LAT;j++)for(int k=0;k<4;k++){
                double a=Math.PI*2*(i+(k>=2?1:0))/LONG;
                double r=(j+(k==1||k==2?1:0))/(double)LAT;
                double elev=r*Math.PI/2;
                float x=(float)Math.cos(a),z=(float)Math.sin(a),l=(float)Math.sin(elev);
                b.addVertex(x*l,(float)Math.cos(elev),z*l).setUv((float)(.5+.5*x*r),(float)(.5+.5*z*r));
            }
            try(var mesh=b.buildOrThrow()){
                vertices=RenderSystem.getDevice().createBuffer(()->"Camadas de nuvens",GpuBuffer.USAGE_VERTEX,mesh.vertexBuffer());
            }
        }
    }
    // A primeira consulta pode enviar dados à GPU. Faça-a antes de abrir o passe do céu.
    private net.minecraft.client.renderer.texture.AbstractTexture baixo,alto;
    public void preparar(Planeta p,Clima c){
        if(c==null||c.modo()==CloudStatus.OFF)return;
        var manager=Minecraft.getInstance().getTextureManager();
        baixo=manager.getTexture(bancos.get(p));
        if(c.modo()==CloudStatus.FANCY)alto=manager.getTexture(CIRROS);
    }
    public void desenhar(RenderPass pass,Planeta p,Clima c,float tempo){
        if(c==null||c.modo()==CloudStatus.OFF)return;
        int tom=switch(p){
            case VIRIDIA->0xfff6ce;case NARIS->0xfffbff;case PELAGIA->0xe2fbff;
            case FERRUM->0xeda174;case AUREA->0xffdb9f;case IGNEA->0xce6748;
            case ASTER->0xb4bbf7;case UMBRA->0x9074db;
        };
        float cobertura=switch(p){
            case ASTER->.20f;case UMBRA->.42f;case IGNEA,FERRUM->.61f;
            case NARIS,PELAGIA->.82f;case VIRIDIA->.64f;case AUREA->.54f;
        };
        float altura=switch(p){
            case IGNEA->110;case PELAGIA->196;case ASTER,UMBRA->318;
            case FERRUM->238;case AUREA->270;default->226;
        };
        float luz=switch(p){
            case IGNEA->.69f;case UMBRA->.42f;case ASTER->.85f;
            default->.16f+.84f*Math.clamp(.30f+1.85f*c.sol(),0,1);
        };
        luz*=1-.48f*c.chuva();
        float ocaso=p.sol==0?0:Math.max(0,1-Math.abs(c.sol())*3);
        var cor=new Vector4f((tom>>16)/255f*luz,((tom>>8)&255)/255f*luz*(1-.20f*ocaso),
            (tom&255)/255f*luz*(1-.47f*ocaso),cobertura);
        float ciclo=tempo*(float)(Math.PI/600);
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(Globo.veu));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(6*FACES),indices.type());
        int velocidade=switch(p){case FERRUM,IGNEA->6;case PELAGIA->5;case UMBRA,ASTER->2;default->4;};
        if(c.modo()==CloudStatus.FANCY)
            camada(pass,alto,altura+105-c.y(),-ciclo*2+c.vento()*.5f,cor,.37f+.30f*c.chuva());
        camada(pass,baixo,altura-c.y(),ciclo*velocidade+c.vento(),cor,1+.19f*c.chuva());
    }
    private void camada(RenderPass pass,net.minecraft.client.renderer.texture.AbstractTexture tex,float altura,float giro,Vector4f tom,float opacidade){
        // Deslocamento transversal para que as nuvens também atravessem o zênite.
        var m=new Matrix4f(RenderSystem.getModelViewStack())
            .translate(16*(float)Math.sin(giro*2),0,13*(float)Math.cos(giro)).rotateY(giro);
        if(altura<0)m.rotateX((float)Math.PI);
        // Evita a troca instantânea de hemisfério ao cruzar a camada.
        float travessia=Math.min(1,Math.abs(altura)/18);
        float f=Math.min(1,Math.abs(altura)/75);
        m.scale(54,12+42*f,54);
        var luz=new Vector4f(tom);
        luz.w*=opacidade*(.42f+.58f*f)*travessia;

        pass.setUniform("Sampler0",tex.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,luz));
        pass.drawIndexed(6*FACES,1,0,0,0);
    }
    @Override public void close(){vertices.close();}
}
