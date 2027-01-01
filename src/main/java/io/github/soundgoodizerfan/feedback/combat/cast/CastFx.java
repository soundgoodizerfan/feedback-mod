// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Staging for the cast techniques: coloured dust, rings that expand or close in, lines, spokes and ground debris, all
 * sent from the server as ordinary particles so no client code is needed. Pure show: nothing here changes a figure.
 * Shapes and counts are {@code [OPEN]} stand-ins until played.
 */
public final class CastFx {

    static final int STEEL = 0xB8C4D6, EMBER = 0xFF6A1A, GOLD = 0xFFD24A, SHADOW = 0x4B1F7A, CRIMSON = 0xC01028, ICE = 0x9FE8FF;

    private CastFx() {
    }

    /**
     * A parry landed by {@code who}: a ring facing along their look, a burst of shards and the guard's clang, in steel and
     * gold for a blow and pale blue for a turned spell. The sprung plate's punch has its own staging and does not call this.
     */
    public static void parry(net.minecraft.world.entity.LivingEntity who, boolean spell) {
        if (!(who.level() instanceof ServerLevel l))
            return;
        Vec3 face = who.getEyePosition().add(who.getLookAngle().scale(0.9)).add(0, -0.35, 0);
        pulse(l, face, who.getLookAngle(), spell ? ICE : STEEL, 0.9f, 6);
        shards(l, face, spell ? ICE : GOLD, 0.8f, 5);
        sound(l, face, io.github.soundgoodizerfan.feedback.registry.FSounds.CAST_GUARD.get(), 0.9f, 1.3f);
    }

    private static Vector3f rgb(int c) {
        return new Vector3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
    }

    static DustParticleOptions dust(int c, float size) {
        return new DustParticleOptions(rgb(c), size);
    }

    static DustColorTransitionOptions fade(int from, int to, float size) {
        return new DustColorTransitionOptions(rgb(from), rgb(to), size);
    }

    // Procedural client effects (CastVisuals): one message each, shape built on the client.
    private static void show(ServerLevel l, byte kind, int entity, Vec3 a, Vec3 b, int rgb, float scale, int life) {
        io.github.soundgoodizerfan.feedback.net.CastShowPayload.send(l, kind, entity, entity < 0 ? a : l.getEntity(entity).position(), a, b, rgb, scale, life);
    }

    /** A tapered tracer flying from {@code a} to {@code b}. */
    static void streak(ServerLevel l, Vec3 a, Vec3 b, int rgb, float width, int life) {
        show(l, (byte) 0, -1, a, b, rgb, width, life);
    }

    /** A flickering jagged bolt. */
    static void bolt(ServerLevel l, Vec3 a, Vec3 b, int rgb, float width, int life) {
        show(l, (byte) 1, -1, a, b, rgb, width, life);
    }

    /** A flat ring growing to {@code radius}, lying on the plane whose normal is {@code normal} (up for the ground). */
    static void pulse(ServerLevel l, Vec3 c, Vec3 normal, int rgb, float radius, int life) {
        show(l, (byte) 2, -1, c, normal, rgb, radius, life);
    }

    /** A crescent swept round {@code c}, facing along {@code facing}. */
    static void slash(ServerLevel l, Vec3 c, Vec3 facing, int rgb, float radius, int life) {
        show(l, (byte) 3, -1, c, facing, rgb, radius, life);
    }

    /** Shards thrown out of {@code c}. */
    static void shards(ServerLevel l, Vec3 c, int rgb, float reach, int life) {
        show(l, (byte) 4, -1, c, Vec3.ZERO, rgb, reach, life);
    }

    /** A pillar rising from {@code c}. */
    static void column(ServerLevel l, Vec3 c, int rgb, float height, int life) {
        show(l, (byte) 5, -1, c, Vec3.ZERO, rgb, height, life);
    }

    /** A ribbon trailing {@code e} for {@code life} ticks, {@code offset} from its feet. */
    static void trail(ServerLevel l, net.minecraft.world.entity.Entity e, Vec3 offset, int rgb, float width, int life) {
        show(l, (byte) 6, e.getId(), offset, Vec3.ZERO, rgb, width, life);
    }

    /** Rings closing in on {@code c} from {@code radius}. */
    static void gather(ServerLevel l, Vec3 c, int rgb, float radius, int life) {
        show(l, (byte) 7, -1, c, Vec3.ZERO, rgb, radius, life);
    }

    /** Cracks running out of {@code from} along {@code dir} (all round if zero); {@code glow} lights them and makes the blocks hop, 0 for neither. */
    static void crack(ServerLevel l, Vec3 from, Vec3 dir, int glow, float reach, int life) {
        show(l, (byte) 8, -1, from, dir, glow, reach, life);
    }

