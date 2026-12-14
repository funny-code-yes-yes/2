package com.reactivemobs;

final class PiglinBruteGearPolicy {
    enum Weapon { SWORD, AXE }

    private PiglinBruteGearPolicy() {}

    static int chooseDiamondSlot(float roll) {
        if (roll < 0.25f) return 0;
        if (roll < 0.50f) return 1;
        if (roll < 0.75f) return 2;
        return 3;
    }

    static Weapon chooseWeapon(float roll) {
        return roll < 0.5f ? Weapon.SWORD : Weapon.AXE;
    }

    // Additional Brute armor pieces become diamond according to the same
    // tier distribution used by the mod's normal armor scaling. Non-diamond
    // tiers are represented as gold for Brutes.
    static boolean shouldUpgradeAdditionalArmorToDiamond(float score, float roll) {
        return MobGearPolicy.chooseArmorTier(score, roll) == 4;
    }
}
