package com.thanhluong.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ThanhluongClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null && ThanhluongFeatures.autoTotem) {
                ThanhluongFeatures.tryEquipTotem(client);
            }
            AutoTrade.tick(client);
        });
    }
}
