// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

import java.util.List;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.BoxAssembler;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Catchup;
import io.github.soundgoodizerfan.feedback.core.thermal.FireSpan;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.crucible.ChargeVessel;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleMenu;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryTuning;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryWalls;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The coke oven: a closed brick box read round its controller, run by the vessel core with figures taken from the box. It is the smeltery's
 * kind of room with the top shut and the fire outside.
 *
 * <ul>
 *   <li><b>Sealed</b> while the box stands whole: the run is airless, so the rows that want no air run.
 *       A hole, a missing roof or a worn-out wall is no box: the same vessel is open, the airless rows do not run, and it only cools.</li>
 *   <li><b>Heat in</b> is every fire that reaches a wall, floor or roof cell ({@link HeatSource#at} per cell): the hottest sets the pull, how
 *       many cells it reaches sets how hard. The leak is fixed by the box, so more fire under the floor settles it hotter, not only faster.</li>
 *   <li><b>A batch is the whole stack</b> in a slot ({@link #batchSize}): bulk comes from the floor area, and a heavy charge heats slowly.</li>
 *   <li><b>What the charge gives off</b> is the row's fluid result, held in the tank and drawn through a tap in the wall.</li>
 *   <li><b>The limit</b> is the weakest wall block's service temperature; past it that one block wears and, spent, breaks.</li>
 * </ul>
 */
public class CokeOvenControllerBlockEntity extends ThermalVesselCore implements net.minecraft.world.MenuProvider, ChargeVessel {

    private NonNullList<ItemStack> contents = NonNullList.withSize(1, ItemStack.EMPTY);

    // Read off the world by rescan(): runtime, except the bounds the readouts use.
    private boolean formed;
    private BlockPos boxMin = BlockPos.ZERO, boxMax = BlockPos.ZERO;
    private int wallCells, faces;
    private float meanConductivity = SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu();
    private float limitTu = Float.MAX_VALUE;
    @Nullable
    private BlockPos limitPos;
    private List<Structure.Flaw> flaws = List.of();
    private float[] cellTu = new float[0];
    private BlockPos[] cellPos = new BlockPos[0];
    private float fireTu, contact;
    /** Open dampers set in the wall, counted by the scan. */
    private int openDampers;

    /** Condition of the limiting wall block (1 whole), and which block it is. */
    private float wall = 1f;
    @Nullable
    private BlockPos wornPos;
    private int sinceScan = SmelteryTuning.RECHECK_TICKS;

    private final Catchup offline = new Catchup();

    public CokeOvenControllerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.COKE_OVEN.get(), pos, state);
    }

    @Override
    protected int tankCapacity() {
        return CokeOvenTuning.MAX_TANK_MB;
    }

    @Override
    protected List<ItemStack> processSlots() {
        return contents;
    }

    /** Sealed while the box stands whole; the vessel core adds the places with no air at all. */
    @Override
    protected boolean airlessRun() {
        return formed || noOxygenHere();
    }

    /**
     * The whole stack in a slot is one batch, heated through together and finished together, for the rows that need the chamber (the airless
     * ones: charring, coking). Any other row the sealed vessel runs (a melt, a bake) goes a piece at a time, as in any other vessel.
     */
    @Override
    protected int batchSize(ThermalProcess process, ItemStack held) {
        return process.airless() ? held.getCount() : 1;
    }

    // --- shape ------------------------------------------------------------------------------

    public boolean isFormed() {
        return formed;
    }

    public BlockPos boxMin() {
        return boxMin;
    }

    public BlockPos boxMax() {
        return boxMax;
    }

    public List<Structure.Flaw> flaws() {
        return flaws;
    }

    public float wallCondition() {
        return wall;
    }

    @Nullable
    public BlockPos limitingBlock() {
        return limitPos;
    }

    /** Whether the slot's hold has begun. */
    public boolean slotStarted(int slot) {
        return started(slot);
    }

    private void rescan() {
        if (level == null)
            return;
        var face = getBlockState().getValue(CokeOvenControllerBlock.FACING);
        var box = BoxAssembler.scan(level, worldPosition.relative(face.getOpposite()), CokeOvenTuning.MIN_SIDE, CokeOvenTuning.MAX_SIDE,
                CokeOvenTuning.MIN_HEIGHT, CokeOvenTuning.MAX_HEIGHT, SmelteryWalls::of, true);
        boolean was = formed;
        formed = box.formed();
        flaws = box.flaws();
        if (formed) {
            boxMin = box.min();
            boxMax = box.max();
            // The roof is a sixth face the heat leaks through, which an open-topped box does not have.
            faces = box.faces() + box.width() * box.depth();
            wallCells = box.walls().size();
            float sum = 0f, limit = Float.MAX_VALUE;
            int open = 0;
            BlockPos weakest = null;
            cellPos = new BlockPos[wallCells];
            cellTu = new float[wallCells];
            for (int i = 0; i < wallCells; i++) {
                var cell = box.walls().get(i);
                sum += cell.wall().conductivity();
                cellPos[i] = cell.pos();
                if (cell.wall().serviceTu() < limit) {
                    limit = cell.wall().serviceTu();
                    weakest = cell.pos();
                }
                if (level.getBlockEntity(cell.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.damper.DamperBlockEntity damper && damper.isEngaged())
                    open++;
                if (level.getBlockEntity(cell.pos()) instanceof CokeOvenPortBlockEntity port)
                    port.link(worldPosition);
            }
            openDampers = open;
            meanConductivity = sum / Math.max(1, wallCells);
            limitTu = limit;
            limitPos = weakest;
            if (weakest != null && !weakest.equals(wornPos)) {
                wornPos = weakest;
                wall = 1f;
            }
            size(box.width() * box.depth(), box.volume() * CokeOvenTuning.OFFGAS_MB_PER_CELL);
        } else {
            limitTu = Float.MAX_VALUE;
            limitPos = null;
        }
        if (was != formed)
            sync();
    }

    /** Resizes the charge list and the tank to the box, keeping what they held (a stack with no slot left is put out above the controller). */
    private void size(int slots, int tankMb) {
        if (slots != contents.size()) {
            NonNullList<ItemStack> resized = NonNullList.withSize(slots, ItemStack.EMPTY);
            for (int i = 0; i < contents.size(); i++)
                if (i < slots)
                    resized.set(i, contents.get(i));
                else if (!contents.get(i).isEmpty() && level != null)
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), contents.get(i));
            contents = resized;
            sync();
        }
        if (tank.getCapacity() != tankMb) {
            tank.setCapacity(tankMb);
            sync();
        }
    }

    /** Reads the fire reaching each wall, floor and roof cell: the hottest sets the pull, the share of cells it reaches sets the contact. */
    private void readFire() {
        float ambient = AmbientTable.at(level, worldPosition).value();
        float best = ambient;
        for (int i = 0; i < cellPos.length; i++) {
            float tu = HeatSource.at(level, cellPos[i]).value();
            cellTu[i] = tu;
            if (tu > best)
                best = tu;
        }
        float sum = 0f;
        if (best > ambient)
            for (float tu : cellTu)
                if (tu > ambient)
                    sum += (tu - ambient) / (best - ambient);
        fireTu = best;
        contact = sum;
    }

    // --- thermal ----------------------------------------------------------------------------

    @Override
    public ThermalMass getThermalMass() {
        float base = formed ? wallCells * SmelteryTuning.WALL_CELL_MASS.workPerTu() : VesselTuning.CRUCIBLE_SMALL_MASS.workPerTu();
        return new ThermalMass(base + chargeWorkPerTu());
    }

    @Override
    public Conductance getLeak() {
        if (!formed)
            return ThermalTuning.VESSEL_LEAK;
        return new Conductance(faces * SmelteryTuning.FACE_LEAK.workPerTickPerTu() * meanConductivity / SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu()
                + openDampers * SmelteryTuning.WALL_DAMPER_LEAK.workPerTickPerTu());
    }

    // --- contents ---------------------------------------------------------------------------

    @Override
    public List<ItemStack> getContents() {
        return contents;
    }

    @Override
    public ItemStack getItem(int slot) {
        return contents.get(slot);
    }

    /** One piece of {@code stack} in: onto a slot of the same item whose hold has not begun, else a free slot. */
    @Override
    public boolean insert(ItemStack stack) {
        if (stack.isEmpty() || !formed)
            return false;
        for (int slot = 0; slot < contents.size(); slot++) {
            ItemStack held = contents.get(slot);
            if (held.isEmpty() || started(slot) || held.getCount() >= held.getMaxStackSize() || !ItemStack.isSameItemSameComponents(held, stack))
                continue;
            held.grow(1);
            stack.shrink(1);
            sync();
            return true;
        }
        for (int slot = 0; slot < contents.size(); slot++) {
            if (!contents.get(slot).isEmpty())
                continue;
            putItem(slot, stack.split(1));
            return true;
        }
        return false;
    }

    /** A stack (up to what fits) added to a slot that is empty or holds the same item at the start of its hold. */
    void addTo(int slot, ItemStack add) {
        ItemStack held = contents.get(slot);
        if (held.isEmpty())
            putItem(slot, add);
        else {
            held.grow(add.getCount());
            sync();
        }
    }

    @Override
    public ItemStack removeItem(int slot) {
        ItemStack taken = contents.get(slot);
        if (taken.isEmpty())
            return ItemStack.EMPTY;
        Tu now = slotTemperature(slot);
        contents.set(slot, ItemStack.EMPTY);
        resetSlot(slot);
        if (level != null)
            ItemHeat.set(taken, now, level);
        sync();
        return taken;
    }

    @Override
    public ItemStack takeFrom(int slot, int count) {
        ItemStack held = contents.get(slot);
        if (held.isEmpty())
            return ItemStack.EMPTY;
        if (count >= held.getCount())
            return removeItem(slot);
        Tu now = slotTemperature(slot);
        ItemStack taken = held.split(count);
        if (level != null)
            ItemHeat.set(taken, now, level);
        sync();
        return taken;
    }

    @Override
    public void putItem(int slot, ItemStack stack) {
        soakStart(slot, stack);
        contents.set(slot, stack);
        resetSlot(slot);
        sync();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CrucibleMenu(FMenus.SMELTERY.get(), id, inventory, this);
    }

    // --- the tick ---------------------------------------------------------------------------

    /**
     * Across a gap the oven was unloaded: it relaxes towards the hottest fire its cells held for as long as that fire burned, then towards
     * the room. An oven that is not formed only cools. The charge is not advanced.
     */
    private void catchUp(long away) {
        Tu ambient = AmbientTable.at(level, worldPosition);
        FireSpan best = FireSpan.NONE;
        if (formed) {
            rescan(); // the cells are read from the world, not saved
            for (BlockPos cell : cellPos) {
                FireSpan span = HeatSource.spanAt(level, cell, away);
                if (span.litTicks() > 0L && (best.litTicks() <= 0L || span.tu() > best.tu()))
                    best = span;
            }
        }
        Catchup.settle(this, best, ambient, away);
    }

    public void tickServer() {
        if (level == null)
            return;
        long gone = offline.take(level);
        if (gone > 0L)
            catchUp(gone);
        if (++sinceScan >= SmelteryTuning.RECHECK_TICKS) {
            sinceScan = 0;
            rescan();
            if (formed)
                readFire();
        }
        Tu ambient = AmbientTable.at(level, worldPosition);
        if (!formed)
            Heat.tick(this, ambient, ambient, false);
        else
            Heat.tick(this, new Tu(fireTu), ambient, fireTu > ambient.value(), Math.max(contact, 0.01f));
        measureDelta();
        if (formed)
            wear();
        boilOff();
        runProcess();
        glow();
        setChanged();
    }

    /** Past the weakest block's limit that block wears; spent, it breaks, and the hole is the end of the box: the oven is open. */
    private void wear() {
        float excess = temperature - limitTu;
        if (excess <= 0f || limitPos == null)
            return;
        wall = Math.max(0f, wall - SmelteryTuning.WEAR_PER_TU_EXCESS * excess);
        if (level instanceof ServerLevel server && level.getGameTime() % 10L == 0L && wall < 0.7f) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, limitPos.getX() + 0.5, limitPos.getY() + 1.0, limitPos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
            server.playSound(null, limitPos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.6f + (1f - wall));
        }
        if (wall > SmelteryTuning.WALL_BREAK)
            return;
        BlockPos hole = limitPos;
        level.destroyBlock(hole, false);
        level.playSound(null, hole, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.4f, 1.4f);
        wornPos = null;
        wall = 1f;
        rescan();
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, contents, true, registries);
        tag.putInt("Slots", contents.size());
        tag.putInt("TankMb", tank.getCapacity());
        saveCore(tag);
        tag.putBoolean("Formed", formed);
        tag.putLong("BoxMin", boxMin.asLong());
        tag.putLong("BoxMax", boxMax.asLong());
        tag.putFloat("Wall", wall);
        if (limitPos != null)
            tag.putLong("LimitPos", limitPos.asLong());
        if (wornPos != null)
            tag.putLong("WornPos", wornPos.asLong());
        offline.save(tag, level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int slots = Math.max(1, tag.getInt("Slots"));
        if (slots != contents.size())
            contents = NonNullList.withSize(slots, ItemStack.EMPTY);
        if (tag.contains("TankMb"))
            tank.setCapacity(tag.getInt("TankMb"));
        contents.clear();
        ContainerHelper.loadAllItems(tag, contents, registries);
        loadCore(tag);
        formed = tag.getBoolean("Formed");
        boxMin = BlockPos.of(tag.getLong("BoxMin"));
        boxMax = BlockPos.of(tag.getLong("BoxMax"));
        wall = tag.contains("Wall") ? tag.getFloat("Wall") : 1f;
        limitPos = tag.contains("LimitPos") ? BlockPos.of(tag.getLong("LimitPos")) : null;
        wornPos = tag.contains("WornPos") ? BlockPos.of(tag.getLong("WornPos")) : null;
        sinceScan = SmelteryTuning.RECHECK_TICKS;
        offline.load(tag);
    }
}
