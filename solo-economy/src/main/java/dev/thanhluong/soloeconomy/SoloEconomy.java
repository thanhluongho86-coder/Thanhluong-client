package dev.thanhluong.soloeconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import static net.minecraft.server.command.CommandManager.literal;

public final class SoloEconomy implements ModInitializer {
    public static final String MOD_ID = "solo_economy";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);
    private static EconomyData economy;
    private static int hudSyncTicks;

    private static MinecraftServer serverOf(ServerPlayerEntity player) {
        return ((ServerWorld) player.getEntityWorld()).getServer();
    }

    private static boolean enabled(ServerPlayerEntity player) {
        return serverOf(player).isSingleplayer();
    }

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(MenuPayload.ID, MenuPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HudPayload.ID, HudPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TradePayload.ID, TradePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TradePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            MinecraftServer server = serverOf(player);
            if (!server.isSingleplayer() || economy == null) return;
            String rawId = payload.itemId();
            Identifier id = Identifier.tryParse(rawId);
            if (id == null || !Registries.ITEM.containsId(id)) return;
            Item item = Registries.ITEM.get(id);
            int count = Math.max(1, Math.min(64, payload.count()));
            int unit = payload.sell() ? PriceCatalog.sellPrice(item) : PriceCatalog.buyPrice(item);
            if (unit <= 0) return;

            if (payload.sell()) {
                int available = 0;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (!stack.isEmpty() && stack.isOf(item)) available += stack.getCount();
                }
                if (available < count) {
                    player.sendMessage(Text.literal("Không đủ vật phẩm trong túi để bán.").formatted(Formatting.RED), false);
                    return;
                }
                int remaining = count;
                for (int i = 0; i < player.getInventory().size() && remaining > 0; i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (!stack.isEmpty() && stack.isOf(item)) {
                        int take = Math.min(remaining, stack.getCount());
                        stack.decrement(take);
                        remaining -= take;
                    }
                }
                long total = (long) unit * count;
                economy.credit(player.getUuid(), total);
                player.sendMessage(Text.literal("Đã bán " + count + " " + item.getName().getString() + " nhận " + total + " Coin.")
                        .formatted(Formatting.GREEN), false);
            } else {
                int capacity = 0;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (stack.isEmpty()) capacity += item.getMaxCount();
                    else if (stack.isOf(item)) capacity += item.getMaxCount() - stack.getCount();
                }
                if (capacity < count) {
                    player.sendMessage(Text.literal("Túi đồ không đủ chỗ; chưa trừ Coin.").formatted(Formatting.RED), false);
                    return;
                }
                long total = (long) unit * count;
                if (!economy.charge(player.getUuid(), total)) {
                    player.sendMessage(Text.literal("Không đủ Coin.").formatted(Formatting.RED), false);
                    return;
                }
                ItemStack bought = new ItemStack(item, count);
                if (!player.getInventory().insertStack(bought) || !bought.isEmpty()) {
                    economy.credit(player.getUuid(), total);
                    player.sendMessage(Text.literal("Giao dịch đã hoàn tiền vì không thể thêm vật phẩm.").formatted(Formatting.RED), false);
                    return;
                }
                player.sendMessage(Text.literal("Đã mua " + count + " " + item.getName().getString() + " với giá " + total + " Coin.")
                        .formatted(Formatting.GREEN), false);
            }
            economy.save(server);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            economy = EconomyData.load(server);
            LOGGER.info("Solo Economy data loaded for world {}", server.getSaveProperties().getLevelName());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (economy != null) economy.save(server); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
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
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || economy == null || !enabled(serverPlayer)) return true;
            int fee = PriceCatalog.blockSellPrice(state.getBlock());
            if (fee <= 0) return true;
            if (!economy.charge(player.getUuid(), fee)) {
                player.sendMessage(Text.literal("Không đủ Coin để đào khối này. Cần " + fee + " Coin.")
                        .formatted(Formatting.RED), false);
                return false;
            }
            economy.save(serverOf(serverPlayer));
            player.sendMessage(Text.literal("Đã trả " + fee + " Coin để đào khối.").formatted(Formatting.GOLD), true);
            return true;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(literal("money").executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player) || economy == null) return 0;
                if (!enabled(player)) return 0;
                player.sendMessage(Text.literal("Số dư: " + economy.balance(player.getUuid()) + " Coin").formatted(Formatting.GOLD), false);
                return 1;
            }));
            dispatcher.register(literal("sell").executes(ctx -> openMenu(ctx.getSource().getEntity(), "sell")));
            dispatcher.register(literal("shop").executes(ctx -> openMenu(ctx.getSource().getEntity(), "shop")));
        });
    }

    private static int openMenu(net.minecraft.entity.Entity entity, String menu) {
        if (!(entity instanceof ServerPlayerEntity player) || economy == null || !enabled(player)) return 0;
        ServerPlayNetworking.send(player, new MenuPayload(menu, economy.balance(player.getUuid())));
        return 1;
    }
}
