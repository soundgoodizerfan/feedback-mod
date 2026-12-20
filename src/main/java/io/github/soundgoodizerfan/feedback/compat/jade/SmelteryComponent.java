// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.MeltUnits;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A smeltery in words: formed or what is wrong with the box, and which wall block is the weak one and how it is holding. */
public class SmelteryComponent implements IBlockComponentProvider {

    public static final SmelteryComponent INSTANCE = new SmelteryComponent();

    private static String wear(float condition) {
        return condition > 0.95f ? "whole" : condition > 0.7f ? "scorched" : condition > 0.4f ? "cracking" : "failing";
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(SmelteryServerData.SMELTERY))
            return;
        String key = data.getBoolean(SmelteryServerData.OVEN) ? "jade.feedback.coke_oven" : "jade.feedback.smeltery";
        if (!data.getBoolean(SmelteryServerData.FORMED)) {
            tooltip.add(Component.translatable(key + ".unformed").withStyle(ChatFormatting.GRAY));
            if (data.contains(SmelteryServerData.FLAW))
                tooltip.add(Component.literal(data.getString(SmelteryServerData.FLAW)).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable(key + ".formed").withStyle(ChatFormatting.GRAY));
        if (data.contains(SmelteryServerData.MELT))
            net.minecraft.core.registries.BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(data.getString(SmelteryServerData.MELT)))
                    .ifPresent(fluid -> tooltip.add(Component.translatable("jade.feedback.smeltery.holds",
                            new net.neoforged.neoforge.fluids.FluidStack(fluid, 1).getHoverName(),
                            MeltUnits.of(fluid, data.getInt(SmelteryServerData.MELT_MB))).withStyle(ChatFormatting.GRAY)));
        if (data.contains(SmelteryServerData.LIMIT_BLOCK))
            tooltip.add(Component.translatable("jade.feedback.smeltery.weakest",
                    Component.translatable(data.getString(SmelteryServerData.LIMIT_BLOCK)),
                    Component.translatable("jade.feedback.smeltery.wear." + wear(data.getFloat(SmelteryServerData.WALL)))).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("smeltery");
    }
}
