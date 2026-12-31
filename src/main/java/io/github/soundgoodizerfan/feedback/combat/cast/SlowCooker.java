// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Slow Cooker, held: the coil's field is kept on one body, and the metal it wears heats as a charge does in an induction furnace. The burn climbs
 * while it is held and goes on for a little after, for as long as the metal is worn: what a body takes off no longer burns it.
 */
final class SlowCooker {

    static final Casts.Hold HOLD = new Casts.Hold(CoilTuning.COOK_DRAIN, SlowCooker::tick, SlowCooker::drop);

    /** A field on a body: whose body, the ticks it has been held, and those since it was last in sight. */
    private static final class Pot {
        final LivingEntity body;
        int held, lost;
        /** The coil's, as it last was. */
        float power;

        Pot(LivingEntity body) {
            this.body = body;
        }

        float heat() {
            return Mth.clamp((float) held / CoilTuning.COOK_TICKS, 0f, 1f);
        }
    }

    private static final Transient<Pot> POTS = Transient.create();

    private SlowCooker() {
    }

    private static double reach(CoilDrive c) {
        return CoilTuning.COOK_REACH * c.reach();
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.SLOW_COOKER, false);
        if (c == null)
            return false;
        LivingEntity t = Casts.ahead(p, reach(c), CoilTuning.COOK_AIM);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "coil_aim");
        if (Coils.heats(t) <= 0f || Unmoved.on(t))
            return Casts.refuse(p, "coil_bare");
        POTS.put(p.getUUID(), new Pot(t));
        CastFx.sound(p.serverLevel(), p.position(), FSounds.MACHINE_ELECTROMAGNET_HUM.get(), 1f, 1.4f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Pot pot = POTS.get(p.getUUID());
        CoilDrive c = CoilDrive.of(p, false);
        if (pot == null || c == null || Lines.busy(p) || !p.isAlive() || !pot.body.isAlive() || pot.body.level() != p.level() || pot.held >= CoilTuning.COOK_TICKS) {
            drop(p);
            return false;
        }
        LivingEntity t = pot.body;
        Vec3 to = t.getBoundingBox().getCenter().subtract(p.getEyePosition());
        boolean on = to.length() <= reach(c) + 1 && to.normalize().dot(p.getLookAngle()) >= CoilTuning.COOK_AIM && p.hasLineOfSight(t);
        pot.lost = on ? 0 : pot.lost + 1;
        if (pot.lost > CoilTuning.COOK_LOST || Unmoved.on(t)) {
            drop(p);
            return false;
        }
        c.run(p, CoilTuning.COOK_EU);
        pot.power = Math.min(1f, c.power());
        if (!on)
            return true;
        pot.held++;
        if (pot.held % CoilTuning.COOK_EVERY == 0)
            burn(p, t, pot.heat(), pot.power);
        if (pot.held % 4 == 0)
            CastFx.line(p.serverLevel(), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1.2, 0), t.getBoundingBox().getCenter(), 1.2);
        return true;
    }

    private static void drop(ServerPlayer p) {
        Pot pot = POTS.get(p.getUUID());
        POTS.remove(p.getUUID());
        if (pot != null && pot.held > 0)
            linger(p, pot.body, pot.heat(), pot.power, CoilTuning.COOK_LINGER);
    }

    /** The metal goes on burning while it cools, {@code left} more times. */
    private static void linger(ServerPlayer p, LivingEntity t, float heat, float power, int left) {
        if (left > 0)
            Casts.later(p, CoilTuning.COOK_EVERY, () -> {
                if (t.isAlive() && t.level() == p.level() && burn(p, t, heat * left / CoilTuning.COOK_LINGER, power))
                    linger(p, t, heat, power, left - 1);
            });
    }

    /** One burn from metal at {@code heat} (0 to 1). @return false when there is no metal on it to burn it */
    private static boolean burn(ServerPlayer p, LivingEntity t, float heat, float power) {
        float metal = Coils.heats(t);
        if (metal <= 0f)
            return false;
        float hurt = Mth.lerp(heat, CoilTuning.COOK_LEAST, CoilTuning.COOK_MOST) * CoilTuning.COOK_EVERY / 20f * metal * power;
        t.invulnerableTime = 0;
        t.hurt(Hazards.source(t.level(), Hazards.COOKED, p), hurt);
        t.invulnerableTime = 0;
        Vec3 c = t.getBoundingBox().getCenter();
        p.serverLevel().sendParticles(heat > 0.5f ? ParticleTypes.FLAME : ParticleTypes.SMOKE, c.x, c.y, c.z, 4, t.getBbWidth() / 3, t.getBbHeight() / 4, t.getBbWidth() / 3, 0.01);
        Feedback.LOGGER.info("[cooker] {} on {}: metal {}, heat {}, {} hurt", p.getScoreboardName(), t.getName().getString(), metal, heat, hurt);
        return true;
    }
}
