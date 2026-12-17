// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.research;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.modular.treatise.School;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** The research plans the server has loaded ({@code data/feedback/research}), by path: {@code weapons_2}, {@code attunement/bane}, {@code app/scope}. */
public final class ResearchPlans extends io.github.soundgoodizerfan.feedback.core.DataTable<ResearchPlans.Row> {

    /** One file as loaded: its path under {@code research/} and its body, which {@link ResearchPlan#parse} reads by hand. */
    public record Row(String key, JsonElement body) {
        static final com.mojang.serialization.Codec<Row> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                com.mojang.serialization.Codec.STRING.fieldOf("key").forGetter(Row::key),
                net.minecraft.util.ExtraCodecs.JSON.fieldOf("body").forGetter(Row::body)).apply(i, Row::new));
    }

    /** The types (modular type paths) a volume of a school takes as its specimen: what the client's recipe browser is sent. */
    public record Subject(String school, int volume, java.util.List<String> types) {
        public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Subject> CODEC =
                net.minecraft.network.codec.StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8, Subject::school,
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Subject::volume,
                        net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8.apply(net.minecraft.network.codec.ByteBufCodecs.list()), Subject::types,
                        Subject::new);
    }


    private static final ResearchPlans INSTANCE = new ResearchPlans();

    private Map<String, ResearchPlan> plans = Map.of();
    /** The traits each school lends a card as a joker ({@code data/feedback/research/school/<school>.json}: {@code traits}), by school id. */
    private Map<String, java.util.Set<String>> schoolTraits = Map.of();

    private ResearchPlans() {
        super("research", Row.CODEC, Subject.CODEC, "research files");
    }

    public static ResearchPlans get() {
        return INSTANCE;
    }

    /** The plan for volume {@code volume} of {@code school}, or null. */
    public ResearchPlan volume(School school, int volume) {
        return plans.get(school.id() + "_" + volume);
    }

    /**
     * The jokers a player holding the volumes {@code mask} ({@link io.github.soundgoodizerfan.feedback.modular.treatise.Treatises#mask}) brings to the
     * volume {@code volume} of {@code school}: every other held volume, bar the one researched and the one before it that it is built on.
     */
    public java.util.List<TreatiseHand.Joker> jokers(int mask, School school, int volume) {
        java.util.List<TreatiseHand.Joker> out = new java.util.ArrayList<>();
        for (School s : School.values())
            for (int v = 1; v <= s.volumes(); v++) {
                if ((mask & (1 << s.bit(v))) == 0 || s == school && (v == volume || v == volume - 1))
                    continue;
                java.util.Set<String> traits = schoolTraits.get(s.id());
                if (traits != null && !traits.isEmpty())
                    out.add(new TreatiseHand.Joker(s.id(), v, traits));
            }
        return out;
    }

    /** The plan the attunement {@code id} is researched by ({@code data/feedback/research/attunement/<id>.json}), or null. */
    public ResearchPlan attunement(String id) {
        return plans.get("attunement/" + id);
    }

    /** The plan the app {@code id} is researched by ({@code data/feedback/research/app/<id>.json}), or null. */
    public ResearchPlan app(String id) {
        return plans.get("app/" + id);
    }

    /** The apps' subjects for the client's recipe browser: school {@code app}, the app id and its subject in {@code types}. */
    @Override
    protected java.util.List<?> syncRows() {
        return appSubjects();
    }

    public java.util.List<Subject> appSubjects() {
        java.util.List<Subject> out = new java.util.ArrayList<>();
        for (String app : io.github.soundgoodizerfan.feedback.control.computer.ComputerApps.DISK_APPS) {
            ResearchPlan plan = app(app);
            if (plan != null && !plan.subject.isEmpty())
                out.add(new Subject("app", 0, java.util.List.of(app, plan.subject)));
        }
        return out;
    }


    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        JsonObject wrapped = new JsonObject();
        wrapped.addProperty("key", id.getPath());
        wrapped.add("body", file);
        return wrapped;
    }

    @Override
    protected void loaded(java.util.List<Row> rows) {
        Map<String, ResearchPlan> out = new HashMap<>();
        Map<String, java.util.Set<String>> schools = new HashMap<>();
        for (Row row : rows) {
            try {
                String key = row.key();
                if (key.startsWith("school/")) {
                    java.util.Set<String> traits = new java.util.LinkedHashSet<>();
                    for (JsonElement t : ((JsonObject) row.body()).getAsJsonArray("traits"))
                        traits.add(t.getAsString());
                    schools.put(key.substring("school/".length()), traits);
                    continue;
                }
                out.put(key, ResearchPlan.parse(key, (JsonObject) row.body()));
            } catch (RuntimeException ex) {
                io.github.soundgoodizerfan.feedback.Feedback.LOGGER.warn("Bad research plan {}: {}", row.key(), ex.toString());
            }
        }
        plans = Map.copyOf(out);
        schoolTraits = Map.copyOf(schools);
    }
}
