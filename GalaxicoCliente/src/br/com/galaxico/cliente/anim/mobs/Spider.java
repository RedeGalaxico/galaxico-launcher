package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import static br.com.galaxico.cliente.anim.PassosMobs.seno;

public final class Spider {
    private Spider() {}

    public static void aplicar(ModelPart r, LivingEntityRenderState s) {
        if (!PassosMobs.ativo(s)) return;
        float v = PassosMobs.velocidade(s);
        float fase = s.walkAnimationPos * 1.3324f;
        float ar = s.ageInTicks * .095f;
        // Dois grupos de quatro patas, com atraso progressivo até a frente.
        par(r, "right_hind_leg", "left_hind_leg", fase, ar, v);
        par(r, "right_middle_hind_leg", "left_middle_hind_leg", fase + 2.90f, ar - .45f, v);
        par(r, "right_middle_front_leg", "left_middle_front_leg", fase - .48f, ar - .90f, v);
        par(r, "right_front_leg", "left_front_leg", fase + 2.42f, ar - 1.35f, v);
    }

    private static void par(ModelPart r, String direita, String esquerda, float fase, float ar, float v) {
        float passo = seno(fase);
        float base = .42f + .043f * (1 - v) * seno(ar);
        dobrar(Bones.osso(r, direita), -1, passo, base, v);
        dobrar(Bones.osso(r, esquerda), 1, -passo, base, v);
    }

    private static void dobrar(ModelPart ponta, int lado, float passo, float base, float v) {
        if (ponta == null) return;
        float apoio = Math.max(0, passo);
        float subida = Math.max(0, -passo);
        ponta.zRot = lado * (base + v * (.11f * apoio - .15f * subida * subida));
    }

    /** Projeta os três segmentos já dobrados no plano vertical após a passada vanilla. */
    public static void apoiar(ModelPart perna,int lado,float fase,float velocidade) {
        if (!perna.hasChild("gx_joelho")) return;
        var meio=perna.getChild("gx_joelho");
        if (!meio.hasChild("gx_ponta")) return;
        var fim=meio.getChild("gx_ponta");
        double a=lado*meio.zRot,b=a+lado*fim.zRot;
        double coxa=Math.abs(meio.x),tibia=Math.abs(fim.x),tarso=15-coxa-tibia;
        double horizontal=Math.cos(perna.yRot)*(coxa+tibia*Math.cos(a)+tarso*Math.cos(b));
        double vertical=tibia*Math.sin(a)+tarso*Math.sin(b);
        float sobe=Math.max(0,lado*seno(fase));
        double alvo=23.15-perna.y-2.3*velocidade*sobe*sobe;
        double giro=Math.asin(Math.clamp(alvo/Math.hypot(horizontal,vertical),-.99,.99));
        perna.zRot=lado*(float)(giro-Math.atan2(vertical,horizontal));
    }
}
