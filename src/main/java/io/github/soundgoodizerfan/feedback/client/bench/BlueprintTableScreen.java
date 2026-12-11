// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu;
import io.github.soundgoodizerfan.feedback.net.ModularBlueprintPayload;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Blueprint Table: the drafting board ({@link BlueprintBoard}, which the Computer's Blueprint app shows too) on a panel with the
 * table's own slots: the paper (a blueprint put in opens on the sheet, Print writes one), one sample slot that sets the selected part's
 * material, and the hotbar. Everything about drawing a design is in the board; this class is the panel, the slots, the Print button and
 * the stamp that lands when it is pressed.
 */
public class BlueprintTableScreen extends SkinnedScreen<BlueprintTableMenu> implements BlueprintBoard.Host {

    private final BlueprintBoard board;
    private long stampAt;
    private net.minecraft.client.gui.components.EditBox titleBox;
    /** What the title field holds, kept across a resize. */
    private String title = "";
    private static final int POP_W = 44;
    /** The main inventory dock: a tab beside the hotbar folds it out above the hotbar (on hover, on the tab key or by clicking the tab, which pins it). */
    private boolean dockPinned, dockOpen;
    private int dockLeftAt;
    private final ShelfStrip strip;
    private ItemStack titledPaper = ItemStack.EMPTY;

    @Override
    public int schools() {
        return menu.schools();
    }

    public BlueprintTableScreen(BlueprintTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.BLUEPRINT);
        imageWidth = BlueprintTableMenu.W;
        imageHeight = BlueprintTableMenu.H;
        inventoryLabelY = 10_000; // only the hotbar is shown
        titleLabelY = 10_000; // the type's name is drawn on the canvas
        board = new BlueprintBoard(this, skin);
        board.resize(BlueprintTableMenu.W, BlueprintTableMenu.H - 46);
        strip = new ShelfStrip(menu.shelf(), 2);
    }

    @Override
    protected void init() {
        super.init();
        board.origin(leftPos, topPos);
        board.build();
        titleBox = new net.minecraft.client.gui.components.EditBox(font, leftPos + BlueprintTableMenu.TITLE_X + 3, topPos + BlueprintTableMenu.TITLE_Y + 3,
                BlueprintTableMenu.TITLE_W - 6, 9, Component.translatable("gui.feedback.blueprint_table.title"));
        titleBox.setBordered(false);
        titleBox.setMaxLength(io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit.MAX_TITLE);
        titleBox.setTextColor(skin.ink());
        titleBox.setHint(Component.translatable("gui.feedback.blueprint_table.title").withColor(skin.dim()));
        titleBox.setValue(title);
        titleBox.setResponder(t -> title = t);
        addRenderableWidget(titleBox);
        addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.blueprint_table.print"), b -> {
            var drawing = board.drawing();
            if (drawing.isPresent() && menu.getSlot(0).hasItem()) {
                skin.cue(GuiSkin.Cue.FINISH); // the stamp
                stampAt = System.currentTimeMillis();
                PacketDistributor.sendToServer(new ModularBlueprintPayload(drawing.get(), board.pinnedDesigns(), title));
            } else
                skin.cue(GuiSkin.Cue.REJECT);
        }, leftPos + BlueprintTableMenu.PAPER_X + 20, topPos + BlueprintTableMenu.PAPER_Y, 38, 16));
        addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.blueprint_table.copy"),
                b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BlueprintTableMenu.BTN_COPY),
                leftPos + BlueprintTableMenu.SOURCE_X + 20, topPos + BlueprintTableMenu.SOURCE_Y, 30, 16));
    }

    // --- BlueprintBoard.Host ------------------------------------------------------------------

    @Override
    public ItemStack carried() {
        return menu.getCarried();
    }

    @Override
    public void selectionChanged() {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BlueprintTableMenu.BTN_CLEAR);
    }

    @Override
    public void sampleWanted(boolean wanted) {
        menu.shown(wanted ? List.of(true) : List.of());
    }

    // --- drawing and input --------------------------------------------------------------------

    @Override
    protected void containerTick() {
        super.containerTick();
        board.applySample(menu.sample(0));
        // With the paper slot empty, a blueprint picked from a shelf beside the table is the one on the sheet.
        ItemStack paper = menu.shelf().resolve(menu.getSlot(0).getItem());
        board.openPaper(paper);
        // a blueprint put in brings its title into the field to be edited
        if (!ItemStack.isSameItemSameComponents(paper, titledPaper)) {
            titledPaper = paper.copy();
            var credit = io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit.of(paper);
            if (credit != null && titleBox != null)
                titleBox.setValue(credit.title());
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        if (!menu.shelf().get(0).isEmpty())
            skin.panel(g, leftPos + imageWidth - 4, topPos + 14, POP_W + 4, 9 * 18 + 12);
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        strip.draw(g, skin, leftPos + imageWidth + 6, topPos + 20, mouseX, mouseY);
        skin.slot(g, leftPos + BlueprintTableMenu.PAPER_X, topPos + BlueprintTableMenu.PAPER_Y);
        skin.slot(g, leftPos + BlueprintTableMenu.SOURCE_X, topPos + BlueprintTableMenu.SOURCE_Y);
        skin.slot(g, leftPos + BlueprintTableMenu.ROUND_X, topPos + BlueprintTableMenu.ROUND_Y);
        for (int i = 0; i < 9; i++)
            skin.slot(g, leftPos + BlueprintTableMenu.HOTBAR_X + i * 18, topPos + BlueprintTableMenu.HOTBAR_Y);
        drawDockTab(g, mouseX, mouseY);
        if (board.hasSelection())
            skin.slot(g, leftPos + BlueprintTableMenu.SAMPLE_X, topPos + BlueprintTableMenu.SAMPLE_Y);
        skin.inset(g, leftPos + BlueprintTableMenu.TITLE_X, topPos + BlueprintTableMenu.TITLE_Y, BlueprintTableMenu.TITLE_W, 15);
        board.origin(leftPos, topPos);
        board.drawBoard(g, dockOpen && overDock(mouseX, mouseY) ? -1000 : mouseX, dockOpen && overDock(mouseX, mouseY) ? -1000 : mouseY, partialTick);
        if (dockOpen) {
            int x = leftPos + BlueprintTableMenu.HOTBAR_X - 5, y = topPos + BlueprintTableMenu.DOCK_Y - 5;
            skin.panel(g, x, y, 9 * 18 + 10, 3 * 18 + 8);
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 9; c++)
                    skin.slot(g, leftPos + BlueprintTableMenu.HOTBAR_X + c * 18, topPos + BlueprintTableMenu.DOCK_Y + r * 18);
        }
    }

    /** The tab to the right of the hotbar, and the strip of tab and folded-out dock together. */
    private boolean overTab(double mx, double my) {
        int x = leftPos + BlueprintTableMenu.HOTBAR_X + 9 * 18 + 3, y = topPos + BlueprintTableMenu.HOTBAR_Y;
        return mx >= x && mx < x + 11 && my >= y && my < y + 18;
    }

    private boolean overDock(double mx, double my) {
        int x = leftPos + BlueprintTableMenu.HOTBAR_X - 5, y = topPos + BlueprintTableMenu.DOCK_Y - 5;
        return mx >= x && mx < x + 9 * 18 + 10 && my >= y && my < y + 3 * 18 + 8 + 4;
    }

    private void drawDockTab(GuiGraphics g, int mx, int my) {
        int x = leftPos + BlueprintTableMenu.HOTBAR_X + 9 * 18 + 3, y = topPos + BlueprintTableMenu.HOTBAR_Y;
        boolean hot = overTab(mx, my);
        skin.plaque(g, x, y, 11, 18);
        if (hot)
            skin.row(g, x, y, 11, 18, dockOpen, true);
        // an arrow that points up when the dock is folded in and down when it is out
        int cx = x + 5, cy = y + 9, ink = 0xFF000000 | (dockOpen ? skin.accent() : skin.ink());
        for (int i = 0; i < 3; i++)
            g.fill(cx - i, dockOpen ? cy - 1 + i : cy + 1 - i, cx + i + 1, (dockOpen ? cy - 1 + i : cy + 1 - i) + 1, ink);
        // fold out on hover of the tab; fold in a moment after the pointer leaves tab, hotbar and dock
        boolean near = hot || dockOpen && overDock(mx, my);
        boolean was = dockOpen;
        if (near || dockPinned)
            dockLeftAt = 0;
        else if (dockOpen && ++dockLeftAt > 12)
            dockOpen = false;
        if (near && !dockOpen)
            dockOpen = true;
        if (dockOpen != was)
            skin.cue(dockOpen ? GuiSkin.Cue.STAGE : GuiSkin.Cue.ABORT, null, dockOpen ? 1.05f : 0.95f);
        menu.dock(dockOpen);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        board.drawOverlay(g, mouseX, mouseY);
        drawRoundTest(g);
        if (stampAt > 0)
            GuiStyle.stamp(g, Component.translatable("message.feedback.blueprint_table.printed"), board.centreXAbs(), board.centreYAbs(),
                    System.currentTimeMillis() - stampAt, skin.accent() & 0xFFFFFF);
    }

    /** The round test: with a cartridge seated and a gun on the sheet, a plaque above the slots reads the gun against it, on paper. */
    private void drawRoundTest(GuiGraphics g) {
        List<Component> lines = RoundTest.lines(board.drawing(), menu.round());
        if (lines.isEmpty())
            return;
        int w = 190, rowH = 10, h = 24 + lines.size() * rowH;
        int x = leftPos + BlueprintTableMenu.ROUND_X + 18 - w, y = topPos + BlueprintTableMenu.ROUND_Y - 6 - h;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        skin.panel(g, x, y, w, h);
        g.drawString(font, Component.translatable("gui.feedback.round_test.title"), x + 8, y + 7, skin.ink(), false);
        g.drawString(font, Component.translatable("gui.feedback.round_test.ideal"), x + 8, y + 7 + rowH, skin.dim(), false);
        int line = y + 7 + rowH * 2;
        for (Component c : lines) {
            g.drawString(font, font.plainSubstrByWidth(c.getString(), w - 16), x + 8, line, c.getStyle().getColor() != null ? c.getStyle().getColor().getValue() | 0xFF000000 : skin.ink(), false);
            line += rowH;
        }
        g.pose().popPose();
    }

    /** Hovering says what a thing is; the paper and sample slots say what they are for while empty. */
    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (board.popupActive())
            return;
        int shelved = strip.at(mouseX, mouseY);
        if (shelved >= 0) {
            g.renderTooltip(font, strip.stack(shelved), mouseX, mouseY);
            return;
        }
        super.renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.hasItem())
            return;
        if (in(mouseX, mouseY, leftPos + BlueprintTableMenu.SAMPLE_X - 1, topPos + BlueprintTableMenu.SAMPLE_Y - 1) && board.hasSelection() && menu.sample(0).isEmpty()) {
            g.renderTooltip(font, Component.translatable("gui.feedback.blueprint_table.sample"), mouseX, mouseY);
            return;
        }
        if (in(mouseX, mouseY, leftPos + BlueprintTableMenu.ROUND_X - 1, topPos + BlueprintTableMenu.ROUND_Y - 1) && menu.round().isEmpty()) {
            g.renderTooltip(font, Component.translatable("gui.feedback.blueprint_table.round"), mouseX, mouseY);
            return;
        }
        if (in(mouseX, mouseY, leftPos + BlueprintTableMenu.PAPER_X - 1, topPos + BlueprintTableMenu.PAPER_Y - 1) && !menu.getSlot(0).hasItem()) {
            g.renderTooltip(font, Component.translatable("gui.feedback.blueprint_table.paper"), mouseX, mouseY);
            return;
        }
        board.tooltip(g, mouseX, mouseY);
    }

    private static boolean in(int mx, int my, int x, int y) {
        return mx >= x && mx < x + 18 && my >= y && my < y + 18;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // A key typed into the title field is the field's: it must not close the screen (the inventory key) or swap a hotbar slot.
        if (titleBox != null && titleBox.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            titleBox.keyPressed(key, scan, modifiers);
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB && !board.popupActive()) {
            dockPinned = !dockPinned;
            dockOpen = dockPinned;
            menu.dock(dockOpen);
            skin.cue(dockOpen ? GuiSkin.Cue.STAGE : GuiSkin.Cue.ABORT, null, dockOpen ? 1.05f : 0.95f);
            return true;
        }
        return board.keyPressed(key, scan, modifiers) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return board.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!settled())
            return true;
        if (button == 0 && overTab(mx, my)) {
            dockPinned = !dockPinned;
            dockOpen = dockPinned;
            menu.dock(dockOpen);
            return true;
        }
        if (dockOpen && overDock(mx, my))
            return super.mouseClicked(mx, my, button);
        int shelved = button == 0 && !board.popupActive() ? strip.at(mx, my) : -1;
        if (shelved >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, io.github.soundgoodizerfan.feedback.modular.blueprint.ShelfBlueprints.BTN_PICK + shelved);
            return true;
        }
        return board.mouseClicked(mx, my, button) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return settled() && board.mouseDragged(mx, my, button, dx, dy) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        board.mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return settled() && board.mouseScrolled(mx, my, scrollY) || super.mouseScrolled(mx, my, scrollX, scrollY);
    }
}
