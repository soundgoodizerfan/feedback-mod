// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * The condition of a worn block that holds no workpiece (a thruster, a gearbox), which
 * {@link WorkpieceComponent} does not cover; the client does not hold the figure, so it is sent.
 */
public class WearingServerData implements IServerDataProvider<BlockAccessor> {

    public static final WearingServerData INSTANCE = new WearingServerData();

    static final String CONDITION = "WornCondition", JAMMED = "Jammed", PLUG = "PlugCondition", DAMAGE = "EngineDamage", SEIZED = "Seized", WATER = "JetWater", OIL = "PressOil";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof Wearing wearing && !(accessor.getBlockEntity() instanceof WorkpieceHolder))
            data.putFloat(CONDITION, wearing.getCondition());
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.vehicle.engine.EngineBlockEntity engine) {
            data.putFloat(PLUG, engine.plugCondition());
            data.putFloat(DAMAGE, engine.condition());
            data.putBoolean(SEIZED, engine.isSeized());
        }
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.machine.press.MechanicalPressBlockEntity press)
            data.putFloat(OIL, press.oil().getAmount() / (float) press.oilCapacity());
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.PowerCutterBlockEntity cutter) {
            data.putBoolean(JAMMED, cutter.isJammed());
            if (cutter.getHead().get().getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem h
                    && h.type() == io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.Type.WATERJET)
                data.putFloat(WATER, cutter.waterAmount() / (float) io.github.soundgoodizerfan.feedback.machine.MachineTuning.WATERJET_TANK_MB);
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("wearing");
    }
}
