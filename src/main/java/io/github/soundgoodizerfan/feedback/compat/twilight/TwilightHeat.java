// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.twilight;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Twilight Forest's drying rack and ice bomb on Feedback's thermal model; called from {@code mixin/twilightforest}. */
public final class TwilightHeat {

    private TwilightHeat() {
    }

    /** Their rack, as its mixin shows it: what hangs on it and how many ticks it has dried. */
    public interface Rack {
        ItemStack feedbackHung();

        void feedbackDry(int ticks);
    }

    /**
     * Whether their rack may take its own drying step this tick. Air at the room's reference warmth dries at their speed, warmer air (a fire
     * below, up to our own rack's limit) faster and colder air slower; rain stops it, and so does food already rotten, which no drying mends.
     */
    public static boolean dries(Level level, BlockPos pos, Rack rack) {
        ItemStack hung = rack.feedbackHung();
        if (hung.isEmpty())
            return true;
        ForeignHeat.took("Twilight Forest drying rack");
        if (level.isRainingAt(pos.above()))
            return false;
        float room = AmbientTable.at(level, pos).value();
        float air = Math.max(room, Math.min(HeatSource.at(level, pos).value(), MachineTuning.RACK_MAX_AIR_TU.value()));
        int steps = ForeignHeat.beats(level.getGameTime(), Mth.clamp(air / ThermalTuning.AMBIENT_TU.value(), 0f, 4f));
        if (steps == 0 || Cooking.findPerishable(level, hung).filter(e -> Cooking.spoilage(Cooking.current(hung, e, level, air)) >= 2).isPresent())
            return false;
        rack.feedbackDry(steps - 1); // their own tick takes the last one
        return true;
    }

    /** The ice bomb's cold: a set amount of heat drawn from the thermal bodies and dropped stacks round it, none of them below the bomb's own cold. */
    public static void chill(Level level, BlockPos centre, int range) {
        if (level.isClientSide)
            return;
        ForeignHeat.took("Twilight Forest ice bomb");
        float cold = ForeignHeatTuning.ICE_BOMB_TU.value();
        List<BlockEntity> bodies = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-range, -range, -range), centre.offset(range, range, range))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null && ThermalPorts.of(be) instanceof ThermalPort body && body.getTemperature().value() > cold)
                bodies.add(be);
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(range),
                e -> ItemHeat.get(e.getItem(), level).value() > cold);
        if (bodies.isEmpty() && drops.isEmpty())
            return;
        float share = ForeignHeatTuning.ICE_BOMB_WORK / (bodies.size() + drops.size());
        for (BlockEntity be : bodies)
            if (ThermalPorts.of(be) instanceof ThermalPort body) {
                float mass = Math.max(1f, body.getThermalMass().workPerTu());
                Heat.warm(body.host(), -Math.min((body.getTemperature().value() - cold) * mass, share));
                be.setChanged();
            }
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem().copy();
            float mass = MagicTuning.LOOSE_MASS + MagicTuning.LOOSE_MASS_PER_ITEM * stack.getCount();
            ItemHeat.setWorked(stack, new Tu(Math.max(cold, ItemHeat.get(stack, level).value() - share / mass)), level);
            drop.setItem(stack);
        }
    }
}
