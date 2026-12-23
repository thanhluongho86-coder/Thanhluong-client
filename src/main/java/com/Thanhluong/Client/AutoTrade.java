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

    private static int lastSyncId = -1;
    private static int scanIndex = 0;
    private static int waitTicks = 0;
    private static int pendingOfferIndex = -1;
    private static int stage = 0;
    private static String activeQuery = "";

    public static void setSearchText(String value) {
        String next = value == null ? "" : value.trim();
        if (!next.equals(searchText)) {
            searchText = next;
            resetProgress();
        }
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.interactionManager == null
                || !(client.currentScreen instanceof MerchantScreen)
                || !(client.player.currentScreenHandler instanceof MerchantScreenHandler handler)) {
            reset();
            return;
        }

        String query = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            resetProgress();
            return;
        }

        if (handler.syncId != lastSyncId || !query.equals(activeQuery)) {
            resetProgress();
            lastSyncId = handler.syncId;
            activeQuery = query;
        }

        List<TradeOffer> offers = handler.getRecipes();

        // Stage 1: wait for the server to populate the result slot after selecting
        // the exact matching output trade.
        if (stage == 1) {
            if (++waitTicks < 20) {
                ItemStack output = handler.getSlot(2).getStack();
                if (!output.isEmpty() && matches(output, query)) {
                    client.interactionManager.clickSlot(handler.syncId, 2, 0,
                            SlotActionType.QUICK_MOVE, client.player);
                    stage = 2;
                    waitTicks = 0;
                }
                return;
            }

            // No matching result appeared: do not click or collect another item.
            scanIndex = pendingOfferIndex + 1;
            pendingOfferIndex = -1;
            stage = 0;
            waitTicks = 0;
            return;
        }

        // Stage 2: allow the server to process the collection before selecting
        // another offer. This prevents acting on a stale result slot.
        if (stage == 2) {
            if (++waitTicks < 8) return;
            stage = 0;
            waitTicks = 0;
            scanIndex = 0;
            return;
        }

        if (++waitTicks < 5) return;
        waitTicks = 0;

        while (scanIndex < offers.size()) {
            int index = scanIndex++;
            TradeOffer offer = offers.get(index);
            if (offer.isDisabled() || !matches(offer.getSellItem(), query)) continue;

            pendingOfferIndex = index;
            client.interactionManager.clickButton(handler.syncId, index);
            stage = 1;
            waitTicks = 0;
            return;
        }

        // Keep watching the open trade screen; offers can become available
        // again after inventory changes or restocking.
        scanIndex = 0;
    }

    private static boolean matches(ItemStack stack, String query) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        String id = Registries.ITEM.getId(stack.getItem()).toString().toLowerCase(Locale.ROOT);
        return name.contains(query) || id.contains(query);
    }

    private static void resetProgress() {
        scanIndex = 0;
        waitTicks = 0;
        pendingOfferIndex = -1;
        stage = 0;
    }

    private static void reset() {
        resetProgress();
        lastSyncId = -1;
        activeQuery = "";
    }
}
