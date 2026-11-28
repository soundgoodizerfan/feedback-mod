// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Adds one recipe card, picked from the file's {@code cards}, to a village chest's loot. One modifier file per house or profession: its
 * conditions name the chest tables and the chance, its cards are what that house cooks (a farmer's house a vegetable stew, a butcher's a
 * roast) in the cuisine of its biome, so reading one also teaches that village's taste.
 */
public class DishCardLoot extends LootModifier {

    public static final MapCodec<DishCardLoot> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst)
            .and(DishCard.CODEC.listOf().fieldOf("cards").forGetter(l -> l.cards)).apply(inst, DishCardLoot::new));

    private final List<DishCard> cards;

    public DishCardLoot(LootItemCondition[] conditions, List<DishCard> cards) {
        super(conditions);
        this.cards = cards;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!cards.isEmpty()) {
            ItemStack card = new ItemStack(FModular.DISH_CARD.get());
            card.set(FDataComponents.DISH_CARD.get(), cards.get(context.getRandom().nextInt(cards.size())));
            loot.add(card);
        }
        return loot;
    }

    @Override
    public MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() {
        return CODEC;
    }
}
