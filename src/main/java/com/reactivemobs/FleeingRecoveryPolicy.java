package com.reactivemobs;

final class FleeingRecoveryPolicy {
    private FleeingRecoveryPolicy() {}

    static boolean hasRecovered(float health, float maxHealth) {
        return health >= maxHealth;
    }
}
