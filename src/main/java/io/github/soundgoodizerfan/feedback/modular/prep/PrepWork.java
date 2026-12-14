// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.util.Mth;

/**
 * The Prep Table's two hand minigames, graded: pure functions of what the
 * player did, shared by the server (which decides) and the screens (which draw the same picture live, so they agree).
 */
public final class PrepWork {

    /** Marks sit on a 0..{@value} line along the food. */
    public static final int LINE = 1000;
    /** The pour's classes. */
    public static final int CLEAN = 0, SHAKY = 1, HEAVY = 2, LIGHT = 3;
    /** How long the judging music of each result runs, in ticks (its file's length): the pour's classes, and the cut's even, mixed, ragged (indices 0 to 2) share the table. */
    public static final int[] JUDGE_TICKS = {120, 98, 108, 108};

    private PrepWork() {
    }

    /** The cut {@code n} marks (in any order) make; level 0 is whole. A ragged cut is bad, never refused. */
    public static FoodCut cut(int[] marks, int n) {
        if (n <= 0)
            return new FoodCut(0, FoodCut.EVEN);
        int[] at = Arrays.copyOf(marks, n);
        Arrays.sort(at);
        float mean = (float) LINE / (n + 1), spread = 0;
        int last = 0;
        for (int i = 0; i <= n; i++) {
            int to = i < n ? at[i] : LINE;
            float d = (to - last) - mean;
            spread += d * d;
            last = to;
        }
        float cv = (float) Math.sqrt(spread / (n + 1)) / mean;
        int level = n >= ModularTuning.CUT_MINCED_MARKS ? 2 : 1;
        return new FoodCut(level, cv < ModularTuning.CUT_EVEN_CV ? FoodCut.EVEN : cv < ModularTuning.CUT_MIXED_CV ? FoodCut.MIXED : FoodCut.RAGGED);
    }

    /**
     * Where a stroke aimed at {@code clicked} lands in this food: fibre pulls it toward the nearest grain line (tough food is
     * hard to cut evenly, soft food is exact) and fat lets the blade slide on along the stroke.
     */
    public static int land(int clicked, Material.Food food) {
        return land(clicked, food, Edge.PLAIN);
    }

    /** The knife blade's shape, as the cut feels it: {@code grain} scales the pull toward the grain, {@code slide} the slide on fat. */
    public record Edge(float grain, float slide) {
        public static final Edge PLAIN = new Edge(1f, 1f);

        /** The edge of the knife in hand: its blade's variant, else plain. */
        public static Edge of(net.minecraft.world.item.ItemStack knife) {
            var design = ModularStacks.build(knife);
            var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(design.type());
            return type == null ? PLAIN : of(design, type);
        }

        /** As {@link #of(net.minecraft.world.item.ItemStack)} for a build and its type. */
        public static Edge of(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild design,
                              io.github.soundgoodizerfan.feedback.modular.schema.GearType type) {
            var blade = design.fill(type.primary());
            var view = blade == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View.of(blade, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known());
            // The blade's length is what decides it: a short boning blade pulls to the grain and skids little on fat, a long slicer the reverse.
            if (view == null || !view.axes().containsKey("length"))
                return PLAIN;
            float length = view.axis("length");
            Material metal = io.github.soundgoodizerfan.feedback.process.ClientMaterials.known()
                    .get(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(blade, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known()));
            float hardness = metal == null ? ModularTuning.KNIFE_HARDNESS[1] : metal.hardness().value();
            // Past a knife's length the blade is clumsy at the board: the cut pulls and skids the more.
            float clumsy = 1f + Mth.clamp((length - ModularTuning.KNIFE_FULL_CM) / (ModularTuning.KNIFE_NONE_CM - ModularTuning.KNIFE_FULL_CM), 0f, 1f);
            return new Edge(ModularBake.interp(length, ModularTuning.KNIFE_LENGTH_CM, ModularTuning.KNIFE_GRAIN)
                    * ModularBake.interp(hardness, ModularTuning.KNIFE_HARDNESS, ModularTuning.KNIFE_HARDNESS_GRAIN) * clumsy,
                    ModularBake.interp(length, ModularTuning.KNIFE_LENGTH_CM, ModularTuning.KNIFE_SLIDE)
                            * ModularBake.interp(hardness, ModularTuning.KNIFE_HARDNESS, ModularTuning.KNIFE_HARDNESS_SLIDE) * clumsy);
        }
    }

