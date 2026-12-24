package com.thanhluong.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.sound.SoundEvents;

public final class ThanhluongMenuScreen extends Screen {
    public ThanhluongMenuScreen() { super(Text.literal("Thanhluong Client")); }

    @Override
    protected void init() {
        int width = 220, height = 22;
        int x = (this.width - width) / 2;
        int y = this.height / 2 - 85;

        addToggle("Auto Totem", () -> ThanhluongFeatures.autoTotem,
                value -> ThanhluongFeatures.autoTotem = value, x, y);
        addToggle("Auto Drop Same Item", () -> ThanhluongFeatures.autoDropSameItem,
                value -> ThanhluongFeatures.autoDropSameItem = value, x, y + 27);
        addToggle("Auto Tree Chop", () -> AutoTreeChop.enabled,
                value -> AutoTreeChop.enabled = value, x, y + 54);
        addToggle("Freecam", () -> Freecam.enabled,
                value -> Freecam.toggle(client), x, y + 81);
        addToggle("Auto Sand Mine", () -> AutoSandMine.enabled,
                value -> AutoSandMine.enabled = value, x, y + 108);

        addDrawableChild(ButtonWidget.builder(Text.literal("Block Mine Settings"),
                button -> {
                    playButtonSound();
                    client.setScreen(new AutoBlockMineSettingsScreen());
                })
                .dimensions(x, y + 135, width, height).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Auto Trade Settings"),
                button -> {
                    playButtonSound();
                    client.setScreen(new AutoTradeSettingsScreen());
                })
                .dimensions(x, y + 162, width, height).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), button -> {
                    playButtonSound();
                    close();
                })
                .dimensions(x, y + 189, width, height).build());
    }

    private void addToggle(String name, java.util.function.BooleanSupplier getter,
                           java.util.function.Consumer<Boolean> setter, int x, int y) {
        addDrawableChild(ButtonWidget.builder(getText(name, getter.getAsBoolean()), button -> {
            playButtonSound();
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            button.setMessage(getText(name, getter.getAsBoolean()));
        }).dimensions(x, y, 220, 22).build());
    }

    private void playButtonSound() {
        if (client != null && client.player != null) {
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.5f);
        }
    }

    private Text getText(String name, boolean enabled) {
        return Text.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(net.minecraft.client.gui.DrawContext context, int mouseX,
                       int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Thanhluong Client",
                width / 2, 15, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
