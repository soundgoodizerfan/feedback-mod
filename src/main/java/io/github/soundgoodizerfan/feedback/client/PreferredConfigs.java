// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.toml.TomlFormat;

import io.github.soundgoodizerfan.feedback.Feedback;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.neoforged.fml.ModList;

/**
 * The settings of other mods that suit Feedback better, offered once by the first-launch screen
 * ({@code PreferredConfigScreen}). The entries are data, {@code assets/feedback/preferred_configs.json}, so a compat item adds one with a
 * JSON object and its lang text; nothing here names a mod. An entry is shown only when every mod it lists is loaded
 * ({@link ModList#isLoaded}) and, for a recommendation, its {@code absent} mod is not.
 *
 * <p>Three kinds:
 * <ul>
 * <li>{@code config-edit}: write {@code value} at {@code path} in {@code file} (relative to the game directory). {@code format} is
 * {@code toml} (NightConfig; a missing file is created) or {@code cfg} (the Placebo/Forge category file Apothic mods use:
 * {@code category { S:"name"=value }}; a missing file or block is created, Placebo fills the rest at its next load).</li>
 * <li>{@code datapack-flag}: turn on the built-in datapack {@code pack} ({@code resourcepacks/<pack>} in the jar): Apply adds it to
 * {@link ClientSettings#addPreferredPack}, and {@code FirstLaunchEvents.Packs} registers it as always active when it is listed.</li>
 * <li>{@code recommend}: a line with no action (a mod that cannot be installed from here).</li>
 * </ul>
 * Text is {@code feedback.preferred.<id>.title} (the mod's name) and {@code feedback.preferred.<id>.desc} (what would change).
 */
public final class PreferredConfigs {

    private PreferredConfigs() {}

    public enum Kind { CONFIG_EDIT, DATAPACK_FLAG, RECOMMEND }

    /** One offered setting. {@code value} is the JSON primitive as written, kept so a number stays a number. */
    public record Entry(String id, Kind kind, List<String> mods, String absent, String format, String file, List<String> path,
                        JsonElement value, String pack) {

        public String titleKey() {
            return "feedback.preferred." + id + ".title";
        }

        public String descKey() {
            return "feedback.preferred." + id + ".desc";
        }

        /** Something Apply does (a recommendation does nothing). */
        public boolean actionable() {
            return kind != Kind.RECOMMEND;
        }
    }

    private static final String RESOURCE = "/assets/feedback/preferred_configs.json";
    private static List<Entry> all;

    /** Every entry in the data file, loaded once. */
    public static synchronized List<Entry> all() {
        if (all == null) {
            List<Entry> out = new ArrayList<>();
            try (InputStream in = PreferredConfigs.class.getResourceAsStream(RESOURCE)) {
                if (in != null) {
                    JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (JsonElement e : root.getAsJsonArray("entries"))
                        out.add(parse(e.getAsJsonObject()));
                }
            } catch (IOException | RuntimeException e) {
                Feedback.LOGGER.warn("feedback/preferred: {} could not be read: {}", RESOURCE, e.toString());
            }
            all = List.copyOf(out);
        }
        return all;
    }

    private static Entry parse(JsonObject o) {
        Kind kind = switch (o.get("kind").getAsString()) {
            case "config-edit" -> Kind.CONFIG_EDIT;
            case "datapack-flag" -> Kind.DATAPACK_FLAG;
            case "recommend" -> Kind.RECOMMEND;
            default -> throw new IllegalArgumentException("unknown kind " + o.get("kind"));
        };
        return new Entry(o.get("id").getAsString(), kind, strings(o, "mods"), str(o, "absent"), str(o, "format"), str(o, "file"),
                strings(o, "path"), o.get("value"), str(o, "pack"));
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsString() : null;
    }

    private static List<String> strings(JsonObject o, String key) {
        List<String> out = new ArrayList<>();
        if (o.has(key))
            for (JsonElement e : (JsonArray) o.get(key))
                out.add(e.getAsString());
        return out;
    }

    /** The entries that apply to this installation: every listed mod loaded, the {@code absent} mod not. */
    public static List<Entry> offered() {
        return offered(ModList.get()::isLoaded);
    }

