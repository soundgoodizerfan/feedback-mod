// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.roll;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.cast.DefenceTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.FriendlyFire;
import io.github.soundgoodizerfan.feedback.combat.cast.ShieldSurf;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The slide (skill unlock {@code slide}): a fresh crouch out of a sprint on the ground. The {@link CombatPhase#SLIDE} phase keeps the body as low as a roll does
 * ({@link RollHitbox}, both sides), so shots pass over by its shape; blows of whoever stands tall are let through here. No i-frames: what is low, or falls on
 * you, still lands. Letting go of crouch ends it, so a slide never leaves a ledge that crouching would hold you on.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Sliding {

    private static final Set<UUID> CROUCHED = new HashSet<>();
    /** Sliders who need not stay crouched: a cast began the slide. */
    private static final Set<UUID> UPRIGHT = new HashSet<>();
    /** The way each sliding fighter is going. */
    private static final Map<UUID, Vec3> WAY = new HashMap<>();

    /** Attackers whose blow has just paid. */
    private static final Transient<Boolean> PAID = Transient.create(DefenceTuning.PAST_EVERY);

    private Sliding() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        UUID id = p.getUUID();
        boolean fresh = p.isShiftKeyDown() && CROUCHED.add(id);
        if (!p.isShiftKeyDown())
            CROUCHED.remove(id);
        Vec3 way = WAY.get(id);
        if (way != null)
            slide(p, way);
        else if (fresh && p.isSprinting() && p.onGround() && !p.isInWater() && !p.isPassenger() && !p.getAbilities().flying && CombatState.of(p).ready()
                && Skills.unlocked(p, SkillKey.SLIDE) && Rearms.ready(p, SkillKey.SLIDE) && Stamina.spend(p, DefenceTuning.SLIDE_COST)) {
            Rearms.spendFor(p, SkillKey.SLIDE, DefenceTuning.SLIDE_EVERY);
            CombatState.set(p, new CombatState(CombatPhase.SLIDE, DefenceTuning.SLIDE_TICKS, 0, CombatState.of(p).iFrames()));
            // where the body is going, which a sprint may do at an angle to the look
            Vec3 moved = new Vec3(p.getX() - p.xOld, 0, p.getZ() - p.zOld);
            Vec3 going = moved.lengthSqr() > 1e-4 ? moved.normalize() : Vec3.directionFromRotation(0, p.getYRot());
            if (!ShieldSurf.slid(p, going)) // a held surf takes the slide over, and pushes it itself
                WAY.put(id, going);
            CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 0.8f);
        }
    }

    /** Puts {@code p} into a slide for a cast: no price or clock of its own, and no crouch to hold. @return whether they are sliding now */
    public static boolean begin(ServerPlayer p) {
        if (CombatState.of(p).phase() == CombatPhase.SLIDE && WAY.containsKey(p.getUUID()))
            return true;
        if (!p.onGround() || p.isInWater() || p.isPassenger() || p.getAbilities().flying || !CombatState.of(p).ready())
            return false;
        CombatState.set(p, new CombatState(CombatPhase.SLIDE, DefenceTuning.SLIDE_TICKS, 0, CombatState.of(p).iFrames()));
        Vec3 moved = p.getKnownMovement().multiply(1, 0, 1);
        WAY.put(p.getUUID(), moved.lengthSqr() > 1e-4 ? moved.normalize() : Vec3.directionFromRotation(0, p.getYRot()));
        UPRIGHT.add(p.getUUID());
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 0.8f);
        return true;
    }

    private static void slide(ServerPlayer p, Vec3 way) {
        CombatState s = CombatState.of(p);
        if (s.phase() != CombatPhase.SLIDE || !p.isShiftKeyDown() && !UPRIGHT.contains(p.getUUID()) || !p.onGround() || p.isInWater() || p.isInLava() || p.isPassenger() || p.horizontalCollision) {
            WAY.remove(p.getUUID());
            UPRIGHT.remove(p.getUUID());
            if (s.phase() == CombatPhase.SLIDE)
                CombatState.set(p, new CombatState(CombatPhase.IDLE, 0, 0, s.iFrames()));
            return;
        }
        double v = Mth.lerp((double) s.ticksLeft() / DefenceTuning.SLIDE_TICKS, DefenceTuning.SLIDE_SLOW, DefenceTuning.SLIDE_FAST);
        p.setDeltaMovement(way.x * v, p.getDeltaMovement().y, way.z * v);
        p.hurtMarked = true;
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (WAY.isEmpty() || !(event.getEntity() instanceof ServerPlayer p) || CombatState.of(p).phase() != CombatPhase.SLIDE || DamageResolver.bullet()
                || !(event.getSource().getDirectEntity() instanceof LivingEntity foe) || !Parrying.parryable(event.getSource())
                || foe.getEyeY() - p.getY() < DefenceTuning.SLIDE_UNDER)
            return;
        event.setCanceled(true);
        if (PAID.get(FriendlyFire.pair(p, foe)) == null) { // a body you keep touching strikes every tick
            PAID.put(FriendlyFire.pair(p, foe), true);
            SkillEarning.dodged(p, event.getSource());
        }
        FriendlyFire.dodged(p, event.getSource(), event.getAmount());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CROUCHED.remove(event.getEntity().getUUID());
        UPRIGHT.remove(event.getEntity().getUUID());
        WAY.remove(event.getEntity().getUUID());
    }
}
