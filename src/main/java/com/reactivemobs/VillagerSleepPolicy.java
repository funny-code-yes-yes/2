package com.reactivemobs;

final class VillagerSleepPolicy {
    static final long DAY_LENGTH_TICKS = 24_000L;
    static final long REST_START_TICK = 11_000L;
    static final int REGENERATION_AMPLIFIER = 1;
    static final int REGENERATION_DURATION_TICKS = 60;
    static final int REGENERATION_REFRESH_THRESHOLD_TICKS = 30;

    private VillagerSleepPolicy() {}

    static boolean isVanillaRestSchedule(long dayTime) {
        return Math.floorMod(dayTime, DAY_LENGTH_TICKS) >= REST_START_TICK;
    }

    static boolean shouldApplyRegeneration(boolean sleeping, boolean hasRegeneration,
                                           int amplifier, int duration) {
        return sleeping && (!hasRegeneration || amplifier < REGENERATION_AMPLIFIER
                || duration <= REGENERATION_REFRESH_THRESHOLD_TICKS);
    }

    static boolean shouldRemoveAppliedRegeneration(boolean wasApplied, boolean hasRegeneration,
                                                   int amplifier, int duration) {
        return wasApplied && hasRegeneration && amplifier == REGENERATION_AMPLIFIER
                && duration <= REGENERATION_DURATION_TICKS;
    }
}
