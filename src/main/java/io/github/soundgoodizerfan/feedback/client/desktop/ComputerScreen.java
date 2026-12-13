// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.Random;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBays;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerMenu;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerSettings;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerSettingsPayload;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Computer's desktop, laid out the way a Plasma desktop is, in phosphor. This class is the shell: the wallpaper, the drive icons, the
 * widgets on the wallpaper and the panel's tray. The windows and the panel's launcher and tasks belong to the
 * {@link Desktop} compositor; each app (Drive, Monitor, Links, Editor, Settings) is a {@link io.github.soundgoodizerfan.feedback.client.desktop.DesktopWindow}.
 *
 * <p>The desktop holds no slots: the icons show what is on each drive and on the internal disk, and the physical bays are the drive way
 * ({@link io.github.soundgoodizerfan.feedback.control.computer.ComputerDriveMenu}, sneak-use). How it looks is the Computer's {@link ComputerSettings}: phosphor (the skin), wallpaper, CRT effects, which widgets show
 * and which side the icons are on. A change shows at once here (the screen keeps its own copy until the server's arrives) and is sent to
 * the server, which keeps it on the block.
 */
public class ComputerScreen extends SkinnedScreen<ComputerMenu> implements ComputerContext {

    private static final int W = ComputerMenu.PANEL_W, H = ComputerMenu.PANEL_H, BAR = ComputerMenu.BAR_H, BAYS = ComputerBays.SIZE, INTERNAL = BAYS;
    private static final int TRACE = 84, ICONS_W = 50;
    /** The wallpaper's top and bottom and the panel's top, relative to the screen; the panel is along the bottom unless the theme puts it up. */
    private int deskTop = 6, deskBottom = H - 4 - BAR - 3, barY = H - 4 - BAR;
    private DesktopTheme theme = DesktopTheme.DEFAULT;
    private boolean colourSeen;
    private static final int WIDGET_W = 88;

    private final Desktop desktop;
    private GuiSkin look;
    private ComputerSettings local, lastSeen;
    private boolean rebuild;
    private int shown;

    /** The scope's last readings of the running program's first sensor, oldest first (a ring). */
    private final float[] trace = new float[TRACE];
    private int traceAt, ticks;
    /** When this screen opened, for the boot splash of a colour screen. */
    private final long bornAt = System.currentTimeMillis();
    private static final long SPLASH_MS = 1500, SPLASH_FADE = 300;
    private int[] circuit;

    /** What the notices last saw: whether each bay held a medium, the newest console line, and whether the first look is done. */
    private final boolean[] bayFull = new boolean[ComputerBays.SIZE];
    private ComputerBlockEntity.LogEntry lastLog;
    private boolean primed;

    /** Whether an app window fills the whole game window. */
    public boolean windowFullscreen() {
        return desktop.anyFullscreen();
    }

    public ComputerScreen(ComputerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, skinFor(menu, settingsOf(menu)));
        local = lastSeen = settingsOf(menu);
        look = skinFor(menu, local);
        colourSeen = colourOf(menu);
        applyEffects();
        desktop = new Desktop(look);
        desktop.register(new DesktopApp("drive", Component.translatable("gui.feedback.computer.drives"), Glyph.DRIVE, false, () -> new DriveWindow(this)));
        desktop.register(new DesktopApp("files", Component.translatable("gui.feedback.computer.files"), Glyph.FILES, true, () -> {
            String manager = ComputerApps.active("files", id -> holds(menu, id));
            return "commander".equals(manager) ? new FilesPanes(this, FilesPanes.Style.COMMANDER) : "exploder".equals(manager) ? new FilesPanes(this, FilesPanes.Style.EXPLODER)
                    : "seeker".equals(manager) ? new FilesPanes(this, FilesPanes.Style.SEEKER) : new FilesWindow(this);
        }));
        desktop.register(new DesktopApp("monitor", Component.translatable("gui.feedback.computer.monitor"), Glyph.MONITOR, true, () -> new MonitorWindow(this)));
        desktop.register(new DesktopApp("diagram", Component.translatable("gui.feedback.computer.diagram"), Glyph.DIAGRAM, true, () -> new DiagramWindow(this)));
        desktop.register(new DesktopApp("links", Component.translatable("gui.feedback.computer.links"), Glyph.LINKS, true, () -> new LinksWindow(this)));
        desktop.register(new DesktopApp("editor", Component.translatable("gui.feedback.computer.editor"), Glyph.EDITOR, false, () -> new EditorWindow(this)));
        desktop.register(new DesktopApp("settings", Component.translatable("gui.feedback.computer.settings"), Glyph.SETTINGS, true, () -> new SettingsWindow(this)));
        desktop.register(new DesktopApp("terminal", Component.translatable("gui.feedback.computer.terminal"), Glyph.TERMINAL, true, () -> new TerminalWindow(this)));
        desktop.register(new DesktopApp("scope", Component.translatable("gui.feedback.computer.scope_app"), Glyph.SCOPE, true, () -> new ScopeWindow(this), () -> installed("scope")));
        desktop.register(new DesktopApp("linkmap", Component.translatable("gui.feedback.computer.linkmap"), Glyph.MAP, true, () -> new LinkMapWindow(this), () -> installed("linkmap")));
        desktop.register(new DesktopApp("notes", Component.translatable("gui.feedback.computer.notes"), Glyph.NOTES, true, () -> new NotesWindow(this), () -> installed("notes")));
        desktop.register(new DesktopApp("converter", Component.translatable("gui.feedback.computer.converter"), Glyph.CONVERT, true, () -> new ConverterWindow(this), () -> installed("converter")));
        desktop.register(new DesktopApp("calc", Component.translatable("gui.feedback.computer.calculator"), Glyph.CALC, true, () -> new CalculatorWindow(this), () -> installed("calc")));
        desktop.register(new DesktopApp("power", Component.translatable("gui.feedback.computer.power"), Glyph.POWER, true, () -> new PowerWindow(this), () -> installed("power")));
        desktop.register(new DesktopApp("arcade", Component.translatable("gui.feedback.computer.arcade"), Glyph.GAME, true, () -> new ArcadeWindow(this), () -> installed("arcade")));
        desktop.register(new DesktopApp("blueprint", Component.translatable("gui.feedback.computer.blueprint"), Glyph.BLUEPRINT, true, () -> new BlueprintWindow(this), () -> installed("blueprint")));
        desktop.register(new DesktopApp("network", Component.translatable("gui.feedback.computer.network"), Glyph.NETWORK, true, () -> new NetworkWindow(this), () -> installed("network")));
        desktop.tray(new Desktop.Tray() {
            @Override
            public int width() {
                return 100;
            }

            @Override
            public void paint(GuiGraphics g, int x, int y, int w, int h) {
                drawTray(g, x, y, w, h);
            }
        });
    }

    @Override
    public void sendFile(int op, int index, int drive) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                new io.github.soundgoodizerfan.feedback.control.computer.ComputerFileActionPayload(menu.getPos(), op, index, drive));
    }

    @Override
    public void toast(Component text) {
        desktop.toast(text);
    }

    /** Whether a disk with this app is in a bay, as the menu's slots show it. */
    @Override
    public boolean installed(String id) {
        return has(menu, id);
    }

    /** The Desktop when it is installed, else the bare terminal. */
    public static net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<ComputerMenu> open(ComputerMenu menu, Inventory inventory, Component title) {
        return ComputerApps.active("desktop", id -> holds(menu, id)) != null ? new ComputerScreen(menu, inventory, title) : new TerminalScreen(menu, inventory, title);
    }

    /** Whether the app runs on the Computer this menu shows: it is installed and no variant ahead of it in its job is. */
    public static boolean has(ComputerMenu menu, String id) {
        return ComputerApps.runs(id, other -> holds(menu, other));
    }

    /** Whether the app is on the Computer this menu shows at all: its file on the internal disk, or a disk with it in a bay. */
    static boolean holds(ComputerMenu menu, String id) {
        ComputerBlockEntity computer = menu.getComputer();
        if (computer != null)
            for (ComputerBlockEntity.FileInfo f : computer.internalFiles())
                if (f.kind() == io.github.soundgoodizerfan.feedback.control.computer.ComputerFile.Kind.APP && f.name().equals(id))
                    return true;
        for (int i = 0; i < ComputerBays.SIZE; i++)
            if (id.equals(ComputerApps.idOf(menu.volume(i))))
                return true;
        return false;
    }

    static ComputerSettings settingsOf(ComputerMenu menu) {
        ComputerBlockEntity computer = menu.getComputer();
        return computer == null ? ComputerSettings.DEFAULT : computer.settings();
    }

    @Override
    public boolean themeWallpaper() {
        return blissWallpaper();
    }

    private boolean blissWallpaper() {
        return theme.bliss() && colourOf(menu);
    }

    @Override
    public boolean colourScreen() {
        return colourOf(menu);
    }

    /** A colour screen gives {@code i} its own hue; any other draws it in {@code plain}. */
    private int hue(int i, int plain) {
        return look.colour() ? look.hue(i) : plain;
    }

    private static boolean colourOf(ComputerMenu menu) {
        ComputerBlockEntity computer = menu.getComputer();
        return computer != null && computer.colourScreen();
    }

    /** The skin the Desktop draws in: its theme's colour skin on a Computer with a colour screen, else the phosphor the settings pick. */
    static GuiSkin skinFor(ComputerMenu menu, ComputerSettings settings) {
        return colourOf(menu) ? Palettes.skin(settings.palette(), DesktopTheme.of(ComputerApps.active("desktop", id -> holds(menu, id))))
                : skinFor(settings);
    }

    static GuiSkin skinFor(ComputerSettings settings) {
        return switch (settings.phosphor()) {
            case GREEN -> GuiSkin.TERMINAL;
            case AMBER -> GuiSkin.TERMINAL_AMBER;
            case WHITE -> GuiSkin.TERMINAL_WHITE;
            case BLUE -> GuiSkin.TERMINAL_BLUE;
        };
    }

    private void applyEffects() {
        TerminalLook.effects(local.scanlines(), local.glow(), local.band(), local.boot());
    }

    // --- ComputerContext --------------------------------------------------------------------

    @Override
    public ComputerMenu menu() {
        return menu;
    }

    @Override
    public ComputerBlockEntity computer() {
        return menu.getComputer();
    }

    @Override
    public void send(int action, int drive) {
        PacketDistributor.sendToServer(new ComputerActionPayload(menu.getPos(), action, drive));
    }

    @Override
    public int drive() {
        return shown;
    }

    @Override
    public void showDrive(int drive) {
        shown = drive;
    }

    @Override
    public ComputerSettings settings() {
        return local;
    }

    @Override
    public void change(ComputerSettings settings) {
        if (settings.equals(local))
            return;
        boolean recolour = settings.phosphor() != local.phosphor() || settings.palette() != local.palette();
        local = settings;
        applyEffects();
        rebuild |= recolour;
        PacketDistributor.sendToServer(new ComputerSettingsPayload(menu.getPos(), settings));
    }

    // --- set-up -----------------------------------------------------------------------------

    @Override
    protected void init() {
        imageWidth = W;
        imageHeight = H;
        super.init();
        look = skinFor(menu, local);
        theme = DesktopTheme.of(ComputerApps.active("desktop", id -> holds(menu, id)));
        if (theme.barTop()) {
            barY = 4;
            deskTop = 4 + BAR + 3;
            deskBottom = H - 6;
        } else {
            barY = H - 4 - BAR;
            deskTop = 6;
            deskBottom = barY - 3;
        }
        desktop.theme(theme);
        boolean right = menu.iconX() == ComputerMenu.ICON_X_RIGHT;
        desktop.area(leftPos + 8, topPos + deskTop + 2, W - 16, deskBottom - deskTop - 4 - (theme.dock() ? Desktop.DOCK_H : 0));
        desktop.spawn(right ? 0 : ICONS_W - 8);
        desktop.bar(leftPos + 4, topPos + barY, W - 8, BAR);
        desktop.rebuild(look);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ComputerBlockEntity computer = menu.getComputer();
        if (computer != null && !computer.settings().equals(lastSeen)) {
            lastSeen = computer.settings();
            local = lastSeen;
            applyEffects();
            rebuild = true;
        }
        if (colourSeen != colourOf(menu)) {
            colourSeen = colourOf(menu);
            rebuild = true;
        }
        if (theme != DesktopTheme.of(ComputerApps.active("desktop", id -> holds(menu, id))))
            rebuild = true;
        if (rebuild) {
            rebuild = false;
            rebuildWidgets();
        }
        desktop.tick();
        notices(computer);
        if (++ticks % 2 == 0) {
            trace[traceAt] = computer == null || computer.attached().isEmpty() ? 0f : computer.attached().get(0).value();
            traceAt = (traceAt + 1) % TRACE;
        }
    }

    /**
     * Toasts: an app disk put into a bay, and what the Computer logs that is worth a notice (programs started and stopped, media moved and
     * wiped, power). The first look only records the state, so opening the desktop does not replay old events.
     */
    private void notices(ComputerBlockEntity computer) {
        for (int i = 0; i < BAYS; i++) {
            boolean in = !menu.volume(i).isEmpty();
            // only app disks: a program medium also comes back to its bay when a program stops or the editor closes, and the log says so
            if (primed && in && !bayFull[i] && ComputerApps.isApp(menu.volume(i)))
                desktop.toast(Component.translatable("gui.feedback.computer.toast.app", menu.volume(i).getHoverName()));
            bayFull[i] = in;
        }
        var entries = computer == null ? java.util.List.<ComputerBlockEntity.LogEntry>of() : computer.logEntries();
        ComputerBlockEntity.LogEntry latest = entries.isEmpty() ? null : entries.get(entries.size() - 1);
        if (primed && latest != null && !latest.equals(lastLog) && !latest.key().startsWith("switch") && !latest.key().equals("edit"))
            desktop.toast(TerminalWindow.text(latest));
        lastLog = latest;
        primed = true;
    }

    /** Sends an unsent edit before the close begins, while the server still has the menu open. */
    @Override
    public void onClose() {
        EditorWindow editor = desktop.window("editor");
        editor.flush();
        NotesWindow notes = desktop.window("notes");
        notes.flush();
        super.onClose();
    }

    // --- drawing --------------------------------------------------------------------------------

    private static int fade(int colour, int alpha) {
        return (colour & 0x00FFFFFF) | (alpha << 24);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        applyEffects();
        look.panel(g, leftPos, topPos, imageWidth, imageHeight);
        drawWallpaper(g);
        drawIcons(g, mx, my);
        drawWidgets(g);
        desktop.render(g, mx, my, partial);
        long age = System.currentTimeMillis() - bornAt;
        if (look.colour() && age < SPLASH_MS) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 450);
            drawSplash(g, age);
            g.pose().popPose();
        }
    }

    /** A second and a half of logo and one line, in the manner of the desktop the Computer runs; it fades out over the last moments. */
    private void drawSplash(GuiGraphics g, long age) {
        int x = leftPos + 4, y = topPos + 4, w = imageWidth - 8, h = imageHeight - 8, cx = x + w / 2, cy = y + h / 2 - 8;
        float fade = age > SPLASH_MS - SPLASH_FADE ? (SPLASH_MS - age) / (float) SPLASH_FADE : 1f;
        int a = Math.round(255 * fade);
        float t = age / (float) SPLASH_MS;
        var font = this.font;
        String name = theme.id();
        int bg, ink = 0xFFFFFFFF;
        String title, line;
        switch (name) {
            case "kobald" -> {
                bg = look.plate();
                ink = look.ink();
                title = "KOBALD";
                line = "Starting the session...";
            }
            case "ked" -> {
                bg = 0xFF1B6EB5;
                title = "KED Plaster";
                line = "Applying the plaster...";
            }
            case "honeycrisp" -> {
                bg = 0xFF000000;
                title = "Honeycrisp";
                line = "";
            }
            case "portholez" -> {
                bg = 0xFF000000;
                title = "Portholez EXP";
                line = "Starting Portholez...";
            }
            default -> {
                bg = look.well();
                ink = look.ink();
                title = "Desktop";
                line = "Starting up...";
            }
        }
        g.fill(x, y, x + w, y + h, Gfx.alpha(bg, a));
        int hue = look.accent();
        switch (name) {
            case "kobald" -> {
                Gfx.roundRect(g, cx - 14, cy - 30, 28, 28, 8, Gfx.alpha(hue, a));
                g.drawString(font, "K", cx - font.width("K") / 2, cy - 20, Gfx.alpha(0xFFFFFFFF, a), false);
            }
            case "ked" -> {
                Gfx.roundRect(g, cx - 22, cy - 22, 44, 14, 7, Gfx.alpha(0xFFF2D9B0, a));
                Gfx.roundRect(g, cx - 8, cy - 22, 16, 14, 2, Gfx.alpha(0xFFE6BF8A, a));
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 2; j++) {
                        g.fill(cx - 19 + i * 2, cy - 19 + j * 5, cx - 18 + i * 2, cy - 18 + j * 5, Gfx.alpha(0xFFC9A06C, a));
                        g.fill(cx + 12 + i * 2, cy - 19 + j * 5, cx + 13 + i * 2, cy - 18 + j * 5, Gfx.alpha(0xFFC9A06C, a));
                    }
            }
            case "honeycrisp" -> {
                int red = Gfx.alpha(0xFFE04532, a);
                Gfx.disc(g, cx - 5, cy - 14, 8, red);
                Gfx.disc(g, cx + 5, cy - 14, 8, red);
                Gfx.disc(g, cx - 3, cy - 9, 9, red);
                Gfx.disc(g, cx + 3, cy - 9, 9, red);
                g.fill(cx - 1, cy - 23, cx + 1, cy - 20, Gfx.alpha(0xFF000000, a));
                g.fill(cx - 8, cy - 17, cx - 6, cy - 12, Gfx.alpha(0xFFF58A78, a));
                g.fill(cx, cy - 31, cx + 1, cy - 23, Gfx.alpha(0xFF6B4A2B, a));
                Gfx.roundRect(g, cx + 1, cy - 31, 8, 4, 2, Gfx.alpha(0xFF5FB04A, a));
            }
            case "portholez" -> {
                int[] pane = {0xFFE8502A, 0xFF58B03A, 0xFF2A82E0, 0xFFF0C020};
                for (int i = 0; i < 4; i++)
                    Gfx.roundRect(g, cx - 17 + i % 2 * 18, cy - 34 + i / 2 * 17, 16, 15, 2, Gfx.alpha(pane[i], a));
            }
            default -> {
                Gfx.disc(g, cx, cy - 16, 14, Gfx.alpha(hue, a));
                Gfx.disc(g, cx, cy - 16, 9, Gfx.alpha(bg, a));
                Gfx.disc(g, cx, cy - 16, 4, Gfx.alpha(hue, a));
            }
        }
        g.drawString(font, title, cx - font.width(title) / 2, cy + 4, Gfx.alpha(ink, a), false);
        if (!line.isEmpty())
            g.drawString(font, line, cx - font.width(line) / 2, cy + 16, Gfx.alpha(ink, Math.round(a * 0.7f)), false);
        int barW = 60, barX = cx - barW / 2, barY = cy + 28;
        switch (name) {
            case "honeycrisp" -> {
                Gfx.roundRect(g, barX, barY - 4, barW, 3, 1, Gfx.alpha(0xFF555555, a));
                Gfx.roundRect(g, barX, barY - 4, Math.max(2, (int) (barW * t)), 3, 1, Gfx.alpha(0xFFFFFFFF, a));
            }
            case "portholez" -> {
                Gfx.roundOutline(g, barX, barY, barW, 6, 2, Gfx.alpha(0xFFB0B8D0, a));
                for (int i = 0; i < 3; i++) {
                    int bx = barX + 2 + (int) (((t * 2.2f + i * 0.09f) % 1f) * (barW - 12));
                    g.fill(bx, barY + 2, bx + 5, barY + 4, Gfx.alpha(0xFF3C7AE8, a));
                }
            }
            default -> {
                g.fill(barX, barY, barX + barW, barY + 1, Gfx.alpha(ink, Math.round(a * 0.2f)));
                g.fill(barX, barY, barX + Math.max(1, (int) (barW * t)), barY + 1, Gfx.alpha(name.equals("ked") ? 0xFFFFFFFF : hue, a));
            }
        }
    }

    /** The wallpaper: a sunken screen, dressed as the settings say. */
    private void drawWallpaper(GuiGraphics g) {
        int x = leftPos + 6, y = topPos + deskTop, w = imageWidth - 12, h = deskBottom - deskTop;
        look.inset(g, x, y, w, h);
        ComputerSettings.Wallpaper wallpaper = local.wallpaper() == ComputerSettings.Wallpaper.BLISS && !blissWallpaper() ? ComputerSettings.Wallpaper.GRID : local.wallpaper();
        switch (wallpaper) {
            case BLISS -> drawOwn(g, x + 1, y + 1, w - 2, h - 2);
            case GRID -> {
                int dot = fade(look.ink(), 0x22);
                for (int gx = x + 6, i = 0; gx < x + w - 3; gx += 12, i++)
                    for (int gy = y + 6, j = 0; gy < y + h - 3; gy += 12, j++)
                        g.fill(gx, gy, gx + 1, gy + 1, look.colour() ? fade(look.hue(i + j), 0x50) : dot);
            }
            case SCANS -> {
                int line = fade(look.ink(), 0x12);
                for (int yy = y + 2, i = 0; yy < y + h - 2; yy += 4, i++)
                    g.fill(x + 1, yy, x + w - 1, yy + 1, look.colour() ? fade(look.hue(i / 4), 0x1C) : line);
                g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 3, fade(look.ink(), 0x10), fade(look.ink(), 0x00));
            }
            case CIRCUIT -> drawCircuit(g, x, y, w, h);
            case HORIZON -> drawHorizon(g, x, y, w, h);
            case BLANK -> {
            }
        }
    }

    private boolean night() {
        return Gfx.dark(look.plate());
    }

    /** A theme's own wallpaper, in the light or dark of the skin in use. */
    private void drawOwn(GuiGraphics g, int x, int y, int w, int h) {
        switch (theme.id()) {
            case "honeycrisp" -> drawSweep(g, x, y, w, h);
            case "kobald" -> drawBlobs(g, x, y, w, h);
            case "ked" -> drawFacets(g, x, y, w, h);
            default -> drawBliss(g, x, y, w, h);
        }
    }

    /** A soft diagonal wash of blue into violet and pink with a few pale bands (a deep blue-violet by night). */
    private void drawSweep(GuiGraphics g, int x, int y, int w, int h) {
        boolean night = night();
        g.fillGradient(x, y, x + w, y + h, night ? 0xFF1B2A5E : 0xFF8FB8F5, night ? 0xFF4A2A70 : 0xFFD9A8E8);
        for (int i = 0; i < w; i++) {
            float t = i / (float) w;
            int c = night ? (t < 0.5f ? 0xFF3A6FE0 : 0xFFC04A9A) : (t < 0.5f ? 0xFF6C9BF2 : 0xFFF2A0C8);
            int band = (int) (h * (0.35f + 0.3f * Math.sin(t * 5.0)));
            g.fill(x + i, y + band, x + i + 1, y + band + h / 3, (c & 0x00FFFFFF) | (night ? 0x50000000 : 0x38000000));
        }
        g.fillGradient(x, y + h * 2 / 3, x + w, y + h, 0x00000000 | (night ? 0 : 0xFFFFFF), night ? 0x55000010 : 0x66FFFFFF);
    }

    /** Big soft blobs of blue, pink and violet on a pale (or deep navy) ground: the look of a GNOME background. */
    private void drawBlobs(GuiGraphics g, int x, int y, int w, int h) {
        boolean night = night();
        g.fillGradient(x, y, x + w, y + h, night ? 0xFF16233D : 0xFFD5E4F7, night ? 0xFF241B3C : 0xFFEBD9EE);
        int[][] blobs = {{22, 30, 34, night ? 0x2E5FB8 : 0x7FA9EC}, {70, 24, 30, night ? 0x7A3A8E : 0xF2A8D2}, {48, 80, 36, night ? 0x24508A : 0xA8C4F2}, {88, 74, 26, night ? 0x5A2E78 : 0xD9A2E8}};
        g.enableScissor(x, y, x + w, y + h);
        for (int[] b : blobs)
            for (int k = 4; k >= 1; k--)
                Gfx.disc(g, x + w * b[0] / 100, y + h * b[1] / 100, b[2] * k / 4, (b[3] & 0xFFFFFF) | (0x26 << 24));
        g.disableScissor();
    }

    /** Blue diagonal facets rising to the right, the Breeze look. */
    private void drawFacets(GuiGraphics g, int x, int y, int w, int h) {
        boolean night = night();
        g.fillGradient(x, y, x + w, y + h, night ? 0xFF0B2740 : 0xFF2A82C9, night ? 0xFF1B5E94 : 0xFF6CC4F0);
        int[] tint = {night ? 0xFF3DAEE9 : 0xFFFFFFFF, night ? 0xFF0B1A2C : 0xFF1F6FB0};
        for (int layer = 0; layer < 3; layer++) {
            int c = (tint[layer % 2] & 0xFFFFFF) | (0x22 + layer * 0x0C << 24);
            for (int i = 0; i < w; i++) {
                int top = y + h - (int) ((i + layer * 40) * 0.45f) % (h + 1) - h / 6 * layer;
                top = Math.max(y, Math.min(y + h, y + h - (int) (h * (0.18f + 0.22f * layer) + i * (0.25f - 0.05f * layer))));
                g.fill(x + i, top, x + i + 1, y + h, c);
            }
        }
    }

    /** A sky over two rolling green hills with a few clouds, drawn from fills. */
    private void drawBliss(GuiGraphics g, int x, int y, int w, int h) {
        boolean night = night();
        int horizon = y + h * 62 / 100;
        g.fillGradient(x, y, x + w, horizon + 6, night ? 0xFF0A1030 : 0xFF2F6FD6, night ? 0xFF3A4C8C : 0xFFBFE0FF);
        g.fill(x, horizon + 6, x + w, y + h, night ? 0xFF1C3412 : 0xFF3F7F24); // below the sky: the ground behind the hills, so no gap shows
        for (int[] cloud : new int[][] {{12, 14, 46}, {58, 26, 34}, {75, 10, 40}, {30, 34, 28}}) {
            int cx = x + w * cloud[0] / 100, cy = y + h * cloud[1] / 100 / 2 + 6, cw = cloud[2];
            if (night)
                continue;
            g.fill(cx, cy + 3, cx + cw, cy + 8, 0xB0FFFFFF);
            g.fill(cx + 6, cy, cx + cw - 8, cy + 6, 0xC8FFFFFF);
            g.fill(cx + cw / 3, cy - 3, cx + cw * 2 / 3, cy + 3, 0xD8FFFFFF);
        }
        for (int i = 0; i < w; i++) {
            double far = Math.sin(i / (double) w * Math.PI * 1.4 + 0.6) * h * 0.06;
            double near = Math.sin(i / (double) w * Math.PI * 1.1 + 2.4) * h * 0.09;
            int farTop = (int) (horizon - far), nearTop = (int) (horizon + h * 0.12 - near);
            g.fillGradient(x + i, farTop, x + i + 1, y + h, night ? 0xFF2A5018 : 0xFF4F9A2A, night ? 0xFF16300C : 0xFF2F6E1C);
            g.fillGradient(x + i, nearTop, x + i + 1, y + h, night ? 0xFF3E7424 : 0xFF78C13E, night ? 0xFF1E4A12 : 0xFF3C8B22);
        }
    }

    /** A plain running to the horizon: a rule, a faint glow above it, lines fanning out from the vanishing point and rows bunching toward it. */
    private void drawHorizon(GuiGraphics g, int x, int y, int w, int h) {
        int hy = y + h * 11 / 20, floor = y + h - 2;
        int rule = fade(look.ink(), 0x38), faint = fade(look.ink(), 0x1C);
        g.fillGradient(x + 1, hy - h / 6, x + w - 1, hy, fade(look.ink(), 0x00), fade(look.ink(), 0x14));
        g.fill(x + 1, hy, x + w - 1, hy + 1, rule);
        int cx = x + w / 2;
        if (look.colour())
            rule = fade(look.hue(1), 0x70);
        for (int k = 0; k <= 12; k++)
            GuiStyle.line(g, cx, hy + 1, x + 2 + (w - 5) * k / 12, floor, look.colour() ? fade(look.hue(k), 0x30) : faint);
        for (int t = 1; t <= 6; t++) {
            int ly = hy + (int) ((floor - hy) * (t / 6f) * (t / 6f));
            g.fill(x + 1, ly, x + w - 1, ly + 1, look.colour() ? fade(look.hue(t + 2), 0x30) : faint);
        }
    }

    /** Traces and pads on a 12 px grid, from a fixed seed so they never crawl. */
    private void drawCircuit(GuiGraphics g, int x, int y, int w, int h) {
        if (circuit == null) {
            Random random = new Random(0xFEEDL);
            circuit = new int[24 * 6];
            for (int i = 0; i < 24; i++) {
                int px = 1 + random.nextInt(w / 12 - 2), py = 1 + random.nextInt(h / 12 - 2);
                boolean horizontal = random.nextBoolean();
                int a = 2 + random.nextInt(5), b = 1 + random.nextInt(4);
                circuit[i * 6] = px * 12;
                circuit[i * 6 + 1] = py * 12;
                circuit[i * 6 + 2] = horizontal ? 1 : 0;
                circuit[i * 6 + 3] = a * 12 * (random.nextBoolean() ? 1 : -1);
                circuit[i * 6 + 4] = b * 12 * (random.nextBoolean() ? 1 : -1);
                circuit[i * 6 + 5] = random.nextInt(3);
            }
        }
        int wire = fade(look.ink(), 0x30), pad = fade(look.ink(), 0x55);
        for (int i = 0; i < 24; i++) {
            int px = x + circuit[i * 6], py = y + circuit[i * 6 + 1];
            boolean horizontal = circuit[i * 6 + 2] == 1;
            int a = circuit[i * 6 + 3], b = circuit[i * 6 + 4];
            int mx = horizontal ? px + a : px, my = horizontal ? py : py + a;
            int ex = horizontal ? mx : mx + b, ey = horizontal ? my + b : my;
            int tone = look.colour() ? fade(look.hue(i), 0x48) : wire, padTone = look.colour() ? fade(look.hue(i), 0x90) : pad;
            line(g, px, py, mx, my, x, y, w, h, tone);
            line(g, mx, my, ex, ey, x, y, w, h, tone);
            for (int[] p : new int[][] {{px, py}, {ex, ey}})
                if (p[0] > x + 2 && p[0] < x + w - 4 && p[1] > y + 2 && p[1] < y + h - 4)
                    g.fill(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, padTone);
        }
    }

    private static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int bx, int by, int bw, int bh, int colour) {
        int ax = Math.max(bx + 2, Math.min(x0, x1)), ay = Math.max(by + 2, Math.min(y0, y1));
        int cx = Math.min(bx + bw - 3, Math.max(x0, x1)), cy = Math.min(by + bh - 3, Math.max(y0, y1));
        if (ax < cx || ay < cy)
            g.fill(ax, ay, Math.max(cx, ax + 1), Math.max(cy, ay + 1), colour);
    }

    /** Where icon {@code i} sits: the drives A to D, then the internal disk, down the left (or right) of the desktop. */
    private int iconX() {
        return leftPos + menu.iconX();
    }

    private int iconY(int i) {
        return topPos + ComputerMenu.ICON_Y + (theme.barTop() ? deskTop - 6 : 0) + i * ComputerMenu.ICON_STEP;
    }

    /** The icon under the pointer, or -1; a window or menu over it takes it first. */
    private int iconAt(double mx, double my) {
        if (desktop.covers((int) mx, (int) my))
            return -1;
        for (int i = 0; i <= INTERNAL; i++)
            if (mx >= iconX() - 7 && mx < iconX() + 25 && my >= iconY(i) - 2 && my < iconY(i) + 28)
                return i;
        return -1;
    }

    /**
     * The drive icons: a socket with what is in the drive, a label under it, the open one lit like a picked desktop icon. They are
     * drawn into the background, under the windows, so a medium's item is skipped while something covers it.
     */
    private void drawIcons(GuiGraphics g, int mx, int my) {
        boolean driveOpen = desktop.window("drive").isOpen(), internalOpen = desktop.window("files").isOpen();
        int over = iconAt(mx, my);
        for (int i = 0; i <= INTERNAL; i++) {
            int x = iconX(), y = iconY(i);
            boolean lit = i == INTERNAL ? internalOpen : driveOpen && shown == i;
            look.row(g, x - 7, y - 2, 30, 29, lit, over == i);
            look.slot(g, x, y);
            boolean covered = desktop.overlaps(x - 1, y - 1, 18, 18);
            if (i == INTERNAL) {
                if (!covered)
                    Glyph.FILES.draw(g, x + 4, y + 4, hue(Glyph.FILES.ordinal(), look.accent()));
            } else if (!covered) {
                ItemStack medium = menu.volume(i);
                if (!medium.isEmpty()) {
                    g.renderItem(medium, x, y);
                    g.renderItemDecorations(font, medium, x, y);
                }
            }
            String label = i == INTERNAL ? "INT" : String.valueOf((char) ('A' + i)) + ":";
            if (!desktop.overlaps(x - 6, y + 18, 28, 10))
                if (local.wallpaper() == ComputerSettings.Wallpaper.BLISS && blissWallpaper())
                    g.drawString(font, label, x + 8 - font.width(label) / 2, y + 19, 0xFFFFFFFF, true); // white with a shadow, as on the real thing
                else
                    g.drawString(font, label, x + 8 - font.width(label) / 2, y + 19, lit ? look.accent() : look.dim(), false);
        }
    }

    private int widgetX() {
        return leftPos + (menu.iconX() == ComputerMenu.ICON_X_RIGHT ? 12 : W - 100);
    }

    /** The widgets on the wallpaper: a clock, a scope on the first linked sensor, and each drive's memory use. */
    private void drawWidgets(GuiGraphics g) {
        int x = widgetX(), y = topPos + deskTop + 6;
        if (local.clock()) {
            look.plaque(g, x, y, WIDGET_W, 34);
            long time = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getDayTime();
            String clock = clockText(time);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + WIDGET_W / 2f - font.width(clock), y + 5, 0);
            pose.scale(2f, 2f, 1f);
            g.drawString(font, clock, 0, 0, hue(2, look.ink()), false);
            pose.popPose();
            Component day = Component.translatable("gui.feedback.computer.day", time / 24000 + 1);
            g.drawString(font, day, x + (WIDGET_W - font.width(day)) / 2, y + 23, look.dim(), false);
            y += 40;
        }
        if (local.scope()) {
            drawScope(g, x, y);
            y += 52;
        }
        if (local.memory())
            drawMemory(g, x, y);
    }

    private void drawScope(GuiGraphics g, int x, int sy) {
        look.inset(g, x, sy, WIDGET_W, 46);
        Quantity q = firstQuantity();
        boolean signal = q != null;
        g.drawString(font, Component.translatable("gui.feedback.computer.scope"), x + 4, sy + 3, look.dim(), false);
        int px = x + 2, py = sy + 14, pw = WIDGET_W - 4, ph = 28;
        int grid = fade(look.ink(), 0x28);
        for (int i = 1; i < 4; i++)
            g.fill(px, py + ph * i / 4, px + pw, py + ph * i / 4 + 1, grid);
        for (int i = 1; i < 6; i++)
            g.fill(px + pw * i / 6, py, px + pw * i / 6 + 1, py + ph, grid);
        if (signal) {
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (float v : trace) {
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
            float span = Math.max(hi - lo, 1e-3f);
            int prev = -1;
            for (int i = 0; i < TRACE; i++) {
                float v = trace[(traceAt + i) % TRACE];
                int cy = py + ph - 2 - (int) ((v - lo) / span * (ph - 4));
                int cx = px + i * pw / TRACE;
                if (prev >= 0)
                    GuiStyle.line(g, cx - 1, prev, cx, cy, hue(3, look.accent()));
                prev = cy;
            }
            float now = trace[(traceAt + TRACE - 1) % TRACE];
            String text = font.plainSubstrByWidth(q == Quantity.STATE ? (now > 0.5f ? "on" : "off") : Readout.figure(q, now), WIDGET_W - 50);
            g.drawString(font, text, x + WIDGET_W - 4 - font.width(text), sy + 3, look.accent(), false);
        } else {
            Component none = Component.translatable("gui.feedback.computer.no_signal");
            g.drawString(font, none, px + (pw - font.width(none)) / 2, py + ph / 2 - 4, look.dim(), false);
        }
    }

    private void drawMemory(GuiGraphics g, int x, int my) {
        look.plaque(g, x, my, WIDGET_W, 46);
        g.drawString(font, Component.translatable("gui.feedback.computer.memory"), x + 4, my + 3, look.dim(), false);
        int limit = io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX;
        for (int i = 0; i < BAYS; i++) {
            int row = my + 13 + i * 8;
            g.drawString(font, String.valueOf((char) ('A' + i)), x + 4, row, hue(i + 1, look.ink()), false);
            String text = menu.volume(i).getOrDefault(FDataComponents.PROGRAM.get(), "");
            look.bar(g, x + 16, row + 1, WIDGET_W - 22, 5, Math.min(1f, text.length() / (float) limit), -1f);
        }
    }

    static String clockText(long dayTime) {
        long hours = (dayTime / 1000 + 6) % 24, minutes = dayTime % 1000 * 60 / 1000;
        return String.format("%02d:%02d", hours, minutes);
    }

    private Quantity firstQuantity() {
        var computer = menu.getComputer();
        return computer == null || computer.attached().isEmpty() ? null : computer.attached().get(0).quantity();
    }

    /** The panel's tray: a lamp per bay, the power lamp, the clock. */
    private void drawTray(GuiGraphics g, int x, int y, int w, int h) {
        int right = x + w;
        String clock = clockText(Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getDayTime());
        g.drawString(font, clock, right - font.width(clock), y + 6, look.ink(), false);
        int lamp = right - font.width(clock) - 12;
        ComputerBlockEntity computer = menu.getComputer();
        boolean powered = computer != null && computer.poweredSeen();
        g.fill(lamp, y + 7, lamp + 6, y + 13, powered ? look.accent() : fade(look.warn(), 0xB0));
        lamp -= 8;
        for (int i = BAYS - 1; i >= 0; i--) {
            lamp -= 8;
            boolean in = !menu.volume(i).isEmpty();
            int colour = in ? look.ink() : fade(look.dim(), 0x70);
            g.fill(lamp, y + 7, lamp + 6, y + 13, colour);
        }
    }

    // --- input ----------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!settled())
            return true;
        if (desktop.mouseClicked(mx, my, button))
            return true;
        int icon = iconAt(mx, my);
        if (button == 0 && icon >= 0) {
            if (icon == INTERNAL)
                desktop.open("files");
            else if (!menu.volume(icon).isEmpty() && !ComputerApps.isApp(menu.volume(icon))
                    && desktop.window("files") instanceof FileBrowser files) {
                desktop.open("files");
                files.browse("/mnt/" + (char) ('a' + icon));
            } else {
                showDrive(icon);
                desktop.open("drive");
            }
            return true;
        }
        if (button == 1 && rightClick((int) mx, (int) my))
            return true;
        return super.mouseClicked(mx, my, button);
    }

    /** A right-click on the wallpaper or a drive icon, which no window has taken: opens that thing's menu. Returns whether it did. */
    private boolean rightClick(int mx, int my) {
        int icon = iconAt(mx, my);
        if (icon == INTERNAL) {
            desktop.openMenu(mx, my, java.util.List.of(new ContextMenu.Item(Component.translatable("gui.feedback.computer.open"), () -> desktop.open("files"))));
            return true;
        }
        if (icon >= 0) {
            var items = DriveMenu.of(this, desktop, icon);
            if (items.isEmpty())
                return false;
            showDrive(icon);
            desktop.openMenu(mx, my, items);
            return true;
        }
        boolean onWallpaper = mx >= leftPos + 6 && mx < leftPos + imageWidth - 6 && my >= topPos + deskTop && my < topPos + deskBottom;
        if (!onWallpaper)
            return false;
        ComputerSettings.Wallpaper[] papers = ComputerSettings.Wallpaper.values();
        desktop.openMenu(mx, my, java.util.List.of(
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.files"), () -> desktop.open("files")),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.settings"), () -> desktop.open("settings")),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.menu.wallpaper"),
                        () -> change(local.with(papers[(local.wallpaper().ordinal() + 1) % papers.length]))),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.menu.show_desktop"), desktop::minimiseAll)));
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!settled())
            return true;
        return desktop.mouseDragged(mx, my, button, dx, dy) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return desktop.mouseReleased(mx, my, button) || super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return settled() && desktop.mouseScrolled(mx, my, sy) || super.mouseScrolled(mx, my, sx, sy);
    }

    /** The server's word of a file for the Terminal's editor ({@code ComputerEditPayload.Open}). */
    public static void editOpened(String path, String text, boolean writable) {
        TerminalWindow.editOpened(path, text, writable);
    }

    /** The server's answer to a write from the Terminal's editor ({@code ComputerEditPayload.Saved}). */
    public static void editSaved(String failure) {
        TerminalWindow.editSaved(failure);
    }

    /** A Tab answer for the Terminal ({@code ComputerStashPayload.Completed}). */
    public static void dirListed(String path, java.util.List<String> rows) {
        FilesWindow.listed(path, rows);
        FilesPanes.listed(path, rows);
    }

    public static void stashCompleted(String line, java.util.List<String> options) {
        TerminalWindow.completed(line, options);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return closing() || desktop.keyPressed(key, scan, modifiers) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    protected boolean typing() {
        return desktop.typing();
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return closing() || desktop.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    /** The desktop has no inventory label; its name is the launcher's. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    /** The desktop has its own notices: a server's word about the Computer is a toast in the work area. */
    @Override
    protected void say(Component text) {
        toast(text);
    }
}
