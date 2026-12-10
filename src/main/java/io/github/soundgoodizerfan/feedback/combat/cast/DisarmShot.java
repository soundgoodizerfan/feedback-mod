// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunFu;
import io.github.soundgoodizerfan.feedback.weapon.GunFuTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;
import net.minecraft.server.level.ServerPlayer;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Disarm Shot: a round placed on what a man is holding. */
final class DisarmShot {

    private DisarmShot() {
    }

    /** Disarm shot: a round aimed at the weapon hand of whoever you face within twenty blocks; if it leaves the muzzle, what they held falls at their feet and they flinch by the round's impulse. [OPEN] disarms on fire, not on a confirmed hit. */
    static boolean act(ServerPlayer p) {
        ItemStack gun = p.getMainHandItem();
        if (!(gun.getItem() instanceof GunItem) || GunAmmo.count(gun) < 1)
            return false;
        LivingEntity t = ahead(p, 20, 0.95);
        if (t == null || t.getMainHandItem().isEmpty() || !p.hasLineOfSight(t))
            return false;
        Vec3 eye = p.getEyePosition(), hand = t.position().add(0, t.getBbHeight() * 0.65, 0), d = hand.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), pitch = (float) -(Mth.atan2(d.y, Math.hypot(d.x, d.z)) * Mth.RAD_TO_DEG);
        if (!GunShots.trigger(p.serverLevel(), p, gun, yaw, pitch, System.currentTimeMillis(), true, InteractionHand.MAIN_HAND))
            return false;
        if (!io.github.soundgoodizerfan.feedback.modular.trait.Vambrace.resistsDisarm(t)) {
            ItemStack dropped = t.getMainHandItem().copy();
            t.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            // A glove's grip closes the hand on it as it falls: the better the grip, the sooner it can be picked up again.
            net.minecraft.world.entity.item.ItemEntity item = t.spawnAtLocation(dropped);
            if (item != null) {
                float grip = Math.min(1f, io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.glove(t,
                        io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.GRIP) + io.github.soundgoodizerfan.feedback.suit.SuitServer.handGrip(t));
                item.setPickUpDelay(Math.round(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.DISARM_PICKUP_TICKS * (1f - grip)));
            }
            Disorder.note(p, t, Disorder.Kind.STRIPPED);
        }
        stagger(p, t, new Work(GunFu.lastImpulse(p) * GunFuTuning.MUZZLE_JOULES_PER_IMPULSE));
        CastFx.streak(p.serverLevel(), eye.add(p.getLookAngle().scale(0.5)), hand, CastFx.GOLD, 0.02f, 4);
        CastFx.shards(p.serverLevel(), hand, CastFx.GOLD, 0.7f, 5);
        CastFx.sound(p.serverLevel(), hand, FSounds.CAST_LOCK.get(), 0.8f, 1.4f);
        return true;
    }
}
