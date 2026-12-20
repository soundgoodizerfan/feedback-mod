// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.RingRuns;
import io.github.soundgoodizerfan.feedback.combat.hit.Stance;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.net.StancePayload;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The stance wheel, opened by holding {@link OffhandStrikeClient#STANCE}: the inner ring picks the grip, the outer ring
 * how a blow is delivered ({@link Stance}). A click picks and leaves the wheel open, so both rings can be set; letting
 * the key go picks what the pointer is over and closes.
 */
final class StanceWheelScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.VANILLA;
    private static final RingRuns GRIP = new RingRuns(Stance.Grip.values().length, 28, 66);

    /** The outer ring: Auto then the styles the held weapon offers. shortcut: rebuilt as it is read; the wheel's redesign replaces it. */
    private List<String> styles = List.of("");
    private RingRuns style = new RingRuns(1, 70, 108);

    StanceWheelScreen() {
        super(Component.translatable("key.feedback.stance_wheel"));
    }

    private void refresh() {
        List<String> now = new ArrayList<>(List.of(""));
        var offered = Strike.offered(minecraft.player.getMainHandItem());
        // One style (or none) is no choice: Auto answers, so no second ring.
        if (offered.size() > 1)
            offered.forEach(o -> now.add(o.style().id()));
        if (!now.equals(styles)) {
            styles = now;
            style = new RingRuns(now.size(), 70, 108);
        }
    }

    /** The ring the pointer is in, or null inside the middle. */
    private RingRuns ring(double mx, double my) {
        refresh();
        double dx = mx - width / 2.0, dy = my - height / 2.0, r = Math.sqrt(dx * dx + dy * dy);
        return r < GRIP.in ? null : r < style.in ? GRIP : styles.size() < 2 ? null : style;
    }

    private void pick(double mx, double my) {
        RingRuns ring = ring(mx, my);
        if (ring == null)
            return;
        int i = ring.nearest(Math.atan2(my - height / 2.0, mx - width / 2.0));
        Stance now = Stances.of(minecraft.player);
        Stance next = ring == GRIP ? new Stance(Stance.Grip.values()[i], now.style()) : new Stance(now.grip(), styles.get(i));
        if (next.equals(now))
            return;
        // Set at once on this side too: the server's echo is a round trip away.
        Stances.heard(minecraft.player.getUUID(), next);
        PacketDistributor.sendToServer(new StancePayload(next.grip().ordinal(), next.style()));
        GuiSkin.play(SKIN.click(), 1.3f, 0.6f);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        // The world stays in view: no blur, no dimming.
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Stance stance = Stances.of(minecraft.player);
        RingRuns over = ring(mx, my);
        int at = over == null ? -1 : over.nearest(Math.atan2(my - height / 2.0, mx - width / 2.0));
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        draw(g, GRIP, Stance.Grip.values(), stance.grip(), over == GRIP ? at : -1);
        if (styles.size() > 1)
            draw(g, style, styles.toArray(), styles.contains(stance.style()) ? stance.style() : "", over == style ? at : -1);
        g.pose().popPose();
    }

    private void draw(GuiGraphics g, RingRuns ring, Object[] choices, Object chosen, int hover) {
        int accent = SKIN.accent() | 0xFF000000, ink = SKIN.ink() | 0xFF000000, dim = SKIN.dim() | 0xFF000000;
        for (int i = 0; i < ring.n; i++) {
            boolean on = choices[i].equals(chosen), hov = i == hover;
            int face = on ? 0xC0 << 24 | GuiSkin.lerp(0xFF141414, accent, 0.4f) & 0xFFFFFF : hov ? 0xC0384048 : 0xB0181C20;
            int rim = on ? accent : hov ? ink : 0x80 << 24 | dim & 0xFFFFFF;
            ring.draw(g, i, face, rim);
            int r = (ring.in + ring.out) / 2;
            int x = (int) Math.round(Math.cos(ring.angle(i)) * r), y = (int) Math.round(Math.sin(ring.angle(i)) * r);
            // shortcut: the style ring borrows the old swing and stab icons until each style has its own (per-style wheel icons are in the art backlog)
            String icon = choices[i] instanceof Stance.Grip grip ? "grip_" + grip.name().toLowerCase(java.util.Locale.ROOT) : styleIcon((String) choices[i]);
            g.blit(Feedback.id("textures/gui/stance/" + icon + ".png"), x - 8, y - 14, 0, 0, 16, 16, 16, 16);
            var lines = font.split(Component.translatable(choices[i] instanceof Stance.Grip grip ? Stance.key(grip) : Stance.styleKey((String) choices[i])), 44);
            for (int l = 0; l < Math.min(2, lines.size()); l++)
                g.drawCenteredString(font, lines.get(l), x, y + 3 + l * 9, on ? accent : ink);
        }
    }

    private String styleIcon(String id) {
        boolean line = Strike.offered(minecraft.player.getMainHandItem()).stream()
                .anyMatch(o -> o.style().id().equals(id) && o.style().delivery() == StrikeStyle.Delivery.LINE);
        return id.isEmpty() ? "swing_auto" : line ? "swing_stab" : "swing_swing";
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pick(mx, my);
        return true;
    }

    private void release() {
        var mouse = minecraft.mouseHandler;
        pick(mouse.xpos() * width / minecraft.getWindow().getScreenWidth(), mouse.ypos() * height / minecraft.getWindow().getScreenHeight());
        onClose();
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (OffhandStrikeClient.STANCE.matches(key, scan)) {
            release();
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (OffhandStrikeClient.STANCE.matchesMouse(button)) {
            release();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void tick() {
        // A release that landed before the screen existed would never reach keyReleased.
        var k = OffhandStrikeClient.STANCE.getKey();
        if (k.getType() == InputConstants.Type.KEYSYM && !InputConstants.isKeyDown(minecraft.getWindow().getWindow(), k.getValue()))
            onClose();
    }
}
