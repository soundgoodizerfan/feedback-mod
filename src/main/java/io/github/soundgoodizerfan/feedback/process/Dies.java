// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Dies: a form type with a {@code die} family ({@code form_type/*_die.json}, the swage block, the draw plate) is an item that, seated in a bench,
 * a shop machine or a vice, decides which of the steps that share one input and operation the work takes ({@code FormStep.die}). The die is a
 * shape, not a recipe: the machine knows nothing of what it makes, it only has a die of a family seated and a piece to work. A die of
 * a material softer than the stock cannot work it, and a worn-out one does not work at all.
 */
public final class Dies {

    private Dies() {
    }

    /** The material a die is of: its item's, or the metal a record stamper was grown in. */
    private static java.util.Optional<Material> material(ItemStack die, Level level) {
        RecordGroove groove = die.get(FDataComponents.RECORD_GROOVE.get());
        return groove != null ? java.util.Optional.ofNullable(ClientMaterials.on(level).get(groove.metal()))
                : Material.find(ClientMaterials.on(level), die.getItem()).map(Material.Located::material);
    }

    /** The die family {@code stack} is, or empty when it is no die. */
    public static String family(ItemStack stack, Level level) {
        if (stack.isEmpty())
            return "";
        return Material.find(ClientMaterials.on(level), stack.getItem()).map(l -> FormItems.dieFamily(l.form())).orElse("");
    }

    /** Whether {@code stack} is a die of any family. */
    public static boolean is(ItemStack stack, Level level) {
        return !family(stack, level).isEmpty();
    }

    /** Whether {@code die} can work {@code stock}: it is not worn out and is at least as hard (no die always can). */
    public static boolean holds(ItemStack die, ItemStack stock, Level level) {
        if (die.isEmpty())
            return true;
        if (ModularStacks.broken(die))
            return false;
        var dieMaterial = material(die, level);
        var stockMaterial = Material.find(ClientMaterials.on(level), stock.getItem());
        return dieMaterial.isPresent() && (stockMaterial.isEmpty()
                || dieMaterial.get().hardness().value() >= stockMaterial.get().material().hardness().value());
    }

    /** One piece worked through {@code die}: it wears a point. */
    public static void wear(ItemStack die) {
        if (!die.isEmpty())
            ToolAbilities.wear(die, 1);
    }
}
