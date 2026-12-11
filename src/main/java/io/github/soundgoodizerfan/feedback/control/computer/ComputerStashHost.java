// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.control.computer.stash.StashHost;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** What stash sees of a Computer: its disk, bays, linked devices and running slot. Server only. */
final class ComputerStashHost implements StashHost {

    private final ComputerBlockEntity computer;

    ComputerStashHost(ComputerBlockEntity computer) {
        this.computer = computer;
    }

    @Override
    public List<ComputerFile> loadRoot() {
        ComputerStore.Entry entry = computer.diskEntry();
        return entry == null ? new ArrayList<>() : new ArrayList<>(entry.files());
    }

    @Override
    public boolean saveRoot(List<ComputerFile> root) {
        UUID disk = computer.disk();
        if (disk == null || !computer.store().setRoot(disk, root))
            return false;
        computer.changedFiles();
        return true;
    }

    @Override
    public boolean locked() {
        return computer.editingInternal();
    }

    @Override
    public int bays() {
        return ComputerBays.SIZE;
    }

    @Override
    public boolean hasMedium(int bay) {
        ItemStack s = computer.bays().getItem(bay);
        return !s.isEmpty() && !ComputerFiles.isTransient(s);
    }

    @Override
    @Nullable
    public ComputerFile medium(int bay) {
        return hasMedium(bay) ? ComputerFiles.read(computer.bays().getItem(bay)) : null;
    }

    @Override
    public boolean writeMedium(int bay, ComputerFile file) {
        if (!hasMedium(bay) || !ComputerFiles.write(computer.bays().getItem(bay), file))
            return false;
        computer.bays().setChanged();
        computer.log("copy", file.name());
        return true;
    }

    @Override
    public boolean eraseMedium(int bay) {
        ItemStack s = computer.bays().getItem(bay);
        ComputerFile f = medium(bay);
        if (f == null || !s.is(FTags.SOFT_CARDS))
            return false;
        if (f.kind() == ComputerFile.Kind.APP)
            computer.bays().setItem(bay, new ItemStack(FItems.FLOPPY_DISK.get()));
        else
            s.remove(FDataComponents.PROGRAM.get());
        computer.bays().setChanged();
        computer.log("erase", String.valueOf((char) ('A' + bay)));
        return true;
    }

    @Override
    public Map<String, List<ControllerCore.DeviceChannel>> devices() {
        return computer.powered() ? computer.core().devices() : Map.of();
    }

    @Override
    @Nullable
    public String read(String device, String channel) {
        return computer.powered() ? computer.core().readDevice(device, channel) : null;
    }

    @Override
    @Nullable
    public String write(String device, String channel, String value) {
        return computer.powered() ? computer.core().writeDevice(device, channel, value) : "device_gone";
    }

    @Override
    @Nullable
    public String run(String name, String graph) {
        return computer.startProgram(name, graph, null);
    }

    @Override
    public long clock() {
        return computer.getLevel() == null ? 0 : computer.getLevel().getGameTime();
    }
}
