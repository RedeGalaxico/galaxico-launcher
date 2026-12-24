package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.armadura.Desenho;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Braços em primeira pessoa quando as mãos estão vazias: seguem a mesma pose do corpo e vestem a manga da armadura. */
public final class PrimeiraPessoa {
    private static final float PX = 1 / 16f;

    private PrimeiraPessoa() {}

    /** Devolve false quando o jogo deve desenhar o braço original. */
    public static boolean desenhar(AvatarRenderState s, boolean outraVazia, float escondido, PoseStack pilha, SubmitNodeCollector fila, int claridade) {
        var pose = ((Vestido) s).galaxico$pose();
        if (!Opcoes.primeiraPessoa || pose == null || s.isInvisible || s.isSpectator) return false;
        int mestra = s.mainArm == HumanoidArm.RIGHT ? 0 : 1;
        braco(s, pose, mestra, escondido, pilha, fila, claridade);
        if (outraVazia) braco(s, pose, 1 - mestra, 0, pilha, fila, claridade);
        return true;
    }

    private static void braco(AvatarRenderState s, Pose pose, int lado, float escondido, PoseStack pilha, SubmitNodeCollector fila, int claridade) {
        int i = Pose.MAO + lado * Pose.MAO_TAM, sinal = lado == 0 ? 1 : -1;
        var v = pose.v;
        var mao = new Vector3f(v[i] * sinal, v[i + 1] - escondido * .6f, v[i + 2]);
        var rumo = new Vector3f(v[i + 3] * sinal, v[i + 4], v[i + 5]).normalize();
        desenharBraco(s, lado, mao, rumo, (float) Math.toRadians(v[i + 6]) * sinal, pilha, fila, claridade,1f);
    }

    /** Quanto o item comum sobe e entra na tela quando o mod desenha a mão (x para o centro, y para cima, z para trás). */
    public static float[] ERGUE = {.10f, .19f, .02f}, ERGUE_BLOCO = {.14f, .30f, .0f};
    /** O bloco do jogo em 1ª pessoa cobriria a mão: com a mão do mod ele fica um pouco menor. */
    public static float ESCALA_BLOCO = .7f;

    /** Item comum (sem .gxi) é desenhado pelo jogo com a mão do mod: sobe e entra para a mão aparecer. */
    /** Bloco sólido: na 1ª pessoa o jogo o desenha grande, então sobe mais e a mão o segura pelo lado. */
    static boolean bloco(net.minecraft.world.item.ItemStack item) {
        return item.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().isSolid();
    }

    public static boolean comMao(AvatarRenderState s, net.minecraft.world.item.ItemStack item) {
        return Opcoes.primeiraPessoa && s != null && !s.isInvisible && !s.isSpectator && !item.isEmpty()
            && !item.is(net.minecraft.world.item.Items.FILLED_MAP) && !br.com.galaxico.cliente.itens.Itens3D.temModelo(item);
    }

    /**
     * Antes do jogo desenhar o item comum: sobe o item até a altura das mãos do mod e soma o balanço do passo (lado, pisada e
     * rolagem em torno da mão, só na mão principal).
     */
    public static void posicionar(AvatarRenderState s, boolean principal, net.minecraft.world.item.ItemStack item, PoseStack pilha) {
        float sinal = (principal ? s.mainArm : s.mainArm.getOpposite()) == HumanoidArm.RIGHT ? 1 : -1;
        boolean bloco = bloco(item);
        var e = bloco ? ERGUE_BLOCO : ERGUE;
        pilha.translate(-e[0] * sinal, e[1], e[2]);
        var pose = ((Vestido) s).galaxico$pose();
        if (Opcoes.animacoes && pose != null && !s.isUsingItem) balanco(pose.v, arco&&!principal?1:sinal, pilha,1);
        if (bloco) {
            // encolhe em volta do ponto onde o jogo desenha o item
            pilha.translate(.56f * sinal, -.52f, -.72f);
            pilha.scale(ESCALA_BLOCO, ESCALA_BLOCO, ESCALA_BLOCO);
            pilha.translate(-.56f * sinal, .52f, .72f);
        }
    }

