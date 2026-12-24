package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction;
import net.minecraft.block.Blocks;

import java.util.Comparator;
import java.util.List;

public final class AutoSandMine {
    private AutoSandMine() {}
    public static boolean enabled = false;
    private static final int BLOCKS_PER_BATCH = 20;
    private static BlockPos target;
    private static Vec3d batchCenter;
    private static Vec3d collectionCenter;
    private static int mined;
    private static int collectTicks;
    private static int quietTicks;\n    public static String blockNames = "sand, red_sand";\n    private static BlockPos breaking;

    public static void tick(MinecraftClient client) {
        if (!enabled) { reset(); return; }
        if (client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null || Freecam.enabled) { stop(client); return; }

        if (target != null && !isSand(client, target)) {
            mined++;
            target = null;
            if (batchCenter == null) batchCenter = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
            if (mined >= BLOCKS_PER_BATCH) {
                collectionCenter = batchCenter;
                batchCenter = null;
                mined = 0;
                collectTicks = 0;
                quietTicks = 0;
                stop(client);
            }
        }

        if (collectionCenter != null) {
            collectTicks++;
            ItemEntity drop = nearestDrop(client, collectionCenter);
            if (drop != null && collectTicks <= 240) {
                quietTicks = 0;
                if (client.player.squaredDistanceTo(drop) > 2.25) faceAndWalk(client, new Vec3d(drop.getX(), drop.getY(), drop.getZ()));
                else stop(client);
            } else {
                stop(client);
                if (++quietTicks >= 12 || collectTicks > 240) {
                    collectionCenter = null;
                    collectTicks = quietTicks = 0;
                }
            }
            return;
        }

        if (target == null) target = findNearestTarget(client);
        if (target == null) { stop(client); return; }
        Vec3d center = Vec3d.ofCenter(target);
        if (client.player.squaredDistanceTo(center) > 25.0) { faceAndWalk(client, center); return; }
        stop(client);
        lookAt(client, center);
        // Use the normal block-breaking interaction rather than a synthetic
        // attack-key press, which can be ignored by touch-control launchers.
        Direction side = Direction.UP;
        client.interactionManager.updateBlockBreakingProgress(target, side);
    }

    private static BlockPos findNearestTarget(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-5, -3, -5), origin.add(5, 3, 5))) {
            if (!matchesTarget(client, pos)) continue;
            double distance = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) { bestDistance = distance; best = pos.toImmutable(); }
        }
        return best;
    }

    private static boolean isSand(MinecraftClient client, BlockPos pos) {
        return client.world.getBlockState(pos).isOf(Blocks.SAND)
                || client.world.getBlockState(pos).isOf(Blocks.RED_SAND);
    }

    private static ItemEntity nearestDrop(MinecraftClient client, Vec3d center) {
        List<ItemEntity> drops = client.world.getEntitiesByClass(ItemEntity.class,
                new Box(center, center).expand(8, 5, 8),
                entity -> entity.isAlive() && !entity.getStack().isEmpty());
        return drops.stream().min(Comparator.comparingDouble(
                entity -> client.player.squaredDistanceTo(entity))).orElse(null);
    }

    private static void faceAndWalk(MinecraftClient client, Vec3d destination) {
        Vec3d delta = destination.subtract(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()));
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal < 0.05) { stop(client); return; }
        client.player.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        client.player.setPitch(0.0f);
        client.options.forwardKey.setPressed(true);
        client.player.setSprinting(true);
    }

    private static void lookAt(MinecraftClient client, Vec3d destination) {
        Vec3d delta = destination.subtract(client.player.getEyePos());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        client.player.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        client.player.setPitch((float) -Math.toDegrees(Math.atan2(delta.y, horizontal)));
    }

    private static void stop(MinecraftClient client) {
        if (client.player == null) return;
        client.options.attackKey.setPressed(false);
        client.options.forwardKey.setPressed(false);
        client.player.setSprinting(false);
    }

    private static void reset() {
        target = null; breaking = null; batchCenter = null; collectionCenter = null;
        mined = 0; collectTicks = 0; quietTicks = 0;
    }
}