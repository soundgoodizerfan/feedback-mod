// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What each {@code kind} named in an {@link Attunements.Behaviour} does at runtime
 *. A kind is a coupling a part can have; the effect row picks one per role
 * and polarity, so a new effect is a row and a new kind is one registration here. A kind with no entry for a moment
 * does nothing at that moment; one that no map knows (a pure bake kind such as {@code fracture}, which only shifts
 * flaws through {@link Attunements#flawShift}) is not an error.
 *
 * <p>Three moments, the ones the existing kinds needed: the wielder's blow lands ({@link Strike}), the wearer is struck
 * ({@link Struck}), and the part is a flame in the hand ({@link Flame}). Add a moment when a kind needs one; keep each
 * handler to the one thing it does.
 */
public final class AttunementKinds {

    private AttunementKinds() {
    }

    /** The wielder's blow is landing: change the event or its target. */
    @FunctionalInterface
    public interface Strike {
        void apply(LivingIncomingDamageEvent event, MaterialPerks.Attunement attunement);
    }

    /** The wearer was struck by {@code attacker}. */
    @FunctionalInterface
    public interface Struck {
        void apply(LivingEntity attacker, MaterialPerks.Attunement attunement);
    }

    /** {@code wearer} was struck by {@code attacker}, for a plate that also acts on or for whoever wears it. */
    @FunctionalInterface
    public interface Answer {
        void apply(LivingEntity attacker, LivingEntity wearer, MaterialPerks.Attunement attunement);
    }

    /** The heat the part burns the holder at, or null. */
    @FunctionalInterface
    public interface Flame {
        Tu of(MaterialPerks.Attunement attunement);
    }

    private static final Map<String, Strike> STRIKE = new HashMap<>();
    private static final Map<String, Answer> STRUCK = new HashMap<>();
    private static final Map<String, Flame> FLAME = new HashMap<>();

    public static void onStrike(String kind, Strike handler) {
        STRIKE.put(kind, handler);
    }

    public static void onStruck(String kind, Struck handler) {
        STRUCK.put(kind, (attacker, wearer, attunement) -> handler.apply(attacker, attunement));
    }

    public static void onAnswer(String kind, Answer handler) {
        STRUCK.put(kind, handler);
    }

    public static void onFlame(String kind, Flame handler) {
        FLAME.put(kind, handler);
    }

    /** Ticks before an echo lands (past the target's 10-tick hurt immunity, or it would be swallowed), and before a lagging word does. [OPEN] until played. */
    private static final int ECHO_TICKS = 12, LAG_TICKS = 60;
    /** True while damage from an echo, a lag or a lost wager lands: it is no blow of its own, so no word acts on it. */
    private static boolean landing;

    public static boolean landing() {
        return landing;
    }

    public static void strike(LivingIncomingDamageEvent event, MaterialPerks.Attunement attunement) {
        Strike handler = STRIKE.get(attunement.kind());
        if (handler == null)
            return;
        LivingEntity target = event.getEntity();
        if (attunement.twists().isEmpty() || !attunement.reach().blow() || !(event.getSource().getEntity() instanceof LivingEntity wielder)) {
            handler.apply(event, attunement);
            return;
        }
        MaterialPerks.Attunement a = settle(attunement, wielder, target, false);
        if (a == null)
            return;
        float amount = event.getAmount();
        if (a.kind().equals(attunement.kind()))
            time(a, target, wielder, () -> handler.apply(event, a), () -> land(target, event.getSource(), amount, a));
        else {
            Runnable back = () -> land(wielder, target instanceof net.minecraft.world.entity.player.Player p ? p.damageSources().playerAttack(p)
                    : target.damageSources().mobAttack(target), amount, a);
            time(a, wielder, target, back, back);
        }
    }

    public static void struck(LivingEntity attacker, LivingEntity wearer, MaterialPerks.Attunement attunement) {
        Answer handler = STRUCK.get(attunement.kind());
        if (handler == null)
            return;
        if (attunement.twists().isEmpty() || !attunement.reach().blow()) {
            handler.apply(attacker, wearer, attunement);
            return;
        }
        MaterialPerks.Attunement a = settle(attunement, wearer, attacker, true);
        if (a == null)
            return;
        boolean lost = !a.kind().equals(attunement.kind());
        Answer does = STRUCK.get(a.kind());
        if (does == null)
            return;
        LivingEntity body = lost ? wearer : attacker, by = lost ? attacker : wearer;
        Runnable act = () -> does.apply(body, by, a);
        time(a, body, by, act, act);
    }

    /**
     * What a blow decides of a twisted word: how well {@code self} knows {@code other} (Adapt, Aloof), the coin (Wager: double, or the opposite
     * word, which then lands on {@code self}), and what Fury takes and Temper gives. Null when the word does nothing.
     */
    private static MaterialPerks.Attunement settle(MaterialPerks.Attunement a, LivingEntity self, LivingEntity other, boolean plate) {
        var twists = a.twists();
        float factor = twists.contains(Twist.LAG) ? Twist.FULL : 1f;
        if (twists.contains(Twist.ADAPT) || twists.contains(Twist.ALOOF))
            factor *= AdaptKinds.twist(self, other, plate, twists.contains(Twist.ALOOF));
        boolean lost = twists.contains(Twist.WAGER) && self.getRandom().nextBoolean();
        if (twists.contains(Twist.WAGER) && !lost)
            factor *= Twist.FULL;
        int level = Twist.level(a.level(), factor);
        if (level <= 0 || lost && !(plate ? STRUCK : STRIKE).containsKey(a.opposite()))
            return null;
        FuryKinds.settle(self, twists, level);
        return a.at(level, lost);
    }

    /** Runs {@code now} at once, or for an echo {@code later} as well, or for a lag {@code later} alone; what is late needs both still there. */
    private static void time(MaterialPerks.Attunement a, LivingEntity body, LivingEntity by, Runnable now, Runnable later) {
        boolean lag = a.twists().contains(Twist.LAG);
        if (!lag)
            now.run();
        if (lag || a.twists().contains(Twist.ECHO))
            RecallKinds.later(lag ? LAG_TICKS : ECHO_TICKS, () -> {
                if (body.isAlive() && !by.isRemoved() && body.level() == by.level())
                    later.run();
            });
    }

    /** {@code a} acts on {@code body} as a blow of {@code amount} would have it act, with no blow: only damage the word itself adds lands. */
    private static void land(LivingEntity body, net.minecraft.world.damagesource.DamageSource source, float amount, MaterialPerks.Attunement a) {
        Strike handler = STRIKE.get(a.kind());
        if (handler == null)
            return;
        var blow = new LivingIncomingDamageEvent(body, new net.neoforged.neoforge.common.damagesource.DamageContainer(source, amount));
        boolean before = landing;
        landing = true;
        try {
            handler.apply(blow, a);
            float extra = blow.isCanceled() ? 0f : blow.getAmount() - amount;
            if (extra > 0f)
                body.hurt(source, extra);
        } finally {
            landing = before;
        }
    }

    /** The heat {@code attunement} burns its holder at, or null if its kind is not a flame. */
    public static Tu flame(MaterialPerks.Attunement attunement) {
        Flame handler = FLAME.get(attunement.kind());
        return handler == null ? null : handler.of(attunement);
    }

    static {
        ImpulseKinds.register();
        EdgeKinds.register();
        BaneKinds.register();
        HeatKinds.register();
        WardKinds.register();
        MendKinds.register();
        TideKinds.register();
        HoldKinds.register();
        ConductKinds.register();
        RecallKinds.register();
        YieldKinds.register();
        PiezoKinds.register();
        ChargeKinds.register();
        MomentumKinds.register();
        PackKinds.register();
        MarkKinds.register();
        QuellKinds.register();
        EchoKinds.register();
        WagerKinds.register();
        HungerKinds.register();
        BloomKinds.register();
        BaitKinds.register();
        LodeKinds.register();
        SpringKinds.register();
        RingKinds.register();
        ClingKinds.register();
        GleamKinds.register();
        FuryKinds.register();
        RileKinds.register();
        BlendKinds.register();
        FellKinds.register();
        ChromaKinds.register();
    }
}
