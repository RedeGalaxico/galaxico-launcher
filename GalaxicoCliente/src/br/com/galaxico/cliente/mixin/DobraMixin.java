package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Juntas;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Divide braços e pernas do boneco (e das armaduras comuns) em duas metades, com a textura original. */
@Mixin(PlayerModel.class)
abstract class DobraMixin {
    @Inject(method = "createMesh", at = @At("RETURN"))
    private static void galaxico$juntas(CubeDeformation folga, boolean fino, CallbackInfoReturnable<MeshDefinition> volta) {
        Juntas.dividir(volta.getReturnValue().getRoot());
    }

    @Inject(method = "lambda$createArmorMeshSet$0", at = @At("RETURN"))
    private static void galaxico$juntasDaArmadura(MeshDefinition malha, CallbackInfoReturnable<MeshDefinition> volta) {
        Juntas.dividir(volta.getReturnValue().getRoot());
    }
}
