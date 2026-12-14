package br.com.galaxico.cliente.itens;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;

import java.util.IdentityHashMap;
import java.util.Map;

/** Tudo o que os seletores `when` e as expressões `progress` podem perguntar, lido uma vez por item e quadro. */
final class Contexto {
    private static final Map<CustomData, CompoundTag> TAGS = new IdentityHashMap<>();

    ItemStack pilha = ItemStack.EMPTY;
    ItemDisplayContext ctx = ItemDisplayContext.NONE;
    Entity entidade;
    LivingEntity dono;
    Identifier itemModel;
    CustomModelData cmd;
    boolean primeira, voo, vestido, maoPrincipal, maoDireita, comCorpo;
    boolean golpe, usando, carregada, bloqueando, agachado, correndo, naAgua, noChao, recarga, pescando;
    float tiquesUso, progressoGolpe, progressoRecarga, desgaste, puxaBesta, queda, desdeBloqueio = 1e6f;
    float faseGolpe = -1;                 // golpe de mineração do plugin (stroke): tiques decorridos / duração
    boolean montado, giroLanca;
    String tipoCarga = "";
    private CustomData dados;
    private CompoundTag tag;
    private boolean tagLida;

    /** entidade: dono do desenho (pode ser nula). corpo: a pergunta vale para gestos do corpo (mão ou peça vestida). */
    Contexto preparar(ItemStack pilha, ItemDisplayContext ctx, Entity entidade, boolean voo, boolean vestido, float parcial) {
        this.pilha = pilha;
        this.ctx = ctx;
        this.entidade = entidade;
        this.voo = voo;
        this.vestido = vestido;
        itemModel = pilha.get(DataComponents.ITEM_MODEL);
        cmd = pilha.get(DataComponents.CUSTOM_MODEL_DATA);
        dados = pilha.get(DataComponents.CUSTOM_DATA);
        tagLida = false;
        tag = null;
        primeira = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        boolean mao = primeira || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        dono = entidade instanceof LivingEntity v ? v : null;
        comCorpo = dono != null && (mao || vestido);
        maoDireita = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        maoPrincipal = true;
        golpe = usando = carregada = bloqueando = agachado = correndo = naAgua = noChao = recarga = pescando = false;
        tiquesUso = progressoGolpe = progressoRecarga = 0;
        faseGolpe = -1;
        var cp = pilha.get(DataComponents.CHARGED_PROJECTILES);
        carregada = cp != null && !cp.isEmpty();
        tipoCarga = !carregada ? "" : cp.contains(net.minecraft.world.item.Items.FIREWORK_ROCKET) ? "rocket" : "arrow";
        montado = giroLanca = false;
        puxaBesta = queda = 0;
        desdeBloqueio = 1e6f;
        desgaste = pilha.isDamageableItem() && pilha.getMaxDamage() > 0 ? (float) pilha.getDamageValue() / pilha.getMaxDamage() : 0;
        if (entidade instanceof Player jogador) {
            recarga = jogador.getCooldowns().isOnCooldown(pilha);
            progressoRecarga = recarga ? jogador.getCooldowns().getCooldownPercent(pilha, parcial) : 0;
            faseGolpe = recarga ? RelogioGolpe.fase(jogador.getCooldowns(), pilha, parcial) : -1;
        }
        if (comCorpo && !vestido) {
            maoPrincipal = maoDireita == (dono.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
            var mao2 = maoPrincipal ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            usando = dono.isUsingItem() && dono.getUsedItemHand() == mao2;
            if (usando) {
                tiquesUso = dono.getTicksUsingItem(parcial);
                // Antes de o jogo preencher CHARGED_PROJECTILES, a outra mão indica o foguete.
                if(!carregada && pilha.is(net.minecraft.world.item.Items.CROSSBOW)
                    && (maoPrincipal?dono.getOffhandItem():dono.getMainHandItem()).is(net.minecraft.world.item.Items.FIREWORK_ROCKET))
                    tipoCarga="rocket";
                int carga = net.minecraft.world.item.CrossbowItem.getChargeDuration(pilha, dono);
                puxaBesta = carga > 0 ? Math.min(1, tiquesUso / carga) : 0;
            }
            bloqueando = usando && dono.isBlocking();
            var g = dono.getCurrentSwing();
            golpe = dono.isSwinging() && (g == null || g.hand() == mao2);
            if (golpe) progressoGolpe = dono.getSwingAnimation(parcial);
            pescando = dono instanceof Player p && p.fishing != null;
        }
        if (dono != null) {
            agachado = dono.isShiftKeyDown() || dono.isCrouching();
            correndo = dono.isSprinting();
            naAgua = dono.isInWater();
            noChao = dono.onGround();
            montado = dono.isPassenger();
            queda = (float) dono.fallDistance;
            giroLanca = dono.isAutoSpinAttack();
            desdeBloqueio = Bloqueios.desde(dono, parcial);
        } else if (entidade != null) {
            naAgua = entidade.isInWater();
            noChao = entidade.onGround();
        }
        return this;
    }

    /** Some com o estado do corpo (GUI, chão, moldura): só valem os dados do item. */
    Contexto semCorpo() {
        golpe = usando = bloqueando = agachado = correndo = pescando = montado = giroLanca = false;
        tiquesUso = progressoGolpe = puxaBesta = queda = 0;
        return this;
    }

    String estadoDoItem() {
        if (voo) return "thrown";
        if (vestido) return "worn";
        return switch (ctx) {
            case GROUND -> "ground";
            case FIXED, ON_SHELF -> "frame";
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> "held";
            default -> "";
        };
    }

    CompoundTag dados() {
        if (tagLida) return tag;
        tagLida = true;
        if (dados == null || dados.isEmpty()) return tag = null;
        tag = TAGS.get(dados);
        if (tag == null) {
            if (TAGS.size() > 256) TAGS.clear();
            tag = dados.copyTag();
            TAGS.put(dados, tag);
        }
        return tag;
    }
}
