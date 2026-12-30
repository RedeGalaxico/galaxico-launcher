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
                if (pasta(caminho, "mobs/", "entity/mobs/", "chefes/")) yield "mobs";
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
            case "galaxico_sabres" -> caminho.startsWith("particulas/") ? null : "itens";
            case "ferrum" -> caminho.startsWith("item/metal_") ? "itens" : null;
            case "ecoitems" -> caminho.startsWith("item/") && !pasta(caminho, "item/gui/", "item/terminal/") ? "itens" : null;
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
        // A camada de NPCs combina UV e PNG. Sem ela, preservar a leitura do rosto na base.
        if ("npcs".equals(categoria)) return 1;
        if ("itens".equals(categoria)) {
            int limite = switch (nivel) { case "media" -> 128; case "baixa" -> 32; default -> 512; };
            int d = 1;
            while (Math.min(largura, altura) / d >= 2 * limite
                    && largura % (2*d) == 0 && altura % (2*d) == 0) d *= 2;
            return d;
        }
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

    private record Dimensao(int largura, int altura) {}
    private static final class AtlasItens {
        static final Map<String, Dimensao> dimensoes = carregar();
        private static Map<String, Dimensao> carregar() {
            var entrada = TexturasQualidade.class.getResourceAsStream("/assets/galaxico/itens-atlas.tsv");
            if (entrada == null) return Map.of();
            var mapa = new HashMap<String, Dimensao>();
            try (var leitor = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
                for (String linha; (linha = leitor.readLine()) != null;) {
                    String[] campos = linha.split("\t");
                    if (campos.length != 3) continue;
                    int w = Integer.parseInt(campos[1]), h = Integer.parseInt(campos[2]);
                    if (w > 0 && h > 0 && w <= 512 && h <= 512)
                        mapa.put(campos[0], new Dimensao(w,h));
                }
                return Map.copyOf(mapa);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("[GX_TEXTURAS] Índice de itens indisponível: " + e);
                return Map.of();
            }
        }
    }

    // Apenas sprites estáticos do atlas de inventário. O atlas da pilha completa
    // também contém os glifos de bancada e os modelos de outras categorias.
    /** Nos testes, faz o jogo agir como numa placa com limite de textura menor. */
    public static int limiteTextura(int placa) {
        return Math.min(placa, Integer.getInteger("galaxico.testes.limiteTextura", Integer.MAX_VALUE));
    }

    private static int limiteAtlas() {
        try {
            int limite = limiteTextura(com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize());
            return limite >= 32768 ? 512 : limite >= 16384 ? 192 : 64;
        } catch (RuntimeException | LinkageError e) {
            return 128;
        }
    }

    // O ZIP é quadrado. No atlas, retirar só as repetições criadas por NEAREST.
    // Amostrar o centro de cada texel original preserva até ícones de 40 px e o alfa.
    public static NativeImage compactarItem(Identifier id, NativeImage png) {
        var dim = AtlasItens.dimensoes.get(id.toString());
        if (dim == null || png.format() != NativeImage.Format.RGBA) return png;
        int w = Math.min(png.getWidth(), dim.largura()), h = Math.min(png.getHeight(), dim.altura());
        int limite = limiteAtlas();
        if (w > limite || h > limite) {
            NativeImage compacta = new NativeImage(Math.min(w, limite), Math.min(h, limite), false);
            try {
                png.resizeSubRectTo(0, 0, png.getWidth(), png.getHeight(), compacta);
            } catch (RuntimeException | LinkageError falha) {
                compacta.close();
                return png;
            }
            png.close();
            return compacta;
        }
        if (w == png.getWidth() && h == png.getHeight()) return png;
        NativeImage saida = null;
        try {
            saida = new NativeImage(w,h,false);
            for (int y=0; y<h; y++) {
                int sy = (2*y+1)*png.getHeight()/(2*h);
                for (int x=0; x<w; x++)
                    saida.setPixel(x,y,png.getPixel((2*x+1)*png.getWidth()/(2*w),sy));
            }
        } catch (RuntimeException | LinkageError erro) {
            if (saida != null) saida.close();
            return png;
        }
        png.close();
        return saida;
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
        int w = largura / escala, h = altura / escala;
        if ("itens".equals(categoria)) {
            // O sabre inteiro usa uma textura só: precisa do dobro de um ícone, como as armaduras (1024, 256 e 64).
            int vezes = id.getNamespace().equals("galaxico_sabres") ? 2 : 1;
            int maximo = switch (Qualidade.texturas(categoria)) {
                case "media" -> 128 * vezes;
                case "baixa" -> 32 * vezes;
                default -> 512;
            };
            w = Math.min(largura, maximo);
            h = Math.min(altura, maximo);
        }
        if (w == largura && h == altura) return original;
        if (id.getNamespace().equals("bettermodel") && !BetterModel.corresponde(id, original)) return original;

        NativeImage menor = null;
        try {
            menor = new NativeImage(w, h, false);
            original.resizeSubRectTo(0, 0, largura, altura, menor);
        } catch (RuntimeException | LinkageError e) {
            if (menor != null) menor.close();
            return original;
        }
        original.close();
        return menor;
    }
}
