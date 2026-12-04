// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Apothic Enchanting's infusion at Feedback's Enchanting Table (MIT, Shadows-of-Fire, read at branch {@code 1.21}, commit {@code eebc552}), by reflection.
 * Taken: {@code InfusionRecipe.findMatch(level, stack, eterna, quanta, arcana)}, {@code findItemMatch(level, stack)}, {@code getRequirements().eterna()},
 * {@code getOutput()} and {@code assemble(stack, eterna, quanta, arcana)}, which is the only place an output is made. Rejected: their menu, their button,
 * their lapis cost and their level display.
 * <p>
 * The table's second tab seats one item and plays the sigil of the word "infusion" over it: the same pen as an attunement, over a cold, steady
 * reference ({@link #ATTUNING}), judged against a synthetic effect that is never listed or written ({@link #EFFECT}). A clean word runs the matched recipe; a
 * failed one spends the experience and keeps the input. The price grows with the Eterna the recipe asks for ({@link #cost}); there is no lapis.
 */
public final class ApothicInfusion {

    /** The id of the word written: "infusion". */
    public static final ResourceLocation ID = Feedback.id("infusion");

    /** The synthetic effect the pen is judged against: never in {@code Attunements.known()}, no roles, no mirror. */
    public static final Attunements.Effect EFFECT = new Attunements.Effect(ID, 0.6f, 0.1f, Map.of(), Map.of(), Optional.empty(), false,
            List.of(), List.of(), Optional.empty(), "light", 1, 0f, AttunementElement.ANIMA, Optional.empty());

    /** The steady, cold medium the word is written in (placeholder figures, invented): no heat window, a firm hand. */
    public static final Material.Attuning ATTUNING = new Material.Attuning(new Tu(20f), new Tu(20f), 0.35f, 0.5f, 8f, true);

    /** Experience a session costs: the table's price plus a share of it for each point of Eterna the recipe asks (placeholder, invented). */
    private static final float PER_ETERNA = 0.05f;

    /** A matched recipe: it (opaque), the Eterna it asks, and what it makes. */
    public record Match(Object recipe, int eterna, ItemStack output) {
    }

    private static final String CLASS = "dev.shadowsoffire.apothic_enchanting.table.infusion.InfusionRecipe";

    private static Method findMatch, findItemMatch, requirements, output, assemble, eternaOf;
    private static boolean resolved, ok;

    private ApothicInfusion() {
    }

    /** Whether the second tab exists: Apothic Enchanting is loaded and its recipe class was found. */
    public static boolean available() {
        return ApothicRoom.loaded() && resolve();
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            try {
                Class<?> c = Class.forName(CLASS);
                findMatch = c.getMethod("findMatch", Level.class, ItemStack.class, float.class, float.class, float.class);
                findItemMatch = c.getMethod("findItemMatch", Level.class, ItemStack.class);
                requirements = c.getMethod("getRequirements");
                output = c.getMethod("getOutput");
                assemble = c.getMethod("assemble", ItemStack.class, float.class, float.class, float.class);
                eternaOf = requirements.getReturnType().getMethod("eterna");
                ok = true;
            } catch (ReflectiveOperationException missing) {
                Feedback.LOGGER.warn("apothic_enchanting is loaded but {} was not found: no infusion tab", CLASS);
            }
        }
        return ok;
    }

    /** The recipe that runs for {@code input} in this room now, or null. */
    public static Match match(Level level, ItemStack input, Rites.Room room) {
        if (input.isEmpty() || !available())
            return null;
        try {
            Object r = findMatch.invoke(null, level, input, (float) room.eterna(), (float) room.quanta(), (float) room.arcana());
            return r == null ? null : made(r);
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("infusion lookup failed", broken);
            return null;
        }
    }

    /** A recipe that takes {@code input} at some room, or null: what it would ask if the room were not enough. */
    public static Match anyMatch(Level level, ItemStack input) {
        if (input.isEmpty() || !available())
            return null;
        try {
            Object r = findItemMatch.invoke(null, level, input);
            return r == null ? null : made(r);
        } catch (ReflectiveOperationException | RuntimeException broken) {
            return null;
        }
    }

    private static Match made(Object recipe) throws ReflectiveOperationException {
        float eterna = (Float) eternaOf.invoke(requirements.invoke(recipe));
        return new Match(recipe, Math.round(eterna), ((ItemStack) output.invoke(recipe)).copy());
    }

    /** What the recipe makes of {@code input}, by the mod's own assembly. */
    public static ItemStack assembleOf(Match match, ItemStack input, Rites.Room room) {
        try {
            return (ItemStack) assemble.invoke(match.recipe(), input, (float) room.eterna(), (float) room.quanta(), (float) room.arcana());
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("infusion assembly failed", broken);
            return ItemStack.EMPTY;
        }
    }

    /** The experience points a session costs for a recipe that asks {@code eterna}. */
    public static int cost(int eterna) {
        return Math.max(1, Math.round(ModularTuning.ENCHANT_XP_COST.value() * (1f + PER_ETERNA * eterna)));
    }
}
