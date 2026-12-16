package com.reactivemobs;

final class ShovelBuildPolicy {
    static final double MAX_HORIZONTAL_DISTANCE_SQUARED = 64.0;
    static final int MIN_HEIGHT_DIFFERENCE = 1;
    static final int INITIAL_BLOCKS = 8;
    static final int BUILD_INTERVAL_TICKS = 10;
    static final int STAIR_STEP_TIMEOUT_TICKS = 60;
    static final int STAIR_STEP_REPATH_TICKS = 10;
    static final int STAIR_STEP_JUMP_COOLDOWN_TICKS = 10;

    private ShovelBuildPolicy() {}

    static boolean shouldContinueBuilding(boolean activeBuildStep, boolean pathUnreachable) {
        return activeBuildStep || pathUnreachable;
    }

    static boolean hasReachedStep(double mobX, double mobY, double mobZ,
                                  int stepX, int stepY, int stepZ) {
        return mobY >= stepY + 0.9
                && Math.abs(mobX - (stepX + 0.5)) <= 0.8
                && Math.abs(mobZ - (stepZ + 0.5)) <= 0.8;
    }

    static boolean shouldRepathStep(boolean navigationDone, boolean navigationStuck,
                                    long now, long nextRepathTick) {
        return (navigationDone || navigationStuck) && now >= nextRepathTick;
    }

    static boolean shouldJumpTowardStep(boolean onGround, boolean blockedOrStuck,
                                        long now, long nextJumpTick) {
        return onGround && blockedOrStuck && now >= nextJumpTick;
    }

    static boolean shouldYieldToMelee(boolean targetedPlayer, boolean withinVanillaReach,
                                      double hitboxDistanceSquared, boolean lineOfSight) {
        return targetedPlayer && lineOfSight
                && (withinVanillaReach
                        || hitboxDistanceSquared <= MobReachPolicy.EXTENDED_ATTACK_REACH_SQUARED);
    }

    static boolean shouldBuild(boolean hasShovel, boolean mobGriefing, int heightDifference,
                               double horizontalDistanceSquared, int availableBlocks) {
        return hasShovel && mobGriefing && heightDifference >= MIN_HEIGHT_DIFFERENCE
                && horizontalDistanceSquared <= MAX_HORIZONTAL_DISTANCE_SQUARED
                && availableBlocks > 0;
    }

    static int buildIntervalTicks(float shovelSpeed) {
        if (!Float.isFinite(shovelSpeed) || shovelSpeed <= 0) return BUILD_INTERVAL_TICKS;
        return Math.max(2, Math.round(BUILD_INTERVAL_TICKS * 6.0f / shovelSpeed));
    }
}
