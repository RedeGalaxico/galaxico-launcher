package br.com.galaxico.cliente.jetpack;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

/** Preferências exclusivamente locais. A escolha fica fixa enquanto as malhas estão na GPU. */
public final class Qualidade {
    private static final Properties OPCOES = ler();
    private static final String RAIZ = "/assets/galaxico/";

    static Properties ler(Path arquivo) {
        var p = new Properties();
        if (Files.isRegularFile(arquivo) && !Files.isSymbolicLink(arquivo)) {
            try (var r = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException | IllegalArgumentException e) {
                return new Properties();
            }
        }
        return p;
    }

    private static Properties ler() {
        String app = System.getenv("APPDATA");
        if (app != null && !app.isBlank()) {
            Path global = Path.of(app, ".galaxico", "launcher", "qualidade.properties");
            if (Files.exists(global)) return ler(global);
        }
        return ler(FabricLoader.getInstance().getGameDir().resolve("launcher/qualidade.properties"));
    }

    public static boolean renderizacaoManual() {
        return "compativel".equals(OPCOES.getProperty("renderizacao"));
    }

    public static String revisaoGrafica() {
        return OPCOES.getProperty("renderizacao.revisao", "inicial");
    }

    public static String texturas(String categoria) {
        return switch (OPCOES.getProperty("texturas." + categoria, "alta")) {
            case "baixa" -> "baixa";
            case "media" -> "media";
            default -> "alta";
        };
    }

    static String nivel(Properties p, String familia) {
        return switch (p.getProperty("naves."+familia, p.getProperty("naves", "alta"))) {
            case "baixa" -> "baixa";
            case "media" -> "media";
            default -> "alta";
        };
    }

    static DataInputStream malha(String familia, int id) throws IOException {
        String nome = familia + id + ".bin";
        InputStream in = null;
        String nivel = nivel(OPCOES, familia);
        if (!nivel.equals("alta")) {
            String pasta = nivel.equals("media") ? "leve/" : "baixa/";
            in = Qualidade.class.getResourceAsStream(RAIZ+pasta+nome);
        }
        if (in == null) {
            nivel = "alta";
            in = Qualidade.class.getResourceAsStream(RAIZ+nome);
        }
        if (in == null) throw new FileNotFoundException(nome);
        if (id == 0) System.out.println("[GX_QUALIDADE] Qualidade "+familia+"="+nivel);
        return new DataInputStream(new BufferedInputStream(in,65536));
    }
}
