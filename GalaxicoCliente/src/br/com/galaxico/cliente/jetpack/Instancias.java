package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import java.nio.*;
import java.util.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

/** Coordenadas de cada peça no espaço do modelo. UV e normais permanecem em float.
 * Um lote usa a mesma textura e a mesma seleção de faces para todas as instâncias.
 * Alterações de câmera, luz e cores só atualizam a tabela de parâmetros. */
public final class Instancias implements SubmitNodeCollector.CustomGeometryRenderer {
    private static boolean original=Boolean.getBoolean("galaxico.otimizacao.semInstancias");
    private static final Map<Chave,Malha> cache=new HashMap<>();
    private static long quadro,bytes,envios,reusos,naves,trajes,lotes,agrupadas,eliminadas;
    private static boolean falhou;
    private record Chave(Object modelo,long mascara,boolean pintado,BitSet presentes){}
    private final Chave chave;
    private final Matrix4f[] ossos;
    private final float[][] base,acesos;
    private final String[] nomes;
    private final int luz,overlay;
    private final FrotaGpu casco;
    private final SubmitNodeCollector.CustomGeometryRenderer antigo;
    public Instancias(Object modelo,Matrix4f[] ossos,float[][] base,float[][] acesos,String[] nomes,
                      int luz,int overlay,SubmitNodeCollector.CustomGeometryRenderer antigo){
        BitSet presentes=new BitSet(ossos.length);
        for(int i=0;i<ossos.length;i++)if(ossos[i]!=null)presentes.set(i);
        this.chave=new Chave(modelo,0,acesos!=null,presentes);this.ossos=ossos;this.base=base;this.acesos=acesos;
        this.nomes=nomes;this.luz=luz;this.overlay=overlay;this.antigo=antigo;this.casco=null;
    }
    private Instancias(FrotaGpu f){
        casco=f;antigo=f;ossos=f.ossos;luz=0;overlay=OverlayTexture.NO_OVERLAY;nomes=null;acesos=null;
        int id;
        if(f.vaga){var m=(VagaLumeCliente.Model)f.modelo();base=m.skin[0];id=m.id;}
        else{var m=(AgulhaCliente.Model)f.modelo();base=m.skin[0];id=m.id;}
        long mascara=0;
        for(int i=0;i<f.pecas.length;i++)if(f.pecas[i]==id){
            int bits=1;
            for(int j=0;j<f.tinta[i].length;j++)if(f.tinta[i][j]!=-1)bits|=2<<j;
            mascara|=(long)bits<<(i*4);
        }
        chave=new Chave(f.modelo(),mascara,f.pintado(),null);
    }
    @Override public void render(PoseStack.Pose p,VertexConsumer v){antigo.render(p,v);}
    private int slot(int osso){return casco.vaga?VagaLumeCliente.Hull.slot(osso):AgulhaCliente.Hull.slot(osso);}
    static void passo(long n){
        quadro=n;
        original=Boolean.getBoolean("galaxico.otimizacao.semInstancias");
        if(n%60==0)cache.values().removeIf(m->{if(n-m.uso<180)return false;m.liberar();return true;});
    }
    // Um buffer só volta ao estoque quando a cerca de GPU do quadro sinaliza.
    private static final Map<Long,ArrayDeque<GpuBuffer>> livres=new HashMap<>();
    private static final List<GpuBuffer> emUso=new ArrayList<>();
    private static long livresBytes,geracao,reciclados;
    static Runnable recolher(){
        if(emUso.isEmpty())return null;
        long atual=geracao;
        var lote=List.copyOf(emUso);emUso.clear();
        return ()->{
            for(var b:lote){
                if(atual!=geracao||livresBytes+b.size()>(8L<<20)){b.close();continue;}
                livres.computeIfAbsent(b.size(),k->new ArrayDeque<>()).add(b);
                livresBytes+=b.size();
            }
        };
    }
    private static GpuBuffer parametrosGpu(ByteBuffer dados){
        int n=dados.remaining();
        long tamanho=Integer.highestOneBit(n-1)<<1;
        var fila=livres.get(tamanho);
        var b=fila==null?null:fila.poll();
        var device=RenderSystem.getDevice();
        if(b==null)b=device.createBuffer(()->"Galaxico / instancias",GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER|GpuBuffer.USAGE_COPY_DST,tamanho);
        else{livresBytes-=tamanho;reciclados++;}
        emUso.add(b);
        device.createCommandEncoder().writeToBuffer(b.slice(0,n),dados);
        return b;
    }
    static void limpar(){
        geracao++;
        for(var fila:livres.values())fila.forEach(GpuBuffer::close);
        livres.clear();livresBytes=0;
        cache.values().forEach(Malha::liberar);cache.clear();ProgramaLocal.limpar();falhou=false;
    }
    static long memoria(){return bytes;}
    static void registro(){
        System.out.println("[GX_INST] malhas="+cache.size()+" bytes="+bytes+" envios="+envios+" reusos="+reusos+
            " naves="+naves+" equipamentos="+trajes+" lotes="+lotes+" agrupadas="+agrupadas+" buffersReusados="+reciclados+" redundantes="+eliminadas);
    }
    private static final class Caixa {
        float x=Float.POSITIVE_INFINITY,y=x,z=x,X=-x,Y=-x,Z=-x;
        void incluir(float a,float b,float c){
            x=Math.min(a,x);y=Math.min(b,y);z=Math.min(c,z);X=Math.max(a,X);Y=Math.max(b,Y);Z=Math.max(c,Z);
        }
        void incluir(Caixa r,Matrix4f m){
            for(int k=0;k<8;k++){
                float a=(k&1)==0?r.x:r.X,b=(k&2)==0?r.y:r.Y,c=(k&4)==0?r.z:r.Z;
                incluir(m.m00()*a+m.m10()*b+m.m20()*c+m.m30(),m.m01()*a+m.m11()*b+m.m21()*c+m.m31(),m.m02()*a+m.m12()*b+m.m22()*c+m.m32());
            }
        }
        boolean separada(Caixa r){
            return X+.25f<r.x||r.X+.25f<x||Y+.25f<r.y||r.Y+.25f<y||Z+.25f<r.z||r.Z+.25f<z;
        }
    }
    private record Face(float[] dados,int inicio,int tamanho,int hash){
        public int hashCode(){return hash;}
        public boolean equals(Object o){
            return o instanceof Face f && tamanho==f.tamanho &&
              Arrays.equals(dados,inicio,inicio+tamanho,f.dados,f.inicio,f.inicio+tamanho);
        }
    }
    private static final class Malha {
        long uso;
        int indices,passo;
        GpuBuffer enderecos;
        GpuBuffer vertices;
        final Caixa[] limites;
        final int[] offset,quantidade;
        final int cores;
        Malha(Instancias a){
            int n=a.ossos.length;
            limites=new Caixa[n];offset=new int[n];quantidade=new int[n];
            cores=1+4*n;
            passo=cores+1+(a.casco==null?0:3*a.casco.pecas.length);
            int max=0;
            for(int b=0;b<n;b++){
                if(a.casco==null&&!a.chave.presentes.get(b))continue;
                float[] d=a.base[b];if(d!=null)max+=d.length/(a.casco==null?23:24);
                if(a.acesos!=null&&a.acesos[b]!=null)max+=a.acesos[b].length/23;
            }
            // Dez bits para o osso, cinco para a posição da cor. A luz usa quinze bits e o sinal indica a face da Vaga-Lume.
            if(max==0||max>400000||n>1024||passo-cores>31)return;
            ByteBuffer buf=MemoryUtil.memAlloc(max*192);
            try{
                int ambiente=passo++,pleno=passo++;
                for(int l=0;l<2;l++)for(int b=0;b<n;b++){
                    if(a.casco==null&&!a.chave.presentes.get(b)||l==1&&a.acesos==null)continue;
                    float[] d=l==0?a.base[b]:a.acesos[b];
                    if(d==null||d.length==0)continue;
                    boolean nave=a.casco!=null;
                    int slot=nave?a.slot(b):0,mask=(int)(a.chave.mascara>>>(slot*4))&15;
                    if(nave&&(mask&1)==0)continue;
                    int passoFace=nave?24:23;
                    Set<Face> vistas=new HashSet<>();
                    if(nave){offset[b]=passo;quantidade[b]=a.casco.ambiente.amostras(b);passo+=quantidade[b];}
                    for(int j=0;j<d.length;j+=passoFace){
                        int ch=nave?(int)d[j+3]:-1;
                        if(nave && a.chave.pintado!=(ch>=0&&(mask&(2<<ch))!=0))continue;
                        int hash=1;
                        for(int q=j;q<j+passoFace;q++)hash=31*hash+Float.floatToIntBits(d[q]);
                        if(!vistas.add(new Face(d,j,passoFace,hash))){eliminadas++;continue;}
                        int cor=nave&&a.chave.pintado?cores+1+slot*3+ch:
                            a.nomes!=null&&"agua_lab".equals(a.nomes[b])&&l==0?cores:0;
                        int luz=nave?offset[b]+a.casco.ambiente.celula(b,j/24):l==0?ambiente:pleno;
                        int v0=j+passoFace-20;
                        if(limites[b]==null)limites[b]=new Caixa();
                        for(int v=v0;v<v0+20;v+=5){
                            limites[b].incluir(d[v],d[v+1],d[v+2]);
                            buf.putFloat(d[v]).putFloat(d[v+1]).putFloat(d[v+2]);
                            buf.putFloat(d[v0]).putFloat(d[v0+1]).putFloat(d[v0+2]);
                            buf.putFloat(d[v+3]).putFloat(d[v+4]);
                            int tinta=cor==0?0:cor-cores+1;
                            buf.putShort((short)(b|(tinta<<10)));
                            buf.putShort((short)(luz|(nave&&a.casco.vaga?0x8000:0)));
                            buf.putFloat(d[j]).putFloat(d[j+1]).putFloat(d[j+2]);
                        }
                        indices+=6;
                    }
                }
                buf.flip();
                if(indices==0||passo>=32767||bytes+FrotaGpu.memoria()+buf.remaining()+128>(192L<<20))return;
                vertices=RenderSystem.getDevice().createBuffer(()->"Galaxico / modelo local",GpuBuffer.USAGE_VERTEX,buf);
                bytes+=vertices.size();envios++;
            }finally{MemoryUtil.memFree(buf);}
        }
        void liberar(){if(enderecos!=null){bytes-=enderecos.size();FrotaGpu.liberar(enderecos);}if(vertices!=null){bytes-=vertices.size();FrotaGpu.liberar(vertices);}}
    }

