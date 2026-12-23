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
    private static boolean ownsMovement;
    private static int stuckTicks;

    public static void tick(MinecraftClient client) {
        // Do not touch movement keys while this feature is disabled.
        if (!enabled) return;
        if (client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) {
            releaseMovement(client);
            targetLog = null;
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
            releaseMovement(client);
        }

        if (targetLog == null || !isLog(client, targetLog)) {
            targetLog = findNearestBaseLog(client);
            stuckTicks = 0;
            if (targetLog == null) {
                releaseMovement(client);
                return;
            }
        }

        Vec3d center = Vec3d.ofCenter(targetLog);
        double distanceSq = client.player.squaredDistanceTo(center);
        if (distanceSq > 20.25) {
            walkToward(client, center);
            return;
        }

        releaseMovement(client);
        lookAt(client, center);
        Direction side = Direction.UP;
        if (distanceSq <= 20.25) {
            client.interactionManager.attackBlock(targetLog, side);
            client.interactionManager.updateBlockBreakingProgress(targetLog, side);
            client.player.swingHand(Hand.MAIN_HAND);
        }

        if (!isLog(client, targetLog)) {
            pickupTarget = center;
            targetLog = null;
            stuckTicks = 0;
        } else if (++stuckTicks > 180) {
            // Abandon an unreachable/very hard target instead of freezing the routine.
            targetLog = null;
            stuckTicks = 0;
        }
    }

    private static BlockPos findNearestBaseLog(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-14, -4, -14), origin.add(14, 14, 14))) {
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
        Box area = new Box(around, around).expand(12, 6, 12);
        List<ItemEntity> drops = client.world.getEntitiesByClass(ItemEntity.class, area,
                entity -> entity.isAlive() && !entity.getStack().isEmpty());
        return drops.stream().min(Comparator.comparingDouble(
                entity -> client.player.squaredDistanceTo(entity))).orElse(null);
    }

    private static void walkToward(MinecraftClient client, Vec3d destination) {
        Vec3d delta = destination.subtract(client.player.getPos());
        client.player.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        client.options.forwardKey.setPressed(true);
        client.options.sprintKey.setPressed(true);
        client.options.jumpKey.setPressed(false);
        ownsMovement = true;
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

    private static void releaseMovement(MinecraftClient client) {
        if (!ownsMovement || client.options == null) return;
        client.options.forwardKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
        ownsMovement = false;
    }
}
