// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.trait.WielderState;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The off-hand swing (plan 0, dual wield). Vanilla's attack is main-hand: its cooldown, damage and
 * reach are the player's attributes, which carry only the main-hand weapon's modifiers. So the
 * off hand strikes here by its own figures: damage, attack speed and reach read off the off-hand
 * stack's attribute modifiers, a cooldown of its own (game time of the last off-hand swing), a
 * single target picked along the look (no sweep; a trait such as Overhead brings its own), and the
 * blow dealt through a {@link StrikeSource} so traits, perks, drops and wear resolve against the
 * off-hand stack. Server-side; the client key only asks.
 */
public final class OffhandStrike {

    private static final WielderState<Long> LAST = new WielderState<>();
    /** The main fist's own clock, for barehanded mode. */
    private static final WielderState<Long> LAST_MAIN = new WielderState<>();

    private OffhandStrike() {
    }

    /**
     * Whether {@code stack} is an unbroken modular weapon: a blade, mace or spear, or a digging head (war pick, scythe, axe) that hits hard enough
     * to be a weapon ({@link ModularTuning#STANCE_DAMAGE_MIN}). What a hand may strike with here, and what the stance wheel governs.
     */
    public static boolean strikes(ItemStack stack) {
        var design = ModularStacks.build(stack);
        if (design == null || ModularStacks.broken(stack))
            return false;
        String family = WeaponProfile.combat(stack);
        if ("dig".equals(family)) {
            var figures = ModularStacks.figures(stack);
            return figures != null && figures.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.DAMAGE) >= ModularTuning.STANCE_DAMAGE_MIN;
        }
        return "blade".equals(family) || "hammer".equals(family);
    }

    /** A fist strikes: in barehanded mode either hand punches, whatever it holds. */
    public static boolean barehanded(Player player) {
        return Stances.bare(player);
    }

    /** Strikes with the off hand, or in barehanded mode with either fist (the mode ignores what the hands hold). */
    public static void strike(ServerPlayer player, boolean main) {
        boolean bare = Stances.bare(player);
        if (main && !bare)
            return;
        InteractionHand hand = main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (io.github.soundgoodizerfan.feedback.combat.cast.ShieldSurf.holds(player, hand))
            return;
        ItemStack weapon = bare ? ItemStack.EMPTY : player.getOffhandItem();
        if (!(strikes(weapon) || bare) || Wielding.offHandBlocked(player) || player.isSpectator() || player.isUsingItem())
            return;
        long now = player.level().getGameTime();
        double cooldown = cooldownTicks(player, weapon);
        var clock = main ? LAST_MAIN : LAST;
        Long last = clock.get(player.getUUID());
        // A clock stamped in another world (game time restarted lower) would block the hand until this world caught up.
        if (last != null && last > now)
            last = null;
        if (last != null && now - last < cooldown * 0.5)
            return;
        float charge = last == null ? 1f : Mth.clamp((float) ((now - last) / cooldown), 0f, 1f);
        clock.put(player.getUUID(), now);
        player.swing(hand, true);
        if (!bare)
            GripStrain.pay(player, Wielding.strain(player, weapon));

        double reach = stat(weapon, Attributes.ENTITY_INTERACTION_RANGE, 3);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1f).scale(reach));
        var block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS)
            end = block.getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, new AABB(eye, end).inflate(1),
                e -> e != player.getVehicle() && !e.isSpectator() && e.isPickable() && e.isAlive() && !Allies.of(player, e));
        if (hit == null)
            return;
        Entity target = hit.getEntity();
        if (!target.isAttackable() || target.skipAttackInteraction(player))
            return;

        ServerLevel level = player.serverLevel();
        DamageSource source = StrikeSource.of(player.damageSources().playerAttack(player), hand);
        float base = (float) stat(weapon, Attributes.ATTACK_DAMAGE, 1);
        float bonus = EnchantmentHelper.modifyDamage(level, weapon, target, source, base) - base;
        // Vanilla's shield disable asks the attacker's main hand (LivingEntity.canDisableShield), so an off-hand chop answers here:
        // whether the shield takes this blow is read before the hurt, which then returns false.
        Player blocker = target instanceof Player p && player.canHarmPlayer(p) && StyleEffects.has(player, weapon, "chop") && p.isDamageSourceBlocked(source) ? p : null;
        boolean landed = target.hurt(source, base * (0.2f + charge * charge * 0.8f) + bonus * charge);
        if (blocker != null && blocker.isUsingItem()) { // not already brought down by a main-hand chop this tick
            blocker.disableShield();
            Feedback.LOGGER.debug("[style-fx] {} chop disables shield of {}", player.getScoreboardName(), blocker.getScoreboardName());
        }
        if (landed) {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            if (target instanceof LivingEntity living)
                living.knockback(ModularTuning.SWEEP_KNOCKBACK * charge, Mth.sin(yaw), -Mth.cos(yaw));
            if (target instanceof LivingEntity living && StyleEffects.has(player, weapon, "hook"))
                StyleEffects.hook(living, player);
            if (!weapon.isEmpty()) {
                weapon.hurtAndBreak(ModularStacks.cap(weapon, 1), player, EquipmentSlot.OFFHAND);
                ModularStacks.wetUse(weapon, player);
            }
            SoundEvent sound = charge > 0.9f ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), 1f, 1f);
        }
    }

    /** Ticks between this off-hand weapon's strikes: its own attack speed, quickened when both hands wield. */
    public static double cooldownTicks(Player player, ItemStack weapon) {
        return 20 / Math.max(0.1, stat(weapon, Attributes.ATTACK_SPEED, 4)) / (Wielding.dualWielding(player) ? Wielding.DUAL_SPEED : 1.0)
                / Wielding.speedFactor(player, weapon);
    }

    /** {@code base} plus the added values of {@code attribute} in {@code stack}'s own modifiers (the player's attributes hold only the main hand's). */
    private static double stat(ItemStack stack, Holder<Attribute> attribute, double base) {
        double v = base;
        for (ItemAttributeModifiers.Entry e : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers())
            if (e.attribute().equals(attribute))
                v += e.modifier().amount();
        return v;
    }
}
