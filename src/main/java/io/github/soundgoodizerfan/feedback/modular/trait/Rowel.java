// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Rowelled spurs: a mount urged forward goes {@code urge} faster; the wheels clink, so mobs notice the wearer
 * {@code visibility_mult} as readily, and snag the rungs of a ladder ({@code client/combat/RowelClient}).
 */
public final class Rowel implements ModularTrait {

    private static final ResourceLocation URGE = io.github.soundgoodizerfan.feedback.Feedback.id("rowel_urge");

    @Override
    public void onWornTick(Player wearer, ItemStack piece, Params params) {
        if (!(wearer.getVehicle() instanceof LivingEntity mount))
            return;
        var speed = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null)
            return;
        boolean urged = wearer.zza > 0f;
        if (urged && !speed.hasModifier(URGE))
            speed.addTransientModifier(new AttributeModifier(URGE, params.get("urge", 0.3f), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else if (!urged)
            speed.removeModifier(URGE);
    }

    @Override
    public void onWornVisibility(LivingEvent.LivingVisibilityEvent event, LivingEntity wearer, ItemStack piece, Params params) {
        event.modifyVisibility(params.get("visibility_mult", 1.15f));
    }
}
