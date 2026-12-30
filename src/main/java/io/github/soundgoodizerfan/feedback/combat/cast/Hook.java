// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import net.minecraft.world.entity.player.Player;
import io.github.soundgoodizerfan.feedback.combat.kick.Kicking;
import io.github.soundgoodizerfan.feedback.combat.kick.WallPins;
import io.github.soundgoodizerfan.feedback.combat.kick.KickTuning;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;

/** Hook: a hooked edge behind a guard or a limb drags the body to arm's length and holds it there; a sticky one holds it longer and is slow to come free. */
public final class Hook {

    /** STAND-INS: reach, how near it is dragged, the drag's ticks and blocks a tick on a body no heavier than you, ticks it stays pinned, wear. */
    private static final double REACH = 5, NEAR = 1.8, PULL = 0.8;
    private static final int TICKS = 8, PIN = 40, WEAR = 2;

    private Hook() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = ahead(p, REACH, 0.7);
        if (t == null || !p.hasLineOfSight(t))
            return false;
        if (t.isBlocking())
            Kicking.breakGuard(t, KickTuning.DISABLE_MAX);
        StateMoves.land(p, "hook", t);
        Touch edge = Touch.weapon(p);
        boolean sticky = edge.sticky() && !(t instanceof Player) && !Allies.of(p, t);
        if (Hobble.pin(p, t, Casts.span(p, PIN) * (sticky ? HeavyTuning.STICK_HOOK_PIN : 1), 0.75) != null && sticky) {
            CombatState.set(p, new CombatState(CombatPhase.PARRY_RECOVERY, HeavyTuning.STICK_HOOK_RECOVERY, 0, CombatState.of(p).iFrames()));
            edge.spend(p);
        }
        double pull = PULL * Math.min(1, (BodyMass.of(p) + BodyMass.worn(p)) / (BodyMass.of(t) + BodyMass.worn(t)));
        if (!Unmoved.on(t))
            drag(p, t, NEAR, pull, TICKS);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.streak(p.serverLevel(), p.getEyePosition().add(0, -0.4, 0), t.getBoundingBox().getCenter(), CastFx.STEEL, 0.05f, TICKS);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.8f);
        ItemStack weapon = p.getMainHandItem();
        weapon.hurtAndBreak(ModularStacks.cap(weapon, WEAR), p, EquipmentSlot.MAINHAND);
        return true;
    }

    /** Draws {@code t} toward {@code p}, up to {@code pull} blocks a tick for {@code left} ticks, until it is {@code near} blocks off. */
    public static void drag(ServerPlayer p, LivingEntity t, double near, double pull, int left) {
        Vec3 way = p.position().subtract(t.position()).multiply(1, 0, 1);
        double gap = way.length() - near;
        if (left <= 0 || gap <= 0 || !t.isAlive() || t.level() != p.level())
            return;
        way = way.normalize().scale(Math.min(pull, gap));
        WallPins.free(t);
        t.setDeltaMovement(way.x, t.getDeltaMovement().y, way.z);
        t.hurtMarked = true;
        later(p, 1, () -> drag(p, t, near, pull, left - 1));
    }
}
