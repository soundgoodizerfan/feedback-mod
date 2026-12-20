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
    /** Set when the box is a coke oven, so the words say oven. */
    static final String MELT = "SmelteryMelt";
    static final String MELT_MB = "SmelteryMeltMb";
    static final String OVEN = "SmelteryOven";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof SmelteryControllerBlockEntity smeltery)
        {
            put(data, accessor, false, smeltery.isFormed(), smeltery.flaws(), smeltery.wallCondition(), smeltery.limitingBlock());
            var tank = smeltery.getTank();
            if (!tank.isEmpty()) {
                data.putString(MELT, net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(tank.getFluid().getFluid()).toString());
                data.putInt(MELT_MB, tank.getFluidAmount());
            }
        }
        else if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenControllerBlockEntity oven)
            put(data, accessor, true, oven.isFormed(), oven.flaws(), oven.wallCondition(), oven.limitingBlock());
    }

    private static void put(CompoundTag data, BlockAccessor accessor, boolean oven, boolean formed,
                            java.util.List<io.github.soundgoodizerfan.feedback.core.multiblock.Structure.Flaw> flaws, float wall,
                            net.minecraft.core.BlockPos weakest) {
        data.putBoolean(SMELTERY, true);
        data.putBoolean(OVEN, oven);
        data.putBoolean(FORMED, formed);
        if (!formed && !flaws.isEmpty())
            data.putString(FLAW, flaws.get(0).what());
        if (formed) {
            data.putFloat(WALL, wall);
            if (weakest != null)
                data.putString(LIMIT_BLOCK, accessor.getLevel().getBlockState(weakest).getBlock().getDescriptionId());
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("smeltery");
    }
}
