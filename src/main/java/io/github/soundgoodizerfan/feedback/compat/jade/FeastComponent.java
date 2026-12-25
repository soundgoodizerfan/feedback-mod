// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

/** A placed dish goes by the name of what is on it, with the helpings left once somebody has eaten from it. The dish is synced to be drawn, so nothing is asked of the server. */
public class FeastComponent implements IBlockComponentProvider {

    public static final FeastComponent INSTANCE = new FeastComponent();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof FeastBlockEntity feast) || feast.dish().isEmpty())
            return;
        tooltip.replace(JadeIds.CORE_OBJECT_NAME, IThemeHelper.get().title(feast.dish().getHoverName()));
        if (feast.begun())
            tooltip.add(Component.translatable("feedback.jade.feast.left", feast.left(), feast.helpings()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("feast");
    }
}
