package dev.thanhluong.soloeconomy;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Set;

/** Conservative starter prices. Buy prices are always above sell prices. */
public final class PriceCatalog {
    private PriceCatalog() {}
    private static final Set<String> COMMON = Set.of("stone","cobblestone","dirt","sand","gravel","netherrack","deepslate","granite","diorite","andesite","tuff","calcite");
    private static final Set<String> UNCOMMON = Set.of("coal","coal_ore","deepslate_coal_ore","copper_ore","deepslate_copper_ore","copper_ingot","raw_copper","iron_ore","deepslate_iron_ore","iron_ingot","raw_iron","lapis_ore","deepslate_lapis_ore","lapis_lazuli","redstone_ore","deepslate_redstone_ore","redstone","nether_quartz_ore","nether_gold_ore");
    private static final Set<String> RARE = Set.of("gold_ingot","raw_gold","gold_ore","deepslate_gold_ore","diamond","diamond_ore","deepslate_diamond_ore","emerald","emerald_ore","deepslate_emerald_ore","amethyst_shard","amethyst_block");
    private static final Set<String> EPIC = Set.of("ancient_debris","netherite_scrap","netherite_ingot","netherite_block","nether_star");

    public static int sellPrice(Item item) {
        if (item == null || item == Items.AIR) return 0;
        String id = Registries.ITEM.getId(item).getPath();
        if (COMMON.contains(id)) return 1;
        if (UNCOMMON.contains(id)) return 4;
        if (RARE.contains(id)) return 18;
        if (EPIC.contains(id)) return 75;
        if (id.equals("chest") || id.equals("trapped_chest")) return 3;
        if (id.equals("shulker_box") || id.endsWith("_shulker_box")) return 8;
        // Every registered item (including modded items and tools) can be sold.
        if (item instanceof BlockItem) return 2;
        return 1;
    }

    public static long sellValue(ItemStack stack) { return sellValue(stack, 0); }

    private static long sellValue(ItemStack stack, int depth) {
        if (stack == null || stack.isEmpty()) return 0L;
        long value = (long) sellPrice(stack.getItem()) * stack.getCount();
        if (depth >= 2) return value;
        ContainerComponent contents = stack.get(DataComponentTypes.CONTAINER);
        if (contents != null) {
            for (ItemStack nested : contents.iterateNonEmpty()) value += sellValue(nested, depth + 1) * stack.getCount();
        }
        return value;
    }

    public static int buyPrice(Item item) {
        int sell = sellPrice(item);
        return sell == 0 ? 0 : Math.max(sell + 1, (int)Math.ceil(sell * 1.65));
    }

    public static int blockSellPrice(Block block) {
        return sellPrice(block.asItem());
    }

    public static String rarity(Item item) {
        int price = sellPrice(item);
        if (price == 0) return "Không định giá";
        if (price == 1) return "Phổ thông";
        if (price <= 4) return "Không phổ biến";
        if (price <= 18) return "Hiếm";
        return "Cực hiếm";
    }
}
