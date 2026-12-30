// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;


import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The stamina meter, the one meter in the combat kit (user ruling 2026-10-24): casts spend it, and it comes back
 * once the fighter has gone {@link #DELAY_TICKS} without spending, paid for in hunger as it refills. Exact value server-side; the attachment holds
 * whole points, written only when they change. Spending also trains the bar's size ({@link #TRAINED_MAX}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Stamina {

    /** The untrained bar, and the largest it can be trained to. STAND-IN ceiling. */
    public static final int BASE_MAX = 100, TRAINED_MAX = 250;
    /**
     * STAND-IN: stamina that must be spent to grow the bar by its next point: {@code TRAIN_FIRST} for the first,
     * {@code TRAIN_STEP} more for each after it, about 76,000 for the whole way.
     */
    public static final float TRAIN_FIRST = 60f, TRAIN_STEP = 6f;
    /** Ticks after a spend before it refills, and points regained per tick after that. */
    public static final int DELAY_TICKS = 25;
    public static final float REGEN = 0.6f;
    /**
     * STAND-IN: regen grows with the bar's size to this power. Under 1, so a bigger bar still takes longer to fill,
     * but only by the square root: 2.5 times the bar refills about 1.6 times as long.
     */
    public static final float REGEN_GROWTH = 0.5f;
    /** STAND-IN: below this the bar counts as low. */
    public static final float LOW = 30f;
    /** Hunger paid per point regained, vanilla exhaustion (4 is one hunger point): 100 points refilled cost 3 exhaustion. */
    public static final float EXHAUSTION_PER_POINT = 0.03f;

    private record Level(float value, long lastSpent) {
    }

    private static final io.github.soundgoodizerfan.feedback.core.Transient<Level> LEVELS = io.github.soundgoodizerfan.feedback.core.Transient.create();

    private Stamina() {
    }

    public static float get(ServerPlayer p) {
        Level l = LEVELS.get(p.getUUID());
        return l == null ? CastState.of(p).stamina() : l.value();
    }

    /** Takes {@code cost} if there is that much. @return whether it did. */
    public static boolean spend(ServerPlayer p, float cost) {
        cost = io.github.soundgoodizerfan.feedback.potion.Adrenaline.cost(p, cost);
        float have = get(p);
        if (have < cost)
            return false;
        put(p, have - cost, p.level().getGameTime());
        train(p, cost);
        return true;
    }

    /** The size of this fighter's bar. */
    public static int max(ServerPlayer p) {
        return CastState.of(p).max() + io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.mailed(p);
    }

    /** Banks {@code spent} stamina as training: the bar grows a point each time enough is banked, for good. */
    private static void train(ServerPlayer p, float spent) {
        CastState s = CastState.of(p);
        if (s.max() >= TRAINED_MAX || spent <= 0)
            return;
        int max = s.max();
        float banked = s.trained() + spent;
        while (max < TRAINED_MAX && banked >= pointCost(max)) {
            banked -= pointCost(max);
            max++;
        }
        CastState.set(p, s.withTraining(max, max < TRAINED_MAX ? banked : 0f));
        if (max > s.max())
            p.displayClientMessage(Component.translatable("message.feedback.stamina_trained", max), true);
    }

    private static float pointCost(int max) {
        return TRAIN_FIRST + TRAIN_STEP * (max - BASE_MAX);
    }

    /** Refills stamina to {@code to} (capped at {@link #max}), as a rest does: the regen pause starts again. */
    public static void restore(ServerPlayer p, float to) {
        put(p, Math.max(get(p), Math.min(max(p), to)), p.level().getGameTime());
    }

    /** Adds {@code amount} (capped at {@link #max}) without pausing regen: a gift, not a rest. */
    public static void gain(ServerPlayer p, float amount) {
        Level l = LEVELS.get(p.getUUID());
        put(p, Math.min(max(p), get(p) + amount), l == null ? 0 : l.lastSpent());
    }

    /** Brings the exact value down to the bar's size after the bar shrank (a lich keeps half its bar). */
    public static void clampToMax(ServerPlayer p) {
        Level l = LEVELS.get(p.getUUID());
        if (get(p) > max(p))
            put(p, max(p), l == null ? 0 : l.lastSpent());
    }

    private static void put(ServerPlayer p, float value, long lastSpent) {
        LEVELS.put(p.getUUID(), new Level(value, lastSpent));
        int whole = Math.round(value);
        CastState s = CastState.of(p);
        if (s.stamina() != whole)
            CastState.set(p, s.withStamina(whole));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Level l = LEVELS.get(p.getUUID());
        if (l == null) {
            LEVELS.put(p.getUUID(), new Level(CastState.of(p).stamina(), 0));
            return;
        }
        int max = max(p);
        if (l.value() < max && p.level().getGameTime() - l.lastSpent() > io.github.soundgoodizerfan.feedback.potion.SecondWind.delay(p, DELAY_TICKS)) {
            float base = REGEN * (float) Math.pow(max / (double) BASE_MAX, REGEN_GROWTH);
            float regen = base * (1f + io.github.soundgoodizerfan.feedback.process.FoodPerk.trait(p, "stamina_regen"))
                    * io.github.soundgoodizerfan.feedback.potion.SecondWind.regenFactor(p) * io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.regenFactor(p)
                    * io.github.soundgoodizerfan.feedback.potion.Ward.regenFactor(p)
                    * (Combo.count(p) > 0 ? 1f + Stats.of(p, Stat.COMBO_STAMINA) : 1f);
            float to = Math.min(max, l.value() + regen);
            p.causeFoodExhaustion((to - l.value()) * EXHAUSTION_PER_POINT);
            io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.regained(p, to - l.value());
            put(p, to, l.lastSpent());
        }
    }
}
