package dev.thanhluong.soloeconomy;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.registry.Registries;

import java.util.Set;

/** Rarity-based economy values. Buy prices are higher than sell prices. */
public final class PriceCatalog {
    private PriceCatalog() {}
    private static final Set<String> COMMON = Set.of(
            "stone","cobblestone","dirt","sand","gravel","netherrack","deepslate","granite","diorite","andesite","tuff","calcite",
            "oak_log","spruce_log","birch_log","jungle_log","acacia_log","dark_oak_log","mangrove_log","cherry_log",
            "oak_planks","spruce_planks","birch_planks","glass","oak_sapling","wheat_seeds","torch"
    );
    private static final Set<String> UNCOMMON = Set.of(
            "coal","coal_ore","deepslate_coal_ore","copper_ore","deepslate_copper_ore","copper_ingot","raw_copper",
            "iron_ore","deepslate_iron_ore","iron_ingot","raw_iron","lapis_ore","deepslate_lapis_ore","lapis_lazuli",
            "redstone_ore","deepslate_redstone_ore","redstone","nether_quartz_ore","nether_gold_ore","quartz",
            "glowstone_dust","amethyst_shard","honeycomb","slime_ball"
    );
    private static final Set<String> RARE = Set.of(
            "gold_ingot","raw_gold","gold_ore","deepslate_gold_ore","gold_block",
            "diamond","diamond_ore","deepslate_diamond_ore","diamond_block",
            "emerald","emerald_ore","deepslate_emerald_ore","emerald_block",
            "enchanted_golden_apple","totem_of_undying","heart_of_the_sea","nautilus_shell",
            "shulker_shell","trident","sponge","saddle"
    );
    private static final Set<String> EPIC = Set.of(
            "ancient_debris","netherite_scrap","netherite_ingot","netherite_block","nether_star",
            "elytra","dragon_head","dragon_egg","beacon","conduit","heavy_core","mace"
    );
    private static final Set<String> LEGENDARY = Set.of("elytra","dragon_egg","nether_star");
    // Creative/admin-only or otherwise unobtainable in normal survival gameplay.
    private static final Set<String> UNOBTAINABLE = Set.of(
            "barrier", "bedrock", "command_block", "chain_command_block", "repeating_command_block",
            "command_block_minecart", "structure_block", "structure_void", "jigsaw", "light",
            "spawner", "trial_spawner", "vault", "end_portal_frame", "end_gateway",
            "knowledge_book", "debug_stick", "reinforced_deepslate", "petrified_oak_slab"
    );

    public static boolean isTradeable(Item item) {
        if (item == null || item == Items.AIR) return false;
        String id = Registries.ITEM.getId(item).getPath();
        return !id.endsWith("_spawn_egg") && !UNOBTAINABLE.contains(id);
    }

    private static int baseSellPrice(Item item) {
        if (!isTradeable(item)) return 0;
        String id = Registries.ITEM.getId(item).getPath();
        if (LEGENDARY.contains(id)) {
            if (id.equals("elytra")) return 750;
            if (id.equals("dragon_egg")) return 2500;
            return 1200;
        }
        if (EPIC.contains(id)) return 150;
        if (RARE.contains(id)) return 25;
        if (UNCOMMON.contains(id)) return 5;
        if (COMMON.contains(id)) return 1;
        if (id.equals("chest") || id.equals("trapped_chest")) return 3;
        if (id.equals("shulker_box") || id.endsWith("_shulker_box")) return 15;
        // Registered modded items remain sellable; uncommon blocks/tools get a modest floor.
        if (item instanceof BlockItem) return 2;
        return 2;
    }

    /** Prices are stored and displayed as Vietnamese dong (VND). */
    public static int sellPrice(Item item) { return Math.multiplyExact(baseSellPrice(item), 1000); }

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
        return sell == 0 ? 0 : Math.max(sell + 1, (int)Math.ceil(sell * 1.8));
    }

    public static int blockSellPrice(Block block) { return sellPrice(block.asItem()); }

    public static String rarity(Item item) {
        String id = Registries.ITEM.getId(item).getPath();
        if (LEGENDARY.contains(id)) return "Huyền thoại";
        int price = sellPrice(item);
        if (price >= 150000) return "Cực hiếm";
        if (price >= 25000) return "Hiếm";
        if (price >= 5000) return "Không phổ biến";
        return "Phổ thông";
    }
}
