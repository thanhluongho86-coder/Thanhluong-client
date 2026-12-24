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
        int x = (width - 260) / 2;
        int y = height / 2 - 48;
        blockField = new TextFieldWidget(textRenderer, x, y, 260, 22,
                Text.literal("Block IDs"));
        blockField.setMaxLength(300);
        blockField.setText(AutoSandMine.blockNames);
        blockField.setPlaceholder(Text.literal("stone, diamond_ore, oak_log"));
        blockField.setChangedListener(AutoSandMine::setBlockNames);
        addDrawableChild(blockField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), button -> close())
                .dimensions(x, y + 38, 260, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer,
                "Block names (English, comma-separated)", width / 2, height / 2 - 75, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                "Example: stone, diamond_ore, minecraft:oak_log",
                width / 2, height / 2 - 16, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
