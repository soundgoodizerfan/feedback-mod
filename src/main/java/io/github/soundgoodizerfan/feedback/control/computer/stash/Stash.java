// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer.stash;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerFile;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerFiles;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

/**
 * Stash, the Computer's shell: one session (a folder you stand in, variables, aliases) that runs a line through the parser and the
 * command table against the Computer's files. Plain Java over a {@link StashHost}; it prints no text of its own but lang keys and file
 * contents. A line's changes to the disk are written back together, or not at all.
 */
public final class Stash {

    /** Every command, in the order {@code help} lists them. */
    public static final List<String> COMMANDS = List.of("ls", "cd", "pwd", "cat", "echo", "mv", "cp", "rm", "mkdir", "rmdir", "touch", "head", "tail",
            "wc", "grep", "find", "sort", "uniq", "cut", "tee", "xargs", "sed", "df", "du", "clear", "help", "man", "alias", "export", "watch",
            "run", "every", "jobs", "kill", "monitor", "links", "eject", "install", "print", "erase", "set", "edit", "zepto", "viz", "edmac", "calc", "convert");

    /** What {@code watch} may follow: commands that only look. */
    private static final Set<String> LOOKING = Set.of("ls", "pwd", "cat", "echo", "head", "tail", "wc", "grep", "find", "sort", "uniq", "cut", "df", "du", "sed");

    public static final String CRONTAB = "/etc/crontab", RC = "/etc/rc";

    /** What a line printed: lines for the Terminal, whether it asked to clear it, and a command it asked to see live. */
    public record Result(List<Component> lines, boolean clear, @Nullable String follow) {
    }

    /** A tab press: the line as completed so far and the choices left. */
    public record Completion(String line, List<String> options) {
    }

    private final StashHost host;
    private String cwd = "/home";
    private final Map<String, String> env = new LinkedHashMap<>();
    private final Map<String, String> aliases = new LinkedHashMap<>();
    private int status;
    /** Whether the pipeline now running was ended with {@code &}; a shell that always detaches (the schedule) sets {@link #detach}. */
    private boolean background, detach;

    // per line
    private List<Component> lines;
    private boolean clear;
    private String follow;

    public Stash(StashHost host) {
        this.host = host;
        reset();
    }

    /** Back to the start of a session: in {@code /home}, with only the variables every session has, no aliases. */
    public void reset() {
        cwd = "/home";
        env.clear();
        env.put("HOME", "/home");
        env.put("PATH", "/bin:.");
        aliases.clear();
        status = 0;
    }

    /** A shell whose runs never wait on their program: its output goes to the Terminal as it comes. */
    public void detach() {
        detach = true;
    }

    public String cwd() {
        return cwd;
    }

    /** The status of the last command: 0 for done. */
    public int status() {
        return status;
    }

    // --- running -------------------------------------------------------------------------------------------------------

    public Result run(String line) {
        lines = new ArrayList<>();
        clear = false;
        follow = null;
        StashFs fs = new StashFs(host);
        try {
            if (line.length() > ControlTuning.STASH_LINE_MAX)
                throw new StashFs.Err("too_long", "");
            execute(StashParser.parse(line), fs);
        } catch (StashFs.Err e) {
            err("stash", e);
            status = 1;
        }
        if (!fs.commit()) {
            lines.add(Component.translatable("gui.feedback.stash.err.disk_full", "stash", ""));
            status = 1;
        }
        return new Result(lines, clear, follow);
    }

    private void execute(List<StashParser.Item> items, StashFs fs) {
        boolean ran = false;
        for (StashParser.Item item : items) {
            if (ran && (item.op().equals("&&") && status != 0 || item.op().equals("||") && status == 0))
                continue;
            ran = true;
            pipeline(item, fs);
        }
    }

    private void pipeline(StashParser.Item item, StashFs fs) {
        if (item.pipe().size() > ControlTuning.STASH_PIPE_MAX) {
            lines.add(Component.translatable("gui.feedback.stash.err.pipe_long", "stash", String.valueOf(ControlTuning.STASH_PIPE_MAX)));
            status = 1;
            return;
        }
        background = item.background() || detach;
        List<String> in = null;
        for (int i = 0; i < item.pipe().size(); i++) {
            StashParser.Cmd cmd = item.pipe().get(i);
            List<String> out = new ArrayList<>();
            try {
                List<String> argv = new ArrayList<>();
                for (StashParser.Word w : cmd.words())
                    argv.addAll(expand(w, fs));
                status = argv.isEmpty() ? 0 : call(argv, in, out, fs, 0);
                if (cmd.out() != null) {
                    List<String> target = expand(cmd.out(), fs);
                    if (target.size() != 1)
                        throw new StashFs.Err("ambiguous", "");
                    fs.write(StashFs.resolve(cwd, target.get(0)), join(out), cmd.append());
                    out = new ArrayList<>();
                }
            } catch (StashFs.Err e) {
                err(item.pipe().get(i).words().isEmpty() ? "stash" : first(cmd), e);
                status = 1;
                out = new ArrayList<>();
            }
            if (i == item.pipe().size() - 1) {
                int shown = 0;
                for (String l : out) {
                    if (shown++ >= ControlTuning.STASH_OUT_LINES) {
                        lines.add(Component.translatable("gui.feedback.stash.truncated", ControlTuning.STASH_OUT_LINES));
                        break;
                    }
                    lines.add(Component.literal(l));
                }
            }
            in = out;
        }
    }

