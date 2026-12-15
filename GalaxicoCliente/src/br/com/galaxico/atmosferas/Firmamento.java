package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.MoonPhase;
import org.joml.*;

public final class Firmamento implements AutoCloseable {
    private final GpuBuffer geometria;
    private final TextureAtlas atlas;
    public final Planeta mundo;
    public boolean disponivel(){return geometria!=null;}
    public Firmamento(Planeta planeta,TextureAtlas atlas){
        this.atlas=atlas;
        this.mundo=planeta;
        if(!completo()){
            geometria=null;
            System.getLogger("GalaxicoAtmosferas").log(System.Logger.Level.WARNING,"Atlas incompleto para "+planeta.nome);
            return;
        }
        var formato=DefaultVertexFormat.POSITION_TEX;
        try(var memoria=ByteBufferBuilder.exactlySized(19*4*formato.getVertexSize())){
            var b=new BufferBuilder(memoria,PrimitiveTopology.QUADS,formato);
            for(int i=0;i<5;i++)face(b,"ceu"+i,i);
            for(int i=0;i<5;i++)face(b,"horizonte",i);
            if(mundo.sol>0)face(b,"sol",-1);
            if(mundo.lua>0){
                if(mundo==Planeta.UMBRA)face(b,"lua/full_moon",-1);
                else for(var fase:MoonPhase.values())face(b,"lua/"+fase.getSerializedName(),-1);
            }
            try(var malha=b.buildOrThrow()){
                geometria=RenderSystem.getDevice().createBuffer(()->"Galaxico "+mundo.nome,
                    GpuBuffer.USAGE_VERTEX,malha.vertexBuffer());
            }
        }
    }

    // The same three-dimensional directions are used in the texture generator.
    private TextureAtlasSprite sprite(String nome){
        return atlas.getSprite(Identifier.fromNamespaceAndPath("galaxico_atmosferas",nome.equals("horizonte")?nome:mundo.nome+"/"+nome));
    }
    private boolean completo(){
        if(sprite("horizonte")==atlas.missingSprite())return false;
        for(int i=0;i<5;i++)if(sprite("ceu"+i)==atlas.missingSprite())return false;
        if(mundo.sol>0&&sprite("sol")==atlas.missingSprite())return false;
        if(mundo.lua>0)for(var f:MoonPhase.values()){
            if(mundo==Planeta.UMBRA&&f!=MoonPhase.FULL_MOON)continue;
            if(sprite("lua/"+f.getSerializedName())==atlas.missingSprite())return false;
        }
        return true;
    }
    private void face(BufferBuilder b,String nome,int face){
        var spr=sprite(nome);

        float du=.5f*(spr.getU1()-spr.getU0())/spr.contents().width();
        float dv=.5f*(spr.getV1()-spr.getV0())/spr.contents().height();
        for(int i=0;i<4;i++){
            int u=(i==1||i==2)?1:-1, v=i>=2?1:-1;
            var vertice=switch(face){
                case 0 -> b.addVertex(u,1,v);
                case 1 -> b.addVertex(u,-v,1);
                case 2 -> b.addVertex(1,-v,-u);
                case 3 -> b.addVertex(-u,-v,-1);
                case 4 -> b.addVertex(-1,-v,u);
                default -> b.addVertex(u,0,v);
            };
            if(face==0&&nome.equals("horizonte"))v=-1;
            vertice.setUv(u<0?spr.getU0()+du:spr.getU1()-du,v<0?spr.getV0()+dv:spr.getV1()-dv);
        }
    }
    public void ceu(RenderPass pass,float luz,float tempo,Vector3fc base){
        var horizonte=new Matrix4f(RenderSystem.getModelViewStack()).scale(55f);
        desenhar(pass,horizonte,new Vector4f(base,1),20,30,Globo.veu);
        float ciclo=tempo*(float)(2*java.lang.Math.PI/1200);
        float giro=switch(mundo){
            case UMBRA,IGNEA -> 3*ciclo;
            case ASTER,PELAGIA -> -2*ciclo;
            default -> 2*ciclo;
        };
        desenhar(pass,horizonte.rotateY(giro).rotateX(.058f*org.joml.Math.sin(3*ciclo)),new Vector4f(1,1,1,luz),0,30,RenderPipelines.CELESTIAL);
    }
    public void sol(RenderPass pass,Matrix4f matriz,float luz){desenhar(pass,matriz,new Vector4f(1,1,1,luz),40,6,mundo==Planeta.VIRIDIA?Globo.veu:RenderPipelines.CELESTIAL);}
    public void lua(RenderPass pass,Matrix4f matriz,float luz,MoonPhase fase){
        desenhar(pass,matriz,new Vector4f(1,1,1,luz),mundo==Planeta.UMBRA?40:44+4*fase.index(),6,RenderPipelines.CELESTIAL);
    }
    private void desenhar(RenderPass pass,Matrix4f matriz,Vector4f tom,int inicio,int n,com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline){
        if(tom.w<=0.001f)return;
        var transform=RenderSystem.getDynamicUniforms().writeTransform(matriz,tom);
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms",transform);
        pass.setUniform("Sampler0",atlas.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR));
        pass.setVertexBuffer(0,geometria.slice());
        pass.setIndexBuffer(indices.getBuffer(n),indices.type());
        pass.drawIndexed(n,1,0,inicio,0);
    }
    @Override public void close(){if(geometria!=null)geometria.close();}
}
