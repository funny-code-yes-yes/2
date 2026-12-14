package com.reactivemobs;

import java.util.Locale;

final class VillagerStandingPolicy {
    static final int NORMAL = 0;
    static final int WARNED = 1;
    static final int HOSTILE = 2;
    static final int FINAL_WARNING = 3;
    static final int WARNING_TICKS = 20 * 60;
    static final int FINAL_WARNING_TICKS = 20 * 90;
    static final int HOSTILE_TICKS = TradeRefusalPolicy.REFUSAL_TICKS;
    static final int WARNING_PRICE_INCREASE = 3;
    static final int FINAL_WARNING_PRICE_INCREASE = 5;
    static final int HOSTILE_PRICE_INCREASE = 7;
    static final int HOSTILE_GOLEM_CHECK_INTERVAL_TICKS = 50;
    private VillagerStandingPolicy() {}

    static int afterOffense(int currentState, boolean theftOrLethalAttack) {
        if (theftOrLethalAttack || currentState == FINAL_WARNING || currentState == HOSTILE) {
            return HOSTILE;
        }
        return currentState == WARNED ? FINAL_WARNING : WARNED;
    }

    static boolean isImmediateHostility(boolean babyVillager, boolean lethalAttack) {
        return babyVillager || lethalAttack;
    }

    static int afterVillagerHit(int currentState, boolean babyVillager, boolean lethalAttack) {
        if (isImmediateHostility(babyVillager, lethalAttack) || currentState == HOSTILE) {
            return HOSTILE;
        }
        // Hitting an adult villager goes straight to Dissonant (from Neutral or Waning);
        // hitting again while already Dissonant exiles the player.
        return currentState == FINAL_WARNING ? HOSTILE : FINAL_WARNING;
    }

    static boolean shouldRefuseDissonantTrade(int stableVillagerRoll) {
        long stableBucket = Math.abs((long) stableVillagerRoll) % 100L;
        return stableBucket < 30L;
    }

    static int durationTicks(int state) {
        if (state == HOSTILE) return HOSTILE_TICKS;
        return state == FINAL_WARNING ? FINAL_WARNING_TICKS : WARNING_TICKS;
    }

    static boolean isWarning(int state) {
        return state == WARNED || state == FINAL_WARNING;
    }

    static int warningPriceMultiplier(int state) {
        if (state == HOSTILE) return HOSTILE_PRICE_INCREASE;
        return state == FINAL_WARNING ? FINAL_WARNING_PRICE_INCREASE : WARNING_PRICE_INCREASE;
    }

    static int warningPriceSpecialDiff(int priceWithoutSpecialAdjustment,
                                       int originalSpecialPriceDiff, int multiplier) {
        long originalPrice = Math.max(1L,
                (long) priceWithoutSpecialAdjustment + originalSpecialPriceDiff);
        long adjustedDiff = originalPrice * (long) multiplier
                - priceWithoutSpecialAdjustment;
        return (int) Math.max(Integer.MIN_VALUE,
                Math.min(Integer.MAX_VALUE, adjustedDiff));
    }

    static String storageKey(String dimension, int centerX, int centerZ) {
        return dimension + "|" + centerX + "|" + centerZ;
    }

    static String formatRemainingTime(long remainingTicks) {
        long remainingSeconds = remainingTicks <= 0
                ? 0L : 1L + (remainingTicks - 1L) / 20L;
        return String.format(Locale.ROOT, "%d:%02d",
                remainingSeconds / 60L, remainingSeconds % 60L);
    }

    static boolean shouldCheckHostileGolemSpawn(int state, long gameTime) {
        return state == HOSTILE && gameTime % HOSTILE_GOLEM_CHECK_INTERVAL_TICKS == 0;
    }

    static Resolution resolve(int currentState, long now, long until) {
        int state = currentState;
        while (state != NORMAL && now >= until) {
            // Standing relaxes one stage at a time: Exiled -> Dissonant -> Waning -> Neutral.
            if (state == HOSTILE) {
                state = FINAL_WARNING;
                until += durationTicks(state);
            } else if (state == FINAL_WARNING) {
                state = WARNED;
                until += durationTicks(state);
            } else {
                state = NORMAL;
                until = 0;
            }
        }
        return new Resolution(state, until);
    }

    record Resolution(int state, long until) {}

}
