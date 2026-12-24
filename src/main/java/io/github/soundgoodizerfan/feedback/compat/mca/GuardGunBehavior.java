// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import com.google.common.collect.ImmutableMap;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunBludgeon;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunUse;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;

/**
 * An MCA guard or archer firing the Feedback gun in its hand, as one of its brain behaviours (put ahead of MCA's {@code BowTask} in the
 * guard core package by {@code GuardBrainMixin}). The shooting is {@link GunUse}, the piece a skeleton's gun goal also uses: line of
 * sight, range from the gun, aim high for the drop, face first, aim error, a round a beat, bursts and rests read from the gun, and the
 * shot is the players' own path ({@code GunShots.triggerMob}); added here is a lane check, so no shot leaves while a player, villager,
 * golem or pet stands on its path. A target that closes in is bashed with the gun ({@link GunBludgeon#bash}). Out of rounds, the guard
 * walks to a container {@link GuardGuns#find may be taken from} and takes rounds, then goes back to shooting.
 *
 * <p>Active only with a usable gun in the main hand, an attack target and rounds in the gun, in the inventory or in a reachable
 * container; otherwise it does not start and MCA's bow, crossbow and melee behaviours go on as they did. Its state lives in this
 * instance (one per villager, made with its brain) and in game ticks.
 */
public final class GuardGunBehavior extends Behavior<Villager> {

    private final GunUse use = new GunUse(SoundSource.NEUTRAL, "guard", true);
    private long nextBash, nextScan, runSince;
    /** The errand on foot is for a gun, not rounds. */
    private boolean gunErrand;

    public GuardGunBehavior() {
        super(ImmutableMap.of(
                MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT), 1200);
    }

    private static LivingEntity target(Villager v) {
        LivingEntity t = v.getBrain().getMemoryInternal(MemoryModuleType.ATTACK_TARGET).orElse(null);
        return t != null && t.isAlive() && t.level() == v.level() && v.canAttack(t) ? t : null;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
        if (!GuardGuns.isGuard(v) || target(v) == null)
            return false;
        // No gun in hand or inventory: look for one in a container, but not every tick.
        if (GunSpec.of(v.getMainHandItem()).isEmpty()) {
            GuardGuns.freeHand.accept(v);
            if (!GuardGuns.equipBest(v)) // its own gun waits while it eats: no errand for a second one
                return GuardGuns.guns(GuardGuns.inventory(v)) == 0 && errand(level, v, true);
        }
        if (!GuardGuns.armed(v))
            return false;
        if (GuardGuns.hasRounds(v) || v.getData(FWeapons.GUARD_AMMO_RUN.get()).isPresent())
            return true;
        // Out of rounds: look for a container, but not every tick.
        return errand(level, v, false);
    }

    /** Looks for a container with a gun ({@code forGun}) or rounds for the gun in hand and sets the guard walking there; true if it did. */
    private boolean errand(ServerLevel level, Villager v, boolean forGun) {
        long now = level.getGameTime();
        if (now < nextScan)
            return false;
        nextScan = now + 100;
        var src = forGun ? GuardGuns.find(level, v, GuardGuns::guns)
                : GuardGuns.find(level, v, b -> GuardGuns.loose(b, GunSpec.of(v.getMainHandItem()).orElseThrow().boreMm()));
        if (src == null)
            return false;
        v.setData(FWeapons.GUARD_AMMO_RUN.get(), Optional.of(src.pos()));
        runSince = now;
        gunErrand = forGun;
        Feedback.LOGGER.debug("mca compat: guard {} has no {} and goes to {} for one", v.getName().getString(), forGun ? "gun" : "rounds", src.pos());
        return true;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, Villager v, long gameTime) {
        boolean run = v.getData(FWeapons.GUARD_AMMO_RUN.get()).isPresent();
        return target(v) != null && (run && (gunErrand || GuardGuns.armed(v)) || GuardGuns.armed(v) && GuardGuns.hasRounds(v));
    }

    @Override
    protected void start(ServerLevel level, Villager v, long gameTime) {
        v.setAggressive(true);
        Feedback.LOGGER.debug("mca compat: guard {} takes its gun to {}", v.getName().getString(), target(v).getName().getString());
        McaCompat.applied("a guard fires a Feedback gun");
    }

