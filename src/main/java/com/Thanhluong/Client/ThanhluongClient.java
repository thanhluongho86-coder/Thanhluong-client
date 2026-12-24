package com.thanhluong.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class ThanhluongClient implements ClientModInitializer {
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

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player != null && ThanhluongFeatures.autoTotem) {
                ThanhluongFeatures.tryEquipTotem(client);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new ThanhluongMenuScreen());
                }
            }
            while (freecamKey.wasPressed()) {
                Freecam.toggle(client);
            }
 
            AutoTrade.tick(client);
            AutoTreeChop.tick(client);
            AutoSandMine.tick(client);
            Freecam.tick(client);
        });
    }

}
