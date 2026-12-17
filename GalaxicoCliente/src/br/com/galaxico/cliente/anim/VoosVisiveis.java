package br.com.galaxico.cliente.anim;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Lista completa do voo livre visível para esta conexão. Uma lista vazia também é informação. */
record VoosVisiveis(Set<UUID> jogadores) implements CustomPacketPayload {
    static final Type<VoosVisiveis> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxicoequipamentos", "voo_v1"));
    static final StreamCodec<FriendlyByteBuf, VoosVisiveis> CODEC = new StreamCodec<>() {
        @Override public VoosVisiveis decode(FriendlyByteBuf b) {
            int total = b.readUnsignedShort();
            if (total == 65535 && !b.isReadable()) return new VoosVisiveis(null);
            if (total > 2047 || b.readableBytes() != total * 16) throw new IllegalArgumentException("Lista de voo inválida");
            var ids = new HashSet<UUID>();
            for (int i = 0; i < total; i++) ids.add(b.readUUID());
            return new VoosVisiveis(Set.copyOf(ids));
        }
        @Override public void encode(FriendlyByteBuf b, VoosVisiveis v) {
            b.writeShort(v.jogadores == null ? 65535 : v.jogadores.size());
            if (v.jogadores != null) v.jogadores.forEach(b::writeUUID);
        }
    };
    private static Set<UUID> ativos;

    @Override public Type<VoosVisiveis> type() { return TIPO; }

    static void registrar() {
        PayloadTypeRegistry.clientboundPlay().register(TIPO, CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TIPO, (dados, contexto) -> ativos = dados.jogadores);
    }

    static void limpar() { ativos = null; }
    static boolean sincronizado() { return ativos != null; }
    static boolean contem(UUID id) { return ativos != null && ativos.contains(id); }
}
