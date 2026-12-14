package com.reactivemobs;

final class MobGearPolicy {
    private static final float ARMOR_TRIM_CHANCE = 0.20f;
    private static final float NETHERITE_TRIM_MATERIAL_CHANCE = 0.05f;
    private static final String[] OTHER_TRIM_MATERIALS = {
            "amethyst", "copper", "diamond", "emerald", "gold", "iron", "lapis", "quartz", "redstone"
    };

    private MobGearPolicy() {}

    static boolean shouldApplyEquipmentScaling(boolean isSpawnerSpawn) {
        return !isSpawnerSpawn;
    }

    static boolean shouldSpawnWitherSkeletonBow(float roll) {
        return roll >= 0.0f && roll < 0.15f;
    }

    static int chooseArmorTier(float score, float roll) {
        if (score < 1) return roll < 0.98f ? 0 : 3;
        if (score < 8) return roll < 0.70f ? 0 : 1;
        if (score < 13) return roll < 0.35f ? 1 : roll < 0.80f ? 2 : 3;
        if (score < 18) return roll < 0.15f ? 1 : roll < 0.70f ? 2 : 3;
        if (score < 24) return roll < 0.10f ? 2 : roll < 0.75f ? 3 : 4;
        return roll < 0.05f ? 2 : roll < 0.50f ? 3 : 4;
    }

    static int toolTier(float score) {
        if (score < 8) return 0;
        if (score < 18) return 1;
        if (score < 30) return 2;
        return 3;
    }

    static float lowGearArmorChance() {
        return 0.82f;
    }

    static float armorSlotChance(float score, float difficultyMultiplier) {
        return Math.min(0.75f, (0.20f + score * 0.016f) * difficultyMultiplier);
    }

    static float armorScoreContribution(boolean countedArmor, float defense,
                                        float toughness, float enchantmentScore) {
        return countedArmor ? defense + toughness + enchantmentScore : 0;
    }

    static double gearHealthBonus(float score, float difficultyMultiplier) {
        return Math.min(4.5, 1.5 + score / 9.0) * difficultyMultiplier;
    }

    static double gearAttackBonus(float score, float difficultyMultiplier) {
        return (score >= 28 ? 1.5 : score >= 18 ? 1 : score >= 10 ? 0.5 : 0)
                * difficultyMultiplier;
    }

    static float shieldSpawnChance(float score, float difficultyMultiplier) {
        if (score < 14) return 0;
        return Math.min(0.25f, 0.08f + (score - 14) * 0.004f) * difficultyMultiplier;
    }

    static float rareEffectChance(float score) {
        return 0.01f + Math.min(32.0f, Math.max(0.0f, score)) / 32.0f * 0.02f;
    }

    static boolean isRareEffectEligible(boolean hostile, boolean creeper,
                                        boolean skeleton, boolean zombie,
                                        boolean zombifiedPiglin) {
        return hostile && (creeper || skeleton || (zombie && !zombifiedPiglin));
    }

    static boolean shouldApplyArmorTrim(float roll) {
        return roll < ARMOR_TRIM_CHANCE;
    }

    static boolean shouldUseNetheriteTrimMaterial(float roll) {
        return roll < NETHERITE_TRIM_MATERIAL_CHANCE;
    }

    static String chooseTrimMaterial(float roll) {
        if (shouldUseNetheriteTrimMaterial(roll)) return "netherite";
        float materialRoll = (roll - NETHERITE_TRIM_MATERIAL_CHANCE)
                / (1.0f - NETHERITE_TRIM_MATERIAL_CHANCE);
        int index = Math.min(OTHER_TRIM_MATERIALS.length - 1,
                Math.max(0, (int) (materialRoll * OTHER_TRIM_MATERIALS.length)));
        return OTHER_TRIM_MATERIALS[index];
    }
}
