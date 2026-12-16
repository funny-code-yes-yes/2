package com.reactivemobs;

final class ZombieCrawlPolicy {
    private ZombieCrawlPolicy() {}

    static boolean shouldUseCrawlPath(boolean standingPathReachable, boolean crawlPathReachable) {
        return !standingPathReachable && crawlPathReachable;
    }
}
