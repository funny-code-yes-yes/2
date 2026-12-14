package com.reactivemobs;
final class CreeperPanicPolicy {
    private CreeperPanicPolicy() {}
    static boolean shouldFlee(boolean warden, boolean boss, boolean miniboss) {
        return !warden && !boss && !miniboss;
    }
}
