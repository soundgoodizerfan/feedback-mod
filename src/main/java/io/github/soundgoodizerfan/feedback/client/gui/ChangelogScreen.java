// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gui;

import io.github.soundgoodizerfan.feedback.Feedback;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The changelog: the repo's hand-written {@code CHANGELOG.md}, bundled by the build as {@code assets/feedback/changelog.md}, in a scrolling skinned panel.
 * Headings ({@code #}) draw in the skin's accent, a leading {@code -} as a bullet; the text is otherwise as written. Over the title screen.
 */
public class ChangelogScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final int W = 320, MARGIN = 18, BUTTON_W = 80, BUTTON_H = 20;
    private static final ResourceLocation FILE = Feedback.id("changelog.md");

    private final Screen parent;
    private final Opening opening = new Opening(SKIN);
    private record Line(FormattedCharSequence text, boolean heading) {}
    private final List<Line> lines = new ArrayList<>();
    private int px, py, ph, listTop, listBottom, contentH;
    private float scroll;

    public ChangelogScreen(Screen parent) {
        super(Component.translatable("gui.feedback.changelog.title"));
        this.parent = parent;
    }

    private static List<String> read() {
        try (var in = Minecraft.getInstance().getResourceManager().open(FILE)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException e) {
            Feedback.LOGGER.warn("feedback/changelog: could not read {}", FILE, e);
            return List.of();
        }
    }

    @Override
    protected void init() {
        opening.start();
        lines.clear();
        int inner = W - 2 * MARGIN - 6;
        List<String> raw = read();
        if (raw.isEmpty())
            raw = List.of(Component.translatable("gui.feedback.changelog.missing").getString());
        for (String s : raw) {
            boolean heading = s.startsWith("#");
            String t = heading ? s.replaceFirst("^#+\\s*", "") : s.startsWith("- ") ? "• " + s.substring(2) : s;
            for (FormattedCharSequence l : font.split(Component.literal(t), inner))
                lines.add(new Line(l, heading));
            if (t.isEmpty())
                lines.add(new Line(FormattedCharSequence.EMPTY, false));
        }
        contentH = lines.size() * 10;
        ph = Math.max(120, height - 24);
        px = (width - W) / 2;
        py = (height - ph) / 2;
        listTop = py + 28;
        listBottom = py + ph - BUTTON_H - 18;
        scroll = Mth.clamp(scroll, 0, Math.max(0, contentH - (listBottom - listTop)));
        addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable("gui.done"), b -> onClose(),
                px + (W - BUTTON_W) / 2, py + ph - BUTTON_H - 10, BUTTON_W, BUTTON_H, null));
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
            g.enableScissor(px + MARGIN - 2, listTop, px + W - MARGIN + 2, listBottom);
            int y = listTop - (int) scroll;
            for (Line l : lines) {
                if (y + 10 >= listTop && y <= listBottom)
                    g.drawString(font, l.text(), px + MARGIN, y, l.heading() ? SKIN.accent() : SKIN.ink(), false);
                y += 10;
            }
            g.disableScissor();
            SKIN.scrollbar(g, px + W - 7, listTop, listBottom - listTop, contentH, listBottom - listTop, (int) scroll);
            super.render(g, mx, my, partial);
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}

    @Override
    public void onClose() {
        opening.close();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (!opening.settled())
            return true;
        int max = Math.max(0, contentH - (listBottom - listTop));
        if (max > 0) {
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
