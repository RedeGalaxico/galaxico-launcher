package br.com.galaxico.cliente.itens;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Malha GXJ1 de uma empunhadura ou de um cristal. Y aponta para baixo e +Z é a frente.
 * Primeiro valor de cada face: 0 fosca, 1 acesa, 2 vidro (alfa da textura), 3 acesa com a cor do cristal.
 */
final class SabreModelo {
    static final int QUAD=24;
    static final class Osso{String n;int pai;float[] p;}
    static final class Mov{String t,v;int o,i;float[] r,p,eixo;float de,ate=1,amp0,amp1,hz0,hz1,v0,v1,fase,a;}
    static final class Luz{String v;int o,n;float hz=.6f,min=1,fase;}
    static final class Unica{String nome,de,quando;int quadros=1;float taxa=.3f,sopro,leque,atrito=.92f,gira,pisca,balanco,gravidade,alfa=1;Orbita orbita;float[] vida={16,26},tam={1,.4f};float[][] cores={{255,255,255}};boolean cristal,sorteia,reto;}
    static final class Orbita{float raio,vel;}
    static final class Emissor{String nome;int o;float[] p,ate,dir={0,-1,0};float raio;}
    static final class Lamina{float[] p;float comp,meia;}
    static final class Soquete{float[] p,vem;float k,desce,giro;}
    static final class Dados{Osso[] ossos;Mov[] mov;Luz[] luzes;Unica[] unicas;Emissor[] emissores;float escala;float[] centro,pegada;float[][] cores;Lamina lamina;Soquete soquete;boolean escura;}
    /** catalogo.json: nome do item no servidor -> peça, e cor do cristal -> peça. Gerado por _gerador/mod.js. */
    private static final class Catalogo{Map<String,String> punhos,cristais,cores;}

    final Identifier textura;
    final Dados d;
    final float[][] faces;
    final Luz[] luz;
    final Emissor[] emissor;

    /** Altura do meio da peça e altura total, em unidades da malha. */
    final float meio,altura;

    private static final Map<String,SabreModelo> PECAS=new HashMap<>();
    private static Catalogo catalogo;
    private static Catalogo catalogo(){
        if(catalogo==null)try(var e=Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("galaxico_sabres","catalogo.json"))){
            catalogo=new Gson().fromJson(new String(e.readAllBytes(),StandardCharsets.UTF_8),Catalogo.class);
        }catch(IOException erro){throw new IllegalStateException("[Galáxico] catálogo dos sabres ilegível",erro);}
        return catalogo;
    }
    private static SabreModelo peca(String id){return id==null?null:PECAS.computeIfAbsent(id,SabreModelo::new);}
    private static String nome(Identifier modelo){String c=modelo.getPath();return c.substring(c.lastIndexOf('/')+1);}
    /** Peças pelo modelo do item. Nulo quando o item não é do conjunto. */
    static SabreModelo punho(Identifier modelo){return modelo==null||!modelo.getNamespace().equals("ecoitems")?null:peca(catalogo().punhos.get(nome(modelo)));}
    static SabreModelo cristal(Identifier modelo){return modelo==null||!modelo.getNamespace().equals("ecoitems")?null:peca(catalogo().cristais.get(nome(modelo)));}
    static SabreModelo cristal(String cor){return peca(catalogo().cristais.get("cristal_ionico_"+cor));}
    static SabreModelo cristal(int cor){return peca(catalogo().cores.get(Integer.toString(cor&0xffffff)));}
    static void esquecer(){PECAS.clear();catalogo=null;SabreParado.esquecer();}

    private SabreModelo(String id){
        textura=Identifier.fromNamespaceAndPath("galaxico_sabres","textures/"+id+".png");
        try(var e=new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager()
            .open(Identifier.fromNamespaceAndPath("galaxico_sabres","malhas/"+id+".gxs")),1<<16))){
            if(!"GXJ1".equals(new String(e.readNBytes(4),StandardCharsets.US_ASCII)))throw new IOException("formato");
            d=new Gson().fromJson(new String(e.readNBytes(e.readInt()),StandardCharsets.UTF_8),Dados.class);
            faces=new float[d.ossos.length][];
            for(int i=0;i<faces.length;i++){
                faces[i]=new float[e.readInt()*QUAD];
                for(int k=0;k<faces[i].length;k++)faces[i][k]=e.readFloat();
            }
        }catch(IOException erro){throw new IllegalStateException("[Galáxico] sabre ilegível "+id,erro);}
        float lo=1e9f,hi=-1e9f;
        for(var f:faces)for(int q=0;q<f.length;q+=QUAD)for(int v=q+5;v<q+QUAD;v+=5){lo=Math.min(lo,f[v]);hi=Math.max(hi,f[v]);}
        meio=(lo+hi)/2;altura=hi-lo;
        luz=new Luz[faces.length];
        for(var l:d.luzes)luz[l.o]=l;
        emissor=new Emissor[d.unicas.length];
        for(int i=0;i<emissor.length;i++)for(var x:d.emissores)if(x.nome.equals(d.unicas[i].de))emissor[i]=x;
    }
}
