package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.Opcoes;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.entity.Pose;

/** Fases no relógio interpolado do jogo. Sem histórico compartilhado entre entidades ou camadas. */
public final class PassosMobs {
    private PassosMobs() {}

    public static boolean ativo(LivingEntityRenderState s) {
        return Opcoes.animacoes && !s.isBaby && s.pose==Pose.STANDING && !s.isInWater
            && !s.isFullyFrozen && s.deathTime==0;
    }

    public static float seno(float x) { return (float)Math.sin(x); }

    /** Chaves do jogador, com o apoio reparametrizado para a passada do mob. */
    public static float impulsao(float fase,float corrida) {
        float andar=Ciclo.ANDAR.joelho(fase,.5f)/58;
        float correr=Ciclo.CORRER.joelho(fase,.5f)/110;
        return andar+corrida*(correr-andar);
    }
    public static float velocidade(LivingEntityRenderState s) { return Math.clamp(s.walkAnimationSpeed,0,1); }

    public static void quatro(LivingEntityRenderState s,ModelPart cabeca,ModelPart corpo,
                              ModelPart td,ModelPart te,ModelPart fd,ModelPart fe) {
        if (!ativo(s)) return;
        boolean porco=s instanceof PigRenderState;
        boolean vaca=s instanceof CowRenderState;
        boolean rasteja=s instanceof CreeperRenderState;
        if (!porco && !vaca && !rasteja && !(s instanceof SheepRenderState) && !(s instanceof GoatRenderState)) return;
        float v=velocidade(s), fase=s.walkAnimationPos*.6662f;
        float alerta=s instanceof CreeperRenderState c?Math.clamp(c.swelling,0,1):0;
        float ar=seno(s.ageInTicks*(vaca?.073f:porco?.126f:.095f));
        float peso=v*seno(2*fase-1.57f);
        float lado=v*seno(fase);
        float balanco=.10f*ar+(vaca?.30f:.19f)*peso;
        if (corpo!=null) {
            corpo.y+=balanco;
            corpo.zRot+=lado*(porco?.055f:.033f);
        }
        float livre=s instanceof SheepRenderState o?1-o.headEatPositionScale:1;
        if (s instanceof GoatRenderState g && g.rammingXHeadRot!=0) livre=0;
        cabeca.y+=livre*(balanco+.13f*peso);
        cabeca.xRot+=livre*(.018f*ar+(porco?.084f:.042f)*peso);
        cabeca.zRot+=livre*.034f*lado;
        cabeca.z-=livre*.32f*lado;
        // A dianteira recebe o peso ligeiramente depois da traseira.
        float altura=rasteja?.48f:porco?.62f:.86f;
        float atraso=rasteja?.09f:porco?.22f:.34f;
        pe(td,fase,v,altura);
        pe(te,fase+3.141593f,v,altura);
        pe(fd,fase+3.141593f-atraso,v,altura);
        pe(fe,fase-atraso,v,altura);
        if (rasteja) {
            cabeca.y+=.65f*alerta;
            cabeca.xRot+=.105f*alerta;
            td.zRot+=.14f*alerta;
            te.zRot-=.14f*alerta;
            fd.zRot+=.14f*alerta;
            fe.zRot-=.14f*alerta;
        }
    }

    private static void pe(ModelPart p,float fase,float v,float altura) {
        float levanta=Math.max(0,seno(fase));
        p.xRot=(float)Math.atan(.74f*p.xRot)+.105f*v*seno(2*fase)*levanta;
        // A quina inferior da pata rígida faz o contato. Compensa a perda de
        // altura na abertura e só recolhe a pata que avança.
        float comprimento=24-p.getInitialPose().y();
        float apoio=comprimento*(1-(float)Math.cos(p.xRot))-2*Math.abs(seno(p.xRot));
        p.y+=apoio-altura*v*levanta*levanta;
    }

    /** Mantém a quina do casco no chão durante o apoio e amortece a recuperação. */
    public static void casco(ModelPart perna) {
        if (!perna.hasChild("gx_joelho")) return;
        var joelho=perna.getChild("gx_joelho");
        if (!joelho.hasChild("gx_ponta")) return;
        var casco=joelho.getChild("gx_ponta");
        float comprimento=24-perna.getInitialPose().y();
        float flexao=Math.min(1,Math.abs(joelho.xRot)*1.45f);
        perna.xRot-=.4f*joelho.xRot;
        float angulo=perna.xRot+joelho.xRot;
        casco.xRot=-angulo*(.76f-.32f*flexao);
        float sola=angulo+casco.xRot;
        float abaixo=joelho.y*(float)Math.cos(perna.xRot)+casco.y*(float)Math.cos(angulo)
            +(comprimento-joelho.y-casco.y)*(float)Math.cos(sola)+2*Math.abs(seno(sola));
        perna.y+=comprimento-abaixo-1.5f*flexao;
    }

    public static void par(ModelPart d,ModelPart e,float fase,float v) {
        float passo=seno(fase)*v;
        d.zRot+=.18f*Math.max(0,passo);
        e.zRot-=.18f*Math.max(0,-passo);
        d.yRot+=.096f*passo;
        e.yRot-=.096f*passo;
    }
}