    private static void balanco(float[] v,float lado,PoseStack pilha,float peso) {
        float frente=v[Pose.AVANCO_MAO]*lado*peso;
        // Uma pegada com item conserva mais estabilidade que o punho livre.
        float ritmo=v[Pose.CORRIDA];
        int j=Pose.MAO+(lado<0?Pose.MAO_TAM:0);
        float altura=.53f*frente*(1-ritmo)+.59f*(v[j+1]+.325f)*ritmo*peso;
        float profundidade=-.89f*frente*(1-ritmo)+.72f*(v[j+2]+.615f)*ritmo*peso;
        pilha.translate(frente*(.37f-.25f*ritmo)*lado+v[Pose.BALANCO]*lado*peso,
            altura+v[Pose.BALANCO+1]*peso,profundidade);
    }

    /** Ajuste do ponto da mão, no espaço da pilha logo antes do desenho do item (já com golpe, troca e balanço). */
    public static float[] AJUSTE_ITEM = {.0f, -.06f, .04f}, AJUSTE_BLOCO = {.03f, -.29f, .03f};

    /**
     * Item comum (sem .gxi) em primeira pessoa: desenha o braço do jogador com a mão no item. O ponto vem da pilha no instante em que
     * o jogo desenha o item, então a mão acompanha golpe, troca de item, uso e o balanço do passo.
     */
    public static void maoNoItem(AvatarRenderState s, boolean principal, net.minecraft.world.item.ItemStack item, net.minecraft.client.renderer.item.ItemStackRenderState desenho,
                                 PoseStack pilha, SubmitNodeCollector fila, int claridade) {
        if (!comMao(s, item)) return;
        var braco = principal ? s.mainArm : s.mainArm.getOpposite();
        int lado = !principal&&arco?0:braco == HumanoidArm.RIGHT ? 0 : 1;
        float sinal = lado == 0 ? 1 : -1;
        boolean bloco = bloco(item);
        var a = bloco ? AJUSTE_BLOCO : AJUSTE_ITEM;
        var palma = new Vector3f(a[0] * sinal, a[1], a[2]);
        segurar(lado, pilha.last().pose().transformPosition(new Vector3f(palma)), fila, claridade);
        if (!bloco) encostar(palma, desenho, pilha);
    }

    /** Peça pequena ou mais alta que a mão: leva o item, só o necessário, até a palma entrar um pouco na caixa dele. */
    private static void encostar(Vector3f palma, net.minecraft.client.renderer.item.ItemStackRenderState desenho, PoseStack pilha) {
        var c = br.com.galaxico.cliente.itens.ItensChao.limites(desenho);
        if (c == null) return;
        float x = falta(palma.x, (float) c.minX, (float) c.maxX), y = falta(palma.y, (float) c.minY, (float) c.maxY),
            z = falta(palma.z, (float) c.minZ, (float) c.maxZ);
        if (x != 0 || y != 0 || z != 0) pilha.translate(x, y, z);
    }

    private static float falta(float ponto, float de, float ate) {
        float dentro = Math.min(.06f, (ate - de) * .25f);
        return ponto - Math.clamp(ponto, de + dentro, ate - dentro);
    }

    // ------------------------------------------------------------------ mãos presas a um item 3D

    private static final PoseStack BASE = new PoseStack();
    private static final Matrix4f INVERSA = new Matrix4f();
    private static AvatarRenderState avatarBase;
    private static float escondidoBase;
    public static int visiveis;
    private static boolean arco;
    private static final Vector3f[] ultima={new Vector3f(),new Vector3f()};
    private static final Vector3f[] ultimoRumo={new Vector3f(),new Vector3f()};
    private static final long[] largou={0,0};
    public static void iniciarQuadro(PoseStack pilha,AvatarRenderState jogador,boolean arcoNaEsquerda){
        visiveis=0;arco=arcoNaEsquerda;base(pilha,jogador,0);
    }
    private static Pose poseDoCorpo(){
        return avatarBase==null?null:((Vestido)avatarBase).galaxico$pose();
    }
    public static Vector3f repouso(int lado){
        int sinal=lado==0?1:-1;
        var p=poseDoCorpo();
        int j=Pose.MAO+lado*Pose.MAO_TAM;
        if(p==null||p.v[j+2]>-.08f)return lado==0?new Vector3f(.40f,-.375f,-.66f):new Vector3f(-.43f,-.45f,-.63f);
        float y=p.v[j+1],z=p.v[j+2];
        // Amortecimento somente na borda inferior da câmera durante a passada.
        float margem=(.72f-.035f*p.v[Pose.PASSADA]+.35f*p.v[Pose.CORRIDA])*z;
        if(y<margem)y=margem-.012f*(1-(float)Math.exp((y-margem)/.012f));
        return new Vector3f(sinal*p.v[j],y,z);
    }
    public static float passoArco(){var p=poseDoCorpo();return p==null?0:p.v[Pose.PASSADA];}
    public static void passo(PoseStack pilha,float lado){passo(pilha,lado,1);}
    public static void passo(PoseStack pilha,float lado,float peso){
        var p=poseDoCorpo();
        if(p!=null&&Opcoes.animacoes&&peso>0)balanco(p.v,lado,pilha,peso);
    }

