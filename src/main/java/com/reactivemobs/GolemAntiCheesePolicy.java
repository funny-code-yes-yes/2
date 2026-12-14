package com.reactivemobs;

final class GolemAntiCheesePolicy {
    static final double RETREAT_DISTANCE = 4.5;
    static final double ARRIVAL_DISTANCE_SQUARED = 0.64;
    static final int REACHABILITY_CHECK_TICKS = 5;
    static final int REQUIRED_REACHABLE_CHECKS = 8;
    static final int MOVE_RETRY_TICKS = 10;
    private GolemAntiCheesePolicy() {}
}
