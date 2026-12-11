// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer.stash;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerFile;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;

import org.jetbrains.annotations.Nullable;

/**
 * Everything the shell asks of the Computer around it, so the shell itself is plain Java: the internal disk, the bays, the linked
 * devices and the one running slot. Server side only.
 */
public interface StashHost {

    /** A copy of the internal disk's root. */
    List<ComputerFile> loadRoot();

    /** Writes the root back; false (nothing changed) when it does not fit the disk. */
    boolean saveRoot(List<ComputerFile> root);

    /** Whether the disk's root may not change now (a file of it is open in the editor, whose handle is its place in the root). */
    boolean locked();

    int bays();

    boolean hasMedium(int bay);

    /** The one file a medium holds, or null for a blank one. */
    @Nullable
    ComputerFile medium(int bay);

    /** Writes a file to a blank soft medium; false (nothing changed) if it will not take it. */
    boolean writeMedium(int bay, ComputerFile file);

    /** Wipes the medium's file, leaving a blank medium; false if there is nothing to wipe. */
    boolean eraseMedium(int bay);

    /** The linked devices by name with their channels. */
    Map<String, List<ControllerCore.DeviceChannel>> devices();

    @Nullable
    String read(String device, String channel);

    /** Null when written, else a lang key tail. */
    @Nullable
    String write(String device, String channel, String value);

    /** Starts a program file in the running slot; null when started, else a lang key tail saying why not. */
    @Nullable
    String run(String name, String graph);

    /** The Computer's clock in ticks. */
    long clock();
}
