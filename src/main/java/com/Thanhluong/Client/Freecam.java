package com.thanhluong.client;

import com.thanhluong.client.mixin.CameraMixin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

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

        // Keep the real player at the activation point while the camera moves.
        client.player.setNoGravity(true);
        client.player.setVelocity(Vec3d.ZERO);

        long window = client.getWindow().getHandle();
        double forward = key(window, GLFW.GLFW_KEY_KP_MULTIPLY) - key(window, GLFW.GLFW_KEY_S);
        double side = key(window, GLFW.GLFW_KEY_D) - key(window, GLFW.GLFW_KEY_A);
        double vertical = key(window, GLFW.GLFW_KEY_SPACE) - key(window, GLFW.GLFW_KEY_LEFT_SHIFT);
        double turn = key(window, GLFW.GLFW_KEY_RIGHT) - key(window, GLFW.GLFW_KEY_LEFT);
        double tilt = key(window, GLFW.GLFW_KEY_DOWN) - key(window, GLFW.GLFW_KEY_UP);

        yaw += (float) (turn * 2.5);
        pitch = (float) Math.max(-89.0, Math.min(89.0, pitch + tilt * 2.0));
        double radians = Math.toRadians(yaw);
        Vec3d forwardVector = new Vec3d(-Math.sin(radians), 0, Math.cos(radians));
        Vec3d strafeVector = new Vec3d(Math.cos(radians), 0, Math.sin(radians));
        position = position.add(forwardVector.multiply(forward * speed))
                .add(strafeVector.multiply(side * speed))
                .add(0, vertical * speed, 0);
    }

    private static double key(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS ? 1.0 : 0.0;
    }

    public static void apply(Camera camera) {
        if (!enabled || position == null) return;
        CameraMixin accessor = (CameraMixin) (Object) camera;
        accessor.thanhluong$setPos(position);
        accessor.thanhluong$setRotation(yaw, pitch);
    }
}
