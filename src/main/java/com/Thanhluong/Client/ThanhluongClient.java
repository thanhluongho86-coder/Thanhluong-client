package com.thanhluong.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ThanhluongClient implements ClientModInitializer {
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.thanhluong_client.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new ThanhluongMenuScreen());
                }
            }

            if (client.player == null) return;

            if (ThanhluongFeatures.autoTotem) {
                ThanhluongFeatures.tryEquipTotem(client);
            }

            if (ThanhluongFeatures.healthDisplay) {
                float health = client.player.getHealth();
                float maxHealth = client.player.getMaxHealth();
                client.player.sendMessage(
                        Text.literal(String.format("HP: %.1f / %.1f", health, maxHealth)),
                        true
                );
            }

            ThanhluongFeatures.updateFly(client);
            ThanhluongFeatures.updateFpsBooster(client);
        });
    }
}
