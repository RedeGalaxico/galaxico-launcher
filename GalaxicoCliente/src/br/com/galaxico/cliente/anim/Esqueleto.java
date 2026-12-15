package br.com.galaxico.cliente.anim;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Leva a Pose para o boneco do jogo, que ganhou cotovelos e joelhos em DobraMixin. */
public final class Esqueleto {
    public static final String DOBRA = "galaxico_dobra", DOBRA_FORA = "galaxico_dobra_fora", JUNTA = "galaxico_junta", PE = "galaxico_pe";
    private static final float RAD = (float) Math.PI / 180;
    /** A câmera agachada do jogo baixa o boneco em 2/16 de bloco; em pixels do modelo (escala 0,9375). */
    private static final float DESCIDA_AGACHADO = 2 / .9375f;

    private Esqueleto() {}

    private static ModelPart dobra(ModelPart membro) { return membro.hasChild(DOBRA) ? membro.getChild(DOBRA) : null; }

    /** xRot de cotovelo, joelho e tornozelo, sempre direito e depois esquerdo. */
    public static float[] juntas(HumanoidModel<?> m) {
        var saida = new float[6];
        var membros = new ModelPart[]{m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (int i = 0; i < 4; i++) {
            var d = dobra(membros[i]);
            if (d != null) saida[i] = d.xRot;
            if (d != null && i >= 2 && d.hasChild(PE)) saida[i + 2] = d.getChild(PE).xRot;
        }
        return saida;
    }

    /** Quanto a sola mais baixa fica abaixo do quadril (12 = perna reta): coxa de 6 px, canela de 4 e pé de 2. */
    static float alcance(float frente, float joelho, float sola, float ponta) {
        float canela = frente - joelho, pe = (canela - tornozelo(canela, sola, ponta)) * RAD;
        return 6 * cos(frente * RAD) + 4 * cos(canela * RAD) + 2 * cos(pe) + 2 * Math.abs(sin(pe));
    }

    /** Distância da sola à frente do quadril. */
    static float avanco(float frente, float joelho, float sola, float ponta) {
        float canela = frente - joelho, pe = (canela - tornozelo(canela, sola, ponta)) * RAD;
        return 6 * sin(frente * RAD) + 4 * sin(canela * RAD) + 2 * sin(pe);
    }

    private static float cos(float x) { return (float) Math.cos(x); }
    private static float sin(float x) { return (float) Math.sin(x); }

    private static void por(ModelPart parte, Vector3f lugar, Quaternionf giro, float peso) {
        if (peso < 1) {
            giro = new Quaternionf().rotationZYX(parte.zRot, parte.yRot, parte.xRot).slerp(giro, peso);
            lugar = new Vector3f(parte.x, parte.y, parte.z).lerp(lugar, peso);
        }
        var e = giro.getEulerAnglesZYX(new Vector3f());
        parte.setPos(lugar.x, lugar.y, lugar.z);
        parte.setRotation(e.x, e.y, e.z);
    }

    public static void aplicar(HumanoidModel<?> m, AvatarRenderState s, Pose pose) {
        if (m instanceof PlayerModel p) {
            fora(p.rightArm, p.rightSleeve); fora(p.leftArm, p.leftSleeve);
            fora(p.rightLeg, p.rightPants); fora(p.leftLeg, p.leftPants);
        }
        if (pose != null && pose.peso > 0) corpo(m, s, pose);
        bracosDoItem(m, s);
        gancho(m,s,FerrumFX.pull(s.id));
        gestoFerrum(m,s,GestoFerrum.pose(s));
        if(m instanceof PlayerModel){
            var tubo=((br.com.galaxico.cliente.itens.Luneta.Dados)s).galaxico$luneta();
            tubo.calcular(m,s);
            var folha=((br.com.galaxico.cliente.itens.Folha.Dados)s).galaxico$folha();
            folha.calcular(m,s);
            if(folha.ativa){
                boolean dir=s.mainArm==HumanoidArm.RIGHT;
                alcancar(dir?m.rightArm:m.leftArm,folha.palma,dir?1:-1,1);
                alcancar(dir?m.leftArm:m.rightArm,folha.apoio,dir?-1:1,folha.segunda);
            }
            if(tubo.montada){
                boolean dir=s.mainArm==HumanoidArm.RIGHT;
                alcancar(dir?m.rightArm:m.leftArm,tubo.palma,dir?1:-1,1);
                alcancar(dir?m.leftArm:m.rightArm,tubo.apoio,dir?-1:1,Math.min(1,tubo.avancou*2.4f));
            }
            var livre=br.com.galaxico.cliente.itens.Itens3D.maoLivreIon(s.id);
            if(livre!=null){
                int lado=s.mainArm==HumanoidArm.RIGHT?-1:1;
                float w=br.com.galaxico.cliente.itens.Itens3D.pesoLivreIon(s.id)*livre.w();
                if(pose!=null)w*=1-.34f*pose.v[Pose.PASSADA];
                var palma=new Vector3f(-lado*(6.75f-3.8f*livre.x()),10.35f-5.8f*livre.y(),-4.05f-4.4f*livre.z());
                new Quaternionf().rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot).transform(palma);
                palma.add(m.body.x,m.body.y,m.body.z);
                alcancar(lado<0?m.leftArm:m.rightArm,palma,lado,w);
            }
            if(folha.arco){
                var a=folha.postura;
                alcancar(m.leftArm,a.esquerda,-1,1,10.95f+.0498f*a.extensao);
                alcancar(m.rightArm,a.direita,1,a.peso);
            }
            if((folha.instrumentoSecundario||folha.mapaSecundario)&&(!folha.arco||folha.postura.peso<.01f)){
                boolean dir=folha.arco||s.mainArm==HumanoidArm.LEFT;
                alcancar(dir?m.rightArm:m.leftArm,folha.palmaSecundaria,dir?1:-1,1);
            }
        }
    }

