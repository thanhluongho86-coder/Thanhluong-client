package com.thanhluong.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

public final class ThanhluongClient implements ClientModInitializer {
    private static final boolean[] keyWasDown = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static KeyBinding openMenuKey;
    private static KeyBinding freecamKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.thanhluong_client.open_menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J, KeyBinding.Category.MISC));
        freecamKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.thanhluong_client.freecam", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F6, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            playPressedKeySounds(client);
            while (openMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new ThanhluongMenuScreen());
                }
            }
            while (freecamKey.wasPressed()) {
                Freecam.toggle(client);
            }

            if (client.player != null && ThanhluongFeatures.autoTotem) {
                ThanhluongFeatures.tryEquipTotem(client);
            }
            AutoTrade.tick(client);
            AutoTreeChop.tick(client);
            Freecam.tick(client);
        });
    }

    // Play a click once whenever a physical keyboard key changes to pressed.
    private static void playPressedKeySounds(net.minecraft.client.MinecraftClient client) {
        if (client.player == null || client.getWindow() == null) {
            java.util.Arrays.fill(keyWasDown, false);
            return;
        }
        long window = client.getWindow().getHandle();
        for (int key = 32; key <= GLFW.GLFW_KEY_LAST; key++) {
            boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
            if (down && !keyWasDown[key]) {
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.8f);
            }
            keyWasDown[key] = down;
        }
    }
}
