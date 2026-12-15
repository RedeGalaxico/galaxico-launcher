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
    private final GpuBuffer vertices;
    private final EnumMap<Planeta,Identifier> bancos=new EnumMap<>(Planeta.class),cirros=new EnumMap<>(Planeta.class);
    private net.minecraft.client.renderer.texture.AbstractTexture baixo,alto;
    public record Clima(CloudStatus modo,double x,double y,double z,double segundos,float sol,float chuva){}
    private record Vento(int altitude,int tamanho,int espessura,double x,double z){}
    private static Vento vento(Planeta p){
        return switch(p){
            case NARIS->new Vento(225,1050,30,2.6,.65);
            case VIRIDIA->new Vento(210,970,46,-1.65,1.2);
            case PELAGIA->new Vento(196,1190,36,4.2,-1.8);
            case AUREA->new Vento(270,1590,16,-3.1,.72);
            case FERRUM->new Vento(238,1350,27,-1.8,3.9);
            case IGNEA->new Vento(135,830,34,1.5,2.7);
            case UMBRA->new Vento(318,1790,18,.38,-1.35);
            case ASTER->new Vento(340,1980,12,-1.1,-.42);
        };
    }
    private static Identifier textura(String nome){
        return Identifier.fromNamespaceAndPath("galaxico_atmosferas","textures/atmosfera/"+nome+".png");
    }
    public Nuvens(){
        for(var p:Planeta.values()){
            bancos.put(p,textura(p.nome));
            cirros.put(p,textura(p==Planeta.NARIS?"cirros":p.nome+"_alto"));
        }
        // A caixa em volta da câmera fornece apenas a direção de cada raio.
        var formato=DefaultVertexFormat.POSITION;
        try(var mem=ByteBufferBuilder.exactlySized(24*formato.getVertexSize())){
            var b=new BufferBuilder(mem,PrimitiveTopology.QUADS,formato);
            for(int eixo=0;eixo<3;eixo++)for(int lado=-1;lado<=1;lado+=2)for(int k=0;k<4;k++){
                int a=k==1||k==2?1:-1,d=k>=2?1:-1;
                b.addVertex(eixo==0?lado:a,eixo==1?lado:eixo==0?a:d,eixo==2?lado:d);
            }
            try(var mesh=b.buildOrThrow()){
                vertices=RenderSystem.getDevice().createBuffer(()->"Volume de nuvens",GpuBuffer.USAGE_VERTEX,mesh.vertexBuffer());
            }
        }
    }
    public void preparar(Planeta p,Clima c){
        if(c==null||c.modo==CloudStatus.OFF)return;
        var manager=Minecraft.getInstance().getTextureManager();
        baixo=manager.getTexture(bancos.get(p));
        if(c.modo==CloudStatus.FANCY)alto=manager.getTexture(cirros.get(p));
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(36);
    }
    public void desenhar(RenderPass pass,Planeta p,Clima c){
        if(c==null||c.modo==CloudStatus.OFF)return;
        int tom=switch(p){
            case VIRIDIA->0xfff6ce;case NARIS->0xfffbff;case PELAGIA->0xe2fbff;
            case FERRUM->0xeda174;case AUREA->0xffdb9f;case IGNEA->0xce6748;
            case ASTER->0xb4bbf7;case UMBRA->0x9074db;
        };
        float cobertura=switch(p){
            case ASTER->.31f;case UMBRA->.46f;case IGNEA,FERRUM->.61f;
            case NARIS,PELAGIA->.82f;case VIRIDIA->.76f;case AUREA->.54f;
        };
        float altura=(float)(vento(p).altitude-c.y);
        float luz=switch(p){
            case IGNEA->.69f;case UMBRA->.42f;case ASTER->.85f;
            default->.16f+.84f*Math.clamp(.30f+1.85f*c.sol(),0,1);
        };
        luz*=1-.48f*c.chuva();
        float ocaso=p.sol==0?0:Math.max(0,1-Math.abs(c.sol())*3);
        var cor=new Vector4f((tom>>16)/255f*luz,((tom>>8)&255)/255f*luz*(1-.20f*ocaso),
            (tom&255)/255f*luz*(1-.47f*ocaso),cobertura);
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(Globo.nuvens));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(36),indices.type());
        Vento v=vento(p);
        if(c.modo==CloudStatus.FANCY&&altura>=-110)
            camada(pass,c,v,true,altura+110,cor,.44f+.25f*c.chuva);
        camada(pass,c,v,false,altura,cor,1+.19f*c.chuva);
        if(c.modo==CloudStatus.FANCY&&altura< -110)
            camada(pass,c,v,true,altura+110,cor,.44f+.25f*c.chuva);
    }
    private void camada(RenderPass pass,Clima c,Vento v,boolean superior,float altura,Vector4f tom,float opacidade){
        double lado=v.tamanho*(superior?1.63:1),t=c.segundos*(superior?1.38:1);
        double u=(c.x-v.x*t)/lado,w=(c.z-v.z*t)/lado;
        var origem=new org.joml.Vector3f((float)(u-Math.floor(u)),altura,(float)(w-Math.floor(w)));
        var luz=new Vector4f(tom);
        luz.w*=opacidade;
        var tex=superior?alto:baixo;
        pass.setUniform("Sampler0",tex.getTextureView(),RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
        var m=new Matrix4f(RenderSystem.getModelViewStack());
        float espessura=superior?10:v.espessura;
        // Segmentos independentes também ocultam a névoa atrás de objetos próximos.
        float fim=1350;
        for(float inicio:new float[]{64,14,.08f}){
            if(Math.abs(altura)<fim+espessura){
                var parametros=new Matrix4f().m00((float)(1/lado)).m01(espessura).m02(inicio).m03(fim)
                    .m10(superior?6:c.modo==CloudStatus.FANCY?21:8);
                pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,luz,origem,parametros));
                pass.drawIndexed(36,1,0,0,0);
            }
            fim=inicio;
        }
    }
    @Override public void close(){vertices.close();}
}
