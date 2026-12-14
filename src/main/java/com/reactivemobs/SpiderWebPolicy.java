package com.reactivemobs;

final class SpiderWebPolicy {
    static final double RANGE = 4.5;

    private SpiderWebPolicy() {}

    static boolean isInRange(double distanceSqr) {
        return distanceSqr <= RANGE * RANGE;
    }
}
