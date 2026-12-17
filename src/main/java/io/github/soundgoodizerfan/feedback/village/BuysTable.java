// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.world.item.Items;

/**
 * Every pool of things villagers buy from {@code data/<namespace>/buys/*.json}, flattened to {@link Want} lines in file order. Synced to the client so the
 * recipe browser can print it.
 */
public class BuysTable extends DataTable<Want> {

    private static final BuysTable INSTANCE = new BuysTable();

    private BuysTable() {
        super("buys", Want.File.CODEC, file -> file.wants().stream().filter(l -> {
            boolean ok = l.food() != (l.item() != Items.AIR);
            if (!ok)
                Feedback.LOGGER.error("Buys line for {} needs exactly one of item or food", file.profession());
            return ok;
        }).map(l -> new Want(file.profession(), l.item(), l.food(), l.price(), l.max(), l.regional())).toList(), Want.CODEC, "wants");
    }

    public static BuysTable get() {
        return INSTANCE;
    }
}
