package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import java.util.Map;
import static br.com.galaxico.cliente.anim.PassosMobs.seno;
import static br.com.galaxico.cliente.anim.Animador.salto;

/** Última etapa depois das animações específicas do Minecraft.
 * Resolve a posição da sola, depois a coxa e a canela. Medidas em pixels do modelo. */
public final class Marcha {
    private Marcha() {}
    private static final float TAU=6.2831853f;
    private static float volta(float t) { return t-(float)Math.floor(t); }
    private static float cos(float x) { return (float)Math.cos(x); }
    private static float mistura(float a,float b,float w) { return a+(b-a)*w; }

    public static float quadril(Passada.Quadro q,float comprimento) {
        float c=cos(TAU*q.fase);
        return comprimento*((.013f+(.073f+.019f*q.corrida)*c*c)*(1-q.ar)
            +.104f*q.pouso+.025f*Math.abs(q.rampa))*q.peso;
    }

    public static float inclinacao(Passada.Quadro q) {
        return q.peso*(.096f*q.corrida+.09f*q.rampa+.078f*q.pouso
            +q.ar*salto(q.progresso,.15f,.025f,.11f));
    }

    private static final String[] BIPEDES={"right_leg","left_leg"};
    private static final String[] PATAS={"right_hind_leg","left_hind_leg","right_front_leg","left_front_leg"};

    static void terreno(Map<String,ModelPart> partes,Perfil perfil,Passada trilha,
                        net.minecraft.world.entity.LivingEntity e,LivingEntityRenderState s,Passada.Quadro q,float px) {
        if (perfil.especie().endsWith("spider") || s instanceof FrogRenderState) return;
        String[] nomes=partes.containsKey(PATAS[0])?PATAS:BIPEDES;
        float frente=(s instanceof CamelRenderState?1:.5f)-Math.min(.07f,.13f*perfil.atraso());
        double ang=Math.toRadians(s.bodyRot),sen=Math.sin(ang),cos=Math.cos(ang);
        for (int i=0;i<nomes.length;i++) {
            var raiz=partes.get(nomes[i]);
            if (raiz==null) continue;
            var base=raiz.getInitialPose();
            var junta=raiz.hasChild(Esqueleto.DOBRA)?raiz.getChild(Esqueleto.DOBRA):
                raiz.hasChild("gx_joelho")?raiz.getChild("gx_joelho"):null;
            if (junta==null) continue;
            var meio=junta.getInitialPose();
            var a=q.apoios[i];
            float f=q.fasePerna(volta(q.fase+(i>=2?frente:0)+.5f*(i%2)));
            float ox=base.x()+meio.x(),oz=base.z()+meio.z();
            float curso=f<.5f?0:recuo(f)*q.comprimento;
            float x=a.x+ox*a.cos-oz*a.sen-curso*q.lateral;
            float z=a.z+oz*a.cos+ox*a.sen+curso*q.frente;
            double wx=s.x+(cos*x+sen*z)/px,wz=s.z+(sen*x-cos*z)/px;
            float desnivel=trilha.piso(e,wx,s.y,wz);
            // Um abismo não deve esticar ou soltar a perna do corpo.
            float limite=1.24f*meio.y();
            // Quando a pata chega à laje antes de o corpo subir, buscar o
            // último ponto alcançável na face baixa ao longo da passada.
            // Só há sondagens extras se a perna não consegue vencer a borda.
            if (desnivel*px>limite && q.ar<.1f) {
                float dx=-q.lateral, dz=q.frente;
                double rx=(cos*dx+sen*dz)/px, rz=(sen*dx-cos*dz)/px;
                float alto=Math.min(3.6f,.85f*meio.y());
                float baixo=0;
                float anterior=trilha.piso(e,wx+alto*rx,s.y,wz+alto*rz);
                if (anterior*px<=limite && anterior>-.18f) {
                    for (int j=0;j<4;j++) {
                        float meioPasso=(baixo+alto)*.5f;
                        if (trilha.piso(e,wx+meioPasso*rx,s.y,wz+meioPasso*rz)*px<=limite)
                            alto=meioPasso;
                        else baixo=meioPasso;
                    }
                    a.bordaX=dx*(alto+.15f);
                    a.bordaZ=dz*(alto+.15f);
                    // Antecipar a flexão mantendo a sola deste lado da quina.
                    desnivel=Math.min(desnivel,limite/px);
                } else limite=1.55f*meio.y();
            }
            a.altura=Math.clamp(desnivel*px,-.22f*meio.y(),limite);
            // A malha vanilla do enderman termina em Y=25, um pixel após o chão.
            if (s instanceof EndermanRenderState) a.altura+=1;
        }
    }

