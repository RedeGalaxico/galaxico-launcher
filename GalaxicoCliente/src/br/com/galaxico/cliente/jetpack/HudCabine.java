package br.com.galaxico.cliente.jetpack;

import static br.com.galaxico.cliente.jetpack.Instrumentos.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import java.util.*;

/** Lê somente as três linhas da cabine emitidas por ShipHud. As demais barras
 * continuam no extrator do jogo, inclusive quando há um chefe na mesma área. */
public final class HudCabine {
    public record Resultado(Collection<LerpingBossEvent> outras, int base){}
    private static final String PREF="galaxico.cockpit.";
    private static final int BORDA=0xff295367, BASE=0xf20a1924, TEXTO=0xffcae5ed;
    private static TranslatableContents linha(Component c) {
        if(c.getContents() instanceof TranslatableContents t&&t.getKey().startsWith(PREF)){
            String key=t.getKey().substring(PREF.length());
            if(key.startsWith("cabine.")||key.startsWith("banco.")||key.startsWith("rota."))return t;
        }
        for(var s:c.getSiblings()){
            var v=linha(s);if(v!=null)return v;
        }
        return null;
    }
    private static String campo(Object v) {
        String t=v instanceof Component c?c.getString():String.valueOf(v);
        int i=t.length();while(i>0&&t.charAt(i-1)>=0xf800&&t.charAt(i-1)<=0xf808)i--;
        return t.substring(0,i).strip();
    }
    private static int tinta(Object v,int padrao) {
        if(v instanceof Component c&&c.getStyle().getColor()!=null)return 0xff000000|c.getStyle().getColor().getValue();
        return padrao;
    }
    private static final class Horizonte extends Tela {
        final GuiGraphicsExtractor g; final int x0,y0;
        Horizonte(GuiGraphicsExtractor g,int x,int y){this.g=g;x0=x;y0=y;}
        @Override void bloco(float x,float y,float w,float h,int cor){
            int a=Math.round(x*.62f),b=Math.round(y*.625f);
            int c=Math.round((x+w)*.62f),d=Math.round((y+h)*.625f);
            if(c<=a&&w>=1.2f)c=a+1;
            if(d<=b&&h>=1.2f)d=b+1;
            if(c>a&&d>b)g.fill(x0+a,y0+b,x0+c,y0+d,cor);
        }
        @Override void texto(String t,float x,float y,float tamanho,int cor){
            var font=Minecraft.getInstance().font;
            int cx=x0+31,cy=y0+30;
            int px=font.width(t)/2;
            g.fill(cx-px-2,cy-1,cx+px+2,cy+9,FUNDO);
            g.text(font,t,cx-px,cy,cor,false);
        }
    }
    private static void texto(GuiGraphicsExtractor g,String t,int x,int y,int cor){
        g.text(Minecraft.getInstance().font,t,x,y,cor,false);
    }
    private static void centro(GuiGraphicsExtractor g,String t,int x,int y,int cor){
        texto(g,t,x-Minecraft.getInstance().font.width(t)/2,y,cor);
    }
    private static String cortar(String s,int px){
        var font=Minecraft.getInstance().font;
        if(font.width(s)<=px)return s;
        return font.plainSubstrByWidth(s,Math.max(px-6,0))+"…";
    }
    static int desenhar(GuiGraphicsExtractor g,Leitura d,Object[] topo,Object[] banco,Object[] rota){
        var mc=Minecraft.getInstance();var font=mc.font;
        boolean primeira=mc.options.getCameraType().isFirstPerson();
        int largura=Math.min(g.guiWidth()-8,242),cx=g.guiWidth()/2,x=cx-largura/2,fim=x+largura;
        String nome=campo(topo[0]),estado=campo(topo[1]);
        // Último argumento do medidor de velocidade. A escala considera o conjunto real dos motores e o impulsor.
        Object medidor=banco[banco.length-1];
        String chave=medidor instanceof Component barra && barra.getContents() instanceof TranslatableContents escala?escala.getKey():"";
        ReguaOrbital.atualizar(estado,chave,System.nanoTime());
        int i=banco.length-4;
        String casco=campo(banco[i]),comb=i==2?campo(banco[0]):"";
        String coord=campo(rota[0]),aviso=campo(rota[1]);
        int ponto=coord.indexOf('·');
        if(ponto>=0&&ponto<5)coord=coord.substring(ponto+1).strip();
        else if(coord.indexOf(' ')>0&&coord.indexOf(' ')<=2)coord=coord.substring(coord.indexOf(' ')+1).strip();
        if(primeira&&(aviso.startsWith("Vy ")||aviso.startsWith("V↑ ")))aviso="";
        int y=4, faixa=primeira?0:44;
        boolean dois=!aviso.isBlank()&&font.width(coord)+font.width(aviso)+22>largura;
        int h=faixa+26+(dois?10:0);
        if(!previa)ultima=h;
        g.nextStratum();
        g.fill(x,y,fim,y+h,BASE);
        g.fill(x+2,y,fim-2,y+1,BORDA);g.fill(x+2,y+h-1,fim-2,y+h,BORDA);
        g.fill(x,y,x+2,y+5,CIANO);g.fill(fim-2,y,fim,y+5,CIANO);
        int ponta=fim-6;
        String hull="CASCO "+casco;
        ponta-=font.width(hull);texto(g,hull,ponta,y+3,tinta(banco[i],0xffacb7f0));
        if(!comb.isBlank()){
            ponta-=font.width(comb)+9;texto(g,comb,ponta,y+3,tinta(banco[0],CIANO));
        }
        int livre=ponta-x-18-font.width(estado);
        String a=cortar(nome,livre);
        texto(g,a,x+6,y+3,BRANCO);
        texto(g,estado,x+12+font.width(a),y+3,tinta(topo[1],0xff78f5b1));
        int topoY=y+13;
        g.fill(x+4,topoY-1,fim-4,topoY,BORDA);
        if(!primeira){
            int esq=(x+cx-32)/2,dir=(fim+cx+32)/2;
            new Horizonte(g,cx-31,topoY+1).horizonte(d);
            centro(g,d.re()?"RÉ":"VELOC.",esq,topoY+5,OURO);
            centro(g,"RUMO",dir,topoY+5,CIANO);
            String velocidade=d.kmh()+" km/h";
            String angulo=(d.graus()<10?"00":d.graus()<100?"0":"")+d.graus()+"° "+d.ponto();
            centro(g,velocidade,esq,topoY+18,BRANCO);
            centro(g,angulo,dir,topoY+18,BRANCO);
            int segmentos=ReguaOrbital.segmentos(d.kmh(),System.nanoTime());
            for(int j=0;j<18;j++){
                int tx=esq-27+3*j;
                g.fill(tx,topoY+(j%3==0?30:32),tx+2,topoY+36,j<segmentos?OURO:MOLDURA);
            }
            for(int j=-5;j<=5;j++){
                int m=(int)(d.rumo()/10)+j,tx=dir+Math.round((m*10-d.rumo())*.55f);
                if(Math.abs(tx-dir)<28)g.fill(tx,topoY+30,tx+1,topoY+(m%3==0?36:33),CIANO);
            }
            g.fill(dir-1,topoY+29,dir+2,topoY+37,OURO);
            g.fill(x+4,topoY+42,fim-4,topoY+43,BORDA);
        }
        int rod=topoY+faixa+1;
        texto(g,cortar(coord,largura-12),x+6,rod,CIANO);
        if(!aviso.isEmpty()){
            String t=cortar(aviso,largura-12);
            texto(g,t,dois?x+6:fim-6-font.width(t),rod+(dois?10:0),tinta(rota[1],TEXTO));
        }
        return y+h+11;
    }
    private static boolean previa;
    private static int ultima=80;
    /** Altura do último painel desenhado pelo jogo. */
    public static int desenhada(){return ultima;}
    /** Altura do painel: com a câmera de fora ele traz também o horizonte. */
    public static int altura(){return Minecraft.getInstance().options.getCameraType().isFirstPerson()?36:80;}
    /** Prévia do editor de HUDs, com a rota e o aviso em linhas separadas. */
    public static void amostra(GuiGraphicsExtractor g){
        previa=true;
        try{desenhar(g,new Leitura(148,false,42,.12f,.05f,.98f),new Object[]{"Vagalume","Em voo"},
            new Object[]{"84,0/120 UF","","96%","","148 km/h",""},
            new Object[]{"NE · X 1240 / Z -380 / Y 212","F pousa · Sprint turbo · Rota até Náris"});}finally{previa=false;}
    }
    public static Resultado extrair(GuiGraphicsExtractor g,Collection<LerpingBossEvent> barras) {
        var d=local();
        if(d==null||barras.size()<3)return null;
        Object[] topo=null,banco=null,rota=null;
        var outras=new ArrayList<LerpingBossEvent>();
        for(var barra:barras){
            var t=linha(barra.getName());
            if(t==null){outras.add(barra);continue;}
            String k=t.getKey().substring(PREF.length());
            if(k.startsWith("cabine."))topo=t.getArgs();
            else if(k.startsWith("banco."))banco=t.getArgs();
            else rota=t.getArgs();
        }
        if(topo==null||topo.length!=2||banco==null||(banco.length!=4&&banco.length!=6)
                ||rota==null||rota.length!=2||outras.size()!=barras.size()-3)return null;
        return new Resultado(outras,desenhar(g,d,topo,banco,rota));
    }
}

