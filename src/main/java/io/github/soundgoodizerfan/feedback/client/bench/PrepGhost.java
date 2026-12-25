// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepRecipe;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The next step of a written recipe that the counter has not yet reached, read off what lies on it now (never off a history, so a closed screen or
 * a restart loses nothing). A hint only: any legal action still works and nothing is ever locked, and hand work costs what it costs.
 */
final class PrepGhost {

    private PrepGhost() {
    }

    /** The first step of {@code recipe} the counter has not reached, or null when it has reached them all (or there is nothing to follow). */
    static PrepRecipe.Step next(PartBenchMenu menu, Level level, PrepRecipe recipe) {
        if (recipe.steps().isEmpty())
            return null;
        var materials = ClientMaterials.on(level);
        boolean made = menu.centre(level) == PartBenchMenu.Centre.TOOL;
        boolean finished = made && finished(menu.centreStack(), level);
        List<ItemStack> pieces = new java.util.ArrayList<>();
        for (int c = 0; c < io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlockEntity.BOARD_SLOTS; c++)
            pieces.add(menu.piece(c));
        List<ItemStack> plated = menu.assembly();
        pieces.addAll(plated);
        for (PrepRecipe.Step s : recipe.steps()) {
            boolean done = switch (s.kind()) {
                case PrepRecipe.SEAT -> menu.centre(level) != PartBenchMenu.Centre.EMPTY;
                case PrepRecipe.SHAPE -> menu.centre(level) == PartBenchMenu.Centre.PART || made;
                case PrepRecipe.SERVE -> made;
                case PrepRecipe.FINISH -> finished;
                case PrepRecipe.PLATE -> made || s.arg() < plated.size() && of(plated.get(s.arg()), s.material(), materials);
                default -> made || pieces.stream().anyMatch(p -> of(p, s.material(), materials) && reached(s, p));
            };
            if (!done)
                return s;
        }
        return null;
    }

    private static boolean of(ItemStack stack, String material, java.util.Map<net.minecraft.resources.ResourceLocation, Material> materials) {
        return !stack.isEmpty() && Material.find(materials, io.github.soundgoodizerfan.feedback.process.FoodCut.whole(stack)).map(l -> l.id().toString().equals(material)).orElse(false);
    }

    /** Whether a piece has had what a lay, cut or knead step does to it. */
    private static boolean reached(PrepRecipe.Step s, ItemStack piece) {
        return switch (s.kind()) {
            case PrepRecipe.CUT -> piece.has(FDataComponents.FOOD_CUT.get()) && piece.get(FDataComponents.FOOD_CUT.get()).level() >= s.arg();
            case PrepRecipe.KNEAD -> piece.has(FDataComponents.FOOD_KNEAD.get());
            default -> true;
        };
    }

    private static boolean finished(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        GearType type = build == null ? null : GearData.on(level).dishes().get(build.type());
        String finish = type == null ? null : DishBake.finish(type);
        return finish != null && build.fill(finish) != null;
    }

    /** Whether the cell of the board holds a piece the step is about. */
    static boolean about(ItemStack piece, PrepRecipe.Step step, Level level) {
        return of(piece, step.material(), ClientMaterials.on(level));
    }
}
