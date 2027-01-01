// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.combat.hit.MeleeStances;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.net.ComboPayload;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The combo (Rising tempo): landed hits counted to {@link #MAX}, each step swinging you faster. A different {@link Kind} of hit from the last counts
 * one more, a different body one more again, and the last few kinds are kept for Medley to play back. It drops {@link #WINDOW} after the last hit, but holds while the body you hit is staggered or blinded. The player
 * decides when to spend it (Kick a few steps, Passing cut and Frenzy all of it); Quick switch, Medley and No breathing room read it. The owner's screen is told only when it changes.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Combo {

    /** STAND-INS: the longest combo, ticks it outlives a hit, swing speed a step, the count that interrupts, ticks before the same body is interrupted again and how long a creature flinches. */
    public static final int MAX = 8, WINDOW = 30, INTERRUPT_AT = 6;
    private static final float SPEED = 0.05f;
    private static final int INTERRUPT_EVERY = 80, FLINCH_TICKS = 10;

    private static final ResourceLocation ID = Feedback.id("combo");

    /** The kinds of hit a combo tells apart: how a weapon's blow lands, or what struck instead of one. */
    public enum Kind {
        CUT, PIERCE, BLUNT, FIST, KICK, SHOT
    }

    /** How many different kinds a combo remembers. */
    public static final int KINDS = 4;

    private static final class Run {
        int count;
        Kind last;
        /** The last different kinds, oldest first, each once. */
        final List<Kind> kinds = new ArrayList<>();
        long until, hitAt = -1;
        boolean held;
        LivingEntity target;
        final Map<Integer, Long> interrupted = new HashMap<>();
    }

    private static final Transient<Run> RUNS = Transient.create();

    private Combo() {
    }

    /** The steps of {@code p}'s combo now, 0 for none. */
    public static int count(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? 0 : r.count;
    }

    /** The different kinds of hit in {@code p}'s combo, oldest first, at most {@link #KINDS}. */
    static List<Kind> kinds(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? List.of() : List.copyOf(r.kinds);
    }

    /** Clears the kinds {@code p}'s combo remembers; its count stays. */
    static void forget(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        if (r == null)
            return;
        r.kinds.clear();
        show(p, r);
    }

    /** Gives {@code p}'s running combo its whole window again. */
    static void breathe(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        if (r == null)
            return;
        r.until = p.level().getGameTime() + window(p);
        ComboPayload.send(p, r.count, window(p), r.held, r.kinds);
    }

    private static boolean replaying;

    /** Runs {@code hurt} as part of a playback: it is no new hit in the combo. */
    static void replay(Runnable hurt) {
        replaying = true;
        try {
            hurt.run();
        } finally {
            replaying = false;
        }
    }

    /** Ends {@code p}'s combo and says how long it was. */
    static int spend(ServerPlayer p) {
        int n = count(p);
        if (n > 0)
            drop(p);
        return n;
    }

    /** Takes {@code steps} off {@code p}'s combo if it has that many. @return whether it did. */
    public static boolean spend(ServerPlayer p, int steps) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || r.count < steps)
            return false;
        r.count -= steps;
        if (r.count == 0)
            drop(p);
        else
            show(p, r);
        return true;
    }

    private static int window(ServerPlayer p) {
        return WINDOW + (int) Stats.of(p, Stat.COMBO_TIME);
    }

    /** Puts the count on the swing and on the owner's screen. */
    private static void show(ServerPlayer p, Run r) {
        var speed = p.getAttribute(Attributes.ATTACK_SPEED);
        speed.removeModifier(ID);
        speed.addTransientModifier(new AttributeModifier(ID, SPEED * r.count, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        ComboPayload.send(p, r.count, (int) (r.until - p.level().getGameTime()), r.held, r.kinds);
    }

    private static void drop(ServerPlayer p) {
        RUNS.remove(p.getUUID());
        p.getAttribute(Attributes.ATTACK_SPEED).removeModifier(ID);
        ComboPayload.send(p, 0, 0, false, List.of());
    }

    /** What kind of hit {@code source} is, or null if it is no hit of {@code p}'s own (a sear, a spell, a blast). */
    private static Kind kind(ServerPlayer p, DamageSource source) {
        if (source.getDirectEntity() instanceof AbstractArrow)
            return Kind.SHOT;
        if (source.getDirectEntity() != p || !source.is(DamageTypes.PLAYER_ATTACK))
            return null;
        if (DamageResolver.bullet())
            return Kind.SHOT;
        if (CombatState.of(p).phase() == CombatPhase.KICK)
            return Kind.KICK;
        ItemStack weapon = Stances.bare(p) ? ItemStack.EMPTY : StrikeSource.weapon(p, source);
        return struck(p, weapon);
    }

    /** What kind of blow {@code p} strikes with {@code weapon}: the blow of the style it is swung in, so one weapon can be two kinds. */
    public static Kind struck(ServerPlayer p, ItemStack weapon) {
        if (weapon.isEmpty())
            return Kind.FIST;
        if (weapon.getItem() instanceof GunItem)
            return GunSpec.of(weapon).filter(g -> g.has("bayonet")).isPresent() ? Kind.PIERCE : Kind.BLUNT;
        Strike.Offered how = Strike.of(p, weapon);
        if (how == null) // not modular: an edge by its tag, anything else a club
            return weapon.is(ItemTags.SWORDS) || weapon.is(ItemTags.AXES) ? Kind.CUT : Kind.BLUNT;
        return switch (how.style().blow()) {
            case SLASH -> Kind.CUT;
            case PIERCE -> Kind.PIERCE;
            case BLUNT -> Kind.BLUNT;
        };
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0f || !(event.getSource().getEntity() instanceof ServerPlayer p) || event.getEntity() == p || replaying)
            return;
        Kind kind = kind(p, event.getSource());
        if (kind == null)
            return;
        Chase.hit(p, event.getEntity());
        MeleeStances.hit(p, event.getEntity());
        Streak.hit(p);
        if (!Skills.unlocked(p, SkillKey.RISING_TEMPO))
            return;
        long now = p.level().getGameTime();
        Run r = RUNS.computeIfAbsent(p.getUUID(), k -> new Run());
        if (r.hitAt == now)
            return; // one swing or one load of shot through several bodies is one hit
        r.count = Math.min(MAX, r.count + 1 + (r.last != null && r.last != kind ? 1 : 0) + (r.target != null && r.target != event.getEntity() ? 1 : 0));
        r.last = kind;
        r.kinds.remove(kind);
        r.kinds.add(kind);
        if (r.kinds.size() > KINDS)
            r.kinds.remove(0);
        r.hitAt = now;
        r.until = now + window(p);
        r.target = event.getEntity();
        r.held = holds(r.target);
        show(p, r);
        Vec3 c = r.target.getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), c, CastFx.GOLD, 0.5f + r.count * 0.1f, 5);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.5f, 0.9f + r.count * 0.07f);
        if (r.count >= INTERRUPT_AT && Skills.unlocked(p, SkillKey.NO_BREATHING_ROOM))
            interrupt(p, r, now);
    }

    /** No breathing room: a creature flinches out of its attack; a player loses the swing or the charging cast, and is never stunned. */
    private static void interrupt(ServerPlayer p, Run r, long now) {
        LivingEntity t = r.target;
        if (!t.isAlive() || now < r.interrupted.getOrDefault(t.getId(), 0L))
            return;
        r.interrupted.put(t.getId(), now + INTERRUPT_EVERY);
        t.stopUsingItem();
        if (t instanceof ServerPlayer other) {
            other.resetAttackStrengthTicker();
            Casts.interrupt(other);
        } else
            CombatTicker.stagger(t, FLINCH_TICKS, ParryTuning.STAGGER_SLOW);
        CastFx.pulse(p.serverLevel(), t.getBoundingBox().getCenter(), p.getLookAngle(), 0xFFFFFF, 1f, 5);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_SHATTER.get(), 0.6f, 1.5f);
    }

    private static boolean holds(LivingEntity t) {
        return t.isAlive() && !t.isRemoved() && (CombatState.of(t).phase() == CombatPhase.STAGGER || t.hasEffect(MobEffects.BLINDNESS));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (RUNS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Run r = RUNS.get(p.getUUID());
        if (r == null)
            return;
        long now = p.level().getGameTime();
        boolean held = holds(r.target);
        if (held)
            r.until = now + window(p);
        if (held != r.held) {
            r.held = held;
            ComboPayload.send(p, r.count, window(p), held, r.kinds);
        }
        if (now >= r.until)
            drop(p);
    }
}
