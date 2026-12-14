package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Esqueleto;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumSet;
import java.util.Set;

/** Divide braços e pernas do boneco (e das armaduras comuns) em duas metades, com a textura original. */
@Mixin(PlayerModel.class)
abstract class DobraMixin {
    @Inject(method = "createMesh", at = @At("RETURN"))
    private static void galaxico$juntas(CubeDeformation folga, boolean fino, CallbackInfoReturnable<MeshDefinition> volta) {
        galaxico$dividir(volta.getReturnValue());
    }

    @Inject(method = "lambda$createArmorMeshSet$0", at = @At("RETURN"))
    private static void galaxico$juntasDaArmadura(MeshDefinition malha, CallbackInfoReturnable<MeshDefinition> volta) {
        galaxico$dividir(volta.getReturnValue());
    }

    @Unique private static void galaxico$dividir(MeshDefinition malha) {
        var raiz = malha.getRoot();
        galaxico$membro(raiz, "right_arm", "right_sleeve", 4, false);
        galaxico$membro(raiz, "left_arm", "left_sleeve", 4, false);
        galaxico$membro(raiz, "right_leg", "right_pants", 6, true);
        galaxico$membro(raiz, "left_leg", "left_pants", 6, true);
    }

    @Unique private static void galaxico$membro(PartDefinition raiz, String nome, String capa, float y, boolean comPe) {
        var antigo = raiz.getChild(nome);
        if (antigo == null) return;
        CubeListBuilder cima = CubeListBuilder.create(), baixo = CubeListBuilder.create(), meio = CubeListBuilder.create(), pe = CubeListBuilder.create();
        galaxico$cortar(antigo, y, cima, baixo, meio, comPe ? pe : null);
        var membro = raiz.addOrReplaceChild(nome, cima, ((PartDefinitionAccessor) antigo).galaxico$pose());
        var fora = membro.getChild(capa);
        CubeListBuilder capaCima = CubeListBuilder.create(), capaBaixo = CubeListBuilder.create(), capaMeio = CubeListBuilder.create(), capaPe = CubeListBuilder.create();
        if (fora != null) {
            galaxico$cortar(fora, y, capaCima, capaBaixo, capaMeio, comPe ? capaPe : null);
            membro.addOrReplaceChild(capa, capaCima, ((PartDefinitionAccessor) fora).galaxico$pose());
        }
        var dobra = membro.addOrReplaceChild(Esqueleto.DOBRA, baixo, new PartPose(0, y, 0, 0, 0, 0, 1.004f, 1, 1));
        dobra.addOrReplaceChild(Esqueleto.DOBRA_FORA, capaBaixo, PartPose.ZERO);
        if (comPe) dobra.addOrReplaceChild(Esqueleto.PE, pe, new PartPose(0, 4, 0, 0, 0, 0, 1.003f, 1, 1))
            .addOrReplaceChild(Esqueleto.DOBRA_FORA, capaPe, PartPose.ZERO);
        // a junta gira metade do ângulo e arredonda o lado de fora do cotovelo ou do joelho
        var junta = membro.addOrReplaceChild(Esqueleto.JUNTA, meio, new PartPose(0, y, 0, 0, 0, 0, .997f, .997f, .997f));
        junta.addOrReplaceChild(Esqueleto.DOBRA_FORA, capaMeio, PartPose.ZERO);
    }

    /** Cada caixa de 12 px vira duas de 6; a tampa da ponta é uma terceira caixa só com aquela face. */
    @Unique private static void galaxico$cortar(PartDefinition parte, float y, CubeListBuilder cima, CubeListBuilder baixo, CubeListBuilder meio, CubeListBuilder pe) {
        var emCima = ((CubeListBuilderAccessor) cima).galaxico$caixas();
        var embaixo = ((CubeListBuilderAccessor) baixo).galaxico$caixas();
        for (CubeDefinition original : ((PartDefinitionAccessor) parte).galaxico$caixas()) {
            var c = (CubeDefinitionAccessor) (Object) original;
            var o = c.galaxico$origem();
            var d = c.galaxico$tamanho();
            if (d.y() != 12 || o.y() + 6 != y) { emCima.add(original); continue; }
            var f = (CubeDeformationAccessor) c.galaxico$folga();
            var meia = new CubeDeformation(f.galaxico$x(), f.galaxico$y() / 2, f.galaxico$z());
            float u = c.galaxico$uv().u(), v = c.galaxico$uv().v(), g = f.galaxico$y() / 2;
            float tu = c.galaxico$escala().u(), tv = c.galaxico$escala().v();
            boolean espelho = c.galaxico$espelho();
            emCima.add(new CubeDefinition(null, u, v, o.x(), o.y() - g, o.z(), d.x(), 6, d.z(), meia, espelho, tu, tv, galaxico$faces(c)));
            // com tornozelo a metade de baixo vira canela (4 px) e pé (2 px)
            float alto = pe == null ? 6 : 2;
            var ponta = pe == null ? embaixo : ((CubeListBuilderAccessor) pe).galaxico$caixas();
            if (pe != null) embaixo.add(new CubeDefinition(null, u, v + 6, o.x(), 0, o.z(), d.x(), 4, d.z(),
                new CubeDeformation(f.galaxico$x(), 0, f.galaxico$z()), espelho, tu, tv, c.galaxico$faces()));
            ponta.add(new CubeDefinition(null, u, v + 12 - alto, o.x(), g, o.z(), d.x(), alto, d.z(), meia, espelho, tu, tv, galaxico$faces(c)));
            // por dentro da dobra a ponta usa a textura da manga, não a da palma
            emCima.add(new CubeDefinition(null, u, v + 6, o.x(), o.y() - g, o.z(), d.x(), 6, d.z(), meia, espelho, tu, tv, Set.of(Direction.UP)));
            ((CubeListBuilderAccessor) meio).galaxico$caixas().add(new CubeDefinition(null, u, v + 6 - d.z() / 2, o.x(), -d.z() / 2, o.z(), d.x(), d.z(), d.z(),
                new CubeDeformation(f.galaxico$x(), f.galaxico$z(), f.galaxico$z()), espelho, tu, tv,
                EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)));
            if (c.galaxico$faces().contains(Direction.UP)) {
                ponta.add(new CubeDefinition(null, u, v, o.x(), g, o.z(), d.x(), alto, d.z(), meia, espelho, tu, tv, Set.of(Direction.UP)));
            }
        }
    }

    /** No ModelPart o Y cresce para baixo: UP é a ponta do membro e DOWN é o topo. */
    @Unique private static Set<Direction> galaxico$faces(CubeDefinitionAccessor c) {
        var faces = EnumSet.noneOf(Direction.class);
        faces.addAll(c.galaxico$faces());
        faces.remove(Direction.UP);
        return faces;
    }
}
