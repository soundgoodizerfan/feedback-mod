// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import java.util.Map;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * A signature behaviour of an archetype (spec 5.4): how a variant fights rather than what it
 * measures. A trait is one class with every hook defaulting to nothing; a type or variant names it
 * by id in data ({@code trait}, with its numbers in {@code params}) and {@link ModularTraits}
 * dispatches to it when the item is held. A trait owns its own state (a stack of hits, a cooldown)
 * and keeps it off the item where it can, so nothing here needs a new component.
 *
 * <p>Hooks run on the server unless a trait says otherwise; a trait that needs the client (an
 * outline, an animation) sends a payload or implements {@link #client}.
 */
public interface ModularTrait {

    /** The numbers a trait reads, by name, with a default. */
    record Params(Map<String, Float> values) {
        public float get(String name, float fallback) {
            return values.getOrDefault(name, fallback);
        }
    }

    /** A blow the wielder lands with the item held: the damage may be changed through the event. */
    default void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
    }

    /** The wielder began a full swing with the item in the main hand (server); it lands {@code strikeTicks} from now, at something or at air. */
    default void onSwing(net.minecraft.server.level.ServerPlayer player, ItemStack weapon, int strikeTicks, Params params) {
    }

    /** The wielder swung at a block with the item held (server, fires as the swing starts and again while mining). */
    default void onGroundHit(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event, Player player,
                             ItemStack weapon, Params params) {
    }

    /** A machine head made of this lands a blow on {@code target} (a pivot mast's strike): no wielder, so a trait that needs one does nothing here. */
    default void onMachineHit(net.minecraft.server.level.ServerLevel level, LivingEntity target, Params params) {
    }

    /** As {@link #onMachineHit}, told where the machine stands ({@code at}): a trait that works on what is beside the machine overrides this. */
    default void onMachineStrike(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos at, LivingEntity target, Params params) {
        onMachineHit(level, target, params);
    }

    /** The wielder killed something with the item held. */
    default void onKill(LivingDeathEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
    }

    /** The wielder broke a block with the item held. */
    default void onBlockBreak(BlockEvent.BreakEvent event, ItemStack weapon, Params params) {
    }

    /** The item used on a block, before the face's own work (strip, till). */
    default net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context, Params params) {
        return net.minecraft.world.InteractionResult.PASS;
    }

    /** Each tick a player holds the item in the main hand (server side). */
    default void onHeldTick(Player player, ItemStack weapon, Params params) {
    }

    /** The wielder's blow was caught on the target's raised shield. */
    default void onBlockedByTarget(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event, LivingEntity attacker,
                                   ItemStack weapon, Params params) {
    }

    /** A projectile meets this raised shield; true if the trait dealt with it and the hit is called off. */
    default boolean onProjectileOnShield(net.minecraft.world.entity.projectile.Projectile projectile, LivingEntity blocker,
                                         ItemStack shield, Params params) {
        return false;
    }

    /** Use (right click). Pass to leave it to the item's normal behaviour. */
    default InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack weapon, Params params) {
        return InteractionResultHolder.pass(weapon);
    }

    /** How long use can be held, in ticks; 0 for an item that is not held out. */
    default int useDuration(ItemStack weapon, Params params) {
        return 0;
    }

    /** The pose while held out. */
    default UseAnim useAnimation(ItemStack weapon, Params params) {
        return UseAnim.NONE;
    }

    /** Every tick use is held; {@code remaining} counts down from {@link #useDuration}. */
    default void onUseTick(Level level, LivingEntity user, ItemStack weapon, int remaining, Params params) {
    }

    /** Use let go before its duration ran out. */
    default void releaseUsing(ItemStack weapon, Level level, LivingEntity user, int remaining, Params params) {
    }

    // --- worn hooks: an armour piece's trait, run for a wearer; each trait id fires once per wearer ---

    /**
     * The wearer is about to be hurt. Several worn pieces never stack one trait: {@link ModularTraits}
     * calls each trait id once per wearer, on the first piece that has it (head, chest, legs, feet).
     */
    default void onWornHurt(LivingIncomingDamageEvent event, LivingEntity wearer, ItemStack piece, Params params) {
    }

    /** The wearer is hit by a critical blow (before its damage is worked out): the multiplier may be changed through the event. */
    default void onWornCrit(net.neoforged.neoforge.event.entity.player.CriticalHitEvent event, LivingEntity wearer, ItemStack piece, Params params) {
    }

    /** The wearer lands from a fall. */
    default void onWornFall(LivingFallEvent event, LivingEntity wearer, ItemStack piece, Params params) {
    }

    /** The wearer is about to be knocked back. */
    default void onWornKnockback(LivingKnockBackEvent event, LivingEntity wearer, ItemStack piece, Params params) {
    }

    /** A mob works out how well it sees the wearer. */
    default void onWornVisibility(LivingEvent.LivingVisibilityEvent event, LivingEntity wearer, ItemStack piece, Params params) {
    }

    /** Every tick, for a player wearing the piece (server). */
    default void onWornTick(Player wearer, ItemStack piece, Params params) {
    }

    /** The first tick this trait is no longer worn by a player, to undo what {@link #onWornTick} left. */
    default void onWornRemoved(Player wearer) {
    }

    /** The multiple of a projectile's damage this trait gives ({@code fullDraw}: a bow drawn all the way); what {@link #onArrow} applies, so the Blueprint Table reads the same figure. */
    default float shotDamage(Params params, boolean fullDraw) {
        return 1f;
    }

    /** The mobs a projectile of this trait passes through; as {@link #shotDamage}. */
    default int shotPierce(Params params, boolean fullDraw) {
        return 0;
    }

    /** A projectile the weapon has just made, before it is shot (ranged weapons): its damage and piercing may be set. */
    default void onArrow(net.minecraft.world.entity.projectile.AbstractArrow arrow, ItemStack weapon, Params params) {
    }

    /** A projectile the weapon fired is about to hurt something; the damage may be changed through the event. */
    default void onArrowHit(LivingIncomingDamageEvent event, net.minecraft.world.entity.projectile.AbstractArrow arrow,
                            ItemStack weapon, Params params) {
    }

    /** A crossbow has just been loaded by a player (server). */
    default void onLoaded(net.minecraft.server.level.ServerPlayer player, ItemStack weapon, Params params) {
    }

    /** The wielder's shield is being tested against a blow (run after the shield's own capacity is applied). */
    default void onShieldBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event, LivingEntity blocker,
                               ItemStack shield, Params params) {
    }

    // --- a gun's hooks (spec 8.4): a gun is a tool type, so its mechanisms are traits like any other ---

    /**
     * Reshape a gun's baked figures, once, when it is baked against a round (or at the reference load): pure, so
     * the spec sheet and the shot agree. A bolt lockup rates a stronger chamber, a gas port costs heat.
     */
    default io.github.soundgoodizerfan.feedback.weapon.GunFigures gunBaked(io.github.soundgoodizerfan.feedback.weapon.GunFigures f,
                                                                           io.github.soundgoodizerfan.feedback.weapon.GunSpec spec, Params params) {
        return f;
    }

    /**
     * Reshape a gun's figures for this shooter at this shot (spread, kick), on both sides, so the client predicts
     * what the server fires: braced fire, an open bolt's first shot.
     */
    default io.github.soundgoodizerfan.feedback.weapon.GunFigures gunAimed(Player shooter, ItemStack gun,
                                                                           io.github.soundgoodizerfan.feedback.weapon.GunFigures f, Params params) {
        return f;
    }

    /** A shot has left the muzzle (server): after the figures were resolved, the hazard booked and the shot launched. */
    default void gunFired(net.minecraft.server.level.ServerPlayer shooter, ItemStack gun,
                          io.github.soundgoodizerfan.feedback.weapon.GunFigures f, Params params) {
    }

    /** The gun has been loaded (server): a round put in a feed, or a magazine swapped. */
    default void gunReloaded(Player shooter, ItemStack gun, Params params) {
    }

    /** A round fired from the gun has hit: where, what (null for a block) and the energy it had left (server). */
    default void gunRoundLanded(net.minecraft.server.level.ServerLevel level, Player shooter, ItemStack gun,
                                net.minecraft.world.phys.Vec3 at, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity hit,
                                float energy, Params params) {
    }

    /** How much longer or shorter a reload takes with this trait: a belt is a long reload. */
    /** As {@link #gunReloadMult(Params)} for a trait that reads the gun's own parts (a feed way's metal). */
    default float gunReloadMult(net.minecraft.world.item.ItemStack gun, Params params) {
        return gunReloadMult(params);
    }

    default float gunReloadMult(Params params) {
        return 1f;
    }

    /** Called once on the client at setup, for a trait with a client side (renderers, key handling). */
    default void client() {
    }
}
