// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Which pair of ions a salt dust item is: the generated {@code <cation>_<anion>_salt} dusts and the existing dusts a pair {@code solid_with} (table salt). */
public final class SaltItems {

    private static Map<Item, IonTable.Pair> byItem = null;
    private static Object builtFor = null;

    private SaltItems() {}

    public static Optional<IonTable.Pair> pairOf(Item item) {
        IonTable table = IonTable.get();
        if (byItem == null || builtFor != table.cations()) {
            Map<Item, IonTable.Pair> out = new HashMap<>();
            for (var pair : table.pairs()) {
                BuiltInRegistries.ITEM.getOptional(FormItems.itemId(pair.salt(), "dust")).ifPresent(i -> out.put(i, pair));
                var solid = pair.cation().solidWith().get(pair.anion().id());
                if (solid != null)
                    BuiltInRegistries.ITEM.getOptional(FormItems.itemId(solid, "dust")).ifPresent(i -> out.put(i, pair));
            }
            byItem = out;
            builtFor = table.cations();
        }
        return Optional.ofNullable(byItem.get(item));
    }
}
