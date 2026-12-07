// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Exo talons (armour, boots): the hobnails' bite ({@link Hobnails}, same params, so ice does not carry the wearer and mobs hear the
 * claws), and a hold on a wall: a sneaking wearer pressed against a wall face in the air stops falling, and climbs at
 * {@code climb} blocks a tick while pushing forward. A powered suit pays the hold from its battery; with no power the claws wear {@code wear} points a second held on. Worn: counts once.
 */
public final class Talons implements ModularTrait {

    private static final Hobnails BITE = new Hobnails();

    @Override
    public void onWornTick(Player wearer, ItemStack piece, Params params) {
        BITE.onWornTick(wearer, piece, params);
        if (wearer.onGround() || !wearer.isShiftKeyDown() || !wearer.horizontalCollision || wearer.isInWater())
            return;
        Vec3 v = wearer.getDeltaMovement();
        wearer.setDeltaMovement(v.x, wearer.zza > 0f ? params.get("climb", 0.12f) : 0.0, v.z);
        wearer.fallDistance = 0f;
        wearer.hurtMarked = true;
        if (!io.github.soundgoodizerfan.feedback.suit.SuitServer.draw(wearer, io.github.soundgoodizerfan.feedback.suit.SuitTuning.TALON_HOLD_DRAW)
                && wearer.tickCount % 20 == 0)
            piece.hurtAndBreak(ModularStacks.cap(piece, (int) params.get("wear", 1f)), wearer, ((ArmorItem) piece.getItem()).getEquipmentSlot());
    }

    @Override
    public void onWornVisibility(LivingEvent.LivingVisibilityEvent event, LivingEntity wearer, ItemStack piece, Params params) {
        BITE.onWornVisibility(event, wearer, piece, params);
    }
}