    /** Enquanto apoia, a derivada é 1, anulando o deslocamento da entidade.
     * Na volta, a curva cúbica conserva a velocidade nas duas extremidades. */
    private static float recuo(float fase) {
        float t=Math.max(0,2*fase-1);
        return fase-.25f-t*t*(3-2*t);
    }

    static void aplicar(Map<String,ModelPart> m,Perfil p,LivingEntityRenderState s,Passada.Quadro q) {
        if (s.isInvisibleToPlayer || s instanceof HumanoidRenderState h && (h.isPassenger || h.isCrouching
                || h.isVisuallySwimming || h.isAutoSpinAttack || h.isFallFlying || h.swimAmount>0)
                || s instanceof EquineRenderState e && e.standAnimation>0
                || s instanceof CamelRenderState c && (c.sitPoseAnimationState.isStarted() || c.sitAnimationState.isStarted()
                    || c.sitUpAnimationState.isStarted() || c.dashAnimationState.isStarted())
                || s instanceof FoxRenderState f && (f.isSitting || f.isSleeping || f.isPouncing || f.isFaceplanted)
                || s instanceof WolfRenderState w && w.isSitting
                || s instanceof PandaRenderState panda && (panda.isSitting || panda.rollAmount>0 || panda.lieOnBackAmount>0)
                || s instanceof ArmadilloRenderState a && a.isHidingInShell
                || s instanceof PolarBearRenderState b && b.standScale>0
                || s instanceof FrogRenderState sapo && (sapo.isSwimming || sapo.jumpAnimationState.isStarted())
                || s instanceof WardenRenderState wd && (wd.diggingAnimationState.isStarted() || wd.emergeAnimationState.isStarted())) return;
        if (p.especie().endsWith("spider")) {
            aranha(m,q);
            return;
        }
        boolean quatro=m.containsKey("right_hind_leg");
        boolean sapo=s instanceof FrogRenderState;
        float fase=q.fase;
        float atraso=quatro?Math.min(.07f,.13f*p.atraso()):0;
        float frente=volta(fase+.5f-atraso);
        boolean mesmoLado=s instanceof CamelRenderState;
        if (mesmoLado) {
            frente=volta(frente+.5f);
            // O clipe do camelo também desloca a raiz. Levar esse balanço
            // só ao dorso impede que a passada arraste as quatro patas.
            var raiz=m.get("");
            var corpo=m.get("body");
            if (raiz!=null && corpo!=null) {
                var inicial=raiz.getInitialPose();
                corpo.x+=(raiz.x-inicial.x())*q.peso;
                corpo.zRot+=raiz.zRot*q.peso;
                raiz.x=mistura(raiz.x,inicial.x(),q.peso);
                raiz.z=mistura(raiz.z,inicial.z(),q.peso);
                raiz.zRot=mistura(raiz.zRot,inicial.zRot(),q.peso);
                raiz.yRot=mistura(raiz.yRot,inicial.yRot(),q.peso);
                raiz.xRot=mistura(raiz.xRot,inicial.xRot(),q.peso);
            }
        }
        if (quatro) {
            pata(m.get("right_hind_leg"),fase,q,-1,0);
            pata(m.get("left_hind_leg"),volta(fase+.5f),q,-1,1);
            pata(m.get("right_front_leg"),frente,q,1,2);
            pata(m.get("left_front_leg"),volta(frente+.5f),q,1,3);
        } else if (sapo) {
            sapo(m.get("right_leg"),"right_foot",fase,q);
            sapo(m.get("left_leg"),"left_foot",volta(fase+.5f),q);
            sapo(m.get("right_arm"),"right_hand",frente,q);
            sapo(m.get("left_arm"),"left_hand",volta(frente+.5f),q);
        } else {
            int curva=s instanceof ChickenRenderState || s instanceof ParrotRenderState?-1:1;
            pata(m.get("right_leg"),fase,q,curva,0);
            pata(m.get("left_leg"),volta(fase+.5f),q,curva,1);
            bracos(m,s,q);
        }
        // Mobs.humanoide posiciona o tórax antes de calcular o alcance do arco.
        boolean troncoPronto=s instanceof SkeletonRenderState || s instanceof ZombieRenderState
                || s instanceof PiglinRenderState || s instanceof ZombifiedPiglinRenderState;
        if (!troncoPronto && !sapo) {
            float descida=quadril(q,Math.min(14,q.comprimento*.64f));
            float balanco=q.peso*seno(TAU*fase);
            var corpo=m.get("body");
            if (corpo!=null) {
                corpo.y+=descida;
                corpo.zRot+=balanco*(quatro?.029f:.046f);
                corpo.xRot+=inclinacao(q)*(quatro?-.6f:1);
                // Em quadrúpedes as pernas são irmãs do corpo na malha.
                // No ar, levar as raízes com a inclinação do dorso sem mover
                // uma sola apoiada ou mudar a trajetória da entidade.
                if (quatro && q.ar>0) {
                    float a=-.6f*inclinacao(q);
                    float c=cos(a), sen=seno(a);
                    var origem=corpo.getInitialPose();
                    for (String nome:PATAS) {
                        var perna=m.get(nome);
                        if (perna==null) continue;
                        var base=perna.getInitialPose();
                        float y=base.y()-origem.y(), z=base.z()-origem.z();
                        perna.y+=q.ar*(y*(c-1)-z*sen-.7f);
                        perna.z+=q.ar*(z*(c-1)+y*sen*.5f);
                    }
                }
            }
            var cabeca=m.get("head_parts");
            if (cabeca==null && !(s instanceof CamelRenderState || s instanceof WardenRenderState)) cabeca=m.get("head");
            if (cabeca!=null) {
                cabeca.y+=descida*.68f;
                cabeca.zRot-=.027f*balanco;
                cabeca.xRot-=.32f*inclinacao(q);
            }
            var cruzados=m.get("arms");
            if (cruzados!=null) {
                cruzados.y+=descida;
                cruzados.yRot+=.13f*balanco;
            }
        }
    }

