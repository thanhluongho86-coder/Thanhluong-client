package dev.thanhluong.soloeconomy;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

public final class SoloEconomyClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        HudOverlay.register();
        ClientPlayNetworking.registerGlobalReceiver(MenuPayload.ID, (payload, context) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            client.execute(() -> client.setScreen(payload.menu().equals("welcome") ? new WelcomeScreen(payload.balance()) : new EconomyScreen(payload.menu(), payload.balance())));
        });
        ClientPlayNetworking.registerGlobalReceiver(HudPayload.ID, (payload, context) ->
                HudOverlay.update(payload.balance(), payload.playTicks(), payload.players()));
    }
}
