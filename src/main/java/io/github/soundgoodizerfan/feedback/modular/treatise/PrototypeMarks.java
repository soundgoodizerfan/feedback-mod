// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * A chunk's placed prototypes by block position: one place for every kind of block, so no block entity carries its own. An entry counts only
 * while its block still stands there ({@link Prototypes#placed}), so a change nothing told us about leaves no false mark on another block.
 */
public final class PrototypeMarks {

    /** One placed prototype, mutable so that spending life allocates nothing. */
    static final class Placed {
        final Block block;
        final String volume;
        int life, jobs, ran;
        boolean proven;
        final List<ItemStack> spent;

        Placed(Block block, Prototype mark) {
            this.block = block;
            this.volume = mark.volume();
            take(mark);
            this.spent = mark.spent();
        }

        /** Takes on what a changed mark of the same prototype says. */
        void take(Prototype mark) {
            life = mark.life();
            proven = mark.proven();
            jobs = mark.jobs();
            ran = mark.ran();
        }

        Prototype mark() {
            return new Prototype(volume, life, proven, jobs, ran, spent);
        }
    }

    private record Entry(long pos, Block block, Prototype mark) {

        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Entry::block),
                Prototype.CODEC.fieldOf("mark").forGetter(Entry::mark)).apply(i, Entry::new));
    }

    public static final Codec<PrototypeMarks> CODEC = Entry.CODEC.listOf().xmap(PrototypeMarks::new, PrototypeMarks::entries);

    final Long2ObjectOpenHashMap<Placed> at = new Long2ObjectOpenHashMap<>();

    public PrototypeMarks() {
    }

    private PrototypeMarks(List<Entry> entries) {
        for (Entry e : entries)
            at.put(e.pos(), new Placed(e.block(), e.mark()));
    }

    public boolean isEmpty() {
        return at.isEmpty();
    }

    private List<Entry> entries() {
        return at.long2ObjectEntrySet().stream().map((Long2ObjectMap.Entry<Placed> e) -> new Entry(e.getLongKey(), e.getValue().block, e.getValue().mark()))
                .toList();
    }
}