    @Override
    protected void tick(ServerLevel level, Villager v, long now) {
        LivingEntity target = target(v);
        if (gunErrand) {
            fetchGun(level, v, now);
            return;
        }
        ItemStack gun = v.getMainHandItem();
        GunSpec design = GunSpec.of(gun).orElse(null);
        if (target == null || design == null)
            return;
        double flat = Math.sqrt(v.distanceToSqr(target.getX(), v.getY(), target.getZ()));
        boolean sees = v.getSensing().hasLineOfSight(target);

        if (!GuardGuns.hasRounds(v)) {
            fetch(level, v, design, now);
            return;
        }
        v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
        v.getLookControl().setLookAt(target, 30f, 30f);
        // A target that has closed in is bashed with the gun; the gun's range is no use at arm's length.
        if (v.distanceTo(target) <= GunTuning.GUN_BASH_REACH) {
            v.getNavigation().stop();
            if (now >= nextBash)
                nextBash = now + Math.max(8, GunBludgeon.bash(v, gun, target));
            return;
        }
        if (sees && flat <= use.range(design))
            v.getNavigation().stop();
        else
            v.getNavigation().moveTo(target, 0.75);
        if (!use.reload(level, v, gun, design, now, GuardGuns.rounds(v, design)))
            use.aimFire(level, v, target, gun, design, now, sees, flat, GunUse.friendlyLane(level, v, target));
    }

    /** Walk to the container and take a gun; it goes in hand, and the behaviour then goes on to rounds and shooting. */
    private void fetchGun(ServerLevel level, Villager v, long now) {
        BlockPos pos = v.getData(FWeapons.GUARD_AMMO_RUN.get()).orElse(null);
        if (pos == null)
            return;
        if (now - runSince > 600 || !(level.getBlockEntity(pos) instanceof Container box) || GuardGuns.guns(box) == 0) {
            v.removeData(FWeapons.GUARD_AMMO_RUN.get());
            gunErrand = false;
            nextScan = now + 200;
            Feedback.LOGGER.debug("mca compat: guard {} gives up on {} (too long, or no gun left there)", v.getName().getString(), pos);
            return;
        }
        if (v.distanceToSqr(pos.getCenter()) <= 6.25) {
            boolean took = GuardGuns.takeGun(box, v);
            v.removeData(FWeapons.GUARD_AMMO_RUN.get());
            gunErrand = false;
            v.swing(net.minecraft.world.InteractionHand.OFF_HAND);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.2f);
            Feedback.LOGGER.debug("mca compat: guard {} {} a gun from {}", v.getName().getString(), took ? "took" : "could not take", pos);
            McaCompat.applied("a guard takes a gun from a container");
        } else {
            v.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
        }
    }

    /** Walk to the container and take the rounds. */
    private void fetch(ServerLevel level, Villager v, GunSpec design, long now) {
        BlockPos pos = v.getData(FWeapons.GUARD_AMMO_RUN.get()).orElse(null);
        if (pos == null)
            return;
        if (now - runSince > 600 || !(level.getBlockEntity(pos) instanceof Container box) || GuardGuns.loose(box, design.boreMm()) == 0) {
            v.removeData(FWeapons.GUARD_AMMO_RUN.get());
            nextScan = now + 200;
            Feedback.LOGGER.debug("mca compat: guard {} gives up on {} (too long, or nothing left there)", v.getName().getString(), pos);
            return;
        }
        if (v.distanceToSqr(pos.getCenter()) <= 6.25) {
            int n = GuardGuns.take(box, v, design.boreMm());
            v.removeData(FWeapons.GUARD_AMMO_RUN.get());
            v.swing(net.minecraft.world.InteractionHand.OFF_HAND);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.2f);
            Feedback.LOGGER.debug("mca compat: guard {} took {} rounds from {}", v.getName().getString(), n, pos);
            McaCompat.applied("a guard takes rounds from a container");
        } else {
            v.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
        }
    }

    @Override
    protected void stop(ServerLevel level, Villager v, long gameTime) {
        v.setAggressive(false);
        v.getNavigation().stop();
        v.removeData(FWeapons.GUARD_AMMO_RUN.get());
        gunErrand = false;
        use.reset();
    }
}
