package br.com.galaxico.cliente.anim;

import br.com.galaxico.cliente.Opcoes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;

/** Instantâneos do esqueleto em terceira pessoa. A câmera e as mãos em primeira pessoa são locais. */
public final class PoseCompartilhada {
    private static final int CAMPOS = 43;
    private static final float PIXEL = 512, RADIANO = 4096, VOLTA = (float) (2 * Math.PI);
    private static final long EXPIRA = 450_000_000L;
    private static final Map<UUID, Transicao> RECEBIDAS = new HashMap<>();
    private static LocalPlayer ultimoJogador;
    private static int ultimoTick = -1;
    private static boolean enviando;
    private static Object ultimoMundo;
    private static EntityRenderDispatcher renderizadores;
    private static AvatarRenderState estadoDeReserva;

    private PoseCompartilhada() {}

    public interface Estado {
        Amostra galaxico$poseRemota();
        void galaxico$poseRemota(Amostra pose);
    }

    private static short[] ler(FriendlyByteBuf b) {
        if (!b.isReadable()) return null;
        if (b.readableBytes() != CAMPOS * Short.BYTES) throw new IllegalArgumentException("Tamanho da pose");
        short[] campos = new short[CAMPOS];
        for (int i = 0; i < CAMPOS; i++) campos[i] = b.readShort();
        return campos;
    }

    private static void escrever(FriendlyByteBuf b, short[] valores) {
        if (valores != null) for (short valor : valores) b.writeShort(valor);
    }

    record Envio(short[] valores) implements CustomPacketPayload {
        static final Type<Envio> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxicoequipamentos", "pose_jogador_v1"));
        static final StreamCodec<FriendlyByteBuf, Envio> CODEC = StreamCodec.of(
            (b, p) -> escrever(b, p.valores), b -> new Envio(ler(b)));
        @Override public Type<Envio> type() { return TIPO; }
    }

    record Recebimento(UUID jogador, short[] valores) implements CustomPacketPayload {
        static final Type<Recebimento> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxicoequipamentos", "pose_visivel_v1"));
        static final StreamCodec<FriendlyByteBuf, Recebimento> CODEC = StreamCodec.of(
            (b, p) -> { b.writeUUID(p.jogador); escrever(b, p.valores); },
            b -> new Recebimento(b.readUUID(), ler(b)));
        @Override public Type<Recebimento> type() { return TIPO; }
    }

    public static void modelosDisponiveis(EntityRenderDispatcher dispatcher) {
        renderizadores = dispatcher;
        estadoDeReserva = null;
    }

    public static void registrar() {
        PayloadTypeRegistry.serverboundPlay().register(Envio.TIPO, Envio.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Recebimento.TIPO, Recebimento.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Recebimento.TIPO, (pacote, contexto) -> receber(pacote, System.nanoTime()));
        ClientPlayConnectionEvents.DISCONNECT.register((rede, cliente) -> cliente.execute(() -> {
            RECEBIDAS.clear();
            ultimoJogador = null;
            ultimoTick = -1;
            ultimoMundo = null;
            estadoDeReserva = null;
            enviando = false;
        }));
    }

    static void receber(Recebimento pacote, long agora) {
        if (pacote.valores == null) {
            RECEBIDAS.remove(pacote.jogador);
            return;
        }
        Amostra proxima = new Amostra(pacote.valores);
        var anterior = RECEBIDAS.get(pacote.jogador);
        Amostra origem = anterior == null || agora - anterior.recebida > EXPIRA ? proxima : anterior.amostra(agora);
        RECEBIDAS.put(pacote.jogador, new Transicao(origem, proxima, agora));
    }

    public static void tick(Minecraft mc) {
        if (ultimoMundo != mc.level) {
            ultimoMundo = mc.level;
            RECEBIDAS.clear();
        }
        long agora = System.nanoTime();
        RECEBIDAS.values().removeIf(t -> agora - t.recebida > EXPIRA);
        if ((!Opcoes.animacoes || mc.player == null) && enviando && ClientPlayNetworking.canSend(Envio.TIPO)) {
            ClientPlayNetworking.send(new Envio(null));
            enviando = false;
        }
        var local = mc.player;
        // A câmera pode pular o corpo local, por exemplo ao mirar em primeira pessoa.
        if (local == null || !Opcoes.animacoes || mc.isPaused() || mc.gui.screen() != null
                || !ClientPlayNetworking.canSend(Envio.TIPO) || renderizadores == null
                || (ultimoJogador == local && local.tickCount - ultimoTick < 2)) return;
        if ((Object) renderizadores.getRenderer(local) instanceof AvatarRenderer renderer) {
            if (estadoDeReserva == null) estadoDeReserva = new AvatarRenderState();
            renderer.extractRenderState(local, estadoDeReserva, 1);
        }
    }

