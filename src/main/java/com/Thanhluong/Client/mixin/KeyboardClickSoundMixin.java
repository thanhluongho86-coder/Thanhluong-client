package com.thanhluong.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Keyboard;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class KeyboardClickSoundMixin {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void thanhluong$playSurvivalKeyClick(long window, int action,
                                                  KeyInput input, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (input.key() == GLFW.GLFW_KEY_J && client.currentScreen == null) return;
        if (client.player != null && client.world != null
                && (client.currentScreen == null || client.currentScreen instanceof HandledScreen)) {
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.8f);
        }
    }

    private static boolean isRequestedKey(int key) {
        return (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)
                || key == GLFW.GLFW_KEY_KP_MULTIPLY
                || key == GLFW.GLFW_KEY_A
                || key == GLFW.GLFW_KEY_S
                || key == GLFW.GLFW_KEY_D
                || key == GLFW.GLFW_KEY_SPACE
                || key == GLFW.GLFW_KEY_LEFT_SHIFT
                || key == GLFW.GLFW_KEY_RIGHT_SHIFT;
    }
}
