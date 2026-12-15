package br.com.galaxico.cliente.itens;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.mixin.ItemLayerAccessor;
import br.com.galaxico.cliente.mixin.ItemStateAccessor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.illager.AbstractIllager.IllagerArmPose;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;

/** Lê a camada realmente selecionada para a mão neste quadro, inclusive na passada de sombra. */
public final class Mobs {
    private static final float RAD=(float)Math.PI/180;
    private Mobs() {}

    private static Quadro quadro(ItemStackRenderState estado) {
        var acesso=(ItemStateAccessor)estado;
        if (acesso.galaxico$camadas()!=1) return null;
        var dado=((ItemLayerAccessor)acesso.galaxico$lista()[0]).galaxico$argumento();
        return dado instanceof Quadro q && q.terceira && q.maoPrincipal ? q : null;
    }

    public static ArcoVisual arco(ItemStackRenderState estado) {
        var q=quadro(estado);
        return q!=null && q.usarArcoMob ? q.arcoMob : null;
    }

    private static float onda(float x) { return (float)Math.sin(x); }

    public static void humanoide(HumanoidModel<?> m, HumanoidRenderState s) {
        if (!Opcoes.animacoes || s.isBaby) return;
        boolean ossos=s instanceof SkeletonRenderState;
        boolean morto=s instanceof ZombieRenderState || s instanceof ZombifiedPiglinRenderState;
        if (!ossos && !morto && !(s instanceof PiglinRenderState)) return;
        if (s instanceof PiglinRenderState p && (p.armPose==PiglinArmPose.DANCING || p.armPose==PiglinArmPose.ADMIRING_ITEM)) return;
        int lado=s.mainArm==HumanoidArm.RIGHT?1:-1;
        var q=quadro(lado>0?s.rightHandItemState:s.leftHandItemState);
        boolean livre=!s.isPassenger && !s.isInWater && !s.isCrouching && !s.isFallFlying
            && !s.isVisuallySwimming && s.swimAmount==0 && s.deathTime==0 && !s.isAutoSpinAttack;
        if (!livre && (q==null || !q.usarArcoMob)) return;
        float fase=s.walkAnimationPos*.6662f, v=livre?Math.clamp(s.walkAnimationSpeed,0,1):0;
        var trilha=br.com.galaxico.cliente.anim.mobs.Passada.de(s);
        if (livre && trilha.ativa) {
            fase=6.2831853f*trilha.fase;
            v=trilha.peso;
        }
        float passa=onda(fase)*v, passo=onda(fase+1.5707963f)*v;
        float ar=onda(s.ageInTicks*(ossos?.108f:.082f));
        if (livre) {
            // Peso de um pé ao outro. A cabeça compensa a rotação sem mudar a direção do olhar.
            // Limita a abertura das pernas retas e mantém a sola de apoio no chão.
            m.rightLeg.xRot=(float)Math.atan(.68f*m.rightLeg.xRot);
            m.leftLeg.xRot=(float)Math.atan(.68f*m.leftLeg.xRot);
            float apoio=Math.abs(passa>=0?m.leftLeg.xRot:m.rightLeg.xRot);
            float desce=12*(1-(float)Math.cos(apoio))-(ossos?1:2)*onda(apoio);
            if (trilha.ativa) desce=br.com.galaxico.cliente.anim.mobs.Marcha.quadril(trilha,12);
            float inclina=(morto?.067f:.026f)*v+.009f*ar;
            if (trilha.ativa) inclina+=br.com.galaxico.cliente.anim.mobs.Marcha.inclinacao(trilha);
            m.body.zRot+=passa*(morto?.078f:.046f);
            m.body.yRot+=passo*(ossos?.15f:.103f);
            m.body.xRot+=inclina;
            m.body.x+=12*m.body.zRot;
            m.body.z-=12*inclina;
            m.body.y+=desce;
            m.head.setPos(m.body.x,m.body.y+.085f*ar,m.body.z);
            m.head.zRot-=.025f*passa;
            m.rightLeg.y+=desce;
            m.leftLeg.y+=desce;
            if (ossos && s.legsEquipment.isEmpty() && s.feetEquipment.isEmpty()) {
                joelho(m.rightLeg,Math.max(0,passa));
                joelho(m.leftLeg,Math.max(0,-passa));
            }
            if (morto && !s.isUsingItem) {
                float arrasto=(.125f*passo+.032f*ar)*(1-s.swingAnimation);
                m.rightArm.xRot+=arrasto;
                m.leftArm.xRot-=arrasto;
            }
        }
        if (q!=null && q.usarArcoMob) {
            var a=q.arcoMob;
            var apoio=lado>0?m.leftArm:m.rightArm;
            var corda=lado>0?m.rightArm:m.leftArm;
            // Evita que a pose instantânea do jogo antecipe a transição do modelo 3D.
            corda.setRotation(-.13f-.43f*passo*lado+.027f*ar,0,.09f*lado);
            if (trilha.ativa) {
                float vai=lado*onda(6.2831853f*trilha.fase+1.5707963f);
                float dobra=trilha.peso*(.43f-.21f*vai+.2f*trilha.corrida);
                corda.xRot+=trilha.peso*(.32f*vai+.5f*dobra);
                Esqueleto.dobrar(corda,-dobra);
            }
            ombros(m);
            if (a.calcular(m,null,q.inst,lado,passo*lado*.105f)) {
                Esqueleto.alcanceOsseo(apoio,a.esquerda,-lado,1);
                Esqueleto.alcanceOsseo(corda,a.direita,lado,a.peso);
                if (livre) {
                    float base=a.extensao*(1-v);
                    m.rightLeg.zRot+=.085f*base;
                    m.leftLeg.zRot-=.085f*base;
                    m.rightLeg.yRot+=.16f*base*lado;
                    m.leftLeg.yRot+=.16f*base*lado;
                }
            }
            return;
        }
        if (q!=null) item(q,m.body,m.head,m.rightArm,m.leftArm,lado,passo);
        ombros(m);
    }

