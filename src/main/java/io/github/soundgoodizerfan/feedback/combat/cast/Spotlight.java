// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Spotlight: a beam where the fighter looks. A foe in it is blinded while in it, and shows outlined to the fighter's side. */
final class Spotlight {

    private static final class Lamp {
        final Glow glow = new Glow();
        List<ServerPlayer> side = List.of();
        int age;
    }

    private static final Map<UUID, Lamp> LAMPS = new HashMap<>();

    static final Casts.Hold HOLD = new Casts.Hold(ShowTuning.SPOT_DRAIN, Spotlight::tick, Spotlight::letGo);

    private Spotlight() {
    }

    static boolean act(ServerPlayer p) {
        LAMPS.put(p.getUUID(), new Lamp());
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.6f, 1.8f);
        Feedback.LOGGER.info("[spotlight] {} shines", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Lamp lamp = LAMPS.get(p.getUUID());
        if (lamp == null)
            return false;
        if (!Features.has(p, "lamp")) {
            letGo(p);
            return false;
        }
        if (lamp.age++ % ShowTuning.SPOT_EVERY != 0)
            return true;
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var wall = lv.clip(new ClipContext(eye, eye.add(look.scale(ShowTuning.SPOT_LENGTH)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        double length = wall.getType() == HitResult.Type.MISS ? ShowTuning.SPOT_LENGTH : wall.getLocation().distanceTo(eye);
        List<LivingEntity> caught = new ArrayList<>();
        for (LivingEntity e : Casts.near(p, eye.add(look.scale(length / 2)), length / 2 + 2)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look);
            if (along < 0 || along > length || to.subtract(look.scale(along)).length() > ShowTuning.SPOT_WIDE + e.getBbWidth() / 2 || !p.hasLineOfSight(e))
                continue;
            caught.add(e);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ShowTuning.SPOT_BLIND));
            FightStates.put(e, FightState.DISORDERED, ShowTuning.SPOT_BLIND, p);
            Disorder.note(p, e, Disorder.Kind.BLINDED);
            if (e instanceof Mob m)
                m.setTarget(null);
            StateMoves.land(p, SkillKey.SPOTLIGHT, e);
        }
        lamp.side = lv.players().stream().filter(o -> o == p || Allies.of(p, o)).toList();
        lamp.glow.show(lamp.side, caught);
        for (double d = 1; d < length; d += 1.5) {
            Vec3 at = eye.add(look.scale(d)).add(0, -0.25, 0);
            lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.08 * d / 3, 0.08 * d / 3, 0.08 * d / 3, 0);
        }
        return true;
    }

    private static void letGo(ServerPlayer p) {
        Lamp lamp = LAMPS.remove(p.getUUID());
        if (lamp != null)
            lamp.glow.show(lamp.side, List.of());
    }
}