    private static void pata(ModelPart raiz,float fase,Passada.Quadro q,int sentido,int indice) {
        if (raiz==null) return;
        fase=q.fasePerna(fase);
        boolean antiga=raiz.hasChild(Esqueleto.DOBRA);
        ModelPart joelho=antiga?raiz.getChild(Esqueleto.DOBRA):
            raiz.hasChild("gx_joelho")?raiz.getChild("gx_joelho"):null;
        String ponta=antiga?Esqueleto.PE:"gx_ponta";
        ModelPart pe=joelho!=null && joelho.hasChild(ponta)?joelho.getChild(ponta):null;
        // A lã da ovelha cobre apenas a coxa. Recebe a mesma transformação superior.
        float r=joelho==null?6:joelho.getInitialPose().y();
        float z=joelho==null?0:joelho.getInitialPose().z();
        float b=pe==null?3.84f:pe.getInitialPose().y();
        float sola=antiga?2:b*.5625f;
        float tamanho=r+b+sola;
        if (r<=0 || b<=0) return;
        float ar=Math.max(0,-seno(TAU*fase));
        float impulso=PassosMobs.impulsao(fase,q.corrida);
        float erguer=ar*ar*(.048f+.089f*impulso+.123f*q.corrida)*tamanho;
        float pontaPe=sentido*ar*(.34f*cos(TAU*(fase-.53f))+.11f);
        float passo=recuo(fase)*q.comprimento;
        float x=-passo*q.lateral;
        float alvoZ=passo*q.frente-sola*seno(pontaPe);
        var inicio=raiz.getInitialPose();
        float centroX=joelho==null?0:joelho.getInitialPose().x();
        if (fase<.84f) {
            var apoio=q.apoios[indice];
            float ox=inicio.x()+centroX, oz=inicio.z()+z;
            float fixoX=apoio.x+ox*(apoio.cos-1)-oz*apoio.sen;
            float fixoZ=apoio.z+oz*(apoio.cos-1)+ox*apoio.sen;
            if (fase>=.5f) { fixoX+=x; fixoZ+=alvoZ; }
            // Em uma guinada, respeita o alcance da perna em vez de cruzar os pés.
            x=Math.clamp(fixoX,-.27f*tamanho,.27f*tamanho);
            alvoZ=Math.clamp(fixoZ,-.46f*tamanho,.46f*tamanho);
        }
        var contato=q.apoios[indice];
        x+=contato.bordaX;
        alvoZ+=contato.bordaZ;
        float desnivel=contato.altura;
        float altura=tamanho-Math.max(erguer,desnivel)-sola*cos(pontaPe);
        if (desnivel<0) altura-=desnivel*(1-ar);
        float a=r;
        float maximo=(float)Math.sqrt(Math.max(.001f,(a+b)*(a+b)-alvoZ*alvoZ-x*x));
        float desce=quadril(q,tamanho)/Math.max(.001f,q.peso);
        desce=Math.max(desce,altura-maximo+.004f*tamanho);
        if (desnivel>0) desce=Math.min(desce,.38f*tamanho-desnivel);
        float y=altura-desce;
        float h=(float)Math.hypot(y,x);
        float beta=sentido*(float)Math.acos(Math.clamp((h*h+alvoZ*alvoZ-a*a-b*b)/(2*a*b),-1,1));
        float angulo=(float)Math.atan2(alvoZ,h)-(float)Math.atan2(b*seno(beta),a+b*cos(beta));
        float dobra=beta;
        float coxa=angulo;
        if (q.ar>0) {
            float u=q.progresso;
            boolean guia=(indice%2==0)==q.guiaDireita;
            float movimento=Math.clamp(q.velocidade/2.75f,0,1);
            float coxaAr,joelhoAr;
            if (indice>=2 || sentido<0) {
                // Dianteiras recolhem no impulso e procuram o chão primeiro.
                boolean dianteira=indice>=2;
                float atraso=guia?0:.075f;
                float v=Math.clamp(u-atraso,0,1);
                coxaAr=dianteira?salto(v,-.96f,-.89f,-.33f):salto(v,.78f,.48f,.28f);
                joelhoAr=sentido*(dianteira?salto(v,1.26f,1.05f,.30f):salto(v,.36f,1.18f,.83f));
            } else {
                float alvo=guia?salto(u,66,54,31):salto(u,-40,-24,12);
                float joelhoGuia=guia?salto(u,94,46,10):salto(u,12,64,82);
                coxaAr=-.017453293f*mistura(salto(u,-2,30,15),alvo,movimento);
                joelhoAr=.017453293f*mistura(salto(u,5,56,21),joelhoGuia,movimento);
            }
            coxa=mistura(coxa,coxaAr,q.ar);
            dobra=mistura(dobra,joelhoAr,q.ar);
            pontaPe=mistura(pontaPe,salto(u,.38f,.21f,.02f),q.ar);
            desce*=1-q.ar;
            x*=1-q.ar;
        }
        // A transição do tronco pode terminar depois da primeira pisada.
        // Aproximar a perna do alvo com tangente zero no fim da transição
        // evita que o último resíduo da pose de repouso arraste a sola.
        float w=q.peso+q.peso*q.peso*(1-q.peso);
        raiz.xRot=mistura(raiz.xRot,coxa,w);
        raiz.yRot*=1-w;
        raiz.zRot=mistura(raiz.zRot,-(float)Math.atan2(x,y),w);
        // As patas de cabra, galinha e urso têm a origem fora do centro.
        // Gira em torno do eixo da coxa sem alongar a canela nem deslocar a sola.
        float rol=raiz.zRot;
        raiz.x=mistura(raiz.x,inicio.x()+centroX*(1-cos(rol))-z*seno(coxa)*seno(rol),w);
        raiz.y=mistura(raiz.y,inicio.y()+desce+z*seno(coxa)*cos(rol)-centroX*seno(rol),w);
        raiz.z=mistura(raiz.z,inicio.z()+z*(1-cos(coxa)),w);
        if (joelho==null) return;
        float flexao=mistura(joelho.xRot,dobra,w);
        if (antiga) Esqueleto.dobrar(raiz,flexao);
        else joelho.xRot=flexao;
        if (pe!=null) {
            // Rx(-canela) Rz(-rolagem) Rx(ponta) em Euler ZYX.
            float canela=coxa+dobra;
            float solaX=pontaPe-(float)Math.atan2(seno(canela)*cos(rol),cos(canela));
            pe.xRot=mistura(pe.xRot,solaX,w);
            pe.yRot=-(float)Math.asin(seno(canela)*seno(rol))*w;
            pe.zRot=(float)Math.atan2(-cos(canela)*seno(rol),cos(rol))*w;
        }
        if (raiz.hasChild("right_pants")) copiar(raiz.getChild("right_pants"),joelho,pe);
        if (raiz.hasChild("left_pants")) copiar(raiz.getChild("left_pants"),joelho,pe);
    }

