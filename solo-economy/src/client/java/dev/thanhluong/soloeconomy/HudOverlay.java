package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class HudOverlay {
    private static long balance;
    private static long playTicks;
    private static int players = 1;

    private HudOverlay() {}
    public static void update(long coins, long ticks, int count) {
        balance = coins;
        playTicks = ticks;
        players = count;
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR,
                Identifier.of("solo_economy", "economy_hud"), HudOverlay::render);
    }

    private static void render(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        int x = context.getScaledWindowWidth() - 126;
        int y = context.getScaledWindowHeight() - 64;
        context.fill(x - 7, y - 5, x + 119, y + 53, 0xB8171B22);
        context.fill(x - 7, y - 5, x + 119, y - 3, 0xFFFFC857);
        context.drawTextWithShadow(client.textRenderer, Text.literal("VNG BUY"), x, y, 0xFFFFD36A);
        context.drawTextWithShadow(client.textRenderer, Text.literal("VND: " + String.format("%,d", balance).replace(',', '.')), x, y + 13, 0xFF62D69B);
        long seconds = playTicks / 20;
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format("Chơi: %02d:%02d", seconds / 3600, (seconds / 60) % 60)), x, y + 26, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("Người chơi: " + players), x, y + 39, 0xFFB9C5D6);
    }
}