    public static List<Entry> offered(Predicate<String> loaded) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : all())
            if (e.mods().stream().allMatch(loaded) && (e.absent() == null || !loaded.test(e.absent())))
                out.add(e);
        return out;
    }

    /** What an Apply of one entry did: {@code ok}, and for the log where it wrote. */
    public record Result(Entry entry, boolean ok, String detail) {}

    /**
     * Applies one entry. A config edit writes under {@code gameDir}; a datapack flag lists its pack in the client config. Logs one
     * {@code feedback/preferred} line either way. Never throws.
     */
    public static Result apply(Entry e, Path gameDir) {
        try {
            String detail = switch (e.kind()) {
                case CONFIG_EDIT -> editConfig(e, gameDir);
                case DATAPACK_FLAG -> {
                    ClientSettings.addPreferredPack(e.pack());
                    yield "datapack " + e.pack() + " listed in feedback-client.toml preferredPacks (active after a restart)";
                }
                case RECOMMEND -> "recommendation only";
            };
            Feedback.LOGGER.info("feedback/preferred: applied {} -> {}", e.id(), detail);
            return new Result(e, true, detail);
        } catch (IOException | RuntimeException ex) {
            Feedback.LOGGER.warn("feedback/preferred: could not apply {}: {}", e.id(), ex.toString());
            return new Result(e, false, ex.toString());
        }
    }

    private static String editConfig(Entry e, Path gameDir) throws IOException {
        Path file = gameDir.resolve(e.file());
        switch (e.format()) {
            case "toml" -> editToml(file, e.path(), e.value());
            case "cfg" -> editCfg(file, e.path().get(0), e.path().get(1), e.value().getAsString());
            default -> throw new IOException("unknown format " + e.format());
        }
        return e.file() + " " + String.join(".", e.path()) + " = " + e.value();
    }

    /** Sets one value in a TOML file, keeping everything else it holds; creates the file (and its folder) when absent. */
    static void editToml(Path file, List<String> path, JsonElement value) throws IOException {
        if (file.getParent() != null)
            Files.createDirectories(file.getParent());
        try (FileConfig c = FileConfig.builder(file, TomlFormat.instance()).sync().build()) {
            c.load();
            Object v = value.getAsJsonPrimitive().isBoolean() ? (Object) value.getAsBoolean()
                    : value.getAsJsonPrimitive().isNumber() ? (Object) value.getAsDouble() : value.getAsString();
            c.set(path, v);
            c.save();
        }
    }

    /**
     * Sets {@code name} inside {@code category { ... }} of a Placebo {@code .cfg} file. The existing line keeps its type prefix; a new one
     * is a string ({@code S:}), which Placebo reads for any scalar. A missing block or file is created.
     */
    static void editCfg(Path file, String category, String name, String value) throws IOException {
        String text = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
        Files.createDirectories(file.getParent());
        Files.writeString(file, editCfgText(text, category, name, value), StandardCharsets.UTF_8);
    }

    static String editCfgText(String text, String category, String name, String value) {
        String quoted = name.matches("[A-Za-z0-9_.-]+") ? name : "\"" + name + "\"";
        Pattern open = Pattern.compile("^\\s*" + Pattern.quote(category) + "\\s*\\{\\s*$", Pattern.MULTILINE);
        Matcher m = open.matcher(text);
        if (!m.find())
            return text + (text.isEmpty() || text.endsWith("\n") ? "" : "\n") + "\n" + category + " {\n    S:" + quoted + "=" + value + "\n}\n";
        int bodyStart = m.end();
        Matcher close = Pattern.compile("^\\s*\\}\\s*$", Pattern.MULTILINE).matcher(text);
        int end = close.find(bodyStart) ? close.start() : text.length();
        String body = text.substring(bodyStart, end);
        Pattern line = Pattern.compile("^(\\s*[A-Za-z]:)(?:\"" + Pattern.quote(name) + "\"|" + Pattern.quote(name) + ")\\s*=.*$", Pattern.MULTILINE);
        Matcher lm = line.matcher(body);
        String newBody = lm.find()
                ? body.substring(0, lm.start()) + lm.group(1) + quoted + "=" + value + body.substring(lm.end())
                : (body.endsWith("\n") ? body : body + "\n") + "    S:" + quoted + "=" + value + "\n";
        return text.substring(0, bodyStart) + newBody + text.substring(end);
    }
}