    private static String first(StashParser.Cmd cmd) {
        StringBuilder b = new StringBuilder();
        for (StashParser.Seg s : cmd.words().get(0).segs())
            b.append(s.text());
        return b.toString();
    }

    private static String join(List<String> lines) {
        return lines.isEmpty() ? "" : String.join("\n", lines) + "\n";
    }

    private void err(String cmd, StashFs.Err e) {
        lines.add(Component.translatable(e.key.startsWith("syntax") ? "gui.feedback.stash." + e.key : "gui.feedback.stash.err." + e.key, cmd, e.arg));
    }

    // --- words ---------------------------------------------------------------------------------------------------------

    /** A word with its variables filled in and, if it holds an unquoted {@code *} or {@code ?}, the names it matches. */
    private List<String> expand(StashParser.Word w, StashFs fs) {
        StringBuilder text = new StringBuilder();
        List<Boolean> live = new ArrayList<>();
        for (StashParser.Seg s : w.segs()) {
            String t = s.quote() == '\'' ? s.text() : vars(s.text());
            for (char c : t.toCharArray()) {
                text.append(c);
                live.add(s.quote() == 0 && (c == '*' || c == '?'));
            }
        }
        if (!live.contains(true))
            return List.of(text.toString());
        String pattern = text.toString();
        int slash = pattern.lastIndexOf('/');
        String dir = slash < 0 ? "." : slash == 0 ? "/" : pattern.substring(0, slash), name = pattern.substring(slash + 1);
        if (live.subList(0, slash + 1).contains(true))
            return List.of(pattern);
        List<String> found = new ArrayList<>();
        try {
            for (String n : fs.list(StashFs.resolve(cwd, dir)))
                if (glob(name, n) && (name.startsWith(".") || !n.startsWith(".")) && found.size() < ControlTuning.STASH_GLOB_MAX)
                    found.add(slash < 0 ? n : (dir.equals("/") ? "/" : dir + "/") + n);
        } catch (StashFs.Err e) {
            // no such folder: the word stays as written
        }
        return found.isEmpty() ? List.of(pattern) : found;
    }