    private static void copiar(ModelPart capa,ModelPart joelho,ModelPart pe) {
        if (!capa.hasChild("gx_joelho")) return;
        var j=capa.getChild("gx_joelho");
        j.xRot=joelho.xRot;
        if (pe!=null && j.hasChild("gx_ponta")) {
            var p=j.getChild("gx_ponta");
            p.xRot=pe.xRot;
            p.yRot=pe.yRot;
            p.zRot=pe.zRot;
        }
    }

    private static void bracos(Map<String,ModelPart> m,LivingEntityRenderState s,Passada.Quadro q) {
        if (s instanceof EndermanRenderState e && !e.carriedBlock.isEmpty()
                || s instanceof HumanoidRenderState h && h.isUsingItem
                || s instanceof PiglinRenderState p && (p.armPose==PiglinArmPose.DANCING || p.armPose==PiglinArmPose.ADMIRING_ITEM)
                || s instanceof WardenRenderState w && (w.attackAnimationState.isStarted() || w.sonicBoomAnimationState.isStarted()
                    || w.roarAnimationState.isStarted() || w.sniffAnimationState.isStarted())) return;
        if (s instanceof ArmedEntityRenderState a) {
            // Ao transportar a besta abaixada, o piglin tem uma mão livre.
            boolean carregando=s instanceof PiglinRenderState p && p.armPose==PiglinArmPose.DEFAULT;
            if (!carregando && br.com.galaxico.cliente.itens.Mobs.besta(a)) {
                // O item continua alinhado à mão principal. A de apoio fica junto à coronha.
                for (int lado=0;lado<2;lado++) {
                    var ombro=m.get(lado==0?"right_arm":"left_arm");
                    if (ombro==null || !(ombro.hasChild("gx_cotovelo") || ombro.hasChild(Esqueleto.DOBRA))) continue;
                    float flexao=q.peso*(.42f+.09f*cos(TAU*q.fase+lado*3.141593f));
                    ombro.xRot+=.6f*flexao;
                    if (ombro.hasChild(Esqueleto.DOBRA)) Esqueleto.dobrar(ombro,-flexao);
                    else ombro.getChild("gx_cotovelo").xRot=-flexao;
                    var manga=m.get(lado==0?"right_sleeve":"left_sleeve");
                    if (manga!=null && manga.hasChild("gx_cotovelo")) manga.getChild("gx_cotovelo").xRot=-flexao;
                }
                return;
            }
            if (!carregando && (a.leftArmPose!=null && a.leftArmPose.isTwoHanded()
                    || a.rightArmPose!=null && a.rightArmPose.isTwoHanded())) return;
            if (s instanceof SkeletonRenderState && !a.getMainHandItemStack().isEmpty()
                    && br.com.galaxico.cliente.itens.Mobs.arco(a.getMainHandItemState())!=null) return;
        }
        braco(m.get("right_arm"),true,q.fase,s,q);
        braco(m.get("left_arm"),false,volta(q.fase+.5f),s,q);
    }

