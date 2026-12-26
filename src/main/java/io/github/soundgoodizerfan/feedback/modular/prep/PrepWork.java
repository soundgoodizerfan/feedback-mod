// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.Arrays;
import java.util.List;

import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.util.Mth;

/**
 * The Prep Table's cut, graded: pure functions of what the
 * player did, shared by the server (which decides) and the screen (which draws the same picture live, so they agree).
 */
public final class PrepWork {

    /** Marks sit on a 0..{@value} line along the food. */
    public static final int LINE = 1000;

    private PrepWork() {
    }

    /** How even the pieces {@code n} marks (in any order) make are: a {@link FoodCut} grade. A ragged cut is bad, never refused. */
    public static int cutGrade(int[] marks, int n) {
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
        return cv < ModularTuning.CUT_EVEN_CV ? FoodCut.EVEN : cv < ModularTuning.CUT_MIXED_CV ? FoodCut.MIXED : FoodCut.RAGGED;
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

    /**
     * Whether a seasoning is a dry powder, sprinkled a pinch at a time: not a liquid and not a whole piece of a plant. A viscosity alone does not
     * make a liquid: every material carries a molten viscosity (how it would flow once melted), so salt, sugar and pepper have one too. A
     * seasoning runs when it has a viscosity and its melting point is at or below {@link ThermalTuning#AMBIENT_TU} (one with no melting point
     * given still runs). The fixed ambient is used, not the biome's temperature, so the client and the server agree and honey does not change
     * in the cold.
     */
    public static boolean powder(Material material) {
        return !runs(material) && !material.traits().contains(Material.Trait.VEGETAL);
    }

    /** Whether it flows at the fixed ambient, as honey does. */
    public static boolean runs(Material material) {
        return material.molten().viscosity().isPresent()
                && material.thermal().meltingPoint().map(t -> t.value() <= ThermalTuning.AMBIENT_TU.value()).orElse(true);
    }
}
