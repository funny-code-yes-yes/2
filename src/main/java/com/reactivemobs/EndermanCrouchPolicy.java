package com.reactivemobs;

final class EndermanCrouchPolicy {
    private EndermanCrouchPolicy() {}

    static boolean shouldCrouch(boolean gapAhead, boolean underLowCeiling) {
        return gapAhead || underLowCeiling;
    }
}
