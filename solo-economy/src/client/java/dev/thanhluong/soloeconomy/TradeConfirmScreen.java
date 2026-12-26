package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TradeConfirmScreen extends Screen {
    private final String itemId;
    private int count;
    private final boolean sell;
    private final int unitPrice;

    public TradeConfirmScreen(String itemId, int count, boolean sell, int total) {
        super(Text.literal("Xác nhận giao dịch"));
        this.itemId = itemId;
        this.count = count;
        this.sell = sell;
        this.unitPrice = sell ? (count > 0 ? total / count : 0) : total;
    }

    @Override protected void init() {
        int x = width / 2 - 105, y = height / 2 + 42;
        if (!sell) {
            addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> setCount(count - 1)).dimensions(width / 2 - 55, height / 2 + 10, 24, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> setCount(count + 1)).dimensions(width / 2 + 31, height / 2 + 10, 24, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("×64"), b -> setCount(64)).dimensions(width / 2 + 59, height / 2 + 10, 42, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Xác nhận"), b -> {
            ClientPlayNetworking.send(new TradePayload(sell, itemId, count)); close();
        }).dimensions(x, y, 100, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Hủy"), b -> close()).dimensions(x + 110, y, 100, 22).build());
    }

    private void setCount(int value) { count = Math.max(1, Math.min(64, value)); clearAndInit(); }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2 - 145, y = height / 2 - 55;
        context.fill(x, y, x + 290, y + 115, 0xEE171B22);
        context.fill(x, y, x + 290, y + 3, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 16, 0xFFFFD36A);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal((sell ? "Bán " : "Mua ") + count + " vật phẩm?"), width / 2, y + 42, 0xFFFFFFFF);
        if (!sell) context.drawCenteredTextWithShadow(textRenderer, Text.literal("Số lượng: " + count), width / 2, y + 66, 0xFFFFFFFF);
        int total = unitPrice * count;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal((sell ? "Bạn sẽ nhận: +" : "Bạn sẽ trả: -") + String.format("%,d", total).replace(',', '.') + " VND"), width / 2, y + 83, sell ? 0xFF62D69B : 0xFFFFC857);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