    private static void joelho(ModelPart perna,float impulso) {
        float dobra=.68f*impulso*impulso;
        perna.xRot-=.47f*dobra;
        Esqueleto.dobrar(perna,dobra);
        if (perna.hasChild(Esqueleto.DOBRA))
            perna.getChild(Esqueleto.DOBRA).getChild(Esqueleto.PE).xRot=-.27f*dobra;
    }

    private static void ombros(HumanoidModel<?> m) {
        float x=5*(float)Math.cos(m.body.yRot), z=5*onda(m.body.yRot), y=5*m.body.zRot;
        m.rightArm.setPos(m.body.x-x,m.body.y+2-y,m.body.z+z);
        m.leftArm.setPos(m.body.x+x,m.body.y+2+y,m.body.z-z);
    }

    public static void invasor(IllagerRenderState s, ModelPart cabeca, ModelPart d, ModelPart e,
                               ModelPart pernaD, ModelPart pernaE) {
        if (!Opcoes.animacoes || s.isRiding || s.isInWater || s.deathTime>0) return;
        float fase=s.walkAnimationPos*.6662f, v=Math.clamp(s.walkAnimationSpeed,0,1);
        float passo=v*onda(fase+1.5707963f);
        cabeca.zRot+=.035f*v*onda(fase)+.009f*onda(s.ageInTicks*.084f);
        pernaD.y-=.63f*v*Math.max(0,onda(fase));
        pernaE.y-=.63f*v*Math.max(0,-onda(fase));
        if (s.armPose!=IllagerArmPose.ATTACKING && s.armPose!=IllagerArmPose.CROSSBOW_HOLD
                && s.armPose!=IllagerArmPose.CROSSBOW_CHARGE && s.armPose!=IllagerArmPose.NEUTRAL) return;
        int lado=s.mainArm==HumanoidArm.RIGHT?1:-1;
        var q=quadro(lado>0?s.rightHandItemState:s.leftHandItemState);
        if (q!=null) item(q,null,cabeca,d,e,lado,passo);
    }

