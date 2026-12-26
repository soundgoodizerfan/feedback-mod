// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.pressurevessel.PressureVesselBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.refrigeration.RefrigerationUnitBlockEntity;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * The keeping equipment's live state, fetched on demand for the one block looked at (as {@link ThermalServerData}): the Pressure
 * Vessel's jars and heat, the Ice Box's air and what is holding it cold, whether the Refrigeration Unit is pumping.
 */
public class FoodServerData implements IServerDataProvider<BlockAccessor> {

    public static final FoodServerData INSTANCE = new FoodServerData();

    static final String TEMP = "BodyTu", JARS = "CanningJars", SEALING = "CanningSealing", HOLD = "IceBoxHold", PUMP = "FridgeRunning", ROOM = "FridgeRoom", PIECES = "PanPieces", POT_FIG = "PotFigures";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        // Every body of ours says its temperature the one way; what follows is only each one's own extras.
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody body)
            data.putFloat(TEMP, body.getTemperature().value());
        if (accessor.getBlockEntity() instanceof PressureVesselBlockEntity vessel) {
            data.putIntArray(JARS, vessel.jarStates());
            data.putFloat(SEALING, vessel.leastSterile());
        }
        if (accessor.getBlockEntity() instanceof IceBoxBlockEntity box) {
            // 2 pumped, 1 melting ice, 0 neither: it is drifting to the room.
            data.putInt(HOLD, box.pumped() ? 2 : box.hasCold() ? 1 : 0);
        }
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity pan) {
            // Per piece: its heat, cook, moisture, the char on the face down and on the face up (truth tier only; a word otherwise).
            var level = accessor.getLevel();
            java.util.List<Float> out = new java.util.ArrayList<>();
            for (int i = 0; i < io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity.SLOTS; i++) {
                var entry = pan.piece(i).isEmpty() ? java.util.Optional.<io.github.soundgoodizerfan.feedback.process.Cooking.Entry>empty()
                        : io.github.soundgoodizerfan.feedback.process.Cooking.find(level, pan.piece(i));
                if (entry.isEmpty())
                    continue;
                var s = io.github.soundgoodizerfan.feedback.process.Cooking.state(pan.piece(i), entry.get());
                out.add(pan.pieceTu(i));
                out.add(s.cook());
                out.add(s.moisture());
                out.add(s.charred());
                out.add(pan.otherChar(i));
                out.add((float) io.github.soundgoodizerfan.feedback.process.Cooking.doneness(entry.get(), s).ordinal());
            }
            float[] arr = new float[out.size()];
            for (int i = 0; i < arr.length; i++)
                arr[i] = out.get(i);
            var list = new net.minecraft.nbt.ListTag();
            for (float f : arr)
                list.add(net.minecraft.nbt.FloatTag.valueOf(f));
            data.put(PIECES, list);
        }
        if (accessor.getBlockEntity() instanceof io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlockEntity pot) {
            // Truth tier only: cook, scum, mixed, water, solids.
            var fig = new net.minecraft.nbt.ListTag();
            for (float f : new float[] {pot.cook(), pot.scum(), pot.mixed(), pot.water(), pot.volume() - pot.water(), pot.fatFloating() && pot.scum() <= 0f ? 1f : 0f})
                fig.add(net.minecraft.nbt.FloatTag.valueOf(f));
            data.put(POT_FIG, fig);
        }
        if (accessor.getBlockEntity() instanceof RefrigerationUnitBlockEntity unit) {
            data.putBoolean(PUMP, unit.running());
            if (unit.roomVolume() > 0)
            {
                var room = new net.minecraft.nbt.ListTag();
                for (float f : new float[] {unit.roomVolume(), unit.roomOpenings(), unit.roomTu(), unit.roomLeak(), unit.staged() ? 1f : 0f})
                    room.add(net.minecraft.nbt.FloatTag.valueOf(f));
                data.put(ROOM, room);
            }
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("food");
    }
}
