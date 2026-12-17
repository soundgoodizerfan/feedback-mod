// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import com.google.gson.JsonElement;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/**
 * Every {@link Compound} from {@code data/<namespace>/compound/*.json}, keyed by file name (the name a food's {@code compounds} uses). Meal effects are applied on
 * the server and the brewing screen previews with the same table, so it is mirrored: both sides read one set of rows.
 */
public class CompoundTable extends DataTable<Compound> {

    private static final CompoundTable INSTANCE = new CompoundTable();

    private Map<String, Compound> byName = Map.of();

    private CompoundTable() {
        super("compound", Compound.CODEC, Compound.CODEC, "compounds");
    }

    public static CompoundTable get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        if (file.isJsonObject())
            file.getAsJsonObject().addProperty("name", id.getPath());
        return file;
    }

    @Override
    protected void loaded(java.util.List<Compound> rows) {
        Map<String, Compound> map = new TreeMap<>();
        rows.forEach(c -> map.put(c.name(), c));
        byName = java.util.Collections.unmodifiableMap(map);
    }

    /** The compound a name stands for. */
    public Optional<Compound> find(String name) {
        return Optional.ofNullable(byName.get(name));
    }

    public Map<String, Compound> all() {
        return byName;
    }
}