    /** One straight cut through {@code c}, slanting across the look of {@code p}, {@code half} blocks each way; dark colours stay dark. */
    static void cut(ServerPlayer p, Vec3 c, int rgb, double half, float width, int life) {
        Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + 90).scale(half * 0.8).add(0, half * 0.6, 0);
        show(p.serverLevel(), (byte) 9, -1, c.add(side), c.subtract(side), rgb, width, life);
    }

    /** A tall see-through shield before {@code p} for {@code life} ticks. */
    static void shield(ServerPlayer p, int rgb, float height, int life) {
        show(p.serverLevel(), (byte) 10, p.getId(), Vec3.ZERO, Vec3.ZERO, rgb, height, life);
    }

    /** {@code p}'s feet sunk into the ground, a ring of its dust round them. */
    static void rooted(ServerPlayer p, int life) {
        show(p.serverLevel(), (byte) 11, p.getId(), Vec3.ZERO, Vec3.ZERO, 0, 1f, life);
    }

    /** {@code p} is not drawn at all for {@code life} ticks: gone under the ground. */
    static void under(ServerPlayer p, int life) {
        show(p.serverLevel(), (byte) 17, p.getId(), Vec3.ZERO, Vec3.ZERO, 0, 1f, life);
    }

    /** {@code p}'s own shape left where they stand, fading. */
    static void ghost(ServerPlayer p, int rgb, int life) {
        show(p.serverLevel(), (byte) 12, p.getId(), Vec3.ZERO, Vec3.ZERO, rgb, 1f, life);
    }

    /** A glow in what {@code p} holds, {@code strength} 0 to 1. A new one replaces it, so a dark one of a tick puts it out. */
    static void charge(ServerPlayer p, int rgb, float strength, int life) {
        show(p.serverLevel(), (byte) 13, p.getId(), Vec3.ZERO, Vec3.ZERO, rgb, strength, life);
    }

    /** One unbroken ribbon round {@code p}, from where they look. */
    static void spin(ServerPlayer p, int rgb, float radius, int life) {
        show(p.serverLevel(), (byte) 14, p.getId(), Vec3.ZERO, Vec3.directionFromRotation(0, p.getYRot()), rgb, radius, life);
    }

    /** {@code p}'s own screen dims for a blink. */
    static void dim(ServerPlayer p, int life) {
        show(p.serverLevel(), (byte) 15, p.getId(), Vec3.ZERO, Vec3.ZERO, 0, 1f, life);
    }

    /** Heat off {@code p}'s hands and a red edge on their screen. */
    static void frenzy(ServerPlayer p, int rgb, int life) {
        show(p.serverLevel(), (byte) 16, p.getId(), Vec3.ZERO, Vec3.ZERO, rgb, 1f, life);
    }

    /** One heartbeat, heard by {@code p} alone. */
    static void heartbeat(ServerPlayer p, float pitch) {
        p.playNotifySound(io.github.soundgoodizerfan.feedback.registry.FSounds.CAST_HEART.get(),SoundSource.PLAYERS, 1f, pitch);
    }

    /** Better Combat's animated-hand slots, by ordinal (the server cannot load its enum). */
    static final int MAIN = 0, OFF = 1, TWO = 2;

    /** Plays a Better Combat clip on {@code p} (and everyone watching), {@code length} ticks long with its strike {@code strike} ticks in. */
    static void clip(ServerPlayer p, String clip, int hand, float length, float strike) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new io.github.soundgoodizerfan.feedback.net.SwingPlayPayload(p.getId(), "bettercombat:" + clip, hand, length, strike / length, ""));
    }

    static void sound(ServerLevel l, Vec3 at, SoundEvent s, float volume, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch);
    }

    /** A ring of {@code n} points; with {@code outward} above zero each particle flies away from the centre (an expanding wave). */
    static void ring(ServerLevel l, ParticleOptions t, Vec3 c, double r, int n, double outward) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, cos = Math.cos(a), sin = Math.sin(a);
            if (outward > 0)
                l.sendParticles(t, c.x + cos * r, c.y, c.z + sin * r, 0, cos, 0.04, sin, outward);
            else
                l.sendParticles(t, c.x + cos * r, c.y, c.z + sin * r, 1, 0, 0, 0, 0);
        }
    }

    static void line(ServerLevel l, ParticleOptions t, Vec3 a, Vec3 b, double step) {
        Vec3 d = b.subtract(a);
        int n = (int) Math.max(1, d.length() / step);
        for (int i = 0; i <= n; i++) {
            Vec3 q = a.add(d.scale(i / (double) n));
            l.sendParticles(t, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    /** {@code n} straight cracks running out of {@code c} along the ground. */
    static void spokes(ServerLevel l, ParticleOptions t, Vec3 c, double from, double to, int n, double step) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + 0.3;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            line(l, t, c.add(d.scale(from)), c.add(d.scale(to)), step);
        }
    }

    /** Chips of whatever block is underfoot, thrown up. */
    static void debris(ServerLevel l, Vec3 at, int n, double spread) {
        BlockState s = l.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!s.isAir())
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y + 0.1, at.z, n, spread, 0.1, spread, 0.25);
    }

    /**
     * The mace's smash, the base of every slam and stomp: vanilla's dust pillar of the block under {@code at} (half
     * {@code power} thrown in a 3.5-block ring, as {@code MaceItem}'s 750) and its ground-smash sound, heavy as past the
     * mace's 5-block fall.
     */
    static void smash(ServerLevel l, Vec3 at, int power, boolean heavy) {
        l.levelEvent(LevelEvent.PARTICLES_SMASH_ATTACK, BlockPos.containing(at.x, at.y - 0.5, at.z), power);
        sound(l, at, heavy ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1f, 1f);
    }

    /** Rings that grow from the centre to {@code max} over {@code steps} ticks: a shockwave you can watch travel. */
    static void shockwave(ServerPlayer p, Vec3 c, double max, int steps, ParticleOptions t, double outward) {
        ServerLevel l = p.serverLevel();
        for (int i = 1; i <= steps; i++) {
            double r = max * i / steps;
            Casts.later(p, i, () -> ring(l, t, c, r, (int) (10 + r * 6), outward));
        }
    }

    /** A burst of {@code n} particles thrown out of {@code c} in every direction at {@code speed}. */
    static void spray(ServerLevel l, ParticleOptions t, Vec3 c, int n, double speed) {
        for (int i = 0; i < n; i++) {
            Vec3 d = new Vec3(l.random.nextGaussian(), l.random.nextGaussian(), l.random.nextGaussian());
            d = d.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : d.normalize();
            l.sendParticles(t, c.x, c.y, c.z, 0, d.x, d.y, d.z, speed);
        }
    }
}