    public static void concluir(AvatarRenderState s,SubmitNodeCollector fila,ItemStack principal,ItemStack secundaria){
        if(s==null||!Opcoes.primeiraPessoa||s.isInvisible||s.isSpectator)return;
        int bitPrincipal = arco || s.mainArm == HumanoidArm.LEFT ? 2 : 1;
        int maosDaPassagem = MaosIris.visiveis(principal, secundaria, bitPrincipal);
        if (maosDaPassagem == 0) return;
        var pose=poseDoCorpo();
        long t=System.nanoTime();
        for(int i=0;i<2;i++){
            int bit = 1 << i;
            if ((visiveis & bit) != 0 || (maosDaPassagem & bit) == 0) continue;
            int sinal=i==0?1:-1;
            int j=Pose.MAO+i*Pose.MAO_TAM;
            boolean usar=pose!=null&&pose.v[j+2]<-.08f;
            Vector3f mao=repouso(i);
            Vector3f rumo=usar?new Vector3f(pose.v[j+3]*sinal,pose.v[j+4],pose.v[j+5]):new Vector3f(-.24f*sinal,.42f,-.86f);
            if(rumo.lengthSquared()<.00001f)rumo.set(-.24f*sinal,.42f,-.86f);
            rumo.normalize();
            float torce=usar?pose.v[j+6]:8f;
            if((i==1)==(s.mainArm==HumanoidArm.RIGHT)){
                var r=br.com.galaxico.cliente.itens.Itens3D.maoLivreIon(s.id);
                if(r!=null){
                    float w=br.com.galaxico.cliente.itens.Itens3D.pesoLivreIon(s.id);
                    mao.add(-sinal*.184f*r.x()*w,.176f*r.y()*w,-.178f*r.z()*w);
                    rumo.add(-sinal*.43f*r.x()*w,.38f*r.y()*w,-.11f*r.z()*w).normalize();
                    torce+=w*(14*r.x()-8*r.y());
                }
            }
            var cabo=FerrumFX.pull(s.id);
            if(cabo!=null&&(i==1)==(s.mainArm==HumanoidArm.RIGHT)){
                float h=cabo.brace(),o=cabo.over(),w=cabo.body(),p=cabo.push(),d=cabo.drift();
                mao.lerp(new Vector3f((.51f-.225f*h+.13f*o+.05f*cabo.tension()-.035f*d)*sinal,-.455f+.305f*h-.345f*o+.082f*p-.038f*d,-.89f-.39f*h+.19f*o-.092f*p+.064f*d),w);
                rumo.lerp(new Vector3f(-.28f*sinal,.25f+.21f*h-.27f*o,-1f).normalize(),w).normalize();
                torce+=w*(12-37*h+18*o-6*d);
            }
            if((i==1)==(s.mainArm==HumanoidArm.RIGHT)&&(i==1?s.leftHandItemStack:s.rightHandItemStack).isEmpty()){
                var gesto=GestoFerrum.pose(s);
                if(gesto!=null)torce+=(float)Math.toDegrees(gesto.primeira(mao,rumo,sinal,false));
            }
            if(largou[i]!=0&&t-largou[i]<205000000L){
                float u=Math.clamp((t-largou[i])/205000000f,0,1);
                u=u*u*(3-2*u);
                mao=new Vector3f(ultima[i]).lerp(mao,u);
                rumo=new Vector3f(ultimoRumo[i]).lerp(rumo,u).normalize();
                torce=8+(torce-8)*u;
            }
            desenharBraco(s,i,mao,rumo,(float)Math.toRadians(torce)*sinal,BASE,fila,s.lightCoords,1f);
            visiveis|=1<<i;
        }
    }

