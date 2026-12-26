package br.com.galaxico.cliente.itens;

import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** O servidor marca as peças do mob com esta cor por meio segundo quando ele leva dano. */
public final class Golpe {
    private static final int VERMELHO = OverlayTexture.pack(0, 3);
    private static final int COR = 0xFF8080;
    private Golpe() {}
    public interface Marca { boolean gx$golpe(); void gx$golpe(boolean sim); }
    public static int camada(ItemDisplayEntityRenderState estado) { return ((Marca) estado).gx$golpe() ? VERMELHO : OverlayTexture.NO_OVERLAY; }
    public static boolean marcado(ItemStack item) {
        var dados = item.get(DataComponents.CUSTOM_MODEL_DATA);
        if (dados == null || !dados.colors().contains(COR)) return false;
        var modelo = item.get(DataComponents.ITEM_MODEL);
        return modelo != null && modelo.getNamespace().equals("bettermodel");
    }
}
