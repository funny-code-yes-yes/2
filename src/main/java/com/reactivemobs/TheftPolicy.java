package com.reactivemobs;

final class TheftPolicy {
    private TheftPolicy() {}

    static boolean triggersTheft(boolean eligibleBlock, boolean playerPlaced, boolean creative) {
        return eligibleBlock && !playerPlaced && !creative;
    }

    static boolean shouldTrackPlayerPlacement(boolean villageStructure, boolean trackableBlock) {
        return villageStructure || trackableBlock;
    }

    static boolean shouldCountWoodStripping(boolean stripAction, boolean playerPlaced,
                                            boolean villageProperty, boolean creative) {
        return stripAction && villageProperty && !playerPlaced && !creative;
    }

    static boolean isExemptDecoration(boolean flower, boolean torch, boolean fence,
                                     boolean fern, boolean button) {
        return flower || torch || fence || fern || button;
    }

    static boolean isExemptVillageBlock(boolean fenceGate, boolean dirtPath, boolean sand) {
        return fenceGate || dirtPath || sand;
    }

    static boolean isVillageWoodTheft(boolean woodenBlock, boolean nearVillagerOrGolem) {
        return woodenBlock && nearVillagerOrGolem;
    }

    static boolean isFreeShareBlock(boolean crop, boolean freeShareBlock) {
        return crop || freeShareBlock;
    }

    static boolean isFreeTerrain(boolean shortGrass, boolean tallGrass,
                                 boolean grassBlock, boolean dirt) {
        return shortGrass || tallGrass || grassBlock || dirt;
    }

    static boolean isVillageProperty(boolean nearResidents, boolean villageFixture,
                                     boolean villageStorage, boolean nearStorageResidents,
                                     boolean villageWoodBlock, boolean freeShareBlock,
                                     boolean naturalTreeFeature, boolean villageStructure) {
        return isVillageProperty(nearResidents, villageFixture, villageStorage,
                nearStorageResidents, villageWoodBlock, freeShareBlock,
                naturalTreeFeature, villageStructure, false);
    }

    static boolean isVillageProperty(boolean nearResidents, boolean villageFixture,
                                     boolean villageStorage, boolean nearStorageResidents,
                                     boolean villageWoodBlock, boolean freeShareBlock,
                                     boolean naturalTreeFeature, boolean villageStructure,
                                     boolean freeTerrain) {
        return !freeShareBlock && !naturalTreeFeature && !freeTerrain
                && (villageStructure
                || (nearResidents && villageFixture)
                || (villageStorage && nearStorageResidents)
                || isVillageWoodTheft(villageWoodBlock, nearResidents));
    }
}
