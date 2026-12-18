// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/** Every {@link Organic} from {@code data/<namespace>/organic/*.json}, mirrored to the client so the recipe browser can build the same rows. */
public class OrganicTable extends DataTable<Organic> {

    private static final OrganicTable INSTANCE = new OrganicTable();

    private Map<ResourceLocation, Organic> byId = Map.of();

    private OrganicTable() {
        super("organic", Organic.CODEC, Organic.CODEC, "organics");
    }

    public static OrganicTable get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        if (file.isJsonObject() && !file.getAsJsonObject().has("id")) {
            JsonObject copy = file.getAsJsonObject().deepCopy();
            copy.addProperty("id", id.toString());
            return copy;
        }
        return file;
    }

    @Override
    protected void loaded(List<Organic> rows) {
        Map<ResourceLocation, Organic> all = new LinkedHashMap<>();
        rows.forEach(r -> all.put(r.id(), r));
        byId = Map.copyOf(all);
    }

    public Optional<Organic> find(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<Organic> all() {
        return List.copyOf(byId.values());
    }
}
