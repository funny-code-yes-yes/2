package com.reactivemobs;

final class VillageEvictionPolicy {
    static final int RADIUS_BLOCKS = 64;
    static final int RETURN_RADIUS_BLOCKS = 8;
    static final long REENTRY_WINDOW_TICKS = 5 * 60 * 20L;
    private static final double RADIUS_SQUARED = (double) RADIUS_BLOCKS * RADIUS_BLOCKS;
    private static final double RETURN_RADIUS_SQUARED =
            (double) RETURN_RADIUS_BLOCKS * RETURN_RADIUS_BLOCKS;

    private VillageEvictionPolicy() {}

    static boolean isOutsideVillage(double horizontalDistanceSquared) {
        return horizontalDistanceSquared >= RADIUS_SQUARED;
    }

    static boolean shouldReenter(boolean evicted, long now, long reentryUntil,
                                 double horizontalDistanceSquared) {
        return evicted && now < reentryUntil && !isOutsideVillage(horizontalDistanceSquared);
    }

    static boolean hasReentryWindowExpired(boolean evicted, long now, long reentryUntil) {
        return evicted && now >= reentryUntil;
    }

    static boolean hasReturnedToVillage(double horizontalDistanceSquared) {
        return horizontalDistanceSquared <= RETURN_RADIUS_SQUARED;
    }
}
