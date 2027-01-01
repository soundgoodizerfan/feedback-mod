// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.common.Tags;

/**
 * Rodeo, held: you climb onto a creature bigger than you and steer it by looking. It runs, it attacks what you point it at, and it throws you off
 * in a while, the sooner the stronger it is. Never a player, a boss or somebody else's pet.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Rodeo {

    static final Casts.Hold HOLD = new Casts.Hold(FightTuning.RODEO_DRAIN, Rodeo::tick, Rodeo::letGo);

    private static final class Ride {
        final Mob mount;
        final long until;
        long next;

        Ride(Mob mount, long until) {
            this.mount = mount;
            this.until = until;
        }
    }

    private static final Transient<Ride> RIDES = Transient.create();

    private Rodeo() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Casts.friend(p, FightTuning.RODEO_REACH, e -> takes(p, e));
        if (t == null || !(t instanceof Mob m) || !p.startRiding(m, true))
            return Casts.refuse(p, "rodeo");
        float strength = Math.max(1f, m.getMaxHealth() / FightTuning.RODEO_HEALTH);
        int ticks = Math.max(FightTuning.RODEO_LEAST, Math.round(Casts.span(p, FightTuning.RODEO_TICKS) / Mth.sqrt(strength)));
        RIDES.put(p.getUUID(), new Ride(m, p.level().getGameTime() + ticks));
        CastFx.sound(p.serverLevel(), m.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.9f);
        Feedback.LOGGER.info("[rodeo] {} climbs on {} for {} t", p.getScoreboardName(), m.getScoreboardName(), ticks);
        return true;
    }

    private static boolean takes(ServerPlayer p, LivingEntity e) {
        if (!(e instanceof Mob) || e.getType().is(Tags.EntityTypes.BOSSES) || e.isVehicle() || Unmoved.on(e))
            return false;
        var owner = e instanceof OwnableEntity pet ? pet.getOwnerUUID() : null;
        if (owner != null ? !owner.equals(p.getUUID()) : Allies.of(p, e))
            return false;
        return BodyMass.of(e) > BodyMass.of(p);
    }

    private static boolean tick(ServerPlayer p) {
        Ride r = RIDES.get(p.getUUID());
        if (r == null)
            return false;
        Mob m = r.mount;
        long now = p.level().getGameTime();
        if (!m.isAlive() || m.level() != p.level() || p.getVehicle() != m) {
            letGo(p);
            return false;
        }
        if (now >= r.until) {
            buck(p);
            return false;
        }
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        m.setYRot(p.getYRot());
        m.yBodyRot = m.yHeadRot = p.getYRot();
        m.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        m.goalSelector.disableControlFlag(Goal.Flag.LOOK);
        if (now % 2 == 0) {
            Vec3 to = m.position().add(look.scale(6));
            m.getNavigation().moveTo(to.x, to.y, to.z, FightTuning.RODEO_PACE);
        }
        if (now >= r.next)
            meet(p, r, m, look, now);
        return true;
    }

    /** The mount attacks what is right in front of it, on its rider's account. */
    private static void meet(ServerPlayer p, Ride r, Mob m, Vec3 look, long now) {
        Vec3 front = m.position().add(0, m.getBbHeight() / 2, 0).add(look.scale(m.getBbWidth() / 2 + 0.8));
        for (LivingEntity e : Casts.near(p, front, m.getBbWidth() / 2 + 1)) {
            if (e == m || !e.getBoundingBox().intersects(m.getBoundingBox().move(look).inflate(0.5)))
                continue;
            r.next = now + FightTuning.RODEO_EVERY;
            if (m.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                m.doHurtTarget(e);
            } else {
                // nothing to bite with: it runs them down
                e.hurt(p.damageSources().playerAttack(p), FightTuning.RODEO_TRAMPLE);
                Casts.push(e, look.x * 0.8, 0.3, look.z * 0.8);
            }
            e.setLastHurtByPlayer(p);
            return;
        }
    }

    private static void buck(ServerPlayer p) {
        Ride r = RIDES.get(p.getUUID());
        letGo(p);
        if (r == null)
            return;
        Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-FightTuning.RODEO_THROW);
        p.setDeltaMovement(back.x, FightTuning.RODEO_THROW, back.z);
        p.hurtMarked = true;
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_PUNCH.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[rodeo] {} is thrown", p.getScoreboardName());
    }

    private static void letGo(ServerPlayer p) {
        Ride r = RIDES.get(p.getUUID());
        if (r == null)
            return;
        RIDES.remove(p.getUUID());
        if (p.getVehicle() == r.mount)
            p.stopRiding();
        p.fallDistance = 0f;
        r.mount.getNavigation().stop();
        r.mount.goalSelector.enableControlFlag(Goal.Flag.MOVE);
        r.mount.goalSelector.enableControlFlag(Goal.Flag.LOOK);
    }

    /** Off before the player is saved, or the mount would leave the world with them. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (RIDES.size() > 0 && event.getEntity() instanceof ServerPlayer p)
            letGo(p);
    }
}
