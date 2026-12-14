package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.Opcoes;
import br.com.galaxico.cliente.anim.Esqueleto;
import br.com.galaxico.cliente.armadura.Desenho;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.itens.Desenhista;
import br.com.galaxico.cliente.itens.Itens3D;
import br.com.galaxico.cliente.jetpack.Piloto.Limb;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mesmo esqueleto para a pele e para as peças vestidas nos três assentos. */
public final class Ocupante {
    private static final EquipmentSlot[] LUGARES = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static EquipmentLayerRenderer equipamento;
    private static final Map<ModelLayerLocation, List<Trecho>> malhas = new HashMap<>();

    public static void iniciar(EquipmentLayerRenderer renderer) {
        equipamento = renderer;
        malhas.clear();
    }

    static void desenhar(LevelRenderContext ctx, Matrix4f root, AbstractClientPlayer player,
                         boolean first, int luz, Matrix4f tronco, Matrix4f head, Limb[] arms, Limb[] legs) {
        // Encurtar a projeção do tórax a partir da cintura, só na visão interna.
        // A gola mais alta deve ficar abaixo do horizonte mesmo durante a frenagem.
        var body = first ? new Matrix4f(tronco).translate(0, -2.79f, 0)
                .scale(1, .77f, .80f).translate(0, 2.79f, .18f) : tronco;
        var skin = player.getSkin();
        boolean slim = skin.model() == PlayerModelType.SLIM;
        Ocupante sentado = null;
        // A cabeça do próprio observador fica atrás da câmera, inclusive com elmo.
        for (int i = first ? 1 : 0; i < LUGARES.length; i++) {
            var item = player.getItemBySlot(LUGARES[i]);
            if (item.isEmpty()) continue;
            if (sentado == null) sentado = new Ocupante(root, body, head, arms, legs, slim);
            sentado.vestir(ctx, player, item, i, slim, luz);
        }
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.entityCutout(skin.body().texturePath()),(pose,out)->{
            var draw=new Piloto.Skin(pose.pose().mul(root,new Matrix4f()),out,luz);
            for(int layer=0;layer<2;layer++){
                float e=.07f*layer;
                if(!first){
                    draw.box(head,3.88f+.29f*layer,3.88f+.29f*layer,3.88f+.29f*layer,32*layer,0,8,8,8,0,8);
                }
                draw.box(body,3.95f+e,5.66f+e,1.95f+e,16,16+16*layer,8,12,4,0,12);
                for(int i=0;i<2;i++){
                    int u=i==0?32+16*layer:40,v=i==0?48:16+16*layer;
                    var a=arms[i];var leg=legs[i];int w=slim?3:4;
                    float width=(slim?1.42f:1.74f)+e;
                    draw.box(a.upper(),width,a.a()+.19f+e,1.76f+e,u,v,w,12,4,0,6);
                    draw.box(a.lower(),width,a.b()+.13f+e,1.74f+e,u,v,w,12,4,6,5);
                    var palm=new Matrix4f(a.lower()).translate(0,-a.b()*.5f,0);
                    draw.box(palm,width+.04f,1.17f+e,1.76f+e,u,v,w,12,4,9,3);
                    u=i==0?16-16*layer:0;v=i==0?48:16+16*layer;
                    draw.box(leg.upper(),1.91f+e,leg.a()+.14f+e,1.88f+e,u,v,4,12,4,0,6);
                    draw.box(leg.lower(),1.91f+e,leg.b()+.21f+e,1.85f+e,u,v,4,12,4,6,6);
                }
            }
        });
    }

    // Ordem de Modelo.Ancora e Modelo.Junta. Coordenadas em pixels do ModelPart.
    private final Matrix4f[] partes = new Matrix4f[10], juntas = new Matrix4f[12];

    private Ocupante(Matrix4f root, Matrix4f body, Matrix4f head, Limb[] arms, Limb[] legs, boolean slim) {
        partes[0] = alinhar(root, head, .485f, .485f, .485f, 0, -4);
        partes[1] = alinhar(root, body, 3.95f/8, 5.66f/12, 1.95f/4, 0, 6);
        for (int lado = 0; lado < 2; lado++) {
            int sinal = lado == 0 ? -1 : 1;
            // Os punhos da nave começam pela esquerda, as peças pela direita.
            membro(root, arms[1-lado], lado, 6*sinal, 6, slim ? .41f : .445f, .445f);
            membro(root, legs[1-lado], 2+lado, 2*sinal, 18, 1.91f/4, 1.88f/4);
            juntas[4+lado] = juntas[10+lado] = juntas[2+lado];
            partes[6+lado] = partes[8+lado] = new Matrix4f(juntas[2+lado]).translate(2*sinal, 22, 0);
        }
    }

    private static Matrix4f alinhar(Matrix4f root, Matrix4f local, float sx, float sy, float sz, int x, int y) {
        return root.mul(local, new Matrix4f()).scale(-sx, -sy, sz).translate(-x, -y, 0);
    }

    private void membro(Matrix4f root, Limb m, int i, int x, int y, float sx, float sz) {
        partes[2+i] = alinhar(root, m.upper(), sx, m.a()/6, sz, x, y-3);
        juntas[i] = alinhar(root, m.lower(), sx, m.b()/6, sz, x, y+3);
        var pivo = m.upper().transformPosition(new Vector3f(0, -m.a()/2, 0));
        var meio = m.upper().getNormalizedRotation(new Quaternionf())
                .slerp(m.lower().getNormalizedRotation(new Quaternionf()), .5f);
        juntas[6+i] = alinhar(root, new Matrix4f().translation(pivo).rotate(meio), sx, (m.a()+m.b())/12, sz, x, y);
    }

    private void vestir(LevelRenderContext ctx, AbstractClientPlayer player, ItemStack item, int i, boolean slim, int luz) {
        var pilha = ctx.poseStack();
        var fila = ctx.submitNodeCollector();
        var armadura = Opcoes.armaduras3d ? Modelo.doItem(item, i) : null;
        if (armadura != null) {
            var ossos = armadura.matrizes(i, partes, null, null, player.tickCount, juntas);
            Desenho.enviar(armadura, i, ossos, pilha, fila, luz, OverlayTexture.NO_OVERLAY, item.hasFoil());
            return;
        }
        var vestivel = Itens3D.vestivel(item, i, player);
        if (vestivel != null) {
            Desenhista.vestir(vestivel, partes, pilha, fila, luz, OverlayTexture.NO_OVERLAY, item.hasFoil());
            return;
        }
        var eq = item.get(DataComponents.EQUIPPABLE);
        var lugar = LUGARES[i];
        if (equipamento == null || eq == null || eq.slot() != lugar || eq.assetId().isEmpty()) return;
        var camada = (slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR).get(lugar);
        var tipo = lugar == EquipmentSlot.LEGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID;
        for (var trecho : malhas.computeIfAbsent(camada, Ocupante::separar)) {
            pilha.pushPose();
            try {
                pilha.mulPose(trecho.junta < 0 ? partes[trecho.parte] : juntas[trecho.junta]);
                pilha.mulPose(trecho.repouso);
                equipamento.renderLayers(tipo, eq.assetId().get(), trecho.modelo, Unit.INSTANCE, item, pilha, fila, luz, 0);
            } finally {
                pilha.popPose();
            }
        }
    }

    // Reutiliza os cortes do DobraMixin e as texturas, tingimentos e acabamentos do próprio jogo.
    private record Trecho(int parte, int junta, Matrix4f repouso, Model.Simple modelo) {}

    private static List<Trecho> separar(ModelLayerLocation camada) {
        var trechos = new ArrayList<Trecho>();
        var modelo = Minecraft.getInstance().getEntityModels().bakeLayer(camada);
        modelo.visit(new PoseStack(), (pose, nome, indice, cubo) -> {
            int parte = nome.contains("head") ? 0 : nome.contains("right_arm") ? 2 :
                    nome.contains("left_arm") ? 3 : nome.contains("right_leg") ? 4 : nome.contains("left_leg") ? 5 : 1;
            int junta = nome.contains(Esqueleto.JUNTA) ? parte+4 : nome.contains(Esqueleto.DOBRA) ? parte-2 : -1;
            var malha = new Model.Simple(new ModelPart(List.of(cubo), Map.of()), RenderTypes::armorCutoutNoCull);
            trechos.add(new Trecho(parte, junta, new Matrix4f().scaling(16).mul(pose.pose()), malha));
        });
        return trechos;
    }
}