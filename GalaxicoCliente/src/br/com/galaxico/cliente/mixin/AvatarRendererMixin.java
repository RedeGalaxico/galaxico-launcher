package br.com.galaxico.cliente.mixin;

import br.com.galaxico.cliente.anim.Animador;
import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.anim.PoseCompartilhada;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import br.com.galaxico.cliente.jetpack.JetpackClient;
import br.com.galaxico.cliente.jetpack.JetpackLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    @Unique private PlayerModel galaxico$modeloDeAmostra;

    protected AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void galaxico$addJetpack(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        br.com.galaxico.cliente.jetpack.Ocupante.iniciar(context.getEquipmentRenderer());
        addLayer(new JetpackLayer(this));
        galaxico$modeloDeAmostra = new PlayerModel(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        PoseCompartilhada.modelosDisponiveis(context.getEntityRenderDispatcher());
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL"))
    private void galaxico$extrair(Avatar avatar, AvatarRenderState output, float partialTick, CallbackInfo ci) {
        var pecas = ((Vestido) output).galaxico$pecas();
        // a segunda camada da skin atravessaria a armadura
        if (pecas[Modelo.ELMO] != null) output.showHat = false;
        if (pecas[Modelo.PEITO] != null) output.showJacket = output.showLeftSleeve = output.showRightSleeve = false;
        if (pecas[Modelo.GREVAS] != null) output.showLeftPants = output.showRightPants = false;
        Animador.extrair(avatar, output, partialTick);
        JetpackClient.extrair(avatar, output);
        PoseCompartilhada.preparar(avatar, output);
        if (PoseCompartilhada.deveCapturar(avatar, output)) {
            galaxico$modeloDeAmostra.setupAnim(output);
            PoseCompartilhada.enviar(galaxico$modeloDeAmostra, output);
        }
    }

    /** O braço original em primeira pessoa (mapas, por exemplo) usa o mesmo boneco: volta o cotovelo ao repouso. */
    @Inject(method = "renderHand", at = @At("HEAD"))
    private void galaxico$bracoReto(PoseStack pilha, SubmitNodeCollector fila, int luz, Identifier pele, ModelPart braco, boolean manga, CallbackInfo ci) {
        if (!braco.hasChild(Esqueleto.DOBRA)) return;
        var dobra = braco.getChild(Esqueleto.DOBRA);
        dobra.resetPose();
        dobra.getChild(Esqueleto.DOBRA_FORA).visible = manga;
        braco.getChild(Esqueleto.JUNTA).visible = false;
    }
}
