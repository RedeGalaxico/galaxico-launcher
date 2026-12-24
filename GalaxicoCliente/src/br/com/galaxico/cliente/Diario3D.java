package br.com.galaxico.cliente;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;

/** Uma única malha residente. Projeção ortográfica com teste de profundidade no visor do Diário. */
public final class Diario3D {
    private static final String RAIZ="/assets/galaxico/diario3d/";
    private static final Identifier ID=Identifier.parse("galaxico:diario/visor");
    private static final Identifier FOTO=Identifier.parse("galaxico_diario_fotos_66:cena");
    private static final Map<String,String> MODELOS=new HashMap<>();
    private static final int W=420,H=312;
    private static Diario3D ativo;
    private static long uso;
    private final String nome;
    private final float[] malha;
    private final byte[] materiais;
    private final float giro,altura;
    private final int[][] pixels;
    private final int[] larguras;
    private final float[] z=new float[W*H], pontos=new float[15];
    private final DynamicTexture tela;
    private long ultimo;
    static {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Diario3D::liberar);
        try(var in=Diario3D.class.getResourceAsStream(RAIZ+"indice.tsv")){
            if(in!=null) for(String linha:new String(in.readAllBytes(),StandardCharsets.UTF_8).lines().toList()){
                String[] v=linha.split("\t",2);
                if(v.length==2) MODELOS.put(v[1],v[0]);
            }
        }catch(IOException e){System.err.println("[Diario3D] "+e);}
    }

    private Diario3D(String nome) throws IOException {
        this.nome=nome;
        try(var in=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
                Diario3D.class.getResourceAsStream(RAIZ+nome+".mesh"))))){
            int n=in.readInt();
            giro=in.readFloat();altura=in.readFloat();
            int t=in.readInt();
            pixels=new int[t][];larguras=new int[t];
            for(int i=0;i<t;i++){
                byte[] raw=in.readNBytes(in.readInt());
                try(var tex=NativeImage.read(new ByteArrayInputStream(raw))){
                    larguras[i]=tex.getWidth();
                    pixels[i]=new int[tex.getHeight()*tex.getWidth()];
                    for(int j=0;j<pixels[i].length;j++)pixels[i][j]=tex.getPixel(j%larguras[i],j/larguras[i]);
                }
            }
            malha=new float[n*15];materiais=new byte[n];
            for(int j=0;j<n;j++){
                int mat=in.readUnsignedByte();
                if(mat>=t)throw new IOException("Material inválido");
                materiais[j]=(byte)mat;
                for(int k=0;k<15;k++)malha[j*15+k]=in.readFloat();
            }
        }
        tela=new DynamicTexture("Diário 3D",W,H,true);
        Minecraft.getInstance().getTextureManager().register(ID,tela);
        System.out.println("[Diario3D] "+nome+" triângulos="+materiais.length);
    }

    private static boolean carregar(String id){
        uso=System.nanoTime();
        if(ativo!=null&&ativo.nome.equals(id))return true;
        try{
            ativo=null;
            ativo=new Diario3D(id);
            return true;
        }catch(Exception e){System.err.println("[Diario3D] "+id+" "+e);return false;}
    }

    public static void liberar(Minecraft mc){
        if(ativo!=null&&System.nanoTime()-uso>3_000_000_000L){
            mc.getTextureManager().release(ID);
            ativo=null;
        }
    }

    public static String preparar(FocusableTextWidget w){
        if(MODELOS.isEmpty())return null;
        Component texto=w.getMessage();
        String trecho=texto.visit((s,v)->s.getFont() instanceof FontDescription.Resource r&&FOTO.equals(r.id())
            &&MODELOS.containsKey(v)?Optional.of(v):Optional.empty(),Style.EMPTY).orElse(null);
        if(trecho==null)return null;
        String id=MODELOS.get(trecho);
        if(!carregar(id))return null;
        // A arte é uma sequência de avanço líquido zero. Manter os estilos e alvos de clique.
        MutableComponent novo=Component.empty();
        texto.visit((s,v)->{
            if(!(trecho.equals(v)&&s.getFont() instanceof FontDescription.Resource r&&FOTO.equals(r.id())))
                novo.append(Component.literal(v).setStyle(s));
            return Optional.empty();
        },Style.EMPTY);
        w.setMessage(novo);
        return id;
    }

    public static void desenhar(String id,FocusableTextWidget w,GuiGraphicsExtractor g,int mx){
        if(id==null||!carregar(id))return;
        int x=w.getX()+w.getPadding()+22,y=w.getY()+w.getPadding()+59;
        if(uso-ativo.ultimo>50_000_000L){
            float ang=(float)(.14*Math.sin(uso/1.55e9)+.10*Math.clamp((mx-x-70)/95f,-1f,1f));
            ativo.quadro(ang);
            ativo.ultimo=uso;
        }
        g.blit(RenderPipelines.GUI_TEXTURED,ID,x,y,0f,0f,W/3,H/3,W,H,W,H);
    }

    private void quadro(float ang){
        float c=(float)Math.cos(giro+ang),s=(float)Math.sin(giro+ang);
        float h=(float)Math.cos(altura),t=(float)Math.sin(altura);
        Arrays.fill(z,Float.POSITIVE_INFINITY);
        NativeImage img=tela.getPixels();
        img.fillRect(0,0,W,H,0);
        // O balanço leva naves e veículos para o lado. O meio da silhueta fica sempre no meio do visor.
        // Personagens e criaturas ficam como estão: o enquadramento deles é pelo rosto, não pela silhueta.
        float de=Float.MAX_VALUE,ate=-Float.MAX_VALUE;
        boolean veiculo=nome.startsWith("vl_")||nome.startsWith("ag_");
        if(veiculo)for(int j=0;j<malha.length;j+=5){
            float x=c*malha[j]+s*malha[j+2];
            de=Math.min(de,x);ate=Math.max(ate,x);
        }
        float meio=veiculo?(de+ate)/2:0;
        for(int i=0;i<materiais.length;i++){
            for(int k=0;k<15;k+=5){
                int j=i*15+k;
                float a=malha[j],b=malha[j+1],d=malha[j+2],p=-s*a+c*d;
                pontos[k]=W*.5f-3*(c*a+s*d-meio);
                pontos[k+1]=H*.5f-3*(h*b-t*p);
                pontos[k+2]=t*b+h*p;
                pontos[k+3]=malha[j+3];pontos[k+4]=malha[j+4];
            }
            triangulo(img,materiais[i]&255);
        }
        tela.upload();
    }

    private void triangulo(NativeImage img,int m){
        float[] p=pontos;
        float ax=p[5]-p[0],ay=p[6]-p[1],bx=p[10]-p[0],by=p[11]-p[1],det=ax*by-ay*bx;
        if(Math.abs(det)<.001f)return;
        int l=Math.max(0,(int)Math.min(p[0],Math.min(p[5],p[10]))),r=Math.min(W-1,(int)Math.max(p[0],Math.max(p[5],p[10])));
        int top=Math.max(0,(int)Math.min(p[1],Math.min(p[6],p[11]))),bottom=Math.min(H-1,(int)Math.max(p[1],Math.max(p[6],p[11])));
        if(l>r||top>bottom)return;
        int[] tex=pixels[m];int w=larguras[m],h=tex.length/w;
        float az=3*(p[7]-p[2]),bz=3*(p[12]-p[2]),nx=ay*bz-az*by,ny=az*bx-ax*bz;
        float luz=.73f+.35f*Math.max(0,(float)((.42*nx-.72*ny+.55*det)*Math.signum(det)/Math.sqrt(nx*nx+ny*ny+det*det)));
        for(int y=top;y<=bottom;y++)for(int x=l;x<=r;x++){
            float dx=x+.5f-p[0],dy=y+.5f-p[1],u=(dx*by-dy*bx)/det,v=(dy*ax-dx*ay)/det,a=1-u-v;
            if(a<-.00001f||u<-.00001f||v<-.00001f)continue;
            float d=a*p[2]+u*p[7]+v*p[12];
            int j=y*W+x;
            if(d>=z[j])continue;
            int tx=Math.clamp((int)((a*p[3]+u*p[8]+v*p[13])*w),0,w-1);
            int ty=Math.clamp((int)((a*p[4]+u*p[9]+v*p[14])*h),0,h-1);
            int cor=tex[ty*w+tx];
            if((cor>>>24)<16)continue;
            z[j]=d;
            img.setPixel(x,y,(cor&0xff000000)|Math.min(255,(int)(((cor>>16)&255)*luz))<<16
                |Math.min(255,(int)(((cor>>8)&255)*luz))<<8|Math.min(255,(int)((cor&255)*luz)));
        }
    }
}