    private record Unidade(Instancias item,Matrix4f pose,Caixa caixa){}
    private static void cor(ByteBuffer buf,int rgb){
        buf.putFloat((rgb>>16&255)/255f).putFloat((rgb>>8&255)/255f).putFloat((rgb&255)/255f).putFloat(1);
    }
    private static void par(ByteBuffer buf,int valor){
        buf.putFloat(valor&65535).putFloat(valor>>>16).putLong(0);
    }
    private void parametros(ByteBuffer buf,Malha m,Matrix4f pose){
        int inicio=buf.position();
        par(buf,overlay);
        buf.putFloat(inicio+8,m.cores-1);
        Matrix4f tmp=new Matrix4f();
        for(int i=0;i<ossos.length;i++){
            var o=ossos[i];
            if(o==null||m.limites[i]==null){
                buf.position(buf.position()+60);buf.putFloat(-1);continue;
            }
            pose.mul(o,tmp);
            float x=0,y=0,z=0;
            if(casco!=null&&casco.vaga){
                float inv=1/(o.m00()*o.m00()+o.m01()*o.m01()+o.m02()*o.m02());
                x=-inv*(o.m00()*o.m30()+o.m01()*o.m31()+o.m02()*o.m32());
                y=-inv*(o.m10()*o.m30()+o.m11()*o.m31()+o.m12()*o.m32());
                z=-inv*(o.m20()*o.m30()+o.m21()*o.m31()+o.m22()*o.m32());
            }
            buf.putFloat(tmp.m00()).putFloat(tmp.m01()).putFloat(tmp.m02()).putFloat(x);
            buf.putFloat(tmp.m10()).putFloat(tmp.m11()).putFloat(tmp.m12()).putFloat(y);
            buf.putFloat(tmp.m20()).putFloat(tmp.m21()).putFloat(tmp.m22()).putFloat(z);
            buf.putFloat(tmp.m30()).putFloat(tmp.m31()).putFloat(tmp.m32()).putFloat(1);
        }
        cor(buf,0x429aff);
        if(casco!=null)for(int[] slot:casco.tinta)for(int i=0;i<3;i++)cor(buf,slot[i]);
        par(buf,luz);par(buf,LightCoordsUtil.FULL_BRIGHT);
        if(casco!=null)for(int i=0;i<ossos.length;i++)if(m.quantidade[i]>0){
            var v=casco.luz[i];
            for(int j=0;j<m.quantidade[i];j++)par(buf,v[v.length==1?0:j]);
        }
        if(buf.position()-inicio!=m.passo*16)throw new IllegalStateException("Parâmetros do modelo");
    }
    static final class Grupo {
        final Malha malha;
        final PreparedRenderType preparado;
        final CompiledRenderPipeline pipe;
        final List<Unidade> itens=new ArrayList<>();
        final RenderType tipo;
        GpuBuffer dados,inicios;
        Grupo(Malha m,PreparedRenderType prep,CompiledRenderPipeline pipe,RenderType tipo){
            this.malha=m;this.preparado=prep;this.pipe=pipe;this.tipo=tipo;
        }
        boolean juntar(Grupo proximo){
            if(malha!=proximo.malha||tipo!=proximo.tipo||itens.size()>=32||malha.passo*(itens.size()+1)>60000)return false;
            itens.add(proximo.itens.get(0));return true;
        }
        boolean longe(Grupo prox){
            for(var x:itens)if(!x.caixa.separada(prox.itens.get(0).caixa))return false;
            return true;
        }
        void preparar(){
            int qtd=itens.size();
            ByteBuffer buf=MemoryUtil.memCalloc(16*(1+qtd*malha.passo));
            try{
                buf.position(16);
                for(var u:itens)u.item.parametros(buf,malha,u.pose);
                buf.flip();
                // As tabelas das naves concentram muitas amostras de luz. O envio direto
                // evita atualizar buffers grandes na fila dos equipamentos.
                if(itens.get(0).item.casco!=null){
                    dados=RenderSystem.getDevice().createBuffer(()->"Galaxico / parametros da frota",GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER,buf);
                    FrotaGpu.liberar(dados);
                }else dados=parametrosGpu(buf);
                if(malha.enderecos==null){
                    try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
                        var offsets=stack.malloc(128);
                        for(int i=0;i<32;i++)offsets.putInt(1+i*malha.passo);
                        offsets.flip();
                        malha.enderecos=RenderSystem.getDevice().createBuffer(()->"Galaxico / enderecos",GpuBuffer.USAGE_VERTEX,offsets);
                        bytes+=malha.enderecos.size();
                    }
                }
                inicios=malha.enderecos;
            }finally{MemoryUtil.memFree(buf);}
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(malha.indices);
        }
        void desenhar(RenderPass pass){
            ProgramaLocal.emitir(pass,pipe,preparado,malha.vertices,dados,inicios,malha.indices,itens.size());
            lotes++;agrupadas+=itens.size()-1;
        }
    }
    static Grupo obter(CustomFeatureRenderer.Submit s,PreparedRenderType prep){
        if(original||falhou||prep.scissorState().enabled()||prep.pipeline().getPrimitiveTopology()!=PrimitiveTopology.QUADS)return null;
        if(!(s.customGeometryRenderer() instanceof Instancias||s.customGeometryRenderer() instanceof FrotaGpu))return null;
        var pipe=ProgramaLocal.obter(prep.pipeline());
        if(pipe==null)return null;
        Instancias a=s.customGeometryRenderer() instanceof Instancias u?u:new Instancias((FrotaGpu)s.customGeometryRenderer());
        var m=cache.get(a.chave);
        if(m==null){
            m=new Malha(a);
            cache.put(a.chave,m);
        }else if(m.vertices!=null)reusos++;
        m.uso=quadro;
        if(m.vertices==null)return null;
        var g=new Grupo(m,prep,pipe,s.renderType());
        var caixa=new Caixa();var pose=s.pose().pose();
        var temp=new Matrix4f();
        for(int b=0;b<a.ossos.length;b++)if(m.limites[b]!=null&&a.ossos[b]!=null){
            pose.mul(a.ossos[b],temp);caixa.incluir(m.limites[b],temp);
        }
        if(a.casco!=null)naves++;else trajes++;
        g.itens.add(new Unidade(a,pose,caixa));return g;
    }
    static void falha(Throwable t){
        falhou=true;
        System.err.println("[GX_INST] Retorno ao emissor original "+t);
    }
}
