package com.reactivemobs;

final class PickaxeTargetPolicy {
    private PickaxeTargetPolicy() {}

    static boolean canAcquireThroughWalls(boolean hasPickaxe, boolean targetable,
                                          boolean hasLineOfSight, boolean alreadyHasTarget,
                                          double distanceSquared) {
        return canAcquireThroughWalls(hasPickaxe, targetable, hasLineOfSight,
                alreadyHasTarget, distanceSquared, ZombieDigPolicy.TOOL_TARGET_RANGE);
    }

    static boolean canAcquireThroughWalls(boolean hasPickaxe, boolean targetable,
                                          boolean hasLineOfSight, boolean alreadyHasTarget,
                                          double distanceSquared, double range) {
        return hasPickaxe && targetable && !hasLineOfSight && !alreadyHasTarget
                && range > 0 && distanceSquared <= range * range;
    }
}
