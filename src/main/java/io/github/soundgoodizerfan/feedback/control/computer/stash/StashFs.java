// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer.stash;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerFile;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerFiles;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

/**
 * The shell's view of the Computer's files: the internal disk as a tree of {@link Node}s under {@code /}, the media in the bays under
 * {@code /mnt/<bay>} (each a folder of the files it holds, its printed program or app first), and the linked devices under {@code /dev}. Edits are made to a copy of the
 * disk and written back once, by {@link #commit}; a write that does not fit changes nothing.
 */
public final class StashFs {

    /** Why an operation failed: a lang key tail under {@code gui.feedback.stash.err.} and what it was about. */
    public static final class Err extends RuntimeException {
        public final String key, arg;

        public Err(String key, String arg) {
            super(key, null, false, false);
            this.key = key;
            this.arg = arg;
        }
    }

    /** One file or folder of the internal disk. */
    public static final class Node {
        String name;
        ComputerFile.Kind kind;
        CompoundTag data;
        List<Node> kids;
        /** A medium's printed program or app: it stays the medium's component, and only comes off by being erased or moved out. */
        boolean printed;

        Node(String name, ComputerFile.Kind kind, CompoundTag data) {
            this.name = name;
            this.kind = kind;
            this.data = data;
            if (kind == ComputerFile.Kind.FOLDER)
                kids = new ArrayList<>();
        }

        static Node of(ComputerFile f) {
            Node n = new Node(f.name(), f.kind(), f.kind() == ComputerFile.Kind.FOLDER ? new CompoundTag() : f.data().copy());
            for (ComputerFile c : f.children())
                n.kids.add(of(c));
            return n;
        }

        ComputerFile file() {
            if (kind != ComputerFile.Kind.FOLDER)
                return new ComputerFile(kind, name, data.copy());
            List<ComputerFile> out = new ArrayList<>();
            for (Node k : kids)
                out.add(k.file());
            return ComputerFile.folder(name, out);
        }

        boolean folder() {
            return kind == ComputerFile.Kind.FOLDER;
        }

        Node copy() {
            return of(file());
        }

        int height() {
            int h = 0;
            if (folder())
                for (Node k : kids)
                    h = Math.max(h, k.height());
            return h + 1;
        }

        @Nullable
        Node kid(String n) {
            if (kids != null)
                for (Node k : kids)
                    if (k.name.equals(n))
                        return k;
            return null;
        }
    }

    /** What a path is: {@code d} folder, {@code p} program, {@code a} app, {@code n} text, {@code c} device channel, {@code m} a medium's folder. */
    public record Stat(char type, int bytes, String unit, boolean writable) {
        public boolean folder() {
            return type == 'd' || type == 'm';
        }
    }

    private static final String TEXT = "T";

    private final StashHost host;
    private final Node root = new Node("", ComputerFile.Kind.FOLDER, new CompoundTag());
    private boolean dirty;
    /** The media looked at so far, by bay, as a folder each; the ones changed are written back by {@link #commit}. */
    private final java.util.Map<Integer, Node> media = new java.util.HashMap<>();
    private final java.util.Map<Integer, StashHost.MediumFiles> mediaMeta = new java.util.HashMap<>();
    private final java.util.Set<Integer> mediaDirty = new java.util.HashSet<>();

    public StashFs(StashHost host) {
        this.host = host;
        for (ComputerFile f : host.loadRoot())
            root.kids.add(Node.of(f));
    }

    // --- paths ---------------------------------------------------------------------------------------------------------

    /** {@code path} against {@code cwd}: {@code ~} is {@code /home}, {@code .} and {@code ..} are folded away. */
    public static String resolve(String cwd, String path) {
        if (path.equals("~") || path.startsWith("~/"))
            path = "/home" + path.substring(1);
        String full = path.startsWith("/") ? path : cwd + "/" + path;
        List<String> out = new ArrayList<>();
        for (String s : full.split("/")) {
            if (s.isEmpty() || s.equals("."))
                continue;
            if (!s.equals("..")) out.add(s);
            else if (!out.isEmpty()) out.remove(out.size() - 1);
        }
        return "/" + String.join("/", out);
    }

