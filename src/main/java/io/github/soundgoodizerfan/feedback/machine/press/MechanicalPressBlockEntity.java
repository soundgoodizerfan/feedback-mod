// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.press;

import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.machine.HeadedShopMachineBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Deforming;
import io.github.soundgoodizerfan.feedback.process.Operation;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import io.github.soundgoodizerfan.feedback.item.RecordStamperItem;
import io.github.soundgoodizerfan.feedback.item.SauceBottleItem;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.RecordGroove;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * One large stamping stroke rather than many light blows -- same {@code Wu}/hardness gate as the
 * Hammer, through the same {@link Operation#BLOW} (a press is not a new physical action on the
 * material, only a different way of applying one, so it shares the Hammer's own deformation
 * chains rather than needing its own). One stroke per {@link #strokesDue}, so it presses as often
 * as it is turned, and a stroke that lands nothing wears the press like a wasted hammer blow.
 * <p>
 * Exists for the same reason the Rolling Mill does: unattended, network-driven throughput against
 * the Hammer's hands-on crank (philosophy §6).
 *
 * <h2>The head is the press</h2>
 * Each stroke lands the seated head's full St ceiling (a press has no crank setting to pick within it), and a
 * stroke that lands nothing wears the head, not the body. With no head it does nothing and wears nothing.
 */
public class MechanicalPressBlockEntity extends HeadedShopMachineBlockEntity {

    private static final Operation OPERATION = Operation.BLOW;

    /** The oil squeezed out of foods: any fluid a food's {@code press} figure names, held until a bucket, a bottle or a pipe takes it. */
    private final FluidTank tank = new FluidTank(MachineTuning.MECHANICAL_PRESS_TANK_MB) {
        @Override
        protected void onContentsChanged() {
            sync();
        }
    };
    private final PressTankFace face = new PressTankFace(tank);

    public MechanicalPressBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.MECHANICAL_PRESS.get(), pos, state);
    }

    /** The tank as a pipe or bucket sees it: drain only. */
    public IFluidHandler face() {
        return face;
    }

    public FluidStack oil() {
        return tank.getFluid();
    }

    public int oilCapacity() {
        return tank.getCapacity();
    }

    /** Fills the bottle in {@code hand} from the tank, whole or part servings, when the tank holds an oil a bottle takes. Returns whether any went in. */
    public boolean fillBottle(Player player, InteractionHand hand, ItemStack held) {
        String oil = level == null ? null : SauceBottleItem.oilOf(level, tank.getFluid());
        if (oil == null)
            return false;
        int mb = (int) (Math.min(SauceBottleItem.oilRoom(level, held, oil), tank.getFluidAmount() / VesselTuning.POT_SERVING_MB) * VesselTuning.POT_SERVING_MB);
        if (mb <= 0)
            return false;
        SauceBottleItem.pourOil(player, hand, held, oil, mb / VesselTuning.POT_SERVING_MB);
        tank.drain(mb, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    private enum Squeeze { NONE, PRESSED, FULL }

    /**
     * A stroke on a workpiece the deformation tables have no step for: a food that gives a fluid under a press gives it and is spent, one item a stroke.
     * A tank with no room stops the work and wears nothing; a head too soft for the food is an ordinary wasted stroke.
     */
    private Squeeze squeeze(St strength) {
        var found = Material.find(ClientMaterials.on(level), FoodCut.whole(workpiece));
        var press = found.flatMap(l -> l.material().get(MaterialFacets.FOOD)).flatMap(Material.Food::press);
        if (press.isEmpty() || Deformation.landed(strength, found.get().material().hardness()) <= 0)
            return Squeeze.NONE;
        Fluid fluid = BuiltInRegistries.FLUID.get(press.get().fluid());
        if (fluid == Fluids.EMPTY)
            return Squeeze.NONE;
        // A cut piece gives its share of what a whole food does.
        FluidStack oil = new FluidStack(fluid, Math.max(1, Math.round(press.get().mb() * FoodCut.share(workpiece))));
        if (tank.fill(oil, IFluidHandler.FluidAction.SIMULATE) < oil.getAmount())
            return Squeeze.FULL;
        tank.fill(oil, IFluidHandler.FluidAction.EXECUTE);
        workpiece.shrink(1);
        return Squeeze.PRESSED;
    }

    /** The press also seats a record stamper, whose groove it presses into blank discs. */
    @Override
    protected boolean takesDie(ItemStack stack, Level level) {
        return stack.has(FDataComponents.RECORD_GROOVE.get()) || super.takesDie(stack, level);
    }

    /** The disc the seated stamper makes of the workpiece: its own song when the workpiece is a blank disc, else empty and the stroke is an ordinary one. */
    private ItemStack stamped() {
        RecordGroove groove = getDie().get(FDataComponents.RECORD_GROOVE.get());
        return groove == null || Material.find(ClientMaterials.on(level), workpiece.getItem())
                .filter(l -> l.form().equals(RecordStamperItem.BLANK_FORM)).isEmpty() ? ItemStack.EMPTY : groove.disc();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Oil", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Oil"));
    }

    @Override
    public Su getLoadSu() {
        return MachineTuning.MECHANICAL_PRESS_LOAD_SU;
    }

    public void tickServer() {
        if (level == null || level.isClientSide || getHead().isEmpty())
            return;
        boolean changed = false;
        for (int due = strokesDue(); due > 0 && !workpiece.isEmpty() && !dieBlocks(workpiece); due--) {
            St strength = getHead().stroke(this);
            ItemStack disc = stamped();
            if (!disc.isEmpty()) {
                if (Material.find(ClientMaterials.on(level), workpiece.getItem())
                        .filter(l -> Deformation.landed(strength, l.material().hardness()) > 0).isEmpty()) {
                    wear(strength.value());
                    continue;
                }
                workpiece = disc;
                wearDie();
                changed = true;
                continue;
            }
            Deforming.Blow blow = Deforming.apply(workpiece, strength, level, OPERATION, dieFamily(workpiece));
            if (blow.outcome() == Deforming.Outcome.NO_PROCESS) {
                Squeeze squeezed = squeeze(strength);
                if (squeezed == Squeeze.FULL)
                    break;
                if (squeezed == Squeeze.PRESSED) {
                    changed = true;
                    continue;
                }
            }
            if (!blow.landed()) {
                wear(strength.value());
                continue;
            }
            if (!net.minecraft.world.item.ItemStack.isSameItem(blow.result(), workpiece))
                wearDie();
            workpiece = blow.result();
            changed = true;
        }
        if (changed)
            sync();
    }
}
