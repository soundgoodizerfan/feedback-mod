// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import org.jetbrains.annotations.Nullable;

/**
 * One file on a Computer's internal disk or a removable medium: a kind (a program graph, an app id, a note), a name and its payload.
 * Everything a Computer keeps is a file; capacity counts files, and a hard byte cap per file ({@link ControlTuning#FILE_MAX_BYTES}) is
 * checked when one is written to a medium, because removable media carry their files in an item component and an oversized
 * component would book-ban the player carrying it.
 */
public record ComputerFile(Kind kind, String name, CompoundTag data) {

    public enum Kind {
        /** What the Programmer makes and a Controller runs: a {@code String}. */
        PROGRAM,
        /** An app the desktop runs: the id of a {@code ComputerApps} app. */
        APP,
        /** Text. */
        NOTE,
        /** A folder: its {@code data} holds a {@code Files} list of child files, saved as files are. */
        FOLDER
    }

    private static final String KIND = "K", NAME = "N", DATA = "D", FILES = "Files";

    /** A folder holding {@code children}. */
    public static ComputerFile folder(String name, java.util.List<ComputerFile> children) {
        CompoundTag data = new CompoundTag();
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (ComputerFile c : children)
            list.add(c.save());
        data.put(FILES, list);
        return new ComputerFile(Kind.FOLDER, name, data);
    }

    /** The files in a folder (empty for any other kind). */
    public java.util.List<ComputerFile> children() {
        java.util.List<ComputerFile> out = new java.util.ArrayList<>();
        if (kind == Kind.FOLDER)
            for (net.minecraft.nbt.Tag t : data.getList(FILES, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                ComputerFile f = load((CompoundTag) t, null);
                if (f != null)
                    out.add(f);
            }
        return out;
    }

    /** Files that are not folders, here and below: what a disk's capacity counts. */
    public int fileCount() {
        if (kind != Kind.FOLDER)
            return 1;
        int n = 0;
        for (ComputerFile c : children())
            n += c.fileCount();
        return n;
    }

    /** Folders here and below, this one included if it is one. */
    public int folderCount() {
        if (kind != Kind.FOLDER)
            return 0;
        int n = 1;
        for (ComputerFile c : children())
            n += c.folderCount();
        return n;
    }

    public ComputerFile {
        if (name.length() > ControlTuning.FILE_NAME_MAX)
            name = name.substring(0, ControlTuning.FILE_NAME_MAX);
    }

    /** How much space the file takes: the size of its saved form. */
    public int bytes() {
        try (java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            NbtIo.writeCompressed(save(), out);
            return out.size();
        } catch (java.io.IOException e) {
            return Integer.MAX_VALUE;
        }
    }

    /** Whether the file is small enough to be written to a medium at all. */
    public boolean fits() {
        if (kind == Kind.FOLDER) {
            for (ComputerFile c : children())
                if (!c.fits())
                    return false;
            return true;
        }
        return bytes() <= ControlTuning.FILE_MAX_BYTES;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByte(KIND, (byte) kind.ordinal());
        tag.putString(NAME, name);
        tag.put(DATA, data.copy());
        return tag;
    }

    @Nullable
    public static ComputerFile load(CompoundTag tag, HolderLookup.Provider registries) {
        int k = tag.getByte(KIND);
        if (k < 0 || k >= Kind.values().length)
            return null;
        return new ComputerFile(Kind.values()[k], tag.getString(NAME), tag.getCompound(DATA).copy());
    }
}
