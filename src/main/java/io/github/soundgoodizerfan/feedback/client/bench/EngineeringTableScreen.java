// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringAssembly;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRework;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu;
import io.github.soundgoodizerfan.feedback.client.gui.FolderTabs;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintChecklist;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The Engineering Table: four folder tabs (Crafting, Fit, Repair, Treatise) over one panel. The menu owns the slots and which are live; this
 * draws a socket at each live one, the labels, the Crafting tab's arrow and one-line assembly status, and tooltips on empty tool and fastener
 * slots saying what they take. The Fit, Repair and Treatise tabs show their slots and buttons; the server decides what a button does and the menu's note says what it did.
 */
public class EngineeringTableScreen extends SkinnedScreen<EngineeringTableMenu> {

    private static final GuiSkin SKIN = GuiSkin.CONSOLE;
    /** The status strip under the Crafting tab's bench and the note strip at the foot of the other tabs (relative to the panel). */
    /** The tool drawer under the panel and its arrow tab (relative to the panel). */
    private static final int DRAWER_X = 10, DRAWER_W = 196, TAB_W = 36, TAB_H = 13, TAB_X = (EngineeringTableMenu.W - TAB_W) / 2;
    private static final int STRIP_X = 10, STRIP_W = 196, STRIP_H = 13, STATUS_Y = 73, NOTE_Y = 108, VICE = 40;
    private static final int STATUS_X = STRIP_X + 4, STATUS_W = STRIP_W - 8;
    private int lastTab = -1;
    /** The drawer's travel: 0 shut to 1 open, eased by the skin's own weight and slop ({@link io.github.soundgoodizerfan.feedback.client.gui.Feel#travel}). */
    private float extFrom, extTo, extAt = Float.NEGATIVE_INFINITY;
    private boolean extWant, landed = true;
    private boolean apply$, repair$, learn$;
    private ShelfStrip strip;
    private Button apply, repair, swap, apart, learn;
    /** The blueprint slot's design and its parts not yet in the grid, one per grid slot in order; refreshed every tick. */
    private GearBuild ghostDesign;
    private List<BlueprintChecklist.Row> ghostRows = List.of();

