package dev.thanhluong.soloeconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.minecraft.server.command.CommandManager.literal;

public final class SoloEconomy implements ModInitializer {
    public static final String MOD_ID = "solo_economy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static EconomyData economy;

    private static MinecraftServer serverOf(ServerPlayerEntity player) {
        return ((ServerWorld) player.getEntityWorld()).getServer();
    }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            economy = EconomyData.load(server);
            LOGGER.info("Solo Economy data loaded for world {}", server.getSaveProperties().getLevelName());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (economy != null) economy.save(server);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (economy == null) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.getEntityWorld().isDebugWorld()) continue;
                economy.addPlayTick(player.getUuid());
            }
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || economy == null) return true;
            // Only an integrated local server is supported; dedicated servers are excluded.
            MinecraftServer server = serverOf(serverPlayer);
            if (!server.isSingleplayer()) return true;
            int fee = PriceCatalog.blockSellPrice(state.getBlock());
            if (fee <= 0) return true;
            if (!economy.charge(player.getUuid(), fee)) {
                player.sendMessage(Text.literal("Solo Economy: Không đủ Coin để đào khối này. Cần " + fee + " C.")
                        .formatted(Formatting.RED), false);
                return false;
            }
            economy.save(server);
            player.sendMessage(Text.literal("Đã trả " + fee + " C để đào khối.")
                    .formatted(Formatting.GOLD), true);
            return true;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(literal("money").executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player) || economy == null) return 0;
                if (!serverOf(player).isSingleplayer()) {
                    player.sendMessage(Text.literal("Solo Economy chỉ hoạt động trong thế giới riêng."), false);
                    return 0;
                }
                player.sendMessage(Text.literal("Số dư: " + economy.balance(player.getUuid()) + " C")
                        .formatted(Formatting.GOLD), false);
                return 1;
            }));
            dispatcher.register(literal("sell").executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player) || economy == null) return 0;
                if (!serverOf(player).isSingleplayer()) return 0;
                player.sendMessage(Text.literal("Menu bán hàng đang được xây dựng; chưa có vật phẩm nào bị bán.")
                        .formatted(Formatting.YELLOW), false);
                return 1;
            }));
            dispatcher.register(literal("shop").executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player) || economy == null) return 0;
                if (!serverOf(player).isSingleplayer()) return 0;
                player.sendMessage(Text.literal("Cửa hàng Solo Economy đang được xây dựng; chưa trừ Coin.")
                        .formatted(Formatting.YELLOW), false);
                return 1;
            }));
        });
    }
}
