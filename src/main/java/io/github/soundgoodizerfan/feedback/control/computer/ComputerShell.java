// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;

import io.github.soundgoodizerfan.feedback.control.computer.stash.Stash;
import io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The shell a Computer runs: the Terminal session (the lines it shows, the working folder, a followed command's live block), the autostart of
 * {@code /etc/rc} and the schedule. The block entity owns one and keeps only hardware (power, bays, controller); it forwards the Terminal calls here and
 * saves the session's lines and folder through {@link #term}, {@link #live} and {@link #cwd}.
 */
final class ComputerShell {

    final ComputerStashHost stashHost;
    private final ComputerBlockEntity host;
    private Stash stash, cronShell;
    /** What the Terminal shows: the lines of the session, then the live block of a followed command. */
    final java.util.ArrayList<Component> term = new java.util.ArrayList<>();
    java.util.List<Component> live = java.util.List.of();
    String followLine = "", termCwd = "/home";
    private final java.util.Map<String, Long> cronLast = new java.util.HashMap<>();

    ComputerShell(ComputerBlockEntity host) {
        this.host = host;
        this.stashHost = new ComputerStashHost(host);
    }

    java.util.List<Component> terminalLines() {
        return term;
    }

    public java.util.List<Component> liveLines() {
        return live;
    }

    public String terminalCwd() {
        return termCwd;
    }

    private Stash shell() {
        if (stash == null)
            stash = new Stash(stashHost);
        return stash;
    }

    void said(java.util.List<Component> lines) {
        term.addAll(lines);
        while (term.size() > ControlTuning.STASH_SCROLLBACK)
            term.remove(0);
    }

    void termChanged() {
        host.setChanged();
        net.minecraft.world.level.Level level = host.getLevel();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(host.getBlockPos(), host.getBlockState(), host.getBlockState(), 3);
    }

    /** The Terminal opened: a session starts, with the rc files run. */
    public void stashOpen() {
        if (host.getLevel() == null || host.getLevel().isClientSide || !host.powered())
            return;
        followLine = "";
        live = java.util.List.of();
        said(shell().startup());
        termCwd = shell().cwd();
        termChanged();
    }

    /** The player at the Terminal while a line they typed runs (eject needs someone to hand the medium to); null for the schedule and rc files. */
    @Nullable
    private ServerPlayer terminalPlayer;

    /** Runs one line a player typed in the Terminal. */
    public void stashLine(ServerPlayer player, String line) {
        terminalPlayer = player;
        try {
            stashLine(line);
        } finally {
            terminalPlayer = null;
        }
    }

    /** {@code eject} from the shell: the medium in a bay goes to the player at the Terminal; null when done, else a lang key tail. */
    @Nullable
    String stashEject(int bay) {
        if (bay < 0 || bay >= ComputerBays.SIZE || host.bays().getItem(bay).isEmpty())
            return "no_such";
        if (terminalPlayer == null)
            return "no_player";
        host.eject(bay, terminalPlayer);
        return null;
    }

    /** {@code edit path} typed in the Terminal: the file's text goes to the player's editor; a new file starts empty. */
    public void stashEdit(ServerPlayer player, String arg) {
        if (host.getLevel() == null || host.getLevel().isClientSide)
            return;
        var shell = shell();
        said(java.util.List.of(Component.literal(termCwd + " $ edit " + arg)));
        if (!host.powered()) {
            said(java.util.List.of(Component.translatable("gui.feedback.stash.unpowered")));
            termChanged();
            return;
        }
        if (arg.isEmpty()) {
            said(java.util.List.of(Component.translatable("gui.feedback.stash.err.usage", "edit")));
            termChanged();
            return;
        }
        String abs = shell.absolute(arg);
        var fs = new StashFs(stashHost);
        String text = "";
        boolean writable = !stashHost.locked();
        try {
            var st = fs.stat(abs);
            if (st != null) {
                text = fs.text(abs);
                writable &= st.writable();
            }
        } catch (StashFs.Err e) {
            said(java.util.List.of(Component.translatable("gui.feedback.stash.err." + e.key, "edit", e.arg)));
            termChanged();
            return;
        }
        termChanged();
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new ComputerEditPayload.Open(abs, text, writable));
    }

    /** A folder of the stash filesystem for the file manager: its path and one row per entry, the type letter then the name. */
    record DirRows(String path, java.util.List<String> rows) {
    }

    DirRows stashList(String path) {
        if (host.getLevel() == null || host.getLevel().isClientSide || !host.powered())
            return new DirRows("", java.util.List.of());
        var fs = new StashFs(stashHost);
        try {
            String abs = StashFs.resolve("/", path);
            java.util.List<String> rows = new java.util.ArrayList<>();
            for (String name : fs.list(abs)) {
                if (rows.size() >= ControlTuning.STASH_GLOB_MAX)
                    break;
                var st = fs.stat(abs.equals("/") ? "/" + name : abs + "/" + name);
                rows.add((st == null ? '?' : st.type()) + name);
            }
            return new DirRows(abs, rows);
        } catch (StashFs.Err e) {
            return new DirRows("", java.util.List.of());
        }
    }

    /** The editor writes {@code text} to {@code path}; empty when it went through, else the message. */
    String stashSave(String path, String text) {
        if (host.getLevel() == null || host.getLevel().isClientSide || !host.powered())
            return Component.translatable("gui.feedback.stash.unpowered").getString();
        var fs = new StashFs(stashHost);
        try {
            fs.write(path, text, false);
            if (!fs.commit())
                throw new StashFs.Err("disk_full", path);
        } catch (StashFs.Err e) {
            return Component.translatable("gui.feedback.stash.err." + e.key, "zepto", e.arg).getString();
        }
        return "";
    }

    /** Runs one line typed in the Terminal. */
    public void stashLine(String line) {
        if (host.getLevel() == null || host.getLevel().isClientSide)
            return;
        if (!host.powered()) {
            said(java.util.List.of(Component.translatable("gui.feedback.stash.unpowered")));
            termChanged();
            return;
        }
        var sh = shell();
        said(java.util.List.of(Component.literal(termCwd + " $ " + line)));
        var result = sh.run(line);
        said(result.lines());
        if (result.clear())
            term.clear();
        followLine = result.follow() == null ? "" : result.follow();
        live = java.util.List.of();
        termCwd = sh.cwd();
        refreshLive();
        termChanged();
    }

    public Stash.Completion stashComplete(String line) {
        return powered() ? shell().complete(line)
                : new Stash.Completion(line, java.util.List.of());
    }

    public void stashStop() {
        followLine = "";
        live = java.util.List.of();
        termChanged();
    }

    void refreshLive() {
        if (followLine.isEmpty() || !host.powered()) {
            live = java.util.List.of();
            return;
        }
        String cwd = shell().cwd();
        var lines = shell().run(followLine).lines();
        live = lines.subList(0, Math.min(lines.size(), 30));
        // a followed command only looks: it never moves the session
        termCwd = cwd;
    }

    /** Starts the lines of {@code /etc/rc} (the first {@code STASH_RC_LINES}) as jobs, each time the Computer gets power or loads. */
    void autostart() {
        if (cronShell == null)
            cronShell = new Stash(stashHost);
        cronShell.detach();
        for (String line : Stash.rc(stashHost)) {
            cronShell.run(line);
            if (cronShell.status() != 0)
                host.log("cron_fail", line);
        }
    }

    /** The schedule: crontab lines whose period has passed run, a couple a pass, only while the Computer is powered. */
    void cron() {
        var due = Stash.crontab(stashHost);
        long now = host.getLevel().getGameTime();
        cronLast.keySet().removeIf(k -> due.stream().noneMatch(d -> d.getValue().equals(k)));
        if (cronShell == null)
            cronShell = new Stash(stashHost);
        cronShell.detach();
        int ran = 0;
        for (var line : due) {
            long last = cronLast.computeIfAbsent(line.getValue(), k -> now);
            if (now - last < line.getKey() || ran >= ControlTuning.CRON_PER_PASS)
                continue;
            cronLast.put(line.getValue(), now);
            ran++;
            cronShell.run(line.getValue());
            if (cronShell.status() != 0)
                host.log("cron_fail", line.getValue());
        }
    }
}
