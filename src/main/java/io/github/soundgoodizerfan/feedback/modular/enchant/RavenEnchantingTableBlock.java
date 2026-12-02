// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.BaseEntityBlock;

/**
 * The Raven Enchanting Table (with Apothic Enchanting): an Enchanting Table whose room is not read from shelves but set by three dials
 * (Eterna, Quanta, Arcana), kept in its block entity ({@link EnchantingTableBlockEntity#setDials}) and read by {@code Rites.scan}. Rites still
 * come from the shelves around it. The idea (a table with manual dials) is Apothic Enchanting's own raven table; nothing of its code or art is used.
 */
public class RavenEnchantingTableBlock extends EnchantingTableBlock {

    public static final MapCodec<RavenEnchantingTableBlock> CODEC = simpleCodec(RavenEnchantingTableBlock::new);

    public RavenEnchantingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
