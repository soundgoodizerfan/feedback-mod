// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** What the casts of a dispenser share. */
final class Dosers {

    private Dosers() {
    }

    /** Whether {@code p}'s dispenser can run to cast {@code cast}; says so if not. */
    static boolean ready(ServerPlayer p, String cast) {
        if (DoserDrive.ready(p))
            return true;
        p.displayClientMessage(Component.translatable("message.feedback.cast_refused.doser_power", Component.translatable("skill.feedback.move." + cast)), true);
        return false;
    }

    /** Whether {@code p} has a potion the dispenser can use; says so if not. */
    static boolean stocked(ServerPlayer p) {
        return Vials.has(p) || Casts.refuse(p, "doser_empty");
    }

    /** {@code n} wisps of {@code fluid} round {@code at}. */
    static void wisps(ServerPlayer p, Vec3 at, FluidStack fluid, int n, double spread) {
        p.serverLevel().sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | PotionSpray.colour(fluid)), at.x, at.y, at.z, n, spread, spread * 0.5, spread, 0.0);
    }
}
