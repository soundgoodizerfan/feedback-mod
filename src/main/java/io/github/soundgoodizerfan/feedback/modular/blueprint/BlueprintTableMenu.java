// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FTags;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;

/**
 * The Blueprint Table's paper slot, one sample slot per role row and the hotbar. A sample is an
 * item that names its role's material, as at the Gun Stand; it is a pattern to read, not a cost.
 * Printing bakes the drawn design (and any pinned drafts of the same type, kept on the paper as variants) on the server's
 * own tables and turns the paper into a {@link ModularBlueprintItem}; a blueprint put in is opened
 * by the screen to draw on again.
 */
public class BlueprintTableMenu extends AbstractContainerMenu {

    public static final int PAPER_X = 430, PAPER_Y = 294, HOTBAR_X = 8, HOTBAR_Y = 294, W = 496, H = 338;
    /** The title field's place on the panel (the screen builds it). */
    public static final int TITLE_X = 8, TITLE_Y = 317, TITLE_W = 480;
    /** Sample slots: one, for the part selected on the sheet. */
    public static final int ROLE_SLOTS = 1;
    /** Most pinned drafts a printed blueprint keeps beside its own design. */
    public static final int MAX_VARIANTS = 3;
    /** Button: send the samples back to the player, as the screen's page of rows has changed. */
    public static final int BTN_CLEAR = 1;
    /** Button: copy the blueprint in the source slot onto the blank paper. */
    public static final int BTN_COPY = 2;
    /** The folded-out dock of the main inventory: three rows ending just above the hotbar. */
    public static final int DOCK_Y = HOTBAR_Y - 58;
    public static final int SOURCE_X = 350, SOURCE_Y = 294;
    public static final int SAMPLE_X = 186, SAMPLE_Y = 294, SAMPLE_STEP = 0;
    /** The test round: a cartridge the drawn gun is read against on paper. */
    public static final int ROUND_X = 214, ROUND_Y = 294;

    private final Container paper = new SimpleContainer(1);
    private final Container samples = new SimpleContainer(ROLE_SLOTS);
    /** A blueprint to copy from; kept when copied. */
    private final Container source = new SimpleContainer(1);
    /** A round to test a drawn gun with; kept, never spent. */
    private final Container round = new SimpleContainer(1);
    /** The treatise volumes the player holds here (bits of {@link School#bit}), kept by the server and synced, so the screen can leave out what cannot be drawn. */
    private final net.minecraft.world.inventory.DataSlot schools = net.minecraft.world.inventory.DataSlot.standalone();
    /** The blueprints on shelves touching the table: one may be picked as the copy source and to open on the sheet. */
    private final ShelfBlueprints shelf = new ShelfBlueprints();
    private final Player player;
    /** Which role rows the screen draws a material for; the other sample slots are inactive. Client side only. */
    private List<Boolean> shown = List.of();
    /** Whether the screen has the main inventory dock folded out (client side only). */
    private boolean dockOpen;
    private final ContainerLevelAccess access;

    /** Client-side open. */
    public BlueprintTableMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public BlueprintTableMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(FMenus.BLUEPRINT_TABLE.get(), id);
        this.access = access;
        this.player = inventory.player;
        addDataSlot(schools);
        addSlot(new Slot(paper, 0, PAPER_X, PAPER_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(FTags.BLUEPRINT_PAPER);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < ROLE_SLOTS; row++) {
            int role = row; // not `index`: inside a Slot that names the slot's place in the menu
            addSlot(new Slot(samples, row, SAMPLE_X, SAMPLE_Y + row * SAMPLE_STEP) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isSample(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public boolean isActive() {
                    return role < shown.size() && shown.get(role);
                }
            });
        }
        addSlot(new Slot(source, 0, SOURCE_X, SOURCE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ModularBlueprintItem && ModularStacks.build(stack) != null;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(round, 0, ROUND_X, ROUND_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.has(FWeapons.CARTRIDGE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, HOTBAR_X + column * 18, HOTBAR_Y));
        shelf.register(this::addSlot, this::addDataSlot);
        // The rest of the inventory is a dock above the hotbar that the screen folds out; folded, its slots are inactive.
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, 9 + row * 9 + column, HOTBAR_X + column * 18, DOCK_Y + row * 18) {
                    @Override
                    public boolean isActive() {
                        return dockOpen;
                    }
                });
        if (!player.level().isClientSide)
            shelf.refresh(access);
    }

