// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.occultism;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;

import io.github.soundgoodizerfan.feedback.Feedback;

import java.lang.reflect.Field;
import java.util.Optional;

/** A smelter spirit works like a furnace somebody watches: any plain item row its own heat reaches. Its rank is an entity type tag. */
public final class SpiritHeat {

    private static final TagKey<EntityType<?>> DJINNI = rank("djinni"), AFRIT = rank("afrit"), MARID = rank("marid");
    private static Field entity;

    private SpiritHeat() {
    }

    private static TagKey<EntityType<?>> rank(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Feedback.id("smelter_heat/" + name));
    }

    /** The heat of the spirit doing {@code job}; the lowest rank's when it carries no tag or cannot be read. */
    private static Tu limit(Object job) {
        try {
            if (entity == null) {
                Class<?> type = job.getClass();
                while (!type.getSimpleName().equals("SpiritJob"))
                    type = type.getSuperclass();
                entity = type.getDeclaredField("entity");
                entity.setAccessible(true);
            }
            EntityType<?> kind = ((Entity) entity.get(job)).getType();
            if (kind.is(MARID))
                return ForeignHeatTuning.MARID_SMELT_TU;
            if (kind.is(AFRIT))
                return ForeignHeatTuning.AFRIT_SMELT_TU;
            if (kind.is(DJINNI))
                return ForeignHeatTuning.DJINNI_SMELT_TU;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ForeignHeat.took("smelter spirit rank unreadable: " + e);
        }
        return ForeignHeatTuning.FOLIOT_SMELT_TU;
    }

    /** Stands in for the job's recipe lookups: a smelting recipe made from the thermal rows, and nothing for the other cooking types. */
    public static Optional<RecipeHolder<SmeltingRecipe>> recipe(Object job, RecipeType<?> type, RecipeInput input, Level level) {
        if (type != RecipeType.SMELTING)
            return Optional.empty();
        ForeignHeat.took("Occultism smelter spirit");
        var in = input.getItem(0);
        var out = LooseCooking.minded(level, in, limit(job));
        if (out.isEmpty())
            return Optional.empty();
        return Optional.of(new RecipeHolder<>(Feedback.id("heat_stand_in"),
                new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(in.getItem()), out, 0f, 200)));
    }
}
