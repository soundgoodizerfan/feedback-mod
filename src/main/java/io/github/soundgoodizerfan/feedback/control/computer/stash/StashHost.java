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

    /** What a medium holds: its printed program or app (null for none), the files on it, how many entries it may hold and whether it can be written. */
    record MediumFiles(@Nullable ComputerFile printed, List<ComputerFile> files, int capacity, boolean soft) {
    }

    /** The files of the medium in a bay, or null when there is none. */
    @Nullable
    MediumFiles loadMedium(int bay);

    /** Writes a medium's files back: {@code printed} null erases the printed file (soft media only), an app is written to an empty medium. False (nothing changed) if it will not take it. */
    boolean saveMedium(int bay, @Nullable ComputerFile printed, List<ComputerFile> files);

    /** The linked devices by name with their channels. */
    Map<String, List<ControllerCore.DeviceChannel>> devices();

    @Nullable
    String read(String device, String channel);

    /** Null when written, else a lang key tail. */
    @Nullable
    String write(String device, String channel, String value);

    /** One program a run started: the number it goes by and its name. */
    record JobInfo(int id, String name) {
    }

    /**
     * What a run came to: {@code error} is a lang key tail when nothing started; else the program is job {@code job}, the lines it printed
     * while the shell waited are in {@code out}, {@code running} says it goes on in the background, {@code stop} is why it ended badly.
     */
    record RunResult(@Nullable String error, int job, List<String> out, boolean running, @Nullable net.minecraft.network.chat.Component stop) {
    }

    /** Starts a program file as a job with {@code args} for its {@code argv}; with {@code wait} the shell waits for its output a while first. */
    RunResult run(String name, String graph, List<String> args, boolean wait);

    /** The jobs still running. */
    List<JobInfo> jobs();

    /** Ends a job; false if there is none by that number. */
    boolean kill(int id);

    /** The Computer's clock in ticks. */
    long clock();
}