    private static void item(Quadro q, ModelPart corpo, ModelPart cabeca, ModelPart d, ModelPart e,
                             int lado, float passo) {
        var i=q.inst;
        var id=q.g.id;
        boolean espada=id.equals("espada_vanilla"), besta=Pegada.besta(id);
        if (!espada && !besta && !id.equals("machado_oficina") && !id.equals("trident_ressonancia_abissal")
                && !id.equals("spear_naris_oficina") && !id.equals("mace_forja_ignea")) return;
        var principal=lado>0?d:e;
        var apoio=lado>0?e:d;
        float w=i.braco[7];
        if (corpo!=null) corpo.yRot+=lado*i.braco[6]*RAD*w;
        if (i.bracoDireitoTem && w>0) {
            braco(principal,cabeca,i,0,lado,w);
            if (espada) principal.xRot-=.22f*lado*passo*w*(1-i.espada.gesto);
            if (!i.duasMaos && (espada || id.equals("machado_oficina")) && principal.hasChild("gx_cotovelo")) {
                float dobra=(.24f+.078f*lado*passo)*w*(espada?1-.74f*i.espada.gesto:1);
                principal.xRot+=.5f*dobra;
                principal.getChild("gx_cotovelo").xRot=-dobra;
                String manga=lado>0?"right_sleeve":"left_sleeve";
                if (principal.hasChild(manga) && principal.getChild(manga).hasChild("gx_cotovelo"))
                    principal.getChild(manga).getChild("gx_cotovelo").xRot=-dobra;
            }
        }
        if (i.duasMaos && i.bracoEsquerdoTem && !i.outraOcupada)
            braco(apoio,cabeca,i,3,lado,w*Pegada.curva(i.apoio));
        if (espada && !i.outraOcupada) {
            var livre=i.espada.livre;
            apoio.xRot+=(-.42f*livre.y+.33f*livre.z)*livre.w;
            apoio.zRot-=lado*.31f*livre.x*livre.w;
        }
    }

    public static boolean besta(ArmedEntityRenderState s) {
        var q=quadro(s.getMainHandItemState());
        return q!=null && Pegada.besta(q.g.id);
    }

    public static void mao(ArmedEntityRenderState s,ModelPart braco,com.mojang.blaze3d.vertex.PoseStack pilha) {
        boolean antigo=braco.hasChild(Esqueleto.DOBRA);
        if (antigo && s instanceof SkeletonRenderState) return; // O modelo de esqueleto tem seu próprio translateToHand.
        if (!antigo && !braco.hasChild("gx_cotovelo")) return;
        var d=braco.getChild(antigo?Esqueleto.DOBRA:"gx_cotovelo");
        if (Math.abs(d.xRot)<.0001f) return;
        pilha.translate(d.x/16,d.y/16,d.z/16);
        pilha.mulPose(new org.joml.Matrix4f().rotationX(d.xRot));
        pilha.translate(-d.x/16,-d.y/16,-d.z/16);
        if (besta(s)) {
            pilha.translate(0,10f/16,0);
            pilha.mulPose(new org.joml.Matrix4f().rotationX(-.4f*d.xRot));
            pilha.translate(0,-10f/16,0);
        }
    }

    private static void braco(ModelPart parte,ModelPart cabeca,Instancia i,int o,int lado,float w) {
        float x=i.braco[o]*RAD, y=lado*i.braco[o+1]*RAD, z=lado*i.braco[o+2]*RAD;
        if (i.mira) { x+=cabeca.xRot; y+=cabeca.yRot; }
        parte.xRot+=w*(x-parte.xRot);
        parte.yRot+=w*(y-parte.yRot);
        parte.zRot+=w*(z-parte.zRot);
    }
}
