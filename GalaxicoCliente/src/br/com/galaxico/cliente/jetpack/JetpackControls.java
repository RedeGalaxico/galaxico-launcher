package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

final class JetpackControls {
    private static final int HELLO = 0;
    private static final int MOTOR = 1;
    private static final int HOVER = 2;
    private static final int PANEL = 3;

    private final KeyMapping motor;
    private final KeyMapping hover;
    private boolean motorHeld;
    private boolean hoverHeld;
    private boolean negotiated;

    private JetpackControls() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("galaxico", "jetpack"));
        motor = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.jetpack_motor",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));
        hover = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.galaxico.jetpack_hover",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));
    }

    static void register() {
        var controls = new JetpackControls();
        PayloadTypeRegistry.serverboundPlay().register(Control.TYPE, Control.CODEC);
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> {
            controls.negotiated = false;
            controls.motorHeld = false;
            controls.hoverHeld = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(controls::tick);
    }

    private void tick(Minecraft client) {
        boolean motorPressed = pressed(motor, motorHeld);
        boolean hoverPressed = pressed(hover, hoverHeld);
        motorHeld = motor.isDown();
        hoverHeld = hover.isDown();
        if (client.player == null || !ClientPlayNetworking.canSend(Control.TYPE)) return;
        if (!negotiated) {
            ClientPlayNetworking.send(new Control(HELLO));
            negotiated = true;
        }
        if (client.gui.screen() != null) return;
        if (motorPressed) {
            boolean openPanel = client.player.isShiftKeyDown() && client.player.onGround();
            ClientPlayNetworking.send(new Control(openPanel ? PANEL : MOTOR));
        }
        if (hoverPressed) ClientPlayNetworking.send(new Control(HOVER));
    }

    private static boolean pressed(KeyMapping key, boolean wasDown) {
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        return clicked && !wasDown;
    }

    record Control(int action) implements CustomPacketPayload {
        private static final Type<Control> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath("galaxicoequipamentos", "jetpack_control_v1"));
        private static final StreamCodec<FriendlyByteBuf, Control> CODEC = new StreamCodec<>() {
            @Override public Control decode(FriendlyByteBuf buf) { return new Control(buf.readUnsignedByte()); }
            @Override public void encode(FriendlyByteBuf buf, Control control) { buf.writeByte(control.action()); }
        };

        @Override public Type<Control> type() { return TYPE; }
    }
}
