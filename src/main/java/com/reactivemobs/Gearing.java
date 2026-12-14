package com.reactivemobs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.armortrim.TrimPattern;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

import java.util.Optional;
import java.util.List;

/**
 * Scales hostile mobs to the nearest player's armor ("gear score": armor points + toughness
 * + half a point per enchant level, max 4 counted per enchant). Applied once, when a mob first joins.
 *
 * Fairness: only fills EMPTY slots, armor tier and frequency scale with player gear, never netherite,
 * bonuses capped, difficulty scales everything (Easy x0.5, Normal x1, Hard x1.25).
 * Nothing happens in the End; Creative players still contribute gear score.
 */
@EventBusSubscriber(modid = ReactiveMobs.MODID)
public final class Gearing {
    private static final String TAG = "rm_scaled";
    private static final String NETHER_TAG = "rm_nether_scaled";
    private static final String RARE_EFFECT_TAG = "rm_rare_effect_rolled";
    private static final String WITHER_BOW_TAG = "rm_wither_bow_rolled";
    private static final List<Holder<MobEffect>> RARE_EFFECTS = List.of(
            MobEffects.FIRE_RESISTANCE, MobEffects.MOVEMENT_SPEED,
            MobEffects.JUMP, MobEffects.REGENERATION);
    private static final ResourceLocation HP_ID = ResourceLocation.fromNamespaceAndPath(ReactiveMobs.MODID, "reactive_mobs_hp");
    private static final ResourceLocation DMG_ID = ResourceLocation.fromNamespaceAndPath(ReactiveMobs.MODID, "reactive_mobs_damage");
    private static final ResourceLocation SPD_ID = ResourceLocation.fromNamespaceAndPath(ReactiveMobs.MODID, "reactive_mobs_speed");
    private static final ResourceLocation NETHER_DMG_ID = ResourceLocation.fromNamespaceAndPath(ReactiveMobs.MODID, "reactive_mobs_nether_damage");
    private static final ResourceLocation NETHER_SPD_ID = ResourceLocation.fromNamespaceAndPath(ReactiveMobs.MODID, "reactive_mobs_nether_speed");

    // tier index: 0 leather, 1 gold, 2 chain, 3 iron, 4 diamond
    private static final Item[][] ARMOR = {
            { Items.LEATHER_HELMET, Items.GOLDEN_HELMET, Items.CHAINMAIL_HELMET, Items.IRON_HELMET, Items.DIAMOND_HELMET },
            { Items.LEATHER_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE },
            { Items.LEATHER_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS },
            { Items.LEATHER_BOOTS, Items.GOLDEN_BOOTS, Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS, Items.DIAMOND_BOOTS } };
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
    private static final Item[] SWORDS = { Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD };
    private static final Item[] AXES   = { Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE };
    private static final Item[] SHOVELS = { Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL };
    private static final Item[] PICKAXES = { Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE };

