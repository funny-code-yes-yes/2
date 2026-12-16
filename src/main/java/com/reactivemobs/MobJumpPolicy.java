package com.reactivemobs;

final class MobJumpPolicy {
    static final double MAX_JUMP_DISTANCE_SQUARED = 16.0;

    private MobJumpPolicy() {}

    static boolean shouldJump(boolean onGround, int targetHeightDifference,
                              boolean blockedOrStuck, double distanceSquared) {
        return shouldJump(onGround, targetHeightDifference, blockedOrStuck, distanceSquared, false);
    }

    static boolean shouldJump(boolean onGround, int targetHeightDifference,
                              boolean blockedOrStuck, double distanceSquared, boolean boatNearby) {
        return shouldJump(onGround, targetHeightDifference, blockedOrStuck,
                distanceSquared, boatNearby, false);
    }

    static boolean shouldJump(boolean onGround, int targetHeightDifference,
                              boolean blockedOrStuck, double distanceSquared,
                              boolean boatNearby, boolean canAttackTarget) {
        return !boatNearby && !canAttackTarget && onGround
                && (targetHeightDifference > 0 || blockedOrStuck)
                && distanceSquared <= MAX_JUMP_DISTANCE_SQUARED;
    }
}
