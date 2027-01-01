package com.kingmode;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.registry.RegistryOps;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.inventory.Inventory;
import net.minecraft.world.GameMode;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.entity.player.PlayerEntity;
import java.util.function.IntConsumer;
import java.util.LinkedHashMap;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.network.packet.s2c.play.ScoreboardObjectiveUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ScoreboardDisplayS2CPacket;
import net.minecraft.network.packet.s2c.play.ScoreboardScoreUpdateS2CPacket;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.world.Heightmap;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

public final class KingModeServer implements ModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type DATA_TYPE = new TypeToken<Map<String, Account>>(){}.getType();
    private static final Map<UUID, Account> ACCOUNTS = new ConcurrentHashMap<>();
    private static MinecraftServer server;
    private static final List<EventItem> EVENT_ITEMS = new ArrayList<>();
    private static boolean eventShopOpen = true;
    private static final String EVENT_SHOP_OWNER = "MEO_NE208";
    private static final Map<UUID, TeleportRequest> TPA_REQUESTS = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingHomeTeleport> HOME_TELEPORTS = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingRtp> PENDING_RTPS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PENDING_LOBBY = new ConcurrentHashMap<>();
    private static final List<AuctionListing> AUCTION_LISTINGS = new ArrayList<>();
    private static final List<BuyOrder> BUY_ORDERS = new ArrayList<>();
    private static final Map<String, java.math.BigInteger> SELL_PRICES = new ConcurrentHashMap<>();
    private static final Map<String, java.math.BigInteger> SHOP_PRICES = new ConcurrentHashMap<>();
    private static final Map<UUID, Scoreboard> PLAYER_SCOREBOARDS = new ConcurrentHashMap<>();
    private static final Map<UUID, ScoreboardObjective> PLAYER_OBJECTIVES = new ConcurrentHashMap<>();
    private static final Map<UUID, double[]> UNAUTHENTICATED = new ConcurrentHashMap<>();
    private static final Map<UUID, GameMode> LOGIN_ZONE_PREVIOUS_MODES = new ConcurrentHashMap<>();
    private static final java.util.Set<UUID> LOBBY_EDITORS = ConcurrentHashMap.newKeySet();
    private static final String ADMIN_NAME = "MEO_NE208";
    private static long playtimeTickCounter = 0L;
    private static long autosaveTickCounter = 0L;
    private static final Map<UUID, double[]> SHARD_LAST_POSITIONS = new ConcurrentHashMap<>();
    private static final Map<String, CageRecord> CAGES = new ConcurrentHashMap<>();
    private static long cageTickCounter = 0L;
    private static long lobbyTickCounter = 0L;
    private static final SecureRandom CAGE_RANDOM = new SecureRandom();
    private static final int LOGIN_CENTER_X = 260, LOGIN_CENTER_Y = 200, LOGIN_CENTER_Z = 260;
    private static final int LOBBY_CENTER_X = 360, LOBBY_CENTER_Y = 186, LOBBY_CENTER_Z = 260;
    private static final double LOGIN_PROTECTION_RADIUS = 50.0;
    private static final double LOBBY_PROTECTION_RADIUS = 36.0;

    private static final class TeleportRequest {
        final UUID requester;
        final long expiresAt;
        TeleportRequest(UUID requester) { this.requester = requester; this.expiresAt = System.currentTimeMillis() + 60_000L; }
    }

    private static final class PendingRtp {
        final double x, y, z; int ticks = 100;
        PendingRtp(ServerPlayerEntity p) { x=p.getX(); y=p.getY(); z=p.getZ(); }
    }

    private static final class PendingHomeTeleport {
        final double[] destination;
        final double startX, startY, startZ;
        int ticksRemaining = 100;
        PendingHomeTeleport(double[] destination, ServerPlayerEntity player) {
            this.destination = destination.clone();
            this.startX = player.getX(); this.startY = player.getY(); this.startZ = player.getZ();
        }
    }

    private static final class EventItem {
        String itemId;
        java.math.BigInteger price;
        Integer stock;
        EventItem(String itemId, java.math.BigInteger price) { this(itemId, price, 64); }
        EventItem(String itemId, java.math.BigInteger price, int stock) { this.itemId = itemId; this.price = price; this.stock = stock; }
    }

    private static final class AuctionListing {
        String id;
        String itemId;
        int count;
        java.math.BigInteger price;
        String sellerUuid;
        String sellerName;
        String itemData;
        AuctionListing(String id, String itemId, int count, java.math.BigInteger price, String sellerUuid, String sellerName, String itemData) {
            this.id = id; this.itemId = itemId; this.count = count; this.price = price;
            this.sellerUuid = sellerUuid; this.sellerName = sellerName; this.itemData = itemData;
        }
    }

    private static final class BuyOrder {
        String id, itemId, buyerUuid, buyerName;
        int remaining;
        java.math.BigInteger unitPrice;
        BuyOrder(String id, String itemId, int remaining, java.math.BigInteger unitPrice, String buyerUuid, String buyerName) {
            this.id=id; this.itemId=itemId; this.remaining=remaining; this.unitPrice=unitPrice;
            this.buyerUuid=buyerUuid; this.buyerName=buyerName;
        }
    }

    private static final class CageRecord {
        String dimension;
        long pos;
        String type;
        int storedCages = 0;
        Map<String, Integer> contents = new ConcurrentHashMap<>();
        CageRecord(String dimension, long pos, String type) { this.dimension = dimension; this.pos = pos; this.type = type; }
    }

    private static final class Account {
        java.math.BigInteger money = java.math.BigInteger.valueOf(10_000_000L);
        long shards = 0L;
        long kills = 0L;
        long deaths = 0L;
        long keys = 0L;
        long playedSeconds = 0L;
        long keyProgressSeconds = 0L;
        long shardStillSeconds = 0L;
        int purchasedBeds = 0;
        String rank = "";
        int purchasedAuctionSlots = 0;
        int purchasedOrderSlots = 0;
        String team = "None";
        String lastKnownName = "";
        String invitedTeam = "";
        Map<String, double[]> homes = new ConcurrentHashMap<>();
        String lastMessageFrom = "";
        String passwordHash = "";
        boolean scoreboardEnabled = true;
        boolean autoTpa = false;
        boolean nightVision = false;
        double[] lastSmpPosition;
        String lastSmpDimension = "";
    }

    private static void updatePlayerScoreboard(ServerPlayerEntity player) {
        if (isInsideLobbyProtection(player.getEntityWorld(), player.getBlockPos())) {
            player.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, null));
            return;
        }
        UUID id = player.getUuid();
        ScoreboardObjective objective = PLAYER_OBJECTIVES.get(id);
        Account a = account(player);
        if (!a.scoreboardEnabled) {
            player.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, null));
            return;
        }
        if (objective == null) {
            Scoreboard board = new Scoreboard();
            String objectiveName = "km" + id.toString().replace("-", "").substring(0, 13);
            objective = board.addObjective(objectiveName, ScoreboardCriterion.DUMMY,
                Text.literal("§6§l✦ KINGMODE ✦"), ScoreboardCriterion.RenderType.INTEGER, false, null);
            PLAYER_SCOREBOARDS.put(id, board);
            PLAYER_OBJECTIVES.put(id, objective);
            player.networkHandler.sendPacket(new ScoreboardObjectiveUpdateS2CPacket(objective, 0));
        }
        player.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, objective));
        long remaining = Math.max(0L, 2400L - a.keyProgressSeconds);
        String keyTimer = (remaining / 60L) + "m " + (remaining % 60L) + "s";
        String[] lines = eventShopOpen ? new String[] {
            "§d§l✦ SỰ KIỆN / SHOP EVENT",
            "§6💰 §eMONEY: §f" + format(a.money),
            "§b✦ §bSHARD: §f" + a.shards,
            "§c⚔ §cKILLS: §f" + a.kills,
            "§7☠ §7DEATHS: §f" + a.deaths,
            "§d🔑 §dKEY: §f" + a.keys + " §8| §f" + keyTimer,
            "§a⏱ §aPLAYED: §f" + formatPlaytime(a.playedSeconds),
            "§6♟ §6TEAM: §f" + (a.team == null ? "None" : a.team),
            "§6§l✦ KingMode ✦"
        } : new String[] {
            "§6💰 §eMONEY: §f" + format(a.money),
            "§b✦ §bSHARD: §f" + a.shards,
            "§c⚔ §cKILLS: §f" + a.kills,
            "§7☠ §7DEATHS: §f" + a.deaths,
            "§d🔑 §dKEY: §f" + a.keys + " §8| §f" + keyTimer,
            "§a⏱ §aPLAYED: §f" + formatPlaytime(a.playedSeconds),
            "§6♟ §6TEAM: §f" + (a.team == null ? "None" : a.team),
            "§6§l✦ KingMode ✦"
        };
        for (int i = 0; i < lines.length; i++) {
            player.networkHandler.sendPacket(new ScoreboardScoreUpdateS2CPacket(
                "km_line_" + i, objective.getName(), lines.length - i,
                java.util.Optional.of(Text.literal(lines[i])), java.util.Optional.empty()));
        }
    }

    private static void openMenu(ServerPlayerEntity player, String title, int rows, List<ItemStack> icons, IntConsumer onClick) {
        int size = rows * 9;
        SimpleInventory menuInventory = new SimpleInventory(size);
        for (int i = 0; i < Math.min(size, icons.size()); i++) {
            ItemStack icon = icons.get(i);
            if (icon != null && !icon.isEmpty()) menuInventory.setStack(i, icon);
        }
        ScreenHandlerType<?> type = switch (rows) {
            case 1 -> ScreenHandlerType.GENERIC_9X1;
            case 2 -> ScreenHandlerType.GENERIC_9X2;
            case 3 -> ScreenHandlerType.GENERIC_9X3;
            case 4 -> ScreenHandlerType.GENERIC_9X4;
            case 5 -> ScreenHandlerType.GENERIC_9X5;
            default -> ScreenHandlerType.GENERIC_9X6;
        };
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInventory, p) ->
            new GenericContainerScreenHandler(type, syncId, playerInventory, menuInventory, rows) {
                @Override public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clicker) {
                    if (slotIndex >= 0 && slotIndex < size && button == 0 && actionType == SlotActionType.PICKUP
                            && clicker instanceof ServerPlayerEntity serverPlayer) {
                        onClick.accept(slotIndex);
                    }
                }
                @Override public ItemStack quickMove(PlayerEntity clicker, int slot) { return ItemStack.EMPTY; }
            }, Text.literal(title)));
    }

    private static ItemStack menuIcon(net.minecraft.item.Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
        return stack;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<ServerCommandSource> guardedLiteral(String name) {
        return CommandManager.literal(name).requires(source ->
            !(source.getEntity() instanceof ServerPlayerEntity player) || !UNAUTHENTICATED.containsKey(player.getUuid()));
    }

    private static void runPlayerCommand(ServerPlayerEntity player, String command) {
        server.getCommandManager().parseAndExecute(player.getCommandSource(), command);
    }

    private static boolean isLobbyEditor(ServerPlayerEntity player) {
        return player != null && player.getName().getString().equalsIgnoreCase(ADMIN_NAME)
            && LOBBY_EDITORS.contains(player.getUuid());
    }

    private static String cageKey(String dimension, BlockPos pos) { return dimension + ":" + pos.asLong(); }
    private static boolean isInsideLobbyProtection(World world, BlockPos pos) {
        if (world.getRegistryKey() != World.OVERWORLD) return false;
        double dx = pos.getX() + 0.5 - (LOBBY_CENTER_X + 0.5);
        double dy = pos.getY() - LOBBY_CENTER_Y;
        double dz = pos.getZ() + 0.5 - (LOBBY_CENTER_Z + 0.5);
        return dx * dx + dy * dy + dz * dz <= LOBBY_PROTECTION_RADIUS * LOBBY_PROTECTION_RADIUS;
    }

    private static boolean isInsideLoginProtection(World world, BlockPos pos) {
        if (world.getRegistryKey() != World.OVERWORLD) return false;
        double dx = pos.getX() + 0.5 - (LOGIN_CENTER_X + 0.5);
        double dy = pos.getY() - LOGIN_CENTER_Y;
        double dz = pos.getZ() + 0.5 - (LOGIN_CENTER_Z + 0.5);
        return dx * dx + dy * dy + dz * dz <= LOGIN_PROTECTION_RADIUS * LOGIN_PROTECTION_RADIUS;
    }


    private static String cageDisplayName(String type) {
        return switch (type) {
            case "skeleton" -> "§eLồng Skeleton KingMode";
            case "creeper" -> "§aLồng Creeper KingMode";
            case "cow" -> "§fLồng Cow KingMode";
            case "pig" -> "§dLồng Pig KingMode";
            case "spider" -> "§cLồng Spider KingMode";
            case "blaze" -> "§6Lồng Blaze KingMode";
            case "sheep" -> "§fLồng Sheep KingMode";
            default -> "Lồng KingMode";
        };
    }

    private static String cageTypeFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isOf(Items.SPAWNER) || stack.getCustomName() == null) return "";
        String name = stack.getCustomName().getString().toLowerCase(java.util.Locale.ROOT);
        for (String type : java.util.List.of("skeleton", "creeper", "cow", "pig", "spider", "blaze", "sheep"))
            if (name.contains("lồng " + type)) return type;
        return "";
    }

    private static void openCageContents(ServerPlayerEntity player, World world, BlockPos pos, CageRecord record) {
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        int shown = 0;
        if (record.contents == null) record.contents = new ConcurrentHashMap<>();
        // Bottom row actions operate only on this cage's stored contents.
        for (Map.Entry<String, Integer> entry : record.contents.entrySet()) {
            if (shown >= 20 || entry.getValue() == null || entry.getValue() <= 0) continue;
            Identifier id = Identifier.tryParse(entry.getKey());
            Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
            if (item == Items.AIR) continue;
            ItemStack view = new ItemStack(item, Math.min(64, entry.getValue()));
            view.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§e" + view.getName().getString() + " §8x" + entry.getValue()));
            icons.set(shown++, view);
        }
        if (record.storedCages > 0 && shown < 20) {
            ItemStack stored = new ItemStack(Items.SPAWNER, Math.min(64, record.storedCages));
            stored.set(DataComponentTypes.CUSTOM_NAME, Text.literal(cageDisplayName(record.type) + " §8x" + record.storedCages));
            icons.set(shown++, stored);
        }
        if (shown == 0) icons.set(4, menuIcon(Items.BARRIER, "§7Lồng chưa có vật phẩm."));
        icons.set(21, menuIcon(Items.DROPPER, "§eVỨT TẤT CẢ VẬT PHẨM §8(giữ lồng spawn)"));
        icons.set(23, menuIcon(Items.HOPPER, "§aBÁN TẤT CẢ VẬT PHẨM §8(giữ lồng spawn)"));
        openMenu(player, "§6" + cageDisplayName(record.type), 3, icons, slot -> {
            if (slot == 21) {
                dropAllCageContents(player, world, pos, record);
                openCageContents(player, world, pos, record);
            } else if (slot == 23) {
                sellAllCageContents(player, record);
                openCageContents(player, world, pos, record);
            }
        });
    }

    private static Item cageDropForType(String type) {
        return switch (type) {
            case "skeleton" -> CAGE_RANDOM.nextBoolean() ? Items.BONE : Items.ARROW;
            case "creeper" -> Items.GUNPOWDER;
            case "cow" -> CAGE_RANDOM.nextBoolean() ? Items.LEATHER : Items.BEEF;
            case "pig" -> Items.PORKCHOP;
            case "spider" -> CAGE_RANDOM.nextInt(4) == 0 ? Items.SPIDER_EYE : Items.STRING;
            case "blaze" -> Items.BLAZE_ROD;
            case "sheep" -> CAGE_RANDOM.nextBoolean() ? Items.WHITE_WOOL : Items.MUTTON;
            default -> Items.AIR;
        };
    }

    private static void tickCages(MinecraftServer currentServer) {
        for (CageRecord record : CAGES.values()) {
            Identifier id = Identifier.tryParse(record.dimension);
            if (id == null) continue;
            ServerWorld world = currentServer.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
            if (world == null || !world.getBlockState(BlockPos.fromLong(record.pos)).isOf(Blocks.SPAWNER)) continue;
            if (record.contents == null) record.contents = new ConcurrentHashMap<>();
            int totalCages = 1 + Math.max(0, record.storedCages);
            int amount = (2 + CAGE_RANDOM.nextInt(4)) * totalCages;
            for (int i = 0; i < amount; i++) {
                Item item = cageDropForType(record.type);
                if (item == Items.AIR) continue;
                String itemId = Registries.ITEM.getId(item).toString();
                Integer count = record.contents.get(itemId);
                if (count == null && record.contents.size() >= 26) continue;
                record.contents.put(itemId, count == null ? 1 : count + 1);
            }
        }
    }

    private static Path cagesFile() { return server.getRunDirectory().resolve("config/kingmode-cages.json"); }
    private static synchronized void loadCages() {
        try {
            Path file = cagesFile();
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                Map<String, CageRecord> loaded = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, CageRecord>>(){}.getType());
                CAGES.clear();
                if (loaded != null) {
                    for (Map.Entry<String, CageRecord> entry : loaded.entrySet()) {
                        CageRecord record = entry.getValue();
                        if (record != null) {
                            if (record.contents == null) record.contents = new ConcurrentHashMap<>();
                            CAGES.put(entry.getKey(), record);
                        }
                    }
                }
            }
        } catch (Exception e) { System.err.println("[KingMode] Could not load cages: " + e.getMessage()); }
    }
    private static synchronized void saveCages() {
        if (server == null) return;
        try {
            Path file = cagesFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(CAGES));
        } catch (Exception e) { System.err.println("[KingMode] Could not save cages: " + e.getMessage()); }
    }

    private static int openShardShop(ServerPlayerEntity player) {
        Account a = account(player);
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        icons.set(4, menuIcon(Items.WHITE_BED, "§dMua tối thiểu 3 giường /home §8- §e1.500 SHARD/giường"));
        icons.set(8, menuIcon(Items.PAPER, "§fGiường: §e" + a.purchasedBeds + "/6 §8| §fHome: " + getHomeLimit(a)
            + " §8| §fAH: " + a.purchasedAuctionSlots + "/4 §8| §fOrder: " + a.purchasedOrderSlots + "/4"));
        icons.set(10, menuIcon(Items.NETHERITE_HELMET, "§eMũ Netherite phù phép tối đa §8- §e3.500 SHARD"));
        icons.set(11, menuIcon(Items.NETHERITE_CHESTPLATE, "§eÁo Netherite phù phép tối đa §8- §e3.500 SHARD"));
        icons.set(12, menuIcon(Items.NETHERITE_LEGGINGS, "§eQuần Netherite phù phép tối đa §8- §e3.500 SHARD"));
        icons.set(13, menuIcon(Items.NETHERITE_BOOTS, "§eGiày Netherite phù phép tối đa §8- §e3.500 SHARD"));
        icons.set(15, menuIcon(Items.MACE, "§6Mace phù phép tối đa §8- §e3.500 SHARD"));
        icons.set(16, menuIcon(Items.TRIDENT, "§bTrident Riptide III §8- §e3.500 SHARD"));
        icons.set(17, menuIcon(Items.NETHERITE_PICKAXE, "§bCúp Netherite đào x3 khối §8- §e3.500 SHARD"));
        icons.set(18, menuIcon(Items.NETHERITE_AXE, "§6Rìu chặt cây §8- §e3.500 SHARD"));
        icons.set(19, menuIcon(Items.NETHERITE_AXE, "§eRìu bán nhanh đồ trong rương §8- §e3.500 SHARD"));
        icons.set(21, menuIcon(Items.CHEST, "§6Mở thêm 1 slot /ah §8- §e500 SHARD §7(" + a.purchasedAuctionSlots + "/4)"));
        icons.set(22, menuIcon(Items.BARREL, "§bMở thêm 1 slot /order §8- §e500 SHARD §7(" + a.purchasedOrderSlots + "/4)"));
        openMenu(player, "§6SHOP §8- §dSHARD", 3, icons, slot -> {
            if (slot == 4) openOrderTextInput(player, "SHOP SHARD", "Số giường (3-6)", raw -> {
                try { buyShardBeds(player, Integer.parseInt(raw)); }
                catch (NumberFormatException ex) { player.sendMessage(Text.literal("§cSố lượng không hợp lệ.")); }
            });
            else if (slot >= 10 && slot <= 13) buyShardGear(player, slot);
            else if (slot >= 15 && slot <= 20) buyShardGear(player, slot);
            else if (slot == 21) buyMarketSlot(player, true);
            else if (slot == 22) buyMarketSlot(player, false);
        });
        return 1;
    }

    private static void addShardEnchantment(ServerPlayerEntity player, ItemStack stack,
            net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment> key, int level) {
        stack.addEnchantment(player.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getEntry(key.getValue()).orElseThrow(), level);
    }

    private static int buyShardGear(ServerPlayerEntity player, int slot) {
        ItemStack gear;
        long price;
        switch (slot) {
            case 10 -> { gear = new ItemStack(Items.NETHERITE_HELMET); price = 3500; }
            case 11 -> { gear = new ItemStack(Items.NETHERITE_CHESTPLATE); price = 3500; }
            case 12 -> { gear = new ItemStack(Items.NETHERITE_LEGGINGS); price = 3500; }
            case 13 -> { gear = new ItemStack(Items.NETHERITE_BOOTS); price = 3500; }
            case 15 -> { gear = new ItemStack(Items.MACE); price = 3500; }
            case 16 -> { gear = new ItemStack(Items.TRIDENT); price = 3500; }
            case 17 -> { gear = new ItemStack(Items.NETHERITE_PICKAXE); price = 3500; }
            case 18 -> { gear = new ItemStack(Items.NETHERITE_AXE); price = 3500; }
            case 19 -> { gear = new ItemStack(Items.NETHERITE_AXE); price = 3500; }
            default -> { return 0; }
        }
        if (account(player).shards < price) { player.sendMessage(Text.literal("§cKhông đủ SHARD. Cần " + price + " SHARD.")); return 0; }
        if (!canFit(player, gear.getItem(), 1)) { player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ.")); return 0; }
        if (slot >= 10 && slot <= 13) {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.PROTECTION, 4);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
            if (slot == 13) {
                addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.FEATHER_FALLING, 4);
                addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.DEPTH_STRIDER, 3);
                addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.SOUL_SPEED, 3);
            }
        } else if (slot == 15) {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.DENSITY, 5);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.BREACH, 4);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.WIND_BURST, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
        } else if (slot == 16) {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.RIPTIDE, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.IMPALING, 5);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
        } else if (slot == 17) {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.EFFICIENCY, 5);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.FORTUNE, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
            gear.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§bCúp đào x3 khối"));
        } else if (slot == 18 || slot == 19) {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.EFFICIENCY, 5);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
            gear.set(DataComponentTypes.CUSTOM_NAME, Text.literal(slot == 18 ? "§6Rìu chặt cây" : "§eRìu bán nhanh"));
        } else if (slot == 20) {
            gear.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§eTotem KingMode"));
        } else {
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.LOYALTY, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.IMPALING, 5);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.CHANNELING, 1);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.UNBREAKING, 3);
            addShardEnchantment(player, gear, net.minecraft.enchantment.Enchantments.MENDING, 1);
        }
        if (!player.getInventory().insertStack(gear) || !gear.isEmpty()) { player.sendMessage(Text.literal("§cKhông thể thêm vật phẩm vào túi đồ.")); return 0; }
        account(player).shards -= price;
        save();
        player.sendMessage(Text.literal("§aĐã mua trang bị phù phép với giá " + price + " SHARD."));
        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 1.0F);
        return 1;
    }
    private static int buyShardBeds(ServerPlayerEntity player, int amount) {
        Account a = account(player);
        if (amount < 3 || amount > 6 || a.purchasedBeds + amount > 6) { player.sendMessage(Text.literal("§cMỗi lần mua phải mua ít nhất 3 giường và tổng tối đa 6 giường bổ sung.")); return 0; }
        long total = 1500L * amount;
        if (a.shards < total) { player.sendMessage(Text.literal("§cKhông đủ SHARD. Cần " + total + " SHARD.")); return 0; }
        if (!canFit(player, Items.WHITE_BED, amount)) { player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ nhận giường.")); return 0; }
        ItemStack beds = new ItemStack(Items.WHITE_BED, amount);
        if (!player.getInventory().insertStack(beds) || !beds.isEmpty()) { player.sendMessage(Text.literal("§cKhông thể thêm giường vào túi đồ.")); return 0; }
        a.shards -= total; a.purchasedBeds += amount; save();
        player.sendMessage(Text.literal("§aĐã mua " + amount + " giường. Bạn có " + (3+a.purchasedBeds) + " ô /home."));
        return 1;
    }
    private static int buyMarketSlot(ServerPlayerEntity player, boolean auction) {
        Account a = account(player);
        int owned = auction ? a.purchasedAuctionSlots : a.purchasedOrderSlots;
        if (owned >= 4) { player.sendMessage(Text.literal("§cBạn đã mua đủ 4 slot bổ sung cho mục này.")); return 0; }
        if (a.shards < 500L) { player.sendMessage(Text.literal("§cCần 500 SHARD để mua 1 slot.")); return 0; }
        if (auction) a.purchasedAuctionSlots++; else a.purchasedOrderSlots++;
        a.shards -= 500L;
        if (!save()) {
            if (auction) a.purchasedAuctionSlots--; else a.purchasedOrderSlots--;
            a.shards += 500L;
            player.sendMessage(Text.literal("§cKhông lưu được giao dịch."));
            return 0;
        }
        player.sendMessage(Text.literal(auction ? "§aĐã mua thêm 1 slot /ah." : "§aĐã mua thêm 1 slot /order."));
        openShardShop(player);
        return 1;
    }

    private static int openKeyShop(ServerPlayerEntity player) {
        String[] types = {"skeleton", "creeper", "cow", "pig", "spider", "blaze", "sheep"};
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(18, ItemStack.EMPTY));
        int[] slots = {1, 3, 5, 7, 10, 12, 14};
        for (int i = 0; i < types.length; i++) {
            String type = types[i];
            icons.set(slots[i], menuIcon(Items.SPAWNER, cageDisplayName(type) + " §8- §65 KEY/cái"));
        }
        openMenu(player, "§6SHOP §8- §eKEY", 2, icons, slot -> {
            for (int i = 0; i < slots.length; i++) if (slot == slots[i]) {
                String type = types[i];
                openOrderTextInput(player, "MUA LỒNG " + type.toUpperCase(java.util.Locale.ROOT),
                    "Số lượng muốn mua", raw -> buyKeyCage(player, type, raw));
                return;
            }
        });
        return 1;
    }
    private static int buyKeyCage(ServerPlayerEntity player, String type, String rawAmount) {
        String normalized = type.toLowerCase(java.util.Locale.ROOT);
        int amount;
        try { amount = Integer.parseInt(rawAmount.trim()); } catch (NumberFormatException ex) { amount = 0; }
        if (!java.util.Set.of("skeleton", "creeper", "cow", "pig", "spider", "blaze", "sheep").contains(normalized)
                || amount < 1 || amount > 2304) {
            player.sendMessage(Text.literal("§cLoại lồng hoặc số lượng không hợp lệ (1-2304).")); return 0;
        }
        Account a = account(player);
        long total = 5L * amount;
        if (a.keys < total) { player.sendMessage(Text.literal("§cCần " + total + " KEY để mua " + amount + " lồng.")); return 0; }
        if (!canFit(player, Items.SPAWNER, amount)) { player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ.")); return 0; }
        ItemStack cage = new ItemStack(Items.SPAWNER, amount);
        cage.set(DataComponentTypes.CUSTOM_NAME, Text.literal(cageDisplayName(normalized)));
        if (!player.getInventory().insertStack(cage) || !cage.isEmpty()) { player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ.")); return 0; }
        a.keys -= total; save(); player.sendMessage(Text.literal("§aĐã mua " + amount + " lồng " + normalized + " với giá " + total + " KEY."));
        return 1;
    }

    private static void openShopMenu(ServerPlayerEntity player) {
        List<String> categories = new ArrayList<>();
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        for (int i=0;i<27;i++) icons.set(i, menuIcon(Items.GREEN_STAINED_GLASS_PANE, "§a "));
        icons.set(4, menuIcon(Items.SPYGLASS, "§a⌕ §fKINGMODE SHOP"));
        String[] names = {"SHARD", "FOOD", "GEAR", "NETHER", "END"};
        net.minecraft.item.Item[] categoryItems = {Items.AMETHYST_SHARD, Items.COOKED_BEEF, Items.DIAMOND_SWORD, Items.NETHERRACK, Items.END_STONE};
        int[] slots = {11, 12, 13, 14, 15};
        for (int i = 0; i < names.length; i++) {
            final String category = names[i];
            if (SHOP_PRICES.keySet().stream().anyMatch(id -> shopCategory(id).equals(category))) {
                categories.add(category);
                icons.set(slots[i], menuIcon(categoryItems[i], "§e" + category));
            }
        }
        if (categories.isEmpty()) {
            player.sendMessage(Text.literal("§eShop hiện chưa có vật phẩm."));
            return;
        }
        openMenu(player, "§6SHOP", 3, icons, slot -> {
            for (int i = 0; i < slots.length; i++) {
                if (slot == slots[i]) {
                    int categoryIndex = 0;
                    for (int j = 0; j < i; j++) {
                        final String previousCategory = names[j];
                        if (SHOP_PRICES.keySet().stream().anyMatch(id -> shopCategory(id).equals(previousCategory))) categoryIndex++;
                    }
                    if (categoryIndex < categories.size()) openShopCategory(player, categories.get(categoryIndex));
                    return;
                }
            }
        });
    }

    private static void openPurchaseConfirm(ServerPlayerEntity player, String title, Item item,
            String commandBase, int maxQuantity, java.math.BigInteger unitPrice) {
        openPurchaseConfirm(player, title, item, commandBase, maxQuantity, unitPrice, 1);
    }

    private static void openPurchaseConfirm(ServerPlayerEntity player, String title, Item item,
            String commandBase, int maxQuantity, java.math.BigInteger unitPrice, int quantity) {
        int amount = Math.max(1, Math.min(maxQuantity, quantity));
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        for (int i=0;i<27;i++) icons.set(i, menuIcon(Items.GREEN_STAINED_GLASS_PANE, "§a "));
        icons.set(9, menuIcon(Items.REDSTONE, "§c-64"));
        icons.set(11, menuIcon(Items.RED_STAINED_GLASS_PANE, "§c-1"));
        icons.set(13, menuIcon(item, "§eSố lượng: §f" + amount + " §8| §aTổng: "
            + format(unitPrice.multiply(java.math.BigInteger.valueOf(amount)))));
        icons.set(15, menuIcon(Items.LIME_STAINED_GLASS_PANE, "§a+1"));
        boolean enderPearl = item == Items.ENDER_PEARL;
        icons.set(17, menuIcon(Items.EMERALD_BLOCK, enderPearl ? "§a+15" : "§a+63"));
        icons.set(22, menuIcon(Items.LIME_CONCRETE, "§aXÁC NHẬN MUA"));
        icons.set(18, menuIcon(Items.BARRIER, "§cHỦY"));
        openMenu(player, title + " §8- §fXÁC NHẬN", 3, icons, slot -> {
            int next = switch (slot) {
                case 9 -> amount - 64;
                case 11 -> amount - 1;
                case 15 -> amount + 1;
                case 17 -> amount + (enderPearl ? 15 : 63);
                default -> amount;
            };
            if (slot == 18) {
                if (title.startsWith("§6SHOP|")) {
                    String[] shopContext = title.split("\\|", 3);
                    String returnCategory = shopContext.length > 1 ? shopContext[1] : "GEAR";
                    int returnPage = 0;
                    if (shopContext.length > 2) {
                        try { returnPage = Integer.parseInt(shopContext[2]); } catch (NumberFormatException ignored) { returnPage = 0; }
                    }
                    openShopCategory(player, returnCategory, returnPage);
                } else if (title.contains("SHOP")) openShopMenu(player);
                else if (title.contains("EVENT")) openEventShopMenu(player);
                else openAuctionMenu(player);
            } else if (slot == 22) {
                if (title.startsWith("§6SHOP|")) {
                    String itemId = commandBase.substring("shop buy ".length());
                    buyShopItem(player, itemId, amount);
                    // Giữ nguyên màn hình mua vật phẩm sau khi xác nhận để người chơi có thể mua tiếp.
                    openPurchaseConfirm(player, title, item, commandBase, maxQuantity, unitPrice, amount);
                } else if (title.equals("§6EVENT")) {
                    buyEventItem(player, Long.parseLong(commandBase.substring("shop event purchase ".length())), amount);
                } else {
                    runPlayerCommand(player, commandBase);
                }
            } else if (slot == 9 || slot == 11 || slot == 15 || slot == 17) {
                openPurchaseConfirm(player, title, item, commandBase, maxQuantity, unitPrice, next);
            }
        });
    }

    private static void openShopCategory(ServerPlayerEntity player, String category) {
        openShopCategory(player, category, 0);
    }

    private static void openShopCategory(ServerPlayerEntity player, String category, int requestedPage) {
        List<Map.Entry<String, java.math.BigInteger>> entries;
        if ("GEAR".equals(category)) {
            // Thứ tự GEAR theo ảnh mẫu: 9 vật phẩm trên cùng một hàng.
            String[] gearOrder = {
                "minecraft:obsidian",
                "minecraft:end_crystal",
                "minecraft:respawn_anchor",
                "minecraft:glowstone",
                "minecraft:totem_of_undying",
                "minecraft:ender_pearl",
                "minecraft:golden_apple",
                "minecraft:experience_bottle",
                "minecraft:arrow"
            };
            // Đảm bảo đủ 9 vật phẩm đúng thứ tự theo yêu cầu; Golden Apple là item thường, không phù phép.
            if (!SHOP_PRICES.containsKey("minecraft:arrow")) {
                SHOP_PRICES.put("minecraft:arrow", java.math.BigInteger.valueOf(500));
                saveMarket();
            }
            entries = new ArrayList<>();
            for (String id : gearOrder) {
                java.math.BigInteger price = SHOP_PRICES.get(id);
                if (price != null) entries.add(new java.util.AbstractMap.SimpleImmutableEntry<>(id, price));
            }
        } else {
            entries = new ArrayList<>(SHOP_PRICES.entrySet().stream()
                .filter(entry -> shopCategory(entry.getKey()).equals(category))
                .sorted(Map.Entry.comparingByKey()).toList());
        }
        int pageCount = Math.max(1, (entries.size() + 8) / 9);
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        int startIndex = page * 9;
        int endIndex = Math.min(startIndex + 9, entries.size());
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        icons.set(0, menuIcon(Items.ARROW, "§e← Quay lại SHOP"));
        for (int i = startIndex; i < endIndex; i++) {
            Map.Entry<String, java.math.BigInteger> entry = entries.get(i);
            Identifier id = Identifier.tryParse(entry.getKey());
            Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
            icons.set(9 + i - startIndex, menuIcon(item, "§e" + entry.getKey() + " §8- §a" + format(entry.getValue())));
        }
        if (page > 0) icons.set(18, menuIcon(Items.ARROW, "§e← Trang trước"));
        icons.set(22, menuIcon(Items.PAPER, "§fTrang §e" + (page + 1) + "§f/§e" + pageCount));
        if (page + 1 < pageCount) icons.set(26, menuIcon(Items.ARROW, "§aTrang sau →"));
        openMenu(player, "§6SHOP -> " + category, 3, icons, slot -> {
            if (slot == 0) openShopMenu(player);
            else if (slot == 18 && page > 0) openShopCategory(player, category, page - 1);
            else if (slot == 26 && page + 1 < pageCount) openShopCategory(player, category, page + 1);
            else if (slot >= 9 && slot <= 17) {
                int index = startIndex + slot - 9;
                if (index < entries.size()) {
                    Map.Entry<String, java.math.BigInteger> entry = entries.get(index);
                    Item selectedItem = Registries.ITEM.get(Identifier.tryParse(entry.getKey()));
                    openPurchaseConfirm(player, "§6SHOP|" + category + "|" + page, selectedItem, "shop buy " + entry.getKey(),
                        2304, entry.getValue(), 1);
                }
            }
        });
    }

    private static void openEventShopMenu(ServerPlayerEntity player) {
        if (!eventShopOpen) {
            player.sendMessage(Text.literal("§cShop event hiện đang đóng cửa."));
            return;
        }
        if (EVENT_ITEMS.isEmpty()) {
            openMenu(player, "§6§lKINGMODE §8- §fEVENT SHOP", 6, Collections.emptyList(), slot -> {});
            player.sendMessage(Text.literal("§eChưa có vật phẩm sự kiện nào."));
            return;
        }
        List<EventItem> items = new ArrayList<>(EVENT_ITEMS);
        List<ItemStack> icons = new ArrayList<>();
        for (EventItem eventItem : items.subList(0, Math.min(54, items.size()))) {
            Identifier id = Identifier.tryParse(eventItem.itemId);
            Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
            icons.add(menuIcon(item, "§e" + eventItem.itemId + " §8- §a" + format(eventItem.price) + " §8| §fCòn: " + eventItem.stock));
        }
        openMenu(player, "§6§lKINGMODE §8- §fEVENT SHOP", 6, icons, slot -> {
            if (slot < items.size() && slot < 54) {
                EventItem eventItem = items.get(slot);
                Identifier id = Identifier.tryParse(eventItem.itemId);
                Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
                openPurchaseConfirm(player, "§6EVENT", item, "shop event purchase " + (slot + 1),
                    2304, eventItem.price);
            }
        });
    }

    private static void openBalanceTopMenu(ServerPlayerEntity player, int requestedPage) {
        List<Map.Entry<UUID, Account>> ranking = ACCOUNTS.entrySet().stream()
            .sorted((left, right) -> right.getValue().money.compareTo(left.getValue().money))
            .limit(50).toList();
        int pageCount = Math.max(1, (ranking.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        int start = page * 45, end = Math.min(start + 45, ranking.size());
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(54, ItemStack.EMPTY));
        for (int i = start; i < end; i++) {
            Map.Entry<UUID, Account> entry = ranking.get(i);
            String name = entry.getValue().lastKnownName;
            if (name == null || name.isBlank()) name = entry.getKey().toString().substring(0, 8);
            icons.set(i - start, menuIcon(Items.EMERALD, "§e#" + (i + 1) + " §f" + name
                + " §8» §a" + format(entry.getValue().money)));
        }
        if (page > 0) icons.set(45, menuIcon(Items.ARROW, "§e↑ Trang trước"));
        icons.set(49, menuIcon(Items.PAPER, "§6TOP 50 §8| §fTrang " + (page + 1) + "/" + pageCount
            + " §8| §f" + ranking.size() + " người"));
        if (page + 1 < pageCount) icons.set(53, menuIcon(Items.ARROW, "§a↓ Trang sau"));
        if (ranking.isEmpty()) icons.set(22, menuIcon(Items.BARRIER, "§7Chưa có dữ liệu tiền"));
        openMenu(player, "§6§lKINGMODE §8- §eTOP 50 GIÀU NHẤT", 6, icons, slot -> {
            if (slot == 45 && page > 0) openBalanceTopMenu(player, page - 1);
            else if (slot == 53 && page + 1 < pageCount) openBalanceTopMenu(player, page + 1);
        });
    }

    private static void openAuctionMenu(ServerPlayerEntity player) { openAuctionMenu(player, 0); }
    private static void openAuctionMenu(ServerPlayerEntity player, int requestedPage) {
        List<AuctionListing> listings = new ArrayList<>(AUCTION_LISTINGS);
        int pageCount = Math.max(1, (listings.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        int start = page * 45, end = Math.min(start + 45, listings.size());
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(54, ItemStack.EMPTY));
        for (int i = start; i < end; i++) {
            AuctionListing listing = listings.get(i);
            ItemStack icon = ItemStack.EMPTY;
            try { if (listing.itemData != null && !listing.itemData.isBlank())
                icon = ItemStack.CODEC.parse(RegistryOps.of(JsonOps.INSTANCE, server.getRegistryManager()), JsonParser.parseString(listing.itemData)).getOrThrow();
            } catch (Exception ignored) {}
            if (icon.isEmpty()) {
                Identifier id = Identifier.tryParse(listing.itemId);
                Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
                icon = new ItemStack(item, Math.max(1, Math.min(64, listing.count)));
            }
            boolean own = listing.sellerUuid.equals(player.getUuidAsString());
            icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal((own ? "§c[HỦY] " : "§e") + listing.count + "x " + listing.itemId + " §8- §a" + format(listing.price) + " §8(" + listing.sellerName + ")"));
            icons.set(i - start, icon);
        }
        if (page > 0) icons.set(45, menuIcon(Items.ARROW, "§e← Trang trước"));
        icons.set(46, menuIcon(Items.BOOK, "§e[VẬT PHẨM ĐÃ ĐĂNG] §fQuản lý tin của bạn"));
        icons.set(49, menuIcon(Items.PAPER, "§fTrang §e" + (page + 1) + "§f/§e" + pageCount + " §8| §f" + listings.size() + " tin"));
        if (page + 1 < pageCount) icons.set(52, menuIcon(Items.ARROW, "§aTrang sau →"));
        openMenu(player, "§6§lKINGMODE §8- §fAH §7(" + (page + 1) + "/" + pageCount + ")", 6, icons, slot -> {
            if (slot == 45 && page > 0) openAuctionMenu(player, page - 1);
            else if (slot == 46) openMyListingsMenu(player);
            else if (slot == 52 && page + 1 < pageCount) openAuctionMenu(player, page + 1);
            else if (slot >= 0 && slot < end - start) {
                AuctionListing listing = listings.get(start + slot);
                if (listing.sellerUuid.equals(player.getUuidAsString())) runPlayerCommand(player, "ah cancel " + listing.id);
                else openPurchaseConfirm(player, "§6AH", icons.get(slot).getItem(), "ah buy " + listing.id, 1, listing.price);
            }
        });
    }

    private static void openMyListingsMenu(ServerPlayerEntity player) {
        List<AuctionListing> own = AUCTION_LISTINGS.stream().filter(listing -> listing.sellerUuid.equals(player.getUuidAsString())).toList();
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(54, ItemStack.EMPTY));
        for (int i = 0; i < Math.min(53, own.size()); i++) {
            AuctionListing listing = own.get(i);
            ItemStack icon = ItemStack.EMPTY;
            try { if (listing.itemData != null && !listing.itemData.isBlank())
                icon = ItemStack.CODEC.parse(RegistryOps.of(JsonOps.INSTANCE, server.getRegistryManager()), JsonParser.parseString(listing.itemData)).getOrThrow();
            } catch (Exception ignored) {}
            if (icon.isEmpty()) {
                Identifier id = Identifier.tryParse(listing.itemId);
                icon = new ItemStack(id == null ? Items.BARRIER : Registries.ITEM.get(id), Math.max(1, Math.min(64, listing.count)));
            }
            icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§c[Chọn để hủy] §f" + listing.count + "x " + listing.itemId + " §8| §a" + format(listing.price) + ""));
            icons.set(i, icon);
        }
        icons.set(53, menuIcon(Items.ARROW, "§7Quay lại /ah"));
        openMenu(player, "§6AH §8- §eVẬT PHẨM ĐÃ ĐĂNG", 6, icons, slot -> {
            if (slot == 53) openAuctionMenu(player);
            else if (slot >= 0 && slot < Math.min(53, own.size())) {
                AuctionListing listing = own.get(slot);
                List<ItemStack> confirm = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
                confirm.set(3, menuIcon(Items.LIME_CONCRETE, "§aCÓ - HỦY TIN & NHẬN LẠI VẬT PHẨM"));
                confirm.set(5, menuIcon(Items.RED_CONCRETE, "§cKHÔNG - GIỮ TIN ĐĂNG"));
                openMenu(player, "§cXÁC NHẬN HỦY TIN AH", 1, confirm, choice -> {
                    if (choice == 3) runPlayerCommand(player, "ah cancel " + listing.id);
                    else openMyListingsMenu(player);
                });
            }
        });
    }

    private static void openOrderMenu(ServerPlayerEntity player) { openOrderMenu(player, 0); }

    private static void openOrderMenu(ServerPlayerEntity player, int requestedPage) {
        List<BuyOrder> orders = new ArrayList<>(BUY_ORDERS);
        int pageCount = Math.max(1, (orders.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        int start = page * 45;
        int end = Math.min(start + 45, orders.size());
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(54, ItemStack.EMPTY));
        for (int i = start; i < end; i++) {
            BuyOrder order = orders.get(i);
            Identifier id = Identifier.tryParse(order.itemId);
            Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
            boolean own = order.buyerUuid.equals(player.getUuidAsString());
            icons.set(i - start, menuIcon(item, (own ? "§a[ĐƠN CỦA BẠN] " : "§e") + order.remaining + "x " + order.itemId
                + " §8| §a" + format(order.unitPrice) + "/món §8| §f" + order.buyerName));
        }
        if (page > 0) icons.set(45, menuIcon(Items.ARROW, "§e← Trang trước"));
        icons.set(46, menuIcon(Items.BOOK, "§e[Đơn hàng của tôi]"));
        icons.set(49, menuIcon(Items.PAPER, "§fTrang §e" + (page + 1) + "§f/§e" + pageCount + " §8| §fTổng: " + orders.size() + " đơn"));
        if (page + 1 < pageCount) icons.set(52, menuIcon(Items.ARROW, "§aTrang sau →"));
        icons.set(53, menuIcon(Items.DIRT, "§a[Tạo đơn mua] §8- §fMở danh mục & tìm vật phẩm"));
        openMenu(player, "§6§lKINGMODE §8- §fORDER §7(" + (page + 1) + "/" + pageCount + ")", 6, icons, slot -> {
            if (slot == 53) openOrderCreateMenu(player, null, 1, java.math.BigInteger.valueOf(1_000));
            else if (slot == 45 && page > 0) openOrderMenu(player, page - 1);
            else if (slot == 52 && page + 1 < pageCount) openOrderMenu(player, page + 1);
            else if (slot == 46) openMyOrdersMenu(player);
            else if (slot >= 0 && slot < end - start) {
                BuyOrder order = orders.get(start + slot);
                if (order.buyerUuid.equals(player.getUuidAsString())) openOrderCancelConfirm(player, order);
                else openOrderFulfillConfirm(player, order);
            }
        });
    }

    private static void openMyOrdersMenu(ServerPlayerEntity player) {
        List<BuyOrder> ownOrders = BUY_ORDERS.stream()
            .filter(o -> o.buyerUuid.equals(player.getUuidAsString())).toList();
        List<ItemStack> icons = new ArrayList<>();
        for (BuyOrder order : ownOrders.subList(0, Math.min(53, ownOrders.size()))) {
            Identifier id = Identifier.tryParse(order.itemId);
            Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
            icons.add(menuIcon(item, "§c[Chọn để hủy] §f" + order.remaining + "x " + order.itemId
                + " §8| §a" + format(order.unitPrice) + "/món"));
        }
        icons.add(menuIcon(Items.ARROW, "§7Quay lại danh sách đơn"));
        openMenu(player, "§6ORDER §8- §fĐƠN CỦA BẠN", 6, icons, slot -> {
            if (slot == 53) openOrderMenu(player);
            else if (slot < ownOrders.size() && slot < 53) openOrderCancelConfirm(player, ownOrders.get(slot));
        });
    }

    // Vanilla Anvil rename field provides server-side text input for unmodded clients.
    private static void openOrderTextInput(ServerPlayerEntity player, String title, String hint,
            java.util.function.Consumer<String> onSubmit) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, p) ->
            new net.minecraft.screen.AnvilScreenHandler(syncId, inventory) {
                {
                    getSlot(0).setStack(new ItemStack(Items.PAPER));
                    setNewItemName(hint);
                }
                @Override protected boolean canTakeOutput(PlayerEntity clicker, boolean present) {
                    return present;
                }
                @Override protected void onTakeOutput(PlayerEntity clicker, ItemStack stack) {}
                @Override public void onSlotClick(int slotIndex, int button,
                        SlotActionType actionType, PlayerEntity clicker) {
                    if (slotIndex == 2 && button == 0 && actionType == SlotActionType.PICKUP
                            && clicker instanceof ServerPlayerEntity serverPlayer) {
                        ItemStack result = getSlot(2).getStack();
                        if (result.isEmpty()) {
                            serverPlayer.sendMessage(Text.literal("§cHãy nhập nội dung trước khi xác nhận."));
                            return;
                        }
                        String value = result.getName().getString();
                        if (value.equals(hint)) {
                            serverPlayer.sendMessage(Text.literal("§cHãy thay dòng gợi ý bằng nội dung cần nhập."));
                            return;
                        }
                        serverPlayer.closeHandledScreen();
                        onSubmit.accept(value);
                        return;
                    }
                    if (slotIndex == 0 || slotIndex == 1 || slotIndex == 2) return;
                    super.onSlotClick(slotIndex, button, actionType, clicker);
                }
            }, Text.literal(title)));
        player.sendMessage(Text.literal("§eNhập nội dung vào ô trên cùng, sau đó bấm vào vật phẩm kết quả để xác nhận."));
    }

    private static java.math.BigInteger parseOrderMoney(String raw) {
        if (raw == null) return null;
        String value = raw.trim().toUpperCase(java.util.Locale.ROOT).replace(",", "").replace(" ", "");
        java.math.BigDecimal multiplier = java.math.BigDecimal.ONE;
        if (value.endsWith("K")) { multiplier = java.math.BigDecimal.valueOf(1_000); value = value.substring(0, value.length() - 1); }
        else if (value.endsWith("M")) { multiplier = java.math.BigDecimal.valueOf(1_000_000); value = value.substring(0, value.length() - 1); }
        else if (value.endsWith("B")) { multiplier = java.math.BigDecimal.valueOf(1_000_000_000); value = value.substring(0, value.length() - 1); }
        else if (value.endsWith("T")) { multiplier = java.math.BigDecimal.valueOf(1_000_000_000_000L); value = value.substring(0, value.length() - 1); }
        try {
            java.math.BigInteger amount = new java.math.BigDecimal(value).multiply(multiplier)
                .setScale(0, java.math.RoundingMode.DOWN).toBigIntegerExact();
            return amount.signum() > 0 ? amount : null;
        } catch (NumberFormatException | ArithmeticException ex) { return null; }
    }

    private static void openOrderCreateMenu(ServerPlayerEntity player, String itemId, int quantity, java.math.BigInteger unitPrice) {
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        Item selected = Items.BARRIER;
        if (itemId != null) {
            Identifier id = Identifier.tryParse(itemId);
            if (id != null) selected = Registries.ITEM.get(id);
        }
        icons.set(10, menuIcon(Items.RED_STAINED_GLASS_PANE, "§cHỦY TẠO ĐƠN"));
        icons.set(12, menuIcon(selected, itemId == null ? "§7Chưa chọn vật phẩm - nhấn để tìm" : "§eVật phẩm: " + itemId));
        icons.set(13, menuIcon(Items.CHEST, "§eNhập số lượng: §f" + quantity));
        icons.set(14, menuIcon(Items.EMERALD, "§aNhập giá mỗi block/món: §f" + format(unitPrice)));
        openMenu(player, "§6ĐƠN HÀNG -> TẠO ĐƠN MỚI", 3, icons, slot -> {
            if (slot == 10) openOrderMenu(player);
            else if (slot == 12) openOrderItemPicker(player, "", 0);
            else if (slot == 13) openOrderTextInput(player, "ORDER - SỐ LƯỢNG", "Nhập số lượng", value -> {
                try {
                    int entered = Integer.parseInt(value.trim());
                    if (entered < 1 || entered > 2304) throw new NumberFormatException();
                    openOrderCreateMenu(player, itemId, entered, unitPrice);
                } catch (NumberFormatException ex) {
                    player.sendMessage(Text.literal("§cSố lượng phải từ 1 đến 2304."));
                    openOrderCreateMenu(player, itemId, quantity, unitPrice);
                }
            });
            else if (slot == 14) openOrderTextInput(player, "ORDER - GIÁ MỖI BLOCK/MÓN", "Nhập giá, ví dụ 3K", value -> {
                java.math.BigInteger entered = parseOrderMoney(value);
                if (entered == null) {
                    player.sendMessage(Text.literal("§cGiá không hợp lệ. Ví dụ: 3000, 3K, 1.5M."));
                    openOrderCreateMenu(player, itemId, quantity, unitPrice);
                } else if (itemId == null) {
                    player.sendMessage(Text.literal("§cHãy chọn vật phẩm trước."));
                    openOrderCreateMenu(player, null, quantity, entered);
                } else {
                    createBuyOrder(player, itemId, quantity, entered);
                    openOrderMenu(player);
                }
            });
        });
    }

    private static void openOrderItemPicker(ServerPlayerEntity player, String query, int page) {
        String search = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        List<Identifier> matches = Registries.ITEM.getIds().stream()
            .filter(id -> {
                Item item = Registries.ITEM.get(id);
                if (item == Items.AIR) return false;
                if (search.isEmpty()) return true;
                String itemId = id.toString().toLowerCase(java.util.Locale.ROOT);
                String itemName = item.getName().getString().toLowerCase(java.util.Locale.ROOT);
                return itemId.contains(search) || itemName.contains(search);
            })
            .sorted(java.util.Comparator.comparing(Identifier::toString))
            .toList();
        int pageSize = 45;
        int maxPage = Math.max(0, (matches.size() - 1) / pageSize);
        int currentPage = Math.max(0, Math.min(page, maxPage));
        int from = currentPage * pageSize;
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(54, ItemStack.EMPTY));
        for (int i = from; i < Math.min(matches.size(), from + pageSize); i++) {
            Identifier itemId = matches.get(i);
            Item item = Registries.ITEM.get(itemId);
            icons.set(i - from, menuIcon(item, "§e" + item.getName().getString() + " §8| §7" + itemId));
        }
        icons.set(45, menuIcon(Items.COMPASS, "§e[TÌM KIẾM] §fNhập tên hoặc ID vật phẩm"));
        icons.set(47, menuIcon(Items.ARROW, "§7[TRANG TRƯỚC]"));
        icons.set(49, menuIcon(Items.PAPER, "§bTrang §f" + (currentPage + 1) + "/" + (maxPage + 1) + " §8| §f" + matches.size() + " vật phẩm"));
        icons.set(51, menuIcon(Items.ARROW, "§a[TRANG SAU]"));
        icons.set(53, menuIcon(Items.BARRIER, "§c[QUAY LẠI ORDER]"));
        String title = search.isEmpty() ? "§6ORDER §8- §fCHỌN VẬT PHẨM" : "§6ORDER §8- §fTÌM: " + (search.length() > 12 ? search.substring(0, 12) : search);
        openMenu(player, title, 6, icons, slot -> {
            if (slot < pageSize && from + slot < matches.size()) {
                Identifier selectedId = matches.get(from + slot);
                openOrderCreateMenu(player, selectedId.toString(), 1, java.math.BigInteger.valueOf(1_000));
            } else if (slot == 45) {
                openOrderTextInput(player, "ORDER - TÌM VẬT PHẨM", "Nhập tên hoặc ID", value ->
                    openOrderItemPicker(player, value, 0));
            } else if (slot == 47 && currentPage > 0) {
                openOrderItemPicker(player, search, currentPage - 1);
            } else if (slot == 51 && currentPage < maxPage) {
                openOrderItemPicker(player, search, currentPage + 1);
            } else if (slot == 53) {
                openOrderCreateMenu(player, null, 1, java.math.BigInteger.valueOf(1_000));
            }
        });
    }

    private static void openOrderDraftMenu(ServerPlayerEntity player, String itemId, int quantity, java.math.BigInteger unitPrice) {
        int amount = Math.max(1, Math.min(2304, quantity));
        java.math.BigInteger price = unitPrice.max(java.math.BigInteger.ONE);
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        Identifier id = Identifier.tryParse(itemId);
        Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
        icons.set(4, menuIcon(item, "§e" + itemId + " §8| §fSố lượng: " + amount));
        icons.set(10, menuIcon(Items.RED_STAINED_GLASS_PANE, "§c-1 món"));
        icons.set(11, menuIcon(Items.REDSTONE, "§c-16 món"));
        icons.set(12, menuIcon(Items.WRITABLE_BOOK, "§b[Nhập số lượng] §fHiện tại: " + amount));
        icons.set(13, menuIcon(Items.PAPER, "§eGiá/món: §a" + format(price) + ""));
        icons.set(14, menuIcon(Items.GOLD_INGOT, "§b[Nhập giá] §fVí dụ: 3K / 1500"));
        icons.set(15, menuIcon(Items.EMERALD, "§a+16 món"));
        icons.set(16, menuIcon(Items.LIME_STAINED_GLASS_PANE, "§a+1 món"));
        icons.set(19, menuIcon(Items.RED_DYE, "§cGiảm 1K"));
        icons.set(20, menuIcon(Items.REDSTONE_BLOCK, "§cGiảm 10K"));
        icons.set(24, menuIcon(Items.EMERALD_BLOCK, "§aTăng 10K"));
        icons.set(25, menuIcon(Items.LIME_DYE, "§aTăng 1K"));
        icons.set(21, menuIcon(Items.GOLD_INGOT, "§eTỔNG KÝ QUỸ: §a" + format(price.multiply(java.math.BigInteger.valueOf(amount))) + ""));
        icons.set(22, menuIcon(Items.LIME_CONCRETE, "§aTẠO ĐƠN - KÝ QUỸ " + format(price.multiply(java.math.BigInteger.valueOf(amount))) + ""));
        icons.set(18, menuIcon(Items.BARRIER, "§cHỦY"));
        openMenu(player, "§6ORDER §8- §fTHIẾT LẬP ĐƠN", 3, icons, slot -> {
            int nextAmount = switch (slot) {
                case 10 -> amount - 1;
                case 11 -> amount - 16;
                case 15 -> amount + 16;
                case 16 -> amount + 1;
                default -> amount;
            };
            java.math.BigInteger nextPrice = switch (slot) {
                case 19 -> price.subtract(java.math.BigInteger.valueOf(1_000));
                case 20 -> price.subtract(java.math.BigInteger.valueOf(10_000));
                case 24 -> price.add(java.math.BigInteger.valueOf(10_000));
                case 25 -> price.add(java.math.BigInteger.valueOf(1_000));
                default -> price;
            };
            if (slot == 18) openOrderMenu(player);
            else if (slot == 12) openOrderTextInput(player, "ORDER - SỐ LƯỢNG", "Nhập số lượng", value -> {
                try {
                    int entered = Integer.parseInt(value.trim());
                    if (entered < 1 || entered > 2304) throw new NumberFormatException();
                    openOrderDraftMenu(player, itemId, entered, price);
                } catch (NumberFormatException ex) {
                    player.sendMessage(Text.literal("§cSố lượng phải từ 1 đến 2304."));
                    openOrderDraftMenu(player, itemId, amount, price);
                }
            });
            else if (slot == 14) openOrderTextInput(player, "ORDER - GIÁ MỖI MÓN", "Nhập giá, ví dụ 3K", value -> {
                java.math.BigInteger entered = parseOrderMoney(value);
                if (entered == null) {
                    player.sendMessage(Text.literal("§cGiá không hợp lệ. Ví dụ: 3000, 3K, 1.5M."));
                    openOrderDraftMenu(player, itemId, amount, price);
                } else openOrderDraftMenu(player, itemId, amount, entered);
            });
            else if (slot == 22) createBuyOrder(player, itemId, amount, price);
            else if (slot == 10 || slot == 11 || slot == 15 || slot == 16 || slot == 19 || slot == 20 || slot == 24 || slot == 25)
                openOrderDraftMenu(player, itemId, nextAmount, nextPrice);
        });
    }

    private static void openOrderCancelConfirm(ServerPlayerEntity player, BuyOrder order) {
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        java.math.BigInteger refund = order.unitPrice.multiply(java.math.BigInteger.valueOf(order.remaining));
        icons.set(2, menuIcon(Items.PAPER, "§eHoàn lại: §a" + format(refund) + ""));
        icons.set(3, menuIcon(Items.LIME_CONCRETE, "§aXÁC NHẬN HỦY"));
        icons.set(5, menuIcon(Items.RED_CONCRETE, "§cKHÔNG"));
        openMenu(player, "§c§lXÁC NHẬN HỦY ĐƠN", 1, icons, slot -> {
            if (slot == 3) runPlayerCommand(player, "order cancel " + order.id);
            else openMyOrdersMenu(player);
        });
    }

    private static void openOrderFulfillConfirm(ServerPlayerEntity player, BuyOrder order) {
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        icons.set(2, menuIcon(Items.PAPER, "§eCầm " + order.itemId + " trên tay để giao"));
        icons.set(3, menuIcon(Items.LIME_CONCRETE, "§aXÁC NHẬN GIAO HÀNG"));
        icons.set(5, menuIcon(Items.RED_CONCRETE, "§cKHÔNG"));
        openMenu(player, "§6§lXÁC NHẬN KHỚP ĐƠN", 1, icons, slot -> {
            if (slot == 3) runPlayerCommand(player, "order fulfill " + order.id);
            else openOrderMenu(player);
        });
    }

    private static void beginHomeTeleport(ServerPlayerEntity player, double[] destination, int home) {
        HOME_TELEPORTS.put(player.getUuid(), new PendingHomeTeleport(destination, player));
        player.sendMessage(Text.literal("§eĐang dịch chuyển về nhà " + home + " trong 5 giây. Đừng di chuyển!"));
    }

    private static boolean isKingModeCageStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && !cageTypeFromStack(stack).isEmpty();
    }

    private static void openSellMenu(ServerPlayerEntity player) {
        List<Integer> inventorySlots = new ArrayList<>();
        List<ItemStack> icons = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().size() && icons.size() < 45; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isEmpty() || isKingModeCageStack(stack)) continue;
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            java.math.BigInteger unitPrice = getSellUnitPrice(stack);
            if (unitPrice == null || unitPrice.signum() <= 0) continue;
            inventorySlots.add(slot);
            ItemStack icon = stack.copy();
            icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§aBán " + stack.getCount() + "x " + itemId
                + " §8| §e" + format(unitPrice.multiply(java.math.BigInteger.valueOf(stack.getCount())))));
            icons.add(icon);
        }
        icons.set(49, menuIcon(Items.HOPPER, "§a§lBÁN TẤT CẢ VẬT PHẨM §8- §eToàn bộ đồ có giá trong túi"));
        if (inventorySlots.isEmpty()) player.sendMessage(Text.literal("§eKhông có vật phẩm nào có thể bán."));
        openMenu(player, "§6§lKINGMODE §8- §fSELL", 6, icons, slot -> {
            if (slot == 49) {
                sellAllPlayerInventory(player);
                openSellMenu(player);
                return;
            }
            if (slot < 0 || slot >= inventorySlots.size()) return;
            ItemStack held = player.getInventory().getStack(inventorySlots.get(slot));
            if (held.isEmpty()) { player.sendMessage(Text.literal("§cVật phẩm không còn trong túi đồ.")); return; }
            String itemId = Registries.ITEM.getId(held.getItem()).toString();
            java.math.BigInteger unitPrice = getSellUnitPrice(held);
            if (unitPrice == null || unitPrice.signum() <= 0) return;
            int count = held.getCount();
            java.math.BigInteger total = unitPrice.multiply(java.math.BigInteger.valueOf(count));
            Account a = account(player);
            held.decrement(count);
            a.money = a.money.add(total);
            if (!save()) {
                a.money = a.money.subtract(total);
                Item rollback = Registries.ITEM.get(Identifier.tryParse(itemId));
                if (rollback != Items.AIR) player.getInventory().insertStack(new ItemStack(rollback, count));
                player.sendMessage(Text.literal("§cKhông lưu được giao dịch; đã hoàn tác."));
                return;
            }
            player.sendMessage(Text.literal("§aĐã bán " + count + "x " + itemId + ", nhận " + format(total) + "."));
            openSellMenu(player);
        });
    }


    private static void sellAllPlayerInventory(ServerPlayerEntity player) {
        var inventory = player.getInventory();
        Map<Integer, ItemStack> originals = new LinkedHashMap<>();
        java.math.BigInteger total = java.math.BigInteger.ZERO;
        int soldStacks = 0;
        int soldItems = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || isKingModeCageStack(stack)) continue;
            java.math.BigInteger unitPrice = getSellUnitPrice(stack);
            if (unitPrice == null || unitPrice.signum() <= 0) continue;

            int count = stack.getCount();
            originals.put(slot, stack.copy());
            total = total.add(unitPrice.multiply(java.math.BigInteger.valueOf(count)));
            soldStacks++;
            soldItems += count;
        }

        if (originals.isEmpty()) {
            player.sendMessage(Text.literal("§eKhông có vật phẩm nào có thể bán."));
            return;
        }

        for (Integer slot : originals.keySet()) inventory.setStack(slot, ItemStack.EMPTY);
        Account a = account(player);
        a.money = a.money.add(total);
        if (!save()) {
            a.money = a.money.subtract(total);
            for (Map.Entry<Integer, ItemStack> entry : originals.entrySet()) {
                inventory.setStack(entry.getKey(), entry.getValue());
            }
            player.sendMessage(Text.literal("§cKhông lưu được giao dịch; đã hoàn tác."));
            return;
        }

        player.sendMessage(Text.literal("§aĐã bán tất cả: " + soldItems + " vật phẩm (" + soldStacks
            + " stack), nhận §e" + format(total) + "§a. Lồng spawn được giữ nguyên."));
    }

    private static void createBuyOrder(ServerPlayerEntity player, String rawItemId, int quantity, java.math.BigInteger unitPrice) {
        Identifier identifier = Identifier.tryParse(rawItemId);
        Item item = identifier == null ? Items.AIR : Registries.ITEM.get(identifier);
        if (item == Items.AIR || quantity < 1 || quantity > 2304 || unitPrice == null || unitPrice.signum() <= 0) {
            player.sendMessage(Text.literal("§cVật phẩm, số lượng hoặc giá không hợp lệ."));
            return;
        }
        java.math.BigInteger total = unitPrice.multiply(java.math.BigInteger.valueOf(quantity));
        Account a = account(player);
        if (a.money.compareTo(total) < 0) {
            player.sendMessage(Text.literal("§cKhông đủ tiền ký quỹ. Cần " + format(total) + ", số dư của bạn: " + format(a.money) + "."));
            openOrderDraftMenu(player, Registries.ITEM.getId(item).toString(), quantity, unitPrice);
            return;
        }
        long ownOrders = BUY_ORDERS.stream().filter(o -> o.buyerUuid.equals(player.getUuidAsString())).count();
        if (ownOrders >= getOrderLimit(a)) {
            player.sendMessage(Text.literal("§cBạn chỉ được tạo tối đa 16 đơn ORDER đang hoạt động."));
            return;
        }
        BuyOrder order = new BuyOrder(UUID.randomUUID().toString(), Registries.ITEM.getId(item).toString(),
            quantity, unitPrice, player.getUuidAsString(), player.getName().getString());
        a.money = a.money.subtract(total);
        BUY_ORDERS.add(order);
        if (!saveMarket() || !save()) {
            BUY_ORDERS.remove(order);
            a.money = a.money.add(total);
            save(); saveMarket();
            player.sendMessage(Text.literal("§cKhông lưu được đơn; tiền đã được hoàn lại."));
            return;
        }
        player.sendMessage(Text.literal("§aĐã tạo đơn mua " + quantity + "x " + order.itemId
            + ". Giá/món: " + format(unitPrice) + ". Tổng ký quỹ: " + format(total) + "."));
        openOrderMenu(player);
    }

    private static void dropAllNonCageItems(ServerPlayerEntity player) {
        int droppedStacks = 0;
        int droppedItems = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isEmpty() || isKingModeCageStack(stack)) continue;
            ItemStack dropped = stack.copy();
            int count = dropped.getCount();
            stack.setCount(0);
            player.dropItem(dropped, false);
            droppedStacks++;
            droppedItems += count;
        }
        player.getInventory().markDirty();
        player.sendMessage(Text.literal(droppedItems == 0
            ? "§eKhông có vật phẩm nào để vứt. Lồng spawn vẫn được giữ nguyên."
            : "§aĐã vứt " + droppedItems + " vật phẩm (" + droppedStacks + " stack). Lồng spawn được giữ nguyên."));
    }

    private static void dropAllCageContents(ServerPlayerEntity player, World world, BlockPos pos, CageRecord record) {
        if (record.contents == null || record.contents.isEmpty()) {
            player.sendMessage(Text.literal("§eLồng spawn hiện không có vật phẩm để vứt."));
            return;
        }
        int totalItems = 0;
        for (Map.Entry<String, Integer> entry : new ArrayList<>(record.contents.entrySet())) {
            if (entry.getValue() == null || entry.getValue() <= 0) continue;
            Identifier id = Identifier.tryParse(entry.getKey());
            Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
            if (item == Items.AIR) continue;
            int remaining = entry.getValue();
            while (remaining > 0) {
                int amount = Math.min(item.getMaxCount(), remaining);
                world.spawnEntity(new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(item, amount)));
                totalItems += amount;
                remaining -= amount;
            }
            record.contents.remove(entry.getKey());
        }
        saveCages();
        player.sendMessage(Text.literal("§aĐã vứt " + totalItems + " vật phẩm từ kho lồng spawn. Túi đồ và lồng spawn được giữ nguyên."));
    }

    private static void sellAllCageContents(ServerPlayerEntity player, CageRecord record) {
        if (record.contents == null || record.contents.isEmpty()) {
            player.sendMessage(Text.literal("§eLồng spawn hiện không có vật phẩm để bán."));
            return;
        }
        java.math.BigInteger total = java.math.BigInteger.ZERO;
        int soldItems = 0;
        for (Map.Entry<String, Integer> entry : record.contents.entrySet()) {
            if (entry.getValue() == null || entry.getValue() <= 0) continue;
            Identifier id = Identifier.tryParse(entry.getKey());
            Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
            if (item == Items.AIR) continue;
            java.math.BigInteger unit = getSellUnitPrice(new ItemStack(item));
            if (unit == null || unit.signum() <= 0) continue;
            total = total.add(unit.multiply(java.math.BigInteger.valueOf(entry.getValue())));
            soldItems += entry.getValue();
        }
        if (soldItems == 0) {
            player.sendMessage(Text.literal("§eKho lồng không có vật phẩm hợp lệ để bán."));
            return;
        }
        Account a = account(player);
        a.money = a.money.add(total);
        if (!save()) {
            a.money = a.money.subtract(total);
            player.sendMessage(Text.literal("§cKhông lưu được giao dịch; vật phẩm trong lồng vẫn được giữ."));
            return;
        }
        record.contents.clear();
        saveCages();
        player.sendMessage(Text.literal("§aĐã bán " + soldItems + " vật phẩm trong kho lồng spawn, nhận " + format(total) + ". Túi đồ và lồng spawn không bị ảnh hưởng."));
    }

    private static void openTeamMenu(ServerPlayerEntity player) {
        String team = account(player).team;
        if (team == null || team.equals("None")) {
            player.sendMessage(Text.literal("§eBạn chưa ở trong team. Dùng /team create <tên> để tạo team."));
            return;
        }
        List<ItemStack> icons = new ArrayList<>();
        for (ServerPlayerEntity member : server.getPlayerManager().getPlayerList()) {
            if (team.equalsIgnoreCase(account(member).team)) {
                icons.add(menuIcon(Items.PLAYER_HEAD, "§e" + member.getName().getString() + " §8- §aĐang trực tuyến"));
            }
        }
        if (icons.isEmpty()) icons.add(menuIcon(Items.BARRIER, "§cKhông có thành viên trực tuyến"));
        openMenu(player, "§6§lTEAM §8- §f" + team, 6, icons, slot -> {});
    }

    private static void openHomeMenu(ServerPlayerEntity player) {
        Account data = account(player);
        List<ItemStack> icons = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            boolean unlocked = i <= getHomeLimit(data);
            boolean saved = data.homes.containsKey("home" + i);
            icons.add(menuIcon(!unlocked ? Items.GRAY_BED : saved ? Items.YELLOW_BED : Items.RED_BED,
                (!unlocked ? "§8Khóa " : saved ? "§eNhà " : "§cÔ trống ") + i));
        }
        openMenu(player, "§6§lKINGMODE §8- §fHOME", 2, icons, slot -> {
            int home = slot + 1;
            double[] pos = account(player).homes.get("home" + home);
            if (pos == null) {
                player.sendMessage(Text.literal("§cÔ nhà số " + home + " chưa được lưu."));
                return;
            }
            player.closeHandledScreen();
            beginHomeTeleport(player, pos, home);
        });
    }

    private static String formatPlaytime(long seconds) {
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        return hours + "h " + minutes + "m";
    }

    private static String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) { throw new IllegalStateException("Password hashing unavailable", e); }
    }

    private static boolean verifyPassword(String password, String stored) {
        try {
            String[] parts = stored.split(":", 2);
            if (parts.length != 2) return false;
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return java.security.MessageDigest.isEqual(expected, actual);
        } catch (Exception e) { return false; }
    }

    private static void openPasswordSetup(ServerPlayerEntity player) {
        openOrderTextInput(player, "KINGMODE - TẠO MẬT KHẨU", "Nhập mật khẩu mới", password -> {
            if (password.length() < 6 || password.length() > 64 || password.contains(" ")) {
                player.sendMessage(Text.literal("§cMật khẩu cần 6-64 ký tự và không chứa dấu cách."));
                openPasswordSetup(player);
                return;
            }
            openOrderTextInput(player, "KINGMODE - XÁC NHẬN MẬT KHẨU", "Nhập lại mật khẩu", confirm -> {
                if (!password.equals(confirm)) {
                    player.sendMessage(Text.literal("§cMật khẩu xác nhận không khớp. Hãy tạo lại."));
                    openPasswordSetup(player);
                    return;
                }
                Account data = account(player);
                data.passwordHash = hashPassword(password);
                if (!save()) {
                    data.passwordHash = "";
                    player.sendMessage(Text.literal("§cKhông lưu được mật khẩu. Vui lòng thử lại."));
                    openPasswordSetup(player);
                    return;
                }
                completeAuthentication(player);
                player.sendMessage(Text.literal("§aĐã tạo mật khẩu và đăng nhập thành công!"));
            });
        });
    }

    private static void openPasswordLogin(ServerPlayerEntity player) {
        openOrderTextInput(player, "KINGMODE - ĐĂNG NHẬP", "Nhập mật khẩu", password -> {
            if (!verifyPassword(password, account(player).passwordHash)) {
                player.sendMessage(Text.literal("§cMật khẩu không đúng. Hãy thử lại."));
                openPasswordLogin(player);
                return;
            }
            completeAuthentication(player);
            player.sendMessage(Text.literal("§aĐăng nhập thành công. Chúc bạn chơi vui!"));
        });
    }


    private static double[] loginAreaPosition(ServerWorld world) {
        int x = 256, y = 200, z = 256;
        for (int dx = 0; dx < 9; dx++) for (int dz = 0; dz < 9; dz++) {
            world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.BEDROCK.getDefaultState());
            world.setBlockState(new BlockPos(x + dx, y + 5, z + dz), Blocks.BEDROCK.getDefaultState());
        }
        for (int dy = 0; dy < 5; dy++) for (int dx = 0; dx < 9; dx++) {
            world.setBlockState(new BlockPos(x + dx, y + dy, z), Blocks.GLASS.getDefaultState());
            world.setBlockState(new BlockPos(x + dx, y + dy, z + 8), Blocks.GLASS.getDefaultState());
        }
        for (int dy = 0; dy < 5; dy++) for (int dz = 0; dz < 9; dz++) {
            world.setBlockState(new BlockPos(x, y + dy, z + dz), Blocks.GLASS.getDefaultState());
            world.setBlockState(new BlockPos(x + 8, y + dy, z + dz), Blocks.GLASS.getDefaultState());
        }
        for (int dx = 1; dx < 8; dx++) for (int dy = 0; dy < 5; dy++) for (int dz = 1; dz < 8; dz++)
            world.setBlockState(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.getDefaultState());
        return new double[] {x + 4.5, y, z + 4.5, 0.0, 0.0};
    }

    private static void teleportToSmp(ServerPlayerEntity player) {
        Account data = account(player);
        ServerWorld destination = server.getOverworld();
        if (data.lastSmpDimension != null && !data.lastSmpDimension.isBlank()) {
            Identifier id = Identifier.tryParse(data.lastSmpDimension);
            if (id != null) {
                ServerWorld savedWorld = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
                if (savedWorld != null) destination = savedWorld;
            }
        }
        double[] pos = data.lastSmpPosition;
        if (pos == null || pos.length < 5) {
            int x = CAGE_RANDOM.nextInt(20_001) - 10_000;
            int z = CAGE_RANDOM.nextInt(20_001) - 10_000;
            int y = destination.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) + 1;
            pos = new double[]{x + 0.5, y, z + 0.5, player.getYaw(), player.getPitch()};
            data.lastSmpPosition = pos;
            data.lastSmpDimension = destination.getRegistryKey().getValue().toString();
            save();
        }
        player.teleport(destination, pos[0], pos[1], pos[2], java.util.Set.of(), (float) pos[3], (float) pos[4], false);
        player.changeGameMode(GameMode.SURVIVAL);
        updatePlayerScoreboard(player);
        player.sendMessage(Text.literal("§aĐã vào thế giới SMP."));
    }

    private static void buildLobby(ServerWorld world) {
        // Sảnh Giáng Sinh hoàng gia: quảng trường rộng, lâu đài, bốn nhà tiện nghi,
        // khu chợ, cây thông trung tâm và lối đi có đèn. Tất cả nằm trong vùng bảo vệ.
        final int cx = LOBBY_CENTER_X, cz = LOBBY_CENTER_Z, y = LOBBY_CENTER_Y;
        // Dọn vùng xây dựng cũ và tạo quảng trường lát đá rộng.
        for (int dx = -34; dx <= 34; dx++) for (int dz = -34; dz <= 34; dz++) {
            if (dx * dx + dz * dz > 34 * 34) continue;
            for (int yy = y; yy <= y + 24; yy++)
                world.setBlockState(new BlockPos(cx + dx, yy, cz + dz), Blocks.AIR.getDefaultState());
            Block floor = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2)
                    ? Blocks.POLISHED_ANDESITE : ((dx + dz) % 8 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
            world.setBlockState(new BlockPos(cx + dx, y - 1, cz + dz), floor.getDefaultState());
            if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1)
                world.setBlockState(new BlockPos(cx + dx, y, cz + dz), Blocks.SNOW_BLOCK.getDefaultState());
        }
        // Viền quảng trường và các cột đèn Noel.
        for (int dx = -33; dx <= 33; dx++) for (int dz = -33; dz <= 33; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= 32 && d <= 33) {
                world.setBlockState(new BlockPos(cx + dx, y - 1, cz + dz), Blocks.POLISHED_DIORITE.getDefaultState());
                if ((dx + dz) % 5 == 0) {
                    lobbyBox(world, cx + dx - 1, y, cz + dz - 1, cx + dx + 1, y + 5, cz + dz + 1, Blocks.SPRUCE_PLANKS);
                    world.setBlockState(new BlockPos(cx + dx, y + 6, cz + dz), Blocks.LANTERN.getDefaultState());
                    world.setBlockState(new BlockPos(cx + dx, y + 4, cz + dz), Blocks.RED_WOOL.getDefaultState());
                }
            }
        }
        // Cây thông Noel khổng lồ ở trung tâm quảng trường.
        lobbyBox(world, cx - 1, y, cz - 1, cx + 1, y + 19, cz + 1, Blocks.SPRUCE_LOG);
        for (int layer = 0; layer < 8; layer++) {
            int yy = y + 4 + layer * 2, radius = 8 - layer;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > radius + 3) continue;
                world.setBlockState(new BlockPos(cx + dx, yy, cz + dz), Blocks.SPRUCE_LEAVES.getDefaultState());
                if (Math.abs(dx) + Math.abs(dz) <= radius - 2)
                    world.setBlockState(new BlockPos(cx + dx, yy + 1, cz + dz), Blocks.SPRUCE_LEAVES.getDefaultState());
            }
            int ornament = Math.max(2, radius - 2);
            world.setBlockState(new BlockPos(cx + ornament, yy, cz), Blocks.RED_WOOL.getDefaultState());
            world.setBlockState(new BlockPos(cx - ornament, yy, cz), Blocks.YELLOW_WOOL.getDefaultState());
            world.setBlockState(new BlockPos(cx, yy, cz + ornament), Blocks.BLUE_WOOL.getDefaultState());
            world.setBlockState(new BlockPos(cx, yy, cz - ornament), Blocks.WHITE_WOOL.getDefaultState());
        }
        world.setBlockState(new BlockPos(cx, y + 21, cz), Blocks.GOLD_BLOCK.getDefaultState());
        world.setBlockState(new BlockPos(cx, y + 20, cz), Blocks.GLOWSTONE.getDefaultState());
        // Bệ quà tặng và vòng ghế quanh cây thông.
        lobbyBox(world, cx - 10, y, cz - 10, cx + 10, y, cz + 10, Blocks.SPRUCE_PLANKS);
        for (int a = 0; a < 16; a++) {
            double angle = Math.PI * 2 * a / 16.0;
            int px = cx + (int)Math.round(Math.cos(angle) * 12);
            int pz = cz + (int)Math.round(Math.sin(angle) * 12);
            world.setBlockState(new BlockPos(px, y, pz), Blocks.SPRUCE_STAIRS.getDefaultState());
            world.setBlockState(new BlockPos(px, y + 1, pz), (a % 2 == 0 ? Blocks.RED_CARPET : Blocks.GREEN_CARPET).getDefaultState());
        }
        // Lâu đài / đại sảnh ở phía bắc, hai tầng, mái đỏ và cửa kính lớn.
        lobbyBox(world, cx - 13, y, cz - 29, cx + 13, y + 1, cz - 13, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, cx - 13, y + 2, cz - 29, cx + 13, y + 11, cz - 28, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, cx - 13, y + 2, cz - 14, cx + 13, y + 11, cz - 13, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, cx - 13, y + 2, cz - 27, cx - 12, y + 11, cz - 15, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, cx + 12, y + 2, cz - 27, cx + 13, y + 11, cz - 15, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, cx - 11, y + 12, cz - 30, cx + 11, y + 12, cz - 12, Blocks.RED_WOOL);
        lobbyBox(world, cx - 8, y + 13, cz - 28, cx + 8, y + 13, cz - 14, Blocks.RED_WOOL);
        lobbyBox(world, cx - 5, y + 14, cz - 25, cx + 5, y + 14, cz - 17, Blocks.RED_WOOL);
        lobbyBox(world, cx - 3, y + 2, cz - 29, cx + 3, y + 8, cz - 29, Blocks.GLASS);
        lobbyBox(world, cx - 2, y + 2, cz - 28, cx + 2, y + 7, cz - 27, Blocks.AIR);
        world.setBlockState(new BlockPos(cx, y + 2, cz - 29), Blocks.SPRUCE_DOOR.getDefaultState());
        // Nội thất đại sảnh: thảm, bàn tiệc, ghế, giá sách, lò sưởi và quà.
        lobbyBox(world, cx - 10, y + 2, cz - 26, cx + 10, y + 2, cz - 16, Blocks.RED_CARPET);
        lobbyBox(world, cx - 2, y + 2, cz - 23, cx + 2, y + 3, cz - 19, Blocks.SPRUCE_PLANKS);
        for (int x = -8; x <= 8; x += 4) {
            world.setBlockState(new BlockPos(cx + x, y + 2, cz - 24), Blocks.SPRUCE_STAIRS.getDefaultState());
            world.setBlockState(new BlockPos(cx + x, y + 2, cz - 18), Blocks.SPRUCE_STAIRS.getDefaultState());
        }
        lobbyBox(world, cx - 11, y + 2, cz - 27, cx - 10, y + 5, cz - 26, Blocks.BOOKSHELF);
        lobbyBox(world, cx + 10, y + 2, cz - 27, cx + 11, y + 5, cz - 26, Blocks.BOOKSHELF);
        world.setBlockState(new BlockPos(cx - 7, y + 2, cz - 27), Blocks.CHEST.getDefaultState());
        world.setBlockState(new BlockPos(cx + 7, y + 2, cz - 27), Blocks.CRAFTING_TABLE.getDefaultState());
        world.setBlockState(new BlockPos(cx, y + 2, cz - 26), Blocks.CAMPFIRE.getDefaultState());
        // Bốn căn nhà gỗ lớn có phòng ngủ, bếp, bàn ăn, tủ sách và kho đồ.
        lobbyHouse(world, cx - 29, cz + 8, y);
        lobbyHouse(world, cx + 17, cz + 8, y);
        lobbyHouse(world, cx - 29, cz - 10, y);
        lobbyHouse(world, cx + 17, cz - 10, y);
        // Khu chợ Giáng Sinh hai bên lối vào phía nam.
        lobbyStall(world, cx - 13, cz + 25, y, Blocks.RED_WOOL);
        lobbyStall(world, cx + 7, cz + 25, y, Blocks.GREEN_WOOL);
        lobbyStall(world, cx - 3, cz + 28, y, Blocks.WHITE_WOOL);
        // Đèn lối đi, vòng hoa và quà trang trí.
        for (int z = -11; z <= 24; z += 5) {
            for (int side : new int[]{-6, 6}) {
                world.setBlockState(new BlockPos(cx + side, y, cz + z), Blocks.SPRUCE_FENCE.getDefaultState());
                world.setBlockState(new BlockPos(cx + side, y + 3, cz + z), Blocks.LANTERN.getDefaultState());
                world.setBlockState(new BlockPos(cx + side, y + 2, cz + z), Blocks.SPRUCE_LEAVES.getDefaultState());
            }
        }
        for (int i = 0; i < 12; i++) {
            int px = cx - 15 + (i % 6) * 6, pz = cz + 15 + (i / 6) * 5;
            world.setBlockState(new BlockPos(px, y, pz), Blocks.RED_WOOL.getDefaultState());
            world.setBlockState(new BlockPos(px, y + 1, pz), Blocks.YELLOW_WOOL.getDefaultState());
        }
        // Recreate the SMP villager on the plaza floor (not above the lobby).
        Box npcArea = new Box(cx - 40, y - 12, cz - 40, cx + 40, y + 35, cz + 40);
        for (VillagerEntity oldNpc : world.getEntitiesByClass(VillagerEntity.class, npcArea,
                v -> v.getCustomName() != null && v.getCustomName().getString().contains("NPC SMP"))) {
            oldNpc.discard();
        }
        VillagerEntity smpNpc = EntityType.VILLAGER.create(world, SpawnReason.COMMAND);
        if (smpNpc != null) {
            smpNpc.refreshPositionAndAngles(cx + 4.5, y, cz + 18.5, 180.0F, 0.0F);
            smpNpc.setCustomName(Text.literal("§a§lNPC SMP §e(click để vào)"));
            smpNpc.setCustomNameVisible(true);
            smpNpc.setAiDisabled(true);
            smpNpc.setInvulnerable(true);
            smpNpc.setSilent(true);
            smpNpc.setPersistent();
            world.spawnEntity(smpNpc);
        }
    }

    private static void lobbyBox(ServerWorld world, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    world.setBlockState(new BlockPos(x, y, z), block.getDefaultState());
    }

    private static void lobbyHouse(ServerWorld world, int x, int z, int y) {
        lobbyBox(world, x, y, z, x + 12, y, z + 10, Blocks.SPRUCE_PLANKS);
        // Tường ngoài và vách ngăn tạo phòng khách, phòng ngủ và bếp.
        lobbyBox(world, x, y + 1, z, x + 12, y + 6, z, Blocks.SPRUCE_LOG);
        lobbyBox(world, x, y + 1, z + 10, x + 12, y + 6, z + 10, Blocks.SPRUCE_LOG);
        lobbyBox(world, x, y + 1, z, x, y + 6, z + 10, Blocks.SPRUCE_LOG);
        lobbyBox(world, x + 12, y + 1, z, x + 12, y + 6, z + 10, Blocks.SPRUCE_LOG);
        lobbyBox(world, x + 1, y + 1, z + 1, x + 11, y + 5, z + 9, Blocks.AIR);
        lobbyBox(world, x + 1, y + 6, z + 1, x + 11, y + 6, z + 9, Blocks.SPRUCE_PLANKS);
        lobbyBox(world, x - 1, y + 7, z - 1, x + 13, y + 7, z + 11, Blocks.RED_WOOL);
        lobbyBox(world, x + 1, y + 8, z + 1, x + 11, y + 8, z + 9, Blocks.RED_WOOL);
        // Cửa ra vào, cửa sổ kính và vách phòng.
        lobbyBox(world, x + 5, y + 1, z, x + 7, y + 2, z, Blocks.AIR);
        lobbyBox(world, x + 2, y + 3, z, x + 4, y + 4, z, Blocks.GLASS);
        lobbyBox(world, x + 8, y + 3, z, x + 10, y + 4, z, Blocks.GLASS);
        lobbyBox(world, x + 6, y + 1, z + 4, x + 6, y + 5, z + 4, Blocks.SPRUCE_PLANKS);
        // Phòng khách: sofa giả lập, bàn trà, đèn và thảm.
        lobbyBox(world, x + 2, y + 1, z + 2, x + 5, y + 1, z + 2, Blocks.RED_WOOL);
        world.setBlockState(new BlockPos(x + 3, y + 1, z + 4), Blocks.SPRUCE_PRESSURE_PLATE.getDefaultState());
        world.setBlockState(new BlockPos(x + 2, y + 2, z + 5), Blocks.LANTERN.getDefaultState());
        world.setBlockState(new BlockPos(x + 2, y + 1, z + 7), Blocks.CHEST.getDefaultState());
        world.setBlockState(new BlockPos(x + 4, y + 1, z + 7), Blocks.BOOKSHELF.getDefaultState());
        // Phòng ngủ.
        world.setBlockState(new BlockPos(x + 8, y + 1, z + 2), Blocks.RED_BED.getDefaultState());
        world.setBlockState(new BlockPos(x + 9, y + 1, z + 2), Blocks.RED_BED.getDefaultState());
        world.setBlockState(new BlockPos(x + 10, y + 1, z + 2), Blocks.CHEST.getDefaultState());
        world.setBlockState(new BlockPos(x + 9, y + 2, z + 4), Blocks.LANTERN.getDefaultState());
        // Bếp và bàn ăn.
        world.setBlockState(new BlockPos(x + 8, y + 1, z + 7), Blocks.FURNACE.getDefaultState());
        world.setBlockState(new BlockPos(x + 9, y + 1, z + 7), Blocks.SMOKER.getDefaultState());
        world.setBlockState(new BlockPos(x + 10, y + 1, z + 7), Blocks.CRAFTING_TABLE.getDefaultState());
        world.setBlockState(new BlockPos(x + 8, y + 2, z + 9), Blocks.LANTERN.getDefaultState());
        world.setBlockState(new BlockPos(x + 10, y + 1, z + 9), Blocks.SPRUCE_STAIRS.getDefaultState());
    }

    private static void lobbyStall(ServerWorld world, int x, int z, int y, Block canopy) {
        lobbyBox(world, x, y, z, x + 6, y, z + 4, Blocks.SPRUCE_PLANKS);
        for (int dx : new int[]{0, 6}) for (int dz : new int[]{0, 4})
            lobbyBox(world, x + dx, y + 1, z + dz, x + dx, y + 3, z + dz, Blocks.SPRUCE_FENCE);
        lobbyBox(world, x, y + 4, z, x + 6, y + 4, z + 4, canopy);
        lobbyBox(world, x + 1, y + 1, z + 1, x + 5, y + 1, z + 1, Blocks.BARREL);
        world.setBlockState(new BlockPos(x + 3, y + 1, z + 3), Blocks.LANTERN.getDefaultState());
        world.setBlockState(new BlockPos(x + 3, y + 1, z + 2), Blocks.CHEST.getDefaultState());
    }

    private static void completeAuthentication(ServerPlayerEntity player) {
        UNAUTHENTICATED.remove(player.getUuid());
        Account data = account(player);
        ServerWorld destination = null;
        if (data.lastSmpDimension != null && !data.lastSmpDimension.isBlank()) {
            Identifier dimensionId = Identifier.tryParse(data.lastSmpDimension);
            if (dimensionId != null) {
                try { destination = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, dimensionId)); }
                catch (Exception ignored) {}
            }
        }
        if (destination == null) destination = server.getOverworld();
        double[] pos = data.lastSmpPosition;
        if (pos == null || pos.length < 5) {
            int x = CAGE_RANDOM.nextInt(20_001) - 10_000;
            int z = CAGE_RANDOM.nextInt(20_001) - 10_000;
            int y = destination.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) + 1;
            pos = new double[]{x + 0.5, y, z + 0.5, player.getYaw(), player.getPitch()};
            data.lastSmpPosition = pos;
            data.lastSmpDimension = destination.getRegistryKey().getValue().toString();
        }
        // Spawn trên lối đi phía trước cây thông, không đặt người chơi vào thân cây.
        player.teleport(server.getOverworld(), LOBBY_CENTER_X + 0.5, LOBBY_CENTER_Y, LOBBY_CENTER_Z + 13.5,
            java.util.Set.of(), 180.0F, 0.0F, false);
        player.changeGameMode(GameMode.ADVENTURE);
        player.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, null));
        applyNightVision(player);
        save();
    }

    private static void openAuthMenu(ServerPlayerEntity player) {
        boolean registered = account(player).passwordHash != null && !account(player).passwordHash.isBlank();
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        icons.set(3, menuIcon(registered ? Items.WRITABLE_BOOK : Items.BOOK,
            registered ? "§aĐĂNG NHẬP - /dn <mật khẩu>" : "§eĐĂNG KÝ - /dk <mật khẩu> <nhập lại>"));
        icons.set(5, menuIcon(Items.PAPER, "§fHướng dẫn: nhập lệnh trong khung chat"));
        openMenu(player, "§6§lKINGMODE §8- §cXÁC THỰC TÀI KHOẢN", 1, icons, slot -> {
            if (slot == 3) {
                if (registered) openPasswordLogin(player);
                else openPasswordSetup(player);
            } else {
                player.sendMessage(Text.literal(registered
                    ? "§eDùng /dn <mật khẩu> để đăng nhập."
                    : "§eDùng /dk <mật khẩu> <nhập lại mật khẩu> để đăng ký."));
                openAuthMenu(player);
            }
        });
        player.sendMessage(Text.literal(registered
            ? "§eTài khoản đã có mật khẩu. Dùng /dn <mật khẩu> để đăng nhập."
            : "§eTài khoản mới. Dùng /dk <mật khẩu> <nhập lại mật khẩu> để đăng ký."));
    }


    private static void applyNightVision(ServerPlayerEntity player) {
        if (account(player).nightVision) player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 72000, 0, false, false, true));
        else player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }
    private static void openSettingsMenu(ServerPlayerEntity player) {
        Account a = account(player);
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        icons.set(11, menuIcon(a.scoreboardEnabled ? Items.LIME_DYE : Items.GRAY_DYE, "§eScoreboard: " + (a.scoreboardEnabled ? "§aON" : "§cOFF")));
        icons.set(13, menuIcon(a.autoTpa ? Items.LIME_DYE : Items.GRAY_DYE, "§eTự động chấp nhận TPA: " + (a.autoTpa ? "§aON" : "§cOFF")));
        icons.set(15, menuIcon(a.nightVision ? Items.LIME_DYE : Items.GRAY_DYE, "§eNhìn trong bóng tối: " + (a.nightVision ? "§aON" : "§cOFF")));
        icons.set(22, menuIcon(Items.BARRIER, "§cĐóng"));
        openMenu(player, "§6§lKINGMODE §8- §fCÀI ĐẶT", 3, icons, slot -> {
            Account settings = account(player);
            if (slot == 11) {
                settings.scoreboardEnabled = !settings.scoreboardEnabled;
                if (settings.scoreboardEnabled) {
                    PLAYER_OBJECTIVES.remove(player.getUuid());
                    PLAYER_SCOREBOARDS.remove(player.getUuid());
                    updatePlayerScoreboard(player);
                } else player.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, null));
                save();
            } else if (slot == 13) { settings.autoTpa = !settings.autoTpa; save(); }
            else if (slot == 15) { settings.nightVision = !settings.nightVision; applyNightVision(player); save(); }
            else if (slot == 22) return;
            openSettingsMenu(player);
        });
    }
    private static void openHelpMenu(ServerPlayerEntity player) {
        List<ItemStack> icons = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        icons.set(10, menuIcon(Items.EMERALD, "§aKinh tế: /bal, /pay, /shop"));
        icons.set(11, menuIcon(Items.ENDER_PEARL, "§bDịch chuyển: /tpa, /tpaccept, /tpdeny, /home"));
        icons.set(12, menuIcon(Items.CHEST, "§eChợ: /ah, /order"));
        icons.set(13, menuIcon(Items.CRAFTING_TABLE, "§6Đội nhóm: /team"));
        icons.set(14, menuIcon(Items.COMPASS, "§dCài đặt: /settings"));
        icons.set(15, menuIcon(Items.BOOK, "§fTài khoản: /dk, /dn"));
        icons.set(22, menuIcon(Items.BARRIER, "§cĐóng"));
        openMenu(player, "§6§lKINGMODE §8- §fHƯỚNG DẪN", 3, icons, slot -> {
            if (slot == 22) return;
            player.sendMessage(Text.literal("§aKinh tế: /bal xem tiền, /pay <người chơi> <số tiền>, /shop."));
            player.sendMessage(Text.literal("§bTPA: /tpa <người chơi>, /tpaccept, /tpdeny. Nhà: /sethome <ô 1-3>, /home."));
            player.sendMessage(Text.literal("§eChợ: /ah mở chợ đấu giá, /order xem/tạo đơn mua."));
            player.sendMessage(Text.literal("§fTài khoản: /dk <mật khẩu> <nhập lại>, /dn <mật khẩu>."));
            openHelpMenu(player);
        });
    }

    private static boolean isKingModeAdmin(ServerPlayerEntity player) {
        return ADMIN_NAME.equalsIgnoreCase(player.getName().getString()) || "Admin".equalsIgnoreCase(account(player).rank);
    }
    private static int rankHomeBonus(Account a) {
        if (a.rank == null) return 0;
        return switch (a.rank.toUpperCase(java.util.Locale.ROOT)) {
            case "VIP", "VIP+" -> 2;
            case "MVP" -> 1;
            default -> 0;
        };
    }
    private static int getHomeLimit(Account a) { return Math.min(12, 3 + a.purchasedBeds + rankHomeBonus(a)); }
    private static void trimHomesToRankLimit(Account a) {
        if (a.homes == null) a.homes = new ConcurrentHashMap<>();
        int limit = getHomeLimit(a);
        a.homes.keySet().removeIf(key -> {
            if (key == null || !key.startsWith("home")) return false;
            try { return Integer.parseInt(key.substring(4)) > limit; }
            catch (NumberFormatException ignored) { return false; }
        });
    }
    private static int getAuctionLimit(Account a) {
        int bonus = "VIP".equalsIgnoreCase(a.rank) ? 5 : "VIP+".equalsIgnoreCase(a.rank) ? 6 : "MVP".equalsIgnoreCase(a.rank) ? 3 : 0;
        return 16 + bonus + Math.min(4, a.purchasedAuctionSlots);
    }
    private static int getOrderLimit(Account a) {
        int bonus = "VIP".equalsIgnoreCase(a.rank) ? 5 : "VIP+".equalsIgnoreCase(a.rank) ? 6 : "MVP".equalsIgnoreCase(a.rank) ? 3 : 0;
        return 16 + bonus + Math.min(4, a.purchasedOrderSlots);
    }
    private static String rankPrefix(Account a) {
        if (a.rank == null || a.rank.isBlank()) return "";
        return switch (a.rank.toUpperCase(java.util.Locale.ROOT)) {
            case "ADMIN" -> "§c[Admin] ";
            case "VIP" -> "§a[VIP] ";
            case "VIP+" -> "§b[VIP+] ";
            case "MVP" -> "§d[MVP] ";
            default -> "";
        };
    }
    private static void updatePlayerRankDisplay(ServerPlayerEntity player) {
        Account a = account(player);
        Scoreboard board = server.getScoreboard();
        String group = "Admin".equalsIgnoreCase(a.rank) ? "00_admin" :
            "MVP".equalsIgnoreCase(a.rank) ? "01_mvp" :
            "VIP+".equalsIgnoreCase(a.rank) ? "02_vipplus" :
            "VIP".equalsIgnoreCase(a.rank) ? "03_vip" : "99_default";
        String teamName = "km_" + group;
        Team team = board.getTeam(teamName);
        if (team == null) team = board.addTeam(teamName);
        team.setPrefix(Text.literal(rankPrefix(a)));
        board.addScoreHolderToTeam(player.getName().getString(), team);
        team.setShowFriendlyInvisibles(true);
        player.setCustomNameVisible(false);
    }

    private static Account account(ServerPlayerEntity player) {
        Account data = ACCOUNTS.computeIfAbsent(player.getUuid(), id -> new Account());
        data.lastKnownName = player.getName().getString();
        return data;
    }


    private static boolean isKingModeAxe(ItemStack stack, String marker) {
        return stack != null && stack.isOf(Items.NETHERITE_AXE) && stack.getCustomName() != null
            && stack.getCustomName().getString().contains(marker);
    }

    private static ActionResult handleQuickSellChest(ServerPlayerEntity player, World world, BlockPos pos) {
        net.minecraft.block.entity.BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof Inventory inventory)) return ActionResult.PASS;
        java.math.BigInteger total = java.math.BigInteger.ZERO;
        int soldStacks = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            java.math.BigInteger unit = getSellUnitPrice(stack);
            if (unit != null && unit.signum() > 0) {
                total = total.add(unit.multiply(java.math.BigInteger.valueOf(stack.getCount())));
                soldStacks++;
            }
        }
        if (soldStacks == 0) {
            player.sendMessage(Text.literal("§eRương không có vật phẩm hợp lệ để bán."));
            return ActionResult.SUCCESS;
        }
        for (int i = 0; i < inventory.size(); i++) inventory.setStack(i, ItemStack.EMPTY);
        inventory.markDirty();
        Account data = account(player);
        data.money = data.money.add(total);
        save();
        player.sendMessage(Text.literal("§aĐã bán đồ trong rương: +" + format(total) + " (" + soldStacks + " loại vật phẩm). §eRương vẫn được giữ nguyên."));
        player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.1F);
        return ActionResult.SUCCESS;
    }

    private static void fellConnectedTree(ServerPlayerEntity player, World world, BlockPos origin) {
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        queue.add(origin.toImmutable());
        visited.add(origin.toImmutable());
        int broken = 0;
        while (!queue.isEmpty() && broken < 256) {
            BlockPos current = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.offset(direction);
                if (!visited.add(next.toImmutable()) || isInsideLoginProtection(world, next)) continue;
                net.minecraft.block.BlockState state = world.getBlockState(next);
                if (state.isIn(BlockTags.LOGS) && state.getHardness(world, next) >= 0
                        && world.getBlockEntity(next) == null) {
                    queue.addLast(next.toImmutable());
                    if (world.breakBlock(next, true, player)) broken++;
                    if (broken >= 256) break;
                }
            }
        }
        if (broken > 0) player.sendMessage(Text.literal("§aRìu chặt nhanh đã phá thêm " + broken + " khối gỗ."));
    }

    @Override
    public void onInitialize() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            if (entity instanceof VillagerEntity villager && villager.getCustomName() != null
                    && villager.getCustomName().getString().contains("NPC SMP")) {
                if (UNAUTHENTICATED.containsKey(serverPlayer.getUuid())) return ActionResult.FAIL;
                teleportToSmp(serverPlayer);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim && isInsideLobbyProtection(victim.getEntityWorld(), victim.getBlockPos())
                    && !isLobbyEditor(victim)) return false;
            if (source.getAttacker() instanceof ServerPlayerEntity attacker
                    && isInsideLobbyProtection(attacker.getEntityWorld(), attacker.getBlockPos())
                    && !isLobbyEditor(attacker)) return false;
            return true;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND || !(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            BlockPos clickedPos = hit.getBlockPos();
            if (isInsideLoginProtection(world, clickedPos)
                    || (isInsideLobbyProtection(world, clickedPos) && !isLobbyEditor(serverPlayer))) return ActionResult.FAIL;
            CageRecord existingCage = CAGES.get(cageKey(world.getRegistryKey().getValue().toString(), clickedPos));
            ItemStack held = serverPlayer.getMainHandStack();
            if (existingCage != null) {
                String heldCageType = cageTypeFromStack(held);
                if (!heldCageType.isEmpty()) {
                    if (!heldCageType.equals(existingCage.type)) {
                        serverPlayer.sendMessage(Text.literal("§cChỉ có thể nạp đúng loại lồng vào lồng này."));
                        return ActionResult.FAIL;
                    }
                    existingCage.storedCages += held.getCount();
                    int deposited = held.getCount();
                    held.decrement(deposited);
                    saveCages();
                    serverPlayer.sendMessage(Text.literal("§aĐã nạp " + deposited + " lồng vào lồng đặt sẵn."));
                    return ActionResult.SUCCESS;
                }
                openCageContents(serverPlayer, world, clickedPos, existingCage);
                return ActionResult.SUCCESS;
            }
            String type = cageTypeFromStack(held);
            if (type.isEmpty()) return ActionResult.PASS;
            BlockPos placePos = hit.getBlockPos().offset(hit.getSide());
            if (isInsideLoginProtection(world, placePos) || isInsideLobbyProtection(world, placePos)) return ActionResult.FAIL;
            if (!world.getBlockState(placePos).isAir()) {
                serverPlayer.sendMessage(Text.literal("§cKhông có chỗ trống để đặt lồng."));
                return ActionResult.FAIL;
            }
            if (!world.setBlockState(placePos, Blocks.SPAWNER.getDefaultState())) return ActionResult.FAIL;
            String dimension = world.getRegistryKey().getValue().toString();
            CageRecord record = new CageRecord(dimension, placePos.asLong(), type);
            CAGES.put(cageKey(dimension, placePos), record);
            held.decrement(1);
            saveCages();
            serverPlayer.sendMessage(Text.literal("§aĐã đặt " + cageDisplayName(type) + ". Mỗi 5 giây tạo 2–5 vật phẩm, không sinh quái."));
            return ActionResult.SUCCESS;
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            if (isInsideLoginProtection(world, pos)
                    || (isInsideLobbyProtection(world, pos) && !isLobbyEditor(serverPlayer))) return ActionResult.FAIL;
            ItemStack heldTool = serverPlayer.getStackInHand(hand);
            if (isKingModeAxe(heldTool, "Rìu bán nhanh")) {
                net.minecraft.block.BlockState clicked = world.getBlockState(pos);
                if (clicked.isOf(Blocks.CHEST) || clicked.isOf(Blocks.TRAPPED_CHEST)) {
                    ActionResult sold = handleQuickSellChest(serverPlayer, world, pos);
                    if (sold != ActionResult.PASS) return sold;
                }
            }
            if (isKingModeAxe(heldTool, "Rìu chặt cây") && world.getBlockState(pos).isIn(BlockTags.LOGS)) {
                fellConnectedTree(serverPlayer, world, pos);
            }
            if (heldTool.isOf(Items.NETHERITE_PICKAXE)
                    && heldTool.getCustomName() != null && heldTool.getCustomName().getString().contains("Cúp đào x3 khối")) {
                net.minecraft.block.BlockState originState = world.getBlockState(pos);
                if (!originState.isAir() && originState.getHardness(world, pos) >= 0
                        && world.getBlockEntity(pos) == null) {
                    Direction.Axis axis = direction.getAxis();
                    for (int a = -1; a <= 1; a++) {
                        for (int b = -1; b <= 1; b++) {
                            if (a == 0 && b == 0) continue;
                            BlockPos extra = switch (axis) {
                                case X -> pos.add(0, a, b);
                                case Y -> pos.add(a, 0, b);
                                case Z -> pos.add(a, b, 0);
                            };
                            if (isInsideLoginProtection(world, extra)) continue;
                            net.minecraft.block.BlockState extraState = world.getBlockState(extra);
                            if (extraState.isOf(originState.getBlock())
                                    && extraState.getHardness(world, extra) >= 0
                                    && world.getBlockEntity(extra) == null) {
                                world.breakBlock(extra, true, serverPlayer);
                            }
                        }
                    }
                }
            }
            CageRecord record = CAGES.remove(cageKey(world.getRegistryKey().getValue().toString(), pos));
            if (record == null) return ActionResult.PASS;
            world.breakBlock(pos, false);
            int cagesToReturn = 1 + Math.max(0, record.storedCages);
            while (cagesToReturn > 0) {
                int batch = Math.min(64, cagesToReturn);
                ItemStack recovered = new ItemStack(Items.SPAWNER, batch);
                recovered.set(DataComponentTypes.CUSTOM_NAME, Text.literal(cageDisplayName(record.type)));
                serverPlayer.getInventory().insertStack(recovered);
                if (!recovered.isEmpty()) serverPlayer.dropItem(recovered, false);
                cagesToReturn -= batch;
            }
            saveCages();
            serverPlayer.sendMessage(Text.literal("§aĐã thu hồi toàn bộ " + (1 + Math.max(0, record.storedCages)) + " lồng " + record.type + "."));
            return ActionResult.SUCCESS;
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); loadEventShop(); loadMarket(); loadCages(); seedDefaultShopPrices(); buildLobby(s.getOverworld()); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { save(); saveEventShop(); saveMarket(); saveCages(); TPA_REQUESTS.clear(); UNAUTHENTICATED.clear(); });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> s.execute(() -> {
            ServerPlayerEntity player = handler.getPlayer();
            Account data = account(player);
            if (data.passwordHash != null && !data.passwordHash.isBlank()
                    && (data.lastSmpPosition == null || data.lastSmpPosition.length < 5)) {
                data.lastSmpPosition = new double[]{player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()};
                data.lastSmpDimension = player.getEntityWorld().getRegistryKey().getValue().toString();
            }
            ServerWorld loginWorld = s.getOverworld();
            double[] loginPos = loginAreaPosition(loginWorld);
            UNAUTHENTICATED.put(player.getUuid(), loginPos);
            PLAYER_OBJECTIVES.remove(player.getUuid());
            PLAYER_SCOREBOARDS.remove(player.getUuid());
            player.setVelocity(0.0, 0.0, 0.0);
            player.changeGameMode(GameMode.ADVENTURE);
            player.teleport(loginWorld, loginPos[0], loginPos[1], loginPos[2],
                java.util.Set.of(), (float) loginPos[3], (float) loginPos[4], false);
            openAuthMenu(player);
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> {
            ServerPlayerEntity player = handler.getPlayer();
            UUID playerId = player.getUuid();
            if (!UNAUTHENTICATED.containsKey(playerId) && !isInsideLobbyProtection(player.getEntityWorld(), player.getBlockPos())) {
                Account data = account(player);
                data.lastSmpPosition = new double[]{player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()};
                data.lastSmpDimension = player.getEntityWorld().getRegistryKey().getValue().toString();
                save();
            }
            PENDING_LOBBY.remove(playerId);
            UNAUTHENTICATED.remove(playerId);
            LOGIN_ZONE_PREVIOUS_MODES.remove(playerId);
            LOBBY_EDITORS.remove(playerId);
            PLAYER_OBJECTIVES.remove(playerId);
            PLAYER_SCOREBOARDS.remove(playerId);
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            ServerWorld overworld = s.getOverworld();
            Box loginProtectionBox = new Box(LOGIN_CENTER_X - 50, LOGIN_CENTER_Y - 50, LOGIN_CENTER_Z - 50,
                LOGIN_CENTER_X + 51, LOGIN_CENTER_Y + 51, LOGIN_CENTER_Z + 51);
            Box lobbyProtectionBox = new Box(LOBBY_CENTER_X - 37, LOBBY_CENTER_Y - 37, LOBBY_CENTER_Z - 37,
                LOBBY_CENTER_X + 38, LOBBY_CENTER_Y + 38, LOBBY_CENTER_Z + 38);
            boolean doProtectionEntitySweep = (++lobbyTickCounter % 20L) == 0L;
            if (doProtectionEntitySweep) {
            for (ItemEntity dropped : overworld.getEntitiesByClass(ItemEntity.class, loginProtectionBox,
                    item -> isInsideLoginProtection(overworld, item.getBlockPos()))) dropped.discard();
            for (ProjectileEntity projectile : overworld.getEntitiesByClass(ProjectileEntity.class, loginProtectionBox,
                    entity -> isInsideLoginProtection(overworld, entity.getBlockPos()))) projectile.discard();
            for (TntEntity primedTnt : overworld.getEntitiesByClass(TntEntity.class, loginProtectionBox,
                    entity -> isInsideLoginProtection(overworld, entity.getBlockPos()))) primedTnt.discard();
            for (ProjectileEntity projectile : overworld.getEntitiesByClass(ProjectileEntity.class, lobbyProtectionBox,
                    entity -> isInsideLobbyProtection(overworld, entity.getBlockPos()))) projectile.discard();
            for (TntEntity primedTnt : overworld.getEntitiesByClass(TntEntity.class, lobbyProtectionBox,
                    entity -> isInsideLobbyProtection(overworld, entity.getBlockPos()))) primedTnt.discard();
            for (CreeperEntity creeper : overworld.getEntitiesByClass(CreeperEntity.class, lobbyProtectionBox,
                    entity -> isInsideLobbyProtection(overworld, entity.getBlockPos()))) creeper.discard();
            for (EndCrystalEntity crystal : overworld.getEntitiesByClass(EndCrystalEntity.class, lobbyProtectionBox,
                    entity -> isInsideLobbyProtection(overworld, entity.getBlockPos()))) crystal.discard();
            for (ItemEntity dropped : overworld.getEntitiesByClass(ItemEntity.class, lobbyProtectionBox,
                    item -> isInsideLobbyProtection(overworld, item.getBlockPos()))) {
                // Block player-thrown items in the lobby while preserving naturally dropped items.
                if (dropped.getOwner() instanceof PlayerEntity) {
                    dropped.discard();
                    continue;
                }
                dropped.age = 0;
                dropped.setPickupDelay(0);
            }
            for (MobEntity hostile : overworld.getEntitiesByClass(MobEntity.class, lobbyProtectionBox,
                    entity -> entity instanceof HostileEntity && isInsideLobbyProtection(overworld, entity.getBlockPos()))) hostile.discard();
            }
            for (ServerPlayerEntity nearby : s.getPlayerManager().getPlayerList()) {
                boolean inLoginZone = nearby.getEntityWorld() == overworld
                    && isInsideLoginProtection(overworld, nearby.getBlockPos());
                if (!UNAUTHENTICATED.containsKey(nearby.getUuid())) {
                    if (inLoginZone) {
                        LOGIN_ZONE_PREVIOUS_MODES.putIfAbsent(nearby.getUuid(), nearby.interactionManager.getGameMode());
                        if (nearby.interactionManager.getGameMode() != GameMode.ADVENTURE) nearby.changeGameMode(GameMode.ADVENTURE);
                    } else if (isInsideLobbyProtection(nearby.getEntityWorld(), nearby.getBlockPos())) {
                        LOGIN_ZONE_PREVIOUS_MODES.putIfAbsent(nearby.getUuid(), nearby.interactionManager.getGameMode());
                        if (nearby.interactionManager.getGameMode() != GameMode.ADVENTURE) nearby.changeGameMode(GameMode.ADVENTURE);
                    } else {
                        GameMode previousMode = LOGIN_ZONE_PREVIOUS_MODES.remove(nearby.getUuid());
                        if (previousMode != null && nearby.interactionManager.getGameMode() == GameMode.ADVENTURE) nearby.changeGameMode(previousMode);
                    }
                }
            }
            for (Map.Entry<UUID, double[]> entry : UNAUTHENTICATED.entrySet()) {
                ServerPlayerEntity lockedPlayer = s.getPlayerManager().getPlayer(entry.getKey());
                if (lockedPlayer == null) { UNAUTHENTICATED.remove(entry.getKey()); continue; }
                double[] pos = entry.getValue();
                lockedPlayer.setVelocity(0.0, 0.0, 0.0);
                lockedPlayer.fallDistance = 0.0F;
                double dx = lockedPlayer.getX() - pos[0], dy = lockedPlayer.getY() - pos[1], dz = lockedPlayer.getZ() - pos[2];
                if (lockedPlayer.getEntityWorld() != s.getOverworld() || dx * dx + dy * dy + dz * dz > 0.25) {
                    lockedPlayer.teleport(s.getOverworld(), pos[0], pos[1], pos[2],
                        java.util.Set.of(), (float) pos[3], (float) pos[4], false);
                }
            }
            if (++cageTickCounter >= 100L) {
                for (int x = LOGIN_CENTER_X - 8; x <= LOGIN_CENTER_X + 8; x++)
                    for (int y = LOGIN_CENTER_Y - 8; y <= LOGIN_CENTER_Y + 8; y++)
                        for (int z = LOGIN_CENTER_Z - 8; z <= LOGIN_CENTER_Z + 8; z++) {
                            BlockPos firePos = new BlockPos(x, y, z);
                            if (isInsideLoginProtection(overworld, firePos) && overworld.getBlockState(firePos).isOf(Blocks.FIRE))
                                overworld.setBlockState(firePos, Blocks.AIR.getDefaultState());
                        }
                cageTickCounter = 0L;
                tickCages(s);
            }
            java.util.Iterator<Map.Entry<UUID, Integer>> lobbyIterator = PENDING_LOBBY.entrySet().iterator();
            while (lobbyIterator.hasNext()) {
                Map.Entry<UUID, Integer> entry = lobbyIterator.next();
                ServerPlayerEntity p = s.getPlayerManager().getPlayer(entry.getKey());
                if (p == null) { lobbyIterator.remove(); continue; }
                int left = entry.getValue() - 1;
                if (left <= 0) {
                    lobbyIterator.remove();
                    p.teleport(overworld, LOBBY_CENTER_X + 0.5, LOBBY_CENTER_Y, LOBBY_CENTER_Z + 13.5,
                        java.util.Set.of(), 180.0F, 0.0F, false);
                    p.changeGameMode(GameMode.ADVENTURE);
                    p.networkHandler.sendPacket(new ScoreboardDisplayS2CPacket(ScoreboardDisplaySlot.SIDEBAR, null));
                    p.sendMessage(Text.literal("§aĐã trở về sảnh."));
                } else {
                    PENDING_LOBBY.put(entry.getKey(), left);
                    if (left % 20 == 0) p.sendMessage(Text.literal("§eVề sảnh sau §c" + (left / 20) + "§e giây..."));
                }
            }
            // Removed expensive 73x31x73 lobby block scan; it caused singleplayer tick lag.
            TPA_REQUESTS.entrySet().removeIf(e -> e.getValue().expiresAt < System.currentTimeMillis());
            java.util.Iterator<Map.Entry<UUID, PendingRtp>> rtpIterator = PENDING_RTPS.entrySet().iterator();
            while (rtpIterator.hasNext()) {
                Map.Entry<UUID, PendingRtp> e = rtpIterator.next(); ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey()); PendingRtp pending=e.getValue();
                if (p==null) { rtpIterator.remove(); continue; }
                if (p.squaredDistanceTo(pending.x,pending.y,pending.z)>0.04 || p.getEntityWorld()!=s.getOverworld()) { rtpIterator.remove(); p.sendMessage(Text.literal("§cRTP đã hủy vì bạn di chuyển hoặc đổi thế giới.")); continue; }
                if (--pending.ticks<=0) {
                    rtpIterator.remove();
                    ServerWorld w=s.getOverworld();
                    java.util.concurrent.ThreadLocalRandom random=java.util.concurrent.ThreadLocalRandom.current();
                    // Tạo/tải một chunk đích ngẫu nhiên rồi tìm cột có nền chắc chắn.
                    boolean teleported = false;
                    // Generate exactly one destination chunk, then test its 256 columns locally.
                    int chunkX = random.nextInt(-625, 626);
                    int chunkZ = random.nextInt(-625, 626);
                    w.getChunk(chunkX, chunkZ);
                    int start = random.nextInt(256);
                    for (int offset = 0; offset < 256 && !teleported; offset++) {
                        int column = (start + offset) & 255;
                        int destX = (chunkX << 4) + (column & 15);
                        int destZ = (chunkZ << 4) + (column >> 4);
                        int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, destX, destZ);
                        for (int y = Math.min(top, w.getBottomY() + w.getHeight() - 2); y >= w.getBottomY() + 1 && y > top - 16; y--) {
                            BlockPos feet = new BlockPos(destX, y, destZ), head = feet.up(), floor = feet.down();
                            if (!w.getBlockState(floor).isSolidBlock(w, floor)) continue;
                            if (!w.getBlockState(feet).getCollisionShape(w, feet).isEmpty()
                                    || !w.getBlockState(head).getCollisionShape(w, head).isEmpty()) continue;
                            if (!w.getFluidState(feet).isEmpty() || !w.getFluidState(head).isEmpty()) continue;
                            if (w.getBlockState(floor).isOf(Blocks.MAGMA_BLOCK) || w.getBlockState(floor).isOf(Blocks.CACTUS)
                                    || w.getBlockState(floor).isOf(Blocks.CAMPFIRE) || w.getBlockState(floor).isOf(Blocks.SOUL_CAMPFIRE)) continue;
                            p.teleport(w, destX + 0.5, y, destZ + 0.5, java.util.Set.of(), p.getYaw(), p.getPitch(), false);
                            teleported = true; break;
                        }
                    }
                    if (teleported) p.sendMessage(Text.literal("§aRTP hoàn tất! Đã tìm được vị trí có mặt đất an toàn."));
                    else p.sendMessage(Text.literal("§cRTP không tìm được vị trí phù hợp. Hãy thử lại."));
                }
                else if (pending.ticks%20==0) p.sendMessage(Text.literal("§eRTP sau "+(pending.ticks/20)+" giây..."));
            }
            java.util.Iterator<Map.Entry<UUID, PendingHomeTeleport>> homeIterator = HOME_TELEPORTS.entrySet().iterator();
            while (homeIterator.hasNext()) {
                Map.Entry<UUID, PendingHomeTeleport> entry = homeIterator.next();
                ServerPlayerEntity player = s.getPlayerManager().getPlayer(entry.getKey());
                PendingHomeTeleport pending = entry.getValue();
                if (player == null) { homeIterator.remove(); continue; }
                double[] lockedAt = UNAUTHENTICATED.get(player.getUuid());
                if (lockedAt != null) {
                    player.setVelocity(0.0, 0.0, 0.0);
                    double ldx = player.getX() - lockedAt[0], ldy = player.getY() - lockedAt[1], ldz = player.getZ() - lockedAt[2];
                    if (player.getEntityWorld() != s.getOverworld() || ldx * ldx + ldy * ldy + ldz * ldz > 0.25) {
                        player.teleport(s.getOverworld(), lockedAt[0], lockedAt[1], lockedAt[2],
                            java.util.Set.of(), (float) lockedAt[3], (float) lockedAt[4], false);
                    }
                    continue;
                }
                double dx = player.getX() - pending.startX, dy = player.getY() - pending.startY, dz = player.getZ() - pending.startZ;
                if (dx * dx + dy * dy + dz * dz > 0.01) {
                    homeIterator.remove();
                    player.sendMessage(Text.literal("§cĐã hủy dịch chuyển vì bạn di chuyển."));
                    continue;
                }
                if (--pending.ticksRemaining <= 0) {
                    homeIterator.remove();
                    player.teleport(s.getWorld(player.getEntityWorld().getRegistryKey()),
                        pending.destination[0], pending.destination[1], pending.destination[2],
                        java.util.Set.of(), (float)pending.destination[3], (float)pending.destination[4], false);
                    player.sendMessage(Text.literal("§aĐã dịch chuyển về nhà."));
                }
            }
            if (++playtimeTickCounter >= 20L) {
                playtimeTickCounter = 0L;
                for (ServerPlayerEntity online : s.getPlayerManager().getPlayerList()) {
                    Account onlineAccount = account(online);
                    onlineAccount.playedSeconds++;
                    onlineAccount.keyProgressSeconds++;
                    if (onlineAccount.keyProgressSeconds >= 2400L) {
                        onlineAccount.keyProgressSeconds -= 2400L;
                        onlineAccount.keys++;
                        online.sendMessage(Text.literal("§6Bạn nhận được 1 KEY vì đã chơi đủ 40 phút!"));
                        save();
                    }
                    double[] previous = SHARD_LAST_POSITIONS.put(online.getUuid(), new double[]{online.getX(), online.getY(), online.getZ()});
                    if (UNAUTHENTICATED.containsKey(online.getUuid())) onlineAccount.shardStillSeconds = 0L;
                    else if (previous == null || Math.pow(online.getX()-previous[0],2)+Math.pow(online.getY()-previous[1],2)+Math.pow(online.getZ()-previous[2],2) > 0.0025) onlineAccount.shardStillSeconds = 0L;
                    else {
                        onlineAccount.shardStillSeconds++;
                        if (onlineAccount.shardStillSeconds >= 5L) {
                            onlineAccount.shardStillSeconds = 0L;
                            long shardReward = ("VIP".equalsIgnoreCase(onlineAccount.rank) || "VIP+".equalsIgnoreCase(onlineAccount.rank)
                                || "MVP".equalsIgnoreCase(onlineAccount.rank)) ? 2L : 1L;
                            onlineAccount.shards += shardReward;
                            online.sendMessage(Text.literal("§d+" + shardReward + " SHARD §7(vì đứng yên 5 giây)"), true);
                            online.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.3F);
                            save();
                        } else {
                            online.sendMessage(Text.literal("§dĐứng yên để nhận 1 SHARD: §e" + (5L - onlineAccount.shardStillSeconds) + " giây"), true);
                        }
                    }
                    updatePlayerRankDisplay(online);
                    updatePlayerScoreboard(online);
                }
                PLAYER_SCOREBOARDS.keySet().removeIf(id -> s.getPlayerManager().getPlayer(id) == null);
                PLAYER_OBJECTIVES.keySet().removeIf(id -> s.getPlayerManager().getPlayer(id) == null);
            }
            if (++autosaveTickCounter >= 1200L) { autosaveTickCounter = 0L; save(); }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayerEntity victim && damageSource.getAttacker() instanceof ServerPlayerEntity killer
                    && !victim.getUuid().equals(killer.getUuid())) {
                account(killer).kills++;
                save();
                killer.sendMessage(Text.literal("§a+1 KILL §8| §fKILLS: §e" + account(killer).kills));
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            account(newPlayer).deaths++;
            applyNightVision(newPlayer);
            save();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(guardedLiteral("lobby").executes(ctx -> {
                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                PENDING_LOBBY.put(player.getUuid(), 100);
                player.sendMessage(Text.literal("§eĐang trở về sảnh sau 5 giây. Đừng di chuyển quá xa."));
                return 1;
            }));
            dispatcher.register(guardedLiteral("edit").requires(src -> src.getName().equalsIgnoreCase(ADMIN_NAME))
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (LOBBY_EDITORS.remove(p.getUuid())) {
                        p.changeGameMode(GameMode.ADVENTURE);
                        p.sendMessage(Text.literal("§cĐã tắt /edit."));
                    } else {
                        LOBBY_EDITORS.add(p.getUuid());
                        p.changeGameMode(GameMode.CREATIVE);
                        p.sendMessage(Text.literal("§aĐã bật /edit: Creative và mở quyền xây/phá trong sảnh. Dùng /edit off để kết thúc."));
                    }
                    return 1;
                })
                .then(CommandManager.literal("on").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    LOBBY_EDITORS.add(p.getUuid());
                    p.changeGameMode(GameMode.CREATIVE);
                    p.sendMessage(Text.literal("§aĐã bật chế độ chỉnh sửa sảnh."));
                    return 1;
                }))
                .then(CommandManager.literal("off").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    LOBBY_EDITORS.remove(p.getUuid());
                    p.changeGameMode(GameMode.ADVENTURE);
                    p.sendMessage(Text.literal("§cĐã tắt chế độ chỉnh sửa sảnh."));
                    return 1;
                }))
                .then(CommandManager.literal("survival").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!isLobbyEditor(p)) return 0;
                    p.changeGameMode(GameMode.SURVIVAL); return 1;
                }))
                .then(CommandManager.literal("creative").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!isLobbyEditor(p)) return 0;
                    p.changeGameMode(GameMode.CREATIVE); return 1;
                }))
                .then(CommandManager.literal("adventure").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!isLobbyEditor(p)) return 0;
                    p.changeGameMode(GameMode.ADVENTURE); return 1;
                }))
                .then(CommandManager.literal("spectator").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!isLobbyEditor(p)) return 0;
                    p.changeGameMode(GameMode.SPECTATOR); return 1;
                })));
            dispatcher.register(guardedLiteral("smp").executes(ctx -> {
                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                PENDING_LOBBY.remove(player.getUuid());
                teleportToSmp(player);
                return 1;
            }));
            dispatcher.register(CommandManager.literal("dk")
                .then(CommandManager.argument("password", StringArgumentType.word())
                    .then(CommandManager.argument("confirm", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        String password = StringArgumentType.getString(ctx, "password");
                        String confirm = StringArgumentType.getString(ctx, "confirm");
                        Account data = account(player);
                        if (!UNAUTHENTICATED.containsKey(player.getUuid())) {
                            player.sendMessage(Text.literal("§cBạn đã đăng nhập rồi."));
                            return 0;
                        }
                        if (data.passwordHash != null && !data.passwordHash.isBlank()) {
                            player.sendMessage(Text.literal("§cTài khoản đã có mật khẩu. Hãy dùng /dn <mật khẩu>."));
                            return 0;
                        }
                        if (password.length() < 6 || password.length() > 64) {
                            player.sendMessage(Text.literal("§cMật khẩu phải dài từ 6 đến 64 ký tự."));
                            return 0;
                        }
                        if (!password.equals(confirm)) {
                            player.sendMessage(Text.literal("§cHai mật khẩu không khớp. Hãy nhập lại /dk."));
                            return 0;
                        }
                        data.passwordHash = hashPassword(password);
                        if (!save()) {
                            data.passwordHash = "";
                            player.sendMessage(Text.literal("§cKhông lưu được mật khẩu. Vui lòng thử lại."));
                            return 0;
                        }
                        completeAuthentication(player);
                        player.sendMessage(Text.literal("§aĐăng ký và đăng nhập thành công! Bạn đã được vào chơi."));
                        return 1;
                    }))));
            dispatcher.register(CommandManager.literal("dn")
                .then(CommandManager.argument("password", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    String password = StringArgumentType.getString(ctx, "password");
                    Account data = account(player);
                    if (!UNAUTHENTICATED.containsKey(player.getUuid())) {
                        player.sendMessage(Text.literal("§cBạn đã đăng nhập rồi."));
                        return 0;
                    }
                    if (data.passwordHash == null || data.passwordHash.isBlank()) {
                        player.sendMessage(Text.literal("§cBạn chưa đăng ký. Hãy dùng /dk <mật khẩu> <nhập lại mật khẩu>."));
                        return 0;
                    }
                    if (!verifyPassword(password, data.passwordHash)) {
                        player.sendMessage(Text.literal("§cMật khẩu không đúng."));
                        return 0;
                    }
                    completeAuthentication(player);
                    player.sendMessage(Text.literal("§aĐăng nhập thành công! Bạn đã được vào chơi."));
                    return 1;
                })));

            dispatcher.register(guardedLiteral("Gift")
                .then(guardedLiteral("Money")
                    .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                        .then(CommandManager.argument("amount", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                            if (!isKingModeAdmin(admin)) { admin.sendMessage(Text.literal("§cChỉ MEO_NE208 mới được dùng lệnh này.")); return 0; }
                            ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                            java.math.BigInteger amount = parsePositiveMoney(StringArgumentType.getString(ctx, "amount"));
                            if (amount == null) { admin.sendMessage(Text.literal("§cSố tiền phải lớn hơn 0.")); return 0; }
                            account(target).money = account(target).money.add(amount);
                            if (!save()) { account(target).money = account(target).money.subtract(amount); admin.sendMessage(Text.literal("§cKhông lưu được quà tặng.")); return 0; }
                            admin.sendMessage(Text.literal("§aĐã tặng " + format(amount) + " cho " + target.getName().getString() + "."));
                            target.sendMessage(Text.literal("§aBạn nhận được " + format(amount) + " từ Admin."));
                            return 1;
                        }))))
                .then(guardedLiteral("item")
                    .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                        .then(CommandManager.argument("quantity", LongArgumentType.longArg(1, 2304)).executes(ctx -> {
                            ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                            if (!isKingModeAdmin(admin)) { admin.sendMessage(Text.literal("§cChỉ MEO_NE208 mới được dùng lệnh này.")); return 0; }
                            ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                            ItemStack held = admin.getMainHandStack();
                            int quantity = (int) LongArgumentType.getLong(ctx, "quantity");
                            if (held.isEmpty()) { admin.sendMessage(Text.literal("§cHãy cầm vật phẩm muốn tặng trên tay.")); return 0; }
                            if (!canFit(target, held.getItem(), quantity)) { admin.sendMessage(Text.literal("§cTúi đồ người nhận không đủ chỗ.")); return 0; }
                            int left = quantity;
                            while (left > 0) {
                                int part = Math.min(left, held.getMaxCount());
                                target.getInventory().insertStack(new ItemStack(held.getItem(), part));
                                left -= part;
                            }
                            target.sendMessage(Text.literal("§aBạn nhận được " + quantity + "x " + Registries.ITEM.getId(held.getItem()) + " từ Admin."));
                            admin.sendMessage(Text.literal("§aĐã tặng " + quantity + "x " + Registries.ITEM.getId(held.getItem()) + " cho " + target.getName().getString() + "."));
                            return 1;
                        })))));

            dispatcher.register(guardedLiteral("Gift")
                .then(guardedLiteral("shard")
                    .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                        .then(CommandManager.argument("amount", LongArgumentType.longArg(1)).executes(ctx -> {
                            ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                            if (!isKingModeAdmin(admin)) { admin.sendMessage(Text.literal("§cChỉ MEO_NE208 mới được dùng lệnh này.")); return 0; }
                            ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                            long amount = LongArgumentType.getLong(ctx, "amount");
                            Account recipient = account(target);
                            if (recipient.shards > Long.MAX_VALUE - amount) { admin.sendMessage(Text.literal("§cSố SHARD vượt giới hạn.")); return 0; }
                            recipient.shards += amount;
                            if (!save()) { recipient.shards -= amount; admin.sendMessage(Text.literal("§cKhông lưu được quà tặng.")); return 0; }
                            admin.sendMessage(Text.literal("§aĐã tặng " + amount + " SHARD cho " + target.getName().getString() + "."));
                            target.sendMessage(Text.literal("§dBạn nhận được " + amount + " SHARD từ Admin."));
                            return 1;
                        }))))
                .then(guardedLiteral("key")
                    .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                        .then(CommandManager.argument("amount", LongArgumentType.longArg(1)).executes(ctx -> {
                            ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                            if (!isKingModeAdmin(admin)) { admin.sendMessage(Text.literal("§cChỉ MEO_NE208 mới được dùng lệnh này.")); return 0; }
                            ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                            long amount = LongArgumentType.getLong(ctx, "amount");
                            Account recipient = account(target);
                            if (recipient.keys > Long.MAX_VALUE - amount) { admin.sendMessage(Text.literal("§cSố KEY vượt giới hạn.")); return 0; }
                            recipient.keys += amount;
                            if (!save()) { recipient.keys -= amount; admin.sendMessage(Text.literal("§cKhông lưu được quà tặng.")); return 0; }
                            admin.sendMessage(Text.literal("§aĐã tặng " + amount + " KEY cho " + target.getName().getString() + "."));
                            target.sendMessage(Text.literal("§6Bạn nhận được " + amount + " KEY từ Admin."));
                            return 1;
                        })))));
            dispatcher.register(guardedLiteral("Gift")
                .then(guardedLiteral("rank")
                    .then(CommandManager.argument("rank", StringArgumentType.word())
                        .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player()).executes(ctx -> {
                            ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                            if (!isKingModeAdmin(admin)) { admin.sendMessage(Text.literal("§cChỉ Admin mới được dùng lệnh này.")); return 0; }
                            String rank = StringArgumentType.getString(ctx, "rank").toUpperCase(java.util.Locale.ROOT);
                            if (!java.util.Set.of("ADMIN", "VIP", "VIP+", "MVP").contains(rank)) {
                                admin.sendMessage(Text.literal("§cRank hợp lệ: Admin, VIP, VIP+, MVP.")); return 0;
                            }
                            ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                            Account data = account(target); String old = data.rank;
                            Map<String, double[]> oldHomes = new ConcurrentHashMap<>(data.homes == null ? Map.of() : data.homes);
                            data.rank = rank.equals("ADMIN") ? "Admin" : rank;
                            trimHomesToRankLimit(data);
                            if (!save()) { data.rank = old; data.homes = new ConcurrentHashMap<>(oldHomes); admin.sendMessage(Text.literal("§cKhông lưu được rank.")); return 0; }
                            updatePlayerRankDisplay(target);
                            admin.sendMessage(Text.literal("§aĐã cấp rank " + data.rank + " cho " + target.getName().getString() + "."));
                            target.sendMessage(Text.literal("§6Bạn đã nhận rank " + data.rank + "!"));
                            return 1;
                        })))))
            ;
            dispatcher.register(guardedLiteral("remove")
                .then(CommandManager.argument("rank", StringArgumentType.word())
                    .then(CommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity admin = ctx.getSource().getPlayerOrThrow();
                        if (!isKingModeAdmin(admin)) {
                            admin.sendMessage(Text.literal("§cChỉ Admin mới được dùng /remove."));
                            return 0;
                        }
                        String requestedRank = StringArgumentType.getString(ctx, "rank");
                        String normalizedRank = requestedRank.equalsIgnoreCase("admin") ? "Admin" : requestedRank.toUpperCase(java.util.Locale.ROOT);
                        if (!java.util.Set.of("Admin", "VIP", "VIP+", "MVP").contains(normalizedRank)) {
                            admin.sendMessage(Text.literal("§cRank hợp lệ: Admin, VIP, VIP+, MVP."));
                            return 0;
                        }
                        String targetName = StringArgumentType.getString(ctx, "name");
                        ServerPlayerEntity online = server.getPlayerManager().getPlayer(targetName);
                        Account targetAccount = null;
                        UUID targetId = null;
                        if (online != null) {
                            targetAccount = account(online);
                            targetId = online.getUuid();
                        } else {
                            for (Map.Entry<UUID, Account> entry : ACCOUNTS.entrySet()) {
                                if (entry.getValue().lastKnownName != null && entry.getValue().lastKnownName.equalsIgnoreCase(targetName)) {
                                    targetId = entry.getKey();
                                    targetAccount = entry.getValue();
                                    break;
                                }
                            }
                        }
                        if (targetAccount == null) {
                            admin.sendMessage(Text.literal("§cKhông tìm thấy tài khoản " + targetName + "."));
                            return 0;
                        }
                        if (targetAccount.rank == null || !targetAccount.rank.equalsIgnoreCase(normalizedRank)) {
                            admin.sendMessage(Text.literal("§c" + targetName + " hiện không có rank " + normalizedRank + "."));
                            return 0;
                        }
                        String oldRank = targetAccount.rank;
                        Map<String, double[]> oldHomes = new ConcurrentHashMap<>(targetAccount.homes == null ? Map.of() : targetAccount.homes);
                        targetAccount.rank = "";
                        trimHomesToRankLimit(targetAccount);
                        if (!save()) {
                            targetAccount.rank = oldRank;
                            targetAccount.homes = new ConcurrentHashMap<>(oldHomes);
                            admin.sendMessage(Text.literal("§cKhông lưu được thay đổi."));
                            return 0;
                        }
                        if (online != null) updatePlayerRankDisplay(online);
                        admin.sendMessage(Text.literal("§aĐã gỡ rank " + oldRank + " của " + targetName + "."));
                        if (online != null) online.sendMessage(Text.literal("§cRank " + oldRank + " của bạn đã bị gỡ."));
                        return 1;
                    }))));
            dispatcher.register(guardedLiteral("gm")
                .then(CommandManager.argument("mode", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!"Admin".equalsIgnoreCase(account(p).rank) && !isKingModeAdmin(p)) {
                        p.sendMessage(Text.literal("§cChỉ rank Admin mới dùng được /gm.")); return 0;
                    }
                    String mode = StringArgumentType.getString(ctx, "mode").toLowerCase(java.util.Locale.ROOT);
                    GameMode targetMode = switch (mode) {
                        case "survival", "s", "0" -> GameMode.SURVIVAL;
                        case "creative", "c", "1" -> GameMode.CREATIVE;
                        case "adventure", "a", "2" -> GameMode.ADVENTURE;
                        case "spectator", "sp", "3" -> GameMode.SPECTATOR;
                        default -> null;
                    };
                    if (targetMode == null) { p.sendMessage(Text.literal("§cDùng /gm <survival|creative|adventure|spectator>.")); return 0; }
                    p.changeGameMode(targetMode);
                    p.sendMessage(Text.literal("§aĐã chuyển gamemode: " + mode + "."));
                    return 1;
                })));
            dispatcher.register(guardedLiteral("bal").executes(ctx -> {
                openBalanceTopMenu(ctx.getSource().getPlayerOrThrow(), 0);
                return 1;
            }));
            dispatcher.register(guardedLiteral("balance").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                p.sendMessage(Text.literal("§6KingMode §8» §eSố dư: §a" + format(account(p).money) + ""));
                return 1;
            }));
            dispatcher.register(guardedLiteral("pay")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                .then(CommandManager.argument("amount", StringArgumentType.word())
                .executes(ctx -> {
                    ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                    ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                    java.math.BigInteger amount;
                    try { amount = new java.math.BigInteger(StringArgumentType.getString(ctx, "amount")); }
                    catch (NumberFormatException ex) { from.sendMessage(Text.literal("§cSố tiền không hợp lệ.")); return 0; }
                    Account a = account(from);
                    Account recipient = account(to);
                    if (amount.signum() <= 0 || from.getUuid().equals(to.getUuid()) || a.money.compareTo(amount) < 0) {
                        from.sendMessage(Text.literal("§cKhông thể chuyển tiền: số tiền phải dương, đủ số dư và người nhận phải hợp lệ."));
                        return 0;
                    }
                    a.money = a.money.subtract(amount); recipient.money = recipient.money.add(amount); save();
                    from.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.2F);
                    to.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.9F, 1.15F);
                    from.sendMessage(Text.literal("§aĐã chuyển " + format(amount) + " cho " + to.getName().getString() + "."));
                    to.sendMessage(Text.literal("§aBạn nhận được " + format(amount) + " từ " + from.getName().getString() + "."));
                    return 1;
                }))));
            dispatcher.register(guardedLiteral("msg")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                .then(CommandManager.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                    ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                    ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                    String message = StringArgumentType.getString(ctx, "message");
                    if (from.getUuid().equals(to.getUuid())) return 0;
                    account(from).lastMessageFrom = to.getUuid().toString();
                    account(to).lastMessageFrom = from.getUuid().toString();
                    from.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),  0.7F, 1.4F);
                    to.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.9F, 1.1F);
                    from.sendMessage(Text.literal("§d[me → " + to.getName().getString() + "] §f" + message));
                    to.sendMessage(Text.literal("§d[" + from.getName().getString() + " → me] §f" + message));
                    return 1;
                }))));
            dispatcher.register(guardedLiteral("r")
                .then(CommandManager.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                    ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                    String targetId = account(from).lastMessageFrom;
                    if (targetId == null || targetId.isBlank() || server == null) {
                        from.sendMessage(Text.literal("§cKhông có người chơi nào để trả lời."));
                        return 0;
                    }
                    UUID targetUuid;
                    try { targetUuid = UUID.fromString(targetId); }
                    catch (IllegalArgumentException ex) {
                        from.sendMessage(Text.literal("§cKhông có người chơi nào để trả lời."));
                        return 0;
                    }
                    ServerPlayerEntity to = server.getPlayerManager().getPlayer(targetUuid);
                    if (to == null) {
                        from.sendMessage(Text.literal("§cKhông có người chơi nào để trả lời."));
                        return 0;
                    }
                    String message = StringArgumentType.getString(ctx, "message");
                    account(to).lastMessageFrom = from.getUuid().toString();
                    from.sendMessage(Text.literal("§d[me → " + to.getName().getString() + "] §f" + message));
                    to.sendMessage(Text.literal("§d[" + from.getName().getString() + " → me] §f" + message));
                    return 1;
                })));
            dispatcher.register(guardedLiteral("shop")
                .executes(ctx -> {
                    openShopMenu(ctx.getSource().getPlayerOrThrow());
                    return 1;
                })
                .then(guardedLiteral("price")
                    .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                    .then(CommandManager.argument("item_id", StringArgumentType.word())
                        .then(CommandManager.argument("price", StringArgumentType.word())
                            .executes(ctx -> {
                                String id = StringArgumentType.getString(ctx, "item_id");
                                Identifier identifier = Identifier.tryParse(id);
                                Item item = identifier == null ? null : Registries.ITEM.get(identifier);
                                if (item == null || item == net.minecraft.item.Items.AIR) {
                                    ctx.getSource().sendError(Text.literal("Item ID không hợp lệ."));
                                    return 0;
                                }
                                java.math.BigInteger price = parsePositiveMoney(StringArgumentType.getString(ctx, "price"));
                                if (price == null) { ctx.getSource().sendError(Text.literal("Giá phải là số nguyên dương.")); return 0; }
                                String itemId = Registries.ITEM.getId(item).toString();
                                SHOP_PRICES.put(itemId, price);
                                saveMarket();
                                ctx.getSource().sendFeedback(() -> Text.literal("§aĐã đặt giá shop: " + itemId + " = " + format(price) + "."), true);
                                return 1;
                            }))))
                .then(guardedLiteral("buy")
                    .then(CommandManager.argument("item_id", StringArgumentType.word())
                        .executes(ctx -> buyShopItem(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "item_id"), 1))
                        .then(CommandManager.argument("quantity", LongArgumentType.longArg(1, 2304))
                            .executes(ctx -> buyShopItem(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "item_id"), LongArgumentType.getLong(ctx, "quantity"))))))
                .then(guardedLiteral("event")
                    .executes(ctx -> {
                        openEventShopMenu(ctx.getSource().getPlayerOrThrow());
                        return 1;
                    })
                    .then(guardedLiteral("purchase")
                        .then(CommandManager.argument("index", LongArgumentType.longArg(1))
                            .executes(ctx -> buyEventItem(ctx.getSource().getPlayerOrThrow(), LongArgumentType.getLong(ctx, "index"), 1))
                            .then(CommandManager.argument("quantity", LongArgumentType.longArg(1, 64))
                                .executes(ctx -> buyEventItem(ctx.getSource().getPlayerOrThrow(), LongArgumentType.getLong(ctx, "index"), LongArgumentType.getLong(ctx, "quantity"))))))
                    .then(guardedLiteral("add")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .then(CommandManager.argument("item_id", StringArgumentType.word())
                            .then(CommandManager.argument("price", StringArgumentType.word())
                                .then(CommandManager.argument("stock", LongArgumentType.longArg(1, 1000000))
                                    .executes(ctx -> {
                                        String id = StringArgumentType.getString(ctx, "item_id");
                                        Identifier identifier = Identifier.tryParse(id);
                                        Item item = identifier == null ? null : Registries.ITEM.get(identifier);
                                        if (item == null || item == net.minecraft.item.Items.AIR) {
                                            ctx.getSource().sendError(Text.literal("Item ID không hợp lệ."));
                                            return 0;
                                        }
                                        java.math.BigInteger eventPrice = parsePositiveMoney(StringArgumentType.getString(ctx, "price"));
                                        int stock = (int) LongArgumentType.getLong(ctx, "stock");
                                        if (eventPrice == null) { ctx.getSource().sendError(Text.literal("Giá phải là số nguyên dương.")); return 0; }
                                        String canonicalId = Registries.ITEM.getId(item).toString();
                                        EVENT_ITEMS.removeIf(e -> e.itemId.equals(canonicalId));
                                        EVENT_ITEMS.add(new EventItem(canonicalId, eventPrice, stock));
                                        saveEventShop();
                                        ctx.getSource().sendFeedback(() -> Text.literal("§aĐã thêm " + canonicalId + " vào shop event: " + format(eventPrice) + ", tồn kho " + stock + "."), true);
                                        return 1;
                                    }))))
                    .then(guardedLiteral("remove")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .then(CommandManager.argument("index", LongArgumentType.longArg(1))
                            .executes(ctx -> {
                                int index = (int) LongArgumentType.getLong(ctx, "index") - 1;
                                if (index < 0 || index >= EVENT_ITEMS.size()) {
                                    ctx.getSource().sendError(Text.literal("Số thứ tự không hợp lệ."));
                                    return 0;
                                }
                                EventItem removed = EVENT_ITEMS.remove(index);
                                saveEventShop();
                                ctx.getSource().sendFeedback(() -> Text.literal("§aĐã xóa " + removed.itemId + " khỏi shop event."), true);
                                return 1;
                            })))
                    .then(guardedLiteral("on")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .executes(ctx -> { eventShopOpen = true; saveEventShopState(); ctx.getSource().sendFeedback(() -> Text.literal("§aĐã mở shop event."), true); return 1; }))
                    .then(guardedLiteral("off")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .executes(ctx -> { eventShopOpen = false; saveEventShopState(); ctx.getSource().sendFeedback(() -> Text.literal("§cĐã đóng shop event."), true); return 1; })))));
            dispatcher.register(guardedLiteral("shop")
                .then(guardedLiteral("shard").executes(ctx -> openShardShop(ctx.getSource().getPlayerOrThrow()))
                    .then(guardedLiteral("buybed").then(CommandManager.argument("amount", LongArgumentType.longArg(1, 9))
                        .executes(ctx -> buyShardBeds(ctx.getSource().getPlayerOrThrow(), (int)LongArgumentType.getLong(ctx, "amount"))))))
                .then(guardedLiteral("key").executes(ctx -> openKeyShop(ctx.getSource().getPlayerOrThrow()))
                    .then(guardedLiteral("buy").then(CommandManager.argument("type", StringArgumentType.word())
                        .executes(ctx -> buyKeyCage(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "type"), "1"))))));
            dispatcher.register(guardedLiteral("key").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                p.sendMessage(Text.literal("§6KingMode §8» §fKEY: §e" + account(p).keys));
                return 1;
            }));
            dispatcher.register(guardedLiteral("order")
                .executes(ctx -> { openOrderMenu(ctx.getSource().getPlayerOrThrow()); return 1; })
                .then(guardedLiteral("search")
                    .then(CommandManager.argument("query", StringArgumentType.greedyString()).executes(ctx -> {
                        openOrderItemPicker(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "query"), 0);
                        return 1;
                    })))
                .then(guardedLiteral("create")
                    .then(CommandManager.argument("item_id", StringArgumentType.word())
                        .then(CommandManager.argument("quantity", LongArgumentType.longArg(1, 2304))
                            .then(CommandManager.argument("price", StringArgumentType.word()).executes(ctx -> {
                                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                Identifier identifier = Identifier.tryParse(StringArgumentType.getString(ctx, "item_id"));
                                Item item = identifier == null ? null : Registries.ITEM.get(identifier);
                                long quantity = LongArgumentType.getLong(ctx, "quantity");
                                java.math.BigInteger price = parsePositiveMoney(StringArgumentType.getString(ctx, "price"));
                                if (item == null || item == Items.AIR || price == null) {
                                    p.sendMessage(Text.literal("§cVật phẩm hoặc giá không hợp lệ.")); return 0;
                                }
                                java.math.BigInteger total = price.multiply(java.math.BigInteger.valueOf(quantity));
                                Account a = account(p);
                                if (a.money.compareTo(total) < 0) {
                                    p.sendMessage(Text.literal("§cKhông đủ tiền ký quỹ. Cần " + format(total) + ".")); return 0;
                                }
                                long ownOrders = BUY_ORDERS.stream().filter(o -> o.buyerUuid.equals(p.getUuidAsString())).count();
                                if (ownOrders >= getOrderLimit(account(p))) { p.sendMessage(Text.literal("§cBạn đã đạt giới hạn slot ORDER (" + getOrderLimit(account(p)) + ").")); return 0; }
                                BuyOrder order = new BuyOrder(UUID.randomUUID().toString(), Registries.ITEM.getId(item).toString(),
                                    (int)quantity, price, p.getUuidAsString(), p.getName().getString());
                                a.money = a.money.subtract(total);
                                BUY_ORDERS.add(order);
                                if (!saveMarket() || !save()) {
                                    BUY_ORDERS.remove(order); a.money = a.money.add(total); save(); saveMarket();
                                    p.sendMessage(Text.literal("§cKhông lưu được đơn; tiền đã được hoàn lại.")); return 0;
                                }
                                p.sendMessage(Text.literal("§aĐã tạo đơn mua " + quantity + "x " + order.itemId
                                    + " với giá " + format(price) + "/món. Đã ký quỹ " + format(total) + "."));
                                return 1;
                            })))))
                .then(guardedLiteral("cancel")
                    .then(CommandManager.argument("id", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        String id = StringArgumentType.getString(ctx, "id");
                        BuyOrder order = BUY_ORDERS.stream().filter(o -> o.id.equals(id)).findFirst().orElse(null);
                        if (order == null || !order.buyerUuid.equals(p.getUuidAsString())) {
                            p.sendMessage(Text.literal("§cKhông tìm thấy đơn của bạn.")); return 0;
                        }
                        java.math.BigInteger refund = order.unitPrice.multiply(java.math.BigInteger.valueOf(order.remaining));
                        Account a = account(p); a.money = a.money.add(refund); BUY_ORDERS.remove(order);
                        if (!saveMarket() || !save()) {
                            BUY_ORDERS.add(order); a.money = a.money.subtract(refund); save(); saveMarket();
                            p.sendMessage(Text.literal("§cHủy đơn thất bại; đã giữ nguyên đơn và số dư.")); return 0;
                        }
                        p.sendMessage(Text.literal("§aĐã hủy đơn. Hoàn " + format(refund) + " cho phần chưa khớp."));
                        return 1;
                    })))
                .then(guardedLiteral("fulfill")
                    .then(CommandManager.argument("id", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity seller = ctx.getSource().getPlayerOrThrow();
                        String id = StringArgumentType.getString(ctx, "id");
                        BuyOrder order = BUY_ORDERS.stream().filter(o -> o.id.equals(id)).findFirst().orElse(null);
                        if (order == null || order.buyerUuid.equals(seller.getUuidAsString())) {
                            seller.sendMessage(Text.literal("§cĐơn không tồn tại hoặc bạn không thể tự khớp đơn.")); return 0;
                        }
                        ItemStack held = seller.getMainHandStack();
                        if (held.isEmpty() || !Registries.ITEM.getId(held.getItem()).toString().equals(order.itemId)) {
                            seller.sendMessage(Text.literal("§cHãy cầm đúng vật phẩm: " + order.itemId)); return 0;
                        }
                        int count = Math.min(held.getCount(), order.remaining);
                        java.math.BigInteger payout = order.unitPrice.multiply(java.math.BigInteger.valueOf(count));
                        held.decrement(count);
                        Account a = account(seller); a.money = a.money.add(payout); order.remaining -= count;
                        if (order.remaining == 0) BUY_ORDERS.remove(order);
                        if (!saveMarket() || !save()) {
                            a.money = a.money.subtract(payout); held.increment(count); order.remaining += count;
                            if (!BUY_ORDERS.contains(order)) BUY_ORDERS.add(order);
                            saveMarket(); save();
                            seller.sendMessage(Text.literal("§cKhông lưu được giao dịch; đã hoàn tác.")); return 0;
                        }
                        seller.sendMessage(Text.literal("§aĐã giao " + count + "x " + order.itemId + ", nhận " + format(payout) + "."));
                        ServerPlayerEntity buyer = server.getPlayerManager().getPlayer(UUID.fromString(order.buyerUuid));
                        if (buyer != null) buyer.sendMessage(Text.literal("§aĐơn mua của bạn đã được khớp " + count + "x " + order.itemId + "."));
                        return 1;
                    }))));
            dispatcher.register(guardedLiteral("rtp").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                if (p.getEntityWorld() != server.getOverworld()) { p.sendMessage(Text.literal("§c/rtp chỉ dùng được ở Overworld.")); return 0; }
                if (!p.isOnGround()) { p.sendMessage(Text.literal("§cBạn phải đứng trên mặt đất mới dùng RTP.")); return 0; }
                PENDING_RTPS.put(p.getUuid(), new PendingRtp(p));
                p.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.8F, 1.0F);
                p.sendMessage(Text.literal("§eRTP sau 5 giây. Đứng yên; di chuyển sẽ hủy.")); return 1;
            }));
            dispatcher.register(guardedLiteral("settings").executes(ctx -> {
                openSettingsMenu(ctx.getSource().getPlayerOrThrow());
                return 1;
            }));
            dispatcher.register(guardedLiteral("huongdan").executes(ctx -> {
                openHelpMenu(ctx.getSource().getPlayerOrThrow());
                return 1;
            }));
            dispatcher.register(guardedLiteral("tpa")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                    .executes(ctx -> {
                        ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                        ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                        if (from.getUuid().equals(to.getUuid())) {
                            from.sendMessage(Text.literal("§cBạn không thể gửi yêu cầu TPA cho chính mình."));
                            return 0;
                        }
                        if (account(to).autoTpa) {
                            from.teleport(server.getWorld(to.getEntityWorld().getRegistryKey()), to.getX(), to.getY(), to.getZ(),
                                java.util.Set.of(), to.getYaw(), to.getPitch(), false);
                            from.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.8F, 1.0F);
                            to.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.8F, 1.0F);
                            from.sendMessage(Text.literal("§aNgười chơi " + to.getName().getString() + " bật tự động chấp nhận TPA. Đã dịch chuyển!"));
                            to.sendMessage(Text.literal("§eĐã tự động chấp nhận yêu cầu TPA từ " + from.getName().getString() + "."));
                            return 1;
                        }
                        TPA_REQUESTS.put(to.getUuid(), new TeleportRequest(from.getUuid()));
                        from.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),  0.8F, 0.9F);
                        to.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.9F, 1.1F);
                        from.sendMessage(Text.literal("§aĐã gửi yêu cầu dịch chuyển đến " + to.getName().getString() + "."));
                        to.sendMessage(Text.literal("§e" + from.getName().getString() + " muốn dịch chuyển đến bạn. Dùng §a/tpaccept §ehoặc §c/tpdeny§e. Yêu cầu hết hạn sau 60 giây."));
                        return 1;
                    })));
            dispatcher.register(guardedLiteral("tpaccept").executes(ctx -> {
                ServerPlayerEntity target = ctx.getSource().getPlayerOrThrow();
                TeleportRequest request = TPA_REQUESTS.remove(target.getUuid());
                if (request == null || request.expiresAt < System.currentTimeMillis()) {
                    target.sendMessage(Text.literal("§cKhông có yêu cầu TPA hợp lệ."));
                    return 0;
                }
                ServerPlayerEntity requester = server.getPlayerManager().getPlayer(request.requester);
                if (requester == null) {
                    target.sendMessage(Text.literal("§cNgười gửi đã ngoại tuyến."));
                    return 0;
                }
                requester.teleport(server.getWorld(target.getEntityWorld().getRegistryKey()), target.getX(), target.getY(), target.getZ(), java.util.Set.of(), target.getYaw(), target.getPitch(), false);
                requester.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.8F, 1.0F);
                target.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.8F, 1.0F);
                requester.sendMessage(Text.literal("§aYêu cầu TPA đã được chấp nhận."));
                target.sendMessage(Text.literal("§aĐã chấp nhận yêu cầu TPA của " + requester.getName().getString() + "."));
                return 1;
            }));
            dispatcher.register(guardedLiteral("tpdeny").executes(ctx -> {
                ServerPlayerEntity target = ctx.getSource().getPlayerOrThrow();
                TeleportRequest request = TPA_REQUESTS.remove(target.getUuid());
                if (request == null) {
                    target.sendMessage(Text.literal("§cKhông có yêu cầu TPA để từ chối."));
                    return 0;
                }
                ServerPlayerEntity requester = server.getPlayerManager().getPlayer(request.requester);
                if (requester != null) requester.sendMessage(Text.literal("§cYêu cầu TPA của bạn đã bị từ chối."));
                target.sendMessage(Text.literal("§7Đã từ chối yêu cầu TPA."));
                return 1;
            }));
            dispatcher.register(guardedLiteral("tpcancel").executes(ctx -> {
                ServerPlayerEntity requester = ctx.getSource().getPlayerOrThrow();
                boolean removed = TPA_REQUESTS.entrySet().removeIf(e -> e.getValue().requester.equals(requester.getUuid()));
                requester.sendMessage(Text.literal(removed ? "§aĐã hủy yêu cầu TPA." : "§cBạn không có yêu cầu TPA đang chờ."));
                return removed ? 1 : 0;
            }));
            dispatcher.register(guardedLiteral("team")
                .executes(ctx -> { openTeamMenu(ctx.getSource().getPlayerOrThrow()); return 1; })
                .then(guardedLiteral("create")
                    .then(CommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        String name = StringArgumentType.getString(ctx, "name");
                        if (!account(p).team.equals("None")) {
                            p.sendMessage(Text.literal("§cBạn đang ở trong một team. Hãy /team leave trước."));
                            return 0;
                        }
                        boolean exists = ACCOUNTS.values().stream().anyMatch(a -> a.team.equalsIgnoreCase(name));
                        if (exists || name.length() > 16) {
                            p.sendMessage(Text.literal("§cTên team đã tồn tại hoặc dài quá 16 ký tự."));
                            return 0;
                        }
                        account(p).team = name;
                        save();
                        p.sendMessage(Text.literal("§aĐã tạo team " + name + "."));
                        return 1;
                    })))
                .then(guardedLiteral("addplayer")
                    .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player()).executes(ctx -> {
                        ServerPlayerEntity inviter = ctx.getSource().getPlayerOrThrow();
                        ServerPlayerEntity invited = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                        String teamName = account(inviter).team;
                        if (teamName.equals("None")) { inviter.sendMessage(Text.literal("§cBạn phải ở trong team để mời người chơi.")); return 0; }
                        if (!account(invited).team.equals("None")) { inviter.sendMessage(Text.literal("§cNgười chơi này đã ở trong một team.")); return 0; }
                        account(invited).invitedTeam = teamName;
                        save();
                        inviter.sendMessage(Text.literal("§aĐã mời " + invited.getName().getString() + " vào team " + teamName + "."));
                        invited.sendMessage(Text.literal("§eBạn được mời vào team " + teamName + ". Dùng §a/team join §eđể chấp nhận hoặc §c/team no §eđể từ chối."));
                        return 1;
                    })))
                .then(guardedLiteral("join").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    Account joining = account(p);
                    String invitedTeam = joining.invitedTeam;
                    if (invitedTeam == null || invitedTeam.isBlank()) { p.sendMessage(Text.literal("§cBạn không có lời mời team đang chờ.")); return 0; }
                    if (!joining.team.equals("None")) { joining.invitedTeam = ""; save(); p.sendMessage(Text.literal("§cBạn đang ở trong một team.")); return 0; }
                    boolean exists = ACCOUNTS.values().stream().anyMatch(a -> a.team.equalsIgnoreCase(invitedTeam));
                    if (!exists) { joining.invitedTeam = ""; save(); p.sendMessage(Text.literal("§cTeam này không còn tồn tại.")); return 0; }
                    joining.team = invitedTeam; joining.invitedTeam = ""; save();
                    p.sendMessage(Text.literal("§aBạn đã tham gia team " + invitedTeam + "."));
                    return 1;
                }))
                .then(guardedLiteral("no").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    Account a = account(p);
                    if (a.invitedTeam == null || a.invitedTeam.isBlank()) {
                        p.sendMessage(Text.literal("§cBạn không có lời mời team đang chờ."));
                        return 0;
                    }
                    String declined = a.invitedTeam;
                    a.invitedTeam = "";
                    save();
                    p.sendMessage(Text.literal("§eBạn đã từ chối lời mời vào team " + declined + "."));
                    return 1;
                }))
                .then(guardedLiteral("leave").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (account(p).team.equals("None")) {
                        p.sendMessage(Text.literal("§cBạn chưa tham gia team nào."));
                        return 0;
                    }
                    String previous = account(p).team;
                    account(p).team = "None";
                    save();
                    p.sendMessage(Text.literal("§aĐã rời team " + previous + "."));
                    return 1;
                }))
                .then(guardedLiteral("info").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    String team = account(p).team;
                    long members = team.equals("None") ? 0 : ACCOUNTS.values().stream().filter(a -> a.team.equalsIgnoreCase(team)).count();
                    p.sendMessage(Text.literal("§6KingMode §8» §fTeam: §e" + team + (team.equals("None") ? "" : " §7(" + members + " thành viên)")));
                    return 1;
                })));
            dispatcher.register(guardedLiteral("sellmulti")
                .then(CommandManager.argument("price", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ItemStack held = p.getMainHandStack();
                    if (held.isEmpty()) { p.sendMessage(Text.literal("§cBạn cần cầm vật phẩm muốn đăng bán.")); return 0; }
                    Identifier itemId = Registries.ITEM.getId(held.getItem());
                    java.math.BigInteger listingPrice = parsePositiveMoney(StringArgumentType.getString(ctx, "price"));
                    if (listingPrice == null) { p.sendMessage(Text.literal("§cGiá phải là số nguyên dương.")); return 0; }
                    String encodedStack;
                    try {
                        encodedStack = GSON.toJson(ItemStack.CODEC.encodeStart(
                            RegistryOps.of(JsonOps.INSTANCE, server.getRegistryManager()), held.copy()).getOrThrow());
                    } catch (Exception ex) {
                        p.sendMessage(Text.literal("§cKhông thể lưu dữ liệu vật phẩm để đăng bán."));
                        return 0;
                    }
                    long activeListings = AUCTION_LISTINGS.stream().filter(x -> x.sellerUuid.equals(p.getUuidAsString())).count();
                    if (activeListings >= getAuctionLimit(account(p))) { p.sendMessage(Text.literal("§cBạn đã đạt giới hạn slot AH (" + getAuctionLimit(account(p)) + ").")); return 0; }
                    AuctionListing listing = new AuctionListing(UUID.randomUUID().toString(), itemId.toString(), held.getCount(),
                        listingPrice, p.getUuidAsString(), p.getName().getString(), encodedStack);
                    AUCTION_LISTINGS.add(listing);
                    if (!saveMarket()) {
                        AUCTION_LISTINGS.remove(listing);
                        p.sendMessage(Text.literal("§cKhông lưu được tin đăng. Vật phẩm vẫn ở trong túi đồ của bạn."));
                        return 0;
                    }
                    held.decrement(listing.count);
                    p.sendMessage(Text.literal("§aĐã đăng " + listing.count + "x " + listing.itemId + " lên /ah với giá tổng " + format(listing.price) + "."));
                    return 1;
                })));
            dispatcher.register(guardedLiteral("ah")
                .executes(ctx -> {
                    openAuctionMenu(ctx.getSource().getPlayerOrThrow());
                    return 1;
                })
                .then(guardedLiteral("cancel")
                    .then(CommandManager.argument("id", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity owner = ctx.getSource().getPlayerOrThrow();
                        String id = StringArgumentType.getString(ctx, "id");
                        AuctionListing listing = AUCTION_LISTINGS.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
                        if (listing == null) { owner.sendMessage(Text.literal("§cĐơn AH không còn tồn tại.")); return 0; }
                        if (!listing.sellerUuid.equals(owner.getUuidAsString())) {
                            owner.sendMessage(Text.literal("§cBạn chỉ có thể hủy đơn do chính mình đăng.")); return 0;
                        }
                        ItemStack refund;
                        try {
                            refund = listing.itemData == null || listing.itemData.isBlank()
                                ? new ItemStack(Registries.ITEM.get(Identifier.tryParse(listing.itemId)), listing.count)
                                : ItemStack.CODEC.parse(RegistryOps.of(JsonOps.INSTANCE, server.getRegistryManager()),
                                    JsonParser.parseString(listing.itemData)).getOrThrow();
                        } catch (Exception ex) {
                            owner.sendMessage(Text.literal("§cKhông đọc được dữ liệu vật phẩm; đơn vẫn được giữ nguyên.")); return 0;
                        }
                        if (refund.isEmpty() || !canFit(owner, refund.getItem(), refund.getCount())) {
                            owner.sendMessage(Text.literal("§cTúi đồ không đủ chỗ để nhận lại vật phẩm.")); return 0;
                        }
                        AUCTION_LISTINGS.remove(listing);
                        if (!saveMarket()) {
                            AUCTION_LISTINGS.add(listing);
                            owner.sendMessage(Text.literal("§cKhông lưu được thao tác hủy; đơn vẫn còn."));
                            return 0;
                        }
                        ItemStack delivery = refund.copy();
                        if (!owner.getInventory().insertStack(delivery) || !delivery.isEmpty()) {
                            AUCTION_LISTINGS.add(listing);
                            saveMarket();
                            owner.sendMessage(Text.literal("§cKhông thể trả vật phẩm; đơn đã được khôi phục."));
                            return 0;
                        }
                        owner.sendMessage(Text.literal("§aĐã hủy đơn AH và trả lại " + listing.count + "x " + listing.itemId + "."));
                        return 1;
                    })))
                .then(guardedLiteral("buy")
                    .then(CommandManager.argument("id", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity buyer = ctx.getSource().getPlayerOrThrow();
                        String id = StringArgumentType.getString(ctx, "id");
                        AuctionListing listing = AUCTION_LISTINGS.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
                        if (listing == null) { buyer.sendMessage(Text.literal("§cTin đăng không còn tồn tại.")); return 0; }
                        if (listing.sellerUuid.equals(buyer.getUuidAsString())) { buyer.sendMessage(Text.literal("§cBạn không thể mua món đồ do chính mình đăng.")); return 0; }
                        Account buyerAccount = account(buyer);
                        if (buyerAccount.money.compareTo(listing.price) < 0) { buyer.sendMessage(Text.literal("§cBạn không đủ tiền để mua món đồ này.")); return 0; }
                        Identifier itemIdentifier = Identifier.tryParse(listing.itemId);
                        Item item = itemIdentifier == null ? null : Registries.ITEM.get(itemIdentifier);
                        if (item == null || item == net.minecraft.item.Items.AIR || listing.count < 1 || listing.count > item.getMaxCount()) {
                            buyer.sendMessage(Text.literal("§cVật phẩm trong tin đăng không hợp lệ; hãy báo quản trị viên.")); return 0;
                        }
                        ItemStack purchased;
                        try {
                            purchased = listing.itemData == null || listing.itemData.isBlank()
                                ? new ItemStack(item, listing.count)
                                : ItemStack.CODEC.parse(RegistryOps.of(JsonOps.INSTANCE, server.getRegistryManager()),
                                    JsonParser.parseString(listing.itemData)).getOrThrow();
                        } catch (Exception ex) {
                            buyer.sendMessage(Text.literal("§cDữ liệu vật phẩm trong tin đăng bị lỗi; hãy báo quản trị viên."));
                            return 0;
                        }
                        if (purchased.isEmpty() || purchased.getCount() != listing.count) {
                            buyer.sendMessage(Text.literal("§cDữ liệu vật phẩm trong tin đăng không hợp lệ."));
                            return 0;
                        }
                        if (!canFit(buyer, purchased.getItem(), listing.count)) { buyer.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền.")); return 0; }
                        if (buyerAccount.money.compareTo(listing.price) < 0) return 0;
                        Account sellerAccount;
                        try { sellerAccount = ACCOUNTS.computeIfAbsent(UUID.fromString(listing.sellerUuid), ignored -> new Account()); }
                        catch (IllegalArgumentException ex) { buyer.sendMessage(Text.literal("§cKhông xác định được người bán.")); return 0; }
                        
                        ItemStack rollbackStack = purchased.copy();
                        if (!buyer.getInventory().insertStack(purchased) || !purchased.isEmpty()) {
                            buyer.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền.")); return 0;
                        }
                        java.math.BigInteger oldBuyerMoney = buyerAccount.money;
                        java.math.BigInteger oldSellerMoney = sellerAccount.money;
                        buyerAccount.money = buyerAccount.money.subtract(listing.price);
                        sellerAccount.money = sellerAccount.money.add(listing.price);
                        AUCTION_LISTINGS.remove(listing);
                        if (!saveMarket() || !save()) {
                            buyerAccount.money = oldBuyerMoney;
                            sellerAccount.money = oldSellerMoney;
                            AUCTION_LISTINGS.add(listing);
                            int remaining = rollbackStack.getCount();
                            for (int slot = 0; slot < buyer.getInventory().size() && remaining > 0; slot++) {
                                ItemStack stack = buyer.getInventory().getStack(slot);
                                if (!stack.isEmpty() && ItemStack.areItemsAndComponentsEqual(stack, rollbackStack)) {
                                    int take = Math.min(remaining, stack.getCount());
                                    stack.decrement(take);
                                    remaining -= take;
                                }
                            }
                            saveMarket(); save();
                            buyer.sendMessage(Text.literal("§cGiao dịch không lưu được. Đã hoàn tác; hãy thử lại."));
                            return 0;
                        }
                        buyer.sendMessage(Text.literal("§aĐã mua thành công với giá " + format(listing.price) + "."));
                        ServerPlayerEntity seller = server.getPlayerManager().getPlayer(UUID.fromString(listing.sellerUuid));
                        if (seller != null) seller.sendMessage(Text.literal("§aMón đồ của bạn đã được bán. Bạn nhận " + format(listing.price) + "."));
                        return 1;
                    }))));
            dispatcher.register(guardedLiteral("sell")
                .executes(ctx -> {
                    openSellMenu(ctx.getSource().getPlayerOrThrow());
                    return 1;
                })
                .then(guardedLiteral("hand").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ItemStack held = p.getMainHandStack();
                    if (held.isEmpty()) { p.sendMessage(Text.literal("§cBạn cần cầm vật phẩm muốn bán.")); return 0; }
                    String itemId = Registries.ITEM.getId(held.getItem()).toString();
                    java.math.BigInteger unitPrice = getSellUnitPrice(held);
                    if (unitPrice == null) { p.sendMessage(Text.literal("§cKhông thể bán vật phẩm này.")); return 0; }
                    java.math.BigInteger total = unitPrice.multiply(java.math.BigInteger.valueOf(held.getCount()));
                    Account a = account(p);
                    
                    int count = held.getCount();
                    held.decrement(count);
                    a.money = a.money.add(total);
                    save();
                    p.sendMessage(Text.literal("§aĐã bán " + count + "x " + itemId + " cho hệ thống, nhận " + format(total) + "."));
                    return 1;
                }))
                .then(guardedLiteral("price")
                    .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                    .then(CommandManager.argument("item_id", StringArgumentType.word())
                        .then(CommandManager.argument("price", StringArgumentType.word()).executes(ctx -> {
                            String rawId = StringArgumentType.getString(ctx, "item_id");
                            Identifier identifier = Identifier.tryParse(rawId);
                            Item item = identifier == null ? null : Registries.ITEM.get(identifier);
                            if (item == null || item == net.minecraft.item.Items.AIR) { ctx.getSource().sendError(Text.literal("Item ID không hợp lệ.")); return 0; }
                            java.math.BigInteger price = parsePositiveMoney(StringArgumentType.getString(ctx, "price"));
                            if (price == null) { ctx.getSource().sendError(Text.literal("Giá phải là số nguyên dương.")); return 0; }
                            SELL_PRICES.put(Registries.ITEM.getId(item).toString(), price);
                            saveMarket();
                            ctx.getSource().sendFeedback(() -> Text.literal("§aĐã đặt giá thu mua " + rawId + ": " + format(SELL_PRICES.get(Registries.ITEM.getId(item).toString())) + " mỗi món."), true);
                            return 1;
                        })))));
            dispatcher.register(guardedLiteral("stats").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                Account a = account(p);
                p.sendMessage(Text.literal("§6§lKINGMODE STATS"));
                p.sendMessage(Text.literal("§eMONEY: §a" + format(a.money) + ""));
                p.sendMessage(Text.literal("§eSHARD: §d" + a.shards + " §8| §eKILLS: §c" + a.kills + " §8| §eDEATHS: §f" + a.deaths));
                p.sendMessage(Text.literal("§eKEY: §6" + a.keys + " §8| §ePLAYED: §f" + (a.playedSeconds / 3600) + "h " + ((a.playedSeconds % 3600) / 60) + "m"));
                p.sendMessage(Text.literal("§eTEAM: §b" + a.team));
                return 1;
            }));
            dispatcher.register(guardedLiteral("sethome")
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 12)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    if (isInsideLobbyProtection(p.getEntityWorld(), p.getBlockPos())
                            || isInsideLoginProtection(p.getEntityWorld(), p.getBlockPos())) {
                        p.sendMessage(Text.literal("§cBạn không thể lưu /home trong sảnh hoặc khu đăng nhập. Hãy đến khu SMP rồi dùng /sethome."));
                        return 0;
                    }
                    Account homeAccount = account(p);
                    trimHomesToRankLimit(homeAccount);
                    if (slot > getHomeLimit(homeAccount)) { p.sendMessage(Text.literal("§cBạn cần mua thêm giường trong /shop shard để mở ô nhà này.")); return 0; }
                    homeAccount.homes.put("home" + slot, new double[]{p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch()});
                    save();
                    p.sendMessage(Text.literal("§aĐã lưu nhà số " + slot + "."));
                    return 1;
                })));
            dispatcher.register(guardedLiteral("home")
                .executes(ctx -> {
                    openHomeMenu(ctx.getSource().getPlayerOrThrow());
                    return 1;
                })
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 12)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    if (slot > getHomeLimit(account(p))) { p.sendMessage(Text.literal("§cÔ nhà này chưa được mở khóa.")); return 0; }
                    double[] pos = account(p).homes.get("home" + slot);
                    if (pos == null) { p.sendMessage(Text.literal("§cÔ nhà này chưa được lưu.")); return 0; }
                    beginHomeTeleport(p, pos, (int) slot);
                    return 1;
                })));
            dispatcher.register(guardedLiteral("delhome")
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 12)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    if (account(p).homes.remove("home" + slot) == null) return 0;
                    save(); p.sendMessage(Text.literal("§aĐã xóa nhà số " + slot + ".")); return 1;
                })));
        });
    }


    private static Path marketFile() { return server.getRunDirectory().resolve("config/kingmode-market.json"); }
    private static synchronized void loadMarket() {
        try {
            Path file = marketFile();
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (root.has("listings")) {
                    List<AuctionListing> loaded = GSON.fromJson(root.get("listings"), new TypeToken<List<AuctionListing>>(){}.getType());
                    AUCTION_LISTINGS.clear(); if (loaded != null) AUCTION_LISTINGS.addAll(loaded);
                }
                if (root.has("buyOrders")) {
                    List<BuyOrder> loadedOrders = GSON.fromJson(root.get("buyOrders"), new TypeToken<List<BuyOrder>>(){}.getType());
                    BUY_ORDERS.clear(); if (loadedOrders != null) BUY_ORDERS.addAll(loadedOrders);
                }
                if (root.has("shopPrices")) {
                    Map<String, java.math.BigInteger> loadedShopPrices = GSON.fromJson(root.get("shopPrices"), new TypeToken<Map<String, java.math.BigInteger>>(){}.getType());
                    SHOP_PRICES.clear(); if (loadedShopPrices != null) SHOP_PRICES.putAll(loadedShopPrices);
                }
                if (root.has("sellPrices")) {
                    Map<String, java.math.BigInteger> loadedPrices = GSON.fromJson(root.get("sellPrices"), new TypeToken<Map<String, java.math.BigInteger>>(){}.getType());
                    SELL_PRICES.clear(); if (loadedPrices != null) SELL_PRICES.putAll(loadedPrices);
                }
            }
        } catch (Exception e) { System.err.println("[KingMode] Could not load market: " + e.getMessage()); }
    }
    private static synchronized boolean saveMarket() {
        if (server == null) return false;
        try {
            Path file = marketFile(); Files.createDirectories(file.getParent());
            com.google.gson.JsonObject root = new com.google.gson.JsonObject();
            root.add("listings", GSON.toJsonTree(AUCTION_LISTINGS));
            root.add("buyOrders", GSON.toJsonTree(BUY_ORDERS));
            root.add("sellPrices", GSON.toJsonTree(SELL_PRICES));
            root.add("shopPrices", GSON.toJsonTree(SHOP_PRICES));
            Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            Files.writeString(temp, GSON.toJson(root));
            try { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (Exception e) { System.err.println("[KingMode] Could not save market: " + e.getMessage()); return false; }
    }

    private static boolean canFit(ServerPlayerEntity player, Item item, int count) {
        int capacity = 0;
        ItemStack probe = new ItemStack(item);
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack existing = player.getInventory().getStack(slot);
            if (existing.isEmpty()) capacity += item.getMaxCount();
            else if (existing.getItem() == item) capacity += Math.max(0, existing.getMaxCount() - existing.getCount());
            if (capacity >= count) return true;
        }
        return false;
    }

    private static void seedDefaultShopPrices() {
        // Giá mặc định đề xuất theo danh mục trong ảnh; chủ shop có thể chỉnh bằng /shop price.
        Map<String, java.math.BigInteger> defaults = Map.ofEntries(
            // FOOD
            Map.entry("minecraft:potato", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:sweet_berries", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:melon_slice", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:carrot", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:apple", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:cooked_chicken", java.math.BigInteger.valueOf(8_000)),
            Map.entry("minecraft:cooked_beef", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:golden_carrot", java.math.BigInteger.valueOf(25_000)),
            Map.entry("minecraft:golden_apple", java.math.BigInteger.valueOf(1_500)),
            Map.entry("minecraft:end_crystal", java.math.BigInteger.valueOf(25_000)),
            // GEAR
            Map.entry("minecraft:obsidian", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:nether_star", java.math.BigInteger.valueOf(3_500)),
            // Crying Obsidian đã được thay bằng Obsidian trong GEAR.
            Map.entry("minecraft:glowstone", java.math.BigInteger.valueOf(4_000)),
            Map.entry("minecraft:totem_of_undying", java.math.BigInteger.valueOf(3_500)),
            Map.entry("minecraft:magma_cream", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:ender_eye", java.math.BigInteger.valueOf(2_500)),
            Map.entry("minecraft:ender_chest", java.math.BigInteger.valueOf(25_000)),
            Map.entry("minecraft:shulker_box", java.math.BigInteger.valueOf(15_000)),
            Map.entry("minecraft:experience_bottle", java.math.BigInteger.valueOf(5_000)),
            // NETHER
            Map.entry("minecraft:blaze_rod", java.math.BigInteger.valueOf(7_000)),
            Map.entry("minecraft:nether_wart", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:ender_pearl", java.math.BigInteger.valueOf(7_000)),
            // Fire Charge đã được thay bằng Totem of Undying trong GEAR.
            Map.entry("minecraft:ghast_tear", java.math.BigInteger.valueOf(30_000)),
            Map.entry("minecraft:quartz", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:soul_sand", java.math.BigInteger.valueOf(1_500)),
            Map.entry("minecraft:magma_block", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:respawn_anchor", java.math.BigInteger.valueOf(40_000))
        );
        boolean changed = false;
        if (!SHOP_PRICES.containsKey("minecraft:arrow")) { SHOP_PRICES.put("minecraft:arrow", java.math.BigInteger.valueOf(500)); changed = true; }
        if (SHOP_PRICES.remove("minecraft:crying_obsidian") != null) changed = true;
        if (SHOP_PRICES.remove("minecraft:fire_charge") != null) changed = true;
        if (!SHOP_PRICES.containsKey("minecraft:magma_cream")) { SHOP_PRICES.put("minecraft:magma_cream", java.math.BigInteger.valueOf(3_000)); changed = true; }
        if (!SHOP_PRICES.containsKey("minecraft:ender_eye")) { SHOP_PRICES.put("minecraft:ender_eye", java.math.BigInteger.valueOf(2_500)); changed = true; }
        if (!SHOP_PRICES.containsKey("minecraft:ender_pearl")) { SHOP_PRICES.put("minecraft:ender_pearl", java.math.BigInteger.valueOf(7_000)); changed = true; }
        // Chỉ hạ các giá trị cũ mặc định; không ghi đè giá do chủ shop tự chỉnh.
        Map<String, java.math.BigInteger> previousPrices = Map.ofEntries(
            Map.entry("minecraft:obsidian", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:nether_star", java.math.BigInteger.valueOf(30_000)),
            Map.entry("minecraft:crying_obsidian", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:glowstone", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:totem_of_undying", java.math.BigInteger.valueOf(30_000)),
            Map.entry("minecraft:ender_pearl", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:experience_bottle", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:blaze_rod", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:nether_wart", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:fire_charge", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:ghast_tear", java.math.BigInteger.valueOf(30_000)),
            Map.entry("minecraft:quartz", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:soul_sand", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:magma_block", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:respawn_anchor", java.math.BigInteger.valueOf(30_000))
        );
        Map<String, java.math.BigInteger> interimPrices = Map.ofEntries(
            Map.entry("minecraft:obsidian", java.math.BigInteger.valueOf(10_000)),
            Map.entry("minecraft:nether_star", java.math.BigInteger.valueOf(500_000)),
            Map.entry("minecraft:crying_obsidian", java.math.BigInteger.valueOf(15_000)),
            Map.entry("minecraft:glowstone", java.math.BigInteger.valueOf(4_000)),
            Map.entry("minecraft:totem_of_undying", java.math.BigInteger.valueOf(200_000)),
            Map.entry("minecraft:ender_pearl", java.math.BigInteger.valueOf(7_000)),
            Map.entry("minecraft:experience_bottle", java.math.BigInteger.valueOf(5_000)),
            Map.entry("minecraft:arrow", java.math.BigInteger.valueOf(500)),
            Map.entry("minecraft:blaze_rod", java.math.BigInteger.valueOf(7_000)),
            Map.entry("minecraft:nether_wart", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:ender_eye", java.math.BigInteger.valueOf(2_500)),
            Map.entry("minecraft:fire_charge", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:ghast_tear", java.math.BigInteger.valueOf(30_000)),
            Map.entry("minecraft:quartz", java.math.BigInteger.valueOf(2_000)),
            Map.entry("minecraft:soul_sand", java.math.BigInteger.valueOf(1_500)),
            Map.entry("minecraft:magma_block", java.math.BigInteger.valueOf(3_000)),
            Map.entry("minecraft:respawn_anchor", java.math.BigInteger.valueOf(40_000))
        );
        for (Map.Entry<String, java.math.BigInteger> entry : previousPrices.entrySet()) {
            java.math.BigInteger current = SHOP_PRICES.get(entry.getKey());
            if (entry.getValue().equals(current) || interimPrices.get(entry.getKey()).equals(current)) {
                SHOP_PRICES.put(entry.getKey(), defaults.get(entry.getKey()));
                changed = true;
            }
        }
        for (Map.Entry<String, java.math.BigInteger> entry : defaults.entrySet()) {
            if (!SHOP_PRICES.containsKey(entry.getKey())) {
                SHOP_PRICES.put(entry.getKey(), entry.getValue());
                changed = true;
            }
        }
        for (Map.Entry<String, java.math.BigInteger> entry : new ArrayList<>(SHOP_PRICES.entrySet())) {
            java.math.BigInteger current = entry.getValue();
            java.math.BigInteger adjusted = current.max(java.math.BigInteger.valueOf(500L))
                .min(java.math.BigInteger.valueOf(2_500L));
            if (!adjusted.equals(current)) {
                SHOP_PRICES.put(entry.getKey(), adjusted);
                changed = true;
            }
        }
        if (changed) saveMarket();
    }

    private static String shopCategory(String id) {
        String key = id.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("end_crystal") || key.endsWith(":respawn_anchor") || key.endsWith(":ender_eye") || key.endsWith(":magma_cream") || key.endsWith(":obsidian") || key.endsWith(":totem_of_undying") || key.endsWith(":arrow")) return "GEAR";
        if (key.endsWith(":ender_pearl") || key.endsWith(":golden_apple") || key.endsWith(":experience_bottle") || key.endsWith(":fishing_rod")) return "GEAR";
        if (key.contains("shard")) return "SHARD";
        if (key.contains("nether") || key.contains("blaze") || key.contains("quartz") || key.contains("ancient_debris") || key.contains("crimson") || key.contains("warped") || key.contains("ghast")) return "NETHER";
        if (key.contains("end") || key.contains("ender") || key.contains("shulker") || key.contains("chorus") || key.contains("dragon")) return "END";
        if (key.contains("bread") || key.contains("beef") || key.contains("pork") || key.contains("chicken") || key.contains("mutton") || key.contains("rabbit") || key.contains("fish") || key.contains("stew") || key.contains("apple") || key.contains("carrot") || key.contains("potato") || key.contains("melon") || key.contains("cookie") || key.contains("cake") || key.contains("pie")) return "FOOD";
        return "GEAR";
    }

    private static int buyShopItem(ServerPlayerEntity player, String id, long quantity) {
        Identifier identifier = Identifier.tryParse(id);
        Item item = identifier == null ? null : Registries.ITEM.get(identifier);
        String canonicalId = item == null || item == Items.AIR ? null : Registries.ITEM.getId(item).toString();
        java.math.BigInteger unitPrice = canonicalId == null ? null : SHOP_PRICES.get(canonicalId);
        if (item == null || item == net.minecraft.item.Items.AIR || unitPrice == null || quantity < 1 || quantity > 2304) {
            player.sendMessage(Text.literal("§cVật phẩm không có trong shop hoặc số lượng không hợp lệ."));
            return 0;
        }
        java.math.BigInteger total = unitPrice.multiply(java.math.BigInteger.valueOf(quantity));
        Account a = account(player);
        if (a.money.compareTo(total) < 0) { player.sendMessage(Text.literal("§cKhông đủ tiền. Cần " + format(total) + ".")); return 0; }
        if (!canFit(player, item, (int) quantity)) {
            player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền."));
            return 0;
        }
        ItemStack stack = new ItemStack(item, (int) quantity);
        if (!player.getInventory().insertStack(stack) || !stack.isEmpty()) {
            player.sendMessage(Text.literal("§cKhông thể thêm vật phẩm vào túi đồ. Bạn chưa bị trừ tiền."));
            return 0;
        }
        a.money = a.money.subtract(total);
        save();
        player.sendMessage(Text.literal("§aĐã mua " + quantity + "x " + canonicalId + " với giá " + format(total) + "."));
        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 1.0F);
        return 1;
    }

    private static int buyEventItem(ServerPlayerEntity player, long index, long quantity) {
        if (!eventShopOpen) { player.sendMessage(Text.literal("§cShop event hiện đang đóng cửa.")); return 0; }
        int i = (int) index - 1;
        if (i < 0 || i >= EVENT_ITEMS.size()) {
            player.sendMessage(Text.literal("§cVật phẩm không tồn tại."));
            return 0;
        }
        EventItem entry = EVENT_ITEMS.get(i);
        Identifier id = Identifier.tryParse(entry.itemId);
        Item item = id == null ? null : Registries.ITEM.get(id);
        if (item == null || item == net.minecraft.item.Items.AIR || quantity < 1 || quantity > 2304 || quantity > entry.stock) {
            player.sendMessage(Text.literal("§cVật phẩm không hợp lệ hoặc số lượng vượt quá tồn kho (" + entry.stock + ")."));
            return 0;
        }
        java.math.BigInteger total = entry.price.multiply(java.math.BigInteger.valueOf(quantity));
        Account a = account(player);
        if (a.money.compareTo(total) < 0) {
            player.sendMessage(Text.literal("§cKhông đủ tiền. Cần " + format(total) + "."));
            return 0;
        }
        if (!canFit(player, item, (int) quantity)) {
            player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền."));
            return 0;
        }
        ItemStack stack = new ItemStack(item, (int) quantity);
        if (!player.getInventory().insertStack(stack) || !stack.isEmpty()) {
            player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền."));
            return 0;
        }
        a.money = a.money.subtract(total);
        entry.stock -= (int) quantity;
        save();
        saveEventShop();
        player.sendMessage(Text.literal("§aĐã mua " + quantity + "x " + entry.itemId + " với giá " + format(total) + ". §7Còn " + entry.stock + " món."));
        return 1;
    }

    private static Path eventShopFile() { return server.getRunDirectory().resolve("config/kingmode-event-shop.json"); }
    private static synchronized void loadEventShop() {
        try {
            Path file = eventShopFile();
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                List<EventItem> loaded = GSON.fromJson(Files.readString(file), new TypeToken<List<EventItem>>(){}.getType());
                EVENT_ITEMS.clear();
                if (loaded != null) {
                    for (EventItem entry : loaded) if (entry.stock == null) entry.stock = 64;
                    EVENT_ITEMS.addAll(loaded);
                }
            }
            Path state = eventShopStateFile();
            if (Files.exists(state)) eventShopOpen = Boolean.parseBoolean(Files.readString(state).trim());
        } catch (Exception e) { System.err.println("[KingMode] Could not load event shop: " + e.getMessage()); }
    }
    private static Path eventShopStateFile() { return server.getRunDirectory().resolve("config/kingmode-event-shop-open.txt"); }
    private static synchronized void saveEventShopState() {
        if (server == null) return;
        try { Path file = eventShopStateFile(); Files.createDirectories(file.getParent()); Files.writeString(file, Boolean.toString(eventShopOpen)); }
        catch (Exception e) { System.err.println("[KingMode] Could not save event shop state: " + e.getMessage()); }
    }
    private static synchronized void saveEventShop() {
        if (server == null) return;
        try {
            Path file = eventShopFile();
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            Files.writeString(temp, GSON.toJson(EVENT_ITEMS));
            try { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception e) { System.err.println("[KingMode] Could not save event shop: " + e.getMessage()); }
    }

    private static java.math.BigInteger getSellUnitPrice(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() == Items.AIR) return null;
        String id = Registries.ITEM.getId(stack.getItem()).toString();
        String key = id.toLowerCase(java.util.Locale.ROOT);
        if (key.contains("air") || key.contains("barrier") || key.contains("command_block") || key.contains("structure_void")) return null;
        java.math.BigInteger base = SELL_PRICES.get(id);
        if (base == null || base.signum() <= 0) {
            if (key.contains("netherite") || key.contains("elytra") || key.contains("totem") || key.contains("dragon_egg")) base = java.math.BigInteger.valueOf(25_000);
            else if (key.contains("diamond") || key.contains("emerald") || key.contains("ancient_debris") || key.contains("nether_star")) base = java.math.BigInteger.valueOf(5_000);
            else if (key.contains("gold") || key.contains("iron") || key.contains("amethyst") || key.contains("ender") || key.contains("shulker")) base = java.math.BigInteger.valueOf(1_000);
            else if (key.contains("copper") || key.contains("redstone") || key.contains("lapis") || key.contains("quartz") || key.contains("blaze")) base = java.math.BigInteger.valueOf(300);
            else if (key.contains("stone") || key.contains("wood") || key.contains("log") || key.contains("planks") || key.contains("dirt") || key.contains("sand") || key.contains("gravel")) base = java.math.BigInteger.valueOf(50);
            else base = java.math.BigInteger.valueOf(100);
        }
        // Never let selling to the system be more profitable than buying from the shop.
        java.math.BigInteger shopPrice = SHOP_PRICES.get(id);
        if (shopPrice != null && shopPrice.signum() > 0) {
            java.math.BigInteger ceiling = shopPrice.multiply(java.math.BigInteger.valueOf(40)).divide(java.math.BigInteger.valueOf(100));
            if (ceiling.signum() < 1) ceiling = java.math.BigInteger.ONE;
            if (base.compareTo(ceiling) > 0) base = ceiling;
        }
        return base;
    }

    private static java.math.BigInteger parsePositiveMoney(String raw) { try { java.math.BigInteger n = new java.math.BigInteger(raw); return n.signum() > 0 ? n : null; } catch (NumberFormatException ex) { return null; } }
    private static String format(long n) { return format(java.math.BigInteger.valueOf(n)); }
    private static String format(java.math.BigInteger n) {
        if (n == null) return "0";
        java.math.BigInteger abs = n.abs();
        java.math.BigInteger thousand = java.math.BigInteger.valueOf(1_000L);
        java.math.BigInteger million = java.math.BigInteger.valueOf(1_000_000L);
        java.math.BigInteger billion = java.math.BigInteger.valueOf(1_000_000_000L);
        java.math.BigInteger trillion = java.math.BigInteger.valueOf(1_000_000_000_000L);
        java.math.BigInteger divisor;
        String suffix;
        if (abs.compareTo(trillion) >= 0) { divisor = trillion; suffix = "T"; }
        else if (abs.compareTo(billion) >= 0) { divisor = billion; suffix = "B"; }
        else if (abs.compareTo(million) >= 0) { divisor = million; suffix = "M"; }
        else if (abs.compareTo(thousand) >= 0) { divisor = thousand; suffix = "K"; }
        else return n.toString();
        java.math.BigDecimal value = new java.math.BigDecimal(n).divide(new java.math.BigDecimal(divisor), 1, java.math.RoundingMode.DOWN).stripTrailingZeros();
        return value.toPlainString() + suffix;
    }

    private static Path dataFile() { return server.getRunDirectory().resolve("config/kingmode-data.json"); }
    private static synchronized void load() {
        try {
            Path file = dataFile();
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                Map<String, Account> loaded = GSON.fromJson(Files.readString(file), DATA_TYPE);
                if (loaded != null) loaded.forEach((id, a) -> ACCOUNTS.put(UUID.fromString(id), a));
            }
        } catch (Exception e) { System.err.println("[KingMode] Could not load data: " + e.getMessage()); }
    }
    private static synchronized boolean save() {
        if (server == null) return false;
        try {
            Map<String, Account> out = new ConcurrentHashMap<>();
            ACCOUNTS.forEach((id, a) -> out.put(id.toString(), a));
            Path file = dataFile();
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            Files.writeString(temp, GSON.toJson(out));
            try { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (Exception e) { System.err.println("[KingMode] Could not save data: " + e.getMessage()); return false; }
    }
}
