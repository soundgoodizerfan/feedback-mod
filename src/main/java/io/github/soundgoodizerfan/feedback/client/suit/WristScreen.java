// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.Skins;
import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.net.WristPayload;
import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;
import io.github.soundgoodizerfan.feedback.suit.Wrist;
import io.github.soundgoodizerfan.feedback.suit.WristBlobs;
import io.github.soundgoodizerfan.feedback.suit.WristState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The exo bracer's wrist display: charge and who pays, a switch for each seated module and each disk, Deadman's two settings, and a small
 * box with the running program's log or the pages received. It asks for the live view only while open. The gauge the bracer is built
 * with is this screen, so it always reads in figures.
 */
final class WristScreen extends Screen {

    private static final String[] MODULE_SOCKETS = {"upgrade", "upgrade_2"};
    private static final int W = 176, IN = W - 16, ROW = 16, LINES = 5, LINE_H = 9, BOX_H = LINES * LINE_H + 4;
    /** Where the module rows start, under the title, the charge bar and its three lines. */
    private static final int TOP = 64;

    /** The display's look, the worn bracer's when the screen opens. */
    private final GuiSkin skin;
    private final Opening opening;
    /** The worn bracer, re-read each tick. */
    private ItemStack bracer = ItemStack.EMPTY;
    /** What the widgets were built from: when it changes they are built again. */
    private String built = "";
    private final Component[] modules = new Component[WristState.MODULES];
    private final String[] blobs = new String[WristState.DISKS];
    private int bays;
    /** The switches built, by their bit, to keep their labels saying when one is off. */
    private final List<Switch> switches = new ArrayList<>();
    private boolean pager;
    /** Panel height and the top of the program line, both from what is seated. */
    private int h, programY;
    /** The box's tab: 0 the log, 1 the pages. */
    private int tab;
    /** Lines scrolled up from the newest. */
    private int scroll;
    private List<FormattedCharSequence> box = List.of();
    private Object boxOf;
    private int boxTab = -1;

    private record Switch(int bit, Component name, Button button) {
    }

    WristScreen() {
        super(Component.translatable("screen.feedback.wrist"));
        var player = Minecraft.getInstance().player;
        skin = skinOf(player == null ? ItemStack.EMPTY : Wrist.worn(player));
        opening = new Opening(skin);
    }

    /** A Pip-Boy reads as a phosphor terminal, any other bracer as the suit does. */
    static GuiSkin skinOf(ItemStack bracer) {
        return Feedback.id("pip_boy").equals(Skins.of(bracer)) ? GuiSkin.TERMINAL : GuiSkin.SUIT;
    }

    private int px() {
        return (width - W) / 2;
    }

    private int py() {
        return (height - h) / 2;
    }

    @Override
    protected void init() {
        opening.start();
        read();
        if (built.isEmpty() && pager && WristClient.pageAge() < 60_000) // first build only: open on a page just arrived
            tab = 1;
        built = signature();
        switches.clear();
        int seated = 0;
        for (Component m : modules)
            if (m != null)
                seated++;
        int moduleH = seated == 0 ? 12 : seated * ROW;
        int diskH = bays * ROW;
        for (int i = 0; i < bays; i++)
            if ("deadman".equals(blobs[i]))
                diskH += ROW;
        programY = TOP + moduleH + diskH + 4;
        h = programY + 10 + 14 + BOX_H + 8;
        int x = px() + 8, y = py() + TOP;
        for (int i = 0; i < modules.length; i++)
            if (modules[i] != null) {
                add(x, y, WristState.module(i), modules[i]);
                y += ROW;
            }
        if (seated == 0)
            y += 12;
        for (int i = 0; i < bays; i++) {
            if (WristBlobs.runs(blobs[i]))
                add(x, y, WristState.disk(i), Component.translatable("gui.feedback.computer." + blobs[i]));
            y += ROW;
            if ("deadman".equals(blobs[i])) {
                int half = IN / 2 - 1;
                addRenderableWidget(GuiStyle.stepper(skin, x, y + 1, half, 14, "<", ">",
                        () -> Component.translatable("screen.feedback.wrist.line", WristState.of(bracer).line()).getString(),
                        d -> send(WristPayload.LINE, WristState.of(bracer).line() + d * WristState.LINE_STEP), true, null));
                addRenderableWidget(GuiStyle.stepper(skin, x + half + 2, y + 1, half, 14, "<", ">",
                        () -> Component.translatable("screen.feedback.wrist.key", WristState.of(bracer).key() + 1).getString(),
                        d -> send(WristPayload.KEY, Math.floorMod(WristState.of(bracer).key() + d, WristState.KEYS)), true, null));
                y += ROW;
            }
        }
        if (!pager)
            tab = 0;
        else
            addRenderableWidget(GuiStyle.tabs(skin, x, py() + programY + 11, IN, 13,
                    List.of(Component.translatable("screen.feedback.wrist.log"), Component.translatable("screen.feedback.wrist.pages")),
                    () -> tab, t -> {
                        tab = t;
                        scroll = 0;
                    }));
        boxTab = -1;
        send(WristPayload.WATCH, 1);
    }

