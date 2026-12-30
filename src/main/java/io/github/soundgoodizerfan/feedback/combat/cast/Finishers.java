// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;

/** The finishers struck by hand, each on a body in its own state: Execute on one that cannot move, Quiet kill on one that has not seen it coming. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Finishers {

    /** STAND-INS: how near the body must be, Execute's blow on one it does not kill, Quiet kill's blow on one that is unaware and on a disordered one, and how far and how long nobody notices it. */
    private static final double REACH = 4, EARSHOT = 16;
    private static final float EXECUTE = 2f, QUIET = 3f, QUIET_DISORDERED = 2f;
    private static final int UNNOTICED = 60;
    /** The body an Execute is killing now: what its blow does after armour is raised to all it has left, so a ward or a totem still answers it. */
    private static LivingEntity doomed;

    /** Whether a Quiet kill is landing now: a blow Vanish does not mind. */
    static boolean quiet;

    /** Whether a finisher's own blow (Execute, Quiet kill, Flashpoint) is landing now: Exploit adds nothing to it and is not spent by it. */
    private static boolean striking;

    public static boolean striking() {
        return striking;
    }

    private Finishers() {
    }

    /** All that stands between {@code t} and death: a golden apple's hearts are taken first. */
    private static float left(LivingEntity t) {
        return t.getHealth() + t.getAbsorptionAmount();
    }

    /** Execute: kills a body with more banked on it than it has health left, and the kill costs no stamina; any other takes a heavy blow. */
    static boolean execute(ServerPlayer p) {
        LivingEntity t = StateMoves.target(p, SkillKey.EXECUTE, REACH);
        if (t == null)
            return false;
        float left = left(t);
        boolean kill = MarkBank.amount(p, t) >= left;
        if (kill)
            MarkBank.price(p, t, left); // paid only if it dies; what is over may still be passed on
        doomed = kill ? t : null;
        try {
            strike(p, t, Casts.blow(p) * EXECUTE);
        } finally {
            doomed = null;
            MarkBank.price(null, null, 0f);
        }
        StateMoves.land(p, SkillKey.EXECUTE, t);
        if (!t.isAlive())
            Casts.refund();
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.clip(p, "two_handed_slash_vertical_right", CastFx.TWO, 16, 4);
        CastFx.dim(p, 8);
        CastFx.cut(p, c, CastFx.CRIMSON, kill ? 3 : 2, 0.09f, 14);
        Casts.later(p, 5, () -> CastFx.sound(lv, c, FSounds.CAST_BELL.get(), 1f, 1f)); // nothing, then the bell
        return true;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (doomed == event.getEntity() && event.getNewDamage() > 0f)
            event.setNewDamage(Math.max(event.getNewDamage(), left(doomed)));
    }

    /** Quiet kill: one heavy blow, and whoever near was not already after you stays that way. */
    static boolean quietKill(ServerPlayer p) {
        LivingEntity t = StateMoves.target(p, SkillKey.QUIET_KILL, REACH);
        if (t == null)
            return false;
        boolean loud = Features.loud(p);
        for (LivingEntity e : loud ? java.util.List.<LivingEntity>of() : Casts.near(p, p.position(), EARSHOT))
            if (e != t && e instanceof Mob m && m.getTarget() != p)
                Evade.lose(m, p, UNNOTICED);
        // Disordered is asked first: a mob with sand in its eyes has lost its target too, so it would pass for unaware.
        float share = FightStates.has(t, FightState.DISORDERED) ? QUIET_DISORDERED : QUIET;
        quiet = !loud;
        try {
            strike(p, t, Casts.blow(p) * share);
        } finally {
            quiet = false;
        }
        StateMoves.land(p, SkillKey.QUIET_KILL, t);
        FightStates.spend(t, FightState.UNAWARE);
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.cut(p, c, 0x08060C, 1, 0.03f, 10);
        CastFx.sound(lv, c, loud ? FSounds.CAST_SLAM.get() : FSounds.CAST_HUSH.get(), loud ? 0.8f : 0.25f, 1f);
        CastFx.heartbeat(p, 0.8f);
        return true;
    }

    /** A finisher's one blow on its body. */
    static void hit(ServerPlayer p, LivingEntity t, float damage) {
        p.swing(InteractionHand.MAIN_HAND, true);
        t.invulnerableTime = 0;
        striking = true;
        try {
            t.hurt(p.damageSources().playerAttack(p), damage);
        } finally {
            striking = false;
        }
    }

    private static void strike(ServerPlayer p, LivingEntity t, float damage) {
        hit(p, t, damage);
        if (t.isAlive())
            Casts.stagger(p, t, new Work(Casts.blow(p) * ParryTuning.WORK_PER_DAMAGE));
    }
}
