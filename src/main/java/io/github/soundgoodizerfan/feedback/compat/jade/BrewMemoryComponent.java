// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One line on a brewing stand that remembers a good brew: that it does, and which. */
public class BrewMemoryComponent implements IBlockComponentProvider {

    public static final BrewMemoryComponent INSTANCE = new BrewMemoryComponent();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (data.contains(BrewMemoryServerData.REMEMBERS))
            tooltip.add(Component.translatable("jade.feedback.brew_memory", Component.translatable(data.getString(BrewMemoryServerData.REMEMBERS)))
                    .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("brew_memory");
    }
}