    /** A switch, its label saying when it is off. */
    private void add(int x, int y, int bit, Component name) {
        switches.add(new Switch(bit, name, addRenderableWidget(GuiStyle.toggle(skin, label(bit, name), () -> WristState.of(bracer).on(bit),
                b -> send(WristPayload.SWITCH, bit), x, y, IN))));
    }

    private Component label(int bit, Component name) {
        return WristState.of(bracer).on(bit) ? name : Component.translatable("screen.feedback.wrist.off", name);
    }

    /** A module by what it is (Optic, Winch): every module's item name is only its material's, and too long for a switch. */
    private static Component moduleName(ItemStack module) {
        ModularFigures f = ModularStacks.figures(module);
        String key = f == null ? "" : SuitModules.key(Math.round(f.get(ModularFigures.Fig.SUIT_ATT_1)));
        return key.isEmpty() ? module.getHoverName() : Component.translatable("gui.feedback.blueprint_table.suit." + key + ".label");
    }

    private static void send(byte action, int arg) {
        PacketDistributor.sendToServer(new WristPayload(action, arg));
    }

    /** Reads what is seated off the worn stack. */
    private void read() {
        var player = Minecraft.getInstance().player;
        bracer = player == null ? ItemStack.EMPTY : Wrist.worn(player);
        if (bracer.isEmpty())
            return;
        GearBuild design = ModularStacks.build(bracer);
        pager = false;
        bays = 0;
        if (design == null)
            return;
        for (int i = 0; i < modules.length; i++) {
            GearBuild.Fill fill = design.fill(MODULE_SOCKETS[i]);
            modules[i] = fill == null || fill.held().isEmpty() ? null : moduleName(fill.held());
        }
        GearBuild.Fill body = design.fill("exo_bracer_body");
        GearBake.View view = body == null ? null : GearBake.View.of(body, GearData.get());
        bays = view == null ? 0 : Mth.clamp(Math.round(view.param("bays", 1f)), 0, WristState.DISKS);
        for (int i = 0; i < blobs.length; i++) {
            blobs[i] = i < bays ? WristClient.blob(design, i) : null;
            pager |= "pager".equals(blobs[i]);
        }
    }

    private String signature() {
        StringBuilder b = new StringBuilder().append(bays);
        for (Component m : modules)
            b.append('|').append(m == null ? "" : m.getString());
        for (String blob : blobs)
            b.append('|').append(blob);
        return b.toString();
    }

    @Override
    public void tick() {
        read();
        if (bracer.isEmpty()) {
            opening.close();
            return;
        }
        if (!signature().equals(built))
            rebuildWidgets();
        else
            for (Switch s : switches)
                s.button.setMessage(label(s.bit, s.name));
    }

