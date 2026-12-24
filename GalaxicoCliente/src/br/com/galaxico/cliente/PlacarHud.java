package br.com.galaxico.cliente;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.*;
import java.awt.Font;
public final class PlacarHud {
 static final Identifier id=Identifier.parse("galaxico:placar");
 static BufferedImage base;
 static Font sinal;
 static DynamicTexture tx;
 static String[] ultimo;
 static boolean falha;
 static BufferedImage folha;
 static float escala(int largura,int altura){return Math.min(1f,Math.min(altura/300f,largura/480f));}
 static String[] valores(){return ultimo;}
 static Font sinal(){
  if(sinal==null)try(var fonte=PlacarHud.class.getResourceAsStream("/assets/galaxico/placar/sinal.ttf")){sinal=Font.createFont(Font.TRUETYPE_FONT,fonte);}
  catch(Exception e){sinal=new Font(Font.MONOSPACED,Font.BOLD,16);}
  return sinal;
 }
 /** Ícones do placar na qualidade em uso, também para o painel do TAB. */
 static BufferedImage folha()throws Exception{
  if(folha==null)try(var in=PlacarHud.class.getResourceAsStream("/assets/galaxico/textures/hud/placar.png")){folha=ImageIO.read(in);}
  return folha;
 }
 static void texto(Graphics2D g,String t,int x,int y,int max,int tamanho,int cor,boolean direita,boolean pixel){
  Font f=pixel?sinal:new Font("Bahnschrift",Font.BOLD,tamanho);
  do{g.setFont(f.deriveFont((float)tamanho--));}while(g.getFontMetrics().stringWidth(t)>max&&tamanho>8);
  var m=g.getFontMetrics();g.setColor(new Color(cor));g.drawString(t,x-(direita?m.stringWidth(t):0),y+(m.getAscent()-m.getDescent())/2);
 }
 static void aplicarIcones(BufferedImage fundo,BufferedImage folha){
  int n=folha.getWidth()/24;
  if(n<2||n>4||folha.getHeight()!=63*n)throw new IllegalArgumentException("Folha de ícones");
  var g=fundo.createGraphics();
  g.setComposite(AlphaComposite.Src);
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
  g.drawImage(folha,16,22,112,94,0,0,24*n,18*n,null);
  int[] ys={282,328,419,465,511};
  for(int i=0;i<ys.length;i++){
   int y=(18+9*i)*n;
   g.drawImage(folha,23,ys[i]-18,59,ys[i]+18,0,y,9*n,y+9*n,null);
  }
  g.dispose();PlacarHud.folha=folha;TabHud.esquecerIcones();
 }
 static void carregarIcones()throws Exception{
  var recurso=Minecraft.getInstance().getResourceManager().getResource(Identifier.parse("galaxico:textures/hud/placar.png"));
  if(recurso.isPresent()&&TexturasProntas.preparada(recurso.get().sourcePackId())){
   try(var in=recurso.get().open()){
    aplicarIcones(base,ImageIO.read(in));return;
   }catch(Exception ex){System.err.println("[GX_PLACAR] Usando ícones locais");}
  }
  try(var in=PlacarHud.class.getResourceAsStream("/assets/galaxico/textures/hud/placar.png")){
   aplicarIcones(base,ImageIO.read(new java.io.ByteArrayInputStream(HudQualidade.selecionar(in.readAllBytes()))));
  }
 }
 static void criar(String[] v)throws Exception{
  if(base==null){
   try(var arq=PlacarHud.class.getResourceAsStream("/assets/galaxico/placar/base.png");var fonte=PlacarHud.class.getResourceAsStream("/assets/galaxico/placar/sinal.ttf")){
    base=ImageIO.read(arq);sinal=Font.createFont(Font.TRUETYPE_FONT,fonte);
   }
   carregarIcones();
   tx=new DynamicTexture("Placar Galáxico",388,612,true);
   Minecraft.getInstance().getTextureManager().register(id,tx);
  }
  var foto=new BufferedImage(388,612,BufferedImage.TYPE_INT_ARGB);
  var g=foto.createGraphics();g.setComposite(AlphaComposite.Src);g.drawImage(base,0,0,null);g.setComposite(AlphaComposite.SrcOver);
  g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  int claro=0xfff1d5,menta=0x78f5b1;
  texto(g,v[0].replace(" ","   ·   "),123,85,233,20,0xc2d7dd,false,false);
  texto(g,v[1],89,152,196,26,claro,false,false);
  String cargo=v[2].toLowerCase(java.util.Locale.ROOT);
  texto(g,v[2],89,184,195,21,cargo.contains("vip")?0xffbe53:cargo.contains("moder")?0x48dbf1:cargo.equals("player")?claro:menta,false,false);
  texto(g,"NV. "+v[3],361,166,61,18,menta,true,true);
  int[] y={282,328,419,465,511};
  for(int i=0;i<5;i++)texto(g,v[4+i],361,y[i],i==1?108:187,24,i==0?0xffbe53:i==2?menta:claro,true,false);
  g.dispose();var pix=tx.getPixels();
  for(int j=0;j<612;j++)for(int i=0;i<388;i++)pix.setPixel(i,j,foto.getRGB(i,j));
  tx.upload();ultimo=v;
 }
 private static final String[] AMOSTRA={"24/12/2026 20:30","Explorador","Player","12","1.250","3","Náris","8","42","5"};
 static boolean vivo(){return !falha&&TabHud.ativo(Minecraft.getInstance());}
 /** Prévia do editor: mesma arte, com valores de exemplo. */
 static void amostra(GuiGraphicsExtractor g,int x,int y,int w,int h){
  var mc=Minecraft.getInstance();if(falha)return;
  try{
   var v=AMOSTRA.clone();v[1]=mc.player.getGameProfile().name();
   if(!Arrays.equals(v,ultimo))criar(v);
   pintar(g,mc,x,y,w,h,w/129f);
  }catch(Exception|LinkageError e){falha=true;e.printStackTrace();}
 }
 private static void pintar(GuiGraphicsExtractor g,Minecraft mc,int x,int y,int w,int h,float scale){
   g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0f,0f,w,h,388,612,388,612);
   int face=Math.round(16*scale),fx=x+Math.round(9*scale),fy=y+Math.round(48*scale);
   g.fill(fx-2,fy-2,fx+face+2,fy+face+2,0xff35474c);
   g.fill(fx-1,fy-1,fx+face+1,fy+face+1,0xff050a0e);
   PlayerFaceExtractor.extractRenderState(g,mc.player.getSkin(),fx,fy,face);
 }
 public static boolean desenhar(GuiGraphicsExtractor g){
  var mc=Minecraft.getInstance();
  if(falha||mc.player==null||mc.level==null)return false;
  var board=mc.level.getScoreboard();var obj=board.getDisplayObjective(DisplaySlot.SIDEBAR);
  if(obj==null||!"gx_placar".equals(obj.getName()))return false;
  try{
   String[] v=new String[10];
   for(var line:board.listPlayerScores(obj)){
    int n=10-line.value();if(n<0||n>=10||line.display()==null)continue;
    var text=line.display().getString();int sep=text.indexOf(": ");
    v[n]=sep<0?text:text.substring(sep+2);
   }
   for(String str:v)if(str==null)return false;
   if(!Arrays.equals(v,ultimo))criar(v);
   float scale=escala(g.guiWidth(),g.guiHeight());
   int w=Math.round(129*scale),h=Math.round(204*scale),x=g.guiWidth()-w-8,y=(g.guiHeight()-h)/2;
   Huds.PLACAR.abrir(g);
   try{pintar(g,mc,x,y,w,h,scale);
   }finally{Huds.PLACAR.fechar(g);}
   return true;
  }catch(Exception|LinkageError e){falha=true;e.printStackTrace();return false;}
 }
}