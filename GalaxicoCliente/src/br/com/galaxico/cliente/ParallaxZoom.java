package br.com.galaxico.cliente;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;

public final class ParallaxZoom {
    private static final Identifier BOW = Identifier.fromNamespaceAndPath("galaxicoequipamentos", "aster/bow");
    private static final float RAMP_TICKS = 5;

    private ParallaxZoom() {}

    public static float fov(float normal, float partialTicks) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (client.gui.screen() != null || player == null || client.getCameraEntity() != player
            || client.options.getCameraType() != CameraType.FIRST_PERSON || !player.isUsingItem()
            || !BOW.equals(player.getUseItem().get(DataComponents.ITEM_MODEL))) return normal;
        float pull = Math.clamp((player.getTicksUsingItem() + partialTicks) / RAMP_TICKS, 0, 1);
        float magnification = 1 + pull * pull * (3 - 2 * pull);
        return (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(normal) * .5) / magnification));
    }
}