    private static List<String> segs(String abs) {
        List<String> out = new ArrayList<>();
        for (String s : abs.split("/"))
            if (!s.isEmpty())
                out.add(s);
        return out;
    }

    public static String parent(String abs) {
        int i = abs.lastIndexOf('/');
        return i <= 0 ? "/" : abs.substring(0, i);
    }

    public static String base(String abs) {
        return abs.substring(abs.lastIndexOf('/') + 1);
    }

    static void checkName(String name) {
        if (name.isEmpty() || name.equals(".") || name.equals("..") || name.length() > ControlTuning.FILE_NAME_MAX || name.indexOf('/') >= 0
                || name.chars().anyMatch(c -> c < 32 || c == 127) || name.equals("mnt") || name.equals("dev"))
            throw new Err("bad_name", name);
    }

    private static char bayLetter(int bay) {
        return (char) ('a' + bay);
    }

    private static String medium(String name) {
        return name.replace(' ', '_').toLowerCase(Locale.ROOT);
    }

    // --- looking -------------------------------------------------------------------------------------------------------

    /** The medium in bay {@code b} as a folder of its files, loaded once. */
    private Node medium(int b) {
        return media.computeIfAbsent(b, k -> {
            StashHost.MediumFiles m = host.loadMedium(k);
            mediaMeta.put(k, m);
            Node n = new Node("", ComputerFile.Kind.FOLDER, new CompoundTag());
            if (m.printed() != null) {
                Node p = Node.of(m.printed());
                p.name = medium(m.printed().name());
                p.printed = true;
                n.kids.add(p);
            }
            for (ComputerFile f : m.files())
                n.kids.add(Node.of(f));
            return n;
        });
    }

    /** The bay a path under {@code /mnt/<bay>} is on, or -1. */
    private int bayOf(List<String> s) {
        return s.size() >= 2 && s.get(0).equals("mnt") ? bay(s.get(1)) : -1;
    }

    /** The node at {@code segs} on the disk or in a medium (never {@code /mnt}, {@code /dev} or below {@code /dev}). */
    @Nullable
    private Node node(List<String> segs) {
        Node n = root;
        if (!segs.isEmpty() && segs.get(0).equals("mnt")) {
            int b = bayOf(segs);
            if (b < 0)
                return null;
            n = medium(b);
            segs = segs.subList(2, segs.size());
        }
        for (String s : segs) {
            n = n.folder() ? n.kid(s) : null;
            if (n == null)
                return null;
        }
        return n;
    }

    private int bay(String letter) {
        if (letter.length() == 1) {
            int b = letter.charAt(0) - 'a';
            if (b >= 0 && b < host.bays() && host.hasMedium(b))
                return b;
        }
        return -1;
    }

    @Nullable
    public Stat stat(String abs) {
        List<String> s = segs(abs);
        if (!s.isEmpty() && s.get(0).equals("mnt")) {
            if (s.size() == 1)
                return new Stat('m', 0, "", false);
            if (bay(s.get(1)) < 0)
                return null;
            if (s.size() == 2)
                return new Stat('m', 0, "", true);
        }
        if (!s.isEmpty() && s.get(0).equals("dev")) {
            if (s.size() == 1)
                return new Stat('d', 0, "", false);
            var channels = host.devices().get(s.get(1));
            if (channels == null)
                return null;
            if (s.size() == 2)
                return new Stat('d', 0, "", false);
            if (s.size() == 3)
                for (var c : channels)
                    if (c.name().equals(s.get(2)))
                        return new Stat('c', 0, c.unit(), c.writable());
            return null;
        }
        Node n = node(s);
        return n == null ? null : n.folder() ? new Stat('d', 0, "", true) : fileStat(n.kind, n.file().bytes());
    }