    /** Início de submitArmWithItem: guarda o espaço das mãos para os itens 3D prenderem as mãos aos locators. */
    public static void base(PoseStack pilha, AvatarRenderState s, float escondido) {
        BASE.last().set(pilha.last());
        INVERSA.set(pilha.last().pose()).invert();
        avatarBase = s;
        escondidoBase = escondido;
    }

    /** Espaço da mão antes das transformações do jogo (golpe, uso, besta, tridente): itens com 1ª pessoa própria partem daqui. */
    public static PoseStack.Pose poseBase() { return BASE.last(); }

    /** Quanto a mão está abaixada pela troca de item (0..1). */
    public static float escondido() { return escondidoBase; }

    /** Desenha o braço (lado 0 direito, 1 esquerdo) com a mão no ponto dado (espaço atual da pilha do item). */
    public static boolean segurar(int lado, Vector3f pontoNaPilha, SubmitNodeCollector fila, int claridade) {
        return segurar(lado,pontoNaPilha,fila,claridade,false);
    }
    public static boolean segurar(int lado,Vector3f pontoNaPilha,SubmitNodeCollector fila,int claridade,boolean apoio) {
        return segurar(lado,pontoNaPilha,fila,claridade,apoio,false);
    }
    public static boolean segurar(int lado,Vector3f pontoNaPilha,SubmitNodeCollector fila,int claridade,boolean apoio,boolean canico) {
        return segurar(lado,pontoNaPilha,fila,claridade,apoio,canico,false);
    }
    public static boolean segurar(int lado,Vector3f pontoNaPilha,SubmitNodeCollector fila,int claridade,boolean apoio,boolean canico,boolean firme) {
        var s = avatarBase;
        if (!Opcoes.primeiraPessoa || s == null || s.isInvisible || s.isSpectator) return false;
        int sinal = lado == 0 ? 1 : -1;
        var mao = INVERSA.transformPosition(new Vector3f(pontoNaPilha));
        // cotovelo estimado entre o ombro e a mão, um pouco abaixo: o braço entra por baixo da tela, como no jogo
        var ombro = new Vector3f(.46f * sinal, -.80f, .06f);
        // mão colada na câmera (arremesso do tridente, por exemplo) ou fora do alcance do braço: o jogo também não mostra o braço
        // o ombro fica fora da tela: mão longe (estocada, apoio na haste) só estica o braço, que continua entrando por baixo
        // A vara se apoia por dentro da palma. A base do cabo sai ao lado do punho.
        if(canico)mao.add(.087f*sinal,-.05f,0);
        // Ao guardar, a mão acompanha a peça até a borda. Mesmo com o objeto
        // já no cinto, o pulso permanece visível e sobe do mesmo lugar.
        boolean principal=arco?lado==1:(lado==0)==(s.mainArm==HumanoidArm.RIGHT);
        float troca=(principal?br.com.galaxico.cliente.itens.Troca.principal:br.com.galaxico.cliente.itens.Troca.outra).baixa;
        if(troca>0){
            float u=Math.clamp((troca-.08f)/.65f,0,1);
            float limite=mao.z*.65f;
            mao.y+=Math.max(0,limite-mao.y)*Math.min(1,10*troca);
            mao.lerp(new Vector3f(.445f*sinal,-.421f,-.642f),u*u*(3-2*u));
        }
        if (mao.z>-.27f||mao.distance(ombro)>2.48f)return false;
        if((visiveis&(1<<lado))!=0)return true;
        if(apoio&&!firme)mao.y=Math.max(mao.y,mao.z*.595f);
        if(!firme)mao.x=Math.clamp(mao.x,mao.z*.942f,-mao.z*.942f);
        largou[lado]=System.nanoTime();visiveis|=1<<lado;
        var cotovelo = new Vector3f(ombro).lerp(mao, .55f).add((apoio?.143f:.04f)*sinal, apoio?-.081f:-.14f, .06f);
        if(arco && lado==1){
            float mira=Math.clamp((mao.x+.38f)/.5f,0,1);
            cotovelo.set(mao).add(-.12f-.37f*mira,-.43f,.59f);
        }
        if(canico)cotovelo.set(mao).add(.392f*sinal,-.312f,.415f);
        var rumo = new Vector3f(mao).sub(cotovelo);
        if (rumo.lengthSquared() < 1e-4f) rumo.set(-.24f * sinal, .42f, -.86f);
        rumo.normalize();
        // A mão termina no plano do último pixel da manga. Levar o centro da
        // palma ao encaixe, mantendo o pulso atrás dele inclusive no retorno.
        if(firme)mao.fma(.048f*(1-troca),rumo);
        ultima[lado].set(mao);
        ultimoRumo[lado].set(rumo);
        desenharBraco(s, lado, mao, rumo, (float) Math.toRadians(8) * sinal, BASE, fila, claridade,1f);
        return true;
    }

