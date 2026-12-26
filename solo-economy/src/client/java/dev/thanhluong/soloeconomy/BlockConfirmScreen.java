package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class BlockConfirmScreen extends Screen {
    private final BlockPos pos;
    private final String blockName;
    private final int price;

    public BlockConfirmScreen(BlockPos pos, String blockName, int price) {
        super(Text.literal("Xác nhận đào khối"));
        this.pos = pos.toImmutable();
        this.blockName = blockName;
        this.price = price;
    }

    @Override protected void init() {
        int x = width / 2 - 105, y = height / 2 + 20;
        addDrawableChild(ButtonWidget.builder(Text.literal("Mua / Đào"), b -> {
            ClientPlayNetworking.send(new BlockPurchasePayload(pos.getX(), pos.getY(), pos.getZ()));
            close();
        }).dimensions(x, y, 100, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Không"), b -> close())
                .dimensions(x + 110, y, 100, 22).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2 - 150, y = height / 2 - 55;
        context.fill(x, y, x + 300, y + 120, 0xEE171B22);
        context.fill(x, y, x + 300, y + 3, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 15, 0xFFFFD36A);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Đào " + blockName + "?"), width / 2, y + 43, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Chi phí: " + price + " Coin"), width / 2, y + 62, 0xFFFFC857);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
