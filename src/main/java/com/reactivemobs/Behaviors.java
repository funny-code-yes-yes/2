package com.reactivemobs;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

import java.util.*;

/** All the "live" AI tweaks. Nothing here runs in the End. */
@EventBusSubscriber(modid = ReactiveMobs.MODID)
public final class Behaviors {
    // ---- Tuning (balance knobs) ----
    static final int   HERD_RADIUS         = 16;
    static final int   HERD_FLEE_TICKS     = 160;   // 8s
    static final float HOSTILE_FLEE_HP     = 3.0f;  // 1.5 hearts (or 15% max HP for big mobs)
    static final int   HOSTILE_FLEE_TICKS  = 100;   // 5s
    static final int   HOSTILE_COOLDOWN    = 600;   // 30s before it may flee again
    static final float COW_HIT_DAMAGE      = 2.5f;
    static final int   COW_ANGER_TICKS     = 200;
    static final int   ANIMAL_ATTACK_WINDUP = 4;
    static final int   ANIMAL_PATH_UPDATE_TICKS = 5;
    static final double ANIMAL_ATTACK_RANGE_SQR = 6.25; // 2.5 blocks: a real melee hit, not a swipe from across the pen
    static final int   PIGLIN_PROVOKED_TICKS = 600;
    private static final String PIGLIN_PROVOKED_TAG = "rm_piglin_provoked_until";
    static final int   WITCH_HEAL_COOLDOWN = 100;
    static final int   PIGLIN_DETECTION_CHECK_TICKS = 10;
    static final int   PACK_RADIUS         = 12;
    static final int   MAX_DIG_HEIGHT      = 24;
    static final int   DIG_TARGET_MEMORY_TICKS = 1200;
    static final double MORALE_THREAT_RANGE = 32.0;
    static final float ENDERMAN_CROUCH_HEIGHT = 1.8f;
    static final float ZOMBIE_CRAWL_HEIGHT = 0.6f;
    private static final float ZOMBIE_STANDING_HEIGHT = 1.95f;
    private static final String EXTENDED_MELEE_COOLDOWN_TAG = "rm_extended_melee_next";
    static final int   SPIDER_WEB_COOLDOWN = 100;
    static final int   PLAYER_WEB_COOLDOWN = 100;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final int[] DIAMOND_ARMOR_DEFENSE = { 3, 8, 6, 3 };

    static final Set<EntityType<?>> PANIC_TYPES = Set.of(
            EntityType.SHEEP, EntityType.PIG, EntityType.COW, EntityType.MOOSHROOM,
            EntityType.CHICKEN, EntityType.RABBIT, EntityType.HORSE, EntityType.DONKEY,
            EntityType.MULE, EntityType.STRIDER);

    static final Set<EntityType<?>> PACK_TYPES = Set.of(
            EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.SKELETON,
            EntityType.STRAY, EntityType.WITHER_SKELETON, EntityType.BLAZE,
            EntityType.HOGLIN, EntityType.ZOGLIN, EntityType.VINDICATOR);

    private static final class Flee {
        ResourceKey<Level> dim;
        long until;
        double speed;
        Vec3 from;
        boolean recoverUntilThreshold;
        boolean avoidHighArmor;
        UUID threatPlayer;
        UUID threat;
        long nextRepath;
        long lastRepath;
        Vec3 lastPosition;
        long lastProgressTick;
        boolean routeInitialized;
        boolean explosivePanic;
        UUID previousTarget;
        long nextSummonRoll;
        int summons;
    }

    /** Drops every piece of transient state so nothing leaks between worlds in one game session. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FLEEING.clear();
        HOSTILE_DOOR_GOALS.clear();
        SOUL_TERRAIN_SEEKS.clear();
        HOSTILE_CD.clear();
        ANGRY_COWS.clear();
        ANGRY_HORSES.clear();
        WITCH_CD.clear();
        TOOL_DIG_PROGRESS.clear();
        PENDING_SHIELD_DISABLES.clear();
        SHIELD_TARGETS.clear();
        SHIELD_BLOCKED_HITS.clear();
        CRAWLING_ZOMBIES.clear();
        SPIDER_WEB_CD.clear();
        PLAYER_WEB_CD.clear();
        GOLEM_RECOVERY.clear();
        REACH_CACHE.clear();
        CROUCHED_MOBS.clear();
        TheftConsequences.clearTransientState();
    }

    private static final class Angry {
        ResourceKey<Level> dimension;
        UUID player;
        long until;
        long readyAt;
        long nextPathUpdate;
    }
    private static final class GolemRecovery {
        ResourceKey<Level> dimension;
        UUID target;
        Vec3 retreatPosition;
        long nextReachCheck;
        long nextMoveCommand;
        int consecutiveReachableChecks;
        boolean retreatPositionInitialized;
        boolean holding;
    }

    private record GolemRetreat(Path path, Vec3 position) {}

    private static final class SoulTerrainSeek {
        private final ResourceKey<Level> dimension;
        private BlockPos target;
        private long nextSearch;
        private boolean navigating;

        private SoulTerrainSeek(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }
    }
    private static final Map<UUID, SoulTerrainSeek> SOUL_TERRAIN_SEEKS = new HashMap<>();

    private static final class ToolDigProgress {
        ResourceKey<Level> dimension;
        UUID target;
        long position;
        Item item;
        float progress;
        long lastTick;
    }
    private record TickCooldown(ResourceKey<Level> dimension, long tick) {}
    private record PendingShieldDisable(ResourceKey<Level> dimension, long tick) {}
    private record ShieldTarget(ResourceKey<Level> dimension, UUID player, long lastTargetedTick) {}
    private record ShieldBlock(ResourceKey<Level> dimension, long tick) {}
    private record ReachCheck(ResourceKey<Level> dimension, long tick, boolean unreachable) {}
    private record DescentPlan(ResourceKey<Level> dimension, BlockPos edge, long computedAt) {}

    private static final class HostileDoorOpeningGoal extends Goal {
        private final Monster monster;
        private long nextCheck;

        private HostileDoorOpeningGoal(Monster monster) {
            this.monster = monster;
        }

        @Override
        public boolean canUse() {
            LivingEntity target = monster.getTarget();
            return monster.isAlive() && target != null && target.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            long now = monster.level().getGameTime();
            if (now < nextCheck) return;
            nextCheck = now + 5;

            LivingEntity target = monster.getTarget();
            if (target == null) return;
            BlockHitResult hit = monster.level().clip(new ClipContext(
                    monster.getEyePosition(), target.getEyePosition(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, monster));
            if (hit.getType() != HitResult.Type.BLOCK) return;

            BlockPos pos = hit.getBlockPos();
            BlockState state = monster.level().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door
                    && state.is(BlockTags.WOODEN_DOORS) && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(monster, monster.level(), state, pos, true);
            } else if (state.getBlock() instanceof TrapDoorBlock
                    && state.is(BlockTags.WOODEN_TRAPDOORS)
                    && !state.getValue(TrapDoorBlock.OPEN)) {
                monster.level().setBlock(pos, state.setValue(TrapDoorBlock.OPEN, true), 10);
            }
        }
    }

    /** Holds a building zombie's movement so vanilla attack goals cannot walk it off its stairs. */
    private static final class ShovelClimbGoal extends Goal {
        private final Zombie zombie;

        private ShovelClimbGoal(Zombie zombie) {
            this.zombie = zombie;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            CompoundTag data = zombie.getPersistentData();
            LivingEntity target = zombie.getTarget();
            double range = ZombieDigPolicy.TOOL_TARGET_RANGE;
            return (data.contains("rm_shovel_stair_step") || data.contains("rm_shovel_build_next"))
                    && zombie.getMainHandItem().getItem() instanceof ShovelItem
                    && target != null && target.isAlive()
                    && zombie.distanceToSqr(target) <= range * range;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            zombie.getNavigation().stop();
        }

        @Override
        public void tick() {
            zombie.getNavigation().stop();
            LivingEntity target = zombie.getTarget();
            if (target != null) zombie.getLookControl().setLookAt(target, 30f, 30f);
            CompoundTag data = zombie.getPersistentData();
            boolean hasStep = data.contains("rm_shovel_stair_step");
            BlockPos goal = hasStep ? BlockPos.of(data.getLong("rm_shovel_stair_step"))
                    : zombie.blockPosition();
            double x = goal.getX() + 0.5;
            double z = goal.getZ() + 0.5;
            double y = hasStep ? goal.getY() + 1.0 : zombie.getY();
            // Between steps, settle in the middle of the block so the next one has room.
            zombie.getMoveControl().setWantedPosition(x, y, z, 1.0);
            double dx = x - zombie.getX();
            double dz = z - zombie.getZ();
            if (hasStep && zombie.onGround() && zombie.getY() < goal.getY() + 0.9
                    && dx * dx + dz * dz < 2.5) {
                zombie.getJumpControl().jump();
            }
        }
    }

    private static final class PickaxeWallTargetGoal extends Goal {
        private final Zombie zombie;
        private Player target;

        private PickaxeWallTargetGoal(Zombie zombie) {
            this.zombie = zombie;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private boolean holdsPickaxe() {
            return zombie.getMainHandItem().getItem() instanceof PickaxeItem;
        }

        @Override
        public boolean canUse() {
            if (!holdsPickaxe() || zombie.getTarget() != null) return false;
            double range = ZombieDigPolicy.TOOL_TARGET_RANGE;
            target = zombie.level().getEntitiesOfClass(Player.class,
                            zombie.getBoundingBox().inflate(range),
                            player -> player.isAlive() && PickaxeTargetPolicy.canAcquireThroughWalls(
                                    true,
                                    PlayerTargetPolicy.canBeTargeted(
                                            player.isCreative(), player.isSpectator()),
                                    zombie.hasLineOfSight(player),
                                    false,
                                    zombie.distanceToSqr(player)))
                    .stream()
                    .min(Comparator.comparingDouble(zombie::distanceToSqr))
                    .orElse(null);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return holdsPickaxe() && target != null && target.isAlive()
                    && PlayerTargetPolicy.canBeTargeted(target.isCreative(), target.isSpectator())
                    && zombie.getTarget() == target
                    && zombie.distanceToSqr(target)
                            <= ZombieDigPolicy.TOOL_TARGET_RANGE * ZombieDigPolicy.TOOL_TARGET_RANGE;
        }

        @Override
        public void start() {
            zombie.setTarget(target);
        }

        @Override
        public void stop() {
            if (zombie.getTarget() == target) zombie.setTarget(null);
            target = null;
        }
    }

    private static final Map<UUID, Flee> FLEEING = new HashMap<>();
    private static final Set<Monster> HOSTILE_DOOR_GOALS =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<UUID, TickCooldown> HOSTILE_CD = new HashMap<>();
    private static final Map<UUID, Angry> ANGRY_COWS = new HashMap<>();
    private static final Map<UUID, Angry> ANGRY_HORSES = new HashMap<>();
    private static final Map<UUID, TickCooldown> WITCH_CD = new HashMap<>();
    private static final Map<UUID, ToolDigProgress> TOOL_DIG_PROGRESS = new HashMap<>();
    private static final Map<UUID, PendingShieldDisable> PENDING_SHIELD_DISABLES = new HashMap<>();
    private static final Map<UUID, ShieldTarget> SHIELD_TARGETS = new HashMap<>();
    private static final Map<UUID, ShieldBlock> SHIELD_BLOCKED_HITS = new HashMap<>();
    private static final Map<UUID, TickCooldown> SPIDER_WEB_CD = new HashMap<>();
    private static final Map<UUID, TickCooldown> PLAYER_WEB_CD = new HashMap<>();
    private static final Map<UUID, GolemRecovery> GOLEM_RECOVERY = new HashMap<>();
    private static final Map<UUID, ReachCheck> REACH_CACHE = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> CROUCHED_MOBS = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> CRAWLING_ZOMBIES = new HashMap<>();
    private static final ResourceLocation CROUCH_SPEED_ID = ResourceLocation.fromNamespaceAndPath("reactive_mobs", "crouch_slow");

    private static boolean isEnd(Level w) { return w.dimension() == Level.END; }

    private static boolean isCooldownActive(Map<UUID, TickCooldown> cooldowns, UUID entityId,
                                            ResourceKey<Level> dimension, long now, long duration) {
        TickCooldown cooldown = cooldowns.get(entityId);
        if (cooldown == null || !cooldown.dimension().equals(dimension)) return false;
        return now < cooldown.tick() || now - cooldown.tick() < duration;
    }

    private static void startCooldown(Map<UUID, TickCooldown> cooldowns, UUID entityId,
                                      ResourceKey<Level> dimension, long now) {
        cooldowns.put(entityId, new TickCooldown(dimension, now));
    }

    private static SoulTerrainSeek soulTerrainSeek(ServerLevel level, UUID skeletonId) {
        SoulTerrainSeek seek = SOUL_TERRAIN_SEEKS.get(skeletonId);
        if (seek == null || !seek.dimension.equals(level.dimension())) {
            seek = new SoulTerrainSeek(level.dimension());
            SOUL_TERRAIN_SEEKS.put(skeletonId, seek);
        }
        return seek;
    }