    /** A malha vestida e a manga usam a mesma matriz inclusive durante a troca e o balanço. */
    public static boolean manopla(AvatarRenderState s,boolean principal,net.minecraft.world.item.ItemStack item,float golpe,float baixo,PoseStack matriz,SubmitNodeCollector fila,int luz){
        if(!ManoplaVestida.corresponde(item)||s.isSpectator)return false;
        int lado=principal==(s.mainArm==HumanoidArm.RIGHT)?0:1;
        float sinal=lado==0?1:-1;
        float troca=(principal?br.com.galaxico.cliente.itens.Troca.principal:br.com.galaxico.cliente.itens.Troca.outra).baixa;
        float peso=Math.max(troca,Math.clamp(baixo,0,1));
        float uso=(float)Math.sin(Math.PI*golpe);
        var natural=repouso(lado);
        var mao=new Vector3f((.48f-.098f*uso)*sinal,-.333f+.085f*uso-.24f*peso,-1.045f-.08f*uso+.09f*peso);
        var pose=poseDoCorpo();
        if(pose!=null){
            float correr=pose.v[Pose.CORRIDA];
            mao.x+=pose.v[Pose.BALANCO]*sinal*.65f;
            mao.y+=pose.v[Pose.BALANCO+1]+.1f*pose.v[Pose.AVANCO_MAO]*sinal;
            mao.z-=.57f*pose.v[Pose.AVANCO_MAO]*sinal;
            mao.lerp(natural,.46f*correr);mao.z=Math.min(mao.z,-.886f);
        }
        var rumo=new Vector3f(-.34f*sinal,.48f+.17f*uso,-.83f).normalize();
        var cabo=FerrumFX.pull(s.id);
        if(cabo!=null&&principal){
            float h=cabo.brace(),o=cabo.over(),w=cabo.weight();
            var v=cabo.target().subtract(s.x,s.y+1.45,s.z);
            double a=Math.toRadians(s.bodyRot+s.yRot);
            float desvio=Math.clamp((float)(-(v.x*Math.cos(a)+v.z*Math.sin(a))/Math.max(.5,v.length())),-.8f,.8f);
            mao.lerp(cabo.hand(sinal,desvio),w);
            rumo.lerp(new Vector3f(-.28f*sinal+.22f*desvio,.31f-.21f*h+.11f*cabo.tension()-.045f*cabo.drift(),-1f).normalize(),w).normalize();
        }
        var gesto=principal?GestoFerrum.pose(s):null;
        if(gesto!=null)gesto.primeira(mao,rumo,sinal,true);
        visiveis|=1<<lado;
        ultima[lado].set(mao);ultimoRumo[lado].set(rumo);largou[lado]=System.nanoTime();
        float torce=-.21f*sinal;
        if(gesto!=null)torce+=(gesto.rot+.21f)*sinal*gesto.peso;
        if(cabo!=null&&principal)torce+=sinal*cabo.weight()*(.16f*cabo.tension()-.24f*cabo.brace()+.21f*cabo.over()+.055f*cabo.drift());
        desenharBraco(s,lado,mao,rumo,torce,matriz,fila,luz,1f);
        var ante=base(rumo,new Vector3f(0,1,0),torce);
        var m=new Matrix4f().translation(mao).mul(ante).scale(PX).translate(sinal,-10,0);
        ManoplaVestida.aplicar(s,lado,item,m,matriz,fila,luz);
        return true;
    }