    private static Stat fileStat(ComputerFile.Kind kind, int bytes) {
        return new Stat(switch (kind) {
            case PROGRAM -> 'p';
            case APP -> 'a';
            case NOTE -> 'n';
            case FOLDER -> 'd';
        }, bytes, "", true);
    }

    /** Names in a folder, sorted. */
    public List<String> list(String abs) {
        Stat st = stat(abs);
        if (st == null)
            throw new Err("no_such", abs);
        if (!st.folder())
            throw new Err("not_folder", abs);
        List<String> s = segs(abs);
        TreeSet<String> out = new TreeSet<>();
        if (s.size() == 1 && s.get(0).equals("mnt")) {
            for (int i = 0; i < host.bays(); i++)
                if (host.hasMedium(i))
                    out.add(String.valueOf(bayLetter(i)));
        } else if (!s.isEmpty() && s.get(0).equals("dev")) {
            if (s.size() == 1)
                out.addAll(host.devices().keySet());
            else
                host.devices().get(s.get(1)).forEach(c -> out.add(c.name()));
        } else {
            for (Node k : node(s).kids)
                out.add(k.name);
            if (s.isEmpty()) {
                out.add("mnt");
                out.add("dev");
            }
        }
        return new ArrayList<>(out);
    }

    /** The text of a file, or a device channel's reading. */
    public String text(String abs) {
        Stat st = stat(abs);
        if (st == null)
            throw new Err("no_such", abs);
        if (st.folder())
            throw new Err("is_folder", abs);
        List<String> s = segs(abs);
        if (st.type() == 'c') {
            String v = host.read(s.get(1), s.get(2));
            if (v == null)
                throw new Err("device_gone", abs);
            return v;
        }
        return textOf(node(s).file(), abs);
    }

    private static String textOf(ComputerFile f, String abs) {
        return switch (f.kind()) {
            case PROGRAM -> ComputerFiles.graphOf(f);
            case NOTE -> f.data().getString(TEXT);
            default -> throw new Err("not_text", abs);
        };
    }

    // --- changing ------------------------------------------------------------------------------------------------------

    private void lockCheck() {
        if (host.locked())
            throw new Err("editor_open", "");
    }

    private Node folderNode(String abs) {
        List<String> s = segs(abs);
        if (!s.isEmpty() && s.get(0).equals("dev") || s.size() == 1 && s.get(0).equals("mnt"))
            throw new Err("read_only", abs);
        Node n = node(s);
        if (n == null)
            throw new Err("no_such", abs);
        if (!n.folder())
            throw new Err("not_folder", abs);
        return n;
    }

    /** Adds {@code n} to the folder at {@code dir}, with every limit checked. */
    private void insert(String dir, Node n) {
        Node parent = folderNode(dir);
        checkName(n.name);
        if (parent.kid(n.name) != null)
            throw new Err("exists", dir.equals("/") ? "/" + n.name : dir + "/" + n.name);
        if (parent.kids.size() >= ControlTuning.FOLDER_ENTRIES_MAX)
            throw new Err("folder_full", dir);
        if (segs(dir).size() + n.height() > ControlTuning.FOLDER_DEPTH_MAX)
            throw new Err("too_deep", n.name);
        int bay = bayOf(segs(dir));
        if (bay >= 0)
            insertIntoMedium(bay, parent, dir, n);
        else if (n.kind == ComputerFile.Kind.APP && parent != root)
            throw new Err("app_root_only", n.name);
        parent.kids.add(n);
        touched(segs(dir));
    }

    /** Marks the disk, or the medium the path is on, as changed. */
    private void touched(List<String> dir) {
        int bay = bayOf(dir);
        if (bay >= 0)
            mediaDirty.add(bay);
        else
            dirty = true;
    }