    private String vars(String t) {
        if (t.indexOf('$') < 0)
            return t;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c != '$' || i + 1 >= t.length()) {
                out.append(c);
                continue;
            }
            int j = i + 1;
            String name;
            if (t.charAt(j) == '{') {
                int end = t.indexOf('}', j);
                if (end < 0) {
                    out.append(c);
                    continue;
                }
                name = t.substring(j + 1, end);
                j = end + 1;
            } else if (t.charAt(j) == '?') {
                name = "?";
                j++;
            } else {
                int k = j;
                while (k < t.length() && (Character.isLetterOrDigit(t.charAt(k)) || t.charAt(k) == '_'))
                    k++;
                if (k == j) {
                    out.append(c);
                    continue;
                }
                name = t.substring(j, k);
                j = k;
            }
            out.append(name.equals("?") ? String.valueOf(status) : name.equals("PWD") ? cwd : env.getOrDefault(name, ""));
            i = j - 1;
        }
        return out.toString();
    }

    /** {@code *} any run, {@code ?} any one character. */
    static boolean glob(String pattern, String text) {
        int p = 0, t = 0, star = -1, mark = 0;
        while (t < text.length()) {
            if (p < pattern.length() && (pattern.charAt(p) == '?' || pattern.charAt(p) == text.charAt(t))) {
                p++;
                t++;
            } else if (p < pattern.length() && pattern.charAt(p) == '*') {
                star = p++;
                mark = t;
            } else if (star >= 0) {
                p = star + 1;
                t = ++mark;
            } else {
                return false;
            }
        }
        while (p < pattern.length() && pattern.charAt(p) == '*')
            p++;
        return p == pattern.length();
    }

    /** The grep pattern: {@code ^} and {@code $} anchor, {@code .} is any one character, everything else is itself. */
    static boolean match(String pattern, String text, boolean ignoreCase) {
        if (ignoreCase) {
            pattern = pattern.toLowerCase(Locale.ROOT);
            text = text.toLowerCase(Locale.ROOT);
        }
        boolean head = pattern.startsWith("^"), tail = pattern.endsWith("$") && !pattern.endsWith("\\$");
        String core = pattern.substring(head ? 1 : 0, pattern.length() - (tail ? 1 : 0));
        for (int s = 0; s + core.length() <= text.length(); s++) {
            if (head && s > 0)
                break;
            int e = s + core.length();
            if (tail && e != text.length())
                continue;
            boolean ok = true;
            for (int i = 0; i < core.length() && ok; i++)
                ok = core.charAt(i) == '.' || core.charAt(i) == text.charAt(s + i);
            if (ok)
                return true;
        }
        return false;
    }

    // --- calling -------------------------------------------------------------------------------------------------------

    /** Options and operands of one command: the single-letter flags, those that take a value, and what is left. */
    private static final class Opts {
        final Set<Character> flags = new TreeSet<>();
        final Map<Character, String> vals = new LinkedHashMap<>();
        final List<String> rest = new ArrayList<>();

        Opts(String cmd, List<String> args, String valued) {
            int i = 0;
            for (; i < args.size(); i++) {
                String a = args.get(i);
                if (a.equals("--")) {
                    i++;
                    break;
                }
                if (a.length() < 2 || a.charAt(0) != '-')
                    break;
                for (int j = 1; j < a.length(); j++) {
                    char c = a.charAt(j);
                    if (valued.indexOf(c) < 0)
                        flags.add(c);
                    else {
                        String v = j + 1 < a.length() ? a.substring(j + 1) : i + 1 < args.size() ? args.get(++i) : null;
                        if (v == null)
                            throw new StashFs.Err("usage", cmd);
                        vals.put(c, v);
                        break;
                    }
                }
            }
            rest.addAll(args.subList(Math.min(i, args.size()), args.size()));
        }

        boolean has(char c) {
            return flags.contains(c);
        }

        int num(char c, int dflt, String cmd) {
            try {
                return vals.containsKey(c) ? Integer.parseInt(vals.get(c)) : dflt;
            } catch (NumberFormatException e) {
                throw new StashFs.Err("usage", cmd);
            }
        }
    }

    private String path(String p) {
        return StashFs.resolve(cwd, p);
    }

    /** The absolute path of {@code p} from the folder the session stands in. */
    public String absolute(String p) {
        return path(p);
    }

    private static int number(String s, String cmd) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new StashFs.Err("usage", cmd);
        }
    }

    /** A drive bay named a to d, or by its path /mnt/a. */
    private int bayOf(String s) {
        String t = s.startsWith("/mnt/") ? s.substring(5) : s;
        if (t.length() != 1 || t.charAt(0) < 'a' || t.charAt(0) >= 'a' + host.bays())
            throw new StashFs.Err("no_such", s);
        return t.charAt(0) - 'a';
    }

    private static List<String> split(String text) {
        List<String> out = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
        if (!out.isEmpty() && out.get(out.size() - 1).isEmpty())
            out.remove(out.size() - 1);
        return out;
    }

    /** What a command reads: the named files joined, or its input when none are named. */
    private List<String> input(List<String> files, @Nullable List<String> in, StashFs fs) {
        if (files.isEmpty())
            return in == null ? List.of() : in;
        List<String> out = new ArrayList<>();
        for (String f : files)
            out.addAll(split(fs.text(path(f))));
        return out;
    }

    /** One command with its words and input; returns its status. */
    private int call(List<String> argv, @Nullable List<String> in, List<String> out, StashFs fs, int depth) {
        String name = argv.get(0);
        List<String> args = argv.subList(1, argv.size());
        String alias = aliases.get(name);
        if (alias != null && depth < 4) {
            List<String> pre = new ArrayList<>();
            var cmds = StashParser.parse(alias);
            if (!cmds.isEmpty() && !cmds.get(0).pipe().isEmpty())
                for (StashParser.Word w : cmds.get(0).pipe().get(0).words())
                    pre.addAll(expand(w, fs));
            pre.addAll(args);
            return pre.isEmpty() ? 0 : call(pre, in, out, fs, depth + 1);
        }
        if (COMMANDS.contains(name)) {
            if (args.size() == 1 && args.get(0).equals("--help")) {
                lines.add(Component.translatable("gui.feedback.stash.man." + name));
                return 0;
            }
            return builtin(name, args, in, out, fs);
        }
        ComputerFile exe = executable(name, fs);
        if (exe == null)
            throw new StashFs.Err("not_found", name);
        return start(exe, args, out);
    }

    @Nullable
    private ComputerFile executable(String name, StashFs fs) {
        List<String> tries = new ArrayList<>();
        if (name.contains("/"))
            tries.add(path(name));
        else
            for (String dir : env.getOrDefault("PATH", "").split(":"))
                if (!dir.isEmpty())
                    tries.add(path(dir) + (path(dir).equals("/") ? "" : "/") + name);
        for (String t : tries) {
            StashFs.Stat st = fs.stat(t);
            if (st != null && st.type() == 'p')
                return new ComputerFile(ComputerFile.Kind.PROGRAM, StashFs.base(t), programNbt(fs.text(t)));
        }
        return null;
    }

    private static net.minecraft.nbt.CompoundTag programNbt(String text) {
        return ComputerFiles.program("", text).data();
    }

    /** Runs a program file with {@code args} for its {@code argv}: waited on a while in the foreground (what it prints is {@code out}, so a pipe sees it), else a job. */
    private int start(ComputerFile exe, List<String> args, List<String> out) {
        var r = host.run(exe.name(), ComputerFiles.graphOf(exe), List.copyOf(args), !background);
        if (r.error() != null)
            throw new StashFs.Err(r.error(), exe.name());
        out.addAll(r.out());
        if (r.stop() != null) {
            lines.add(r.stop());
            return 1;
        }
        if (r.running())
            lines.add(Component.translatable(background ? "gui.feedback.stash.started" : "gui.feedback.stash.still_running", r.job(), exe.name()));
        return 0;
    }

    // --- the command table ---------------------------------------------------------------------------------------------

    private int builtin(String cmd, List<String> a, @Nullable List<String> in, List<String> out, StashFs fs) {
        switch (cmd) {
            case "pwd" -> out.add(cwd);
            case "echo" -> {
                boolean newline = !(a.size() > 0 && a.get(0).equals("-n"));
                out.add(String.join(" ", newline ? a : a.subList(1, a.size())));
            }
            case "clear" -> clear = true;
            case "cd" -> {
                String target = a.isEmpty() ? "/home" : path(a.get(0));
                StashFs.Stat st = fs.stat(target);
                if (st == null)
                    throw new StashFs.Err("no_such", a.get(0));
                if (!st.folder())
                    throw new StashFs.Err("not_folder", a.get(0));
                cwd = target;
            }
            case "ls" -> ls(new Opts(cmd, a, ""), out, fs);
            case "cat" -> out.addAll(input(a, in, fs));
            case "head", "tail" -> {
                Opts o = new Opts(cmd, a, "n");
                int n = Math.max(0, o.num('n', 10, cmd));
                if (cmd.equals("tail") && o.has('f')) {
                    if (o.rest.size() != 1)
                        throw new StashFs.Err("usage", cmd);
                    fs.text(path(o.rest.get(0)));
                    follow = "tail -n " + n + " " + quote(o.rest.get(0));
                }
                List<String> src = input(o.rest, in, fs);
                out.addAll(cmd.equals("head") ? src.subList(0, Math.min(n, src.size())) : src.subList(Math.max(0, src.size() - n), src.size()));
            }
            case "wc" -> {
                Opts o = new Opts(cmd, a, "");
                List<String> src = input(o.rest, in, fs);
                int words = 0, chars = 0;
                for (String l : src) {
                    words += l.isBlank() ? 0 : l.trim().split("\\s+").length;
                    chars += l.length() + 1;
                }
                boolean all = !o.has('l') && !o.has('w') && !o.has('c');
                List<String> parts = new ArrayList<>();
                if (all || o.has('l'))
                    parts.add(String.valueOf(src.size()));
                if (all || o.has('w'))
                    parts.add(String.valueOf(words));
                if (all || o.has('c'))
                    parts.add(String.valueOf(chars));
                out.add(String.join(" ", parts));
            }
            case "grep" -> {
                Opts o = new Opts(cmd, a, "");
                if (o.rest.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                String pattern = o.rest.get(0);
                List<String> files = o.rest.subList(1, o.rest.size());
                int hits = 0;
                for (int f = 0; f < Math.max(1, files.size()); f++) {
                    List<String> src = files.isEmpty() ? input(List.of(), in, fs) : input(List.of(files.get(f)), null, fs);
                    for (int i = 0; i < src.size(); i++)
                        if (match(pattern, src.get(i), o.has('i')) != o.has('v')) {
                            hits++;
                            out.add((files.size() > 1 ? files.get(f) + ":" : "") + (o.has('n') ? (i + 1) + ":" : "") + src.get(i));
                        }
                }
                return hits == 0 ? 1 : 0;
            }
            case "sort" -> {
                Opts o = new Opts(cmd, a, "");
                List<String> src = new ArrayList<>(input(o.rest, in, fs));
                src.sort(o.has('n') ? (x, y) -> Double.compare(lead(x), lead(y)) : String::compareTo);
                if (o.has('r'))
                    java.util.Collections.reverse(src);
                if (o.has('u'))
                    src = new ArrayList<>(new java.util.LinkedHashSet<>(src));
                out.addAll(src);
            }
            case "uniq" -> {
                Opts o = new Opts(cmd, a, "");
                List<String> src = input(o.rest, in, fs);
                for (int i = 0; i < src.size();) {
                    int j = i;
                    while (j < src.size() && src.get(j).equals(src.get(i)))
                        j++;
                    out.add(o.has('c') ? (j - i) + " " + src.get(i) : src.get(i));
                    i = j;
                }
            }
            case "cut" -> {
                Opts o = new Opts(cmd, a, "df");
                if (!o.vals.containsKey('f'))
                    throw new StashFs.Err("usage", cmd);
                String d = o.vals.getOrDefault('d', "\t");
                List<Integer> cols = new ArrayList<>();
                try {
                    for (String f : o.vals.get('f').split(","))
                        cols.add(Integer.parseInt(f.trim()));
                } catch (NumberFormatException e) {
                    throw new StashFs.Err("usage", cmd);
                }
                for (String l : input(o.rest, in, fs)) {
                    String[] p = l.split(java.util.regex.Pattern.quote(d), -1);
                    List<String> keep = new ArrayList<>();
                    for (int c : cols)
                        if (c >= 1 && c <= p.length)
                            keep.add(p[c - 1]);
                    out.add(String.join(d, keep));
                }
            }
            case "tee" -> {
                Opts o = new Opts(cmd, a, "");
                List<String> src = in == null ? List.of() : in;
                for (String f : o.rest)
                    fs.write(path(f), join(src), o.has('a'));
                out.addAll(src);
            }
            case "sed" -> sed(a, in, out, fs);
            case "xargs" -> {
                if (a.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                List<String> argv = new ArrayList<>(a);
                if (in != null)
                    for (String l : in)
                        if (!l.isBlank())
                            argv.addAll(Arrays.asList(l.trim().split("\\s+")));
                return call(argv, null, out, fs, 0);
            }
            case "mkdir" -> {
                Opts o = new Opts(cmd, a, "");
                if (o.rest.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                for (String d : o.rest) {
                    String abs = path(d);
                    if (o.has('p'))
                        mkdirs(abs, fs);
                    else
                        fs.mkdir(abs);
                }
            }
            case "rmdir" -> {
                if (a.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                for (String d : a)
                    fs.rmdir(path(d));
            }
            case "touch" -> {
                if (a.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                for (String f : a)
                    fs.touch(path(f));
            }
            case "rm" -> {
                Opts o = new Opts(cmd, a, "");
                if (o.rest.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                for (String f : o.rest) {
                    if (o.has('f') && fs.stat(path(f)) == null)
                        continue;
                    fs.rm(path(f), o.has('r'));
                }
            }
            case "cp", "mv" -> {
                Opts o = new Opts(cmd, a, "");
                if (o.rest.size() < 2)
                    throw new StashFs.Err("usage", cmd);
                String dest = path(o.rest.get(o.rest.size() - 1));
                StashFs.Stat ds = fs.stat(dest);
                if (o.rest.size() > 2 && (ds == null || !ds.folder()))
                    throw new StashFs.Err("not_folder", o.rest.get(o.rest.size() - 1));
                for (String src : o.rest.subList(0, o.rest.size() - 1))
                    fs.copy(path(src), dest, o.has('r') || o.has('R'), cmd.equals("mv"));
            }
            case "find" -> find(a, out, fs);
            case "df" -> df(out, fs);
            case "du" -> {
                if (a.isEmpty())
                    out.add(fs.bytes(cwd) + " " + cwd);
                for (String f : a)
                    out.add(fs.bytes(path(f)) + " " + path(f));
            }
            case "help" -> {
                lines.add(Component.translatable("gui.feedback.stash.help", String.join(" ", COMMANDS)));
                return 0;
            }
            case "man" -> {
                if (a.isEmpty() || !COMMANDS.contains(a.get(0)))
                    throw new StashFs.Err("no_manual", a.isEmpty() ? "" : a.get(0));
                lines.add(Component.translatable("gui.feedback.stash.man." + a.get(0)));
            }
            case "alias" -> {
                if (a.isEmpty())
                    aliases.forEach((k, v) -> out.add(k + "='" + v + "'"));
                for (String s : a) {
                    int eq = s.indexOf('=');
                    if (eq < 0)
                        out.add(aliases.containsKey(s) ? s + "='" + aliases.get(s) + "'" : "");
                    else if (eq == 0 || aliases.size() >= ControlTuning.CRON_MAX_LINES * 4)
                        throw new StashFs.Err("usage", cmd);
                    else
                        aliases.put(s.substring(0, eq), s.substring(eq + 1));
                }
            }
            case "export" -> {
                if (a.isEmpty())
                    env.forEach((k, v) -> out.add(k + "=" + v));
                for (String s : a) {
                    int eq = s.indexOf('=');
                    if (eq <= 0 || env.size() >= 32 && !env.containsKey(s.substring(0, eq)))
                        throw new StashFs.Err("usage", cmd);
                    env.put(s.substring(0, eq), s.substring(eq + 1));
                }
            }
            case "watch" -> {
                if (a.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                String line = String.join(" ", a.stream().map(Stash::quote).toList());
                for (StashParser.Item item : StashParser.parse(line))
                    for (StashParser.Cmd c : item.pipe())
                        if (c.out() != null || !LOOKING.contains(first(c)))
                            throw new StashFs.Err("watch_only_looks", first(c));
                follow = line;
            }
            case "run" -> {
                if (a.isEmpty())
                    throw new StashFs.Err("usage", cmd);
                ComputerFile exe = executable(a.get(0), fs);
                if (exe == null)
                    throw new StashFs.Err("not_found", a.get(0));
                return start(exe, a.subList(1, a.size()), out);
            }
            case "jobs" -> {
                for (var j : host.jobs())
                    out.add(j.id() + " " + j.name());
            }
            case "kill" -> {
                if (a.size() != 1)
                    throw new StashFs.Err("usage", cmd);
                int id;
                try {
                    id = Integer.parseInt(a.get(0));
                } catch (NumberFormatException e) {
                    throw new StashFs.Err("usage", cmd);
                }
                if (!host.kill(id))
                    throw new StashFs.Err("no_such_job", a.get(0));
            }
            case "every" -> every(a, out, fs);
            case "monitor" -> {
                int id = 0;
                if (!a.isEmpty()) {
                    id = number(a.get(0), cmd);
                    host.monitorJob(id);
                }
                List<String> m = host.monitor(id);
                if (m.isEmpty())
                    throw new StashFs.Err("no_such_job", a.isEmpty() ? "" : a.get(0));
                out.addAll(m);
            }
            case "links" -> {
                if (a.isEmpty())
                    out.addAll(host.links());
                else if (a.size() == 3 && a.get(0).equals("rename")) {
                    String why = host.renameLink(a.get(1), a.get(2));
                    if (why != null)
                        throw new StashFs.Err(why, a.get(1));
                } else
                    throw new StashFs.Err("usage", cmd);
            }
            case "eject" -> {
                if (a.size() != 1)
                    throw new StashFs.Err("usage", cmd);
                String why = host.eject(bayOf(a.get(0)));
                if (why != null)
                    throw new StashFs.Err(why, a.get(0));
            }
            case "install" -> {
                if (a.size() != 1)
                    throw new StashFs.Err("usage", cmd);
                int bay = bayOf(a.get(0));
                var m = host.loadMedium(bay);
                if (m == null || m.printed() == null || m.printed().kind() != ComputerFile.Kind.APP)
                    throw new StashFs.Err("not_app", a.get(0));
                String name = m.printed().name();
                fs.copy("/mnt/" + (char) ('a' + bay) + "/" + name, "/" + name, false, true);
            }
            case "print" -> {
                if (a.size() != 2)
                    throw new StashFs.Err("usage", cmd);
                String p = path(a.get(0));
                StashFs.Stat st = fs.stat(p);
                if (st == null || st.type() != 'p')
                    throw new StashFs.Err("not_program", a.get(0));
                int bay = bayOf(a.get(1));
                var m = host.loadMedium(bay);
                if (m == null)
                    throw new StashFs.Err("no_such", a.get(1));
                if (!host.saveMedium(bay, ComputerFiles.program(StashFs.base(p), fs.text(p)), m.files()))
                    throw new StashFs.Err("medium_full", a.get(1));
            }
            case "erase" -> {
                if (a.size() != 1)
                    throw new StashFs.Err("usage", cmd);
                int bay = bayOf(a.get(0));
                var m = host.loadMedium(bay);
                if (m == null)
                    throw new StashFs.Err("no_such", a.get(0));
                if (!host.saveMedium(bay, null, m.files()))
                    throw new StashFs.Err("read_only", a.get(0));
            }
            case "calc" -> {
                if (!host.hasApp("calc"))
                    throw new StashFs.Err("not_installed", cmd);
                String expr = String.join(" ", a);
                double v = CalcEval.eval(expr);
                if (a.isEmpty() || Double.isNaN(v) || Double.isInfinite(v))
                    throw new StashFs.Err(a.isEmpty() ? "usage" : "bad_expression", a.isEmpty() ? cmd : expr);
                out.add(CalcEval.show(v));
            }
            case "convert" -> {
                if (!host.hasApp("converter"))
                    throw new StashFs.Err("not_installed", cmd);
                if (a.size() < 2 || a.size() > 3)
                    throw new StashFs.Err("usage", cmd);
                double amount;
                try {
                    amount = Double.parseDouble(a.get(0));
                } catch (NumberFormatException e) {
                    throw new StashFs.Err("usage", cmd);
                }
                String from = a.get(1).toLowerCase(java.util.Locale.ROOT);
                ComputerUnits.Group g = ComputerUnits.groupOf(from);
                if (g == null)
                    throw new StashFs.Err("no_such_unit", a.get(1));
                double base = amount * ComputerUnits.unit(g, from).base();
                if (a.size() == 3) {
                    ComputerUnits.Unit to = ComputerUnits.unit(g, a.get(2).toLowerCase(java.util.Locale.ROOT));
                    if (to == null)
                        throw new StashFs.Err("no_such_unit", a.get(2));
                    out.add(CalcEval.show(base / to.base()) + " " + to.key());
                } else
                    for (ComputerUnits.Unit u : g.units())
                        out.add(CalcEval.show(base / u.base()) + " " + u.key());
            }
            case "set" -> {
                if (a.isEmpty())
                    host.settings().forEach((k, v) -> out.add(k + " " + v));
                else if (a.size() == 2) {
                    String why = host.set(a.get(0), a.get(1));
                    if (why != null)
                        throw new StashFs.Err(why, a.get(0));
                } else
                    throw new StashFs.Err("usage", cmd);
            }
            case "edit", "zepto" -> throw new StashFs.Err("edit_here", cmd);
            case "viz", "edmac" -> throw new StashFs.Err(host.hasApp(cmd) ? "edit_here" : "not_installed", cmd);
            default -> throw new StashFs.Err("not_found", cmd);
        }
        return 0;
    }

    private static String quote(String s) {
        return s.matches("[A-Za-z0-9_./~*?=+,:@%-]+") ? s : "'" + s.replace("'", "'\\''") + "'";
    }

    private static double lead(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\s*-?\\d+(\\.\\d+)?").matcher(s);
        return m.find() ? Double.parseDouble(m.group().trim()) : 0;
    }

    private void mkdirs(String abs, StashFs fs) {
        String built = "";
        for (String s : abs.split("/")) {
            if (s.isEmpty())
                continue;
            built += "/" + s;
            StashFs.Stat st = fs.stat(built);
            if (st == null)
                fs.mkdir(built);
            else if (!st.folder())
                throw new StashFs.Err("not_folder", built);
        }
    }

    private void ls(Opts o, List<String> out, StashFs fs) {
        List<String> targets = o.rest.isEmpty() ? List.of(".") : o.rest;
        for (String t : targets) {
            String abs = path(t);
            StashFs.Stat st = fs.stat(abs);
            if (st == null)
                throw new StashFs.Err("no_such", t);
            boolean lng = o.has('l') || abs.startsWith("/dev/") && abs.length() > 5;
            if (!st.folder()) {
                out.add(entry(StashFs.base(abs), st, lng));
                continue;
            }
            if (targets.size() > 1)
                out.add(t + ":");
            for (String n : fs.list(abs)) {
                StashFs.Stat c = fs.stat((abs.equals("/") ? "" : abs) + "/" + n);
                if (c != null && (!n.startsWith(".") || o.has('a')))
                    out.add(entry(n, c, lng));
            }
        }
    }

    private static String entry(String name, StashFs.Stat st, boolean lng) {
        String shown = name + (st.folder() ? "/" : "");
        if (!lng)
            return shown;
        char type = st.type() == 'c' && st.writable() ? 'w' : st.type();
        String size = st.folder() ? "-" : st.type() == 'c' ? st.unit() : st.bytes() >= 1024 ? st.bytes() / 1024 + "k" : st.bytes() + "b";
        return type + " " + " ".repeat(Math.max(0, 6 - size.length())) + size + " " + shown;
    }

    private void find(List<String> a, List<String> out, StashFs fs) {
        List<String> rest = new ArrayList<>(a);
        String start = rest.isEmpty() || rest.get(0).startsWith("-") ? "." : rest.remove(0);
        String name = null, type = null, dimension = null;
        for (int i = 0; i < rest.size(); i += 2) {
            if (i + 1 >= rest.size())
                throw new StashFs.Err("usage", "find");
            switch (rest.get(i)) {
                case "-name" -> name = rest.get(i + 1);
                case "-type" -> type = rest.get(i + 1);
                case "-dimension" -> dimension = rest.get(i + 1);
                default -> throw new StashFs.Err("usage", "find");
            }
        }
        String abs = path(start);
        if (fs.stat(abs) == null)
            throw new StashFs.Err("no_such", start);
        walk(abs, start.equals(".") ? "." : start, name, type, dimension, out, fs, 0);
    }

    private void walk(String abs, String shown, @Nullable String name, @Nullable String type, @Nullable String dimension, List<String> out, StashFs fs, int depth) {
        if (out.size() >= ControlTuning.STASH_FIND_MAX || depth > ControlTuning.FOLDER_DEPTH_MAX + 2)
            return;
        StashFs.Stat st = fs.stat(abs);
        if (st == null)
            return;
        boolean ok = (name == null || glob(name, StashFs.base(abs))) && (type == null || type.equals(st.folder() ? "d" : "f"))
                && (dimension == null || st.type() == 'c' && st.unit().equals(dimension));
        if (ok)
            out.add(shown);
        if (st.folder())
            for (String n : fs.list(abs))
                walk((abs.equals("/") ? "" : abs) + "/" + n, (shown.endsWith("/") ? shown : shown + "/") + n, name, type, dimension, out, fs, depth + 1);
    }

    private void sed(List<String> a, @Nullable List<String> in, List<String> out, StashFs fs) {
        if (a.isEmpty() || a.get(0).length() < 4 || a.get(0).charAt(0) != 's')
            throw new StashFs.Err("usage", "sed");
        String e = a.get(0);
        char d = e.charAt(1);
        int mid = e.indexOf(d, 2);
        int end = mid < 0 ? -1 : e.indexOf(d, mid + 1);
        if (mid < 0 || end < 0 || mid == 2)
            throw new StashFs.Err("usage", "sed");
        String from = e.substring(2, mid), to = e.substring(mid + 1, end), flags = e.substring(end + 1);
        for (String l : input(a.subList(1, a.size()), in, fs))
            out.add(flags.contains("g") ? l.replace(from, to) : l.replaceFirst(java.util.regex.Pattern.quote(from), java.util.regex.Matcher.quoteReplacement(to)));
    }

    private void df(List<String> out, StashFs fs) {
        lines.add(Component.translatable("gui.feedback.stash.df_head"));
        out.add("/ " + fs.fileCount() + "/" + ControlTuning.INTERNAL_DISK_FILES + " " + fs.folderCount() + "/" + ControlTuning.INTERNAL_DISK_FOLDERS + " " + fs.totalBytes() + "b");
        for (int i = 0; i < host.bays(); i++)
            if (host.hasMedium(i)) {
                var m = host.loadMedium(i);
                int files = m.printed() == null ? 0 : 1, folders = 0, bytes = m.printed() == null ? 0 : m.printed().bytes();
                for (var f : m.files()) {
                    files += f.fileCount();
                    folders += f.folderCount();
                    bytes += f.bytes();
                }
                out.add("/mnt/" + (char) ('a' + i) + " " + files + "/" + m.capacity() + " " + folders + " " + bytes + "b");
            }
    }

    /** {@code every 30s run script} adds a crontab line; no words lists them; {@code -d n} deletes line n. */
    private void every(List<String> a, List<String> out, StashFs fs) {
        List<String> now = fs.stat(CRONTAB) == null ? new ArrayList<>() : new ArrayList<>(split(fs.text(CRONTAB)));
        now.removeIf(String::isBlank);
        if (a.isEmpty()) {
            for (int i = 0; i < now.size(); i++)
                out.add((i + 1) + " " + now.get(i));
            return;
        }
        if (a.get(0).equals("-d")) {
            int n;
            try {
                n = Integer.parseInt(a.get(1));
            } catch (RuntimeException e) {
                throw new StashFs.Err("usage", "every");
            }
            if (n < 1 || n > now.size())
                throw new StashFs.Err("no_such", a.get(1));
            now.remove(n - 1);
        } else {
            if (a.size() < 2 || interval(a.get(0)) < 0)
                throw new StashFs.Err("usage", "every");
            if (now.size() >= ControlTuning.CRON_MAX_LINES)
                throw new StashFs.Err("cron_full", String.valueOf(ControlTuning.CRON_MAX_LINES));
            now.add(a.get(0) + " " + String.join(" ", a.subList(1, a.size()).stream().map(Stash::quote).toList()));
        }
        if (fs.stat("/etc") == null)
            fs.mkdir("/etc");
        fs.write(CRONTAB, join(now), false);
    }

    /** A period such as {@code 30s}, {@code 2m} or {@code 100t} in ticks, or -1 if it is none or too short. */
    public static int interval(String s) {
        if (s.length() < 2)
            return -1;
        try {
            long n = Long.parseLong(s.substring(0, s.length() - 1));
            long ticks = switch (s.charAt(s.length() - 1)) {
                case 't' -> n;
                case 's' -> n * 20;
                case 'm' -> n * 1200;
                default -> -1;
            };
            return ticks < ControlTuning.CRON_MIN_TICKS || ticks > 24L * 60 * 60 * 20 ? -1 : (int) ticks;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // --- startup and schedule ------------------------------------------------------------------------------------------

    /** Starts a session: variables and aliases cleared, then {@code /etc/stashrc} and {@code ~/.stashrc} run; what they print is kept. */
    public List<Component> startup() {
        reset();
        List<Component> said = new ArrayList<>();
        StashFs fs = new StashFs(host);
        if (fs.stat("/home") == null && !host.locked()) {
            try {
                fs.mkdir("/home");
                fs.commit();
            } catch (StashFs.Err e) {
                // no room for a home folder: the session starts without one
            }
            fs = new StashFs(host);
        }
        List<String> rc = new ArrayList<>();
        for (String f : new String[] { "/etc/stashrc", "/home/.stashrc" })
            if (fs.stat(f) != null && fs.stat(f).type() == 'n')
                rc.addAll(split(fs.text(f)));
        int run = 0;
        for (String l : rc) {
            if (l.isBlank() || l.trim().startsWith("#"))
                continue;
            if (run++ >= ControlTuning.STASH_RC_LINES)
                break;
            said.addAll(run(l).lines());
        }
        cwd = "/home";
        return said;
    }

    /** The lines of {@code /etc/rc} that start when the Computer gets power: not blank, not a comment, the first {@code STASH_RC_LINES}. */
    public static List<String> rc(StashHost host) {
        StashFs fs = new StashFs(host);
        List<String> out = new ArrayList<>();
        StashFs.Stat st = fs.stat(RC);
        if (st == null || st.type() != 'n')
            return out;
        for (String l : split(fs.text(RC)))
            if (!l.isBlank() && !l.trim().startsWith("#") && out.size() < ControlTuning.STASH_RC_LINES)
                out.add(l);
        return out;
    }

    /** The crontab lines as (period in ticks, line) pairs; a bad line is skipped. */
    public static List<Map.Entry<Integer, String>> crontab(StashHost host) {
        StashFs fs = new StashFs(host);
        List<Map.Entry<Integer, String>> out = new ArrayList<>();
        StashFs.Stat st = fs.stat(CRONTAB);
        if (st == null || st.type() != 'n')
            return out;
        for (String l : split(fs.text(CRONTAB))) {
            int sp = l.indexOf(' ');
            int period = sp < 0 ? -1 : interval(l.substring(0, sp));
            if (period > 0 && out.size() < ControlTuning.CRON_MAX_LINES)
                out.add(Map.entry(period, l.substring(sp + 1)));
        }
        return out;
    }

    // --- completion ----------------------------------------------------------------------------------------------------

    /** Completes the last word of {@code line}: a command name if it starts a command, else a path. */
    public Completion complete(String line) {
        int cut = Math.max(Math.max(line.lastIndexOf(' '), line.lastIndexOf('|')), Math.max(line.lastIndexOf(';'), line.lastIndexOf('&'))) + 1;
        String head = line.substring(0, cut), word = line.substring(cut);
        boolean command = head.trim().isEmpty() || "|;&".indexOf(head.trim().charAt(head.trim().length() - 1)) >= 0;
        StashFs fs = new StashFs(host);
        TreeSet<String> options = new TreeSet<>();
        try {
            if (command && !word.contains("/")) {
                for (String c : COMMANDS)
                    if (c.startsWith(word))
                        options.add(c);
                aliases.keySet().stream().filter(c -> c.startsWith(word)).forEach(options::add);
                for (String dir : env.getOrDefault("PATH", "").split(":"))
                    if (!dir.isEmpty() && fs.stat(path(dir)) != null && fs.stat(path(dir)).folder())
                        for (String n : fs.list(path(dir))) {
                            StashFs.Stat s = fs.stat((path(dir).equals("/") ? "" : path(dir)) + "/" + n);
                            if (n.startsWith(word) && s != null && s.type() == 'p')
                                options.add(n);
                        }
            } else {
                int slash = word.lastIndexOf('/');
                String dir = slash < 0 ? "." : slash == 0 ? "/" : word.substring(0, slash), name = word.substring(slash + 1);
                String abs = path(dir);
                for (String n : fs.list(abs))
                    if (n.startsWith(name)) {
                        StashFs.Stat s = fs.stat((abs.equals("/") ? "" : abs) + "/" + n);
                        options.add(n + (s != null && s.folder() ? "/" : ""));
                    }
                String prefix = slash < 0 ? "" : word.substring(0, slash + 1);
                TreeSet<String> full = new TreeSet<>();
                options.forEach(o -> full.add(prefix + o));
                options.clear();
                options.addAll(full);
            }
        } catch (StashFs.Err e) {
            options.clear();
        }
        if (options.isEmpty())
            return new Completion(line, List.of());
        String common = options.first();
        for (String o : options)
            while (!o.startsWith(common))
                common = common.substring(0, common.length() - 1);
        boolean one = options.size() == 1 && !common.endsWith("/");
        return new Completion(head + common + (one ? " " : ""), options.size() > 1 ? new ArrayList<>(options) : List.of());
    }
}
