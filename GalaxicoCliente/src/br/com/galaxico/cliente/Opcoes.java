package br.com.galaxico.cliente;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/galaxico.json. Tudo é visual: nenhuma opção muda regra do servidor. */
public final class Opcoes {
    public static boolean armaduras3d = true;
    public static boolean animacoes = true;
    public static boolean primeiraPessoa = true;
    public static boolean tecidos = true;
    public static boolean particulasJetpack = true;
    /** Itens 3D (.gxi) no lugar do modelo do pacote. */
    public static boolean itens3d = true;
    /** Efeitos dos itens 3D: partículas, rastro, brilho, feixe, trajetória e mira. */
    public static boolean efeitosItens = true;

    private Opcoes() {}

    private static Path arquivo() { return FabricLoader.getInstance().getConfigDir().resolve("galaxico.json"); }

    private static boolean ler(JsonObject json, String nome) {
        return !json.has(nome) || !json.get(nome).isJsonPrimitive() || json.get(nome).getAsBoolean();
    }

    public static void carregar() {
        try {
            if (Files.exists(arquivo())) {
                var json = JsonParser.parseString(Files.readString(arquivo())).getAsJsonObject();
                armaduras3d = ler(json, "armaduras3d");
                animacoes = ler(json, "animacoes");
                primeiraPessoa = ler(json, "primeiraPessoa");
                tecidos = ler(json, "tecidos");
                particulasJetpack = ler(json, "particulasJetpack");
                itens3d = ler(json, "itens3d");
                efeitosItens = ler(json, "efeitosItens");
            }
        } catch (Exception erro) {
            System.err.println("[Galáxico] config/galaxico.json ignorado: " + erro);
        }
        salvar();
    }

    public static void salvar() {
        var json = new JsonObject();
        json.addProperty("armaduras3d", armaduras3d);
        json.addProperty("animacoes", animacoes);
        json.addProperty("primeiraPessoa", primeiraPessoa);
        json.addProperty("tecidos", tecidos);
        json.addProperty("particulasJetpack", particulasJetpack);
        json.addProperty("itens3d", itens3d);
        json.addProperty("efeitosItens", efeitosItens);
        try {
            Files.createDirectories(arquivo().getParent());
            Files.writeString(arquivo(), new GsonBuilder().setPrettyPrinting().create().toJson(json));
        } catch (Exception erro) {
            System.err.println("[Galáxico] não salvei as opções: " + erro);
        }
    }
}