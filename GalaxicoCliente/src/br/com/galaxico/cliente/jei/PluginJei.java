package br.com.galaxico.cliente.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/**
 * As bancadas e origens chegam do servidor depois de o JEI abrir. Por isso há categorias reservadas,
 * que o JEI esconde enquanto vazias e que recebem título, ícone e receitas quando o catálogo chega.
 */
public final class PluginJei implements IModPlugin {
    private static final int VAGAS = 32;
    record Linha(Receitas.Receita receita, Receitas.Categoria categoria) {}
    private static final List<IRecipeType<Linha>> TIPOS = new ArrayList<>();
    static {
        for (int i = 0; i < VAGAS; i++) TIPOS.add(IRecipeType.create("galaxico", "receitas_" + i, Linha.class));
    }
    private static IJeiRuntime runtime;
    static IJeiRuntime runtime() { return runtime; }
    private static Receitas.Catalogo aplicado;
    private static List<List<Linha>> linhas = List.of();

    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath("galaxico", "receitas"); }

    @Override public void registerItemSubtypes(ISubtypeRegistration registro) {
        var existentes = existentes(registro);
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            var antes = existentes == null ? null : existentes.get(item);
            if (antes == null) registro.registerSubtypeInterpreter(item, (s, c) -> Receitas.id(s));
            else existentes.put(item, new Somado(antes));
        }
    }

    /** Escudos e poções já têm regra no JEI: a nossa entra na frente sem tirar a dele. */
    private record Somado(ISubtypeInterpreter<ItemStack> antes) implements ISubtypeInterpreter<ItemStack> {
        @Override public Object getSubtypeData(ItemStack s, UidContext c) {
            String id = Receitas.id(s);
            return id == null ? antes.getSubtypeData(s, c) : id;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, ISubtypeInterpreter<ItemStack>> existentes(ISubtypeRegistration registro) {
        try {
            var f = registro.getClass().getDeclaredField("interpreters");
            f.setAccessible(true);
            Object regras = f.get(registro);
            var m = regras.getClass().getDeclaredField("map");
            m.setAccessible(true);
            return (Map<Object, ISubtypeInterpreter<ItemStack>>) m.get(regras);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LoggerFactory.getLogger("Galaxico").warn("Regras de subtipo do JEI indisponíveis", e);
            return null;
        }
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registro) {
        var gui = registro.getJeiHelpers().getGuiHelper();
        for (int i = 0; i < VAGAS; i++) registro.addRecipeCategories(new Aba(i, gui));
    }

    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration registro) {
        for (var tipo : TIPOS) registro.addRecipeTransferHandler(new Levar(tipo));
    }

    /** O botão "+" das receitas do Galáxico feitas na bancada de trabalho. Nas outras abas o JEI esconde o botão. */
    private record Levar(IRecipeType<Linha> tipo) implements IRecipeTransferInfo<CraftingMenu, Linha> {
        @Override public Class<? extends CraftingMenu> getContainerClass() { return CraftingMenu.class; }
        @Override public Optional<MenuType<CraftingMenu>> getMenuType() { return Optional.of(MenuType.CRAFTING); }
        @Override public IRecipeType<Linha> getRecipeType() { return tipo; }
        @Override public boolean canHandle(CraftingMenu tela, Linha l) {
            return l.receita.grade() && l.categoria.id().equals("trabalho") && l.receita.entradas().size() <= 9;
        }
        @Override public List<Slot> getRecipeSlots(CraftingMenu tela, Linha l) { return tela.slots.subList(1, 10); }
        @Override public List<Slot> getInventorySlots(CraftingMenu tela, Linha l) { return tela.slots.subList(10, 46); }
    }

    @Override public void onRuntimeAvailable(IJeiRuntime r) {
        runtime = r;
        aplicado = null;
        linhas = List.of();
        aplicar();
    }

    @Override public void onRuntimeUnavailable() {
        runtime = null;
        aplicado = null;
        linhas = List.of();
    }

    static void aplicar() {
        var novo = Receitas.atual;
        if (runtime == null || novo == null || novo == aplicado) return;
        try {
            var receitas = runtime.getRecipeManager();
            var itens = runtime.getIngredientManager();
            for (int i = 0; i < linhas.size(); i++) if (!linhas.get(i).isEmpty()) receitas.hideRecipes(TIPOS.get(i), linhas.get(i));
            if (aplicado != null) itens.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, aplicado.itens());
            aplicado = novo;
            var agora = new ArrayList<List<Linha>>();
            int abas = Math.min(VAGAS, novo.categorias().size());
            if (abas < novo.categorias().size())
                LoggerFactory.getLogger("Galaxico").warn("O catálogo tem {} categorias e o mod mostra {}", novo.categorias().size(), abas);
            for (int i = 0; i < abas; i++) agora.add(new ArrayList<>());
            for (var r : novo.receitas())
                if (r.categoria() < abas) agora.get(r.categoria()).add(new Linha(r, novo.categorias().get(r.categoria())));
            linhas = agora;
            itens.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, novo.itens());
            for (int i = 0; i < abas; i++) if (!agora.get(i).isEmpty()) receitas.addRecipes(TIPOS.get(i), agora.get(i));
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("Galaxico").warn("O JEI recusou o catálogo", e);
        }
    }

    private static Receitas.Categoria categoria(int i) {
        return aplicado != null && i < aplicado.categorias().size() ? aplicado.categorias().get(i) : null;
    }

    private static final class Aba implements IRecipeCategory<Linha> {
        private static final int LARGURA = 170, PASSO = 18, COLUNAS = 3, GRADE_Y = 2, ALTURA = 128;
        private final int vaga;
        private final IDrawable icone;

        Aba(int vaga, IGuiHelper gui) {
            this.vaga = vaga;
            icone = new IDrawable() {
                @Override public int getWidth() { return 16; }
                @Override public int getHeight() { return 16; }
                @Override public void draw(GuiGraphicsExtractor g, int x, int y) {
                    var c = categoria(vaga);
                    g.item(c == null ? new ItemStack(Items.CRAFTING_TABLE) : c.icone(), x, y);
                }
            };
        }

        @Override public IRecipeType<Linha> getRecipeType() { return TIPOS.get(vaga); }
        @Override public Component getTitle() {
            var c = categoria(vaga);
            return Component.literal(c == null ? "Galáxico" : c.titulo());
        }
        @Override public int getWidth() { return LARGURA; }
        @Override public int getHeight() { return ALTURA; }
        @Override public IDrawable getIcon() { return icone; }

        private static void lado(IRecipeLayoutBuilder b, RecipeIngredientRole papel, List<Receitas.Parte> partes, int x) {
            for (int i = 0; i < partes.size() && i < 12; i++) {
                var p = partes.get(i);
                IRecipeSlotBuilder s = b.addSlot(papel, x + i % COLUNAS * PASSO, GRADE_Y + i / COLUNAS * PASSO).setStandardSlotBackground();
                if (p.opcoes().isEmpty()) continue;
                s.addItemStacks(p.opcoes());
                if (!p.nota().isBlank()) s.addRichTooltipCallback((v, t) -> t.add(Component.literal(p.nota().strip())));
            }
        }

        private static int esquerda(int n) { return (COLUNAS - Math.min(COLUNAS, Math.max(1, n))) * PASSO / 2; }

        @Override public void setRecipe(IRecipeLayoutBuilder b, Linha l, IFocusGroup foco) {
            var r = l.receita;
            boolean origem = r.entradas().isEmpty();
            if (!origem) lado(b, RecipeIngredientRole.INPUT, r.entradas(), 2 + esquerda(r.entradas().size()));
            lado(b, RecipeIngredientRole.OUTPUT, r.saidas(), (origem ? 60 : 116) + esquerda(r.saidas().size()));
            if (!l.categoria.bancadas().isEmpty())
                b.addSlot(RecipeIngredientRole.CRAFTING_STATION, origem ? 6 : 78, origem ? 2 : 34).setStandardSlotBackground().addItemStacks(l.categoria.bancadas());
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder e, Linha l, IFocusGroup foco) {
            if (!l.receita.entradas().isEmpty()) e.addRecipeArrow().setPosition(75, 10);
            var texto = new ArrayList<FormattedText>();
            if (!l.categoria.bancadas().isEmpty() && !l.receita.entradas().isEmpty())
                texto.add(Component.literal((l.categoria.titulo().startsWith("Bancada") ? "" : "Bancada: ") + l.categoria.titulo()));
            for (String n : l.receita.notas()) texto.add(Component.literal(n));
            if (texto.isEmpty()) return;
            // O texto começa logo abaixo das vagas usadas, para caber a lista de planetas dos minérios.
            int linhas = (Math.min(12, Math.max(l.receita.entradas().size(), l.receita.saidas().size())) + COLUNAS - 1) / COLUNAS;
            int y = Math.max(GRADE_Y + linhas * PASSO, l.categoria.bancadas().isEmpty() || l.receita.entradas().isEmpty() ? 0 : 34 + PASSO) + 6;
            var caixa = e.addText(texto, LARGURA - 4, ALTURA - y);
            caixa.setPosition(2, y);
            caixa.setColor(0xFFD9E3D9);
        }
    }
}
