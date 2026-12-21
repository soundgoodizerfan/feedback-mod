// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.devtool;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.jei.JeiShots;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The dev client as a tool with no one at the keyboard. When the environment variable {@code FEEDBACK_DEVTOOL} is set the client loads (or makes) a
 * creative world called {@code devtool}, then waits for request files and answers each one, so only the first request pays for the game starting.
 * {@code scripts/devtool.sh} starts it (off screen unless asked for a window) with a fresh world, drops requests and prints the answers.
 *
 * <p>The variable is {@code key=value} pairs joined by {@code ;}: {@code dir} (the folder requests arrive in, required), {@code size} (window
 * size, default 1920x1080: the game caps the GUI scale so 320x240 GUI pixels fit) and {@code idle} (seconds without a request before the client
 * quits, default 900).
 *
 * <p>A request is a file {@code <dir>/<id>.req} (written as {@code .tmp} and renamed): one task per line, blank lines and {@code #} lines
 * ignored, a line is {@code <task> [options]} with options {@code key=value} joined by {@code ;}. The task is {@code wiki} ({@link WikiTask}) or else
 * a screen to take pictures of ({@link ScreenTask}). The answer is {@code <id>.done}: the tasks' lines, a failed one beginning {@code FAILED}. A
 * request named {@code quit.req} stops the client.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class DevTool {

    private static final Map<String, String> CONFIG = parse(System.getenv("FEEDBACK_DEVTOOL"));
    private static final String WORLD = "devtool";

    private enum Phase { TITLE, WORLD, IDLE, WORKING, DEAD }

    private static Phase phase = Phase.TITLE;
    private static int ticks, mark, activity;
    private static boolean readyWritten;
    private static final Deque<Map<String, String>> QUEUE = new ArrayDeque<>();
    private static Map<String, String> line;
    private static DevTask task;
    private static File request;
    private static List<String> answer = new ArrayList<>();

    private DevTool() {
    }

    static {
        // The game's own thread can hang in a loading loop where no tick runs, so a plain thread says where it is, for whoever reads the folder.
        if (CONFIG.containsKey("dir")) {
            Thread t = new Thread(() -> {
                while (true) {
                    try {
                        Minecraft mc = Minecraft.getInstance();
                        write(new File(dir(), "state"), List.of("phase=" + phase + " ticks=" + ticks + " screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getName())
                                + " overlay=" + (mc.getOverlay() == null ? "none" : mc.getOverlay().getClass().getSimpleName())
                                + " player=" + (mc.player != null) + " level=" + (mc.level != null)));
                        Thread.sleep(3000);
                    } catch (Exception e) {
                        return;
                    }
                }
            }, "feedback-devtool-state");
            t.setDaemon(true);
            t.start();
        }
    }

    /** {@code key=value} pairs joined by {@code ;}. */
    private static Map<String, String> parse(String raw) {
        Map<String, String> out = new LinkedHashMap<>();
        if (raw == null || raw.isBlank())
            return out;
        for (String pair : raw.split(";")) {
            int eq = pair.indexOf('=');
            if (eq > 0)
                out.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
        }
        return out;
    }

    private static File dir() {
        return new File(CONFIG.get("dir"));
    }

    private static void write(File file, List<String> lines) {
        try {
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Feedback.LOGGER.error("dev tool: cannot write {}", file, e);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!CONFIG.containsKey("dir") || phase == Phase.DEAD)
            return;
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        switch (phase) {
            case TITLE -> title(mc);
            case WORLD -> world(mc);
            case IDLE -> {
                if (mc.screen instanceof PauseScreen)
                    mc.setScreen(null);
                idle(mc);
            }
            case WORKING -> work(mc);
            default -> {
            }
        }
    }

    private static void title(Minecraft mc) {
        // An unfocused window would open the pause menu (and pause the world) whenever it is behind another window.
        mc.options.pauseOnLostFocus = false;
        // A window behind others is throttled by the compositor; a swap that waits on vsync then waits on the compositor.
        if (ticks == 1) {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
        }
        if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ticks > 40) {
            if (mc.getLevelSource().levelExists(WORLD))
                mc.createWorldOpenFlows().openWorld(WORLD, () -> write(new File(dir(), "ready"), List.of("could not open the world")));
            else {
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(4242L, false, false), WorldPresets::createNormalWorldDimensions, mc.screen);
            }
            phase = Phase.WORLD;
            mark = ticks;
        }
    }

    private static void world(Minecraft mc) {
        if (ticks == mark + 1) {
            String[] wh = CONFIG.getOrDefault("size", "1920x1080").split("x");
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
        }
        // Pause, and any screen a mod opens on joining (MCA's Destiny picker), would keep the world from ever being ready.
        if (mc.screen instanceof PauseScreen || mc.screen != null && mc.player != null)
            mc.setScreen(null);
        if (mc.player != null && mc.level != null && mc.screen == null && ticks - mark > 60) {
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                for (String c : List.of("time set noon", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear"))
                    server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), c);
            });
            phase = Phase.IDLE;
            activity = ticks;
        }
    }

    private static void idle(Minecraft mc) {
        if (!readyWritten) {
            readyWritten = true;
            write(new File(dir(), "ready"), List.of("ready"));
        }
        if (ticks % 5 != 0)
            return;
        File[] found = dir().listFiles((d, n) -> n.endsWith(".req"));
        if (found != null && found.length > 0) {
            Arrays.sort(found);
            request = found[0];
            activity = ticks;
            if (request.getName().equals("quit.req")) {
                request.delete();
                phase = Phase.DEAD;
                mc.stop();
                return;
            }
            answer = new ArrayList<>();
            try {
                for (String text : Files.readAllLines(request.toPath())) {
                    text = text.trim();
                    if (text.isEmpty() || text.startsWith("#"))
                        continue;
                    int sp = text.indexOf(' ');
                    Map<String, String> s = parse(sp < 0 ? "" : text.substring(sp + 1));
                    s.put("task", sp < 0 ? text : text.substring(0, sp));
                    QUEUE.add(s);
                }
            } catch (Exception e) {
                answer.add("FAILED: cannot read the request: " + e);
            }
            next(mc);
        } else if (ticks - activity > 20 * Integer.parseInt(CONFIG.getOrDefault("idle", "900"))) {
            phase = Phase.DEAD;
            mc.stop();
        }
    }

    /** The next task of the request, or the answer when there are no more. */
    private static void next(Minecraft mc) {
        line = QUEUE.poll();
        if (line != null && line.getOrDefault("jei", "").endsWith("*"))
            expand();
        if (line != null && line.get("task").equals("screens"))
            expandScreens();
        if (line == null) {
            if (request != null) {
                write(new File(request.getPath().replaceAll("\\.req$", ".done")), answer);
                request.delete();
                request = null;
            }
            phase = Phase.IDLE;
            activity = ticks;
            return;
        }
        task = task(line);
        phase = Phase.WORKING;
        mark = ticks;
    }

    /** {@code jei=feedback:*} (or just {@code *}): one picture task per recipe category of that namespace, in the order JEI lists them. */
    private static void expand() {
        String namespace = line.get("jei").replace("*", "").replace(":", "");
        List<Map<String, String>> expanded = new ArrayList<>();
        for (String uid : JeiShots.categories(namespace)) {
            Map<String, String> one = new LinkedHashMap<>(line);
            one.put("jei", uid);
            one.put("out", line.get("out") + "_" + uid.replace(':', '_'));
            expanded.add(one);
        }
        if (expanded.isEmpty())
            answer.add("FAILED " + line.get("jei") + ": JEI has no such categories (is it up?)");
        for (int i = expanded.size() - 1; i >= 0; i--)
            QUEUE.addFirst(expanded.get(i));
        line = QUEUE.poll();
    }

    /**
     * {@code screens out=<folder>}: one cropped picture of the screen of every block of this mod that has one, named by the
     * block, for the web wiki. A block that opens nothing when used by an empty hand is reported and skipped.
     */
    private static void expandScreens() {
        List<Map<String, String>> expanded = new ArrayList<>();
        BuiltInRegistries.BLOCK.entrySet().stream().sorted(java.util.Comparator.comparing(e -> e.getKey().location().toString())).forEach(e -> {
            var id = e.getKey().location();
            if (!id.getNamespace().equals(Feedback.MOD_ID) || !(e.getValue() instanceof EntityBlock holder))
                return;
            // A block gives its menu either from its block entity or as it is used; the second kind's menu is named after the block.
            if (!(holder.newBlockEntity(BlockPos.ZERO, e.getValue().defaultBlockState()) instanceof MenuProvider) && !BuiltInRegistries.MENU.containsKey(id))
                return;
            Map<String, String> one = new LinkedHashMap<>();
            one.put("task", id.toString());
            one.put("out", line.get("out") + "/" + id.getPath());
            one.put("crop", "1");
            expanded.add(one);
        });
        for (int i = expanded.size() - 1; i >= 0; i--)
            QUEUE.addFirst(expanded.get(i));
        line = QUEUE.poll();
    }

    private static DevTask task(Map<String, String> line) {
        return line.get("task").equals("wiki") ? new WikiTask(new File(line.get("out")), "1".equals(line.get("lint"))) : new ScreenTask(line);
    }

    private static void work(Minecraft mc) {
        try {
            if (task.tick(mc, answer)) {
                next(mc);
                return;
            }
            if (task.alive())
                mark = ticks;
            if (ticks - mark > task.timeout())
                throw new IllegalStateException("timed out");
        } catch (Exception e) {
            Feedback.LOGGER.error("dev tool: {} failed", DevTask.name(line), e);
            answer.add("FAILED " + DevTask.name(line) + ": " + e.getMessage());
            if (mc.screen != null && mc.player != null) {
                mc.player.closeContainer();
                mc.setScreen(null);
            }
            next(mc);
        }
    }
}
