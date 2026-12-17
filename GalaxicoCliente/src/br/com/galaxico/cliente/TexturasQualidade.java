package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.Qualidade;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.CRC32;

/** Reduz os pixels antes da montagem do atlas ou do envio da textura à GPU. */
public final class TexturasQualidade {
    private TexturasQualidade() {}

    private record Identidade(String categoria, long crc) {}
    private static final class BetterModel {
        private static final Map<String, Identidade> MAPA = carregar();

        private static Map<String, Identidade> carregar() {
            var entrada = TexturasQualidade.class.getResourceAsStream("/assets/galaxico/qualidade-bettermodel.tsv");
            if (entrada == null) return Map.of();
            var mapa = new HashMap<String, Identidade>();
            try (var leitor = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
                String linha;
                while ((linha = leitor.readLine()) != null) {
                    String[] campos = linha.split("\t");
                    if (campos.length == 3 && !campos[1].isBlank())
                        mapa.put(campos[0], new Identidade(campos[1], Long.parseUnsignedLong(campos[2], 16)));
                }
                return Map.copyOf(mapa);
            } catch (IOException | IllegalArgumentException falha) {
                System.err.println("[GX_TEXTURAS] Mapa BetterModel indisponível: " + falha);
                return Map.of();
            }
        }

        private static Identidade buscar(Identifier id) {
            String nome = id.getPath();
            if (nome.startsWith("textures/")) nome = nome.substring("textures/".length());
            if (!nome.endsWith(".png")) nome += ".png";
            return MAPA.get(nome);
        }

        private static boolean corresponde(Identifier id, NativeImage imagem) {
            Identidade ref = buscar(id);
            if (ref == null) return false;
            CRC32 crc = new CRC32();
            crc.update(imagem.getPixelBytes());
            return crc.getValue() == ref.crc();
        }
    }

    public static String categoria(Identifier id) {
        String caminho = id.getPath();
        if (caminho.startsWith("textures/")) caminho = caminho.substring("textures/".length());
        return switch (id.getNamespace()) {
            case "galaxico" -> {
                if (pasta(caminho, "agulhas/", "vagalumes/", "naves/")) yield "naves";
                if (caminho.startsWith("armaduras/")) yield "armaduras";
                if (pasta(caminho, "mobs/", "entity/mobs/")) yield "mobs";
                if (pasta(caminho, "npcs/", "entity/npcs/")) yield "npcs";
                yield pasta(caminho, "item/", "itens3d/", "vanilla_3d/", "acabamento/", "equipamentos/", "jetpacks/") ? "itens" : null;
            }
            case "bettermodel" -> {
                Identidade identidade = BetterModel.buscar(id);
                yield identidade == null ? null : identidade.categoria();
            }
            case "galaxico_naves" -> caminho.startsWith("item/paint/") ? "naves" : null;
            case "galaxicoequipamentos" -> {
                if (pasta(caminho, "entity/equipment/", "item/armaduras/")) yield "armaduras";
                yield caminho.startsWith("item/") && !pasta(caminho, "item/gui/", "item/terminal/", "item/needles/") ? "itens" : null;
            }
            case "ecoitems" -> caminho.startsWith("item/") && !pasta(caminho, "item/gui/", "item/terminal/", "item/hangar/") ? "itens" : null;
            default -> null;
        };
    }

    private static boolean pasta(String caminho, String... prefixos) {
        for (String prefixo : prefixos) {
            if (caminho.startsWith(prefixo)) return true;
        }
        return false;
    }

    public static int divisor(String categoria, String nivel, int largura, int altura) {
        int desejado = switch (nivel) {
            case "media" -> 2;
            case "baixa" -> 4;
            default -> 1;
        };
        int minimo = categoria.equals("naves") || categoria.equals("armaduras") ? 64 : 32;
        for (int d = desejado; d > 1; d /= 2) {
            if (largura % d == 0 && altura % d == 0 && Math.min(largura, altura) / d >= minimo) return d;
        }
        return 1;
    }

    public static boolean ativa(Identifier id) {
        String categoria = categoria(id);
        return categoria != null && !Qualidade.texturas(categoria).equals("alta");
    }

    public static NativeImage reduzir(Identifier id, NativeImage original) {
        String categoria = categoria(id);
        if (categoria == null || original.format() != NativeImage.Format.RGBA) return original;

        int largura = original.getWidth();
        int altura = original.getHeight();
        int escala = divisor(categoria, Qualidade.texturas(categoria), largura, altura);
        if (escala == 1) return original;
        if (id.getNamespace().equals("bettermodel") && !BetterModel.corresponde(id, original)) return original;

        NativeImage menor = null;
        try {
            menor = new NativeImage(largura / escala, altura / escala, false);
            original.resizeSubRectTo(0, 0, largura, altura, menor);
        } catch (RuntimeException | LinkageError e) {
            if (menor != null) menor.close();
            return original;
        }
        original.close();
        return menor;
    }
}
