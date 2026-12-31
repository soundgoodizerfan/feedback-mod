// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;

/**
 * A suit wearer's own senses and actions, named by a program card as the signal {@code feedback:wearer/<name>} (a sense) or, for an
 * action, by its ordinal on a card of kind {@link #KIND}, as {@code RobotChannel} does for a robot. An action is a switch the program holds on or
 * off: a rising edge of a switch toggles the suit switch on, a falling edge off; a rising edge of a cast key fires what is slotted there
 * ({@code Casts.fire}, every check a key press gets), and a held cast stays held while the signal stays on. A program cannot do what the wearer
 * could not: it fires only what the wearer has slotted and owns.
 */
public enum WearerChannel {
    HEALTH(false, false), HUNGER(false, false), STAMINA(false, false), SUIT_HEAT(false, false), SUIT_CHARGE(false, false),
    FALL_SPEED(false, false), IN_WATER(false, true), ON_FIRE(false, true), SCAN_HOSTILES(false, false), SCAN_NEAREST(false, false),
    LENS_ON(false, true), NIGHT_ON(false, true), THERMAL_ON(false, true), STRIDE_ON(false, true), MAGNET_ON(false, true),
    MAGBOOTS_ON(false, true), CLOAK_ON(false, true), PACK_ON(false, true),
    SWITCH_LENS(true, true), SWITCH_NIGHT(true, true), SWITCH_THERMAL(true, true), SWITCH_STRIDE(true, true), SWITCH_MAGNET(true, true),
    SWITCH_MAGBOOTS(true, true), SWITCH_CLOAK(true, true), SWITCH_PACK(true, true),
    CAST_1(true, true), CAST_2(true, true), CAST_3(true, true), CAST_4(true, true), CAST_5(true, true),
    MARK_PREV(true, true), MARK_NEXT(true, true), MARK_HEAD(true, true), MARK_CHEST(true, true), MARK_LEGS(true, true), MARK_FEET(true, true),
    MARK_LAY(true, true), MARK_FIRE(true, true), MARK_PICKED(false, true), MARK_DISTANCE(false, false), MARK_CHANCE(false, false),
    MARK_COUNT(false, false), BRACER_CHARGE(false, false);

    private final boolean actuator, bool;

    WearerChannel(boolean actuator, boolean bool) {
        this.actuator = actuator;
        this.bool = bool;
    }

    public boolean actuator() {
        return actuator;
    }

    public boolean bool() {
        return bool;
    }

    /** The kind every wearer channel is. */
    public static final net.minecraft.resources.ResourceLocation KIND = Feedback.id("data_kind/wearer");

    private static final WearerChannel[] ALL = values();

    public net.minecraft.resources.ResourceLocation signal() {
        return Feedback.id("wearer/" + name().toLowerCase(java.util.Locale.ROOT));
    }

    @Nullable
    public static WearerChannel ofSignal(net.minecraft.resources.ResourceLocation signal) {
        if (!signal.getNamespace().equals(Feedback.MOD_ID) || !signal.getPath().startsWith("wearer/"))
            return null;
        String name = signal.getPath().substring(7);
        for (WearerChannel c : ALL)
            if (c.name().toLowerCase(java.util.Locale.ROOT).equals(name))
                return c;
        return null;
    }

    @Nullable
    public static WearerChannel of(int ordinal) {
        return ordinal >= 0 && ordinal < ALL.length ? ALL[ordinal] : null;
    }

    /** The switch an {@code SWITCH_*} action drives, or null. */
    @Nullable
    public Ability ability() {
        if (!name().startsWith("SWITCH_") && !name().endsWith("_ON"))
            return null;
        String n = name().startsWith("SWITCH_") ? name().substring(7) : name().substring(0, name().length() - 3);
        for (Ability a : Ability.values())
            if (a.name().equals(n))
                return a;
        return null;
    }

    /** The cast key (0 to 4) a {@code CAST_n} action presses, or -1. */
    public int castKey() {
        return name().startsWith("CAST_") ? name().charAt(5) - '1' : -1;
    }

    public String langKey() {
        return "suit.feedback.channel." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Tells the program evaluator which wearer signals are two-state; called once at start-up. */
    public static void declareSignals() {
        for (WearerChannel c : ALL)
            if (!c.actuator && c.bool)
                io.github.soundgoodizerfan.feedback.control.data.Signals.declareBoolean(c.signal());
    }
}
