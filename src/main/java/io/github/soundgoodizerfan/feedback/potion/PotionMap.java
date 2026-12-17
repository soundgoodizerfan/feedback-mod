// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.potion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads every {@link PotionFeature} from {@code data/<namespace>/potion_effect/*.json}, keyed by id. Server only: the screen is sent the parts of the map its player may see. */
public final class PotionMap extends io.github.soundgoodizerfan.feedback.core.DataTable<PotionFeature> {

    private static final PotionMap INSTANCE = new PotionMap();

    private Map<ResourceLocation, PotionFeature> features = Map.of();

    private PotionMap() {
        super("potion_effect", PotionFeature.CODEC, file -> java.util.Optional.of(file)
                .filter(f -> f.kind() != PotionFeature.Kind.EFFECT || f.effect().isPresent())
                .filter(f -> f.kind() != PotionFeature.Kind.VORTEX || f.destination().isPresent()).stream().toList(),
                net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(PotionFeature.Effect.CODEC), "potion map features");
    }

    public static PotionMap get() {
        return INSTANCE;
    }

    @Override
    protected void loaded(List<PotionFeature> rows) {
        Map<ResourceLocation, PotionFeature> map = new TreeMap<>();
        for (int i = 0; i < rows.size(); i++)
            map.put(ids().get(i), rows.get(i));
        features = Map.copyOf(map);
    }

    /** What the client is sent: only the effect nodes' figures, never where a node stands. */
    @Override
    protected List<?> syncRows() {
        return effects();
    }

    /** Every feature on a base's map, in id order. */
    public List<Map.Entry<ResourceLocation, PotionFeature>> on(String base) {
        List<Map.Entry<ResourceLocation, PotionFeature>> out = new ArrayList<>();
        for (var e : features.entrySet())
            if (e.getValue().base().equals(base))
                out.add(e);
        out.sort(Map.Entry.comparingByKey());
        return out;
    }

    /** Every effect node's figures, in id order: what a recipe browser may list (never where a node stands). */
    public List<PotionFeature.Effect> effects() {
        List<PotionFeature.Effect> out = new ArrayList<>();
        for (var e : new TreeMap<>(features).entrySet())
            if (e.getValue().kind() == PotionFeature.Kind.EFFECT)
                out.add(e.getValue().effect().get());
        return out;
    }

    /** How far from the centre the base's wall stands: its {@code boundary} row, else the whole plane. */
    public float boundary(String base) {
        for (var e : on(base))
            if (e.getValue().kind() == PotionFeature.Kind.BOUNDARY)
                return e.getValue().radius();
        return 1f;
    }

    public PotionFeature find(ResourceLocation id) {
        return features.get(id);
    }

    /** The effect node that makes {@code effect}, or null. */
    public PotionFeature byEffect(ResourceLocation effect) {
        for (PotionFeature f : features.values())
            if (f.kind() == PotionFeature.Kind.EFFECT && f.effect().get().effect().equals(effect))
                return f;
        return null;
    }
}
