// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.BaseEntityBlock;

/**
 * The Enchanting Table of the Raven (with Apothic Enchanting): an Enchanting Table whose room is not read from shelves but set by three dials
 * (Eterna, Quanta, Arcana), kept in its block entity ({@link EnchantingTableBlockEntity#setDials}) and read by {@code Rites.scan}. Rites still
 * come from the shelves around it. The idea (a table with manual dials) is Apothic Enchanting's own raven table. Its name and look are
 * Apothic's too, referenced by id from the installed mod (nothing copied): the lang key below and the model our block model parents.
 */
public class RavenEnchantingTableBlock extends EnchantingTableBlock {

    public static final MapCodec<RavenEnchantingTableBlock> CODEC = simpleCodec(RavenEnchantingTableBlock::new);

    public RavenEnchantingTableBlock(Properties properties) {
        super(properties);
    }

    // The block only shows with Apothic Enchanting loaded, so its own lang key always resolves (and follows its translations).
    @Override
    public String getDescriptionId() {
        return "block.apothic_enchanting.raven_enchanting_table";
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
