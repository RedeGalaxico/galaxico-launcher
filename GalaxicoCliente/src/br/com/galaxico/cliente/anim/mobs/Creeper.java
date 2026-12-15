package br.com.galaxico.cliente.anim.mobs;

import br.com.galaxico.cliente.anim.PassosMobs;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import static br.com.galaxico.cliente.anim.PassosMobs.seno;

public final class Creeper {
    private Creeper() {}

    public static void aplicar(ModelPart raiz, LivingEntityRenderState s) {
        if (raiz == null || !(s instanceof CreeperRenderState c)) return;
        float alerta = Math.clamp(c.swelling, 0, 1);
        float v = PassosMobs.velocidade(s);
        float fase = s.walkAnimationPos * .6662f;
        float passo = v * (1 - .72f * alerta);
        float repouso = (1 - v) * (1 - alerta);
        float ar = repouso * seno(s.ageInTicks * .095f);
        float tremor = alerta * alerta * seno(s.ageInTicks * 1.85f);

        // As diagonais se alternam e as patas da frente seguem com um pequeno atraso.
        float tras = seno(fase), frente = seno(fase - .09f);
        pata(Bones.osso(raiz, "right_hind_leg"), tras, passo, alerta);
        pata(Bones.osso(raiz, "left_hind_leg"), -tras, passo, -alerta);
        pata(Bones.osso(raiz, "right_front_leg"), -frente, passo, alerta);
        pata(Bones.osso(raiz, "left_front_leg"), frente, passo, -alerta);

        var cintura = Bones.osso(raiz, "body");
        if (cintura != null) {
            cintura.yRot += .082f * passo * tras + .021f * tremor;
            cintura.xRot += .016f * ar + .028f * passo * seno(2 * fase) + .064f * alerta;
        }
    }

    private static void pata(ModelPart pe, float fase, float passo, float abertura) {
        if (pe == null) return;
        float sobe = passo * Math.max(0, fase);
        pe.xRot += .32f * sobe * fase;
        pe.zRot += .072f * abertura;
    }
}
