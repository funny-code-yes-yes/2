package com.reactivemobs;

final class MoralePolicy {
    static final double LONER_HOSTILE_RADIUS_XZ = 16.0;
    static final double LONER_HOSTILE_RADIUS_Y = 12.0;
    static final double ARMOR_FEAR_THRESHOLD = 7.0;

    private MoralePolicy() {}

    static boolean isWithinAloneRadius(double dx, double dy, double dz) {
        return Math.abs(dx) <= LONER_HOSTILE_RADIUS_XZ
                && Math.abs(dy) <= LONER_HOSTILE_RADIUS_Y
                && Math.abs(dz) <= LONER_HOSTILE_RADIUS_XZ;
    }

    static boolean shouldFlee(boolean lowHealth, boolean alone, double mobArmorPoints,
                              boolean playerHasHighArmor) {
        return alone && (lowHealth
                || (mobArmorPoints < ARMOR_FEAR_THRESHOLD && playerHasHighArmor));
    }

    static boolean shouldIgniteFleeingCreeper(boolean activelyFleeing, float damage) {
        return activelyFleeing && damage > 0.0f;
    }

    static boolean shouldSuppressTarget(boolean activelyFleeing, boolean hasNewTarget) {
        return activelyFleeing && hasNewTarget;
    }

    static final int MAX_REINFORCEMENT_CALLS = 2;
    static final int MAX_NEARBY_MONSTERS = 8;
    static final float REINFORCEMENT_CHANCE = 0.05f;

    /** Only mobs that are actively afraid call for help, a limited number of times. */
    static boolean canCallReinforcements(boolean activelyAfraid, int callsSoFar, int nearbyMonsters) {
        return activelyAfraid && callsSoFar < MAX_REINFORCEMENT_CALLS
                && nearbyMonsters < MAX_NEARBY_MONSTERS;
    }

    static boolean reinforcementRollSucceeds(float roll) {
        return roll < REINFORCEMENT_CHANCE;
    }

    static boolean canSummonReinforcements(boolean zombie, boolean skeleton, boolean zombifiedPiglin) {
        return !zombifiedPiglin && (zombie || skeleton);
    }
}
