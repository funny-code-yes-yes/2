package com.reactivemobs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

final class PiglinToolPolicy {
    enum Tool { SWORD, AXE }

    private PiglinToolPolicy() {}

    static boolean isEligiblePiglin(boolean normalPiglin, boolean zombifiedPiglin) {
        return normalPiglin && !zombifiedPiglin;
    }

    static float equipChance(float gearScore, float difficultyMultiplier) {
        return Math.min(0.36f, (0.16f + gearScore * 0.004f) * difficultyMultiplier);
    }

    static boolean shouldEquipTool(boolean normalPiglin, boolean zombifiedPiglin,
                                   boolean alreadyHasGoldWeapon, float roll, float chance) {
        return isEligiblePiglin(normalPiglin, zombifiedPiglin)
                && !alreadyHasGoldWeapon && roll < chance;
    }

    // When the mod assigns a gold weapon, swords are selected 85% of the time.
    static Tool chooseTool(float roll) {
        return roll < 0.85f ? Tool.SWORD : Tool.AXE;
    }

    static boolean isGoldTool(Item item) {
        return item == Items.GOLDEN_SWORD || item == Items.GOLDEN_AXE;
    }

    // Shared dig helpers remain for zombie mining; Piglins no longer call them.
    static boolean isDiggableByTool(BlockState state, Item item) {
        return (item instanceof PickaxeItem && ZombieDigPolicy.isPickaxeBlock(state))
                || (item instanceof AxeItem && state.is(BlockTags.MINEABLE_WITH_AXE));
    }

    static boolean canBreakBlock(boolean mobGriefing, boolean bastionStructureBlock,
                                 boolean hasBlockEntity, float hardness, boolean diggable,
                                 boolean requiresCorrectTool, boolean correctTool) {
        return mobGriefing && !bastionStructureBlock && !hasBlockEntity && hardness >= 0
                && diggable && (!requiresCorrectTool || correctTool);
    }

    static boolean isBastionStructureBlock(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(
                pos, holder -> holder.is(BuiltinStructures.BASTION_REMNANT)) != null;
    }
}
