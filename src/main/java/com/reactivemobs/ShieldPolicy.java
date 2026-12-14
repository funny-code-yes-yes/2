package com.reactivemobs;

final class ShieldPolicy {
    static final int DISABLE_DELAY_TICKS = 5;
    static final int DISABLE_DURATION_TICKS = 100;
    static final int TARGET_LOSS_GRACE_TICKS = 10;

    private ShieldPolicy() {}

    static boolean shouldDisable(boolean axeMeleeAttack, boolean shieldBlocking,
                                 boolean blockedByShield, int ticksUsingShield) {
        return axeMeleeAttack && shieldBlocking && blockedByShield
                && ticksUsingShield >= DISABLE_DELAY_TICKS;
    }

    static boolean shouldKeepRaised(boolean shieldRaised, boolean stillTargetingPlayer,
                                   boolean fleeing, boolean playerAvailable, long ticksSinceTarget) {
        return shieldRaised && !fleeing && playerAvailable
                && (stillTargetingPlayer || ticksSinceTarget <= TARGET_LOSS_GRACE_TICKS);
    }
}
