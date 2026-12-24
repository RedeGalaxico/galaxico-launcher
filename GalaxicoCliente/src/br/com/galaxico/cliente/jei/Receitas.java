package br.com.galaxico.cliente.jei;

import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Catálogo que o plugin GalaxicoReceitas envia. Sem o JEI instalado, o canal nem é aberto. */
public final class Receitas {
    static final int VERSAO = 1;
    /** Uma lista de pilhas alterna no mesmo espaço; vazia é um espaço vazio da grade. */
    public record Parte(List<ItemStack> opcoes, String nota) {}
    public record Categoria(String id, String titulo, ItemStack icone, List<ItemStack> bancadas) {}
    public record Receita(int categoria, boolean grade, List<Parte> entradas, List<Parte> saidas, List<String> notas) {}
    public record Catalogo(List<ItemStack> itens, List<Categoria> categorias, List<Receita> receitas) {}

    record Pedaco(byte[] dados) implements CustomPacketPayload {
        static final Type<Pedaco> TIPO = new Type<>(Identifier.fromNamespaceAndPath("galaxicoreceitas", "catalogo"));
        static final StreamCodec<FriendlyByteBuf, Pedaco> CODEC = new StreamCodec<>() {
            @Override public Pedaco decode(FriendlyByteBuf b) {
                var v = new byte[b.readableBytes()];
                b.readBytes(v);
                return new Pedaco(v);
            }
            @Override public void encode(FriendlyByteBuf b, Pedaco p) { b.writeBytes(p.dados); }
        };
        @Override public Type<Pedaco> type() { return TIPO; }
    }

    private static int serie, recebidos;
    private static byte[][] partes;
    static volatile Catalogo atual;

    private Receitas() {}

    public static void registrar() {
        // Visual do JEI igual ao dos inventários (gerado por jei-tema/gerar.py). Fica acima das texturas dos mods.
        var fabric = net.fabricmc.loader.api.FabricLoader.getInstance();
        if (fabric.isModLoaded("jei")) net.fabricmc.fabric.api.resource.v1.ResourceLoader.registerBuiltinPack(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("galaxico", "jei_galaxico"), fabric.getModContainer("galaxico").orElseThrow(),
            net.minecraft.network.chat.Component.literal("Galáxico · JEI"), net.fabricmc.fabric.api.resource.v1.pack.PackActivationType.ALWAYS_ENABLED);
        if (!FabricLoader.getInstance().isModLoaded("jei")) return;
        PayloadTypeRegistry.clientboundPlay().register(Pedaco.TIPO, Pedaco.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(Pedaco.TIPO, (p, c) -> receber(p.dados));
        ClientPlayConnectionEvents.DISCONNECT.register((rede, cliente) -> cliente.execute(() -> {
            partes = null;
            atual = null;
        }));
    }

    private static void receber(byte[] dados) {
        try {
            var b = ByteBuffer.wrap(dados);
            if (b.get() != VERSAO) return;
            int id = b.getInt(), i = b.getShort(), n = b.getShort();
            if (n < 1 || n > 512 || i < 0 || i >= n) return;
            if (partes == null || serie != id || partes.length != n) {
                partes = new byte[n][];
                serie = id;
                recebidos = 0;
            }
            if (partes[i] == null) recebidos++;
            partes[i] = new byte[b.remaining()];
            b.get(partes[i]);
            if (recebidos < n) return;
            var junto = new ByteArrayOutputStream();
            for (var p : partes) junto.write(p);
            partes = null;
            byte[] bruto;
            try (var z = new GZIPInputStream(new ByteArrayInputStream(junto.toByteArray()))) {
                bruto = z.readNBytes(1 << 25);
            }
            atual = ler(bruto);
            LoggerFactory.getLogger("Galaxico").info("Catálogo do JEI: {} receitas, {} itens", atual.receitas.size(), atual.itens.size());
            PluginJei.aplicar();
        } catch (Exception e) {
            partes = null;
            LoggerFactory.getLogger("Galaxico").warn("O catálogo do JEI não pôde ser lido", e);
        }
    }

    private static Catalogo ler(byte[] bruto) {
        var b = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bruto), Minecraft.getInstance().getConnection().registryAccess());
        int n = b.readVarInt();
        var pilhas = new ArrayList<ItemStack>(n);
        var lista = new ArrayList<ItemStack>();
        for (int i = 0; i < n; i++) {
            boolean mostrar = b.readBoolean();
            var s = ItemStack.OPTIONAL_STREAM_CODEC.decode(b);
            pilhas.add(s);
            if (mostrar && !s.isEmpty()) lista.add(s);
        }
        var categorias = new ArrayList<Categoria>();
        for (int i = b.readVarInt(); i > 0; i--) {
            String id = b.readUtf(), titulo = b.readUtf();
            var icone = pilhas.get(b.readVarInt());
            var bancadas = new ArrayList<ItemStack>();
            for (int k = b.readVarInt(); k > 0; k--) bancadas.add(pilhas.get(b.readVarInt()));
            categorias.add(new Categoria(id, titulo, icone, bancadas));
        }
        var receitas = new ArrayList<Receita>();
        for (int i = b.readVarInt(); i > 0; i--) {
            int c = b.readVarInt();
            boolean grade = b.readBoolean();
            var entradas = partes(b, pilhas);
            var saidas = partes(b, pilhas);
            var notas = new ArrayList<String>();
            for (int k = b.readVarInt(); k > 0; k--) notas.add(b.readUtf());
            receitas.add(new Receita(c, grade, entradas, saidas, notas));
        }
        return new Catalogo(lista, categorias, receitas);
    }

    private static List<Parte> partes(RegistryFriendlyByteBuf b, List<ItemStack> pilhas) {
        var l = new ArrayList<Parte>();
        for (int n = b.readVarInt(); n > 0; n--) {
            int k = b.readVarInt();
            if (k == 0) { l.add(new Parte(List.of(), "")); continue; }
            var o = new int[k];
            for (int i = 0; i < k; i++) o[i] = b.readVarInt();
            int qtd = b.readVarInt();
            var opcoes = new ArrayList<ItemStack>(k);
            for (int i : o) opcoes.add(pilhas.get(i).copyWithCount(qtd));
            l.add(new Parte(opcoes, b.readUtf()));
        }
        return l;
    }

    /** Identidade do item personalizado: a variante, quando existe, ou o cadastro do EcoItems. */
    public static String id(ItemStack s) {
        var dados = s.get(DataComponents.CUSTOM_DATA);
        if (dados == null) return null;
        var valores = dados.copyTag().getCompoundOrEmpty("PublicBukkitValues");
        String v = valores.getStringOr("galaxicobancadas:variante", "");
        if (v.isEmpty()) v = valores.getStringOr("ecoitems:item", "");
        return v.isEmpty() ? null : v;
    }
}
