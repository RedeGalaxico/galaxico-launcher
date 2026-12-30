package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.Qualidade;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.PackSource;

public final class TexturasProntas {
    // Os pacotes obrigatórios de topo são colocados em ordem inversa de ID.
    private static final String PREFIXO = "galaxico_camadas_";
    private static final List<String> GRUPOS = List.of("itens", "naves", "armaduras", "mobs", "npcs", "hud");
    private record Pacote(String categoria, String nivel, String sha) {}

    private TexturasProntas() {}

    public static boolean preparada(String id) {
        return id.startsWith(PREFIXO);
    }

    static List<Pack> selecionar(Iterable<Path> origens) {
        try {
            var entrada = TexturasProntas.class.getResourceAsStream("/assets/galaxico/pacotes-texturas.tsv");
            if (entrada == null) return List.of();
            var pacotes = new ArrayList<Pack>();
            try (var leitor = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
                for (String linha; (linha = leitor.readLine()) != null;) {
                    String[] campos = linha.split("\t");
                    if (campos.length != 3 || !GRUPOS.contains(campos[0]) || !campos[2].matches("[a-f0-9]{128}")) continue;
                    if (!campos[1].equals(Qualidade.texturas(campos[0]))) continue;
                    Pack pack = abrir(new Pacote(campos[0], campos[1], campos[2]), origens);
                    if (pack == null && "npcs".equals(campos[0])) pack = vilas();
                    if (pack != null) pacotes.add(pack);
                }
            }
            // A média destes itens já está no mod; alta e baixa são pacotes dentro dele e seguem a qualidade dos itens.
            String nivel = Qualidade.texturas("itens");
            if ("alta".equals(nivel) || "baixa".equals(nivel)) for (var p : new String[][]{{"mineradora", "Mineradora"}, {"bancada_talismas", "Bancada de talismãs"}, {"talismas", "Talismãs"}, {"capsulas", "Cápsulas"}, {"pecas", "Peças de fabricação"}}) {
                Pack m = interno(p[0] + "-" + nivel + ".zip", p[0] + "_" + nivel, p[1] + " · " + nivel); if (m != null) pacotes.add(m);
            }
            // Seis personagens com o rosto assimétrico vinham com a frente espelhada no pacote grande.
            Pack rostos = interno("rostos.zip", "rostos", "Rostos dos personagens"); if (rostos != null) pacotes.add(rostos);
            return pacotes;
        } catch (IOException | RuntimeException e) {
            System.err.println("[GX_PACOTE_TEXTURA] Catálogo indisponível: " + e.getMessage());
            return List.of();
        }
    }

    // O cliente precisa reconhecer os IDs de entidade mesmo com o cache vazio.
    private static Pack vilas() { return interno("vilas.bin", "vilas_reserva", "Habitantes"); }
    /** Pacote guardado dentro do mod. */
    private static Pack interno(String arquivo, String id, String nome) {
        try (var in = TexturasProntas.class.getResourceAsStream("/assets/galaxico/" + arquivo)) {
            if (in == null) return null;
            Path zip = Files.createTempFile("galaxico-pacote-", ".zip");
            zip.toFile().deleteOnExit();
            try (var out = Files.newOutputStream(zip)) { in.transferTo(out); }
            var info = new PackLocationInfo(PREFIXO + id, Component.literal("Galáxico · " + nome), PackSource.BUILT_IN, java.util.Optional.empty());
            Pack pack = Pack.readMetaAndCreate(info, new FilePackResources.FileResourcesSupplier(zip),
                    PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, true));
            if (pack != null) System.out.println("[GX_PACOTE_TEXTURA] interno " + id);
            return pack;
        } catch (IOException | RuntimeException e) {
            System.err.println("[GX_PACOTE_TEXTURA] Pacote interno " + id + " indisponível: " + e.getMessage());
            return null;
        }
    }

    private static Pack abrir(Pacote pacote, Iterable<Path> origens) {
        for (Path base : origens) {
            Path dir = base.resolve("launcher/variantes-texturas");
            Path zip = dir.resolve(pacote.sha() + ".zip");
            if (!Files.isRegularFile(zip, LinkOption.NOFOLLOW_LINKS)
                    || Files.isSymbolicLink(dir) || Files.isSymbolicLink(dir.getParent())) continue;
            try {
                var digest = MessageDigest.getInstance("SHA-512");
                try (var in = new java.security.DigestInputStream(Files.newInputStream(zip), digest)) {
                    in.transferTo(java.io.OutputStream.nullOutputStream());
                }
                if (!pacote.sha().equals(HexFormat.of().formatHex(digest.digest()))) continue;
                var info = new PackLocationInfo(PREFIXO + pacote.categoria() + "_" + pacote.nivel(),
                    Component.literal("Galáxico · " + pacote.categoria() + " · " + pacote.nivel()),
                    PackSource.BUILT_IN, java.util.Optional.empty());
                Pack pack = Pack.readMetaAndCreate(info, new FilePackResources.FileResourcesSupplier(zip),
                    PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, true));
                if (pack != null) {
                    System.out.println("[GX_PACOTE_TEXTURA] " + pacote.categoria() + "=" + pacote.nivel());
                    return pack;
                }
            } catch (IOException | java.security.NoSuchAlgorithmException | RuntimeException e) {
                System.err.println("[GX_PACOTE_TEXTURA] " + pacote.categoria() + ": " + e.getMessage());
            }
        }
        return null;
    }
}

