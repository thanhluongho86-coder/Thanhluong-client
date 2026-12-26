package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class EconomyScreen extends Screen {
    private final String menu;
    private final long balance;
    private final Map<String, Integer> sellable = new LinkedHashMap<>();
    private final int page;

    public EconomyScreen(String menu, long balance) { this(menu, balance, 0); }

    private EconomyScreen(String menu, long balance, int page) {
        super(Text.literal(menu.equals("sell") ? "Chợ bán vật phẩm" : "Cửa hàng Solo"));
        this.menu = menu;
        this.balance = balance;
        this.page = Math.max(0, page);
        if (menu.equals("sell") && MinecraftClient.getInstance().player != null) {
            for (var slot : MinecraftClient.getInstance().player.currentScreenHandler.slots) {
                ItemStack stack = slot.getStack();
                if (!stack.isEmpty() && PriceCatalog.sellPrice(stack.getItem()) > 0) {
                    String id = Registries.ITEM.getId(stack.getItem()).toString();
                    sellable.merge(id, stack.getCount(), Integer::sum);
                }
            }
        }
    }

    private int totalSellValue() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return 0;
        long total = 0L;
        for (ItemStack stack : client.player.getInventory().getMainStacks()) total += PriceCatalog.sellValue(stack);
        return (int)Math.min(Integer.MAX_VALUE, total);
    }

    private int calculateSellValue(Item item, int wanted) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return 0;
        int remaining = wanted;
        long total = 0L;
        for (var slot : client.player.currentScreenHandler.slots) {
            if (remaining <= 0) break;
            ItemStack stack = slot.getStack();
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
            addDrawableChild(ButtonWidget.builder(Text.literal("BÁN TẤT CẢ VẬT PHẨM"),
                    b -> MinecraftClient.getInstance().setScreen(new TradeConfirmScreen("*", 1, true, totalSellValue())))
                    .dimensions(left, top + 26, 300, 22).build());
            int row = 0;
            for (Map.Entry<String, Integer> entry : sellable.entrySet()) {
                if (row >= 6) break;
                String id = entry.getKey();
                Item item = Registries.ITEM.get(Identifier.of(id));
                int count = entry.getValue();
                int value = calculateSellValue(item, count);
                addDrawableChild(ButtonWidget.builder(Text.literal(item.getName().getString() + " x" + count + "  ·  +" + value + " C"),
                        b -> MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(id, count, true, value)))
                        .dimensions(left, top + 52 + row * 22, 300, 20).build());
                row++;
            }
            if (row == 0) addDrawableChild(ButtonWidget.builder(Text.literal("Không có vật phẩm được định giá"), b -> {})
                    .dimensions(left, top + 35, 300, 20).build());
        } else {
            addCategory(left, top, "Tất cả", "shop");
            addCategory(left + 102, top, "Khối", "shop_blocks");
            addCategory(left + 204, top, "Quặng & hiếm", "shop_ores");
            List<String> ids = itemsForCategory();
            int start = page * 7;
            int end = Math.min(ids.size(), start + 7);
            int row = 0;
            for (int index = start; index < end; index++) {
                String id = ids.get(index);
                Item item = Registries.ITEM.get(Identifier.of(id));
                int price = PriceCatalog.buyPrice(item);
                if (price <= 0) continue;
                int y = top + 28 + row * 22;
                int[] quantities = {1, 16, 64};
                for (int q = 0; q < quantities.length; q++) {
                    int count = quantities[q];
                    int total = price * count;
                    String label = (q == 0 ? item.getName().getString() + " x1" : "x" + count) + " · " + total + "C";
                    addDrawableChild(ButtonWidget.builder(Text.literal(label),
                            b -> MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(id, count, false, total)))
                            .dimensions(left + q * 102, y, 98, 20).build());
                }
                row++;
            }
            if (page > 0) addDrawableChild(ButtonWidget.builder(Text.literal("< Trang trước"),
                    b -> MinecraftClient.getInstance().setScreen(new EconomyScreen(menu, balance, page - 1)))
                    .dimensions(left, top + 166, 145, 20).build());
            if (end < ids.size()) addDrawableChild(ButtonWidget.builder(Text.literal("Trang sau >"),
                    b -> MinecraftClient.getInstance().setScreen(new EconomyScreen(menu, balance, page + 1)))
                    .dimensions(left + 155, top + 166, 145, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), b -> close())
                .dimensions(left, top + 190, 300, 20).build());
    }

    private void addCategory(int x, int y, String label, String target) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label),
                b -> MinecraftClient.getInstance().setScreen(new EconomyScreen(target, balance)))
                .dimensions(x, y, 98, 20).build());
    }

    private List<String> itemsForCategory() {
        List<String> ids = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (item == net.minecraft.item.Items.AIR || PriceCatalog.buyPrice(item) <= 0) continue;
            boolean block = item instanceof BlockItem;
            String path = Registries.ITEM.getId(item).getPath();
            if (menu.equals("shop_blocks") && !block) continue;
            if (menu.equals("shop_ores") && !(path.contains("ore") || path.contains("ingot")
                    || path.contains("diamond") || path.contains("emerald") || path.contains("raw_")
                    || path.contains("netherite") || path.contains("amethyst"))) continue;
            ids.add(Registries.ITEM.getId(item).toString());
        }
        ids.sort(Comparator.naturalOrder());
        return ids;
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
