// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The curved blade: it cuts by being drawn across. A blow lands harder the faster the wielder is moving sideways past
 * the target, {@code per_speed} more for each block a second up to {@code max}; standing still it is a plain blade.
 */
public final class DrawCut implements ModularTrait {

    /** Where the wielder was last tick and how they moved since: a player's own velocity is not known to the server. */
    private record Track(Vec3 at, Vec3 moved) {
    }

    private static final WielderState<Track> TRACK = new WielderState<>();
    /** A step longer than this in a tick is a teleport, not a draw. */
    private static final double STEP_MAX = 1.5;

    @Override
    public void onHeldTick(Player player, ItemStack weapon, Params params) {
        Track last = TRACK.get(player.getUUID());
        Vec3 moved = last == null ? Vec3.ZERO : player.position().subtract(last.at());
        TRACK.put(player.getUUID(), new Track(player.position(), moved.length() > STEP_MAX ? Vec3.ZERO : moved));
    }

    @Override
    public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
        Track track = TRACK.get(attacker.getUUID());
        if (track == null)
            return;
        Vec3 to = event.getEntity().position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
        Vec3 moved = track.moved().multiply(1, 0, 1);
        double side = moved.subtract(to.scale(moved.dot(to))).length() * 20;
        event.setAmount(event.getAmount() * (1f + Math.min(params.get("max", 0.5f), (float) side * params.get("per_speed", 0.1f))));
    }
}
