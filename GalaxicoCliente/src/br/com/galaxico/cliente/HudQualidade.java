package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.Qualidade;
import java.io.*;
import java.security.*;
import java.util.HexFormat;
import java.util.concurrent.atomic.LongAdder;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

/** Somente folhas gráficas validadas pelo gerador. Uma alteração do PNG invalida a variante. */
public final class HudQualidade {
    private HudQualidade() {}
    private static final String NIVEL = Qualidade.texturas("hud");
    private static final String BASE = "/assets/galaxico/hud-res/" + NIVEL + "/";
    private static final LongAdder usos = new LongAdder();
    private static final ThreadLocal<MessageDigest> SHA = ThreadLocal.withInitial(() -> {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException ex) { throw new AssertionError(ex); }
    });

    public static byte[] selecionar(byte[] original) {
        if ("alta".equals(NIVEL) || original.length < 24) return original;
        String nome = HexFormat.of().formatHex(SHA.get().digest(original));
        try (var arq = HudQualidade.class.getResourceAsStream(BASE + nome + ".png")) {
            if (arq == null) return original;
            byte[] arte = arq.readAllBytes();
            if (arte.length < 24) return original;
            usos.increment();
            return arte;
        } catch (IOException e) {
            return original;
        }
    }

    public static NativeImage lerGui(InputStream fluxo, Identifier id) throws IOException {
        String path = id.getPath();
        if ("alta".equals(NIVEL) || !"minecraft".equals(id.getNamespace())
                || !(path.startsWith("textures/gui/container/") || path.startsWith("container/")
                || path.startsWith("textures/gui/sprites/container/") || path.startsWith("hud/")
                || path.startsWith("textures/gui/sprites/hud/"))) return NativeImage.read(fluxo);
        byte[] original = fluxo.readAllBytes();
        byte[] dados = selecionar(original);
        if (dados != original) {
            try {
                NativeImage imagem = NativeImage.read(new ByteArrayInputStream(dados));
                System.out.println("[GX_HUD] " + NIVEL + " " + id + " " + imagem.getWidth() + "x" + imagem.getHeight());
                return imagem;
            } catch (IOException falha) {
                System.err.println("[GX_HUD] Variante indisponível para " + id);
            }
        }
        return NativeImage.read(new ByteArrayInputStream(original));
    }

    public static String resumo() { return "hud=" + NIVEL + " leiturasReduzidas=" + usos.sum(); }
}
