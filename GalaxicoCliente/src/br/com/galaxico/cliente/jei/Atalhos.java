package br.com.galaxico.cliente.jei;

import com.mojang.blaze3d.platform.InputConstants;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Teclas de receita e usos do JEI fora dos inventários. Sem o JEI, tudo aqui responde "não". */
public final class Atalhos {
    private static final boolean TEM = FabricLoader.getInstance().isModLoaded("jei");
    private static Receitas.Catalogo lido;
    private static final Map<String, List<ItemStack>> POR_MODELO = new HashMap<>(), POR_ID = new HashMap<>();
    private Atalhos() {}

    public static boolean ativo() { return TEM && Jei.pronto(); }
    public static String teclaReceita() { return Jei.tecla(false); }
    public static String teclaUsos() { return Jei.tecla(true); }
    /** 1 = receita, 2 = usos, 0 = a tecla não é do JEI. */
    public static int tecla(InputConstants.Key k) { return ativo() ? Jei.qual(k) : 0; }
    public static void abrir(ItemStack s, boolean usos) { if (ativo() && !s.isEmpty()) Jei.abrir(s, usos); }
    public static boolean doJei(Object tela) { return tela != null && (tela.getClass().getName().startsWith("mezz.") || tela.getClass().getName().startsWith("net.mezzdev.")); }

    /**
     * A bancada só manda o nome da arte. O item verdadeiro vem do catálogo; quando vários usam a mesma arte, vale o do
     * mesmo nome e, na falta dele, o do planeta citado ("Laço e gancho · Umbra"). {@code exato}: devolve só se o nome também bater.
     */
    public static ItemStack achar(String arte, String nome, boolean exato) {
        if (!ativo() || arte.isEmpty()) return ItemStack.EMPTY;
        if (lido != Receitas.atual) indexar();
        var lista = arte.startsWith("eco:") ? POR_ID.getOrDefault(arte.substring(4), List.of()) : POR_MODELO.getOrDefault(arte, List.of());
        String n = limpo(nome); var partes = n.split(" · ");
        for (var s : lista) { String x = limpo(s.getHoverName().getString()); if (x.equals(n) || x.equals(partes[0]) || n.startsWith(x + " · ")) return s; }
        if (!exato && lista.size() > 1) for (int i = 1; i < partes.length; i++) {
            String planeta = "_" + simples(partes[i]) + "_";
            for (var s : lista) if (("_" + simples(String.valueOf(Receitas.id(s))) + "_").contains(planeta)) return s;
        }
        var id = Identifier.tryParse(arte);
        if (id != null && id.getNamespace().equals("minecraft") && BuiltInRegistries.ITEM.containsKey(id)) {
            var s = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
            if (!exato || limpo(s.getHoverName().getString()).equals(partes[0])) return s;
        }
        return exato || lista.isEmpty() ? ItemStack.EMPTY : lista.getFirst();
    }

    private static String limpo(String s) { return s.replaceAll("§.", "").strip().toLowerCase(Locale.ROOT); }

    private static String simples(String s) { return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "_"); }

    private static void indexar() {
        POR_MODELO.clear(); POR_ID.clear(); lido = Receitas.atual;
        if (lido == null) return;
        for (var s : lido.itens()) por(s);
        for (var r : lido.receitas()) for (var lado : List.of(r.saidas(), r.entradas())) for (var p : lado) for (var s : p.opcoes()) por(s);
    }
    private static void por(ItemStack s) {
        if (s.isEmpty()) return;
        String id = Receitas.id(s); var m = s.get(DataComponents.ITEM_MODEL);
        if (m != null) juntar(POR_MODELO, m.toString(), s);
        if (id != null) juntar(POR_ID, id.substring(id.indexOf(':') + 1), s);
    }
    private static void juntar(Map<String, List<ItemStack>> onde, String chave, ItemStack s) {
        var l = onde.computeIfAbsent(chave, k -> new ArrayList<>());
        for (var o : l) if (ItemStack.isSameItemSameComponents(o, s)) return;
        l.add(s.copyWithCount(1));
    }

    /** Separada para as classes do JEI só serem carregadas quando ele existe. */
    private static final class Jei {
        static boolean pronto() { return PluginJei.runtime() != null; }
        static String tecla(boolean usos) {
            var k = PluginJei.runtime().getKeyMappings();
            var t = usos ? k.getShowUses() : k.getShowRecipe();
            return t.isUnbound() ? "" : t.getTranslatedKeyMessage().getString();
        }
        static int qual(InputConstants.Key k) {
            var t = PluginJei.runtime().getKeyMappings();
            return t.getShowRecipe().isActiveAndMatches(k) ? 1 : t.getShowUses().isActiveAndMatches(k) ? 2 : 0;
        }
        static void abrir(ItemStack s, boolean usos) {
            try {
                var r = PluginJei.runtime(); var f = r.getJeiHelpers().getFocusFactory();
                var focos = new ArrayList<IFocus<?>>();
                for (var papel : usos ? List.of(RecipeIngredientRole.INPUT, RecipeIngredientRole.CRAFTING_STATION) : List.of(RecipeIngredientRole.OUTPUT))
                    focos.add(f.createFocus(papel, VanillaTypes.ITEM_STACK, s));
                r.getRecipesGui().show(focos);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Galaxico").warn("O JEI não abriu a receita", e);
            }
        }
    }
}
