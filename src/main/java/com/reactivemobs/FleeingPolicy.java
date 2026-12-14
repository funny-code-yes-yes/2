package com.reactivemobs;

/** Shared state-machine rules for ground-based fleeing mobs. */
final class FleeingPolicy {
    static final double PROGRESS_DISTANCE_SQUARED = 0.0025;
    static final long STALL_TIMEOUT_TICKS = 30;
    static final long REPATH_RETRY_TICKS = 10;

    private FleeingPolicy() {}

    static boolean hasMadeProgress(double dx, double dy, double dz) {
        return dx * dx + dy * dy + dz * dz >= PROGRESS_DISTANCE_SQUARED;
    }

    static boolean isStalled(long now, long lastProgressTick) {
        return now - lastProgressTick >= STALL_TIMEOUT_TICKS;
    }

    static boolean shouldRepath(boolean navigationDone, boolean stalled, long now, long nextRepathTick) {
        return now >= nextRepathTick && (navigationDone || stalled);
    }

    static long nextRepathTick(long now) {
        return now + REPATH_RETRY_TICKS;
    }
}
