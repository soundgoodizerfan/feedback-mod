// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/** Back to Back: an ally close by, or a solid wall behind, adds to the mass a {@link Brace} and a knockback are weighed against. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BackToBack {

    private BackToBack() {
    }

    private static float mass(LivingEntity e) {
        return BodyMass.of(e) + BodyMass.worn(e);
    }

    /** Mu that stand with {@code p}: the heaviest ally close by, else the fighter's own again off a wall; 0 for neither. */
    static float support(ServerPlayer p) {
        if (!Skills.unlocked(p, SkillKey.BACK_TO_BACK))
            return 0f;
        float best = 0f;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RallyTuning.BACK_REACH),
                e -> e != p && e.isAlive() && !e.isSpectator() && Allies.of(p, e)))
            best = Math.max(best, mass(e));
        if (best > 0f)
            return best;
        Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-RallyTuning.WALL_REACH);
        AABB box = p.getBoundingBox();
        AABB torso = new AABB(box.minX, box.minY + p.maxUpStep() + 0.05, box.minZ, box.maxX, box.maxY, box.maxZ).move(back);
        return p.level().getBlockCollisions(p, torso).iterator().hasNext() ? mass(p) : 0f;
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        float with = support(p);
        if (with > 0f)
            event.setStrength(event.getStrength() * mass(p) / (mass(p) + with));
    }
}
