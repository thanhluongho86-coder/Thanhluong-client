package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.village.TradeOffer;

import java.util.List;
import java.util.Locale;

public final class AutoTrade {
    private AutoTrade() {}

    public static boolean enabled = false;
    public static String searchText = "";

    private static int tickDelay = 0;
    private static int lastSyncId = -1;
    private static int scanIndex = 0;
    private static int pendingOfferIndex = -1;
    private static int pendingTicks = 0;

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.interactionManager == null
                || !(client.currentScreen instanceof MerchantScreen)
                || !(client.player.currentScreenHandler instanceof MerchantScreenHandler handler)) {
            reset();
            return;
        }

        if (searchText == null || searchText.isBlank()) {
            resetProgress();
            return;
        }

        if (handler.syncId != lastSyncId) {
            resetProgress();
            lastSyncId = handler.syncId;
        }

        List<TradeOffer> offers = handler.getRecipes();

        // After choosing an offer, wait for the server to fill the result slot.
        if (pendingOfferIndex >= 0) {
            if (++pendingTicks < 5) return;

            TradeOffer selected = pendingOfferIndex < offers.size()
                    ? offers.get(pendingOfferIndex) : null;
            ItemStack output = handler.getSlot(2).getStack();

            if (selected != null && !output.isEmpty()
                    && output.isOf(selected.getSellItem().getItem())) {
                client.interactionManager.clickSlot(handler.syncId, 2, 0,
                        SlotActionType.QUICK_MOVE, client.player);
                // Start from the first offer again so repeated trades continue
                // while the player still has the required items.
                scanIndex = 0;
            } else {
                // This offer cannot currently be completed (for example, the
                // player does not have enough emeralds or other required items).
                scanIndex = pendingOfferIndex + 1;
            }

            pendingOfferIndex = -1;
            pendingTicks = 0;
            tickDelay = 0;
            return;
        }

        if (++tickDelay < 5) return;
        tickDelay = 0;

        String query = searchText.trim().toLowerCase(Locale.ROOT);
        while (scanIndex < offers.size()) {
            int index = scanIndex++;
            TradeOffer offer = offers.get(index);
            if (offer.isDisabled()) continue;

            // Search the items the player must PAY with, not the villager's
            // output. For example, searching "emerald" selects trades that
            // cost emeralds and gives the traded item to the player.
            if (!matches(offer.getDisplayedFirstBuyItem(), query)
                    && !matches(offer.getDisplayedSecondBuyItem(), query)) {
                continue;
            }

            client.interactionManager.clickButton(handler.syncId, index);
            pendingOfferIndex = index;
            pendingTicks = 0;
            return;
        }

        // Re-scan after reaching the end, allowing trades to resume when the
        // inventory or offer availability changes.
        scanIndex = 0;
    }

    private static boolean matches(ItemStack stack, String query) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        String id = Registries.ITEM.getId(stack.getItem()).toString().toLowerCase(Locale.ROOT);
        return name.contains(query) || id.contains(query);
    }

    private static void resetProgress() {
        tickDelay = 0;
        scanIndex = 0;
        pendingOfferIndex = -1;
        pendingTicks = 0;
    }

    private static void reset() {
        resetProgress();
        lastSyncId = -1;
    }
}
