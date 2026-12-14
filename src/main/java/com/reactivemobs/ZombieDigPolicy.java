package com.reactivemobs;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class ZombieDigPolicy {
    static final double TOOL_TARGET_RANGE = 22.0;
    static final double TOOL_BLOCK_REACH = 4.5;

    private ZombieDigPolicy() {}

    static boolean isShovelBlock(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.DIRT_PATH) || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY);
    }

    static boolean isPickaxeBlock(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.DIRT_PATH) || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY) || state.is(Blocks.STONE)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE) || state.is(Blocks.TUFF)
                || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE)
                || state.is(Blocks.GRANITE) || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.CRACKED_STONE_BRICKS)
                || isPickaxeDripstone(state.is(Blocks.DRIPSTONE_BLOCK), state.is(Blocks.POINTED_DRIPSTONE));
    }

    static boolean isPickaxeDripstone(boolean dripstoneBlock, boolean pointedDripstone) {
        return dripstoneBlock || pointedDripstone;
    }

    static boolean isDiggableBlock(BlockState state) {
        return isShovelBlock(state) || isPickaxeBlock(state);
    }

    static boolean isDiggableByTool(BlockState state, boolean shovel) {
        return shovel ? isShovelBlock(state) : isPickaxeBlock(state);
    }

    static float blockBreakProgressPerTick(float toolSpeed, float hardness, boolean correctTool) {
        return blockBreakProgressPerTick(toolSpeed, hardness, correctTool, -1, -1,
                false, false, true);
    }

    static float blockBreakProgressPerTick(float toolSpeed, float hardness, boolean correctTool,
                                          int hasteLevel, int fatigueLevel,
                                          boolean underwater, boolean aquaAffinity, boolean onGround) {
        if (toolSpeed <= 0 || hardness <= 0) return 0;
        float speed = toolSpeed;
        if (hasteLevel >= 0) speed *= 1.0f + 0.2f * (hasteLevel + 1);
        if (fatigueLevel >= 0) {
            speed *= switch (fatigueLevel) {
                case 0 -> 0.3f;
                case 1 -> 0.09f;
                case 2 -> 0.0027f;
                default -> 0.00081f;
            };
        }
        if (underwater && !aquaAffinity) speed /= 5.0f;
        if (!onGround) speed /= 5.0f;
        return speed / (hardness * (correctTool ? 30.0f : 100.0f));
    }

    static boolean shouldTreatPathAsUnreachable(boolean pathFound, boolean pathCanReach,
                                                boolean inMeleeRange, boolean lineOfSight) {
        if (inMeleeRange && lineOfSight) return false;
        return !pathFound || !pathCanReach;
    }

    static boolean isWithinToolTargetRange(double distance) {
        return distance <= TOOL_TARGET_RANGE;
    }

    static boolean isWithinToolBlockReach(double distance) {
        return distance <= TOOL_BLOCK_REACH;
    }

}
