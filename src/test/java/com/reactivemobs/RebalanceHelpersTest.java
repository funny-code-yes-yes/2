package com.reactivemobs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RebalanceHelpersTest {
    @Test
    void zombiesUseCrawlDimensionsOnlyWhenStandingNavigationCannotReach() {
        assertTrue(ZombieCrawlPolicy.shouldUseCrawlPath(false, true));
        assertFalse(ZombieCrawlPolicy.shouldUseCrawlPath(true, true));
        assertFalse(ZombieCrawlPolicy.shouldUseCrawlPath(false, false));
    }

    @Test
    void flowersTorchesFencesFernsAndButtonsAreExemptFromVillagerHostility() {
        assertTrue(TheftPolicy.isExemptDecoration(true, false, false, false, false));
        assertTrue(TheftPolicy.isExemptDecoration(false, true, false, false, false));
        assertTrue(TheftPolicy.isExemptDecoration(false, false, true, false, false));
        assertTrue(TheftPolicy.isExemptDecoration(false, false, false, true, false));
        assertTrue(TheftPolicy.isExemptDecoration(false, false, false, false, true));
        assertFalse(TheftPolicy.isExemptDecoration(false, false, false, false, false));
    }

    @Test
    void fenceGatesPathBlocksAndSandAreExemptFromVillageHostility() {
        assertTrue(TheftPolicy.isExemptVillageBlock(true, false, false));
        assertTrue(TheftPolicy.isExemptVillageBlock(false, true, false));
        assertTrue(TheftPolicy.isExemptVillageBlock(false, false, true));
        assertFalse(TheftPolicy.isExemptVillageBlock(false, false, false));
    }

    @Test
    void exemptVillageTraversalAndTerrainBlocksNeverTriggerTheft() {
        assertFalse(TheftPolicy.triggersTheft(
                !TheftPolicy.isExemptVillageBlock(true, false, false), false, false));
        assertFalse(TheftPolicy.triggersTheft(
                !TheftPolicy.isExemptVillageBlock(false, true, false), false, false));
        assertFalse(TheftPolicy.triggersTheft(
                !TheftPolicy.isExemptVillageBlock(false, false, true), false, false));
    }

    @Test
    void naturalTheftOnlyTriggersForEligibleUnplacedBlocksOutsideCreative() {
        assertTrue(TheftPolicy.triggersTheft(true, false, false));
        assertFalse(TheftPolicy.triggersTheft(true, true, false));
        assertFalse(TheftPolicy.triggersTheft(true, false, true));
        assertFalse(TheftPolicy.triggersTheft(false, false, false));
        assertTrue(TheftPolicy.isVillageWoodTheft(true, true));
        assertFalse(TheftPolicy.isVillageWoodTheft(true, false));
        assertFalse(TheftPolicy.isVillageWoodTheft(false, true));
    }

    @Test
    void harvestingVillageCropsDoesNotCountAsPropertyTheft() {
        assertFalse(TheftPolicy.isVillageProperty(true, true, false, false, false, true, false, false));
        assertFalse(TheftPolicy.isVillageProperty(true, false, false, false, true, true, false, false));
        assertTrue(TheftPolicy.isVillageProperty(true, true, false, false, false, false, false, false));
        assertTrue(TheftPolicy.isVillageProperty(true, false, false, false, true, false, false, false));
        assertFalse(TheftPolicy.isVillageProperty(false, true, false, false, false, false, false, false));
        assertFalse(TheftPolicy.isVillageProperty(true, false, false, false, true, false, true, false));
        assertTrue(TheftPolicy.isVillageProperty(false, false, true, true, false, false, false, false));
        assertFalse(TheftPolicy.isVillageProperty(false, false, true, false, false, false, false, false));
        assertTrue(TheftPolicy.isVillageProperty(false, false, false, false, false, false, false, true));
        assertFalse(TheftPolicy.isVillageProperty(false, false, false, false, false, true, false, true));
        assertFalse(TheftPolicy.isVillageProperty(false, false, false, false, false, false, true, true));
        assertTrue(TheftPolicy.isFreeShareBlock(false, true));
        assertFalse(TheftPolicy.isVillageProperty(true, true, false, false,
                false, TheftPolicy.isFreeShareBlock(false, true), false, true));
    }

    @Test
    void grassAndDirtAreExemptEvenInsideGeneratedVillageStructures() {
        assertTrue(TheftPolicy.isFreeTerrain(true, false, false, false));
        assertTrue(TheftPolicy.isFreeTerrain(false, true, false, false));
        assertTrue(TheftPolicy.isFreeTerrain(false, false, true, false));
        assertTrue(TheftPolicy.isFreeTerrain(false, false, false, true));
        assertFalse(TheftPolicy.isFreeTerrain(false, false, false, false));
        for (int terrainType = 0; terrainType < 4; terrainType++) {
            boolean freeTerrain = TheftPolicy.isFreeTerrain(
                    terrainType == 0, terrainType == 1, terrainType == 2, terrainType == 3);
            assertFalse(TheftPolicy.isVillageProperty(true, true, false, false,
                    false, false, false, true, freeTerrain));
        }
    }

    @Test
    void hostileBlacksmithAttacksRequireAValidMeleeTargetAndUseProfessionGate() {
        assertTrue(BlacksmithCombatPolicy.shouldDefendVillage(false));
        assertFalse(BlacksmithCombatPolicy.shouldDefendVillage(true));
        assertTrue(BlacksmithCombatPolicy.shouldWakeForNightDefense(true, false, true));
        assertFalse(BlacksmithCombatPolicy.shouldWakeForNightDefense(true, true, true));
        assertFalse(BlacksmithCombatPolicy.shouldWakeForNightDefense(false, false, true));
        assertFalse(BlacksmithCombatPolicy.shouldWakeForNightDefense(true, false, false));
        assertTrue(BlacksmithCombatPolicy.shouldAttack(true, true, true, 6.25, 20, 20));
        assertFalse(BlacksmithCombatPolicy.shouldAttack(false, true, true, 1, 20, 20));
        assertFalse(BlacksmithCombatPolicy.shouldAttack(true, false, true, 1, 20, 20));
        assertFalse(BlacksmithCombatPolicy.shouldAttack(true, true, false, 1, 20, 20));
        assertFalse(BlacksmithCombatPolicy.shouldAttack(true, true, true, 6.26, 20, 20));
        assertFalse(BlacksmithCombatPolicy.shouldAttack(true, true, true, 1, 19, 20));
    }

    @Test
    void fletcherBowAttacksStayAtRangeAndRespectCooldownAndLineOfSight() {
        assertTrue(BlacksmithCombatPolicy.shouldFireBow(true, true, true, 36, 40, 40));
        assertTrue(BlacksmithCombatPolicy.shouldFireBow(true, true, true, 576, 40, 40));
        assertFalse(BlacksmithCombatPolicy.shouldFireBow(true, true, true, 35.99, 40, 40));
        assertFalse(BlacksmithCombatPolicy.shouldFireBow(true, true, true, 576.01, 40, 40));
        assertFalse(BlacksmithCombatPolicy.shouldFireBow(true, true, false, 100, 40, 40));
        assertFalse(BlacksmithCombatPolicy.shouldFireBow(true, true, true, 100, 39, 40));
    }

    @Test
    void mobsCannotTargetCreativeOrSpectatorPlayers() {
        assertTrue(PlayerTargetPolicy.canBeTargeted(false, false));
        assertFalse(PlayerTargetPolicy.canBeTargeted(true, false));
        assertFalse(PlayerTargetPolicy.canBeTargeted(false, true));
    }

    @Test
    void commonHostilesCannotTargetOrDamageEachOther() {
        assertTrue(CommonHostilePolicy.shouldSuppressConflict("minecraft:zombie", "minecraft:skeleton"));
        assertTrue(CommonHostilePolicy.shouldSuppressConflict("minecraft:creeper", "minecraft:spider"));
        assertTrue(CommonHostilePolicy.shouldSuppressConflict("minecraft:pillager", "minecraft:zombie"));
        assertFalse(CommonHostilePolicy.shouldSuppressConflict("minecraft:zombie", "minecraft:player"));
        assertFalse(CommonHostilePolicy.shouldSuppressConflict("minecraft:zombie", "minecraft:piglin"));
        assertFalse(CommonHostilePolicy.shouldSuppressConflict("minecraft:zombie", "minecraft:warden"));
    }

    @Test
    void onlyShovelZombiesBuildLimitedPolesAndStairsForElevatedTargets() {
        assertTrue(ShovelBuildPolicy.shouldBuild(true, true, 2, 64, 1));
        assertFalse(ShovelBuildPolicy.shouldBuild(false, true, 2, 4, 8));
        assertFalse(ShovelBuildPolicy.shouldBuild(true, false, 2, 4, 8));
        assertTrue(ShovelBuildPolicy.shouldBuild(true, true, 1, 4, 8));
        assertFalse(ShovelBuildPolicy.shouldBuild(true, true, 2, 64.01, 8));
        assertFalse(ShovelBuildPolicy.shouldBuild(true, true, 2, 4, 0));
        assertTrue(ShovelBuildPolicy.shouldBuild(true, true, 1, 1, 8));
        assertTrue(ShovelBuildPolicy.hasReachedStep(1.5, 65.0, 1.5, 1, 64, 1));
        assertFalse(ShovelBuildPolicy.hasReachedStep(1.5, 64.5, 1.5, 1, 64, 1));
        assertEquals(8, ShovelBuildPolicy.INITIAL_BLOCKS);
        assertEquals(10, ShovelBuildPolicy.BUILD_INTERVAL_TICKS);
        assertEquals(30, ShovelBuildPolicy.buildIntervalTicks(2));
        assertEquals(15, ShovelBuildPolicy.buildIntervalTicks(4));
        assertEquals(10, ShovelBuildPolicy.buildIntervalTicks(6));
        assertEquals(8, ShovelBuildPolicy.buildIntervalTicks(8));
        assertEquals(7, ShovelBuildPolicy.buildIntervalTicks(9));
        assertEquals(5, ShovelBuildPolicy.buildIntervalTicks(12));
        assertEquals(10, ShovelBuildPolicy.buildIntervalTicks(0));
        assertEquals(60, ShovelBuildPolicy.STAIR_STEP_TIMEOUT_TICKS);
    }

    @Test
    void shovelZombiesKeepTheirCurrentStepWhenItMakesTheTargetReachable() {
        assertTrue(ShovelBuildPolicy.shouldContinueBuilding(true, false));
        assertFalse(ShovelBuildPolicy.shouldContinueBuilding(false, false));
        assertTrue(ShovelBuildPolicy.shouldRepathStep(true, false, 20, 20));
        assertFalse(ShovelBuildPolicy.shouldRepathStep(true, false, 19, 20));
        assertTrue(ShovelBuildPolicy.shouldJumpTowardStep(true, true, 20, 20));
        assertFalse(ShovelBuildPolicy.shouldJumpTowardStep(true, false, 20, 20));
        assertEquals(10, ShovelBuildPolicy.STAIR_STEP_REPATH_TICKS);
        assertEquals(10, ShovelBuildPolicy.STAIR_STEP_JUMP_COOLDOWN_TICKS);
    }

    @Test
    void shieldDisablingMatchesVanillaAxeHitDelayAndDuration() {
        assertFalse(ShieldPolicy.shouldDisable(true, true, true, 4));
        assertTrue(ShieldPolicy.shouldDisable(true, true, true, 5));
        assertFalse(ShieldPolicy.shouldDisable(false, true, true, 5));
        assertFalse(ShieldPolicy.shouldDisable(true, false, true, 5));
        assertFalse(ShieldPolicy.shouldDisable(true, true, false, 5));
        assertEquals(100, ShieldPolicy.DISABLE_DURATION_TICKS);
    }

    @Test
    void raisedShieldSurvivesBriefTargetLossButDropsForInvalidThreats() {
        assertTrue(ShieldPolicy.shouldKeepRaised(true, false, false, true, 10));
        assertFalse(ShieldPolicy.shouldKeepRaised(true, false, false, true, 11));
        assertTrue(ShieldPolicy.shouldKeepRaised(true, true, false, true, 20));
        assertFalse(ShieldPolicy.shouldKeepRaised(true, false, true, true, 1));
        assertFalse(ShieldPolicy.shouldKeepRaised(true, false, false, false, 1));
        assertFalse(ShieldPolicy.shouldKeepRaised(false, false, false, true, 1));
        assertEquals(10, ShieldPolicy.TARGET_LOSS_GRACE_TICKS);
    }

    @Test
    void vanillaActionBarPriorityUsesFullOverlayLifetime() { assertEquals(60, TradeRefusalPolicy.VANILLA_OVERLAY_TICKS); }
    @Test
    void golemPathRecoveryWaitsForARealStall() {
        assertFalse(GolemPathRecoveryPolicy.isStalled(139,100));
        assertTrue(GolemPathRecoveryPolicy.isStalled(140,100));
        assertEquals(40,GolemPathRecoveryPolicy.INITIAL_GRACE_TICKS);
        assertEquals(20,GolemPathRecoveryPolicy.RETRY_TICKS);
        assertEquals(8.5,GolemPathRecoveryPolicy.MELEE_RANGE_SQUARED,0.000001);
    }
    @Test
    void primedCreeperPanicExcludesOnlyWardensBossesAndMinibosses() {
        assertFalse(CreeperPanicPolicy.shouldFlee(true, false, false));
        assertFalse(CreeperPanicPolicy.shouldFlee(false, true, false));
        assertFalse(CreeperPanicPolicy.shouldFlee(false, false, true));
        assertTrue(CreeperPanicPolicy.shouldFlee(false, false, false));
        assertTrue(CreeperPanicPolicy.shouldUseVillagerBrain(true, true));
        assertFalse(CreeperPanicPolicy.shouldUseVillagerBrain(true, false));
        assertFalse(CreeperPanicPolicy.shouldUseVillagerBrain(false, true));
    }

    @Test
    void fleeingKeepsValidRoutesAndOnlyRepathsWhenDoneOrStalled() {
        assertFalse(FleeingPolicy.shouldRepath(false, false, 100, 100));
        assertTrue(FleeingPolicy.shouldRepath(true, false, 100, 100));
        assertTrue(FleeingPolicy.shouldRepath(false, true, 100, 100));
        assertFalse(FleeingPolicy.shouldRepath(true, false, 99, 100));
        assertTrue(FleeingPolicy.isStalled(130, 100));
        assertFalse(FleeingPolicy.isStalled(129, 100));
        assertEquals(110, FleeingPolicy.nextRepathTick(100));
        assertTrue(FleeingPolicy.hasMadeProgress(0.06, 0, 0));
        assertFalse(FleeingPolicy.hasMadeProgress(0.01, 0, 0));
    }

    @Test
    void lowHealthOverridesArmorFearOnlyForLoners() {
        assertTrue(MoralePolicy.shouldFlee(true, true, 20, false));
        assertFalse(MoralePolicy.shouldFlee(true, false, 0, false));
        assertFalse(MoralePolicy.shouldFlee(false, true, 14, true));
        assertTrue(MoralePolicy.shouldFlee(false, true, 6.99, true));
        assertFalse(MoralePolicy.shouldFlee(false, true, 7, true));
        assertFalse(MoralePolicy.shouldFlee(false, true, 0, false));
        assertTrue(MoralePolicy.shouldSuppressTarget(true, true));
        assertFalse(MoralePolicy.shouldSuppressTarget(true, false));
        assertFalse(MoralePolicy.shouldSuppressTarget(false, true));
        assertTrue(MoralePolicy.isWithinAloneRadius(16, 12, 16));
        assertFalse(MoralePolicy.isWithinAloneRadius(16.01, 0, 0));
        assertFalse(MoralePolicy.isWithinAloneRadius(0, 12.01, 0));
        assertEquals(16.0, MoralePolicy.LONER_HOSTILE_RADIUS_XZ, 0.0001);
        assertEquals(12.0, MoralePolicy.LONER_HOSTILE_RADIUS_Y, 0.0001);
        assertTrue(MoralePolicy.shouldIgniteFleeingCreeper(true, 1.0f));
        assertFalse(MoralePolicy.shouldIgniteFleeingCreeper(false, 1.0f));
        assertFalse(MoralePolicy.shouldIgniteFleeingCreeper(true, 0.0f));
        assertFalse(MobGearPolicy.shouldApplyEquipmentScaling(true));
        assertTrue(MobGearPolicy.shouldApplyEquipmentScaling(false));
        assertTrue(MobGearPolicy.shouldSpawnWitherSkeletonBow(0.0f));
        assertTrue(MobGearPolicy.shouldSpawnWitherSkeletonBow(0.1499f));
        assertFalse(MobGearPolicy.shouldSpawnWitherSkeletonBow(0.15f));
        assertFalse(MobGearPolicy.shouldSpawnWitherSkeletonBow(0.9f));
        assertTrue(MoralePolicy.canSummonReinforcements(true, false, false));
        assertTrue(MoralePolicy.canSummonReinforcements(false, true, false));
        assertFalse(MoralePolicy.canSummonReinforcements(true, false, true));
        assertFalse(MoralePolicy.canSummonReinforcements(false, false, false));
    }

    @Test
    void golemStandoffTriggersForVerticalSeparationAndRespectsVillagePriority() {
        assertTrue(GolemStandoffPolicy.shouldDescend(-3));
        assertFalse(GolemStandoffPolicy.shouldDescend(-2));
        assertTrue(GolemStandoffPolicy.shouldDescend(-30));
        assertFalse(GolemStandoffPolicy.shouldConsiderStandoff(true));
        assertTrue(GolemStandoffPolicy.shouldConsiderStandoff(false));
    }

    @Test
    void golemsNeedRepeatedChecksBeforeBackingOffAndLeaveOnceTheTargetIsReachable() {
        assertFalse(GolemStandoffPolicy.shouldEnterStandoff(2));
        assertTrue(GolemStandoffPolicy.shouldEnterStandoff(3));
        assertTrue(GolemStandoffPolicy.playerCanHitGolem(9.0, true));
        assertFalse(GolemStandoffPolicy.playerCanHitGolem(9.01, true));
        assertFalse(GolemStandoffPolicy.playerCanHitGolem(4.0, false));
        assertEquals(8.44, GolemStandoffPolicy.vanillaMeleeReachSquared(1.4, 0.6), 0.000001);
        assertFalse(GolemStandoffPolicy.pathEndpointOutsideGolemMeleeRange(8.44, 1.4, 0.6));
        assertTrue(GolemStandoffPolicy.pathEndpointOutsideGolemMeleeRange(8.45, 1.4, 0.6));
        assertFalse(GolemStandoffPolicy.shouldResumePursuitAfterDisengaging(99.99));
        assertTrue(GolemStandoffPolicy.shouldResumePursuitAfterDisengaging(100.01));
        assertFalse(GolemStandoffPolicy.shouldLeaveStandoff(1));
        assertFalse(GolemStandoffPolicy.shouldLeaveStandoff(2));
        assertTrue(GolemStandoffPolicy.isPlayerAttackGraceActive(99, 100));
        assertFalse(GolemStandoffPolicy.isPlayerAttackGraceActive(100, 100));
    }

    @Test
    void villageEnforcersEvictPlayersAndOnlyChaseReentryWithinFiveMinutes() {
        assertFalse(VillageEvictionPolicy.isOutsideVillage(4_095.99));
        assertTrue(VillageEvictionPolicy.isOutsideVillage(4_096));
        assertTrue(VillageEvictionPolicy.shouldReenter(true, 100, 101, 0));
        assertFalse(VillageEvictionPolicy.shouldReenter(true, 101, 101, 0));
        assertFalse(VillageEvictionPolicy.shouldReenter(true, 100, 101, 4_096));
        assertTrue(VillageEvictionPolicy.hasReentryWindowExpired(true, 101, 101));
        assertFalse(VillageEvictionPolicy.hasReentryWindowExpired(false, 101, 101));
        assertTrue(VillageEvictionPolicy.hasReturnedToVillage(64));
        assertFalse(VillageEvictionPolicy.hasReturnedToVillage(64.01));
        assertEquals(6_000, VillageEvictionPolicy.REENTRY_WINDOW_TICKS);
    }

    @Test
    void golemAntiCheeseRequiresOneSidedReachabilityAndARealSafeRetreatEndpoint() {
        assertTrue(GolemStandoffPolicy.shouldStartAfterPlayerHit(true, true, false));
        assertFalse(GolemStandoffPolicy.shouldStartAfterPlayerHit(false, true, false));
        assertFalse(GolemStandoffPolicy.shouldStartAfterPlayerHit(true, false, false));
        assertFalse(GolemStandoffPolicy.shouldStartAfterPlayerHit(true, true, true));
        assertTrue(GolemStandoffPolicy.shouldSuppressTarget(true, false));
        assertFalse(GolemStandoffPolicy.shouldSuppressTarget(false, false));
        assertFalse(GolemStandoffPolicy.shouldSuppressTarget(true, true));
        assertFalse(GolemStandoffPolicy.isSafeRetreatPosition(14.0624));
        assertTrue(GolemStandoffPolicy.isSafeRetreatPosition(14.0625));
        assertTrue(GolemStandoffPolicy.shouldLeaveStandoff(3));
        assertFalse(GolemStandoffPolicy.shouldLeaveStandoff(2));
        assertTrue(GolemStandoffPolicy.shouldResumePursuitAfterDisengaging(101.0));
        assertFalse(GolemStandoffPolicy.shouldResumePursuitAfterDisengaging(99.0));
    }

    @Test
    void blazeRetreatUsesRestrainedHorizontalAndVerticalMotion() {
        assertEquals(0.014, BlazeRetreatPolicy.acceleration(5.0), 0.000001);
        assertEquals(0.0105, BlazeRetreatPolicy.acceleration(6.0), 0.000001);
        assertEquals(0.007, BlazeRetreatPolicy.acceleration(8.0), 0.000001);
        assertEquals(0.12, BlazeRetreatPolicy.capHorizontalSpeed(0.22), 0.000001);
        assertEquals(0.08, BlazeRetreatPolicy.capHorizontalSpeed(0.08), 0.000001);
        assertEquals(0.11, BlazeRetreatPolicy.ascentVelocity(0.105), 0.000001);
        assertEquals(-0.09, BlazeRetreatPolicy.descentVelocity(-0.085), 0.000001);
        assertEquals(0.035, BlazeRetreatPolicy.dampEndedRetreatVelocity(0.10), 0.000001);
        assertTrue(BlazeRetreatPolicy.shouldEndRetreat(9.0));
        assertFalse(BlazeRetreatPolicy.shouldEndRetreat(8.99));
    }

    @Test
    void skeletonRetreatStartsCloseAndEndsAtTheBlazeRetreatDistance() {
        assertEquals(7.0, SkeletonRetreatPolicy.START_DISTANCE);
        assertFalse(SkeletonRetreatPolicy.shouldEndRetreat(8.99));
        assertTrue(SkeletonRetreatPolicy.shouldEndRetreat(9.0));
    }

    @Test
    void villagerUsesVanillaRestScheduleAndSleepOnlyRegeneration() {
        assertFalse(VillagerSleepPolicy.isVanillaRestSchedule(10_999L));
        assertTrue(VillagerSleepPolicy.isVanillaRestSchedule(11_000L));
        assertTrue(VillagerSleepPolicy.isVanillaRestSchedule(23_999L));
        assertFalse(VillagerSleepPolicy.isVanillaRestSchedule(24_000L));
        assertTrue(VillagerSleepPolicy.isVanillaRestSchedule(35_000L));
        assertFalse(VillagerSleepPolicy.isVanillaRestSchedule(34_999L));

        assertTrue(VillagerSleepPolicy.shouldApplyRegeneration(true, false, -1, 0));
        assertTrue(VillagerSleepPolicy.shouldApplyRegeneration(true, true, 0, 100));
        assertTrue(VillagerSleepPolicy.shouldApplyRegeneration(true, true, 1, 30));
        assertFalse(VillagerSleepPolicy.shouldApplyRegeneration(true, true, 1, 31));
        assertFalse(VillagerSleepPolicy.shouldApplyRegeneration(false, false, -1, 0));

        assertTrue(VillagerSleepPolicy.shouldRemoveAppliedRegeneration(true, true, 1, 60));
        assertFalse(VillagerSleepPolicy.shouldRemoveAppliedRegeneration(false, true, 1, 60));
        assertFalse(VillagerSleepPolicy.shouldRemoveAppliedRegeneration(true, true, 2, 60));
        assertFalse(VillagerSleepPolicy.shouldRemoveAppliedRegeneration(true, true, 1, 61));
    }

    @Test
    void villagerStandingStorageIsScopedByVillageAndDimension() {
        String firstVillage = VillagerStandingPolicy.storageKey("minecraft:overworld", 100, 200);
        assertEquals(firstVillage, VillagerStandingPolicy.storageKey("minecraft:overworld", 100, 200));
        assertFalse(firstVillage.equals(VillagerStandingPolicy.storageKey("minecraft:overworld", 101, 200)));
        assertFalse(firstVillage.equals(VillagerStandingPolicy.storageKey("minecraft:the_nether", 100, 200)));
    }

    @Test
    void onlyAfraidMobsCallLimitedReinforcementsAndNeverIntoACrowd() {
        assertTrue(MoralePolicy.canCallReinforcements(true, 0, 0));
        assertTrue(MoralePolicy.canCallReinforcements(true, 1, 7));
        assertFalse(MoralePolicy.canCallReinforcements(false, 0, 0));
        assertFalse(MoralePolicy.canCallReinforcements(true, 2, 0));
        assertFalse(MoralePolicy.canCallReinforcements(true, 0, 8));
    }

    @Test
    void reinforcementsRequireAWinningFivePercentRoll() {
        assertTrue(MoralePolicy.reinforcementRollSucceeds(0.049f));
        assertFalse(MoralePolicy.reinforcementRollSucceeds(0.05f));
    }

    @Test
    void animalCounterattackRequiresWindupLineOfSightAndCloseRange() {
        assertTrue(AnimalRetaliationPolicy.canStrike(10, 10, true, 8, 9));
        assertFalse(AnimalRetaliationPolicy.canStrike(9, 10, true, 8, 9));
        assertFalse(AnimalRetaliationPolicy.canStrike(10, 10, false, 8, 9));
        assertFalse(AnimalRetaliationPolicy.canStrike(10, 10, true, 10, 9));
    }

    @Test
    void spiderWebbingIsLimitedToSixBlocks() {
        assertTrue(SpiderWebPolicy.isInRange(20.25));
        assertFalse(SpiderWebPolicy.isInRange(20.26));
    }

    @Test
    void armorWeightsProgressFromLeatherToGoldChainIronAndRareDiamond() {
        assertEquals(0, MobGearPolicy.chooseArmorTier(0, 0.5f));
        assertEquals(3, MobGearPolicy.chooseArmorTier(0, 0.99f));
        assertEquals(0, MobGearPolicy.chooseArmorTier(5, 0.69f));
        assertEquals(1, MobGearPolicy.chooseArmorTier(5, 0.71f));
        assertEquals(1, MobGearPolicy.chooseArmorTier(15, 0.1f));
        assertEquals(2, MobGearPolicy.chooseArmorTier(15, 0.5f));
        assertEquals(3, MobGearPolicy.chooseArmorTier(15, 0.95f));
        assertEquals(2, MobGearPolicy.chooseArmorTier(20, 0.05f));
        assertEquals(3, MobGearPolicy.chooseArmorTier(20, 0.5f));
        assertEquals(3, MobGearPolicy.chooseArmorTier(20, 0.74f));
        assertEquals(4, MobGearPolicy.chooseArmorTier(20, 0.99f));
        assertEquals(2, MobGearPolicy.chooseArmorTier(24, 0.04f));
        assertEquals(3, MobGearPolicy.chooseArmorTier(24, 0.49f));
        assertEquals(4, MobGearPolicy.chooseArmorTier(24, 0.8f));
        assertEquals(0.82f, MobGearPolicy.lowGearArmorChance(), 0.001f);
        assertEquals(0.44f, MobGearPolicy.armorSlotChance(15, 1), 0.001f);
        assertEquals(0.75f, MobGearPolicy.armorSlotChance(45, 1.25f), 0.001f);
        assertEquals(1.5, MobGearPolicy.gearHealthBonus(0, 1), 0.001);
        assertEquals(5.625, MobGearPolicy.gearHealthBonus(45, 1.25f), 0.001);
        assertEquals(0, MobGearPolicy.gearAttackBonus(9, 1), 0.001);
        assertEquals(1.875, MobGearPolicy.gearAttackBonus(28, 1.25f), 0.001);
        assertEquals(0, MobGearPolicy.shieldSpawnChance(13, 1), 0.001f);
        assertEquals(0.08f, MobGearPolicy.shieldSpawnChance(14, 1), 0.001f);
        assertEquals(0.12f, MobGearPolicy.shieldSpawnChance(24, 1), 0.001f);
        assertEquals(0.204f, MobGearPolicy.shieldSpawnChance(45, 1), 0.001f);
        assertEquals(0.255f, MobGearPolicy.shieldSpawnChance(45, 1.25f), 0.001f);
        assertTrue(MobGearPolicy.shouldApplyArmorTrim(0.19f));
        assertFalse(MobGearPolicy.shouldApplyArmorTrim(0.20f));
        assertTrue(MobGearPolicy.shouldUseNetheriteTrimMaterial(0.049f));
        assertFalse(MobGearPolicy.shouldUseNetheriteTrimMaterial(0.05f));
        assertEquals("netherite", MobGearPolicy.chooseTrimMaterial(0.049f));
        java.util.Set<String> materials = new java.util.HashSet<>();
        for (int i = 0; i < 9; i++) {
            materials.add(MobGearPolicy.chooseTrimMaterial(0.05f + (i + 0.5f) * 0.95f / 9));
        }
        assertEquals(9, materials.size());
    }

    @Test
    void rareMobEffectsScaleFromOneToThreePercentAtFullNetheriteGear() {
        assertEquals(0.01f, MobGearPolicy.rareEffectChance(0), 0.0001f);
        assertEquals(0.03f, MobGearPolicy.rareEffectChance(32), 0.0001f);
        assertEquals(0.03f, MobGearPolicy.rareEffectChance(45), 0.0001f);
        assertEquals(0.01f, MobGearPolicy.rareEffectChance(-1), 0.0001f);
    }

    @Test
    void netherPiglinScalingCountsOnlyGoldArmorAndItsEnchantments() {
        assertEquals(7.5f, MobGearPolicy.armorScoreContribution(true, 3, 2, 2.5f), 0.001f);
        assertEquals(0, MobGearPolicy.armorScoreContribution(false, 3, 2, 2.5f), 0.001f);
    }

    @Test
    void piglinOffhandGoldReducesDetectionRadiusInsteadOfGrantingImmunity() {
        assertEquals(16.0, PiglinHostilityPolicy.detectionRadius(16, false, false, false), 0.0001);
        assertEquals(13.0, PiglinHostilityPolicy.detectionRadius(16, true, false, false), 0.0001);
        assertEquals(8.0, PiglinHostilityPolicy.detectionRadius(16, false, true, false), 0.0001);
        assertEquals(13.0, PiglinHostilityPolicy.detectionRadius(16, false, false, true), 0.0001);
        assertEquals(0.0, PiglinHostilityPolicy.detectionRadius(2, true, false, false), 0.0001);
        assertEquals(0.0, PiglinHostilityPolicy.detectionRadius(Double.NaN, false, false, false), 0.0001);
        assertTrue(PiglinHostilityPolicy.isWithinDetectionRadius(13, 169));
        assertFalse(PiglinHostilityPolicy.isWithinDetectionRadius(13, 169.01));
    }

    @Test
    void rareMobEffectsAreRestrictedToHostileZombieSkeletonAndCreeperTypes() {
        assertTrue(MobGearPolicy.isRareEffectEligible(true, true, false, false, false));
        assertTrue(MobGearPolicy.isRareEffectEligible(true, false, true, false, false));
        assertTrue(MobGearPolicy.isRareEffectEligible(true, false, false, true, false));
        assertFalse(MobGearPolicy.isRareEffectEligible(false, false, false, false, false));
        assertFalse(MobGearPolicy.isRareEffectEligible(true, false, false, false, false));
        assertFalse(MobGearPolicy.isRareEffectEligible(true, false, false, true, true));
    }

    @Test
    void toolDiggingUsesToolAppropriateBlocksAndVanillaBreakProgress() {
        assertEquals(0, MobGearPolicy.toolTier(0));
        assertEquals(1, MobGearPolicy.toolTier(10));
        assertEquals(2, MobGearPolicy.toolTier(20));
        assertEquals(3, MobGearPolicy.toolTier(30));
        assertEquals(4.0 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(4, 1.5f, true), 0.0001);
        assertEquals(4.0 / (1.5 * 100), ZombieDigPolicy.blockBreakProgressPerTick(4, 1.5f, false), 0.0001);
        assertEquals(4.8 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, 0, -1, false, false, true), 0.0001);
        assertEquals(1.2 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, 0, false, false, true), 0.0001);
        assertEquals(0.36 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, 1, false, false, true), 0.0001);
        assertEquals(0.0108 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, 2, false, false, true), 0.0001);
        assertEquals(0.00324 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, 3, false, false, true), 0.0001);
        assertEquals(4.0 / (1.5 * 30 * 5), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, -1, true, false, true), 0.0001);
        assertEquals(4.0 / (1.5 * 30), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, -1, true, true, true), 0.0001);
        assertEquals(4.0 / (1.5 * 30 * 5), ZombieDigPolicy.blockBreakProgressPerTick(
                4, 1.5f, true, -1, -1, false, false, false), 0.0001);
        assertEquals(0, ZombieDigPolicy.blockBreakProgressPerTick(0, 1.5f, true), 0.0001);
        assertEquals(0, ZombieDigPolicy.blockBreakProgressPerTick(4, -1, true), 0.0001);
        assertTrue(ZombieDigPolicy.isWithinToolTargetRange(22));
        assertFalse(ZombieDigPolicy.isWithinToolTargetRange(22.01));
        assertTrue(ZombieDigPolicy.isWithinToolBlockReach(4.5));
        assertFalse(ZombieDigPolicy.isWithinToolBlockReach(4.51));
    }

    @Test
    void pickaxeZombiesCanMineBothDripstoneBlockTypes() {
        assertTrue(ZombieDigPolicy.isPickaxeDripstone(true, false));
        assertTrue(ZombieDigPolicy.isPickaxeDripstone(false, true));
        assertFalse(ZombieDigPolicy.isPickaxeDripstone(false, false));
    }

    @Test
    void fleeingRecoveryRequiresFullHealth() {
        assertFalse(FleeingRecoveryPolicy.hasRecovered(19.9f, 20.0f));
        assertTrue(FleeingRecoveryPolicy.hasRecovered(20.0f, 20.0f));
        assertTrue(FleeingRecoveryPolicy.hasRecovered(24.0f, 20.0f));
    }

    @Test
    void mobsJumpTowardElevatedOrBlockedNearbyTargetsWhileGrounded() {
        assertTrue(MobJumpPolicy.shouldJump(true, 1, false, 16));
        assertTrue(MobJumpPolicy.shouldJump(true, 2, false, 4));
        assertTrue(MobJumpPolicy.shouldJump(true, 4, false, 16));
        assertTrue(MobJumpPolicy.shouldJump(true, 0, true, 4));
        assertFalse(MobJumpPolicy.shouldJump(false, 1, false, 4));
        assertFalse(MobJumpPolicy.shouldJump(true, 0, false, 4));
        assertFalse(MobJumpPolicy.shouldJump(true, 1, false, 16.01));
        assertFalse(MobJumpPolicy.shouldJump(true, 1, false, 4, true));
        assertFalse(MobJumpPolicy.shouldJump(true, 0, true, 4, true));
    }

    @Test
    void endermenCrouchBeforeEnteringAndWhileUnderTwoBlockGaps() {
        assertTrue(EndermanCrouchPolicy.shouldCrouch(true, false));
        assertTrue(EndermanCrouchPolicy.shouldCrouch(false, true));
        assertFalse(EndermanCrouchPolicy.shouldCrouch(false, false));
    }

    @Test
    void meleeMobsCanUsePlayerEntityReachWithLineOfSightAndAttackCooldown() {
        assertTrue(MobReachPolicy.shouldUseExtendedReach(true, false, true, 6.25, 20, 20));
        assertFalse(MobReachPolicy.shouldUseExtendedReach(false, false, true, 1, 20, 20));
        assertFalse(MobReachPolicy.shouldUseExtendedReach(true, true, true, 1, 20, 20));
        assertFalse(MobReachPolicy.shouldUseExtendedReach(true, false, false, 1, 20, 20));
        assertFalse(MobReachPolicy.shouldUseExtendedReach(true, false, true, 6.2501, 20, 20));
        assertFalse(MobReachPolicy.shouldUseExtendedReach(true, false, true, 1, 19, 20));
        assertEquals(2.5, MobReachPolicy.EXTENDED_ATTACK_REACH, 0.0001);
        assertEquals(6.25, MobReachPolicy.EXTENDED_ATTACK_REACH_SQUARED, 0.0001);
    }

    @Test
    void pickaxeZombiesAcquireHiddenPlayersOnlyWithinTheirDiggingRange() {
        assertTrue(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, false, false, 484));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(false, true, false, false, 1));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(true, false, false, false, 1));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, true, false, 1));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, false, true, 1));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, false, false, 484.01));
        assertTrue(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, false, false, 64, 8));
        assertFalse(PickaxeTargetPolicy.canAcquireThroughWalls(true, true, false, false, 64.1, 8));
    }

    @Test
    void tradeRefusalLastsFiveMinutesAndRepeatedCrimeCannotShortenIt() {
        long refusalUntil = TradeRefusalPolicy.extendUntil(100, 0);
        assertEquals(6_100L, refusalUntil);
        assertEquals(6_000L, TradeRefusalPolicy.remainingTicks(100, refusalUntil));
        assertEquals(6_200L, TradeRefusalPolicy.extendUntil(200, refusalUntil));
        assertEquals(6_200L, TradeRefusalPolicy.extendUntil(200, 0));
        assertEquals(0L, TradeRefusalPolicy.remainingTicks(6_100, refusalUntil));
        assertEquals(Long.MAX_VALUE, TradeRefusalPolicy.extendUntil(
                Long.MAX_VALUE - 10, 0));
        assertEquals(Long.MAX_VALUE, TradeRefusalPolicy.remainingTicks(
                Long.MIN_VALUE, Long.MAX_VALUE));
    }

    @Test
    void villagerStandingWarnsFirstThenEscalatesAndCoolsDownInStages() {
        assertEquals(6_000, VillagerStandingPolicy.durationTicks(VillagerStandingPolicy.HOSTILE));
        assertEquals(1_200, VillagerStandingPolicy.durationTicks(VillagerStandingPolicy.WARNED));
        assertEquals(1_800, VillagerStandingPolicy.durationTicks(VillagerStandingPolicy.FINAL_WARNING));
        assertEquals(VillagerStandingPolicy.WARNED,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.NORMAL, false));
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.WARNED, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.FINAL_WARNING, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.NORMAL, true));
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.afterVillagerHit(VillagerStandingPolicy.NORMAL, false, false));
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.afterVillagerHit(VillagerStandingPolicy.WARNED, false, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterVillagerHit(VillagerStandingPolicy.FINAL_WARNING, false, false));
        assertFalse(VillagerStandingPolicy.shouldRefuseDissonantTrade(30));
        assertTrue(VillagerStandingPolicy.shouldRefuseDissonantTrade(29));
        assertTrue(VillagerStandingPolicy.shouldRefuseDissonantTrade(-1));
        assertFalse(VillagerStandingPolicy.shouldRefuseDissonantTrade(Integer.MIN_VALUE));
        int refusalBuckets = 0;
        for (int bucket = 0; bucket < 100; bucket++) {
            if (VillagerStandingPolicy.shouldRefuseDissonantTrade(bucket)) refusalBuckets++;
        }
        assertEquals(30, refusalBuckets);
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterVillagerHit(VillagerStandingPolicy.NORMAL, false, true));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterVillagerHit(VillagerStandingPolicy.NORMAL, true, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.HOSTILE, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.HOSTILE, 6_099, 6_100).state());
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.HOSTILE, 6_100, 6_100).state());
        VillagerStandingPolicy.Resolution relaxed =
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.FINAL_WARNING, 7_300, 7_300);
        assertEquals(VillagerStandingPolicy.WARNED, relaxed.state());
        assertEquals(7_300 + 1_200, relaxed.until());
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.FINAL_WARNING, 7_299, 7_300).state());
        assertEquals(VillagerStandingPolicy.NORMAL,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.WARNED, 8_500, 8_500).state());
        assertEquals(VillagerStandingPolicy.WARNED,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.HOSTILE, 7_900, 6_100).state());
        assertEquals(VillagerStandingPolicy.NORMAL,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.HOSTILE, 18_100, 6_100).state());
        assertEquals(VillagerStandingPolicy.NORMAL,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.HOSTILE, 30_100, 6_100).state());
        assertEquals(VillagerStandingPolicy.WARNED,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.WARNED, 99, 100).state());
        assertEquals(VillagerStandingPolicy.NORMAL,
                VillagerStandingPolicy.resolve(VillagerStandingPolicy.WARNED, 100, 100).state());
        assertEquals(3, VillagerStandingPolicy.warningPriceMultiplier(VillagerStandingPolicy.WARNED));
        assertEquals(5, VillagerStandingPolicy.warningPriceMultiplier(VillagerStandingPolicy.FINAL_WARNING));
        assertEquals(7, VillagerStandingPolicy.warningPriceMultiplier(VillagerStandingPolicy.HOSTILE));
        assertEquals(10, VillagerStandingPolicy.warningPriceSpecialDiff(10, 0, 2));
        assertEquals(30, VillagerStandingPolicy.warningPriceSpecialDiff(10, 0, 4));
        assertEquals(6, VillagerStandingPolicy.warningPriceSpecialDiff(10, -2, 2));
        assertTrue(VillagerStandingPolicy.shouldCheckHostileGolemSpawn(
                VillagerStandingPolicy.HOSTILE, 50));
        assertFalse(VillagerStandingPolicy.shouldCheckHostileGolemSpawn(
                VillagerStandingPolicy.FINAL_WARNING, 50));
        assertFalse(VillagerStandingPolicy.shouldCheckHostileGolemSpawn(
                VillagerStandingPolicy.HOSTILE, 49));
        assertEquals("5:00", VillagerStandingPolicy.formatRemainingTime(6_000));
        assertEquals("4:59", VillagerStandingPolicy.formatRemainingTime(5_980));
        assertEquals("0:01", VillagerStandingPolicy.formatRemainingTime(1));
        assertEquals("0:00", VillagerStandingPolicy.formatRemainingTime(0));
        assertEquals("7686143364045646:31",
                VillagerStandingPolicy.formatRemainingTime(Long.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE, VillagerStandingPolicy.warningPriceSpecialDiff(
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE));
    }
    @Test
    void tradeRefusalNoticeHasPriorityOverThePeriodicHostileStatusUntilItsExpiry() {
        assertFalse(TradeRefusalPolicy.shouldDisplayHostileStatus(99, 100));
        assertTrue(TradeRefusalPolicy.shouldDisplayHostileStatus(100, 100));
        assertTrue(TradeRefusalPolicy.shouldDisplayHostileStatus(101, 100));
    }

    @Test
    void version164TerrainVillageProfessionAndPriceRegressions() {
        assertTrue(ShovelBuildPolicy.shouldContinueBuilding(true, false));
        assertTrue(ShovelBuildPolicy.shouldContinueBuilding(false, true));
        assertFalse(ShovelBuildPolicy.shouldContinueBuilding(false, false));
        assertTrue(ShovelBuildPolicy.hasReachedStep(1.5, 5.0, 2.5, 1, 4, 2));
        assertFalse(ShovelBuildPolicy.hasReachedStep(3.5, 5.0, 2.5, 1, 4, 2));
        assertTrue(ShovelBuildPolicy.shouldBuild(true, true, 1, 9, 2));
        assertFalse(ShovelBuildPolicy.shouldBuild(true, true, 0, 9, 2));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(true, false, false, false, false, false, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, true, false, false, false, false, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, true, false, false, false, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, true, false, false, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, true, false, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, false, true, false, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, false, false, true, false, false));
        assertFalse(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, false, false, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_PICKAXE,
                BlacksmithCombatPolicy.weapon(false, false, false, false, true, false, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_SWORD,
                BlacksmithCombatPolicy.weapon(false, true, false, false, false, false, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_SWORD,
                BlacksmithCombatPolicy.weapon(false, false, true, false, false, false, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.BOW,
                BlacksmithCombatPolicy.weapon(false, false, false, false, false, true, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_AXE,
                BlacksmithCombatPolicy.weapon(true, false, false, false, false, false, false, false, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.WOODEN_AXE,
                BlacksmithCombatPolicy.weapon(false, false, false, true, false, false, false, false, false));
        assertEquals(7.0f, BlacksmithCombatPolicy.attackDamage(BlacksmithCombatPolicy.Weapon.WOODEN_AXE), 0.001f);
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_AXE,
                BlacksmithCombatPolicy.weapon(false, false, false, false, false, false, true, false, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, false, false, false, true, false));
        assertTrue(BlacksmithCombatPolicy.isEnforcerProfession(false, false, false, false, false, false, false, false, true));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_SHOVEL,
                BlacksmithCombatPolicy.weapon(false, false, false, false, false, false, false, true, false));
        assertEquals(BlacksmithCombatPolicy.Weapon.IRON_SWORD,
                BlacksmithCombatPolicy.weapon(false, false, false, false, false, false, false, false, true));
        assertEquals(3, VillagerStandingPolicy.WARNING_PRICE_INCREASE);
        assertEquals(5, VillagerStandingPolicy.FINAL_WARNING_PRICE_INCREASE);
        assertEquals(7, VillagerStandingPolicy.HOSTILE_PRICE_INCREASE);
        assertFalse(TradeRefusalPolicy.shouldDisplayHostileStatus(99, 100));
        assertTrue(TradeRefusalPolicy.shouldDisplayHostileStatus(100, 100));
    }

    @Test
    void version167GolemStandoffAndMeleeRegressions() {
        assertTrue(ShovelBuildPolicy.shouldYieldToMelee(true, true, 9.0, true));
        assertTrue(ShovelBuildPolicy.shouldYieldToMelee(true, false, 6.25, true));
        assertFalse(ShovelBuildPolicy.shouldYieldToMelee(false, true, 1.0, true));
        assertFalse(ShovelBuildPolicy.shouldYieldToMelee(true, false, 6.26, true));
        assertFalse(ShovelBuildPolicy.shouldYieldToMelee(true, true, 1.0, false));
        assertFalse(MobJumpPolicy.shouldJump(true, 1, false, 1.0, false, true));
        assertTrue(MobJumpPolicy.shouldJump(true, 1, false, 1.0, false, false));
    }

    @Test
    void partialNavigationPathDoesNotSuppressShovelBuilding() {
        assertTrue(ZombieDigPolicy.shouldTreatPathAsUnreachable(false, false, false, false));
        assertTrue(ZombieDigPolicy.shouldTreatPathAsUnreachable(true, false, false, true));
        assertFalse(ZombieDigPolicy.shouldTreatPathAsUnreachable(true, true, false, false));
        assertFalse(ZombieDigPolicy.shouldTreatPathAsUnreachable(true, false, true, true));
        assertFalse(ZombieDigPolicy.shouldTreatPathAsUnreachable(false, false, true, true));
    }

    @Test
    void villagerHitsAdvanceOneWarningAtATimeAndBabyHitsAreImmediate() {
        assertEquals(VillagerStandingPolicy.WARNED,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.NORMAL, false));
        assertEquals(VillagerStandingPolicy.FINAL_WARNING,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.WARNED, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.FINAL_WARNING, false));
        assertEquals(VillagerStandingPolicy.HOSTILE,
                VillagerStandingPolicy.afterOffense(VillagerStandingPolicy.NORMAL, true));
        assertTrue(VillagerStandingPolicy.isImmediateHostility(true, false));
        assertTrue(VillagerStandingPolicy.isImmediateHostility(false, true));
        assertFalse(VillagerStandingPolicy.isImmediateHostility(false, false));
        assertEquals(VillagerStandingPolicy.HOSTILE_TICKS, TheftConsequences.ANGER_TICKS);
    }

    @Test
    void piglinsPreferGoldenSwordsOverGoldenAxes() {
        assertTrue(PiglinToolPolicy.isEligiblePiglin(true, false));
        assertFalse(PiglinToolPolicy.isEligiblePiglin(false, true));
        assertFalse(PiglinToolPolicy.isEligiblePiglin(false, false));

        assertTrue(PiglinToolPolicy.shouldEquipTool(true, false, false, 0.10f, 0.20f));
        assertFalse(PiglinToolPolicy.shouldEquipTool(true, false, false, 0.20f, 0.20f));
        assertFalse(PiglinToolPolicy.shouldEquipTool(true, false, true, 0.01f, 0.20f));
        assertFalse(PiglinToolPolicy.shouldEquipTool(false, true, false, 0.01f, 1.0f));

        assertEquals(PiglinToolPolicy.Tool.SWORD, PiglinToolPolicy.chooseTool(0.0f));
        assertEquals(PiglinToolPolicy.Tool.SWORD, PiglinToolPolicy.chooseTool(0.849f));
        assertEquals(PiglinToolPolicy.Tool.AXE, PiglinToolPolicy.chooseTool(0.85f));
        assertEquals(PiglinToolPolicy.Tool.AXE, PiglinToolPolicy.chooseTool(0.999f));
        assertEquals(2, PiglinToolPolicy.Tool.values().length);
        assertEquals(0.16f, PiglinToolPolicy.equipChance(0, 1), 0.0001f);
        assertEquals(0.36f, PiglinToolPolicy.equipChance(45, 1.25f), 0.0001f);
        assertFalse(PiglinHostilityPolicy.isProtectedByGoldArmor(false, false));
        assertFalse(PiglinHostilityPolicy.isProtectedByGoldArmor(true, true));
        assertTrue(PiglinHostilityPolicy.isProtectedByGoldArmor(true, false));
    }

    @Test
    void golemRetreatStateMachineKeepsRetreatUntilArrival() {
        assertTrue(GolemStandoffPolicy.hasReachedRetreat(2.25));
        assertFalse(GolemStandoffPolicy.hasReachedRetreat(2.26));
    }

    @Test
    void villageRetaliationTakesPriorityOverGolemStandoff() {
        assertFalse(GolemStandoffPolicy.shouldConsiderStandoff(true));
        assertTrue(GolemStandoffPolicy.shouldConsiderStandoff(false));
        assertTrue(GolemStandoffPolicy.shouldRestorePersistentStandoffTarget(true, false));
        assertFalse(GolemStandoffPolicy.shouldRestorePersistentStandoffTarget(false, false));
        assertFalse(GolemStandoffPolicy.shouldRestorePersistentStandoffTarget(true, true));
    }


    @Test
    void villageReputationHasFourStagesAndCapsAtBeloved() {
        assertEquals(0, VillageReputationPolicy.stage(89));
        assertEquals(1, VillageReputationPolicy.stage(90));
        assertEquals(2, VillageReputationPolicy.stage(180));
        assertEquals(3, VillageReputationPolicy.stage(270));
        assertEquals(4, VillageReputationPolicy.stage(360));
        assertEquals(4, VillageReputationPolicy.stage(900));
        assertEquals(360, VillageReputationPolicy.addPoints(350, 50));
        assertEquals(360, VillageReputationPolicy.addPoints(350, Integer.MAX_VALUE));
    }

    @Test
    void villageReputationBuffersOrdinaryOffensesOneStageAtATime() {
        assertEquals(270, VillageReputationPolicy.afterOrdinaryOffense(360));
        assertEquals(180, VillageReputationPolicy.afterOrdinaryOffense(270));
        assertEquals(0, VillageReputationPolicy.afterOrdinaryOffense(90));
        assertEquals(0, VillageReputationPolicy.afterSevereOffense());
    }

    @Test
    void villageReputationDecaysAndProvidesProgressiveTradeDiscounts() {
        assertEquals(270, VillageReputationPolicy.decay(360));
        assertEquals(0, VillageReputationPolicy.decay(50));
        assertEquals(8, VillageReputationPolicy.discountPercent(1));
        assertEquals(14, VillageReputationPolicy.discountPercent(2));
        assertEquals(21, VillageReputationPolicy.discountPercent(3));
        assertEquals(28, VillageReputationPolicy.discountPercent(4));
        assertEquals(0.5f, VillageReputationPolicy.barProgress(45), 0.0001f);
        assertEquals(0.5666f, VillageReputationPolicy.barProgress(51), 0.001f);
        assertEquals(1.0f, VillageReputationPolicy.barProgress(360), 0.0001f);
        VillageReputationPolicy.TradeReward reward = VillageReputationPolicy.tradeReward(256, 0);
        assertEquals(51, reward.points());
        assertEquals(1, reward.remainder());
        VillageReputationPolicy.TradeReward carried = VillageReputationPolicy.tradeReward(4, 1);
        assertEquals(1, carried.points());
        assertEquals(0, carried.remainder());
        VillageReputationPolicy.TradeReward huge =
                VillageReputationPolicy.tradeReward(Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(858_993_458, huge.points());
        assertEquals(4, huge.remainder());
    }

    @Test
    void piglinBrutesAlwaysReceiveOneDiamondArmorPieceAndDiamondWeapon() {
        assertEquals(0, PiglinBruteGearPolicy.chooseDiamondSlot(0.0f));
        assertEquals(0, PiglinBruteGearPolicy.chooseDiamondSlot(0.249f));
        assertEquals(1, PiglinBruteGearPolicy.chooseDiamondSlot(0.25f));
        assertEquals(2, PiglinBruteGearPolicy.chooseDiamondSlot(0.50f));
        assertEquals(3, PiglinBruteGearPolicy.chooseDiamondSlot(0.75f));
        assertEquals(PiglinBruteGearPolicy.Weapon.SWORD,
                PiglinBruteGearPolicy.chooseWeapon(0.0f));
        assertEquals(PiglinBruteGearPolicy.Weapon.AXE,
                PiglinBruteGearPolicy.chooseWeapon(0.5f));
    }

    @Test
    void piglinBruteAdditionalDiamondArmorFollowsNormalArmorTierScaling() {
        assertFalse(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(0, 0.99f));
        assertFalse(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(15, 0.95f));
        assertFalse(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(20, 0.74f));
        assertTrue(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(20, 0.75f));
        assertTrue(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(24, 0.50f));
        assertTrue(PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(30, 0.99f));
    }


    @Test
    void reputationDiscountLowersPriceAndNeverBelowOne() {
        assertEquals(18, 20 + VillageReputationPolicy.discountedSpecialDiff(20, 0, 8));
        assertEquals(1, 2 + VillageReputationPolicy.discountedSpecialDiff(2, 0, 28));
        assertEquals(0, VillageReputationPolicy.discountedSpecialDiff(1, 0, 28));
        assertEquals(5, VillageReputationPolicy.discountedSpecialDiff(10, 5, 0));
    }
}