    private static void braco(ModelPart raiz,boolean direita,float fase,LivingEntityRenderState s,Passada.Quadro q) {
        if (raiz==null || !raiz.visible) return;
        boolean antigo=raiz.hasChild(Esqueleto.DOBRA);
        if (!antigo && !raiz.hasChild("gx_cotovelo")) return;
        var braco=raiz.getChild(antigo?Esqueleto.DOBRA:"gx_cotovelo");
        boolean armado=false;
        float w=q.peso;
        if (s instanceof ArmedEntityRenderState a) {
            armado=direita?!a.rightHandItemStack.isEmpty() || !a.rightHandItemState.isEmpty()
                :!a.leftHandItemStack.isEmpty() || !a.leftHandItemState.isEmpty();
            if (direita==(a.mainArm==HumanoidArm.RIGHT)) w*=1-seno(a.swingAnimation*3.141593f);
        }
        float vai=cos(TAU*fase);
        float retorna=cos(TAU*(fase-.085f));
        float dobra=.49f-.26f*retorna+.45f*q.corrida;
        boolean estendido=s instanceof ZombieRenderState z && z.isAggressive || s instanceof ZombifiedPiglinRenderState;
        if (armado) {
            if (s instanceof ArmedEntityRenderState a && a.swingAnimation>0 && Math.abs(raiz.xRot)>1.25f) return;
            dobra=.37f-.14f*retorna+.15f*q.corrida;
            raiz.xRot+=w*(dobra+braco.xRot)*.45f;
        } else {
            float ombro=(.53f+.23f*q.corrida)*vai+.18f;
            if (estendido) ombro=-1.07f+.21f*vai;
            if (q.ar>0) {
                float u=q.progresso;
                boolean guia=direita==q.guiaDireita;
                float alvo=guia?salto(u,.90f,.45f,-.28f):salto(u,-1.05f,-.53f,.14f);
                ombro=mistura(ombro,estendido?-.95f+.24f*alvo:alvo,q.ar);
                dobra=mistura(dobra,salto(u,1.18f,.96f,.73f),q.ar);
                raiz.zRot+=(direita?1:-1)*q.ar*salto(u,.13f,.34f,.21f);
            }
            if (s instanceof EndermanRenderState || s instanceof WardenRenderState) {
                ombro*=.62f;
                dobra*=.65f;
            }
            raiz.xRot=mistura(raiz.xRot,ombro,w);
            raiz.zRot+=w*(direita?1:-1)*(.083f+.063f*vai);
        }
        float flexao=mistura(braco.xRot,-dobra,w);
        if (antigo) Esqueleto.dobrar(raiz,flexao);
        else braco.xRot=flexao;
        String nome=direita?"right_sleeve":"left_sleeve";
        if (raiz.hasChild(nome) && raiz.getChild(nome).hasChild("gx_cotovelo"))
            raiz.getChild(nome).getChild("gx_cotovelo").xRot=flexao;
    }

