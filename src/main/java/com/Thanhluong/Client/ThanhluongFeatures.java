package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class ThanhluongFeatures {
    private ThanhluongFeatures() {}

    public static boolean chestEsp = false;
    public static boolean itemEsp = false;
    public static boolean autoTotem = false;
    public static boolean fpsBooster = false;
    public static boolean healthDisplay = false;
    public static boolean fly = false;

    private static PlayerAbilities savedAbilities;
    private static boolean oldAllowFlying;
    private static boolean oldFlying;
    private static boolean fpsSettingsSaved;
    private static int oldViewDistance;

    public static void tryEquipTotem(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        if (!client.player.getOffHandStack().isEmpty()) return;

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

    public static void updateFly(MinecraftClient client) {
        if (client.player == null) {
            savedAbilities = null;
            return;
        }

        if (fly && client.isInSingleplayer()) {
            PlayerAbilities abilities = client.player.getAbilities();
            if (savedAbilities == null) {
                savedAbilities = abilities;
                oldAllowFlying = abilities.allowFlying;
                oldFlying = abilities.flying;
            }
            abilities.allowFlying = true;
            abilities.flying = true;
            client.player.sendAbilitiesUpdate();
        } else if (savedAbilities != null) {
            savedAbilities.allowFlying = oldAllowFlying;
            savedAbilities.flying = oldFlying;
            client.player.sendAbilitiesUpdate();
            savedAbilities = null;
        }
    }

    public static void updateFpsBooster(MinecraftClient client) {
        if (client.options == null) return;

        if (fpsBooster && !fpsSettingsSaved) {
            oldViewDistance = client.options.getViewDistance().getValue();
            fpsSettingsSaved = true;
            client.options.getViewDistance().setValue(Math.min(oldViewDistance, 8));
        } else if (!fpsBooster && fpsSettingsSaved) {
            client.options.getViewDistance().setValue(oldViewDistance);
            fpsSettingsSaved = false;
        }
    }
}
