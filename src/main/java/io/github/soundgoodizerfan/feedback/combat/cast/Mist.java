// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Mist: one bottle, split evenly between the fighter and every ally near. */
final class Mist {

    private Mist() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.MIST) || !Dosers.stocked(p))
            return false;
        List<LivingEntity> all = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(Casts.reach(p, DoserTuning.MIST_REACH)),
                e -> e != p && e.isAlive() && !e.isSpectator() && Allies.of(p, e) && p.hasLineOfSight(e)));
        all.add(p);
        if (!DoserDrive.run(p, DoserTuning.BOTTLE_EU))
            return false;
        FluidStack bottle = Vials.whole(p);
        int each = Math.max(1, bottle.getAmount() / all.size());
        for (LivingEntity e : all) {
            PotionSpray.body(p.serverLevel(), p, e, bottle, each);
            Vec3 at = e.getBoundingBox().getCenter();
            Dosers.wisps(p, at, bottle, 14, 0.5);
            CastFx.gather(p.serverLevel(), at, PotionSpray.colour(bottle), 0.8f, 8);
        }
        PotionSpray.landing(p.serverLevel(), p, p.position(), bottle, bottle.getAmount());
        CastFx.pulse(p.serverLevel(), p.position().add(0, 1, 0), Vec3.ZERO, PotionSpray.colour(bottle), (float) DoserTuning.MIST_REACH, 12);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_MEND.get(), 0.8f, 1.2f);
        Feedback.LOGGER.info("[mist] {}: {} mB each to {}", p.getScoreboardName(), each, all.size());
        return true;
    }
}
