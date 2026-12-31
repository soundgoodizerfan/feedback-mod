// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.state;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Brace;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.weapon.GunFu;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The one read and write of fight states. {@link #has} reads the sources that already hold a state (the stagger phase,
 * tethers, Weakness, Brace, burning) and the few kinds with no home are stored here by {@link #put}. Nothing ticks while nothing is stored:
 * the map is empty and the sweep returns at once. The synced {@link FCombat#FIGHT_STATES} mask is written only when it changes, and holds the
 * stored kinds plus unaware; the client derives the rest ({@link #derived}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FightStates {

    /** A state put by a move, the world or a hit: how long it holds, who left it and when. Spent states stay until the state itself ends. */
    private static final class Slot {
        final LivingEntity body;
        final long[] until = new long[FightState.values().length];
        final long[] since = new long[until.length];
        final UUID[] source = new UUID[until.length];
        int spent;

        Slot(LivingEntity body) {
            this.body = body;
        }
    }

    private static final Map<UUID, Slot> SLOTS = new HashMap<>();
    /** STAND-INS: ticks a stored state holds when a move gives no length, how long a hot hit leaves hot, how long a source is remembered. */
    public static final int DEFAULT_TICKS = 60, HOT_TICKS = 100, SOURCE_TICKS = 100;
    private static final FightState[] ALL = FightState.values();

    private FightStates() {
    }

    // --- reads ---------------------------------------------------------------------------------

    /** Whether {@code s} holds on {@code body} and has not been spent. */
    public static boolean has(LivingEntity body, FightState s) {
        Slot slot = SLOTS.get(body.getUUID());
        if (slot != null && (slot.spent & s.bit()) != 0)
            return false;
        return holds(body, s);
    }

    /** Who left {@code s} on {@code body} through {@link #put}, while it holds. */
    public static Optional<UUID> source(LivingEntity body, FightState s) {
        Slot slot = SLOTS.get(body.getUUID());
        return slot == null || slot.source[s.ordinal()] == null || !holds(body, s) ? Optional.empty() : Optional.of(slot.source[s.ordinal()]);
    }

    /** The game tick {@code s} was last put on {@code body}, or -1 if never (or forgotten). */
    public static long since(LivingEntity body, FightState s) {
        Slot slot = SLOTS.get(body.getUUID());
        return slot == null || slot.source[s.ordinal()] == null ? -1 : slot.since[s.ordinal()];
    }

    private static boolean stored(LivingEntity body, FightState s) {
        Slot slot = SLOTS.get(body.getUUID());
        return slot != null && slot.until[s.ordinal()] > body.level().getGameTime();
    }

    /** Whether the state holds, spent or not. */
    private static boolean holds(LivingEntity body, FightState s) {
        if (stored(body, s) && (s != FightState.AIRBORNE || !grounded(body)))
            return true;
        return switch (s) {
            case STAGGERED -> CombatState.of(body).phase() == CombatPhase.STAGGER;
            case PINNED -> tethered(body) || stuck(body);
            case AIRBORNE -> !grounded(body) && body.fallDistance >= 2f;
            case MARKED, DISORDERED -> false; // stored only: a move puts them
            case UNAWARE -> Weakness.unaware(body);
            case BRACED -> braced(body);
            case HOT -> body.isOnFire() || body.isInLava();
        };
    }

    /** A flier, a swimmer or a body in fluid is never airborne (the body's own jump is under two blocks of fall anyway). */
    private static boolean grounded(LivingEntity b) {
        return b.onGround() || b.isNoGravity() || b instanceof FlyingMob || b instanceof FlyingAnimal || b.isFallFlying() || b.isInFluidType()
                || b instanceof Player p && p.getAbilities().flying;
    }

    private static boolean tethered(LivingEntity b) {
        if (!b.hasData(FCombat.TETHERS))
            return false;
        for (var t : b.getData(FCombat.TETHERS).all())
            if (t.holds())
                return true;
        return false;
    }

    /** Stuck in a block that slows it (cobweb, powder snow, berry bush: the stuck multiplier the block set last move), or standing on one that
     * holds both step and jump (honey; soul sand only slows the step, so a body on it is not pinned). */
    private static boolean stuck(LivingEntity b) {
        Vec3 m = b.stuckSpeedMultiplier;
        if (m.lengthSqr() > 1.0E-7 && m.x < 1.0)
            return true;
        if (!b.onGround())
            return false;
        var on = b.getBlockStateOn().getBlock();
        return on.getSpeedFactor() < 1f && on.getJumpFactor() < 1f;
    }

    /** Braced: the stance, terrain pressed against, or a solid block at the back. */
    public static boolean braced(LivingEntity b) {
        return b instanceof Player p && (Brace.braced(p) || GunFu.braced(p)) || backed(b);
    }

    /** A solid block directly behind the body (against its look). */
    private static boolean backed(LivingEntity b) {
        Vec3 look = b.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-6)
            return false;
        BlockPos at = BlockPos.containing(b.position().subtract(look.normalize().scale(0.6)).add(0, 0.5, 0));
        return !b.level().getBlockState(at).getCollisionShape(b.level(), at).isEmpty();
    }

    /** The bits {@code body} shows from what it already is, for the client's display (the server asks {@link #has}). Self-only reads of braced stay on the owner. */
    public static int derived(LivingEntity body) {
        int m = 0;
        if (CombatState.of(body).phase() == CombatPhase.STAGGER)
            m |= FightState.STAGGERED.bit();
        if (tethered(body) || stuck(body))
            m |= FightState.PINNED.bit();
        if (body.isOnFire() || body.isInLava())
            m |= FightState.HOT.bit();
        if (!grounded(body) && body.fallDistance >= 2f)
            m |= FightState.AIRBORNE.bit();
        if (body instanceof Player p && (Brace.braced(p) || GunFu.braced(p)))
            m |= FightState.BRACED.bit();
        return m;
    }

    /** The synced mask: stored kinds and unaware. */
    public static int synced(LivingEntity body) {
        return body.hasData(FCombat.FIGHT_STATES) ? body.getData(FCombat.FIGHT_STATES) : 0;
    }

    // --- writes --------------------------------------------------------------------------------

    /** Puts {@code s} on {@code body} for {@code ticks} (0 only records the source and time, for a state whose physics lives elsewhere), left by {@code source}. */
    public static void put(LivingEntity body, FightState s, int ticks, @Nullable LivingEntity source) {
        if (body.level().isClientSide)
            return;
        Slot slot = SLOTS.computeIfAbsent(body.getUUID(), k -> new Slot(body));
        long now = body.level().getGameTime();
        int i = s.ordinal();
        slot.until[i] = now + ticks;
        slot.since[i] = now;
        slot.source[i] = source == null ? null : source.getUUID();
        slot.spent &= ~s.bit();
        refresh(slot);
    }

    /** Marks {@code s} spent on {@code body} until the state itself ends; the physics (a stagger) carries on. */
    public static void spend(LivingEntity body, FightState s) {
        if (body.level().isClientSide)
            return;
        Slot slot = SLOTS.computeIfAbsent(body.getUUID(), k -> new Slot(body));
        slot.spent |= s.bit();
        refresh(slot);
    }

    /** Rewrites the stored bits of the mask (keeping unaware), only if they changed. */
    private static void refresh(Slot slot) {
        long now = slot.body.level().getGameTime();
        int stored = 0;
        for (FightState s : ALL)
            if (slot.until[s.ordinal()] > now && (slot.spent & s.bit()) == 0)
                stored |= s.bit();
        write(slot.body, synced(slot.body) & FightState.UNAWARE.bit() | stored);
    }

    private static void write(LivingEntity body, int mask) {
        if (synced(body) != mask)
            body.setData(FCombat.FIGHT_STATES, mask);
    }

    private static void unaware(LivingEntity body, boolean on) {
        int bit = FightState.UNAWARE.bit(), cur = synced(body);
        write(body, on ? cur | bit : cur & ~bit);
    }

    // --- upkeep --------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SLOTS.isEmpty())
            return;
        for (Iterator<Slot> it = SLOTS.values().iterator(); it.hasNext(); ) {
            Slot slot = it.next();
            LivingEntity b = slot.body;
            if (b.isRemoved() || !b.isAlive()) {
                it.remove();
                continue;
            }
            long now = b.level().getGameTime();
            boolean changed = false, live = slot.spent != 0;
            for (FightState s : ALL) {
                int i = s.ordinal();
                if (slot.until[i] == 0)
                    continue;
                // A launch lasts until the body lands (a few ticks in, so the push has left the ground).
                boolean landed = s == FightState.AIRBORNE && slot.until[i] > now && now - slot.since[i] > 3 && grounded(b);
                if (slot.until[i] <= now || landed) {
                    slot.until[i] = 0;
                    changed = true;
                } else
                    live = true;
                if (slot.source[i] != null && now - slot.since[i] <= SOURCE_TICKS)
                    live = true;
            }
            for (FightState s : ALL)
                if ((slot.spent & s.bit()) != 0 && !holds(b, s)) {
                    slot.spent &= ~s.bit();
                    changed = true;
                }
            if (changed) {
                refresh(slot);
                if (b instanceof Enemy) // a stored unaware that ran out leaves what the creature is by itself
                    unaware(b, (synced(b) & FightState.UNAWARE.bit()) != 0 && has(b, FightState.UNAWARE));
            }
            if (!live && slot.spent == 0)
                it.remove();
        }
    }

    /** A hit of a fire damage type (fire, lava, magma, hot contact) leaves the body hot for a while. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!event.getEntity().level().isClientSide && event.getSource().is(DamageTypeTags.IS_FIRE))
            put(event.getEntity(), FightState.HOT, HOT_TICKS, null);
    }

    /** A hostile that spawns has no target: unaware until it gets one. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Mob m && m instanceof Enemy && m.getTarget() == null)
            unaware(m, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        // hostiles only, as onJoin: an idle cow is not worth a pip (has(UNAWARE) still reads every mob)
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof Mob && event.getEntity() instanceof Enemy)
            unaware(event.getEntity(), event.getNewAboutToBeSetTarget() == null);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SLOTS.clear();
    }
}
