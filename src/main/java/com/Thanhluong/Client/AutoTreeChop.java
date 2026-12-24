package com.thanhluong.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AutoTreeChop {
    private AutoTreeChop() {}

    public static boolean enabled = false;
    private static final int TREES_PER_BATCH = 3;
    private static final List<BlockPos> activeTreeLogs = new ArrayList<>();
    private static final List<Vec3d> batchCenters = new ArrayList<>();
    private static BlockPos targetLog;
    private static BlockPos breakingLog;
    private static BlockPos obstacleBlock;
    private static Vec3d batchCenter;
    private static Vec3d lastTreeCenter;
    private static final List<Vec3d> completedTreeCenters = new ArrayList<>();
    private static Object historyWorld;
    private static Vec3d exploreTarget;
    private static int choppedInBatch;
    private static int stuckTicks;
    private static int collectingTicks;
    private static Vec3d collectingCenter;
    private static int collectionQuietTicks;

    public static void tick(MinecraftClient client) {
        if (client.world != null && historyWorld != client.world) {
            completedTreeCenters.clear();
            historyWorld = client.world;
        }
        if (!enabled) {
            reset();
            return;
        }
        if (client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null || Freecam.enabled) {
            stopHorizontal(client);
            reset();
            return;
        }

        // Collect drops after every three mined log blocks.
        if (choppedInBatch >= TREES_PER_BATCH) {
            if (!batchCenters.isEmpty()) {
                double sx = 0, sy = 0, sz = 0;
                for (Vec3d c : batchCenters) { sx += c.x; sy += c.y; sz += c.z; }
                collectingCenter = new Vec3d(sx / batchCenters.size(), sy / batchCenters.size(), sz / batchCenters.size());
            }
            for (Vec3d center : batchCenters) rememberCompletedTree(center);
            choppedInBatch = 0;
            batchCenters.clear();
            activeTreeLogs.clear();
            batchCenter = null;
            targetLog = null;
            breakingLog = null;
            collectingTicks = 0;
            collectionQuietTicks = 0;
            stuckTicks = 0;
            exploreTarget = null;
            client.player.setPitch(0.0f);
            stopHorizontal(client);
        }

        if (collectingCenter != null) {
            collectingTicks++;
            ItemEntity drop = nearestDrop(client, collectingCenter);
            if (drop != null && collectingTicks <= 160) {
                collectionQuietTicks = 0;
                Vec3d dropPos = new Vec3d(drop.getX(), drop.getY(), drop.getZ());
                BlockPos leaf = leafBelowDrop(client, dropPos);
                if (leaf != null) {
                    stopHorizontal(client);
                    obstacleBlock = leaf;
                    holdLeftClickOn(client, leaf);
                } else if (client.player.squaredDistanceTo(dropPos) > 2.25) {
                    walkToward(client, dropPos);
                    handleObstacle(client);
                } else {
                    stopHorizontal(client);
                }
            } else {
                stopHorizontal(client);
                collectionQuietTicks++;
                if (collectionQuietTicks >= 12 || collectingTicks > 160) {
                    collectingCenter = null;
                    collectingTicks = 0;
                    collectionQuietTicks = 0;
                }
            }
            return;
        }

        // Process a log that disappeared since the previous tick BEFORE selecting
        // another target. Otherwise target selection skips the tree-completion counter.
        if (targetLog != null && !isLog(client, targetLog)) {
            targetLog = null;
            breakingLog = null;
            stuckTicks = 0;
            choppedInBatch++;
            if (batchCenter != null) {
                boolean knownCenter = false;
                for (Vec3d saved : batchCenters) {
                    if (saved.squaredDistanceTo(batchCenter) < 1.0) {
                        knownCenter = true;
                        break;
                    }
                }
                if (!knownCenter) batchCenters.add(batchCenter);
            }
            if (activeTreeLogs.isEmpty()) {
                if (batchCenter != null) {
                    lastTreeCenter = batchCenter;
                    rememberCompletedTree(batchCenter);
                }
                batchCenter = null;
            }
        }

        if (targetLog == null) {
            targetLog = activeTreeLogs.isEmpty() ? findNearestLog(client) : activeTreeLogs.remove(0);
            breakingLog = null;
            stuckTicks = 0;
            if (targetLog == null) {
                // No other tree nearby: walk outward in short hops and keep searching.
                if (lastTreeCenter != null) {
                    if (exploreTarget == null
                            || client.player.squaredDistanceTo(exploreTarget) < 2.25) {
                        double dx = client.player.getX() - lastTreeCenter.x;
                        double dz = client.player.getZ() - lastTreeCenter.z;
                        double length = Math.sqrt(dx * dx + dz * dz);
                        if (length < 0.1) {
                            double yaw = Math.toRadians(client.player.getYaw());
                            dx = -Math.sin(yaw);
                            dz = Math.cos(yaw);
                            length = 1.0;
                        }
                        exploreTarget = new Vec3d(
                                client.player.getX() + dx / length * 8.0,
                                client.player.getY(),
                                client.player.getZ() + dz / length * 8.0);
                    }
                    walkToward(client, exploreTarget);
                    handleObstacle(client);
                } else {
                    stopHorizontal(client);
                }
                return;
            }
        }

        Vec3d center = Vec3d.ofCenter(targetLog);
        if (client.player.squaredDistanceTo(center) <= 20.25) {
            lookAt(client, center);
        }
        if (client.player.squaredDistanceTo(center) <= 20.25
                && breakObstructionBeforeLog(client, targetLog)) {
            return;
        }
        if (client.player.squaredDistanceTo(center) > 16.0) {
            breakingLog = null;
            walkToward(client, center);
            handleObstacle(client);
            return;
        }

        stopHorizontal(client);
        lookAt(client, center);
        if (!targetLog.equals(breakingLog)) {
            breakingLog = targetLog.toImmutable();
            stuckTicks = 0;
        }
        holdLeftClickOn(client, targetLog);

        if (isLog(client, targetLog) && ++stuckTicks > 60) {
            // If a log cannot be reached or mined, abandon this tree quickly.
            // Collect any drops, then move outward instead of staring upward forever.
            if (batchCenter != null) {
                rememberCompletedTree(batchCenter);
                collectingCenter = batchCenter;
                collectingTicks = 0;
                collectionQuietTicks = 0;
            }
            choppedInBatch = 0;
            batchCenter = null;
            targetLog = null;
            breakingLog = null;
            stuckTicks = 0;
            exploreTarget = null;
            stopHorizontal(client);
            return;
        }
    }

    /**
     * Mine any solid block between the player and the selected log before chopping it.
     */
    private static boolean breakObstructionBeforeLog(MinecraftClient client, BlockPos log) {
        Vec3d eye = client.player.getEyePos();
        Vec3d target = Vec3d.ofCenter(log);
        BlockHitResult hit = client.world.raycast(new RaycastContext(
                eye, target, RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, client.player));

        if (hit.getType() != HitResult.Type.BLOCK || hit.getBlockPos().equals(log)) {
            obstacleBlock = null;
            return false;
        }

        BlockPos obstruction = hit.getBlockPos().toImmutable();
        if (client.world.getBlockState(obstruction).isAir()) {
            obstacleBlock = null;
            return false;
        }

        stopHorizontal(client);
        obstacleBlock = obstruction;
        holdLeftClickOn(client, obstruction);
        return true;
    }

    private static void handleObstacle(MinecraftClient client) {
        if (client.player == null || !client.player.horizontalCollision) {
            stuckTicks = 0;
            obstacleBlock = null;
            client.options.jumpKey.setPressed(false);
            return;
        }
        stuckTicks++;
        // Hold normal jump input while blocked so one-block steps can be climbed.
        client.options.jumpKey.setPressed(true);
        if (client.player.isOnGround()) {
            client.player.jump();
        }
        // If jumping has not cleared the collision, mine the block directly ahead
        // at torso height. Do not target logs here; those belong to the tree batch.
        if (stuckTicks > 8) {
            Direction direction = client.player.getHorizontalFacing();
            BlockPos base = client.player.getBlockPos().offset(direction);
            BlockPos leaf = null;
            // Check the full body height: leaves can block the feet, torso, or head.
            for (int y = 0; y <= 2; y++) {
                BlockPos candidate = base.up(y);
                if (client.world.getBlockState(candidate).isIn(BlockTags.LEAVES)) {
                    leaf = candidate.toImmutable();
                    break;
                }
            }
            if (leaf != null) {
                obstacleBlock = leaf;
                holdLeftClickOn(client, leaf);
            } else {
                obstacleBlock = null;
            }
        }
    }

    private static BlockPos findNearestLog(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos bestRoot = null;
        List<BlockPos> bestLogs = List.of();
        double bestScore = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-12, -3, -12), origin.add(12, 12, 12))) {
            if (!isLog(client, pos) || !isGroundedRoot(client, pos)) continue;
            boolean completed = false;
            for (Vec3d done : completedTreeCenters) {
                double dx = pos.getX() + 0.5 - done.x;
                double dz = pos.getZ() + 0.5 - done.z;
                if (dx * dx + dz * dz < 25.0) { completed = true; break; }
            }
            if (completed) continue;
            List<BlockPos> logs = collectConnectedLogs(client, pos);
            double dx = pos.getX() + 0.5 - client.player.getX();
            double dz = pos.getZ() + 0.5 - client.player.getZ();
            double dy = pos.getY() + 0.5 - client.player.getY();
            double score = dx * dx + dz * dz + dy * dy * 3.0;
            if (!logs.isEmpty() && score < bestScore) {
                bestScore = score;
                bestRoot = pos.toImmutable();
                bestLogs = logs;
            }
        }
        if (bestRoot == null) return null;
        batchCenter = Vec3d.ofCenter(bestRoot);
        activeTreeLogs.clear();
        activeTreeLogs.addAll(bestLogs);
        activeTreeLogs.sort(Comparator.comparingDouble(p -> client.player.squaredDistanceTo(Vec3d.ofCenter(p))));
        return activeTreeLogs.isEmpty() ? null : activeTreeLogs.remove(0);
    }

    private static boolean isGroundedRoot(MinecraftClient client, BlockPos log) {
        return client.world.getBlockState(log.down()).isIn(BlockTags.DIRT)
                || client.world.getBlockState(log.down()).isOf(net.minecraft.block.Blocks.GRASS_BLOCK);
    }

    private static List<BlockPos> collectConnectedLogs(MinecraftClient client, BlockPos root) {
        List<BlockPos> logs = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(root.toImmutable());
        seen.add(root.toImmutable());
        while (!queue.isEmpty() && logs.size() < 256) {
            BlockPos current = queue.removeFirst();
            if (!isLog(client, current)) continue;
            logs.add(current.toImmutable());
            for (Direction direction : Direction.values()) {
                BlockPos next = current.offset(direction).toImmutable();
                if (seen.add(next) && isLog(client, next)) queue.addLast(next);
            }
        }
        return logs;
    }

    private static void rememberCompletedTree(Vec3d center) {
        for (Vec3d done : completedTreeCenters) {
            double dx = center.x - done.x;
            double dz = center.z - done.z;
            if (dx * dx + dz * dz < 4.0) return;
        }
        if (completedTreeCenters.size() >= 256) completedTreeCenters.remove(0);
        completedTreeCenters.add(center);
    }

    private static boolean isLog(MinecraftClient client, BlockPos pos) {
        return client.world.getBlockState(pos).isIn(BlockTags.LOGS);
    }

    private static BlockPos leafBelowDrop(MinecraftClient client, Vec3d drop) {
        if (drop.y - client.player.getY() < 2.0) return null;
        BlockPos base = BlockPos.ofFloored(drop);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(base.add(-2, -5, -2), base.add(2, -1, 2))) {
            if (!client.world.getBlockState(pos).isIn(BlockTags.LEAVES)) continue;
            double distance = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) { bestDistance = distance; best = pos.toImmutable(); }
        }
        return best;
    }

    private static ItemEntity nearestDrop(MinecraftClient client, Vec3d around) {
        Box area = new Box(around, around).expand(6, 4, 6);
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
        client.player.setPitch(0.0f);
        // Use the normal movement input so the server receives standard movement packets.
        // Directly changing client velocity is frequently corrected by multiplayer servers.
        client.options.forwardKey.setPressed(true);
        client.player.setSprinting(true);
    }

    private static void holdLeftClickOn(MinecraftClient client, BlockPos pos) {
        if (client.player == null || client.world == null) return;
        lookAt(client, Vec3d.ofCenter(pos));
        // Drive the block-breaking interaction directly; synthetic key presses
        // are not reliably treated as a held mouse button by mobile launchers.
        Direction side = facingFromPlayer(client, pos);
        client.interactionManager.updateBlockBreakingProgress(pos, side);
    }

    private static void stopHorizontal(MinecraftClient client) {
        if (client.player == null) return;
        client.options.attackKey.setPressed(false);
        client.options.forwardKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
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

    private static void reset() {
        targetLog = null;
        breakingLog = null;
        activeTreeLogs.clear();
        batchCenters.clear();
        obstacleBlock = null;
        batchCenter = null;
        lastTreeCenter = null;
        exploreTarget = null;
        choppedInBatch = 0;
        stuckTicks = 0;
        collectingTicks = 0;
        collectingCenter = null;
        collectionQuietTicks = 0;
    }
}
