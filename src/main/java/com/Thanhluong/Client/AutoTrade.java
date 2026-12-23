package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.village.TradeOffer;
import net.minecraft.screen.slot.SlotActionType;

import java.util.List;
import java.util.Locale;

public final class AutoTrade {
    private AutoTrade() {}

    public static boolean enabled = false;
    public static String searchText = "";
    private static int tickDelay = 0;
    private static int lastSyncId = -1;

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.interactionManager == null
                || !(client.currentScreen instanceof MerchantScreen)) {
            tickDelay = 0;
            lastSyncId = -1;
            return;
        }

        if (searchText == null || searchText.isBlank()) return;

        var handler = client.player.currentScreenHandler;
        if (handler == null || handler.getSlotCount() < 3) return;

        if (handler.syncId != lastSyncId) {
            lastSyncId = handler.syncId;
            tickDelay = 0;
        }
        if (++tickDelay < 5) return;
        tickDelay = 0;

        String query = searchText.trim().toLowerCase(Locale.ROOT);
        List<TradeOffer> offers = ((net.minecraft.screen.MerchantScreenHandler) handler).getRecipes();
        for (int i = 0; i < offers.size(); i++) {
            TradeOffer offer = offers.get(i);
            if (offer.isDisabled()) continue;
            ItemStack result = offer.getSellItem();
            String name = result.getName().getString().toLowerCase(Locale.ROOT);
            String id = net.minecraft.registry.Registries.ITEM.getId(result.getItem()).toString()
                    .toLowerCase(Locale.ROOT);
            if (!name.contains(query) && !id.contains(query)) continue;

            client.interactionManager.clickButton(handler.syncId, i);
            ItemStack output = handler.getSlot(2).getStack();
            if (!output.isEmpty() && (output.getName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || net.minecraft.registry.Registries.ITEM.getId(output.getItem()).toString()
                    .toLowerCase(Locale.ROOT).contains(query))) {
                client.interactionManager.clickSlot(handler.syncId, 2, 0,
                        SlotActionType.QUICK_MOVE, client.player);
            }
            return;
        }
    }
}
