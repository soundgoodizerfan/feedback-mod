// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.machine.hammer.MechanicalHammerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlockEntity;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.DeformationTable;
import io.github.soundgoodizerfan.feedback.process.Deforming;
import io.github.soundgoodizerfan.feedback.process.Operation;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.DishZones;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepRecipe;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The bench's menu. The player never picks a mode: what is in the centre slot says what the bench is doing
 * ({@code docs/gui/gui_bench.md}). The mode below is derived from it on the server each time the contents change. The benches make
 * parts only; assembly, repair, part swap, attachment fitting and take-apart are the Engineering Table's.
 *
 * <ul>
 *   <li><b>Stock</b> in the centre ({@link Centre#STOCK}) -- the shapes it can become ({@link PartBenchShaping}), the
 *       cuts the vanilla stonecutter or the saw make of it, and "break down" into smaller stock. A shape spends only
 *       the volume it needs and the rest comes back as smaller items ({@link PartBenchShaping#change}). A forged shape
 *       is played in the screen ({@link #beginForge}, {@link #finishForge}).</li>
 *   <li>At the Prep Table a <b>container</b> in the centre ({@link Centre#PART}) -- the counter plates a food from its board
 *       ({@link #BTN_PLATE}) into the assembly slots, a plated food goes back ({@link #BTN_TAKE_BACK}), and serving ({@link #BTN_SERVE}) makes
 *       the dish the centre ({@link ModularAssembly}).</li>
 *   <li>At the Prep Table a <b>dish</b> in the centre ({@link Centre#TOOL}) -- its finish is poured on.</li>
 * </ul>
 *
 * <p>The output is computed from the contents on the server and sent to the client the way a
 * crafting grid does; taking it spends what made it, and a point of the hammer's durability
 * (hand-tool wear, the accepted exception). No hammer in the hammer slot, no work.
 */
public class PartBenchMenu extends AbstractContainerMenu {

    /** Menu slot numbers; the table's own container is {@link PartBenchBlockEntity}'s numbering. */
    public static final int OUT = 0, HAMMER = 1, ASM = 2, STOCK = ASM + ModularAssembly.DISH_SLOTS,
            TOOL = STOCK + PartBenchBlockEntity.STOCK_SLOTS, PLAN = TOOL + 1, EXTRA = PLAN + 1;
    /** What the bench is doing, set from the centre: stock shapes, a dish being assembled, a dish being finished ({@link #MODE_PREPARE}, both at the Prep Table), a smithing template. */
    public static final int MODE_PART = 0, MODE_ASSEMBLE = 1, MODE_PREPARE = 2, MODE_SMITH = 4, MODE_REPAIR = 5;
    /** What the centre slot holds; {@code PART} and {@code TOOL} are a dish's container and the dish itself, at the Prep Table only. */
    public enum Centre { EMPTY, STOCK, PART, TOOL, TEMPLATE, BLOOM, FILE, REPAIR }
    /**
     * Button ids. {@code PICK + n} chooses shape n, {@code CUT + n} cut n, {@code TYPE + n} chooses dish type n.
     */
    public static final int BTN_MACHINE = 4, BTN_BREAK = 5, BTN_MAKE = 6, BTN_DESELECT = 7, BTN_TAB = 8, BTN_TYPE = 50, BTN_PICK = 100, BTN_CUT = 10000,
            BTN_AXIS = 58000, BTN_AXIS_SET = 60000, BTN_FILE = 90000;
    /**
     * Aim buttons for the picked shape's part axes ({@link PartBenchShaping#aimable}, at most {@link #MAX_AIM}):
     * {@code AXIS + 2a} lowers axis a by its grain, {@code AXIS + 2a + 1} raises it; {@code AXIS_SET + 1000a + n} sets it to
     * its minimum plus n grains (a drag). Clamped to the axis's range on the server.
     */
    public static final int MAX_AIM = 8;

    /**
     * The Prep Table counter's buttons ({@link PrepCounter}), each a range of {@link #BTN_SPAN} ids so the chain in {@link #clickMenuButton}
     * can test them before the open-ended {@code id >= BTN_FILE} and nothing below can swallow them. The argument is {@code id - base}:
     * lay and lay-one {@code menuSlot * 8 + cell} (cell 7 = anywhere), return and plate the cell, take-back the plated food's index, shape-here
     * the shape's index; serve takes none. To-zone (a tray stack dragged onto the container zone) takes {@code menuSlot * 2 + one}; lay-carried
     * (the stack on the cursor onto the board) {@code cell + 8 * one}; zone-carried (the cursor's stack onto the zone) takes none; move-cell
     * {@code from * 8 + to}; seat-cell (a board piece, a dough kneaded there, made the container) the cell.
     */
    public static final int BTN_SPAN = 10000, BTN_LAY = 200000, BTN_LAY_ONE = 210000, BTN_RETURN = 220000, BTN_PLATE = 230000, BTN_SERVE = 240000,
            BTN_TAKE_BACK = 250000, BTN_SHAPE_HERE = 260000, BTN_TO_ZONE = 270000, BTN_LAY_CARRIED = 280000, BTN_ZONE_CARRIED = 290000,
            BTN_MOVE_CELL = 300000, BTN_SEAT_CELL = 310000;

    /** The bench: wide, a fan above and the inventory below; the tool slots in a column on the right. */
    public static final int W = 360, H = 272, INV_X = 99, INV_Y = 180;
    /** The slot the work sits in, at the middle of the fan's canvas (item position). */
    public static final int CENTRE_X = 152, CENTRE_Y = 86;
    public static final int DIE_X = 304, DIE_Y = 20;
    public static final int HAMMER_X = 326, HAMMER_Y = 20, STOCK_X = 326, STOCK_Y = 50, STOCK1_Y = 70, PLAN_X = 326, PLAN_Y = 96,
            OUT_X = 326, OUT_Y = 152, TRIM_X = 108, TRIM_GAP = 44;
    /** The Blueprint tab's paper slot and the height its board gets: the board fills the bench above the hotbar's row. */
    public static final int PAPER_X = 294, PAPER_Y = INV_Y + 72, BOARD_H = INV_Y + 68;

    /** Most stock slots a composed part takes beside the centre's (a bedroll's three layers want two). */
    public static final int MAX_EXTRA_SLOTS = 2;

    /** The recipe card's index in the Prep Table's {@code paper} container. */
    private static final int CARD = 1;

    /** Write a recipe card from the dish in the centre onto the paper (Blueprint tab; a knife in the hammer's slot). */
    public static final int BTN_WRITE_CARD = 9;

    /** Whether the stock slot for slot {@code i + 1} of the picked part is on show: not on the other tabs, and only while the picked shape has that many slots. */
    private java.util.function.BooleanSupplier extraShown(int i) {
        return () -> !trim() && !repairTab() && !cutTab() && !blueprintTab() && extraSlots(player.level()) > i;
    }

    private final Container table;
    private final SimpleContainer output = new SimpleContainer(1);
    /** The Prep Table's own two small slots: the Blueprint tab's paper (0) and the recipe card (1); empty and unused elsewhere. */
    private final SimpleContainer paper = new SimpleContainer(2);
    private final BlockPos pos;
    private final Player player;
    private final DataSlot mode = DataSlot.standalone();
    private final DataSlot pick = DataSlot.standalone();
    /** At the Prep Table: which dish type fitting builds, an index into {@link #dishTypes}. */
    private final DataSlot dishType = DataSlot.standalone();
    /** The open folder tab ({@link Station#tabs}); server-chosen by {@link #BTN_TAB} buttons. */
    private final MenuTabs tabs;
    /** The heat a Hearth beside the table holds the stock at, in Tu (0 for none): synced so the screen's heat clock agrees with the server's. */
    private final DataSlot holdTu = DataSlot.standalone();
    /** The aimed value of each axis of the picked shape's part, times ten: server-set, synced for the screen's strip and preview. */
    private final DataSlot[] aim = new DataSlot[MAX_AIM];
    /** Server side: the shape the aim was last reset for, so a new pick starts every axis at its default. */
    private int aimFor = -1;
    /** Which table this is: the part benches' menu with a type filter, at the Prep Table the dish types and a knife for the hammer. */
    private final ModularAssembly.Kind kind;
    private final Station station;
    private final boolean dish;
    /** The shape being forged, or -1: set when the player begins a pattern, so a finish names the same one. */
    private int forging = -1;
    /** The Prep Table's counter: its board and the game in play on it (null at the other benches). */
    private final PrepCounter counter;
    /** Whether serving makes a dish now (1) and how many dishes this table has made while this menu was open: for the counter's plaque and its reveal. */
    private final DataSlot servable = DataSlot.standalone(), served = DataSlot.standalone();
    /** Hash of the table's contents when the output was last made, so a change by another viewer is noticed. */
    private int seen;
    /** The centre's item when the choice was made, so a new thing in the centre clears it. */
    private net.minecraft.world.item.Item centreWas = net.minecraft.world.item.Items.AIR;
    /** The Repair tab's typed name (null: none typed) and the item it was typed for, so a new item starts unnamed. */
    private String rename;
    private ItemStack renameFor = ItemStack.EMPTY;

    /** Any of the benches: the Prep Table's and the part-making stations' menus are this class with their {@code kind}. */
    protected PartBenchMenu(net.minecraft.world.inventory.MenuType<?> type, ModularAssembly.Kind kind, int id, Inventory inventory, Container table, BlockPos pos) {
        this(type, kind, id, inventory, table, pos, Station.TOOL);
    }

    /** A part-making bench ({@link StationMenu}): the Engineering Table's menu with {@code station} filtering the stock. */
    protected PartBenchMenu(net.minecraft.world.inventory.MenuType<?> type, ModularAssembly.Kind kind, int id, Inventory inventory, Container table, BlockPos pos,
                            Station station) {
        super(type, id);
        this.station = station;
        this.kind = kind;
        this.dish = kind == ModularAssembly.Kind.DISH;
        this.tabs = new MenuTabs(BTN_TAB, tabList().size());
        pick.set(-1);
        this.player = inventory.player;
        this.pos = pos;
        this.table = new Watched(table, () -> {
            if (!player.level().isClientSide)
                refresh(true);
        });
        this.counter = dish ? new PrepCounter(this.table, new PrepCounter.Host() {
            @Override
            public Level level() {
                return player.level();
            }

            @Override
            public boolean knifeReady() {
                return hasHammer();
            }

            @Override
            public ItemStack knife() {
                return hammer();
            }

            @Override
            public void wearKnife() {
                wearHammer();
            }

            @Override
            public void changed() {
                refresh(true);
            }

            @Override
            public void note(int kind, ItemStack of, int arg, String what) {
                PartBenchMenu.this.note(kind, of, arg, what);
            }
        }) : null;
        addSlot(new Slot(output, 0, OUT_X, OUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean isActive() {
                return !blueprintTab();
            }

            @Override
            public void onTake(Player p, ItemStack stack) {
                io.github.soundgoodizerfan.feedback.process.Ages.made(p, stack);
                taken(stack);
            }
        });
        addSlot(new TableSlot(PartBenchBlockEntity.HAMMER, HAMMER_X, HAMMER_Y, () -> station.usesTool() && !trim() && !blueprintTab() && !scene, 1, this::workTool));
        // The fitted foods of a dish: nodes on the fan, not slots on the screen.
        for (int i = 0; i < ModularAssembly.DISH_SLOTS; i++)
            addSlot(new TableSlot(PartBenchBlockEntity.ASSEMBLY + i, -1000, -1000, () -> false, 1, s -> true));
        for (int i = 0; i < PartBenchBlockEntity.STOCK_SLOTS; i++) {
            final java.util.function.BooleanSupplier extra = i < MAX_EXTRA_SLOTS && !dish ? extraShown(i) : null;
            addSlot(new TableSlot(PartBenchBlockEntity.STOCK + i, i < MAX_EXTRA_SLOTS ? STOCK_X : -1000, STOCK_Y + i * (STOCK1_Y - STOCK_Y),
                    extra != null ? () -> extra.getAsBoolean() && !scene : () -> false, 64, s -> true));
        }
        // The centre: stock, a part, a tool, or at the Prep Table a food or a dish.
        addSlot(new TableSlot(PartBenchBlockEntity.TOOL, CENTRE_X, CENTRE_Y, () -> !trim() && !repairTab() && !blueprintTab() && !scene, 64, s -> true));
        // The seasoning slot, at the Prep Table only: what a finish pours onto the dish.
        addSlot(new TableSlot(PartBenchBlockEntity.PLAN, PLAN_X, PLAN_Y, () -> dish && !trim() && !blueprintTab(), 1,
                s -> dish && isSeasoning(player.level(), s)));
        if (station.smiths()) {
            // The vanilla smithing table, on the Trim tab: template, base and addition in a row (the same containers the centre and stock slot use).
            // The Repair tab uses the first two: the item, then what mends it.
            addSlot(new TableSlot(PartBenchBlockEntity.TOOL, TRIM_X, CENTRE_Y, () -> trim() || repairTab(), 64, s -> true));
            addSlot(new TableSlot(PartBenchBlockEntity.STOCK, TRIM_X + TRIM_GAP, CENTRE_Y, () -> trim() || repairTab(), 64, s -> true));
            addSlot(new TableSlot(PartBenchBlockEntity.STOCK + 1, TRIM_X + 2 * TRIM_GAP, CENTRE_Y, this::trim, 64, s -> true));
            // The die beside the hammer: empty is the flat anvil face (a blow); a swage block swages.
            addSlot(new TableSlot(PartBenchBlockEntity.DIE, DIE_X, DIE_Y, () -> !trim() && !repairTab() && !blueprintTab() && !scene, 1, this::isDie));
        }
        if (dish) {
            // The Blueprint tab's paper, kept in the menu (it goes back to the player when the bench closes), at the bench's lower right.
            addSlot(new Slot(paper, 0, PAPER_X, PAPER_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(io.github.soundgoodizerfan.feedback.registry.FTags.BLUEPRINT_PAPER);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public boolean isActive() {
                    return blueprintTab();
                }
            });
            // The recipe card: kept while the bench is open, never consumed; it narrows the fan and picks the dish type.
            addSlot(new Slot(paper, CARD, PLAN_X, PLAN_Y + 22) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.has(FDataComponents.DISH_CARD.get());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public boolean isActive() {
                    return !trim() && !blueprintTab();
                }
            });
        }
        if (dish) {
            // The counter's board: out of sight like the fitted foods (the screen draws the pieces), but menu slots so the client is told what lies
            // there. Nothing is placed or taken through them: pieces move by the counter buttons, which the server checks, so no click can swap one
            // out from under a game.
            for (int i = 0; i < PrepTableBlockEntity.BOARD_SLOTS; i++)
                addSlot(new TableSlot(PrepTableBlockEntity.BOARD + i, -1000, -1000, () -> false, 64, s -> false) {
                    @Override
                    public boolean mayPickup(Player p) {
                        return false;
                    }
                });
        }
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + row * 9 + 9, INV_X + column * 18, INV_Y + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, INV_X + column * 18, INV_Y + 58));
        addDataSlot(mode);
        addDataSlot(pick);
        addDataSlot(dishType);
        addDataSlot(tabs.slot());
        addDataSlot(holdTu);
        addDataSlot(servable);
        addDataSlot(served);
        for (int i = 0; i < MAX_AIM; i++) {
            aim[i] = DataSlot.standalone();
            addDataSlot(aim[i]);
        }
        if (!player.level().isClientSide) {
            output.setItem(0, preview(player.level()));
            servable.set(servableNow(player.level()) ? 1 : 0);
        }
    }

    /** Whether serving would make a dish: a container in the centre, a knife, and fitted foods that fill its sockets. */
    private boolean servableNow(Level level) {
        return dish && centre(level) == Centre.PART && hasHammer()
                && inferPlate(level).isPresent();
    }

    /** The picked dish type's plate map (empty for a type with none, or with no container to put one on). */
    public DishZones zones(Level level) {
        Map<ResourceLocation, GearType> types = assemblyTypes(level);
        return !dish || types.isEmpty() ? DishZones.NONE : DishZones.of(types.values().iterator().next());
    }

    /** The container first, then one slot per zone, empties included: slot {@code k + 1} is zone {@code k}. */
    public List<ItemStack> plateSlots() {
        List<ItemStack> out = new ArrayList<>();
        out.add(centreStack());
        out.addAll(assembly());
        return out;
    }

    /** The roles each plate slot takes, in {@link #plateSlots} order; null for the container, an empty list for a slot past the zones. */
    private List<List<String>> zoneRoles(DishZones zones) {
        List<List<String>> out = new ArrayList<>();
        out.add(null);
        for (int k = 0; k < ModularAssembly.DISH_SLOTS; k++)
            out.add(k < zones.count() ? zones.cells().get(k).roles() : List.of());
        return out;
    }

    /** The dish the plate makes now: each piece on its zone and given a role its zone takes; with no zones, the pieces in laying order. */
    public Optional<ModularAssembly.Match> inferPlate(Level level) {
        DishZones zones = zones(level);
        if (!zones.any())
            return ModularAssembly.infer(parts(), ItemStack.EMPTY, ClientMaterials.on(level), assemblyTypes(level));
        return ModularAssembly.inferOnZones(plateSlots(), ClientMaterials.on(level), assemblyTypes(level), zoneRoles(zones));
    }

    /** The roles {@code stack} could fill somewhere on the plate beside what lies there, each plated food keeping to its zone; the food on zone {@code except} is left out (-1 for none). */
    public java.util.Set<String> plateRolesFor(Level level, ItemStack stack, int except) {
        DishZones zones = zones(level);
        List<ItemStack> slots = plateSlots();
        if (except >= 0)
            slots.set(except + 1, ItemStack.EMPTY);
        return ModularAssembly.rolesFor(slots, stack.copyWithCount(1), ClientMaterials.on(level), GearData.on(level), assemblyTypes(level),
                zones.any() ? zoneRoles(zones) : null);
    }

    /**
     * The roles {@code stack} could fill that zone {@code zone} takes, given what already lies on the plate: empty when the zone does not take it
     * (or does not exist, or is occupied). With a type that has no zones, any role it could fill.
     */
    public java.util.Set<String> zoneRolesFor(Level level, int zone, ItemStack stack) {
        DishZones zones = zones(level);
        java.util.Set<String> can = plateRolesFor(level, stack, -1);
        if (!zones.any())
            return can;
        if (zone < 0 || zone >= zones.count() || zone >= ModularAssembly.DISH_SLOTS || !assembly().get(zone).isEmpty())
            return java.util.Set.of();
        java.util.Set<String> out = new java.util.LinkedHashSet<>(can);
        out.retainAll(zones.cells().get(zone).roles());
        return out;
    }

    /** Whether every food plated now lies on a zone of dish type {@code id} that takes it, so the picker may step to that type. */
    private boolean zonesFit(Level level, ResourceLocation id) {
        GearType t = types(level).get(id);
        DishZones zones = t == null ? DishZones.NONE : DishZones.of(t);
        List<ItemStack> asm = assembly();
        for (int k = 0; k < asm.size(); k++) {
            ItemStack s = asm.get(k);
            if (s.isEmpty() || !zones.any())
                continue;
            if (k >= zones.count())
                return false;
            Optional<Material.Located> what = Material.find(ClientMaterials.on(level), io.github.soundgoodizerfan.feedback.process.FoodCut.whole(s));
            boolean takes = what.isPresent() && zones.cells().get(k).roles().stream().anyMatch(r -> {
                GearType.Socket socket = t.sockets().get(r);
                return socket != null && ModularAssembly.fillFor(socket, GearData.on(level), s, what.get(), true, false, new int[1]) != null;
            });
            if (!takes)
                return false;
        }
        return true;
    }

    /** The assembly slot a piece goes to: zone {@code zone} of a type with a map, else the first free slot of one without; -1 for none. */
    private int plateTarget(Level level, int zone, ItemStack one) {
        if (!zones(level).any())
            return firstFree();
        return zoneRolesFor(level, zone, one).isEmpty() ? -1 : zone;
    }

    /** A slot of the table's own container; the fitted parts' are out of sight, their nodes are on the fan. */
    private class TableSlot extends Slot {
        private final java.util.function.BooleanSupplier shown;
        private final int cap;
        private final Predicate<ItemStack> takes;

        TableSlot(int index, int x, int y, java.util.function.BooleanSupplier shown, int cap, Predicate<ItemStack> takes) {
            super(table, index, x, y);
            this.shown = shown;
            this.cap = cap;
            this.takes = takes;
        }

        @Override
        public boolean isActive() {
            return shown.getAsBoolean();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return shown.getAsBoolean() && takes.test(stack);
        }

        @Override
        public int getMaxStackSize() {
            return cap;
        }
    }

    /** The table's container, telling the menu when anything in it changes: what a crafting grid does for its menu. */
    public static final class Watched implements Container {
        private final Container inner;
        private final Runnable changed;

        public Watched(Container inner, Runnable changed) {
            this.inner = inner;
            this.changed = changed;
        }

        @Override
        public int getContainerSize() {
            return inner.getContainerSize();
        }

        @Override
        public boolean isEmpty() {
            return inner.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return inner.getItem(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack out = inner.removeItem(slot, amount);
            changed.run();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return inner.removeItemNoUpdate(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            inner.setItem(slot, stack);
            changed.run();
        }

        @Override
        public void setChanged() {
            inner.setChanged();
            changed.run();
        }

        @Override
        public boolean stillValid(Player player) {
            return inner.stillValid(player);
        }

        @Override
        public void clearContent() {
            inner.clearContent();
        }

        @Override
        public int getMaxStackSize() {
            return inner.getMaxStackSize();
        }
    }

    public BlockPos getPos() {
        return pos;
    }

    /** What the bench is doing, derived from the centre on the server and synced: a {@code MODE_} constant. */
    public int mode() {
        return mode.get();
    }

    /** Which shape of the list is chosen, as an index into {@link PartBenchShaping#options}, or -1 (also while a cut is chosen). */
    public int picked() {
        return pick.get() >= BTN_CUT ? -1 : pick.get();
    }

    /** Which cut is chosen (an index into {@link #cuts}), or -1. */
    public int cutPicked() {
        return pick.get() >= BTN_CUT ? pick.get() - BTN_CUT : -1;
    }

    public ItemStack hammer() {
        return table.getItem(PartBenchBlockEntity.HAMMER);
    }

    /** The centre slot's stack. */
    public ItemStack centreStack() {
        return table.getItem(PartBenchBlockEntity.TOOL);
    }

    /** The finished dish in the centre, else empty. */
    public ItemStack tool() {
        return mode.get() == MODE_PREPARE ? centreStack() : ItemStack.EMPTY;
    }

    /** The fitted foods: the assembly slots, empty ones included. */
    public List<ItemStack> assembly() {
        return range(PartBenchBlockEntity.ASSEMBLY, ModularAssembly.DISH_SLOTS);
    }

    /** The container index of fitted food {@code i}. */
    private static int asmIndex(int i) {
        return PartBenchBlockEntity.ASSEMBLY + i;
    }

    /** What is put together at the centre: the container there and every food fitted to it. */
    public List<ItemStack> parts() {
        List<ItemStack> out = new ArrayList<>();
        out.add(centreStack());
        for (ItemStack s : assembly())
            if (!s.isEmpty())
                out.add(s);
        return out;
    }

    /** The menu slot index where the player's inventory begins. */
    public int inv() {
        return EXTRA + (dish ? 2 + PrepTableBlockEntity.BOARD_SLOTS : 0) + (station.smiths() ? 4 : 0);
    }

    /** Which bench this is: {@link Station#TOOL} at the Prep Table (its menu carries the kind). */
    public Station station() {
        return station;
    }

    /** What the centre slot holds. */
    public Centre centre(Level level) {
        if (trim())
            return Centre.TEMPLATE;
        if (repairTab())
            return Centre.REPAIR;
        ItemStack c = centreStack();
        if (c.isEmpty())
            return Centre.EMPTY;
        // Only the Prep Table works on a container or a dish; at the part benches a part or a tool is not stock to shape and nothing is done with it.
        if (dish && DishBake.buildOf(c) != null && !c.is(FModular.BLUEPRINT.get()))
            return Centre.TOOL;
        if (dish && c.getItem() instanceof ModularPartItem && c.has(FModular.FILL.get()))
            return Centre.PART;
        // A bloom (spongy iron with slag in it) is shingled, not shaped: the anvil plays it as its own work.
        if (station.forges() && Material.find(ClientMaterials.on(level), c.getItem()).map(l -> l.form().equals("bloom")).orElse(false))
            return Centre.BLOOM;
        // A flatbread is its own container: it opens the picker like a bowl does.
        if (dish && Material.find(ClientMaterials.on(level), c.getItem()).map(l -> l.material().traits().contains(Material.Trait.WRAPPER)).orElse(false))
            return Centre.PART;
        // A made part with axes is filed down, not shaped: one stroke of a file takes a grain off one of them.
        if (!dish && !Filing.axes(c, GearData.on(level)).isEmpty())
            return Centre.FILE;
        return Centre.STOCK;
    }

    /** The open folder tab's index. */
    public int tab() {
        return tabs.get();
    }

    private String tabId() {
        List<Station.Tab> list = tabList();
        return list.isEmpty() ? "" : list.get(tabs.get()).id();
    }

    /** The folder tabs of this menu's bench: the Prep Table's menu runs on the Engineering Table's stock filter but has its own tabs. */
    private List<Station.Tab> tabList() {
        return dish ? Station.PREP.tabs() : station.tabs();
    }

    /**
     * The Prep Table's Blueprint tab: the drafting board over the whole bench, drawing dishes only, with the paper slot and the hotbar. The
     * bench's own slots are switched off while it is open.
     */
    public boolean blueprintTab() {
        return dish && tabId().equals("blueprint");
    }

    /** The smithing table's Trim tab: vanilla smithing, template in the first slot, no fan. */
    public boolean trim() {
        return tabId().equals("trim");
    }

    /** The Anvil's Repair tab: mend and rename the item in the first slot ({@link AnvilRepair}), no fan. */
    public boolean repairTab() {
        return tabId().equals("repair");
    }

    /** What the name box says to set on the item: null until the player types ({@link #rename}), when the item keeps its name. */
    public String renamed() {
        return rename;
    }

    /** The name typed on the Repair tab (server side), kept until the item in the slot changes or the tab does. */
    public void rename(String typed) {
        if (!repairTab())
            return;
        rename = net.minecraft.util.StringUtil.filterText(typed);
        if (rename.length() > AnvilRepair.NAME_MAX)
            rename = rename.substring(0, AnvilRepair.NAME_MAX);
        refresh(true);
    }

    private AnvilRepair.Made repaired(Level level) {
        return AnvilRepair.make(centreStack(), table.getItem(PartBenchBlockEntity.STOCK), rename, ClientMaterials.on(level), GearData.on(level));
    }

    /** The stonecutter's Cut tab or the woodworking table's Saw tab: the vanilla cuts instead of the shapes. */
    public boolean cutTab() {
        return tabId().equals("cut") || tabId().equals("saw");
    }

    /** A cut is the chosen thing: vanilla's stonecutter list or the saw's, for the stock in the centre. */
    private boolean cutting() {
        return mode.get() == MODE_PART && pick.get() >= BTN_CUT;
    }

    private boolean smithing() {
        return mode.get() == MODE_SMITH;
    }

    private net.minecraft.world.item.crafting.SmithingRecipeInput smithInput() {
        return new net.minecraft.world.item.crafting.SmithingRecipeInput(centreStack(),
                table.getItem(PartBenchBlockEntity.STOCK), table.getItem(PartBenchBlockEntity.STOCK + 1));
    }

    /** What vanilla's smithing recipes make of the template in the centre with the base and addition in the stock slots, or empty. */
    private ItemStack smithed(Level level) {
        var input = smithInput();
        return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, input, level)
                .map(r -> r.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /**
     * What the stock in the centre can be cut into, one stack each in list order: at the stonecutter vanilla's own list, read
     * from the recipe manager; at the woodworking table the {@link WoodCuts} of the plank or log; nowhere else.
     */
    public List<ItemStack> cuts(Level level) {
        ItemStack in = centreStack();
        // Leather is cut into strips from the Parts tab's fan too: a strip is a stock form, not a plank cut.
        if (in.isEmpty() || mode.get() != MODE_PART || !cutTab() && !(station == Station.WOODWORKING && WoodCuts.of(level, in).stream().anyMatch(WoodCuts.Cut::knife)))
            return List.of();
        List<ItemStack> wood = station == Station.WOODWORKING || station == Station.STONECUTTING && !WoodCuts.of(level, in).isEmpty() || station == Station.CREATIVE
                ? WoodCuts.of(level, in).stream().map(c -> c.result().copy()).toList() : List.of();
        if (station != Station.CREATIVE && !wood.isEmpty() || station == Station.WOODWORKING)
            return wood;
        List<ItemStack> out = new java.util.ArrayList<>(wood);
        level.getRecipeManager().getRecipesFor(net.minecraft.world.item.crafting.RecipeType.STONECUTTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(in), level)
                .forEach(r -> out.add(r.value().getResultItem(level.registryAccess()).copy()));
        return out;
    }

    /**
     * Whether the chosen cut is a wood cut ({@link WoodCuts}): always at the woodworking table, at the stonecutter when the stock is a plank or log.
     * The creative table lists the wood cuts first, then the stone ones, so a pick inside the wood count is a wood cut.
     */
    private boolean sawing(Level level) {
        if (station == Station.CREATIVE)
            return cutPicked() >= 0 && cutPicked() < WoodCuts.of(level, centreStack()).size();
        return station == Station.WOODWORKING || station == Station.STONECUTTING && !WoodCuts.of(level, centreStack()).isEmpty();
    }

    /** The saw's pick, if the pick is on the list. */
    private Optional<WoodCuts.Cut> woodCut(Level level) {
        List<WoodCuts.Cut> all = WoodCuts.of(level, centreStack());
        int k = cutPicked();
        return k >= 0 && k < all.size() ? Optional.of(all.get(k)) : Optional.empty();
    }

    /** Whether this is the Prep Table. */
    public boolean dishTable() {
        return dish;
    }

    /** Whether {@code stack} is what the tool slot takes: a knife at the Prep Table, an axe at the woodworking table, a saw at the stonecutter, a hand hammer elsewhere. */
    public boolean workTool(ItemStack stack) {
        return !station.usesTool() ? false : dish ? PartBenchBlockEntity.isKnife(stack) : station == Station.WOODWORKING ? axe(stack) || PartBenchBlockEntity.isSaw(stack) || PartBenchBlockEntity.isKnife(stack)
                : station == Station.STONECUTTING ? PartBenchBlockEntity.isSaw(stack) : PartBenchBlockEntity.isHammer(stack);
    }

    private static boolean axe(ItemStack stack) {
        return stack.is(net.minecraft.tags.ItemTags.AXES) || stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_DIG);
    }

    /**
     * Whether the tool in the slot is the one this wood cut takes: an axe strips a log, a knife cuts leather into strips, a saw cuts planks and everything made of them
     * (the stonecutter's saw cuts on its own rule). A saw's kerf falls as shavings.
     */
    private boolean toolFor(WoodCuts.Cut cut) {
        return station != Station.WOODWORKING || (cut.knife() ? PartBenchBlockEntity.isKnife(hammer()) : cut.strip() ? axe(hammer()) : PartBenchBlockEntity.isSaw(hammer()));
    }

    /** The chosen wood cut is a sawing and the tool in the slot is an axe (or the reverse): the cut will not come out. */
    public boolean wrongTool(Level level) {
        return cutting() && sawing(level) && hasHammer() && woodCut(level).filter(w -> !toolFor(w)).isPresent();
    }

    /** The chosen cut is leather into strips, which takes a knife. */
    public boolean wantsKnife(Level level) {
        return woodCut(level).filter(WoodCuts.Cut::knife).isPresent();
    }

    /** The chosen wood cut is a strip: true when it takes an axe, false when it takes a sawblade. */
    public boolean wantsAxe(Level level) {
        return woodCut(level).filter(WoodCuts.Cut::strip).isPresent();
    }

    /** The types this table's shapes come from: dishes at the Prep Table, every other type (guns included) at the part benches. */
    public Map<ResourceLocation, GearType> types(Level level) {
        return dish ? GearData.on(level).dishes() : Map.of();
    }

    /** The types whose parts the shapes list scans: dishes at the Prep Table, every type elsewhere. {@link #unlocked} says which of the shapes are this table's. */
    public Map<ResourceLocation, GearType> shapes(Level level) {
        return dish ? GearData.on(level).dishes() : GearData.on(level).all();
    }

    /** The treatise volumes the player holds here (inventory, a binder in it, a shelf touching the table), one bit each: what the shapes list is gated by. */
    public int treatiseMask(Level level) {
        if (station.ignoresTreatises())
            return -1;
        return io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.mask(player, ContainerLevelAccess.create(level, pos));
    }

    /**
     * The shapes ({@link PartBenchShaping#key}) of this table the player's treatises let them make; any other is not on their list. Food is
     * shaped at the Prep Table and nothing else is.
     */
    public java.util.Set<String> unlocked(Level level) {
        java.util.Set<String> out = PartBenchShaping.drawable(shapes(level), treatiseMask(level));
        for (PartBenchShaping.Option o : PartBenchShaping.options(shapes(level)))
            if (PartBenchShaping.foodShape(o) != dish)
                out.remove(PartBenchShaping.key(o));
        return out;
    }

    /** The dish types the Prep Table's picker offers, in the picker's order. */
    /** The recipe card in the card slot, or null. */
    public io.github.soundgoodizerfan.feedback.modular.prep.DishCard card() {
        return dish ? paper.getItem(CARD).get(FDataComponents.DISH_CARD.get()) : null;
    }

    /** Whether the card in the slot has nothing against this food or part: a container, or food of a kind the card names. Display only; fitting is never refused. */
    public boolean fitsCard(ItemStack stack, Map<ResourceLocation, Material> materials) {
        var card = card();
        if (card == null)
            return true;
        Optional<Material.Located> what = Material.find(materials, io.github.soundgoodizerfan.feedback.process.FoodCut.whole(stack));
        return what.isEmpty() || what.get().material().get(MaterialFacets.FOOD).isEmpty() || what.get().material().kind().map(card::takes).orElse(true);
    }

    public List<ResourceLocation> dishTypes(Level level) {
        return new ArrayList<>(types(level).keySet());
    }

    /** Which dish type is picked, kept inside the list. */
    public int typePicked(Level level) {
        var card = card();
        List<ResourceLocation> all = dishTypes(level);
        if (card != null && all.contains(card.type()))
            return all.indexOf(card.type());
        int picked = Math.max(0, Math.min(dishType.get(), all.size() - 1));
        // With a container in the centre the pick is one whose container socket takes it: if the stored pick does not, the first that does stands in.
        if (dish && !all.isEmpty() && centre(level) == Centre.PART && !containerTakes(level, all.get(picked)))
            for (int i = 0; i < all.size(); i++)
                if (containerTakes(level, all.get(i)))
                    return i;
        return picked;
    }

    /** Whether dish type {@code type}'s container socket takes what is in the centre (true when it has no container socket or the centre is not a container). */
    public boolean containerTakes(Level level, ResourceLocation type) {
        GearType t = types(level).get(type);
        GearType.Socket socket = t == null ? null : t.sockets().get("container");
        ItemStack c = centreStack();
        if (socket == null || c.isEmpty())
            return true;
        Optional<Material.Located> what = Material.find(ClientMaterials.on(level), c);
        if (what.isEmpty())
            return false;
        return ModularAssembly.fillFor(socket, GearData.on(level), c, what.get(), true, false, new int[1]) != null;
    }

    /** The indexes into {@link #dishTypes} the picker may step through: with a container in the centre only the types it can start; a card names its own. */
    public List<Integer> pickableTypes(Level level) {
        List<ResourceLocation> all = dishTypes(level);
        List<Integer> out = new ArrayList<>();
        if (card() != null && all.contains(card().type())) {
            out.add(all.indexOf(card().type()));
            return out;
        }
        boolean held = dish && centre(level) == Centre.PART;
        for (int i = 0; i < all.size(); i++)
            if (!held || containerTakes(level, all.get(i)) && zonesFit(level, all.get(i)))
                out.add(i);
        return out;
    }

    /** What fitting infers from: the picked dish type alone at the Prep Table, else every type of the table. */
    public Map<ResourceLocation, GearType> assemblyTypes(Level level) {
        Map<ResourceLocation, GearType> all = types(level);
        if (!dish || all.isEmpty())
            return all;
        ResourceLocation id = dishTypes(level).get(typePicked(level));
        return Map.of(id, all.get(id));
    }

    /** What the stock in the centre is made of, or empty with no stock or a part among it. */
    public Optional<Material.Located> stuff(Level level) {
        ItemStack s = centreStack();
        return s.isEmpty() || s.has(FModular.FILL.get()) ? Optional.empty() : Material.find(ClientMaterials.on(level), s);
    }

    /** The stock to shape, as the shaping code reads it: the centre's stack. */
    public List<ItemStack> stock() {
        int n = foodSpend();
        ItemStack c = centreStack();
        return List.of(n > 0 && n < c.getCount() ? c.copyWithCount(n) : c);
    }

    /**
     * At the Prep Table a pile of food in the centre is shaped one shape's worth at a time (a food shape takes exactly its stock): how many items
     * the picked shape spends, or 0 when the centre is no such pile.
     */
    private int foodSpend() {
        Level level = player.level();
        ItemStack c = centreStack();
        if (!dish || c.getCount() < 2 || centre(level) != Centre.STOCK)
            return 0;
        Optional<PartBenchShaping.Option> o = option(level);
        Optional<Material.Located> what = Material.find(ClientMaterials.on(level), c);
        if (o.isEmpty() || what.isEmpty())
            return 0;
        return Math.max(1, (int) Math.ceil(o.get().stockMb(aimScale(o.get())) / (double) FormItems.volume(what.get().form())));
    }

    /** The stock slot beside the centre (the first extra slot): the second material of a part of several slots, which the bench shows against the centre's. Empty at the Prep Table, whose stock slot is inactive. */
    public List<ItemStack> side() {
        return range(PartBenchBlockEntity.STOCK, 1);
    }

    /** The piles of the picked shape's slots after the first (a lens, an edge), one stock slot each: containers {@code STOCK + 0..}, empty for a part of one material. */
    public List<ItemStack> extras() {
        return extras(player.level());
    }

    private List<ItemStack> extras(Level level) {
        if (dish)
            return List.of();
        return range(PartBenchBlockEntity.STOCK, extraSlots(level));
    }

    /** The name of the slot the {@code i}th extra stock slot fills, or empty when it is not on show. */
    public String extraSlotName(Level level, int i) {
        return extraSlots(level) > i ? option(level).map(o -> o.choices().get(i).getKey()).orElse("") : "";
    }

    /** How many stock slots, besides the centre's, the picked shape's part takes (its slots less the first). */
    public int extraSlots(Level level) {
        return dish || mode.get() != MODE_PART ? 0 : option(level).map(o -> Math.min(PartBenchBlockEntity.STOCK_SLOTS, o.choices().size())).orElse(0);
    }

    private List<ItemStack> range(int from, int n) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < n; i++)
            out.add(table.getItem(from + i));
        return out;
    }

    private static List<ItemStack> filled(List<ItemStack> in) {
        return in.stream().filter(s -> !s.isEmpty()).toList();
    }

    /** Whether there is a hand hammer (a knife, at the Prep Table) to work with. */
    public boolean hasHammer() {
        return !station.usesTool() || workTool(hammer());
    }

    /** The shape chosen, if the choice is on the list. */
    public Optional<PartBenchShaping.Option> option(Level level) {
        List<PartBenchShaping.Option> options = PartBenchShaping.options(shapes(level));
        int p = picked();
        return p >= 0 && p < options.size() ? Optional.of(options.get(p)) : Optional.empty();
    }

    // --- aiming the part's axes --------------------------------------------------------------------

    /** The aimed value of axis {@code i} of the picked shape's part ({@link PartBenchShaping#aimable} order). */
    public float aim(int i) {
        float value = aim[i].get() / 10f;
        return axisOnStock(i).map(a -> Math.min(value, a.max())).orElse(value);
    }

    /** Axis {@code i} of the picked shape's part where its most is read off the stock on the table ({@link GearAxis#maxBy}), ending there. */
    private Optional<GearAxis> axisOnStock(int i) {
        Level level = player.level();
        return option(level).map(PartBenchShaping::aimable).filter(l -> i < l.size()).map(l -> l.get(i).getValue())
                .filter(a -> !a.maxBy().isEmpty()).map(a -> a.limit(stuff(level).map(Material.Located::id).orElse(null)));
    }

    /** The aimed values of {@code option}'s part by axis name. */
    private Map<String, Float> aimed(PartBenchShaping.Option option) {
        Map<String, Float> out = new java.util.HashMap<>();
        // Only the shape picked has an aim; any other is made to its defaults, so a stray index cannot borrow it.
        if (!option(player.level()).filter(option::equals).isPresent())
            return out;
        List<Map.Entry<String, GearAxis>> axes = PartBenchShaping.aimable(option);
        for (int i = 0; i < Math.min(MAX_AIM, axes.size()); i++)
            out.put(axes.get(i).getKey(), aim(i));
        return out;
    }

    /** What the aimed axes make of {@code option}'s stock: the volume scale. */
    public float aimScale(PartBenchShaping.Option option) {
        Map<String, Float> aim = aimed(option);
        float scale = 1f;
        for (Map.Entry<String, GearAxis> e : option.part().axes().entrySet()) {
            GearAxis a = e.getValue();
            if (a.scales() && a.def() > 0f && a.applies(option.variant().name()))
                scale *= a.scaleAt(aim.getOrDefault(e.getKey(), a.def()));
        }
        return scale;
    }

    /** A new pick starts every axis at its default (server). */
    private void syncAim(Level level) {
        if (level.isClientSide || aimFor == picked())
            return;
        aimFor = picked();
        // Stock left in a slot the new shape does not have goes back to the player, not stranded out of sight.
        if (!dish && player instanceof ServerPlayer sp)
            for (int i = extraSlots(level); i < MAX_EXTRA_SLOTS; i++) {
                ItemStack left = table.removeItemNoUpdate(PartBenchBlockEntity.STOCK + i);
                if (!left.isEmpty())
                    sp.getInventory().placeItemBackInInventory(left);
            }
        List<Map.Entry<String, GearAxis>> axes = option(level).map(PartBenchShaping::aimable).orElse(List.of());
        for (int i = 0; i < MAX_AIM; i++)
            aim[i].set(i < axes.size() ? Math.round(axes.get(i).getValue().def() * 10f) : 0);
    }

    private void aimClick(Level level, int id) {
        Optional<PartBenchShaping.Option> option = option(level);
        if (option.isEmpty() || mode.get() != MODE_PART || forging >= 0)
            return;
        List<Map.Entry<String, GearAxis>> axes = PartBenchShaping.aimable(option.get());
        int a;
        float value;
        if (id >= BTN_AXIS_SET) {
            a = (id - BTN_AXIS_SET) / 1000;
            if (a >= axes.size() || a >= MAX_AIM)
                return;
            value = axes.get(a).getValue().min() + (id - BTN_AXIS_SET) % 1000 * axes.get(a).getValue().grain();
        } else {
            a = (id - BTN_AXIS) / 2;
            if (a >= axes.size() || a >= MAX_AIM)
                return;
            value = axes.get(a).getValue().stepped(aim(a), (id - BTN_AXIS) % 2 == 1 ? 1 : -1);
        }
        aim[a].set(Math.round(axisOnStock(a).orElse(axes.get(a).getValue()).clamp(value) * 10f));
    }

    /** The part with what its maker set its axes to written on it: a person who cut it to a length knows the length, never how the cut came out. */
    private ItemStack remembered(ItemStack part, PartBenchShaping.Option option) {
        var made = part.get(FModular.FILL.get());
        Map<String, Float> aim = aimed(option);
        if (made != null && !aim.isEmpty() && !made.axes().isEmpty())
            part.set(FModular.FILL.get(), made.withAimed(aim));
        return part;
    }

    /** The as-built axes a part made now gets: the aim plus symmetric noise ({@link PartBenchShaping#spread}), seeded by the game time and the player. */
    private Map<String, Float> built(Level level, PartBenchShaping.Option option, float workRatio, int flaw) {
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(level.getGameTime() * 31L + player.getUUID().hashCode());
        return PartBenchShaping.asBuilt(option, aimed(option), PartBenchShaping.spread(option, workRatio, flaw), random);
    }

    // --- breaking stock down ---------------------------------------------------------------------

    /** What a big piece of stock in the centre breaks into (empty when it is no bigger than an ingot): smaller items of the same stuff. */
    public List<ItemStack> breakdown(Level level) {
        Optional<Material.Located> what = stuff(level);
        if (what.isEmpty() || mode.get() != MODE_PART || cutTab())
            return List.of();
        return PartBenchShaping.change(what.get(), FormItems.volume(what.get().form()));
    }

    private void breakDown(ServerPlayer server) {
        List<ItemStack> back = breakdown(server.level());
        if (back.isEmpty() || !hasHammer())
            return;
        Material.Located what = stuff(server.level()).get();
        ItemStack s = centreStack();
        float heat = ItemHeat.get(s, server.level()).value();
        s.shrink(1);
        table.setItem(PartBenchBlockEntity.TOOL, s.isEmpty() ? ItemStack.EMPTY : s);
        for (ItemStack b : back)
            server.getInventory().placeItemBackInInventory(warmed(b, what, heat, server.level()));
        server.level().playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7f, 1.1f);
        wearHammer();
    }

    /** {@code stack} at the heat the stock had, when the stuff is worked hot. */
    private static ItemStack warmed(ItemStack stack, Material.Located what, float heat, Level level) {
        if (heat > 0 && what.material().minTemperature().value() > 0)
            ItemHeat.set(stack, new io.github.soundgoodizerfan.feedback.core.unit.Tu(heat), level);
        return stack;
    }

    /**
     * Spend what a shape takes of the stock in container slot {@code slot}: whole items, the part of the last one that the
     * shape does not need coming back as smaller items ({@link PartBenchShaping#change}) to the player.
     */
    private void spend(int slot, PartBenchShaping.Stock stock, ServerPlayer server) {
        for (PartBenchShaping.Stock.Extra e : stock.more())
            spendFrom(PartBenchBlockEntity.STOCK + e.index(), e.what(), e.spent(), e.coldest(), server);
        spendFrom(slot, stock.what(), stock.spent(), stock.coldest(), server);
    }

    private void spendFrom(int slot, Material.Located what, int spent, float coldest, ServerPlayer server) {
        PartBenchShaping.Stock stock = new PartBenchShaping.Stock(what, 0, spent, coldest, 0);
        ItemStack s = table.getItem(slot);
        int volume = FormItems.volume(stock.what().form());
        int n = Math.min(s.getCount(), (stock.spent() + volume - 1) / volume);
        int left = n * volume - stock.spent();
        s = s.copy();
        s.shrink(n);
        table.setItem(slot, s.isEmpty() ? ItemStack.EMPTY : s);
        if (left > 0)
            for (ItemStack b : PartBenchShaping.change(stock.what(), left))
                server.getInventory().placeItemBackInInventory(warmed(b, stock.what(), stock.coldest(), server.level()));
    }

    // --- what the contents make ----------------------------------------------------------------

    /** What taking the output would give, from the centre: empty if no hammer or nothing valid. */
    public ItemStack preview(Level level) {
        syncAim(level);
        Centre c = centre(level);
        if (c == Centre.TEMPLATE)
            return smithed(level);
        if (c == Centre.REPAIR)
            return hasHammer() && !ClientMaterials.on(level).isEmpty() ? repaired(level).out() : ItemStack.EMPTY;
        if (c == Centre.EMPTY || c == Centre.BLOOM)
            return ItemStack.EMPTY;
        if (cutting()) {
            ItemStack in = centreStack();
            if (sawing(level))
                return hasHammer() ? woodCut(level).filter(w -> in.getCount() >= w.inputs(in) && toolFor(w)).map(w -> w.result().copy()).orElse(ItemStack.EMPTY)
                        : ItemStack.EMPTY;
            if (!hasHammer())
                return ItemStack.EMPTY;
            var all = cuts(level);
            return cutPicked() >= 0 && cutPicked() < all.size() ? all.get(cutPicked()) : ItemStack.EMPTY;
        }
        if (!hasHammer())
            return ItemStack.EMPTY;
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        if (materials.isEmpty() || shapes(level).isEmpty())
            return ItemStack.EMPTY;
        return switch (c) {
            case STOCK -> option(level).filter(o -> !worked(o)).filter(o -> PartBenchShaping.check(station, o, stock(), extras(level), materials, level, aimScale(o))
                    .map(s -> PartBenchShaping.strongEnough(station, o, s, strikes())).orElse(true)).map(o -> remembered(PartBenchShaping.make(station, o, stock(), extras(level), materials, level, aimScale(o), built(level, o, 1f, 0)), o)).orElse(ItemStack.EMPTY);
            default -> ItemStack.EMPTY;
        };
    }

    private int modeOf(Level level) {
        return switch (centre(level)) {
            case PART -> MODE_ASSEMBLE;
            case TOOL -> MODE_PREPARE;
            case TEMPLATE -> MODE_SMITH;
            case REPAIR -> MODE_REPAIR;
            default -> MODE_PART;
        };
    }

    /** Recompute the mode and the output and tell the player's client, as a crafting grid does. */
    private void refresh(boolean send) {
        seen = contentsHash(range(0, table.getContainerSize()));
        Level level = player.level();
        net.minecraft.world.item.Item now = centreStack().getItem();
        if (now != centreWas) {
            centreWas = now;
            pick.set(-1);
            forging = -1;
        }
        if (!ItemStack.isSameItemSameComponents(centreStack(), renameFor)) {
            renameFor = centreStack().copy();
            rename = null;
        }
        mode.set(modeOf(level));
        servable.set(servableNow(level) ? 1 : 0);
        ItemStack out = preview(level);
        output.setItem(0, out);
        if (send && player instanceof ServerPlayer server) {
            setRemoteSlot(OUT, out);
            server.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), OUT, out));
        }
    }

    /** The output was taken: spend what made it, and a point of the hammer. */
    private void taken() {
        taken(ItemStack.EMPTY);
    }

    /** {@code out} is what the player took (empty when the output was not handed over as a stack); a smithing recipe's reaction may change it. */
    private void taken(ItemStack out) {
        if (player.level().isClientSide || !(player instanceof ServerPlayer server))
            return;
        Level level = server.level();
        if (mode.get() == MODE_REPAIR) {
            AnvilRepair.Made made = repaired(level);
            table.setItem(PartBenchBlockEntity.TOOL, ItemStack.EMPTY);
            table.removeItem(PartBenchBlockEntity.STOCK, made.used());
            // A tome returns more rites than the one output slot holds: the rest go to the player.
            made.extra().forEach(r -> server.getInventory().placeItemBackInInventory(r.copy()));
            rename = null;
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1f);
            wearHammer();
            refresh(true);
            return;
        }
        if (smithing()) {
            // Apotheosis' smithing recipes (withdrawal, malice, supremacy) do their work in a reaction their own menu mixin calls; ours is the one place it can run.
            var input = smithInput();
            level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, input, level).ifPresent(r ->
                    io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicCarry.craft(r.value(), input.template(), input.base(), input.addition(), player, out));
            table.removeItem(PartBenchBlockEntity.TOOL, 1);
            table.removeItem(PartBenchBlockEntity.STOCK, 1);
            table.removeItem(PartBenchBlockEntity.STOCK + 1, 1);
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1f, 1f);
            refresh(true);
            return;
        }
        if (cutting()) {
            ItemStack in = centreStack().copy();
            Optional<WoodCuts.Cut> saw = sawing(level) ? woodCut(level) : Optional.empty();
            if (saw.isPresent() && !toolFor(saw.get()))
                return;
            // A saw's kerf: read before the tool takes its wear, given back below with the spare planks.
            int shavings = saw.isPresent() && PartBenchBlockEntity.isSaw(hammer()) ? WoodCuts.kerfShavings(hammer(), in, saw.get().inputs(in), level) : 0;
            // A recipe data stick in the off hand records any cut the Power Cutter can play back: a knife's strip of leather is the one it cannot.
            if (saw.isEmpty() || !saw.get().knife()) {
                List<ItemStack> made = cuts(level);
                ItemStack result = saw.map(c -> c.result()).orElse(cutPicked() >= 0 && cutPicked() < made.size() ? made.get(cutPicked()) : ItemStack.EMPTY);
                io.github.soundgoodizerfan.feedback.item.DataStickItem.record(player, level, station.getSerializedName(), in, result);
            }
            // The stonecutter's saw is worn by the stock, so it is read before the stock goes.
            if (station == Station.STONECUTTING && saw.isEmpty())
                wearHammer();
            table.removeItem(PartBenchBlockEntity.TOOL, saw.map(c -> c.inputs(in)).orElse(1));
            if (saw.isPresent()) {
                // The last log's spare planks come back to the player, and the axe takes its point of wear.
                int left = saw.get().leftover(in);
                if (left > 0)
                    WoodCuts.planksOf(level, in).ifPresent(p -> player.getInventory().placeItemBackInInventory(new ItemStack(p, left)));
                if (shavings > 0)
                    WoodCuts.shavingOf(in).ifPresent(s -> player.getInventory().placeItemBackInInventory(new ItemStack(s, shavings)));
                wearHammer();
            }
            level.playSound(null, pos, saw.isPresent() ? SoundEvents.WOOD_BREAK : SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.8f, 1f);
            refresh(true);
            return;
        }
        switch (mode.get()) {
            case MODE_PART -> {
                Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
                Optional<PartBenchShaping.Option> option = option(level);
                Optional<PartBenchShaping.Stock> stock = option.flatMap(o -> PartBenchShaping.check(station, o, stock(), extras(level), materials, level, aimScale(o)));
                if (stock.isPresent() && (!option.get().forged() || station.instant()) &&BuiltInRegistries.ITEM.get(option.get().item()) instanceof ModularPartItem)
                    spend(PartBenchBlockEntity.TOOL, stock.get(), server);
                else if (option.isPresent())
                    // A food reshaped: the whole pile goes into the new shape.
                    table.setItem(PartBenchBlockEntity.TOOL, ItemStack.EMPTY);
            }
            default -> { }
        }
        wearHammer();
        refresh(true);
    }

    private void clear(int from, int n) {
        for (int i = 0; i < n; i++)
            table.setItem(from + i, ItemStack.EMPTY);
    }

    /** One point off the hammer: the hand tool's accepted wear. */
    private void wearHammer() {
        wearHammer(1);
    }

    private void wearHammer(int points) {
        if (!station.usesTool())
            return;
        if (station == Station.STONECUTTING)
            points *= sawWear(hammer(), stuff(player.level()));
        hammer().hurtAndBreak(points, player, EquipmentSlot.MAINHAND);
        ModularStacks.wetUse(hammer(), player);
        table.setChanged();
    }

    /**
     * What an act costs the saw, in points: the stock's hardness over the saw's edge, rounded, at least one. Stock the edge
     * outclasses wears it by the usual point; stock harder than it chews it up, so a diamond-tipped saw outlasts a plain one on rock.
     * The stock is the centre's material, or a cut's input (a vanilla block) when it has one.
     */
    public static int sawWear(ItemStack saw, Optional<Material.Located> what) {
        ModularFigures f = ModularStacks.figures(saw);
        if (f == null || what.isEmpty() || f.get(ModularFigures.Fig.HARDNESS) <= 0)
            return 1;
        float ratio = what.get().material().hardness().value() / f.get(ModularFigures.Fig.HARDNESS);
        return Math.max(1, Math.min(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SAW_MAX_WEAR, Math.round(ratio)));
    }

    // --- plating --------------------------------------------------------------------------------------

    /** Whether {@code stack} put with {@code cur} is still on the way to some tool of this bench. */
    private boolean attaches(ItemStack stack, List<ItemStack> cur, Map<ResourceLocation, Material> materials,
                                    Map<ResourceLocation, GearType> types) {
        List<ItemStack> all = new ArrayList<>(cur);
        all.add(stack);
        return !ModularAssembly.candidates(all, materials, GearData.on(player.level()), types).isEmpty();
    }

    private int firstFree() {
        List<ItemStack> asm = assembly();
        for (int i = 0; i < asm.size(); i++)
            if (asm.get(i).isEmpty())
                return i;
        return -1;
    }

    /** Make the dish the centre and its fitted foods are, if they make one; costs the knife its point. False when they do not. */
    private boolean form(ServerPlayer server) {
        Level level = server.level();
        List<ItemStack> list = parts();
        Optional<ModularAssembly.Match> match = inferPlate(level);
        if (match.isEmpty())
            return false;
        // The last pass lends a socket one container of a pile and keeps the rest: what the match did not spend goes back to the player, and
        // the dish is refused up front if that has nowhere to go. parts() is the centre first, then the non-empty plated foods in order.
        // Plated foods are one item each, so only the centre's pile can have some left.
        int[] spent = match.get().spent();
        int used = spent.length > 0 ? spent[0] : list.get(0).getCount();
        // A pile of plain stock (flatbread) fills the container socket with the count the socket takes; the match counts the whole stack as spent
        // for stock, so what the container's fill did not take is read from the dish itself.
        GearBuild made = DishBake.buildOf(match.get().tool());
        GearType dishType = made == null ? null : GearData.on(level).dishes().get(made.type());
        GearBuild.Fill box = dishType == null ? null : made.fill(dishType.primary());
        if (box != null && box.count() >= 1 && box.count() < used && !(list.get(0).getItem() instanceof ModularPartItem) && !io.github.soundgoodizerfan.feedback.modular.type.ModularNest.holdable(list.get(0)))
            used = box.count();
        int left = list.get(0).getCount() - used;
        ItemStack owed = left > 0 ? list.get(0).copyWithCount(left) : ItemStack.EMPTY;
        if (!owed.isEmpty() && !counter.canGiveBack(server, owed)) {
            tell(server, "no_room.serve");
            return false;
        }
        clear(PartBenchBlockEntity.ASSEMBLY, ModularAssembly.DISH_SLOTS);
        table.setItem(PartBenchBlockEntity.TOOL, match.get().tool());
        if (made != null)
            noteServed(made);
        if (!owed.isEmpty())
            counter.giveBack(server, owed, false);
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: serve: centre pile {}, spent {}, given back {}", list.get(0).getCount(),
                used, left);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4f, 1.4f);
        wearHammer();
        served.set(served.get() + 1);
        return true;
    }

    /** The axes of the part in the centre that a file can work (empty unless the centre is a part to file). */
    public List<Map.Entry<String, GearAxis>> fileAxes(Level level) {
        return Filing.axes(centreStack(), GearData.on(level));
    }

    /** One stroke of a file from the player's inventory on axis {@code index} of the part in the centre; the swarf goes to the player. */
    private void file(ServerPlayer server, int index) {
        Level level = server.level();
        if (centre(level) != Centre.FILE)
            return;
        ItemStack file = ItemStack.EMPTY;
        List<ItemStack> held = new ArrayList<>(server.getInventory().items);
        held.addAll(server.getInventory().offhand);
        for (ItemStack s : held)
            if (!s.isEmpty() && io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.can(s, io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.FILE)
                    && !ModularStacks.broken(s)) {
                file = s;
                break;
            }
        if (file.isEmpty()) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(server, Component.translatable("gui.feedback.bench.file.no_file"));
            return;
        }
        Filing.Stroke stroke = Filing.stroke(centreStack(), index, GearData.on(level), ClientMaterials.on(level), file);
        if (!stroke.ok()) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(server, Component.translatable("gui.feedback.bench.file." + stroke.refusal()));
            return;
        }
        table.setItem(PartBenchBlockEntity.TOOL, stroke.part());
        if (!stroke.swarf().isEmpty())
            server.getInventory().placeItemBackInInventory(stroke.swarf());
        if (stroke.wear())
            io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.wear(file, 1);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.35f, 1.6f);
        table.setChanged();
    }

    // --- buttons --------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer server)) {
            return false;
        }
        Level level = server.level();
        if (tabs.click(id)) {
            // A new tab starts clean: no shape chosen, and the addition slot of the Trim tab goes back to the player.
            pick.set(-1);
            forging = -1;
            rename = null;
            if (!trim())
                server.getInventory().placeItemBackInInventory(table.removeItemNoUpdate(PartBenchBlockEntity.STOCK + 1));
            table.setChanged();
        } else if (id >= BTN_LAY) {
            // Above the open-ended tests below, which would swallow it. Nothing here changes unless the move is carried out whole.
            if (!dish || !counterButton(server, id))
                return false;
        } else if (id >= BTN_FILE) {
            file(server, id - BTN_FILE);
        } else if (id >= BTN_AXIS) {
            aimClick(level, id);
        } else if (id >= BTN_CUT) {
            if (cuts(level).size() > id - BTN_CUT)
                pick.set(id);
            forging = -1;
        } else if (id >= BTN_PICK) {
            List<PartBenchShaping.Option> all = PartBenchShaping.options(shapes(level));
            int n = id - BTN_PICK;
            if (n < 0 || n >= all.size() || !unlocked(level).contains(PartBenchShaping.key(all.get(n))))
                return false;
            pick.set(n);
            forging = -1;
        } else if (id >= BTN_TYPE) {
            if (!dish || !pickableTypes(level).contains(id - BTN_TYPE))
                return false;
            dishType.set(id - BTN_TYPE);
        } else if (id == BTN_WRITE_CARD && dish) {
            writeCard(server);
        } else if (id == BTN_MACHINE && !dish) {
            machineForge(server);
        } else if (id == BTN_DESELECT) {
            pick.set(-1);
            forging = -1;
        } else if (id == BTN_BREAK) {
            breakDown(server);
        } else if (id == BTN_MAKE) {
            ItemStack made = output.getItem(0).copy();
            if (made.isEmpty())
                return false;
            taken(made);
            server.getInventory().placeItemBackInInventory(made);
        } else
            return false;
        syncAim(level);
        refresh(true);
        return true;
    }

    // --- the Prepare tab (Prep Table), from the screens -----------------------------------------

    /** The food or the finished dish in the work slot (the tool slot at the Prep Table). */
    public ItemStack work() {
        return table.getItem(PartBenchBlockEntity.TOOL);
    }

    /** The seasoning in the seasoning slot (the plan slot at the Prep Table). */
    public ItemStack season() {
        return table.getItem(PartBenchBlockEntity.PLAN);
    }

    /** Whether {@code stack} is a finished dish: a dish-family item with a design. */
    public static boolean isDish(ItemStack stack) {
        return DishBake.buildOf(stack) != null;
    }

    /** Whether {@code stack} is a seasoning (poured or sprinkled, not cut), by its material's trait. */
    public static boolean isSeasoning(Level level, ItemStack stack) {
        return Material.find(ClientMaterials.on(level), io.github.soundgoodizerfan.feedback.process.FoodCut.whole(stack)).filter(l -> l.material().traits().contains(Material.Trait.SEASONING)).isPresent();
    }

    /** Whether the dish already has its one finish. */
    public static boolean finished(Level level, ItemStack dish) {
        GearBuild d = DishBake.buildOf(dish);
        GearType type = d == null ? null : GearData.on(level).dishes().get(d.type());
        String after = type == null ? null : DishBake.finish(type);
        return after != null && d.fill(after) != null;
    }

    /**
     * Whether the cut (kind 0: a food that is not a seasoning, and a knife), the Finish (kind 1: a finished dish with no
     * finish yet, and a seasoning beside it) or the Knead (kind 2: a kneadable dough) can be played now: the cut and the knead on a board cell, the finish on the centre slot.
     */
    public boolean preparable(Level level, int kind) {
        return preparable(level, kind, PrepCounter.CENTRE);
    }

    /** As {@link #preparable(Level, int)}, on board cell {@code piece} (or {@link PrepCounter#CENTRE}). */
    public boolean preparable(Level level, int kind, int piece) {
        return dish && counter.preparable(level, kind, piece);
    }

    /**
     * The player opened a game on the centre slot ({@code piece} {@link PrepCounter#CENTRE}) or a board cell, or let go of one
     * ({@link PrepCounter#CANCEL}): see {@link PrepCounter#begin}.
     */
    public void beginPrepare(ServerPlayer server, int kind, int piece) {
        if (dish)
            counter.begin(server, kind, piece);
    }

    /** The cut's mark positions, the pour's held ticks or the knead's press samples: see {@link PrepCounter#finish}. */
    public void finishPrepare(ServerPlayer server, int kind, List<Integer> marks, int heldTicks) {
        if (dish)
            counter.finish(server, kind, marks, heldTicks);
    }

    // --- the counter's board, from the screen -------------------------------------------------------

    /** The stack on board cell {@code cell} (0 .. {@link PrepTableBlockEntity#BOARD_SLOTS}), empty for none. */
    public ItemStack piece(int cell) {
        return dish && PrepCounter.isCell(cell) ? counter.cell(cell) : ItemStack.EMPTY;
    }

    /** Whether serving makes a dish now: a container in the centre and plated foods that fill its sockets (synced; for the screen's plaque). */
    public boolean canServe() {
        return servable.get() != 0;
    }

    /** How many dishes this table made while this menu was open (synced): the screen plays its reveal when it goes up. */
    public int served() {
        return served.get();
    }

    /**
     * The counter's buttons. Every argument comes from the client, so each is range-checked here before it is used, and a move either
     * happens whole or not at all (true) -- see {@link PrepCounter} for why nothing can be lost or doubled.
     */
    private boolean counterButton(ServerPlayer server, int id) {
        int group = (id - BTN_LAY) / BTN_SPAN, arg = (id - BTN_LAY) % BTN_SPAN;
        Level level = server.level();
        switch (group) {
            case 0, 1 -> {
                int s = arg / 8, cell = arg % 8;
                if (s < inv() || s >= slots.size() || cell != PrepCounter.ANYWHERE && !PrepCounter.isCell(cell))
                    return false;
                ItemStack held = slots.get(s).getItem();
                ItemStack sample = held.copyWithCount(1);
                boolean laid = counter.lay(server, slots.get(s), cell, group == 0 ? Integer.MAX_VALUE : 1);
                if (laid)
                    note(PrepRecipe.LAY, sample, 0, "");
                if (!laid && cell == PrepCounter.ANYWHERE && PrepCounter.laysDown(level, held) && counter.boardRoom(held) <= 0)
                    tell(server, "no_room.board");
                return laid;
            }
            case 2 -> {
                return counter.returnCell(server, arg);
            }
            case 3 -> {
                return plate(server, arg % 8, arg / 8);
            }
            case 4 -> {
                // Serving makes the dish the plated foods are: the knife's point, the plaque's moment.
                if (centre(level) != Centre.PART || !hasHammer())
                    return false;
                return form(server);
            }
            case 5 -> {
                return takeBack(server, arg);
            }
            case 6 -> {
                return shapeHere(server, arg);
            }
            case 7 -> {
                int s = arg / 16;
                if (s < inv() || s >= slots.size() || !slots.get(s).mayPickup(server))
                    return false;
                Slot src = slots.get(s);
                boolean done = toZone(server, src.getItem(), arg / 8 % 2 == 1, arg % 8);
                if (done) {
                    if (src.getItem().isEmpty())
                        src.setByPlayer(ItemStack.EMPTY);
                    else
                        src.setChanged();
                }
                return done;
            }
            case 8 -> {
                int cell = arg % 8;
                if (cell != PrepCounter.ANYWHERE && !PrepCounter.isCell(cell))
                    return false;
                ItemStack carried = getCarried();
                ItemStack sample = carried.copyWithCount(1);
                int moved = counter.layIn(carried, cell, arg / 8 == 1 ? 1 : Integer.MAX_VALUE);
                if (moved <= 0)
                    return false;
                note(PrepRecipe.LAY, sample, 0, "");
                carried.shrink(moved);
                if (carried.isEmpty())
                    setCarried(ItemStack.EMPTY);
                return true;
            }
            case 9 -> {
                ItemStack carried = getCarried();
                boolean done = toZone(server, carried, arg % 2 == 1, arg / 2);
                if (done && carried.isEmpty())
                    setCarried(ItemStack.EMPTY);
                return done;
            }
            case 10 -> {
                return counter.moveCell(arg / 8, arg % 8);
            }
            case 11 -> {
                // A piece from the board seats as the container: the centre is empty and the piece is a container or stock a shape can be made of.
                if (!PrepCounter.isCell(arg) || counter.locked(arg) || centre(level) != Centre.EMPTY)
                    return false;
                ItemStack in = counter.cell(arg);
                if (!toZone(server, in, false, 0))
                    return false;
                table.setItem(PrepTableBlockEntity.BOARD + arg, in.isEmpty() ? ItemStack.EMPTY : in);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * A stack dragged onto the container zone, from the inventory or the cursor ({@code from} is the live stack and is shrunk by what goes). With the
     * centre empty it takes the stack (one item when {@code one}) if that is a container or stock a shape can be made of; with a container in the
     * centre, one item of a food that fits is plated straight from it. Refused whole otherwise.
     */
    private boolean toZone(ServerPlayer server, ItemStack from, boolean one, int zone) {
        Level level = server.level();
        if (from.isEmpty() || trim() || blueprintTab())
            return false;
        Centre c = centre(level);
        if (c == Centre.EMPTY) {
            if (!canSeat(level, from))
                return false;
            int n = one ? 1 : Math.min(from.getCount(), from.getMaxStackSize());
            table.setItem(PartBenchBlockEntity.TOOL, from.copyWithCount(n));
            note(PrepRecipe.SEAT, from, 0, "");
            from.shrink(n);
            return true;
        }
        int target = c == Centre.PART ? plateTarget(level, zone, from.copyWithCount(1)) : -1;
        if (c != Centre.PART || !hasHammer() || !PrepCounter.laysDown(level, from) || target < 0
                || !attaches(from.copyWithCount(1), parts(), ClientMaterials.on(level), assemblyTypes(level)))
            return false;
        ItemStack plated = from.split(1);
        table.setItem(asmIndex(target), plated);
        note(PrepRecipe.PLATE, plated, target, "");
        return true;
    }

    /** Whether {@code stack} may start the container: a container part or a wrapper food, or stock a shape of the table can be made of. */
    public boolean canSeat(Level level, ItemStack stack) {
        if (stack.isEmpty())
            return false;
        if (stack.getItem() instanceof ModularPartItem && stack.has(FModular.FILL.get()))
            return true;
        Optional<Material.Located> what = Material.find(ClientMaterials.on(level), stack);
        if (what.isEmpty() || DishBake.buildOf(stack) != null)
            return false;
        if (what.get().material().traits().contains(Material.Trait.WRAPPER))
            return true;
        java.util.Set<String> unlocked = unlocked(level);
        for (PartBenchShaping.Option o : PartBenchShaping.options(shapes(level)))
            if (!o.forged() && PartBenchShaping.takes(station, o, what.get()) && unlocked.contains(PartBenchShaping.key(o)))
                return true;
        return false;
    }

    /** One item of board cell {@code cell} onto the plate: fitted like {@link #fit}, but the dish is not made until serving. */
    private boolean plate(ServerPlayer server, int cell, int zone) {
        Level level = server.level();
        if (!PrepCounter.isCell(cell) || counter.locked(cell) || centre(level) != Centre.PART || !hasHammer())
            return false;
        ItemStack in = counter.cell(cell);
        int free = in.isEmpty() ? -1 : plateTarget(level, zone, in.copyWithCount(1));
        if (in.isEmpty() || free < 0 || !attaches(in.copyWithCount(1), parts(), ClientMaterials.on(level), assemblyTypes(level)))
            return false;
        ItemStack one = in.split(1);
        table.setItem(PrepTableBlockEntity.BOARD + cell, in.isEmpty() ? ItemStack.EMPTY : in);
        table.setItem(asmIndex(free), one);
        note(PrepRecipe.PLATE, one, free, "");
        return true;
    }

    /** Say why a counter move did not happen, in the counter's status line ({@code gui.feedback.prep_counter.<key>}). */
    private static void tell(ServerPlayer server, String key) {
        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("gui.feedback.prep_counter." + key), 60);
    }

    /** A plated food back: onto the board (a matching cell, then an empty one), else into the inventory, else it stays on the plate. */
    private boolean takeBack(ServerPlayer server, int k) {
        Level level = server.level();
        if (k < 0 || k >= ModularAssembly.DISH_SLOTS)
            return false;
        ItemStack back = table.getItem(asmIndex(k));
        if (back.isEmpty())
            return false;
        if (!counter.giveBack(server, back, true)) {
            tell(server, "no_room.take_back");
            return false;
        }
        table.setItem(asmIndex(k), ItemStack.EMPTY);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1.2f);
        return true;
    }

    /**
     * Make shape {@code n} of the stock in the centre and leave it in the centre, where the container goes: the stock is spent as the output slot
     * would spend it, and what is left of it goes back to the player (inventory first, the board for a food). Refused up front when that leftover
     * would have nowhere to go, so the stock is never dropped on the floor.
     */
    private boolean shapeHere(ServerPlayer server, int n) {
        Level level = server.level();
        List<PartBenchShaping.Option> all = PartBenchShaping.options(shapes(level));
        if (centre(level) != Centre.STOCK || n < 0 || n >= all.size() || !hasHammer() || !unlocked(level).contains(PartBenchShaping.key(all.get(n)))) {
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: shape {} refused: centre {}, hammer {}", n, centre(level), hasHammer());
            return false;
        }
        pick.set(n);
        forging = -1;
        syncAim(level);
        refresh(false);
        ItemStack made = output.getItem(0).copy();
        ItemStack stock = centreStack();
        int spent = Math.max(1, foodSpend());
        // The shape spends at least one item of the pile, so what comes back is at most the rest of it.
        ItemStack most = stock.copyWithCount(Math.max(0, stock.getCount() - spent));
        if (made.isEmpty() || !counter.canGiveBack(server, most)) {
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: shape {} refused: made {}, room for the rest {}", n, made, made.isEmpty() ? "-" : counter.canGiveBack(server, most));
            pick.set(-1);
            forging = -1;
            refresh(false);
            if (!made.isEmpty())
                tell(server, "no_room.shape");
            return false;
        }
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: shape {} made {} (knead kept: {}, spent {})", n, made,
                made.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.FOOD_KNEAD.get()), spent);
        ItemStack left = stock.copy();
        // taken() spends the pile the shape was made from; what the shape did not need is given back below.
        taken(made);
        table.removeItemNoUpdate(PartBenchBlockEntity.TOOL);
        left.shrink(spent);
        table.setItem(PartBenchBlockEntity.TOOL, made);
        if (!left.isEmpty())
            counter.giveBack(server, left, false);
        note(PrepRecipe.SHAPE, made, 0, PartBenchShaping.key(all.get(n)));
        pick.set(-1);
        forging = -1;
        return true;
    }

    /** "Sliced, even": a cut in words. Shared with the food's tooltip. */
    public static net.minecraft.network.chat.MutableComponent cutName(FoodCut cut) {
        return cut.grade() < 0 ? Component.translatable("prep.feedback.cut.level." + cut.level())
                : Component.translatable("prep.feedback.cut", Component.translatable("prep.feedback.cut.level." + cut.level()),
                Component.translatable("prep.feedback.cut.grade." + cut.grade()));
    }

    /** The word for a finish of {@code mode} ({@link PrepWork#mode}) and strength: a pour, a dusting or a laying. */
    public static net.minecraft.network.chat.MutableComponent finishName(int mode, float strength) {
        return Component.translatable("prep.feedback." + (mode == PrepWork.SHAKE ? "shake" : mode == PrepWork.PLACE ? "place" : "pour") + "." + PrepWork.pourClass(strength));
    }

    // --- forging, from the screen --------------------------------------------------------------

    /**
     * The player began playing shape {@code index}'s pattern. The server notes when and how hot the
     * stock is, so it can judge the blows against the same heat clock the screen played and refuse a
     * result sent faster than the pattern runs. Refused unless the stock, the hammer and the shape
     * are all as {@link #finishForge} will need them.
     */
    public void beginForge(ServerPlayer server, int index) {
        Level level = server.level();
        Optional<PartBenchShaping.Stock> stock = forgeable(level, index);
        if (stock.isEmpty())
            return;
        Material material = stock.get().what().material();
        if (!ForgeRhythm.workable(material, stock.get().coldest(), hold())) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unworkable"), 60);
            return;
        }
        if (!ForgeRhythm.movable(optionAt(level, index).rhythm(), strikes(), material)) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unmovable"), 60);
            return;
        }
        forging = index;
        ForgeRhythm.begin(server.getUUID(), new ForgeRhythm.Session(optionAt(level, index).variant().name(), level.getGameTime(), stock.get().coldest()));
    }

    /**
     * The blows struck, in ticks from the start. The server judges them against the pattern and the
     * stock's heat, makes the part with the flaws the playing earned and hands it over. A client that
     * sends a result faster than the pattern runs is refused; one that sends perfect hits is not
     * caught -- the part is its own player's to spoil, and nothing is lost to anyone else.
     */
    public void finishForge(ServerPlayer server, int index, List<ForgeRhythm.Hit> hits) {
        ForgeRhythm.Session session = ForgeRhythm.end(server.getUUID());
        int begun = forging;
        forging = -1;
        Level level = server.level();
        Optional<PartBenchShaping.Stock> stock = forgeable(level, index);
        if (session == null || begun != index || stock.isEmpty())
            return;
        PartBenchShaping.Option option = optionAt(level, index);
        Material material = stock.get().what().material();
        int step = ForgeRhythm.step(material);
        if (level.getGameTime() - session.started() < ForgeRhythm.end(option.rhythm(), step) - 10)
            return;
        int[] live = ForgeRhythm.live(material, session.temperature(), hold());
        net.minecraft.util.RandomSource noise = ForgeRhythm.noiseFor(hits);
        ForgeRhythm.Result result = ForgeRhythm.judge(option.rhythm(), step, hits, live, noise);
        ForgeRhythm.Work work = ForgeRhythm.work(option.rhythm(), strikes(), material, hits, live, noise,
                new ForgeRhythm.Tempo(0, false), step);
        complete(server, option, stock.get(), result, work, 1 + work.wasted());
    }

    /**
     * A Mechanical Hammer beside the table plays the shape's pattern itself: every note struck on its
     * tick, at the one force its throw and gearing give, so what it makes is consistent and never perfect (the
     * noise floor is drawn from the game time as well as the blows, so no two runs are the same part).
     * It cannot reheat the part, so a pattern that outlasts the heat leaves dead notes like any other, and
     * a blow it cannot land wears the head ({@link MechanicalHammerBlockEntity#absorb}), not the hand
     * hammer. The part is the hammer's until the pattern's last note has landed (its notes times the stock's
     * step) and is handed over then; it needs no hand hammer in the table's slot, only a driven head.
     */
    private void machineForge(ServerPlayer server) {
        Level level = server.level();
        int index = pick.get();
        MechanicalHammerBlockEntity machine = machineBeside();
        Optional<PartBenchShaping.Stock> stock = forgeable(level, index);
        if (machine == null || machine.busy() || stock.isEmpty())
            return;
        PartBenchShaping.Option option = optionAt(level, index);
        Material material = stock.get().what().material();
        String rhythm = option.rhythm();
        ForgeRhythm.Strikes strikes = strikes();
        if (!ForgeRhythm.workable(material, stock.get().coldest(), hold())) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unworkable"), 60);
            return;
        }
        if (!ForgeRhythm.movable(rhythm, strikes, material)) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unmovable"), 60);
            return;
        }
        // The head strikes the cam's notes, whatever shape was asked for: no cam, nothing to play; the wrong cam, the wrong notes.
        String pattern = io.github.soundgoodizerfan.feedback.item.HammerCamItem.pattern(machine.getCam());
        String played = pattern.isEmpty() ? "" : camRhythm(level, pattern);
        if (played.isEmpty()) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("message.feedback.hammer.no_cam"), 60);
            return;
        }
        int step = ForgeRhythm.step(material);
        List<ForgeRhythm.Hit> hits = new java.util.ArrayList<>();
        for (int i = 0; i < played.length(); i++)
            if (ForgeRhythm.note(played.charAt(i)))
                hits.add(new ForgeRhythm.Hit(ForgeRhythm.noteTick(i, step), played.charAt(i) == 'h'));
        int[] live = ForgeRhythm.live(material, stock.get().coldest(), hold());
        net.minecraft.util.RandomSource noise = net.minecraft.util.RandomSource.create(level.getGameTime() ^ hits.hashCode());
        ForgeRhythm.Result result = ForgeRhythm.judge(rhythm, step, hits, live, noise);
        ForgeRhythm.Work work = ForgeRhythm.work(rhythm, strikes, material, hits, live, noise);
        machine.absorb(work.absorbed());
        // The pattern takes as long as its notes do: the part is the hammer's until the last one has landed.
        int last = 0;
        for (ForgeRhythm.Hit h : hits)
            last = Math.max(last, h.tick());
        complete(server, option, stock.get(), result, work, 0, machine, last + ForgeRhythm.LEAD_OUT_TICKS);
    }

    /** The notes of the forged shape named {@code pattern}, or empty if no loaded shape has that name. */
    private String camRhythm(Level level, String pattern) {
        for (PartBenchShaping.Option o : PartBenchShaping.options(shapes(level)))
            if (o.forged() && o.variant().name().equals(pattern))
                return o.rhythm();
        return "";
    }

    /** Make the part the playing earned and hand it over; {@code hammerPoints} come off the hand hammer. */
    private void complete(ServerPlayer server, PartBenchShaping.Option option, PartBenchShaping.Stock stock,
                          ForgeRhythm.Result result, ForgeRhythm.Work work, int hammerPoints) {
        complete(server, option, stock, result, work, hammerPoints, null, 0);
    }

    /** As above; with a {@code machine} the part is the hammer's for {@code ticks} (its pattern) and is handed over then. */
    private void complete(ServerPlayer server, PartBenchShaping.Option option, PartBenchShaping.Stock stock,
                          ForgeRhythm.Result result, ForgeRhythm.Work work, int hammerPoints, MechanicalHammerBlockEntity machine, int ticks) {
        Level level = server.level();
        Optional<ItemStack> part = PartBenchShaping.part(option, stock, result.flaw(), work.ratio(), built(level, option, work.ratio(), result.flaw()), level)
                .map(s -> remembered(s, option));
        if (part.isEmpty())
            return;
        spend(PartBenchBlockEntity.TOOL, stock, server);
        ItemStack made = PartBenchShaping.finished(option, stock, part.get(), ClientMaterials.on(level), level);
        if (machine != null) {
            machine.queue(made, server.getUUID(), result.flaw(), work.wasted(), ticks);
            refresh(true);
            return;
        }
        server.getInventory().placeItemBackInInventory(made);
        if (hammerPoints > 0)
            wearHammer(hammerPoints);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.2f);
        Component said = Component.translatable("forge.feedback.result." + result.flaw(), made.getHoverName());
        if (work.wasted() > 0)
            said = said.copy().append(" ").append(Component.translatable("forge.feedback.wasted", work.wasted()));
        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, said, 80);
        refresh(true);
    }

    // --- work sessions, from the screen --------------------------------------------------------

    /** A work session begun: what is worked, when, how hot the stock was, and the set-up picks. */
    private record Work(boolean stock, int index, long started, float temperature, int orient, int clamp, int seed, WorkKind kind) { }

    /** What a bench's session is: none, a hot piece pulled and struck (smithing table, anvil), a swung axe (woodworking), or a piece drawn through a saw (woodworking with a saw, the stonecutter). */
    public enum WorkKind { NONE, HEAT, SWING, DRAG }

    /** The kind of session this bench plays with the tool now in its slot. */
    public WorkKind workKind() {
        if (station.smiths())
            return WorkKind.HEAT;
        if (station == Station.STONECUTTING)
            return PartBenchBlockEntity.isSaw(hammer()) ? WorkKind.DRAG : WorkKind.NONE;
        if (station == Station.WOODWORKING)
            return axe(hammer()) ? WorkKind.SWING : PartBenchBlockEntity.isSaw(hammer()) ? WorkKind.DRAG : WorkKind.NONE;
        return WorkKind.NONE;
    }

    private static final java.util.Map<java.util.UUID, Work> WORKS = new java.util.concurrent.ConcurrentHashMap<>();

    /** What a session works, as the screen and the server both find it. */
    private record Job(Material material, int blows, PartBenchShaping.Option option, PartBenchShaping.Stock stock, Deformation entry, Operation operation) { }

    /**
     * A hash of what the table holds that does not change when only an item's heat does: a Hearth beside the Anvil rewrites the heat stamp of
     * the stock every tick, and the bench must not recompute its output, resend its slots and rebuild its fan each time. Order of components
     * does not matter. Heat is read live wherever it counts, from the stamp.
     */
    public static int contentsHash(List<ItemStack> stacks) {
        int hash = 1;
        for (ItemStack s : stacks) {
            int e = 0;
            if (!s.isEmpty()) {
                e = s.getItem().hashCode() * 31 + s.getCount();
                for (var entry : s.getComponentsPatch().entrySet()) {
                    var type = entry.getKey();
                    if (type == FDataComponents.TEMPERATURE.get() || type == FDataComponents.HEATED_AT.get())
                        continue;
                    e += type.hashCode() * 31 + entry.getValue().hashCode();
                }
            }
            hash = hash * 31 + e;
        }
        return hash;
    }

    /** Set by the client screen while a work scene plays: the tool, die and stock slots are hidden then (nothing server side reads it). */
    private boolean scene;

    public void setScene(boolean on) {
        scene = on;
    }

    /**
     * What {@code operation} turns {@code stack} into. The deformation table is datapack data: the server reads it, and a client reads the copy
     * the server sent ({@link io.github.soundgoodizerfan.feedback.process.ClientDeformations}), never the table itself, which a client that
     * joined a server has not compiled.
     */
    public static Optional<Deformation> blowEntry(Level level, ItemStack stack, Operation operation) {
        return blowEntry(level, stack, operation, "");
    }

    /** As {@link #blowEntry(Level, ItemStack, Operation)}, through the die family seated ({@code ""} for none): the step that names it, else the plain route. */
    public static Optional<Deformation> blowEntry(Level level, ItemStack stack, Operation operation, String die) {
        if (!level.isClientSide)
            return DeformationTable.get().find(stack, operation, die);
        Deformation plain = null;
        for (Deformation d : io.github.soundgoodizerfan.feedback.process.ClientDeformations.get()) {
            if (d.operation() != operation || !d.input().test(stack))
                continue;
            if (d.die().equals(die))
                return Optional.of(d);
            if (plain == null && d.die().isEmpty())
                plain = d;
        }
        return Optional.ofNullable(plain);
    }

    /** What the stock in the centre becomes under the die's operation and family: the fan's 'hammer out' node reads this. */
    public Optional<Deformation> workEntry(Level level) {
        return blowEntry(level, centreStack(), workOperation(level), dieFamily(level));
    }

    /** The die family of the die in the slot, or empty with none. */
    private String dieFamily(Level level) {
        return io.github.soundgoodizerfan.feedback.process.Dies.family(dieStack(), level);
    }

    /** Why the stock in the centre cannot be worked now, as the last part of a lang key under {@code work.feedback.refusal.}, or empty when it can. */
    public String workRefusal(Level level) {
        if (workKind() != WorkKind.HEAT)
            return "no_bench";
        if (!hasHammer())
            return "no_tool";
        if (stuff(level).isEmpty())
            return "no_stock";
        Optional<Deformation> entry = workEntry(level);
        if (entry.isEmpty())
            return "no_form";
        Material material = stuff(level).get().material();
        if (!dieHolds(level, material))
            return "die";
        if (Deformation.landed(strikes().heavy(), material.hardness()) <= 0)
            return "weak";
        WorkSession.Setup setup = new WorkSession.Setup(material, strikes(), 0f, hold(), WorkSession.wobble(0), 1f);
        return WorkSession.stockBlows(setup, entry.get()) > WorkSession.MAX_BLOWS ? "long" : "";
    }

    /** The die in the die slot. */
    public ItemStack dieStack() {
        return station.smiths() ? table.getItem(PartBenchBlockEntity.DIE) : ItemStack.EMPTY;
    }

    /** What a die in the slot is the die of: its form's {@code die} operation, or none for an item that is no die. */
    private static Optional<Operation> dieOf(ItemStack stack, Map<ResourceLocation, Material> materials) {
        return Material.find(materials, stack.getItem()).flatMap(l -> io.github.soundgoodizerfan.feedback.registry.FormItems.dieOf(l.form()));
    }

    /** Whether {@code stack} may sit in the die slot. */
    public boolean isDie(ItemStack stack) {
        return io.github.soundgoodizerfan.feedback.process.Dies.is(stack, player.level());
    }

    /** The operation a "hammer out" does here: the die's, or a blow on the bare anvil face. */
    public Operation workOperation(Level level) {
        ItemStack die = dieStack();
        return die.isEmpty() ? Operation.BLOW : dieOf(die, ClientMaterials.on(level)).orElse(Operation.BLOW);
    }

    /** Whether the die can work {@code material}: it is not worn out and is at least as hard (the bare face works anything). */
    private boolean dieHolds(Level level, Material material) {
        ItemStack die = dieStack();
        if (die.isEmpty())
            return true;
        if (ModularStacks.broken(die))
            return false;
        return Material.find(ClientMaterials.on(level), die.getItem()).map(l -> l.material().hardness().value() >= material.hardness().value()).orElse(false);
    }

    /** Whether the shape is worked in a session here: a metal bench, a shape with axes to measure, a laid one. */
    public boolean worked(PartBenchShaping.Option option) {
        return workKind() != WorkKind.NONE && !option.forged() && !PartBenchShaping.aimable(option).isEmpty();
    }

    /** The work of shape {@code index} (or the centre stack turned by a blow, when {@code stockForm}), if the bench, hammer and stock are as it needs. */
    private Optional<Job> job(Level level, boolean stockForm, int index) {
        WorkKind kind = workKind();
        if (kind == WorkKind.NONE || mode.get() != MODE_PART || !hasHammer())
            return Optional.empty();
        if (stockForm) {
            if (kind != WorkKind.HEAT)
                return Optional.empty();
            Optional<Material.Located> stuff = stuff(level);
            Operation op = workOperation(level);
            Optional<Deformation> entry = blowEntry(level, centreStack(), op, dieFamily(level));
            if (stuff.isEmpty() || entry.isEmpty() || !entry.get().byproduct().isEmpty())
                return Optional.empty();
            Material material = stuff.get().material();
            if (!dieHolds(level, material))
                return Optional.empty();
            WorkSession.Setup setup = new WorkSession.Setup(material, strikes(), 0f, hold(), WorkSession.wobble(0), 1f);
            if (Deformation.landed(strikes().heavy(), material.hardness()) <= 0)
                return Optional.empty();
            int blows = WorkSession.stockBlows(setup, entry.get());
            return blows > WorkSession.MAX_BLOWS ? Optional.empty() : Optional.of(new Job(material, blows, null, null, entry.get(), op));
        }
        List<PartBenchShaping.Option> options = PartBenchShaping.options(shapes(level));
        if (index < 0 || index >= options.size() || !worked(options.get(index))
                || !(BuiltInRegistries.ITEM.get(options.get(index).item()) instanceof ModularPartItem))
            return Optional.empty();
        PartBenchShaping.Option o = options.get(index);
        return PartBenchShaping.check(station, o, stock(), index == picked() ? extras(level) : List.of(), ClientMaterials.on(level), level,
                        index == picked() ? aimScale(o) : 1f)
                .filter(s -> kind != WorkKind.HEAT || PartBenchShaping.strongEnough(station, o, s, strikes()))
                .map(s -> new Job(s.what().material(), kind == WorkKind.HEAT ? WorkSession.partBlows(o.cells()) : kind == WorkKind.SWING ? CutGames.swings(o.cells()) : 1,
                        o, s, null, Operation.BLOW));
    }

    /** The blows a session of shape {@code index} asks for, or 0 when none can start: the screen's count of how many to play. */
    public int workBlows(Level level, boolean stockForm, int index) {
        return job(level, stockForm, index).map(Job::blows).orElse(0);
    }

    /**
     * The player began a session. The server notes when, how hot the stock is and the set-up, so the finish is replayed against the same heat
     * clock and one sent faster than it could be played is refused.
     */
    public void beginWork(ServerPlayer server, boolean stockForm, int index, int orient, int clamp, int seed) {
        Level level = server.level();
        WORKS.remove(server.getUUID());
        Optional<Job> job = job(level, stockForm, index);
        if (job.isEmpty()) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
            return;
        }
        WorkKind kind = workKind();
        float temperature = kind != WorkKind.HEAT ? 0f
                : stockForm ? io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.get(centreStack(), level).value() : job.get().stock().coldest();
        if (kind == WorkKind.HEAT && !ForgeRhythm.workable(job.get().material(), temperature, hold())) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unworkable"), 60);
            return;
        }
        WORKS.put(server.getUUID(), new Work(stockForm, index, level.getGameTime(), temperature, Math.max(0, orient), clamp == 1 ? 1 : 0, seed, kind));
    }

    /**
     * What the player did, replayed. A session sent before its last blow could have been struck is refused; Auto ({@code auto} items asked, at
     * least 1) grades {@link WorkSession#AUTO_GRADE} and takes as long as its animation, and works as many of the stack as the heat lasts.
     */
    public void finishWork(ServerPlayer server, int pull, List<WorkSession.Blow> blows, List<Integer> aims, int auto) {
        Work begun = WORKS.remove(server.getUUID());
        Level level = server.level();
        if (begun == null)
            return;
        Optional<Job> job = job(level, begun.stock(), begun.index());
        if (job.isEmpty() || workKind() != begun.kind()) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
            return;
        }
        // Only a drag's samples carry a progress over a hundred; every other charge is at most full.
        if (begun.kind() != WorkKind.DRAG)
            blows = blows.stream().map(b -> new WorkSession.Blow(b.tick(), Math.min(WorkSession.FULL, b.charge()))).toList();
        Material material = job.get().material();
        long elapsed = level.getGameTime() - begun.started();
        boolean autoPlay = auto > 0;
        boolean heat = begun.kind() == WorkKind.HEAT;
        WorkSession.Setup setup = heat ? new WorkSession.Setup(material, strikes(), begun.temperature(), hold(), WorkSession.wobble(begun.clamp()), WorkSession.cooling(begun.clamp())) : null;
        int need = job.get().blows();
        float grade;
        int wu = 0, wasted = 0, items = 1;
        if (autoPlay) {
            items = Math.max(1, Math.min(64, auto));
            if (elapsed < WorkSession.autoTicks(items) - 10) {
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
                return;
            }
            int[] live = heat ? ForgeRhythm.live(material, begun.temperature(), hold()) : new int[] {0, Integer.MAX_VALUE};
            if (live[1] != Integer.MAX_VALUE)
                items = Math.min(items, (int) (live[1] / WorkSession.cooling(begun.clamp())) / WorkSession.AUTO_TICKS_PER_ITEM + 1);
            grade = WorkSession.AUTO_GRADE;
        } else if (begun.kind() == WorkKind.SWING) {
            if (blows.size() < need || aims.size() < need || blows.get(need - 1).tick() > elapsed + 10) {
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
                return;
            }
            grade = CutGames.swing(begun.seed(), material, need, aims.subList(0, need), blows.subList(0, need).stream().map(WorkSession.Blow::charge).toList());
        } else if (begun.kind() == WorkKind.DRAG) {
            int n = aims.size();
            if (n < 3 || n * CutGames.DRAG_SAMPLE_TICKS > elapsed + 10) {
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
                return;
            }
            grade = CutGames.drag(material, begun.seed(), job.get().option() == null ? 1 : job.get().option().cells(), aims.subList(0, n));
        } else {
            if (blows.size() < need) {
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
                return;
            }
            blows = blows.subList(0, need);
            int last = blows.get(blows.size() - 1).tick() + Math.max(0, pull);
            if (last > elapsed + 10) {
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.refused"), 60);
                return;
            }
            WorkSession.Result r = WorkSession.replay(setup, pull, blows);
            grade = r.grade();
            wu = r.wu();
            wasted = r.wasted();
        }
        int made = begun.stock() ? finishStock(server, job.get(), setup, begun, autoPlay, items, wu, autoPlay ? items * WorkSession.AUTO_TICKS_PER_ITEM : (int) elapsed) : finishParts(server, job.get(), begun, grade, items);
        if (made <= 0) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("work.feedback.nothing"), 60);
            return;
        }
        wearHammer(1 + wasted + made / 4);
        if (begun.stock() && !dieStack().isEmpty())
            io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.wear(dieStack(), 1);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.2f);
        Component said = Component.translatable(autoPlay ? "work.feedback.auto" : "work.feedback.grade." + Math.min(3, (int) ((1f - grade) * 4f)), made);
        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, said, 80);
        refresh(true);
    }

    /** Make up to {@code items} parts of the session's shape from the stock; returns how many. */
    private int finishParts(ServerPlayer server, Job job, Work begun, float grade, int items) {
        Level level = server.level();
        int made = 0;
        PartBenchShaping.Option option = job.option();
        Optional<Job> now = Optional.of(job);
        while (made < items && now.isPresent()) {
            PartBenchShaping.Stock stock = now.get().stock();
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(level.getGameTime() * 31L + player.getUUID().hashCode() + made);
            Map<String, Float> axes = PartBenchShaping.asBuilt(option, aimed(option), WorkSession.spread(grade), begun.orient() - 1, random);
            Optional<ItemStack> part = PartBenchShaping.part(option, stock, 0, 1f, axes, level).map(s -> remembered(s, option));
            if (part.isEmpty())
                break;
            spend(PartBenchBlockEntity.TOOL, stock, server);
            server.getInventory().placeItemBackInInventory(PartBenchShaping.finished(option, stock, part.get(), ClientMaterials.on(level), level));
            made++;
            now = job(level, false, begun.index());
        }
        return made;
    }

    /**
     * Turn up to {@code items} of the centre stack through the blow's deformation. A played session puts in the Wu that landed (surplus runs on
     * into the next form, short leaves the piece part-worked); Auto overshoots by {@link ModularTuning#AUTO_OVERSHOOT} of the work, a sloppy job.
     */
    private int finishStock(ServerPlayer server, Job job, WorkSession.Setup setup, Work begun, boolean autoPlay, int items, int wu, int endTick) {
        Level level = server.level();
        ItemStack centre = centreStack();
        int made = 0;
        while (made < items && !centre.isEmpty()) {
            Optional<Deformation> entry = DeformationTable.get().find(centre, job.operation(), dieFamily(level));
            if (entry.isEmpty())
                break;
            int put = autoPlay ? Math.round(entry.get().work() * (1f + ModularTuning.AUTO_OVERSHOOT)) : wu;
            ItemStack piece = centre.copyWithCount(1);
            io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.set(piece, new io.github.soundgoodizerfan.feedback.core.unit.Tu(begun.temperature()), level);
            Deforming.Blow blow = Deforming.apply(piece, new io.github.soundgoodizerfan.feedback.core.unit.St(put * setup.material().hardness().value()), level, job.operation(), dieFamily(level));
            if (!blow.landed())
                break;
            ItemStack out = blow.result();
            io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.set(out, new io.github.soundgoodizerfan.feedback.core.unit.Tu(
                    WorkSession.temperatureAt(setup, endTick)), level);
            centre.shrink(1);
            server.getInventory().placeItemBackInInventory(out);
            if (!blow.byproduct().isEmpty())
                server.getInventory().placeItemBackInInventory(blow.byproduct().copy());
            made++;
        }
        table.setChanged();
        return made;
    }

    // --- shingling, from the screen ------------------------------------------------------------

    /** A shingling in play: when it began, how hot the bloom was, and what it began as, so the finish names the same piece. */
    private record Shingle(long started, float temperature, long seed, int slag, int hash) { }

    private static final java.util.Map<java.util.UUID, Shingle> SHINGLES = new java.util.concurrent.ConcurrentHashMap<>();

    /** The layout of a bloom's slag: from its grade and the tick it came out of the fire, which both sides can read. */
    public static long shingleSeed(ItemStack bloom) {
        return 7919L * io.github.soundgoodizerfan.feedback.item.BloomItem.slag(bloom)
                + 31L * bloom.getOrDefault(FDataComponents.HEATED_AT.get(), 0L);
    }

    /** The material figures and hammer a shingling of {@code bloom} is played with, as the screen and the server both build them. */
    public Optional<Shingling.Setup> shingleSetup(Level level, ItemStack bloom) {
        var materials = ClientMaterials.on(level);
        var located = Material.find(materials, bloom.getItem());
        var slag = materials.get(io.github.soundgoodizerfan.feedback.Feedback.id("bloomery_slag"));
        if (located.isEmpty() || slag == null)
            return Optional.empty();
        return Optional.of(Shingling.Setup.of(shingleSeed(bloom), io.github.soundgoodizerfan.feedback.item.BloomItem.slag(bloom),
                ItemHeat.get(bloom, level).value(), hold(), located.get().material(), slag, strikes()));
    }

    /** Whether a bloom sits in the centre, a hammer is in, and the bloom is hot enough to work. */
    private Optional<Shingling.Setup> shingleable(Level level) {
        if (centre(level) != Centre.BLOOM || !hasHammer())
            return Optional.empty();
        ItemStack bloom = centreStack();
        return shingleSetup(level, bloom).filter(s -> s.temperature() >= s.minWork() || s.hold() >= s.minWork());
    }

    public void beginShingle(ServerPlayer server) {
        Level level = server.level();
        Optional<Shingling.Setup> setup = shingleable(level);
        if (setup.isEmpty()) {
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server, Component.translatable("forge.feedback.unworkable"), 60);
            return;
        }
        ItemStack bloom = centreStack();
        SHINGLES.put(server.getUUID(), new Shingle(level.getGameTime(), setup.get().temperature(), setup.get().seed(),
                setup.get().slag(), contentsHash(List.of(bloom))));
    }

    /**
     * The inputs of the shingling, replayed on the same piece the server noted. A result sent before the last blow could have been struck is
     * refused. A finished piece is wrought iron (an ingot, a ninth lost to each split) with the slag it let out; an unfinished one goes back
     * as a bloom carrying the slag it still holds, to be heated and worked again.
     */
    public void finishShingle(ServerPlayer server, List<Shingling.Event> events) {
        Shingle begun = SHINGLES.remove(server.getUUID());
        Level level = server.level();
        Optional<Shingling.Setup> setup = shingleable(level);
        if (begun == null || setup.isEmpty() || contentsHash(List.of(centreStack())) != begun.hash())
            return;
        long elapsed = level.getGameTime() - begun.started();
        if (!events.isEmpty() && events.get(events.size() - 1).tick() > elapsed + 10)
            return;
        Shingling.Setup played = new Shingling.Setup(begun.seed(), begun.slag(), begun.temperature(), setup.get().hold(), setup.get().slagMelt(),
                setup.get().slagViscosity(), setup.get().minWork(), setup.get().density(), setup.get().hardness(), setup.get().light(), setup.get().heavy());
        Shingling.Result result = Shingling.replay(played, events);
        int end = events.isEmpty() ? 0 : events.get(events.size() - 1).tick();
        var heat = new io.github.soundgoodizerfan.feedback.core.unit.Tu(new Shingling(played).temperature(end));
        var materials = ClientMaterials.on(level);
        var iron = materials.get(io.github.soundgoodizerfan.feedback.Feedback.id("wrought_iron"));
        ItemStack bloom = centreStack();
        List<ItemStack> given = new java.util.ArrayList<>();
        ItemStack main;
        int scale = io.github.soundgoodizerfan.feedback.item.BloomItem.scale(bloom);
        // A hearth that holds the piece over scaling heat for long enough burns it away.
        Shingling clock = new Shingling(played);
        int hotTicks = 0;
        for (int t = 0; t <= end; t++)
            if (clock.temperature(t) > ModularTuning.SHINGLE_SCALE_TU)
                hotTicks++;
        boolean burnt = hotTicks >= ModularTuning.SHINGLE_BURN_TICKS || scale >= ModularTuning.SHINGLE_SCALE_LIMIT;
        if (burnt) {
            main = new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.BURNT_IRON.get());
        } else if (result.done() && iron != null) {
            int mb = Math.max(0, Shingling.metalMb(result) - 16 * scale);
            var ingot = iron.item(io.github.soundgoodizerfan.feedback.Feedback.id("wrought_iron"), "ingot");
            var nugget = iron.item(io.github.soundgoodizerfan.feedback.Feedback.id("wrought_iron"), "nugget");
            main = mb >= 144 && ingot.isPresent() ? new ItemStack(ingot.get()) : ItemStack.EMPTY;
            if (nugget.isPresent() && mb % 144 > 0)
                given.add(new ItemStack(nugget.get(), (mb % 144) / 16));
        } else {
            // Working it again costs iron: each reheat scales a nugget's worth off (the scale is burnt iron).
            main = io.github.soundgoodizerfan.feedback.item.BloomItem.of(bloom.getItem(), Shingling.slagLeft(result), scale + 1);
            given.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.BURNT_IRON.get()));
        }
        for (ItemStack s : given)
            ItemHeat.set(s, heat, level);
        if (!main.isEmpty())
            ItemHeat.set(main, heat, level);
        int slag = Shingling.slagDropped(result);
        if (slag > 0)
            given.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.BLOOMERY_SLAG.get(), slag));
        bloom.shrink(1);
        if (bloom.isEmpty())
            table.setItem(PartBenchBlockEntity.TOOL, main);
        else if (!main.isEmpty())
            given.add(main);
        for (ItemStack s : given)
            server.getInventory().placeItemBackInInventory(s);
        wearHammer(1 + events.size() / 8);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.2f);
        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(server,
                Component.translatable(result.done() ? "forge.feedback.shingle.done" : "forge.feedback.shingle.left"), 80);
        refresh(true);
    }

    /** A Mechanical Hammer touching the table that is being driven and has a head seated, if there is one. */
    private MechanicalHammerBlockEntity machineBeside() {
        Level level = player.level();
        for (Direction d : Direction.values())
            if (level.getBlockEntity(pos.relative(d)) instanceof MechanicalHammerBlockEntity m && m.isRunning() && !m.getHead().isEmpty())
                return m;
        return null;
    }

    /** Whether a driven Mechanical Hammer stands beside the table, and so plays the pattern. */
    public boolean machine() {
        return machineBeside() != null;
    }

    /** The blows whoever plays the pattern lands: the driven hammer's one force (throw times gearing, to its ceiling), else the player's two. */
    public ForgeRhythm.Strikes strikes() {
        MechanicalHammerBlockEntity m = machineBeside();
        CrankLinkageBlockEntity link = m == null ? null : CrankLinkageBlockEntity.driving(player.level(), m.getBlockPos());
        if (link == null)
            return ForgeRhythm.Strikes.hand(player, hammer());
        St st = new St(Math.min(m.getStrength(link.getThrow()).value() * link.getGearAdvantage(), m.getMaxStrength().value()));
        return new ForgeRhythm.Strikes(st, st);
    }

    private PartBenchShaping.Option optionAt(Level level, int index) {
        return PartBenchShaping.options(shapes(level)).get(index);
    }

    /** The stock, if shape {@code index} is a forged one and there is a hammer and exactly its stock. */
    private Optional<PartBenchShaping.Stock> forgeable(Level level, int index) {
        List<PartBenchShaping.Option> options = PartBenchShaping.options(shapes(level));
        if (mode.get() != MODE_PART || !(hasHammer() || machineBeside() != null) || index < 0 || index >= options.size() || !options.get(index).forged())
            return Optional.empty();
        return PartBenchShaping.check(station, options.get(index), stock(), index == picked() ? extras(level) : List.of(), ClientMaterials.on(level), level, index == picked() ? aimScale(options.get(index)) : 1f);
    }

    /**
     * Another player at the same table changes a slot through their own menu, so this one is never
     * told: each tick, if the contents are not what the output was made from, make it again.
     */
    @Override
    public void broadcastChanges() {
        if (!player.level().isClientSide) {
            holdTu.set(station != Station.ANVIL ? 0 : Math.round(io.github.soundgoodizerfan.feedback.machine.hearth.HearthBlockEntity.holdBeside(player.level(), pos)));
            int now = contentsHash(range(0, table.getContainerSize()));
            if (now != seen) {
                seen = now;
                refresh(true);
            }
        }
        super.broadcastChanges();
    }

    @Override
    public void slotsChanged(Container container) {
        // Slots tell the table's own wrapper; nothing else here makes the output.
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (dish)
            clearContainer(player, paper);
        SHINGLES.remove(player.getUUID());
        WORKS.remove(player.getUUID());
        ForgeRhythm.end(player.getUUID());
    }

    @Override
    public boolean stillValid(Player player) {
        if (station != Station.TOOL)
            return player.level().getBlockState(pos).getBlock() instanceof StationBlock b && b.station == station
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, FModular.PREP_TABLE.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != output && super.canTakeItemForPickAll(stack, slot);
    }

    /** Stock of one item at slightly different heats is blended to one heat when it meets in the stock slot, so it stacks. */
    @Override
    public void clicked(int slotId, int button, net.minecraft.world.inventory.ClickType type, Player player) {
        if (slotId >= STOCK && slotId < STOCK + PartBenchBlockEntity.STOCK_SLOTS)
            ItemHeat.blend(getCarried(), slots.get(slotId).getItem(), player.level());
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack held = slot.getItem();
        if (index >= inv())
            ItemHeat.blend(held, table.getItem(PartBenchBlockEntity.STOCK), player.level());
        ItemStack moved = held.copy();
        if (index == OUT) {
            if (!moveItemStackTo(held, inv(), slots.size(), true))
                return ItemStack.EMPTY;
            slot.onQuickCraft(held, moved);
        } else if (index < inv()) {
            if (!moveItemStackTo(held, inv(), slots.size(), false))
                return ItemStack.EMPTY;
        } else if (workTool(held)) {
            if (!moveItemStackTo(held, HAMMER, HAMMER + 1, false))
                return ItemStack.EMPTY;
        } else {
            // From the inventory: a tool to the hammer slot, a seasoning to the seasoning slot, else the centre, then the stock slot.
            if (blueprintTab() && held.is(io.github.soundgoodizerfan.feedback.registry.FTags.BLUEPRINT_PAPER))
                return moveItemStackTo(held, EXTRA, EXTRA + 1, false) ? moved : ItemStack.EMPTY;
            if (dish && held.has(FDataComponents.DISH_CARD.get()))
                return moveItemStackTo(held, EXTRA + 1, EXTRA + 2, false) ? moved : ItemStack.EMPTY;
            if (dish && !trim() && !blueprintTab() && PrepCounter.laysDown(player.level(), held)) {
                // A food goes to the board, never to the centre. The counter decides what fits (the server only: the client waits for the sync).
                ItemStack sample = held.copyWithCount(1);
                boolean laid = player instanceof ServerPlayer server && counter.lay(server, slot, PrepCounter.ANYWHERE, Integer.MAX_VALUE);
                if (laid)
                    note(PrepRecipe.LAY, sample, 0, "");
                return laid ? moved : ItemStack.EMPTY;
            }
            boolean plan = dish && isSeasoning(player.level(), held);
            if (trim() || repairTab() ? !moveItemStackTo(held, EXTRA, EXTRA + (repairTab() ? 2 : 3), false)
                    : !(plan && moveItemStackTo(held, PLAN, PLAN + 1, false))
                    && !moveItemStackTo(held, TOOL, TOOL + 1, false) && !(!dish && moveItemStackTo(held, STOCK, STOCK + (station.smiths() ? 2 : 1), false)))
                return ItemStack.EMPTY;
        }
        if (held.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        if (held.getCount() == moved.getCount())
            return ItemStack.EMPTY;
        slot.onTake(player, held);
        if (index == OUT)
            player.drop(held, false);
        return moved;
    }

    /**
     * Write a recipe card from the dish in the centre: needs paper in the Blueprint tab's slot and a knife in the hammer's slot, and costs the knife a
     * point. The card is not copyable: another card is written from a dish. The server reads everything; the client sends only the button.
     */
    private void writeCard(ServerPlayer server) {
        if (!blueprintTab() || !paper.getItem(0).is(io.github.soundgoodizerfan.feedback.registry.FTags.BLUEPRINT_PAPER) || paper.getItem(0).has(FDataComponents.DISH_CARD.get()))
            return;
        if (!hasHammer()) {
            BlueprintTableMenu.send(server, Component.translatable("message.feedback.prep_table.card_no_knife"));
            return;
        }
        var card = io.github.soundgoodizerfan.feedback.modular.prep.DishCard.from(centreStack(), server.level(), centreStack().getHoverName().getString());
        if (card == null) {
            BlueprintTableMenu.send(server, Component.translatable("message.feedback.prep_table.card_no_dish"));
            return;
        }
        ItemStack made = new ItemStack(FModular.DISH_CARD.get());
        made.set(FDataComponents.DISH_CARD.get(), card);
        paper.setItem(0, made);
        hammer().hurtAndBreak(1, server, EquipmentSlot.MAINHAND);
        BlueprintTableMenu.send(server, Component.translatable("message.feedback.prep_table.card_written"));
        broadcastChanges();
    }

    /** The material a stack is made of, as a path: a part's own material, else the food's; empty when it has none. */
    private String materialOf(ItemStack stack) {
        var fill = stack.get(FModular.FILL.get());
        if (fill != null && fill.material() != null)
            return fill.material().toString();
        return Material.find(ClientMaterials.on(player.level()), io.github.soundgoodizerfan.feedback.process.FoodCut.whole(stack)).map(l -> l.id().toString()).orElse("");
    }

    /**
     * Write a step of what is being done on the counter on the paper in the Recipe tab's slot (server only). Only unwritten paper records: a
     * blueprint, a card or an empty slot does not, and a recording that was closed by serving takes no more.
     */
    private void note(int kind, ItemStack of, int arg, String what) {
        if (!dish || player.level().isClientSide)
            return;
        ItemStack sheet = paper.getItem(0);
        if (sheet.isEmpty() || !sheet.is(net.minecraft.world.item.Items.PAPER))
            return;
        PrepRecipe was = sheet.getOrDefault(FDataComponents.PREP_RECIPE.get(), PrepRecipe.EMPTY);
        PrepRecipe now = was.with(kind, of.isEmpty() ? "" : materialOf(of), arg, what, player.level().getGameTime());
        if (now != was) {
            sheet.set(FDataComponents.PREP_RECIPE.get(), now);
            paper.setChanged();
        }
    }

    /** The dish was served: the recording ends with a serve step and keeps the dish as built, its foods' places the only state left. */
    private void noteServed(GearBuild made) {
        ItemStack sheet = paper.getItem(0);
        if (!dish || player.level().isClientSide || sheet.isEmpty() || !sheet.is(net.minecraft.world.item.Items.PAPER))
            return;
        PrepRecipe was = sheet.getOrDefault(FDataComponents.PREP_RECIPE.get(), PrepRecipe.EMPTY);
        if (was.done())
            return;
        PrepRecipe now = was.with(PrepRecipe.SERVE, "", 0, made.type().toString(), player.level().getGameTime());
        Map<String, List<GearBuild.Fill>> sockets = new java.util.LinkedHashMap<>();
        made.sockets().forEach((socket, fills) -> sockets.put(socket, fills.stream().map(f -> {
            float zone = f.state(DishZones.ZONE, -1f);
            return f.withState(zone >= 0f ? Map.of(DishZones.ZONE, zone) : Map.<String, Float>of());
        }).toList()));
        sheet.set(FDataComponents.PREP_RECIPE.get(), now.served(new GearBuild(made.type(), sockets, made.edge(), made.colour(), false)));
        paper.setChanged();
    }

    /**
     * The Recipe tab's Write: the recorded steps, reordered, trimmed and re-materialled as {@code edits} say, written as a blueprint (the plain
     * dish they derive) that keeps the steps. Everything is checked here: the tab is open, the paper holds a recording that ended in a serve, the
     * edits are only a reordering, trimming and re-materialling of it, and the derived dish bakes.
     */
    public void writeRecipe(List<PrepRecipe.Edit> edits, String title, Player who) {
        if (!blueprintTab() || !dish)
            return;
        ItemStack sheet = paper.getItem(0);
        PrepRecipe rec = sheet.get(FDataComponents.PREP_RECIPE.get());
        if (!sheet.is(net.minecraft.world.item.Items.PAPER) || rec == null || !rec.done() || rec.design().isEmpty()) {
            BlueprintTableMenu.send(who, Component.translatable("message.feedback.prep_table.recipe_unserved"));
            return;
        }
        List<PrepRecipe.Step> kept = rec.apply(edits, ClientMaterials.on(who.level()));
        GearType type = kept == null ? null : GearData.on(who.level()).dishes().get(rec.design().get().type());
        Optional<GearBuild> design = type == null ? Optional.empty() : rec.derive(kept, type, ClientMaterials.on(who.level()));
        if (design.isEmpty()) {
            BlueprintTableMenu.send(who, Component.translatable("message.feedback.prep_table.recipe_cannot"));
            return;
        }
        if (BlueprintTableMenu.write(paper, design.get(), List.of(), title, who)) {
            paper.getItem(0).set(FDataComponents.PREP_RECIPE.get(), rec.written(kept));
            paper.setChanged();
            broadcastChanges();
        }
    }

    /** The Blueprint tab's paper, or a blueprint printed onto it. */
    public ItemStack paper() {
        return paper.getItem(0);
    }

    /** The heat a Hearth beside this table holds the stock at: read from the world on the server, from the synced slot on the client. */
    public float hold() {
        return holdTu.get();
    }

    /** The coldest piece of stock in the cells, as this side sees it: what the screen glows by. */
    public float heat(Level level) {
        float coldest = Float.MAX_VALUE;
        for (ItemStack s : stock())
            if (!s.isEmpty())
                coldest = Math.min(coldest, ItemHeat.get(s, level).value());
        return coldest == Float.MAX_VALUE ? 0 : coldest;
    }
}
