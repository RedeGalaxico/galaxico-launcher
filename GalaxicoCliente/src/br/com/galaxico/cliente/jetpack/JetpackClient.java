package br.com.galaxico.cliente.jetpack;

import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.armadura.Vestido;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class JetpackClient {
    private static final String NAMESPACE = "galaxicoequipamentos";
    private static final Map<UUID, Visual> WORN = new HashMap<>();
    private static final Map<UUID, Jato> JATOS = new HashMap<>();
    private static boolean negotiated;

    public interface State {
        Jato galaxico$jato();
        void galaxico$jato(Jato jato);
        float[] galaxico$medida();
        void galaxico$medida(float[] medida);
    }

    private JetpackClient() {}

    public record Hello() implements CustomPacketPayload {
        private static final Type<Hello> TYPE = new Type<>(Identifier.fromNamespaceAndPath(NAMESPACE, "jetpack_v2"));
        private static final StreamCodec<FriendlyByteBuf, Hello> CODEC = new StreamCodec<>() {
            @Override public Hello decode(FriendlyByteBuf buf) { buf.readUnsignedByte(); return new Hello(); }
            @Override public void encode(FriendlyByteBuf buf, Hello hello) { buf.writeByte(2); }
        };
        @Override public Type<Hello> type() { return TYPE; }
    }

    public record HelloV3() implements CustomPacketPayload {
        private static final Type<HelloV3> TYPE = new Type<>(Identifier.fromNamespaceAndPath(NAMESPACE, "jetpack_v3"));
        private static final StreamCodec<FriendlyByteBuf, HelloV3> CODEC = new StreamCodec<>() {
            @Override public HelloV3 decode(FriendlyByteBuf buf) { buf.readUnsignedByte(); return new HelloV3(); }
            @Override public void encode(FriendlyByteBuf buf, HelloV3 hello) { buf.writeByte(3); }
        };
        @Override public Type<HelloV3> type() { return TYPE; }
    }

    /** tier: 1 Ígnea, 2 Umbra, 3 Aster, 0 tirou. look: 1 a 10. state: 0 desligado, 1 armado, 2 pairando, 3 impulso. */
    public record Visual(UUID owner, int tier, int look, int state) implements CustomPacketPayload {
        private static final Type<Visual> TYPE = new Type<>(Identifier.fromNamespaceAndPath(NAMESPACE, "jetpack_visual_v2"));
        private static final StreamCodec<FriendlyByteBuf, Visual> CODEC = new StreamCodec<>() {
            @Override public Visual decode(FriendlyByteBuf buf) {
                return new Visual(buf.readUUID(), buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readUnsignedByte());
            }
            @Override public void encode(FriendlyByteBuf buf, Visual v) {
                buf.writeUUID(v.owner).writeByte(v.tier).writeByte(v.look).writeByte(v.state);
            }
        };
        @Override public Type<Visual> type() { return TYPE; }
        /** O motor está segurando o corpo no ar. */
        public boolean sustenta() { return state >= Jato.PAIRANDO; }
    }

    public static void register() {
        JetpackControls.register();
        PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE, Hello.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(HelloV3.TYPE, HelloV3.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Visual.TYPE, Visual.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Visual.TYPE, (visual, context) -> receber(visual));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
            WORN.clear();
            JATOS.clear();
            negotiated = false;
        }));
        ClientTickEvents.END_CLIENT_TICK.register(JetpackClient::tick);
    }

    public static void receber(Visual visual) {
        if (visual.tier < 1 || visual.tier > JatoModelo.PLANETAS.length || visual.look < 1 || visual.look > JatoModelo.APARENCIAS || visual.state > 3) {
            WORN.remove(visual.owner);
            JATOS.remove(visual.owner);
            return;
        }
        var antes = WORN.put(visual.owner, visual);
        var jato = JATOS.computeIfAbsent(visual.owner, id -> new Jato());
        jato.usar(JatoModelo.de(visual.tier, visual.look), visual.state);
        var mundo = Minecraft.getInstance().level;
        if (antes != null && antes.state == 0 && visual.state > 0 && mundo != null && mundo.getPlayerByUUID(visual.owner) instanceof Avatar dono) {
            jato.ligou();
            Graos.partida(mundo, dono, jato);
        }
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;
        if (!negotiated && ClientPlayNetworking.canSend(HelloV3.TYPE)) {
            ClientPlayNetworking.send(new HelloV3());
            negotiated = true;
        } else if (!negotiated && ClientPlayNetworking.canSend(Hello.TYPE)) {
            ClientPlayNetworking.send(new Hello());
            negotiated = true;
        }
        if (client.isPaused()) return;
        for (var e : JATOS.entrySet()) {
            var dono = client.level.getPlayerByUUID(e.getKey());
            if (dono == null || dono.isInvisible() || dono.isSpectator()) continue;
            var jato = e.getValue();
            // em primeira pessoa ninguém chama extrair(): o motor precisa continuar andando
            if (System.nanoTime() - jato.desenhado > 120_000_000L) jato.avancar(dono, dono.yBodyRot);
            Graos.soltar(client.level, dono, jato);
        }
    }

    public static Visual visual(UUID owner) { return WORN.get(owner); }

    public static void extrair(Avatar avatar, AvatarRenderState saida) {
        var state = (State) saida;
        var jato = saida.isInvisible ? null : JATOS.get(avatar.getUUID());
        state.galaxico$jato(jato);
        if (jato == null) return;
        jato.avancar(avatar, saida.bodyRot);
        // o fogo ilumina quem veste
        int clarao = Math.round(9 * Math.min(1, jato.forca + jato.arranque * .5f));
        if (LightCoordsUtil.block(saida.lightCoords) < clarao) saida.lightCoords = LightCoordsUtil.pack(clarao, LightCoordsUtil.sky(saida.lightCoords));
        var peito = ((Vestido) saida).galaxico$pecas()[Modelo.PEITO];
        state.galaxico$medida(peito != null ? JatoModelo.medida(peito.id)
            : avatar.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? JatoModelo.PELE : JatoModelo.COMUM);
    }

    public static void esquecer() {
        JatoModelo.esquecer();
        JatoVitrine.esquecer();
        for (var v : WORN.values()) JATOS.get(v.owner).usar(JatoModelo.de(v.tier, v.look), v.state);
    }
}
