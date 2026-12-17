// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * One figure of a {@link Material} that belongs to a single domain, not to the core: a neutron block, a catalyst, a pH, a mana capacity.
 * A domain declares its facet once (name, how the file writes it, what absence reads as) and reads it with {@code material.get(FACET)};
 * the material file stays flat, each facet taking the keys its codec names at the top level of the file. A key no registered facet names is
 * ignored, so a compat facet registers only when its mod is loaded and an absent mod's keys cost nothing.
 *
 * @param name  what the facet is called in logs.
 * @param codec how the file writes it (its own keys, optional ones absent when the figure is).
 * @param none  what {@code get} answers when the file states nothing: an empty optional, false, an empty map.
 */
public record MaterialFacet<T>(String name, MapCodec<T> codec, T none) {

    private static final List<MaterialFacet<?>> REGISTERED = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Declares a facet; a material file read afterwards carries it. Declare every facet before the first material is read. */
    public static <T> MaterialFacet<T> register(String name, MapCodec<T> codec, T none) {
        MaterialFacet<T> facet = new MaterialFacet<>(name, codec, none);
        REGISTERED.add(facet);
        return facet;
    }

    /** Declares a facet built elsewhere (a compat facet, constructed without registering so that loading its class changes nothing). */
    public static <T> void register(MaterialFacet<T> facet) {
        REGISTERED.add(facet);
    }

    /** Every facet declared so far. */
    public static List<MaterialFacet<?>> registered() {
        return REGISTERED;
    }

    /** The facets of a material file, as one map codec over the file's flat keys. Only a figure that differs from its facet's {@code none} is kept. */
    static final MapCodec<Map<MaterialFacet<?>, Object>> CODEC = new MapCodec<>() {
        @Override
        public <O> Stream<O> keys(DynamicOps<O> ops) {
            List<O> keys = new ArrayList<>();
            for (MaterialFacet<?> f : registered())
                f.codec().keys(ops).forEach(keys::add);
            return keys.stream();
        }

        @Override
        public <O> DataResult<Map<MaterialFacet<?>, Object>> decode(DynamicOps<O> ops, MapLike<O> input) {
            MaterialFacets.init();
            Map<MaterialFacet<?>, Object> out = new LinkedHashMap<>();
            for (MaterialFacet<?> f : registered()) {
                DataResult<?> r = f.codec().decode(ops, input);
                if (r.error().isPresent())
                    return DataResult.error(() -> f.name() + ": " + r.error().get().message());
                Object value = r.result().orElse(null);
                if (value != null && !Objects.equals(value, f.none()))
                    out.put(f, value);
            }
            return DataResult.success(out);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public <O> RecordBuilder<O> encode(Map<MaterialFacet<?>, Object> input, DynamicOps<O> ops, RecordBuilder<O> prefix) {
            for (Map.Entry<MaterialFacet<?>, Object> e : input.entrySet())
                prefix = ((MapCodec) e.getKey().codec()).encode(e.getValue(), ops, prefix);
            return prefix;
        }
    };
}
