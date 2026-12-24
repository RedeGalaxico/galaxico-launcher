package br.com.galaxico.cliente.itens;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Animação visual local de uma empunhadura do pacote. Não envia comandos ao servidor. */
final class CorteIon {
    private static final Identifier BRANCO=Identifier.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png");
    // Poses no espaço da câmera (3 ângulos e 3 deslocamentos em pixels),
    // braço do avatar (3 ângulos), torso, inclinação e rotação da peça em 3ª pessoa.
    private static final float[] GUARDA={-36,11,13, 0,0,0, -21,0,8,0, 0,0};
    private static final float[][] FIM={
        {-31,11,69, -6.35f,-.65f,-1, -38,-38,-13,-18, 18,42},
        {-28,-13,-29, .42f,1.15f,.12f, -49,25,20,16, -23,-17},
        {-23,1,86, -5.1f,-1.36f,-.48f, -27,-42,-12,-20, 36,48},
        {-43,6,-56, -.34f,-.1f,-.92f, -33,37,16,20, -30,19},
        {-26,-9,53, -6.8f,1.37f,-.12f, -60,-40,-7,-17, 5,-17},
    };
    // Cada linha tem antecipação, passagem e desaceleração. O sexto liga o quinto ao segundo.
    private static final float[][][] CURVAS={
        {{-13,7,-26, .86f,2.52f,.38f,-79,28,24,19,-25,-36},
         {-43,8,17, -3.78f,2.1f,-2.9f,-91,-4,6,2,-9,7},
         {-28,18,78, -7.03f,-.38f,-1.32f,-49,-46,-16,-22,22,49}},
        {{-24,21,97,-6.73f,-1.05f,.29f,-31,-48,-19,-21,31,59},
         {-57,1,25,-3.16f,-.09f,-3.9f,-80,-9,3,-2,-3,18},
         {-20,-6,-36,.23f,1.94f,-.04f,-61,35,23,22,-31,-24}},
        {{-5,0,-4,-1.35f,4.73f,.38f,-124,9,17,13,-16,-48},
         {-54,14,34,-4.44f,2.3f,-3.96f,-89,-17,1,-4,27,9},
         {-32,8,92,-5.62f,-1.69f,-1.01f,-24,-50,-8,-24,43,54}},
        {{-19,-13,92,-7.6f,.22f,.35f,-54,-52,-17,-23,41,24},
         {-70,-7,5,-3.6f,.14f,-4.35f,-88,2,5,4,-7,31},
         {-32,4,-69,.81f,.31f,-.82f,-46,46,16,24,-44,28}},
        {{-34,-21,-85,.26f,-1.8f,.35f,-20,32,20,19,-48,29},
         {-62,-12,-7,-3.25f,-.18f,-4.25f,-78,-7,7,1,-12,12},
         {-13,-8,61,-7.3f,2.68f,-.02f,-79,-45,-14,-21,8,-27}},
        {{-9,7,36,-5.41f,3.25f,.3f,-107,-33,1,-15,11,-36},
         {-61,-7,3,-2.9f,1.32f,-3.52f,-93,7,6,3,-17,18},
         {-22,-12,-51,.72f,.36f,-.44f,-53,39,28,23,-34,4}}
    };
    // A mão livre aproxima-se do peito, equilibra a rotação do tronco e
    // descansa em uma posição diferente no fim de cada gesto.
    // Canais: deslocamento para dentro, altura e avanço.
    private static final float[][] CHEGADA={
        {-.24f,.23f,-.10f}, {.36f,.47f,.32f}, {-.36f,.34f,-.06f},
        {.48f,.31f,.48f}, {-.08f,.46f,.12f}
    };
    private static final float[][] PREPARO={
        {.57f,.81f,.54f},{-.48f,.41f,.32f},{.49f,.94f,.34f},
        {-.32f,.53f,.21f},{.68f,.41f,.67f},{-.29f,.87f,.06f}
    };
    private static final float[][] PASSAGEM={
        {-.34f,.46f,-.28f},{.42f,.69f,.55f},{-.48f,.32f,-.20f},
        {.61f,.49f,.63f},{-.4f,.72f,.01f},{.41f,.66f,.56f}
    };
    final org.joml.Vector4f livre=new org.joml.Vector4f();
    private final org.joml.Vector4f deLivre=new org.joml.Vector4f();
    private float disponivel;
    private void ate(float[] a,float w,float t){
        livre.set(livre.x+(a[0]-livre.x)*t,livre.y+(a[1]-livre.y)*t,
            livre.z+(a[2]-livre.z)*t,livre.w+(w-livre.w)*t);
    }
    private void acompanhar(float t){
        float[] a=PREPARO[passo-1], b=PASSAGEM[passo-1], c=CHEGADA[passo==6?1:passo-1];
        // A reação começa um pouco antes da passagem da mão principal.
        if(t<.20f){livre.set(deLivre);ate(a,1,Pegada.curva(t/.20f));}
        else if(t<.58f){livre.set(a[0],a[1],a[2],1);ate(b,1,Pegada.curva((t-.20f)/.38f));}
        else {livre.set(b[0],b[1],b[2],1);ate(c,.9f,Pegada.curva((t-.58f)/.42f));}
    }
    private static final float[] DURACAO={.524f,.474f,.609f,.498f,.576f,.534f};
    private final float[] atual=GUARDA.clone(),inicio=GUARDA.clone();
    private static final float[] MARCAS={0,.235f,.51f,.775f,1};
    float tempo,idade,acesa,progressoAnterior,gesto,semGolpe;
    int ultimoSinal,cor,passo;
    private boolean balancou,executando,pendente;
    private String anterior;
    final SabreNovo sabre=new SabreNovo();

