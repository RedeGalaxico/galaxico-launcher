package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;

import static br.com.galaxico.cliente.anim.PassosMobs.seno;

/** Movimento secundário após o ajuste dos ombros e das mãos. */
public final class Skeleton {
    private Skeleton() {}

    public static void aplicar(HumanoidModel<?> m, SkeletonRenderState s) {
        if (!PassosMobs.ativo(s) || s.isPassenger || s.isCrouching || s.isFallFlying
                || s.isVisuallySwimming || s.swimAmount > 0 || s.isAutoSpinAttack) return;

        float v = PassosMobs.velocidade(s);
        float fase = s.walkAnimationPos * .6662f;
        float repouso = (1 - v) * seno(s.ageInTicks * .108f - .55f);
        float golpe = seno(Math.clamp(s.swingAnimation, 0, 1) * (float)Math.PI);
        float solto = s.isUsingItem ? .32f : 1;

        // Desfaz parte do giro das costelas sem deslocar as pernas de apoio.
        if (m.body.hasChild("gx_cintura") && s.chestEquipment.isEmpty() && s.legsEquipment.isEmpty()) {
            var cintura = m.body.getChild("gx_cintura");
            cintura.yRot -= .128f * v * seno(fase + 1.5707963f) + .012f * repouso * solto;
            cintura.xRot -= .008f * repouso + .016f * golpe * solto;
        }

        if (m.head.hasChild("gx_mandibula") && s.headEquipment.isEmpty()) {
            var mandibula = m.head.getChild("gx_mandibula");
            float impacto = Math.max(0, seno(2 * fase - 1.94f));
            float estalo = Math.max(0, seno(s.ageInTicks * .108f - .92f));
            float abertura = solto * (.045f * v * impacto * impacto
                    + .031f * (1 - v) * estalo * estalo * estalo + .067f * golpe);
            // O pivô fica no centro do corte. Compensa a rotação na borda traseira.
            mandibula.xRot += abertura;
            mandibula.y += 4 * seno(abertura);
        }
    }
}
