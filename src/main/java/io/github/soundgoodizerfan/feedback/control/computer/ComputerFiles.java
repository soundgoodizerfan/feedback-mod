// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * How a removable medium and a {@link ComputerFile} turn into each other. A medium shows its printed file first: a printed program
 * ({@code PROGRAM}) is a PROGRAM file, an app disk ({@code APP}) an APP file named for the app; the rest of what it holds is a list of files ({@code MEDIUM_FILES}). Copying and moving between the
 * internal disk and a bay is a read of one and a write of the other, and a write that does not fit changes nothing.
 */
public final class ComputerFiles {

    private static final String GRAPH = "G", TRANSIENT = "ComputerTransient";

    /** Marks a stack made only to run or edit an internal file: it never leaves the Computer and is discarded rather than dropped. */
    public static ItemStack markTransient(ItemStack stack) {
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(TRANSIENT, true));
        return stack;
    }

    public static boolean isTransient(ItemStack stack) {
        return !stack.isEmpty() && stack.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).contains(TRANSIENT);
    }

    private ComputerFiles() {
    }

    public static ComputerFile program(String name, String graph) {
        CompoundTag data = new CompoundTag();
        data.putString(GRAPH, graph);
        return new ComputerFile(ComputerFile.Kind.PROGRAM, name, data);
    }

    public static ComputerFile app(String id) {
        return new ComputerFile(ComputerFile.Kind.APP, id, new CompoundTag());
    }

    /** The program a PROGRAM file holds, empty for any other kind or a file that does not decode. */
    public static String graphOf(ComputerFile file) {
        if (file.kind() != ComputerFile.Kind.PROGRAM || !file.data().contains(GRAPH))
            return "";
        return file.data().getString(GRAPH);
    }

    /** The one file a medium holds, or null for a blank one. */
    @Nullable
    public static ComputerFile read(ItemStack medium) {
        if (medium.isEmpty())
            return null;
        String app = ComputerApps.idOf(medium);
        if (app != null)
            return app(app);
        String graph = medium.getOrDefault(FDataComponents.PROGRAM.get(), "");
        return graph.isEmpty() ? null : program(medium.getHoverName().getString(), graph);
    }

    /** The files on a medium beside its printed program or app. */
    public static java.util.List<ComputerFile> list(ItemStack medium) {
        java.util.List<ComputerFile> out = new java.util.ArrayList<>();
        for (CompoundTag t : medium.getOrDefault(FDataComponents.MEDIUM_FILES.get(), java.util.List.<CompoundTag>of())) {
            ComputerFile f = ComputerFile.load(t, null);
            if (f != null)
                out.add(f);
        }
        return out;
    }

    /** How many entries a medium holds: files and folders, and the printed program or app. */
    public static int entries(ItemStack medium) {
        int n = read(medium) == null ? 0 : 1;
        for (ComputerFile f : list(medium))
            n += f.fileCount() + f.folderCount();
        return n;
    }

    /** What a medium may hold, from its tag: 1, 4 or 8 entries; 0 for a thing that is no medium. */
    public static int capacity(ItemStack medium) {
        return medium.is(FTags.MEDIUM_FILES_8) ? 8 : medium.is(FTags.MEDIUM_FILES_4) ? 4 : medium.is(FTags.MEDIUM_FILES_1) ? 1 : 0;
    }

    /** Replaces the files on a medium; a medium with files is one of a kind (it cannot stack and be copied by the stack). */
    public static void setList(ItemStack medium, java.util.List<ComputerFile> files) {
        if (files.isEmpty()) {
            medium.remove(FDataComponents.MEDIUM_FILES.get());
            return;
        }
        medium.set(FDataComponents.MEDIUM_FILES.get(), files.stream().map(ComputerFile::save).toList());
        medium.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    /** Whether {@code medium} is a lone soft medium with nothing on it: a Floppy Disk or USB Drive a file may be written to. */
    public static boolean blank(ItemStack medium) {
        return medium.getCount() == 1 && medium.is(FTags.SOFT_CARDS) && read(medium) == null;
    }

    /** Writes {@code file} to a blank soft medium; false (nothing changed) if the medium is not blank or the file is of a kind it cannot take. */
    public static boolean write(ItemStack medium, ComputerFile file) {
        if (!blank(medium) || !file.fits() || entries(medium) >= capacity(medium))
            return false;
        switch (file.kind()) {
            case PROGRAM -> {
                String graph = graphOf(file);
                if (graph.isEmpty())
                    return false;
                medium.set(FDataComponents.PROGRAM.get(), graph);
                // as a printed card: one of a kind
                medium.set(DataComponents.MAX_STACK_SIZE, 1);
            }
            case APP -> {
                // an app disk holds the app and nothing else
                if (!ComputerApps.DISK_APPS.contains(file.name()) || !list(medium).isEmpty())
                    return false;
                medium.set(FDataComponents.APP.get(), file.name());
                medium.set(DataComponents.ITEM_NAME, Component.translatable("item.feedback.app." + file.name()));
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
