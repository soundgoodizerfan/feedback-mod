// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.ResearchCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.BrewingIngredientCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.PotionShapeCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.CircuitChainCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.SeparationCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.OreProcessingCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.MinedCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.PressCard;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.ClientDeformations;
import io.github.soundgoodizerfan.feedback.process.ClientRemovals;
import io.github.soundgoodizerfan.feedback.process.ClientTable;
import io.github.soundgoodizerfan.feedback.process.ClientThermalProcesses;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.Removal;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;
import io.github.soundgoodizerfan.feedback.process.VanillaFallback;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import io.github.soundgoodizerfan.feedback.client.card.cards.PressCard;

/** Cards that are made from client data by more than a lookup: shared by JEI and the in-game guide. */
public final class CardSources {

    private CardSources() {
    }

    /**
     * A {@code finer} step takes a plate one cut finer, so one entry is two cards: coarse to standard
     * and standard to fine, each with its cut on the slots. The finest cut has no card.
     */
    public static List<Removal> withCuts(List<Removal> removals) {
        List<Removal> out = new ArrayList<>();
        for (Removal r : removals) {
            ItemStack[] accepted = r.input().getItems();
            if (!r.finer() || accepted.length == 0) {
                out.add(r);
                continue;
            }
            for (var cut : io.github.soundgoodizerfan.feedback.process.Cut.values()) {
                if (cut == io.github.soundgoodizerfan.feedback.process.Cut.FINE)
                    continue;
                ItemStack result = r.result().copy();
                result.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CUT.get(), cut.finer());
                out.add(new Removal(net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false,
                        io.github.soundgoodizerfan.feedback.registry.FDataComponents.CUT.get(), cut, accepted[0].getItem()),
                        r.work(), r.hardness(), result, r.operation(), r.swarf(), false));
            }
        }
        return out;
    }

    /**
     * One card per propellant. The case and bullet slots are every {@code case} and {@code bullet}
     * form the material table has -- the press accepts any, so the card says any.
     */
    public static List<PressCard> pressCards(Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials) {
        List<Item> cases = new ArrayList<>();
        materials.forEach((id, m) -> {
            m.item(id, "case").ifPresent(cases::add);
            m.item(id, "paper_case").ifPresent(cases::add);
        });
        List<PressCard> cards = new ArrayList<>();
        if (cases.isEmpty())
            return cards;
        for (var shape : io.github.soundgoodizerfan.feedback.weapon.BulletShape.values()) {
            List<Item> bullets = new ArrayList<>();
            materials.forEach((id, m) -> m.item(id, shape.form()).ifPresent(bullets::add));
            List<PressCard.Powder> powders = new ArrayList<>();
            materials.forEach((id, m) -> m.propellant().ifPresent(p -> {
                for (Item charge : m.items(id).values())
                    powders.add(new PressCard.Powder(id, charge, p.peakPressure().value(), p.burnRate()));
            }));
            if (!bullets.isEmpty() && !powders.isEmpty())
                cards.add(new PressCard(shape, powders, cases, bullets));
        }
        return cards;
    }

    /** The authored rows and the pooled cooking recipes, as one list. */
    public static List<ThermalProcess> thermalCards() {
        List<ThermalProcess> handAuthored = ClientThermalProcesses.get();
        List<ThermalProcess> merged = new ArrayList<>(handAuthored);
        merged.addAll(pooled(handAuthored));
        return merged;
    }

    /**
     * Every vanilla or modded cooking recipe not already claimed by an authored row, as the same one-input rows a vessel runs
     * ({@link VanillaFallback#allRows}), one card per input item with the shortest hold when several recipes take it.
     */
    private static List<ThermalProcess> pooled(List<ThermalProcess> handAuthored) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null)
            return List.of();
        Map<Item, ThermalProcess> best = new LinkedHashMap<>();
        for (ThermalProcess row : VanillaFallback.allRows(client.level)) {
            ItemStack[] accepted = row.inputs().get(0).getItems();
            if (accepted.length == 0 || claimed(row, handAuthored))
                continue;
            best.merge(accepted[0].getItem(), row, (a, b) -> b.requiredTpu() < a.requiredTpu() ? b : a);
        }
        return List.copyOf(best.values());
    }

    /**
     * Whether an authored one-input row already answers for this row's input: the same test the vessel uses to skip the cooking fallback
     * ({@code ThermalProcessTable.findSingle}), so a recipe that is a part of a larger authored row (clay in a brick mix) is still listed.
     */
    private static boolean claimed(ThermalProcess row, List<ThermalProcess> handAuthored) {
        for (ThermalProcess process : handAuthored)
            if (process.inputs().size() == 1 && !process.isReaction())
                for (ItemStack stack : row.inputs().get(0).getItems())
                    if (process.inputs().get(0).test(stack))
                        return true;
        return false;
    }
}
