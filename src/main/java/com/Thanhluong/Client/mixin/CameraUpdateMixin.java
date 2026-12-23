package com.thanhluong.client.mixin;

import com.thanhluong.client.Freecam;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraUpdateMixin {
    @Inject(method = "update", at = @At("TAIL"))
    private void thanhluong$applyFreecam(CallbackInfo ci) {
        Freecam.apply((Camera) (Object) this);
    }
}
