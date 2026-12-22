// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.combat.cast.PointBlank;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;


import io.github.soundgoodizerfan.feedback.combat.skill.Skills;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The skill riders that read a gun's own figures: Point blank, Planted's cooler spread; and what counts as braced on terrain. */
public final class GunFu {

    private GunFu() {
    }

    // --- terrain reads -------------------------------------------------------------------------

    /** Whether {@code p} is braced against terrain: crouched against a block, or in the air against a wall (a wall kick). */
    public static boolean braced(Player p) {
        if (p.horizontalCollision && (p.isCrouching() || !p.onGround()))
            return true;
        if (!p.isCrouching())
            return false;
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-6)
            return false;
        Vec3 at = p.position().add(look.normalize().scale(0.8)).add(0, 0.5, 0);
        return !p.level().getBlockState(BlockPos.containing(at)).getCollisionShape(p.level(), BlockPos.containing(at)).isEmpty();
    }

    /** The barrel heat fraction the spread reads: a Planted shooter who is braced keeps only a share of the bloom. */
    public static float bloomHeat(LivingEntity shooter, float heat) {
        return shooter instanceof Player p && Skills.unlocked(p, SkillKey.PLANTED) && FightStates.braced(p) ? heat * GunFuTuning.BRACED_HEAT_KEEP : heat;
    }

    // --- on a shot -------------------------------------------------------------------------------

    /** A bullet of {@code impulse} (kg m/s) from {@code shooter} has hurt {@code target}. */
    public static void bulletHit(ServerLevel level, LivingEntity shooter, Entity target, float impulse) {
        if (shooter instanceof ServerPlayer p && target instanceof LivingEntity living)
            PointBlank.hit(p, living, new Work(impulse * GunFuTuning.MUZZLE_JOULES_PER_IMPULSE));
    }
}
