package com.reactivemobs;

final class GolemStandoffPolicy {
    private GolemStandoffPolicy() {}

    static final double PLAYER_MELEE_REACH = 3.0;
    static final int CHECKS_TO_ENTER_STANDOFF = 3;
    static final int CHECKS_TO_LEAVE_STANDOFF = 3;
    static final double SAFE_MELEE_SEPARATION = 3.75;
    static final double RELEASE_PURSUIT_DISTANCE = 10.0;
    static final int PLAYER_ATTACK_GRACE_TICKS = 100;
    static final int STANDOFF_RETRY_TICKS = 20 * 15;

    static boolean playerCanHitGolem(double eyeToBoundingBoxDistanceSquared, boolean hasLineOfSight) {
        return hasLineOfSight && eyeToBoundingBoxDistanceSquared <= PLAYER_MELEE_REACH * PLAYER_MELEE_REACH;
    }

    /** Mirrors vanilla's MeleeAttackGoal reach calculation for the mob and target widths. */
    static double vanillaMeleeReachSquared(double mobWidth, double targetWidth) {
        double reach = mobWidth * 2.0;
        return reach * reach + targetWidth;
    }

    static boolean pathEndpointOutsideGolemMeleeRange(double distanceSquared,
                                                       double golemWidth, double targetWidth) {
        return distanceSquared > vanillaMeleeReachSquared(golemWidth, targetWidth);
    }

    static boolean shouldResumePursuitAfterDisengaging(double distanceSquared) {
        return distanceSquared > RELEASE_PURSUIT_DISTANCE * RELEASE_PURSUIT_DISTANCE;
    }

    static boolean shouldStartAfterPlayerHit(boolean playerCanHit, boolean golemCannotReachPlayer,
                                            boolean villageRetaliation) {
        return playerCanHit && golemCannotReachPlayer && !villageRetaliation;
    }

    static boolean shouldSuppressTarget(boolean isRecoveryTarget, boolean villageRetaliation) {
        return isRecoveryTarget && !villageRetaliation;
    }

    static boolean isSafeRetreatPosition(double eyeToGolemBoundingBoxDistanceSquared) {
        return eyeToGolemBoundingBoxDistanceSquared >= SAFE_MELEE_SEPARATION * SAFE_MELEE_SEPARATION;
    }

    static boolean shouldEnterStandoff(int consecutiveUnreachableChecks) {
        return consecutiveUnreachableChecks >= CHECKS_TO_ENTER_STANDOFF;
    }

    static boolean shouldLeaveStandoff(int consecutiveReachableChecks) {
        return consecutiveReachableChecks >= CHECKS_TO_LEAVE_STANDOFF;
    }

    static boolean isPlayerAttackGraceActive(long now, long graceUntil) {
        return now < graceUntil;
    }

    static boolean shouldDescend(double verticalDifference) {
        return verticalDifference <= -3;
    }

    static boolean shouldConsiderStandoff(boolean isVillageRetaliationTarget) {
        return !isVillageRetaliationTarget;
    }

    static boolean shouldRestorePersistentStandoffTarget(boolean hasPersistentTarget, boolean waitAlreadyTracked) {
        return hasPersistentTarget && !waitAlreadyTracked;
    }

    static boolean hasReachedRetreat(double destinationDistanceSquared) {
        return destinationDistanceSquared <= 2.25;
    }
}
