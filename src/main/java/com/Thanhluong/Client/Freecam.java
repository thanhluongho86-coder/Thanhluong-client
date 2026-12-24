package com.thanhluong.client;

import com.thanhluong.client.mixin.CameraMixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

public final class Freecam {
    private Freecam() {}

    public static boolean enabled = false;
    public static double speed = 0.7;
    private static Vec3d position;
    private static float yaw;
    private static float pitch;
    private static boolean previousNoGravity;

    public static void toggle(MinecraftClient client) {
        if (client.player == null) return;
        if (!enabled) {
            Camera camera = client.gameRenderer.getCamera();
            position = client.player.getCameraPosVec(1.0f);
            yaw = camera.getYaw();
            pitch = camera.getPitch();
            previousNoGravity = client.player.hasNoGravity();
            client.player.setNoGravity(true);
            client.player.setVelocity(Vec3d.ZERO);
            enabled = true;
        } else {
            enabled = false;
            position = null;
            client.player.setNoGravity(previousNoGravity);
            client.player.setVelocity(Vec3d.ZERO);
        }
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || position == null) return;

        // Keep the real player still, but follow the game's configured camera look.
        client.player.setNoGravity(true);
        client.player.setVelocity(Vec3d.ZERO);
        yaw = client.player.getYaw();
        pitch = client.player.getPitch();

        // Read Minecraft KeyBindings instead of raw GLFW state. This respects
        // remapped keys and virtual/touch controls used by mobile launchers.
        double forward = pressed(client.options.forwardKey) - pressed(client.options.backKey);
        double side = pressed(client.options.rightKey) - pressed(client.options.leftKey);
        double vertical = pressed(client.options.jumpKey) - pressed(client.options.sneakKey);

        double radians = Math.toRadians(yaw);
        Vec3d forwardVector = new Vec3d(-Math.sin(radians), 0, Math.cos(radians));
        Vec3d strafeVector = new Vec3d(Math.cos(radians), 0, Math.sin(radians));
        position = position.add(forwardVector.multiply(forward * speed))
                .add(strafeVector.multiply(side * speed))
                .add(0, vertical * speed, 0);
    }

    private static double pressed(net.minecraft.client.option.KeyBinding key) {
        return key.isPressed() ? 1.0 : 0.0;
    }

    public static void apply(Camera camera) {
        if (!enabled || position == null) return;
        CameraMixin accessor = (CameraMixin) (Object) camera;
        accessor.thanhluong$setPos(position);
        accessor.thanhluong$setRotation(yaw, pitch);
    }
}
