package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EconomyScreen extends Screen {
    private final String menu;
    private long balance;
    private final Map<String, Integer> sellable = new LinkedHashMap<>();
    private static final String[] SHOP_ITEMS = {"stone","coal","iron_ingot","gold_ingot","diamond","emerald","ancient_debris","netherite_ingot"};

    public EconomyScreen(String menu, long balance) {
        super(Text.literal(menu.equals("sell") ? "Chợ bán vật phẩm" : "Cửa hàng Solo"));
        this.menu = menu;
        this.balance = balance;
        if (menu.equals("sell") && MinecraftClient.getInstance().player != null) {
            for (int i = 0; i < MinecraftClient.getInstance().player.getInventory().size(); i++) {
                ItemStack stack = MinecraftClient.getInstance().player.getInventory().getStack(i);
                if (!stack.isEmpty() && PriceCatalog.sellPrice(stack.getItem()) > 0) {
                    String id = Registries.ITEM.getId(stack.getItem()).toString();
                    sellable.merge(id, stack.getCount(), Integer::sum);
                }
            }
        }
    }

    private int calculateSellValue(Item item, int wanted) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return 0;
        int remaining = wanted;
        long total = 0L;
        for (int i = 0; i < client.player.getInventory().size() && remaining > 0; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                int take = Math.min(remaining, stack.getCount());
                ItemStack portion = stack.copy();
                portion.setCount(take);
                total += PriceCatalog.sellValue(portion);
                remaining -= take;
            }
        }
        return (int)Math.min(Integer.MAX_VALUE, total);
    }

    @Override protected void init() {
        int left = width / 2 - 150, top = height / 2 - 90;
        if (menu.equals("sell")) {
            int row = 0;
            for (Map.Entry<String, Integer> entry : sellable.entrySet()) {
                if (row >= 7) break;
                String id = entry.getKey();
                Item item = Registries.ITEM.get(Identifier.of(id));
                int count = entry.getValue();
                int value = calculateSellValue(item, count);
                addDrawableChild(ButtonWidget.builder(Text.literal(item.getName().getString() + " x" + count + "  ·  +" + value + " C"),
                        b -> MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(id, count, true, value)))
                        .dimensions(left, top + 28 + row * 22, 300, 20).build());
                row++;
            }
            if (row == 0) addDrawableChild(ButtonWidget.builder(Text.literal("Không có vật phẩm được định giá"), b -> {})
                    .dimensions(left, top + 35, 300, 20).build());
        } else {
            int row = 0;
            for (String id : SHOP_ITEMS) {
                Item item = Registries.ITEM.get(Identifier.of("minecraft", id));
                int price = PriceCatalog.buyPrice(item);
                if (price <= 0) continue;
                addDrawableChild(ButtonWidget.builder(Text.literal(item.getName().getString() + "  ·  " + price + " C"),
                        b -> client.setScreen(new TradeConfirmScreen("minecraft:" + id, 1, false, price)))
                        .dimensions(left, top + 28 + row * 22, 300, 20).build());
                row++;
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), b -> close())
                .dimensions(left, top + 190, 300, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2 - 165, y = height / 2 - 115;
        context.fill(x, y, x + 330, y + 250, 0xEE171B22);
        context.fill(x, y, x + 330, y + 3, 0xFFFFC857);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 12, 0xFFFFD36A);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Số dư: " + balance + " Coin"), width / 2, y + 28, 0xFF62D69B);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
