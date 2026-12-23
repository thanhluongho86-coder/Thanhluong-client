package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

public final class AutoTreeChop {
    private AutoTreeChop() {}

    public static boolean enabled = false;
    private static BlockPos targetLog;
    private static BlockPos breakingLog;
    private static Vec3d pickupTarget;
    private static int stuckTicks;

    public static void tick(MinecraftClient client) {
        // When the feature is OFF, it must not modify player movement at all.
        // Previously stopHorizontal() ran every tick here and cancelled vanilla
        // movement, making the player appear extremely slow or unable to move.
        if (!enabled) {
            targetLog = null;
            breakingLog = null;
            pickupTarget = null;
            stuckTicks = 0;
            return;
        }
        if (client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null || Freecam.enabled) {
            stopHorizontal(client);
            targetLog = null;
            breakingLog = null;
            pickupTarget = null;
            return;
        }

        if (pickupTarget != null) {
            ItemEntity item = nearestDrop(client, pickupTarget);
            if (item != null && client.player.squaredDistanceTo(item) > 2.25) {
                walkToward(client, new Vec3d(item.getX(), item.getY(), item.getZ()));
                return;
            }
            pickupTarget = null;
            stopHorizontal(client);
        }

        if (targetLog == null || !isLog(client, targetLog)) {
            targetLog = findNearestLog(client);
            breakingLog = null;
            stuckTicks = 0;
            if (targetLog == null) {
                stopHorizontal(client);
                return;
            }
        }

        Vec3d center = Vec3d.ofCenter(targetLog);
        double distanceSq = client.player.squaredDistanceTo(center);
        if (distanceSq > 16.0) {
            breakingLog = null;
            walkToward(client, center);
            return;
        }

        stopHorizontal(client);
        lookAt(client, center);
        Direction face = facingFromPlayer(client, targetLog);

        if (!targetLog.equals(breakingLog)) {
            client.interactionManager.attackBlock(targetLog, face);
            breakingLog = targetLog.toImmutable();
            stuckTicks = 0;
        }
        client.interactionManager.updateBlockBreakingProgress(targetLog, face);
        client.player.swingHand(Hand.MAIN_HAND);

        if (!isLog(client, targetLog)) {
            pickupTarget = center;
            targetLog = null;
            breakingLog = null;
            stuckTicks = 0;
        } else if (++stuckTicks > 240) {
            targetLog = null;
            breakingLog = null;
            stuckTicks = 0;
        }
    }

    private static BlockPos findNearestLog(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-12, -3, -12), origin.add(12, 12, 12))) {
            if (!isLog(client, pos)) continue;
            double distance = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private static boolean isLog(MinecraftClient client, BlockPos pos) {
        return client.world.getBlockState(pos).isIn(BlockTags.LOGS);
    }

    private static ItemEntity nearestDrop(MinecraftClient client, Vec3d around) {
        Box area = new Box(around, around).expand(12, 6, 12);
        List<ItemEntity> drops = client.world.getEntitiesByClass(ItemEntity.class, area,
                entity -> entity.isAlive() && !entity.getStack().isEmpty());
        return drops.stream().min(Comparator.comparingDouble(
                entity -> client.player.squaredDistanceTo(entity))).orElse(null);
    }

    private static void walkToward(MinecraftClient client, Vec3d destination) {
        Vec3d delta = destination.subtract(new Vec3d(
                client.player.getX(), client.player.getY(), client.player.getZ()));
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal < 0.05) {
            stopHorizontal(client);
            return;
        }
        double yaw = Math.atan2(-delta.x, delta.z);
        client.player.setYaw((float) Math.toDegrees(yaw));
        double speed = client.player.isOnGround() ? 0.22 : 0.12;
        client.player.setSprinting(true);
        client.player.setVelocity(-Math.sin(yaw) * speed,
                client.player.getVelocity().y, Math.cos(yaw) * speed);
    }

    private static void stopHorizontal(MinecraftClient client) {
        if (client.player == null) return;
        client.player.setVelocity(0.0, client.player.getVelocity().y, 0.0);
        client.player.setSprinting(false);
    }

    private static Direction facingFromPlayer(MinecraftClient client, BlockPos pos) {
        double dx = client.player.getX() - (pos.getX() + 0.5);
        double dz = client.player.getZ() - (pos.getZ() + 0.5);
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static void lookAt(MinecraftClient client, Vec3d target) {
        Vec3d eye = client.player.getEyePos();
        Vec3d delta = target.subtract(eye);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
    }
}
