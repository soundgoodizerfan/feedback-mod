// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/**
 * Every shop from {@code data/<namespace>/goods/*.json}, flattened to {@link Good} lines in file order. Synced to the client so the recipe browser can print it.
 */
public class GoodsTable extends DataTable<Good> {

    private static final GoodsTable INSTANCE = new GoodsTable();

    private GoodsTable() {
        super("goods", Good.File.CODEC, file -> file.goods().stream().map(l -> new Good(file.profession(), l.level(), l.item(), l.count(),
                l.price(), l.stock(), l.standing(), l.enchantedBook(), l.blueprint(), l.guildTier(), l.types(), l.calibrated(), l.weekly(), l.material(), l.form(), l.built())).toList(),
                Good.CODEC, "goods");
    }

    public static GoodsTable get() {
        return INSTANCE;
    }

    /** The shop of {@code profession} in file order. */
    public List<Good> forProfession(ResourceLocation profession) {
        return entries().stream().filter(g -> g.profession().equals(profession)).toList();
    }
}
