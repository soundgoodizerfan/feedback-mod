// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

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
    /** The node view of the same text (spec §8); a node being edited shows its own text in {@link #fragment}. */
    private final io.github.soundgoodizerfan.feedback.client.desktop.ProgramNodePane nodes =
            new io.github.soundgoodizerfan.feedback.client.desktop.ProgramNodePane(BAR + 4);
    private final ProgramTextPane fragment = new ProgramTextPane(BAR + 4, true);
    private boolean nodeView;
    @Nullable
    private io.github.soundgoodizerfan.feedback.client.desktop.ProgramNodePane.Box editing;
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
        if (pane.dirty() && !readOnly())
            send(false);
    }

    /** The server closed the menu first: an unsent edit is lost. */
    public void lost() {
        if (pane.dirty() && !readOnly())
            SkinnedScreen.status(Component.translatable("feedback.programmer.edit_lost"));
    }

    private void send(boolean print) {
        PacketDistributor.sendToServer(new ProgrammerCommitPayload(src.pos(), pane.text(), print));
        pane.saved();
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
            case "nodes", "text" -> nodeView = !nodeView;
            case "apply" -> {
                pane.replace(editing.start(), editing.end(), fragment.text());
                editing = null;
            }
            case "cancel" -> editing = null;
            default -> {
            }
        }
    }

    /** The buttons showing now, as action ids (each a {@code gui.feedback.feedtape.} key). */
    private java.util.List<String> actions() {
        if (editing != null)
            return java.util.List.of("apply", "cancel");
        java.util.List<String> out = new java.util.ArrayList<>();
        if (!readOnly())
            out.add("print");
        if (readOnly() && src.medium().is(FTags.SOFT_CARDS))
            out.add("erase");
        out.add("save_function");
        out.add(nodeView ? "text" : "nodes");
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
        if (editing != null)
            fragment.render(ui, mx - x, my - y);
        else if (nodeView) {
            nodes.load(pane.text());
            nodes.render(ui, mx - x, my - y, !readOnly());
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
        if (editing != null)
            return fragment.mouseClicked(lx, ly);
        if (nodeView) {
            var box = readOnly() ? null : nodes.at(lx, ly);
            if (box != null) {
                editing = box;
                fragment.load(pane.text().substring(box.start(), box.end()), false);
            }
            return true;
        }
        return pane.mouseClicked(lx, ly);
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return nodeView && editing == null && nodes.mouseDragged(dx, dy);
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (editing != null)
            return fragment.mouseScrolled(wheel);
        if (nodeView)
            return nodes.mouseScrolled(wheel, net.minecraft.client.gui.screens.Screen.hasShiftDown());
        return pane.mouseScrolled(wheel);
    }

    /** The pane takes every key while the editor is open: typing is its whole job. */
    public boolean typing() {
        return true;
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (editing != null) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER && (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0) {
                press("apply");
                return true;
            }
            return fragment.keyPressed(key, scan, modifiers);
        }
        return !nodeView && pane.keyPressed(key, scan, modifiers);
    }

    public boolean charTyped(char c, int modifiers) {
        if (editing != null)
            return fragment.charTyped(c);
        return !nodeView && pane.charTyped(c);
    }
}
