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
        int width = 220;
        int height = 22;
        int x = (this.width - width) / 2;
        int y = this.height / 2 - 55;

        addToggle("Auto Totem",
                () -> ThanhluongFeatures.autoTotem,
                value -> ThanhluongFeatures.autoTotem = value,
                x, y);

        addToggle("Auto Drop Same Item",
                () -> ThanhluongFeatures.autoDropSameItem,
                value -> ThanhluongFeatures.autoDropSameItem = value,
                x, y + 30);

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Auto Trade Settings"),
                button -> client.setScreen(new AutoTradeSettingsScreen())
        ).dimensions(x, y + 60, width, height).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Đóng"),
                button -> close()
        ).dimensions(x, y + 90, width, height).build());
    }

    private void addToggle(
            String name,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter,
            int x,
            int y
    ) {
        addDrawableChild(ButtonWidget.builder(
                getText(name, getter.getAsBoolean()),
                button -> {
                    boolean next = !getter.getAsBoolean();
                    setter.accept(next);
                    button.setMessage(getText(name, next));
                }
        ).dimensions(x, y, 220, 22).build());
    }

    private Text getText(String name, boolean enabled) {
        return Text.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(
            net.minecraft.client.gui.DrawContext context,
            int mouseX,
            int mouseY,
            float delta
    ) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                "Thanhluong Client",
                this.width / 2,
                15,
                0xFFFFFF
        );
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