    /** The checks a medium adds: it can be written, an app disk holds only its app, an app goes on an empty medium, and capacity. */
    private void insertIntoMedium(int bay, Node parent, String dir, Node n) {
        medium(bay);
        StashHost.MediumFiles meta = mediaMeta.get(bay);
        if (!meta.soft())
            throw new Err("read_only", dir);
        Node top = medium(bay);
        if (n.kind == ComputerFile.Kind.APP) {
            if (parent != top || !top.kids.isEmpty() || !ComputerApps.DISK_APPS.contains(n.name))
                throw new Err("app_disk", n.name);
            n.printed = true;
        } else if (!top.kids.isEmpty() && top.kids.get(0).printed && top.kids.get(0).kind == ComputerFile.Kind.APP) {
            throw new Err("app_disk", n.name);
        }
        if (!n.file().fits())
            throw new Err("too_long", n.name);
        int used = 0;
        for (Node k : top.kids)
            used += k.file().fileCount() + k.file().folderCount();
        if (used + n.file().fileCount() + n.file().folderCount() > meta.capacity())
            throw new Err("medium_full", dir);
    }

    public void mkdir(String abs) {
        lockCheck();
        if (stat(abs) != null)
            throw new Err("exists", abs);
        insert(parent(abs), new Node(base(abs), ComputerFile.Kind.FOLDER, new CompoundTag()));
    }

    /** Makes a missing file (a program if its name ends {@code .ft}); an existing one is left alone. */
    public void touch(String abs) {
        if (stat(abs) == null)
            write(abs, "", false);
    }

    /** Writes text to a file, making it if need be. A device channel is driven instead. */
    public void write(String abs, String text, boolean append) {
        lockCheck();
        List<String> s = segs(abs);
        Stat st = stat(abs);
        if (!s.isEmpty() && s.get(0).equals("dev")) {
            if (st == null || st.type() != 'c')
                throw new Err(st == null ? "no_such" : "is_folder", abs);
            String why = host.write(s.get(1), s.get(2), text.strip());
            if (why != null)
                throw new Err(why, abs);
            return;
        }
        if (st != null && st.folder())
            throw new Err("is_folder", abs);
        if (s.size() < 3 && s.get(0).equals("mnt"))
            throw new Err("is_folder", abs);
        if (st == null) {
            checkName(base(abs));
            boolean program = base(abs).endsWith(".ft");
            Node n = new Node(base(abs), program ? ComputerFile.Kind.PROGRAM : ComputerFile.Kind.NOTE, new CompoundTag());
            setText(n, text);
            insert(parent(abs), n);
            return;
        }
        Node n = node(s);
        if (n.kind == ComputerFile.Kind.APP)
            throw new Err("not_text", abs);
        int bay = bayOf(s);
        if (n.printed || bay >= 0 && !mediaMeta.get(bay).soft())
            throw new Err("read_only", abs);
        setText(n, append ? n.file().kind() == ComputerFile.Kind.PROGRAM ? ComputerFiles.graphOf(n.file()) + text : n.data.getString(TEXT) + text : text);
        touched(s);
    }

    private static void setText(Node n, String text) {
        if (text.length() > ControlTuning.FILE_TEXT_MAX)
            throw new Err("too_long", n.name);
        n.data = new CompoundTag();
        if (n.kind == ComputerFile.Kind.PROGRAM)
            n.data.putString("G", text);
        else
            n.data.putString(TEXT, text);
    }

    public void rm(String abs, boolean recursive) {
        lockCheck();
        List<String> s = segs(abs);
        Stat st = stat(abs);
        if (st == null)
            throw new Err("no_such", abs);
        if (!s.isEmpty() && s.get(0).equals("dev") || s.isEmpty() || s.size() <= 2 && s.get(0).equals("mnt"))
            throw new Err("read_only", abs);
        int bay = bayOf(s);
        if (bay >= 0)
            medium(bay);
        if (bay >= 0 && !mediaMeta.get(bay).soft())
            throw new Err("read_only", abs);
        Node n = node(s);
        if (n.folder() && !n.kids.isEmpty() && !recursive)
            throw new Err("not_empty", abs);
        node(s.subList(0, s.size() - 1)).kids.remove(n);
        touched(s);
    }

