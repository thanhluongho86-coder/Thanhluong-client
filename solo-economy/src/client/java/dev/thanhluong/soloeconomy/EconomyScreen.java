package dev.thanhluong.soloeconomy;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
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
    private String searchQuery = "";
    private TextFieldWidget searchBox;
    private List<String> visibleShopItems = List.of();

    public EconomyScreen(String menu, long balance) { this(menu, balance, 0); }

    private EconomyScreen(String menu, long balance, int page) {
        super(Text.literal(menu.equals("sell") ? "VNG BUY - Chợ bán vật phẩm" : "VNG BUY - Cửa hàng"));
        this.menu = menu;
        this.balance = balance;
        this.page = Math.max(0, page);
        if (menu.equals("sell") && MinecraftClient.getInstance().player != null) {
            for (ItemStack stack : MinecraftClient.getInstance().player.getInventory().getMainStacks()) {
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
        for (ItemStack stack : client.player.getInventory().getMainStacks()) {
            if (remaining <= 0) break;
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
                addDrawableChild(ButtonWidget.builder(Text.literal(item.getName().getString() + " x" + count + "  ·  +" + String.format("%,d", value).replace(',', '.') + " VND"),
                        b -> MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(id, count, true, value)))
                        .dimensions(left, top + 52 + row * 22, 300, 20).build());
                row++;
            }
            if (row == 0) addDrawableChild(ButtonWidget.builder(Text.literal("Không có vật phẩm được định giá"), b -> {})
                    .dimensions(left, top + 35, 300, 20).build());
        } else {
            addCategory(left, top + 25, "Tất cả", "shop");
            addCategory(left + 102, top + 25, "Khối", "shop_blocks");
            addCategory(left + 204, top + 25, "Quặng & hiếm", "shop_ores");
            searchBox = new TextFieldWidget(textRenderer, left, top + 50, 300, 20, Text.literal("Tìm vật phẩm"));
            searchBox.setMaxLength(80);
            searchBox.setPlaceholder(Text.literal("Tìm kiếm tên hoặc ID vật phẩm..."));
            addDrawableChild(searchBox);
            visibleShopItems = filteredItems();
            if (page > 0) addDrawableChild(ButtonWidget.builder(Text.literal("< Trang trước"),
                    b -> MinecraftClient.getInstance().setScreen(new EconomyScreen(menu, balance, page - 1)))
                    .dimensions(left, top + 166, 145, 20).build());
            if ((page + 1) * 7 < visibleShopItems.size()) addDrawableChild(ButtonWidget.builder(Text.literal("Trang sau >"),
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

    private List<String> filteredItems() {
        List<String> ids = new ArrayList<>();
        String query = searchBox == null ? "" : searchBox.getText().trim().toLowerCase(java.util.Locale.ROOT);
        for (Item item : Registries.ITEM) {
            if (item == net.minecraft.item.Items.AIR || PriceCatalog.buyPrice(item) <= 0) continue;
            boolean block = item instanceof BlockItem;
            String id = Registries.ITEM.getId(item).toString();
            String path = Registries.ITEM.getId(item).getPath();
            if (menu.equals("shop_blocks") && !block) continue;
            if (menu.equals("shop_ores") && !(path.contains("ore") || path.contains("ingot")
                    || path.contains("diamond") || path.contains("emerald") || path.contains("raw_")
                    || path.contains("netherite") || path.contains("amethyst"))) continue;
            if (!query.isEmpty() && !id.toLowerCase(java.util.Locale.ROOT).contains(query)
                    && !item.getName().getString().toLowerCase(java.util.Locale.ROOT).contains(query)) continue;
            ids.add(id);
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
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Số dư: " + String.format("%,d", balance).replace(',', '.') + " VND"), width / 2, y + 28, 0xFF62D69B);
        if (!menu.equals("sell")) {
            visibleShopItems = filteredItems();
            int start = page * 7;
            int end = Math.min(visibleShopItems.size(), start + 7);
            int row = 0;
            for (int index = start; index < end; index++) {
                String id = visibleShopItems.get(index);
                Item item = Registries.ITEM.get(Identifier.of(id));
                int price = PriceCatalog.buyPrice(item);
                int yy = y + 83 + row * 20;
                context.fill(x + 14, yy, x + 316, yy + 18, 0xFF252C35);
                context.drawTextWithShadow(textRenderer, item.getName(), x + 20, yy + 5, 0xFFF0F0F0);
                String meta = PriceCatalog.rarity(item) + "  ·  " + String.format("%,d", price).replace(',', '.') + " VND";
                context.drawTextWithShadow(textRenderer, Text.literal(meta), x + 172, yy + 5, 0xFFFFD36A);
                row++;
            }
            if (visibleShopItems.isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, Text.literal("Không tìm thấy vật phẩm"), width / 2, y + 112, 0xFFFF7777);
            }
            context.drawTextWithShadow(textRenderer, Text.literal("Chọn vật phẩm để xem số lượng và xác nhận mua"), x + 18, y + 229, 0xFFB9C0C9);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (!menu.equals("sell") && button == 0) {
            int x = width / 2 - 165, y = height / 2 - 115;
            int start = page * 7;
            int end = Math.min(visibleShopItems.size(), start + 7);
            for (int index = start; index < end; index++) {
                int row = index - start;
                int yy = y + 83 + row * 20;
                if (mouseX >= x + 14 && mouseX <= x + 316 && mouseY >= yy && mouseY <= yy + 18) {
                    String id = visibleShopItems.get(index);
                    Item item = Registries.ITEM.get(Identifier.of(id));
                    int price = PriceCatalog.buyPrice(item);
                    MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(id, 1, false, price));
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubleClick);
    }

    @Override public boolean shouldPause() { return false; }
}
