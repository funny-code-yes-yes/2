package com.reactivemobs;

final class VillageReputationPolicy {
    static final int POINTS_PER_STAGE = 90;
    static final int MAX_POINTS = POINTS_PER_STAGE * 4;
    static final int APPRECIATION_DURATION_TICKS = 20 * 90;
    static final int CROP_REPLANT_POINTS = 25;
    static final int HOSTILE_DEFENSE_POINTS = 50;
    static final int EMERALDS_PER_TRADE_POINT = 5;

    private VillageReputationPolicy() {}

    static int clampPoints(int points) {
        return Math.max(0, Math.min(MAX_POINTS, points));
    }

    static int stage(int points) {
        return clampPoints(points) / POINTS_PER_STAGE;
    }

    static int addPoints(int points, int amount) {
        long total = (long) clampPoints(points) + Math.max(0L, (long) amount);
        return (int) Math.min(MAX_POINTS, total);
    }

    /** Ordinary misconduct consumes one earned standing stage before warnings begin. */
    static int afterOrdinaryOffense(int points) {
        int current = clampPoints(points);
        return current >= POINTS_PER_STAGE ? current - POINTS_PER_STAGE : current;
    }

    /** Severe offenses discard earned goodwill; existing immediate-hostility rules still apply. */
    static int afterSevereOffense() {
        return 0;
    }

    static int discountPercent(int stage) {
        return switch (Math.max(0, Math.min(4, stage))) {
            case 1 -> 8;
            case 2 -> 14;
            case 3 -> 21;
            case 4 -> 28;
            default -> 0;
        };
    }

    /**
     * Special-price diff that takes {@code percent} off a price. Negative diffs make a trade
     * cheaper, so the reduction is subtracted; the price never drops below one item.
     */
    static int discountedSpecialDiff(int basePrice, int originalSpecialDiff, int percent) {
        if (percent <= 0 || basePrice <= 1) return originalSpecialDiff;
        int reduction = Math.max(1, Math.round(basePrice * percent / 100.0f));
        return originalSpecialDiff - Math.min(reduction, basePrice - 1);
    }

    static float barProgress(int points) {
        int clamped = clampPoints(points);
        if (clamped >= MAX_POINTS) return 1.0F;
        return (clamped % POINTS_PER_STAGE) / (float) POINTS_PER_STAGE;
    }

    static TradeReward tradeReward(int emeraldsSpent, int previousRemainder) {
        long total = Math.max(0L, (long) emeraldsSpent)
                + Math.max(0L, (long) previousRemainder);
        long points = total / EMERALDS_PER_TRADE_POINT;
        return new TradeReward((int) Math.min(Integer.MAX_VALUE, points),
                (int) (total % EMERALDS_PER_TRADE_POINT));
    }

    record TradeReward(int points, int remainder) {}

    static int decay(int points) {
        return Math.max(0, clampPoints(points) - POINTS_PER_STAGE);
    }
}
