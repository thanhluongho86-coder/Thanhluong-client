package com.kingmode;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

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
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> save());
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
                    ServerPlayerEntity to = server == null ? null : server.getPlayerManager().getPlayer(UUID.fromString(targetId));
                    if (targetId == null || targetId.isBlank() || to == null) {
                        from.sendMessage(Text.literal("§cKhông có người chơi nào để trả lời."));
                        return 0;
                    }
                    String message = StringArgumentType.getString(ctx, "message");
                    account(to).lastMessageFrom = from.getUuid().toString();
                    from.sendMessage(Text.literal("§d[me → " + to.getName().getString() + "] §f" + message));
                    to.sendMessage(Text.literal("§d[" + from.getName().getString() + " → me] §f" + message));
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
                    p.teleport(p.getServerWorld(), pos[0], pos[1], pos[2], java.util.Set.of(), (float)pos[3], (float)pos[4], false);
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
