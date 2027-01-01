// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.suit.PumpDrive;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Cold Barrel: until the fighter's combo drops, every hit draws heat off the gun in their hand and leaves it in the suit. */
final class ColdBarrel {

    private static final Streak STREAK = new Streak(ColdBarrel::step, p -> CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BEACON_DEACTIVATE, 0.4f, 1.8f));

    private ColdBarrel() {
    }

    static boolean act(ServerPlayer p) {
        if (!(p.getMainHandItem().getItem() instanceof GunItem))
            return Casts.refuse(p, "pump_gun");
        PumpDrive d = Pumps.drive(p, SkillKey.COLD_BARREL);
        if (d == null)
            return false;
        STREAK.start(p);
        CastFx.gather(p.serverLevel(), hand(p), CastFx.ICE, 0.7f, 8);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BEACON_ACTIVATE, 0.6f, 1.9f);
        return true;
    }

    private static Vec3 hand(ServerPlayer p) {
        return p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.3, 0);
    }

    private static boolean step(ServerPlayer p) {
        ItemStack gun = p.getMainHandItem();
        PumpDrive d = PumpDrive.of(p);
        if (d == null)
            return false;
        if (!(gun.getItem() instanceof GunItem))
            return true;
        float at = ItemHeat.get(gun, p.level()).value(), over = at - AmbientTable.at(p.level()).value();
        if (over <= 1f)
            return true;
        float drawn = over * Math.min(0.9f, PumpTuning.BARREL_SHARE * d.power());
        // stamped as a shot stamps it: ItemHeat.set drops what is under the warm line, and a gun's heat builds up from there
        gun.set(FDataComponents.TEMPERATURE.get(), at - drawn);
        gun.set(FDataComponents.HEATED_AT.get(), p.level().getGameTime());
        d.run(p, PumpTuning.BARREL_EU);
        PumpDrive.store(p, new Tu(drawn * PumpTuning.BARREL_SUIT));
        Vec3 h = hand(p);
        p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, h.x, h.y, h.z, 4, 0.1, 0.1, 0.1, 0.01);
        Feedback.LOGGER.info("[barrel] {}: {} to {} Tu", p.getScoreboardName(), at, at - drawn);
        return true;
    }
}
