// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.net.AimPayloads;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Copying and wiping the programs on the media in a Computer's bays: the work of the Files app's copy, drag and erase, kept off the block entity. */
final class ComputerDrives {

    private ComputerDrives() {
    }

    /** Copies the program in bay {@code drive} onto a blank soft medium (Floppy, USB) in another bay. */
    static void copy(ComputerBlockEntity host, int drive, ServerPlayer player) {
        if (!copyable(host, drive))
            return;
        for (int i = 0; i < ComputerBays.SIZE; i++)
            if (i != drive && blank(host.bays().getItem(i))) {
                write(host, drive, i);
                return;
            }
        AimPayloads.screen(player, Component.translatable("gui.feedback.computer.no_blank"));
    }

    /** Copies the program in bay {@code source} onto the blank soft medium in bay {@code target}: the Files app's drag, with the Library disk in. */
    static void copyTo(ComputerBlockEntity host, int source, int target, ServerPlayer player) {
        if (!copyable(host, source) || target < 0 || target >= ComputerBays.SIZE || target == source)
            return;
        if (blank(host.bays().getItem(target)))
            write(host, source, target);
        else
            AimPayloads.screen(player, Component.translatable("gui.feedback.computer.no_blank_there", String.valueOf((char) ('A' + target))));
    }

    /** Wipes the program from the medium in bay {@code drive}, leaving it blank to be written again. */
    static void erase(ComputerBlockEntity host, int drive) {
        ComputerBays bays = host.bays();
        if (drive < 0 || drive >= ComputerBays.SIZE || bays.getItem(drive).isEmpty() || ComputerApps.isApp(bays.getItem(drive)))
            return;
        bays.getItem(drive).remove(FDataComponents.PROGRAM.get());
        bays.setChanged();
        host.log("erase", String.valueOf((char) ('A' + drive)));
    }

    /** Whether bay {@code drive} holds a program medium with something written on it. */
    private static boolean copyable(ComputerBlockEntity host, int drive) {
        ComputerBays bays = host.bays();
        return drive >= 0 && drive < ComputerBays.SIZE && !bays.getItem(drive).isEmpty() && !ComputerApps.isApp(bays.getItem(drive))
                && !bays.getItem(drive).getOrDefault(FDataComponents.PROGRAM.get(), "").isEmpty();
    }

    /** A lone Floppy or USB drive with nothing on it. */
    static boolean blank(ItemStack target) {
        return target.getCount() == 1 && target.is(FTags.SOFT_CARDS) && !ComputerApps.isApp(target) && target.getOrDefault(FDataComponents.PROGRAM.get(), "").isEmpty();
    }

    private static void write(ComputerBlockEntity host, int source, int target) {
        ComputerBays bays = host.bays();
        var graph = bays.getItem(source).getOrDefault(FDataComponents.PROGRAM.get(), "");
        ItemStack medium = bays.getItem(target);
        medium.set(FDataComponents.PROGRAM.get(), graph);
        // as a printed card: one of a kind
        medium.set(DataComponents.MAX_STACK_SIZE, 1);
        bays.setChanged();
        host.log("copy", String.valueOf((char) ('A' + source)));
    }
}
