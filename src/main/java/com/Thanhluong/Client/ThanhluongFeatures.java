package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class ThanhluongFeatures {
    private ThanhluongFeatures() {}

    public static boolean autoTotem = false;
    public static boolean autoDropSameItem = false;

    public static void tryEquipTotem(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            return;
        }

        if (client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            return;
        }

        for (int slot = 0; slot < 36; slot++) {
            if (client.player.getInventory().getStack(slot).isOf(Items.TOTEM_OF_UNDYING)) {
                client.interactionManager.clickSlot(
                        client.player.playerScreenHandler.syncId,
                        slot < 9 ? slot + 36 : slot,
                        40,
                        SlotActionType.SWAP,
                        client.player
                );
                return;
            }
        }
    }
}
