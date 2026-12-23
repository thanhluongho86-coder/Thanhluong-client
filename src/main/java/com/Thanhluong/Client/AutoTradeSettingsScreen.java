package com.thanhluong.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class AutoTradeSettingsScreen extends Screen {
    private TextFieldWidget searchField;

    public AutoTradeSettingsScreen() {
        super(Text.literal("Auto Trade"));
    }

    @Override
    protected void init() {
        int x = (width - 240) / 2;
        int y = height / 2 - 45;

        searchField = new TextFieldWidget(textRenderer, x, y, 240, 22,
                Text.literal("Tên vật phẩm cần nhận"));
        searchField.setMaxLength(100);
        searchField.setText(AutoTrade.searchText);
        searchField.setPlaceholder(Text.literal("Ví dụ: bow, emerald, diamond..."));
        searchField.setChangedListener(AutoTrade::setSearchText);
        addDrawableChild(searchField);

        addDrawableChild(ButtonWidget.builder(
                tradeStatus(),
                button -> {
                    AutoTrade.enabled = !AutoTrade.enabled;
                    button.setMessage(tradeStatus());
                }
        ).dimensions(x, y + 34, 240, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"),
                button -> close()).dimensions(x, y + 68, 240, 22).build());
    }

    private Text tradeStatus() {
        return Text.literal("Auto Trade: " + (AutoTrade.enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Auto Trade - Tìm vật phẩm nhận",
                width / 2, height / 2 - 72, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
