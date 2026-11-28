// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** A smeltery's shape and its walls, fetched for the one controller looked at: whether it formed, what stops it, how worn its weakest block is. */
public class SmelteryServerData implements IServerDataProvider<BlockAccessor> {

    public static final SmelteryServerData INSTANCE = new SmelteryServerData();

    static final String SMELTERY = "Smeltery";
    static final String FORMED = "SmelteryFormed";
    static final String FLAW = "SmelteryFlaw";
    static final String WALL = "SmelteryWall";
    static final String LIMIT_BLOCK = "SmelteryLimitBlock";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof SmelteryControllerBlockEntity smeltery))
            return;
        data.putBoolean(SMELTERY, true);
        data.putBoolean(FORMED, smeltery.isFormed());
        if (!smeltery.isFormed() && !smeltery.flaws().isEmpty())
            data.putString(FLAW, smeltery.flaws().get(0).what());
        if (smeltery.isFormed()) {
            data.putFloat(WALL, smeltery.wallCondition());
            var weakest = smeltery.limitingBlock();
            if (weakest != null)
                data.putString(LIMIT_BLOCK, accessor.getLevel().getBlockState(weakest).getBlock().getDescriptionId());
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("smeltery");
    }
}
