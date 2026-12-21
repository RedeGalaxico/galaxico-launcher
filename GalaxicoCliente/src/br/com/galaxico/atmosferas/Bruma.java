package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import br.com.galaxico.atmosferas.mixin.PipelineMixin;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Imersão restrita à entrada na atmosfera. */
public final class Bruma implements AutoCloseable {
    private final TextureAtlas atlas;
    private final GpuBuffer vertices;
    private static RenderPipeline sobreposicao;

    static void inicializar(){
        var shader=Identifier.fromNamespaceAndPath("galaxico_atmosferas","core/bruma_cena");
        sobreposicao=PipelineMixin.galaxico$registrar(RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("galaxico","pipeline/bruma_cena"))
            .withVertexShader(shader).withFragmentShader(shader)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build());
    }

    public static void cena(RenderPass pass,Planeta p,float f){
        pass.setPipeline(RenderSystem.getCompiledPipeline(sobreposicao));
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms()
            .writeTransform(new Matrix4f(),tom(p,f)));
        pass.draw(3,1,0,0);
    }

    private static Vector4f tom(Planeta p,float alfa){
        int cor=switch(p){
            case NARIS->0x9fdaff;case VIRIDIA->0x96f5d8;case PELAGIA->0x83dfed;
            case FERRUM->0xe59975;case IGNEA->0xff7952;case AUREA->0xffd998;
            case UMBRA->0xa190e8;case ASTER->0xb9c4ec;
        };
        return new Vector4f((cor>>16)/255f,((cor>>8)&255)/255f,(cor&255)/255f,alfa);
    }

    public Bruma(TextureAtlas atlas){
        this.atlas=atlas;
        var formato=DefaultVertexFormat.POSITION_TEX;
        try(var mem=ByteBufferBuilder.exactlySized(48*formato.getVertexSize())){
            var b=new BufferBuilder(mem,PrimitiveTopology.QUADS,formato);
            for(int i=0;i<12;i++){
                var s=atlas.getSprite(Identifier.fromNamespaceAndPath("galaxico_atmosferas",i>=6?"horizonte":"bruma"+i));
                if(s==atlas.missingSprite()){vertices=null;return;}
                for(int k=0;k<4;k++){
                    int u=k==1||k==2?1:-1,v=k>=2?1:-1;
                    var vert=switch(i%6){
                        case 0->b.addVertex(u,1,v);
                        case 1->b.addVertex(u,-v,1);
                        case 2->b.addVertex(1,-v,-u);
                        case 3->b.addVertex(-u,-v,-1);
                        case 4->b.addVertex(-1,-v,u);
                        default->b.addVertex(u,-1,-v);
                    };
                    if(i>=6){u=-1;v=-1;}
                    vert.setUv(u<0?s.getU0():s.getU1(),v<0?s.getV0():s.getV1());
                }
            }
            try(var mesh=b.buildOrThrow()){
                vertices=RenderSystem.getDevice().createBuffer(()->"Bruma orbital",GpuBuffer.USAGE_VERTEX,mesh.vertexBuffer());
            }
        }
    }
    public void imersao(RenderPass pass,Planeta p){
        if(vertices==null||p==null||Transicao.intensidade()==0)return;
        float f=Transicao.intensidade();
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(Globo.veu));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("Sampler0",atlas.getTextureView(),atlas.getSampler());
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(36),indices.type());
        var m=new Matrix4f(RenderSystem.getModelViewStack()).scale(42);
        var tom=tom(p,.99f*f);
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,tom));
        pass.drawIndexed(36,1,0,24,0);
        // Turbulência em todas as direções, inclusive se a câmera olhar para trás.
        m.translate(f*.38f,0,0);
        tom.mul(1.86f,1.72f,1.58f,1.35f);
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,tom));
        pass.drawIndexed(36,1,0,0,0);
    }
    @Override public void close(){if(vertices!=null)vertices.close();}
}
