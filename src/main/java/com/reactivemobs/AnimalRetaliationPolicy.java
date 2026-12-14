package com.reactivemobs;

final class AnimalRetaliationPolicy {
    private AnimalRetaliationPolicy() {}

    static boolean canStrike(long now, long readyAt, boolean hasLineOfSight,
                             double distanceSquared, double attackRangeSquared) {
        return now >= readyAt && hasLineOfSight && distanceSquared <= attackRangeSquared;
    }
}
