package com.thanhluong.client.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraMixin {
    @Invoker("setPos")
    void thanhluong$setPos(Vec3d position);

    @Invoker("setRotation")
    void thanhluong$setRotation(float yaw, float pitch);
}