    /** The shelved blueprints and the pick. */
    public ShelfBlueprints shelf() {
        return shelf;
    }

    /** The schools the player holds a treatise of, as the server last said. */
    public int schools() {
        return schools.get();
    }

    @Override
    public void broadcastChanges() {
        if (player instanceof net.minecraft.server.level.ServerPlayer) {
            schools.set(Treatises.mask(player, access));
            shelf.refresh(access);
        }
        super.broadcastChanges();
    }

    /** Whether {@code stack} is some material in some form, as this side knows the materials. */
    public boolean isSample(ItemStack stack) {
        return !stack.isEmpty() && Material.find(ClientMaterials.on(player.level()), stack).isPresent();
    }

    /** The screen's role rows, each whether it is drawn: the drawn ones have an active sample slot. */
    public void shown(List<Boolean> shown) {
        this.shown = shown;
    }

    /** The screen folds the main inventory dock out or in. */
    public void dock(boolean open) {
        dockOpen = open;
    }

    /** The sample in role row {@code row}. */
    public ItemStack sample(int row) {
        return samples.getItem(row);
    }

    /** The round seated for the test, or empty. */
    public ItemStack round() {
        return round.getItem(0);
    }

    public static void send(Player player, Component text) {
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, text);
    }

    /** The screen's Print: bake {@code design} here, where the tables are trusted, and write it onto the paper. */
    public void print(GearBuild design, List<GearBuild> variants, String title, Player player) {
        if (paper.getItem(0).isEmpty()) {
            send(player, Component.translatable("message.feedback.blueprint_table.no_paper"));
            return;
        }
        // A type of a school is drawn only by someone holding that school's treatise (in the inventory, a binder, or a shelf beside the table).
        GearData data = GearData.known();
        GearType drawn = data.types().get(design.type());
        int held = Treatises.mask(player, access);
        // A type of a school, a part of a school (a gated head, a servo on armour: robotics), is drawn only with that treatise held.
        List<String> gates = new java.util.ArrayList<>();
        if (drawn != null) {
            gates.add(drawn.school());
            for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
                GearType.Socket socket = drawn.sockets().get(e.getKey());
                if (socket != null)
                    gates.add(socket.school());
                for (GearBuild.Fill fill : e.getValue()) {
                    var part = data.parts().get(fill.part());
                    if (part == null)
                        continue;
                    gates.add(part.school());
                    part.variant(fill.variant()).ifPresent(v -> gates.add(v.school()));
                }
            }
        }
        for (String gate : gates) {
            School.Need lacking = School.missing(held, gate);
            if (lacking != null && !io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.allows(player.level(), held, design.type(), gate)) {
                send(player, Component.translatable("message.feedback.blueprint_table.no_treatise", Component.translatable(lacking.school().itemKey(lacking.volume()))));
                return;
            }
        }
        var only = drawn == null ? null : io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.design(player.level(), held, design.type());
        if (only != null && !only.matches(design, data, true)) {
            send(player, Component.translatable("message.feedback.blueprint_table.prototype_design"));
            return;
        }
        if (write(paper, design, variants, title, player))
            broadcastChanges();
    }

    /**
     * Bakes {@code design} on the server's own tables and turns the paper in {@code paper} slot 0 into a blueprint of it (the pinned drafts
     * of the same type ride along). Says why on the player's HUD when it cannot; true when it wrote. The Prep Table's Blueprint tab prints
     * through here too, so the two cannot disagree about what a sheet holds.
     */
    public static boolean write(Container paper, GearBuild design, List<GearBuild> variants, Player player) {
        return write(paper, design, variants, "", player);
    }

    /** As above, titled {@code title}; the credit's name is the printing player's, taken here and never from the client. */
    public static boolean write(Container paper, GearBuild design, List<GearBuild> variants, String title, Player player) {
        // A fine drawing is for a type a cell hosts; the client's word is not taken for it.
        return write0(paper, sane(design), variants.stream().map(BlueprintTableMenu::sane).toList(), title, player);
    }

    private static GearBuild sane(GearBuild d) {
        return d.withFine(d.fine() && io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(d.type()));
    }

    private static boolean write0(Container paper, GearBuild design, List<GearBuild> variants, String title, Player player) {
        if (paper.getItem(0).isEmpty()) {
            send(player, Component.translatable("message.feedback.blueprint_table.no_paper"));
            return false;
        }
        // a dish has no blueprint: its recipe is a card, written at the Prep Table
        var types = GearData.known().types();
        var figures = ToolDesigns.predict(design, types, MaterialTable.get().materials());
        if (figures.isEmpty()) {
            send(player, Component.translatable("message.feedback.blueprint_table.cannot_print"));
            return false;
        }
        ItemStack blueprint = new ItemStack(FModular.BLUEPRINT.get());
        blueprint.set(FModular.BUILD.get(), design);
        blueprint.set(FModular.FIGURES.get(), figures.get());
        blueprint.set(FModular.CREDIT.get(), new BlueprintCredit(BlueprintCredit.clean(title), player.getGameProfile().getName(), java.util.Optional.empty()));
        // Pinned drafts ride on the paper when they are of the same type and make something here too.
        List<GearBuild> kept = variants.stream().limit(MAX_VARIANTS).filter(v -> v.type().equals(design.type())
                && ToolDesigns.predict(v, types, MaterialTable.get().materials()).isPresent()).toList();
        if (!kept.isEmpty())
            blueprint.set(FModular.VARIANTS.get(), kept);
        paper.setItem(0, blueprint);
        send(player, Component.translatable("message.feedback.blueprint_table.printed"));
        return true;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BTN_COPY) {
            // Copying needs no treatise: it is the same drawing, onto blank paper. The original stays.
            ItemStack from = shelf.resolve(source.getItem(0)), onto = paper.getItem(0);
            if (!from.isEmpty() && !onto.isEmpty() && onto.is(net.minecraft.world.item.Items.PAPER)) {
                paper.setItem(0, from.copyWithCount(1));
                broadcastChanges();
                send(player, Component.translatable("message.feedback.blueprint_table.copied"));
            } else
                send(player, Component.translatable("message.feedback.blueprint_table.cannot_copy"));
            return true;
        }
        if (id >= ShelfBlueprints.BTN_PICK && id < ShelfBlueprints.BTN_PICK + ShelfBlueprints.MAX) {
            shelf.choose(id - ShelfBlueprints.BTN_PICK);
            broadcastChanges();
            return true;
        }
        if (id != BTN_CLEAR)
            return false;
        access.execute((level, pos) -> clearContainer(player, samples));
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> {
            clearContainer(player, paper);
            clearContainer(player, samples);
            clearContainer(player, source);
            clearContainer(player, round);
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, FModular.BLUEPRINT_TABLE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack held = slot.getItem();
        ItemStack moved = held.copy();
        int hotbar = 3 + ROLE_SLOTS, main = hotbar + 9 + ShelfBlueprints.MAX;
        if (index >= hotbar + 9 && index < main)
            return ItemStack.EMPTY; // a shelf mirror slot
        if (index < hotbar) {
            if (!moveItemStackTo(held, hotbar, hotbar + 9, true) && !moveItemStackTo(held, main, main + 27, true))
                return ItemStack.EMPTY;
        } else if (held.is(FTags.BLUEPRINT_PAPER)) {
            if (!moveItemStackTo(held, 0, 1, false))
                return ItemStack.EMPTY;
        } else if (held.has(FWeapons.CARTRIDGE.get())) {
            if (!moveItemStackTo(held, 2 + ROLE_SLOTS, 3 + ROLE_SLOTS, false))
                return ItemStack.EMPTY;
        } else if (isSample(held)) {
            if (!moveItemStackTo(held, 1, 1 + Math.max(shown.size(), 1), false))
                return ItemStack.EMPTY;
        } else
            return ItemStack.EMPTY;
        if (held.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        return held.getCount() == moved.getCount() ? ItemStack.EMPTY : moved;
    }
}
