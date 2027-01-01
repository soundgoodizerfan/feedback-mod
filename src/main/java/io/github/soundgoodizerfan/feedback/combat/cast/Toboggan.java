// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Toboggan, held: on to a staggered body and along the ground on it, which takes the ground for it by distance and the wall by speed. */
final class Toboggan {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Toboggan::tick, p -> end(p, "let go"));

    private static final class Ride {
        LivingEntity body;
        Vec3 way;
        double speed, height, scraped, total;
        int ticks;
    }

    private static final Transient<Ride> HELD = Transient.create();

    private Toboggan() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        LivingEntity t = StateMoves.target(p, SkillKey.TOBOGGAN, MoveTuning.TOBOGGAN_REACH);
        if (t == null || !FightStates.has(t, FightState.STAGGERED) || Unmoved.on(t))
            return false;
        if (t.getBbHeight() > p.getBbHeight() * MoveTuning.TOBOGGAN_SIZE || t.getBbWidth() > p.getBbWidth() * MoveTuning.TOBOGGAN_SIZE)
            return Casts.refuse(p, "toboggan_size");
        Ride r = new Ride();
        r.body = t;
        r.way = Moves.way(p);
        r.speed = Math.max(MoveTuning.TOBOGGAN_PUSH, Moves.speed(p));
        r.height = t.getY();
        HELD.put(p.getUUID(), r);
        StateMoves.land(p, SkillKey.TOBOGGAN, t);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_PUNCH.get(), 0.8f, 0.7f);
        Feedback.LOGGER.info("[toboggan] {} on {}, speed {}", p.getScoreboardName(), t.getName().getString(), r.speed);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return false;
        LivingEntity t = r.body;
        String off = Moves.barred(p) ? "broken off" : !t.isAlive() || t.isRemoved() || t.level() != p.level() || Unmoved.on(t) ? "body gone"
                : t instanceof Player && r.ticks >= MoveTuning.TOBOGGAN_PLAYER ? "shaken off" : t.distanceTo(p) > 4 ? "fell off" : null;
        if (off != null) {
            end(p, off);
            return false;
        }
        r.way = Moves.steer(r.way, p, DefenceTuning.SURF_TURN);
        r.speed = Math.min(DefenceTuning.SURF_TOP, r.speed);
        boolean ground = t.onGround();
        if (ground) {
            r.speed = Surfing.slope(r.speed, r.height - t.getY());
            r.height = t.getY();
            Surfing.Ground g = Surfing.under(t);
            r.speed = Math.max(0, r.speed - Surfing.drag(g.friction(), Surfing.faceFriction(t.getItemBySlot(EquipmentSlot.CHEST))));
        }
        if (r.ticks > 1 && walled(t, r.way)) {
            wall(p, r);
            return false;
        }
        if (r.ticks++ > MoveTuning.TOBOGGAN_GRACE && r.speed < MoveTuning.TOBOGGAN_LEAST) {
            end(p, "slow");
            return false;
        }
        double gone = Math.min(r.speed, t.position().subtract(t.xOld, t.yOld, t.zOld).horizontalDistance());
        if (ground && r.ticks > 2) {
            r.scraped += t instanceof Player ? r.speed : gone;
            r.total += gone;
        }
        if (r.scraped >= MoveTuning.TOBOGGAN_EVERY) {
            r.scraped -= MoveTuning.TOBOGGAN_EVERY;
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().playerAttack(p), MoveTuning.TOBOGGAN_SCRAPE);
            CastFx.debris(p.serverLevel(), t.position(), 6, 0.3);
            CastFx.sound(p.serverLevel(), t.position(), net.minecraft.sounds.SoundEvents.GRINDSTONE_USE, 0.3f, 0.8f);
        }
        // the body's own fall is kept, the rider stays on top of it
        double fall = t instanceof Player ? t.getKnownMovement().y : t.getDeltaMovement().y;
        Casts.fling(t, r.way.x * r.speed, Math.min(fall, 0), r.way.z * r.speed);
        Vec3 seat = t.position().add(0, t.getBbHeight() * 0.6, 0).subtract(p.position());
        Moves.go(p, new Vec3(r.way.x * r.speed + seat.x * 0.4, Mth.clamp(seat.y * 0.5, -0.5, 0.5), r.way.z * r.speed + seat.z * 0.4));
        return true;
    }

    private static boolean walled(LivingEntity t, Vec3 way) {
        AABB b = t.getBoundingBox();
        AABB ahead = new AABB(b.minX, b.minY + t.maxUpStep() + 0.05, b.minZ, b.maxX, Math.max(b.maxY - 0.05, b.minY + t.maxUpStep() + 0.1), b.maxZ)
                .move(way.scale(0.4));
        return !t.level().noBlockCollision(t, ahead);
    }

    private static void wall(ServerPlayer p, Ride r) {
        LivingEntity t = r.body;
        float damage = (float) (r.speed * MoveTuning.TOBOGGAN_WALL);
        Casts.fling(t, 0, 0, 0);
        Moves.go(p, Vec3.ZERO);
        Casts.ownWeight(p, t, damage);
        CastFx.debris(p.serverLevel(), t.getBoundingBox().getCenter(), 14, 0.5);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_SLAM.get(), 1f, 0.8f);
        Feedback.LOGGER.info("[toboggan] {} into a wall at {}: {} damage", t.getName().getString(), r.speed, damage);
        end(p, "wall");
    }

    private static void end(ServerPlayer p, String why) {
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[toboggan] {} off: {}, {} blocks", p.getScoreboardName(), why, Math.round(r.total));
    }
}
