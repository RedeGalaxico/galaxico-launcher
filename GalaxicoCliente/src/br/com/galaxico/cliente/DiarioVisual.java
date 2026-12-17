package br.com.galaxico.cliente;

import java.util.Optional;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Moldura de CenaDiario em pixels da GUI. O início da arte não coincide com o do texto. */
public final class DiarioVisual {
    private static final int ALTURA = 200;
    private static final int ORIGEM = 24;
    private static final Identifier CENA = Identifier.parse("galaxico_missoes_66:cena");

    private DiarioVisual() {}

    public static boolean ehDiario(GuiEventListener componente) {
        if (componente instanceof FocusableTextWidget texto)
            return texto.getMessage().visit((estilo, trecho) ->
                estilo.getFont() instanceof FontDescription.Resource fonte && CENA.equals(fonte.id())
                    && estilo.getClickEvent() instanceof ClickEvent.Custom clique
                    && "galaxico_diario".equals(clique.id().getNamespace())
                    ? Optional.of(true) : Optional.empty(), Style.EMPTY).isPresent();
        if (componente instanceof ContainerEventHandler grupo)
            for (var filho : grupo.children()) if (ehDiario(filho)) return true;
        return false;
    }

    public static void centralizar(ScrollableLayout corpo, Button aviso, int altura) {
        if (altura < ALTURA + aviso.getHeight()) return;
        corpo.visitWidgets(widget -> {
            if (!(widget instanceof AbstractContainerWidget janela) || janela.children().size() != 1
                    || !(janela.children().getFirst() instanceof FocusableTextWidget texto)) return;
            if (!ehDiario(texto)) return;

            int topo = Math.max(aviso.getHeight(), (altura - ALTURA) / 2);
            int y = topo - ORIGEM - texto.getPadding();
            // O botão do jogo continua visível e recebe o mouse mesmo nas menores escalas.
            if (aviso.getBottom() > topo) aviso.setY(topo - aviso.getHeight());

            // A imagem ultrapassa as 23 linhas do texto. Amplie também o recorte da janela.
            // O layout move os filhos por delta, por isso o ajuste do texto vem por último.
            int alturaVisivel = topo + ALTURA - y;
            // A última fileira de botões termina abaixo do limite original de 215 px.
            // Na próxima reorganização, a altura do layout já inclui essa extensão.
            texto.setHeight(alturaVisivel);
            int conteudo = janela.getHeight() + janela.maxScrollAmount();
            corpo.setMaxHeight(Math.max(alturaVisivel, conteudo));
            janela.setHeight(Math.max(alturaVisivel, conteudo));
            janela.setScrollAmount(0);
            corpo.setY(Math.max(y, aviso.getBottom()));
            texto.setY(y);
        });
    }
}
