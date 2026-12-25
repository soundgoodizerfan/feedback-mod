// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a cut piece of food is: carried only by {@link io.github.soundgoodizerfan.feedback.item.FoodSliceItem}, which is its own item so that a
 * slice never plants, breeds or counts in a recipe as the whole food. Everything that goes by size is the whole's divided by {@code pieces}.
 *
 * @param food   the whole food's item, raw or cooked as the piece is
 * @param pieces how many pieces the whole was cut into
 * @param level  1 sliced, 2 minced (a slice cut again: the same size, finer)
 * @param grade  0 even, 1 mixed, 2 ragged: how alike the pieces came out ({@link io.github.soundgoodizerfan.feedback.modular.prep.PrepWork})
 */
public record FoodCut(Item food, int pieces, int level, int grade) {

    public static final int EVEN = 0, MIXED = 1, RAGGED = 2;
    public static final int SLICED = 1, MINCED = 2;

    public static final Codec<FoodCut> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("food").forGetter(FoodCut::food),
            Codec.intRange(1, 64).fieldOf("pieces").forGetter(FoodCut::pieces),
            Codec.INT.fieldOf("level").forGetter(FoodCut::level),
            Codec.INT.fieldOf("grade").forGetter(FoodCut::grade)
    ).apply(instance, FoodCut::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FoodCut> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), FoodCut::food,
            ByteBufCodecs.VAR_INT, FoodCut::pieces,
            ByteBufCodecs.VAR_INT, FoodCut::level,
            ByteBufCodecs.VAR_INT, FoodCut::grade,
            FoodCut::new);

    public boolean ragged() {
        return grade == RAGGED;
    }

    /** The stack's cut, or null for a whole food. */
    public static FoodCut of(ItemStack stack) {
        return stack.get(FDataComponents.FOOD_CUT.get());
    }

    /** 0 whole, else {@link #SLICED} or {@link #MINCED}. */
    public static int levelOf(ItemStack stack) {
        FoodCut cut = of(stack);
        return cut == null ? 0 : cut.level();
    }

    /** How much of the whole food one item of this stack is. */
    public static float share(ItemStack stack) {
        FoodCut cut = of(stack);
        return cut == null ? 1f : 1f / cut.pieces();
    }

    /** The item whose material and eating figures this stack goes by: a slice's whole food, else its own. */
    public static Item food(ItemStack stack) {
        FoodCut cut = of(stack);
        return cut == null ? stack.getItem() : cut.food();
    }

    /** One of the whole food a slice came from, for a lookup by item; the stack itself when it is no slice. */
    public static ItemStack whole(ItemStack stack) {
        FoodCut cut = of(stack);
        return cut == null ? stack : new ItemStack(cut.food());
    }

    /** {@code stack} turned into {@code food}, with all it carries: a slice stays a slice, of that food, and a whole food becomes it. */
    public static ItemStack become(ItemStack stack, Item food) {
        FoodCut cut = of(stack);
        if (cut == null)
            return stack.transmuteCopy(food, stack.getCount());
        ItemStack out = stack.copy();
        out.set(FDataComponents.FOOD_CUT.get(), new FoodCut(food, cut.pieces(), cut.level(), cut.grade()));
        return out;
    }

    /** Whether the next cut minces the stack: it is a slice already, cut by hand or as it comes ({@link FTags#FOOD_SLICES}). */
    public static boolean minces(ItemStack stack) {
        return of(stack) != null || stack.is(FTags.FOOD_SLICES);
    }

    /** The whole of a stack that {@link #minces}, minced: the same pieces, finer. The caller restamps the figures. */
    public static ItemStack mince(ItemStack stack, int grade) {
        FoodCut cut = of(stack);
        ItemStack out = cut == null ? slice(stack, stack.getCount(), 1, grade) : stack.copy();
        out.set(FDataComponents.FOOD_CUT.get(), new FoodCut(food(stack), cut == null ? 1 : cut.pieces(), MINCED, grade));
        return out;
    }

    /** {@code wholes} of the food in {@code stack} cut in {@code pieces} each: its state, method and salt go with every piece. The caller restamps the figures. */
    public static ItemStack slice(ItemStack stack, int wholes, int pieces, int grade) {
        ItemStack out = stack.transmuteCopy(FItems.FOOD_SLICE.get(), wholes * pieces);
        out.set(FDataComponents.FOOD_CUT.get(), new FoodCut(stack.getItem(), pieces, SLICED, grade));
        return out;
    }
}