    private static void sapo(ModelPart raiz,String nome,float fase,Passada.Quadro q) {
        if (raiz==null) return;
        String id=nome.endsWith("foot")?"gx_joelho":"gx_cotovelo";
        if (!raiz.hasChild(id)) return;
        var junta=raiz.getChild(id);
        float alto=mistura(Math.max(0,-seno(TAU*fase)),salto(q.progresso,.12f,.96f,.35f),q.ar);
        junta.xRot=mistura(junta.xRot,(id.equals("gx_cotovelo")?-1:1)*(.24f+.87f*alto),q.peso);
        if (raiz.hasChild(nome)) {
            var pe=raiz.getChild(nome);
            float d=pe.getInitialPose().y()-junta.y;
            pe.y+=d*(cos(junta.xRot)-1);
            pe.z+=d*seno(junta.xRot);
            pe.xRot-=raiz.xRot*.78f*q.peso;
        }
    }

    private static void aranha(Map<String,ModelPart> m,Passada.Quadro q) {
        par(m,"right_hind_leg","left_hind_leg",.785f,q.fase,q);
        par(m,"right_middle_hind_leg","left_middle_hind_leg",.393f,q.fase+.45f,q);
        par(m,"right_middle_front_leg","left_middle_front_leg",-.393f,q.fase+.90f,q);
        par(m,"right_front_leg","left_front_leg",-.785f,q.fase+1.35f,q);
    }
    private static void par(Map<String,ModelPart> m,String d,String e,float base,float fase,Passada.Quadro q) {
        lateral(m.get(d),-1,base,volta(fase),q);
        lateral(m.get(e),1,base,volta(fase+.5f),q);
    }
    private static void lateral(ModelPart raiz,int lado,float base,float fase,Passada.Quadro q) {
        if (raiz==null || !raiz.hasChild("gx_joelho")) return;
        var j=raiz.getChild("gx_joelho");
        var pe=j.getChild("gx_ponta");
        float alto=mistura(Math.max(0,-seno(TAU*fase)),salto(q.progresso,.63f,.96f,.21f),q.ar);
        float w=q.peso;
        j.zRot=mistura(j.zRot,lado*(.62f+.32f*alto),w);
        pe.zRot=mistura(pe.zRot,lado*(.31f-.24f*alto),w);
        float alvo=11.2f*seno(base)+q.frente*q.comprimento*recuo(fase);
        float a=Math.abs(j.x),b=Math.abs(pe.x);
        float raio=a+b*cos(j.zRot)+(15-a-b)*cos(j.zRot+pe.zRot);
        raiz.yRot=mistura(raiz.yRot,-lado*(float)Math.asin(Math.clamp(alvo/raio,-.925f,.925f)),w);
        Spider.apoiar(raiz,lado,-lado*TAU*fase,w);
        raiz.zRot-=lado*(.23f*q.ar+.095f*q.pouso);
    }
}