    /** As {@link #land(int, Material.Food)} with the blade's {@link Edge}: a keen narrow blade skids less on fat, a long slicer follows the grain less. */
    public static int land(int clicked, Material.Food food, Edge edge) {
        int grain = Math.round((float) clicked / ModularTuning.CUT_GRAIN) * ModularTuning.CUT_GRAIN;
        float pull = Mth.clamp(food.fibre() * ModularTuning.CUT_GRAIN_PULL * edge.grain(), 0f, 0.9f);
        float at = clicked + (grain - clicked) * pull + food.fat() * ModularTuning.CUT_FAT_SLIDE * edge.slide();
        return Mth.clamp(Math.round(at), 0, LINE);
    }

    /** Whether submitted marks are something the screen could have made. */
    public static boolean valid(List<Integer> marks) {
        return marks.size() <= ModularTuning.CUT_MAX_MARKS && marks.stream().allMatch(m -> m >= 0 && m <= LINE);
    }

    /** Units a pour of this viscosity (water 1; none given reads as water) puts in the vessel each tick. */
    public static float flow(Optional<Float> viscosity) {
        float v = Math.max(1f, viscosity.orElse(1f));
        return ModularTuning.POUR_FLOW / (1f + ModularTuning.POUR_DRAG * (float) Math.log10(v));
    }

    public static float flow(Material material) {
        return flow(material.molten().viscosity());
    }

    /** Units in the vessel after {@code held} ticks of pouring. */
    public static float poured(int held, float flow) {
        return Math.min(held, ModularTuning.POUR_MAX_TICKS) * flow;
    }

    /** Poured over the line, kept inside the floor and ceiling: what multiplies the finish's compounds. */
    public static float strength(float poured) {
        return Mth.clamp(poured / ModularTuning.POUR_TARGET, ModularTuning.POUR_MIN, ModularTuning.POUR_MAX);
    }

    /**
     * How a finish goes on, by what it is: a liquid is poured, whole pieces (vegetal) are placed, dry powder is shaken. A viscosity alone does not
     * make a liquid: every material carries a molten viscosity (how it would flow once melted), so salt, sugar and pepper have one too. A
     * seasoning pours when it has a viscosity and its melting point is at or below {@link ThermalTuning#AMBIENT_TU} (one with no melting point
     * given still pours). The fixed ambient is used, not the biome's temperature, so the client and the server agree and honey does not change
     * tools in the cold.
     */
    public static final int POUR = 0, SHAKE = 1, PLACE = 2;

    public static int mode(Material material) {
        boolean runs = material.molten().viscosity().isPresent()
                && material.thermal().meltingPoint().map(t -> t.value() <= ThermalTuning.AMBIENT_TU.value()).orElse(true);
        if (runs)
            return POUR;
        return material.traits().contains(Material.Trait.VEGETAL) ? PLACE : SHAKE;
    }

    /** The strength of a shake of {@code strokes} sweeps. */
    public static float shaken(int strokes) {
        return strength(Math.min(strokes, ModularTuning.SHAKE_MAX_STROKES) * (float) ModularTuning.SHAKE_UNITS);
    }

    /** Whether submitted placements are something the screen could have made. */
    public static boolean validPlaced(List<Integer> marks) {
        return marks.size() <= ModularTuning.PLACE_MAX && marks.stream().allMatch(m -> m >= 0 && m <= LINE);
    }

    /** The strength of pieces laid at {@code marks}: how many, discounted by how unevenly they lie. */
    public static float placed(List<Integer> marks) {
        int n = marks.size();
        if (n == 0)
            return 0f;
        int[] at = marks.stream().mapToInt(Integer::intValue).toArray();
        int grade = cut(at, n).grade();
        float share = grade == FoodCut.EVEN ? 1f : grade == FoodCut.MIXED ? ModularTuning.PLACE_MIXED_SHARE : ModularTuning.PLACE_RAGGED_SHARE;
        return Mth.clamp(n * share / ModularTuning.PLACE_TARGET, ModularTuning.POUR_MIN, ModularTuning.POUR_MAX);
    }

    /** The class a strength falls in: clean or shaky near the line, else heavy or light by which side. */
    public static int pourClass(float strength) {
        float off = Math.abs(strength - 1f);
        return off <= FTuning.POUR_CLEAN ? CLEAN : off <= ModularTuning.POUR_SHAKY ? SHAKY : strength > 1f ? HEAVY : LIGHT;
    }
}
