// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;

import net.minecraft.network.chat.Component;

/**
 * The client side of every blob and built-in window of the Computer's desktop, one row each: the id (the same as its {@code AppDef} id for a blob that
 * comes on a disk), the lang key of its name, its glyph, whether the Menu lists it, whether it is there only while its disk is, and the window it opens.
 * {@link ComputerScreen} registers this table and nothing else; a new blob is a row here, an {@code AppDef} and its lang keys
 * ({@code scripts/check_blob_ids.py} checks the pair).
 */
final class ComputerBlobs {

    /** One desktop entry: {@code onDisk} makes it available only while a disk with {@code id} runs on the Computer. */
    record Blob(String id, String nameKey, Glyph glyph, boolean inMenu, boolean onDisk, Function<ComputerScreen, DesktopWindow> window) {
        DesktopApp app(ComputerScreen screen) {
            Component name = Component.translatable(nameKey);
            return onDisk ? new DesktopApp(id, name, glyph, inMenu, () -> window.apply(screen), () -> screen.installed(id))
                    : new DesktopApp(id, name, glyph, inMenu, () -> window.apply(screen));
        }
    }

    /** The file manager is a variant of the {@code files} job: whichever of its disks runs picks the window. */
    private static DesktopWindow files(ComputerScreen screen) {
        String manager = ComputerApps.active("files", id -> ComputerScreen.holds(screen.menu(), id));
        return "commander".equals(manager) ? new FilesPanes(screen, FilesPanes.Style.COMMANDER) : "exploder".equals(manager) ? new FilesPanes(screen, FilesPanes.Style.EXPLODER)
                : "seeker".equals(manager) ? new FilesPanes(screen, FilesPanes.Style.SEEKER) : new FilesWindow(screen);
    }

    /** Every entry in desktop order: the built-in windows, then the blobs that come on disks. */
    static final List<Blob> ALL = build();

    private ComputerBlobs() {
    }

    private static List<Blob> build() {
        List<Blob> all = new ArrayList<>(List.of(
            new Blob("drive", "gui.feedback.computer.drives", Glyph.DRIVE, false, false, DriveWindow::new),
            new Blob("files", "gui.feedback.computer.files", Glyph.FILES, true, false, ComputerBlobs::files),
            new Blob("monitor", "gui.feedback.computer.monitor", Glyph.MONITOR, true, false, MonitorWindow::new),
            new Blob("diagram", "gui.feedback.computer.diagram", Glyph.DIAGRAM, true, false, DiagramWindow::new),
            new Blob("links", "gui.feedback.computer.links", Glyph.LINKS, true, false, LinksWindow::new),
            new Blob("editor", "gui.feedback.computer.editor", Glyph.EDITOR, false, false, EditorWindow::new),
            new Blob("settings", "gui.feedback.computer.settings", Glyph.SETTINGS, true, false, SettingsWindow::new),
            new Blob("terminal", "gui.feedback.computer.terminal", Glyph.TERMINAL, true, false, TerminalWindow::new),
            new Blob("scope", "gui.feedback.computer.scope_app", Glyph.SCOPE, true, true, ScopeWindow::new),
            new Blob("linkmap", "gui.feedback.computer.linkmap", Glyph.MAP, true, true, LinkMapWindow::new),
            new Blob("notes", "gui.feedback.computer.notes", Glyph.NOTES, true, true, NotesWindow::new),
            new Blob("converter", "gui.feedback.computer.converter", Glyph.CONVERT, true, true, ConverterWindow::new),
            new Blob("calc", "gui.feedback.computer.calculator", Glyph.CALC, true, true, CalculatorWindow::new),
            new Blob("power", "gui.feedback.computer.power", Glyph.POWER, true, true, PowerWindow::new),
            new Blob("arcade", "gui.feedback.computer.arcade", Glyph.GAME, true, true, ArcadeWindow::new),
            new Blob("cabinet", "gui.feedback.computer.cabinet", Glyph.GAME, true, true, CabinetWindow::new),
            new Blob("puzzlehall", "gui.feedback.computer.puzzlehall", Glyph.GAME, true, true, PuzzleHallWindow::new),
            new Blob("cardtable", "gui.feedback.computer.cardtable", Glyph.GAME, true, true, CardTableWindow::new),
            new Blob("edutainment", "gui.feedback.computer.edutainment", Glyph.LIBRARY, true, true, EdutainmentWindow::new),
            new Blob("blueprint", "gui.feedback.computer.blueprint", Glyph.BLUEPRINT, true, true, BlueprintWindow::new),
            new Blob("network", "gui.feedback.computer.network", Glyph.NETWORK, true, true, NetworkWindow::new),
            new Blob("targeting", "gui.feedback.computer.targeting", Glyph.APP, true, true, s -> new BracerBlobWindow("targeting")),
            new Blob("pager", "gui.feedback.computer.pager", Glyph.APP, true, true, s -> new BracerBlobWindow("pager")),
            new Blob("breadcrumbs", "gui.feedback.computer.breadcrumbs", Glyph.APP, true, true, s -> new BracerBlobWindow("breadcrumbs")),
            new Blob("deadman", "gui.feedback.computer.deadman", Glyph.APP, true, true, s -> new BracerBlobWindow("deadman"))));
        return List.copyOf(all);
    }
}
