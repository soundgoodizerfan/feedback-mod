// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.ItemStack;

/**
 * The mark of a thing built without its volume. It is never taken off.
 *
 * @param volume the volume it was built without, as a school field ({@code "explosives:1"}).
 * @param life   ticks of real work left before it breaks.
 * @param proven whether it has done its job, so the Engineering Table can write its volume up from it.
 * @param jobs   how often it has done its job again since, which earns its test notes.
 * @param ran    ticks of a running job towards the next of them.
 * @param spent  what the grid held when a thing with no parts of its own (a laser) was built, one of each slot: the table gives them back
 *               when it is written up, and reads their materials. Empty for a modular build, which knows its own parts. Never mutated.
 */
public record Prototype(String volume, int life, boolean proven, int jobs, int ran, List<ItemStack> spent) {

    /** The most test notes a prototype earns: the first for one job more, and each after it for twice as many as the last. */
    public static final int MAX_NOTES = 4, MAX_JOBS = (1 << MAX_NOTES) - 1;

    public static final Codec<Prototype> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("volume").forGetter(Prototype::volume),
            Codec.INT.fieldOf("life").forGetter(Prototype::life),
            Codec.BOOL.optionalFieldOf("proven", false).forGetter(Prototype::proven),
            Codec.INT.optionalFieldOf("jobs", 0).forGetter(Prototype::jobs),
            Codec.INT.optionalFieldOf("ran", 0).forGetter(Prototype::ran),
            ItemStack.CODEC.listOf().optionalFieldOf("spent", List.of()).forGetter(Prototype::spent)).apply(i, Prototype::new));

    /** A new one, which has done nothing yet. */
    public Prototype(String volume, int life, List<ItemStack> spent) {
        this(volume, life, false, 0, 0, spent);
    }

    public Prototype withLife(int ticks) {
        return new Prototype(volume, ticks, proven, jobs, ran, spent);
    }

    public Prototype asProven() {
        return new Prototype(volume, life, true, jobs, ran, spent);
    }

    /** This one after another whole job. */
    public Prototype withJob() {
        return new Prototype(volume, life, proven, Math.min(MAX_JOBS, jobs + 1), ran, spent);
    }

    /** This one after {@code ticks} more of a running job. */
    public Prototype withRun(int ticks) {
        int sum = ran + ticks, each = ModularTuning.PROTOTYPE_JOB_TICKS;
        return new Prototype(volume, life, proven, Math.min(MAX_JOBS, jobs + sum / each), sum % each, spent);
    }

    /** Test notes earned: 1, 3, 7 and 15 jobs. */
    public int notes() {
        return 31 - Integer.numberOfLeadingZeros(jobs + 1);
    }

    /** Jobs to the next note. */
    public int toNext() {
        return (2 << notes()) - 1 - jobs;
    }

    // stacks have no equality of their own, and marked items stack by this
    @Override
    public boolean equals(Object o) {
        return o instanceof Prototype p && life == p.life && proven == p.proven && jobs == p.jobs && ran == p.ran && volume.equals(p.volume)
                && ItemStack.listMatches(spent, p.spent);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 * volume.hashCode() + life) + jobs) + ran + (proven ? 1 : 0) + 961 * ItemStack.hashStackList(spent);
    }
}
