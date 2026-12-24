package com.thanhluong.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class AutoBlockMineSettingsScreen extends Screen {
    private TextFieldWidget blockField;

    public AutoBlockMineSettingsScreen() {
        super(Text.literal("Auto Block Mine"));
    }

    @Override
    protected void init() {
        int x = (width - 280) / 2;
        int y = height / 2 - 55;
        blockField = new TextFieldWidget(textRenderer, x, y, 280, 24,
                Text.literal("Block name"));
        blockField.setMaxLength(300);
        blockField.setText(AutoSandMine.blockNames);
        blockField.setPlaceholder(Text.literal("sand or oak_log or diamond_ore"));
        blockField.setChangedListener(AutoSandMine::setBlockNames);
        addDrawableChild(blockField);

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Auto Block Mine: " + (AutoSandMine.enabled ? "ON" : "OFF")),
                button -> {
                    AutoTreeChop.enabled = false;
                    AutoSandMine.enabled = !AutoSandMine.enabled;
                    button.setMessage(Text.literal("Auto Block Mine: " + (AutoSandMine.enabled ? "ON" : "OFF")));
                }).dimensions(x, y + 38, 280, 24).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), button -> close())
                .dimensions(x, y + 72, 280, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer,
                "Nhập đúng tên block tiếng Anh rồi bật ON", width / 2, height / 2 - 82, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                "Ví dụ: sand | red_sand | oak_log | diamond_ore",
                width / 2, height / 2 + 38, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
