package br.com.galaxico.cliente;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;

/** As coordenadas são relativas ao painel, mesmo quando o livro de receitas o desloca. */
public final class TitulosInventario {
    private TitulosInventario() {}
    private static final FontDescription FONTE = new FontDescription.Resource(Identifier.parse("galaxico_inventarios:titulo"));
    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÁÀÂÃÉÊÍÓÔÕÚÇÜ -·.,:?/()&";
    public record Faixa(int esquerda, int direita) {}

    // Limites inclusivos em px de GUI iguais aos do gerador inventarios.py.
    private static Faixa faixa(Object tela, int x, int y, Component original) {
        if(tela instanceof InventoryScreen)return new Faixa(92,165);
        if(tela instanceof CreativeModeInventoryScreen)
            return new Faixa(4, original.equals(CreativeModeTabs.searchTab().getDisplayName()) ? 79 : 186);
        if(tela instanceof MerchantScreen)
            return y>20 ? new Faixa(103,165) : x<100 ? new Faixa(11,94) : new Faixa(102,271);
        if(tela instanceof EnchantmentScreen)return y>20?new Faixa(4,66):new Faixa(4,58);
        if(tela instanceof ContainerScreen || tela instanceof ShulkerBoxScreen)
            return y>20 ? new Faixa(4,66) : new Faixa(4,171);
        if(tela instanceof CraftingScreen)return y>20?new Faixa(4,66):new Faixa(24,91);
        if(tela instanceof AnvilScreen)return y>20?new Faixa(4,66):new Faixa(55,168);
        if(tela instanceof SmithingScreen)return y>20?new Faixa(4,66):new Faixa(40,168);
        if(tela instanceof CartographyTableScreen)return y>20?new Faixa(4,66):new Faixa(4,144);
        if(tela instanceof StonecutterScreen)return y>20?new Faixa(4,66):new Faixa(4,120);
        if(tela instanceof GrindstoneScreen)return y>20?new Faixa(4,66):new Faixa(4,139);
        if(tela instanceof LoomScreen)return y>20?new Faixa(4,66):new Faixa(4,49);
        if(tela instanceof HorseInventoryScreen)return y>20?new Faixa(4,66):new Faixa(4,145);
        if(tela instanceof NautilusInventoryScreen)return y>20?new Faixa(4,66):new Faixa(4,127);
        if(tela instanceof FurnaceScreen)return y>20?new Faixa(4,66):new Faixa(57,118);
        if(tela instanceof BlastFurnaceScreen)return y>20?new Faixa(4,66):new Faixa(45,130);
        if(tela instanceof SmokerScreen || tela instanceof DispenserScreen)return y>20?new Faixa(4,66):new Faixa(54,121);
        if(tela instanceof BrewingStandScreen || tela instanceof CrafterScreen)return y>20?new Faixa(4,66):new Faixa(31,144);
        if(tela instanceof HopperScreen)return y>20?new Faixa(4,66):new Faixa(4,83);
        return null;
    }

    // Centro da área de tinta da fonte Sinal. O atlas tem 12 linhas, exibidas em 10 px.
    private static float alinharY(Object tela, int y, String texto) {
        float meio = 3.5f;
        if (y > 20) {
            if (tela instanceof GrindstoneScreen || tela instanceof HorseInventoryScreen
                || tela instanceof NautilusInventoryScreen || tela instanceof ShulkerBoxScreen) meio = 4f;
        } else if (tela instanceof LoomScreen || tela instanceof CartographyTableScreen) {
            meio = 4f;
        } else if (tela instanceof BrewingStandScreen || tela instanceof GrindstoneScreen
            || tela instanceof StonecutterScreen) {
            meio = 3f;
        }
        int topo = texto.chars().anyMatch(c -> "ÁÀÂÃÉÊÍÓÔÕÚÜ".indexOf(c) >= 0) ? 1 : 3;
        int fim = texto.indexOf('Ç') >= 0 ? 12 : 10;
        return y + meio + 2f - (topo + fim) * (5f / 12f);
    }

    public static boolean desenhar(Object tela,GuiGraphicsExtractor g,Font font,Component original,int x,int y) {
        if(!"1".equals(I18n.get("galaxico.inventarios.moldura")))return false;
        Faixa f=faixa(tela,x,y,original);
        if(f==null)return false;
        String nome=original.getString();
        // Títulos de menus de plugins podem usar glifos com avanço negativo ou formatação própria.
        if(nome.isBlank()||nome.codePoints().anyMatch(c->Character.getType(c)==Character.PRIVATE_USE)
            || !original.getStyle().isEmpty() || !original.getSiblings().isEmpty())return false;
        String maiusculas=nome.toUpperCase(Locale.ROOT);
        boolean sinal=maiusculas.chars().allMatch(c->LETRAS.indexOf(c)>=0);
        Component titulo=sinal?Component.literal(maiusculas).withStyle(s->s.withFont(FONTE)):original;
        int largura=font.width(titulo);
        if(largura<1)return false;
        float escala=Math.min(1f,(f.direita()-f.esquerda()-6f)/largura);
        if(escala<.65f)return false;
        float centro=(f.esquerda()+f.direita()+2)*.5f;
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(centro-largura*escala*.5f,sinal ? alinharY(tela,y,maiusculas) : y);
            pose.scale(escala,1f);
            g.text(font,titulo,0,0,0xff182322,false);
        } finally {
            pose.popMatrix();
        }
        return true;
    }
}
