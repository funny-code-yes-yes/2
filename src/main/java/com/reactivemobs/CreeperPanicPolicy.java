package com.reactivemobs;
final class CreeperPanicPolicy {
    private CreeperPanicPolicy() {}

    static boolean shouldUseVillagerBrain(boolean villager, boolean threatIsLivingEntity) {
        return villager && threatIsLivingEntity;
    }

    static boolean shouldFlee(boolean warden, boolean boss, boolean miniboss) {
        return !warden && !boss && !miniboss;
    }
}
