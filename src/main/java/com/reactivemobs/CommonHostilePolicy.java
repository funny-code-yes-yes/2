package com.reactivemobs;

import java.util.Set;

final class CommonHostilePolicy {
    private static final Set<String> COMMON_HOSTILES = Set.of(
            "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager",
            "minecraft:skeleton", "minecraft:stray", "minecraft:wither_skeleton",
            "minecraft:creeper", "minecraft:spider", "minecraft:cave_spider", "minecraft:witch",
            "minecraft:slime", "minecraft:magma_cube", "minecraft:phantom", "minecraft:silverfish",
            "minecraft:endermite", "minecraft:enderman", "minecraft:blaze", "minecraft:ghast",
            "minecraft:guardian", "minecraft:shulker", "minecraft:breeze", "minecraft:bogged",
            "minecraft:pillager", "minecraft:vindicator", "minecraft:evoker", "minecraft:ravager",
            "minecraft:vex", "minecraft:illusioner");

    private CommonHostilePolicy() {}

    static boolean isCommonHostile(String typeId) {
        return COMMON_HOSTILES.contains(typeId);
    }

    static boolean shouldSuppressConflict(String attackerId, String victimId) {
        return isCommonHostile(attackerId) && isCommonHostile(victimId);
    }
}
