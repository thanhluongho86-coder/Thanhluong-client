package dev.thanhluong.soloeconomy;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class WelcomeScreen extends Screen {
    private final long balance;
    public WelcomeScreen(long balance) {
        super(Text.literal("Chào mừng đến với VNG BUY"));
        this.balance = balance;
    }
    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Bắt đầu"), b -> close())
                .dimensions(width / 2 - 55, height / 2 + 48, 110, 22).build());
    }
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2 - 160, y = height / 2 - 80;
        context.fill(x, y, x + 320, y + 170, 0xEE171B22);
        context.fill(x, y, x + 320, y + 3, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 18, 0xFFFFD36A);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Bạn nhận được " + String.format("%,d", balance).replace(',', '.') + " VND khởi đầu."), width / 2, y + 52, 0xFF62D69B);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("/money  ·  xem số dư"), width / 2, y + 78, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("/shop  ·  mua vật phẩm"), width / 2, y + 94, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("/sell  ·  bán vật phẩm"), width / 2, y + 110, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }
    @Override public boolean shouldPause() { return false; }
}
