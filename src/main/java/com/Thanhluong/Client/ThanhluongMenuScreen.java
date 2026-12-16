package com.thanhluong.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class ThanhluongMenuScreen extends Screen {
    public ThanhluongMenuScreen() {
        super(Text.literal("Thanhluong Client"));
    }

    @Override
    protected void init() {
        int buttonWidth = 210;
        int buttonHeight = 20;
        int gap = 24;
        int x = (this.width - buttonWidth) / 2;
        int y = Math.max(30, (this.height - (gap * 6)) / 2);

        addToggle("Chest ESP", () -> ThanhluongFeatures.chestEsp,
                value -> ThanhluongFeatures.chestEsp = value, x, y);
        addToggle("Item ESP", () -> ThanhluongFeatures.itemEsp,
                value -> ThanhluongFeatures.itemEsp = value, x, y + gap);
        addToggle("Auto Totem", () -> ThanhluongFeatures.autoTotem,
                value -> ThanhluongFeatures.autoTotem = value, x, y + gap * 2);
        addToggle("FPS Booster", () -> ThanhluongFeatures.fpsBooster,
                value -> ThanhluongFeatures.fpsBooster = value, x, y + gap * 3);
        addToggle("Health Display", () -> ThanhluongFeatures.healthDisplay,
                value -> ThanhluongFeatures.healthDisplay = value, x, y + gap * 4);
        addToggle("Fly (singleplayer)", () -> ThanhluongFeatures.fly,
                value -> ThanhluongFeatures.fly = value, x, y + gap * 5);

        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), button -> close())
                .dimensions(x, y + gap * 6, buttonWidth, buttonHeight).build());
    }

    private void addToggle(String name, java.util.function.BooleanSupplier getter,
                           java.util.function.Consumer<Boolean> setter, int x, int y) {
        addDrawableChild(ButtonWidget.builder(toggleText(name, getter.getAsBoolean()), button -> {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            button.setMessage(toggleText(name, next));
        }).dimensions(x, y, 210, 20).build());
    }

    private Text toggleText(String name, boolean enabled) {
        return Text.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(net.minecraft.client.gui.DrawContext context, int mouseX,
                       int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer,
                "Thanhluong Client", this.width / 2, 12, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
