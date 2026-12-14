package com.reactivemobs;

final class ZombieCrawlPolicy {
    private ZombieCrawlPolicy() {}

    static boolean shouldCrawl(boolean gapAhead, boolean underGap) {
        return gapAhead || underGap;
    }
}
