package com.reactivemobs;

final class ShovelPillarPolicy {
    private static final double MAX_HORIZONTAL_DISTANCE_SQUARED = 64.0;

    private ShovelPillarPolicy() {}

    static boolean shouldBuild(boolean shovel, boolean mobGriefing, int heightDifference,
                               double horizontalDistanceSquared, int blocksRemaining) {
        return shovel && mobGriefing && heightDifference >= 1
                && horizontalDistanceSquared <= MAX_HORIZONTAL_DISTANCE_SQUARED
                && blocksRemaining > 0;
    }

    static boolean shouldJump(boolean onGround, boolean blockedOrStuck, long now, long nextJumpAt) {
        return onGround && blockedOrStuck && now >= nextJumpAt;
    }
}
