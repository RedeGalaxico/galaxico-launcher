package br.com.galaxico.cliente;

import br.com.galaxico.cliente.jetpack.Qualidade;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Os caminhos gráficos do Galáxico têm um modo compatível por instalação. */
public final class CompatibilidadeGrafica {
    private static final String SEGUNDA = "\n2", FALHA = "\nfalha";
    private static volatile boolean compativel;
    private static Path tentativa;
    private static String revisao;

    private CompatibilidadeGrafica() {}

    public static void iniciar() {
        if (Boolean.getBoolean("galaxico.renderizacao.compativel") || Qualidade.renderizacaoManual()) {
            compativel = true;
            System.out.println("[GX_GPU] Modo compatível selecionado");
            return;
        }
        try {
            Path pasta = FabricLoader.getInstance().getGameDir().resolve("launcher");
            tentativa = pasta.resolve("gpu-carregando");
            revisao = Qualidade.revisaoGrafica();
            // Fechar o jogo durante o carregamento deixa o mesmo rastro de uma queda. Só a segunda seguida liga o modo compatível.
            String anterior = Files.isRegularFile(tentativa) ? Files.readString(tentativa) : "";
            if (anterior.equals(revisao + SEGUNDA) || anterior.equals(revisao + FALHA)) {
                compativel = true;
                System.out.println("[GX_GPU] Inicialização anterior incompleta. Modo compatível ativado.");
                return;
            }
            Files.createDirectories(pasta);
            Files.writeString(tentativa, anterior.equals(revisao) ? revisao + SEGUNDA : revisao);
        } catch (IOException | SecurityException e) {
            System.err.println("[GX_GPU] Registro da inicialização indisponível: " + e);
        }
    }

    public static boolean ativa() {
        return compativel;
    }

    public static void menuCarregado() {
        if (compativel || tentativa == null) return;
        try {
            Files.deleteIfExists(tentativa);
        } catch (IOException | SecurityException e) {
            System.err.println("[GX_GPU] Não foi possível concluir o registro da inicialização: " + e);
        }
    }

    public static void falha(String etapa, Throwable causa) {
        if (!compativel) System.err.println("[GX_GPU] Modo compatível após falha em " + etapa + ": " + causa);
        compativel = true;
        if (tentativa == null) return;
        try {
            Files.writeString(tentativa, revisao + FALHA);
        } catch (IOException | SecurityException e) {
            System.err.println("[GX_GPU] Não foi possível salvar o modo compatível: " + e);
        }
    }
}
