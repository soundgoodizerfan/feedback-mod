// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.geology;

import io.github.soundgoodizerfan.feedback.core.DataTable;

/** Every {@link Basin} from {@code data/<ns>/basin/*.json}, copied to clients for the recipe browser. */
public class BasinTable extends DataTable<Basin> {

    private static final BasinTable INSTANCE = new BasinTable();

    private BasinTable() {
        super("basin", Basin.CODEC, Basin.CODEC, "basins");
    }

    public static BasinTable get() {
        return INSTANCE;
    }
}
