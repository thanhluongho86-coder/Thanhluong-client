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
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public final class EconomyScreen extends Screen {
    private static final int COLS = 9;
    private static final int ROWS = 4;
    private static final int SLOT = 18;
    private final String menu;
    private final long balance;
    private final Map<String, Integer> sellable = new LinkedHashMap<>();
    private final int page;
    private String searchQuery = "";
    private TextFieldWidget searchBox;
    private boolean searchOpen;
    private List<String> visibleShopItems = List.of();
    private int gridX, gridY, panelX, panelY, panelW, panelH;

    public EconomyScreen(String menu, long balance) { this(menu, balance, 0); }

    private EconomyScreen(String menu, long balance, int page) {
        super(Text.literal(menu.startsWith("sell") ? "VNG BUY - Chợ bán vật phẩm" : "VNG BUY - Cửa hàng"));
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
        panelW = Math.min(330, width - 24);
        panelH = 252;
        panelX = (width - panelW) / 2;
        panelY = Math.max(8, (height - panelH) / 2 - 8);
        gridX = panelX + (panelW - COLS * SLOT) / 2;
        gridY = panelY + 48;

        visibleShopItems = menu.equals("sell") ? filteredSellItems() : filteredItems();
        int buttonY = panelY + 20;
        if (menu.equals("sell")) {
            addTab(panelX + 8, buttonY, "Túi đồ", "sell", 62);
            addTab(panelX + 73, buttonY, "Khối", "sell_blocks", 52);
            addTab(panelX + 128, buttonY, "Vật phẩm", "sell_items", 70);
            addDrawableChild(ButtonWidget.builder(Text.literal("BÁN TẤT CẢ"), b ->
                    MinecraftClient.getInstance().setScreen(new TradeConfirmScreen("*", 1, true, totalSellValue())))
                    .dimensions(panelX + 201, buttonY, 112, 18).build());
        } else {
            addTab(panelX + 8, buttonY, "Tất cả", "shop", 62);
            addTab(panelX + 73, buttonY, "Khối", "shop_blocks", 52);
            addTab(panelX + 128, buttonY, "Vật phẩm", "shop_items", 70);
            addTab(panelX + 201, buttonY, "Hiếm", "shop_ores", 48);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("←"), b -> changePage(-1))
                .dimensions(panelX + 8, panelY + 226, 38, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("→"), b -> changePage(1))
                .dimensions(panelX + panelW - 46, panelY + 226, 38, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), b -> close())
                .dimensions(panelX + panelW / 2 - 35, panelY + 226, 70, 20).build());
        if (searchOpen) {
            searchBox = new TextFieldWidget(textRenderer, panelX + 12, panelY + 2, panelW - 24, 18, Text.literal("Tìm kiếm"));
            searchBox.setMaxLength(80);
            searchBox.setPlaceholder(Text.literal("Nhập tên hoặc ID vật phẩm..."));
            searchBox.setText(searchQuery);
            addDrawableChild(searchBox);
            setInitialFocus(searchBox);
        }
    }

    private void addTab(int x, int y, String label, String target, int w) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label),
                b -> MinecraftClient.getInstance().setScreen(new EconomyScreen(target, balance)))
                .dimensions(x, y, w, 18).build());
    }

    private void changePage(int delta) {
        List<String> current = menu.startsWith("sell") ? filteredSellItems() : filteredItems();
        int maxPage = Math.max(0, (current.size() - 1) / (COLS * ROWS));
        int next = Math.max(0, Math.min(maxPage, page + delta));
        MinecraftClient.getInstance().setScreen(new EconomyScreen(menu, balance, next));
    }

    private static String format(long value) { return String.format("%,d", value).replace(',', '.'); }

    private List<String> filteredSellItems() {
        List<String> ids = new ArrayList<>();
        String query = (searchBox == null ? searchQuery : searchBox.getText()).trim().toLowerCase(Locale.ROOT);
        for (String id : sellable.keySet()) {
            Item item = Registries.ITEM.get(Identifier.of(id));
            if (!PriceCatalog.isTradeable(item) || PriceCatalog.sellPrice(item) <= 0) continue;
            boolean block = item instanceof BlockItem;
            if (menu.equals("sell_blocks") && !block) continue;
            if (menu.equals("sell_items") && block) continue;
            if (!query.isEmpty() && !id.toLowerCase(Locale.ROOT).contains(query)
                    && !item.getName().getString().toLowerCase(Locale.ROOT).contains(query)) continue;
            ids.add(id);
        }
        ids.sort(Comparator.naturalOrder());
        return ids;
    }

    private List<String> filteredItems() {
        List<String> ids = new ArrayList<>();
        String query = (searchBox == null ? searchQuery : searchBox.getText()).trim().toLowerCase(Locale.ROOT);
        for (Item item : Registries.ITEM) {
            if (!PriceCatalog.isTradeable(item) || item == Items.AIR || PriceCatalog.buyPrice(item) <= 0) continue;
            boolean block = item instanceof BlockItem;
            String id = Registries.ITEM.getId(item).toString();
            String path = Registries.ITEM.getId(item).getPath();
            if (menu.equals("shop_blocks") && !block) continue;
            if (menu.equals("shop_items") && block) continue;
            if (menu.equals("shop_ores") && !(path.contains("ore") || path.contains("ingot")
                    || path.contains("diamond") || path.contains("emerald") || path.contains("raw_")
                    || path.contains("netherite") || path.contains("amethyst") || path.contains("ancient_debris"))) continue;
            if (!query.isEmpty() && !id.toLowerCase(Locale.ROOT).contains(query)
                    && !item.getName().getString().toLowerCase(Locale.ROOT).contains(query)) continue;
            ids.add(id);
        }
        ids.sort(Comparator.naturalOrder());
        return ids;
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        {
            visibleShopItems = menu.equals("sell") ? filteredSellItems() : filteredItems();
            visibleShopItems = filteredItems();
            context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF0101218);
            context.fill(panelX, panelY, panelX + panelW, panelY + 3, 0xFFFFC857);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("VNG BUY  •  " + (menu.equals("sell") ? "/sell" : "/shop") + " (" + (page + 1) + "/" + Math.max(1, (visibleShopItems.size() + COLS * ROWS - 1) / (COLS * ROWS)) + ")"),
                    width / 2, panelY + 7, 0xFFFFD36A);
            context.drawTextWithShadow(textRenderer, Text.literal("Số dư: " + format(balance) + " VND"), panelX + 10, panelY + 39, 0xFF62D69B);

            int start = page * COLS * ROWS;
            int end = Math.min(visibleShopItems.size(), start + COLS * ROWS);
            for (int slot = 0; slot < COLS * ROWS; slot++) {
                int col = slot % COLS, row = slot / COLS;
                int sx = gridX + col * SLOT, sy = gridY + row * SLOT;
                drawSlot(context, sx, sy);
                int index = start + slot;
                if (index < end && slot != 35) {
                    Item item = Registries.ITEM.get(Identifier.of(visibleShopItems.get(index)));
                    context.drawItem(menu.startsWith("sell")
                            ? new ItemStack(item, Math.max(1, sellable.getOrDefault(visibleShopItems.get(index), 1)))
                            : new ItemStack(item), sx + 1, sy + 1);
                    if (mouseX >= sx && mouseX < sx + SLOT && mouseY >= sy && mouseY < sy + SLOT) {
                        context.fill(sx, sy, sx + SLOT, sy + SLOT, 0x66FFFFFF);
                        String tooltip = item.getName().getString() + "  •  " + (menu.equals("sell")
                                ? "+" + format(calculateSellValue(item, sellable.getOrDefault(visibleShopItems.get(index), 0)))
                                : format(PriceCatalog.buyPrice(item))) + " VND";
                        context.drawTooltip(textRenderer, Text.literal(tooltip), mouseX, mouseY);
                    }
                }
            }

            int searchX = gridX + 8 * SLOT, searchY = gridY + 3 * SLOT;
            // Sign-shaped search control, like the reference inventory menu.
            context.drawItem(new ItemStack(Items.OAK_SIGN), searchX + 1, searchY + 1);
            if (mouseX >= searchX && mouseX < searchX + SLOT && mouseY >= searchY && mouseY < searchY + SLOT) {
                context.drawTooltip(textRenderer, List.of(Text.literal("TÌM KIẾM"), Text.literal("Bấm để tìm kiếm"), Text.literal("Tìm theo tên hoặc ID vật phẩm")), mouseX, mouseY);
            }

            int invY = gridY + ROWS * SLOT + 7;
            context.drawTextWithShadow(textRenderer, Text.literal("Inventory"), gridX, invY, 0xFFDDDDDD);
            int invGridY = invY + 13;
            for (int slot = 0; slot < 27; slot++) drawSlot(context, gridX + (slot % 9) * SLOT, invGridY + (slot / 9) * SLOT);
            int hotbarY = invGridY + 3 * SLOT + 3;
            for (int slot = 0; slot < 9; slot++) drawSlot(context, gridX + slot * SLOT, hotbarY);
            context.drawTextWithShadow(textRenderer, Text.literal(menu.equals("sell") ? "Chọn vật phẩm trong túi để bán" : "Tìm kiếm bằng biển báo  •  Chọn vật phẩm để mua"), panelX + 9, panelY + 213, 0xFFB9C0C9);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSlot(DrawContext context, int x, int y) {
        context.fill(x, y, x + SLOT, y + SLOT, 0xFF373737);
        context.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
        context.fill(x + 1, y + 1, x + SLOT - 1, y + 2, 0xFF555555);
        context.fill(x + 1, y + 1, x + 2, y + SLOT - 1, 0xFF555555);
    }

    @Override public boolean mouseClicked(Click click, boolean doubleClick) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (button == 0) {
            int searchX = gridX + 8 * SLOT, searchY = gridY + 3 * SLOT;
            if (mx >= searchX && mx < searchX + SLOT && my >= searchY && my < searchY + SLOT) {
                searchOpen = !searchOpen;
                if (!searchOpen && searchBox != null) searchQuery = searchBox.getText();
                clearAndInit();
                return true;
            }
            int start = page * COLS * ROWS;
            int end = Math.min(visibleShopItems.size(), start + COLS * ROWS);
            for (int index = start; index < end; index++) {
                int slot = index - start;
                int sx = gridX + (slot % COLS) * SLOT, sy = gridY + (slot / COLS) * SLOT;
                if (mx >= sx && mx < sx + SLOT && my >= sy && my < sy + SLOT) {
                    Item item = Registries.ITEM.get(Identifier.of(visibleShopItems.get(index)));
                    if (menu.equals("sell")) {
                        int count = sellable.getOrDefault(visibleShopItems.get(index), 0);
                        int value = calculateSellValue(item, count);
                        MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(visibleShopItems.get(index), count, true, value));
                    } else {
                        MinecraftClient.getInstance().setScreen(new TradeConfirmScreen(visibleShopItems.get(index), 1, false, PriceCatalog.buyPrice(item)));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubleClick);
    }

    @Override public boolean shouldPause() { return false; }
}
