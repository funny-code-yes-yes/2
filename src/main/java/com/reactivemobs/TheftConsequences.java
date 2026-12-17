package com.reactivemobs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = ReactiveMobs.MODID)
public final class TheftConsequences {
    private static final String DATA_NAME = "reactive_mobs_player_placed";
    private static final String TRADE_REFUSAL_TAG = "reactive_mobs_trade_refusal_until";
    private static final String VILLAGER_STANDING_TAG = "reactive_mobs_villager_standing";
    private static final String VILLAGER_STANDING_UNTIL_TAG = "reactive_mobs_villager_standing_until";
    private static final String VILLAGE_STANDINGS_TAG = "reactive_mobs_village_standings";
    private static final String VILLAGE_REPUTATIONS_TAG = "reactive_mobs_village_reputations";
    private static final String BLACKSMITH_WEAPON_TAG = "reactive_mobs_hostile_blacksmith_sword";
    private static final String SLEEP_REGENERATION_TAG = "reactive_mobs_sleep_regeneration";
    private static final String SLEEP_REGENERATION_PREVIOUS_TAG = "reactive_mobs_sleep_regeneration_previous";
    private static final String PRESERVE_VILLAGE_HOSTILITY_ON_RESPAWN_TAG =
            "reactive_mobs_preserve_village_hostility_on_respawn";
    private static final int VILLAGE_STORAGE_RESIDENT_RADIUS = 32;
    static final int ANGER_TICKS = VillagerStandingPolicy.HOSTILE_TICKS;
    private static final int ACTION_BAR_NOTICE_DISPLAY_TICKS = TradeRefusalPolicy.VANILLA_OVERLAY_TICKS;

    private static final Map<UUID, GolemAnger> GOLEM_ANGER = new HashMap<>();
    private static final Map<UUID, EnforcerDefense> ENFORCER_DEFENSES = new HashMap<>();
    private static final Map<UUID, EnforcerMobDefense> ENFORCER_MOB_DEFENSES = new HashMap<>();
    private static final Map<UUID, BlacksmithAssault> BLACKSMITH_ATTACKS = new HashMap<>();
    private static final Map<UUID, VillageReturn> VILLAGE_RETURNS = new HashMap<>();
    private static final Map<PlayerVillageKey, VillageEviction> VILLAGE_EVICTIONS = new HashMap<>();
    private static final Map<UUID, WarningPriceAdjustment> WARNING_PRICE_ADJUSTMENTS = new HashMap<>();
    private static final Map<UUID, ActionBarNotice> ACTION_BAR_NOTICES = new HashMap<>();
    private static final Map<UUID, ActiveVillageBar> VILLAGE_REPUTATION_BARS = new HashMap<>();
    private static final Map<CropHarvestKey, PendingCropHarvest> PENDING_CROP_HARVESTS = new HashMap<>();
    private static final Map<ContributionKey, Long> CONTRIBUTION_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, TradeProgress> TRADE_PROGRESS = new HashMap<>();

    private static final class GolemAnger {
        UUID player;
        ResourceKey<Level> dimension;
        long until;
    }

    private static class BlacksmithAssault {
        UUID player;
        VillageKey village;
        ResourceKey<Level> dimension;
        long nextPathUpdate;
        long attackReadyAt;
        boolean restSuspended;
    }

    private static final class EnforcerDefense extends BlacksmithAssault {
        long until;
    }

    private static final class EnforcerMobDefense extends BlacksmithAssault {
        UUID target;
        long until;
    }

    private record VillageKey(ResourceKey<Level> dimension, int centerX, int centerZ) {}

    private record PlayerVillageKey(UUID player, VillageKey village) {}

    private record VillageSite(VillageKey key, BlockPos center, boolean identified) {}

    private static final class VillageEviction {
        UUID player;
        VillageKey village;
        ResourceKey<Level> dimension;
        BlockPos center;
        final Set<UUID> enforcers = new HashSet<>();
        boolean suspended;
        boolean evicted;
        long reentryUntil;
    }

    private static final class VillageReturn {
        UUID player;
        VillageKey village;
        ResourceKey<Level> dimension;
        BlockPos center;
        long nextPathUpdate;
        long expiresAt;
        boolean restSuspended;
    }

    private static final class WarningPriceAdjustment {
        MerchantOffers offers;
        int multiplier;
        final Map<MerchantOffer, Integer> originalSpecialPriceDiffs = new IdentityHashMap<>();
    }

    private record ActionBarNotice(ResourceKey<Level> dimension, long until) {}
    private record ActiveVillageBar(VillageKey village, ServerBossEvent bar) {}
    private record CropHarvestKey(UUID player, ResourceKey<Level> dimension, long pos) {}
    private record PendingCropHarvest(VillageKey village, long expiresAt) {}
    private record ContributionKey(UUID player, VillageKey village, String type) {}

    private static final class TradeProgress {
        MerchantOffers offers;
        final Map<MerchantOffer, Integer> uses = new IdentityHashMap<>();
    }

