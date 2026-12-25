// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.instrument;

import net.minecraft.network.chat.Component;

/**
 * An item that converts one of the player's adjectives into a figure.
 *
 * <h2>The point of this interface</h2>
 * Before it, every instrument meant its own display code: which tooltip it changed, how the line
 * was worded, where the reading came from. That is the shape where a thermometer costs a day and
 * a fourth instrument costs a week.
 * <p>
 * An instrument now declares three things and nothing else — what it can read, how finely, and
 * what to call it — and every display in the mod already knows what to do with that. A new
 * instrument touches no tooltip, no HUD and no compat code.
 *
 * <h2>Resolution is here from the start on purpose</h2>
 * Philosophy 10 says each tier of instrument buys <em>significant figures</em>, not access: a
 * crude thermometer reads to 25 Tu and a good one to 0.1, and both are reading the same world.
 * Putting resolution in the interface before any instrument needs it means a tier is one number,
 * rather than a reason to reopen every display.
 */
public interface Instrument {

    /**
     * The truth tier: a resolution of zero, the exact figure the simulation holds. Every
     * {@link Quantity} has it, whether or not any instrument a player can make reaches it, and
     * every display must be able to print it -- so the debug helmet, which answers at this tier
     * for everything, shows the truth rather than whatever the weakest instrument's display was
     * written for (philosophy 10, <em>Every quantity has a truth tier</em>).
     */
    float TRUTH = 0f;

    /** Whether this device measures that quantity at all. */
    boolean canRead(Quantity quantity);

    /**
     * The smallest step this device can distinguish, in the quantity's own units. Zero means it
     * reports the world exactly, which no purchasable instrument should ever do (§8).
     */
    float resolution(Quantity quantity);

    /**
     * The faintest true figure this device reads on its own, in the quantity's units; zero (the default) for a device with no faint tail.
     * Fainter than {@link Instruments#faintest} (the floor over what a fitted circuit's gain buys) it gives no reading at all, which is
     * not a reading of zero. A true zero is a reading.
     */
    default float floor(Quantity quantity) {
        return 0f;
    }

    /**
     * How often, in ticks, this device publishes a fresh reading of that quantity to a program watching it (Feedtape): electrical
     * figures settle fast, a temperature through a thermowell slowly. A device may answer for itself.
     */
    default int publishTicks(Quantity quantity) {
        return switch (quantity) {
            case CURRENT, BAND, STATE, CONTROL -> io.github.soundgoodizerfan.feedback.control.ControlTuning.PUBLISH_TICKS_FAST;
            case TEMPERATURE -> io.github.soundgoodizerfan.feedback.control.ControlTuning.PUBLISH_TICKS_SLOW;
            default -> io.github.soundgoodizerfan.feedback.control.ControlTuning.PUBLISH_TICKS;
        };
    }

    /**
     * This device as the stack carries it: an instrument whose step or range is the stack's own (a liquid thermometer, by what it is built of)
     * answers with one bound to it; every other instrument is the same for every stack.
     */
    default Instrument bind(net.minecraft.world.item.ItemStack stack) {
        return this;
    }

    /**
     * Whether the device gives a number for this true figure. Only a device with a range says no; a reading asked for without a figure
     * ({@code NaN}) is one a ranged device cannot answer, so it never stands in for another.
     */
    default boolean covers(Quantity quantity, float truth) {
        return true;
    }

    /** What this device shows for a true figure: quantised to the step. */
    default float shown(Quantity quantity, float truth) {
        return Instruments.quantise(truth, resolution(quantity));
    }

    /** What to sign a reading with. Every figure the mod shows names the device that took it. */
    Component label();
}
