package br.com.galaxico.cliente;

import java.util.*;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.Stitcher;

// O algoritmo original ainda determina o nível de mip, as bordas e a ordem de entrega.
public final class AtlasCompacto extends Stitcher<SpriteContents> {
    private final String id;
    private Plano plano;
    private final int limite;
    private final ArrayList<Peca> dados=new ArrayList<>();
    public AtlasCompacto(int largura,int altura,int mip,int filtro,String id){
        super(largura,altura,mip,filtro);
        limite=Math.min(largura,altura);
        this.id=id;
    }
    private record Peca(SpriteContents sprite,int w,int h,int borda,int indice){}
    private record Plano(int w,int h,int[] x,int[] y){
        long area(){return (long)w*h;}
    }
    private static final class Linha {
        final int y,h;
        int fim;
        Linha(int y,int h){this.y=y;this.h=h;}
    }
    private static int alinhar(int n){return (n+63)&~63;}

    // Faixas ordenadas por altura. Melhor encaixe horizontal sem girar ou recortar imagens.
    private Plano montar(List<Peca> ordem,int largura){
        var livres=new TreeMap<Integer,ArrayDeque<Linha>>();
        int[] x=new int[dados.size()],y=new int[dados.size()];
        int topo=0,usado=0;
        for(Peca p:ordem){
            if(p.w>largura)return null;
            var vaga=livres.ceilingEntry(p.w);
            Linha linha;
            if(vaga==null){
                if(topo+p.h>limite)return null;
                linha=new Linha(topo,p.h);topo+=p.h;
            }else{
                linha=vaga.getValue().removeFirst();
                if(vaga.getValue().isEmpty())livres.remove(vaga.getKey());
            }
            if(linha.h<p.h || linha.fim+p.w>largura)return null;
            x[p.indice]=linha.fim;y[p.indice]=linha.y;
            linha.fim+=p.w;usado=Math.max(usado,linha.fim);
            if(linha.fim<largura)livres.computeIfAbsent(largura-linha.fim,k->new ArrayDeque<>()).addLast(linha);
        }
        return new Plano(alinhar(usado),alinhar(topo),x,y);
    }
    // Persistir só a largura vencedora. Sempre refazer e validar cada posição, inclusive no acerto.
    private java.nio.file.Path arquivo(){
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("galaxico-cache")
            .resolve(id.endsWith("items.png")?"faixas-itens-v3":"faixas-blocos-v3");
    }
    private int larguraAnterior(long assinatura){
        try{
            var p=arquivo();
            if(!java.nio.file.Files.isRegularFile(p,java.nio.file.LinkOption.NOFOLLOW_LINKS)||
                java.nio.file.Files.size(p)>48)return 0;
            String[] partes=java.nio.file.Files.readString(p).split(" ");
            if(Long.parseLong(partes[0])==assinatura)return Integer.parseInt(partes[1]);
        }catch(Exception ignorada){}
        return 0;
    }
    private void salvar(long assinatura,int largura){
        try{
            var p=arquivo();var pasta=java.nio.file.Files.createDirectories(p.getParent());
            if(!pasta.toAbsolutePath().normalize().equals(pasta.toRealPath()))return;
            var f=java.nio.file.Files.createTempFile(pasta,"faixas-",".tmp");
            try{
                java.nio.file.Files.writeString(f,assinatura+" "+largura);
                java.nio.file.Files.move(f,p,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }finally{java.nio.file.Files.deleteIfExists(f);}
        }catch(Exception ignorada){}
    }
    private record Assinatura(int w,int h,int borda,long crc){}
    private static com.mojang.blaze3d.platform.NativeImage imagem(Peca p){
        ((ImagemFria)(Object)p.sprite).gx$restaurar();
        return ((br.com.galaxico.cliente.mixin.ImagemSprite)(Object)p.sprite).galaxico$imagem();
    }
    // O CRC só seleciona candidatos. O compartilhamento exige igualdade de todos os bytes.
    private static int representante(Peca p,Map<Assinatura,Peca> vistos,java.util.zip.CRC32C crc){
        if(p.sprite.isAnimated())return p.indice;
        var img=imagem(p);
        if(img.getWidth()!=p.sprite.width()||img.getHeight()!=p.sprite.height()||
            img.format()!=com.mojang.blaze3d.platform.NativeImage.Format.RGBA)return p.indice;
        var bytes=img.getPixelBytes();
        crc.reset();crc.update(bytes);bytes.rewind();
        var outro=vistos.putIfAbsent(new Assinatura(p.w,p.h,p.borda,crc.getValue()),p);
        return outro!=null&&bytes.mismatch(imagem(outro).getPixelBytes())==-1?outro.indice:p.indice;
    }
    @Override public void stitch(){
        super.stitch();
        try {
            compactar();
        } catch (RuntimeException | LinkageError falha) {
            plano = null;
            dados.clear();
            CompatibilidadeGrafica.falha("montagem do atlas", falha);
        }
    }

    private void compactar() {
        int w=super.getWidth(),h=super.getHeight();
        long area=(long)w*h;
        if(area<4096L*4096)return;
        super.gatherSprites((s,x,y,p)->dados.add(new Peca(s,s.width()+2*p,s.height()+2*p,p,dados.size())));
        var ordem=new ArrayList<Peca>(dados.size());
        var vistos=new HashMap<Assinatura,Peca>();
        var crc=new java.util.zip.CRC32C();
        int[] dono=new int[dados.size()];
        long unicos=0;
        for(Peca p:dados){
            dono[p.indice]=representante(p,vistos,crc);
            if(dono[p.indice]==p.indice){ordem.add(p);unicos+=(long)p.w*p.h;}
        }
        ordem.sort(Comparator.comparingInt(Peca::h).thenComparingInt(Peca::w).reversed());
        long pixels=0;
        for(Peca p:ordem)pixels+=(long)p.w*p.h;
        int raiz=alinhar((int)Math.ceil(Math.sqrt(unicos)));
        long assinatura=area*31+limite;
        for(Peca p:ordem)assinatura=assinatura*0x100000001b3L+((long)p.w<<32)+p.h;
        int anterior=larguraAnterior(assinatura),melhor=0;
        var larguras=new LinkedHashSet<Integer>();
        for(int base:new int[]{raiz,alinhar((int)Math.ceil(Math.sqrt(pixels)))}){
            larguras.add(w);larguras.add(h);larguras.add(base);
            for(int i=5;i<=7;i++)larguras.add(alinhar(base*i/4));
        }
        // Explorar múltiplos frequentes e larguras próximas à raiz só no primeiro encaixe.
        for(int i=1;i<=32;i++)larguras.add(i*1024);
        for(int i=-12;i<=12;i++)larguras.add(raiz+i*128);
        if(anterior!=0){
            boolean candidata=false;
            for(int v:larguras)if(v==anterior&&v>0&&v<=limite)candidata=true;
            if(!candidata)anterior=0;
        }
        for(int largura:larguras){
            if(anterior>0&&largura!=anterior)continue;
            if(largura<=0||largura>limite)continue;
            Plano candidato=montar(ordem,largura);
            if(candidato!=null && candidato.w<=Math.min(24512,limite) && candidato.h<=Math.min(24512,limite) &&
               candidato.area()>=unicos && candidato.area()<(plano==null?area:plano.area())){plano=candidato;melhor=largura;}
        }
        if(plano==null){dados.clear();return;}
        for(Peca p:dados){
            int i=p.indice,j=dono[i];
            plano.x[i]=plano.x[j];plano.y[i]=plano.y[j];
        }
        if(anterior==0)salvar(assinatura,melhor);
        System.out.println("[GX_RAM] "+id+" spritesIguais="+(dados.size()-ordem.size())+" bytesUnicos="+unicos*4);
        System.out.println("[GX_ATLAS] larguraReutilizada="+(anterior>0)+" "+id+" "+w+"x"+h+" -> "+plano.w+"x"+plano.h+
            " sprites="+dados.size()+" pixelsComBorda="+pixels+" bytesRGBA8Poupados="+((area-plano.area())*4));
    }
    @Override public int getWidth(){return plano==null?super.getWidth():plano.w;}
    @Override public int getHeight(){return plano==null?super.getHeight():plano.h;}
    @Override public void gatherSprites(Stitcher.SpriteLoader<SpriteContents> destino){
        if(plano==null){super.gatherSprites(destino);return;}
        for(Peca p:dados)destino.load(p.sprite,plano.x[p.indice],plano.y[p.indice],p.borda);
    }
}
