// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText;
import io.github.soundgoodizerfan.feedback.control.feedtape.Runtime;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** What a controller shows when looked at: its program's messages, a fault in the warning colour. */
public class ProgramComponent implements IBlockComponentProvider {

    public static final ProgramComponent INSTANCE = new ProgramComponent();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        for (Tag t : accessor.getServerData().getList(ProgramServerData.LINES, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            boolean fault = !c.getString("K").isEmpty();
            tooltip.add(FeedtapeText.line(new Runtime.Line(c.getString("K"), c.getString("X"), c.getInt("L")))
                    .copy().withStyle(fault ? ChatFormatting.RED : ChatFormatting.GRAY));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("program");
    }
}
