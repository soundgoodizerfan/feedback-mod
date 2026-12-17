// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

import io.github.soundgoodizerfan.feedback.client.desktop.BlockPane;
import io.github.soundgoodizerfan.feedback.client.desktop.ProgramTextPane;
import io.github.soundgoodizerfan.feedback.client.desktop.Ui;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerCommitPayload;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Writing a Feedtape program onto a medium: the text editor ({@link ProgramTextPane}) under a row of Print, Erase and Save
 * Function. The Programmer block's screen and the Computer's Editor window both host one. Edits stay on this client until Print
 * or close sends the text in one {@link ProgrammerCommitPayload}; a printed medium shows its program read-only.
 */
public final class ProgramEditor {

    /** Where the editor's program lives: the Programmer block, or the one a Computer carries. */
    public interface Source {
        BlockPos pos();

        @Nullable
        ProgrammerBlockEntity programmer();

        ItemStack medium();
    }

    private static final int BAR = 18, BUTTON_W = 56;

    private final Source src;
    private final GuiSkin skin;
    private final Ui ui = new Ui(Minecraft.getInstance().font);
    private final ProgramTextPane pane = new ProgramTextPane(BAR + 4);
    /** The block view of the same text (read only; todo id:block-view-editable): the text pane stays the source. */
    private final BlockPane blocks;
    private boolean blockView;
    private int x, y, w, h;
    private Component status = Component.empty();
    private long statusUntil;
    /** The medium and printed text the pane was last loaded from; a change reloads it. */
    @Nullable
    private String shown;
    private boolean shownPrinted;

    public ProgramEditor(Source src, GuiSkin skin) {
        this.src = src;
        this.skin = skin;
        blocks = new BlockPane(skin, text -> pane.replace(0, pane.text().length(), text));
    }

    public void build() {
        reload(true);
    }

    public void viewport(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public boolean readOnly() {
        ProgrammerBlockEntity p = src.programmer();
        return p != null && p.isPrinted();
    }

    /** Loads the medium's program when it changed under the pane (a medium put in, printed, erased); an unsent edit is kept. */
    private void reload(boolean force) {
        ProgrammerBlockEntity p = src.programmer();
        if (p == null)
            return;
        String source = p.getDisplayedSource();
        boolean printed = p.isPrinted();
        if (force || printed != shownPrinted || !pane.dirty() && !source.equals(shown)) {
            shown = source;
            shownPrinted = printed;
            pane.load(source, printed);
        }
    }

    public void tick() {
        reload(false);
    }

    public void setStatus(Component text) {
        status = text;
        statusUntil = net.minecraft.Util.getMillis() + 4000;
    }

    /** Sends an unsent edit; called on close while the server still has the menu open. */
    public void flush() {
        if (unsent())
            send(false);
    }

    /** The server closed the menu first: an unsent edit is lost. */
    public void lost() {
        if (unsent())
            SkinnedScreen.status(Component.translatable("feedback.programmer.edit_lost"));
    }

    private boolean unsent() {
        return (pane.dirty() || blocks.layoutDirty()) && !readOnly();
    }

    /** The layout to keep: the block view's (scroll, zoom, loose pieces) if it has been open, else the Programmer's. */
    private String layout() {
        String own = blocks.layout();
        ProgrammerBlockEntity p = src.programmer();
        return own != null ? own : p != null ? p.layout() : "";
    }

    private void send(boolean print) {
        PacketDistributor.sendToServer(new ProgrammerCommitPayload(src.pos(), pane.text(), layout(), print));
        pane.saved();
        blocks.saved();
        shown = pane.text();
    }

    private void press(String action) {
        switch (action) {
            case "print" -> {
                if (src.medium().isEmpty())
                    setStatus(Component.translatable("feedback.programmer.no_card"));
                else if (!readOnly())
                    send(true);
            }
            case "erase" -> PacketDistributor.sendToServer(new ProgrammerActionPayload(src.pos(), ProgrammerActionPayload.ERASE, ""));
            case "save_function" -> PacketDistributor.sendToServer(new ProgrammerActionPayload(src.pos(), ProgrammerActionPayload.SAVE_FUNCTION, pane.text()));
            case "blocks", "text" -> blockView = !blockView;
            default -> {
            }
        }
    }

    /** The buttons showing now, as action ids (each a {@code gui.feedback.feedtape.} key). */
    private java.util.List<String> actions() {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (!readOnly())
            out.add("print");
        if (readOnly() && src.medium().is(FTags.SOFT_CARDS))
            out.add("erase");
        out.add("save_function");
        out.add(blockView ? "text" : "blocks");
        return out;
    }

    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        ui.begin(g, skin, x, y, w, h);
        ui.plaque(0, 0, w, BAR + 2);
        int bx = 2;
        for (String action : actions()) {
            boolean over = mx - x >= bx && mx - x < bx + BUTTON_W && my - y >= 2 && my - y < BAR;
            ui.inset(bx, 2, BUTTON_W, BAR - 2);
            ui.text(bx + 4, 6, Component.translatable("gui.feedback.feedtape." + action), over ? skin.accent() : skin.ink());
            bx += BUTTON_W + 4;
        }
        Component line = net.minecraft.Util.getMillis() < statusUntil ? status
                : readOnly() ? Component.translatable("gui.feedback.feedtape.printed")
                : pane.dirty() ? Component.translatable("gui.feedback.feedtape.unsent") : Component.empty();
        ui.clipped(bx + 4, 6, w - bx - 8, line.getString(), skin.dim());
        if (src.programmer() == null || src.medium().isEmpty() && pane.text().isEmpty()) {
            ui.wrapped(4, BAR + 8, w - 8, Component.translatable("gui.feedback.feedtape.empty"), skin.dim());
            return;
        }
        if (blockView) {
            blocks.viewport(x, y + BAR + 4, w, h - BAR - 4);
            blocks.load(pane.text(), readOnly(), src.programmer().layout());
            blocks.render(g, mx, my);
        } else
            pane.render(ui, mx - x, my - y);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        double lx = mx - x, ly = my - y;
        if (ly >= 2 && ly < BAR) {
            int bx = 2;
            for (String action : actions()) {
                if (lx >= bx && lx < bx + BUTTON_W) {
                    press(action);
                    return true;
                }
                bx += BUTTON_W + 4;
            }
            return true;
        }
        if (blockView)
            return blocks.mouseClicked(mx, my, button);
        return pane.mouseClicked(lx, ly);
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return blockView && blocks.mouseDragged(mx, my);
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return blockView && blocks.mouseReleased(mx, my, button);
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (blockView)
            return blocks.mouseScrolled(mx, my, wheel);
        return pane.mouseScrolled(wheel);
    }

    /** The text pane takes every key; the node view only while a box on it is being typed into. */
    public boolean typing() {
        return !blockView || blocks.typing();
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (blockView)
            return blocks.keyPressed(key, scan, modifiers) || blocks.typing();
        return pane.keyPressed(key, scan, modifiers);
    }

    public boolean charTyped(char c, int modifiers) {
        if (blockView)
            return blocks.charTyped(c) || blocks.typing();
        return pane.charTyped(c);
    }
}
