// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerHost;
import io.github.soundgoodizerfan.feedback.control.programmer.EmbeddedProgrammer;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerProvider;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Computer: an Electric Programmer and an Electric Controller in one block. It has two slots. The Controller slot (a medium put in by
 * hand) holds the program it runs; the Programmer's own slot (opened with an empty hand) is where a program is written, printed or, on a
 * Floppy Disk or USB Drive, erased and written again. Move the finished medium from one to the other. Powered as an electrical sink; the
 * Programmer works without power, the Controller only runs while the line delivers.
 */
public class ComputerBlockEntity extends ElectricNode implements ControllerHost, ProgrammerProvider, net.minecraft.world.MenuProvider,
        io.github.soundgoodizerfan.feedback.control.endernet.Packets.Node {

    private final ControllerCore core = new ControllerCore(this, this::powered, stack -> false).withCircuitSlot(true).builtInCircuit().withEndernet().withUsb().withColour().sizeCap(this::vehicleCap);
    private final EmbeddedProgrammer programmer = new EmbeddedProgrammer(this, this::takesMedium);
    private final ComputerBays bays = new ComputerBays(this::setChanged, this::takesMedium);

    /**
     * Whether a medium may sit in a bay or the editor: a Floppy Disk, a USB Drive once a USB port is fitted, or the card the
     * Computer itself made from an internal file. Not a Punch Card or a Memory Board, which an electric Controller reads.
     */
    public boolean takesMedium(net.minecraft.world.item.ItemStack stack) {
        return stack.is(FTags.COMPUTER_CARDS) || stack.is(FTags.PORT_CARDS) && core.usbPort() || ComputerFiles.isTransient(stack);
    }
    /** Whether a file of the internal disk is open in the editor (its place in the root is its handle, so the root may not change). */
    boolean editingInternal() {
        return editorDrive >= EDIT_INTERNAL;
    }

    /** The bay the medium in the editor came from, or -1. */
    private int editorDrive = -1;
    /** Who has it open in the editor; not saved (a medium left in the editor over a restart goes back to its bay when the next desktop opens). */
    private java.util.UUID editorOwner;
    /** Open desktops; the block entity pushes a fresh state to clients every half second while any is. */
    private int watchers;
    /** The running program's top-level variables as text, and its messages, as the server sent them; for the monitor. */
    private java.util.Map<String, String> globals = java.util.Map.of();
    private java.util.List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> lines = java.util.List.of();
    /** What the program calls each link, as the server sent it; for the Links window. */
    private java.util.Map<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef, String> linkNames = java.util.Map.of();
    /** Whether the cable was delivering at the last push; for the desktop's power lamp (the client does not simulate it). */
    private boolean poweredSeen;
    private ComputerSettings settings = ComputerSettings.DEFAULT;
    /** The Notes app's text, the arcade's best scores (longest snake, fastest mine field in seconds, 0 for none). */
    private String notes = "";
    private int snakeBest, minesBest, pongBest, breakoutBest, twentyBest, cratesBest, solitaireBest, blackjackBest;
    /** The cable's figures at the last push, for the Power app. */
    private float packetSeen, ampsSeen, wantedSeen;
    private VoltageBand bandSeen = VoltageBand.LV;
    private boolean lastPowered;
    /** Whether {@code /etc/rc} has run since the Computer last got power or loaded. */
    private boolean rcRan;
    /** The job the Monitor shows (0: the first); set by {@code monitor N} and the Monitor window. */
    int monitorJob;

    /** One console line: the time of day it happened, a message key and its argument. */
    public record LogEntry(long time, String key, String arg) {
    }

    public static final int LOG_MAX = 48, NOTES_MAX = 2000;
    private final java.util.ArrayList<LogEntry> log = new java.util.ArrayList<>();

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.COMPUTER.get(), pos, state);
        core.events(this::log);
        core.jobSay(line -> {
            said(java.util.List.of(line));
            termChanged();
        });
    }

    // --- stash, the shell in the Terminal ----------------------------------------------------------

    private final ComputerStashHost stashHost = new ComputerStashHost(this);
    private io.github.soundgoodizerfan.feedback.control.computer.stash.Stash stash, cronShell;
    /** What the Terminal shows: the lines of the session, then the live block of a followed command. */
    private final java.util.ArrayList<Component> term = new java.util.ArrayList<>();
    private java.util.List<Component> live = java.util.List.of();
    private String followLine = "", termCwd = "/home";
    private final java.util.Map<String, Long> cronLast = new java.util.HashMap<>();

    public java.util.List<Component> terminalLines() {
        return term;
    }

    public java.util.List<Component> liveLines() {
        return live;
    }

    public String terminalCwd() {
        return termCwd;
    }

    private io.github.soundgoodizerfan.feedback.control.computer.stash.Stash shell() {
        if (stash == null)
            stash = new io.github.soundgoodizerfan.feedback.control.computer.stash.Stash(stashHost);
        return stash;
    }

    private void said(java.util.List<Component> lines) {
        term.addAll(lines);
        while (term.size() > ControlTuning.STASH_SCROLLBACK)
            term.remove(0);
    }

    private void termChanged() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** The Terminal opened: a session starts, with the rc files run. */
    public void stashOpen() {
        if (level == null || level.isClientSide || !powered())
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
        if (bay < 0 || bay >= ComputerBays.SIZE || bays.getItem(bay).isEmpty())
            return "no_such";
        if (terminalPlayer == null)
            return "no_player";
        eject(bay, terminalPlayer);
        return null;
    }

    /** {@code edit path} typed in the Terminal: the file's text goes to the player's editor; a new file starts empty. */
    public void stashEdit(ServerPlayer player, String arg) {
        if (level == null || level.isClientSide)
            return;
        var shell = shell();
        said(java.util.List.of(Component.literal(termCwd + " $ edit " + arg)));
        if (!powered()) {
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
        var fs = new io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs(stashHost);
        String text = "";
        boolean writable = !stashHost.locked();
        try {
            var st = fs.stat(abs);
            if (st != null) {
                text = fs.text(abs);
                writable &= st.writable();
            }
        } catch (io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs.Err e) {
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
        if (level == null || level.isClientSide || !powered())
            return new DirRows("", java.util.List.of());
        var fs = new io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs(stashHost);
        try {
            String abs = io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs.resolve("/", path);
            java.util.List<String> rows = new java.util.ArrayList<>();
            for (String name : fs.list(abs)) {
                if (rows.size() >= io.github.soundgoodizerfan.feedback.control.ControlTuning.STASH_GLOB_MAX)
                    break;
                var st = fs.stat(abs.equals("/") ? "/" + name : abs + "/" + name);
                rows.add((st == null ? '?' : st.type()) + name);
            }
            return new DirRows(abs, rows);
        } catch (io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs.Err e) {
            return new DirRows("", java.util.List.of());
        }
    }

    /** The editor writes {@code text} to {@code path}; empty when it went through, else the message. */
    String stashSave(String path, String text) {
        if (level == null || level.isClientSide || !powered())
            return Component.translatable("gui.feedback.stash.unpowered").getString();
        var fs = new io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs(stashHost);
        try {
            fs.write(path, text, false);
            if (!fs.commit())
                throw new io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs.Err("disk_full", path);
        } catch (io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs.Err e) {
            return Component.translatable("gui.feedback.stash.err." + e.key, "zepto", e.arg).getString();
        }
        return "";
    }

    /** Runs one line typed in the Terminal. */
    public void stashLine(String line) {
        if (level == null || level.isClientSide)
            return;
        if (!powered()) {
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

    public io.github.soundgoodizerfan.feedback.control.computer.stash.Stash.Completion stashComplete(String line) {
        return powered() ? shell().complete(line)
                : new io.github.soundgoodizerfan.feedback.control.computer.stash.Stash.Completion(line, java.util.List.of());
    }

    public void stashStop() {
        followLine = "";
        live = java.util.List.of();
        termChanged();
    }

    private void refreshLive() {
        if (followLine.isEmpty() || !powered()) {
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
    private void autostart() {
        if (cronShell == null)
            cronShell = new io.github.soundgoodizerfan.feedback.control.computer.stash.Stash(stashHost);
        cronShell.detach();
        for (String line : io.github.soundgoodizerfan.feedback.control.computer.stash.Stash.rc(stashHost)) {
            cronShell.run(line);
            if (cronShell.status() != 0)
                log("cron_fail", line);
        }
    }

    /** The schedule: crontab lines whose period has passed run, a couple a pass, only while the Computer is powered. */
    private void cron() {
        var due = io.github.soundgoodizerfan.feedback.control.computer.stash.Stash.crontab(stashHost);
        long now = level.getGameTime();
        cronLast.keySet().removeIf(k -> due.stream().noneMatch(d -> d.getValue().equals(k)));
        if (cronShell == null)
            cronShell = new io.github.soundgoodizerfan.feedback.control.computer.stash.Stash(stashHost);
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
                log("cron_fail", line.getValue());
        }
    }

    // --- the console, notes, scores, power ----------------------------------------------------

    /** Adds a line to the console. */
    public void log(String key, String arg) {
        if (level == null || level.isClientSide)
            return;
        if (log.size() >= LOG_MAX)
            log.remove(0);
        log.add(new LogEntry(level.getDayTime(), key, arg));
        setChanged();
    }

    /** Whether the app runs: it is installed and no variant ahead of it in its job is ({@link ComputerApps#runs}). */
    public boolean hasApp(String id) {
        return ComputerApps.runs(id, this::holdsApp);
    }

    /** Whether the app is on the Computer at all: a disk with it in a bay, or its file on the internal disk. */
    public boolean holdsApp(String id) {
        if (ComputerApps.installed(bays, ComputerBays.SIZE, id))
            return true;
        for (FileInfo f : internalInfo)
            if (f.kind() == ComputerFile.Kind.APP && f.name().equals(id))
                return true;
        return false;
    }

    /** Whether a colour screen is fitted: the Desktop draws in its theme's full palette. */
    public boolean colourScreen() {
        return core.colourScreen();
    }

    public java.util.List<LogEntry> logEntries() {
        return log;
    }

    public String notes() {
        return notes;
    }

    /** The Notes text from a client: cut to length and cleaned of control characters other than a newline. */
    public void setNotes(String text) {
        if (!hasApp("notes"))
            return;
        StringBuilder clean = new StringBuilder();
        for (int i = 0; i < text.length() && clean.length() < NOTES_MAX; i++) {
            char c = text.charAt(i);
            if (c == '\n' || c >= 32 && c != 127)
                clean.append(c);
        }
        notes = clean.toString();
        setChanged();
    }

    public int snakeBest() {
        return snakeBest;
    }

    public int minesBest() {
        return minesBest;
    }

    /** The longest Pong rally the Cabinet has seen. */
    public int pongBest() {
        return pongBest;
    }

    /** The most bricks the Cabinet's Breakout has cleared in one game. */
    public int breakoutBest() {
        return breakoutBest;
    }

    /** The highest 2048 total the Puzzle Hall has seen. */
    public int twentyBest() {
        return twentyBest;
    }

    /** The most crate rooms the Puzzle Hall has seen cleared in one run. */
    public int cratesBest() {
        return cratesBest;
    }

    /** The most cards the Card Table's solitaire has sent to the foundations in one deal. */
    public int solitaireBest() {
        return solitaireBest;
    }

    /** The most chips the Card Table's blackjack has held. */
    public int blackjackBest() {
        return blackjackBest;
    }

    /** A finished game: snake is better higher, mines (seconds) better lower. Clamped; purely a bragging figure. */
    public void score(int game, int value) {
        if (!hasApp("arcade") && !hasApp("cabinet") && !hasApp("puzzlehall") && !hasApp("cardtable"))
            return;
        if (game == 0 && value > snakeBest)
            snakeBest = Math.min(value, 9999);
        else if (game == 1 && value > 0 && (minesBest == 0 || value < minesBest))
            minesBest = Math.min(value, 99999);
        else if (game == 2 && value > pongBest)
            pongBest = Math.min(value, 9999);
        else if (game == 3 && value > breakoutBest)
            breakoutBest = Math.min(value, 9999);
        else if (game == 4 && value > twentyBest)
            twentyBest = Math.min(value, 999999);
        else if (game == 5 && value > cratesBest)
            cratesBest = Math.min(value, 99);
        else if (game == 6 && value > solitaireBest)
            solitaireBest = Math.min(value, 52);
        else if (game == 7 && value > blackjackBest)
            blackjackBest = Math.min(value, 9999);
        else
            return;
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Eu in the packet the machine received at the last sync, after cable loss. */
    public float packetSeen() {
        return packetSeen;
    }

    /** The band the machine was fed at the last sync. */
    public VoltageBand bandSeen() {
        return bandSeen;
    }

    public float ampsSeen() {
        return ampsSeen;
    }

    public float wantedSeen() {
        return wantedSeen;
    }

    /** Copies the program in bay {@code drive} onto a blank soft medium (Floppy, USB) in another bay. */
    public void copy(int drive, ServerPlayer player) {
        if (!copyable(drive))
            return;
        for (int i = 0; i < ComputerBays.SIZE; i++)
            if (i != drive && blank(bays.getItem(i))) {
                write(drive, i);
                return;
            }
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("gui.feedback.computer.no_blank"));
    }

    /** Copies the program in bay {@code source} onto the blank soft medium in bay {@code target}: the Files app's drag, with the Library disk in. */
    public void copyTo(int source, int target, ServerPlayer player) {
        if (!copyable(source) || target < 0 || target >= ComputerBays.SIZE || target == source)
            return;
        if (blank(bays.getItem(target)))
            write(source, target);
        else
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("gui.feedback.computer.no_blank_there", String.valueOf((char) ('A' + target))));
    }

    /** Wipes the program from the medium in bay {@code drive}, leaving it blank to be written again. */
    public void erase(int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE || bays.getItem(drive).isEmpty() || ComputerApps.isApp(bays.getItem(drive)))
            return;
        bays.getItem(drive).remove(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get());
        bays.setChanged();
        log("erase", String.valueOf((char) ('A' + drive)));
    }

    /** Whether bay {@code drive} holds a program medium with something written on it. */
    private boolean copyable(int drive) {
        return drive >= 0 && drive < ComputerBays.SIZE && !bays.getItem(drive).isEmpty() && !ComputerApps.isApp(bays.getItem(drive))
                && !bays.getItem(drive).getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), "").isEmpty();
    }

    /** A lone Floppy or USB drive with nothing on it. */
    private static boolean blank(ItemStack target) {
        return target.getCount() == 1 && target.is(FTags.SOFT_CARDS) && !ComputerApps.isApp(target) && target.getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), "").isEmpty();
    }

    private void write(int source, int target) {
        var graph = bays.getItem(source).getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), "");
        ItemStack medium = bays.getItem(target);
        medium.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), graph);
        // as a printed card: one of a kind
        medium.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        bays.setChanged();
        log("copy", String.valueOf((char) ('A' + source)));
    }

    @Override
    public int getMaxNodeLinks() {
        return core().maxLinks();
    }

    @Override
    public ControllerCore core() {
        return core;
    }

    public ComputerBays bays() {
        return bays;
    }

    public java.util.Map<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef, String> linkNames() {
        return linkNames;
    }

    public java.util.Map<String, String> globals() {
        return globals;
    }

    public java.util.List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> lines() {
        return lines;
    }

    /** A sensor data-linked to this Computer, read whether or not a program uses it: where it is, what it reads and its last figure. */
    public record Attached(io.github.soundgoodizerfan.feedback.control.data.DataNodeRef ref, io.github.soundgoodizerfan.feedback.instrument.Quantity quantity, int channel, float value) {
    }

    private java.util.List<Attached> attached = java.util.List.of();

    /** The sensors linked straight to this Computer, as last pushed; the Scope, Monitor and Diagram apps show them with no program running. */
    public java.util.List<Attached> attached() {
        return attached;
    }

    private java.util.List<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> flightSensors = java.util.List.of();

    /**
     * The Flight Sensors this Computer reaches, whether mounted on it or connected by a data connector or link, as last pushed.
     * Listed whatever their reading is: a faint reading is no figure in {@link #attached()}, but the Diagram app needs no figure.
     */
    public java.util.List<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> flightSensors() {
        return flightSensors;
    }

    private java.util.List<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> readFlightSensors() {
        if (level == null || !powered())
            return java.util.List.of();
        java.util.List<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> out = new java.util.ArrayList<>();
        for (var hit : core.bindings())
            if (hit.node() instanceof io.github.soundgoodizerfan.feedback.fitting.mount.Mount mount
                    && mount.instrument() instanceof io.github.soundgoodizerfan.feedback.vehicle.FlightSensorItem)
                out.add(hit.ref());
        out.sort(java.util.Comparator.naturalOrder());
        return out;
    }

    /** Reads every sensor linked to this Computer, as the program's reads would (wire, noise); only a powered Computer reads. */
    private java.util.List<Attached> readAttached() {
        if (level == null || !powered())
            return java.util.List.of();
        java.util.List<Attached> out = new java.util.ArrayList<>();
        for (var hit : core.bindings()) {
            if (out.size() >= ControlTuning.ATTACHED_MAX)
                break;
            for (var signal : hit.spec().reads()) {
                var q = io.github.soundgoodizerfan.feedback.control.data.Signals.quantity(signal);
                if (q == null)
                    continue;
                int channel = hit.node() instanceof io.github.soundgoodizerfan.feedback.control.ChannelSource source ? source.defaultChannel() : 0;
                float value = core.readOne(hit.node(), signal, channel);
                if (!Float.isNaN(value))
                    out.add(new Attached(hit.ref(), q, channel, value));
            }
        }
        out.sort(java.util.Comparator.comparing(Attached::ref));
        return out;
    }

    public ComputerSettings settings() {
        return settings;
    }

    public void setSettings(ComputerSettings settings) {
        this.settings = settings;
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Whether a medium is open in the editor window. */
    public boolean editing() {
        return editorDrive >= 0;
    }

    /** A file on the internal disk open in the editor, as an {@code editorDrive} of this much plus its index (a bay is 0 to 3). */
    private static final int EDIT_INTERNAL = 100;

    /** The power state as of the last push to an open desktop. */
    public boolean poweredSeen() {
        return poweredSeen;
    }

    public boolean powered() {
        return ElectricRules.rate(getPacketEu(), getAmps(), getWantedAmps(), ratedBand()) >= 0.5f;
    }

    /** How many desktops are open on this Computer. */
    public int watching() {
        return watchers;
    }

    public void watch(int delta) {
        if (delta > 0 && level != null && !level.isClientSide)
            changedFiles();
        watchers = Math.max(0, watchers + delta);
        if (watchers == 0) {
            followLine = "";
            live = java.util.List.of();
        }
    }

    /** Whether this block rides in a vehicle (a Sable body): then it is an autopilot host and its circuit sets the program size. */
    private boolean riding() {
        return level != null && dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(this) != null;
    }

    private int vehicleCap() {
        return riding() ? core.vehicleSize() : -1;
    }

    // --- endernet: the Network app ------------------------------------------------------------------------------

    /** What the Network app shows: the pair's state, and the nodes on its far side as of the last refresh (server list, mirrored to the client in the update tag). */
    public record NetState(int pair, int distance, int dx, int dz, String pairTail, int channels, java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Endernet.Entry> entries) {
        public static final NetState NONE = new NetState(0, 0, 0, 0, "", 0, java.util.List.of());
    }

    private NetState netState = NetState.NONE;

    public NetState net() {
        return netState;
    }

    @Override
    @Nullable
    public java.util.UUID pairId() {
        return core.endernetPair();
    }

    @Override
    public boolean live() {
        return core.endernetPair() != null && !isRemoved() && powered();
    }

    private void refreshNet() {
        java.util.UUID pair = core.endernetPair();
        directory = pair == null ? java.util.List.of() : io.github.soundgoodizerfan.feedback.control.endernet.Packets.directory(this);
        if (pair == null) {
            netState = NetState.NONE;
            return;
        }
        String tail = pair.toString().substring(0, 8);
        var far = io.github.soundgoodizerfan.feedback.control.endernet.Endernet.partner(this).orElse(null);
        if (far == null) {
            // dark (unpowered here), or the far end is away: the book still knows where it stands
            var end = io.github.soundgoodizerfan.feedback.machine.ender.PairBook.get(level.getServer()).partner(pair, level.dimension(), worldPosition);
            int dx = end == null ? 0 : end.pos().getX() - worldPosition.getX(), dz = end == null ? 0 : end.pos().getZ() - worldPosition.getZ();
            netState = new NetState(powered() ? 2 : 1, end == null ? 0 : (int) Math.sqrt(end.pos().distSqr(worldPosition)), dx, dz, tail, core.endernetChannels(), java.util.List.of());
            return;
        }
        var list = io.github.soundgoodizerfan.feedback.control.endernet.Endernet.reachable(this);
        BlockPos at = far.getNodePos();
        netState = new NetState(3, (int) Math.sqrt(at.distSqr(worldPosition)), at.getX() - worldPosition.getX(), at.getZ() - worldPosition.getZ(), tail, core.endernetChannels(), list);
    }

    // --- endernet layers 2 and 3: tuning, the directory, the inbox ---------------------------------------------

    /** Network app actions (server side). The client names a row and the row's key, never a place; the text is cleaned and cut here. */
    public static final int NET_TUNE_CHANNEL = 0, NET_TUNE_ADDRESS = 1, NET_SEND_MESSAGE = 2, NET_SEND_FILE = 3, NET_CLEAR_INBOX = 4;

    private final java.util.ArrayList<io.github.soundgoodizerfan.feedback.control.endernet.Packets.Mail> inbox = new java.util.ArrayList<>();
    private java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Packets.Row> directory = java.util.List.of();

    public java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Packets.Mail> inbox() {
        return inbox;
    }

    public java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Packets.Row> directory() {
        return directory;
    }

    @Override
    public int channel() {
        return core.endernetChannel();
    }

    @Override
    public int address() {
        return core.endernetPair() == null ? 0 : core.endernetAddress();
    }

    @Override
    public boolean deliver(io.github.soundgoodizerfan.feedback.control.endernet.Packets.Mail mail) {
        if (inbox.size() >= ControlTuning.INBOX_MAX)
            return false;
        inbox.add(mail);
        if (!mail.overheard())
            log(mail.file() ? "net_file_mail" : "net_mail", mail.file() ? "#" + mail.from() + " (" + mail.text() + ")" : "#" + mail.from() + ": " + mail.text());
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        return true;
    }

    @Override
    public boolean land(String program) {
        if (disk() != null && store().put(disk, ComputerFiles.program("received " + (internalInfo.size() + 1), program))) {
            log("net_file", "internal");
            changedFiles();
            return true;
        }
        for (int i = 0; i < ComputerBays.SIZE; i++)
            if (blank(bays.getItem(i))) {
                ItemStack medium = bays.getItem(i);
                medium.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), program);
                medium.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
                bays.setChanged();
                log("net_file", String.valueOf((char) ('A' + i)));
                return true;
            }
        return false;
    }

    @Override
    public void note(String key, String arg) {
        log(key, arg);
    }

    /** One Network app action. Needs the Network disk and a live upgrade; every figure is checked and clamped here. */
    public void netAction(int op, int a, int b, int c, String text, ServerPlayer player) {
        if (!hasApp("network") || core.endernetPair() == null)
            return;
        switch (op) {
            case NET_TUNE_CHANNEL -> core.tuneChannel(a);
            case NET_TUNE_ADDRESS -> core.tuneAddress(a);
            case NET_CLEAR_INBOX -> inbox.clear();
            case NET_SEND_MESSAGE -> report(io.github.soundgoodizerfan.feedback.control.endernet.Packets.sendMessage(this, a, b, text));
            case NET_SEND_FILE -> {
                var graph = copyable(c) ? bays.getItem(c).getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), "") : null;
                report(io.github.soundgoodizerfan.feedback.control.endernet.Packets.sendFile(this, a, b, graph));
            }
            default -> { }
        }
        refreshNet();
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    private void report(io.github.soundgoodizerfan.feedback.control.endernet.Packets.Result r) {
        log(r.key(), "");
    }

    /** The click's key: the row in the low byte, a hash of the row's place above it, so a list that changed under the click is refused. */
    public static int farKey(int index, BlockPos at) {
        return (index & 0xFF) | ((at.hashCode() & 0x7FFFFF) << 8);
    }

    /**
     * The desktop flips the switch of the {@code index}th entry of the list this Computer last sent. The server holds the list and checks it
     * again (the entry must still be reachable through a live pair, and a switch): a player names a row, never a position.
     */
    public void flipFar(int key, ServerPlayer player) {
        int index = key & 0xFF;
        if (core.endernetPair() == null || !live() || index >= netState.entries().size())
            return;
        var entry = netState.entries().get(index);
        if (farKey(index, entry.ref().pos()) != key)
            return;
        if (io.github.soundgoodizerfan.feedback.control.endernet.Endernet.flip(this, entry.ref())) {
            log("far_switch", entry.blockKey());
            refreshNet();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- the internal disk, as the desktop sees it ---------------------------------------------------------

    /** One file on the internal disk as the desktop lists it. */
    public record FileInfo(ComputerFile.Kind kind, String name, int bytes, int count) {
    }

    private java.util.List<FileInfo> internalInfo = java.util.List.of();

    /** The internal disk's files, as last sent; the server's list is kept current by {@link #changedFiles}. */
    public java.util.List<FileInfo> internalFiles() {
        return internalInfo;
    }

    void changedFiles() {
        java.util.List<FileInfo> now = new java.util.ArrayList<>();
        ComputerStore.Entry entry = disk != null && level != null && level.getServer() != null
                ? ComputerStore.get(level.getServer()).find(disk) : null;
        if (entry != null)
            for (ComputerFile f : entry.files())
                now.add(new FileInfo(f.kind(), f.name(), f.bytes(), f.fileCount()));
        internalInfo = now;
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    ComputerStore store() {
        return ComputerStore.get(level.getServer());
    }

    private static void notice(ServerPlayer player, String key, Object... args) {
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable(key, args));
    }

    /** Saves the file on the medium in bay {@code drive} to the internal disk. */
    public void saveToInternal(int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE || disk() == null)
            return;
        ComputerFile file = ComputerFiles.read(bays.getItem(drive));
        if (file == null)
            return;
        if (file.kind() == ComputerFile.Kind.APP && hasInternalApp(file.name())) {
            notice(player, "gui.feedback.computer.already_installed");
            return;
        }
        if (!store().put(disk, file)) {
            notice(player, file.fits() ? "gui.feedback.computer.internal_full" : "gui.feedback.computer.file_too_big");
            return;
        }
        // an app is installed, not copied: the disk is left blank
        if (file.kind() == ComputerFile.Kind.APP) {
            bays.setItem(drive, new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.FLOPPY_DISK.get()));
            bays.setChanged();
        }
        log("save", file.name());
        changedFiles();
    }

    private boolean hasInternalApp(String id) {
        for (FileInfo f : internalInfo)
            if (f.kind() == ComputerFile.Kind.APP && f.name().equals(id))
                return true;
        return false;
    }

    /** The file at {@code index} on the internal disk, or null. */
    @org.jetbrains.annotations.Nullable
    private ComputerFile internal(int index) {
        ComputerStore.Entry entry = diskEntry();
        return entry == null || index < 0 || index >= entry.files().size() ? null : entry.files().get(index);
    }

    /** Copies (or, with {@code move}, moves) the internal file at {@code index} onto the blank soft medium in bay {@code drive}. */
    public void writeFromInternal(int index, int drive, boolean move, ServerPlayer player) {
        ComputerFile file = internal(index);
        if (file == null || drive < 0 || drive >= ComputerBays.SIZE)
            return;
        // the file the editor has open is addressed by its place in the list: nothing may shift the list meanwhile
        if (move && editorDrive >= EDIT_INTERNAL)
            return;
        // an app is installed once: writing it out moves it, so a researched disk never becomes many
        if (file.kind() == ComputerFile.Kind.APP && !move) {
            notice(player, "gui.feedback.computer.app_move_only");
            return;
        }
        if (!ComputerFiles.write(bays.getItem(drive), file)) {
            notice(player, "gui.feedback.computer.no_blank_there", String.valueOf((char) ('A' + drive)));
            return;
        }
        bays.setChanged();
        if (move)
            store().remove(disk, index);
        log(move ? "move" : "copy", file.name());
        changedFiles();
    }

    public void deleteInternal(int index) {
        if (editorDrive >= EDIT_INTERNAL)
            return;
        if (internal(index) != null && store().remove(disk, index)) {
            log("erase", "internal");
            changedFiles();
        }
    }

    /** Runs the program file at {@code index} as a job. */
    public void runInternal(int index, ServerPlayer player) {
        ComputerFile file = internal(index);
        var graph = file == null ? null : ComputerFiles.graphOf(file);
        if (graph == null || graph.isEmpty())
            return;
        startProgram(file.name(), graph, player);
    }

    /** Starts {@code graph} as a job; null when it runs, else the lang key tail saying why not ({@code busy}, {@code refused}, {@code not_program}). */
    @org.jetbrains.annotations.Nullable
    String startProgram(String name, String graph, @org.jetbrains.annotations.Nullable ServerPlayer player) {
        var started = core.startJob(name, graph, java.util.List.of());
        if (started.error() != null) {
            if (player != null)
                notice(player, "feedback.controller.card_refused", Component.translatable("gui.feedback.stash.err." + started.error()));
            log("refused", "gui.feedback.stash.err." + started.error());
            return started.error();
        }
        log("run", name);
        setChanged();
        return null;
    }

    /** Opens the program file at {@code index} in the editor on a floppy made from it; what the editor holds when it closes replaces the file. */
    public void editInternal(int index, ServerPlayer player) {
        ComputerFile file = internal(index);
        var graph = file == null ? null : ComputerFiles.graphOf(file);
        if (graph == null || graph.isEmpty() || !programmer.getItem(0).isEmpty())
            return;
        ItemStack card = new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.FLOPPY_DISK.get());
        card.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), graph);
        programmer.resetWorking();
        programmer.setItem(0, ComputerFiles.markTransient(card));
        editorDrive = EDIT_INTERNAL + index;
        editorOwner = player.getUUID();
        log("edit", file.name());
        programmer.sync();
        setChanged();
    }

    /** The editor closed on an internal file: its graph (printed, or the working copy) replaces the file. */
    private void closeInternalEditor(ServerPlayer player) {
        int index = editorDrive - EDIT_INTERNAL;
        editorOwner = null;
        editorDrive = -1;
        var graph = programmer.getDisplayedSource();
        programmer.removeItemNoUpdate(0);
        programmer.resetWorking();
        ComputerFile old = internal(index);
        if (old != null && !graph.isEmpty()) {
            ComputerFile edited = ComputerFiles.program(old.name(), graph);
            if (edited.fits())
                store().replace(disk, index, edited);
            else
                notice(player, "gui.feedback.computer.file_too_big");
        }
        programmer.sync();
        changedFiles();
    }

    /** The id of this Computer's internal disk ({@link ComputerStore}), allocated on first use; null until then. Only the id is saved here. */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID disk;

    /** The internal disk, allocated now if this Computer has never used one. Server only; null on a client. */
    @org.jetbrains.annotations.Nullable
    public java.util.UUID disk() {
        if (level == null || level.isClientSide || level.getServer() == null)
            return null;
        if (disk == null) {
            ComputerStore store = ComputerStore.get(level.getServer());
            disk = store.claim(store.allocate(), this);
            setChanged();
        }
        return disk;
    }

    /** This Computer's files, or null on a client or before it has any disk. */
    @org.jetbrains.annotations.Nullable
    public ComputerStore.Entry diskEntry() {
        java.util.UUID id = disk();
        return id == null ? null : ComputerStore.get(level.getServer()).find(id);
    }

    /** The block was broken and its disk travels with the item it drops as. */
    public void markCarried() {
        if (disk != null && level != null && !level.isClientSide && level.getServer() != null)
            ComputerStore.get(level.getServer()).carry(disk, level.getGameTime());
    }

    private void claimDisk() {
        if (disk == null || level == null || level.isClientSide || level.getServer() == null)
            return;
        java.util.UUID mine = ComputerStore.get(level.getServer()).claim(disk, this);
        if (!mine.equals(disk)) {
            disk = mine;
            setChanged();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        claimDisk();
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        core.circuitToComponents(components);
        if (disk != null)
            components.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.COMPUTER_DISK.get(), disk);
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        core.circuitFromComponents(io.github.soundgoodizerfan.feedback.process.BuiltCircuit.stackOf(input.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT_STACK.get())));
        java.util.UUID carried = input.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.COMPUTER_DISK.get());
        if (carried != null) {
            disk = carried;
            claimDisk();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (disk != null)
            ComputerStore.release(disk, this);
        io.github.soundgoodizerfan.feedback.control.endernet.Endernet.leave(this);
    }

    @Override
    public void setRemoved() {
        if (disk != null)
            ComputerStore.release(disk, this);
        io.github.soundgoodizerfan.feedback.control.endernet.Endernet.leave(this);
        super.setRemoved();
    }

    @Override
    public void tickServer() {
        if (disk != null && level != null && level.getGameTime() % 100 == 0 && level.getServer() != null)
            ComputerStore.get(level.getServer()).touch(disk, this);
        io.github.soundgoodizerfan.feedback.control.endernet.Endernet.sync(this);
        core.tickServer();
        if (level != null && level.getGameTime() % 20 == 0) {
            boolean now = powered();
            if (now != lastPowered) {
                lastPowered = now;
                log(now ? "power_on" : "power_off", "");
            }
            if (!now)
                rcRan = false;
            else if (!rcRan && disk != null) {
                rcRan = true;
                autostart();
            }
        }
        if (level != null && disk != null && level.getGameTime() % 20 == 0 && powered())
            cron();
        if (watchers > 0 && level != null && !followLine.isEmpty() && level.getGameTime() % ControlTuning.STASH_FOLLOW_TICKS == 0)
            refreshLive();
        if (watchers > 0 && level != null && level.getGameTime() % 5 == 0) {
            globals = core.jobGlobals(monitorJob);
            lines = core.jobLines(monitorJob);
            linkNames = core.linkNames();
            attached = readAttached();
            flightSensors = readFlightSensors();
            poweredSeen = powered();
            packetSeen = getPacketEu();
            bandSeen = getBand();
            ampsSeen = getAmps();
            wantedSeen = getWantedAmps();
            if (level.getGameTime() % io.github.soundgoodizerfan.feedback.control.ControlTuning.NETWORK_REFRESH_TICKS == 0)
                refreshNet();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- the desktop's actions --------------------------------------------------------------------

    /** Starts the program printed on the medium in bay {@code drive} as a job; the medium stays in its bay. */
    public void run(int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE || bays.getItem(drive).isEmpty() || ComputerApps.isApp(bays.getItem(drive)))
            return;
        ItemStack medium = bays.getItem(drive);
        startProgram(String.valueOf((char) ('A' + drive)) + ":", medium.getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.PROGRAM.get(), ""), player);
    }

    /** Opens the medium in bay {@code drive} in the editor. */
    public void edit(int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE || bays.getItem(drive).isEmpty() || ComputerApps.isApp(bays.getItem(drive)) || !programmer.getItem(0).isEmpty())
            return;
        programmer.setItem(0, bays.removeItemNoUpdate(drive));
        bays.setChanged();
        editorDrive = drive;
        editorOwner = player.getUUID();
        log("edit", String.valueOf((char) ('A' + drive)));
        programmer.sync();
    }

    /** The editor window was closed (or the desktop was): the medium goes back to its bay. */
    public void closeEditor(ServerPlayer player) {
        if (editorDrive < 0 || editorOwner != null && !editorOwner.equals(player.getUUID()))
            return;
        if (editorDrive >= EDIT_INTERNAL) {
            closeInternalEditor(player);
            return;
        }
        editorOwner = null;
        ItemStack medium = programmer.removeItemNoUpdate(0);
        if (!medium.isEmpty())
            shelve(medium, player, editorDrive);
        editorDrive = -1;
        programmer.sync();
        setChanged();
    }

    /** Takes the medium in bay {@code drive} into the player's hands. */
    public void eject(int drive, ServerPlayer player) {
        if (drive < 0 || drive >= ComputerBays.SIZE)
            return;
        ItemStack medium = bays.removeItemNoUpdate(drive);
        bays.setChanged();
        if (!medium.isEmpty()) {
            log("eject", String.valueOf((char) ('A' + drive)));
            if (!player.getInventory().add(medium))
                player.drop(medium, false);
        }
    }

    /** Puts a medium in bay {@code preferred} if that is free, else the first free bay, else gives it to the player. */
    private void shelve(ItemStack medium, ServerPlayer player, int preferred) {
        if (preferred >= 0 && bays.getItem(preferred).isEmpty())
            bays.setItem(preferred, medium);
        else {
            for (int i = 0; i < ComputerBays.SIZE; i++)
                if (bays.getItem(i).isEmpty()) {
                    bays.setItem(i, medium);
                    return;
                }
            if (!player.getInventory().add(medium))
                player.drop(medium, false);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.feedback.computer");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ComputerMenu(id, inventory, worldPosition, this);
    }

    @Override
    public ProgrammerBlockEntity programmer() {
        return programmer;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        programmer.setLevel(level);
    }

    @Override
    public Role role() {
        return Role.SINK;
    }

    @Override
    public float wantedAmps() {
        return ControlTuning.COMPUTER_AMPS + core.heaterAmps(io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.packetEu(ratedBand()))
                + (core.endernetPair() == null ? 0f : ControlTuning.ENDERNET_UPGRADE_AMPS);
    }

    @Override
    public VoltageBand ratedBand() {
        return VoltageBand.MV;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (disk != null)
            tag.putUUID("Disk", disk);
        net.minecraft.nbt.ListTag files = new net.minecraft.nbt.ListTag();
        for (FileInfo f : internalInfo) {
            CompoundTag one = new CompoundTag();
            one.putByte("K", (byte) f.kind().ordinal());
            one.putString("N", f.name());
            one.putInt("B", f.bytes());
            one.putInt("C", f.count());
            files.add(one);
        }
        tag.put("Internal", files);
        core.save(tag, registries);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, bays.getItems(), true, registries);
        tag.putInt("EditorDrive", editorDrive);
        CompoundTag vars = new CompoundTag();
        globals.forEach(vars::putString);
        tag.put("Globals", vars);
        net.minecraft.nbt.ListTag said = new net.minecraft.nbt.ListTag();
        for (var l : lines) {
            CompoundTag c = new CompoundTag();
            c.putString("K", l.key() == null ? "" : l.key());
            c.putString("X", l.text());
            c.putInt("L", l.line());
            said.add(c);
        }
        tag.put("Lines", said);
        net.minecraft.nbt.ListTag named = new net.minecraft.nbt.ListTag();
        linkNames.forEach((ref, name) -> {
            CompoundTag c = new CompoundTag();
            c.put("Ref", ref.toTag());
            c.putString("N", name);
            named.add(c);
        });
        tag.put("LinkNames", named);
        net.minecraft.nbt.ListTag att = new net.minecraft.nbt.ListTag();
        for (Attached a : attached) {
            CompoundTag c = new CompoundTag();
            c.put("Ref", a.ref().toTag());
            c.putString("Q", a.quantity().getSerializedName());
            c.putInt("Ch", a.channel());
            c.putFloat("V", a.value());
            att.add(c);
        }
        tag.put("Attached", att);
        net.minecraft.nbt.ListTag flight = new net.minecraft.nbt.ListTag();
        for (var ref : flightSensors)
            flight.add(ref.toTag());
        tag.put("FlightSensors", flight);
        tag.putBoolean("PoweredSeen", poweredSeen);
        tag.put("Net", saveNet());
        net.minecraft.nbt.ListTag mail = new net.minecraft.nbt.ListTag();
        for (var m : inbox) {
            CompoundTag c = new CompoundTag();
            c.putLong("T", m.time());
            c.putInt("F", m.from());
            c.putInt("To", m.to());
            c.putBoolean("O", m.overheard());
            c.putBoolean("File", m.file());
            c.putString("X", m.text());
            mail.add(c);
        }
        tag.put("Inbox", mail);
        net.minecraft.nbt.ListTag dir = new net.minecraft.nbt.ListTag();
        for (var r : directory) {
            CompoundTag c = new CompoundTag();
            c.putInt("A", r.address());
            c.putInt("D", r.distance());
            c.putLong("P", r.pos().asLong());
            dir.add(c);
        }
        tag.put("Directory", dir);
        tag.put("Settings", settings.save());
        tag.putString("Notes", notes);
        tag.putInt("SnakeBest", snakeBest);
        tag.putInt("MinesBest", minesBest);
        tag.putInt("PongBest", pongBest);
        tag.putInt("BreakoutBest", breakoutBest);
        tag.putInt("TwentyBest", twentyBest);
        tag.putInt("CratesBest", cratesBest);
        tag.putInt("SolitaireBest", solitaireBest);
        tag.putInt("BlackjackBest", blackjackBest);
        tag.putFloat("Packet", packetSeen);
        tag.putInt("Band", bandSeen.ordinal());
        tag.putFloat("Amps", ampsSeen);
        tag.putFloat("Wanted", wantedSeen);
        net.minecraft.nbt.ListTag lines = new net.minecraft.nbt.ListTag();
        for (LogEntry e : log) {
            CompoundTag line = new CompoundTag();
            line.putLong("T", e.time());
            line.putString("K", e.key());
            line.putString("A", e.arg());
            lines.add(line);
        }
        tag.put("Log", lines);
        net.minecraft.nbt.ListTag termList = new net.minecraft.nbt.ListTag(), liveList = new net.minecraft.nbt.ListTag();
        for (Component c : term)
            termList.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(c, registries)));
        for (Component c : live)
            liveList.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(c, registries)));
        tag.put("Term", termList);
        tag.put("Live", liveList);
        tag.putString("TermCwd", termCwd);
        CompoundTag editor = new CompoundTag();
        programmer.saveEmbedded(editor, registries);
        tag.put("Programmer", editor);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        disk = tag.hasUUID("Disk") ? tag.getUUID("Disk") : null;
        java.util.List<FileInfo> files = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("Internal", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            int k = one.getByte("K");
            if (k >= 0 && k < ComputerFile.Kind.values().length)
                files.add(new FileInfo(ComputerFile.Kind.values()[k], one.getString("N"), one.getInt("B"), one.getInt("C")));
        }
        internalInfo = files;
        core.load(tag, registries);
        bays.getItems().clear();
        net.minecraft.world.ContainerHelper.loadAllItems(tag, bays.getItems(), registries);
        editorDrive = tag.contains("EditorDrive") ? tag.getInt("EditorDrive") : -1;
        CompoundTag vars = tag.getCompound("Globals");
        java.util.Map<String, String> g = new java.util.LinkedHashMap<>();
        for (String k : vars.getAllKeys())
            g.put(k, vars.getString(k));
        globals = g;
        java.util.List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> said = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("Lines", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            said.add(new io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line(c.getString("K"), c.getString("X"), c.getInt("L")));
        }
        lines = said;
        java.util.Map<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef, String> names = new java.util.HashMap<>();
        for (net.minecraft.nbt.Tag t : tag.getList("LinkNames", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            names.put(io.github.soundgoodizerfan.feedback.control.data.DataNodeRef.fromTag(c.getCompound("Ref")), c.getString("N"));
        }
        linkNames = names;
        java.util.List<Attached> att = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("Attached", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            var q = io.github.soundgoodizerfan.feedback.instrument.Quantity.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.nbt.StringTag.valueOf(c.getString("Q"))).result();
            if (q.isPresent())
                att.add(new Attached(io.github.soundgoodizerfan.feedback.control.data.DataNodeRef.fromTag(c.getCompound("Ref")), q.get(), c.getInt("Ch"), c.getFloat("V")));
        }
        attached = att;
        java.util.List<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> flight = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("FlightSensors", net.minecraft.nbt.Tag.TAG_COMPOUND))
            flight.add(io.github.soundgoodizerfan.feedback.control.data.DataNodeRef.fromTag((CompoundTag) t));
        flightSensors = flight;
        poweredSeen = tag.getBoolean("PoweredSeen");
        settings = ComputerSettings.load(tag.getCompound("Settings"));
        notes = tag.getString("Notes");
        snakeBest = tag.getInt("SnakeBest");
        minesBest = tag.getInt("MinesBest");
        pongBest = tag.getInt("PongBest");
        breakoutBest = tag.getInt("BreakoutBest");
        twentyBest = tag.getInt("TwentyBest");
        cratesBest = tag.getInt("CratesBest");
        solitaireBest = tag.getInt("SolitaireBest");
        blackjackBest = tag.getInt("BlackjackBest");
        packetSeen = tag.getFloat("Packet");
        bandSeen = VoltageBand.values()[Math.max(0, Math.min(VoltageBand.values().length - 1, tag.getInt("Band")))];
        ampsSeen = tag.getFloat("Amps");
        wantedSeen = tag.getFloat("Wanted");
        log.clear();
        net.minecraft.nbt.ListTag lines = tag.getList("Log", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < lines.size() && i < LOG_MAX; i++) {
            CompoundTag line = lines.getCompound(i);
            log.add(new LogEntry(line.getLong("T"), line.getString("K"), line.getString("A")));
        }
        term.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Term", net.minecraft.nbt.Tag.TAG_STRING))
            addJson(term, t.getAsString(), registries);
        java.util.List<Component> liveNow = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("Live", net.minecraft.nbt.Tag.TAG_STRING))
            addJson(liveNow, t.getAsString(), registries);
        live = liveNow;
        termCwd = tag.contains("TermCwd") ? tag.getString("TermCwd") : "/home";
        programmer.loadEmbedded(tag.getCompound("Programmer"), registries);
        netState = loadNet(tag.getCompound("Net"));
        inbox.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Inbox", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (inbox.size() < ControlTuning.INBOX_MAX)
                inbox.add(new io.github.soundgoodizerfan.feedback.control.endernet.Packets.Mail(c.getLong("T"), c.getInt("F"), c.getInt("To"),
                        c.getBoolean("O"), c.getBoolean("File"), c.getString("X")));
        }
        java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Packets.Row> rows = new java.util.ArrayList<>();
        for (net.minecraft.nbt.Tag t : tag.getList("Directory", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (rows.size() < ControlTuning.DIRECTORY_MAX)
                rows.add(new io.github.soundgoodizerfan.feedback.control.endernet.Packets.Row(c.getInt("A"), c.getInt("D"), BlockPos.of(c.getLong("P"))));
        }
        directory = rows;
    }

    private static void addJson(java.util.List<Component> into, String json, HolderLookup.Provider registries) {
        try {
            Component c = Component.Serializer.fromJson(json, registries);
            if (c != null && into.size() < ControlTuning.STASH_SCROLLBACK)
                into.add(c);
        } catch (RuntimeException e) {
            // a damaged line is dropped
        }
    }

    private CompoundTag saveNet() {
        CompoundTag t = new CompoundTag();
        t.putInt("Pair", netState.pair());
        t.putInt("Dist", netState.distance());
        t.putInt("Dx", netState.dx());
        t.putInt("Dz", netState.dz());
        t.putString("Tail", netState.pairTail());
        t.putInt("Channels", netState.channels());
        netState.entries().forEach(e -> {
            CompoundTag c = new CompoundTag();
            c.put("Ref", e.ref().toTag());
            c.putString("Key", e.blockKey());
            c.putInt("Kind", e.kind().ordinal());
            c.putBoolean("Sw", e.switchable());
            c.putBoolean("On", e.engaged());
            list(t).add(c);
        });
        return t;
    }

    private static net.minecraft.nbt.ListTag list(CompoundTag t) {
        if (!t.contains("Entries"))
            t.put("Entries", new net.minecraft.nbt.ListTag());
        return t.getList("Entries", net.minecraft.nbt.Tag.TAG_COMPOUND);
    }

    private static NetState loadNet(CompoundTag t) {
        java.util.List<io.github.soundgoodizerfan.feedback.control.endernet.Endernet.Entry> out = new java.util.ArrayList<>();
        var kinds = io.github.soundgoodizerfan.feedback.control.endernet.Endernet.Entry.Kind.values();
        for (net.minecraft.nbt.Tag tag : t.getList("Entries", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tag;
            out.add(new io.github.soundgoodizerfan.feedback.control.endernet.Endernet.Entry(
                    io.github.soundgoodizerfan.feedback.control.data.DataNodeRef.fromTag(c.getCompound("Ref")), c.getString("Key"),
                    kinds[Math.max(0, Math.min(kinds.length - 1, c.getInt("Kind")))], c.getBoolean("Sw"), c.getBoolean("On")));
        }
        return new NetState(t.getInt("Pair"), t.getInt("Dist"), t.getInt("Dx"), t.getInt("Dz"), t.getString("Tail"), t.getInt("Channels"), out);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
