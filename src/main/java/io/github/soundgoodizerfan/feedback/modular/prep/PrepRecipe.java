// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A recipe as it was done ({@code docs/gui/gui_bench.md}): the steps taken on the Prep Table's counter, in order, written on the
 * paper in the Recipe tab's slot while the paper is there. The steps are the truth; the plain dish blueprint is derived from them when the
 * recipe is written ({@link #derive}). A step names what was done and to what (a material, never an item), and a long wait before it
 * ({@link Step#rest}). It records no grade: hand work costs what it costs every time, and a recipe never says how well.
 *
 * <p>The component rides on the paper being written (with {@code design}, the dish as it was served, and {@code done} once it was) and on the
 * blueprint that results (no design). {@code last} is the game time of the last step, so the next one knows how long the player waited.
 */
public record PrepRecipe(List<Step> steps, Optional<GearBuild> design, long last, boolean done) {

    /** The kinds of step. */
    public static final int SEAT = 0, SHAPE = 1, LAY = 2, CUT = 3, KNEAD = 4, PLATE = 5, SERVE = 6, FINISH = 7, KINDS = 8;
    /** Words for the kinds, as the lang keys {@code gui.feedback.recipe.step.<word>} name them. */
    public static final String[] WORDS = {"seat", "shape", "lay", "cut", "knead", "plate", "serve", "finish"};
    /** The most steps a recipe holds; later ones are not written. */
    public static final int MAX_STEPS = 48;
    /** A wait of this many ticks before a step is a rest, and of the second a long rest (20 s and 5 min of game time). */
    public static final long REST_TICKS = 400L, LONG_REST_TICKS = 6000L;

    /**
     * One step: its kind, the material it was done to (a path as text, empty for none), a number ({@link #CUT} the level, {@link #PLATE} the
     * zone, {@link #FINISH} the finishing mode), a word ({@link #SHAPE} the shape, {@link #SERVE} the dish type), and the rest before it
     * (0 none, 1 a rest, 2 a long rest).
     */
    public record Step(int kind, String material, int arg, String what, int rest) {
        public static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("kind").forGetter(Step::kind),
                Codec.STRING.optionalFieldOf("material", "").forGetter(Step::material),
                Codec.INT.optionalFieldOf("arg", 0).forGetter(Step::arg),
                Codec.STRING.optionalFieldOf("what", "").forGetter(Step::what),
                Codec.INT.optionalFieldOf("rest", 0).forGetter(Step::rest)).apply(i, Step::new));

        public Step withMaterial(String m) {
            return new Step(kind, m, arg, what, rest);
        }

        /** Whether the kind is one a step can have and its numbers are in range. */
        public boolean sane() {
            return kind >= 0 && kind < KINDS && arg >= 0 && arg < 64 && rest >= 0 && rest <= 2 && material.length() < 96 && what.length() < 96;
        }
    }

    public static final PrepRecipe EMPTY = new PrepRecipe(List.of(), Optional.empty(), 0L, false);

    public static final Codec<PrepRecipe> CODEC = RecordCodecBuilder.create(i -> i.group(
            Step.CODEC.listOf().fieldOf("steps").forGetter(PrepRecipe::steps),
            GearBuild.CODEC.optionalFieldOf("design").forGetter(PrepRecipe::design),
            Codec.LONG.optionalFieldOf("last", 0L).forGetter(PrepRecipe::last),
            Codec.BOOL.optionalFieldOf("done", false).forGetter(PrepRecipe::done)).apply(i, PrepRecipe::new));

    public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PrepRecipe> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /** The recipe with {@code step} written next, at game time {@code now}; the same recipe when it is done or full. */
    public PrepRecipe with(int kind, String material, int arg, String what, long now) {
        if (done || steps.size() >= MAX_STEPS)
            return this;
        long gap = last <= 0L ? 0L : now - last;
        int rest = steps.isEmpty() ? 0 : gap >= LONG_REST_TICKS ? 2 : gap >= REST_TICKS ? 1 : 0;
        List<Step> next = new ArrayList<>(steps);
        next.add(new Step(kind, material, arg, what, rest));
        return new PrepRecipe(List.copyOf(next), design, now, done);
    }

    /** The recipe closed by the dish it made: no more steps are written, and {@code made} (its states cleared) is what the blueprint derives from. */
    public PrepRecipe served(GearBuild made) {
        return new PrepRecipe(steps, Optional.of(made), last, true);
    }

    /** This recipe as it rides on a written blueprint: the steps only. */
    public PrepRecipe written(List<Step> kept) {
        return new PrepRecipe(List.copyOf(kept), Optional.empty(), last, true);
    }

    /** An edit of a recorded step: which one it was (an index into the recorded list) and the material it now has. */
    public record Edit(int from, String material) {
        public static final StreamCodec<io.netty.buffer.ByteBuf, Edit> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Edit::from, ByteBufCodecs.STRING_UTF8, Edit::material, Edit::new);
    }

    /**
     * The steps the edits leave, in their new order, or null when the edits are not a reordering, trimming and re-materialling of this recipe's
     * steps (an index repeated or out of range, a material given to a step with none or a material no table has). The client is never trusted.
     */
    public List<Step> apply(List<Edit> edits, Map<ResourceLocation, Material> materials) {
        List<Step> out = new ArrayList<>();
        Set<Integer> seen = new java.util.HashSet<>();
        for (Edit e : edits) {
            if (e.from() < 0 || e.from() >= steps.size() || !seen.add(e.from()))
                return null;
            Step was = steps.get(e.from());
            ResourceLocation id = ResourceLocation.tryParse(e.material());
            if (was.material().isEmpty() ? !e.material().isEmpty() : id == null || !materials.containsKey(id))
                return null;
            out.add(was.withMaterial(e.material()));
        }
        return out;
    }

    /**
     * The plain dish blueprint these steps make: the dish as it was served, its container re-materialled by the seat or shape step, each food by
     * the plate step on its zone (a zone with no plate step left is a trimmed food), and each food's targets (how it was cut, whether it was
     * kneaded) read off the cut and knead steps before its plate step. Empty when the steps cannot make one (no serve, no container).
     */
    public Optional<GearBuild> derive(List<Step> kept, GearType type, Map<ResourceLocation, Material> materials) {
        if (design.isEmpty() || type == null || kept.stream().noneMatch(s -> s.kind() == SERVE))
            return Optional.empty();
        String container = null;
        Map<Integer, String> plated = new LinkedHashMap<>();
        Map<Integer, int[]> targets = new LinkedHashMap<>();
        Map<String, Integer> cut = new java.util.HashMap<>(), knead = new java.util.HashMap<>();
        for (Step s : kept) {
            switch (s.kind()) {
                case SEAT, SHAPE -> container = s.material();
                case CUT -> cut.put(s.material(), s.arg());
                case KNEAD -> knead.put(s.material(), 1);
                case PLATE -> {
                    plated.put(s.arg(), s.material());
                    targets.put(s.arg(), new int[] {cut.getOrDefault(s.material(), 0), knead.getOrDefault(s.material(), 0)});
                }
                default -> { }
            }
        }
        if (container == null || container.isEmpty())
            return Optional.empty();
        GearBuild base = design.get();
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : base.sockets().entrySet()) {
            List<GearBuild.Fill> fills = new ArrayList<>();
            for (GearBuild.Fill f : e.getValue()) {
                if (e.getKey().equals(type.primary())) {
                    fills.add(remade(f, container));
                    continue;
                }
                int zone = Math.round(f.state(DishZones.ZONE, -1f));
                if (!plated.containsKey(zone))
                    continue;
                int[] t = targets.get(zone);
                fills.add(remade(f, plated.get(zone)).withState(Map.of("recipe_cut", (float) t[0], "recipe_work", (float) t[1])));
            }
            if (!fills.isEmpty())
                sockets.put(e.getKey(), fills);
        }
        return Optional.of(new GearBuild(base.type(), sockets, base.edge(), base.colour(), false));
    }

    /** {@code f} made of {@code material} in every slot it has, and clean of the state it was served with. */
    private static GearBuild.Fill remade(GearBuild.Fill f, String material) {
        ResourceLocation id = ResourceLocation.parse(material);
        Map<String, ResourceLocation> slots = new LinkedHashMap<>();
        f.materials().forEach((slot, was) -> slots.put(slot, id));
        return f.withMaterials(slots).withState(Map.of());
    }
}
