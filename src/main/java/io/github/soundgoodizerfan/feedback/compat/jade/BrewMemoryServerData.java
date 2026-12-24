// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** The effect a brewing stand remembers a good brew of, for the one block looked at (absent when it remembers none). */
public class BrewMemoryServerData implements IServerDataProvider<BlockAccessor> {

    public static final BrewMemoryServerData INSTANCE = new BrewMemoryServerData();

    static final String REMEMBERS = "BrewRemembers";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof BrewingStandBlockEntity stand && stand.memory() != null)
            data.putString(REMEMBERS, stand.memory().effectKey());
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("brew_memory");
    }
}
