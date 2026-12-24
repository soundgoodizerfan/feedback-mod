// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.icebox;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import java.util.HashSet;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Refrigerable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A chest that is a small thermal volume (food spec 8). Ice put in it is spent as it melts, one
 * piece keeping the box at {@link MachineTuning#ICEBOX_COLD_TU} for {@link VesselTuning#ICEBOX_ICE_TICKS}; when
 * none is left the air drifts back to the room's and what is inside spoils at the room's rate. Food
 * in it spoils at the box's temperature, not the room's: a drifting mass, where a binary "cold
 * shelf" would be a switch.
 *
 * <p>What counts as ice is a property: a solid material that melts at or under 0 Tu. Nothing is
 * ticked per item; the box settles its own contents once a second.
 *
 * <p>shortcut: every piece of ice lasts the same; weigh it by the material's density or latent
 * heat when blue ice should outlast snow.
 */
public class IceBoxBlockEntity extends BaseContainerBlockEntity implements io.github.soundgoodizerfan.feedback.core.multiblock.Pooled, Refrigerable, io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody {

    private static final int SIZE = 27;
    private static final java.util.Map<Item, Boolean> coolants = new java.util.concurrent.ConcurrentHashMap<>();
    private static int coolantGeneration = -1;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private float cold, boxTu = ThermalTuning.AMBIENT_TU.value();
    private long heldUntil;
    private float heldTu = MachineTuning.ICEBOX_COLD_TU.value();

    public IceBoxBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.ICE_BOX.get(), pos, state);
    }

    public static boolean isCoolant(ItemStack stack) {
        if (coolantGeneration != MaterialTable.generation()) {
            coolants.clear();
            coolantGeneration = MaterialTable.generation();
        }
        // Asked of the item's material when first met, so another mod's ice or frozen stock is a coolant as ours is.
        return coolants.computeIfAbsent(stack.getItem(), i -> io.github.soundgoodizerfan.feedback.process.Material.find(MaterialTable.get().materials(), i)
                .map(l -> l.material().thermal().meltingPoint().map(tu -> tu.value() <= 0f).orElse(false)).orElse(false));

    }

    @Override
    public void holdCold(Tu setpoint) {
        if (level != null && lead() != this)
            lead().holdCold(setpoint);
        else if (level != null) {
            heldUntil = level.getGameTime() + VesselTuning.REFRIGERATION_LAPSE_TICKS;
            heldTu = setpoint.value();
        }
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Tu getTemperature() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Tu(lead().boxTu);
    }

    @Override
    public void setTemperature(io.github.soundgoodizerfan.feedback.core.unit.Tu tu) {
        lead().boxTu = tu.value();
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.ThermalMass getThermalMass() {
        return new io.github.soundgoodizerfan.feedback.core.unit.ThermalMass(VesselTuning.ICEBOX_MASS.workPerTu() * members().size());
    }

    /** Heat creeps in by the faces that touch no other box (square-cube law, in reverse): a cube of boxes keeps its cold. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Conductance getLeak() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Conductance(ThermalTuning.VESSEL_LEAK.workPerTickPerTu() * area());
    }

    public float boxTu() {
        return lead().boxTu;
    }

    @Override
    public float pooledAmount() {
        return cold;
    }

    @Override
    public void setPooledAmount(float amount) {
        cold = amount;
    }

    // --- joined ----------------------------------------------------------------------------

    private static final io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule JOIN = io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule.all(
            io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.JOINED_MAX_BLOCKS, io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure::new);
    private io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure;

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule join() {
        return JOIN;
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.remove(this);
        super.setRemoved();
    }

    private io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure joined() {
        return structure instanceof io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private IceBoxBlockEntity lead() {
        var j = joined();
        return j != null && j.leader() instanceof IceBoxBlockEntity b ? b : this;
    }

    private java.util.List<IceBoxBlockEntity> members() {
        var j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<IceBoxBlockEntity>();
        for (var p : j.cells())
            if (p instanceof IceBoxBlockEntity b)
                out.add(b);
        return out;
    }

    /** Faces touching no other member, over six: 1 alone, and the square-cube law's surface for a joined body. */
    private float area() {
        var j = joined();
        return j == null ? 1f : j.exposed() / 6f;
    }

    @Override
    public float pooledTemperature() {
        return boxTu;
    }

    @Override
    public void setPooledTemperature(float tu) {
        boxTu = tu;
    }

    /** Whether a running pump is holding the box cold right now. */
    public boolean pumped() {
        return level != null && level.getGameTime() < lead().heldUntil;
    }

    /** Whether melting ice is still holding it cold. */
    public boolean hasCold() {
        return lead().cold > 0f;
    }

    /** Whether the box and every box joined to it hold no ice, no ice is melting and no pump is holding it cold, so one more piece would start the cooling. */
    public boolean needsCoolant() {
        if (level == null || hasCold() || pumped())
            return false;
        for (IceBoxBlockEntity m : members())
            for (ItemStack stack : m.items)
                if (!stack.isEmpty() && isCoolant(stack))
                    return false;
        return true;
    }

    /** Puts one piece of {@code stack} into the first slot of this box that takes it; false when none does. */
    public boolean insertCoolant(ItemStack stack) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack held = items.get(i);
            if (held.isEmpty()) {
                items.set(i, stack.split(1));
            } else if (ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize()) {
                held.grow(1);
                stack.shrink(1);
            } else
                continue;
            setChanged();
            return true;
        }
        return false;
    }

    /** Follows the state to the block, only when it flips. */
    private void showActive(boolean on) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(IceBoxBlock.ACTIVE) && state.getValue(IceBoxBlock.ACTIVE) != on)
            level.setBlock(worldPosition, state.setValue(IceBoxBlock.ACTIVE, on), 3);
    }

    private final io.github.soundgoodizerfan.feedback.core.thermal.Catchup offline = new io.github.soundgoodizerfan.feedback.core.thermal.Catchup();

    public void tickServer() {
        if (level != null)
            io.github.soundgoodizerfan.feedback.core.thermal.Catchup.resume(offline, this, level, worldPosition);
        if (level == null || level.getGameTime() % 20 != 0 || lead() != this)
            return;
        var all = members();
        // A running pump stands in for the ice: none is spent and none of the reserve is burned.
        boolean pumped = level.getGameTime() < heldUntil;
        if (cold <= 0f && !pumped)
            find:
            for (IceBoxBlockEntity m : all)
                for (ItemStack stack : m.items)
                    if (!stack.isEmpty() && isCoolant(stack)) {
                        stack.shrink(1);
                        m.setChanged();
                        cold += VesselTuning.ICEBOX_ICE_TICKS;
                        break find;
                    }
        var roomTu = AmbientTable.at(level, worldPosition);
        float room = roomTu.value();
        if (cold > 0f || pumped) {
            if (!pumped)
                cold -= 20f;
            // Ice holds the chilled figure; a pump holds its own set point (frozen when it has a compressor stage), the colder of the two if both.
            float target = pumped ? (cold > 0f ? Math.min(heldTu, MachineTuning.ICEBOX_COLD_TU.value()) : heldTu) : MachineTuning.ICEBOX_COLD_TU.value();
            // A pump or ice only ever cools a box: it starts from no warmer than the room.
            boxTu = Math.min(boxTu, room);
            Heat.relax(this, new Tu(target), roomTu, true, 20L, VesselTuning.ICEBOX_CHILL_CONTACT);
        } else
            Heat.relax(this, roomTu, roomTu, false, 20L);
        boolean chilling = cold > 0f || pumped;
        for (IceBoxBlockEntity m : all) {
            m.showActive(chilling);
            for (ItemStack stack : m.items)
                if (!stack.isEmpty())
                    Cooking.settle(stack, level, boxTu);
        }
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.feedback.ice_box");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        offline.save(tag, level);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putFloat("Cold", cold);
        tag.putFloat("BoxTu", boxTu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        offline.load(tag);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        cold = tag.getFloat("Cold");
        boxTu = tag.contains("BoxTu") ? tag.getFloat("BoxTu") : ThermalTuning.AMBIENT_TU.value();
    }
}
