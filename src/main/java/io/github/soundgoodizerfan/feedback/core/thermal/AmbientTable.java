// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;

/**
 * The temperature everything decays towards: by dimension from this table, then by season, biome and cold room
 * ({@link #at(Level, BlockPos)}, the one owner of a place's temperature). Loaded from
 * {@code data/<namespace>/ambient_temperature/<path>.json}, where {@code <namespace>:<path>} is
 * the dimension's own id -- {@code data/minecraft/ambient_temperature/the_nether.json} is the
 * Nether -- holding {@code {"temperature": <Tu>}}.
 *
 * <h2>Why a dimension and not a biome</h2>
 * The first version of {@link ThermalTuning#AMBIENT_TU} said one figure everywhere, on the grounds that
 * a desert crucible two degrees hotter than a taiga one is a variable nobody can act on. That
 * argument was right about biomes and wrong about dimensions: siting the foundry in the Nether is
 * a decision the player can actually make, it costs something (the trip, the fuel, the ghasts),
 * and it buys a real if modest thing -- a vessel's equilibrium is a weighted mean of its fire and
 * its room, so a hotter room pulls it nearer the flame's ceiling and gets it there sooner. It
 * never lets it pass the flame, because that is a property of the difference-driven model and
 * not of this table. The second answer to "closer to the ceiling" beside insulating at home.
 *
 * <h2>Nothing listed means {@link ThermalTuning#AMBIENT_TU}</h2>
 * Keyed by dimension id and nothing else, so a modded dimension is a line of JSON and an
 * unlisted one is an ordinary room.
 *
 * <h2>The range of a figure</h2>
 * An entry may be any temperature from {@link #MIN_TU} to {@link #MAX_TU}: a frozen moon is -150 and an acid cloud 90. What
 * counts as hot follows the room ({@link ThermalTuning#warmLine}), so a workpiece in a 90 Tu room still reads cold once it is
 * back to 90 and its heat stamp is dropped.
 *
 * <p>Mirrored to the client (a {@code DataTable}) because a tooltip reads a workpiece's
 * temperature there and its cooling floor is this figure; nothing on the client simulates with it.
 */
public class AmbientTable extends io.github.soundgoodizerfan.feedback.core.DataTable<AmbientTable.Entry> {

    /** One dimension's ambient figure, in Tu as a float (the unit rule: a held wrapper outlives its method). */
    public record Entry(ResourceLocation dimension, float temperature) {
        static final Codec<Entry> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(Entry::dimension),
                Codec.floatRange(MIN_TU, MAX_TU).fieldOf("temperature").forGetter(Entry::temperature)).apply(i, Entry::new));
    }


    /** Invented. Absolute zero and a furnace-room ceiling: a place may be anywhere between, and what counts as warm there follows it ({@link ThermalTuning#warmLine}). */
    public static final float MIN_TU = -273f, MAX_TU = 2000f;

    private static final AmbientTable INSTANCE = new AmbientTable();

    // Floats, not Tu, per the unit rule: a held wrapper outlives its method. Wrapped in of().
    private Map<ResourceLocation, Float> byDimension = Map.of();

    private AmbientTable() {
        super("ambient_temperature", Entry.CODEC, Entry.CODEC, "ambient temperatures");
    }

    public static AmbientTable get() {
        return INSTANCE;
    }

    /**
     * What the dimension and the season make of a room, with no place in it: the figure for a null position, an item in a
     * pocket or a figure a client reads. A null level -- a block entity not yet placed -- is the default. Prefer
     * {@link #at(Level, BlockPos)} wherever a place is known.
     */
    public static Tu at(@Nullable Level level) {
        if (level == null)
            return ThermalTuning.AMBIENT_TU;
        Tu base = of(level.dimension().location());
        float shift = SeasonalAmbient.shift(level);
        return shift == 0f ? base : new Tu(clamp(base.value() + shift));
    }

    /**
     * What the air at {@code pos} is at, outside any room a heat pump holds: the dimension's figure, the season, and
     * (in a dimension the table does not list, an ordinary one) the biome's climate by {@link ProcessTuning#CROP_TU_PER_CLIMATE}.
     * The one place a temperature of a place is worked out.
     */
    public static Tu outside(@Nullable Level level, BlockPos pos) {
        Tu base = at(level);
        if (level == null || INSTANCE.byDimension.containsKey(level.dimension().location()))
            return base;
        float climate = level.getBiome(pos).value().getBaseTemperature() - 0.8f;
        return new Tu(clamp(base.value() + climate * ProcessTuning.CROP_TU_PER_CLIMATE));
    }

    /** {@link #outside}, unless a heat pump's cold room encloses {@code pos}, whose own temperature then stands. */
    public static Tu at(@Nullable Level level, BlockPos pos) {
        if (level == null)
            return ThermalTuning.AMBIENT_TU;
        Float room = RoomAmbient.at(level, pos);
        return room != null ? new Tu(room) : outside(level, pos);
    }

    /** Invented. The room temperature under which a place counts as freezing country: a snowy biome's 0 to 4 Tu, with winter or a frozen moon well under. */
    public static final float FREEZING_TU = 5f;

    /** Whether the air at {@code pos} is cold enough to snow, by its temperature and not by a biome flag (the one cold-country test). */
    public static boolean freezing(Level level, BlockPos pos) {
        return at(level, pos).value() < FREEZING_TU;
    }

    private static float clamp(float tu) {
        return Math.max(MIN_TU, Math.min(MAX_TU, tu));
    }

    public static Tu of(ResourceLocation dimension) {
        Float found = INSTANCE.byDimension.get(dimension);
        return found == null ? ThermalTuning.AMBIENT_TU : new Tu(found);
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected com.google.gson.JsonElement prepare(ResourceLocation id, com.google.gson.JsonElement file) {
        if (file.isJsonObject())
            file.getAsJsonObject().addProperty("dimension", id.toString());
        return file;
    }

    @Override
    protected void loaded(java.util.List<Entry> rows) {
        Map<ResourceLocation, Float> loaded = new HashMap<>();
        rows.forEach(e -> loaded.put(e.dimension(), e.temperature()));
        byDimension = Map.copyOf(loaded);
    }
}
