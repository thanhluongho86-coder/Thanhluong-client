package com.thanhluong.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.MouseInput;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseClickSoundMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void thanhluong$playSurvivalMouseClick(long window, MouseInput input,
                                                    int action, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS
                || (input.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT
                && input.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT)) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.world != null\n                && (client.currentScreen == null || client.currentScreen instanceof HandledScreen)) {
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.8f);
        }
    }
}