    /** Pose de braços pedida pelo item 3D (bloco arms do .gxi), por cima da pose do corpo. Graus de ModelPart. */
    // Segmentos do braço com um único eixo de flexão. O cotovelo desce por fora da luneta.
    private static void alcancar(ModelPart parte,Vector3f alvo,int lado,float w){
        alcancar(parte,alvo,lado,w,10.95f);
    }
    private static void alcancar(ModelPart parte,Vector3f alvo,int lado,float w,float limite){
        alcancar(parte,alvo,lado,w,limite,5,6);
    }

    /** O ombro do esqueleto fica 2 px abaixo do topo do braço. A mão ocupa a ponta do antebraço. */
    public static void alcanceOsseo(ModelPart parte,Vector3f alvo,int lado,float w){
        alcancar(parte,alvo,lado,w,9.6498f,4,5.65f);
    }

    private static void alcancar(ModelPart parte,Vector3f alvo,int lado,float w,float limite,float a,float b){
        if(w<.0001f)return;
        var origem=new Vector3f(parte.x,parte.y,parte.z);
        var u=new Vector3f(alvo).sub(origem);
        if(u.lengthSquared()<1e-6f)return;
        float distancia=Math.clamp(u.length(),Math.abs(a-b)+.2f,limite);
        u.normalize();
        // A ombreira rígida acompanha o segmento superior, mesmo sem ter um cotovelo.
        var polo=new Vector3f(-.85f*lado,1,.15f);
        polo.fma(-u.dot(polo),u);
        if(polo.lengthSquared()<1e-5f)return;
        polo.normalize();
        float meio=(distancia*distancia+a*a-b*b)/(2*distancia);
        var y=new Vector3f(u).mul(meio).fma((float)Math.sqrt(Math.max(0,a*a-meio*meio)),polo).normalize();
        var x=new Vector3f(u).cross(y).normalize();
        var z=new Vector3f(x).cross(y).normalize();
        var giro=new Quaternionf().setFromNormalized(new org.joml.Matrix3f(x,y,z));
        float flexao=-(float)Math.acos(Math.clamp((distancia*distancia-a*a-b*b)/(2*a*b),-1f,1f));
        var d=dobra(parte);
        por(parte,origem,giro,w);
        if(d!=null)dobrar(parte,d.xRot+(flexao-d.xRot)*w);
    }

