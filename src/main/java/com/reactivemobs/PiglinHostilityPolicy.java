package com.reactivemobs;

final class PiglinHostilityPolicy {
    static final double DEFAULT_DETECTION_RADIUS = 16.0;
    static final double SMALL_GOLD_REDUCTION = 3.0;

    private PiglinHostilityPolicy() {}

    static double detectionRadius(double baseRadius, boolean goldNuggetOffhand,
                                  boolean goldIngotOffhand, boolean armorOffhand) {
        if (!Double.isFinite(baseRadius) || baseRadius <= 0) return 0;
        if (goldIngotOffhand) return baseRadius * 0.5;
        if (goldNuggetOffhand || armorOffhand) {
            return Math.max(0, baseRadius - SMALL_GOLD_REDUCTION);
        }
        return baseRadius;
    }

    static boolean isProtectedByGoldArmor(boolean wearingGoldArmor, boolean provoked) {
        return wearingGoldArmor && !provoked;
    }

    static boolean isWithinDetectionRadius(double radius, double distanceSquared) {
        return radius > 0 && distanceSquared <= radius * radius;
    }

}
