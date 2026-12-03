// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Names the instrument mounted on the face looked at, with the color a Controller linked it with: both already on the client, so no
 * figure is asked of the server. Words free; the figure is the instrument's, read by a Controller or an empty hand.
 */
public class MountedInstrumentComponent implements IBlockComponentProvider {

    public static final MountedInstrumentComponent INSTANCE = new MountedInstrumentComponent();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        Mount mount = InstrumentStore.get(accessor.getLevel(), accessor.getPosition(), accessor.getSide());
        if (mount == null)
            return;
        tooltip.add(Component.translatable("feedback.jade.mounted", mount.stack().getHoverName()));
        int color = DataLinkStore.tintOf(mount.getNodeRef());
        if (color >= 0)
            tooltip.add(Component.translatable("feedback.jade.data.link_color",
                    Component.translatable("color.minecraft." + DyeColor.byId(color).getName())));
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("mounted_instrument");
    }
}
