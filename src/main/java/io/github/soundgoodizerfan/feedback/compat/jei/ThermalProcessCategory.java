// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.ThermalCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.ThermalProcessCard;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The thermal-process recipes (melting, smelting, alloying, cooking, one card each) in JEI; {@link ThermalProcessCard} and {@link ThermalCard} hold the slots and drawing. */
public class ThermalProcessCategory extends ViewCategory<ThermalProcess> {

    static final RecipeType<ThermalProcess> TYPE =
            RecipeType.create("feedback", "thermal_process", ThermalProcess.class);

    public ThermalProcessCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.thermal_process"),
                guiHelper.createDrawableItemStack(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FModular.CRUCIBLE.get())),
                ThermalProcessCard.WIDTH, ThermalCard.HEIGHT, ThermalProcessCard::new);
    }
}
