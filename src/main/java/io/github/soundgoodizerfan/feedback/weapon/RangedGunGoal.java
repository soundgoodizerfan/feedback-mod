// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

/**
 * A skeleton using the gun it holds, through {@link GunUse} (the same piece a village guard uses): line of sight inside the gun's
 * effective range, aiming high by the drop, facing the shot, a per-shot aim error, a round a beat reloaded from its spares, bursts
 * and rests read from the gun, and the shot itself {@link GunShots#triggerMob}. Spread is the gun's own times a mob's stance
 * ({@link GunTuning#SKELETON_GUN_STANCE}). With nothing in the gun and nothing spare the goal stops and the vanilla goals take over
 * (no reload loop). It sits ahead of the melee goal vanilla adds for a skeleton that holds no bow.
 */
public final class RangedGunGoal extends Goal {

    private final AbstractSkeleton mob;
    private final GunUse use = new GunUse(SoundSource.HOSTILE, "skeleton");
    private final GunUse.Rounds spares = new GunUse.Rounds() {
        @Override
        public int count() {
            return ArmedSkeletons.spares(mob);
        }

        @Override
        public Cartridge take() {
            return ArmedSkeletons.takeSpare(mob);
        }
    };

    public RangedGunGoal(AbstractSkeleton mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        ItemStack gun = mob.getMainHandItem();
        return target != null && target.isAlive() && GunUse.usable(gun) && (GunAmmo.count(gun) > 0 || ArmedSkeletons.spares(mob) > 0);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
        use.reset();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || !(mob.level() instanceof ServerLevel level))
            return;
        ItemStack gun = mob.getMainHandItem();
        GunSpec design = GunSpec.of(gun).orElse(null);
        if (design == null)
            return;
        long now = level.getGameTime();
        double flat = Math.sqrt(mob.distanceToSqr(target.getX(), mob.getY(), target.getZ()));
        boolean sees = mob.getSensing().hasLineOfSight(target);
        mob.getLookControl().setLookAt(target, 30f, 30f);
        if (sees && flat <= use.range(design))
            mob.getNavigation().stop();
        else
            mob.getNavigation().moveTo(target, 1.0);
        if (!use.reload(level, mob, gun, design, now, spares))
            use.aimFire(level, mob, target, gun, design, now, sees, flat, null);
    }
}
