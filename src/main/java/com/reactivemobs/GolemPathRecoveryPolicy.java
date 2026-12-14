package com.reactivemobs;
final class GolemPathRecoveryPolicy {
    static final long INITIAL_GRACE_TICKS=40, STALL_TIMEOUT_TICKS=40, RETRY_TICKS=20;
    static final double PROGRESS_DISTANCE_SQUARED=0.04, MELEE_RANGE_SQUARED=8.5;
    private GolemPathRecoveryPolicy() {}
    static boolean isStalled(long now,long lastProgressTick) { return now-lastProgressTick>=STALL_TIMEOUT_TICKS; }
}