    private static void desenharBraco(AvatarRenderState s, int lado, Vector3f mao, Vector3f rumo, float torce, PoseStack pilha, SubmitNodeCollector fila, int claridade,float escala) {
        int sinal = lado == 0 ? 1 : -1;
        // antebraço: +Y do modelo aponta para a mão; o dorso (-Z do modelo) olha para cima
        var ante = base(rumo, new Vector3f(0, 1, 0), torce);
        float centro = lado == 0 ? -1 : 1;
        // a mão fica em (centro, 10, 0) no espaço do braço
        var mAnte = new Matrix4f().translation(mao).mul(ante).scale(PX*escala).translate(-centro, -10, 0);
        var cotovelo = mAnte.transformPosition(new Vector3f(0, 4, 0));
        var meio = mAnte.transformPosition(new Vector3f(centro, 4, 0));
        var ombro = new Vector3f(.46f * sinal, -.80f, .06f);
        var subida = new Vector3f(meio).sub(ombro).normalize();
        var cima = mAnte.transformDirection(new Vector3f(0, 0, -1)).normalize();
        var mBraco = new Matrix4f().translation(cotovelo).mul(base(subida, cima, 0)).scale(PX*escala,Math.max(PX*escala,meio.distance(ombro)/5.96f),PX*escala).translate(0, -4, 0);

        // a junta olha para o meio do caminho entre os dois e fecha o cotovelo por fora
        var mJunta = new Matrix4f().translation(cotovelo).mul(base(new Vector3f(subida).add(rumo).normalize(), cima, 0)).scale(PX*escala*.995f).translate(0, -4, 0);

        boolean fino = s.skin.model() == PlayerModelType.SLIM;
        var tipo = RenderTypes.entityTranslucent(s.skin.body().texturePath());
        var modelo = ((Vestido) s).galaxico$pecas()[Modelo.PEITO];
        boolean manga = modelo == null && (lado == 0 ? s.showRightSleeve : s.showLeftSleeve);
        fila.submitCustomGeometry(pilha, tipo, (p, saida) -> {
            pele(p, saida, mBraco, mAnte, mJunta, lado, fino, 0, claridade);
            if (manga) pele(p, saida, mBraco, mAnte, mJunta, lado, fino, .25f, claridade);
        });
        if (modelo == null) return;
        // o arquivo guarda a armadura no espaço do corpo: desconta o pivô do ombro
        var partes = new Matrix4f[6];
        int ancora = (lado == 0 ? Modelo.Ancora.BRACO_D : Modelo.Ancora.BRACO_E).ordinal();
        partes[ancora] = new Matrix4f(mBraco).translate(5 * sinal, -2, 0);
        var dobrado = new Matrix4f(mAnte).translate(5 * sinal, -2, 0);
        var meioDobrado = new Matrix4f(mJunta).translate(5 * sinal, -2, 0);
        var movel = modelo.movel ? ((Vestido) s).galaxico$moveis()[Modelo.PEITO] : null;
        var pano = ((Vestido) s).galaxico$panos()[Modelo.PEITO];
        if (movel != null) {
            var repouso = new Matrix4f[6];
            java.util.Arrays.setAll(repouso, i -> new Matrix4f());
            movel.posar(repouso, new float[6], pano);
        }
        // dobras das peças móveis: as filhas do antebraço guardam a própria pose
        Matrix4f[] dobras = null;
        if (movel != null) {
            dobras = new Matrix4f[Modelo.Junta.values().length - 1];
            dobras[(lado == 0 ? Modelo.Junta.COTOVELO_D : Modelo.Junta.COTOVELO_E).ordinal() - 1] = dobrado;
            dobras[(lado == 0 ? Modelo.Junta.MEIO_COTOVELO_D : Modelo.Junta.MEIO_COTOVELO_E).ordinal() - 1] = meioDobrado;
        }
        var ossos = modelo.matrizes(Modelo.PEITO, partes, new float[6], pano, s.ageInTicks, dobras, movel);
        if (movel == null) for (int b = 0; b < ossos.length; b++) {
            if (ossos[b] == null) continue;
            int pai = modelo.ossos[b].pai();
            var junta = modelo.ossos[b].junta();
            if (junta == Modelo.Junta.MEIO_COTOVELO_D || junta == Modelo.Junta.MEIO_COTOVELO_E) ossos[b] = meioDobrado;
            else if (junta != Modelo.Junta.NENHUMA || pai >= 0 && ossos[pai] == dobrado) ossos[b] = dobrado;
        }
        Desenho.enviar(modelo, Modelo.PEITO, ossos, pilha, fila, claridade, OverlayTexture.NO_OVERLAY, ((Vestido) s).galaxico$encantadas()[Modelo.PEITO]);
        if (movel != null) movel.primeiraPessoa(ossos, pilha, fila);
        else br.com.galaxico.cliente.armadura.EfeitosNaris.enviar(modelo, Modelo.PEITO, ossos, pilha, fila, s.ageInTicks, ((Vestido) s).galaxico$panos()[Modelo.PEITO]);
    }

