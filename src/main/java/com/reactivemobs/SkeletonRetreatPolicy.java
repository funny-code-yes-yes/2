package com.reactivemobs;

final class SkeletonRetreatPolicy {
    static final double START_DISTANCE = 7.0;

    private SkeletonRetreatPolicy() {}

    static boolean shouldEndRetreat(double distance) {
        return distance >= 9.0;
    }
}