    public static boolean deveCapturar(Avatar avatar, AvatarRenderState estado) {
        var mc = Minecraft.getInstance();
        if (avatar != mc.player || !(avatar instanceof LocalPlayer local)
                || !Opcoes.animacoes || mc.isPaused() || mc.gui.screen() != null
                || !ClientPlayNetworking.canSend(Envio.TIPO) || estado.isSpectator
                || estado.deathTime > 0 || estado.bedOrientation != null || local.isSleeping()) return false;
        if (ultimoJogador == local && ultimoTick == local.tickCount) return false;
        ultimoJogador = local;
        ultimoTick = local.tickCount;
        return true;
    }

    public static void enviar(HumanoidModel<?> modelo, AvatarRenderState estado) {
        ClientPlayNetworking.send(new Envio(capturar(modelo, estado.bodyRot)));
        enviando = true;
    }

    public static void preparar(Avatar avatar, AvatarRenderState estado) {
        Amostra pose = null;
        if (Opcoes.animacoes && avatar instanceof RemotePlayer && estado.deathTime <= 0
                && !estado.isSpectator && estado.bedOrientation == null && !avatar.isSleeping()) {
            var transicao = RECEBIDAS.get(avatar.getUUID());
            long agora = System.nanoTime();
            if (transicao != null && agora - transicao.recebida <= EXPIRA) {
                pose = transicao.amostra(agora);
                estado.bodyRot = pose.rotacaoCorpo();
            }
        }
        ((Estado) estado).galaxico$poseRemota(pose);
    }

    private static ModelPart[] membros(HumanoidModel<?> m) {
        return new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
    }

    private static short codificar(float valor, float escala) {
        return (short) Math.clamp(Math.round(valor * escala), Short.MIN_VALUE, Short.MAX_VALUE);
    }

    static short[] capturar(HumanoidModel<?> m, float yaw) {
        short[] valores = new short[CAMPOS];
        int i = 0;
        for (var parte : membros(m)) {
            valores[i++] = codificar(parte.x, PIXEL);
            valores[i++] = codificar(parte.y, PIXEL);
            valores[i++] = codificar(parte.z, PIXEL);
            valores[i++] = codificar(parte.xRot, RADIANO);
            valores[i++] = codificar(parte.yRot, RADIANO);
            valores[i++] = codificar(parte.zRot, RADIANO);
        }
        for (float junta : Esqueleto.juntas(m)) valores[i++] = codificar(junta, RADIANO);
        valores[i] = codificar((float) Math.toRadians(Mth.wrapDegrees(yaw)), RADIANO);
        return valores;
    }

    public static void aplicar(HumanoidModel<?> modelo, AvatarRenderState estado) {
        var pose = ((Estado) estado).galaxico$poseRemota();
        if (pose != null) pose.aplicar(modelo);
    }

    public static final class Amostra {
        private final float[] valores;

        Amostra(short[] origem) {
            valores = new float[CAMPOS];
            for (int i = 0; i < CAMPOS; i++) valores[i] = origem[i] / (posicao(i) ? PIXEL : RADIANO);
        }

        private Amostra(float[] valores) { this.valores = valores; }
        private static boolean posicao(int i) { return i < 36 && i % 6 < 3; }
        float rotacaoCorpo() { return (float) Math.toDegrees(valores[42]); }

        Amostra misturar(Amostra outra, float t) {
            if (t <= 0) return this;
            if (t >= 1) return outra;
            var resultado = new float[CAMPOS];
            for (int i = 0; i < CAMPOS; i++) {
                float delta = outra.valores[i] - valores[i];
                if (!posicao(i)) delta -= VOLTA * Math.round(delta / VOLTA);
                resultado[i] = valores[i] + t * delta;
            }
            return new Amostra(resultado);
        }

        void aplicar(HumanoidModel<?> m) {
            var partes = membros(m);
            int i = 0;
            for (var p : partes) {
                p.setPos(valores[i], valores[i + 1], valores[i + 2]);
                p.setRotation(valores[i + 3], valores[i + 4], valores[i + 5]);
                i += 6;
            }
            for (int j = 0; j < 4; j++) Esqueleto.dobrar(partes[2 + j], valores[36 + j]);
            for (int j = 0; j < 2; j++) {
                var perna = partes[4 + j];
                if (!perna.hasChild(Esqueleto.DOBRA)) continue;
                var canela = perna.getChild(Esqueleto.DOBRA);
                if (canela.hasChild(Esqueleto.PE)) canela.getChild(Esqueleto.PE).xRot = valores[40 + j];
            }
        }
    }

    private record Transicao(Amostra origem, Amostra destino, long recebida) {
        Amostra amostra(long agora) { return origem.misturar(destino, (agora - recebida) / 50_000_000f); }
    }
}
