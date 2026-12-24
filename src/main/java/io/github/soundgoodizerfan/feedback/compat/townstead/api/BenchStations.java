// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import com.aetherianartificer.townstead.work.order.ProductKinds;
import com.aetherianartificer.townstead.work.recipe.RecipeTypeSources;

import io.github.soundgoodizerfan.feedback.Feedback;

/**
 * Villagers at the Engineering Table, the stonecutter and the brewing stand. Townstead reads a station's recipes from the recipe type its workstation file
 * names; the two Feedback readers answer for {@code feedback:engineering} (the table's own recipes) and {@code feedback:remembered_brew} (what the
 * stands remember, a type with no recipes of its own). The stonecutter reads vanilla's {@code minecraft:stonecutting} as Townstead does.
 *
 * <p>Registered from the mod constructor: all four registries are plain static maps filled by whoever calls first. Interop only: the registry
 * interfaces are Townstead's.
 */
final class BenchStations {

    private BenchStations() {
    }

    static void register() {
        EngineeringAdapter.register();
        CutterAdapter.register();
        BrewAdapter.register();
        RecipeTypeSources.register(Feedback.id("engineering"), EngineeringRecipes::discover);
        RecipeTypeSources.register(Feedback.id("remembered_brew"), BrewRecipes::discover);
        ProductKinds.register(BenchProducts.INSTANCE);
    }
}
