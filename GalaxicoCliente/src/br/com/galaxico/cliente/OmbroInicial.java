package br.com.galaxico.cliente;

import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Na primeira vez, a câmera de ombro fica desligada: o jogo abre em primeira pessoa e F5 chega nela. Depois vale a escolha de cada um. */
public final class OmbroInicial implements PreLaunchEntrypoint {
    @Override public void onPreLaunch() {
        var f = FabricLoader.getInstance();
        if (!f.isModLoaded("shouldersurfing")) return;
        var arquivo = f.getConfigDir().resolve("shouldersurfing-client.toml");
        if (Files.exists(arquivo)) return;
        try {
            Files.createDirectories(arquivo.getParent());
            Files.writeString(arquivo, "[perspective]\n\tdefault_perspective = \"FIRST_PERSON\"\n", StandardOpenOption.CREATE_NEW);
        } catch (java.io.IOException e) {
            System.out.println("[Galaxico] A câmera de ombro ficou com o padrão do mod: " + e);
        }
    }
}