    void reiniciar(){
        anterior=null;sabre.reiniciar();
        balancou=executando=pendente=false;
        gesto=idade=tempo=acesa=progressoAnterior=semGolpe=0;
        passo=ultimoSinal=0;livre.zero();deLivre.zero();disponivel=0;
        System.arraycopy(GUARDA,0,atual,0,12);
    }

    private void iniciar(){
        System.arraycopy(atual,0,inicio,0,12);deLivre.set(livre);
        passo=passo==6?3:passo+1;
        tempo=semGolpe=0;pendente=false;executando=true;
    }

    private float[] ponto(int n){
        if(n<=0)return inicio;
        if(n>=4)return FIM[passo==6?1:passo-1];
        return CURVAS[passo-1][n-1];
    }

    private void amostrar(float u){
        int j=u<MARCAS[1]?0:u<MARCAS[2]?1:u<MARCAS[3]?2:3;
        float t=(u-MARCAS[j])/(MARCAS[j+1]-MARCAS[j]),t2=t*t,t3=t*t2;
        float[] a=ponto(j-1),b=ponto(j),c=ponto(j+1),d=ponto(j+2);
        float antes=j==0?0:.5f*(t3-2*t2+t), depois=j==3?0:.5f*(t3-t2);
        for(int k=0;k<12;k++)
            atual[k]=b[k]+(c[k]-b[k])*(3*t2-2*t3)+(c[k]-a[k])*antes+(d[k]-b[k])*depois;
    }

