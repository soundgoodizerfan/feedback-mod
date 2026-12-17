// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/**
 * Every {@link GunOption} from {@code data/<namespace>/gun_option/*.json}, synced to the client: the bake runs on both sides (the Stand, the
 * Engineering Table and a tooltip all ask what a gun does).
 */
public final class GunOptions extends DataTable<GunOption> {

    public static final String DIRECTORY = "gun_option";

    private static final GunOptions INSTANCE = new GunOptions();

    /** The rows {@link #known} last indexed, and the index: the bake asks for an option on every part, so the map is built once per set of rows. */
    private record Index(List<GunOption> rows, Map<ResourceLocation, GunOption> byId) {
    }

    private static volatile Index index = new Index(null, Map.of());

    private GunOptions() {
        super(DIRECTORY, GunOption.CODEC, GunOption.CODEC, "gun options");
    }

    public static GunOptions get() {
        return INSTANCE;
    }

    /** A file does not write its id: it is the file's. */
    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        JsonObject object = file.getAsJsonObject().deepCopy();
        object.addProperty("id", id.toString());
        return object;
    }

    /** The options this JVM knows: the client's copy when it has one, else the server's. */
    public static Map<ResourceLocation, GunOption> known() {
        List<GunOption> rows = INSTANCE.clientEntries().isEmpty() ? INSTANCE.entries() : INSTANCE.clientEntries();
        Index seen = index;
        if (seen.rows() == rows)
            return seen.byId();
        Map<ResourceLocation, GunOption> byId = new TreeMap<>();
        rows.forEach(o -> byId.put(o.id(), o));
        index = new Index(rows, Map.copyOf(byId));
        return index.byId();
    }

    public static Optional<GunOption> find(ResourceLocation id) {
        return Optional.ofNullable(known().get(id));
    }

    /** The option machined as {@code form}, if any. */
    public static Optional<GunOption> ofForm(String form) {
        return known().values().stream().filter(o -> o.form().equals(form)).findFirst();
    }
}
