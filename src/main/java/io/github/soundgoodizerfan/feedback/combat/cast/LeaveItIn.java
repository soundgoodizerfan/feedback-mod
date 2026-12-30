// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Leave It In (cast): the weapon is driven into a body and let go of. It rides there as a {@link ThrownWeapon}, slowing the body by its weight, until it is
 * ripped out by a second press for a harder hit, or falls out by itself. The fighter goes without it meanwhile.
 */
public final class LeaveItIn {

    private record Buried(ThrownWeapon weapon, LivingEntity body, float blow) {
    }

    private static final Transient<Buried> IN = Transient.create();

    private LeaveItIn() {
    }

    private static Buried of(ServerPlayer p) {
        Buried b = IN.size() == 0 ? null : IN.get(p.getUUID());
        if (b != null && (b.weapon().isRemoved() || !b.weapon().isHosted() || !b.body().isAlive())) {
            IN.remove(p.getUUID());
            return null;
        }
        return b;
    }

    /** Whether {@code p} has a weapon in a body: the next press rips it out, free and at any time. */
    static boolean waiting(ServerPlayer p) {
        return of(p) != null;
    }

    static boolean act(ServerPlayer p) {
        Buried b = of(p);
        if (b != null)
            return rip(p, b);
        if (!Casts.melee(p) || p.getMainHandItem().isEmpty())
            return Casts.refuse(p, "leave_it_in_bare");
        LivingEntity t = Casts.ahead(p, HeavyTuning.LEAVE_REACH, 0.5);
        if (t == null)
            return false;
        float blow = Casts.blow(p);
        double slow = HeavyTuning.LEAVE_SLOW + HeavyTuning.LEAVE_SLOW_HEAVY * Wielding.heaviness(p.getMainHandItem());
        p.swing(InteractionHand.MAIN_HAND, true);
        if (!Casts.commit(p, t, blow) || !t.isAlive() || p.getMainHandItem().isEmpty())
            return true; // blocked, dead or broken: there is nothing to leave it in, or nothing to leave
        ItemStack held = p.getMainHandItem();
        ThrownWeapon w = ThrownWeapon.bury(p, held.split(1), t, Hobble.ticks(t, HeavyTuning.LEAVE_TICKS), slow);
        IN.put(p.getUUID(), new Buried(w, t, blow));
        Vec3 at = t.getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), at, CastFx.CRIMSON, 1.2f, 7);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_PUNCH.get(), 1f, 0.7f);
        return true;
    }

    private static boolean rip(ServerPlayer p, Buried b) {
        LivingEntity t = b.body();
        if (t.distanceTo(p) > HeavyTuning.RIP_REACH || !p.hasLineOfSight(t))
            return Casts.refuse(p, "leave_it_in_far");
        IN.remove(p.getUUID());
        ItemStack back = b.weapon().takeOut();
        if (p.getMainHandItem().isEmpty())
            p.setItemInHand(InteractionHand.MAIN_HAND, back);
        else if (!p.getInventory().add(back))
            p.drop(back, false);
        p.swing(InteractionHand.MAIN_HAND, true);
        float dmg = b.blow() * HeavyTuning.RIP_SHARE;
        t.invulnerableTime = 0;
        if (t.hurt(p.damageSources().playerAttack(p), dmg)) // the second half of a cast already made: no miss of its own
            Casts.stagger(p, t, new Work(dmg * ParryTuning.WORK_PER_DAMAGE));
        Vec3 at = t.getBoundingBox().getCenter();
        CastFx.streak(p.serverLevel(), at, p.getEyePosition().add(0, -0.4, 0), CastFx.CRIMSON, 0.06f, 6);
        CastFx.shards(p.serverLevel(), at, CastFx.CRIMSON, 1.8f, 9);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_SHATTER.get(), 1f, 0.7f);
        return true;
    }

    /** {@code t} drags {@code slow} of its speed while the weapon is in it (the weapon calls this as it rides). */
    public static void weigh(LivingEntity t, double slow) {
        Hobble.slow(t, 11, slow); // a little longer than until the next call
    }
}
