package br.com.galaxico.cliente.anim.mobs;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;

public final class Zombie {
    private Zombie() {}

    public static void aplicar(ModelPart raiz, LivingEntityRenderState s) {
        if (raiz==null || !(s instanceof ZombieRenderState z) || z.isBaby || z.deathTime>0) return;
        float fase=z.walkAnimationPos*.6662f;
        float v=Math.clamp(z.walkAnimationSpeed,0,1);
        float ar=(float)Math.sin(z.ageInTicks*.082f);
        float passo=v*(float)Math.sin(fase);
        float golpe=(float)Math.sin(Math.PI*z.swingAnimation);
        float susto=z.hasRedOverlay ? 1f : 0f;

        // A perna esquerda quase raspa o chão. Só a canela que avança dobra.
        ModelPart direita=Bones.osso(raiz,"right_leg"), esquerda=Bones.osso(raiz,"left_leg");
        if (direita!=null) direita.xRot+=.43f*Math.max(0,passo);
        if (esquerda!=null) esquerda.xRot+=.19f*Math.max(0,-passo);

        ModelPart cintura=Bones.osso(raiz,"body"), queixo=Bones.osso(raiz,"head");
        if (cintura!=null) {
            cintura.zRot-=.055f*passo;
            cintura.xRot+=.018f*ar+.09f*susto-.045f*golpe;
        }
        if (queixo!=null) {
            queixo.xRot+=.035f+.029f*ar+.026f*Math.abs(passo)+.108f*golpe+.07f*susto;
        }

        if (z.isUsingItem) return;
        float atraso=v*(float)Math.sin(fase-.65f);
        float dobra=(.16f+.042f*ar)*(1-golpe)+.13f*susto;
        if (z.rightHandItemStack.isEmpty() && z.rightHandItemState.isEmpty()) {
            ModelPart braco=Bones.osso(raiz,"right_arm");
            if (braco!=null) braco.xRot-=dobra+.075f*atraso;
        }
        if (z.leftHandItemStack.isEmpty() && z.leftHandItemState.isEmpty()) {
            ModelPart braco=Bones.osso(raiz,"left_arm");
            if (braco!=null) braco.xRot-=1.45f*dobra-.11f*atraso;
        }
    }
}
