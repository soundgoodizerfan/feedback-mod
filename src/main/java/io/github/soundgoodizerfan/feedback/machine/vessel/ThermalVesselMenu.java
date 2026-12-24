// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.vessel;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.LiveHeat;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.process.CookCredit;
import io.github.soundgoodizerfan.feedback.process.Fuel;
import io.github.soundgoodizerfan.feedback.registry.FMenus;

import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Nine identical workpiece slots and one fuel slot set apart from them, for any {@link
 * VesselKind}. There is deliberately no per-kind subclass -- the layout is the same shape
 * regardless of which vessel is open; only {@link ThermalVesselBlockEntity#getKind()} and the
 * numbers behind it differ.
 *
 * <h2>Why the fuel slot is not underneath the grid</h2>
 * Vanilla's furnace puts fuel directly below the one input slot, which reads as "this feeds
 * that." With nine equivalent slots there is no one thing for it to feed -- fuel is consumed by
 * the vessel as a whole, not by any particular slot -- so it sits to the side, visibly its own
 * kind of slot rather than underneath the workpieces it has no special relationship to any one of.
 */
public class ThermalVesselMenu extends AbstractContainerMenu {

    public static final int GRID_X = 26;
    public static final int GRID_Y = 18;
    public static final int GRID_COLUMNS = 3;
    public static final int SLOT_PX = 18;

    public static final int FUEL_X = GRID_X + GRID_COLUMNS * SLOT_PX + 12;
    public static final int FUEL_Y = GRID_Y + SLOT_PX;

    public static final int GAUGE_X = FUEL_X + 30;
    public static final int GAUGE_Y = GRID_Y;
    public static final int GAUGE_HEIGHT = GRID_COLUMNS * SLOT_PX;

    public static final int INV_Y = GRID_Y + GRID_COLUMNS * SLOT_PX + 20;

    private final Container container;
    private final ContainerData data;
    /** Each workpiece slot's temperature (see {@link LiveHeat}). */
    private final ContainerData slotHeat;
    /** Each workpiece slot's {@link ProcessState}. */
    private final ContainerData slotStates;

    private final VesselKind kind;

    /** Client side: the open packet carries the kind's ordinal. */
    public ThermalVesselMenu(int id, Inventory playerInventory, int kindOrdinal) {
        this(id, playerInventory, new SimpleContainer(ThermalVesselBlockEntity.SLOTS + 1), new SimpleContainerData(6),
                new SimpleContainerData(ThermalVesselBlockEntity.SLOTS), new SimpleContainerData(ThermalVesselBlockEntity.SLOTS),
                VesselKind.values()[kindOrdinal]);
    }

    public ThermalVesselMenu(int id, Inventory playerInventory, ThermalVesselBlockEntity vessel) {
        this(id, playerInventory, vessel, vessel.getContainerData(), LiveHeat.readings(vessel, ThermalVesselBlockEntity.SLOTS),
                states(vessel), vessel.getKind());
    }

    private static ContainerData states(ThermalVesselCore vessel) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return vessel.slotState(index).ordinal();
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return ThermalVesselBlockEntity.SLOTS;
            }
        };
    }

    /** What the piece in a workpiece slot is doing. */
    public ProcessState slotState(int index) {
        return ProcessState.of(slotStates.get(index));
    }

    private ThermalVesselMenu(int id, Inventory playerInventory, Container container, ContainerData data, ContainerData slotHeat,
            ContainerData slotStates, VesselKind kind) {
        super(FMenus.THERMAL_VESSEL.get(), id);
        this.kind = kind;
        checkContainerSize(container, ThermalVesselBlockEntity.SLOTS + 1);
        checkContainerDataCount(data, 6);
        this.container = container;
        this.data = data;

        for (int slot = 0; slot < ThermalVesselBlockEntity.SLOTS; slot++) {
            int column = slot % GRID_COLUMNS;
            int row = slot / GRID_COLUMNS;
            addSlot(new HeatStampingSlot(playerInventory.player, container, slot,
                    GRID_X + column * SLOT_PX, GRID_Y + row * SLOT_PX));
        }
        addSlot(new FuelSlot(container, ThermalVesselBlockEntity.SLOT_FUEL, FUEL_X, FUEL_Y));

        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, INV_Y + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(playerInventory, column, 8 + column * 18, INV_Y + 58));

        this.slotHeat = slotHeat;
        addDataSlots(data);
        addDataSlots(slotHeat);
        this.slotStates = slotStates;
        addDataSlots(slotStates);
    }

    /** Client: note what each workpiece is at against the stacks about to be drawn. */
    public void showHeat(Level level) {
        LiveHeat.show(slots, slotHeat, level);
    }

    public VesselKind getKind() {
        return kind;
    }

    public boolean isLit() {
        return data.get(0) > 0;
    }

    public float getLitProgress() {
        int duration = data.get(1);
        return duration <= 0 ? 0 : Mth.clamp(data.get(0) / (float) duration, 0f, 1f);
    }

    public int getGaugeTu() {
        return data.get(2);
    }

    /** The rabble's speed in RPM (0 for a vessel without one). */
    public int rabbleRpm() {
        return data.get(3);
    }

    /** The working band of the row being run, RPM: both 0 when the running row names no rabble band. */
    public int bandMin() {
        return data.get(4);
    }

    public int bandMax() {
        return data.get(5);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    private static final int VESSEL_SLOTS = ThermalVesselBlockEntity.SLOTS + 1;

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem())
            return moved;

        ItemStack held = slot.getItem();
        moved = held.copy();

        if (index < VESSEL_SLOTS) {
            // Shift-click moves the slot's own stack, not through removeItem, so stamp it here.
            if (index < ThermalVesselBlockEntity.SLOTS && container instanceof ThermalBody body)
                ItemHeat.set(held, body.slotTemperature(index), player.level());
            if (!moveItemStackTo(held, VESSEL_SLOTS, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (Fuel.find(held).isPresent()) {
            if (!moveItemStackTo(held, ThermalVesselBlockEntity.SLOT_FUEL, ThermalVesselBlockEntity.SLOT_FUEL + 1, false)
                    && !moveItemStackTo(held, 0, ThermalVesselBlockEntity.SLOTS, false))
                return ItemStack.EMPTY;
        } else if (!moveItemStackTo(held, 0, ThermalVesselBlockEntity.SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (held.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        if (held.getCount() == moved.getCount())
            return ItemStack.EMPTY;

        slot.onTake(player, held);
        return moved;
    }

    /** Only what {@link Fuel} says burns -- not vanilla's own, unrelated fuel map. */
    private static final class FuelSlot extends Slot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return Fuel.find(stack).isPresent();
        }
    }

    /**
     * A workpiece slot that stamps whatever leaves it with the vessel's own temperature (§9: a
     * workpiece is stamped at the moment it leaves, the same as the crucible's own {@code
     * removeItem}). A piece a player puts in is their cooking.
     */
    private static final class HeatStampingSlot extends Slot {
        private final Player player;

        HeatStampingSlot(Player player, Container container, int slot, int x, int y) {
            super(container, slot, x, y);
            this.player = player;
        }

        @Override
        public void setByPlayer(ItemStack now, ItemStack before) {
            super.setByPlayer(now, before);
            if (!now.isEmpty() && container instanceof net.minecraft.world.level.block.entity.BlockEntity vessel)
                CookCredit.hand(vessel, player);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (container instanceof ThermalBody body)
                ItemHeat.set(stack, body.slotTemperature(getContainerSlot()), player.level());
            super.onTake(player, stack);
        }
    }
}
