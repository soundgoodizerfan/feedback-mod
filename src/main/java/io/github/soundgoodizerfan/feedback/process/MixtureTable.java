// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/** Every {@link Mixture} from {@code data/<namespace>/mixture/*.json}, synced to the client for the recipe browser. */
public class MixtureTable extends DataTable<Mixture> {

    private static final MixtureTable INSTANCE = new MixtureTable();

    private Set<ResourceLocation> dispersed = Set.of();

    private MixtureTable() {
        super("mixture", Mixture.CODEC, Mixture.CODEC, "mixture rows");
    }

    public static MixtureTable get() {
        return INSTANCE;
    }

    @Override
    protected void loaded(List<Mixture> rows) {
        Set<ResourceLocation> grit = new HashSet<>();
        for (Mixture row : rows)
            if (row.hasFluidResult())
                row.parts().forEach((id, range) -> {
                    if (range.dispersed())
                        grit.add(id);
                });
        dispersed = Set.copyOf(grit);
    }

    /** The materials some melt row names as a dispersed solid: stock of one stirred into a melt joins its ledger as a suspended solid. Worked out when the rows load. */
    public Set<ResourceLocation> dispersed() {
        return dispersed;
    }
}
