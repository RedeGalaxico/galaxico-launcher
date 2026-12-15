package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Nuvens em coordenadas do mundo. A travessia desloca os bancos diante da esfera opaca. */
public final class Bruma implements AutoCloseable {
    private final TextureAtlas atlas;
    private final GpuBuffer vertices;
    public Bruma(TextureAtlas atlas){
        this.atlas=atlas;
        var formato=DefaultVertexFormat.POSITION_TEX;
        try(var mem=ByteBufferBuilder.exactlySized(52*formato.getVertexSize())){
            var b=new BufferBuilder(mem,PrimitiveTopology.QUADS,formato);
            for(int i=0;i<13;i++){
                var s=atlas.getSprite(Identifier.fromNamespaceAndPath("galaxico_atmosferas",i>6?"horizonte":i==6?"banco":"bruma"+i));
                if(s==atlas.missingSprite()){vertices=null;return;}
                for(int k=0;k<4;k++){
                    int u=k==1||k==2?1:-1,v=k>=2?1:-1;
                    var vert=switch(i%7){
                        case 0->b.addVertex(u,1,v);
                        case 1->b.addVertex(u,-v,1);
                        case 2->b.addVertex(1,-v,-u);
                        case 3->b.addVertex(-u,-v,-1);
                        case 4->b.addVertex(-1,-v,u);
                        case 5->b.addVertex(u,-1,-v);
                        default->b.addVertex(u,v,0);
                    };
                    if(i>6){u=-1;v=-1;}
                    vert.setUv(u<0?s.getU0():s.getU1(),v<0?s.getV0():s.getV1());
                }
            }
            try(var mesh=b.buildOrThrow()){
                vertices=RenderSystem.getDevice().createBuffer(()->"Bruma orbital",GpuBuffer.USAGE_VERTEX,mesh.vertexBuffer());
            }
        }
    }
    public void desenhar(RenderPass pass,Orbita.Vista v,float tempo){
        if(vertices==null)return;
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(Globo.veu));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("Sampler0",atlas.getTextureView(),atlas.getSampler());
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(36),indices.type());
        float t=tempo*(float)(Math.PI/600);
        var base=new Matrix4f(RenderSystem.getModelViewStack());
        if(v.mundo()!=null&&v.distancia()>500){
            float curso=Math.max(0,(862-v.distancia())/362);
            float densidade=Math.min(1,Math.min((900-v.distancia())/36,(v.distancia()-500)/112));
            densidade*=densidade*(3-2*densidade);
            var normal=new Vector3f(-v.x(),-v.y(),-v.z()).normalize();
            var up=Math.abs(normal.y)>.98f?new Vector3f(1,0,0):new Vector3f(0,1,0);
            var eixo=new Matrix4f(base).translate(v.x(),v.y(),v.z()).rotateTowards(normal,up);
            float vento=.14f*(float)Math.sin(7*t);
            banco(pass,new Matrix4f(eixo).rotateZ(.42f+vento).translate(89*curso,0,0).scale(66+10*curso),densidade);
            banco(pass,eixo.rotateZ(2.73f-vento).translate(106*curso,0,0).scale(71),.64f*densidade);
        }
        float entrada=Transicao.intensidade();
        var ceu=base.rotateY(t+v.desvio()).rotateX(.21f).scale(44);
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(ceu,new Vector4f(1,1,1,.68f+.32f*entrada)));
        pass.drawIndexed(36,1,0,0,0);
    }
    public void imersao(RenderPass pass,Planeta p,float tempo){
        if(vertices==null||p==null||Transicao.intensidade()==0)return;
        float f=Transicao.intensidade();
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(Globo.veu));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("Sampler0",atlas.getTextureView(),atlas.getSampler());
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(36),indices.type());
        var m=new Matrix4f(RenderSystem.getModelViewStack()).scale(42);
        int cor=switch(p){
            case NARIS->0x9fdaff;case VIRIDIA->0x96f5d8;case PELAGIA->0x83dfed;
            case FERRUM->0xe59975;case IGNEA->0xff7952;case AUREA->0xffd998;
            case UMBRA->0xa190e8;case ASTER->0xb9c4ec;
        };
        var tom=new Vector4f((cor>>16)/255f,((cor>>8)&255)/255f,(cor&255)/255f,.99f*f);
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,tom));
        pass.drawIndexed(36,1,0,28,0);
        // Turbulência em todas as direções, inclusive se a câmera olhar para trás.
        m.rotateY(tempo*(float)(Math.PI/10)+f*1.8f).rotateZ(.74f);
        tom.mul(1.86f,1.72f,1.58f,1.35f);
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,tom));
        pass.drawIndexed(36,1,0,0,0);
    }
    private static void banco(RenderPass pass,Matrix4f matriz,float luz){
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(matriz,new Vector4f(1,1,1,luz)));
        pass.drawIndexed(6,1,0,24,0);
    }
    @Override public void close(){if(vertices!=null)vertices.close();}
}
