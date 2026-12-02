// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.FuelCard;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

/**
 * Every kind of card the in-game guide can show, by the category id the wiki's recipe blocks use ({@code item@feedback:fuel}). A kind's
 * cards are made when asked for, from the client's copy of the data tables, so a guide page opened before a world has none.
 */
public final class CardKinds {

    private static final Map<String, Supplier<List<? extends CardView>>> KINDS = Map.of(
            FuelCard.KIND, () -> FuelCard.cards(ClientMaterials.get()),
            EngineeringCard.KIND, CardKinds::engineering);

    /** Every engineering recipe the client holds, then a default build of each complex modular type. */
    private static List<EngineeringCard> engineering() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        List<EngineeringCard> out = new java.util.ArrayList<>();
        if (level != null)
            for (var holder : level.getRecipeManager().getAllRecipesFor(io.github.soundgoodizerfan.feedback.registry.FEngineering.TYPE.get()))
                out.add(EngineeringCard.of(holder.id(), holder.value()));
        out.addAll(EngineeringCard.generated(io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known()));
        return out;
    }

    private CardKinds() {
    }

    /** The cards of a kind, or empty for an id no kind answers to. */
    public static List<? extends CardView> of(String kind) {
        var supplier = KINDS.get(kind);
        return supplier == null ? List.of() : supplier.get();
    }

    public static boolean known(String kind) {
        return KINDS.containsKey(kind);
    }

    public static Iterable<String> ids() {
        return KINDS.keySet();
    }
}