    public static float gearScore(Player p) {
        float s = 0;
        for (ItemStack st : p.getArmorSlots()) {
            ArmorItem armor = st.getItem() instanceof ArmorItem item ? item : null;
            float enchantmentScore = 0;
            for (var enchantment : st.getAllEnchantments(p.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)).entrySet()) {
                enchantmentScore += Math.min(enchantment.getIntValue(), 4) * 0.5f;
            }
            s += MobGearPolicy.armorScoreContribution(true,
                    armor == null ? 0 : armor.getDefense(),
                    armor == null ? 0 : armor.getToughness(), enchantmentScore);
        }
        return Math.min(s, 45f);
    }

    private static boolean getsStats(Mob m) {
        return (m instanceof Zombie && !(m instanceof ZombifiedPiglin))
                || m instanceof AbstractSkeleton || m instanceof Creeper || m instanceof Spider;
    }

    private static boolean getsGear(Mob m) {
        return (m instanceof Zombie && !(m instanceof ZombifiedPiglin))
                || (m instanceof AbstractSkeleton && !(m instanceof WitherSkeleton));
    }

    private static boolean isNetherHostile(Mob mob) {
        return mob instanceof AbstractPiglin || mob instanceof Hoglin || mob instanceof Blaze
                || mob instanceof Ghast || mob instanceof MagmaCube
                || mob instanceof WitherSkeleton;
    }

    private static boolean getsNetherGear(Mob mob) {
        return mob instanceof AbstractPiglin || mob instanceof WitherSkeleton;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        ensureSkeletonBow(mob);
        maybeGiveWitherSkeletonBow(mob);
        ensureVanillaPlayerKnockback(mob);
        if (level.dimension() == Level.END || mob instanceof ZombifiedPiglin) return;
        boolean applyEquipmentScaling = MobGearPolicy.shouldApplyEquipmentScaling(
                mob.getSpawnType() != null && net.minecraft.world.entity.MobSpawnType.isSpawner(mob.getSpawnType()));
        boolean netherScaling = level.dimension() == Level.NETHER && isNetherHostile(mob);
        if (!getsStats(mob) && !netherScaling) return;
        boolean alreadyScaled = mob.getTags().contains(TAG);
        boolean needsNetherScaling = netherScaling && !mob.getTags().contains(NETHER_TAG);
        if (alreadyScaled && !needsNetherScaling) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        Player p = level.getNearestPlayer(mob, 96);
        if (p == null || p.isSpectator()) {
            if (!alreadyScaled) maybeApplyRareEffect(mob, 0, level.random);
            return;
        }

        float score = gearScore(p);
        float diff = switch (level.getDifficulty()) { case EASY -> 0.5f; case HARD -> 1.25f; default -> 1.0f; };

        if (alreadyScaled) {
            mob.addTag(NETHER_TAG);
            applyNetherTransitionStats(mob, score, diff, applyEquipmentScaling);
            if (applyEquipmentScaling && getsNetherGear(mob)) {
                if (mob instanceof Zombie zombie && zombie.isBaby()) {
                    applyArmorGear(mob, score, diff, level.random);
                } else if (!mob.isBaby()) {
                    applyMobGear(mob, score, diff, level.random, true);
                }
            }
            return;
        }

        mob.addTag(TAG);
        if (netherScaling) mob.addTag(NETHER_TAG);
        applyStats(mob, score, diff, netherScaling, applyEquipmentScaling);
        if (applyEquipmentScaling && (getsGear(mob) || netherScaling && getsNetherGear(mob))) {
            if (mob instanceof Zombie zombie && zombie.isBaby()) {
                applyArmorGear(mob, score, diff, level.random);
            } else if (!mob.isBaby()) {
                applyMobGear(mob, score, diff, level.random, netherScaling);
            }
        }
        maybeApplyRareEffect(mob, score, level.random);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        for (Holder<MobEffect> effect : RARE_EFFECTS) {
            MobEffectInstance activeEffect = player.getEffect(effect);
            if (activeEffect != null
                    && activeEffect.getDuration() == MobEffectInstance.INFINITE_DURATION) {
                player.removeEffect(effect);
            }
        }
    }

    private static void maybeApplyRareEffect(Mob mob, float score, RandomSource random) {
        if (!MobGearPolicy.isRareEffectEligible(mob instanceof Enemy, mob instanceof Creeper,
                mob instanceof AbstractSkeleton, mob instanceof Zombie,
                mob instanceof ZombifiedPiglin)
                || !mob.getTags().add(RARE_EFFECT_TAG)) return;
        if (random.nextFloat() >= MobGearPolicy.rareEffectChance(score)) return;

        int choice = random.nextInt(7);
        var effect = switch (choice) {
            case 0 -> MobEffects.FIRE_RESISTANCE;
            case 1, 2 -> MobEffects.MOVEMENT_SPEED;
            case 3, 4 -> MobEffects.JUMP;
            default -> MobEffects.REGENERATION;
        };
        int amplifier = switch (choice) {
            case 1, 3, 5 -> 1;
            default -> 0;
        };
        mob.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, amplifier));
    }

    private static void maybeGiveWitherSkeletonBow(Mob mob) {
        // This runs on every join, including chunk reloads, so roll only once per mob.
        if (!(mob instanceof WitherSkeleton) || !mob.getTags().add(WITHER_BOW_TAG)) return;
        if (!mob.getMainHandItem().is(Items.STONE_SWORD) || mob.getMainHandItem().isEnchanted()
                || !MobGearPolicy.shouldSpawnWitherSkeletonBow(mob.level().random.nextFloat())) {
            return;
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.085f);
    }

    private static void ensureSkeletonBow(Mob mob) {
        if (mob instanceof AbstractSkeleton && !(mob instanceof WitherSkeleton)
                && mob.getMainHandItem().isEmpty()) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            mob.setDropChance(EquipmentSlot.MAINHAND, 0.085f);
        }
    }

    private static void ensureVanillaPlayerKnockback(Mob mob) {
        String typeId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(mob.getType()).toString();
        if (!CommonHostilePolicy.isCommonHostile(typeId)) return;
        var resistance = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resistance != null) resistance.setBaseValue(0.0);
    }

    private static void add(Mob m, Holder<Attribute> attr, ResourceLocation id, double v,
                            AttributeModifier.Operation op) {
        AttributeInstance inst = m.getAttribute(attr);
        if (inst == null || v == 0 || inst.getModifier(id) != null) return;
        inst.addPermanentModifier(new AttributeModifier(id, v, op));
    }

    private static void applyStats(Mob mob, float score, float diff, boolean netherScaling, boolean applyWeaponScaling) {
        double hp = MobGearPolicy.gearHealthBonus(score, diff);
        add(mob, Attributes.MAX_HEALTH, HP_ID, hp, AttributeModifier.Operation.ADD_VALUE);
        if (applyWeaponScaling && (mob instanceof Zombie || netherScaling)) {
            double dmg = MobGearPolicy.gearAttackBonus(score, diff);
            add(mob, Attributes.ATTACK_DAMAGE, DMG_ID, dmg, AttributeModifier.Operation.ADD_VALUE);
        }
        if (mob instanceof Zombie || mob instanceof Creeper || netherScaling) {
            add(mob, Attributes.MOVEMENT_SPEED, SPD_ID, 0.035, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        mob.setHealth(mob.getMaxHealth());
    }

    private static void applyNetherTransitionStats(Mob mob, float score, float diff, boolean applyWeaponScaling) {
        if (mob instanceof WitherSkeleton) {
            if (applyWeaponScaling) {
                add(mob, Attributes.ATTACK_DAMAGE, NETHER_DMG_ID,
                        MobGearPolicy.gearAttackBonus(score, diff), AttributeModifier.Operation.ADD_VALUE);
            }
            add(mob, Attributes.MOVEMENT_SPEED, NETHER_SPD_ID, 0.035,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
    }

    private static ItemStack maybeEnchant(ItemStack stack, float score, float diff, RandomSource rnd,
                                          net.minecraft.core.RegistryAccess registryAccess) {
        if (score < 8) return stack;
        float chance = Math.min(0.72f, (score - 6f) * 0.032f) * diff;
        if (rnd.nextFloat() >= chance) return stack;
        int level = Math.min(38, (int) (score * 0.9f * diff));
        return EnchantmentHelper.enchantItem(rnd, stack, Math.max(level, 5), registryAccess, Optional.empty());
    }

    private static void applyMobGear(Mob mob, float score, float diff, RandomSource rnd,
                                     boolean netherScaling) {
        if (mob instanceof WitherSkeleton) {
            applyEquipmentGear(mob, score, diff, rnd, netherScaling);
            return;
        }
        if (mob instanceof PiglinBrute brute) {
            applyPiglinBruteGear(brute, score, diff, rnd);
            return;
        }
        if (mob instanceof AbstractPiglin piglin) {
            applyPiglinArmorGear(piglin, score, diff, rnd);
            applyEquipmentGear(piglin, score, diff, rnd, netherScaling);
            return;
        }
        applyGear(mob, score, diff, rnd, netherScaling);
    }

    private static void applyPiglinBruteGear(PiglinBrute brute, float score,
                                               float diff, RandomSource rnd) {
        Item[] goldArmor = { Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE,
                Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS };
        Item[] diamondArmor = { Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
                Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS };

        // Brutes always have at least one diamond piece. Each remaining slot
        // independently follows the normal armor-tier scaling for a chance to
        // upgrade from gold to diamond; all non-diamond tiers remain gold.
        // Enchantments continue to use the normal enchantment scaling.
        for (EquipmentSlot slot : SLOTS) brute.setDropChance(slot, 0.0f);
        int guaranteedDiamondSlot = PiglinBruteGearPolicy.chooseDiamondSlot(rnd.nextFloat());
        for (int i = 0; i < SLOTS.length; i++) {
            boolean diamond = i == guaranteedDiamondSlot
                    || PiglinBruteGearPolicy.shouldUpgradeAdditionalArmorToDiamond(
                            score, rnd.nextFloat());
            Item item = diamond ? diamondArmor[i] : goldArmor[i];
            ItemStack armor = maybeEnchant(new ItemStack(item), score, diff, rnd,
                    brute.level().registryAccess());
            if (MobGearPolicy.shouldApplyArmorTrim(rnd.nextFloat())) {
                addMobTrim(armor, brute, rnd);
            }
            brute.setItemSlot(SLOTS[i], armor);
        }

        // A Brute is an elite encounter: always use a diamond sword or axe,
        // with the normal scaled enchantment calculation and equipment drop chance.
        Item weapon = PiglinBruteGearPolicy.chooseWeapon(rnd.nextFloat())
                == PiglinBruteGearPolicy.Weapon.SWORD ? Items.DIAMOND_SWORD : Items.DIAMOND_AXE;
        ItemStack weaponStack = maybeEnchant(new ItemStack(weapon), score, diff, rnd,
                brute.level().registryAccess());
        brute.setItemSlot(EquipmentSlot.MAINHAND, weaponStack);
        float toolDropChance = Math.min(0.4f, (0.1f + score * 0.005f) * diff);
        brute.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
    }

    private static void applyPiglinArmorGear(AbstractPiglin piglin, float score,
                                             float diff, RandomSource rnd) {
        Item[] goldArmor = { Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE,
                Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS };
        for (EquipmentSlot slot : SLOTS) piglin.setDropChance(slot, 0);
        float armorChance = score < 1
                ? Math.min(0.95f, MobGearPolicy.lowGearArmorChance() * diff)
                : MobGearPolicy.armorSlotChance(score, diff);
        int[] emptySlots = new int[SLOTS.length];
        int emptyCount = 0;

        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack current = piglin.getItemBySlot(slot);
            boolean currentIsGold = current.getItem() instanceof ArmorItem armor
                    && armor.getMaterial() == ArmorMaterials.GOLD;
            if (currentIsGold) {
                piglin.setItemSlot(slot, maybeEnchant(current.copy(), score, diff, rnd,
                        piglin.level().registryAccess()));
            } else if (!current.isEmpty()) {
                equipPiglinArmorPiece(piglin, i, score, diff, rnd, goldArmor);
            } else {
                emptySlots[emptyCount++] = i;
            }
        }

        if (score < 1) {
            if (emptyCount > 0 && rnd.nextFloat() < armorChance) {
                equipPiglinArmorPiece(piglin, emptySlots[rnd.nextInt(emptyCount)],
                        score, diff, rnd, goldArmor);
            }
        } else {
            for (int i = 0; i < emptyCount; i++) {
                int slotIndex = emptySlots[i];
                if (rnd.nextFloat() < armorChance) {
                    equipPiglinArmorPiece(piglin, slotIndex, score, diff, rnd, goldArmor);
                }
            }
        }
    }

    private static void equipPiglinArmorPiece(AbstractPiglin piglin, int slotIndex,
                                              float score, float diff, RandomSource rnd,
                                              Item[] goldArmor) {
        ItemStack armor = maybeEnchant(new ItemStack(goldArmor[slotIndex]), score, diff, rnd,
                piglin.level().registryAccess());
        if (MobGearPolicy.shouldApplyArmorTrim(rnd.nextFloat())) addMobTrim(armor, piglin, rnd);
        piglin.setItemSlot(SLOTS[slotIndex], armor);
    }

    private static void applyGear(Mob mob, float score, float diff, RandomSource rnd,
                                  boolean netherScaling) {
        applyArmorGear(mob, score, diff, rnd);
        applyEquipmentGear(mob, score, diff, rnd, netherScaling);
    }

    private static void applyArmorGear(Mob mob, float score, float diff, RandomSource rnd) {
        for (EquipmentSlot slot : SLOTS) mob.setDropChance(slot, 0);
        float armorChance = score < 1
                ? Math.min(0.95f, MobGearPolicy.lowGearArmorChance() * diff)
                : MobGearPolicy.armorSlotChance(score, diff);

        if (score < 1) {
            int[] emptySlots = new int[SLOTS.length];
            int emptyCount = 0;
            for (int i = 0; i < SLOTS.length; i++) {
                if (mob.getItemBySlot(SLOTS[i]).isEmpty()) emptySlots[emptyCount++] = i;
            }
            if (emptyCount > 0 && rnd.nextFloat() < armorChance) {
                equipArmorPiece(mob, emptySlots[rnd.nextInt(emptyCount)], score, diff, rnd);
            }
        } else {
            for (int i = 0; i < SLOTS.length; i++) {
                if (!mob.getItemBySlot(SLOTS[i]).isEmpty() || rnd.nextFloat() >= armorChance) continue;
                equipArmorPiece(mob, i, score, diff, rnd);
            }
        }
    }

    private static void applyEquipmentGear(Mob mob, float score, float diff, RandomSource rnd,
                                           boolean netherScaling) {
        float toolDropChance = Math.min(0.4f, (0.1f + score * 0.005f) * diff);
        if (mob instanceof AbstractSkeleton) {
            ItemStack bow = mob.getMainHandItem();
            if (bow.is(Items.BOW)) {
                mob.setItemSlot(EquipmentSlot.MAINHAND,
                        maybeEnchant(bow, score, diff, rnd, mob.level().registryAccess()));
                mob.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
            }
        } else if (mob instanceof Zombie zombie) {
            equipZombieGear(zombie, score, diff, rnd, toolDropChance);
        } else if (mob instanceof AbstractPiglin piglin) {
            equipPiglinTool(piglin, score, diff, rnd, toolDropChance);
        } else if (!mob.getMainHandItem().isEmpty()) {
            mob.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
        }

        if (netherScaling && !mob.getMainHandItem().isEmpty()
                && !mob.getMainHandItem().is(Items.BOW)) {
            mob.setItemSlot(EquipmentSlot.MAINHAND,
                    maybeEnchant(mob.getMainHandItem(), score, diff, rnd, mob.level().registryAccess()));
            mob.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
        }

        if (mob instanceof Zombie zombie
                && (zombie.getType() == net.minecraft.world.entity.EntityType.ZOMBIE
                    || zombie.getType() == net.minecraft.world.entity.EntityType.HUSK)) {
            float shieldChance = MobGearPolicy.shieldSpawnChance(score, diff);
            if (zombie.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()
                    && rnd.nextFloat() < shieldChance) {
                zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            if (zombie.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)) {
                zombie.setDropChance(EquipmentSlot.OFFHAND, toolDropChance);
            }
        }
    }

    private static void equipArmorPiece(Mob mob, int slotIndex, float score, float diff, RandomSource rnd) {
        int tier = MobGearPolicy.chooseArmorTier(score, rnd.nextFloat());
        ItemStack armor = maybeEnchant(new ItemStack(ARMOR[slotIndex][tier]), score, diff, rnd,
                mob.level().registryAccess());
        if (MobGearPolicy.shouldApplyArmorTrim(rnd.nextFloat())) {
            addMobTrim(armor, mob, rnd);
        }
        mob.setItemSlot(SLOTS[slotIndex], armor);
    }

    private static void addMobTrim(ItemStack armor, Mob mob, RandomSource rnd) {
        String material = MobGearPolicy.chooseTrimMaterial(rnd.nextFloat());
        String pattern = mob instanceof Drowned ? "tide"
                : mob instanceof Husk ? "dune"
                : mob instanceof Stray ? "spire"
                : mob instanceof AbstractSkeleton ? "wild"
                : "sentry";
        Holder<TrimMaterial> trimMaterial = mob.level().registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL)
                .getOrThrow(ResourceKey.create(Registries.TRIM_MATERIAL, ResourceLocation.withDefaultNamespace(material)));
        Holder<TrimPattern> trimPattern = mob.level().registryAccess().lookupOrThrow(Registries.TRIM_PATTERN)
                .getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, ResourceLocation.withDefaultNamespace(pattern)));
        armor.set(DataComponents.TRIM, new ArmorTrim(trimMaterial, trimPattern));
    }

    private static void equipZombieGear(Zombie zombie, float score, float diff, RandomSource rnd,
                                       float toolDropChance) {
        if (!zombie.getMainHandItem().isEmpty()) {
            mobSetToolDropChance(zombie, toolDropChance);
            return;
        }
        float weaponChance = Math.min(0.65f, 0.22f + score * 0.012f) * diff;
        if (rnd.nextFloat() >= weaponChance) return;

        int tier = MobGearPolicy.toolTier(score);
        float choice = rnd.nextFloat();
        Item item = choice < 0.25f ? SWORDS[tier]
                : choice < 0.4f ? AXES[tier]
                : choice < 0.7f ? SHOVELS[tier]
                : PICKAXES[tier];
        zombie.setItemSlot(EquipmentSlot.MAINHAND,
                maybeEnchant(new ItemStack(item), score, diff, rnd, zombie.level().registryAccess()));
        zombie.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
    }

    private static void equipPiglinTool(AbstractPiglin piglin, float score, float diff,
                                        RandomSource rnd, float toolDropChance) {
        Item held = piglin.getMainHandItem().getItem();
        if (PiglinToolPolicy.isGoldTool(held)) {
            piglin.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
            return;
        }
        float chance = PiglinToolPolicy.equipChance(score, diff);
        if (!PiglinToolPolicy.shouldEquipTool(true, false, false, rnd.nextFloat(), chance)) return;
        Item tool = PiglinToolPolicy.chooseTool(rnd.nextFloat()) == PiglinToolPolicy.Tool.SWORD
                ? Items.GOLDEN_SWORD : Items.GOLDEN_AXE;
        piglin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(tool));
        piglin.setDropChance(EquipmentSlot.MAINHAND, toolDropChance);
    }

    private static void mobSetToolDropChance(Mob mob, float chance) {
        ItemStack held = mob.getMainHandItem();
        if (held.is(Items.BOW) || held.getItem() instanceof net.minecraft.world.item.DiggerItem
                || held.getItem() instanceof net.minecraft.world.item.SwordItem
                || held.getItem() instanceof net.minecraft.world.item.AxeItem) {
            mob.setDropChance(EquipmentSlot.MAINHAND, chance);
        }
    }
}
