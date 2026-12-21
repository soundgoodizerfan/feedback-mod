// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.crucible;

import java.util.function.IntUnaryOperator;

import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.ProcessState;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.LiveHeat;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.registry.FMenus;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The crucible's two slots and what it is holding in its tank, beside a heat gauge. The slots take inputs and give back products alike:
 * the crucible puts a product in a free slot, so there is no separate output side to draw. What leaves a slot is stamped at the
 * vessel's heat ({@link CrucibleBlockEntity#takeFrom}); the melt is read from the tank, never taken from here (a mold does that).
 *
 * <p>A vessel with more than {@link #VISIBLE} charge slots (a big smeltery) shows {@link #VISIBLE_ROWS} rows of them at a time. The menu's slots are a
 * window onto the vessel: the row the window starts at is chosen by a button click ({@link #clickMenuButton}, the id is the row).
 */
public class CrucibleMenu extends AbstractContainerMenu {

    /**
     * Charge slots fill the left, {@link #COLS} wide; the heat gauge and tank stand against the right edge, as tall as the slot block
     * (never under three rows); a label row above holds the status at the left and the gauge names at the right. A scrollbar, when the
     * vessel has more rows than are shown, sits between the slots and the heat gauge.
     */
    public static final int COLS = 6, SLOTS_X = 8, SLOT_PX = 18, LABEL_Y = 18, LABEL_H = 10;
    public static final int GAUGE_Y = LABEL_Y + LABEL_H, GAUGE_W = 10, TANK_W = 26, TANK_X = 168 - TANK_W, HEAT_X = TANK_X - 4 - GAUGE_W;
    public static final int SCROLL_X = SLOTS_X + COLS * SLOT_PX + 2;
    /** Charge slots on screen at once; more than this scroll. */
    public static final int VISIBLE_ROWS = 5, VISIBLE = VISIBLE_ROWS * COLS;

    /** Layers of a settled melt shown, bottom first; any above the last are not drawn. */
    public static final int MAX_LAYERS = 4;
    private static final int DATA = 3 + MAX_LAYERS * 2;

    private final Container container;
    private final ContainerData data;
    /** Each shown charge slot's temperature (see {@link LiveHeat}). */
    private final ContainerData slotHeat;
    /** Each shown charge slot's {@link ProcessState}. */
    private final ContainerData slotStates;
    /** The first row shown. */
    private final DataSlot row;

    /** Charge slots shown, and charge slots the vessel has. */
    private final int size, total;
    private final int tankCapacity;

    /** The client's menu for a built crucible: {@code slots} charge slots and a tank of {@code tankMb}, as the server sent them. */
    public static CrucibleMenu sized(int id, Inventory inventory, int slots, int tankMb) {
        return client(FMenus.CRUCIBLE.get(), id, inventory, slots, tankMb);
    }

    /** The smeltery's menu: the same screen, its slots in a grid when there are many. */
    public static CrucibleMenu sizedSmeltery(int id, Inventory inventory, int slots, int tankMb) {
        return client(FMenus.SMELTERY.get(), id, inventory, slots, tankMb);
    }

    /** The arc hearth's menu: the same screen with more slots and a deeper tank. */
    public static CrucibleMenu arcHearth(int id, Inventory inventory) {
        return client(FMenus.ARC_HEARTH.get(), id, inventory, MachineTuning.ARC_CHARGE_SLOTS, VesselTuning.ARC_TANK_MB);
    }

    private static CrucibleMenu client(MenuType<?> type, int id, Inventory inventory, int total, int tankMb) {
        int shown = Math.min(total, VISIBLE);
        return new CrucibleMenu(type, id, inventory, new SimpleContainer(shown), new SimpleContainerData(DATA),
                new SimpleContainerData(shown), new SimpleContainerData(shown), DataSlot.standalone(), total, tankMb);
    }

    public CrucibleMenu(MenuType<?> type, int id, Inventory inventory, ChargeVessel crucible) {
        this(type, id, inventory, crucible, DataSlot.standalone(), crucible.getContents().size());
    }

    private CrucibleMenu(MenuType<?> type, int id, Inventory inventory, ChargeVessel crucible, DataSlot row, int total) {
        this(type, id, inventory, new View(crucible, row, Math.min(total, VISIBLE)), new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= 3) {
                    var layers = crucible.meltLayers();
                    int layer = (index - 3) / 2;
                    if (layer >= layers.size())
                        return 0;
                    return (index - 3) % 2 == 0 ? layers.get(layer).amount()
                            : BuiltInRegistries.FLUID.getId(layers.get(layer).fluid().getFluid());
                }
                return switch (index) {
                    case 0 -> Math.round(crucible.getTemperature().value());
                    case 1 -> crucible.getTank().getFluidAmount();
                    default -> BuiltInRegistries.FLUID.getId(crucible.getTank().getFluid().getFluid());
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA;
            }
        }, perSlot(crucible, row, Math.min(total, VISIBLE), slot -> Math.round(crucible.slotTemperature(slot).value())),
                perSlot(crucible, row, Math.min(total, VISIBLE), slot -> crucible.slotState(slot).ordinal()),
                row, total, crucible.getTank().getCapacity());
    }

    /** One figure for each shown slot, read from the slot of the vessel the window is on; 0 past the vessel's last slot. */
    private static ContainerData perSlot(ChargeVessel crucible, DataSlot row, int shown, IntUnaryOperator read) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                int slot = row.get() * COLS + index;
                return slot < crucible.getContents().size() ? read.applyAsInt(slot) : 0;
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return shown;
            }
        };
    }

    private CrucibleMenu(MenuType<?> type, int id, Inventory inventory, Container container, ContainerData data, ContainerData slotHeat,
            ContainerData slotStates, DataSlot row, int total, int tankCapacity) {
        super(type, id);
        this.container = container;
        this.data = data;
        this.size = container.getContainerSize();
        this.total = total;
        this.row = row;
        this.tankCapacity = tankCapacity;
        addDataSlot(row);
        for (int slot = 0; slot < size; slot++) {
            int index = slot;
            addSlot(new Slot(container, slot, slotX(slot, size), slotY(slot, size)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return exists(index);
                }
            });
        }
        for (int r = 0; r < 3; r++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + r * 9 + 9, 8 + column * 18, invY(size) + r * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, 8 + column * 18, invY(size) + 58));
        this.slotHeat = slotHeat;
        this.slotStates = slotStates;
        addDataSlots(data);
        addDataSlots(slotHeat);
        addDataSlots(slotStates);
    }

    /** Whether the shown slot {@code index} stands for a slot of the vessel (the last row may be part full). */
    public boolean exists(int index) {
        return row.get() * COLS + index < total;
    }

    /** Rows of charge slots the vessel has, and the first one shown. */
    public int rows() {
        return (total + COLS - 1) / COLS;
    }

    public int row() {
        return row.get();
    }

    public boolean scrolls() {
        return total > VISIBLE;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > Math.max(0, rows() - VISIBLE_ROWS))
            return false;
        row.set(id);
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("Charge window row {} of {} ({} slots)", id, rows(), total);
        broadcastChanges();
        return true;
    }

    /** What the piece in a shown slot is doing. */
    public ProcessState slotState(int index) {
        return ProcessState.of(slotStates.get(index));
    }

    /** Client: note what each charge is at against the stacks about to be drawn. */
    public void showHeat(Level level) {
        LiveHeat.show(slots, slotHeat, level);
    }

    /** Slots fill rows of {@link #COLS} from the left, the block centred on the gauges' height when it is shorter. */
    public static int slotX(int slot, int size) {
        return SLOTS_X + (slot % COLS) * SLOT_PX;
    }

    public static int slotY(int slot, int size) {
        int rows = (size + COLS - 1) / COLS;
        return GAUGE_Y + (gaugeH(size) - rows * SLOT_PX) / 2 + (slot / COLS) * SLOT_PX;
    }

    /** Where the gauges start. */
    public static int gaugeY(int size) {
        return GAUGE_Y;
    }

    /** The gauges' height: the slot block's, never under three rows. */
    public static int gaugeH(int size) {
        return Math.max(3, (size + COLS - 1) / COLS) * SLOT_PX;
    }

    public static int invY(int size) {
        return GAUGE_Y + gaugeH(size) + 18;
    }

    /** Charge slots shown. */
    public int size() {
        return size;
    }

    public int tankCapacity() {
        return tankCapacity;
    }

    public int temperatureTu() {
        return data.get(0);
    }

    public int tankMb() {
        return data.get(1);
    }

    public net.minecraft.world.level.material.Fluid tankFluid() {
        return BuiltInRegistries.FLUID.byId(data.get(2));
    }

    /** mB of settled layer {@code layer}, bottom first; 0 past the last, and for every one of a melt that is not layered. */
    public int layerMb(int layer) {
        return data.get(3 + layer * 2);
    }

    /** What settled layer {@code layer} pours as; the empty fluid for one no alloy names. */
    public net.minecraft.world.level.material.Fluid layerFluid(int layer) {
        return BuiltInRegistries.FLUID.byId(data.get(4 + layer * 2));
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack held = slot.getItem();
        ItemStack moved = held.copy();
        int own = size;
        // Shift-click moves the crucible's own stack without going through takeFrom, so stamp the vessel's heat here.
        if (index < own && container instanceof View view && view.crucible().entity().getLevel() != null)
            ItemHeat.set(held, view.crucible().slotTemperature(view.slot(index)), view.crucible().entity().getLevel());
        boolean placed = index < own ? moveItemStackTo(held, own, slots.size(), true) : moveItemStackTo(held, 0, own, false);
        // What the rows on screen cannot take goes to a free slot out of sight.
        if (index >= own && scrolls() && container instanceof View view)
            while (!held.isEmpty() && view.crucible().insert(held))
                placed = true;
        if (!placed)
            return ItemStack.EMPTY;
        if (held.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        if (held.getCount() == moved.getCount())
            return ItemStack.EMPTY;
        slot.onTake(player, held);
        return moved;
    }

    /** A window onto the crucible's contents; every change goes through the block entity so it syncs and stamps heat. */
    private record View(ChargeVessel crucible, DataSlot row, int shown) implements Container {
        int slot(int index) {
            return row.get() * COLS + index;
        }

        private boolean exists(int index) {
            return slot(index) < crucible.getContents().size();
        }

        @Override
        public int getContainerSize() {
            return shown;
        }

        @Override
        public boolean isEmpty() {
            return crucible.getContents().stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int index) {
            return exists(index) ? crucible.getItem(slot(index)) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            return exists(index) ? crucible.takeFrom(slot(index), count) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            return removeItem(index, Integer.MAX_VALUE);
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            if (exists(index))
                crucible.putItem(slot(index), stack);
        }

        @Override
        public void setChanged() {
            crucible.sync();
        }

        @Override
        public boolean stillValid(Player player) {
            return io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.stillValid(crucible.entity(), player);
        }

        @Override
        public void clearContent() {
            for (int slot = 0; slot < crucible.getContents().size(); slot++)
                crucible.takeFrom(slot, Integer.MAX_VALUE);
        }
    }
}
