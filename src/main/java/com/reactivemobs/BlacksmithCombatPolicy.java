package com.reactivemobs;

final class BlacksmithCombatPolicy {
    enum Weapon {
        IRON_AXE,
        IRON_PICKAXE,
        IRON_SHOVEL,
        IRON_SWORD,
        WOODEN_SWORD,
        WOODEN_AXE,
        BOW
    }

    static final double ATTACK_REACH_SQUARED = 6.25;
    static final float SWORD_DAMAGE = 6.0f;
    static final int ATTACK_COOLDOWN_TICKS = 20;
    static final int BOW_ATTACK_COOLDOWN_TICKS = 40;
    static final double BOW_MIN_RANGE_SQUARED = 36;
    static final double BOW_MAX_RANGE_SQUARED = 576;
    static final int PATH_UPDATE_TICKS = 5;

    private BlacksmithCombatPolicy() {}

    static boolean isEnforcerProfession(boolean armorer, boolean toolsmith,
                                        boolean weaponsmith, boolean leatherworker, boolean mason,
                                        boolean fletcher, boolean butcher, boolean farmer, boolean nitwit) {
        return armorer || toolsmith || weaponsmith || leatherworker || mason || fletcher || butcher || farmer || nitwit;
    }

    static boolean shouldDefendVillage(boolean isBaby) {
        return !isBaby;
    }

    static boolean shouldWakeForNightDefense(boolean isNight, boolean hasUsableBed,
                                              boolean hostileTarget) {
        return isNight && !hasUsableBed && hostileTarget;
    }

    static Weapon weapon(boolean armorer, boolean toolsmith, boolean weaponsmith,
                         boolean leatherworker, boolean mason, boolean fletcher, boolean butcher,
                         boolean farmer, boolean nitwit) {
        if (farmer) return Weapon.IRON_SHOVEL;
        if (nitwit) return Weapon.IRON_SWORD;
        if (mason) return Weapon.IRON_PICKAXE;
        if (fletcher) return Weapon.BOW;
        if (armorer || butcher) return Weapon.IRON_AXE;
        if (leatherworker) return Weapon.WOODEN_AXE;
        if (toolsmith || weaponsmith) return Weapon.IRON_SWORD;
        return Weapon.IRON_SWORD;
    }

    static float attackDamage(Weapon weapon) {
        return switch (weapon) {
            case IRON_AXE -> 9.0f;
            case IRON_PICKAXE -> 5.0f;
            case IRON_SHOVEL -> 4.5f;
            case IRON_SWORD -> 6.0f;
            case WOODEN_SWORD -> 4.0f;
            case WOODEN_AXE -> 7.0f;
            case BOW -> 0.0f;
        };
    }

    static boolean shouldAttack(boolean hostile, boolean validTarget, boolean lineOfSight,
                                double distanceSquared, long now, long attackReadyAt) {
        return hostile && validTarget && lineOfSight
                && distanceSquared <= ATTACK_REACH_SQUARED && now >= attackReadyAt;
    }

    static boolean shouldFireBow(boolean hostile, boolean validTarget, boolean lineOfSight,
                                 double distanceSquared, long now, long attackReadyAt) {
        return hostile && validTarget && lineOfSight
                && distanceSquared >= BOW_MIN_RANGE_SQUARED
                && distanceSquared <= BOW_MAX_RANGE_SQUARED
                && now >= attackReadyAt;
    }
}
