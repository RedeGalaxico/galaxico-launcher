package br.com.galaxico.cliente;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Util;

/** Tela de carregamento do Galáxico: espaço, horizonte do planeta, logo e barra em blocos. */
public final class Carregamento {
    public static final int CEU=0xFF04090F;
    private static final Identifier FUNDO=Identifier.fromNamespaceAndPath("galaxico","carregamento/fundo.png");
    private static final Identifier LOGO=Identifier.fromNamespaceAndPath("galaxico","carregamento/logo.png");
    // Algarismos 3x5 em bits: a fonte do jogo ainda não existe na primeira carga.
    private static final int[] DIGITOS={075557,026227,071747,071717,055711,074717,074757,071111,075757,075717};
    private static final int[] ESTRELA=new int[46*3];
    static{var r=new java.util.Random(26);for(int i=0;i<ESTRELA.length;i++)ESTRELA[i]=r.nextInt(10000);}

    /** Lida direto do JAR do mod: nesta hora os pacotes de recursos ainda não foram carregados. */
    private static final class Imagem extends ReloadableTexture {
        Imagem(Identifier id){super(id);}
        @Override public TextureContents loadContents(ResourceManager ignorado) throws IOException {
            String nome="/assets/galaxico/"+resourceId().getPath();
            try(var in=Carregamento.class.getResourceAsStream(nome)){
                if(in==null)throw new FileNotFoundException(nome);
                return new TextureContents(NativeImage.read(in),new TextureMetadataSection(true,true,MipmapStrategy.MEAN,0));
            }
        }
    }
    public static void registrar(TextureManager t){t.registerAndLoad(FUNDO,new Imagem(FUNDO));t.registerAndLoad(LOGO,new Imagem(LOGO));}

    private static int cor(int rgb,float a){return Math.round(255*Math.clamp(a,0,1))<<24|rgb&0xFFFFFF;}

    public static void cena(GuiGraphicsExtractor g,int branco){
        int w=g.guiWidth(),h=g.guiHeight();cena(g,branco,Math.round(h*.36f),Math.min(Math.round(w*.58f),Math.round(h*1.05f)));
    }
    /** Com o logo em outro lugar: centro na altura logoY, ou sem ele quando logoY é negativo. */
    static void cena(GuiGraphicsExtractor g,int branco,int logoY,int lw){
        int w=g.guiWidth(),h=g.guiHeight();float a=(branco>>>24)/255f;long t=Util.getMillis();
        float e=Math.max(w/1920f,h/1080f);int fw=(int)Math.ceil(1920*e),fh=(int)Math.ceil(1080*e);
        g.blit(RenderPipelines.GUI_TEXTURED,FUNDO,(w-fw)/2,h-fh,0,0,fw,fh,1920,1080,1920,1080,branco);
        int p=Math.max(1,Math.round(h/270f));
        for(int i=0;i<ESTRELA.length;i+=3){
            int x=ESTRELA[i]*w/10000,y=ESTRELA[i+1]*h/17500;
            double b=.5+.5*Math.sin(t/(420.+ESTRELA[i+2]/14.)+ESTRELA[i+2]);
            int c=i%4==0?0xFFF0D6:i%4==1?0x7CF8B5:i%4==2?0x47D19A:0xFFBE55;
            g.fill(x,y,x+p,y+p,cor(c,(float)b*a));
            if(b>.93&&i%5==0){int k=cor(c,.45f*a);g.fill(x-p,y,x,y+p,k);g.fill(x+p,y,x+2*p,y+p,k);g.fill(x,y-p,x+p,y,k);g.fill(x,y+p,x+p,y+2*p,k);}
        }
        long ciclo=t%5200;
        if(ciclo<620){ // estrela cadente
            int n=(int)(t/5200%3);float q=ciclo/620f;int x0=w*(2+n)/6+(int)(q*w*.22f),y0=h*(1+n)/14+(int)(q*h*.13f);
            for(int i=0;i<9;i++){int x=x0-i*2*p,y=y0-Math.round(i*1.05f*p);g.fill(x,y,x+2*p,y+p,cor(i<2?0xFFF0D6:0x7CF8B5,(1-i/9f)*(1-q*.6f)*a));}
        }
        if(logoY<0)return;int lh=lw/4;
        g.blit(RenderPipelines.GUI_TEXTURED,LOGO,(w-lw)/2,logoY-lh/2,0,0,lw,lh,1024,256,1024,256,branco);
    }

    public static void barra(GuiGraphicsExtractor g,float progresso,float a){
        int w=g.guiWidth(),h=g.guiHeight(),p=Math.max(1,Math.round(h/270f)),n=32,seg=4*p,vao=p;
        int larg=n*(seg+vao)-vao,x=(w-larg)/2,y=Math.round(h*.585f),alt=5*p,m=3*p;
        // painel com cantos recortados, como os do HUD
        int fora=cor(0x26997A,a),dentro=cor(0x06141A,a);
        g.fill(x-m-p,y-m,x+larg+m+p,y+alt+m,fora);g.fill(x-m,y-m-p,x+larg+m,y+alt+m+p,fora);
        g.fill(x-m,y-m,x+larg+m,y+alt+m,dentro);
        float cheios=Math.clamp(progresso,0,1)*n;double pulso=.55+.45*Math.sin(Util.getMillis()/170.);
        for(int i=0;i<n;i++){
            int sx=x+i*(seg+vao);
            g.fill(sx,y,sx+seg,y+alt,cor(0x0D3A38,a));
            float parte=Math.clamp(cheios-i,0,1);if(parte<=0)continue;
            boolean ponta=cheios-i<=1&&progresso<.995f;float k=ponta?(float)Math.max(parte,pulso):1;
            g.fill(sx,y,sx+seg,y+alt,cor(ponta?0xFFBE55:0x47D19A,a*k));
            if(!ponta){g.fill(sx,y,sx+seg,y+p,cor(0xFFF0D6,a));g.fill(sx,y+p,sx+seg,y+2*p,cor(0x7CF8B5,a));g.fill(sx,y+alt-p,sx+seg,y+alt,cor(0x26997A,a));}
        }
        String s=Integer.toString(Math.round(Math.clamp(progresso,0,1)*100));int cx=(w-(s.length()*4+5)*p)/2,cy=y+alt+m+5*p;
        for(int sombra=1;sombra>=0;sombra--){
            int c=cor(sombra==1?0x04090F:0xFFF0D6,a),ox=cx+sombra*p,oy=cy+sombra*p;
            for(int i=0;i<s.length();i++)glifo(g,DIGITOS[s.charAt(i)-'0'],ox+i*4*p,oy,p,c);
            glifo(g,051245,ox+s.length()*4*p+p,oy,p,sombra==1?c:cor(0xFFBE55,a));
        }
    }
    private static void glifo(GuiGraphicsExtractor g,int bits,int x,int y,int p,int c){
        for(int k=0;k<15;k++)if((bits>>14-k&1)!=0)g.fill(x+k%3*p,y+k/3*p,x+k%3*p+p,y+k/3*p+p,c);
    }
    private Carregamento(){}
}
