// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.devtool;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiCheck;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.compat.jei.JeiShots;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code <block id> [options]} or {@code jei jei=<category>}: a screen to PNGs with its overlap report ({@link GuiCheck}). Options are
 * {@code out} (path without extension, required), {@code commands} (server commands run first, joined by {@code |}), {@code buttons} (menu button
 * ids clicked in order), {@code clicks} ({@code x:y} GUI pixels, left button), {@code tabs} ({@code auto} reads the menu's {@code BTN_TAB} and
 * {@code TABS}; or {@code N} or {@code N:base}: one picture per tab, clicking each tab's button in turn, files {@code <out>_tab<i>}), {@code scale}
 * (GUI scales to capture at, comma separated, default 2; 0 is auto; files {@code ..._s<scale>.png}), {@code wait} (ticks to let the screen settle,
 * default 40), {@code crop=1} (keep only the container screen and its tabs; a block opening any other screen fails), and for a JEI category {@code pages} (default 6, or {@code all}) and {@code png=overlaps}.
 */
final class ScreenTask implements DevTask {

    private enum Phase { OPEN, SETTLE, ACTIONS, VARIANT, VARWAIT, RESCALE, CAPTURE, CLOSE }

    /** One picture to take: which tab (a menu button to click first, or -1) and the file suffix it gets. */
    private record Variant(String suffix, int button, boolean scroll) {
        Variant(String suffix, int button) {
            this(suffix, button, false);
        }
    }

    private final Map<String, String> shot;
    private final java.util.Set<String> seen = new java.util.HashSet<>();
    private Phase phase = Phase.OPEN;
    /** Pointer moves held for the picture: run after the last layout, never released. */
    private final List<Runnable> holds = new java.util.ArrayList<>();
    private int ticks, mark, nextAction, variantIndex, scaleIndex, originalScale = -1, pagesWithOverlaps;
    private boolean opened, clientTried;
    private ClientSettings.CastLayout layoutBefore;
    private List<String> answer;
    private List<Runnable> actions = new ArrayList<>();
    private List<Variant> variants = new ArrayList<>();

    ScreenTask(Map<String, String> shot) {
        this.shot = shot;
    }

    @Override
    public int timeout() {
        return shot.containsKey("jei") ? 20 * 900 : 20 * 60;
    }

    @Override
    public boolean tick(Minecraft mc, List<String> answer) {
        this.answer = answer;
        ticks++;
        switch (phase) {
            case OPEN -> open(mc);
            case SETTLE -> {
                if (ticks - mark >= Integer.parseInt(shot.getOrDefault("wait", "40"))) {
                    buildActions(mc);
                    phase = Phase.ACTIONS;
                    mark = ticks;
                }
            }
            case ACTIONS -> {
                if (nextAction >= actions.size()) {
                    if (ticks - mark >= 8) {
                        buildVariants(mc);
                        variantIndex = 0;
                        phase = Phase.VARIANT;
                    }
                } else if (ticks - mark >= 5) {
                    actions.get(nextAction++).run();
                    mark = ticks;
                }
            }
            case VARIANT -> {
                Variant v = variants.get(variantIndex);
                if (v.button() >= 0 && mc.screen instanceof AbstractContainerScreen<?> s)
                    mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId, v.button());
                if (v.scroll() && mc.screen != null)
                    mc.screen.mouseScrolled(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0, 0, -1);
                mark = ticks;
                phase = Phase.VARWAIT;
            }
            case VARWAIT -> {
                if (ticks - mark >= 12) {
                    scaleIndex = 0;
                    phase = Phase.RESCALE;
                }
            }
            case RESCALE -> {
                // The GUI scale is the player's setting (0 is auto); the screen is laid out again for it, as on a real change.
                if (originalScale < 0)
                    originalScale = mc.options.guiScale().get();
                mc.options.guiScale().set(scales().get(scaleIndex));
                mc.resizeDisplay();
                mark = ticks;
                phase = Phase.CAPTURE;
            }
            case CAPTURE -> {
                // The world's opening messages would lie over a picture.
                mc.gui.getChat().clearMessages(false);
                // A held drag is begun after the screen was laid out for the scale (a layout cancels a drag), a few ticks before the picture.
                if (!holds.isEmpty() && ticks - mark == 6) {
                    holds.forEach(Runnable::run);
                    holds.clear();
                }
                held(mc);
                if (ticks - mark >= 14 + Integer.parseInt(shot.getOrDefault("after", "0")))
                    capture(mc);
            }
            case CLOSE -> {
                if (layoutBefore != null) {
                    ClientSettings.castLayout(layoutBefore);
                    layoutBefore = null;
                }
                if (mc.screen != null && mc.player != null) {
                    mc.player.closeContainer();
                    mc.setScreen(null);
                }
                if (originalScale >= 0) {
                    mc.options.guiScale().set(originalScale);
                    mc.resizeDisplay();
                    originalScale = -1;
                }
                return ticks - mark >= 6;
            }
        }
        return false;
    }

    /** GUI pixels kept round a cropped screen; the top holds the folder tabs. */
    private static final int CROP_SIDE = 4, CROP_TOP = 22, CROP_BOTTOM = 4;

    /** The part of {@code whole} the open container screen covers; closes {@code whole}. */
    private static NativeImage cropped(Minecraft mc, NativeImage whole) {
        try (whole) {
            if (!(mc.screen instanceof AbstractContainerScreen<?> screen))
                throw new IllegalStateException("not a container screen");
            double scale = mc.getWindow().getGuiScale();
            int x = (int) Math.max(0, (screen.getGuiLeft() - CROP_SIDE) * scale), y = (int) Math.max(0, (screen.getGuiTop() - CROP_TOP) * scale);
            int width = (int) Math.min(whole.getWidth() - x, (screen.getXSize() + 2 * CROP_SIDE) * scale);
            int height = (int) Math.min(whole.getHeight() - y, (screen.getYSize() + CROP_TOP + CROP_BOTTOM) * scale);
            NativeImage out = new NativeImage(width, height, false);
            whole.copyRect(out, x, y, 0, 0, width, height, false, false);
            return out;
        }
    }

    private void close() {
        phase = Phase.CLOSE;
        mark = ticks;
    }

    /** Server side: run the commands, put the block in front of the player and use it, so the real menu opens and syncs. */
    private void open(Minecraft mc) {
        if (!opened && shot.containsKey("jei")) {
            opened = true;
            if (!JeiShots.open(shot.get("jei")))
                throw new IllegalStateException("JEI has no category " + shot.get("jei"));
            return;
        }
        if (!opened && "marks".equals(shot.get("task"))) {
            // Not a block: a type's blueprint marks over its model (scripts/devtool.sh marks type=<id> [parts=all|a,b] [variants=socket:variant,..] [axes=socket.axis:value,..] [seed=N] [yaw=..] [pitch=..]).
            opened = true;
            mc.setScreen(io.github.soundgoodizerfan.feedback.client.bench.MarksShot.of(shot));
            return;
        }
        if (!opened && "design_fix".equals(shot.get("task"))) {
            // Not a block: the prototype write-up game on a sheet of its own, once the commands' items have arrived.
            if (ticks - mark < 20) {
                if (ticks - mark == 1)
                    commands(mc);
                return;
            }
            opened = true;
            mc.setScreen(io.github.soundgoodizerfan.feedback.client.minigame.DesignFixShot.of(shot));
            return;
        }
        if ("hud".equals(shot.get("task"))) {
            // Not a block and no screen: the cast HUD in play (scripts/devtool.sh hud [layout=hero] [casts=uppercut:0,chase:130] [stamina=60]), a cast's figure being its wait.
            if (ticks - mark == 1)
                commands(mc);
            if (ticks - mark < 30)
                return;
            layoutBefore = ClientSettings.castLayout(); // the developer's own setting, put back at the end
            if (shot.containsKey("layout"))
                ClientSettings.castLayout(ClientSettings.CastLayout.valueOf(shot.get("layout").toUpperCase(java.util.Locale.ROOT)));
            var state = CastState.EMPTY.withStamina(Integer.parseInt(shot.getOrDefault("stamina", "100")));
            List<Integer> waits = new ArrayList<>(state.waits());
            String[] casts = shot.getOrDefault("casts", "uppercut").split(",");
            for (int i = 0; i < Math.min(casts.length, CastState.SLOTS); i++) {
                String[] v = casts[i].split(":");
                state = state.slotted(i, v[0]);
                waits.set(i, v.length > 1 ? Integer.parseInt(v[1]) : 0);
            }
            CastState.set(mc.player, state.withWaits(waits)); // this client's copy alone: the server does not send its own until it changes
            phase = Phase.SETTLE;
            mark = ticks;
            return;
        }
        if (!opened && "feedback:preferred_configs".equals(shot.get("task"))) {
            // Not a block: the first-launch popup, with every entry of the data file whatever is installed.
            opened = true;
            mc.setScreen(new io.github.soundgoodizerfan.feedback.client.gui.PreferredConfigScreen(null,
                    io.github.soundgoodizerfan.feedback.client.PreferredConfigs.all()));
            return;
        }
        if (!opened) {
            opened = true;
            var server = mc.getSingleplayerServer();
            String[] commands = shot.getOrDefault("commands", "").isEmpty() ? new String[0] : shot.get("commands").split("\\|");
            ResourceLocation id = ResourceLocation.tryParse(shot.get("task"));
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                for (String c : commands)
                    server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), c.trim());
                if (shot.containsKey("knife"))
                    DevKnife.give(sp, "hammer".equals(shot.get("knife")) ? "hammer_head" : "blade");
                var block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
                if (block == null)
                    return;
                var pos = sp.blockPosition().relative(sp.getDirection(), 2);
                var level = sp.serverLevel();
                level.setBlock(pos, block.defaultBlockState(), 3);
                level.getBlockState(pos).useWithoutItem(level, sp, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            });
            return;
        }
        if (mc.screen != null && ticks - mark > 3) {
            phase = Phase.SETTLE;
            mark = ticks;
        } else if (!clientTried && mc.screen == null && !shot.containsKey("jei") && ticks - mark > 30) {
            // Some blocks open their screen from the client side of the use; a real click does what a player does, on both sides.
            clientTried = true;
            if ("skills".equals(shot.get("task"))) { // not a block: the skill screen, once the commands have synced (scripts/devtool.sh skills commands='feedback set skill grant 9|...')
                io.github.soundgoodizerfan.feedback.client.screen.StyleScreen.open();
                return;
            }
            var pos = mc.player.blockPosition().relative(mc.player.getDirection(), 2);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        } else if (ticks - mark > 20 * 8)
            throw new IllegalStateException(shot.containsKey("jei") ? "the recipes screen did not open" : "the block did not open a screen");
    }

    /** Runs the shot's server commands as the player, with every permission. */
    private void commands(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
            for (String c : shot.getOrDefault("commands", "").split("\\|"))
                if (!c.isBlank())
                    server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), c.trim());
        });
    }

    /** Key presses timed like the pointer work: {@code tkeys=key:N[,..]} presses and lets go key code {@code key} N ticks after the picture's layout. */
    private void keys(Minecraft mc, int at) {
        if (!shot.containsKey("tkeys"))
            return;
        for (String c : shot.get("tkeys").split(",")) {
            String[] v = c.trim().split(":");
            if (at == Integer.parseInt(v[1]) && mc.screen != null) {
                mc.screen.keyPressed(Integer.parseInt(v[0]), 0, 0);
                if (mc.screen != null)
                    mc.screen.keyReleased(Integer.parseInt(v[0]), 0, 0);
            }
        }
    }

    private void buildActions(Minecraft mc) {
        actions = new ArrayList<>();
        nextAction = 0;
        String buttons = shot.getOrDefault("buttons", "");
        if (!buttons.isEmpty())
            for (String b : buttons.split(","))
                actions.add(() -> {
                    if (mc.screen instanceof AbstractContainerScreen<?> s)
                        mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId, Integer.parseInt(b.trim()));
                });
        String clicks = shot.getOrDefault("clicks", "");
        if (!clicks.isEmpty())
            for (String c : clicks.split(",")) {
                String[] xy = c.trim().split(":");
                double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]);
                actions.add(() -> {
                    if (mc.screen != null) {
                        mc.screen.mouseClicked(x, y, 0);
                        mc.screen.mouseReleased(x, y, 0);
                    }
                });
            }
        if (shot.containsKey("drags"))
            dragActions(mc, shot.get("drags"), true);
        if (shot.containsKey("late"))
            for (String c : shot.get("late").split(",")) {
                String[] withButton = c.trim().split("@");
                int button = withButton.length > 1 ? Integer.parseInt(withButton[1]) : 0;
                String[] xy = withButton[0].split(":");
                double x = Double.parseDouble(xy[0]), y = Double.parseDouble(xy[1]);
                holds.add(() -> {
                    if (mc.screen != null) {
                        mc.screen.mouseClicked(x, y, button);
                        mc.screen.mouseReleased(x, y, button);
                    }
                });
            }
        if (shot.containsKey("hold"))
            dragActions(mc, shot.get("hold"), false);
    }

    /**
     * Timed pointer work after a {@code hold=}: {@code release=x:y:N} lets the left button go N ticks after the hold began, and
     * {@code tclick=x:y:N[,..]} clicks N ticks after the late clicks and holds ran (a skip), and {@code sweep=x0:x1:y:N} moves the held pointer side to side between x0 and x1 for N ticks (a shake).
     */
    private void held(Minecraft mc) {
        int at = ticks - mark - 6;
        if (at < 0 || mc.screen == null)
            return;
        keys(mc, at);
        if (shot.containsKey("sweep")) {
            String[] v = shot.get("sweep").split(":");
            double x0 = Double.parseDouble(v[0]), x1 = Double.parseDouble(v[1]), y = Double.parseDouble(v[2]);
            int n = Integer.parseInt(v[3]);
            if (at > 0 && at <= n) {
                // A leg takes four ticks; the pointer moves in two events a tick.
                double f = (at % 8) < 4 ? (at % 4) / 3.0 : 1.0 - (at % 4) / 3.0;
                double x = x0 + (x1 - x0) * f;
                point(mc, x, y);
                mc.screen.mouseMoved(x, y);
                mc.screen.mouseDragged(x, y, 0, 0, 0);
            }
        }
        if (shot.containsKey("tclick"))
            for (String c : shot.get("tclick").split(",")) {
                String[] v = c.trim().split(":");
                if (at == Integer.parseInt(v[2])) {
                    mc.screen.mouseClicked(Double.parseDouble(v[0]), Double.parseDouble(v[1]), 0);
                    mc.screen.mouseReleased(Double.parseDouble(v[0]), Double.parseDouble(v[1]), 0);
                }
            }
        if (shot.containsKey("tpress")) {
            String[] v = shot.get("tpress").split(":");
            if (at == Integer.parseInt(v[2]))
                mc.screen.mouseClicked(Double.parseDouble(v[0]), Double.parseDouble(v[1]), 0);
        }
        if (shot.containsKey("release")) {
            String[] v = shot.get("release").split(":");
            if (at == Integer.parseInt(v[2]))
                mc.screen.mouseReleased(Double.parseDouble(v[0]), Double.parseDouble(v[1]), 0);
        }
    }

    /** Puts the game's own pointer at a GUI pixel: a screen that reads the mouse itself (the brewing bench) sees no event. */
    private static void point(Minecraft mc, double x, double y) {
        var w = mc.getWindow();
        try {
            for (String axis : new String[] {"xpos", "ypos"}) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(axis);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, axis.equals("xpos") ? x * w.getScreenWidth() / w.getGuiScaledWidth() : y * w.getScreenHeight() / w.getGuiScaledHeight());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Drags, from {@code drags=x:y>x:y[@button]} (GUI pixels from the window's top-left, comma separated): press, move in steps, release. {@code hold=} is the same
     * without the release, so the picture is taken with the pointer held.
     */
    private void dragActions(Minecraft mc, String list, boolean release) {
        List<Runnable> actions = release ? this.actions : this.holds;
        for (String d : list.split(",")) {
            String[] b = d.trim().split("@");
            int button = b.length > 1 ? Integer.parseInt(b[1]) : 0;
            String[] ends = b[0].split(">");
            String[] a = ends[0].split(":"), z = ends[1].split(":");
            double x0 = Double.parseDouble(a[0]), y0 = Double.parseDouble(a[1]), x1 = Double.parseDouble(z[0]), y1 = Double.parseDouble(z[1]);
            actions.add(() -> {
                point(mc, x0, y0);
                if (mc.screen != null)
                    mc.screen.mouseClicked(x0, y0, button);
            });
            for (int i = 1; i <= 3; i++) {
                double f = i / 3.0, x = x0 + (x1 - x0) * f, y = y0 + (y1 - y0) * f;
                actions.add(() -> {
                    point(mc, x, y);
                    if (mc.screen != null)
                        mc.screen.mouseDragged(x, y, button, x1 - x0, y1 - y0);
                });
            }
            if (release)
                actions.add(() -> {
                    if (mc.screen != null)
                        mc.screen.mouseReleased(x1, y1, button);
                });
        }
    }

    /** One picture, or one per tab: {@code tabs=auto} asks the open menu for its {@code BTN_TAB} and {@code TABS}; {@code N} or {@code N:base} says them. */
    private void buildVariants(Minecraft mc) {
        variants = new ArrayList<>();
        if (shot.containsKey("jei")) {
            // One picture per page of the category's recipes, scrolling the recipe area; the end is when a page comes round again.
            String pages = shot.getOrDefault("pages", "6");
            int n = pages.equals("all") ? 400 : Integer.parseInt(pages);
            for (int i = 0; i < n; i++)
                variants.add(new Variant("_p" + i, -1, i > 0));
            return;
        }
        String tabs = shot.getOrDefault("tabs", "");
        int count = 0, base = 0;
        if (tabs.equals("auto") && mc.screen instanceof AbstractContainerScreen<?> s) {
            try {
                Class<?> menu = s.getMenu().getClass();
                count = menu.getField("TABS").getInt(null);
                base = menu.getField("BTN_TAB").getInt(null);
            } catch (ReflectiveOperationException e) {
                answer.add("no tabs: " + s.getMenu().getClass().getSimpleName() + " has no public TABS and BTN_TAB");
            }
        } else if (!tabs.isEmpty() && !tabs.equals("auto")) {
            String[] nb = tabs.split(":");
            count = Integer.parseInt(nb[0]);
            base = nb.length > 1 ? Integer.parseInt(nb[1]) : 0;
        }
        if (count <= 1)
            variants.add(new Variant("", -1));
        else
            for (int i = 0; i < count; i++)
                variants.add(new Variant("_tab" + i, base + i));
    }

    /** The GUI scales to capture at, from {@code scale=2,3}; 2 when none is given, 0 is auto. */
    private List<Integer> scales() {
        List<Integer> out = new ArrayList<>();
        for (String v : shot.getOrDefault("scale", "2").split(","))
            out.add(Integer.parseInt(v.trim()));
        return out;
    }

    private void capture(Minecraft mc) {
        try {
            int scale = scales().get(scaleIndex);
            String stem = shot.get("out") + variants.get(variantIndex).suffix() + "_s" + scale;
            File png = new File(stem + ".png"), txt = new File(stem + ".txt");
            png.getParentFile().mkdirs();
            List<String> lines = new ArrayList<>(mc.screen == null ? List.of("no screen open") : GuiCheck.report(mc, mc.screen, -1, -1));
            lines.add(0, "gui scale " + scale + " (" + mc.getWindow().getGuiScaledWidth() + "x" + mc.getWindow().getGuiScaledHeight() + " GUI pixels)");
            boolean jei = shot.containsKey("jei"), overlaps = lines.stream().anyMatch(l -> l.startsWith("overlap:"));
            // A recipes screen scrolled past its last page comes round to the first: the same strings again mean the category is done.
            String signature = lines.stream().filter(l -> l.startsWith("string:")).collect(java.util.stream.Collectors.joining("\n"));
            boolean repeat = jei && !seen.add(scale + signature);
            if (repeat) {
                variantIndex = variants.size();
                close();
                answer.add(shot.get("jei") + ": " + seen.size() / scales().size() + " pages, " + pagesWithOverlaps + " with overlaps");
                return;
            }
            if (overlaps)
                pagesWithOverlaps++;
            // png=overlaps keeps only the pictures that have an overlap in them, for a sweep over many pages.
            if (!"overlaps".equals(shot.get("png")) || overlaps) {
                var image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
                if (shot.containsKey("crop"))
                    image = cropped(mc, image);
                image.writeToFile(png);
                image.close();
                Files.write(txt.toPath(), lines, StandardCharsets.UTF_8);
                answer.add("screenshot: " + png.getPath());
                lines.stream().filter(l -> !l.startsWith("string:")).forEach(answer::add);
            }
            if (++scaleIndex < scales().size()) {
                phase = Phase.RESCALE;
                return;
            }
            if (++variantIndex < variants.size()) {
                phase = Phase.VARIANT;
                return;
            }
            if (shot.containsKey("jei"))
                answer.add(shot.get("jei") + ": " + seen.size() / scales().size() + " pages, " + pagesWithOverlaps + " with overlaps");
            close();
        } catch (Exception e) {
            throw new IllegalStateException("capture failed: " + e, e);
        }
    }
}
