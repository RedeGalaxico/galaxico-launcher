package br.com.galaxico.cliente;

import br.com.galaxico.cliente.anim.Animador;
import br.com.galaxico.cliente.armadura.Modelo;
import br.com.galaxico.cliente.jetpack.JetpackClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Melhorias visuais do servidor Galáxico. O servidor funciona igual para quem joga sem o mod. */
public final class GalaxicoCliente implements ClientModInitializer {
    private static boolean apresentado;
    private static boolean confirmouMenu;
    private static KeyMapping teclaAnimacoes, teclaMaos, teclaHuds;

    /** Avisa o servidor que este cliente desenha as armaduras sozinho. */
    public record Ola() implements CustomPacketPayload {
        static final Type<Ola> TYPE = new Type<>(Identifier.fromNamespaceAndPath("galaxico", "cliente_v1"));
        static final StreamCodec<FriendlyByteBuf, Ola> CODEC = new StreamCodec<>() {
            @Override public Ola decode(FriendlyByteBuf buf) { buf.readUnsignedByte(); return new Ola(); }
            @Override public void encode(FriendlyByteBuf buf, Ola ola) { buf.writeByte(1); }
        };
        @Override public Type<Ola> type() { return TYPE; }
    }

    private static boolean verificado;
    public record Pronto() implements CustomPacketPayload {
        static final Type<Pronto> TYPE=new Type<>(Identifier.fromNamespaceAndPath("galaxico","preload_v1"));
        static final StreamCodec<FriendlyByteBuf,Pronto> CODEC=new StreamCodec<>(){
            public Pronto decode(FriendlyByteBuf b){b.skipBytes(Pilha.assinatura.length);return new Pronto();}
            public void encode(FriendlyByteBuf b,Pronto p){b.writeBytes(Pilha.assinatura);}
        };
        public Type<Pronto> type(){return TYPE;}
    }
    @Override public void onInitializeClient() { Sons.ligar(); br.com.galaxico.cliente.anim.FerrumFX.init();
        Opcoes.carregar();
        Huds.carregar();
        Telas.iniciar();
        TelaSenha.iniciar();
        PayloadTypeRegistry.serverboundPlay().register(Pronto.TYPE,Pronto.CODEC);
        JetpackClient.register();
        Animador.registrarVoo();
        br.com.galaxico.cliente.anim.PoseCompartilhada.registrar();
        br.com.galaxico.cliente.jetpack.AgulhaCliente.register();
        br.com.galaxico.cliente.itens.Itens3D.registrar();
        br.com.galaxico.cliente.jei.Receitas.registrar();
        MapaMissoes.registrar();
        ArvoreHabilidades.registrar();
        BancadaTela.registrar();
        RotasTela.registrar();
        LimiteVoo.registrar();
        TelaTerreno.registrar();
        TelaAjuda.registrar();
        TelaLoja.registrar();
        TelaTrabalhos.registrar();
        TelaColecoes.registrar();
        TelaCaixas.registrar();
        TelaChefes.registrar();
        TelaTalismas.registrar();
        TelaMenu.registrar();
        TelaCatalogo.registrar();
        var grupo = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("galaxico", "visual"));
        teclaAnimacoes = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.animacoes",
            InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), grupo));
        teclaMaos = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.primeira_pessoa",
            InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), grupo));
        teclaHuds = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.huds",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, grupo));
        PayloadTypeRegistry.serverboundPlay().register(Ola.TYPE, Ola.CODEC);
        ClientPlayConnectionEvents.DISCONNECT.register((rede, cliente) -> cliente.execute(() -> {
            apresentado = false; verificado=false; br.com.galaxico.cliente.jetpack.FrotaGpu.limpar();
            Animador.limpar();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(GalaxicoCliente::tick);
    }

    private static void tick(Minecraft cliente) {
        br.com.galaxico.cliente.anim.PoseCompartilhada.tick(cliente);
        if (!confirmouMenu && cliente.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen
            && cliente.gui.overlay() == null) {
            confirmouMenu = true;
            CompatibilidadeGrafica.menuCarregado();
        }
        if (cliente.player == null) return;
        if(!verificado && ClientPlayNetworking.canSend(Pronto.TYPE)){
            verificado=true;
            if(Pilha.ativa(cliente))ClientPlayNetworking.send(new Pronto());
        }
        if (Opcoes.armaduras3d && !apresentado && ClientPlayNetworking.canSend(Ola.TYPE)) {
            ClientPlayNetworking.send(new Ola());
            apresentado = true;
        }
        if (cliente.player.tickCount % 40 == 0) Animador.varrer();
        while (teclaHuds.consumeClick()) if (cliente.gui.screen() == null) cliente.gui.setScreen(new EditorHuds(null));
        while (teclaAnimacoes.consumeClick()) avisar(cliente, "animacoes", Opcoes.animacoes = !Opcoes.animacoes);
        while (teclaMaos.consumeClick()) avisar(cliente, "primeira_pessoa", Opcoes.primeiraPessoa = !Opcoes.primeiraPessoa);
    }

    private static void avisar(Minecraft cliente, String nome, boolean ligado) {
        Opcoes.salvar();
        cliente.player.sendOverlayMessage(Component.translatable("galaxico.opcao." + nome + (ligado ? ".sim" : ".nao")));
    }

    /** Pacotes recarregados (F3+T): relê as malhas. */
    public static void recarregar() {
        br.com.galaxico.cliente.jetpack.FrotaGpu.limpar();
        Modelo.esquecer();
        JetpackClient.esquecer();
    }
}
