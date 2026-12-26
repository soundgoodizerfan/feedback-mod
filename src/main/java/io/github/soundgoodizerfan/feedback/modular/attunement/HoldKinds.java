// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Free and Hold: loose against locked. A free face may shake what the target holds out of its hand
 * ({@code loosen}), a holding one stops it where it stands for a moment ({@code grab}), not again until {@link #GRAB_REARM} has passed; a
 * plate does the same to whoever strikes the wearer ({@code *_attacker}). On a grip {@code loose_wielder} swings faster and lands lighter,
 * {@code locked_wielder} slower and heavier, and a gun kicks the hand more or less. {@code limber} and {@code stiff} on a legging lining
 * crouch faster and slower. {@code slick_wielder} (Glaze) may slip out of the hand, {@code stick_wielder} (Cling) cannot leave it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class HoldKinds {

    /** Sneaking speed added per level of limber (base is 0.3). [OPEN] until played */
    private static final double LIMBER_PER_LEVEL = 0.1, STIFF_LEAST = 0.15;

    private static final ResourceLocation LIMBER = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "hold_limber");

    /** Chance per landed blow, per level of slip, that the weapon leaves the wielder's hand. [OPEN] until played */
    private static final float SLIP_PER_LEVEL = 0.04f;

    /** Chance per level that a blow shakes the held thing out of a hand. [OPEN] until played */
    private static final float LOOSEN_PER_LEVEL = 0.05f;
    /** Ticks a level of grab holds, the most, and how long before the same body can be held again. [OPEN] until played */
    private static final int GRAB_TICKS_PER_LEVEL = 5, GRAB_MOST = 20, GRAB_REARM = 60;
    private static final String GRAB_TAG = "feedback_grabbed_until";
    /** Swing speed, blow and gun strain a level of a loose or locked grip shifts, and the most of each. [OPEN] until played */
    private static final float GRIP_SPEED_PER_LEVEL = 0.1f, GRIP_BLOW_PER_LEVEL = 0.075f, GRIP_KICK_PER_LEVEL = 0.1f, GRIP_MOST = 0.4f;
    private static final ResourceLocation SWING = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "hold_swing");

    private HoldKinds() {
    }

    public static void register() {
        AttunementKinds.onStrike("loosen", (event, a) -> loosen(event.getEntity(), a.level(), a.sure()));
        AttunementKinds.onStruck("loosen_attacker", (attacker, a) -> loosen(attacker, a.level(), a.sure()));
        AttunementKinds.onStrike("grab", (event, a) -> grab(event.getEntity(), a.level()));
        AttunementKinds.onStruck("grab_attacker", (attacker, a) -> grab(attacker, a.level()));
        AttunementKinds.onStrike("loose_wielder", (event, a) -> weigh(event, -a.level()));
        AttunementKinds.onStrike("locked_wielder", (event, a) -> weigh(event, a.level()));
        AttunementKinds.onStrike("slick_wielder", HoldKinds::slip);
    }

    private static void slip(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event,
            io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.Attunement a) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.getRandom().nextFloat() >= a.level() * SLIP_PER_LEVEL)
            return;
        InteractionHand hand = StrikeSource.hand(player, StrikeSource.weapon(player, event.getSource()));
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && player.drop(held.copy(), false) != null)
            player.setItemInHand(hand, ItemStack.EMPTY);
    }

    /** What {@code body} holds may fall from its hand, unless it is stuck there or a vambrace or lanyard keeps it; nothing keeps it from a {@code sure} blow. */
    private static void loosen(LivingEntity body, int level, boolean sure) {
        ItemStack held = body.getMainHandItem();
        if (held.isEmpty() || body.getRandom().nextFloat() >= level * LOOSEN_PER_LEVEL 
                || !sure && (fast(held, body) || io.github.soundgoodizerfan.feedback.modular.trait.Vambrace.resistsDisarm(body)))
            return;
        body.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(body.level(), body.getX(), body.getEyeY() - 0.3, body.getZ(), held);
        drop.setPickUpDelay(disarmTicks(body));
        body.level().addFreshEntity(drop);
        RecallKinds.comeBack(drop, body);
    }

    /** Ticks before a thing knocked out of {@code body}'s hand can be picked up: fewer the better the glove (and a powered hand) grips, none at a perfect grip. */
    public static int disarmTicks(LivingEntity body) {
        return Math.round(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.DISARM_PICKUP_TICKS
                * (1f - io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.grip(body)));
    }

    private static void grab(LivingEntity body, int level) {
        long now = body.level().getGameTime();
        if (now < body.getPersistentData().getLong(GRAB_TAG))
            return;
        body.getPersistentData().putLong(GRAB_TAG, now + GRAB_REARM);
        body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(GRAB_MOST, level * GRAB_TICKS_PER_LEVEL), 6));
    }

    /** A blow by hand from a locked grip (positive) lands heavier, from a loose one lighter. */
    private static void weigh(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event, int level) {
        if (event.getSource().isDirect() && !io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet())
            event.setAmount(event.getAmount() * (1f + Math.max(-GRIP_MOST, Math.min(GRIP_MOST, level * GRIP_BLOW_PER_LEVEL))));
    }

    /** How much further round, and how much harder on everything but the one struck, a level of a loose grip lets a swing carry. [OPEN] until played */
    private static final float CARRY_PER_LEVEL = 0.15f;

    /** The multiple of a swing's width, and of what it does to those beside its target, in a loose grip. */
    public static float carry(ItemStack weapon, LivingEntity wielder) {
        return 1f + CARRY_PER_LEVEL * TideKinds.level(weapon, "loose_wielder", wielder);
    }

    /** The share of a shot's strain that reaches the hand: a locked grip takes some up, a loose one lets more through. */
    public static float gripKick(ItemStack gun, LivingEntity shooter) {
        return 1f - Math.max(-GRIP_MOST, Math.min(GRIP_MOST, (TideKinds.level(gun, "locked_wielder", shooter) - TideKinds.level(gun, "loose_wielder", shooter)) * GRIP_KICK_PER_LEVEL));
    }

    /** Whether {@code stack} is stuck to the hand that holds it, so nothing takes it out. */
    public static boolean fast(ItemStack stack, LivingEntity holder) {
        return TideKinds.level(stack, "stick_wielder", holder) > 0;
    }

    /** A stuck tool does not leave the hand by a toss; vanilla hands the stack back to the inventory. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (fast(event.getEntity().getItem(), event.getPlayer()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 5 != 0)
            return;
        ItemStack held = player.getMainHandItem();
        TideKinds.sync(player, Attributes.ATTACK_SPEED, SWING, Math.max(-GRIP_MOST, Math.min(GRIP_MOST,
                (TideKinds.level(held, "loose_wielder", player) - TideKinds.level(held, "locked_wielder", player)) * GRIP_SPEED_PER_LEVEL)),
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        // Stiff, the flip of limber: a legging lining that crouches slower. Never below a share of the base speed.
        TideKinds.sync(player, Attributes.SNEAKING_SPEED, LIMBER,
                Math.max(-STIFF_LEAST, (TideKinds.level(legs, "limber", player) - TideKinds.level(legs, "stiff", player)) * LIMBER_PER_LEVEL));
    }
}
