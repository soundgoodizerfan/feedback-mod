// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.gear.WornLoad;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.attunement.LodeKinds;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Catch Field, held: magnetic shots that come at the fighter from ahead stop in the air, each for charge by its momentum, and leave where the
 * fighter looks when the key is let go, as fast as they came. A coil that loses its power lets them fall. A bullet is held by {@link GunShots}, which
 * asks {@link #meets} as it flies; an arrow or a thrown weapon is held here.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class CatchField {

    static final Casts.Hold HOLD = new Casts.Hold(CoilTuning.FIELD_DRAIN, CatchField::tick, CatchField::letGo);

    /** An arrow hung in the field: where, from the fighter's middle, the way and speed it came, and whether it flew without falling. */
    private record Hung(AbstractArrow arrow, Vec3 at, Vec3 came, boolean weightless) {
    }

    private static final class Field {
        final long since;
        final Level level;
        final List<Hung> hung = new ArrayList<>();

        Field(ServerPlayer p) {
            level = p.level();
            since = level.getGameTime();
        }
    }

    /** The fields up now, by their fighter. Empty nearly always, which is all a flying bullet asks. */
    private static final Map<UUID, Field> UP = new HashMap<>();

    private CatchField() {
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.CATCH_FIELD, false);
        if (c == null || CombatState.of(p).phase() != CombatPhase.IDLE)
            return false;
        p.stopUsingItem();
        UP.put(p.getUUID(), new Field(p));
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.addOrUpdateTransientModifier(new AttributeModifier(Feedback.id("catch_field"), -CastTuning.GUARD_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        CastFx.sound(p.serverLevel(), p.position(), FSounds.MACHINE_ELECTROMAGNET_HUM.get(), 1f, 1f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Field f = UP.get(p.getUUID());
        CoilDrive c = CoilDrive.of(p, false);
        CombatPhase phase = CombatState.of(p).phase();
        if (f == null || c == null || f.level != p.level() || !p.isAlive() || p.isPassenger() || phase == CombatPhase.STAGGER || phase == CombatPhase.ROLL) {
            end(p, false);
            return false;
        }
        long age = p.level().getGameTime() - f.since;
        if (age >= CoilTuning.FIELD_TICKS) {
            end(p, true);
            return false;
        }
        c.run(p, CoilTuning.FIELD_EU);
        catchArrows(p, c, f);
        Vec3 mid = middle(p);
        f.hung.removeIf(h -> h.arrow.isRemoved());
        for (Hung h : f.hung)
            hang(h, mid);
        if (age % 6 == 0)
            CastFx.pulse(p.serverLevel(), mid.add(p.getLookAngle().scale(1.6)), p.getLookAngle(), CastFx.ICE, 1.3f, 6);
        return true;
    }

    /** The key is up, or the stamina out: what hangs flies where {@code p} looks. */
    private static void letGo(ServerPlayer p) {
        end(p, p.isAlive() && !p.hasDisconnected() && CoilDrive.of(p, false) != null);
    }

    private static void end(ServerPlayer p, boolean send) {
        Field f = UP.remove(p.getUUID());
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.removeModifier(Feedback.id("catch_field"));
        if (f == null)
            return;
        send &= f.level == p.level();
        Vec3 aim = send ? aim(p) : null;
        int n = GunShots.release(p, aim);
        for (Hung h : f.hung) {
            AbstractArrow a = h.arrow;
            if (a.isRemoved())
                continue;
            a.setNoGravity(h.weightless);
            if (aim == null)
                a.setDeltaMovement(0, -0.1, 0);
            else {
                own(a, p);
                a.setDeltaMovement(aim.subtract(a.position()).normalize().scale(h.came.length()));
            }
            a.hurtMarked = true;
            n++;
        }
        if (n > 0 && send) {
            CastFx.pulse(p.serverLevel(), middle(p).add(p.getLookAngle().scale(2)), p.getLookAngle(), CastFx.STEEL, 1.6f, 6);
            CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.5f);
        }
        Feedback.LOGGER.info("[catch] {} lets {} shots {}", p.getScoreboardName(), n, send ? "fly" : "fall");
    }

    /** {@code a} is {@code p}'s shot now, though no more theirs to pick up than it was. What a player threw by hand stays the thrower's, since it goes back to them. */
    private static void own(AbstractArrow a, ServerPlayer p) {
        if (a.getOwner() instanceof Player && (a instanceof ThrownWeapon || a instanceof ThrownTrident))
            return;
        AbstractArrow.Pickup before = a.pickup;
        a.setOwner(p);
        a.pickup = before;
    }

    /** The point {@code p} looks at: the body or the block under the crosshair, else far off. */
    private static Vec3 aim(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), far = eye.add(p.getLookAngle().scale(CoilTuning.FIELD_AIM));
        HitResult block = p.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = block.getType() == HitResult.Type.MISS ? far : block.getLocation();
        var body = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, new AABB(eye, end).inflate(1), e -> e.isPickable() && !e.isSpectator() && e != p);
        return body != null ? body.getEntity().getBoundingBox().getCenter() : end;
    }

    /** Where the field hangs things from. */
    public static Vec3 middle(ServerPlayer p) {
        return p.position().add(0, p.getBbHeight() * 0.65, 0);
    }

    /** Whether any field is up. */
    public static boolean any() {
        return !UP.isEmpty();
    }

    /** Whether {@code p}'s field still stands. */
    public static boolean up(ServerPlayer p) {
        return UP.containsKey(p.getUUID()) && !p.isRemoved();
    }

    /** A shot stopped: by whose field, and where. */
    public record Stopped(ServerPlayer by, Vec3 at) {
    }

    /** The field that stops a magnetic shot of {@code shooter}'s on its way from {@code from} to {@code to}, and has been paid for it; null if none does. */
    @Nullable
    public static Stopped meets(net.minecraft.server.level.ServerLevel level, @Nullable Entity shooter, Vec3 from, Vec3 to, float momentum) {
        for (UUID id : UP.keySet()) {
            Stopped s = level.getPlayerByUUID(id) instanceof ServerPlayer p ? stops(p, shooter, from, to, momentum) : null;
            if (s != null)
                return s;
        }
        return null;
    }

    /** {@link #meets} for {@code p}'s field alone. {@code momentum} in kg m/s. */
    @Nullable
    private static Stopped stops(ServerPlayer p, @Nullable Entity shooter, Vec3 from, Vec3 to, float momentum) {
        if (shooter == p || shooter instanceof LivingEntity s && Allies.of(p, s))
            return null;
        Vec3 at = enters(p, from, to);
        CoilDrive c = at == null ? null : CoilDrive.of(p, false);
        if (c == null)
            return null;
        c.run(p, momentum * CoilTuning.FIELD_STOP_EU);
        CastFx.shards(p.serverLevel(), at, CastFx.ICE, 0.5f, 5);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_LOCK.get(), 0.7f, 1.6f);
        return new Stopped(p, at);
    }

    private static float mass(AbstractArrow a) {
        float m = a instanceof ThrownWeapon t ? WornLoad.of(t.stack()) : 0f;
        return m > 0f ? m : CoilTuning.ARROW_MU;
    }

    /** Where the way from {@code from} to {@code to} comes into {@code p}'s field from ahead, or null. */
    @Nullable
    private static Vec3 enters(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 mid = middle(p), d = to.subtract(from), m = from.subtract(mid);
        double r = CoilTuning.FIELD_REACH, a = d.lengthSqr(), b = m.dot(d), c = m.lengthSqr() - r * r;
        double u = 0;
        if (c > 0) {
            double disc = b * b - a * c;
            if (a < 1e-9 || b >= 0 || disc < 0)
                return null;
            u = (-b - Math.sqrt(disc)) / a;
            if (u > 1)
                return null;
        }
        Vec3 at = from.add(d.scale(u));
        Vec3 out = at.subtract(mid);
        return out.lengthSqr() > 1e-4 && out.normalize().dot(p.getLookAngle()) >= CoilTuning.FIELD_AHEAD ? at : null;
    }

    private static void catchArrows(ServerPlayer p, CoilDrive c, Field f) {
        for (AbstractArrow a : p.level().getEntitiesOfClass(AbstractArrow.class, p.getBoundingBox().inflate(CoilTuning.FIELD_REACH + 4))) {
            Vec3 v = a.getDeltaMovement();
            if (v.lengthSqr() < 0.04 || a.noPhysics || f.hung.stream().anyMatch(h -> h.arrow == a)
                    || !(a instanceof ThrownWeapon t ? Coils.takes(t.stack()) : LodeKinds.metal(a)))
                continue;
            Stopped s = stops(p, a.getOwner(), a.position(), a.position().add(v), mass(a) * (float) v.length() * FTuning.TICKS_PER_SECOND);
            if (s == null)
                continue;
            Hung h = new Hung(a, s.at().subtract(middle(p)), v, a.isNoGravity());
            a.setNoGravity(true);
            f.hung.add(h);
            Feedback.LOGGER.info("[catch] {} stops {}", p.getScoreboardName(), a.getName().getString());
        }
    }

    private static void hang(Hung h, Vec3 mid) {
        Vec3 at = mid.add(h.at);
        // Held where it is rather than pushed into a wall, where it would stick.
        if (h.arrow.level().noCollision(h.arrow, new AABB(at, at).inflate(0.3)))
            h.arrow.setPos(at.x, at.y, at.z);
        h.arrow.hasImpulse = true; // sends its place as well as its motion
        h.arrow.setDeltaMovement(h.came.normalize().scale(1e-3)); // so it keeps pointing the way it came
        h.arrow.hurtMarked = true;
        if (h.arrow.tickCount % 4 == 0 && h.arrow.level() instanceof net.minecraft.server.level.ServerLevel l)
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        UP.clear();
    }
}
