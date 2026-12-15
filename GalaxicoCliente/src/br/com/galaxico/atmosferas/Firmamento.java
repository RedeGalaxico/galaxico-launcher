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
        try(var memoria=ByteBufferBuilder.exactlySized(14*4*formato.getVertexSize())){
            var b=new BufferBuilder(memoria,PrimitiveTopology.QUADS,formato);
            for(int i=0;i<5;i++)face(b,"ceu"+i,i);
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
        return atlas.getSprite(Identifier.fromNamespaceAndPath("galaxico_atmosferas",mundo.nome+"/"+nome));
    }
    private boolean completo(){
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
            vertice.setUv(u<0?spr.getU0():spr.getU1(),v<0?spr.getV0():spr.getV1());
        }
    }
    public void ceu(RenderPass pass,float luz){
        desenhar(pass,new Matrix4f(RenderSystem.getModelViewStack()).scale(100f),luz,0,30);
    }
    public void sol(RenderPass pass,Matrix4f matriz,float luz){desenhar(pass,matriz,luz,20,6);}
    public void lua(RenderPass pass,Matrix4f matriz,float luz,MoonPhase fase){
        desenhar(pass,matriz,luz,mundo==Planeta.UMBRA?20:24+4*fase.index(),6);
    }
    private void desenhar(RenderPass pass,Matrix4f matriz,float luz,int inicio,int n){
        if(luz<=0.001f)return;
        var transform=RenderSystem.getDynamicUniforms().writeTransform(matriz,new Vector4f(1,1,1,luz));
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.CELESTIAL));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms",transform);
        pass.setUniform("Sampler0",atlas.getTextureView(),atlas.getSampler());
        pass.setVertexBuffer(0,geometria.slice());
        pass.setIndexBuffer(indices.getBuffer(n),indices.type());
        pass.drawIndexed(n,1,0,inicio,0);
    }
    @Override public void close(){if(geometria!=null)geometria.close();}
}