    private static void gancho(HumanoidModel<?> m,AvatarRenderState s,FerrumFX.Pull g){
        if(g==null)return;
        boolean right=s.mainArm==HumanoidArm.RIGHT;
        if(!ManoplaVestida.corresponde(right?s.rightHandItemStack:s.leftHandItemStack))return;
        float sign=right?1:-1,w=g.weight(),hold=g.brace(),over=g.over(),pull=g.light();
        boolean free=(right?s.leftHandItemStack:s.rightHandItemStack).isEmpty();
        var delta=g.target().subtract(s.x,s.y+1.38,s.z);
        double yaw=Math.toRadians(s.bodyRot);
        float side=(float)(delta.x*Math.cos(yaw)+delta.z*Math.sin(yaw));
        float front=(float)(-delta.x*Math.sin(yaw)+delta.z*Math.cos(yaw));
        float angle=(float)Math.atan2(side,front);
        float reachYaw=Math.clamp(angle,-1.34f,1.34f);
        float elevation=(float)Math.atan2(delta.y,Math.max(.18,Math.hypot(side,front)));
        float load=g.tension(),flow=g.drift(),press=g.push(),body=g.body();
        float dip=hold*(1-over*.71f);
        float lead=body*(.90f+.10f*w);
        float lean=(.41f-.28f*pull+.30f*dip-.21f*over+.10f*press+.082f*load+.047f*flow)*Math.clamp(1-elevation*.5f,.5f,1.2f);
        var base=new Quaternionf().rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot);
        var hip=base.transform(new Vector3f(0,12,0)).add(m.body.x,m.body.y,m.body.z);
        var twist=new Quaternionf().rotationYXZ(-reachYaw*.66f-sign*(.22f*(1-hold)+.085f*flow-.13f*press),lean,sign*(.10f-.17f*hold+.12f*load-.055f*flow));
        var neck=twist.transform(new Vector3f(0,-12,0)).add(hip);
        por(m.body,neck,twist,lead);
        m.head.x+=(neck.x-m.head.x)*lead;m.head.y+=(neck.y-m.head.y)*lead;m.head.z+=(neck.z-m.head.z)*lead;
        var arm=right?m.rightArm:m.leftArm;
        var helper=right?m.leftArm:m.rightArm;
        for(int i=0;i<2;i++){
            var part=i==0?arm:helper;
            var shoulder=twist.transform(new Vector3f(-5*(i==0?sign:-sign),-10,0)).add(hip);
            part.x+=(shoulder.x-part.x)*lead;part.y+=(shoulder.y-part.y)*lead;part.z+=(shoulder.z-part.z)*lead;
        }
        float pitch=Math.clamp(elevation,-.81f,1.22f)*(1-hold)-.65f*hold-.53f*over+.09f*load-.08f*press+.033f*flow;
        float len=10.88f-2.65f*dip-1.56f*over-1.9f*pull-.85f*load-.26f*flow;
        var dir=new Vector3f(sin(reachYaw)*cos(pitch),-sin(pitch),-cos(reachYaw)*cos(pitch));
        var palm=dir.mul(len).add(arm.x+sign*.68f,arm.y,arm.z);
        alcancar(arm,palm,(int)sign,w,10.94f);
        // O cabo parte do dorso da luva no mesmo referencial do braço articulado.
        double x=palm.x/16.,z=palm.z/16.;
        FerrumFX.wrist(s.id,s.x+x*Math.cos(yaw)+z*Math.sin(yaw),s.y+1.53-palm.y/16.,s.z+x*Math.sin(yaw)-z*Math.cos(yaw));
        if(free){
            var hand=new Vector3f(sign*(2.25f-2*hold+.76f*load+.52f*flow),6.4f-5.6f*hold+8.3f*over+.92f*flow-1.4f*press,5.7f-15.6f*hold+7.3f*over+1.35f*load-1.13f*flow);
            hand.rotateY(-reachYaw*.65f).add(helper.x,helper.y,helper.z);
            alcancar(helper,hand,(int)-sign,lead,10.85f);
        }
        if(pull<.5f){
            for(int i=0;i<2;i++){
                var leg=((i==0)==right)?m.rightLeg:m.leftLeg;
                float swing=i==0?.37f-.32f*hold+.12f*flow+.19f*load-.38f*press:-.23f-1.08f*dip-.14f*flow+.12f*load;
                float knee=i==0?.44f+.19f*hold+.12f*flow+.22f*press:.53f+.69f*dip-.09f*flow;
                leg.xRot+=(swing-leg.xRot)*lead;
                var joint=dobra(leg);if(joint!=null)dobrar(leg,joint.xRot+(knee-joint.xRot)*lead);
            }
        }
    }

    private static void gestoFerrum(HumanoidModel<?> m,AvatarRenderState s,GestoFerrum g){
        if(g==null)return;
        boolean right=s.mainArm==HumanoidArm.RIGHT;
        int sign=right?1:-1;
        boolean free=(right?s.leftHandItemStack:s.rightHandItemStack).isEmpty();
        double yaw=Math.toRadians(s.bodyRot);
        float dx=(float)(g.mira.x*Math.cos(yaw)+g.mira.z*Math.sin(yaw));
        float dz=(float)(-g.mira.x*Math.sin(yaw)+g.mira.z*Math.cos(yaw));
        float ang=Math.clamp((float)Math.atan2(dx,dz),-1.27f,1.27f)*g.direcao;
        float pitch=Math.clamp((float)Math.asin(Math.clamp(g.mira.y,-1.,1.)),-1.2f,1.24f)*g.direcao;
        // Mantém o quadril na pose de locomoção. As duas clavículas seguem o mesmo eixo do tórax.
        var base=new Quaternionf().rotationZYX(m.body.zRot,m.body.yRot,m.body.xRot);
        var hip=base.transform(new Vector3f(0,12,0)).add(m.body.x,m.body.y,m.body.z);
        var twist=new Quaternionf().rotationYXZ(-ang*.48f-sign*g.gira,g.inclina-.16f*pitch,sign*g.lado);
        var neck=twist.transform(new Vector3f(0,-12,0)).add(hip);
        float w=g.corpo;
        float nx=(neck.x-m.body.x)*w,ny=(neck.y-m.body.y)*w,nz=(neck.z-m.body.z)*w;
        por(m.body,neck,twist,w);
        m.head.x+=nx;m.head.y+=ny;m.head.z+=nz;
        for(int i=0;i<2;i++){
            boolean main=i==0;
            int side=main?sign:-sign;
            var arm=side>0?m.rightArm:m.leftArm;
            var shoulder=twist.transform(new Vector3f(-5*side,-10,0)).add(hip);
            arm.x+=(shoulder.x-arm.x)*w;arm.y+=(shoulder.y-arm.y)*w;arm.z+=(shoulder.z-arm.z)*w;
            if(!main&&!free)continue;
            float px=main?g.x:g.apoioX,py=main?g.y:g.apoioY,pz=main?g.z:g.apoioZ;
            var offset=new Vector3f((.374f-px)*19f*side,(-py-.19f)*19f,-Math.clamp((-pz-.53f)*13.4f,3.5f,10.88f));
            offset.rotateX(main?-pitch:-pitch*.32f).rotateY(main?-ang:-ang*.38f);
            alcancar(arm,offset.add(arm.x,arm.y,arm.z),side,main?g.peso:g.livre,10.91f);
            var leg=side>0?m.rightLeg:m.leftLeg;
            float bend=g.joelho*w*(main?.57f:1f);
            var joint=dobra(leg);
            if(joint!=null){leg.xRot-=bend*.52f;dobrar(leg,joint.xRot+bend);}
        }
    }


    private static void bracosDoItem(HumanoidModel<?> m, AvatarRenderState s) {
        var b = ((br.com.galaxico.cliente.armadura.Vestido) s).galaxico$bracos();
        if (b == null || b[0] <= 0 && b[4] <= 0) return;
        var corpo = new Quaternionf().rotationZYX(m.body.zRot, m.body.yRot, m.body.xRot);
        bracoDoItem(m, m.rightArm, b, 0, corpo);
        bracoDoItem(m, m.leftArm, b, 4, corpo);
    }

    private static void bracoDoItem(HumanoidModel<?> m, ModelPart parte, float[] b, int o, Quaternionf corpo) {
        float w = Math.min(1, b[o]);
        if (w <= 0) return;
        float x = b[o + 1] * RAD, y = b[o + 2] * RAD, z = b[o + 3] * RAD;
        // com mira o braço segue o olhar (como o arco do jogo); sem mira, fica no espaço do tronco
        var giro = b[9 + o / 4] > 0 ? new Quaternionf().rotationZYX(z, y + m.head.yRot, x + m.head.xRot)
            : new Quaternionf(corpo).mul(new Quaternionf().rotationZYX(z, y, x));
        por(parte, new Vector3f(parte.x, parte.y, parte.z), giro, w);
        var d = dobra(parte);
        if (d != null) dobrar(parte, d.xRot * (1 - w));
    }

    private static void corpo(HumanoidModel<?> m, AvatarRenderState s, Pose pose) {
        var v = pose.v;
        float w = pose.peso;
        boolean direitaLivre = livre(s, HumanoidArm.RIGHT), esquerdaLivre = livre(s, HumanoidArm.LEFT);
        boolean golpeComItem = s.swingAnimation > 0 && !(s.mainArm == HumanoidArm.RIGHT ? direitaLivre : esquerdaLivre);

        float dy = v[Pose.DESCE] - v[Pose.ALTURA] - (s.isCrouching ? DESCIDA_AGACHADO : 0);
        var quadril = new Vector3f(-v[Pose.LADO], 12 + dy, -v[Pose.AVANCO]);
        var tronco = new Quaternionf().rotationZYX(v[Pose.TOMBO] * RAD, v[Pose.GIRO] * RAD + (golpeComItem ? m.body.yRot : 0), v[Pose.INCLINA] * RAD);
        var pescoco = tronco.transform(new Vector3f(0, -12, 0)).add(quadril);

        por(m.head, pescoco, new Quaternionf().rotationZYX(m.head.zRot + v[Pose.CABECA_TOMBO] * RAD, m.head.yRot,
            m.head.xRot + v[Pose.CABECA] * RAD), w);
        por(m.body, pescoco, tronco, w);
        braco(m.rightArm, s, HumanoidArm.RIGHT, direitaLivre, v, Pose.BRACO, 1, tronco, quadril, w);
        braco(m.leftArm, s, HumanoidArm.LEFT, esquerdaLivre, v, Pose.BRACO + 4, -1, tronco, quadril, w);
        perna(m.rightLeg, v, Pose.PERNA, 1, quadril, w);
        perna(m.leftLeg, v, Pose.PERNA + 4, -1, quadril, w);
    }

    /** Mão vazia e sem participar de uma pose de duas mãos. */
    static boolean livre(AvatarRenderState s, HumanoidArm lado) {
        if (s.rightArmPose.isTwoHanded() || s.leftArmPose.isTwoHanded()) return false;
        var pose = s.getArmPose(lado);
        return pose == net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
    }

    private static void braco(ModelPart parte, AvatarRenderState s, HumanoidArm lado, boolean livre, float[] v, int i, int sinal,
                              Quaternionf tronco, Vector3f quadril, float w) {
        var lugar = tronco.transform(new Vector3f(-5 * sinal, -10, 0)).add(quadril);
        Quaternionf giro;
        float dobra = 0;
        if (livre) {
            giro = new Quaternionf(tronco).mul(local(v, i, sinal));
            dobra = -v[i + 3] * RAD;
        } else if (s.getArmPose(lado) == HumanoidModel.ArmPose.ITEM && v[Pose.SEGURA + (sinal > 0 ? 0 : 1)] > 0) {
            // item na mão: pose de segurar do Animador (cotovelo dobrado, o item vai junto com o antebraço em antebraco);
            // no golpe e no uso o peso cai a zero e volta a valer a pose original do jogo
            float k = v[Pose.SEGURA + (sinal > 0 ? 0 : 1)];
            giro = new Quaternionf(tronco).mul(local(v, i, sinal));
            dobra = -v[i + 3] * RAD * k;
            if (k < 1) giro = new Quaternionf().rotationZYX(parte.zRot, parte.yRot, parte.xRot).slerp(giro, k);
        } else giro = new Quaternionf().rotationZYX(parte.zRot, parte.yRot, parte.xRot);
        por(parte, lugar, giro, w);
        dobrar(parte, dobra * w);
    }

    /**
     * Fim de PlayerModel.translateToHand: o item vai para o antebraço, girando no cotovelo. Sem isto o item ficaria onde estaria a
     * mão do braço reto.
     */
    public static void antebraco(ModelPart braco, com.mojang.blaze3d.vertex.PoseStack pilha) {
        var d = dobra(braco);
        if (d == null || Math.abs(d.xRot) < 1e-4f) return;
        pilha.translate(d.x / 16, d.y / 16, d.z / 16);
        pilha.mulPose(new org.joml.Matrix4f().rotationX(d.xRot));
        pilha.translate(-d.x / 16, -d.y / 16, -d.z / 16);
    }

    public static void dobrar(ModelPart membro, float angulo) {
        var d = dobra(membro);
        if (d == null) return;
        d.xRot = angulo;
        membro.getChild(JUNTA).xRot = angulo / 2;
        membro.getChild(JUNTA).visible = Math.abs(angulo) > .02f;
    }

    private static Quaternionf local(float[] v, int i, int sinal) {
        return new Quaternionf().rotationZYX(v[i + 1] * RAD * sinal, -v[i + 2] * RAD * sinal, -v[i] * RAD);
    }

    private static void perna(ModelPart parte, float[] v, int i, int sinal, Vector3f quadril, float w) {
        var giro = new Quaternionf().rotationZYX(v[i + 1] * RAD * sinal, v[i + 2] * RAD * sinal, -v[i] * RAD);
        por(parte, new Vector3f(quadril).add(-1.9f * sinal, 0, 0), giro, w);
        dobrar(parte, v[i + 3] * RAD * w);
        var d = dobra(parte);
        int l = i == Pose.PERNA ? 0 : 1;
        if (d != null && d.hasChild(PE)) d.getChild(PE).xRot = tornozelo(v[i] - v[i + 3], v[Pose.SOLA + l], v[Pose.PONTA + l]) * RAD * w;
    }

    /** Giro do pé em relação à canela: aplaina a sola até o limite da articulação e soma a ponta esticada. */
    static float tornozelo(float canela, float sola, float ponta) { return Math.clamp(canela * sola + ponta, -34, 42); }

    private static void fora(ModelPart membro, ModelPart capa) {
        var d = dobra(membro);
        if (d == null) return;
        d.getChild(DOBRA_FORA).visible = capa.visible;
        if (d.hasChild(PE)) d.getChild(PE).getChild(DOBRA_FORA).visible = capa.visible;
        membro.getChild(JUNTA).getChild(DOBRA_FORA).visible = capa.visible;
        membro.getChild(JUNTA).visible = false;
    }
}