    private static final Set<Block> VILLAGE_STORAGE_BLOCKS =
            Set.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL);
    private static final Set<Block> VILLAGE_FREE_SHARE_BLOCKS =
            Set.of(Blocks.HAY_BLOCK, Blocks.PUMPKIN, Blocks.CARVED_PUMPKIN,
                    Blocks.MELON, Blocks.POPPY);
    private static final Set<Block> VILLAGE_BUILDING_BLOCKS = Set.of(
            Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICKS, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE,
            Blocks.SMOOTH_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE,
            Blocks.SMOOTH_RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.GLASS_PANE,
            Blocks.GRAVEL);
    private static final Set<Block> VILLAGE_JOB_SITES = Set.of(
            Blocks.FLETCHING_TABLE, Blocks.SMITHING_TABLE, Blocks.CARTOGRAPHY_TABLE,
            Blocks.LOOM, Blocks.COMPOSTER, Blocks.GRINDSTONE, Blocks.STONECUTTER,
            Blocks.BLAST_FURNACE, Blocks.SMOKER, Blocks.LECTERN, Blocks.BREWING_STAND,
            Blocks.CAULDRON);

    private static final class PlacementData extends SavedData {
        private final HashSet<Long> positions = new HashSet<>();

        static PlacementData load(CompoundTag tag, HolderLookup.Provider registries) {
            PlacementData data = new PlacementData();
            Tag raw = tag.get("positions");
            if (raw instanceof LongArrayTag longs) {
                for (long pos : longs.getAsLongArray()) data.positions.add(pos);
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("positions", new LongArrayTag(positions.stream().mapToLong(Long::longValue).toArray()));
            return tag;
        }
    }

    private static PlacementData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PlacementData::new, PlacementData::load), DATA_NAME);
    }

    private static boolean isVillageWoodBlock(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_TRAPDOORS)
                || state.is(BlockTags.WOODEN_PRESSURE_PLATES)
                || state.is(BlockTags.WOODEN_BUTTONS);
    }

    private static boolean isTreeFeatureLog(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(BlockTags.LOGS)) return false;
        int leaves = 0;
        for (int x = -4; x <= 4; x++) {
            for (int y = -3; y <= 24; y++) {
                for (int z = -4; z <= 4; z++) {
                    if (level.getBlockState(pos.offset(x, y, z)).is(BlockTags.LEAVES)
                            && ++leaves >= 3) return true;
                }
            }
        }
        return false;
    }

    private static boolean isFreeShareBlock(BlockState state) {
        return TheftPolicy.isFreeShareBlock(
                state.is(BlockTags.CROPS),
                VILLAGE_FREE_SHARE_BLOCKS.contains(state.getBlock()));
    }

    private static boolean isFreeTerrain(BlockState state) {
        return TheftPolicy.isFreeTerrain(
                state.is(Blocks.SHORT_GRASS), state.is(Blocks.TALL_GRASS),
                state.is(Blocks.GRASS_BLOCK), state.is(Blocks.DIRT));
    }

    private static boolean hasNearbyResidents(ServerLevel level, BlockPos pos) {
        return hasNearbyResidents(level, pos, 16);
    }

    private static boolean hasNearbyResidents(ServerLevel level, BlockPos pos, int radius) {
        AABB villageArea = new AABB(pos).inflate(radius);
        return !level.getEntitiesOfClass(Villager.class, villageArea, Entity::isAlive).isEmpty()
                || !level.getEntitiesOfClass(IronGolem.class, villageArea, Entity::isAlive).isEmpty();
    }

    private static boolean isVillageStructureBlock(ServerLevel level, BlockPos pos) {
        return level.structureManager()
                .getStructureWithPieceAt(pos, StructureTags.VILLAGE)
                .isValid();
    }

    private static boolean isExemptVillageBlock(BlockState state) {
        return TheftPolicy.isExemptVillageBlock(
                state.getBlock() instanceof FenceGateBlock,
                state.is(Blocks.DIRT_PATH),
                state.is(Blocks.SAND) || state.is(Blocks.RED_SAND));
    }

    private static boolean isVillagePropertyBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (isExemptVillageBlock(state)
                || state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS)
                || isFreeShareBlock(state) || isFreeTerrain(state)
                || TheftPolicy.isExemptDecoration(state.is(BlockTags.FLOWERS),
                        state.getBlock() instanceof TorchBlock,
                        state.getBlock() instanceof FenceBlock,
                        state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN),
                        state.getBlock() instanceof ButtonBlock)) return false;
        boolean villageStorage = VILLAGE_STORAGE_BLOCKS.contains(state.getBlock());
        boolean villageFixture = state.is(Blocks.BELL) || state.is(BlockTags.BEDS)
                || VILLAGE_JOB_SITES.contains(state.getBlock())
                || VILLAGE_BUILDING_BLOCKS.contains(state.getBlock())
                || state.is(BlockTags.STONE_BRICKS) || state.is(BlockTags.STAIRS)
                || state.is(BlockTags.SLABS) || state.is(BlockTags.WALLS)
                || state.is(Blocks.FARMLAND);
        boolean villageWood = isVillageWoodBlock(state);
        boolean villageStructure = isVillageStructureBlock(level, pos);
        // Nothing here can count as village property, so skip the entity searches entirely.
        if (!villageStructure && !villageStorage && !villageFixture && !villageWood) return false;
        boolean nearResidents = hasNearbyResidents(level, pos);
        boolean nearStorageResidents = villageStorage
                && (villageStructure || nearResidents
                || hasNearbyResidents(level, pos, VILLAGE_STORAGE_RESIDENT_RADIUS));
        return TheftPolicy.isVillageProperty(
                nearResidents, villageFixture, villageStorage, nearStorageResidents,
                villageWood, false,
                (nearResidents || villageStructure) && isTreeFeatureLog(level, pos, state),
                villageStructure, false);
    }

    private static boolean isImmediateTheftBlock(BlockState state) {
        return state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST);
    }

    private static boolean shouldTrack(BlockState state) {
        return !isExemptVillageBlock(state)
                && (VILLAGE_JOB_SITES.contains(state.getBlock())
                || VILLAGE_STORAGE_BLOCKS.contains(state.getBlock())
                || VILLAGE_BUILDING_BLOCKS.contains(state.getBlock())
                || state.is(BlockTags.STONE_BRICKS) || state.is(BlockTags.STAIRS)
                || state.is(BlockTags.SLABS) || state.is(BlockTags.WALLS)
                || state.is(Blocks.BELL) || state.is(BlockTags.BEDS)
                || state.is(Blocks.FARMLAND)
                || isVillageWoodBlock(state)
                || ZombieDigPolicy.isDiggableBlock(state));
    }

    public static boolean isPlayerPlaced(ServerLevel level, BlockPos pos) {
        return data(level).positions.contains(pos.asLong());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof Player)) return;
        if (event.getEntity() instanceof ServerPlayer planter
                && event.getPlacedBlock().getBlock() instanceof CropBlock) {
            CropHarvestKey cropKey = new CropHarvestKey(planter.getUUID(), level.dimension(),
                    event.getPos().asLong());
            PendingCropHarvest pending = PENDING_CROP_HARVESTS.remove(cropKey);
            if (pending != null && level.getGameTime() <= pending.expiresAt()) {
                VillageSite plantedSite = villageSite(level, event.getPos());
                if (plantedSite.identified() && plantedSite.key().equals(pending.village())) {
                    grantVillageContribution(planter, plantedSite.key(),
                            VillageReputationPolicy.CROP_REPLANT_POINTS, "crop", 20 * 10);
                }
            }
        }
        boolean trackableBlock = shouldTrack(event.getPlacedBlock());
        if (isExemptVillageBlock(event.getPlacedBlock())) return;
        boolean villageStructure = !trackableBlock
                && isVillageStructureBlock(level, event.getPos());
        if (!TheftPolicy.shouldTrackPlayerPlacement(villageStructure, trackableBlock)) return;
        PlacementData data = data(level);
        data.positions.add(event.getPos().asLong());
        data.setDirty();
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        PlacementData data = data(level);
        boolean wasPlayerPlaced = data.positions.remove(event.getPos().asLong());
        if (wasPlayerPlaced) {
            data.setDirty();
            return; // player-built blocks are never village property
        }
        if (player.isCreative()) return;
        // Hard guard at the event boundary as well as in property classification:
        // these ordinary traversal/terrain blocks must never create griefing.
        if (isExemptVillageBlock(event.getState())) return;

        if (event.getState().getBlock() instanceof CropBlock crop
                && crop.isMaxAge(event.getState())) {
            VillageSite cropSite = villageSite(level, event.getPos());
            if (cropSite.identified()) {
                PENDING_CROP_HARVESTS.put(new CropHarvestKey(player.getUUID(), level.dimension(),
                        event.getPos().asLong()), new PendingCropHarvest(cropSite.key(),
                        level.getGameTime() + 20 * 30));
            }
        }

        if (TheftPolicy.triggersTheft(
                isVillagePropertyBlock(level, event.getPos(), event.getState()),
                false, player.isCreative())) {
            recordOffense(level, player, event.getPos(),
                    isImmediateTheftBlock(event.getState()));
        }
    }

    @SubscribeEvent
    public static void onWoodStripped(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated()
                || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getContext().getPlayer() instanceof ServerPlayer player)) return;
        BlockState result = event.getFinalState();
        boolean villageProperty = event.getState().is(BlockTags.LOGS)
                && result.is(BlockTags.LOGS) && !event.getState().equals(result)
                && isVillagePropertyBlock(level, event.getPos(), event.getState());
        if (!villageProperty) return;
        boolean playerPlaced = isPlayerPlaced(level, event.getPos());
        if (TheftPolicy.shouldCountWoodStripping(true, playerPlaced, villageProperty,
                player.isCreative() || player.isSpectator())) {
            recordOffense(level, player, event.getPos(), false);
        }
    }

    @SubscribeEvent
    public static void onVillagerJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !(event.getLevel() instanceof ServerLevel)) return;
        if (villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG)) {
            clearBlacksmithWeapon(villager);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)) return;
        if (player.isCreative() || player.isSpectator()
                || !VILLAGE_STORAGE_BLOCKS.contains(level.getBlockState(event.getPos()).getBlock())
                || (!isVillageStructureBlock(level, event.getPos())
                && !hasNearbyResidents(level, event.getPos(), VILLAGE_STORAGE_RESIDENT_RADIUS))) return;
        PlacementData data = data(level);
        if (TheftPolicy.triggersTheft(true, data.positions.contains(event.getPos().asLong()), player.isCreative())) {
            recordOffense(level, player, event.getPos(), true);
        }
    }

    @SubscribeEvent
    public static void onHostileMobKilledForVillage(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Enemy)
                || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || player.isCreative() || player.isSpectator()
                || !(player.level() instanceof ServerLevel level)) return;
        VillageSite site = villageSite(level, event.getEntity().blockPosition());
        if (!site.identified()
                || horizontalDistanceSquared(event.getEntity(), site.center()) > 48.0 * 48.0
                || horizontalDistanceSquared(player, site.center()) > 48.0 * 48.0
                || (!hasNearbyResidents(level, event.getEntity().blockPosition(), 16)
                && level.getEntitiesOfClass(IronGolem.class,
                        new AABB(event.getEntity().blockPosition()).inflate(16), IronGolem::isAlive).isEmpty())) return;
        grantVillageContribution(player, site.key(),
                VillageReputationPolicy.HOSTILE_DEFENSE_POINTS, "defense", 20 * 30);
    }

    @SubscribeEvent
    public static void onIronGolemKilled(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof IronGolem golem)
                || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || player.isCreative() || player.isSpectator()
                || !(player.level() instanceof ServerLevel level)
                || !isVillageGolem(level, golem)) return;
        recordOffense(level, player, golem.blockPosition(), true);
        if (!player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
            player.getPersistentData().putLong(TRADE_REFUSAL_TAG,
                    level.getServer().overworld().getGameTime() + TradeRefusalPolicy.REFUSAL_TICKS);
        }
    }

    /** Any nonlethal hit on a village golem immediately makes the player hostile; lethal hits are handled on death. */
    @SubscribeEvent
    public static void onIronGolemDamaged(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof IronGolem golem)
                || !(golem.level() instanceof ServerLevel level)) return;
        ServerPlayer player = attackingPlayer(event.getSource());
        if (player == null || player.isCreative() || player.isSpectator()
                || !isVillageGolem(level, golem)
                || event.getNewDamage() >= golem.getHealth()) return;
        recordOffense(level, player, golem.blockPosition(), true);
    }

    /** Player-built golems are not village property; neither are golems with no village around them. */
    private static boolean isVillageGolem(ServerLevel level, IronGolem golem) {
        return !golem.isPlayerCreated() && villageSite(level, golem.blockPosition()).identified();
    }

    @SubscribeEvent
    public static void onPlayerDeathResetStanding(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Death always ends village hostility, regardless of who or what killed the player.
        resetVillagerStanding(player);
        Behaviors.clearPiglinHostilityForPlayer(player);
    }

    @SubscribeEvent
    public static void onPlayerCloneResetStanding(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player)) return;
        // Clear legacy preservation data on the original and reset the newly cloned player.
        event.getOriginal().getPersistentData().remove(PRESERVE_VILLAGE_HOSTILITY_ON_RESPAWN_TAG);
        resetVillagerStanding(player);
    }

    @SubscribeEvent
    public static void onVillagerDamaged(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !(villager.level() instanceof ServerLevel level)) return;
        Entity sourceEntity = event.getSource().getEntity();
        if (isVillageEnforcer(villager) && !villager.isSleeping()
                && !isVanillaVillagerRestTime(level)
                && sourceEntity instanceof Mob attacker && attacker instanceof Enemy
                && attacker.isAlive()
                && !BLACKSMITH_ATTACKS.containsKey(villager.getUUID())
                && !ENFORCER_DEFENSES.containsKey(villager.getUUID())) {
            defendEnforcerFromMob(villager, attacker, level);
        }
        ServerPlayer player = attackingPlayer(event.getSource());
        if (player == null || player.isCreative() || player.isSpectator()) return;
        if (!player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)
                && isVillageEnforcer(villager)) defendEnforcerSelf(villager, player, level);
        boolean lethal = event.getNewDamage() >= villager.getHealth();
        recordVillagerHit(level, player, villager, lethal);
    }

    private static ServerPlayer attackingPlayer(net.minecraft.world.damagesource.DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof ServerPlayer serverPlayer ? serverPlayer
                : source.getDirectEntity() instanceof ServerPlayer directPlayer ? directPlayer : null;
    }

    @SubscribeEvent
    public static void onBedInteraction(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level)
                || !level.getBlockState(event.getPos()).is(BlockTags.BEDS)) return;
        reserveActionBarNotice(level, player);
    }

    @SubscribeEvent
    public static void onMerchantInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (refuseTrade(player, event.getTarget(), event.getHand())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMerchantInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player
                && refuseTrade(player, event.getTarget(), event.getHand())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onVillagerTradeOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getContainer() instanceof MerchantMenu menu)
                || player.isCreative() || player.isSpectator()) return;
        updateWarningPriceForMenu(player, menu,
                player.serverLevel().getServer().overworld().getGameTime());
    }

    @SubscribeEvent
    public static void onVillagerTradeClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restoreWarningPrice(player.getUUID());
            TRADE_PROGRESS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerSleepAttempt(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        if (player.isCreative() || player.isSpectator()
                || !(player.level() instanceof ServerLevel level)) return;

        VillageSite site = villageSite(level, event.getPos());
        if (!site.identified()) return;
        long standingNow = level.getServer().overworld().getGameTime();
        if (villagerStanding(player, standingNow, site.key(), true)
                != VillagerStandingPolicy.HOSTILE) return;

        event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
        player.displayClientMessage(Component.translatable(
                "message.reactive_mobs.exiled_no_rest"), true);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restoreWarningPrice(player.getUUID());
            removeVillageReputationBar(player);
            TRADE_PROGRESS.remove(player.getUUID());
            CONTRIBUTION_COOLDOWNS.keySet().removeIf(key -> key.player().equals(player.getUUID()));
            PENDING_CROP_HARVESTS.keySet().removeIf(key -> key.player().equals(player.getUUID()));
            ACTION_BAR_NOTICES.remove(player.getUUID());
        }
    }

    private static boolean refuseTrade(ServerPlayer player, Entity target, InteractionHand hand) {
        if (!(target instanceof Merchant) || player.isCreative() || player.isSpectator()
                || player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)
                || !(player.level() instanceof ServerLevel level)) return false;
        long now = level.getServer().overworld().getGameTime();
        VillageSite site = target instanceof Villager villager
                ? villageSite(level, villager.blockPosition()) : null;
        VillageKey village = site == null ? null : site.key();
        int standing = village == null ? VillagerStandingPolicy.NORMAL
                : villagerStanding(player, now, village, site.identified());
        long remaining = TradeRefusalPolicy.remainingTicks(
                now, player.getPersistentData().getLong(TRADE_REFUSAL_TAG));
        if (standing == VillagerStandingPolicy.FINAL_WARNING
                && target instanceof Villager villager
                && VillagerStandingPolicy.shouldRefuseDissonantTrade(
                        villager.getUUID().hashCode())) {
            if (hand == InteractionHand.MAIN_HAND) {
                player.displayClientMessage(Component.translatable(
                        "message.reactive_mobs.trade_refused_vandals")
                        .withStyle(ChatFormatting.RED), true);
            }
            return true;
        }
        if (standing != VillagerStandingPolicy.HOSTILE && remaining == 0) return false;
        if (hand == InteractionHand.MAIN_HAND) {
            if (standing == VillagerStandingPolicy.HOSTILE && village != null) {
                remaining = Math.max(remaining, TradeRefusalPolicy.remainingTicks(
                        now, villageStandingUntil(player, village)));
            }
            showPriorityActionBarMessage(level, player,
                    Component.translatable("message.reactive_mobs.trade_refused"));
        }
        return true;
    }

    private static String standingStorageKey(VillageKey village) {
        return VillagerStandingPolicy.storageKey(village.dimension().location().toString(),
                village.centerX(), village.centerZ());
    }

    private static int villagerStanding(ServerPlayer player, long now, VillageKey village,
                                        boolean allowLegacyMigration) {
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
            return VillagerStandingPolicy.NORMAL;
        }
        CompoundTag playerData = player.getPersistentData();
        CompoundTag standings = playerData.getCompound(VILLAGE_STANDINGS_TAG);
        String key = standingStorageKey(village);
        int legacyState = playerData.getInt(VILLAGER_STANDING_TAG);
        if (legacyState > VillagerStandingPolicy.NORMAL && allowLegacyMigration) {
            if (!standings.contains(key)) {
                CompoundTag migratedState = new CompoundTag();
                migratedState.putInt("state", legacyState);
                migratedState.putLong("until", playerData.getLong(VILLAGER_STANDING_UNTIL_TAG));
                standings.put(key, migratedState);
            }
            playerData.remove(VILLAGER_STANDING_TAG);
            playerData.remove(VILLAGER_STANDING_UNTIL_TAG);
        }

        CompoundTag villageState = standings.getCompound(key);
        int state = villageState.getInt("state");
        long until = villageState.getLong("until");
        if (state <= VillagerStandingPolicy.NORMAL) {
            standings.remove(key);
            if (standings.isEmpty()) playerData.remove(VILLAGE_STANDINGS_TAG);
            else playerData.put(VILLAGE_STANDINGS_TAG, standings);
            return VillagerStandingPolicy.NORMAL;
        }
        VillagerStandingPolicy.Resolution resolved =
                VillagerStandingPolicy.resolve(state, now, until);
        if (resolved.state() == VillagerStandingPolicy.NORMAL) {
            standings.remove(key);
        } else {
            villageState.putInt("state", resolved.state());
            villageState.putLong("until", resolved.until());
            standings.put(key, villageState);
        }
        if (standings.isEmpty()) playerData.remove(VILLAGE_STANDINGS_TAG);
        else playerData.put(VILLAGE_STANDINGS_TAG, standings);
        return resolved.state();
    }

    private static long villageStandingUntil(ServerPlayer player, VillageKey village) {
        return player.getPersistentData().getCompound(VILLAGE_STANDINGS_TAG)
                .getCompound(standingStorageKey(village)).getLong("until");
    }

    private static void recordOffense(ServerLevel level, ServerPlayer player,
                                      BlockPos pos, boolean theftOrLethalAttack) {
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) return;
        long now = level.getServer().overworld().getGameTime();
        VillageSite site = villageSite(level, pos);
        applyReputationPenalty(player, site, now, theftOrLethalAttack);
        int current = villagerStanding(player, now, site.key(), site.identified());
        int next = VillagerStandingPolicy.afterOffense(current, theftOrLethalAttack);
        applyOffenseState(level, player, site, now, current, next);
    }

    /**
     * Applies the positive-reputation consequence of an offense without
     * short-circuiting the separate negative-standing state transition.
     */
    private static void applyReputationPenalty(ServerPlayer player, VillageSite site,
                                               long now, boolean severe) {
        if (!site.identified()) return;
        if (severe) {
            setVillageReputationPoints(player, site.key(),
                    VillageReputationPolicy.afterSevereOffense(), now);
        } else {
            consumePositiveReputation(player, site.key(), now);
        }
    }

    private static void recordVillagerHit(ServerLevel level, ServerPlayer player,
                                          Villager villager, boolean lethal) {
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) return;
        long now = level.getServer().overworld().getGameTime();
        VillageSite site = villageSite(level, villager.blockPosition());
        applyReputationPenalty(player, site, now, lethal || villager.isBaby());
        int current = villagerStanding(player, now, site.key(), site.identified());
        int next = VillagerStandingPolicy.afterVillagerHit(current, villager.isBaby(), lethal);
        applyOffenseState(level, player, site, now, current, next);
    }

    private static void applyOffenseState(ServerLevel level, ServerPlayer player,
                                          VillageSite site, long now, int current, int next) {
        long until = now + VillagerStandingPolicy.durationTicks(next);
        if (next == VillagerStandingPolicy.HOSTILE
                && current == VillagerStandingPolicy.HOSTILE) {
            until = Math.max(until, villageStandingUntil(player, site.key()));
        }
        setVillagerStanding(player, site.key(), next, until);

        if (current != next && next == VillagerStandingPolicy.WARNED) {
            player.displayClientMessage(Component.translatable(
                    "message.reactive_mobs.villager_warned")
                    .withStyle(ChatFormatting.YELLOW), true);
        } else if (current != next && next == VillagerStandingPolicy.FINAL_WARNING) {
            player.displayClientMessage(Component.translatable(
                    "message.reactive_mobs.villager_final_warning")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        if (next != VillagerStandingPolicy.HOSTILE) return;

        if (current != VillagerStandingPolicy.HOSTILE) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.VILLAGE_HOSTILE.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        if (site.identified()) {
            showHostileStandingStatus(player, site.key(), now);
        }
        rallyNearbyGolems(level, player, site.center(), level.getGameTime());
        startBlacksmithAttacks(level, player, site.center(), site.key());
// Enforcer combat remains disabled; this call only initializes village tracking and eviction.
    }

    private static void setVillagerStanding(ServerPlayer player, VillageKey village,
                                            int state, long until) {
        CompoundTag playerData = player.getPersistentData();
        CompoundTag standings = playerData.getCompound(VILLAGE_STANDINGS_TAG);
        String key = standingStorageKey(village);
        if (state == VillagerStandingPolicy.NORMAL) {
            standings.remove(key);
        } else {
            CompoundTag villageState = new CompoundTag();
            villageState.putInt("state", state);
            villageState.putLong("until", until);
            standings.put(key, villageState);
        }
        if (standings.isEmpty()) playerData.remove(VILLAGE_STANDINGS_TAG);
        else playerData.put(VILLAGE_STANDINGS_TAG, standings);
    }

    private static String villageReputationStorageKey(VillageKey village) {
        return standingStorageKey(village);
    }

    private static int villageReputationPoints(ServerPlayer player, VillageKey village, long now) {
        CompoundTag playerData = player.getPersistentData();
        CompoundTag reputations = playerData.getCompound(VILLAGE_REPUTATIONS_TAG);
        String key = villageReputationStorageKey(village);
        CompoundTag reputation = reputations.getCompound(key);
        int points = VillageReputationPolicy.clampPoints(reputation.getInt("points"));
        long until = reputation.getLong("until");
        while (points > 0 && until > 0 && now >= until) {
            points = VillageReputationPolicy.decay(points);
            until = points == 0 ? 0 : until + VillageReputationPolicy.APPRECIATION_DURATION_TICKS;
        }
        if (points == 0) {
            reputations.remove(key);
        } else {
            reputation.putInt("points", points);
            reputation.putLong("until", until);
            reputations.put(key, reputation);
        }
        if (reputations.isEmpty()) playerData.remove(VILLAGE_REPUTATIONS_TAG);
        else playerData.put(VILLAGE_REPUTATIONS_TAG, reputations);
        return points;
    }

    private static void setVillageReputationPoints(ServerPlayer player, VillageKey village,
                                                   int points, long now) {
        setVillageReputationPoints(player, village, points, now,
                now + VillageReputationPolicy.APPRECIATION_DURATION_TICKS);
    }

    private static void setVillageReputationPoints(ServerPlayer player, VillageKey village,
                                                   int points, long now, long expiresAt) {
        CompoundTag playerData = player.getPersistentData();
        CompoundTag reputations = playerData.getCompound(VILLAGE_REPUTATIONS_TAG);
        String key = villageReputationStorageKey(village);
        points = VillageReputationPolicy.clampPoints(points);
        if (points == 0) {
            reputations.remove(key);
        } else {
            CompoundTag reputation = reputations.getCompound(key);
            reputation.putInt("points", points);
            reputation.putLong("until", Math.max(now, expiresAt));
            reputations.put(key, reputation);
        }
        if (reputations.isEmpty()) playerData.remove(VILLAGE_REPUTATIONS_TAG);
        else playerData.put(VILLAGE_REPUTATIONS_TAG, reputations);
    }

    private static int villageReputationStage(ServerPlayer player, VillageKey village, long now) {
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) return 4;
        return VillageReputationPolicy.stage(villageReputationPoints(player, village, now));
    }

    private static boolean consumePositiveReputation(ServerPlayer player, VillageKey village,
                                                      long now) {
        int points = villageReputationPoints(player, village, now);
        if (VillageReputationPolicy.stage(points) <= 0) return false;
        long expiresAt = player.getPersistentData().getCompound(VILLAGE_REPUTATIONS_TAG)
                .getCompound(villageReputationStorageKey(village)).getLong("until");
        setVillageReputationPoints(player, village,
                VillageReputationPolicy.afterOrdinaryOffense(points), now, expiresAt);
        return true;
    }

    private static void grantVillageContribution(ServerPlayer player, VillageKey village,
                                                  int points, String type, int cooldownTicks) {
        if (player.isCreative() || player.isSpectator()
                || player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) return;
        long now = player.serverLevel().getGameTime();
        ContributionKey key = new ContributionKey(player.getUUID(), village, type);
        long nextAllowed = CONTRIBUTION_COOLDOWNS.getOrDefault(key, Long.MIN_VALUE);
        if (now < nextAllowed) return;
        CONTRIBUTION_COOLDOWNS.put(key, now + cooldownTicks);
        int current = villageReputationPoints(player, village,
                player.serverLevel().getServer().overworld().getGameTime());
        setVillageReputationPoints(player, village,
                VillageReputationPolicy.addPoints(current, points),
                player.serverLevel().getServer().overworld().getGameTime());
    }

    private static void removeVillageReputationBar(ServerPlayer player) {
        ActiveVillageBar active = VILLAGE_REPUTATION_BARS.remove(player.getUUID());
        if (active != null) active.bar().removeAllPlayers();
    }

    private static Component villageReputationBarName(ServerPlayer player, VillageKey village,
                                                       int points, int stage, int standing) {
        String status;
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) status = "beloved";
        else if (standing == VillagerStandingPolicy.HOSTILE) status = "exiled";
        else if (standing == VillagerStandingPolicy.FINAL_WARNING) status = "dissonant";
        else if (standing == VillagerStandingPolicy.WARNED) status = "waning";
        else if (stage >= 4) status = "beloved";
        else if (stage == 3) status = "trusted";
        else if (stage == 2) status = "respected";
        else if (stage == 1) status = "appreciated";
        else status = "neutral";
        String translationKey = "bossbar.reactive_mobs.village_reputation." + status;
        String villageName = villagePresetName(village) + " Village";
        if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
            MobEffectInstance hero = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
            return Component.translatable(translationKey, villageName,
                    VillagerStandingPolicy.formatRemainingTime(hero == null ? 0 : hero.getDuration()));
        }
        if (stage > 0) {
            long until = player.getPersistentData().getCompound(VILLAGE_REPUTATIONS_TAG)
                    .getCompound(villageReputationStorageKey(village)).getLong("until");
            return Component.translatable(translationKey, villageName,
                    VillagerStandingPolicy.formatRemainingTime(Math.max(0, until
                            - player.serverLevel().getServer().overworld().getGameTime())));
        }
        return Component.translatable(translationKey, villageName);
    }

    private static String villagePresetName(VillageKey village) {
        String[] names = {"Fern", "Willow", "Ash", "Birch", "Clover", "Moss", "Cedar", "Maple",
                "Alder", "Juniper", "Elm", "Thistle", "Rowan", "Hollow", "Brook", "Meadow",
                "Bramble", "Sage", "Flint", "Wren"};
        int hash = java.util.Objects.hash(village.dimension().location().toString(),
                village.centerX(), village.centerZ());
        return names[Math.floorMod(hash, names.length)];
    }

    private static VillageSite nearbyVillageForBar(ServerLevel level, ServerPlayer player) {
        VillageSite direct = villageSite(level, player.blockPosition());
        if (direct.identified()
                && horizontalDistanceSquared(player, direct.center()) <= 2500.0) {
            return direct;
        }

        Map<VillageKey, VillageSite> candidates = new HashMap<>();
        AABB search = player.getBoundingBox().inflate(64.0, 24.0, 64.0);
        for (Villager villager : level.getEntitiesOfClass(Villager.class, search, Villager::isAlive)) {
            GlobalPos home = villager.getBrain().getMemory(MemoryModuleType.HOME).orElse(null);
            BlockPos anchor;
            if (home != null) {
                if (!home.dimension().equals(level.dimension())) continue;
                anchor = home.pos();
            } else {
                anchor = villager.blockPosition();
            }

            VillageSite candidate = villageSite(level, anchor);
            if (!candidate.identified()
                    || horizontalDistanceSquared(player, candidate.center()) > 2500.0
                    || horizontalDistanceSquared(villager, candidate.center()) > 4096.0) {
                continue;
            }
            candidates.putIfAbsent(candidate.key(), candidate);
        }

        return candidates.values().stream()
                .min(Comparator.comparingDouble(site ->
                        horizontalDistanceSquared(player, site.center())))
                .orElseGet(() -> new VillageSite(direct.key(), direct.center(), false));
    }

    private static void updateVillageReputationBars(ServerLevel level, long standingNow) {
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) {
                removeVillageReputationBar(player);
                continue;
            }
            ActiveVillageBar active = VILLAGE_REPUTATION_BARS.get(player.getUUID());
            VillageSite candidate = nearbyVillageForBar(level, player);
            VillageSite site = candidate;
            if (active != null && active.village().dimension().equals(level.dimension())) {
                BlockPos activeCenter = new BlockPos(active.village().centerX(),
                        player.blockPosition().getY(), active.village().centerZ());
                double activeDistance = horizontalDistanceSquared(player, activeCenter);
                if (activeDistance <= 2500.0) {
                    site = new VillageSite(active.village(), activeCenter, true);
                }
            }
            if (!site.identified()) {
                removeVillageReputationBar(player);
                continue;
            }
            int points = villageReputationPoints(player, site.key(), standingNow);
            int stage = player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)
                    ? 4 : VillageReputationPolicy.stage(points);
            int standing = villagerStanding(player, standingNow, site.key(), true);
            if (active == null || !active.village().equals(site.key())) {
                removeVillageReputationBar(player);
                ServerBossEvent bar = new ServerBossEvent(
                        villageReputationBarName(player, site.key(), points, stage, standing),
                        BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
                active = new ActiveVillageBar(site.key(), bar);
                VILLAGE_REPUTATION_BARS.put(player.getUUID(), active);
                bar.addPlayer(player);
            }
            ServerBossEvent bar = active.bar();
            bar.setName(villageReputationBarName(player, site.key(), points, stage, standing));
            if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
                bar.setColor(BossEvent.BossBarColor.GREEN);
                bar.setProgress(1.0F);
            } else if (standing == VillagerStandingPolicy.HOSTILE) {
                bar.setColor(BossEvent.BossBarColor.RED);
                bar.setProgress(1.0F);
            } else if (VillagerStandingPolicy.isWarning(standing)) {
                bar.setColor(BossEvent.BossBarColor.YELLOW);
                bar.setProgress(standing == VillagerStandingPolicy.FINAL_WARNING ? 0.85F : 0.6F);
            } else if (points > 0) {
                bar.setColor(BossEvent.BossBarColor.GREEN);
                bar.setProgress(VillageReputationPolicy.barProgress(points));
            } else {
                bar.setColor(BossEvent.BossBarColor.YELLOW);
                bar.setProgress(0.08F);
            }
        }
    }

    private static void updateWarningPriceForMenu(ServerPlayer player, MerchantMenu menu,
                                                  long standingNow) {
        Villager villager = player.serverLevel().getEntitiesOfClass(Villager.class,
                        player.getBoundingBox().inflate(16),
                        candidate -> candidate.isTrading() && candidate.getTradingPlayer() == player
                                && candidate.getOffers() == menu.getOffers())
                .stream().findFirst().orElse(null);
        if (villager == null) {
            restoreWarningPrice(player.getUUID());
            return;
        }

        VillageSite site = villageSite(player.serverLevel(), villager.blockPosition());
        int standing = villagerStanding(player, standingNow, site.key(), site.identified());
        updateTradeContribution(player, site.key(), menu.getOffers(),
                standing == VillagerStandingPolicy.NORMAL);
        if (standing == VillagerStandingPolicy.HOSTILE
                || VillagerStandingPolicy.isWarning(standing)) {
            applyVillagePriceAdjustment(player, menu.getOffers(),
                    VillagerStandingPolicy.warningPriceMultiplier(standing), 0);
            return;
        }
        int reputationStage = villageReputationStage(player, site.key(), standingNow);
        int discount = VillageReputationPolicy.discountPercent(reputationStage);
        if (discount > 0) {
            applyVillagePriceAdjustment(player, menu.getOffers(), 1, discount);
        } else {
            restoreWarningPrice(player.getUUID());
        }
    }

    private static void updateTradeContribution(ServerPlayer player, VillageKey village,
                                                 MerchantOffers offers, boolean grant) {
        TradeProgress progress = TRADE_PROGRESS.get(player.getUUID());
        if (progress == null || progress.offers != offers) {
            progress = new TradeProgress();
            progress.offers = offers;
            for (MerchantOffer offer : offers) progress.uses.put(offer, offer.getUses());
            TRADE_PROGRESS.put(player.getUUID(), progress);
            return;
        }
        int emeraldsSpent = 0;
        for (MerchantOffer offer : offers) {
            int uses = offer.getUses();
            int previous = progress.uses.getOrDefault(offer, uses);
            int completedUses = Math.max(0, uses - previous);
            if (completedUses > 0) {
                ItemStack firstCost = offer.getCostA();
                ItemStack secondCost = offer.getCostB();
                // getCostA() already includes the special price diff.
                if (firstCost.is(Items.EMERALD)) emeraldsSpent += firstCost.getCount() * completedUses;
                if (secondCost.is(Items.EMERALD)) emeraldsSpent += secondCost.getCount() * completedUses;
            }
            progress.uses.put(offer, uses);
        }
        if (emeraldsSpent > 0 && grant) grantVillageTradeContribution(player, village, emeraldsSpent);
    }

    private static void grantVillageTradeContribution(ServerPlayer player, VillageKey village,
                                                       int emeraldsSpent) {
        if (emeraldsSpent <= 0 || player.isCreative() || player.isSpectator()
                || player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) return;
        CompoundTag playerData = player.getPersistentData();
        CompoundTag remainders = playerData.getCompound("reactive_mobs_village_trade_remainders");
        String key = villageReputationStorageKey(village);
        int remainder = remainders.getInt(key);
        VillageReputationPolicy.TradeReward reward =
                VillageReputationPolicy.tradeReward(emeraldsSpent, remainder);
        if (reward.remainder() == 0) remainders.remove(key);
        else remainders.putInt(key, reward.remainder());
        if (remainders.isEmpty()) playerData.remove("reactive_mobs_village_trade_remainders");
        else playerData.put("reactive_mobs_village_trade_remainders", remainders);
        if (reward.points() > 0) {
            long now = player.serverLevel().getServer().overworld().getGameTime();
            int current = villageReputationPoints(player, village, now);
            setVillageReputationPoints(player, village,
                    VillageReputationPolicy.addPoints(current, reward.points()), now);
        }
    }

    private static void applyWarningPrice(ServerPlayer player, MerchantOffers offers,
                                          int multiplier) {
        applyVillagePriceAdjustment(player, offers, multiplier, 0);
    }

    private static void applyVillagePriceAdjustment(ServerPlayer player, MerchantOffers offers,
                                                     int multiplier, int discountPercent) {
        WarningPriceAdjustment adjustment = WARNING_PRICE_ADJUSTMENTS.get(player.getUUID());
        if (adjustment == null || adjustment.offers != offers) {
            restoreWarningPrice(player.getUUID());
            adjustment = new WarningPriceAdjustment();
            adjustment.offers = offers;
            for (MerchantOffer offer : offers) {
                adjustment.originalSpecialPriceDiffs.put(offer, offer.getSpecialPriceDiff());
            }
            WARNING_PRICE_ADJUSTMENTS.put(player.getUUID(), adjustment);
        }
        adjustment.multiplier = multiplier;

        for (MerchantOffer offer : offers) {
            int originalSpecialPrice = adjustment.originalSpecialPriceDiffs
                    .getOrDefault(offer, offer.getSpecialPriceDiff());
            // getCostA() already includes the current special diff. Put the original back
            // first, otherwise every refresh multiplies the previous adjustment again.
            offer.setSpecialPriceDiff(originalSpecialPrice);
            int basePrice = Math.max(0, offer.getCostA().getCount() - originalSpecialPrice);
            int adjustedSpecialPrice = multiplier > 1
                    ? VillagerStandingPolicy.warningPriceSpecialDiff(
                            basePrice, originalSpecialPrice, multiplier)
                    : VillageReputationPolicy.discountedSpecialDiff(
                            basePrice, originalSpecialPrice, discountPercent);
            offer.setSpecialPriceDiff(adjustedSpecialPrice);
        }
    }

    private static void restoreWarningPrice(UUID playerId) {
        WarningPriceAdjustment adjustment = WARNING_PRICE_ADJUSTMENTS.remove(playerId);
        if (adjustment != null) {
            adjustment.originalSpecialPriceDiffs.forEach(MerchantOffer::setSpecialPriceDiff);
        }
    }

    private static void updateWarningPrices(ServerLevel level, long standingNow) {
        for (ServerPlayer player : level.players()) {
            if (player.containerMenu instanceof MerchantMenu menu) {
                updateWarningPriceForMenu(player, menu, standingNow);
            } else {
                restoreWarningPrice(player.getUUID());
            }
        }
    }

    private static void reserveActionBarNotice(ServerLevel level, ServerPlayer player) {
        long until = level.getGameTime() + ACTION_BAR_NOTICE_DISPLAY_TICKS;
        ACTION_BAR_NOTICES.put(player.getUUID(), new ActionBarNotice(level.dimension(), until));
    }

    private static void showPriorityActionBarMessage(ServerLevel level, ServerPlayer player,
                                                      Component message) {
        reserveActionBarNotice(level, player);
        player.displayClientMessage(message, true);
    }

    private static boolean hasActiveActionBarNotice(ServerLevel level, ServerPlayer player,
                                                       long now) {
        ActionBarNotice notice = ACTION_BAR_NOTICES.get(player.getUUID());
        if (notice == null) return false;
        if (!notice.dimension().equals(level.dimension())
                || TradeRefusalPolicy.shouldDisplayHostileStatus(now, notice.until())) {
            ACTION_BAR_NOTICES.remove(player.getUUID());
            return false;
        }
        return true;
    }

    private static boolean isInVillage(ServerPlayer player, VillageKey village) {
        VillageSite site = villageSite(player.serverLevel(), player.blockPosition());
        return site.identified() && site.key().equals(village);
    }

    private static void showHostileStandingStatus(ServerPlayer player, VillageKey village,
                                                  long standingNow) {
        long remaining = TradeRefusalPolicy.remainingTicks(
                standingNow, villageStandingUntil(player, village));
        if (remaining == 0) return;
        ServerLevel level = player.serverLevel();
        if (hasActiveActionBarNotice(level, player, level.getGameTime())) return;
        Component status = Component.translatable(
                "message.reactive_mobs.villager_hostile_status",
                VillagerStandingPolicy.formatRemainingTime(remaining))
                .withStyle(ChatFormatting.RED);
        player.displayClientMessage(status, true);
    }

    private static boolean hasAnyStanding(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(VILLAGE_STANDINGS_TAG) || data.getInt(VILLAGER_STANDING_TAG) > 0;
    }

    private static void updateHostileStandingStatuses(ServerLevel level, long standingNow) {
        for (ServerPlayer player : level.players()) {
            if (!hasAnyStanding(player) || player.isCreative() || player.isSpectator()) continue;
            VillageSite site = villageSite(level, player.blockPosition());
            if (!site.identified()
                    || villagerStanding(player, standingNow, site.key(), true)
                    != VillagerStandingPolicy.HOSTILE) continue;
            PlayerVillageKey key = new PlayerVillageKey(player.getUUID(), site.key());
            VillageEviction eviction = VILLAGE_EVICTIONS.get(key);
            if (eviction == null) {
                startBlacksmithAttacks(level, player, site.center(), site.key());
            }
            restoreHostileGolemTargets(level, player, site.key(), site.center(), level.getGameTime());
            showHostileStandingStatus(player, site.key(), standingNow);
        }
    }

    private static void restoreHostileGolemTargets(ServerLevel level, ServerPlayer player,
                                                     VillageKey village, BlockPos center, long now) {
        long standingUntil = villageStandingUntil(player, village);
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class,
                new AABB(center).inflate(32), candidate -> candidate.isAlive())) {
            GolemAnger anger = GOLEM_ANGER.get(golem.getUUID());
            if (anger == null || !anger.dimension.equals(level.dimension())
                    || !anger.player.equals(player.getUUID()) || now >= anger.until) {
                anger = new GolemAnger();
                anger.player = player.getUUID();
                anger.dimension = level.dimension();
                anger.until = Math.min(now + ANGER_TICKS, standingUntil);
                GOLEM_ANGER.put(golem.getUUID(), anger);
            }
            if (golem.getTarget() != player) Behaviors.alertGolemForVillage(golem, player);
        }
    }

    private static void defendEnforcerSelf(Villager villager, ServerPlayer attacker, ServerLevel level) {
        if (!level.isNight() || hasUsableHomeBed(villager, level)) return;
        villager.stopSleeping();
        villager.getBrain().setActiveActivityIfPossible(Activity.IDLE);
        villager.setTarget(attacker);
        villager.setPersistenceRequired();
        EnforcerDefense defense = ENFORCER_DEFENSES.computeIfAbsent(villager.getUUID(), id -> new EnforcerDefense());
        defense.player = attacker.getUUID();
        defense.dimension = level.dimension();
        defense.until = level.getGameTime() + 20 * 10;
        defense.nextPathUpdate = level.getGameTime();
        defense.attackReadyAt = level.getGameTime();
    }

    private static BlacksmithCombatPolicy.Weapon enforcerWeapon(Villager villager) {
        VillagerProfession profession = villager.getVillagerData().getProfession();
        return BlacksmithCombatPolicy.weapon(
                profession == VillagerProfession.ARMORER,
                profession == VillagerProfession.TOOLSMITH,
                profession == VillagerProfession.WEAPONSMITH,
                profession == VillagerProfession.LEATHERWORKER,
                profession == VillagerProfession.MASON,
                profession == VillagerProfession.FLETCHER,
                profession == VillagerProfession.BUTCHER,
                profession == VillagerProfession.FARMER,
                profession == VillagerProfession.NITWIT);
    }

    private static void equipEnforcerWeapon(Villager villager, Item weapon) {
        villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        // A borrowed weapon is not loot; without this a killed villager could drop it.
        villager.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
    }

    private static Item enforcerWeaponItem(BlacksmithCombatPolicy.Weapon weaponType) {
        return switch (weaponType) {
            case IRON_AXE -> Items.IRON_AXE;
            case IRON_PICKAXE -> Items.IRON_PICKAXE;
            case IRON_SHOVEL -> Items.IRON_SHOVEL;
            case IRON_SWORD -> Items.IRON_SWORD;
            case WOODEN_SWORD -> Items.WOODEN_SWORD;
            case WOODEN_AXE -> Items.WOODEN_AXE;
            case BOW -> Items.BOW;
        };
    }

    private static void defendEnforcerFromMob(Villager villager, Mob attacker, ServerLevel level) {
        EnforcerMobDefense defense = ENFORCER_MOB_DEFENSES.computeIfAbsent(
                villager.getUUID(), id -> new EnforcerMobDefense());
        defense.target = attacker.getUUID();
        defense.dimension = level.dimension();
        defense.until = level.getGameTime() + 20 * 10;
        defense.nextPathUpdate = level.getGameTime();
        defense.attackReadyAt = level.getGameTime();
        villager.setPersistenceRequired();
    }

    // Enforcers proactively engage nearby hostile mobs instead of waiting to be hit.
    // Existing player-directed combat has priority, and sleeping villagers are never woken.
    private static void registerNearbyHostileMobDefenses(ServerLevel level, long now) {
        if (isVanillaVillagerRestTime(level)) return;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Villager villager) || !villager.isAlive()
                    || villager.isSleeping() || !isVillageEnforcer(villager)
                    || BLACKSMITH_ATTACKS.containsKey(villager.getUUID())
                    || ENFORCER_DEFENSES.containsKey(villager.getUUID())) {
                continue;
            }

            EnforcerMobDefense active = ENFORCER_MOB_DEFENSES.get(villager.getUUID());
            if (active != null && active.dimension.equals(level.dimension())) {
                Entity currentTarget = level.getEntity(active.target);
                if (currentTarget instanceof Zombie currentMob && currentMob.isAlive()
                        && currentMob.isAlive()
                        && villager.distanceToSqr(currentMob) <= 24.0 * 24.0) {
                    continue;
                }
            }

            Mob nearestHostile = null;
            double nearestDistance = 16.0 * 16.0;
            for (Mob candidate : level.getEntitiesOfClass(Mob.class,
                    villager.getBoundingBox().inflate(16.0),
                    mob -> mob instanceof Zombie && mob.isAlive())) {
                double distance = villager.distanceToSqr(candidate);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearestHostile = candidate;
                }
            }
            if (nearestHostile == null) continue;

            EnforcerMobDefense defense = ENFORCER_MOB_DEFENSES.computeIfAbsent(
                    villager.getUUID(), id -> new EnforcerMobDefense());
            defense.target = nearestHostile.getUUID();
            defense.dimension = level.dimension();
            defense.until = now + 20 * 10;
            defense.nextPathUpdate = now;
            defense.attackReadyAt = now;
        }
    }

    private static void updateEnforcerMobDefense(ServerLevel level, long now) {
        registerNearbyHostileMobDefenses(level, now);
        Iterator<Map.Entry<UUID, EnforcerMobDefense>> iter =
                ENFORCER_MOB_DEFENSES.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<UUID, EnforcerMobDefense> entry = iter.next();
            EnforcerMobDefense defense = entry.getValue();
            if (!defense.dimension.equals(level.dimension())) continue;
            Entity villagerEntity = level.getEntity(entry.getKey());
            Entity targetEntity = level.getEntity(defense.target);
            if (isVanillaVillagerRestTime(level)
                    || !(villagerEntity instanceof Villager villager) || !villager.isAlive()
                    || villager.isSleeping()
                    || !(targetEntity instanceof Mob hostileMob)
                    || !(hostileMob instanceof Enemy) || !hostileMob.isAlive()
                    || now >= defense.until || villager.distanceToSqr(hostileMob) > 24.0 * 24.0) {
                if (villagerEntity instanceof Villager villager) {
                    if (villager.getTarget() != null
                            && villager.getTarget().getUUID().equals(defense.target)) {
                        villager.setTarget(null);
                        if (!villager.isSleeping()) villager.getNavigation().stop();
                    }
                    if (!BLACKSMITH_ATTACKS.containsKey(villager.getUUID())
                            && !ENFORCER_DEFENSES.containsKey(villager.getUUID())
                            && villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG)) {
                        clearBlacksmithWeapon(villager);
                    }
                }
                iter.remove();
                continue;
            }

            villager.setPersistenceRequired();
            villager.getBrain().eraseMemory(MemoryModuleType.AVOID_TARGET);
            villager.setTarget(hostileMob);
            villager.getLookControl().setLookAt(hostileMob, 30f, 30f);
            BlacksmithCombatPolicy.Weapon weaponType = enforcerWeapon(villager);
            Item weapon = enforcerWeaponItem(weaponType);
            if (!villager.getMainHandItem().is(weapon)) {
                equipEnforcerWeapon(villager, weapon);
            }
            villager.getPersistentData().putBoolean(BLACKSMITH_WEAPON_TAG, true);
            if (weaponType == BlacksmithCombatPolicy.Weapon.BOW) {
                updateFletcherAttack(level, villager, hostileMob, defense, now);
                continue;
            }
            if (now >= defense.nextPathUpdate) {
                villager.getNavigation().moveTo(hostileMob, 1.0);
                defense.nextPathUpdate = now + BlacksmithCombatPolicy.PATH_UPDATE_TICKS;
            }
            if (BlacksmithCombatPolicy.shouldAttack(true, true, villager.hasLineOfSight(hostileMob),
                    villager.distanceToSqr(hostileMob), now, defense.attackReadyAt)) {
                villager.swing(InteractionHand.MAIN_HAND);
                hostileMob.hurt(level.damageSources().mobAttack(villager),
                        BlacksmithCombatPolicy.attackDamage(weaponType));
                defense.attackReadyAt = now + BlacksmithCombatPolicy.ATTACK_COOLDOWN_TICKS;
            }
        }
    }

    private static void updateEnforcerSelfDefense(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, EnforcerDefense>> iter = ENFORCER_DEFENSES.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<UUID, EnforcerDefense> entry = iter.next();
            EnforcerDefense defense = entry.getValue();
            if (!defense.dimension.equals(level.dimension())) continue;
            Entity entity = level.getEntity(entry.getKey());
            Player found = level.getPlayerByUUID(defense.player);
            if (!(entity instanceof Villager villager) || !villager.isAlive()
                    || !(found instanceof ServerPlayer attacker) || !attacker.isAlive()
                    || attacker.isCreative() || attacker.isSpectator()
                    || !level.isNight() || hasUsableHomeBed(villager, level)
                    || now >= defense.until || villager.distanceToSqr(attacker) > 32.0 * 32.0) {
                if (entity instanceof Villager villager) {
                    if (villager.getTarget() != null && villager.getTarget().getUUID().equals(defense.player))
                        villager.setTarget(null);
                    villager.getNavigation().stop();
                    if (villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG))
                        clearBlacksmithWeapon(villager);
                }
                iter.remove();
                continue;
            }
            villager.setPersistenceRequired();
            villager.setTarget(attacker);
            villager.getLookControl().setLookAt(attacker, 30f, 30f);
            BlacksmithCombatPolicy.Weapon weaponType = enforcerWeapon(villager);
            Item weapon = enforcerWeaponItem(weaponType);
            if (!villager.getMainHandItem().is(weapon))
                equipEnforcerWeapon(villager, weapon);
            villager.getPersistentData().putBoolean(BLACKSMITH_WEAPON_TAG, true);
            if (weaponType == BlacksmithCombatPolicy.Weapon.BOW) {
                updateFletcherAttack(level, villager, attacker, defense, now);
                continue;
            }
            if (now >= defense.nextPathUpdate) {
                villager.getNavigation().moveTo(attacker, 1.0);
                defense.nextPathUpdate = now + BlacksmithCombatPolicy.PATH_UPDATE_TICKS;
            }
            if (BlacksmithCombatPolicy.shouldAttack(true, true, villager.hasLineOfSight(attacker),
                    villager.distanceToSqr(attacker), now, defense.attackReadyAt)) {
                villager.swing(InteractionHand.MAIN_HAND);
                if (attacker.hurt(level.damageSources().mobAttack(villager),
                        BlacksmithCombatPolicy.attackDamage(weaponType))) {
                    attacker.knockback(0.35, villager.getX() - attacker.getX(),
                            villager.getZ() - attacker.getZ());
                    attacker.hurtMarked = true;
                }
                defense.attackReadyAt = now + BlacksmithCombatPolicy.ATTACK_COOLDOWN_TICKS;
            }
        }
    }

    private static boolean isVanillaVillagerRestTime(ServerLevel level) {
        return VillagerSleepPolicy.isVanillaRestSchedule(level.getDayTime());
    }

    private static boolean hasUsableHomeBed(Villager villager, ServerLevel level) {
        return villager.getBrain().getMemory(MemoryModuleType.HOME)
                .filter(home -> home.dimension().equals(level.dimension())
                        && level.getBlockState(home.pos()).is(BlockTags.BEDS))
                .isPresent();
    }

    public static boolean isHostileToPlayer(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (player.isCreative() || player.isSpectator()) return false;
        VillageSite site = villageSite(level, pos);
        return site.identified() && villagerStanding(player,
                level.getServer().overworld().getGameTime(), site.key(), true)
                == VillagerStandingPolicy.HOSTILE;
    }

    private static boolean isVillageEnforcer(Villager villager) {
        if (villager.isBaby()) return false;
        VillagerProfession profession = villager.getVillagerData().getProfession();
        return BlacksmithCombatPolicy.isEnforcerProfession(
                profession == VillagerProfession.ARMORER,
                profession == VillagerProfession.TOOLSMITH,
                profession == VillagerProfession.WEAPONSMITH,
                profession == VillagerProfession.LEATHERWORKER,
                profession == VillagerProfession.MASON,
                profession == VillagerProfession.FLETCHER,
                profession == VillagerProfession.BUTCHER,
                profession == VillagerProfession.FARMER,
                profession == VillagerProfession.NITWIT);
    }

    private static void startBlacksmithAttacks(ServerLevel level, ServerPlayer player,
                                               BlockPos center, VillageKey village) {
        long now = level.getGameTime();
        UUID playerId = player.getUUID();
        PlayerVillageKey evictionKey = new PlayerVillageKey(playerId, village);
        VillageEviction eviction = VILLAGE_EVICTIONS.get(evictionKey);
        if (eviction == null || VillageEvictionPolicy.hasReentryWindowExpired(
                eviction.evicted, now, eviction.reentryUntil)) {
            if (eviction != null) {
                stopBlacksmithAttacksForVillage(level, eviction);
                sendEnforcersHome(level, playerId, eviction, now);
            }
            eviction = new VillageEviction();
            eviction.player = playerId;
            eviction.village = village;
            eviction.dimension = level.dimension();
            eviction.center = center.immutable();
            VILLAGE_EVICTIONS.put(evictionKey, eviction);
        }

        double distanceSquared = horizontalDistanceSquared(player, eviction.center);
        if (eviction.evicted && !VillageEvictionPolicy.shouldReenter(
                true, now, eviction.reentryUntil, distanceSquared)) return;
        cancelVillageReturns(eviction, playerId);
        eviction.evicted = false;
        eviction.reentryUntil = 0;
        if (VillageEvictionPolicy.isOutsideVillage(distanceSquared)) return;

        registerVillageEnforcers(level, player, eviction);
    }

    private static void registerVillageEnforcers(ServerLevel level, ServerPlayer player,
                                                  VillageEviction eviction) {
        UUID playerId = player.getUUID();
        for (Villager villager : level.getEntitiesOfClass(Villager.class,
                new AABB(eviction.center).inflate(32),
                candidate -> candidate.isAlive() && isVillageEnforcer(candidate))) {
            UUID villagerId = villager.getUUID();
            eviction.enforcers.add(villagerId);
            BlacksmithAssault assault = BLACKSMITH_ATTACKS.computeIfAbsent(
                    villagerId, id -> new BlacksmithAssault());
            assault.player = playerId;
            assault.village = eviction.village;
            assault.dimension = level.dimension();
        }
    }

    private static BlockPos structureCenter(BoundingBox bounds) {
        return new BlockPos((bounds.minX() + bounds.maxX()) / 2,
                bounds.minY(), (bounds.minZ() + bounds.maxZ()) / 2);
    }

    private static BlockPos findVillageCenter(ServerLevel level, BlockPos pos) {
        Villager nearestResident = level.getEntitiesOfClass(Villager.class,
                        new AABB(pos).inflate(VILLAGE_STORAGE_RESIDENT_RADIUS), Entity::isAlive)
                .stream()
                .min(Comparator.comparingDouble(villager ->
                        villager.distanceToSqr(pos.getX(), pos.getY(), pos.getZ())))
                .orElse(null);
        if (nearestResident == null) return pos.immutable();

        BlockPos home = nearestResident.getBrain().getMemory(MemoryModuleType.HOME)
                .map(GlobalPos::pos)
                .orElse(nearestResident.blockPosition());
        StructureStart homeStructure = level.structureManager()
                .getStructureWithPieceAt(home, StructureTags.VILLAGE);
        return homeStructure.isValid()
                ? structureCenter(homeStructure.getBoundingBox())
                : home.immutable();
    }

    private static VillageKey villageKey(ServerLevel level, BlockPos center) {
        return new VillageKey(level.dimension(), center.getX(), center.getZ());
    }

    private static VillageSite villageSite(ServerLevel level, BlockPos pos) {
        StructureStart structure = level.structureManager()
                .getStructureWithPieceAt(pos, StructureTags.VILLAGE);
        BlockPos center = structure.isValid()
                ? structureCenter(structure.getBoundingBox())
                : findVillageCenter(level, pos);
        return new VillageSite(villageKey(level, center), center,
                structure.isValid() || hasNearbyResidents(
                        level, pos, VILLAGE_STORAGE_RESIDENT_RADIUS));
    }

    private static double horizontalDistanceSquared(Player player, BlockPos center) {
        return horizontalDistanceSquared((Entity) player, center);
    }

    private static double horizontalDistanceSquared(Entity entity, BlockPos center) {
        double dx = entity.getX() - center.getX() - 0.5;
        double dz = entity.getZ() - center.getZ() - 0.5;
        return dx * dx + dz * dz;
    }

    private static void clearBlacksmithWeapon(Villager villager) {
        villager.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        villager.getPersistentData().remove(BLACKSMITH_WEAPON_TAG);
    }

    private static void stopBlacksmithAttack(Villager villager, BlacksmithAssault assault) {
        if (villager.getTarget() != null
                && villager.getTarget().getUUID().equals(assault.player)) {
            villager.setTarget(null);
        }
        villager.getNavigation().stop();
        if (villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG)) {
            clearBlacksmithWeapon(villager);
        }
    }

    private static void stopBlacksmithAttacksForVillage(ServerLevel level, VillageEviction eviction) {
        Iterator<Map.Entry<UUID, BlacksmithAssault>> iter = BLACKSMITH_ATTACKS.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<UUID, BlacksmithAssault> entry = iter.next();
            BlacksmithAssault assault = entry.getValue();
            if (!assault.player.equals(eviction.player)
                    || !assault.village.equals(eviction.village)
                    || !assault.dimension.equals(level.dimension())) continue;
            if (level.getEntity(entry.getKey()) instanceof Villager villager) {
                stopBlacksmithAttack(villager, assault);
            }
            iter.remove();
        }
    }

    private static void sendEnforcersHome(ServerLevel level, UUID playerId,
                                          VillageEviction eviction, long now) {
        for (UUID villagerId : eviction.enforcers) {
            Entity entity = level.getEntity(villagerId);
            if (entity instanceof Villager villager && villager.isAlive()) {
                villager.setPersistenceRequired();
                if (villager.getTarget() != null
                        && villager.getTarget().getUUID().equals(playerId)) {
                    villager.setTarget(null);
                }
                villager.getNavigation().stop();
            }
            VillageReturn returning = new VillageReturn();
            returning.player = playerId;
            returning.village = eviction.village;
            returning.dimension = eviction.dimension;
            returning.center = eviction.center;
            returning.nextPathUpdate = now;
            returning.expiresAt = now + 20 * 60 * 10;
            VILLAGE_RETURNS.put(villagerId, returning);
        }
    }

    private static void cancelVillageReturns(VillageEviction eviction, UUID playerId) {
        for (UUID villagerId : eviction.enforcers) {
            VillageReturn returning = VILLAGE_RETURNS.get(villagerId);
            if (returning != null && returning.player.equals(playerId)
                    && returning.village.equals(eviction.village)) {
                VILLAGE_RETURNS.remove(villagerId);
            }
        }
    }

    private static void updateVillageReturns(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, VillageReturn>> iter = VILLAGE_RETURNS.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<UUID, VillageReturn> entry = iter.next();
            VillageReturn returning = entry.getValue();
            if (!returning.dimension.equals(level.dimension())) continue;
            if (now >= returning.expiresAt) {
                iter.remove();
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null) continue;
            if (!(entity instanceof Villager villager) || !villager.isAlive()) {
                iter.remove();
                continue;
            }

            if (isVanillaVillagerRestTime(level)) {
                if (!returning.restSuspended) {
                    if (villager.getTarget() != null
                            && villager.getTarget().getUUID().equals(returning.player)) {
                        villager.setTarget(null);
                    }
                    if (!villager.isSleeping()) villager.getNavigation().stop();
                    returning.restSuspended = true;
                }
                continue;
            }
            returning.restSuspended = false;
            villager.setPersistenceRequired();
            if (villager.getTarget() != null
                    && villager.getTarget().getUUID().equals(returning.player)) {
                villager.setTarget(null);
            }
            if (VillageEvictionPolicy.hasReturnedToVillage(
                    horizontalDistanceSquared(villager, returning.center))) {
                villager.getNavigation().stop();
                if (villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG)) {
                    clearBlacksmithWeapon(villager);
                }
                iter.remove();
            } else if (now >= returning.nextPathUpdate || !villager.getNavigation().isInProgress()) {
                villager.getNavigation().moveTo(returning.center.getX() + 0.5,
                        returning.center.getY(), returning.center.getZ() + 0.5, 1.0);
                returning.nextPathUpdate = now + 20;
            }
        }
    }

    private static void updateVillageEvictions(ServerLevel level, long now, long standingNow) {
        Iterator<Map.Entry<PlayerVillageKey, VillageEviction>> iter =
                VILLAGE_EVICTIONS.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<PlayerVillageKey, VillageEviction> entry = iter.next();
            PlayerVillageKey key = entry.getKey();
            VillageEviction eviction = entry.getValue();
            if (!eviction.dimension.equals(level.dimension())) continue;
            Player player = level.getPlayerByUUID(key.player());
            if (!(player instanceof ServerPlayer serverPlayer) || !player.isAlive()) {
                stopBlacksmithAttacksForVillage(level, eviction);
                sendEnforcersHome(level, key.player(), eviction, now);
                iter.remove();
                continue;
            }
            if (player.isCreative() || player.isSpectator()) {
                if (!eviction.suspended) {
                    eviction.suspended = true;
                    stopBlacksmithAttacksForVillage(level, eviction);
                    sendEnforcersHome(level, key.player(), eviction, now);
                }
                continue;
            }
            if (villagerStanding(serverPlayer, standingNow, eviction.village, true)
                    != VillagerStandingPolicy.HOSTILE) {
                stopBlacksmithAttacksForVillage(level, eviction);
                sendEnforcersHome(level, key.player(), eviction, now);
                iter.remove();
                continue;
            }
            if (eviction.suspended) {
                eviction.suspended = false;
                startBlacksmithAttacks(level, serverPlayer, eviction.center, eviction.village);
                restoreHostileGolemTargets(level, serverPlayer, eviction.village,
                        eviction.center, now);
            }

            double distanceSquared = horizontalDistanceSquared(player, eviction.center);
            if (!eviction.evicted && VillageEvictionPolicy.isOutsideVillage(distanceSquared)) {
                eviction.evicted = true;
                eviction.reentryUntil = now + VillageEvictionPolicy.REENTRY_WINDOW_TICKS;
                stopBlacksmithAttacksForVillage(level, eviction);
                sendEnforcersHome(level, key.player(), eviction, now);
            } else if (VillageEvictionPolicy.hasReentryWindowExpired(
                    eviction.evicted, now, eviction.reentryUntil)) {
                iter.remove();
                continue;
            } else if (VillageEvictionPolicy.shouldReenter(
                    eviction.evicted, now, eviction.reentryUntil, distanceSquared)) {
                eviction.evicted = false;
                eviction.reentryUntil = 0;
                startBlacksmithAttacks(level, serverPlayer, eviction.center, eviction.village);
            }
            if (!eviction.evicted
                    && !VillageEvictionPolicy.isOutsideVillage(distanceSquared)) {
                // Newly qualified enforcers join immediately, but only while the player
                // remains inside the village and the assault is still active.
                registerVillageEnforcers(level, serverPlayer, eviction);
            }
        }
    }

    private static void updateBlacksmithAttacks(ServerLevel level, long now) {
        for (UUID villagerId : new java.util.ArrayList<>(BLACKSMITH_ATTACKS.keySet())) {
            BlacksmithAssault assault = BLACKSMITH_ATTACKS.get(villagerId);
            if (assault == null) continue;
            if (!assault.dimension.equals(level.dimension())) continue;
            if (!(level.getEntity(villagerId) instanceof Villager villager)
                    || !villager.isAlive()) {
                if (isTrackedEnforcer(villagerId, assault, now)) continue;
                BLACKSMITH_ATTACKS.remove(villagerId, assault);
                continue;
            }

            Player foundPlayer = level.getPlayerByUUID(assault.player);
            ServerPlayer player = foundPlayer instanceof ServerPlayer serverPlayer
                    ? serverPlayer : null;
            VillageEviction eviction = player == null ? null
                    : VILLAGE_EVICTIONS.get(new PlayerVillageKey(player.getUUID(), assault.village));
            boolean hostile = player != null && player.isAlive()
                    && !player.isCreative() && !player.isSpectator()
                    && villagerStanding(player, level.getServer().overworld().getGameTime(),
                            assault.village, true)
                            == VillagerStandingPolicy.HOSTILE
                    && eviction != null && eviction.dimension.equals(level.dimension())
                    && !eviction.evicted && eviction.enforcers.contains(villagerId);
            if (!hostile) {
                stopBlacksmithAttack(villager, assault);
                BLACKSMITH_ATTACKS.remove(villagerId, assault);
                continue;
            }

            if (isVanillaVillagerRestTime(level)) {
                if (!assault.restSuspended) {
                    if (villager.getTarget() != null
                            && villager.getTarget().getUUID().equals(assault.player)) {
                        villager.setTarget(null);
                    }
                    if (!villager.isSleeping()) villager.getNavigation().stop();
                    if (villager.getPersistentData().getBoolean(BLACKSMITH_WEAPON_TAG)) {
                        clearBlacksmithWeapon(villager);
                    }
                    assault.restSuspended = true;
                }
                continue;
            }
            assault.restSuspended = false;
            if (villager.isSleeping()) continue;
            villager.setPersistenceRequired();
            villager.getBrain().eraseMemory(MemoryModuleType.AVOID_TARGET);
            villager.getPersistentData().putBoolean(BLACKSMITH_WEAPON_TAG, true);
            VillagerProfession profession = villager.getVillagerData().getProfession();
            BlacksmithCombatPolicy.Weapon weaponType = BlacksmithCombatPolicy.weapon(
                    profession == VillagerProfession.ARMORER,
                    profession == VillagerProfession.TOOLSMITH,
                    profession == VillagerProfession.WEAPONSMITH,
                    profession == VillagerProfession.LEATHERWORKER,
                    profession == VillagerProfession.MASON,
                    profession == VillagerProfession.FLETCHER,
                    profession == VillagerProfession.BUTCHER,
                    profession == VillagerProfession.FARMER,
                    profession == VillagerProfession.NITWIT);
            Item weapon = switch (weaponType) {
                case IRON_AXE -> Items.IRON_AXE;
                case IRON_PICKAXE -> Items.IRON_PICKAXE;
                case IRON_SHOVEL -> Items.IRON_SHOVEL;
                case IRON_SWORD -> Items.IRON_SWORD;
                case WOODEN_SWORD -> Items.WOODEN_SWORD;
                case WOODEN_AXE -> Items.WOODEN_AXE;
                case BOW -> Items.BOW;
            };
            if (!villager.getMainHandItem().is(weapon)) {
                equipEnforcerWeapon(villager, weapon);
            }
            villager.setTarget(player);
            if (weapon == Items.BOW) {
                updateFletcherAttack(level, villager, player, assault, now);
                continue;
            }
            if (now >= assault.nextPathUpdate) {
                villager.getNavigation().moveTo(player, 1.0);
                assault.nextPathUpdate = now + BlacksmithCombatPolicy.PATH_UPDATE_TICKS;
            }
            villager.getLookControl().setLookAt(player, 30f, 30f);
            if (BlacksmithCombatPolicy.shouldAttack(true, true, villager.hasLineOfSight(player),
                    villager.distanceToSqr(player), now, assault.attackReadyAt)) {
                villager.swing(InteractionHand.MAIN_HAND);
                if (player.hurt(level.damageSources().mobAttack(villager),
                        BlacksmithCombatPolicy.attackDamage(weaponType))) {
                    player.knockback(0.35, villager.getX() - player.getX(),
                            villager.getZ() - player.getZ());
                    player.hurtMarked = true;
                }
                assault.attackReadyAt = now + BlacksmithCombatPolicy.ATTACK_COOLDOWN_TICKS;
            }
        }

    }

    private static void updateFletcherAttack(ServerLevel level, Villager villager,
                                             net.minecraft.world.entity.LivingEntity player,
                                             BlacksmithAssault assault, long now) {
        double distanceSquared = villager.distanceToSqr(player);
        villager.getLookControl().setLookAt(player, 30f, 30f);
        if (now >= assault.nextPathUpdate) {
            if (distanceSquared > BlacksmithCombatPolicy.BOW_MAX_RANGE_SQUARED) {
                villager.getNavigation().moveTo(player, 1.0);
            } else if (distanceSquared < BlacksmithCombatPolicy.BOW_MIN_RANGE_SQUARED) {
                double dx = villager.getX() - player.getX();
                double dz = villager.getZ() - player.getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance < 0.001) {
                    dx = 1;
                    distance = 1;
                }
                villager.getNavigation().moveTo(villager.getX() + dx / distance * 8,
                        villager.getY(), villager.getZ() + dz / distance * 8, 1.0);
            } else {
                villager.getNavigation().stop();
            }
            assault.nextPathUpdate = now + 15;
        }

        if (!BlacksmithCombatPolicy.shouldFireBow(true, true, villager.hasLineOfSight(player),
                distanceSquared, now, assault.attackReadyAt)) return;

        Arrow arrow = new Arrow(level, villager,
                Items.ARROW.getDefaultInstance(), Items.BOW.getDefaultInstance());
        double dx = player.getX() - villager.getX();
        double dz = player.getZ() - villager.getZ();
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        double dy = player.getY(1.0 / 3.0) - arrow.getY();
        arrow.shoot(dx, dy + horizontalDistance * 0.2, dz, 1.6f, 12.0f);
        level.addFreshEntity(arrow);
        villager.swing(InteractionHand.MAIN_HAND);
        assault.attackReadyAt = now + BlacksmithCombatPolicy.BOW_ATTACK_COOLDOWN_TICKS;
    }

    private static boolean isTrackedEnforcer(UUID villagerId, BlacksmithAssault assault, long now) {
        VillageEviction eviction = VILLAGE_EVICTIONS.get(
                new PlayerVillageKey(assault.player, assault.village));
        return eviction != null && eviction.dimension.equals(assault.dimension)
                && eviction.enforcers.contains(villagerId)
                && !VillageEvictionPolicy.hasReentryWindowExpired(
                        eviction.evicted, now, eviction.reentryUntil);
    }

    private static void rallyNearbyGolems(ServerLevel level, ServerPlayer player, BlockPos center, long now) {
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class,
                new AABB(center).inflate(32), candidate -> candidate.isAlive())) {
            Behaviors.alertGolemForVillage(golem, player);
            GolemAnger anger = new GolemAnger();
            anger.player = player.getUUID();
            anger.dimension = level.dimension();
            anger.until = now + ANGER_TICKS;
            GOLEM_ANGER.put(golem.getUUID(), anger);
        }
    }

    static boolean isVillageRetaliationTarget(IronGolem golem, Player player) {
        GolemAnger anger = GOLEM_ANGER.get(golem.getUUID());
        return anger != null && anger.dimension.equals(golem.level().dimension())
                && anger.player.equals(player.getUUID())
                && golem.level().getGameTime() < anger.until;
    }

    private static void suppressHeroVillageRetaliation(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (!player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) continue;
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class,
                    player.getBoundingBox().inflate(32), candidate -> candidate.isAlive()
                            && candidate.getTarget() == player)) {
                if (isVillageGolem(level, golem)) {
                    golem.setTarget(null);
                    golem.getNavigation().stop();
                }
            }
        }
    }

    private static void increaseHostileGolemSpawning(ServerLevel level, long standingNow) {
        for (ServerPlayer player : level.players()) {
            if (!hasAnyStanding(player)) continue;
            VillageSite site = villageSite(level, player.blockPosition());
            int standing = villagerStanding(player, standingNow, site.key(), site.identified());
            if (!VillagerStandingPolicy.shouldCheckHostileGolemSpawn(standing, standingNow)) continue;

            List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                    player.getBoundingBox().inflate(32), Villager::isAlive);
            Villager caller = villagers.stream()
                    .min(Comparator.comparingDouble(villager -> player.distanceToSqr(villager)))
                    .orElse(null);
            if (caller == null) continue;

            caller.spawnGolemIfNeeded(level, standingNow, 3);
            rallyNearbyGolems(level, player, site.center(), level.getGameTime());
        }
    }

    private static void resetVillagerStanding(ServerPlayer player) {
        restoreWarningPrice(player.getUUID());
        removeVillageReputationBar(player);
        TRADE_PROGRESS.remove(player.getUUID());
        CONTRIBUTION_COOLDOWNS.keySet().removeIf(key -> key.player().equals(player.getUUID()));
        PENDING_CROP_HARVESTS.keySet().removeIf(key -> key.player().equals(player.getUUID()));
        ACTION_BAR_NOTICES.remove(player.getUUID());
        CompoundTag playerData = player.getPersistentData();
        playerData.remove(TRADE_REFUSAL_TAG);
        playerData.remove(VILLAGER_STANDING_TAG);
        playerData.remove(VILLAGER_STANDING_UNTIL_TAG);
        playerData.remove(VILLAGE_STANDINGS_TAG);
        playerData.remove(VILLAGE_REPUTATIONS_TAG);
        playerData.remove("reactive_mobs_village_trade_remainders");
        playerData.remove(PRESERVE_VILLAGE_HOSTILITY_ON_RESPAWN_TAG);
        // Immediately clear any action-bar text already sent before the death event.
        player.displayClientMessage(Component.empty(), true);

        UUID playerId = player.getUUID();
        // Do not tear down golem controllers here. Their own tick logic handles a dead target.
        Iterator<Map.Entry<PlayerVillageKey, VillageEviction>> evictionIter =
                VILLAGE_EVICTIONS.entrySet().iterator();
        while (evictionIter.hasNext()) {
            Map.Entry<PlayerVillageKey, VillageEviction> entry = evictionIter.next();
            if (!entry.getKey().player().equals(playerId)) continue;
            VillageEviction eviction = entry.getValue();
            ServerLevel level = player.getServer().getLevel(eviction.dimension);
            if (level != null) {
                stopBlacksmithAttacksForVillage(level, eviction);
                sendEnforcersHome(level, playerId, eviction, level.getGameTime());
            }
            evictionIter.remove();
        }
        // Golem anger is intentionally left to the golem retaliation controller.
        // It clears entries when the target is dead/unavailable without bypassing AI state.
        Iterator<Map.Entry<UUID, BlacksmithAssault>> blacksmithIter =
                BLACKSMITH_ATTACKS.entrySet().iterator();
        while (blacksmithIter.hasNext()) {
            Map.Entry<UUID, BlacksmithAssault> entry = blacksmithIter.next();
            BlacksmithAssault assault = entry.getValue();
            if (!assault.player.equals(playerId)) continue;
            ServerLevel level = player.getServer().getLevel(assault.dimension);
            if (level != null && level.getEntity(entry.getKey()) instanceof Villager villager) {
                stopBlacksmithAttack(villager, assault);
            }
            blacksmithIter.remove();
        }
    }

    /** Called when the server stops so nothing carries over into the next world. */
    public static void clearTransientState() {
        GOLEM_ANGER.clear();
        ENFORCER_DEFENSES.clear();
        ENFORCER_MOB_DEFENSES.clear();
        BLACKSMITH_ATTACKS.clear();
        VILLAGE_RETURNS.clear();
        VILLAGE_EVICTIONS.clear();
        WARNING_PRICE_ADJUSTMENTS.clear();
        VILLAGE_REPUTATION_BARS.clear();
        PENDING_CROP_HARVESTS.clear();
        CONTRIBUTION_COOLDOWNS.clear();
        TRADE_PROGRESS.clear();
        ACTION_BAR_NOTICES.clear();
    }

    private static void updateSleepingVillagerRegeneration(ServerLevel level, long now) {
        if (now % 20 != 0) return;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Villager villager) || !villager.isAlive()) continue;
            CompoundTag data = villager.getPersistentData();
            boolean ourEffect = data.getBoolean(SLEEP_REGENERATION_TAG);
            MobEffectInstance current = villager.getEffect(MobEffects.REGENERATION);

            if (villager.isSleeping()) {
                if (!ourEffect && current != null
                        && current.getAmplifier() >= VillagerSleepPolicy.REGENERATION_AMPLIFIER) {
                    continue; // An existing level-II-or-stronger effect already satisfies the requirement.
                }
                if (!ourEffect) {
                    if (current != null) {
                        CompoundTag previous = new CompoundTag();
                        previous.putInt("duration", current.getDuration());
                        previous.putInt("amplifier", current.getAmplifier());
                        previous.putBoolean("ambient", current.isAmbient());
                        previous.putBoolean("visible", current.isVisible());
                        previous.putBoolean("show_icon", current.showIcon());
                        previous.putLong("applied_at", now);
                        data.put(SLEEP_REGENERATION_PREVIOUS_TAG, previous);
                    }
                    data.putBoolean(SLEEP_REGENERATION_TAG, true);
                }
                current = villager.getEffect(MobEffects.REGENERATION);
                if (VillagerSleepPolicy.shouldApplyRegeneration(true, current != null,
                        current == null ? -1 : current.getAmplifier(),
                        current == null ? 0 : current.getDuration())) {
                    villager.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                            VillagerSleepPolicy.REGENERATION_DURATION_TICKS,
                            VillagerSleepPolicy.REGENERATION_AMPLIFIER,
                            false, true, true));
                }
                continue;
            }

            if (!ourEffect) continue;
            boolean removedOurEffect = VillagerSleepPolicy.shouldRemoveAppliedRegeneration(
                    true, current != null, current == null ? -1 : current.getAmplifier(),
                    current == null ? 0 : current.getDuration());
            if (removedOurEffect) {
                villager.removeEffect(MobEffects.REGENERATION);
                current = null;
            }

            CompoundTag previous = data.getCompound(SLEEP_REGENERATION_PREVIOUS_TAG);
            if (current == null && !previous.isEmpty()) {
                long elapsed = Math.max(0L, now - previous.getLong("applied_at"));
                int remaining = previous.getInt("duration") - (int) Math.min(Integer.MAX_VALUE, elapsed);
                if (remaining > 0) {
                    villager.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                            remaining, previous.getInt("amplifier"),
                            previous.getBoolean("ambient"), previous.getBoolean("visible"),
                            previous.getBoolean("show_icon")));
                }
            }
            data.remove(SLEEP_REGENERATION_TAG);
            data.remove(SLEEP_REGENERATION_PREVIOUS_TAG);
        }
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        long standingNow = level.getServer().overworld().getGameTime();
        updateSleepingVillagerRegeneration(level, now);
        updateWarningPrices(level, standingNow);
        var iter = GOLEM_ANGER.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<UUID, GolemAnger> entry = iter.next();
            GolemAnger anger = entry.getValue();
            if (!anger.dimension.equals(level.dimension())) continue;
            Entity golemEntity = level.getEntity(entry.getKey());
            Player foundPlayer = level.getPlayerByUUID(anger.player);
            if (foundPlayer instanceof ServerPlayer heroPlayer
                    && heroPlayer.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
                if (golemEntity instanceof IronGolem golem && golem.getTarget() != null
                        && golem.getTarget().getUUID().equals(anger.player)) {
                    golem.setTarget(null);
                    golem.getNavigation().stop();
                }
                continue;
            }
            if (now >= anger.until || !(foundPlayer instanceof ServerPlayer targetPlayer)
                    || !targetPlayer.isAlive() || targetPlayer.isCreative() || targetPlayer.isSpectator()) {
                if (golemEntity instanceof IronGolem golem
                        && golem.getTarget() != null
                        && golem.getTarget().getUUID().equals(anger.player)) {
                    golem.setTarget(null);
                    golem.getNavigation().stop();
                }
                iter.remove();
                continue;
            }
            if (golemEntity instanceof IronGolem golem && golem.isAlive()
                    && golem.getTarget() != targetPlayer) {
                Behaviors.alertGolemForVillage(golem, targetPlayer);
            }
        }
        suppressHeroVillageRetaliation(level);
        updateEnforcerSelfDefense(level, now);
        updateVillageEvictions(level, now, standingNow);
        updateVillageReturns(level, now);
        updateHostileStandingStatuses(level, standingNow);
        if (now % 5 == 0) updateVillageReputationBars(level, standingNow);
        PENDING_CROP_HARVESTS.entrySet().removeIf(entry ->
                entry.getKey().dimension().equals(level.dimension())
                        && now > entry.getValue().expiresAt());
        CONTRIBUTION_COOLDOWNS.entrySet().removeIf(entry ->
                entry.getKey().village().dimension().equals(level.dimension())
                        && now > entry.getValue() + 20 * 60 * 10);
        updateBlacksmithAttacks(level, now);
        updateEnforcerMobDefense(level, now);
        if (standingNow % VillagerStandingPolicy.HOSTILE_GOLEM_CHECK_INTERVAL_TICKS == 0) {
            increaseHostileGolemSpawning(level, standingNow);
        }
    }
}
