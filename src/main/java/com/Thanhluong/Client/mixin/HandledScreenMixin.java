package com.thanhluong.client.mixin;

import com.thanhluong.client.ThanhluongFeatures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Unique
    private Item thanhluong$targetItem;

    @Inject(
        method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",
        at = @At("HEAD")
    )
    private void thanhluong$beforeDrop(
        Slot slot, int slotId, int button,
        SlotActionType actionType, CallbackInfo ci
    ) {
        thanhluong$targetItem = null;

        MinecraftClient client = MinecraftClient.getInstance();

        if (!ThanhluongFeatures.autoDropSameItem
            || client.player == null
            || slot == null
            || actionType != SlotActionType.THROW) {
            return;
        }

        if (slot.inventory != client.player.getInventory()) return;

        int index = slot.getIndex();

        if (index < 9 || index > 35) return;

        if (!slot.getStack().isEmpty()) {
            thanhluong$targetItem = slot.getStack().getItem();
        }
    }

    @Inject(
        method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",
        at = @At("RETURN")
    )
    private void thanhluong$afterDrop(
        Slot slot, int slotId, int button,
        SlotActionType actionType, CallbackInfo ci
    ) {
        Item target = thanhluong$targetItem;
        thanhluong$targetItem = null;

        if (target == null) return;

        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.interactionManager == null) return;

        PlayerInventory inventory = client.player.getInventory();
        ScreenHandler handler = client.player.currentScreenHandler;

        for (int i = 9; i <= 35; i++) {
            if (inventory.getStack(i).isOf(target)) {
                int handlerSlot =
                    handler.getSlotIndex(inventory, i).orElse(-1);

                if (handlerSlot >= 0) {
                    client.interactionManager.clickSlot(
                        handler.syncId,
                        handlerSlot,
                        1,
                        SlotActionType.THROW,
                        client.player
                    );
                }
            }
        }
    }
}
