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
        super(Text.literal("VNG BUY - Mua quyền khai thác"));
        this.pos = pos.toImmutable();
        this.blockName = blockName;
        this.price = price;
    }

    @Override
    protected void init() {
        int x = width / 2 - 108;
        int y = height / 2 + 34;
        addDrawableChild(ButtonWidget.builder(Text.literal("Mua ngay"), button -> {
            ClientPlayNetworking.send(new BlockPurchasePayload(pos.getX(), pos.getY(), pos.getZ()));
            close();
        }).dimensions(x, y, 104, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Hủy"), button -> close())
                .dimensions(x + 112, y, 104, 24).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = 340;
        int panelHeight = 142;
        int x = width / 2 - panelWidth / 2;
        int y = height / 2 - panelHeight / 2;

        context.fill(x, y, x + panelWidth, y + panelHeight, 0xEE11151D);
        context.fill(x, y, x + panelWidth, y + 3, 0xFFFFC857);
        context.fill(x, y + panelHeight - 2, x + panelWidth, y + panelHeight, 0xFF8A35D6);

        context.drawCenteredTextWithShadow(textRenderer, Text.literal("VNG BUY")
                .formatted(net.minecraft.util.Formatting.GOLD), width / 2, y + 13, 0xFFFFD45E);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Bạn cần mua " + blockName + " để có thể khai thác!"),
                width / 2, y + 39, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Giá: " + String.format("%,d", price).replace(',', '.') + " VND"),
                width / 2, y + 61, 0xFFFFD45E);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
