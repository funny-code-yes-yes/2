package com.reactivemobs;

final class MobReachPolicy {
    static final double EXTENDED_ATTACK_REACH = 2.5;
    static final double EXTENDED_ATTACK_REACH_SQUARED =
            EXTENDED_ATTACK_REACH * EXTENDED_ATTACK_REACH;
    static final int EXTENDED_ATTACK_COOLDOWN_TICKS = 20;

    private MobReachPolicy() {}

    static boolean shouldUseExtendedReach(boolean hasRunningMeleeGoal, boolean withinVanillaReach,
                                          boolean hasLineOfSight, double distanceSquared,
                                          long now, long nextAttackAt) {
        return hasRunningMeleeGoal && !withinVanillaReach && hasLineOfSight
                && distanceSquared <= EXTENDED_ATTACK_REACH_SQUARED && now >= nextAttackAt;
    }
}