    float disponibilidade(){return Pegada.curva(disponivel);}
    private static int sinal(Contexto c){
        String s=c.cmd==null?null:c.cmd.getString(4);
        if(s==null||s.isEmpty()||s.length()>3)return 0;
        int n=0;
        for(int j=0;j<s.length();j++){
            int dig=s.charAt(j)-'0';
            if(dig<0||dig>9)return 0;
            n=10*n+dig;
        }
        if(n>=202&&n<=206)return n-200;
        if(n>=100&&n<=172&&(n-100)%18==0)return 1+(n-100)/18;
        return 0;
    }
    void avancar(Instancia i,Contexto c,float dt){
        String nome=c.itemModel.getPath();
        if(!nome.equals(anterior)){reiniciar();anterior=nome;}
        idade+=dt;tempo+=dt;
        Float nivel=c.cmd==null?null:c.cmd.getFloat(0);
        Integer tinta=c.cmd==null?null:c.cmd.getColor(0);
        cor=tinta==null?0x44eaff:tinta&0xffffff;
        float alvo=nivel==null?0:Math.clamp(nivel/8,0,1);
        acesa+=Math.clamp(alvo-acesa,-dt*5.4f,dt*4.7f);
        boolean comecou=c.golpe&&(!balancou||c.progressoGolpe+.2f<progressoAnterior);
        progressoAnterior=c.progressoGolpe;
        balancou=c.golpe;
        semGolpe+=dt;
        disponivel=Math.clamp(disponivel+dt*(i.outraOcupada?-12f:7f),0,1);
        int evento=sinal(c);
        boolean aviso=evento>0&&evento!=ultimoSinal;
        ultimoSinal=evento;
        // Os avisos remotos podem repetir um movimento local. O primeiro sinal inicia
        // a transição, o segundo só confirma. Em sequência rápida, preservar uma ligação.
        if(comecou||aviso&&(passo==0||semGolpe>.36f)){
            if(!executando)iniciar();
            else if(comecou||tempo>.32f)pendente=true;
        }
        if(executando){
            float u=Math.min(1,tempo/DURACAO[passo-1]);
            amostrar(u);acompanhar(u);
            gesto=Pegada.curva(u/.23f)*(1-Pegada.curva((u-.76f)/.24f));
            if(u>=1){
                executando=false;
                if(pendente)iniciar();
            }
        }else if(passo!=0&&semGolpe>=5f){
            // A curva começa após cinco segundos sem um novo comando. Se o jogador
            // interromper a volta, iniciar() guarda a pose exata que ainda está na tela.
            float t=Pegada.curva((semGolpe-5f)/.78f);
            float[] fim=ponto(4);
            for(int k=0;k<12;k++)atual[k]=fim[k]+(GUARDA[k]-fim[k])*t;
            float[] a=CHEGADA[passo==6?1:passo-1];
            livre.set(a[0],a[1],a[2],.9f).mul(1-t);
            if(t>=1)passo=0;
        }
        float pulso=(float)Math.sin(idade*1.93f)*(1-gesto);
        var g=i.g;
        var f=i.fim;
        int o=9*g.ossoFp,b=9*g.ossoBracoD,t=9*g.ossoTp;
        System.arraycopy(atual,0,f,o,6);
        f[o+2]+=pulso*.68f;
        f[o+4]+=pulso*.102f;
        System.arraycopy(atual,6,f,b,3);
        f[g.ossoCorpo*9+1]=atual[9];
        f[t]=atual[10];f[t+2]=atual[11];
        sabre.avancar(c,alvo,gesto,dt);
    }

    /** Faixa curta entre posições sucessivas no espaço da câmera. */
    static final class Rastro {
        final Vector3f[] pontos=new Vector3f[20];
        final long[] tempos=new long[10];
        int qtd;
        Rastro(){for(int i=0;i<pontos.length;i++)pontos[i]=new Vector3f();}
    }
    void desenhar(Quadro q,PoseStack p,SubmitNodeCollector fila,int luz){
        if(sabre.serve)sabre.desenhar(p,fila,luz,q.primeira,q.registrar,0,false);
        else{
            p.pushPose();
            p.translate(8,8,8);
            p.scale(16,16,16);
            q.modeloIon.submit(p,fila,luz,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,0);
            p.popPose();
        }
        // A lâmina e seu halo já vêm do pacote. O rastro só existe durante o gesto.
        if(sabre.serve||!q.primeira||!q.registrar)return;
        var trilha=q.rastro;
        if(acesa<.8f||!executando||gesto<.14f||!Itens3D.efeitosLigados()){
            trilha.qtd=0;return;
        }
        long agora=System.nanoTime();
        var pose=p.last().pose();
        if(agora-trilha.tempos[0]>95_000_000L)trilha.qtd=0;
        if(trilha.qtd==0||agora-trilha.tempos[0]>7_000_000L){
            trilha.qtd=Math.min(10,trilha.qtd+1);
            for(int k=trilha.qtd-1;k>=1;k--){
                trilha.pontos[2*k].set(trilha.pontos[2*k-2]);
                trilha.pontos[2*k+1].set(trilha.pontos[2*k-1]);
                trilha.tempos[k]=trilha.tempos[k-1];
            }
        }
        trilha.tempos[0]=agora;
        pose.transformPosition(8,9,8,trilha.pontos[0]);
        pose.transformPosition(8,24,8,trilha.pontos[1]);
        if(trilha.qtd<2)return;
        int corLuz=cor;
        fila.order(2).submitCustomGeometry(new PoseStack(),RenderTypes.entityTranslucentEmissive(BRANCO),(mat,out)->{
            for(int k=1;k<trilha.qtd;k++){
                float alpha=Math.max(0,1-(agora-trilha.tempos[k])*1e-9f/.082f);
                if(alpha==0)break;
                for(int v=0;v<4;v++){
                    int n=2*k+(v<2?-2:0)+(v==1||v==2?1:0);
                    var ponto=trilha.pontos[n];
                    int a=(int)((n%2==0?12:84)*alpha*alpha);
                    out.addVertex(ponto.x,ponto.y,ponto.z,corLuz|(a<<24),.5f,.5f,0,0xf000f0,0,0,1);
                }
            }
        });
    }
}