    public void rmdir(String abs) {
        Stat st = stat(abs);
        if (st != null && !st.folder())
            throw new Err("not_folder", abs);
        rm(abs, false);
    }

    /** A file or folder read out as it is, for copying: from the disk or a medium. */
    private Node take(String abs) {
        List<String> s = segs(abs);
        Stat st = stat(abs);
        if (st == null)
            throw new Err("no_such", abs);
        if (st.type() == 'c' || !s.isEmpty() && s.get(0).equals("dev"))
            throw new Err("read_only", abs);
        if (s.size() <= 2 && s.get(0).equals("mnt"))
            throw new Err("is_folder", abs);
        Node n = node(s).copy();
        n.printed = false;
        return n;
    }

    /** {@code from} to {@code to}; an existing folder at {@code to} takes it inside. */
    public void copy(String from, String to, boolean recursive, boolean move) {
        lockCheck();
        Node n = take(from);
        if (n.folder() && !recursive && !move)
            throw new Err("is_folder", from);
        Stat dest = stat(to);
        if (dest != null && dest.folder())
            to = to.equals("/") ? "/" + n.name : to + "/" + n.name;
        else if (dest != null)
            throw new Err("exists", to);
        if (n.folder() && (to + "/").startsWith(from + "/"))
            throw new Err("into_itself", from);
        n.name = base(to);
        if (n.kind == ComputerFile.Kind.APP && !move)
            throw new Err("app_move_only", from);
        List<String> t = segs(to);
        if (!t.isEmpty() && (t.size() <= 2 && t.get(0).equals("mnt") || t.get(0).equals("dev")))
            throw new Err("read_only", to);
        if (n.kind == ComputerFile.Kind.APP && hasApp(root, n.name))
            throw new Err("already_installed", n.name);
        insert(parent(to), n);
        if (move)
            rm(from, true);
    }

    private static boolean hasApp(Node n, String id) {
        if (n.kind == ComputerFile.Kind.APP && n.name.equals(id))
            return true;
        if (n.folder())
            for (Node k : n.kids)
                if (hasApp(k, id))
                    return true;
        return false;
    }

    // --- totals --------------------------------------------------------------------------------------------------------

    /** Bytes of a file or a whole folder. */
    public int bytes(String abs) {
        Stat st = stat(abs);
        if (st == null)
            throw new Err("no_such", abs);
        if (st.type() == 'c' || st.type() == 'm')
            return 0;
        List<String> s = segs(abs);
        if (!s.isEmpty() && s.get(0).equals("dev"))
            return st.bytes();
        return node(s).file().bytes();
    }

    public int fileCount() {
        int n = 0;
        for (Node k : root.kids)
            n += k.file().fileCount();
        return n;
    }

    public int folderCount() {
        int n = 0;
        for (Node k : root.kids)
            n += k.file().folderCount();
        return n;
    }

    public int totalBytes() {
        int n = 0;
        for (Node k : root.kids)
            n += k.file().bytes();
        return n;
    }

    // --- writing back --------------------------------------------------------------------------------------------------

    /** Writes the edited disk back. False when nothing was edited or it did not fit (then {@code fit} says which). */
    public boolean commit() {
        if (dirty) {
            List<ComputerFile> out = new ArrayList<>();
            for (Node k : root.kids)
                out.add(k.file());
            if (!host.saveRoot(out))
                return false;
        }
        for (int b : mediaDirty) {
            ComputerFile printed = null;
            List<ComputerFile> files = new ArrayList<>();
            for (Node k : media.get(b).kids)
                if (k.printed)
                    printed = k.file();
                else
                    files.add(k.file());
            if (!host.saveMedium(b, printed, files))
                return false;
        }
        return true;
    }

    public boolean dirty() {
        return dirty || !mediaDirty.isEmpty();
    }
}
