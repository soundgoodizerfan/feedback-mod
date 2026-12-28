// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.ItemStack;

/**
 * The mark of a thing built without its volume. It is never taken off.
 *
 * @param volume the volume it was built without, as a school field ({@code "explosives:1"}).
 * @param life   ticks of real work left before it breaks.
 * @param proven whether it has done its job, so the Engineering Table can write its volume up from it.
 * @param spent  what the grid held when a thing with no parts of its own (a laser) was built, one of each slot: the table gives them back
 *               when it is written up, and reads their materials. Empty for a modular build, which knows its own parts. Never mutated.
 */
public record Prototype(String volume, int life, boolean proven, List<ItemStack> spent) {

    public static final Codec<Prototype> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("volume").forGetter(Prototype::volume),
            Codec.INT.fieldOf("life").forGetter(Prototype::life),
            Codec.BOOL.optionalFieldOf("proven", false).forGetter(Prototype::proven),
            ItemStack.CODEC.listOf().optionalFieldOf("spent", List.of()).forGetter(Prototype::spent)).apply(i, Prototype::new));

    public Prototype withLife(int ticks) {
        return new Prototype(volume, ticks, proven, spent);
    }

    public Prototype asProven() {
        return new Prototype(volume, life, true, spent);
    }

    // stacks have no equality of their own, and marked items stack by this
    @Override
    public boolean equals(Object o) {
        return o instanceof Prototype p && life == p.life && proven == p.proven && volume.equals(p.volume) && ItemStack.listMatches(spent, p.spent);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * volume.hashCode() + life) + (proven ? 1 : 0) + 961 * ItemStack.hashStackList(spent);
    }
}