    @SubscribeEvent
    public static void onMobJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || isEnd(level)) return;
        if (event.getEntity() instanceof Monster monster && HOSTILE_DOOR_GOALS.add(monster)) {
            monster.goalSelector.addGoal(0, new HostileDoorOpeningGoal(monster));
        }
        if (event.getEntity() instanceof Zombie zombie && !zombie.isBaby()) {
            zombie.targetSelector.addGoal(3, new PickaxeWallTargetGoal(zombie));
            zombie.goalSelector.addGoal(1, new ShovelClimbGoal(zombie));
        }
    }

    @SubscribeEvent
    public static void onEndermanSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Zombie
                && event.getPose() == Pose.SWIMMING) {
            EntityDimensions size = event.getNewSize();
            event.setNewSize(EntityDimensions.scalable(size.width(), ZOMBIE_CRAWL_HEIGHT)
                    .withEyeHeight(ZOMBIE_CRAWL_HEIGHT * 0.7f));
            return;
        }
        if (!(event.getEntity() instanceof EnderMan)
                && !(event.getEntity() instanceof WitherSkeleton)) return;
        if (event.getPose() != Pose.CROUCHING) return;
        EntityDimensions size = event.getNewSize();
        event.setNewSize(EntityDimensions.scalable(size.width(), ENDERMAN_CROUCH_HEIGHT)
                .withEyeHeight(ENDERMAN_CROUCH_HEIGHT * 0.9f));
    }

    /** Vanilla handles shield durability; custom logic supplies shield audio and axe disabling. */
    @SubscribeEvent
    public static void onHostileFriendlyFireAndShieldBlock(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Mob victim
                && event.getSource().getEntity() instanceof Mob attacker
                && CommonHostilePolicy.shouldSuppressConflict(
                        BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType()).toString(),
                        BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString())) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof Zombie zombie)
                || !(zombie.level() instanceof ServerLevel level)) return;
        SHIELD_BLOCKED_HITS.remove(zombie.getUUID());
        ItemStack shield = zombie.getItemBySlot(EquipmentSlot.OFFHAND);
        DamageSource source = event.getSource();
        boolean shieldBlocking = zombie.isBlocking()
                && zombie.getUsedItemHand() == InteractionHand.OFF_HAND
                && shield.is(Items.SHIELD);
        if (!shieldBlocking) return;
        boolean piercingArrow = source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getPierceLevel() > 0;
        boolean blockedByShield = !source.is(DamageTypeTags.BYPASSES_SHIELD) && !piercingArrow
                && zombie.isDamageSourceBlocked(source);
        if (!blockedByShield) return;
        SHIELD_BLOCKED_HITS.put(zombie.getUUID(), new ShieldBlock(level.dimension(), level.getGameTime()));
        level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0f,
                0.8f + level.random.nextFloat() * 0.4f);

        if (source.getEntity() instanceof LivingEntity attacker) {
            boolean axeMeleeAttack = source.getDirectEntity() == attacker
                    && attacker.getMainHandItem().getItem() instanceof AxeItem;
            if (ShieldPolicy.shouldDisable(axeMeleeAttack, shieldBlocking, blockedByShield,
                    zombie.getTicksUsingItem())) {
                PENDING_SHIELD_DISABLES.put(zombie.getUUID(),
                        new PendingShieldDisable(level.dimension(), level.getGameTime()));
            }
        }
        // Vanilla's BlocksAttacks component still handles shield durability and knockback.
    }

    @SubscribeEvent
    public static void onMeleeHitPlayer(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player)
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(event.getSource().getEntity() instanceof Mob attacker)
                || event.getSource().getDirectEntity() != attacker
                || !hasRunningMeleeGoal(attacker)) return;
        attacker.getPersistentData().putLong(EXTENDED_MELEE_COOLDOWN_TAG,
                level.getGameTime() + MobReachPolicy.EXTENDED_ATTACK_COOLDOWN_TICKS);
    }

    @SubscribeEvent
    public static void onShieldedZombieHurtSound(PlayLevelSoundEvent.AtPosition event) {
        var sound = event.getSound();
        if (!(event.getLevel() instanceof ServerLevel level) || sound == null
                || !(sound.value().equals(SoundEvents.ZOMBIE_HURT)
                        || sound.value().equals(SoundEvents.HUSK_HURT))) return;
        Iterator<Map.Entry<UUID, ShieldBlock>> it = SHIELD_BLOCKED_HITS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ShieldBlock> entry = it.next();
            ShieldBlock blocked = entry.getValue();
            if (!blocked.dimension().equals(level.dimension()) || blocked.tick() != level.getGameTime()) continue;
            if (level.getEntity(entry.getKey()) instanceof Zombie zombie
                    && zombie.position().distanceToSqr(event.getPosition()) <= 0.25) {
                it.remove();
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (mob instanceof IronGolem golem && target instanceof ServerPlayer player) {
            GolemRecovery recovery = GOLEM_RECOVERY.get(mob.getUUID());
            if (recovery != null && recovery.dimension.equals(mob.level().dimension())
                    && recovery.target.equals(player.getUUID())
                    && GolemStandoffPolicy.shouldSuppressTarget(true,
                            TheftConsequences.isVillageRetaliationTarget(golem, player))) {
                event.setNewAboutToBeSetTarget(null);
                return;
            }
        }
        if (MoralePolicy.shouldSuppressTarget(
                FLEEING.containsKey(mob.getUUID()), target != null)) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }
        if (mob.level().dimension() == Level.NETHER
                && mob instanceof AbstractPiglin piglin
                && target instanceof Player player
                && !isPiglinProvoked(piglin)
                && !isWithinPiglinDetectionRadius(piglin, player)) {
            event.setNewAboutToBeSetTarget(null);
        } else if (target instanceof Mob hostile
                && CommonHostilePolicy.shouldSuppressConflict(
                        BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString(),
                        BuiltInRegistries.ENTITY_TYPE.getKey(hostile.getType()).toString())) {
            event.setNewAboutToBeSetTarget(null);
        } else if (target instanceof Player player
                && !PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangeGameMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || PlayerTargetPolicy.canBeTargeted(
                        event.getNewGameMode() == GameType.CREATIVE,
                        event.getNewGameMode() == GameType.SPECTATOR)
                || !(player.level() instanceof ServerLevel level)) return;
        AABB nearby = player.getBoundingBox().inflate(64.0);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, nearby,
                entity -> entity.getTarget() == player || hasBrainAttackTarget(entity, player)
                        || hasShieldTarget(entity, player))) {
            if (mob.getTarget() == player) mob.setTarget(null);
            var brain = mob.getBrain();
            if (hasBrainAttackTarget(mob, player)) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            if (mob instanceof Zombie zombie && hasShieldTarget(mob, player)) {
                lowerZombieShield(zombie);
                SHIELD_TARGETS.remove(mob.getUUID());
            }
        }
    }

    private static boolean hasBrainAttackTarget(Mob mob, Player player) {
        var brain = mob.getBrain();
        return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && brain.getMemory(MemoryModuleType.ATTACK_TARGET).filter(target -> target == player).isPresent();
    }

    private static boolean hasShieldTarget(Mob mob, Player player) {
        ShieldTarget target = SHIELD_TARGETS.get(mob.getUUID());
        return target != null && target.dimension().equals(mob.level().dimension())
                && target.player().equals(player.getUUID());
    }

    // =====================================================================
    // Damage hook: herd panic, cow retaliation, pack alert, village defence, piglin provocation
    // =====================================================================
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || isEnd(level)) return;
        DamageSource source = event.getSource();
        float amount = event.getNewDamage();
        long now = level.getGameTime();

        if (victim instanceof Creeper creeper
                && MoralePolicy.shouldIgniteFleeingCreeper(
                        FLEEING.containsKey(creeper.getUUID()), amount)) {
            FLEEING.remove(creeper.getUUID());
            creeper.ignite();
        }

        // Village defence (mob attackers)
        if (source.getEntity() instanceof Monster mobAttacker
                && (victim instanceof Villager || victim instanceof IronGolem)) {
            villageAlarm(level, victim, mobAttacker, now);
        }
        if (victim instanceof Villager && source.getEntity() instanceof ServerPlayer hitter && !hitter.isCreative()) {
            for (Villager v : level.getEntitiesOfClass(Villager.class,
                    victim.getBoundingBox().inflate(16), e -> e != victim && e.isAlive())) {
                startFlee(v, now, 160, 1.2, hitter);
            }
        }

        Player attacker = source.getEntity() instanceof Player entityPlayer ? entityPlayer
                : source.getDirectEntity() instanceof Player directPlayer ? directPlayer : null;
        if (!(attacker instanceof ServerPlayer player)) return;

        if (level.dimension() == Level.NETHER
                && victim instanceof AbstractPiglin
                && !player.isCreative() && !player.isSpectator()) {
            provokePiglins(level, victim, now);
        }

        if (victim instanceof IronGolem golem && !player.isCreative() && !player.isSpectator()) {
            alertGolemForVillage(golem, player);
        }

        if (PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())
                && victim instanceof Monster monster) {
            Flee flee = FLEEING.get(monster.getUUID());
            if (flee != null && (flee.avoidHighArmor || flee.recoverUntilThreshold)) {
                flee.from = player.position();
                flee.until = now + HOSTILE_FLEE_TICKS;
                flee.threatPlayer = player.getUUID();
                flee.speed = Math.max(flee.speed, 1.3);
                monster.setTarget(null);
            }
        }

        if (PANIC_TYPES.contains(victim.getType()) && victim instanceof Animal animal
                && !player.isCreative() && !player.isSpectator()) {
            panicHerd(level, animal, player, now);
        }

        if (!player.isCreative() && !player.isSpectator()
                && victim instanceof Cow cow && cow.getHealth() > cow.getMaxHealth() * 0.15f
                && !ANGRY_COWS.containsKey(cow.getUUID())) {
            ANGRY_COWS.put(cow.getUUID(), createAnimalAnger(level, player, now));
        }
        if (!player.isCreative() && !player.isSpectator()
                && victim instanceof Horse horse && horse.getHealth() > horse.getMaxHealth() * 0.15f
                && !ANGRY_HORSES.containsKey(horse.getUUID())) {
            ANGRY_HORSES.put(horse.getUUID(), createAnimalAnger(level, player, now));
        }

        if (!player.isCreative() && !player.isSpectator()) packAlert(level, victim, player);
    }

    /** Gold protection only holds until the player actually attacks a piglin; then the nearby pack may retaliate. */
    private static void provokePiglins(ServerLevel level, LivingEntity victim, long now) {
        long until = now + PIGLIN_PROVOKED_TICKS;
        victim.getPersistentData().putLong(PIGLIN_PROVOKED_TAG, until);
        for (Mob other : level.getEntitiesOfClass(Mob.class, victim.getBoundingBox().inflate(16),
                mob -> mob.isAlive() && mob instanceof AbstractPiglin)) {
            other.getPersistentData().putLong(PIGLIN_PROVOKED_TAG, until);
        }
    }

    private static boolean isPiglinProvoked(Mob mob) {
        return mob.getPersistentData().getLong(PIGLIN_PROVOKED_TAG) > mob.level().getGameTime();
    }

    private static void panicHerd(ServerLevel level, Animal victim, ServerPlayer player, long now) {
        List<Animal> herd = level.getEntitiesOfClass(Animal.class,
                victim.getBoundingBox().inflate(HERD_RADIUS),
                a -> a.isAlive() && PANIC_TYPES.contains(a.getType()));
        for (Animal a : herd) {
            if (a == victim && a instanceof Cow cow && cow.getHealth() > cow.getMaxHealth() * 0.15f) {
                ANGRY_COWS.putIfAbsent(cow.getUUID(), createAnimalAnger(level, player, now));
                continue; // the attacked cow stands its ground
            }
            if (a == victim && a instanceof AbstractHorse horse && horse.getHealth() > horse.getMaxHealth() * 0.15f) {
                ANGRY_HORSES.putIfAbsent(horse.getUUID(), createAnimalAnger(level, player, now));
                continue;
            }
            startFlee(a, now, HERD_FLEE_TICKS, 1.4, player);
        }
    }

    private static Angry createAnimalAnger(ServerLevel level, Player player, long now) {
        Angry anger = new Angry();
        anger.dimension = level.dimension();
        anger.player = player.getUUID();
        anger.until = now + COW_ANGER_TICKS;
        anger.readyAt = now + ANIMAL_ATTACK_WINDUP;
        anger.nextPathUpdate = now;
        return anger;
    }

    private static void packAlert(ServerLevel level, LivingEntity victim, ServerPlayer player) {
        if (!PACK_TYPES.contains(victim.getType())) return;
        for (Mob m : level.getEntitiesOfClass(Mob.class, victim.getBoundingBox().inflate(PACK_RADIUS),
                o -> o != victim && o.getType() == victim.getType() && o.isAlive())) {
            if (FLEEING.containsKey(m.getUUID())) continue;
            if (m instanceof Hoglin || m.getType() == EntityType.ZOGLIN) {
                m.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, player, 300L);
            } else if (m.getTarget() == null) {
                m.setTarget(player);
            }
        }
    }

    // Village retaliation uses ordinary golem pursuit and its vanilla melee goal.
    static void alertGolemForVillage(IronGolem golem, ServerPlayer player) {
        golem.setTarget(player);
        golem.getNavigation().moveTo(player, 1.0);
    }

    // ---- Village defence: golems rally to a hurt villager/golem, villagers spread panic ----
    private static void villageAlarm(ServerLevel level, LivingEntity victim, Monster attacker, long now) {
        for (IronGolem g : level.getEntitiesOfClass(IronGolem.class,
                victim.getBoundingBox().inflate(28), e -> e.isAlive() && e != victim)) {
            if (g.getTarget() == null) g.setTarget(attacker);
        }
        for (Villager v : level.getEntitiesOfClass(Villager.class,
                victim.getBoundingBox().inflate(16), e -> e != victim && e.isAlive())) {
            startFlee(v, now, 160, 1.2, attacker);
        }
    }

    // ---- Primed explosives make nearby mobs back off, regardless of player gamemode ----
    private static void explosivePanic(ServerLevel level, long now) {
        Set<UUID> handledExplosives = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            AABB nearby = player.getBoundingBox().inflate(32);
            for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, nearby,
                    entity -> entity.isAlive() && entity.getSwellDir() > 0)) {
                if (handledExplosives.add(creeper.getUUID())) panicNearbyMobs(level, creeper, now);
            }
            for (PrimedTnt tnt : level.getEntitiesOfClass(PrimedTnt.class, nearby, Entity::isAlive)) {
                if (handledExplosives.add(tnt.getUUID())) panicNearbyMobs(level, tnt, now);
            }
        }
    }

    private static void panicNearbyMobs(ServerLevel level, Entity explosive, long now) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, explosive.getBoundingBox().inflate(12.0),
                candidate -> candidate.isAlive() && candidate != explosive
                        && !isImmuneToPrimedCreeperPanic(candidate))) {
            if (CreeperPanicPolicy.shouldUseVillagerBrain(
                    mob instanceof Villager, explosive instanceof LivingEntity)
                    && explosive instanceof LivingEntity living) {
                startFlee(mob, now, 80, 1.5,
                        living);
                addFleeRegeneration(mob);
            } else if (mob instanceof PathfinderMob pathfinder) {
                if (FLEEING.containsKey(mob.getUUID())) continue;
                startFlee(pathfinder, now, 80, 1.5, explosive);
                Flee flee = FLEEING.get(mob.getUUID());
                if (flee != null) {
                    flee.explosivePanic = true;
                    flee.threat = explosive.getUUID();
                    flee.from = explosive.position();
                    flee.until = now + 80;
                }
            } else {
                Vec3 away = mob.position().subtract(explosive.position());
                away = new Vec3(away.x, 0.0, away.z);
                if (away.lengthSqr() < 0.0001) away = new Vec3(1.0, 0.0, 0.0);
                Vec3 velocity = mob.getDeltaMovement();
                Vec3 escape = away.normalize().scale(0.35);
                mob.setDeltaMovement(escape.x, velocity.y, escape.z);
                mob.hasImpulse = true;
                addFleeRegeneration(mob);
            }
        }
    }

    private static boolean explosiveStillThreatens(Entity explosive, Mob mob) {
        if (explosive == null || !explosive.isAlive()
                || mob.distanceToSqr(explosive) > 12.0 * 12.0) return false;
        return explosive instanceof PrimedTnt
                || explosive instanceof Creeper creeper && creeper.getSwellDir() > 0;
    }

    private static void restoreFleeTarget(PathfinderMob mob, Flee flee, ServerLevel level) {
        Entity previous = flee.previousTarget == null ? null : level.getEntity(flee.previousTarget);
        if (previous instanceof LivingEntity living && living.isAlive() && living != mob) {
            mob.setTarget(living);
            return;
        }
        Player threatPlayer = flee.threatPlayer == null ? null : level.getPlayerByUUID(flee.threatPlayer);
        if (threatPlayer != null && threatPlayer.isAlive()
                && PlayerTargetPolicy.canBeTargeted(threatPlayer.isCreative(), threatPlayer.isSpectator())) {
            mob.setTarget(threatPlayer);
        }
    }

    private static void addFleeRegeneration(Mob mob) {
        MobEffectInstance current = mob.getEffect(MobEffects.REGENERATION);
        if (current == null || current.getDuration() < 40 || current.getAmplifier() != 0) {
            mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
        }
    }

    private static boolean isImmuneToPrimedCreeperPanic(Mob mob) {
        return !CreeperPanicPolicy.shouldFlee(mob instanceof Warden,
                mob instanceof WitherBoss || mob instanceof EnderDragon,
                mob instanceof Guardian);
    }

    // =====================================================================
    // Fleeing helpers
    // =====================================================================
    static void startFlee(Mob mob, long now, int ticks, double speed, Entity threat) {
        if (mob instanceof Villager && threat instanceof LivingEntity livingThreat) {
            // Villagers are brain-driven: feed their native panic memories.
            var b = mob.getBrain();
            b.setMemoryWithExpiry(MemoryModuleType.HURT_BY_ENTITY, livingThreat, (long) ticks);
            b.setMemoryWithExpiry(MemoryModuleType.NEAREST_HOSTILE, livingThreat, (long) ticks);
            return;
        }
        if (mob instanceof Piglin || mob instanceof Hoglin) {
            var brain = mob.getBrain();
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            Player near = mob.level().getNearestPlayer(mob, 32);
            if (near != null) brain.setMemoryWithExpiry(MemoryModuleType.AVOID_TARGET, near, (long) ticks);
        }
        if (!(mob instanceof PathfinderMob)) return;
        UUID previousTarget = mob.getTarget() != null && mob.getTarget().isAlive()
                ? mob.getTarget().getUUID() : null;
        mob.setTarget(null);
        Flee f = new Flee();
        f.previousTarget = previousTarget;
        f.dim = mob.level().dimension();
        f.until = now + ticks;
        f.speed = speed;
        f.from = threat != null ? threat.position() : null;
        f.threat = threat != null ? threat.getUUID() : null;
        f.lastPosition = mob.position();
        f.lastProgressTick = now;
        f.nextRepath = now;
        FLEEING.put(mob.getUUID(), f);
    }

    private static boolean canLoseMorale(Monster h) {
        return h.isAlive() && !h.isPassenger()
                && !(h instanceof WitherBoss) && !(h instanceof Warden)
                && !(h instanceof Guardian) && !(h instanceof EnderMan)
                && !(h instanceof Vex) && !(h instanceof AbstractPiglin)
                && !(h instanceof ZombifiedPiglin)
                && !(h instanceof Raider r && r.hasActiveRaid());
    }

    private static float fleeThreshold(Monster h) {
        return Math.max(HOSTILE_FLEE_HP, h.getMaxHealth() * 0.15f);
    }

    private static float recoveryThreshold(Monster h) {
        return h.getMaxHealth();
    }

    // =====================================================================
    // Per-level tick
    // =====================================================================
    @SubscribeEvent
    public static void onLevelTickPre(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) updateZombieCrawling(level);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        updateEndermanCrouching(level);
        if (isEnd(level)) return;
        long now = level.getGameTime();
        applyPendingShieldDisables(level, now);
        updateGolemPathRecovery(level, now);
        runTargetJumps(level);
        runExtendedMeleeAttacks(level, now);
        runZombieActions(level, now);
        runBlazeRetreat(level, now);
        runSkeletonRetreat(level);
        updateZombieShieldTargets(level, now);
        SHIELD_BLOCKED_HITS.entrySet().removeIf(entry ->
                entry.getValue().dimension().equals(level.dimension()) && entry.getValue().tick() < now);
        runFleeing(level, now);
        runSoulTerrainRecovery(level, now);
        if (now % 5 != 0) return;

        runAngryCows(level, now);
        runAngryHorses(level, now);
        runDynamicMobs(level, now);
        TheftConsequences.tick(level);

        if (now % PIGLIN_DETECTION_CHECK_TICKS == 0) {
            explosivePanic(level, now);
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator()) moraleCheck(level, player, now);
                if (!PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) continue;
                enforcePiglinDetectionRadius(level, player);
            }
        }
        if (now % 20 == 0) {
            for (ServerPlayer player : level.players()) witchSupport(level, player, now);
        }
        if (now % 6000 == 0) { // housekeeping
            long cutoff = now - 6000;
            HOSTILE_CD.entrySet().removeIf(entry -> entry.getValue().dimension().equals(level.dimension())
                    && entry.getValue().tick() < cutoff);
            WITCH_CD.entrySet().removeIf(entry -> entry.getValue().dimension().equals(level.dimension())
                    && entry.getValue().tick() < cutoff);
            SPIDER_WEB_CD.entrySet().removeIf(entry -> entry.getValue().dimension().equals(level.dimension())
                    && entry.getValue().tick() < cutoff);
            PLAYER_WEB_CD.entrySet().removeIf(entry -> entry.getValue().dimension().equals(level.dimension())
                    && entry.getValue().tick() < cutoff);
            GOLEM_RECOVERY.entrySet().removeIf(entry -> entry.getValue().dimension.equals(level.dimension())
                    && level.getEntity(entry.getKey()) == null);
            TOOL_DIG_PROGRESS.values().removeIf(progress -> progress.dimension.equals(level.dimension())
                    && now - progress.lastTick > 20);
            REACH_CACHE.values().removeIf(check -> check.dimension().equals(level.dimension())
                    && now - check.tick() > 200);
        }
    }

    private static void applyPendingShieldDisables(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, PendingShieldDisable>> it = PENDING_SHIELD_DISABLES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PendingShieldDisable> entry = it.next();
            PendingShieldDisable pending = entry.getValue();
            if (!pending.dimension().equals(level.dimension()) || now < pending.tick()) continue;
            if (level.getEntity(entry.getKey()) instanceof Zombie zombie) {
                zombie.stopUsingItem();
                zombie.getPersistentData().putLong("rm_shield_disabled_until",
                        now + ShieldPolicy.DISABLE_DURATION_TICKS);
                if (zombie.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)) {
                    level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(),
                            SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 0.8f,
                            0.8f + level.random.nextFloat() * 0.4f);
                }
            }
            it.remove();
        }
    }

    private static void runFleeing(ServerLevel level, long now) {
        if (FLEEING.isEmpty()) return;
        boolean thinking = now % 5 == 0;
        Iterator<Map.Entry<UUID, Flee>> it = FLEEING.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Flee f = e.getValue();
            if (f.dim != level.dimension()) continue;
            if (!(level.getEntity(e.getKey()) instanceof PathfinderMob mob) || !mob.isAlive()) {
                it.remove();
                continue;
            }
            if (mob.getVehicle() instanceof Boat) {
                clearFleeBrainTarget(mob);
                it.remove();
                startCooldown(HOSTILE_CD, mob.getUUID(), level.dimension(), now);
                Player threat = f.threatPlayer == null ? null : level.getPlayerByUUID(f.threatPlayer);
                if (threat != null && threat.isAlive()) mob.setTarget(threat);
                continue;
            }
            addFleeRegeneration(mob);
            if (f.explosivePanic) {
                Entity explosive = f.threat == null ? null : level.getEntity(f.threat);
                if (!explosiveStillThreatens(explosive, mob)) {
                    clearFleeBrainTarget(mob);
                    it.remove();
                    restoreFleeTarget(mob, f, level);
                    continue;
                }
                f.until = now + 80;
            }
            if (f.threatPlayer != null) {
                Player threatPlayer = level.getPlayerByUUID(f.threatPlayer);
                if (threatPlayer == null || !threatPlayer.isAlive()
                        || !PlayerTargetPolicy.canBeTargeted(
                                threatPlayer.isCreative(), threatPlayer.isSpectator())
                        || mob.distanceToSqr(threatPlayer)
                                > MORALE_THREAT_RANGE * MORALE_THREAT_RANGE) {
                    clearFleeBrainTarget(mob);
                    it.remove();
                    continue;
                }
            }
            if (f.threat != null && level.getEntity(f.threat) instanceof Player threatPlayer
                    && (!threatPlayer.isAlive() || !PlayerTargetPolicy.canBeTargeted(
                            threatPlayer.isCreative(), threatPlayer.isSpectator()))) {
                clearFleeBrainTarget(mob);
                it.remove();
                continue;
            }
            if (thinking && mob instanceof Monster monster) {
                if (!isAlone(level, monster) && f.avoidHighArmor && !f.recoverUntilThreshold) {
                    clearFleeBrainTarget(mob);
                    it.remove();
                    HOSTILE_CD.remove(monster.getUUID());
                    Player threat = f.threatPlayer == null ? null : level.getPlayerByUUID(f.threatPlayer);
                    if (threat != null && threat.isAlive()) monster.setTarget(threat);
                    continue;
                }
                if (f.avoidHighArmor) {
                    Player threat = f.threatPlayer == null ? null : level.getPlayerByUUID(f.threatPlayer);
                    if (threat == null || !threat.isAlive() || !wearingFullDiamondOrBetter(threat)
                            || !hasLessThanArmorFearThreshold(monster)) {
                        f.avoidHighArmor = false;
                        if (!f.recoverUntilThreshold) {
                            clearFleeBrainTarget(mob);
                            it.remove();
                            HOSTILE_CD.remove(monster.getUUID());
                            continue;
                        }
                    } else {
                        f.until = now + HOSTILE_FLEE_TICKS;
                    }
                }
                if (f.recoverUntilThreshold && monster.getHealth() >= recoveryThreshold(monster)) {
                    f.recoverUntilThreshold = false;
                    if (!f.avoidHighArmor) {
                        clearFleeBrainTarget(mob);
                        it.remove();
                        HOSTILE_CD.remove(monster.getUUID());
                        restoreFleeTarget(mob, f, level);
                        continue;
                    }
                }
            }
            if (now >= f.until) {
                if (!f.recoverUntilThreshold) {
                    clearFleeBrainTarget(mob);
                    it.remove();
                    restoreFleeTarget(mob, f, level);
                    continue;
                }
                f.until = now + HOSTILE_FLEE_TICKS;
            }

            // Vanilla target goals re-acquire the player constantly, so drop the target every tick.
            mob.setTarget(null);
            if (mob instanceof Piglin || mob instanceof Hoglin) {
                var brain = mob.getBrain();
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
                Player fleeingFrom = f.threatPlayer == null
                        ? null : level.getPlayerByUUID(f.threatPlayer);
                if (fleeingFrom != null && fleeingFrom.isAlive()) {
                    brain.setMemoryWithExpiry(MemoryModuleType.AVOID_TARGET, fleeingFrom, 20L);
                }
            }
            if (thinking) {
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(),
                        mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(),
                        1, 0.12, 0.16, 0.12, 0);
                level.sendParticles(ModParticles.SWEAT.get(), mob.getX(),
                        mob.getY() + mob.getBbHeight(), mob.getZ(),
                        1, 0.08, 0.04, 0.08, 0.01);
            }
            if (mob instanceof Monster monster) {
                shakeWhileFleeing(monster, now);
                if (thinking) {
                    int summons = f.summons;
                    maybeCallReinforcements(level, monster, f, now);
                    if (f.summons > summons) {
                        clearFleeBrainTarget(mob);
                        it.remove();
                        Player threat = f.threatPlayer == null ? null : level.getPlayerByUUID(f.threatPlayer);
                        if (threat != null && threat.isAlive()) monster.setTarget(threat);
                        continue;
                    }
                }
            }

            // Keep a valid retreat route instead of replacing it with a new random
            // destination every half-second. Repath only when the route ends or the
            // mob has genuinely stopped making progress, with a short retry cooldown.
            if (FleeingPolicy.hasMadeProgress(
                    mob.getX() - f.lastPosition.x, mob.getY() - f.lastPosition.y,
                    mob.getZ() - f.lastPosition.z)) {
                f.lastPosition = mob.position();
                f.lastProgressTick = now;
            }
            boolean retreatStalled = FleeingPolicy.isStalled(now, f.lastProgressTick);
            if (!f.routeInitialized || FleeingPolicy.shouldRepath(mob.getNavigation().isDone(), retreatStalled,
                    now, f.nextRepath)) {
                repathFlee(level, mob, f, now);
                f.routeInitialized = true;
                f.lastRepath = now;
                f.nextRepath = FleeingPolicy.nextRepathTick(now);
                f.lastPosition = mob.position();
                f.lastProgressTick = now;
            }
            // Regeneration I above handles recovery; no separate direct-health tick.
        }
    }

    private static void clearFleeBrainTarget(PathfinderMob mob) {
        if (mob instanceof Piglin || mob instanceof Hoglin) {
            mob.getBrain().eraseMemory(MemoryModuleType.AVOID_TARGET);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    private static void shakeWhileFleeing(Monster monster, long now) {
        float shake = (float) Math.sin((now + monster.getId()) * 1.7) * 6.0f;
        float facing = monster.getYRot();
        monster.setYBodyRot(facing + shake);
        monster.setYHeadRot(facing - shake);
    }

    private static Vec3 fleeOrigin(ServerLevel level, PathfinderMob mob, Flee f) {
        if (f.threat != null && level.getEntity(f.threat) instanceof LivingEntity threat && threat.isAlive()) {
            return threat.position();
        }
        if (f.threatPlayer != null) {
            Player player = level.getPlayerByUUID(f.threatPlayer);
            if (player != null && player.isAlive()) return player.position();
        }
        if (f.from != null) return f.from;
        Player near = level.getNearestPlayer(mob, 32);
        return near != null ? near.position() : mob.position().add(mob.getLookAngle());
    }

    private static void repathFlee(ServerLevel level, PathfinderMob mob, Flee f, long now) {
        Vec3 from = fleeOrigin(level, mob, f);
        if (mob instanceof AbstractSkeleton skeleton && skeleton.getHealth() < skeleton.getMaxHealth()) {
            SoulTerrainSeek seek = soulTerrainSeek(level, skeleton.getUUID());
            if (seek.target == null && now >= seek.nextSearch) {
                seek.target = findSoulTerrain(level, skeleton);
                seek.nextSearch = now + 100;
            }
            BlockPos soul = seek.target;
            if (soul != null && isSoulTerrain(level.getBlockState(soul))) {
                BlockPos feet = soul.above();
                double currentThreatDistance = mob.position().distanceToSqr(from);
                double destinationThreatDistance = Vec3.atBottomCenterOf(feet).distanceToSqr(from);
                if (destinationThreatDistance > currentThreatDistance + 4.0) {
                    Path soulPath = mob.getNavigation().createPath(feet, 0);
                    if (soulPath != null && soulPath.canReach()
                            && mob.getNavigation().moveTo(soulPath, f.speed)) return;
                }
            }
        }
        // Random-away positions can occasionally be unreachable. Try several
        // independent candidates before falling back to a direct escape vector.
        for (int attempt = 0; attempt < 4; attempt++) {
            Vec3 dest = LandRandomPos.getPosAway(mob, 16, 7, from);
            if (dest != null && mob.getNavigation().moveTo(dest.x, dest.y, dest.z, f.speed)) {
                return;
            }
        }
        Vec3 away = new Vec3(mob.getX() - from.x, 0, mob.getZ() - from.z);
        if (away.lengthSqr() < 0.01) {
            double angle = mob.getRandom().nextDouble() * (Math.PI * 2.0);
            away = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        }
        away = away.normalize();
        Vec3[] fallbacks = {
                away,
                new Vec3(-away.z, 0, away.x),
                new Vec3(away.z, 0, -away.x)
        };
        for (Vec3 direction : fallbacks) {
            Vec3 dest = mob.position().add(direction.scale(12));
            if (mob.getNavigation().moveTo(dest.x, dest.y, dest.z, f.speed)) return;
        }
        // Leave the mob's current controller alone if no valid path can be built;
        // the stalled-route watchdog will try again after its retry interval.
    }

    private static void runAngryCows(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, Angry>> it = ANGRY_COWS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Angry a = e.getValue();
            if (!a.dimension.equals(level.dimension())) {
                if (level.getEntity(e.getKey()) instanceof Cow) it.remove();
                continue;
            }
            if (!(level.getEntity(e.getKey()) instanceof Cow cow)) {
                it.remove();
                continue;
            }
            Player p = level.getPlayerByUUID(a.player);
            if (!cow.isAlive() || p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || now >= a.until) {
                it.remove();
                continue;
            }
            if (cow.getHealth() <= cow.getMaxHealth() * 0.15f) {
                it.remove();
                startFlee(cow, now, HERD_FLEE_TICKS, 1.4, p);
                continue;
            }
            if (now >= a.nextPathUpdate) {
                cow.getNavigation().moveTo(p, 1.2);
                a.nextPathUpdate = now + ANIMAL_PATH_UPDATE_TICKS;
            }
            cow.getLookControl().setLookAt(p, 30f, 30f);
            if (AnimalRetaliationPolicy.canStrike(now, a.readyAt, cow.hasLineOfSight(p),
                    cow.distanceToSqr(p), ANIMAL_ATTACK_RANGE_SQR)) {
                cow.swing(InteractionHand.MAIN_HAND);
                if (p.hurt(level.damageSources().mobAttack(cow), COW_HIT_DAMAGE)) {
                    p.knockback(0.22, cow.getX() - p.getX(), cow.getZ() - p.getZ());
                    p.hurtMarked = true;
                }
                it.remove();
                startFlee(cow, now, HERD_FLEE_TICKS, 1.4, p);
                continue;
            }
        }
    }

    private static void runAngryHorses(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, Angry>> it = ANGRY_HORSES.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Angry a = e.getValue();
            if (!a.dimension.equals(level.dimension())) {
                if (level.getEntity(e.getKey()) instanceof AbstractHorse) it.remove();
                continue;
            }
            if (!(level.getEntity(e.getKey()) instanceof AbstractHorse horse) || !horse.isAlive()) {
                it.remove();
                continue;
            }
            Player p = level.getPlayerByUUID(a.player);
            if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || now >= a.until) {
                it.remove();
                continue;
            }
            if (horse.getHealth() <= horse.getMaxHealth() * 0.15f) {
                it.remove();
                startFlee(horse, now, HERD_FLEE_TICKS, 1.4, p);
                continue;
            }
            if (now >= a.nextPathUpdate) {
                horse.getNavigation().moveTo(p, 1.15);
                a.nextPathUpdate = now + ANIMAL_PATH_UPDATE_TICKS;
            }
            horse.getLookControl().setLookAt(p, 30f, 30f);
            if (AnimalRetaliationPolicy.canStrike(now, a.readyAt, horse.hasLineOfSight(p),
                    horse.distanceToSqr(p), ANIMAL_ATTACK_RANGE_SQR)) {
                horse.swing(InteractionHand.MAIN_HAND);
                if (p.hurt(level.damageSources().mobAttack(horse), COW_HIT_DAMAGE)) {
                    p.knockback(0.22, horse.getX() - p.getX(), horse.getZ() - p.getZ());
                    p.hurtMarked = true;
                }
                it.remove();
                startFlee(horse, now, HERD_FLEE_TICKS, 1.4, p);
            }
        }
    }

    private static void runDynamicMobs(ServerLevel level, long now) {
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) continue;

            for (Spider spider : level.getEntitiesOfClass(Spider.class,
                    player.getBoundingBox().inflate(8), s -> s.isAlive())) {
                if (spider.getTarget() == player
                    && SpiderWebPolicy.isInRange(spider.distanceToSqr(player))
                        && spider.hasLineOfSight(player)
                    && !isCooldownActive(SPIDER_WEB_CD, spider.getUUID(), level.dimension(), now, SPIDER_WEB_COOLDOWN)
                        && !isCooldownActive(PLAYER_WEB_CD, player.getUUID(), level.dimension(), now, PLAYER_WEB_COOLDOWN)
                        && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                    startCooldown(SPIDER_WEB_CD, spider.getUUID(), level.dimension(), now);
                    startCooldown(PLAYER_WEB_CD, player.getUUID(), level.dimension(), now);
                    placeCobweb(level, player);
                }
            }

            if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                for (Creeper creeper : level.getEntitiesOfClass(Creeper.class,
                        player.getBoundingBox().inflate(20), c -> c.isAlive())) {
                    if (creeper.distanceToSqr(player) > 20.0 * 20.0) continue;
                    if (creeper.getTarget() != player
                            && level.getNearestPlayer(creeper, 20.0) != player) continue;
                    if (!cannotReachCached(creeper, player, now)) continue;
                    tryCreeperSuicideBreach(level, creeper, player);
                }
            }

        }
    }

    // When the player is unreachable, retreat to a validated position and hold there.
    // Pursuit resumes only after a melee-range path is confirmed, the player disengages,
    // or village retaliation takes priority.
    private static void updateGolemPathRecovery(ServerLevel level, long now) {
        // Existing standoffs are serviced every tick so the hold stays solid. Only the golems
        // in the map are touched; there is no per-tick scan of every entity in the level.
        Iterator<Map.Entry<UUID, GolemRecovery>> standoffs = GOLEM_RECOVERY.entrySet().iterator();
        while (standoffs.hasNext()) {
            Map.Entry<UUID, GolemRecovery> entry = standoffs.next();
            GolemRecovery state = entry.getValue();
            if (!state.dimension.equals(level.dimension())) continue;
            if (!(level.getEntity(entry.getKey()) instanceof IronGolem golem) || !golem.isAlive()) {
                standoffs.remove();
                continue;
            }
            if (!(level.getPlayerByUUID(state.target) instanceof ServerPlayer player) || !player.isAlive()
                    || !PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())
                    || TheftConsequences.isVillageRetaliationTarget(golem, player)
                    || GolemStandoffPolicy.shouldResumePursuitAfterDisengaging(golem.distanceToSqr(player))) {
                standoffs.remove();
                continue;
            }

            // Keep vanilla target goals from reacquiring this player and replacing our
            // retreat or hold navigation between level ticks.
            if (golem.getTarget() != null) golem.setTarget(null);

            if (!state.holding) {
                if (state.retreatPositionInitialized) {
                    if (golem.position().distanceToSqr(state.retreatPosition)
                            <= GolemAntiCheesePolicy.ARRIVAL_DISTANCE_SQUARED) {
                        state.holding = true;
                    } else if (golem.getNavigation().isDone()) {
                        state.retreatPositionInitialized = false;
                        state.nextMoveCommand = now + GolemAntiCheesePolicy.MOVE_RETRY_TICKS;
                    }
                }

                if (!state.holding && !state.retreatPositionInitialized
                        && now >= state.nextMoveCommand) {
                    GolemRetreat retreat = findGolemRetreatPosition(golem, player);
                    if (retreat != null && golem.getNavigation().moveTo(retreat.path(), 1.0)) {
                        state.retreatPosition = retreat.position();
                        state.retreatPositionInitialized = true;
                    } else {
                        state.nextMoveCommand = now + GolemAntiCheesePolicy.MOVE_RETRY_TICKS;
                    }
                }

                if (!state.holding) {
                    if (!state.retreatPositionInitialized) stopGolemAtPosition(golem);
                    continue;
                }
            }

            if (state.holding) {
                if (now >= state.nextReachCheck) {
                    Path approach = findGolemAttackPath(golem, player);
                    state.nextReachCheck = now + GolemAntiCheesePolicy.REACHABILITY_CHECK_TICKS;
                    if (approach != null) {
                        state.consecutiveReachableChecks++;
                        if (state.consecutiveReachableChecks
                                >= GolemAntiCheesePolicy.REQUIRED_REACHABLE_CHECKS) {
                            standoffs.remove();
                            golem.setTarget(player);
                            continue;
                        }
                    } else {
                        state.consecutiveReachableChecks = 0;
                    }
                }
                stopGolemAtPosition(golem);
            }
        }

        // Looking for new standoffs needs a path query per golem, so do it a few times a second
        // and only around players. Hostile-village retaliation keeps its target instead.
        if (now % 5 != 0) return;
        for (ServerPlayer player : level.players()) {
            if (!PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) continue;
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class,
                    player.getBoundingBox().inflate(48.0),
                    candidate -> candidate.isAlive() && candidate.getTarget() == player
                            && !GOLEM_RECOVERY.containsKey(candidate.getUUID()))) {
                if (!GolemStandoffPolicy.shouldConsiderStandoff(
                        TheftConsequences.isVillageRetaliationTarget(golem, player))) continue;
                if (findGolemAttackPath(golem, player) != null) continue;
                GolemRecovery state = new GolemRecovery();
                state.dimension = level.dimension();
                state.target = player.getUUID();
                state.nextReachCheck = now;
                state.nextMoveCommand = now;
                GOLEM_RECOVERY.put(golem.getUUID(), state);
            }
        }
    }

    private static Path findGolemAttackPath(IronGolem golem, ServerPlayer player) {
        Path path = golem.getNavigation().createPath(player, 0);
        Node endpoint = path == null ? null : path.getEndNode();
        if (path == null || !path.canReach() || endpoint == null
                || GolemStandoffPolicy.pathEndpointOutsideGolemMeleeRange(
                        new Vec3(endpoint.x + 0.5, endpoint.y, endpoint.z + 0.5)
                                .distanceToSqr(player.position()),
                        golem.getBbWidth(), player.getBbWidth())) {
            return null;
        }
        return path;
    }

    private static void stopGolemAtPosition(IronGolem golem) {
        golem.getNavigation().stop();
        Vec3 velocity = golem.getDeltaMovement();
        if (Math.abs(velocity.x) > 1.0E-4 || Math.abs(velocity.z) > 1.0E-4) {
            golem.setDeltaMovement(0.0, velocity.y, 0.0);
        }
    }

    private static GolemRetreat findGolemRetreatPosition(IronGolem golem, ServerPlayer player) {
        Vec3 away = golem.position().subtract(player.position());
        away = new Vec3(away.x, 0.0, away.z);
        if (away.lengthSqr() < 0.01) away = new Vec3(1.0, 0.0, 0.0);
        away = away.normalize();
        double[] angles = {0.0, -30.0, 30.0, -60.0, 60.0, -90.0, 90.0, 180.0};
        for (double degrees : angles) {
            double radians = Math.toRadians(degrees);
            double dx = away.x * Math.cos(radians) - away.z * Math.sin(radians);
            double dz = away.x * Math.sin(radians) + away.z * Math.cos(radians);
            Vec3 candidate = golem.position().add(
                    dx * GolemAntiCheesePolicy.RETREAT_DISTANCE, 0.0,
                    dz * GolemAntiCheesePolicy.RETREAT_DISTANCE);
            if (candidate.distanceToSqr(player.position()) <= golem.distanceToSqr(player) + 4.0) continue;
            Path path = golem.getNavigation().createPath(BlockPos.containing(candidate), 0);
            Node endpoint = path == null ? null : path.getEndNode();
            if (path == null || !path.canReach() || endpoint == null) continue;
            Vec3 position = new Vec3(endpoint.x + 0.5, endpoint.y, endpoint.z + 0.5);
            AABB retreatBounds = golem.getBoundingBox().move(position.subtract(golem.position()));
            if (position.distanceToSqr(player.position()) <= golem.distanceToSqr(player) + 4.0
                    || !GolemStandoffPolicy.isSafeRetreatPosition(
                            retreatBounds.distanceToSqr(player.getEyePosition()))) continue;
            return new GolemRetreat(path, position);
        }
        return null;
    }

    private static void runSoulTerrainRecovery(ServerLevel level, long now) {
        if (now % 10 != 0) return;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof AbstractSkeleton skeleton) || !skeleton.isAlive()) continue;
            UUID id = skeleton.getUUID();
            if (skeleton.getHealth() >= skeleton.getMaxHealth()) {
                SoulTerrainSeek finished = SOUL_TERRAIN_SEEKS.remove(id);
                if (finished != null && finished.navigating) skeleton.getNavigation().stop();
                continue;
            }
            SoulTerrainSeek seek = soulTerrainSeek(level, id);
            if (isSoulTerrain(level.getBlockState(skeleton.blockPosition().below()))) {
                MobEffectInstance regen = skeleton.getEffect(MobEffects.REGENERATION);
                if (regen == null || regen.getAmplifier() < 0 || regen.getDuration() <= 30) {
                    skeleton.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, true, true));
                }
            }
            if (skeleton.getTarget() != null) {
                if (seek.navigating) skeleton.getNavigation().stop();
                seek.navigating = false;
                seek.target = null;
                seek.nextSearch = now + 40;
                continue;
            }
            if (FLEEING.containsKey(id)) {
                if (seek.target != null && !isSoulTerrain(level.getBlockState(seek.target))) {
                    seek.target = null;
                    seek.nextSearch = now + 40;
                }
                seek.navigating = false;
                continue;
            }
            if (seek.target != null) {
                if (!isSoulTerrain(level.getBlockState(seek.target))) {
                    if (seek.navigating) skeleton.getNavigation().stop();
                    seek.target = null;
                    seek.navigating = false;
                    seek.nextSearch = now + 20;
                } else if (isSoulTerrain(level.getBlockState(skeleton.blockPosition().below()))) {
                    seek.target = null;
                    seek.navigating = false;
                    seek.nextSearch = now + 100;
                } else if (skeleton.getNavigation().isDone() && now >= seek.nextSearch) {
                    seek.target = null;
                    seek.navigating = false;
                }
            }
            if (seek.target == null && now >= seek.nextSearch) {
                seek.target = findSoulTerrain(level, skeleton);
                // A failed search is the expensive, repeated case (no soul terrain nearby): back off.
                seek.nextSearch = now + (seek.target == null ? 400 : 100);
                if (seek.target == null) {
                    seek.navigating = false;
                    continue;
                }
            }
            if (seek.target != null && (!seek.navigating || skeleton.getNavigation().isDone())) {
                Path path = skeleton.getNavigation().createPath(seek.target.above(), 0);
                if (path != null && path.canReach()) {
                    skeleton.getNavigation().moveTo(path, 1.0);
                    seek.navigating = true;
                } else {
                    seek.target = null;
                    seek.navigating = false;
                    seek.nextSearch = now + 40;
                }
            }
        }
        SOUL_TERRAIN_SEEKS.entrySet().removeIf(entry ->
                entry.getValue().dimension.equals(level.dimension())
                        && level.getEntity(entry.getKey()) == null);
    }

    private static boolean isSoulTerrain(BlockState state) {
        return state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL);
    }

    private static final int SOUL_SEARCH_RADIUS = 40;
    private static final int SOUL_SEARCH_HEIGHT = 12;
    private static final int SOUL_SEARCH_PATH_ATTEMPTS = 6;

    /**
     * Search loaded terrain only; never force-load chunks to find a healing destination.
     * Candidates are gathered cheaply, then only the nearest few get a pathfinding query.
     */
    private static BlockPos findSoulTerrain(ServerLevel level, AbstractSkeleton skeleton) {
        BlockPos origin = skeleton.blockPosition();
        List<BlockPos> candidates = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int radiusSquared = SOUL_SEARCH_RADIUS * SOUL_SEARCH_RADIUS;
        for (int dx = -SOUL_SEARCH_RADIUS; dx <= SOUL_SEARCH_RADIUS; dx++) {
            for (int dz = -SOUL_SEARCH_RADIUS; dz <= SOUL_SEARCH_RADIUS; dz++) {
                if (dx * dx + dz * dz > radiusSquared) continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) continue;
                for (int dy = -SOUL_SEARCH_HEIGHT; dy <= SOUL_SEARCH_HEIGHT; dy++) {
                    cursor.set(x, origin.getY() + dy, z);
                    if (!level.isInWorldBounds(cursor) || !isSoulTerrain(level.getBlockState(cursor))) continue;
                    BlockPos feet = cursor.above();
                    if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) continue;
                    candidates.add(cursor.immutable());
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(
                candidate -> skeleton.distanceToSqr(Vec3.atBottomCenterOf(candidate.above()))));
        int attempts = 0;
        for (BlockPos candidate : candidates) {
            if (attempts++ >= SOUL_SEARCH_PATH_ATTEMPTS) break;
            Path path = skeleton.getNavigation().createPath(candidate.above(), 0);
            if (path != null && path.canReach()) return candidate;
        }
        return null;
    }

    private static void runZombieActions(ServerLevel level, long now) {
        boolean mobGriefing = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) continue;
            for (Zombie zombie : level.getEntitiesOfClass(Zombie.class,
                    player.getBoundingBox().inflate(24), z -> z.isAlive() && !z.isBaby())) {
                if (zombie.getTarget() == player) {
                    SHIELD_TARGETS.put(zombie.getUUID(),
                            new ShieldTarget(level.dimension(), player.getUUID(), now));
                    runZombieShield(zombie, player, true);
                } else if (zombie.getTarget() == null) {
                    ShieldTarget lastTarget = SHIELD_TARGETS.get(zombie.getUUID());
                    if (lastTarget != null && lastTarget.dimension().equals(level.dimension())
                            && lastTarget.player().equals(player.getUUID())
                            && ShieldPolicy.shouldKeepRaised(isRaisingShield(zombie), false,
                                    FLEEING.containsKey(zombie.getUUID()), player.isAlive()
                                            && PlayerTargetPolicy.canBeTargeted(
                                                    player.isCreative(), player.isSpectator()),
                                    now - lastTarget.lastTargetedTick())) {
                        runZombieShield(zombie, player, false);
                    } else if (lastTarget == null) {
                        lowerZombieShield(zombie);
                    }
                }
                // Another player's zombie: that player's pass owns its dig/build state.
                if (zombie.getTarget() instanceof Player otherTarget && otherTarget != player) continue;
                CompoundTag data = zombie.getPersistentData();
                boolean targetedNow = zombie.getTarget() == player;
                if (ShovelBuildPolicy.shouldYieldToMelee(targetedNow,
                        zombie.isWithinMeleeAttackRange(player),
                        zombie.hasLineOfSight(player))) {
                    clearToolDigProgress(level, zombie);
                    clearShovelBuildState(zombie);
                    continue;
                }
                if (targetedNow) {
                    data.putUUID("rm_dig_target", player.getUUID());
                    data.putLong("rm_dig_target_until", now + DIG_TARGET_MEMORY_TICKS);
                }
                boolean remembersPlayer = zombie.getTarget() == null && data.hasUUID("rm_dig_target")
                        && data.getUUID("rm_dig_target").equals(player.getUUID())
                        && now <= data.getLong("rm_dig_target_until");
                boolean activeBuildStep = zombie.getMainHandItem().getItem() instanceof ShovelItem
                        && data.contains("rm_shovel_stair_step")
                        && data.hasUUID("rm_shovel_build_target")
                        && data.getUUID("rm_shovel_build_target").equals(player.getUUID());
                boolean pathUnreachable = cannotReachCached(zombie, player, now);
                if (!targetedNow || FLEEING.containsKey(zombie.getUUID()) || !mobGriefing
                        || !ShovelBuildPolicy.shouldContinueBuilding(activeBuildStep,
                                pathUnreachable)) {
                    clearToolDigProgress(level, zombie);
                    clearShovelBuildState(zombie);
                    continue;
                }

                ItemStack hand = zombie.getMainHandItem();
                Item heldItem = hand.getItem();
                boolean shovel = heldItem instanceof ShovelItem;
                boolean pickaxe = heldItem instanceof PickaxeItem;
                if (!shovel && !pickaxe) {
                    clearToolDigProgress(level, zombie);
                    clearShovelBuildState(zombie);
                    continue;
                }
                double maxRange = ZombieDigPolicy.TOOL_TARGET_RANGE;
                if (zombie.distanceToSqr(player) > maxRange * maxRange) {
                    clearToolDigProgress(level, zombie);
                    clearShovelBuildState(zombie);
                    continue;
                }
                if (shovel) {
                    clearToolDigProgress(level, zombie);
                    tryShovelBuild(level, zombie, player, mobGriefing, now);
                } else {
                    tryToolDig(level, zombie, player, now);
                }
            }
        }
    }

    private static void tryShovelBuild(ServerLevel level, Zombie zombie, Player player,
                                       boolean mobGriefing, long now) {
        CompoundTag data = zombie.getPersistentData();
        if (!data.getBoolean("rm_shovel_build_initialized")) {
            data.putBoolean("rm_shovel_build_initialized", true);
            data.putInt("rm_shovel_build_blocks", ShovelBuildPolicy.INITIAL_BLOCKS);
        }
        if (!data.hasUUID("rm_shovel_build_target")
                || !data.getUUID("rm_shovel_build_target").equals(player.getUUID())) {
            boolean hadWaypoint = data.contains("rm_shovel_stair_step");
            data.putUUID("rm_shovel_build_target", player.getUUID());
            clearShovelStepState(data);
            if (hadWaypoint) resumeShovelChase(zombie, player);
            return;
        }
        double dx = player.getX() - zombie.getX();
        double dz = player.getZ() - zombie.getZ();
        int heightDifference = player.blockPosition().getY() - zombie.blockPosition().getY();
        int blocks = data.getInt("rm_shovel_build_blocks");
        int buildIntervalTicks = ShovelBuildPolicy.buildIntervalTicks(
                zombie.getMainHandItem().getDestroySpeed(Blocks.DIRT.defaultBlockState()));
        double horizontalDistanceSquared = dx * dx + dz * dz;
        if (ShovelBuildPolicy.shouldBuild(true, mobGriefing, heightDifference,
                horizontalDistanceSquared, blocks)) {
            tryShovelStair(level, zombie, player, blocks, now, buildIntervalTicks);
        } else {
            boolean hadWaypoint = data.contains("rm_shovel_stair_step");
            data.remove("rm_shovel_build_next");
            clearShovelStepState(data);
            if (hadWaypoint) resumeShovelChase(zombie, player);
        }
    }

    private static void resumeShovelChase(Zombie zombie, Player player) {
        zombie.getNavigation().stop();
        if (player.isAlive() && !zombie.isWithinMeleeAttackRange(player)) {
            zombie.getNavigation().moveTo(player, 1.0);
        }
    }

    private static void clearShovelStepState(CompoundTag data) {
        data.remove("rm_shovel_stair_step");
        data.remove("rm_shovel_stair_created");
        data.remove("rm_shovel_stair_repath_next");
        data.remove("rm_shovel_stair_jump_next");
    }

    private static void clearShovelBuildState(Zombie zombie) {
        CompoundTag data = zombie.getPersistentData();
        boolean wasBuilding = data.contains("rm_shovel_build_next")
                || data.contains("rm_shovel_stair_step");
        data.remove("rm_shovel_build_next");
        clearShovelStepState(data);
        if (!wasBuilding) return;
        zombie.getNavigation().stop();
        LivingEntity target = zombie.getTarget();
        if (target != null && target.isAlive() && !zombie.isWithinMeleeAttackRange(target)) {
            zombie.getNavigation().moveTo(target, 1.0);
        }
    }

    private static void playDirtPlaceSound(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, Blocks.DIRT.defaultBlockState().getSoundType(level, pos, null).getPlaceSound(),
                SoundSource.BLOCKS, 1.0f, 0.8f);
    }

    private static BlockPos findShovelStairPlacement(ServerLevel level, Zombie zombie,
                                                     Player player, double dx, double dz) {
        BlockPos origin = zombie.blockPosition();
        if (dx * dx + dz * dz < 0.01) {
            double yaw = Math.toRadians(zombie.getYRot());
            dx = -Math.sin(yaw);
            dz = Math.cos(yaw);
        }
        final double directionX = dx;
        final double directionZ = dz;
        List<BlockPos> candidates = new ArrayList<>();
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                if (offsetX == 0 && offsetZ == 0) continue;
                if (offsetX * directionX + offsetZ * directionZ <= 0.01) continue;
                candidates.add(origin.offset(offsetX, 0, offsetZ));
            }
        }
        candidates.sort(Comparator.comparingDouble(pos -> -(
                (pos.getX() - origin.getX()) * directionX + (pos.getZ() - origin.getZ()) * directionZ)));
        for (BlockPos step : candidates) {
            BlockState stepState = level.getBlockState(step);
            if (!stepState.canBeReplaced() || level.getBlockEntity(step) != null
                    || player.getBoundingBox().intersects(new AABB(step))
                    || zombie.getBoundingBox().intersects(new AABB(step))) continue;
            boolean clear = true;
            for (int dy = 1; dy <= Math.ceil(zombie.getBbHeight()); dy++) {
                BlockPos clearance = step.above(dy);
                BlockState clearanceState = level.getBlockState(clearance);
                if ((!clearanceState.getCollisionShape(level, clearance).isEmpty()
                        && !clearanceState.canBeReplaced())
                        || level.getBlockEntity(clearance) != null) {
                    clear = false;
                    break;
                }
            }
            if (clear) return step;
        }
        return null;
    }

    private static void tryShovelStair(ServerLevel level, Zombie zombie, Player player,
                                       int blocks, long now, int buildIntervalTicks) {
        CompoundTag data = zombie.getPersistentData();
        if (data.contains("rm_shovel_stair_step")) {
            BlockPos previousStep = BlockPos.of(data.getLong("rm_shovel_stair_step"));
            boolean reachedStep = ShovelBuildPolicy.hasReachedStep(zombie.getX(), zombie.getY(),
                    zombie.getZ(), previousStep.getX(), previousStep.getY(), previousStep.getZ());
            if (!ShovelBuildPolicy.shouldHoldCurrentStep(true, reachedStep)) {
                clearShovelStepState(data);
                REACH_CACHE.remove(zombie.getUUID());
                if (!cannotReachCached(zombie, player, now)) {
                    data.remove("rm_shovel_build_next");
                    return;
                }
            } else if (now - data.getLong("rm_shovel_stair_created")
                    < ShovelBuildPolicy.STAIR_STEP_TIMEOUT_TICKS) {
                return;
            } else {
                clearShovelStepState(data);
            }
        }
        if (!zombie.onGround() || now < data.getLong("rm_shovel_build_next")) return;

        double dx = player.getX() - zombie.getX();
        double dz = player.getZ() - zombie.getZ();
        BlockPos step = findShovelStairPlacement(level, zombie, player, dx, dz);
        if (step == null) {
            // Nothing buildable for two seconds: hand movement back to vanilla.
            if (now - data.getLong("rm_shovel_build_next") > 40) data.remove("rm_shovel_build_next");
            return;
        }

        if (!level.setBlock(step, Blocks.DIRT.defaultBlockState(), 3)) return;
        playDirtPlaceSound(level, step);
        data.putLong("rm_shovel_stair_step", step.asLong());
        data.putLong("rm_shovel_stair_created", now);
        data.putLong("rm_shovel_stair_repath_next",
                now + ShovelBuildPolicy.STAIR_STEP_REPATH_TICKS);
        data.remove("rm_shovel_stair_jump_next");
        REACH_CACHE.remove(zombie.getUUID());
        data.putInt("rm_shovel_build_blocks", blocks - 1);
        data.putLong("rm_shovel_build_next", now + buildIntervalTicks);
        zombie.getNavigation().stop();
    }

    private static void runTargetJumps(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (!PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) continue;
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(4.0),
                    entity -> entity.isAlive() && entity.getTarget() == player
                            && !(entity instanceof IronGolem))) {
                int heightDifference = player.blockPosition().getY() - mob.blockPosition().getY();
                boolean blockedOrStuck = mob.horizontalCollision || mob.getNavigation().isStuck();
                double dx = player.getX() - mob.getX();
                double dz = player.getZ() - mob.getZ();
                boolean boatNearby = !level.getEntitiesOfClass(Boat.class,
                        mob.getBoundingBox().inflate(1.25), Entity::isAlive).isEmpty();
                if (MobJumpPolicy.shouldJump(
                        mob.onGround(), heightDifference, blockedOrStuck, dx * dx + dz * dz,
                        boatNearby)) {
                    mob.getJumpControl().jump();
                }
            }
        }
    }

    private static void updateEndermanCrouching(ServerLevel level) {
        Set<UUID> updated = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            AABB area = player.getBoundingBox().inflate(MORALE_THREAT_RANGE);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, area,
                    candidate -> candidate.isAlive()
                            && (candidate instanceof EnderMan || candidate instanceof WitherSkeleton)
                            && (candidate.getTarget() != null || candidate.getPose() == Pose.CROUCHING))) {
                updateCrouchingMob(mob);
                updated.add(mob.getUUID());
            }
        }
        List<UUID> tracked = CROUCHED_MOBS.entrySet().stream()
                .filter(entry -> entry.getValue().equals(level.dimension())
                        && !updated.contains(entry.getKey()))
                .map(Map.Entry::getKey).toList();
        for (UUID uuid : tracked) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof Mob mob && (mob instanceof EnderMan || mob instanceof WitherSkeleton)) {
                updateCrouchingMob(mob);
            } else {
                CROUCHED_MOBS.remove(uuid);
            }
        }
    }

    private static void updateZombieCrawling(ServerLevel level) {
        Set<UUID> updated = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            AABB area = player.getBoundingBox().inflate(MORALE_THREAT_RANGE);
            for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, area,
                    candidate -> candidate.isAlive()
                            && (candidate.getTarget() != null
                            || isOneBlockGap(candidate.level(), candidate.blockPosition())
                            || CRAWLING_ZOMBIES.containsKey(candidate.getUUID())))) {
                updateZombieCrawling(zombie);
                updated.add(zombie.getUUID());
            }
        }
        List<UUID> tracked = CRAWLING_ZOMBIES.entrySet().stream()
                .filter(entry -> entry.getValue().equals(level.dimension())
                        && !updated.contains(entry.getKey()))
                .map(Map.Entry::getKey).toList();
        for (UUID uuid : tracked) {
            if (level.getEntity(uuid) instanceof Zombie zombie && zombie.isAlive()) {
                updateZombieCrawling(zombie);
            } else {
                CRAWLING_ZOMBIES.remove(uuid);
            }
        }
    }

    private static void updateZombieCrawling(Zombie zombie) {
        UUID id = zombie.getUUID();
        boolean alreadyCrawling = CRAWLING_ZOMBIES.containsKey(id)
                || zombie.getPose() == Pose.SWIMMING;
        if (!zombie.isAlive() || zombie.isBaby() || zombie.isPassenger()) {
            if (alreadyCrawling) stopZombieCrawling(zombie);
            return;
        }
        if (zombie.isInWaterOrBubble()) {
            CRAWLING_ZOMBIES.remove(id);
            return;
        }

        if (zombie.level().getGameTime() % 5 != 0) return;
        BlockPos feet = zombie.blockPosition();
        boolean underGap = isOneBlockGap(zombie.level(), feet);
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive()) {
            if (underGap) setZombieCrawling(zombie);
            else if (alreadyCrawling) stopZombieCrawling(zombie);
            return;
        }

        if (alreadyCrawling && underGap) {
            CRAWLING_ZOMBIES.put(id, zombie.level().dimension());
            if (zombie.getNavigation().isDone() || zombie.getNavigation().isStuck()) {
                Path crawlPath = zombie.getNavigation().createPath(target, 0);
                if (crawlPath != null && crawlPath.canReach()) {
                    zombie.getNavigation().moveTo(crawlPath, 1.0);
                }
            }
            return;
        }

        if (alreadyCrawling && !underGap && zombie.isWithinMeleeAttackRange(target)) {
            stopZombieCrawling(zombie);
            return;
        }
        if (alreadyCrawling && !underGap && !zombie.getNavigation().isDone()
                && !zombie.getNavigation().isStuck()) return;

        if (alreadyCrawling) {
            zombie.setPose(Pose.STANDING);
            CRAWLING_ZOMBIES.remove(id);
            REACH_CACHE.remove(id);
        }
        Path standingPath = zombie.getNavigation().createPath(target, 0);
        boolean standingPathReachable = standingPath != null && standingPath.canReach();
        if (standingPathReachable) {
            if (alreadyCrawling) zombie.getNavigation().moveTo(standingPath, 1.0);
            return;
        }

        setZombieCrawling(zombie);
        Path crawlPath = zombie.getNavigation().createPath(target, 0);
        boolean crawlPathReachable = crawlPath != null && crawlPath.canReach();
        if (ZombieCrawlPolicy.shouldUseCrawlPath(standingPathReachable, crawlPathReachable)
                && zombie.getNavigation().moveTo(crawlPath, 1.0)) return;

        if (!underGap) stopZombieCrawling(zombie);
    }

    private static void setZombieCrawling(Zombie zombie) {
        CRAWLING_ZOMBIES.put(zombie.getUUID(), zombie.level().dimension());
        if (zombie.getPose() != Pose.SWIMMING) {
            zombie.setPose(Pose.SWIMMING);
            REACH_CACHE.remove(zombie.getUUID());
        }
    }

    private static void stopZombieCrawling(Zombie zombie) {
        CRAWLING_ZOMBIES.remove(zombie.getUUID());
        if (zombie.getPose() == Pose.SWIMMING) {
            zombie.setPose(Pose.STANDING);
            REACH_CACHE.remove(zombie.getUUID());
            zombie.getNavigation().recomputePath();
        }
    }

    private static boolean isOneBlockGap(Level level, BlockPos feet) {
        BlockPos ceiling = feet.above();
        BlockPos floor = feet.below();
        var ceilingShape = level.getBlockState(ceiling).getCollisionShape(level, ceiling);
        return isCrouchClearanceBlock(level, feet)
                && !ceilingShape.isEmpty()
                && ceilingShape.min(Direction.Axis.Y) < ZOMBIE_STANDING_HEIGHT - 1.0
                && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty();
    }

    private static void updateCrouchingMob(Mob mob) {
        BlockPos feet = mob.blockPosition();
        boolean underLowCeiling = isTwoBlockGap(mob.level(), feet);
        boolean gapAhead = false;
        LivingEntity target = mob.getTarget();
        if (target != null) {
            Direction direction = Direction.getNearest(
                    target.getX() - mob.getX(), 0, target.getZ() - mob.getZ());
            for (int distance = 1; distance <= 2 && !gapAhead; distance++) {
                gapAhead = isTwoBlockGap(mob.level(), feet.relative(direction, distance));
            }
        }

        boolean shouldCrouch = EndermanCrouchPolicy.shouldCrouch(gapAhead, underLowCeiling);
        if (shouldCrouch && mob.getPose() == Pose.STANDING) mob.setPose(Pose.CROUCHING);
        else if (!shouldCrouch && mob.getPose() == Pose.CROUCHING) mob.setPose(Pose.STANDING);

        var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (shouldCrouch && mob.getPose() == Pose.CROUCHING) {
            CROUCHED_MOBS.put(mob.getUUID(), mob.level().dimension());
            if (speed != null && speed.getModifier(CROUCH_SPEED_ID) == null) {
                speed.addTransientModifier(new AttributeModifier(
                        CROUCH_SPEED_ID, -0.30, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else {
            CROUCHED_MOBS.remove(mob.getUUID());
            if (speed != null) speed.removeModifier(CROUCH_SPEED_ID);
        }
    }

    private static boolean isTwoBlockGap(Level level, BlockPos feet) {
        BlockPos head = feet.above();
        BlockPos ceiling = head.above();
        BlockPos floor = feet.below();
        return isCrouchClearanceBlock(level, feet)
                && isCrouchClearanceBlock(level, head)
                && !level.getBlockState(ceiling).getCollisionShape(level, ceiling).isEmpty()
                && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty();
    }

    private static boolean isCrouchClearanceBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getCollisionShape(level, pos).isEmpty()) return true;
        if (state.getBlock() instanceof DoorBlock) return state.getValue(DoorBlock.OPEN);
        if (state.getBlock() instanceof FenceGateBlock) return state.getValue(FenceGateBlock.OPEN);
        if (state.getBlock() instanceof TrapDoorBlock) return state.getValue(TrapDoorBlock.OPEN);
        return false;
    }

    private static void runExtendedMeleeAttacks(ServerLevel level, long now) {
        for (ServerPlayer player : level.players()) {
            if (!PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) continue;
            AABB nearby = player.getBoundingBox().inflate(MobReachPolicy.EXTENDED_ATTACK_REACH);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, nearby,
                    entity -> entity.isAlive() && entity.getTarget() == player
                            && !(entity instanceof IronGolem)
                            && !FLEEING.containsKey(entity.getUUID()))) {
                if (!hasRunningMeleeGoal(mob)) continue;
                long nextAttackAt = mob.getPersistentData().getLong(EXTENDED_MELEE_COOLDOWN_TAG);
                double hitboxDistanceSquared = player.getBoundingBox().distanceToSqr(mob.getEyePosition());
                if (!MobReachPolicy.shouldUseExtendedReach(true,
                        mob.isWithinMeleeAttackRange(player), mob.hasLineOfSight(player),
                        hitboxDistanceSquared, now, nextAttackAt)) continue;
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(player);
                mob.getPersistentData().putLong(EXTENDED_MELEE_COOLDOWN_TAG,
                        now + MobReachPolicy.EXTENDED_ATTACK_COOLDOWN_TICKS);
            }
        }
    }

    private static boolean hasRunningMeleeGoal(Mob mob) {
        return mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof MeleeAttackGoal);
    }

    private static boolean cannotReachCached(PathfinderMob zombie, Player player, long now) {
        ReachCheck cached = REACH_CACHE.get(zombie.getUUID());
        ResourceKey<Level> dimension = zombie.level().dimension();
        if (cached != null && cached.dimension().equals(dimension)
                && now - cached.tick() < 5) return cached.unreachable();
        boolean unreachable = cannotReachTarget(zombie, player);
        REACH_CACHE.put(zombie.getUUID(), new ReachCheck(dimension, now, unreachable));
        return unreachable;
    }

    private static boolean cannotReachTarget(PathfinderMob mob, LivingEntity player) {
        Path path = mob.getNavigation().createPath(player, 0);
        return ZombieDigPolicy.shouldTreatPathAsUnreachable(
                path != null, path != null && path.canReach(),
                mob.isWithinMeleeAttackRange(player), mob.hasLineOfSight(player));
    }

    private static boolean isRaisingShield(Zombie zombie) {
        return zombie.isUsingItem() && zombie.getUsedItemHand() == InteractionHand.OFF_HAND
                && zombie.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD);
    }

    /** A zombie with no valid threat or that is fleeing must not keep its shield up. */
    private static void lowerZombieShield(Zombie zombie) {
        if (isRaisingShield(zombie)) zombie.stopUsingItem();
    }

    private static void runZombieShield(Zombie zombie, Player player, boolean targetPresent) {
        if (!zombie.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)) return;
        boolean raised = isRaisingShield(zombie);
        boolean disabled = zombie.getPersistentData().getLong("rm_shield_disabled_until")
                > zombie.level().getGameTime();
        double distance = zombie.distanceToSqr(player);
        // Require sight to raise; once raised, keep blocking through brief sight/target loss.
        boolean shouldBlock = !disabled && player.isAlive()
                && PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())
                && (raised ? distance <= 64.0
                        : targetPresent && zombie.hasLineOfSight(player) && distance <= 36.0);
        if (!shouldBlock) {
            if (raised) zombie.stopUsingItem();
            if (!targetPresent) SHIELD_TARGETS.remove(zombie.getUUID());
            return;
        }

        zombie.getLookControl().setLookAt(player, 30f, 30f);
        if (!raised) {
            if (zombie.isUsingItem()) zombie.stopUsingItem();
            zombie.startUsingItem(InteractionHand.OFF_HAND);
        }
    }

    private static void updateZombieShieldTargets(ServerLevel level, long now) {
        Iterator<Map.Entry<UUID, ShieldTarget>> it = SHIELD_TARGETS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ShieldTarget> entry = it.next();
            ShieldTarget target = entry.getValue();
            if (!target.dimension().equals(level.dimension())) continue;
            if (!(level.getEntity(entry.getKey()) instanceof Zombie zombie) || !zombie.isAlive()) {
                it.remove();
                continue;
            }
            if (zombie.getTarget() != null && !zombie.getTarget().getUUID().equals(target.player())) {
                it.remove();
                continue;
            }
            Player player = level.getPlayerByUUID(target.player());
            boolean available = player != null && player.isAlive()
                    && PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())
                    && zombie.distanceToSqr(player) <= 24.0 * 24.0;
            boolean stillTargeting = zombie.getTarget() != null
                    && zombie.getTarget().getUUID().equals(target.player());
            if (!ShieldPolicy.shouldKeepRaised(isRaisingShield(zombie), stillTargeting,
                    FLEEING.containsKey(zombie.getUUID()), available, now - target.lastTargetedTick())) {
                lowerZombieShield(zombie);
                it.remove();
            }
        }
    }

    private static void runBlazeRetreat(ServerLevel level, long now) {
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            for (Blaze blaze : level.getEntitiesOfClass(Blaze.class,
                    player.getBoundingBox().inflate(12.0),
                    entity -> entity.isAlive() && entity.getTarget() == player)) {
                LivingEntity target = blaze.getTarget();
                if (target == null || !target.isAlive()) continue;

                CompoundTag data = blaze.getPersistentData();
                double distance = Math.sqrt(blaze.distanceToSqr(target));
                boolean retreating = data.getBoolean("rm_blaze_retreating");
                if (BlazeRetreatPolicy.shouldEndRetreat(distance)) {
                    if (retreating) {
                        data.remove("rm_blaze_retreating");
                        Vec3 residual = blaze.getDeltaMovement();
                        blaze.setDeltaMovement(
                                BlazeRetreatPolicy.dampEndedRetreatVelocity(residual.x),
                                residual.y,
                                BlazeRetreatPolicy.dampEndedRetreatVelocity(residual.z));
                        blaze.hasImpulse = true;
                    }
                    continue;
                }
                if (distance >= 7.0 && !retreating) continue;
                data.putBoolean("rm_blaze_retreating", true);

                double dx = blaze.getX() - target.getX();
                double dz = blaze.getZ() - target.getZ();
                double horizontalLength = Math.sqrt(dx * dx + dz * dz);
                if (horizontalLength < 0.01) {
                    double yaw = Math.toRadians(blaze.getYRot());
                    dx = -Math.sin(yaw);
                    dz = Math.cos(yaw);
                    horizontalLength = 1.0;
                }
                dx /= horizontalLength;
                dz /= horizontalLength;

                // If the direct retreat vector is blocked, try either diagonal so the
                // Blaze does not continually push itself into a wall.
                AABB nextBox = blaze.getBoundingBox().move(dx, 0.0, dz);
                if (!level.noCollision(blaze, nextBox)) {
                    double leftX = -dz;
                    double leftZ = dx;
                    double rightX = dz;
                    double rightZ = -dx;
                    if (level.noCollision(blaze, blaze.getBoundingBox().move(leftX, 0.0, leftZ))) {
                        dx = leftX;
                        dz = leftZ;
                    } else if (level.noCollision(blaze, blaze.getBoundingBox().move(rightX, 0.0, rightZ))) {
                        dx = rightX;
                        dz = rightZ;
                    }
                }

                // Apply steering after normal AI has ticked. This avoids the Blaze's
                // attack/navigation goals overwriting a one-off retreat path request.
                double acceleration = BlazeRetreatPolicy.acceleration(distance);
                Vec3 velocity = blaze.getDeltaMovement();
                double vx = velocity.x + dx * acceleration;
                double vz = velocity.z + dz * acceleration;
                double horizontalSpeed = Math.sqrt(vx * vx + vz * vz);
                double speedLimit = BlazeRetreatPolicy.capHorizontalSpeed(horizontalSpeed);
                if (horizontalSpeed > speedLimit && horizontalSpeed > 0.0001) {
                    vx = vx / horizontalSpeed * speedLimit;
                    vz = vz / horizontalSpeed * speedLimit;
                }
                double vy = velocity.y;
                if (blaze.getY() < target.getY() + 2.5) {
                    vy = BlazeRetreatPolicy.ascentVelocity(vy);
                } else if (blaze.getY() > target.getY() + 5.5) {
                    vy = BlazeRetreatPolicy.descentVelocity(vy);
                }
                blaze.setDeltaMovement(vx, vy, vz);
                blaze.hasImpulse = true;
                blaze.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }
    }

    private static void runSkeletonRetreat(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (!PlayerTargetPolicy.canBeTargeted(player.isCreative(), player.isSpectator())) continue;
            for (AbstractSkeleton skeleton : level.getEntitiesOfClass(AbstractSkeleton.class,
                    player.getBoundingBox().inflate(12.0),
                    entity -> entity.isAlive() && entity.getTarget() == player)) {
                CompoundTag data = skeleton.getPersistentData();
                boolean retreating = data.getBoolean("rm_skeleton_retreating")
                        && data.hasUUID("rm_skeleton_retreat_target")
                        && data.getUUID("rm_skeleton_retreat_target").equals(player.getUUID());
                double distance = Math.sqrt(skeleton.distanceToSqr(player));
                boolean rangedWeapon = skeleton.getMainHandItem().getItem() instanceof BowItem
                        || skeleton.getMainHandItem().getItem() instanceof CrossbowItem;
                if (!rangedWeapon || FLEEING.containsKey(skeleton.getUUID())
                        || SkeletonRetreatPolicy.shouldEndRetreat(distance)) {
                    if (data.getBoolean("rm_skeleton_retreating")) {
                        data.remove("rm_skeleton_retreating");
                        data.remove("rm_skeleton_retreat_target");
                        Vec3 residual = skeleton.getDeltaMovement();
                        skeleton.setDeltaMovement(
                                BlazeRetreatPolicy.dampEndedRetreatVelocity(residual.x),
                                residual.y,
                                BlazeRetreatPolicy.dampEndedRetreatVelocity(residual.z));
                        skeleton.hasImpulse = true;
                    }
                    continue;
                }
                if (!retreating && distance >= SkeletonRetreatPolicy.START_DISTANCE) {
                    data.remove("rm_skeleton_retreating");
                    data.remove("rm_skeleton_retreat_target");
                    continue;
                }
                data.putBoolean("rm_skeleton_retreating", true);
                data.putUUID("rm_skeleton_retreat_target", player.getUUID());

                double dx = skeleton.getX() - player.getX();
                double dz = skeleton.getZ() - player.getZ();
                double horizontalLength = Math.sqrt(dx * dx + dz * dz);
                if (horizontalLength < 0.01) {
                    double yaw = Math.toRadians(skeleton.getYRot());
                    dx = -Math.sin(yaw);
                    dz = Math.cos(yaw);
                    horizontalLength = 1.0;
                }
                dx /= horizontalLength;
                dz /= horizontalLength;

                if (!level.noCollision(skeleton, skeleton.getBoundingBox().move(dx, 0.0, dz))) {
                    double leftX = -dz;
                    double leftZ = dx;
                    double rightX = dz;
                    double rightZ = -dx;
                    if (level.noCollision(skeleton,
                            skeleton.getBoundingBox().move(leftX, 0.0, leftZ))) {
                        dx = leftX;
                        dz = leftZ;
                    } else if (level.noCollision(skeleton,
                            skeleton.getBoundingBox().move(rightX, 0.0, rightZ))) {
                        dx = rightX;
                        dz = rightZ;
                    }
                }

                Vec3 velocity = skeleton.getDeltaMovement();
                double vx = velocity.x + dx * BlazeRetreatPolicy.acceleration(distance);
                double vz = velocity.z + dz * BlazeRetreatPolicy.acceleration(distance);
                double horizontalSpeed = Math.sqrt(vx * vx + vz * vz);
                double speedLimit = BlazeRetreatPolicy.capHorizontalSpeed(horizontalSpeed);
                if (horizontalSpeed > speedLimit && horizontalSpeed > 0.0001) {
                    vx = vx / horizontalSpeed * speedLimit;
                    vz = vz / horizontalSpeed * speedLimit;
                }
                skeleton.setDeltaMovement(vx, velocity.y, vz);
                skeleton.hasImpulse = true;
            }
        }
    }

    private static boolean tryToolDig(ServerLevel level, Mob mob, Player player, long now) {
        if (Math.abs(player.getY() - mob.getY()) > MAX_DIG_HEIGHT) {
            clearToolDigProgress(level, mob);
            return false;
        }
        Vec3 start = mob.getEyePosition();
        Vec3 feetAim = new Vec3(player.getX(), player.getBoundingBox().minY + 0.12, player.getZ());
        Vec3 centerAim = player.getBoundingBox().getCenter();
        Vec3[] aimPoints = player.getY() < mob.getY() - 0.5
                ? new Vec3[]{feetAim, centerAim, player.getEyePosition()}
                : player.getY() > mob.getY() + 0.5
                    ? new Vec3[]{centerAim, player.getEyePosition(), feetAim}
                    : new Vec3[]{centerAim, player.getEyePosition()};
        Set<Long> visited = new HashSet<>();
        for (Vec3 end : aimPoints) {
            Vec3 toPlayer = end.subtract(start);
            double distance = toPlayer.length();
            if (distance < 2 || !ZombieDigPolicy.isWithinToolTargetRange(distance)) continue;
            Vec3 direction = toPlayer.normalize();
            for (double step = 1.0; step < distance - 0.75
                    && ZombieDigPolicy.isWithinToolBlockReach(step); step += 0.35) {
                BlockPos base = BlockPos.containing(start.add(direction.scale(step)));
                int[] verticalOffsets = player.getY() < mob.getY() - 0.5
                        ? new int[]{0, 1, -1} : new int[]{0, -1, 1};
                for (int dy : verticalOffsets) {
                    BlockPos pos = base.above(dy);
                    if (!visited.add(pos.asLong())) continue;
                    if (!ZombieDigPolicy.isWithinToolBlockReach(
                            start.distanceTo(Vec3.atCenterOf(pos)))) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.canBeReplaced()
                            || state.getCollisionShape(level, pos).isEmpty()) continue;
                    float hardness = state.getDestroySpeed(level, pos);
                    ItemStack tool = mob.getMainHandItem();
                    boolean diggable = ZombieDigPolicy.isDiggableByTool(state, false);
                    boolean minable = level.getBlockEntity(pos) == null && hardness >= 0 && diggable
                            && !(state.requiresCorrectToolForDrops()
                                    && !tool.isCorrectToolForDrops(state));
                    if (!minable) {
                        // The block on the line of sight is the real obstruction. If this tool cannot
                        // take it, do not tunnel to unrelated blocks behind it.
                        if (dy == 0) {
                            clearToolDigProgress(level, mob);
                            return false;
                        }
                        continue;
                    }
                    float toolSpeed = tool.getDestroySpeed(state);
                    int efficiency = tool.getEnchantmentLevel(
                            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                                    .getOrThrow(Enchantments.EFFICIENCY));
                    if (efficiency > 0 && toolSpeed > 1.0f) toolSpeed += efficiency * efficiency + 1;
                    MobEffectInstance haste = mob.getEffect(MobEffects.DIG_SPEED);
                    MobEffectInstance conduitPower = mob.getEffect(MobEffects.CONDUIT_POWER);
                    MobEffectInstance fatigue = mob.getEffect(MobEffects.DIG_SLOWDOWN);
                    int aquaAffinity = mob.getItemBySlot(EquipmentSlot.HEAD).getEnchantmentLevel(
                            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                                    .getOrThrow(Enchantments.AQUA_AFFINITY));
                    int digSpeedLevel = Math.max(
                            haste == null ? -1 : haste.getAmplifier(),
                            conduitPower == null ? -1 : conduitPower.getAmplifier());
                    float perTick = ZombieDigPolicy.blockBreakProgressPerTick(
                            toolSpeed, hardness, tool.isCorrectToolForDrops(state),
                            digSpeedLevel,
                            fatigue == null ? -1 : fatigue.getAmplifier(),
                            level.getFluidState(BlockPos.containing(mob.getEyePosition())).is(FluidTags.WATER),
                            aquaAffinity > 0, mob.onGround());
                    if (perTick <= 0) continue;

                    ToolDigProgress progress = TOOL_DIG_PROGRESS.get(mob.getUUID());
                    if (progress == null || !progress.dimension.equals(level.dimension())
                            || progress.target == null || !progress.target.equals(player.getUUID())
                            || progress.position != pos.asLong() || progress.item != tool.getItem()
                            || progress.lastTick != now - 1) {
                        clearToolDigProgress(level, mob);
                        progress = new ToolDigProgress();
                        progress.dimension = level.dimension();
                        progress.target = player.getUUID();
                        progress.position = pos.asLong();
                        progress.item = tool.getItem();
                        TOOL_DIG_PROGRESS.put(mob.getUUID(), progress);
                    }
                    if (progress.lastTick != now) {
                        progress.progress += perTick;
                        progress.lastTick = now;
                    }
                    if (progress.progress >= 1.0f) {
                        level.destroyBlockProgress(mob.getId(), pos, -1);
                        level.destroyBlock(pos, false);
                        TOOL_DIG_PROGRESS.remove(mob.getUUID());
                        mob.getNavigation().moveTo(player, 1.1);
                    } else {
                        level.destroyBlockProgress(mob.getId(), pos,
                                Math.min(9, (int) (progress.progress * 10)));
                    }
                    return true;
                }
            }
        }
        clearToolDigProgress(level, mob);
        return false;
    }

    private static void clearToolDigProgress(ServerLevel level, Mob mob) {
        ToolDigProgress progress = TOOL_DIG_PROGRESS.remove(mob.getUUID());
        if (progress != null && progress.dimension == level.dimension()) {
            level.destroyBlockProgress(mob.getId(), BlockPos.of(progress.position), -1);
        }
    }

    private static boolean isSafeBreachBlock(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.SNOW) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM);
    }

    private static boolean tryCreeperSuicideBreach(ServerLevel level, Creeper creeper, Player player) {
        Vec3 origin = creeper.position().add(0, 0.8, 0);
        Vec3 direction = player.position().add(0, 0.8, 0).subtract(origin).normalize();
        double distance = Math.sqrt(creeper.distanceToSqr(player));
        for (double stepDistance = 0.5; stepDistance < distance; stepDistance += 0.5) {
            BlockPos breach = BlockPos.containing(origin.add(direction.scale(stepDistance)));
            BlockState state = level.getBlockState(breach);
            if (state.isAir() || state.canBeReplaced()) continue;
            if (!isSafeBreachBlock(state) || level.getBlockEntity(breach) != null
                    || TheftConsequences.isPlayerPlaced(level, breach)) return false;

            level.explode(creeper, breach.getX() + 0.5, breach.getY() + 0.5, breach.getZ() + 0.5,
                    3.0f, Level.ExplosionInteraction.NONE);
            int cleared = 0;
            for (int dy = 0; dy < 2 && cleared < 2; dy++) {
                BlockPos pos = breach.above(dy);
                BlockState obstruction = level.getBlockState(pos);
                if (obstruction.isAir() || obstruction.canBeReplaced()) continue;
                if (!isSafeBreachBlock(obstruction) || level.getBlockEntity(pos) != null
                        || TheftConsequences.isPlayerPlaced(level, pos)) break;
                if (level.destroyBlock(pos, false)) cleared++;
            }
            creeper.discard();
            return true;
        }
        return false;
    }

    private static boolean placeCobweb(ServerLevel level, Player player) {
        BlockPos feet = player.blockPosition();
        BlockPos[] candidates = {
                feet, feet.above(), feet.west(), feet.east(), feet.north(), feet.south(),
                feet.above().west(), feet.above().east(), feet.above().north(), feet.above().south()
        };
        for (BlockPos pos : candidates) {
            if (!level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty()) continue;
            if (!level.setBlock(pos, Blocks.COBWEB.defaultBlockState(), 3)) continue;
            return true;
        }
        return false;
    }

    // ---- Hostile morale: groups stand their ground; lone mobs retreat from danger ----
    private static void moraleCheck(ServerLevel level, ServerPlayer player, long now) {
        List<Monster> near = level.getEntitiesOfClass(Monster.class,
                player.getBoundingBox().inflate(32), Behaviors::canLoseMorale);
        boolean playerHasHighArmor = wearingFullDiamondOrBetter(player);
        for (Monster h : near) {
            boolean lowHealth = h.getHealth() <= fleeThreshold(h);
            double armorPoints = h.getAttributeValue(Attributes.ARMOR);
            boolean armorScared = armorPoints < MoralePolicy.ARMOR_FEAR_THRESHOLD && playerHasHighArmor;
            // Cheap checks first: most mobs are healthy and not scared, so skip the neighbour search for them.
            if (!lowHealth && !armorScared) continue;
            if (FLEEING.containsKey(h.getUUID())) continue;
            if (isCooldownActive(HOSTILE_CD, h.getUUID(), level.dimension(), now, HOSTILE_COOLDOWN)) continue;
            boolean alone = isAlone(level, h);
            boolean armorFear = alone && armorScared;
            if (!MoralePolicy.shouldFlee(lowHealth, alone, armorPoints, playerHasHighArmor)) continue;
            retreat(h, player, now, lowHealth, armorFear);
        }
    }

    private static boolean isAlone(ServerLevel level, Monster monster) {
        double xzRadius = MoralePolicy.LONER_HOSTILE_RADIUS_XZ;
        double yRadius = MoralePolicy.LONER_HOSTILE_RADIUS_Y;
        AABB area = new AABB(monster.getX() - xzRadius, monster.getY() - yRadius, monster.getZ() - xzRadius,
                monster.getX() + xzRadius, monster.getY() + yRadius, monster.getZ() + xzRadius);
        return level.getEntitiesOfClass(Monster.class, area,
                other -> other != monster && other.isAlive()
                        && MoralePolicy.isWithinAloneRadius(other.getX() - monster.getX(),
                                other.getY() - monster.getY(), other.getZ() - monster.getZ())).isEmpty();
    }

    private static boolean hasLessThanArmorFearThreshold(Monster monster) {
        return monster.getAttributeValue(Attributes.ARMOR) < MoralePolicy.ARMOR_FEAR_THRESHOLD;
    }

    private static boolean wearingFullDiamondOrBetter(Player player) {
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            if (!(player.getItemBySlot(ARMOR_SLOTS[i]).getItem() instanceof ArmorItem armor)
                    || armor.getDefense() < DIAMOND_ARMOR_DEFENSE[i]) {
                return false;
            }
        }
        return true;
    }

    private static void retreat(Monster h, ServerPlayer player, long now,
                                boolean lowHealth, boolean armorFear) {
        startCooldown(HOSTILE_CD, h.getUUID(), h.level().dimension(), now);
        startFlee(h, now, HOSTILE_FLEE_TICKS, 1.3, null);
        Flee flee = FLEEING.get(h.getUUID());
        if (flee != null) {
            flee.recoverUntilThreshold = lowHealth;
            flee.avoidHighArmor = armorFear;
            flee.threatPlayer = player.getUUID();
            flee.nextSummonRoll = now + 30;
        }
    }

    /** Afraid zombies and skeletons randomly call for help while they are running away. */
    private static void maybeCallReinforcements(ServerLevel level, Monster monster, Flee f, long now) {
        if (!(f.recoverUntilThreshold || f.avoidHighArmor) || now < f.nextSummonRoll) return;
        f.nextSummonRoll = now + 40 + level.random.nextInt(60);
        if (!MoralePolicy.reinforcementRollSucceeds(level.random.nextFloat())) return;
        Player threat = f.threatPlayer == null ? null : level.getPlayerByUUID(f.threatPlayer);
        if (threat == null || !threat.isAlive()
                || !PlayerTargetPolicy.canBeTargeted(threat.isCreative(), threat.isSpectator())) return;
        int nearby = level.getEntitiesOfClass(Monster.class, monster.getBoundingBox().inflate(16),
                other -> other != monster && other.isAlive()).size();
        if (!MoralePolicy.canCallReinforcements(true, f.summons, nearby)) return;
        if (summonRetreatReinforcement(monster, threat)) f.summons++;
    }

    private static BlockPos findReinforcementSpot(ServerLevel level, Monster fleeing) {
        BlockPos origin = fleeing.blockPosition();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            int distance = 5 + level.random.nextInt(4);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * distance);
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos pos = new BlockPos(x, origin.getY() + dy, z);
                BlockPos below = pos.below();
                if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                        && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                        && level.getFluidState(pos).isEmpty()
                        && level.getBlockState(below).isSolidRender(level, below)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean summonRetreatReinforcement(Monster fleeing, Player player) {
        if (!(fleeing.level() instanceof ServerLevel level)
                || !MoralePolicy.canSummonReinforcements(fleeing instanceof Zombie,
                        fleeing instanceof AbstractSkeleton, fleeing instanceof ZombifiedPiglin)) return false;
        int count = 1 + level.random.nextInt(3);
        int spawned = 0;
        double callerY = fleeing.getY() + fleeing.getBbHeight() * 0.8;
        for (int i = 0; i < count; i++) {
            Mob ally = fleeing instanceof Zombie
                    ? EntityType.ZOMBIE.create(level)
                    : EntityType.SKELETON.create(level);
            if (ally == null) continue;
            BlockPos at = findReinforcementSpot(level, fleeing);
            if (at == null) continue;
            ally.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                    level.random.nextFloat() * 360f, 0f);
            ally.setTarget(player);
            if (ally instanceof Zombie reinforced && level.random.nextFloat() < 0.6f) {
                reinforced.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                        new ItemStack(level.random.nextBoolean() ? Items.STONE_SHOVEL : Items.IRON_SHOVEL));
            }
            if (!level.noCollision(ally) || !level.addFreshEntity(ally)) continue;
            spawned++;
            double ax = at.getX() + 0.5;
            double az = at.getZ() + 0.5;
            level.sendParticles(ParticleTypes.POOF, ax, at.getY() + 0.5, az, 20, 0.3, 0.6, 0.3, 0.02);
            level.sendParticles(ParticleTypes.WITCH, ax, at.getY() + 1.0, az, 24, 0.3, 0.8, 0.3, 0.1);
            for (int step = 1; step <= 8; step++) {
                double t = step / 8.0;
                level.sendParticles(ParticleTypes.WITCH,
                        fleeing.getX() + (ax - fleeing.getX()) * t,
                        callerY + (at.getY() + 1.0 - callerY) * t,
                        fleeing.getZ() + (az - fleeing.getZ()) * t,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        if (spawned > 0) {
            level.sendParticles(ParticleTypes.WITCH, fleeing.getX(), callerY, fleeing.getZ(),
                    30, 0.4, 0.5, 0.4, 0.08);
            level.playSound(null, fleeing.getX(), fleeing.getY(), fleeing.getZ(),
                    SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0f, 1.0f);
        }
        return spawned > 0;
    }

    static void clearPiglinHostilityForPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.NETHER) return;
        for (AbstractPiglin piglin : level.getEntitiesOfClass(AbstractPiglin.class,
                player.getBoundingBox().inflate(32.0), Mob::isAlive)) {
            piglin.getPersistentData().remove(PIGLIN_PROVOKED_TAG);
            if (piglin.getTarget() == player) piglin.setTarget(null);
            var brain = piglin.getBrain();
            if (brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == player) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            if (brain.getMemory(MemoryModuleType.ANGRY_AT).filter(player.getUUID()::equals).isPresent()) {
                brain.eraseMemory(MemoryModuleType.ANGRY_AT);
            }
            if (piglin instanceof NeutralMob neutral
                    && player.getUUID().equals(neutral.getPersistentAngerTarget())) neutral.stopBeingAngry();
        }
    }

    private static boolean isWearingGoldArmor(Player player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.is(Items.GOLDEN_HELMET) || stack.is(Items.GOLDEN_CHESTPLATE)
                    || stack.is(Items.GOLDEN_LEGGINGS) || stack.is(Items.GOLDEN_BOOTS)) return true;
        }
        return false;
    }

    // ---- Piglin hostility radius responds to the player's offhand ----
    private static double piglinDetectionRadius(AbstractPiglin piglin, Player player) {
        double baseRadius = piglin == null ? PiglinHostilityPolicy.DEFAULT_DETECTION_RADIUS
                : piglin.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (player == null) return baseRadius;
        ItemStack offhand = player.getOffhandItem();
        boolean nugget = offhand.is(Items.GOLD_NUGGET);
        boolean ingot = offhand.is(Items.GOLD_INGOT);
        boolean armorOffhand = offhand.getItem() instanceof ArmorItem;
        return PiglinHostilityPolicy.detectionRadius(baseRadius, nugget, ingot, armorOffhand);
    }

    private static boolean isWithinPiglinDetectionRadius(AbstractPiglin piglin, Player player) {
        return isPiglinProvoked(piglin)
                || PiglinHostilityPolicy.isWithinDetectionRadius(
                        piglinDetectionRadius(piglin, player), piglin.distanceToSqr(player));
    }

    private static void enforcePiglinDetectionRadius(ServerLevel level, ServerPlayer player) {
        if (level.dimension() != Level.NETHER) return;
        for (AbstractPiglin piglin : level.getEntitiesOfClass(AbstractPiglin.class,
                player.getBoundingBox().inflate(24),
                mob -> mob.isAlive() && !isPiglinProvoked(mob))) {
            LivingEntity target = piglin.getTarget();
            if (target == null && piglin.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
                target = piglin.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
            }
            if (target != player || isWithinPiglinDetectionRadius(piglin, player)) continue;
            piglin.setTarget(null);
            var brain = piglin.getBrain();
            if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            if (brain.hasMemoryValue(MemoryModuleType.ANGRY_AT)) {
                brain.eraseMemory(MemoryModuleType.ANGRY_AT);
            }
            if (piglin instanceof NeutralMob neutralMob) neutralMob.stopBeingAngry();
        }
    }

    // ---- Witches throw healing/regeneration at wounded hostile mobs ----
    private static void witchSupport(ServerLevel level, ServerPlayer player, long now) {
        for (Witch witch : level.getEntitiesOfClass(Witch.class, player.getBoundingBox().inflate(40), LivingEntity::isAlive)) {
            if (isCooldownActive(WITCH_CD, witch.getUUID(), level.dimension(), now, WITCH_HEAL_COOLDOWN)) continue;
            List<Monster> hurt = level.getEntitiesOfClass(Monster.class, witch.getBoundingBox().inflate(10),
                    h -> h != witch && !(h instanceof Witch) && h.isAlive()
                            && h.getHealth() < h.getMaxHealth() * 0.6f && witch.hasLineOfSight(h));
            if (hurt.isEmpty()) continue;
            hurt.sort(Comparator.comparingDouble(LivingEntity::getHealth));
            LivingEntity target = hurt.get(0);
            startCooldown(WITCH_CD, witch.getUUID(), level.dimension(), now);

            // Instant Health would hurt undead, so they get Regeneration instead.
            boolean undead = target.getType().is(EntityTypeTags.UNDEAD);
            ItemStack stack = new ItemStack(Items.SPLASH_POTION);
            stack.set(DataComponents.POTION_CONTENTS,
                    new PotionContents(undead ? Potions.REGENERATION : Potions.HEALING));
            ThrownPotion potion = new ThrownPotion(level, witch);
            potion.setItem(stack);
            Vec3 vel = target.getDeltaMovement();
            double dx = target.getX() + vel.x - witch.getX();
            double dz = target.getZ() + vel.z - witch.getZ();
            double dy = target.getEyeY() - 1.1 - potion.getY();
            double dist = Math.sqrt(dx * dx + dz * dz);
            potion.setXRot(-20.0f);
            potion.shoot(dx, dy + dist * 0.2, dz, 0.75f, 8.0f);
            level.addFreshEntity(potion);
        }
    }
}