    @Override
    public void removed() {
        if (minecraft.getConnection() != null) // also removed by leaving the server
            send(WristPayload.WATCH, 0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClose() {
        opening.close();
    }

    // --- drawing ------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        opening.render(g, width, height, px(), py(), W, h, () -> body(g, mx, my, partial));
    }

    private void body(GuiGraphics g, int mx, int my, float partial) {
        int x = px() + 8, y = py();
        skin.panel(g, px(), y, W, h);
        g.drawString(font, title, x, y + 8, skin.ink() | 0xFF000000, false);
        charge(g, x, y);
        boolean anyModule = false;
        for (Component m : modules)
            anyModule |= m != null;
        int row = y + TOP;
        if (!anyModule) {
            g.drawString(font, Component.translatable("screen.feedback.wrist.no_modules"), x, row + 2, skin.dim() | 0xFF000000, false);
            row += 12;
        } else
            for (Component m : modules)
                if (m != null)
                    row += ROW;
        for (int i = 0; i < bays; i++) {
            if (!WristBlobs.runs(blobs[i]))
                g.drawString(font, blobs[i] == null ? Component.translatable("screen.feedback.wrist.bay_empty", i + 1)
                        : Component.translatable("screen.feedback.wrist.computer_only", i + 1), x + 16, row + 4, skin.dim() | 0xFF000000, false);
            row += "deadman".equals(blobs[i]) ? 2 * ROW : ROW;
        }
        program(g, x, y + programY);
        super.render(g, mx, my, partial);
    }

    private void charge(GuiGraphics g, int x, int y) {
        WristSyncPayload view = WristClient.view();
        CompoundTag battery = BatteryStack.state(ExoSuit.battery(bracer));
        float share = minecraft.player == null ? 0f : Wrist.chargeShare(minecraft.player);
        // the bracer's screen is its gauge, so it always reads in figures
        Gauge.of(() -> share).lead(() -> share < 0.25f ? skin.warn() : skin.accent()).render(g, skin, x + 1, y + 21, IN - 2, 5);
        Component charge = battery == null ? Component.translatable("screen.feedback.wrist.no_battery")
                : Component.literal(Math.round(100f * share) + "%");
        line(g, x, y + 30, "screen.feedback.wrist.charge", charge, skin.ink());
        line(g, x, y + 40, "screen.feedback.wrist.paid_by",
                Component.translatable("screen.feedback.wrist.pays." + (!view.powered() ? "none" : view.suit() ? "suit" : "own")),
                view.powered() ? skin.ink() : skin.warn());
        float draw = view.draw();
        Component drawn = draw <= 0.001f ? Component.translatable("screen.feedback.wrist.draw.none")
                : Component.literal(Math.round(draw * 10f) / 10f + " A");
        line(g, x, y + 50, "screen.feedback.wrist.draw", drawn, skin.ink());
    }

    private void line(GuiGraphics g, int x, int y, String key, Component value, int colour) {
        g.drawString(font, Component.translatable(key), x, y, skin.dim() | 0xFF000000, false);
        g.drawString(font, value, x + IN - font.width(value), y, colour | 0xFF000000, false);
    }

    private void program(GuiGraphics g, int x, int y) {
        WristSyncPayload view = WristClient.view();
        g.drawString(font, Component.translatable("screen.feedback.wrist.program." + Mth.clamp(view.program(), 0, 3)), x, y,
                (view.program() == WristSyncPayload.FAILED ? skin.warn() : skin.ink()) | 0xFF000000, false);
        if (!pager)
            g.drawString(font, Component.translatable("screen.feedback.wrist.log"), x, y + 14, skin.dim() | 0xFF000000, false);
        int top = y + 25;
        skin.inset(g, x, top, IN, BOX_H);
        wrap();
        if (box.isEmpty()) {
            String key = tab == 1 ? "no_pages" : view.program() == WristSyncPayload.NONE ? "no_program" : "no_log";
            int ty = top + 3;
            for (FormattedCharSequence s : font.split(Component.translatable("screen.feedback.wrist." + key), IN - 8)) {
                g.drawString(font, s, x + 3, ty, skin.dim() | 0xFF000000, false);
                ty += LINE_H;
            }
            return;
        }
        int first = Math.max(0, box.size() - LINES - scroll);
        for (int i = 0; i < LINES && first + i < box.size(); i++)
            g.drawString(font, box.get(first + i), x + 3, top + 3 + i * LINE_H, skin.ink() | 0xFF000000, false);
        skin.scrollbar(g, x + IN - 3, top + 1, BOX_H - 2, box.size(), LINES, first);
    }

    /** Wraps the box's lines again when the tab or what it shows has changed. */
    private void wrap() {
        Object of = tab == 1 ? (Object) WristClient.received() : WristClient.view().log();
        if (tab == boxTab && of.equals(boxOf))
            return;
        boxTab = tab;
        boxOf = of;
        List<FormattedCharSequence> out = new ArrayList<>();
        if (tab == 1)
            for (String s : WristClient.pages())
                out.addAll(font.split(Component.literal(s), IN - 8));
        else
            for (Component c : WristClient.view().log())
                out.addAll(font.split(c, IN - 8));
        box = out;
        scroll = Mth.clamp(scroll, 0, Math.max(0, out.size() - LINES));
    }

    // --- input ------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return !opening.settled() || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int x = px() + 8, top = py() + programY + 25;
        if (opening.settled() && mx >= x && mx < x + IN && my >= top && my < top + BOX_H) {
            scroll = Mth.clamp(scroll + (sy > 0 ? 1 : -1), 0, Math.max(0, box.size() - LINES));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((SuitKeys.SCREEN.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) && !opening.closing()) {
            opening.close();
            return true;
        }
        return opening.closing() || super.keyPressed(key, scan, mods);
    }
}
