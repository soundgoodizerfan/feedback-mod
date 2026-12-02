// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gui;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.PreferredConfigs;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLPaths;

/**
 * The first-launch popup: lists what the installed mods have as preferred settings ({@link PreferredConfigs}), each with a check box (on),
 * and Apply or Skip. Either answer sets {@code firstLaunch} false. Apply writes the ticked entries, then the screen turns into a note of
 * what changed and that the game must restart. Over the title screen, which it returns to.
 */
public class PreferredConfigScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final int W = 300, MARGIN = 18, ROW_GAP = 6, INDENT = 15, BUTTON_W = 80, BUTTON_H = 20;

    private final Screen parent;
    private final List<PreferredConfigs.Entry> entries;
    private final boolean[] on;
    private final Opening opening = new Opening(SKIN);
    private final List<Button> boxes = new ArrayList<>();
    /** Set by Apply: the lines of the result page. Null while the list is up. */
    private List<Component> results;
    private boolean answered;

    private List<FormattedCharSequence> intro = List.of();
    private final List<List<FormattedCharSequence>> descs = new ArrayList<>();
    private int px, py, ph, listTop, listBottom, contentH;
    private float scroll;

    public PreferredConfigScreen(Screen parent, List<PreferredConfigs.Entry> entries) {
        super(Component.translatable("gui.feedback.preferred.title"));
        this.parent = parent;
        this.entries = entries;
        this.on = new boolean[entries.size()];
        java.util.Arrays.fill(on, true);
    }

    private boolean anyAction() {
        for (int i = 0; i < on.length; i++)
            if (on[i] && entries.get(i).actionable())
                return true;
        return false;
    }

    @Override
    protected void init() {
        opening.start();
        boxes.clear();
        descs.clear();
        int inner = W - 2 * MARGIN;
        intro = font.split(Component.translatable(results == null ? "gui.feedback.preferred.intro" : "gui.feedback.preferred.restart"), inner);
        contentH = 0;
        if (results == null) {
            for (PreferredConfigs.Entry e : entries) {
                List<FormattedCharSequence> d = font.split(Component.translatable(e.descKey()), inner - INDENT);
                descs.add(d);
                contentH += 14 + d.size() * 9 + ROW_GAP;
            }
        } else {
            for (Component c : results) {
                List<FormattedCharSequence> d = font.split(c, inner);
                descs.add(d);
                contentH += d.size() * 9 + 3;
            }
        }
        int chrome = 28 + intro.size() * 9 + 8 + 8 + BUTTON_H + 10;
        ph = Mth.clamp(chrome + contentH, 80, Math.max(80, height - 16));
        px = (width - W) / 2;
        py = (height - ph) / 2;
        listTop = py + 28 + intro.size() * 9 + 8;
        listBottom = py + ph - BUTTON_H - 18;
        scroll = Mth.clamp(scroll, 0, Math.max(0, contentH - (listBottom - listTop)));

        int by = py + ph - BUTTON_H - 10;
        if (results == null) {
            addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable("gui.feedback.preferred.apply"), b -> apply(),
                    px + W / 2 - BUTTON_W - 4, by, BUTTON_W, BUTTON_H, null)).active = anyAction();
            addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.feedback.preferred.skip"), b -> onClose(),
                    px + W / 2 + 4, by, BUTTON_W, BUTTON_H));
            for (int i = 0; i < entries.size(); i++) {
                PreferredConfigs.Entry e = entries.get(i);
                if (!e.actionable())
                    continue;
                final int k = i;
                Button box = GuiStyle.checkbox(SKIN, Component.translatable(e.titleKey()), () -> on[k], b -> {
                    on[k] = !on[k];
                    rebuildWidgets();
                }, px + MARGIN, listTop, inner);
                boxes.add(box);
                addWidget(box);
            }
        } else {
            addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable("gui.feedback.preferred.done"), b -> onClose(),
                    px + (W - BUTTON_W) / 2, by, BUTTON_W, BUTTON_H, null));
        }
    }

    private void apply() {
        if (answered)
            return;
        answered = true;
        results = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            PreferredConfigs.Entry e = entries.get(i);
            if (!on[i] || !e.actionable())
                continue;
            PreferredConfigs.Result r = PreferredConfigs.apply(e, FMLPaths.GAMEDIR.get());
            Component name = Component.translatable(e.titleKey());
            results.add(Component.translatable(r.ok() ? "gui.feedback.preferred.ok" : "gui.feedback.preferred.failed", name));
        }
        ClientSettings.firstLaunchAnswered();
        scroll = 0;
        rebuildWidgets();
    }

    @Override
    public void onClose() {
        if (!answered) {
            answered = true;
            ClientSettings.firstLaunchAnswered();
        }
        opening.close();
    }

    /** Places each check box at its row, hiding any that is not wholly inside the list. */
    private void place() {
        int y = listTop - (int) scroll, bi = 0;
        for (int i = 0; i < entries.size() && results == null; i++) {
            if (entries.get(i).actionable()) {
                Button b = boxes.get(bi++);
                b.setY(y);
                b.visible = y >= listTop && y + 12 <= listBottom;
            }
            y += 14 + descs.get(i).size() * 9 + ROW_GAP;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            Minecraft.getInstance().setScreen(parent);
            return;
        }
        opening.render(g, width, height, px, py, W, ph, () -> {
            SKIN.panel(g, px, py, W, ph);
            g.drawString(font, title, px + MARGIN + 6, py + 14, SKIN.ink(), false);
            int y = py + 26;
            for (FormattedCharSequence l : intro) {
                g.drawString(font, l, px + MARGIN, y, SKIN.dim(), false);
                y += 9;
            }
            place();
            g.enableScissor(px + MARGIN - 2, listTop, px + W - MARGIN + 2, listBottom);
            int ry = listTop - (int) scroll;
            for (int i = 0; i < descs.size(); i++) {
                List<FormattedCharSequence> d = descs.get(i);
                if (results == null) {
                    PreferredConfigs.Entry e = entries.get(i);
                    if (!e.actionable())
                        g.drawString(font, Component.translatable("gui.feedback.preferred.suggested", Component.translatable(e.titleKey())),
                                px + MARGIN, ry + 2, SKIN.accent(), false);
                    int dy = ry + 14;
                    for (FormattedCharSequence l : d) {
                        g.drawString(font, l, px + MARGIN + INDENT, dy, on[i] || !e.actionable() ? SKIN.ink() : SKIN.dim(), false);
                        dy += 9;
                    }
                    ry += 14 + d.size() * 9 + ROW_GAP;
                } else {
                    for (FormattedCharSequence l : d) {
                        g.drawString(font, l, px + MARGIN, ry, SKIN.ink(), false);
                        ry += 9;
                    }
                    ry += 3;
                }
            }
            for (Button b : boxes)
                b.render(g, mx, my, partial);
            g.disableScissor();
            SKIN.scrollbar(g, px + W - 7, listTop, listBottom - listTop, contentH, listBottom - listTop, (int) scroll);
            super.render(g, mx, my, partial);
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (!opening.settled())
            return true;
        int max = Math.max(0, contentH - (listBottom - listTop));
        if (max > 0 && mx >= px && mx <= px + W && my >= listTop && my <= listBottom) {
            scroll = Mth.clamp(scroll - (float) sy * 14, 0, max);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        return !opening.settled() || super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean keyPressed(int k, int s, int m) {
        return opening.closing() || super.keyPressed(k, s, m);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
