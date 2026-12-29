package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.resources.Identifier;
import java.util.*;
import java.nio.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

/** Executa a mesma transformação antes da iluminação e da neblina do jogo. */
public final class ProgramaLocal {
    public static final Identifier ID=Identifier.fromNamespaceAndPath("galaxico","core/instancias");
    public static final Identifier BASE=Identifier.withDefaultNamespace("core/entity");
    /** Só a receita fica guardada. O programa compilado pertence ao jogo, que o destrói e refaz a cada recarga de recursos.
     *  Guardar o compilado fazia armaduras e naves sumirem depois da recarga. */
    private static final Map<RenderPipeline,RenderPipeline> receitas=new IdentityHashMap<>();
    private static boolean falhou;
    private static long tentar;
    private static volatile boolean semFonte;
    static void limpar(){receitas.clear();falhou=false;tentar=0;semFonte=false;}
    public static String fonte(String base){
        if(base==null)return null;
        try{
            var h=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(base.stripTrailing().getBytes(StandardCharsets.UTF_8)));
            if(!h.equals("0d2714da8401b3027ebf0d5e3e18c7b8fe65c0dc547963b6fcbf12e2405bae67") && !h.equals("2153643d474b2c3cb49b1b1c68e366c30de2e52536d756c6b0712f5ec05f55e0")){
                semFonte=true;System.out.println("[GX_INST] Shader diferente do padrão. "+h);
                return null;
            }
        }catch(Exception e){return null;}
        return base.replace("in vec3 Position;","in vec3 gxPos;")
                   .replace("in vec4 Color;","in vec3 gxFace;")
                   .replace("in ivec2 UV1;","in int gxBone;")
                   .replace("in ivec2 UV2;","in int gxCell;")
                   .replace("in vec3 Normal;","in vec3 gxN;")
                   .replace("void main() {", """
                    layout(location = 6) in uint gxInicio;
                    uniform samplerBuffer GxDados;
                    void main() {
                        int inicio = int(gxInicio);
                        vec4 cab = texelFetch(GxDados,inicio);
                        int osso = inicio + 1 + 4*(gxBone & 1023);
                        vec4 a=texelFetch(GxDados,osso), b=texelFetch(GxDados,osso+1);
                        vec4 c=texelFetch(GxDados,osso+2), t=texelFetch(GxDados,osso+3);
                        if(t.w<0.0 || (gxCell<0 && dot(gxN,vec3(a.w,b.w,c.w)-gxFace.xyz)<-0.01)){
                            gl_Position=vec4(2.0,2.0,2.0,1.0);
                            return;
                        }
                        vec3 Position=a.xyz*gxPos.x+b.xyz*gxPos.y+c.xyz*gxPos.z+t.xyz;
                        vec3 Normal=a.xyz*gxN.x+b.xyz*gxN.y+c.xyz*gxN.z;
                        Normal=Normal*(1.0/sqrt(dot(Normal,Normal)+1e-12));
                        Normal=trunc(clamp(Normal,-1.0,1.0)*127.0)/127.0;
                        int tinta = (gxBone >> 10) & 63;
                        vec4 Color=tinta==0 ? vec4(1.0) : texelFetch(GxDados,inicio+int(cab.z)+tinta);
                        ivec2 UV1=ivec2(cab.xy);
                        ivec2 UV2=ivec2(texelFetch(GxDados,inicio+(gxCell & 32767)).xy);
                    """);
    }
    static CompiledRenderPipeline obter(RenderPipeline p){
        if(falhou||semFonte||!BASE.equals(p.getShaders().get(ShaderType.VERTEX))||p.getVertexFormatBinding(0)!=com.mojang.blaze3d.vertex.DefaultVertexFormat.ENTITY)return null;
        var pronta=receitas.get(p);
        if(pronta!=null)return compilado(pronta);
        try{
            System.out.println("[GX_INST] Preparando "+p.getLocation()+" "+p.getShaderDefines());
            var v=VertexFormat.builder(0)
                .addAttribute("gxPos",GpuFormat.RGB32_FLOAT).addAttribute("gxFace",GpuFormat.RGB32_FLOAT)
                .addAttribute("UV0",GpuFormat.RG32_FLOAT).addAttribute("gxBone",GpuFormat.R16_SINT)
                .addAttribute("gxCell",GpuFormat.R16_SINT).addAttribute("gxN",GpuFormat.RGB32_FLOAT).build();
            if(v.getVertexSize()!=48)throw new IllegalStateException("Formato "+v.getVertexSize());
            var b=RenderPipeline.builder().withLocation(ID).withVertexShader(ID)
                .withFragmentShader(p.getShaders().get(ShaderType.FRAGMENT))
                .withCull(p.isCull()).withPolygonMode(p.getPolygonMode())
                .withVertexBinding(0,v)
                .withVertexBinding(1,VertexFormat.builder(1).addAttribute("gxInicio",GpuFormat.R32_UINT).build())
                .withPrimitiveTopology(p.getPrimitiveTopology())
                .withDepthStencilState(p.getDepthStencilState());
            for(var f:p.getShaderDefines().flags())b.withShaderDefine(f);
            for(var kv:p.getShaderDefines().values().entrySet())b.withShaderDefine(kv.getKey(),Float.parseFloat(kv.getValue()));
            for(var layout:p.getBindGroupLayouts())b.withBindGroupLayout(layout);
            b.withBindGroupLayout(BindGroupLayout.builder().withUniform("GxDados",UniformType.TEXEL_BUFFER,GpuFormat.RGBA32_FLOAT).build());
            for(int i=0;i<p.getColorTargetStates().size();i++)b.withColorTargetState(i,p.getColorTargetStates().get(i));
            var receita=b.build();
            receitas.put(p,receita);
            var pipe=compilado(receita);
            if(pipe!=null)System.out.println("[GX_INST] Programa local pronto "+p.getLocation());
            return pipe;
        }catch(RuntimeException|LinkageError e){
            falhou=true;System.err.println("[GX_INST] Caminho de compatibilidade "+e);return null;
        }
    }
    /** Durante a recarga o programa pode faltar por alguns quadros. O emissor comum desenha enquanto isso. */
    private static CompiledRenderPipeline compilado(RenderPipeline receita){
        long agora=System.nanoTime();
        if(tentar!=0&&agora<tentar)return null;
        var pipe=RenderSystem.getCompiledPipelineNullable(receita);
        if(pipe==null){
            if(tentar==0)System.out.println("[GX_INST] Programa indisponível, usando o emissor comum");
            tentar=agora+1_000_000_000L;
        }else tentar=0;
        return pipe;
    }
    static void emitir(RenderPass pass,CompiledRenderPipeline pipe,PreparedRenderType p,GpuBuffer vertices,GpuBuffer dados,GpuBuffer inicios,int n,int qtd){
        var auto=RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        var info=new net.minecraft.client.renderer.StagedVertexBuffer.ExecuteInfo(vertices,null,auto.type(),0,0,n,PrimitiveTopology.QUADS);
        var indice=info.indexBuffer();
        pass.setPipeline(pipe);
        var sc=p.scissorState();
        if(sc.enabled())pass.enableScissor(sc.x(),sc.y(),sc.width(),sc.height());
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms",p.dynamicTransforms());
        pass.setVertexBuffer(0,vertices.slice());
        pass.setVertexBuffer(1,inicios.slice());
        for(var tex:p.textures())pass.setUniform(tex.name(),tex.textureView(),tex.sampler());
        pass.setUniform("GxDados",dados);
        pass.setIndexBuffer(indice,info.indexType());
        pass.drawIndexed(n,qtd,0,0,0);
    }
}
