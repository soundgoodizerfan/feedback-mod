// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

/**
 * JEI's side of the material stats cards, one tab per domain (mechanical, thermal, chemical, electrical); MaterialStatsCard holds their
 * slots and drawing, shared with the in-game guide. The mechanical tab keeps the id {@code material_stats}.
 */
public class MaterialStatsCategory extends ViewCategory<MaterialStatsCard> {

    static final RecipeType<MaterialStatsCard> MECHANICAL = type(MaterialStatsCard.Domain.MECHANICAL), THERMAL = type(MaterialStatsCard.Domain.THERMAL),
            CHEMICAL = type(MaterialStatsCard.Domain.CHEMICAL), ELECTRICAL = type(MaterialStatsCard.Domain.ELECTRICAL);

    static RecipeType<MaterialStatsCard> type(MaterialStatsCard.Domain domain) {
        return RecipeType.create("feedback", domain == MaterialStatsCard.Domain.MECHANICAL ? "material_stats" : "material_stats_" + domain.key, MaterialStatsCard.class);
    }

    public MaterialStatsCategory(IGuiHelper guiHelper, MaterialStatsCard.Domain domain) {
        super(type(domain), Component.translatable("feedback.jei.material_stats." + domain.key), guiHelper.createDrawableItemStack(new ItemStack(FItems.CALIPERS.get())),
                MaterialStatsCard.WIDTH_PX, MaterialStatsCard.heightPx(domain), c -> c);
    }
}
