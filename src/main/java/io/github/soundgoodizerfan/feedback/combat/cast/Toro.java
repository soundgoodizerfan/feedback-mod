// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Toro, held: the cloak is held out to the side, and the first foe who strikes or charges the fighter goes through it and past, blind. The synced
 * flag {@link FCombat#TORO} is what every watcher draws the cloak by. A shot, a blast and a spell are not fooled.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Toro {

    static final Casts.Hold HOLD = new Casts.Hold(BareTuning.TORO_DRAIN, Toro::tick, Toro::drop);

    private static final Transient<Long> SINCE = Transient.create();

    private Toro() {
    }

    static boolean act(ServerPlayer p) {
        if (CombatState.of(p).phase() != CombatPhase.IDLE)
            return false;
        p.stopUsingItem();
        p.setData(FCombat.TORO, true);
        SINCE.put(p.getUUID(), p.level().getGameTime());
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.addOrUpdateTransientModifier(new AttributeModifier(Feedback.id("toro"), -CastTuning.GUARD_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_VEIL.get(), 0.8f, 1.2f);
        Feedback.LOGGER.info("[toro] cloak out: {}", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        CombatPhase phase = CombatState.of(p).phase();
        Long since = SINCE.get(p.getUUID());
        if (!p.getData(FCombat.TORO) || since == null || p.level().getGameTime() - since >= BareTuning.TORO_TICKS || !p.isAlive() || p.isPassenger()
                || !Features.has(p, "cloak") || phase == CombatPhase.STAGGER || phase == CombatPhase.ROLL) {
            drop(p);
            return false;
        }
        for (LivingEntity e : Casts.near(p, p.position().add(0, 1, 0), BareTuning.TORO_REACH)) {
            if (!(e instanceof Player) && !(e instanceof Mob m && m.getTarget() == p))
                continue; // only passing by
            Vec3 to = p.position().subtract(e.position()).multiply(1, 0, 1);
            Vec3 moved = e instanceof ServerPlayer other ? other.getKnownMovement() : new Vec3(e.getX() - e.xo, 0, e.getZ() - e.zo);
            if (to.lengthSqr() > 1e-4 && moved.multiply(1, 0, 1).dot(to.normalize()) >= BareTuning.TORO_CHARGE && p.hasLineOfSight(e)) {
                pass(p, e);
                return false;
            }
        }
        return true;
    }

    private static void drop(ServerPlayer p) {
        SINCE.remove(p.getUUID());
        if (!p.getData(FCombat.TORO))
            return;
        p.setData(FCombat.TORO, false);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.removeModifier(Feedback.id("toro"));
    }

    /** {@code e} runs through the cloak and out behind {@code p}. */
    private static void pass(ServerPlayer p, LivingEntity e) {
        drop(p);
        Vec3 way = p.position().subtract(e.position()).multiply(1, 0, 1);
        double far = way.length();
        way = far < 1e-3 ? Vec3.directionFromRotation(0, e.getYRot()) : way.scale(1 / far);
        double v = Math.min(BareTuning.TORO_TOP, (far + BareTuning.TORO_PAST) * BareTuning.TORO_PER_BLOCK);
        Casts.fling(e, way.x * v, Math.max(0, Math.min(0.1, e.getDeltaMovement().y)), way.z * v);
        SunFlash.dazzle(p, e, BareTuning.TORO_BLIND, BareTuning.TORO_BLIND_PLAYER);
        StateMoves.land(p, SkillKey.TORO, e);
        Features.wearCloak(p, BareTuning.TORO_WEAR);
        ServerLevel lv = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0);
        CastFx.pulse(lv, c, way, CastFx.CRIMSON, 1.4f, 8);
        CastFx.streak(lv, c.subtract(way.scale(1.5)), c.add(way.scale(3)), CastFx.CRIMSON, 0.4f, 8);
        CastFx.sound(lv, c, FSounds.CAST_WHOOSH.get(), 1f, 1.1f);
        Feedback.LOGGER.info("[toro] {} runs past {}, {} blocks a tick", e.getName().getString(), p.getScoreboardName(), v);
    }

    /** Run by {@code DamageResolver}, in its phase. A blow of the body itself: not a shot, a blast or anything a shield is no use against. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled() || !p.getData(FCombat.TORO))
            return;
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity e) || source.getDirectEntity() != e || e == p || Allies.of(p, e) || e instanceof Player other && !p.canHarmPlayer(other)
                || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || GunShots.inBullet() || e.distanceTo(p) > BareTuning.TORO_BLOW + e.getBbWidth() / 2)
            return;
        event.setCanceled(true);
        pass(p, e);
    }

    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        if (event.getEntity().getData(FCombat.TORO))
            event.setCanceled(true);
    }
}
