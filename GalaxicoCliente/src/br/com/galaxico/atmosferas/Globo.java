package br.com.galaxico.atmosferas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import br.com.galaxico.atmosferas.mixin.PipelineMixin;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class Globo implements AutoCloseable {
    private static final int LONG=80,LAT=40,FACES=LONG*LAT,BANDAS=5;
    private static RenderPipeline solido, fundo;
    static RenderPipeline veu,nuvens;
    public static void inicializar(){
        solido=criar("esfera",true);
        fundo=criar("esfera_fundo",false);
        veu=criar("nevoa",false);
        nuvens=criar("nuvens",false);
        CeuOrbital.inicializar();
        Bruma.inicializar();
    }
    private static RenderPipeline criar(String nome,boolean profundidade){
        boolean vento=nome.equals("nuvens");
        boolean cenaFinal=nome.equals("esfera_fundo");
        var shader=vento?Identifier.fromNamespaceAndPath("galaxico_atmosferas","core/nuvens"):
            cenaFinal?Identifier.fromNamespaceAndPath("galaxico_atmosferas","core/orbita_fundo"):
            Identifier.withDefaultNamespace("core/position_tex");
        var builder=RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("galaxico","pipeline/"+nome))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(shader).withFragmentShader(shader)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0,vento?DefaultVertexFormat.POSITION:DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(!vento);
        if(vento)builder.withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(com.mojang.renderpearl.api.pipeline.CompareOp.GREATER_THAN_OR_EQUAL,false));
        if(profundidade)builder.withDepthStencilState(com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT);
        if(cenaFinal)builder.withDepthStencilState(CeuOrbital.FUNDO);
        return PipelineMixin.galaxico$registrar(builder.build());
    }
    private final TextureAtlas atlas;
    private final GpuBuffer vertices;
    private final Vector3f cor;
    public Globo(TextureAtlas atlas,Planeta planeta){
        this.atlas=atlas;
        cor=switch(planeta){
            case IGNEA,FERRUM,AUREA -> new Vector3f(1,.53f,.24f);
            case UMBRA -> new Vector3f(.57f,.31f,1);
            case VIRIDIA -> new Vector3f(.31f,1,.71f);
            default -> new Vector3f(.47f,.81f,1);
        };
        var textura=buscar(planeta.nome+"/orbita");
        var halo=buscar("limbo");
        var anel=buscar("anel");
        if(textura==atlas.missingSprite()||halo==atlas.missingSprite()||anel==atlas.missingSprite()){
            vertices=null;
            System.getLogger("Galaxico").log(System.Logger.Level.WARNING,"Atlas incompleto em orbita");
            return;
        }
        var formato=DefaultVertexFormat.POSITION_TEX;
        try(var mem=ByteBufferBuilder.exactlySized((FACES+1+2*LONG*BANDAS)*4*formato.getVertexSize())){
            var b=new BufferBuilder(mem,PrimitiveTopology.QUADS,formato);
            for(int j=0;j<LAT;j++)for(int i=0;i<LONG;i++){
                for(int k=0;k<4;k++){
                    float u=(i+(k<2?1:0))/(float)LONG,v=(j+((k==1||k==2)?1:0))/(float)LAT;
                    double a=u*Math.PI*2,t=v*Math.PI;
                    uv(b.addVertex((float)(Math.sin(t)*Math.cos(a)),(float)Math.cos(t),(float)(Math.sin(t)*Math.sin(a))),textura,u,v);
                }
            }
            for(int k=0;k<4;k++){
                int u=(k==1||k==2)?1:0,v=k>=2?1:0;
                uv(b.addVertex(2*u-1,2*v-1,0),halo,u,v);
            }
            // Ellipse and inclination match the orbital shell generator.
            for(int banda=0;banda<BANDAS;banda++)for(int side=0;side<2;side++)for(int i=0;i<LONG;i++)for(int k=0;k<4;k++){
                int n=side==1?3-k:k;
                int outer=(n==1||n==2)?1:0;
                double angle=(i+(n>=2?1:0))*Math.PI*2/LONG;
                float s=(banda+outer)/(float)BANDAS;
                double r=1+(30+34*s)/96.,u=Math.cos(angle)*r,v=.91*Math.sin(angle)*r;
                uv(b.addVertex((float)(.87*u-.493*v),(float)(v*.415),(float)(.493*u+.87*v)),anel,s,.5f);
            }
            try(var mesh=b.buildOrThrow()){
                vertices=RenderSystem.getDevice().createBuffer(()->"Orbita "+planeta.nome,GpuBuffer.USAGE_VERTEX,mesh.vertexBuffer());
            }
        }
    }
    private TextureAtlasSprite buscar(String key){
        return atlas.getSprite(Identifier.fromNamespaceAndPath("galaxico_atmosferas",key));
    }
    private static void uv(VertexConsumer v,TextureAtlasSprite s,float u,float t){
        v.setUv(s.getU0()+(s.getU1()-s.getU0())*(.00051f+.99898f*u),s.getV0()+(s.getV1()-s.getV0())*(.00102f+.99796f*t));
    }
    public void desenhar(RenderPass pass,Orbita.Vista vista,boolean cenaFinal){
        if(vertices==null)return;
        var matriz=new Matrix4f(RenderSystem.getModelViewStack()).translate(vista.x(),vista.y(),vista.z());
        // Conserve a distância real de naves à frente da superfície até o limite da projeção.
        var esfera=new Matrix4f(RenderSystem.getModelViewStack()).scale(vista.profundidade())
            .translate(vista.x(),vista.y(),vista.z()).scale(vista.raio());
        var indices=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(cenaFinal?fundo:solido));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("Sampler0",atlas.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR));
        pass.setVertexBuffer(0,vertices.slice());
        pass.setIndexBuffer(indices.getBuffer(6*FACES),indices.type());
        // A profundidade escrita no passe do céu oclui a casca que chega nos chunks.
        parte(pass,esfera,new Vector4f(1,1,1,1),0,FACES);
        if(!cenaFinal){
            pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.CELESTIAL));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Sampler0",atlas.getTextureView(),atlas.getSampler());
        }
        if(vista.mundo()==Planeta.FERRUM)anel(pass,new Matrix4f(matriz).scale(vista.raio()),vista);
        var normal=new Vector3f(-vista.x(),-vista.y(),-vista.z()).normalize();
        var up=Math.abs(normal.y)>.98f?new Vector3f(1,0,0):new Vector3f(0,1,0);
        float angular=1.22f*vista.raio()/(float)Math.sqrt(1-vista.raio()*vista.raio()/8100);
        parte(pass,matriz.rotateTowards(normal,up).scale(angular),new Vector4f(cor,1),FACES,1);
    }
    // Cut out the far arc below the tangent cone of the globe. The sky's additive
    // pipeline has no opaque planet depth, so split at most two arcs per band.
    private static void anel(RenderPass pass,Matrix4f m,Orbita.Vista v){
        double x=-v.x()/v.raio(),y=-v.y()/v.raio(),z=-v.z()/v.raio();
        double a=x*.87+z*.493,b=.91*(-x*.493+y*.415+z*.87);
        double proj=Math.hypot(a,b),dist2=x*x+y*y+z*z;
        double centro=Math.atan2(b,a)*LONG/(2*Math.PI);
        var tom=new Vector4f(1,1,1,1);
        for(int j=0;j<BANDAS;j++){
            double r=1+(30+34*(j+.5)/BANDAS)/96.;
            double corte=(1-Math.sqrt((dist2-1)*(r*r-1)))/(r*Math.max(proj,1e-6));
            double metade=Math.acos(Math.clamp(corte,-1.,1.))*LONG/(2*Math.PI);
            int inicio=(int)Math.round(centro-metade),total=(int)Math.round(centro+metade)-inicio;
            inicio=Math.floorMod(inicio,LONG);
            int n=Math.min(total,LONG-inicio);
            for(int side=0;side<2;side++){
                int offset=FACES+1+(2*j+side)*LONG;
                if(n>0)parte(pass,m,tom,offset+inicio,n);
                if(total>n)parte(pass,m,tom,offset,total-n);
            }
        }
    }
    private static void parte(RenderPass pass,Matrix4f m,Vector4f tom,int inicio,int n){
        pass.setUniform("DynamicTransforms",RenderSystem.getDynamicUniforms().writeTransform(m,tom));
        pass.drawIndexed(6*n,1,0,4*inicio,0);
    }
    public void close(){if(vertices!=null)vertices.close();}
}
