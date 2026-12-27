package com.kingmode;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class KingModeServer implements ModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type DATA_TYPE = new TypeToken<Map<String, Account>>(){}.getType();
    private static final Map<UUID, Account> ACCOUNTS = new ConcurrentHashMap<>();
    private static MinecraftServer server;
    private static final List<EventItem> EVENT_ITEMS = new ArrayList<>();
    private static boolean eventShopOpen = true;
    private static final String EVENT_SHOP_OWNER = "MEO_NE208";
    private static final Map<UUID, TeleportRequest> TPA_REQUESTS = new ConcurrentHashMap<>();
    private static long playtimeTickCounter = 0L;
    private static long autosaveTickCounter = 0L;

    private static final class TeleportRequest {
        final UUID requester;
        final long expiresAt;
        TeleportRequest(UUID requester) { this.requester = requester; this.expiresAt = System.currentTimeMillis() + 60_000L; }
    }

    private static final class EventItem {
        String itemId;
        long price;
        EventItem(String itemId, long price) { this.itemId = itemId; this.price = price; }
    }

    private static final class Account {
        long money = 10_000_000L;
        long shards = 0L;
        long kills = 0L;
        long deaths = 0L;
        long keys = 0L;
        long playedSeconds = 0L;
        String team = "None";
        Map<String, double[]> homes = new ConcurrentHashMap<>();
        String lastMessageFrom = "";
    }

    private static Account account(ServerPlayerEntity player) {
        return ACCOUNTS.computeIfAbsent(player.getUuid(), id -> new Account());
    }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); loadEventShop(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { save(); saveEventShop(); TPA_REQUESTS.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { TPA_REQUESTS.entrySet().removeIf(e -> e.getValue().expiresAt < System.currentTimeMillis()); if (++playtimeTickCounter >= 20L) { playtimeTickCounter = 0L; for (ServerPlayerEntity online : s.getPlayerManager().getPlayerList()) { account(online).playedSeconds++; } } if (++autosaveTickCounter >= 1200L) { autosaveTickCounter = 0L; save(); } });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            account(newPlayer).deaths++;
            save();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("balance").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                p.sendMessage(Text.literal("§6KingMode §8» §eSố dư: §a" + format(account(p).money) + " VND"));
                return 1;
            }));
            dispatcher.register(CommandManager.literal("pay")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                .then(CommandManager.argument("amount", LongArgumentType.longArg(1))
                .executes(ctx -> {
                    ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                    ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                    long amount = LongArgumentType.getLong(ctx, "amount");
                    Account a = account(from);
                    if (from.getUuid().equals(to.getUuid()) || a.money < amount) {
                        from.sendMessage(Text.literal("§cKhông thể chuyển tiền: số dư không đủ hoặc người nhận không hợp lệ."));
                        return 0;
                    }
                    a.money -= amount; account(to).money += amount; save();
                    from.sendMessage(Text.literal("§aĐã chuyển " + format(amount) + " VND cho " + to.getName().getString() + "."));
                    to.sendMessage(Text.literal("§aBạn nhận được " + format(amount) + " VND từ " + from.getName().getString() + "."));
                    return 1;
                }))));
            dispatcher.register(CommandManager.literal("msg")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                .then(CommandManager.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                    ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                    ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                    String message = StringArgumentType.getString(ctx, "message");
                    if (from.getUuid().equals(to.getUuid())) return 0;
                    account(from).lastMessageFrom = to.getUuid().toString();
                    account(to).lastMessageFrom = from.getUuid().toString();
                    from.sendMessage(Text.literal("§d[me → " + to.getName().getString() + "] §f" + message));
                    to.sendMessage(Text.literal("§d[" + from.getName().getString() + " → me] §f" + message));
                    return 1;
                }))));
            dispatcher.register(CommandManager.literal("r")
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
            dispatcher.register(CommandManager.literal("shop")
                .then(CommandManager.literal("event")
                    .executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        p.sendMessage(Text.literal("§6§lKINGMODE §eEVENT SHOP"));
                        if (!eventShopOpen) {
                            p.sendMessage(Text.literal("§cShop event hiện đang đóng cửa."));
                            return 1;
                        }
                        if (EVENT_ITEMS.isEmpty()) {
                            p.sendMessage(Text.literal("§eChưa có sự kiện nào!"));
                        } else {
                            p.sendMessage(Text.literal("§7Chọn vật phẩm bên dưới để mua:"));
                            for (int i = 0; i < EVENT_ITEMS.size(); i++) {
                                EventItem it = EVENT_ITEMS.get(i);
                                Text option = Text.literal("§e" + (i + 1) + ". §f" + it.itemId + " §8- §a" + format(it.price) + " VND §8[§aMUA§8]")
                                    .styled(style -> style.withClickEvent(new net.minecraft.text.ClickEvent.RunCommand("/shop event purchase " + (i + 1))));
                                p.sendMessage(option);
                            }
                        }
                        return 1;
                    })
                    .then(CommandManager.literal("purchase")
                        .then(CommandManager.argument("index", LongArgumentType.longArg(1))
                            .executes(ctx -> buyEventItem(ctx.getSource().getPlayerOrThrow(), LongArgumentType.getLong(ctx, "index"), 1))
                            .then(CommandManager.argument("quantity", LongArgumentType.longArg(1, 64))
                                .executes(ctx -> buyEventItem(ctx.getSource().getPlayerOrThrow(), LongArgumentType.getLong(ctx, "index"), LongArgumentType.getLong(ctx, "quantity"))))))
                    .then(CommandManager.literal("add")
                        .then(CommandManager.argument("item_id", StringArgumentType.word())
                            .then(CommandManager.argument("price", LongArgumentType.longArg(1))
                                .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                                .executes(ctx -> {
                                    String id = StringArgumentType.getString(ctx, "item_id");
                                    Identifier identifier = Identifier.tryParse(id);
                                    Item item = identifier == null ? null : Registries.ITEM.get(identifier);
                                    if (item == null || item == net.minecraft.item.Items.AIR) {
                                        ctx.getSource().sendError(Text.literal("Item ID không hợp lệ."));
                                        return 0;
                                    }
                                    EVENT_ITEMS.add(new EventItem(id, LongArgumentType.getLong(ctx, "price")));
                                    saveEventShop();
                                    ctx.getSource().sendFeedback(() -> Text.literal("§aĐã thêm " + id + " vào shop event."), true);
                                    return 1;
                                }))))
                    .then(CommandManager.literal("remove")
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
                            }))))
                    .then(CommandManager.literal("on")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .executes(ctx -> { eventShopOpen = true; saveEventShopState(); ctx.getSource().sendFeedback(() -> Text.literal("§aĐã mở shop event."), true); return 1; }))
                    .then(CommandManager.literal("off")
                        .requires(src -> src.getName().equalsIgnoreCase(EVENT_SHOP_OWNER))
                        .executes(ctx -> { eventShopOpen = false; saveEventShopState(); ctx.getSource().sendFeedback(() -> Text.literal("§cĐã đóng shop event."), true); return 1; })));
            dispatcher.register(CommandManager.literal("tpa")
                .then(CommandManager.argument("player", net.minecraft.command.argument.EntityArgumentType.player())
                    .executes(ctx -> {
                        ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
                        ServerPlayerEntity to = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "player");
                        if (from.getUuid().equals(to.getUuid())) {
                            from.sendMessage(Text.literal("§cBạn không thể gửi yêu cầu TPA cho chính mình."));
                            return 0;
                        }
                        TPA_REQUESTS.put(to.getUuid(), new TeleportRequest(from.getUuid()));
                        from.sendMessage(Text.literal("§aĐã gửi yêu cầu dịch chuyển đến " + to.getName().getString() + "."));
                        to.sendMessage(Text.literal("§e" + from.getName().getString() + " muốn dịch chuyển đến bạn. Dùng §a/tpaccept §ehoặc §c/tpdeny§e. Yêu cầu hết hạn sau 60 giây."));
                        return 1;
                    })));
            dispatcher.register(CommandManager.literal("tpaccept").executes(ctx -> {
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
                requester.teleport(server, server.getWorld(target.getWorld().getRegistryKey()), target.getX(), target.getY(), target.getZ(), java.util.Set.of(), target.getYaw(), target.getPitch());
                requester.sendMessage(Text.literal("§aYêu cầu TPA đã được chấp nhận."));
                target.sendMessage(Text.literal("§aĐã chấp nhận yêu cầu TPA của " + requester.getName().getString() + "."));
                return 1;
            }));
            dispatcher.register(CommandManager.literal("tpdeny").executes(ctx -> {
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
            dispatcher.register(CommandManager.literal("tpcancel").executes(ctx -> {
                ServerPlayerEntity requester = ctx.getSource().getPlayerOrThrow();
                boolean removed = TPA_REQUESTS.entrySet().removeIf(e -> e.getValue().requester.equals(requester.getUuid()));
                requester.sendMessage(Text.literal(removed ? "§aĐã hủy yêu cầu TPA." : "§cBạn không có yêu cầu TPA đang chờ."));
                return removed ? 1 : 0;
            }));
            dispatcher.register(CommandManager.literal("team")
                .then(CommandManager.literal("create")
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
                .then(CommandManager.literal("join")
                    .then(CommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        String name = StringArgumentType.getString(ctx, "name");
                        if (!account(p).team.equals("None")) {
                            p.sendMessage(Text.literal("§cBạn đang ở trong một team. Hãy /team leave trước."));
                            return 0;
                        }
                        boolean exists = ACCOUNTS.values().stream().anyMatch(a -> a.team.equalsIgnoreCase(name));
                        if (!exists) {
                            p.sendMessage(Text.literal("§cTeam không tồn tại."));
                            return 0;
                        }
                        account(p).team = name;
                        save();
                        p.sendMessage(Text.literal("§aBạn đã tham gia team " + name + "."));
                        return 1;
                    })))
                .then(CommandManager.literal("leave").executes(ctx -> {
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
                .then(CommandManager.literal("info").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    String team = account(p).team;
                    long members = team.equals("None") ? 0 : ACCOUNTS.values().stream().filter(a -> a.team.equalsIgnoreCase(team)).count();
                    p.sendMessage(Text.literal("§6KingMode §8» §fTeam: §e" + team + (team.equals("None") ? "" : " §7(" + members + " thành viên)")));
                    return 1;
                })));
            dispatcher.register(CommandManager.literal("shard").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                p.sendMessage(Text.literal("§bKingMode §8» §fShard: §d" + account(p).shards));
                return 1;
            }));
            dispatcher.register(CommandManager.literal("sethome")
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 3)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    account(p).homes.put("home" + slot, new double[]{p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch()});
                    save();
                    p.sendMessage(Text.literal("§aĐã lưu nhà số " + slot + "."));
                    return 1;
                })));
            dispatcher.register(CommandManager.literal("home")
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 3)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    double[] pos = account(p).homes.get("home" + slot);
                    if (pos == null) { p.sendMessage(Text.literal("§cÔ nhà này chưa được lưu.")); return 0; }
                    p.teleport(p.getServer(), p.getServer().getWorld(p.getWorld().getRegistryKey()), pos[0], pos[1], pos[2], java.util.Set.of(), (float)pos[3], (float)pos[4]);
                    p.sendMessage(Text.literal("§aĐã dịch chuyển về nhà số " + slot + "."));
                    return 1;
                })));
            dispatcher.register(CommandManager.literal("delhome")
                .then(CommandManager.argument("slot", LongArgumentType.longArg(1, 3)).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    long slot = LongArgumentType.getLong(ctx, "slot");
                    if (account(p).homes.remove("home" + slot) == null) return 0;
                    save(); p.sendMessage(Text.literal("§aĐã xóa nhà số " + slot + ".")); return 1;
                })));
        });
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
        if (item == null || item == net.minecraft.item.Items.AIR || quantity < 1 || quantity > item.getMaxCount()) {
            player.sendMessage(Text.literal("§cVật phẩm hoặc số lượng không hợp lệ."));
            return 0;
        }
        long total;
        try { total = Math.multiplyExact(entry.price, quantity); }
        catch (ArithmeticException ex) { player.sendMessage(Text.literal("§cTổng giá quá lớn.")); return 0; }
        Account a = account(player);
        if (a.money < total) {
            player.sendMessage(Text.literal("§cKhông đủ tiền. Cần " + format(total) + " VND."));
            return 0;
        }
        if (player.getInventory().getEmptySlot() < 0) {
            player.sendMessage(Text.literal("§cTúi đồ cần ít nhất một ô trống. Bạn chưa bị trừ tiền."));
            return 0;
        }
        ItemStack stack = new ItemStack(item, (int) quantity);
        if (!player.getInventory().insertStack(stack) || !stack.isEmpty()) {
            player.sendMessage(Text.literal("§cTúi đồ không đủ chỗ. Bạn chưa bị trừ tiền."));
            return 0;
        }
        a.money -= total;
        save();
        player.sendMessage(Text.literal("§aĐã mua " + quantity + "x " + entry.itemId + " với giá " + format(total) + " VND."));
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
                if (loaded != null) EVENT_ITEMS.addAll(loaded);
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
            Files.writeString(file, GSON.toJson(EVENT_ITEMS));
        } catch (Exception e) { System.err.println("[KingMode] Could not save event shop: " + e.getMessage()); }
    }

    private static String format(long n) { return String.format("%,d", n).replace(',', '.'); }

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
    private static synchronized void save() {
        if (server == null) return;
        try {
            Map<String, Account> out = new ConcurrentHashMap<>();
            ACCOUNTS.forEach((id, a) -> out.put(id.toString(), a));
            Path file = dataFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(out));
        } catch (Exception e) { System.err.println("[KingMode] Could not save data: " + e.getMessage()); }
    }
}
