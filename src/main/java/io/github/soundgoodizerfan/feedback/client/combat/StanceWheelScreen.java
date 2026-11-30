// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.RingRuns;
import io.github.soundgoodizerfan.feedback.combat.hit.Stance;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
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
    private static final RingRuns SWING = new RingRuns(Stance.Swing.values().length, 70, 108);

    StanceWheelScreen() {
        super(Component.translatable("key.feedback.stance_wheel"));
    }

    /** The ring the pointer is in, or null inside the middle. */
    private RingRuns ring(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0, r = Math.sqrt(dx * dx + dy * dy);
        return r < GRIP.in ? null : r < SWING.in ? GRIP : SWING;
    }

    private void pick(double mx, double my) {
        RingRuns ring = ring(mx, my);
        if (ring == null)
            return;
        int i = ring.nearest(Math.atan2(my - height / 2.0, mx - width / 2.0));
        Stance now = Stances.of(minecraft.player);
        Stance next = ring == GRIP ? new Stance(Stance.Grip.values()[i], now.swing()) : new Stance(now.grip(), Stance.Swing.values()[i]);
        if (next.equals(now))
            return;
        // Set at once on this side too: the server's echo is a round trip away.
        Stances.heard(minecraft.player.getUUID(), next);
        PacketDistributor.sendToServer(new StancePayload(next.grip().ordinal(), next.swing().ordinal()));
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
        draw(g, SWING, Stance.Swing.values(), stance.swing(), over == SWING ? at : -1);
        g.pose().popPose();
    }

    private void draw(GuiGraphics g, RingRuns ring, Enum<?>[] choices, Enum<?> chosen, int hover) {
        int accent = SKIN.accent() | 0xFF000000, ink = SKIN.ink() | 0xFF000000, dim = SKIN.dim() | 0xFF000000;
        for (int i = 0; i < ring.n; i++) {
            boolean on = choices[i] == chosen, hov = i == hover;
            int face = on ? 0xC0 << 24 | GuiSkin.lerp(0xFF141414, accent, 0.4f) & 0xFFFFFF : hov ? 0xC0384048 : 0xB0181C20;
            int rim = on ? accent : hov ? ink : 0x80 << 24 | dim & 0xFFFFFF;
            ring.draw(g, i, face, rim);
            int r = (ring.in + ring.out) / 2;
            int x = (int) Math.round(Math.cos(ring.angle(i)) * r), y = (int) Math.round(Math.sin(ring.angle(i)) * r);
            String prefix = choices[i] instanceof Stance.Grip ? "grip_" : "swing_";
            g.blit(Feedback.id("textures/gui/stance/" + prefix + choices[i].name().toLowerCase(java.util.Locale.ROOT) + ".png"),
                    x - 8, y - 14, 0, 0, 16, 16, 16, 16);
            var lines = font.split(Component.translatable(Stance.key(choices[i])), 44);
            for (int l = 0; l < Math.min(2, lines.size()); l++)
                g.drawCenteredString(font, lines.get(l), x, y + 3 + l * 9, on ? accent : ink);
        }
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
