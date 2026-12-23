// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of the Hold effect: friction coupling. {@code clamp} on a
 * tool's grip keeps it from being thrown out of the hand (a clamp that is also hot keeps burning, through the ordinary
 * hot-contact hazard); {@code limber} on a legging lining lets the wearer crouch faster. Armour that cannot be taken off
 * and a clamp on swapping slots are not built: NeoForge has no clean hook for either.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class HoldKinds {

    /** Sneaking speed added per level of limber (base is 0.3). [OPEN] until played */
    private static final double LIMBER_PER_LEVEL = 0.1, STIFF_LEAST = 0.15;

    private static final ResourceLocation LIMBER = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "hold_limber");

    /** Chance per landed blow, per level of slip, that the weapon leaves the wielder's hand. [OPEN] until played */
    private static final float SLIP_PER_LEVEL = 0.04f;

    private HoldKinds() {
    }

    public static void register() {
        // Hold- on a handle: a loose grip can lose the weapon, which makes it half a curse. A clamp elsewhere still wins (the toss is cancelled).
        AttunementKinds.onStrike("slip", HoldKinds::slip);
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

    /** Whether {@code stack} is clamped or stuck to the hand that holds it, so nothing takes it out. */
    public static boolean fast(ItemStack stack) {
        return TideKinds.level(stack, "clamp") > 0 || TideKinds.level(stack, "stick_wielder") > 0;
    }

    /** A clamped tool does not leave the hand by a toss; vanilla hands the stack back to the inventory. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (fast(event.getEntity().getItem()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0)
            return;
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        // Stiff, the flip of limber: a legging lining that crouches slower. Never below a share of the base speed.
        TideKinds.sync(player, Attributes.SNEAKING_SPEED, LIMBER,
                Math.max(-STIFF_LEAST, (TideKinds.level(legs, "limber") - TideKinds.level(legs, "stiff")) * LIMBER_PER_LEVEL));
    }
}
