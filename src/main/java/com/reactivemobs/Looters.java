package com.reactivemobs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

/**
 * If a humanoid mob kills a player, it grabs their best armor (and best melee weapon, except
 * skeletons) and wears it. It glows for 10 minutes and always drops the stolen gear when killed,
 * so the player can win it back. Never in the End, never with keepInventory.
 */
@EventBusSubscriber(modid = ReactiveMobs.MODID)
public final class Looters {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private static boolean canLoot(Mob m) {
        return m instanceof Zombie || m instanceof AbstractSkeleton
                || m instanceof AbstractPiglin || m instanceof Vindicator;
    }

    private static float protection(ItemStack s) {
        return s.getItem() instanceof ArmorItem a ? a.getDefense() + a.getToughness() : 0f;
    }

    private static float attackDamage(ItemStack stack) {
        float[] damage = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage[0] += (float) modifier.amount();
        });
        return damage[0];
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level) || level.dimension() == Level.END) return;
        if (!(event.getSource().getEntity() instanceof Mob mob) || !canLoot(mob)) return;
        if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        boolean took = false;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack theirs = player.getItemBySlot(slot);
            if (theirs.isEmpty() || protection(theirs) <= protection(mob.getItemBySlot(slot))) continue;
            player.setItemSlot(slot, ItemStack.EMPTY);
            mob.setItemSlot(slot, theirs);
            // 2.0F is vanilla's "always drops" value; 1.0F still needs a recent player hit.
            mob.setDropChance(slot, 2.0f);
            took = true;
        }

        if (!(mob instanceof AbstractSkeleton)) {
            int bestSlot = -1;
            float bestDmg = 0f;
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                ItemStack candidate = player.getInventory().items.get(i);
                Item it = candidate.getItem();
                float d = it instanceof SwordItem || it instanceof AxeItem ? attackDamage(candidate) : 0f;
                if (d > bestDmg) { bestDmg = d; bestSlot = i; }
            }
            if (bestSlot >= 0) {
                ItemStack weapon = player.getInventory().items.get(bestSlot);
                player.getInventory().setItem(bestSlot, ItemStack.EMPTY);
                mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
                mob.setDropChance(EquipmentSlot.MAINHAND, 2.0f);
                took = true;
            }
        }

        if (took) {
            mob.setCanPickUpLoot(true);
            mob.setPersistenceRequired();
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 60 * 10, 0, false, false));
        }
    }
}
