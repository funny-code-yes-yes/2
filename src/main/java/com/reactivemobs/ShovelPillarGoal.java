package com.reactivemobs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

final class ShovelPillarGoal extends Goal {
    private static final String REMAINING_BLOCKS_TAG = "rm_shovel_build_blocks";
    private static final int INITIAL_BLOCKS = 8;
    private static final int BUILD_INTERVAL_TICKS = 10;
    private static final int STEP_TIMEOUT_TICKS = 60;
    private static final int RETRY_TICKS = 10;
    private static final double MAX_HORIZONTAL_DISTANCE_SQUARED = 64.0;

    private final Zombie zombie;
    private LivingEntity target;
    private BlockPos step;
    private long stepCreatedAt;
    private long nextBuildAt;
    private long nextRepathAt;
    private long nextJumpAt;
    private long nextReachabilityCheck;
    private boolean targetUnreachable;

    ShovelPillarGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity currentTarget = zombie.getTarget();
        return isEligibleTarget(currentTarget) && wantsToBuild(currentTarget)
                && isTargetUnreachable(currentTarget);
    }

    @Override
    public boolean canContinueToUse() {
        if (target == null || target != zombie.getTarget() || !isEligibleTarget(target)) return false;
        return step != null || hasBlocks() && wantsToBuild(target) && targetUnreachable;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        target = zombie.getTarget();
        step = null;
        stepCreatedAt = 0;
        nextBuildAt = zombie.level().getGameTime();
        nextRepathAt = nextBuildAt;
        nextJumpAt = nextBuildAt;
        nextReachabilityCheck = nextBuildAt;
        targetUnreachable = true;
        if (!zombie.getPersistentData().contains(REMAINING_BLOCKS_TAG)) {
            zombie.getPersistentData().putInt(REMAINING_BLOCKS_TAG, INITIAL_BLOCKS);
        }
        clearLegacyState();
        zombie.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null || !target.isAlive()) return;
        long now = zombie.level().getGameTime();
        zombie.getLookControl().setLookAt(target, 30f, 30f);

        if (step != null) {
            if (hasReachedStep(step)) {
                step = null;
                zombie.getNavigation().stop();
                nextReachabilityCheck = now;
            } else if (now - stepCreatedAt >= STEP_TIMEOUT_TICKS) {
                step = null;
                zombie.getNavigation().stop();
                nextBuildAt = now + RETRY_TICKS;
            } else {
                moveToStep(now);
                return;
            }
        }

        if (now >= nextReachabilityCheck) {
            targetUnreachable = isTargetUnreachable(target);
            nextReachabilityCheck = now + RETRY_TICKS;
        }
        if (!wantsToBuild(target) || !targetUnreachable || now < nextBuildAt) return;

        BlockPos placement = findPlacement();
        if (placement == null) {
            nextBuildAt = now + RETRY_TICKS;
            return;
        }
        if (!zombie.level().setBlock(placement, Blocks.DIRT.defaultBlockState(), 3)) {
            nextBuildAt = now + RETRY_TICKS;
            return;
        }

        zombie.level().playSound(null, placement,
                Blocks.DIRT.defaultBlockState().getSoundType(zombie.level(), placement, null).getPlaceSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.8f);
        zombie.getPersistentData().putInt(REMAINING_BLOCKS_TAG, remainingBlocks() - 1);
        step = placement;
        stepCreatedAt = now;
        nextBuildAt = now + BUILD_INTERVAL_TICKS;
        nextRepathAt = now;
        nextJumpAt = now;
        moveToStep(now);
    }

    @Override
    public void stop() {
        zombie.getNavigation().stop();
        clearLegacyState();
        target = null;
        step = null;
        stepCreatedAt = 0;
        nextBuildAt = 0;
        nextRepathAt = 0;
        nextJumpAt = 0;
        nextReachabilityCheck = 0;
        targetUnreachable = false;
        LivingEntity currentTarget = zombie.getTarget();
        if (currentTarget != null && currentTarget.isAlive()
                && !zombie.isWithinMeleeAttackRange(currentTarget)) {
            zombie.getNavigation().moveTo(currentTarget, 1.0);
        }
    }

    static boolean shouldBuild(boolean shovel, boolean mobGriefing, int heightDifference,
                               double horizontalDistanceSquared, int blocksRemaining) {
        return shovel && mobGriefing && heightDifference >= 1
                && horizontalDistanceSquared <= MAX_HORIZONTAL_DISTANCE_SQUARED
                && blocksRemaining > 0;
    }

    static boolean shouldJump(boolean onGround, boolean blockedOrStuck, long now, long nextJumpAt) {
        return onGround && blockedOrStuck && now >= nextJumpAt;
    }

    private boolean isEligibleTarget(LivingEntity candidate) {
        return zombie.isAlive() && !zombie.isBaby() && !zombie.isPassenger()
                && !zombie.isInWaterOrBubble()
                && zombie.getMainHandItem().getItem() instanceof ShovelItem
                && zombie.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && candidate != null && candidate.isAlive()
                && zombie.distanceToSqr(candidate)
                        <= ZombieDigPolicy.TOOL_TARGET_RANGE * ZombieDigPolicy.TOOL_TARGET_RANGE;
    }

    private boolean wantsToBuild(LivingEntity candidate) {
        double dx = candidate.getX() - zombie.getX();
        double dz = candidate.getZ() - zombie.getZ();
        return shouldBuild(zombie.getMainHandItem().getItem() instanceof ShovelItem,
                zombie.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING),
                candidate.blockPosition().getY() - zombie.blockPosition().getY(),
                dx * dx + dz * dz, remainingBlocks());
    }

    private boolean isTargetUnreachable(LivingEntity candidate) {
        Path path = zombie.getNavigation().createPath(candidate, 0);
        return ZombieDigPolicy.shouldTreatPathAsUnreachable(
                path != null, path != null && path.canReach(),
                zombie.isWithinMeleeAttackRange(candidate), zombie.hasLineOfSight(candidate));
    }

    private boolean hasBlocks() {
        return remainingBlocks() > 0;
    }

    private int remainingBlocks() {
        return zombie.getPersistentData().contains(REMAINING_BLOCKS_TAG)
                ? zombie.getPersistentData().getInt(REMAINING_BLOCKS_TAG) : INITIAL_BLOCKS;
    }

    private void moveToStep(long now) {
        if (step == null) return;
        boolean stuck = zombie.getNavigation().isStuck() || zombie.horizontalCollision;
        if ((zombie.getNavigation().isDone() || stuck) && now >= nextRepathAt) {
            zombie.getNavigation().moveTo(step.getX() + 0.5, step.getY() + 1.0,
                    step.getZ() + 0.5, 1.0);
            nextRepathAt = now + RETRY_TICKS;
        }
        if (shouldJump(zombie.onGround(), stuck || target.getY() > zombie.getY() + 0.5,
                now, nextJumpAt)) {
            zombie.getJumpControl().jump();
            nextJumpAt = now + RETRY_TICKS;
        }
    }

    private boolean hasReachedStep(BlockPos block) {
        return zombie.getY() >= block.getY() + 0.9
                && Math.abs(zombie.getX() - (block.getX() + 0.5)) <= 0.8
                && Math.abs(zombie.getZ() - (block.getZ() + 0.5)) <= 0.8;
    }

    private BlockPos findPlacement() {
        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();
        if (dx * dx + dz * dz < 0.01) {
            double yaw = Math.toRadians(zombie.getYRot());
            dx = -Math.sin(yaw);
            dz = Math.cos(yaw);
        }
        final double directionX = dx;
        final double directionZ = dz;
        List<BlockPos> candidates = new ArrayList<>();
        BlockPos origin = zombie.blockPosition();
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                if (offsetX == 0 && offsetZ == 0
                        || offsetX * directionX + offsetZ * directionZ <= 0.01) continue;
                candidates.add(origin.offset(offsetX, 0, offsetZ));
            }
        }
        candidates.sort(Comparator.comparingDouble(pos ->
                -((pos.getX() - origin.getX()) * directionX
                        + (pos.getZ() - origin.getZ()) * directionZ)));
        for (BlockPos candidate : candidates) {
            BlockState state = zombie.level().getBlockState(candidate);
            if (!state.isAir() || zombie.level().getBlockEntity(candidate) != null
                    || target.getBoundingBox().intersects(new AABB(candidate))
                    || zombie.getBoundingBox().intersects(new AABB(candidate))) continue;
            boolean clear = true;
            for (int dy = 1; dy <= Math.ceil(zombie.getBbHeight()); dy++) {
                BlockPos clearance = candidate.above(dy);
                BlockState clearanceState = zombie.level().getBlockState(clearance);
                if ((!clearanceState.getCollisionShape(zombie.level(), clearance).isEmpty()
                        && !clearanceState.canBeReplaced())
                        || zombie.level().getBlockEntity(clearance) != null) {
                    clear = false;
                    break;
                }
            }
            if (clear) return candidate;
        }
        return null;
    }

    private void clearLegacyState() {
        var data = zombie.getPersistentData();
        data.remove("rm_shovel_stair_step");
        data.remove("rm_shovel_stair_created");
        data.remove("rm_shovel_stair_repath_next");
        data.remove("rm_shovel_stair_jump_next");
        data.remove("rm_shovel_build_next");
        data.remove("rm_shovel_build_initialized");
        data.remove("rm_shovel_build_target");
        data.remove("rm_shovel_jump_next");
    }
}
