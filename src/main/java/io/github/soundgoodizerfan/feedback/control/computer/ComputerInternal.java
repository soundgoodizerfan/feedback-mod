// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The Files app's work on a Computer's internal disk: save, write out, erase, run and edit its files, kept off the block entity. */
final class ComputerInternal {

    private ComputerInternal() {
    }

    /** Saves the file on the medium in bay {@code drive} to the internal disk. */
    static void save(ComputerBlockEntity host, int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE || host.disk() == null)
            return;
        ComputerBays bays = host.bays();
        ComputerFile file = ComputerFiles.read(bays.getItem(drive));
        if (file == null)
            return;
        if (file.kind() == ComputerFile.Kind.APP && hasApp(host, file.name())) {
            ComputerBlockEntity.notice(player, "gui.feedback.computer.already_installed");
            return;
        }
        if (!host.store().put(host.disk(), file)) {
            ComputerBlockEntity.notice(player, file.fits() ? "gui.feedback.computer.internal_full" : "gui.feedback.computer.file_too_big");
            return;
        }
        // an app is installed, not copied: the disk is left blank
        if (file.kind() == ComputerFile.Kind.APP) {
            bays.setItem(drive, new ItemStack(FItems.FLOPPY_DISK.get()));
            bays.setChanged();
        }
        host.log("save", file.name());
        host.changedFiles();
    }

    private static boolean hasApp(ComputerBlockEntity host, String id) {
        for (ComputerBlockEntity.FileInfo f : host.internalFiles())
            if (f.kind() == ComputerFile.Kind.APP && f.name().equals(id))
                return true;
        return false;
    }

    /** The file at {@code index} on the internal disk, or null. */
    @Nullable
    private static ComputerFile file(ComputerBlockEntity host, int index) {
        ComputerStore.Entry entry = host.diskEntry();
        return entry == null || index < 0 || index >= entry.files().size() ? null : entry.files().get(index);
    }

    /** Copies (or, with {@code move}, moves) the internal file at {@code index} onto the blank soft medium in bay {@code drive}. */
    static void writeOut(ComputerBlockEntity host, int index, int drive, boolean move, ServerPlayer player) {
        ComputerFile file = file(host, index);
        if (file == null || drive < 0 || drive >= ComputerBays.SIZE)
            return;
        // the file the editor has open is addressed by its place in the list: nothing may shift the list meanwhile
        if (move && host.editingInternal())
            return;
        // an app is installed once: writing it out moves it, so a researched disk never becomes many
        if (file.kind() == ComputerFile.Kind.APP && !move) {
            ComputerBlockEntity.notice(player, "gui.feedback.computer.app_move_only");
            return;
        }
        ComputerBays bays = host.bays();
        if (!ComputerFiles.write(bays.getItem(drive), file)) {
            ComputerBlockEntity.notice(player, "gui.feedback.computer.no_blank_there", String.valueOf((char) ('A' + drive)));
            return;
        }
        bays.setChanged();
        if (move)
            host.store().remove(host.disk(), index);
        host.log(move ? "move" : "copy", file.name());
        host.changedFiles();
    }

    static void delete(ComputerBlockEntity host, int index) {
        if (host.editingInternal())
            return;
        if (file(host, index) != null && host.store().remove(host.disk(), index)) {
            host.log("erase", "internal");
            host.changedFiles();
        }
    }

    /** Runs the program file at {@code index} as a job. */
    static void run(ComputerBlockEntity host, int index, ServerPlayer player) {
        ComputerFile file = file(host, index);
        var graph = file == null ? null : ComputerFiles.graphOf(file);
        if (graph == null || graph.isEmpty())
            return;
        host.startProgram(file.name(), graph, player);
    }

    /** Opens the program file at {@code index} in the editor on a floppy made from it; what the editor holds when it closes replaces the file. */
    static void edit(ComputerBlockEntity host, int index, ServerPlayer player) {
        ComputerFile file = file(host, index);
        var graph = file == null ? null : ComputerFiles.graphOf(file);
        var programmer = host.programmer;
        if (graph == null || graph.isEmpty() || !programmer.getItem(0).isEmpty())
            return;
        ItemStack card = new ItemStack(FItems.FLOPPY_DISK.get());
        card.set(FDataComponents.PROGRAM.get(), graph);
        programmer.resetWorking();
        programmer.setItem(0, ComputerFiles.markTransient(card));
        host.openEditor(ComputerBlockEntity.EDIT_INTERNAL + index, player);
        host.log("edit", file.name());
        programmer.sync();
        host.setChanged();
    }

    /** The editor closed on internal file {@code index}: its graph (printed, or the working copy) replaces the file. */
    static void closeEditor(ComputerBlockEntity host, int index, ServerPlayer player) {
        var programmer = host.programmer;
        var graph = programmer.getDisplayedSource();
        programmer.removeItemNoUpdate(0);
        programmer.resetWorking();
        ComputerFile old = file(host, index);
        if (old != null && !graph.isEmpty()) {
            ComputerFile edited = ComputerFiles.program(old.name(), graph);
            if (edited.fits())
                host.store().replace(host.disk(), index, edited);
            else
                ComputerBlockEntity.notice(player, "gui.feedback.computer.file_too_big");
        }
        programmer.sync();
        host.changedFiles();
    }
}
