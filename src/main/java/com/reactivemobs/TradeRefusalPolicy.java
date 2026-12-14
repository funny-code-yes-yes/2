package com.reactivemobs;

final class TradeRefusalPolicy {
    static final int REFUSAL_TICKS = 20 * 60 * 5;
    static final int VANILLA_OVERLAY_TICKS = 60;

    private TradeRefusalPolicy() {}

    static long extendUntil(long now, long currentUntil) {
        long proposedUntil;
        try {
            proposedUntil = Math.addExact(now, REFUSAL_TICKS);
        } catch (ArithmeticException overflow) {
            proposedUntil = Long.MAX_VALUE;
        }
        return Math.max(currentUntil, proposedUntil);
    }

    static long remainingTicks(long now, long refusalUntil) {
        if (refusalUntil <= now) return 0L;
        try {
            return Math.subtractExact(refusalUntil, now);
        } catch (ArithmeticException overflow) {
            return Long.MAX_VALUE;
        }
    }

    static boolean shouldDisplayHostileStatus(long now, long tradeNoticeUntil) {
        return now >= tradeNoticeUntil;
    }
}
