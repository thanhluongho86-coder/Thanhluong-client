package com.thanhluong.client;

import net.minecraft.block.BlockState;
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
    private static Vec3d pickupTarget;
    private static int idleTicks;

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) {
            stop(client);
            return;
        }

        if (pickupTarget != null) {
            ItemEntity item = nearestDrop(client, pickupTarget);
            if (item != null && client.player.squaredDistanceTo(item) > 1.8) {
                walkToward(client, new Vec3d(item.getX(), item.getY(), item.getZ()));
                return;
            }
            pickupTarget = null;
            stopWalking(client);
        }

        if (targetLog == null || !isLog(client, targetLog)) {
            targetLog = findNearestTreeLog(client);
            if (targetLog == null) {
                stopWalking(client);
                return;
            }
        }

        Vec3d center = Vec3d.ofCenter(targetLog);
        Vec3d playerPos = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        if (playerPos.squaredDistanceTo(center) > 16.0) {
            walkToward(client, center);
            return;
        }

        stopWalking(client);
        if (client.player.squaredDistanceTo(center) <= 25.0) {
            client.interactionManager.attackBlock(targetLog, Direction.UP);
            client.player.swingHand(Hand.MAIN_HAND);
        }

        if (!isLog(client, targetLog)) {
            pickupTarget = center;
            targetLog = null;
            idleTicks = 0;
        } else if (++idleTicks > 100) {
            targetLog = null;
            idleTicks = 0;
        }
    }

    private static BlockPos findNearestTreeLog(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-12, -4, -12), origin.add(12, 12, 12))) {
            if (!isLog(client, pos) || isLog(client, pos.down())) continue;
            double distance = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private static boolean isLog(MinecraftClient client, BlockPos pos) {
        BlockState state = client.world.getBlockState(pos);
        return state.isIn(BlockTags.LOGS);
    }

    private static ItemEntity nearestDrop(MinecraftClient client, Vec3d around) {
        Box area = new Box(around, around).expand(9, 5, 9);
        List<ItemEntity> drops = client.world.getEntitiesByClass(ItemEntity.class, area,
                entity -> entity.isAlive() && !entity.getStack().isEmpty());
        return drops.stream().min(Comparator.comparingDouble(
                entity -> client.player.squaredDistanceTo(entity))).orElse(null);
    }

    private static void walkToward(MinecraftClient client, Vec3d destination) {
        Vec3d playerPos = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        Vec3d delta = destination.subtract(playerPos);
        client.player.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        client.options.forwardKey.setPressed(true);
        client.options.sprintKey.setPressed(true);
        client.options.jumpKey.setPressed(false);
    }

    private static void stopWalking(MinecraftClient client) {
        if (client.options == null) return;
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }

    private static void stop(MinecraftClient client) {
        stopWalking(client);
        targetLog = null;
        pickupTarget = null;
        idleTicks = 0;
    }
}
