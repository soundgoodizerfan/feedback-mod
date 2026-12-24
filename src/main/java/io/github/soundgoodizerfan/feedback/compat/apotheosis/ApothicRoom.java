// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.neoforged.fml.ModList;

/**
 * Reads an Apothic Enchanting room for Feedback's Enchanting Table (MIT, Shadows-of-Fire, read at branch {@code 1.21}, commit {@code eebc552}).
 * Taken: {@code EnchantmentTableStats.gatherStats(LevelReader, BlockPos)} and its accessors (Eterna, Quanta, Arcana, Clues, blacklist), by
 * reflection so there is no compile-time dependency. Rejected: their rolling of enchantments (Quanta here widens the judging band and never
 * rolls), their menu and infusion UI, and the level cap (Eterna above 30 lifts ours instead).
 */
public final class ApothicRoom {

    private static final String STATS = "dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats";

    private static Method gather, eternaFor, tableEterna, quanta, arcana, clues, blacklist;
    private static boolean resolved, ok;

    private ApothicRoom() {
    }

    /** Whether Apothic Enchanting's stats exist: the Eterna ceiling above 30 is lifted only then. */
    public static boolean loaded() {
        return ModList.get().isLoaded("apothic_enchanting");
    }

    /**
     * The rites an Apothic library holds ({@code EnchLibraryTile.getLevelsMap}, enchantment to its highest stored level), by effect and quality; empty
     * for any other block entity. Taken: the map accessor. Rejected: their points economy, extraction and book output.
     */
    public static Map<ResourceLocation, Float> libraryRites(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be == null || !loaded() || !be.getClass().getSuperclass().getName().equals("dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile"))
            return Map.of();
        try {
            Map<ResourceLocation, Float> out = new HashMap<>();
            Map<?, ?> levels = (Map<?, ?>) be.getClass().getMethod("getLevelsMap").invoke(be);
            for (Map.Entry<?, ?> e : levels.entrySet()) {
                Holder<Enchantment> holder = (Holder<Enchantment>) e.getKey();
                int level = ((Number) e.getValue()).intValue();
                holder.unwrapKey().ifPresent(k -> Rites.riteOf(k.location(), level, holder.value().getMaxLevel()).ifPresent(r -> out.merge(r.getKey(), r.getValue(), Math::max)));
            }
            return out;
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("apothic library could not be read at {}", be.getBlockPos(), broken);
            return Map.of();
        }
    }

    /** Whether {@code state} is Apothic Enchanting's filtering shelf. */
    public static boolean filtering(net.minecraft.world.level.block.state.BlockState state) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("apothic_enchanting") && id.getPath().equals("filtering_shelf");
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            try {
                Class<?> c = Class.forName(STATS);
                gather = c.getMethod("gatherStats", LevelReader.class, BlockPos.class);
                eternaFor = c.getMethod("eterna", Player.class);
                tableEterna = c.getMethod("tableEterna");
                quanta = c.getMethod("quanta");
                arcana = c.getMethod("arcana");
                clues = c.getMethod("clues");
                blacklist = c.getMethod("blacklist");
                ok = true;
            } catch (ReflectiveOperationException missing) {
                Feedback.LOGGER.warn("apothic_enchanting is loaded but {} was not found: room stats are off", STATS);
            }
        }
        return ok;
    }

    /** The debug shelf's room: every Apothic stat at its top, nothing hidden; {@link Rites.Room#NONE} when Apothic Enchanting is absent. */
    public static Rites.Room perfect() {
        return loaded() ? new Rites.Room(100, 100, 100, 3, Set.of()) : Rites.Room.NONE;
    }

    /** The room around the table at {@code table}; {@link Rites.Room#NONE} when Apothic Enchanting is absent. {@code player} limits Eterna by their attribute (null: the table's own). */
    public static Rites.Room read(Level level, BlockPos table, Player player) {
        if (!loaded() || !resolve())
            return Rites.Room.NONE;
        // A raven table's dials replace the shelves' stats, so they are not gathered.
        try {
            Object stats = gather.invoke(null, level, table);
            float eterna = (Float) (player == null ? tableEterna.invoke(stats) : eternaFor.invoke(stats, player));
            int q = Math.round((Float) quanta.invoke(stats)), a = Math.round((Float) arcana.invoke(stats)), c = (Integer) clues.invoke(stats);
            Set<ResourceLocation> banned = new HashSet<>();
            for (Object holder : (Set<?>) blacklist.invoke(stats))
                ((Holder<Enchantment>) holder).unwrapKey().ifPresent(k -> banned.add(k.location()));
            Set<ResourceLocation> hidden = new HashSet<>();
            for (Attunements.Effect e : Attunements.known().values())
                if (java.util.stream.Stream.concat(e.books().stream(), e.mirrorBooks().stream()).anyMatch(b -> banned.contains(b.id())))
                    hidden.add(e.id());
            return new Rites.Room(Math.round(eterna), q, a, c, hidden);
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("apothic room stats failed at {}", table, broken);
            return Rites.Room.NONE;
        }
    }
}
