// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Exo strut legs (armour, legs): long levers lengthen the stride. The wearer walks {@code speed} faster (a share of walking speed) and
 * steps up {@code step} blocks more, while the legs are worn; the cost is the frame's own slowness figure, which a servo takes off.
 * Worn: counts once.
 */
public final class Stride implements ModularTrait {

    private static final ResourceLocation SPEED = io.github.soundgoodizerfan.feedback.Feedback.id("stride_speed"),
            STEP = io.github.soundgoodizerfan.feedback.Feedback.id("stride_step");

    @Override
    public void onWornTick(Player wearer, ItemStack piece, Params params) {
        set(wearer.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, params.get("speed", 0.1f), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(wearer.getAttribute(Attributes.STEP_HEIGHT), STEP, params.get("step", 0.4f), AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public void onWornRemoved(Player wearer) {
        remove(wearer.getAttribute(Attributes.MOVEMENT_SPEED), SPEED);
        remove(wearer.getAttribute(Attributes.STEP_HEIGHT), STEP);
    }

    private static void set(AttributeInstance a, ResourceLocation id, float amount, AttributeModifier.Operation op) {
        if (a != null && (a.getModifier(id) == null || a.getModifier(id).amount() != amount)) {
            a.removeModifier(id);
            a.addTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    private static void remove(AttributeInstance a, ResourceLocation id) {
        if (a != null)
            a.removeModifier(id);
    }
}