    public EngineeringTableScreen(EngineeringTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SKIN);
        strip = new ShelfStrip(menu.shelf(), 9);
        imageWidth = EngineeringTableMenu.W;
        imageHeight = EngineeringTableMenu.H;
        titleLabelX = 10;
        titleLabelY = 5;
        inventoryLabelX = EngineeringTableMenu.INV_X;
        inventoryLabelY = EngineeringTableMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        folderTabs(List.of(tab("crafting"), tab("fit"), tab("repair"), tab("treatise")), menu::tab,
                i -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, EngineeringTableMenu.BTN_TAB + i));
        apply = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.engineering.apply"),
                b -> press(EngineeringTableMenu.BTN_FIT_APPLY), leftPos + 24, topPos + 88, 52, 16, null));
        repair = action("repair", EngineeringTableMenu.BTN_REPAIR, 38);
        swap = action("swap", EngineeringTableMenu.BTN_SWAP, 58);
        apart = action("apart", EngineeringTableMenu.BTN_APART, 78);
        learn = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.engineering.learn"),
                b -> press(EngineeringTableMenu.BTN_LEARN), leftPos + 44, topPos + 88, 60, 16, null));
    }

    private Button action(String key, int id, int y) {
        return addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.engineering." + key), b -> press(id),
                leftPos + 80, topPos + y, 52, 16));
    }

    /** Asks the server to do a tab's action; it decides and answers through the menu's note. */
    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private static FolderTabs.Def tab(String key) {
        return new FolderTabs.Def(Component.translatable("gui.feedback.engineering.tab." + key));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        driveDrawer();
        // An action's control appears once the bench is loaded for it, with a seat sound: nothing to press until there is something to work.
        int tab = menu.tab();
        boolean fit = tab == EngineeringTableMenu.TAB_FIT && has(EngineeringTableBlockEntity.FIT_ITEM) && any(EngineeringTableBlockEntity.ATTACHMENTS, 16);
        boolean fix = tab == EngineeringTableMenu.TAB_REPAIR && has(EngineeringTableBlockEntity.REPAIR_ITEM);
        boolean write = tab == EngineeringTableMenu.TAB_TREATISE && has(EngineeringTableBlockEntity.SPECIMEN) && has(EngineeringTableBlockEntity.BLANK);
        if (tab == lastTab && settled() && (fit && !apply$ || fix && !repair$ || write && !learn$))
            skin.cue(GuiSkin.Cue.SEAT);
        apply$ = fit;
        repair$ = fix;
        learn$ = write;
        lastTab = tab;
        apply.visible = fit;
        repair.visible = swap.visible = apart.visible = fix;
        learn.visible = write;
        refreshGhosts();
    }

    private boolean has(int container) {
        return menu.getSlot(EngineeringTableMenu.slot(container)).hasItem();
    }

    private boolean any(int first, int n) {
        for (int i = 0; i < n; i++)
            if (has(first + i))
                return true;
        return false;
    }

    private void refreshGhosts() {
        ItemStack sheet = menu.blueprint();
        List<GearBuild> designs = menu.tab() == EngineeringTableMenu.TAB_CRAFT && !sheet.isEmpty() ? ModularBlueprints.designs(sheet) : List.of();
        ghostDesign = designs.isEmpty() ? null : designs.get(0);
        ghostRows = ghostDesign == null ? List.of() : BlueprintChecklist.rows(ghostDesign, grid(), ClientMaterials.get(), GearData.known());
    }

    private List<ItemStack> grid() {
        return java.util.stream.IntStream.range(0, 9).mapToObj(i -> menu.getSlot(EngineeringTableBlockEntity.GRID + 1 + i).getItem()).toList();
    }

    /** The part ghosted in grid slot {@code i} (an empty slot whose part is not already in the grid), or null. */
    private BlueprintChecklist.Row ghost(int i) {
        if (i < 0 || i >= 9 || i >= ghostRows.size() || ghostRows.get(i).held() || menu.getSlot(EngineeringTableBlockEntity.GRID + 1 + i).hasItem())
            return null;
        return ghostRows.get(i);
    }

    /** How many items the part takes: a fine drawing wants a quarter, as the checklist ticks it. */
    private int need(BlueprintChecklist.Row row) {
        int c = row.want().count();
        return ghostDesign.fine() ? Math.max(1, (c + 3) / 4) : c;
    }

    private ItemStack ghostStack(BlueprintChecklist.Row row) {
        var m = ClientMaterials.get().get(row.want().material());
        return m == null ? ItemStack.EMPTY : m.stack(row.want().material(), row.want().form()).orElse(ItemStack.EMPTY).copyWithCount(Math.min(64, need(row)));
    }

    private void drawGhosts(GuiGraphics g) {
        for (int i = 0; i < 9; i++) {
            BlueprintChecklist.Row row = ghost(i);
            ItemStack st = row == null ? ItemStack.EMPTY : ghostStack(row);
            if (st.isEmpty())
                continue;
            Slot s = menu.getSlot(EngineeringTableBlockEntity.GRID + 1 + i);
            int x = leftPos + s.x, y = topPos + s.y;
            g.renderFakeItem(st, x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 190);
            g.fill(x, y, x + 16, y + 16, 0xA0101820);
            g.pose().popPose();
            g.renderItemDecorations(font, st, x, y);
        }
    }

    /** Clicking a ghost moves what it wants from the inventory into its slot, with the ordinary slot clicks. */
    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
        BlueprintChecklist.Row row = slot == null || !menu.getCarried().isEmpty() ? null : ghost(slotId - 1 - EngineeringTableBlockEntity.GRID);
        if (row == null) {
            super.slotClicked(slot, slotId, button, type);
            return;
        }
        int n = need(row);
        int i = slotId - 1 - EngineeringTableBlockEntity.GRID;
        for (int from = 0; from < menu.slots.size(); from++) {
            Slot src = menu.slots.get(from);
            if (src.container != minecraft.player.getInventory() || src.getItem().getCount() < n
                    || !BlueprintChecklist.rows(ghostDesign, List.of(src.getItem().copyWithCount(n)), ClientMaterials.get(), GearData.known()).get(i).held())
                continue;
            var gm = minecraft.gameMode;
            gm.handleInventoryMouseClick(menu.containerId, from, 0, ClickType.PICKUP, minecraft.player);
            for (int k = 0; k < n; k++)
                gm.handleInventoryMouseClick(menu.containerId, slotId, 1, ClickType.PICKUP, minecraft.player);
            if (!menu.getCarried().isEmpty())
                gm.handleInventoryMouseClick(menu.containerId, from, 0, ClickType.PICKUP, minecraft.player);
            return;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        // The drawer first, so the panel covers its seam: hand tools and fixings, a desk's drawer under the bench. Its arrow tab hangs below it.
        boolean open = menu.drawerOpen();
        float ext = ext();
        if (ext > 0.02f) // it slides down out from behind the panel's foot; at 0 its shadow is still under the panel
            skin.panel(g, leftPos + DRAWER_X, topPos + imageHeight - 4 - EngineeringTableMenu.DRAWER_H + Math.round(EngineeringTableMenu.DRAWER_H * ext),
                    DRAWER_W, EngineeringTableMenu.DRAWER_H);
        skin.plaque(g, leftPos + TAB_X, topPos + tabY(), TAB_W, TAB_H);
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        int tab = menu.tab();
        switch (tab) {
            case EngineeringTableMenu.TAB_CRAFT -> {
                vice(g, EngineeringTableMenu.OUT_X - 12, EngineeringTableMenu.OUT_Y - 12);
                vice(g, EngineeringTableMenu.BINDER_X - 12, EngineeringTableMenu.BINDER_Y - 12);
                skin.inset(g, leftPos + STRIP_X, topPos + STATUS_Y, STRIP_W, STRIP_H);
                arrow(g, leftPos + 80, topPos + 39, 20, 1);
            }
            case EngineeringTableMenu.TAB_FIT -> {
                vice(g, EngineeringTableMenu.FIT_ITEM_X - 12, EngineeringTableMenu.FIT_ITEM_Y - 12);
                arrow(g, leftPos + 78, topPos + 58, 26, -1);
            }
            case EngineeringTableMenu.TAB_REPAIR -> vice(g, EngineeringTableMenu.REPAIR_ITEM_X - 12, EngineeringTableMenu.REPAIR_ITEM_Y - 12);
            default -> {
                vice(g, EngineeringTableMenu.SPECIMEN_X - 12, EngineeringTableMenu.TREATISE_Y - 12);
                vice(g, EngineeringTableMenu.BLANK_X - 12, EngineeringTableMenu.TREATISE_Y - 12);
                vice(g, EngineeringTableMenu.BINDER_TREATISE_X - 12, EngineeringTableMenu.TREATISE_Y - 12);
                arrow(g, leftPos + 64, topPos + 64, 14, 1);
            }
        }
        if (tab != EngineeringTableMenu.TAB_CRAFT)
            skin.inset(g, leftPos + STRIP_X, topPos + NOTE_Y, STRIP_W, STRIP_H);
        for (Slot s : menu.slots)
            if (s.index < EngineeringTableMenu.INV && s.isActive())
                skin.slot(g, leftPos + s.x, topPos + s.y);
        inventory(g, EngineeringTableMenu.INV_X, EngineeringTableMenu.INV_Y);
        drawGhosts(g);
        g.drawCenteredString(font, open ? "^" : "v", leftPos + TAB_X + TAB_W / 2, topPos + tabY() + 4, skin.ink());
        if (tab == EngineeringTableMenu.TAB_CRAFT)
            strip.draw(g, skin, leftPos + EngineeringTableMenu.SHELF_X, topPos + EngineeringTableMenu.SHELF_Y, mx, my);
    }

    /** How far out the drawer is now, 0..1 (a little past 1 when the skin gives). */
    private float ext() {
        return Math.max(0f, skin.feel().travel(extFrom, extTo, GuiStyle.time() - extAt));
    }

    /** Follows the synced open flag: a change starts a travel from wherever the drawer is; landing thuds like a heavy tab; slots show only once it has landed open. */
    private void driveDrawer() {
        boolean want = menu.drawerOpen();
        if (want != extWant) {
            extFrom = ext();
            extTo = want ? 1f : 0f;
            extAt = GuiStyle.time();
            extWant = want;
            landed = false;
        }
        boolean done = GuiStyle.time() - extAt >= skin.feel().settleTicks() || io.github.soundgoodizerfan.feedback.client.ClientSettings.reduceMotion();
        if (!landed && done) {
            landed = true;
            if (skin.feel().thunks()) {
                impact(1f);
                skin.thud();
            }
        }
        menu.drawerShown(want && landed);
    }

    /** The arrow tab's top: it hangs from the panel's foot and rides the drawer's foot out. */
    private int tabY() {
        return imageHeight - 3 + Math.round((EngineeringTableMenu.DRAWER_H - 1) * ext());
    }

    /** A sunken seat for one work slot: the piece sits in it like a part held in a vice. */
    private void vice(GuiGraphics g, int x, int y) {
        skin.inset(g, leftPos + x, topPos + y, VICE, VICE);
    }

    /** An arrow {@code len} long with a five-pixel head, pointing right ({@code dir} 1) or left (-1), its shaft centred on y + 4. */
    private void arrow(GuiGraphics g, int x, int y, int len, int dir) {
        int c = skin.dim() | 0xFF000000;
        int tail = dir > 0 ? x : x + 5;
        g.fill(tail, y + 3, tail + len, y + 5, c);
        for (int i = 0; i < 5; i++) {
            int hx = dir > 0 ? x + len + i : x + 4 - i;
            g.fill(hx, y + 4 - (4 - i), hx + 1, y + 4 + (4 - i) + 1, c);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int tab = menu.tab();
        g.drawString(font, title, titleLabelX, titleLabelY, skin.ink(), false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, skin.dim(), false);
        if (menu.drawerOpen() && landed) {
            popLabel(g, "tools", EngineeringTableMenu.TOOL_X, EngineeringTableMenu.TOOL_Y - 9);
            popLabel(g, "fasteners", EngineeringTableMenu.FASTENER_X, EngineeringTableMenu.FASTENER_Y - 9);
        }
        if (tab != EngineeringTableMenu.TAB_CRAFT)
            noteLine(g);
        switch (tab) {
            case EngineeringTableMenu.TAB_CRAFT -> {
                centred(g, "treatises", EngineeringTableMenu.BINDER_X + 8, 65);
                Component s = statusText();
                g.drawString(font, font.plainSubstrByWidth(s.getString(), STATUS_W, false).equals(s.getString()) ? s.getString()
                        : font.plainSubstrByWidth(s.getString(), STATUS_W - font.width("...")) + "...", STATUS_X, STATUS_Y + 3, statusColour(), false);
            }
            case EngineeringTableMenu.TAB_FIT -> {
                centred(g, "item", EngineeringTableMenu.FIT_ITEM_X + 8, 31);
                centred(g, "attachments", EngineeringTableMenu.ATTACH_X + 36, 16);
            }
            case EngineeringTableMenu.TAB_REPAIR -> {
                centred(g, "item", EngineeringTableMenu.REPAIR_ITEM_X + 8, 31);
                centred(g, "stock", EngineeringTableMenu.STOCK_X + 27, 24);
            }
            default -> {
                centred(g, "specimen", EngineeringTableMenu.SPECIMEN_X + 8, 25);
                centred(g, "blank", EngineeringTableMenu.BLANK_X + 8, 25);
                centred(g, "binder", EngineeringTableMenu.BINDER_TREATISE_X + 8, 25);
            }
        }
    }

    /** The last Fit, Repair or Treatise action's answer, in the strip above the tool row. */
    private void noteLine(GuiGraphics g) {
        Component t = noteText();
        if (t.getString().isEmpty())
            return;
        int x = STATUS_X, w = STATUS_W;
        String text = font.plainSubstrByWidth(t.getString(), w, false).equals(t.getString()) ? t.getString()
                : font.plainSubstrByWidth(t.getString(), w - font.width("...")) + "...";
        int ok = menu.note();
        boolean good = ok == EngineeringRework.REPAIRED || ok == EngineeringRework.SWAPPED || ok == EngineeringRework.TAKEN_APART
                || ok == EngineeringRework.FITTED || ok == EngineeringRework.WRITTEN;
        g.drawString(font, text, x, NOTE_Y + 3, (good ? skin.accent() : skin.warn()) | 0xFF000000, false);
    }

    private Component noteText() {
        String[] names = {"", "no_tool", "broken_tool", "not_modular", "nothing", "repaired", "swapped", "taken_apart", "fitted", "does_not_fit",
                "school", "no_school", "no_blank", "no_specimen", "written", "dish", "prototype",
                "unproven"};
        int n = menu.note();
        if (n <= 0 || n >= names.length)
            return Component.empty();
        if (n == EngineeringRework.SCHOOL && !menu.noteVolumeKey().isEmpty())
            return Component.translatable("gui.feedback.engineering.note.school_named", Component.translatable(menu.noteVolumeKey()));
        return Component.translatable("gui.feedback.engineering.note." + names[n]);
    }

    /** A dim caption centred on {@code cx}. */
    private void centred(GuiGraphics g, String key, int cx, int y) {
        Component t = Component.translatable("gui.feedback.engineering.label." + key);
        g.drawString(font, t, Math.min(cx - font.width(t) / 2, imageWidth - 8 - font.width(t)), y, skin.dim(), false);
    }

    /** A caption for a popout slot group, small enough for the popout's width. */
    private void popLabel(GuiGraphics g, String key, int x, int y) {
        Component t = Component.translatable("gui.feedback.engineering.label." + key);
        g.pose().pushPose();
        g.pose().translate(x - 2, y, 0);
        g.pose().scale(0.8f, 0.8f, 1f);
        g.drawString(font, t, 0, 0, skin.dim(), false);
        g.pose().popPose();
    }

    /** The popout is part of the table: a click on it is not a click outside. */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return !inDrawer(mx - left, my - top) && super.hasClickedOutside(mx, my, left, top, button);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case EngineeringAssembly.OK -> Component.translatable(menu.offersPrototype() ? "gui.feedback.engineering.status.prototype" : "gui.feedback.engineering.status.ok");
            case EngineeringAssembly.SCHOOL -> menu.missingVolumeKey().isEmpty() ? Component.translatable("gui.feedback.engineering.status.school")
                    : Component.translatable("gui.feedback.engineering.status.school_named", Component.translatable(menu.missingVolumeKey()));
            case EngineeringAssembly.NO_TOOL -> Component.translatable("gui.feedback.engineering.status.no_tool");
            case EngineeringAssembly.BROKEN_TOOL -> Component.translatable("gui.feedback.engineering.status.broken_tool");
            case EngineeringAssembly.HAMMER_TOO_WEAK -> Component.translatable("gui.feedback.engineering.status.hammer_weak");
            case EngineeringAssembly.DESIGN -> Component.translatable("gui.feedback.engineering.status.design");
            case EngineeringAssembly.NO_FASTENERS -> Component.translatable("gui.feedback.engineering.status.no_fasteners");
            default -> Component.empty();
        };
    }

    private int statusColour() {
        return (menu.status() == EngineeringAssembly.OK ? skin.accent() : menu.status() == EngineeringAssembly.NOTHING ? skin.dim() : skin.warn())
                | 0xFF000000;
    }

    /** Over the drawer or its arrow tab (panel-relative coordinates). */
    private boolean inDrawer(double x, double y) {
        return onTab(x, y) || (menu.drawerOpen() || ext() > 0.02f) && x >= DRAWER_X && x < DRAWER_X + DRAWER_W && y >= imageHeight - 4 && y < imageHeight - 4 + EngineeringTableMenu.DRAWER_H;
    }

    private boolean onTab(double x, double y) {
        return x >= TAB_X && x < TAB_X + TAB_W && y >= tabY() && y < tabY() + TAB_H;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && settled() && !closing() && onTab(mx - leftPos, my - topPos)) {
            skin.cue(GuiSkin.Cue.STAGE);
            press(EngineeringTableMenu.BTN_DRAWER);
            return true;
        }
        int i = menu.tab() == EngineeringTableMenu.TAB_CRAFT && button == 0 ? strip.at(mx, my) : -1;
        if (i >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, io.github.soundgoodizerfan.feedback.modular.blueprint.ShelfBlueprints.BTN_PICK + i);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        if (onTab(mx - leftPos, my - topPos)) {
            g.renderTooltip(font, Component.translatable("gui.feedback.engineering.drawer"), mx, my);
            return;
        }
        int shelved = menu.tab() == EngineeringTableMenu.TAB_CRAFT ? strip.at(mx, my) : -1;
        if (shelved >= 0) {
            g.renderTooltip(font, strip.stack(shelved), mx, my);
            return;
        }
        if (menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.isActive()) {
            BlueprintChecklist.Row row = ghost(menu.slots.indexOf(hoveredSlot) - 1 - EngineeringTableBlockEntity.GRID);
            if (row != null) {
                g.renderTooltip(font, List.of(row.text().getVisualOrderText(),
                        Component.translatable("gui.feedback.engineering.ghost.click").getVisualOrderText()), mx, my);
                return;
            }
        }
        if (menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.isActive() && !hoveredSlot.hasItem()
                && ("gui.feedback.engineering.tip.tool".equals(emptyTip(hoveredSlot.index))
                        || "gui.feedback.engineering.tip.blank".equals(emptyTip(hoveredSlot.index)))) {
            g.renderTooltip(font, Component.translatable(emptyTip(hoveredSlot.index)), mx, my);
            return;
        }
        if (menu.getCarried().isEmpty() && menu.tab() == EngineeringTableMenu.TAB_CRAFT) {
            if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.isActive()) {
                String key = emptyTip(hoveredSlot.index);
                if (key != null) {
                    g.renderTooltip(font, Component.translatable(key), mx, my);
                    return;
                }
            }
            int x = mx - leftPos, y = my - topPos;
            if (x >= STRIP_X && x < STRIP_X + STRIP_W && y >= STATUS_Y && y < STATUS_Y + STRIP_H && !statusText().getString().isEmpty()) {
                g.renderTooltip(font, statusText(), mx, my);
                return;
            }
        }
        super.renderTooltip(g, mx, my);
    }

    /** What an empty slot takes, for the slots that are not self-evident. */
    private static String emptyTip(int menuSlot) {
        int c = menuSlot - 1;
        if (c >= EngineeringTableBlockEntity.TOOLS && c < EngineeringTableBlockEntity.TOOLS + 4)
            return "gui.feedback.engineering.tip.tool";
        if (c >= EngineeringTableBlockEntity.FASTENERS && c < EngineeringTableBlockEntity.FASTENERS + 3)
            return "gui.feedback.engineering.tip.fastener";
        if (c == EngineeringTableBlockEntity.BLUEPRINT)
            return "gui.feedback.engineering.tip.blueprint";
        if (c == EngineeringTableBlockEntity.BINDER)
            return "gui.feedback.engineering.tip.binder";
        if (c == EngineeringTableBlockEntity.BLANK)
            return "gui.feedback.engineering.tip.blank";
        return null;
    }
}