    /** Base com +Y em rumo e -Z o mais perto possível de dorso. */
    private static Matrix4f base(Vector3f rumo, Vector3f dorso, float torce) {
        var z = new Vector3f(dorso).sub(new Vector3f(rumo).mul(dorso.dot(rumo)));
        if (z.lengthSquared() < 1e-5f) z.set(0, 0, 1);
        z.normalize().negate().rotateAxis(torce, rumo.x, rumo.y, rumo.z);
        var x = new Vector3f(rumo).cross(z);
        return new Matrix4f(x.x, x.y, x.z, 0, rumo.x, rumo.y, rumo.z, 0, z.x, z.y, z.z, 0, 0, 0, 0, 1);
    }

    private static void pele(PoseStack.Pose p, VertexConsumer saida, Matrix4f braco, Matrix4f ante, Matrix4f junta, int lado, boolean fino, float folga, int luz) {
        int largura = fino ? 3 : 4, u = lado == 0 ? 40 : folga > 0 ? 48 : 32, t = lado == 0 ? folga > 0 ? 32 : 16 : 48;
        float x0 = lado == 0 ? (fino ? -2 : -3) : -1, x1 = x0 + largura;
        caixa(saida, p.pose().mul(braco, new Matrix4f()), x0 - folga, -2 - folga, -2 - folga, x1 + folga, 4, 2 + folga, u, t, largura, 0, true, false, luz);
        caixa(saida, p.pose().mul(junta, new Matrix4f()), x0 - folga, 2 - folga, -2 - folga, x1 + folga, 6 + folga, 2 + folga, u, t, largura, 4, false, false, luz);
        caixa(saida, p.pose().mul(ante, new Matrix4f()), x0 - folga - .01f, 4, -2 - folga - .01f, x1 + folga + .01f, 10 + folga, 2 + folga + .01f, u, t, largura, 6, false, true, luz);
    }

    private static void caixa(VertexConsumer o, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                              int u, int v, int w, int desce, boolean topo, boolean base, int luz) {
        int d = 4, a = v + d + desce, b = a + 6;
        face(o, m, luz, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, u, a, u + d, b, -1, 0, 0);
        face(o, m, luz, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u + d, a, u + d + w, b, 0, 0, -1);
        face(o, m, luz, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u + d + w, a, u + 2 * d + w, b, 1, 0, 0);
        face(o, m, luz, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, u + 2 * d + w, a, u + 2 * d + 2 * w, b, 0, 0, 1);
        if (topo) face(o, m, luz, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u + d, v, u + d + w, v + d, 0, -1, 0);
        if (base) face(o, m, luz, x0, y1, z1, x0, y1, z0, x1, y1, z0, x1, y1, z1, u + d + w, v, u + d + 2 * w, v + d, 0, 1, 0);
    }

    private static void face(VertexConsumer o, Matrix4f m, int luz, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz) {
        var n = m.transformDirection(new Vector3f(nx, ny, nz)).normalize();
        ponto(o, m, n, luz, ax, ay, az, u0, v0);
        ponto(o, m, n, luz, bx, by, bz, u0, v1);
        ponto(o, m, n, luz, cx, cy, cz, u1, v1);
        ponto(o, m, n, luz, dx, dy, dz, u1, v0);
    }

    private static void ponto(VertexConsumer o, Matrix4f m, Vector3f n, int luz, float x, float y, float z, float u, float v) {
        var p = m.transformPosition(new Vector3f(x, y, z));
        o.addVertex(p.x, p.y, p.z, -1, u / 64, v / 64, OverlayTexture.NO_OVERLAY, luz, n.x, n.y, n.z);
    }
}
