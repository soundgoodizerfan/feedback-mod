// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.stash.StashHost;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** What stash sees of a Computer: its disk, bays, linked devices and jobs. Server only. */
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
    public MediumFiles loadMedium(int bay) {
        if (!hasMedium(bay))
            return null;
        ItemStack s = computer.bays().getItem(bay);
        return new MediumFiles(ComputerFiles.read(s), ComputerFiles.list(s), ComputerFiles.capacity(s), s.getCount() == 1 && s.is(FTags.SOFT_CARDS));
    }

    @Override
    public boolean saveMedium(int bay, @Nullable ComputerFile printed, List<ComputerFile> files) {
        MediumFiles now = loadMedium(bay);
        ItemStack s = computer.bays().getItem(bay);
        if (now == null || !now.soft() || files.size() > 0 && ComputerFiles.capacity(s) == 0)
            return false;
        if (printed == null && now.printed() != null) {
            if (now.printed().kind() == ComputerFile.Kind.APP) {
                s.remove(FDataComponents.APP.get());
                s.remove(net.minecraft.core.component.DataComponents.ITEM_NAME);
            } else {
                s.remove(FDataComponents.PROGRAM.get());
            }
            computer.log("erase", String.valueOf((char) ('A' + bay)));
        }
        ComputerFiles.setList(s, files);
        if (printed != null && now.printed() == null && !ComputerFiles.write(s, printed))
            return false;
        computer.bays().setChanged();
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
    public RunResult run(String name, String graph, List<String> args, boolean wait) {
        if (!computer.powered())
            return new RunResult("device_gone", 0, List.of(), false, null);
        ControllerCore core = computer.core();
        var started = core.startJob(name, graph, args);
        if (started.error() != null)
            return new RunResult(started.error(), 0, List.of(), false, null);
        var job = started.job();
        computer.log("run", name);
        if (!wait)
            return new RunResult(null, job.id, List.of(), true, null);
        core.runJobNow(job, ControlTuning.STASH_RUN_TICKS);
        List<String> out = core.takeOutput(job);
        if (!job.finished())
            return new RunResult(null, job.id, out, true, null);
        var why = job.stopReason();
        core.stopJob(job.id);
        return new RunResult(null, job.id, out, false, why == null ? null
                : net.minecraft.network.chat.Component.translatable(io.github.soundgoodizerfan.feedback.control.feedtape.Diag.PREFIX + why.key(), why.text()));
    }

    @Override
    public List<JobInfo> jobs() {
        List<JobInfo> out = new ArrayList<>();
        for (var j : computer.core().jobs())
            if (!j.finished())
                out.add(new JobInfo(j.id, j.name));
        return out;
    }

    @Override
    public boolean kill(int id) {
        return computer.core().stopJob(id);
    }

    @Override
    public List<String> monitor(int job) {
        ControllerCore core = computer.core();
        var j = core.jobOrFirst(job);
        if (j == null)
            return List.of();
        List<String> out = new ArrayList<>();
        out.add("[" + j.id + "] " + j.name);
        core.jobGlobals(j.id).forEach((k, v) -> out.add(k + " = " + v));
        for (var l : core.jobLines(j.id))
            out.add(io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText.line(l).getString());
        return out;
    }

    @Override
    public void monitorJob(int job) {
        computer.monitorJob = job;
    }

    @Override
    public List<String> links() {
        var names = computer.core().linkNames();
        List<String> out = new ArrayList<>();
        for (var ref : computer.getNodeLinks())
            out.add(names.getOrDefault(ref, "?") + "  " + ref.pos().getX() + "," + ref.pos().getY() + "," + ref.pos().getZ());
        java.util.Collections.sort(out);
        return out;
    }

    @Override
    @Nullable
    public String renameLink(String from, String to) {
        if (!LinkRenamePayload.valid(to) || to.isEmpty())
            return "bad_name";
        var names = computer.core().linkNames();
        for (var ref : computer.getNodeLinks())
            if (from.equals(names.get(ref)) && computer.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
                io.github.soundgoodizerfan.feedback.control.data.DataLinkStore.rename(level, computer.getNodeRef(), ref, to);
                return null;
            }
        return "no_such";
    }

    @Override
    @Nullable
    public String eject(int bay) {
        return computer.stashEject(bay);
    }

    @Override
    public Map<String, String> settings() {
        ComputerSettings s = computer.settings();
        Map<String, String> out = new java.util.LinkedHashMap<>();
        out.put("phosphor", s.phosphor().name().toLowerCase(java.util.Locale.ROOT));
        String[] flags = {"scanlines", "glow", "band", "boot"};
        for (int i = 0; i < flags.length; i++)
            out.put(flags[i], s.flag(i) ? "on" : "off");
        return out;
    }

    @Override
    @Nullable
    public String set(String key, String value) {
        ComputerSettings s = computer.settings();
        if (key.equals("phosphor")) {
            for (var p : ComputerSettings.Phosphor.values())
                if (p.name().equalsIgnoreCase(value)) {
                    computer.setSettings(s.with(p));
                    return null;
                }
            return "bad_setting";
        }
        int bit = List.of("scanlines", "glow", "band", "boot").indexOf(key);
        if (bit < 0 || !value.equals("on") && !value.equals("off"))
            return "bad_setting";
        if (s.flag(bit) != value.equals("on"))
            computer.setSettings(s.toggled(bit));
        return null;
    }

    @Override
    public boolean hasApp(String id) {
        return computer.hasApp(id);
    }

    @Override
    public long clock() {
        return computer.getLevel() == null ? 0 : computer.getLevel().getGameTime();
    }
}
