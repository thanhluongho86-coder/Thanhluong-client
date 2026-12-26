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

    public static void update(long vnd, long ticks, int count) {
        balance = vnd;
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

        int panelWidth = 194;
        int panelHeight = 112;
        int x = context.getScaledWindowWidth() - panelWidth - 8;
        int y = Math.max(8, context.getScaledWindowHeight() / 2 - panelHeight / 2);

        // Server-style translucent scoreboard on the right side.
        context.fill(x, y, x + panelWidth, y + panelHeight, 0xB910131B);
        context.fill(x, y, x + panelWidth, y + 2, 0xFFFFC857);
        context.fill(x, y + panelHeight - 2, x + panelWidth, y + panelHeight, 0xFF8B35D6);

        context.drawCenteredTextWithShadow(client.textRenderer,
                Text.literal("♛ VNG BUY"), x + panelWidth / 2, y + 8, 0xFFFFD45E);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal("Tiền của bạn:"), x + 10, y + 29, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal("● " + String.format("%,d", balance).replace(',', '.') + " VND"),
                x + 10, y + 44, 0xFFFFD34F);

        context.fill(x + 10, y + 63, x + panelWidth - 10, y + 64, 0x66FFFFFF);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal("Máy chủ:"), x + 10, y + 73, 0xFFB9C5D6);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal("VNG Server"), x + 10, y + 88, 0xFFFFD34F);
    }
}
