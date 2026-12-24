package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class AutoSandMine {
    private AutoSandMine() {}
    public static boolean enabled = false;
    public static String blockNames = "sand, red_sand";
    private static final int BLOCKS_PER_BATCH = 4;
    private static BlockPos target;
    private static BlockPos breaking;
    private static Vec3d batchCenter;
    private static Vec3d collectionCenter;
    private static int mined;
    private static int collectTicks;
    private static int quietTicks;
    private static int stuckTicks;

    public static void setBlockNames(String names) {
        blockNames = names == null ? "" : names.trim();
        target = null;
        breaking = null;
    }

    public static void tick(MinecraftClient client) {
        // Important: when disabled, do not touch movement KeyBindings. The old
        // implementation forced forwardKey=false every tick and blocked walking.
        if (!enabled) { reset(); return; }
        if (client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null || Freecam.enabled) { stop(client); return; }

        if (target != null && !matchesTarget(client, target)) {
            mined++;
            target = null;
            breaking = null;
            stuckTicks = 0;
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
                Vec3d dropPos = new Vec3d(drop.getX(), drop.getY(), drop.getZ());
                // Item drops can land one or two blocks below the player. Keep
                // walking toward their X/Z position instead of stopping just
                // because the horizontal distance is small.
                if (client.player.squaredDistanceTo(drop) > 1.0) {
                    faceAndWalk(client, dropPos);
                    handleJump(client);
                } else {
                    stop(client);
                }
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
        if (client.player.squaredDistanceTo(center) > 16.0) {
            faceAndWalk(client, center);
            handleJump(client);
            breakObstruction(client, center);
            return;
        }

        if (breakObstruction(client, center)) return;
        stop(client);
        lookAt(client, center);
        BlockHitResult targetHit = client.world.raycast(new RaycastContext(
                client.player.getEyePos(), center, RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, client.player));
        Direction side = targetHit.getType() == HitResult.Type.BLOCK
                && targetHit.getBlockPos().equals(target) ? targetHit.getSide() : Direction.UP;
        if (!target.equals(breaking)) {
            breaking = target.toImmutable();
            client.interactionManager.attackBlock(target, side);
        }
        client.interactionManager.updateBlockBreakingProgress(target, side);
        if (++stuckTicks > 100) {
            // Avoid staring at an unreachable/immune block forever.
            target = null;
            breaking = null;
            stuckTicks = 0;
        }
    }

    private static BlockPos findNearestTarget(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-12, -6, -12), origin.add(12, 8, 12))) {
            if (!matchesTarget(client, pos)) continue;
            double distance = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) { bestDistance = distance; best = pos.toImmutable(); }
        }
        return best;
    }

    private static boolean matchesTarget(MinecraftClient client, BlockPos pos) {
        String id = net.minecraft.registry.Registries.BLOCK.getId(
                client.world.getBlockState(pos).getBlock()).toString();
        for (String raw : blockNames.split(",")) {
            String wanted = raw.trim().toLowerCase(Locale.ROOT);
            if (wanted.isEmpty()) continue;
            if (!wanted.contains(":")) wanted = "minecraft:" + wanted;
            if (id.equals(wanted)) return true;
        }
        return false;
    }

    private static boolean breakObstruction(MinecraftClient client, Vec3d destination) {
        BlockHitResult hit = client.world.raycast(new RaycastContext(
                client.player.getEyePos(), destination, RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, client.player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getBlockPos().equals(target)) return false;
        BlockPos obstruction = hit.getBlockPos();
        if (client.world.getBlockState(obstruction).isAir()) return false;
        Direction side = hit.getSide();
        lookAt(client, Vec3d.ofCenter(obstruction));
        if (!obstruction.equals(breaking)) {
            breaking = obstruction.toImmutable();
            client.interactionManager.attackBlock(obstruction, side);
        }
        client.interactionManager.updateBlockBreakingProgress(obstruction, side);
        return true;
    }

    private static void handleJump(MinecraftClient client) {
        if (client.player.horizontalCollision && client.player.isOnGround()) {
            client.options.jumpKey.setPressed(true);
            client.player.jump();
        } else {
            client.options.jumpKey.setPressed(false);
        }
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
        if (horizontal < 0.05) {
            // When the item is directly below (for example in a shallow pit),
            // step toward the nearest edge rather than freezing above it.
            float yaw = client.player.getYaw();
            double angle = Math.toRadians(yaw);
            delta = new Vec3d(-Math.sin(angle), delta.y, Math.cos(angle));
            horizontal = 1.0;
        }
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
        client.options.jumpKey.setPressed(false);
        client.player.setSprinting(false);
    }

    private static void reset() {
        target = null; breaking = null; batchCenter = null; collectionCenter = null;
        mined = 0; collectTicks = 0; quietTicks = 0; stuckTicks = 0;
    }
}
