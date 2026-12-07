// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Cowl (helmet, band trait of the hood's {@code neck} axis): a hood that drops over the neck and shoulders hides the wearer, so mobs judge
 * them {@code visibility_mult} as visible, and the heavy cloth costs a little pace: movement speed is scaled by {@code speed_mult} (a steady
 * movement-speed modifier, replaced when the band changes and removed when the piece comes off). Worn: counts once.
 */
public final class Cowl implements ModularTrait {

    private static final ResourceLocation PACE = Feedback.id("cowl_pace");

    @Override
    public void onWornVisibility(LivingEvent.LivingVisibilityEvent event, LivingEntity wearer, ItemStack piece, Params params) {
        event.modifyVisibility(params.get("visibility_mult", 0.85f));
    }

    @Override
    public void onWornTick(Player wearer, ItemStack piece, Params params) {
        AttributeInstance speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null)
            return;
        double slow = params.get("speed_mult", 1f) - 1f;
        AttributeModifier now = speed.getModifier(PACE);
        if (now != null && now.amount() == slow)
            return;
        speed.removeModifier(PACE);
        if (slow != 0)
            speed.addTransientModifier(new AttributeModifier(PACE, slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public void onWornRemoved(Player wearer) {
        AttributeInstance speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.removeModifier(PACE);
    }
}
