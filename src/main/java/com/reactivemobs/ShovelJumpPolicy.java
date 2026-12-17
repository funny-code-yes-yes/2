package com.reactivemobs;

final class ShovelJumpPolicy {
    static final int JUMP_COOLDOWN_TICKS = 10;
    static final double MAX_JUMP_DISTANCE_SQUARED = 100.0;

    private ShovelJumpPolicy() {}

    static boolean shouldJump(boolean onGround, boolean targetAbove, boolean blockedOrStuck,
                              double distanceSquared, long now, long nextJumpAt) {
        return onGround && (targetAbove || blockedOrStuck)
                && distanceSquared <= MAX_JUMP_DISTANCE_SQUARED
                && now >= nextJumpAt;
    }
}
