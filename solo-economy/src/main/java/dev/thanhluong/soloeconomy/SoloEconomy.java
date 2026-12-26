package dev.thanhluong.soloeconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.util.ActionResult;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import java.util.Random;
import java.util.Set;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import static net.minecraft.server.command.CommandManager.literal;

public final class SoloEconomy implements ModInitializer {
    public static final String MOD_ID = "solo_economy";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);
    private static EconomyData economy;
    private static int hudSyncTicks;
    private static final Map<UUID, PendingTeleport> pendingTeleports = new HashMap<>();
    private static final class PendingTeleport {
        final String type;
        int ticks = 100;
        PendingTeleport(String type) { this.type = type; }
    }

    private static MinecraftServer serverOf(ServerPlayerEntity player) {
        return ((ServerWorld) player.getEntityWorld()).getServer();
    }

    private static boolean enabled(ServerPlayerEntity player) {
        return serverOf(player).isSingleplayer();
    }

    @Override public void onInitialize() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !enabled(player) || economy == null) return true;
            final long reviveCost = 100_000L;
            if (economy.charge(player.getUuid(), reviveCost)) {
                economy.save(serverOf(player));
                player.sendMessage(Text.literal("Đã trả 100.000 VND để hồi sinh.").formatted(Formatting.GOLD), false);
                return true;
            }
            player.setHealth(1.0F);
            player.sendMessage(Text.literal("Không đủ 100.000 VND để hồi sinh. Cái chết đã bị hủy; hãy kiếm thêm VND.").formatted(Formatting.RED), false);
            return false;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !serverPlayer.getEntityWorld().getServer().isSingleplayer() || economy == null) {
                return ActionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            if (world.getBlockState(pos).createScreenHandlerFactory(world, pos) == null) return ActionResult.PASS;
            final long openCost = 5_000L;
            if (!economy.charge(serverPlayer.getUuid(), openCost)) {
                serverPlayer.sendMessage(Text.literal("Không đủ 5.000 VND để mở rương/container.").formatted(Formatting.RED), false);
                return ActionResult.FAIL;
            }
            economy.save(serverPlayer.getEntityWorld().getServer());
            serverPlayer.sendMessage(Text.literal("Đã trả 5.000 VND để mở.").formatted(Formatting.GOLD), true);
            return ActionResult.PASS;
        });
        PayloadTypeRegistry.playS2C().register(MenuPayload.ID, MenuPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HudPayload.ID, HudPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TradePayload.ID, TradePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BlockPurchasePayload.ID, BlockPurchasePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BlockPurchasePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            MinecraftServer server = serverOf(player);
            if (!server.isSingleplayer() || economy == null) return;
            BlockPos pos = new BlockPos(payload.x(), payload.y(), payload.z());
            ServerWorld world = (ServerWorld) player.getEntityWorld();
            if (!world.isInBuildLimit(pos) || player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 36.0) return;
            int price = PriceCatalog.blockSellPrice(world.getBlockState(pos).getBlock());
            if (price <= 0) return;
            if (!economy.charge(player.getUuid(), price)) {
                player.sendMessage(Text.literal("Không đủ VND để đào khối này.").formatted(Formatting.RED), false);
                return;
            }
            if (!player.interactionManager.tryBreakBlock(pos)) {
                economy.credit(player.getUuid(), price);
                player.sendMessage(Text.literal("Không thể đào khối; VND đã được hoàn lại.").formatted(Formatting.YELLOW), false);
                return;
            }
            economy.save(server);
            player.sendMessage(Text.literal("Đã thanh toán " + price + " VND.").formatted(Formatting.GOLD), true);
        });
        ServerPlayNetworking.registerGlobalReceiver(TradePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            MinecraftServer server = serverOf(player);
            if (!server.isSingleplayer() || economy == null) return;
            if (payload.sell() && payload.itemId().equals("*")) {
                long total = 0L;
                int soldStacks = 0;
                for (int slot = 0; slot < player.getInventory().getMainStacks().size(); slot++) {
                    ItemStack stack = player.getInventory().getMainStacks().get(slot);
                    if (stack.isEmpty() || PriceCatalog.sellPrice(stack.getItem()) <= 0) continue;
                    total += PriceCatalog.sellValue(stack);
                    soldStacks += stack.getCount();
                    player.getInventory().setStack(slot, ItemStack.EMPTY);
                }
                if (soldStacks == 0) {
                    player.sendMessage(Text.literal("Không có vật phẩm để bán.").formatted(Formatting.RED), false);
                    return;
                }
                economy.credit(player.getUuid(), total);
                economy.save(server);
                player.sendMessage(Text.literal("Đã bán toàn bộ " + soldStacks + " vật phẩm, nhận " + total + " VND.")
                        .formatted(Formatting.GREEN), false);
                return;
            }
            String rawId = payload.itemId();
            Identifier id = Identifier.tryParse(rawId);
            if (id == null || !Registries.ITEM.containsId(id)) return;
            Item item = Registries.ITEM.get(id);
            int count = Math.max(1, Math.min(1000000, payload.count()));
            int unit = payload.sell() ? PriceCatalog.sellPrice(item) : PriceCatalog.buyPrice(item);
            if (unit <= 0) return;

            if (payload.sell()) {
                int available = 0;
                for (ItemStack stack : player.getInventory().getMainStacks()) {
                    if (!stack.isEmpty() && stack.isOf(item)) available += stack.getCount();
                }
                if (available < count) {
                    player.sendMessage(Text.literal("Không đủ vật phẩm trong túi để bán.").formatted(Formatting.RED), false);
                    return;
                }
                int remaining = count;
                long total = 0L;
                for (int slot = 0; slot < player.getInventory().getMainStacks().size() && remaining > 0; slot++) {
                    ItemStack stack = player.getInventory().getMainStacks().get(slot);
                    if (!stack.isEmpty() && stack.isOf(item)) {
                        int take = Math.min(remaining, stack.getCount());
                        ItemStack portion = stack.copy();
                        portion.setCount(take);
                        total += PriceCatalog.sellValue(portion);
                        stack.decrement(take);
                        remaining -= take;
                    }
                }
                economy.credit(player.getUuid(), total);
                player.sendMessage(Text.literal("Đã bán " + count + " " + item.getName().getString() + " nhận " + total + " VND.")
                        .formatted(Formatting.GREEN), false);
            } else {
                int capacity = 0;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (stack.isEmpty()) capacity += item.getMaxCount();
                    else if (stack.isOf(item)) capacity += item.getMaxCount() - stack.getCount();
                }
                if (capacity < count) {
                    player.sendMessage(Text.literal("Túi đồ không đủ chỗ; chưa trừ VND.").formatted(Formatting.RED), false);
                    return;
                }
                long total = (long) unit * count;
                if (!economy.charge(player.getUuid(), total)) {
                    player.sendMessage(Text.literal("Không đủ VND.").formatted(Formatting.RED), false);
                    return;
                }
                ItemStack bought = new ItemStack(item, count);
                if (!player.getInventory().insertStack(bought) || !bought.isEmpty()) {
                    economy.credit(player.getUuid(), total);
                    player.sendMessage(Text.literal("Giao dịch đã hoàn tiền vì không thể thêm vật phẩm.").formatted(Formatting.RED), false);
                    return;
                }
                player.sendMessage(Text.literal("Đã mua " + count + " " + item.getName().getString() + " với giá " + total + " VND.")
                        .formatted(Formatting.GREEN), false);
            }
            economy.save(server);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            economy = EconomyData.load(server);
            LOGGER.info("VNG BUY data loaded for world {}", server.getSaveProperties().getLevelName());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (economy != null) economy.save(server); });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            if (economy == null || !server.isSingleplayer()) return;
            if (economy.markWelcomed(player.getUuid())) {
                ServerPlayNetworking.send(player, new MenuPayload("welcome", economy.balance(player.getUuid())));
                economy.save(server);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickPendingTeleports(server);
            if (economy == null || !server.isSingleplayer()) return;
            hudSyncTicks++;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!player.getEntityWorld().isDebugWorld()) economy.addPlayTick(player.getUuid());
                if (hudSyncTicks % 20 == 0) {
                    ServerPlayNetworking.send(player, new HudPayload(
                            economy.balance(player.getUuid()), economy.playTicks(player.getUuid()),
                            server.getPlayerManager().getPlayerList().size()));
                }
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(literal("money").executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player) || economy == null) return 0;
                if (!enabled(player)) return 0;
                player.sendMessage(Text.literal("Số dư: " + String.format("%,d", economy.balance(player.getUuid())).replace(',', '.') + " VND").formatted(Formatting.GOLD), false);
                return 1;
            }));
            dispatcher.register(literal("sell").executes(ctx -> openMenu(ctx.getSource().getEntity(), "sell")));
            dispatcher.register(literal("shop").executes(ctx -> openMenu(ctx.getSource().getEntity(), "shop")));
            dispatcher.register(literal("rtp").executes(ctx -> scheduleTeleport(ctx.getSource().getEntity(), "rtp")));
            dispatcher.register(literal("sethome").executes(ctx -> setHome(ctx.getSource().getEntity())));
            dispatcher.register(literal("home").executes(ctx -> scheduleTeleport(ctx.getSource().getEntity(), "home")));
            dispatcher.register(literal("delhome").executes(ctx -> deleteHome(ctx.getSource().getEntity())));
        });
    }

    private static int scheduleTeleport(net.minecraft.entity.Entity entity, String type) {
        if (!(entity instanceof ServerPlayerEntity player) || !enabled(player) || economy == null) return 0;
        if (type.equals("home") && economy.home(player.getUuid()) == null) {
            player.sendMessage(Text.literal("Bạn chưa đặt nhà. Dùng /sethome trước nhé.").formatted(Formatting.RED), false);
            return 0;
        }
        pendingTeleports.put(player.getUuid(), new PendingTeleport(type));
        player.sendMessage(Text.literal("Đang chuẩn bị dịch chuyển... Bạn sẽ được dịch chuyển sau 5 giây.").formatted(Formatting.YELLOW), false);
        return 1;
    }

    private static int setHome(net.minecraft.entity.Entity entity) {
        if (!(entity instanceof ServerPlayerEntity player) || !enabled(player) || economy == null) return 0;
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        economy.setHome(player.getUuid(), new EconomyData.HomeData(world.getRegistryKey().getValue().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch()));
        economy.save(serverOf(player));
        player.sendMessage(Text.literal("Đã lưu vị trí nhà! Dùng /home để quay về, /delhome để xóa.").formatted(Formatting.GREEN), false);
        return 1;
    }

    private static int deleteHome(net.minecraft.entity.Entity entity) {
        if (!(entity instanceof ServerPlayerEntity player) || !enabled(player) || economy == null) return 0;
        pendingTeleports.remove(player.getUuid());
        if (!economy.removeHome(player.getUuid())) {
            player.sendMessage(Text.literal("Bạn chưa có nhà để xóa.").formatted(Formatting.RED), false);
            return 0;
        }
        economy.save(serverOf(player));
        player.sendMessage(Text.literal("Đã xóa vị trí nhà.").formatted(Formatting.GREEN), false);
        return 1;
    }

    private static void tickPendingTeleports(MinecraftServer server) {
        if (!server.isSingleplayer()) { pendingTeleports.clear(); return; }
        Iterator<Map.Entry<UUID, PendingTeleport>> iterator = pendingTeleports.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, PendingTeleport> entry = iterator.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) { iterator.remove(); continue; }
            PendingTeleport pending = entry.getValue();
            pending.ticks--;
            if (pending.ticks > 0) continue;
            iterator.remove();
            if (pending.type.equals("rtp")) {
                randomTeleport(player);
                continue;
            }
            EconomyData.HomeData home = economy == null ? null : economy.home(player.getUuid());
            if (home == null) {
                player.sendMessage(Text.literal("Không tìm thấy vị trí nhà đã lưu.").formatted(Formatting.RED), false);
                continue;
            }
            Identifier dimensionId = Identifier.tryParse(home.dimension);
            if (dimensionId == null) {
                player.sendMessage(Text.literal("Dữ liệu nhà không hợp lệ.").formatted(Formatting.RED), false);
                continue;
            }
            ServerWorld targetWorld = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, dimensionId));
            if (targetWorld == null) {
                player.sendMessage(Text.literal("Không thể tìm thấy thế giới chứa nhà đã lưu.").formatted(Formatting.RED), false);
                continue;
            }
            player.teleport(targetWorld, home.x, home.y, home.z, Set.of(), home.yaw, home.pitch, true);
            player.sendMessage(Text.literal("Đã dịch chuyển về nhà!").formatted(Formatting.GREEN), false);
        }
    }

    private static int randomTeleport(net.minecraft.entity.Entity entity) {
        if (!(entity instanceof ServerPlayerEntity player) || !enabled(player)) return 0;
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Random random = new Random();
        BlockPos origin = player.getBlockPos();
        // Only inspect chunks that are already loaded. Avoid synchronous generation of distant chunks.
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = origin.getX() + random.nextInt(513) - 256;
            int z = origin.getZ() + random.nextInt(513) - 256;
            if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;

            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos head = feet.up();
            BlockPos floor = feet.down();
            if (!world.isInBuildLimit(feet) || !world.getWorldBorder().contains(feet)) continue;
            if (!world.getBlockState(feet).isAir() || !world.getBlockState(head).isAir()) continue;
            var floorState = world.getBlockState(floor);
            if (!floorState.isSolidBlock(world, floor) || !floorState.getFluidState().isEmpty()) continue;

            player.teleport(world, x + 0.5, y, z + 0.5, Set.of(), player.getYaw(), player.getPitch(), true);
            player.sendMessage(Text.literal("Đã dịch chuyển ngẫu nhiên đến X: " + x + " Z: " + z).formatted(Formatting.GREEN), false);
            return 1;
        }
        player.sendMessage(Text.literal("Không tìm thấy điểm an toàn trong khu vực chunk đã tải. Hãy di chuyển tới nơi khác rồi thử /rtp lại.").formatted(Formatting.RED), false);
        return 0;
    }

    private static int openMenu(net.minecraft.entity.Entity entity, String menu) {
        if (!(entity instanceof ServerPlayerEntity player) || economy == null || !enabled(player)) return 0;
        ServerPlayNetworking.send(player, new MenuPayload(menu, economy.balance(player.getUuid())));
        return 1;
    }
}
