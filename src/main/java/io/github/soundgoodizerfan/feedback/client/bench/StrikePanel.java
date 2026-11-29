// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.bench.WorkSession;
import io.github.soundgoodizerfan.feedback.net.WorkBeginPayload;
import io.github.soundgoodizerfan.feedback.net.WorkFinishPayload;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Bench work at the smithing table and the anvil, as a scene that fills the work area: the real anvil block, the stock glowing on it, and the real
 * hammer in 3D held above it by its handle. There are no bars: the anvil is the readout. <b>Heat</b> is the piece's glow and a ring round it
 * (white in the working window, red too hot, grey too cold, embers rising while it is hot); <b>charge</b> is how high the hammer is lifted, and a
 * ring in the air marks where the head must reach for the metal's sweet spot (it lights when the head is there). A swing is a jerk: a short pull
 * back, a snap down, a held frame on impact with a flash, a shock ring on the anvil face and heavy sparks, and a rebound. A set-up row (the piece's
 * orientation, the clamp) with a default so one click starts; then one <b>pull</b> (click when the ring is white), then <b>charged blows</b> (hold,
 * then let go); or <b>Auto</b>, a sloppy job with an animation scaled to the stack. The panel only plays: the server replays what it sends
 * ({@code PartBenchMenu#finishWork}); the grade shown is the same model run here ({@link WorkSession}).
 */
final class StrikePanel implements WorkPanel {

    private enum Phase { NONE, SETUP, PULL, BLOWS, AUTO, DONE }

    private static final int BTN_W = 70, BTN_H = 14, ANIM_TICKS = 10, IMPACT_AT = 5;
    /** The hammer's angle, clockwise degrees, resting on the piece and lifted full; its head is this far from the hand it is held by, in pixels. */
    private static final float REST = -82f, RAISED = 35f, TOOL_SCALE = 2.6f, REACH = 16.3f * TOOL_SCALE;

    private final BenchScreen host;
    private final SceneFx fx = new SceneFx();
    private Phase phase = Phase.NONE;
    private boolean stockForm;
    private int index, needed, orient, orients, clamp, items;
    private Material material;
    private int ticks, pullTick = -1;
    /** The stock's heat when the session began: it cools from here on the model's clock, so the live reading must not be re-read. */
    private float startHeat;
    private boolean holding;
    private int held;
    private int anim = -1;
    private float animFrom = REST, flashAlpha;
    private int animCharge;
    private boolean animLanded;
    private final List<Integer> rings = new ArrayList<>();
    private final List<WorkSession.Blow> blows = new ArrayList<>();
    private WorkSession.Result result;
    private int flash;
    private String flashKey = "";

    StrikePanel(BenchScreen host) {
        this.host = host;
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    /** Open the set-up for shape {@code index} (or the centre stack turned through the blow's deformation); false if it cannot be worked. */
    boolean start(boolean stock, int index, PartBenchShaping.Option option) {
        var level = host.level();
        if (phase != Phase.NONE || !host.menu().hasHammer() || host.menu().workBlows(level, stock, index) <= 0)
            return false;
        var stuff = host.menu().stuff(level);
        if (stuff.isEmpty())
            return false;
        this.stockForm = stock;
        this.index = index;
        this.material = stuff.get().material();
        this.needed = host.menu().workBlows(level, stock, index);
        this.orients = stock || option == null ? 0 : PartBenchShaping.aimable(option).size();
        this.orient = 0;
        this.clamp = 0;
        int have = host.menu().centreStack().getCount() * FormItems.volume(stuff.get().form());
        this.items = stock ? host.menu().centreStack().getCount() : option == null ? 1 : Math.max(1, Math.min(64, have / Math.max(1, option.stockMb(1f))));
        this.startHeat = host.menu().heat(level);
        this.anim = -1;
        this.held = 0;
        this.blows.clear();
        this.rings.clear();
        this.result = null;
        this.flash = 0;
        this.flashAlpha = 0;
        fx.clear();
        this.phase = Phase.SETUP;
        return true;
    }

    private WorkSession.Setup setup() {
        var level = host.level();
        return new WorkSession.Setup(material, host.menu().strikes(), phase == Phase.SETUP ? host.menu().heat(level) : startHeat, host.menu().hold(), WorkSession.wobble(clamp), WorkSession.cooling(clamp));
    }

    /** Ticks since the session began: the blows count from the pull, so the pull's tick is added back. */
    private int clock() {
        return phase == Phase.BLOWS ? Math.max(0, pullTick) + ticks : ticks;
    }

    private float temperature() {
        return WorkSession.temperatureAt(setup(), phase == Phase.SETUP ? 0 : clock());
    }

    private int charge() {
        return Math.min(WorkSession.FULL, held * WorkSession.FULL / WorkSession.CHARGE_TICKS);
    }

    private void begin() {
        startHeat = host.menu().heat(host.level());
        PacketDistributor.sendToServer(new WorkBeginPayload(host.menu().containerId, stockForm, index, orient, clamp, 0));
        ticks = 0;
        pullTick = -1;
        held = 0;
        holding = false;
        blows.clear();
        flash = 0;
    }

    // --- scene geometry: everything is placed from the work area -------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }
    private float cx() { return sx() + sw() / 2f; }
    /** Where the piece sits: on the anvil's face. */
    private float pieceY() { return sy() + 66; }
    /** The point the hammer's head comes down on, and the hand it is held by (up and to the right of it). */
    private float hitX() { return cx() - 6; }
    private float hitY() { return pieceY() - 6; }

    private static float ease(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float angleFor(float c) {
        return Mth.lerp(ease(Mth.clamp(c, 0f, 1f)), REST, RAISED);
    }

    /** Where the head is when the hammer is at {@code angle}: the hand is fixed, the head swings about it. */
    private float headX(float angle) {
        return handX() + REACH * Mth.cos((float) Math.toRadians(132.5 - angle));
    }

    private float headY(float angle) {
        return handY() - REACH * Mth.sin((float) Math.toRadians(132.5 - angle));
    }

    private float handX() {
        return hitX() - REACH * Mth.cos((float) Math.toRadians(132.5 - REST));
    }

    private float handY() {
        return hitY() + REACH * Mth.sin((float) Math.toRadians(132.5 - REST));
    }

    /** The hammer's angle now: lifting and trembling as it charges, then a pull back, a snap down, a held frame, and a rebound. */
    private float angle(float partial) {
        if (holding && phase == Phase.BLOWS) {
            float c = Mth.clamp((held + partial) / WorkSession.CHARGE_TICKS, 0f, 1f);
            float tremble = c >= 0.97f ? Mth.sin((ticks + partial) * 2.4f) * 1.6f : 0f;
            return angleFor(c) + tremble;
        }
        if (anim >= 0) {
            float t = anim + partial;
            if (t < 2f)
                return animFrom + 5f * (t / 2f);
            if (t < IMPACT_AT)
                return Mth.lerp(((t - 2f) / 3f) * ((t - 2f) / 3f) * ((t - 2f) / 3f), animFrom + 5f, REST - 3f);
            if (t < IMPACT_AT + 2)
                return REST - 3f;
            if (t < ANIM_TICKS) {
                float s = (t - IMPACT_AT - 2f) / (ANIM_TICKS - IMPACT_AT - 2f);
                return REST - 3f + 12f * Mth.sin(s * Mth.PI);
            }
        }
        return REST;
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        boolean frozen = anim >= IMPACT_AT && anim < IMPACT_AT + 2;
        if (!frozen)
            fx.tick();
        if (flash > 0)
            flash--;
        flashAlpha *= 0.72f;
        for (int i = rings.size() - 1; i >= 0; i--) {
            rings.set(i, rings.get(i) + 1);
            if (rings.get(i) > 9)
                rings.remove(i);
        }
        if (anim >= 0) {
            anim++;
            if (anim == IMPACT_AT)
                impact();
            if (anim >= ANIM_TICKS)
                anim = -1;
        }
        // Embers climb off the hot piece.
        if (WorkSession.hot(material) && ticks % 3 == 0 && temperature() > material.minTemperature().value())
            fx.burst(cx() + (float) (Math.random() - 0.5) * 20f, pieceY(), 1, 0.7f, -Mth.HALF_PI, 0.6f, -0.015f, 34, 2, 0xFFA030, 0xE06020, 0xFFE070);
        if (phase == Phase.SETUP || phase == Phase.DONE)
            return;
        ticks++;
        if (holding && phase == Phase.BLOWS) {
            held = Math.min(WorkSession.CHARGE_TICKS, held + 1);
            if (held % 3 == 0)
                GuiSkin.play(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f + 1.3f * charge() / WorkSession.FULL);
            if (held >= WorkSession.CHARGE_TICKS - 1 && ticks % 2 == 0)
                fx.burst(headX(angle(0f)), headY(angle(0f)), 2, 1.4f, -Mth.HALF_PI, 1.5f, 0.05f, 12, 2, 0xFFE070, 0xFFFFFF);
        }
        if (phase == Phase.PULL && WorkSession.temperatureAt(setup(), ticks) < material.minTemperature().value()) {
            // Cooled out of the window before the click: nothing was struck, the stock stays as it is.
            say("work.feedback.cooled");
            phase = Phase.DONE;
        }
        if (phase == Phase.AUTO) {
            // The hammer works by itself, evenly and not very well.
            if (ticks % 8 == 0 && anim < 0) {
                animFrom = angleFor(0.55f);
                anim = 0;
                animCharge = 50;
                animLanded = true;
            }
            if (ticks >= WorkSession.autoTicks(items)) {
                PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, List.of(), List.of(), List.of(), items));
                say("work.feedback.auto_done");
                phase = Phase.DONE;
            }
        }
    }

    /** The hammer has landed: the ring of the anvil, a flash, a shock ring across the anvil's face, sparks off the piece, the bench shaking with it. */
    private void impact() {
        float c = animCharge / (float) WorkSession.FULL;
        float x = hitX(), y = hitY() + 4;
        if (!animLanded) {
            GuiSkin.play(SoundEvents.ANVIL_PLACE, 1.4f);
            fx.burst(x, y, 5, 1.4f, -Mth.HALF_PI, 1.3f, 0.15f, 14, 2, 0x707070, 0x504040);
            host.impact(0.5f);
            return;
        }
        GuiSkin.play(SoundEvents.ANVIL_LAND, 0.7f + 0.6f * c);
        GuiSkin.play(SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), 0.5f + 1.4f * c);
        host.impact(1.0f + 2.6f * c);
        flashAlpha = 0.3f + 0.4f * c;
        rings.add(0);
        int n = 14 + Math.round(46 * c);
        fx.burst(x, y, n, 3.4f + 3.6f * c, -Mth.HALF_PI, 1.35f, 0.24f, 24, 2, 0xFFFFFF, 0xFFE070, 0xFFA030, 0xE06020);
        fx.burst(x, y, n / 3, 1.8f, -Mth.HALF_PI, 1.6f, 0.12f, 34, 3, 0xFFB060, 0xC05010);
        fx.burst(x, y, 4, 5.5f, -Mth.HALF_PI, 0.5f, 0.3f, 26, 2, 0xFFFFFF);
    }

    private void say(String key) {
        flashKey = key;
        flash = 60;
    }

    @Override
    public boolean click(double mx, double my, int button) {
        if (phase == Phase.NONE)
            return false;
        if (phase == Phase.SETUP) {
            if (button != 0)
                return true;
            int by = sy() + sh() - BTN_H - 6, x0 = sx() + (sw() - 4 * BTN_W - 3 * 6) / 2;
            if (hit(mx, my, x0, by) && orients > 0) {
                orient = (orient + 1) % (orients + 1);
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, x0 + BTN_W + 6, by)) {
                clamp = 1 - clamp;
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, x0 + 2 * (BTN_W + 6), by)) {
                begin();
                phase = WorkSession.hot(material) ? Phase.PULL : Phase.BLOWS;
            } else if (hit(mx, my, x0 + 3 * (BTN_W + 6), by)) {
                begin();
                phase = Phase.AUTO;
            } else
                phase = Phase.NONE;
            return true;
        }
        if (phase == Phase.PULL && button == 0) {
            pullTick = ticks;
            ticks = 0;
            phase = Phase.BLOWS;
            GuiSkin.play(SoundEvents.ANVIL_PLACE, 1.4f);
            fx.burst(cx(), pieceY(), 16, 2.4f, -Mth.HALF_PI, 1.5f, 0.15f, 18, 2, 0xFFE070, 0xFFA030);
            say("work.feedback.pull." + Math.min(2, (int) ((1f - WorkSession.pullGrade(setup(), pullTick)) * 3f)));
            return true;
        }
        if (phase == Phase.BLOWS && button == 0) {
            holding = true;
            held = 0;
            return true;
        }
        if (phase == Phase.DONE) {
            phase = Phase.NONE;
            return true;
        }
        return true;
    }

    private boolean hit(double mx, double my, int x, int y) {
        return mx >= x && mx < x + BTN_W && my >= y && my < y + BTN_H;
    }

    @Override
    public boolean release(double mx, double my, int button) {
        if (phase != Phase.BLOWS || !holding || button != 0)
            return false;
        float liftedTo = angle(0f);
        holding = false;
        int c = charge();
        blows.add(new WorkSession.Blow(ticks, c));
        var setup = setup();
        animLanded = WorkSession.live(setup, Math.max(0, pullTick) + ticks) && WorkSession.landed(setup, c) > 0;
        animCharge = c;
        animFrom = liftedTo;
        anim = 0;
        float g = WorkSession.blowGrade(setup, c);
        say(!animLanded ? "work.feedback.blow.cold" : g > 0.7f ? "work.feedback.blow.good" : g > 0.3f ? "work.feedback.blow.fair" : "work.feedback.blow.poor");
        held = 0;
        if (blows.size() >= needed) {
            result = WorkSession.replay(setup, pullTick, blows);
            PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, pullTick,
                    blows.stream().map(WorkSession.Blow::tick).toList(), blows.stream().map(WorkSession.Blow::charge).toList(), List.of(), 0));
            phase = Phase.DONE;
        }
        return true;
    }

    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase == Phase.NONE || key == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE)
            return false;
        if (phase == Phase.DONE) {
            phase = Phase.NONE;
            return true;
        }
        if (phase == Phase.SETUP && key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) {
            begin();
            phase = WorkSession.hot(material) ? Phase.PULL : Phase.BLOWS;
        }
        return true;
    }

    // --- drawing ------------------------------------------------------------------------------------

    /** A glow from dull red through orange to yellow-white, by where the stock is against its window. */
    private int glow(float temperature) {
        float from = Math.max(300f, material.minTemperature().value() - 150f), to = Math.min(1500f, material.minTemperature().value() + 500f);
        float t = Mth.clamp((temperature - from) / Math.max(1f, to - from), 0f, 1f);
        if (!WorkSession.hot(material))
            t = 0.12f;
        int r = 0x40 + (int) (0xBF * t), gr = (int) (0x90 * t * t), b = (int) (0x50 * t * t * t);
        return r << 16 | gr << 8 | b;
    }

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE || material == null)
            return;
        float partial = host.partial();
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        var font = host.font();
        host.skin.inset(g, sx, sy, sw, sh);
        float temp = temperature();
        int glow = glow(temp);
        boolean hot = WorkSession.hot(material);
        float heat = hot ? Mth.clamp((temp - material.minTemperature().value() + 150f) / 600f, 0f, 1f) : 0.12f;
        g.fillGradient(sx + 1, sy + Math.round(sh * (1f - 0.55f * heat)), sx + sw - 1, sy + sh - 1, 0x00000000, 0x70000000 | glow);
        float cx = cx(), py = pieceY();
        // The anvil, as the real block (it bounces a little when struck), and the piece resting on its face.
        float bounce = anim >= IMPACT_AT && anim < ANIM_TICKS && animLanded ? 1f - 0.05f * Mth.sin((anim - IMPACT_AT + partial) / (ANIM_TICKS - IMPACT_AT) * Mth.PI) : 1f;
        SceneFx.item3d(g, new ItemStack(FModular.ANVIL_ITEM.get()), cx, sy + 100, 3.4f * bounce, 0f, cx, sy + 100, false, 0f, 0f);
        // The heat, round the piece: white in the window, red when too hot, grey when too cold.
        if (hot) {
            boolean in = WorkSession.live(setup(), clock());
            boolean cold = temp < material.minTemperature().value();
            int rc = in ? 0xFFFFF0 : cold ? 0x8090A0 : 0xFF4020;
            float pulse = in ? 1.5f * Mth.sin((ticks + partial) * 0.5f) : 0f;
            SceneFx.ellipse(g, cx, py, 22 + pulse, 1f, 0xA0000000 | rc);
            SceneFx.ellipse(g, cx, py, 26 + pulse * 1.4f, 1f, 0x50000000 | rc);
        }
        for (int r = 3; r >= 1; r--)
            g.fill(Math.round(cx - 12 - r * 4), Math.round(py - 10 - r * 3), Math.round(cx + 12 + r * 4), Math.round(py + 10 + r * 3), (0x16 + 0x0E * (4 - r)) << 24 | glow);
        SceneFx.item(g, host.menu().centreStack().copyWithCount(1), cx, py, 2.2f, 0f, cx, py);
        // The hammer, in 3D, held by its handle above: the head reaches the ring for the metal's sweet spot.
        float angle = angle(partial);
        if (phase == Phase.BLOWS || phase == Phase.PULL) {
            float sweetAngle = angleFor(WorkSession.sweet(setup()));
            float rx = headX(sweetAngle), ry = headY(sweetAngle);
            float dx = headX(angle) - rx, dy = headY(angle) - ry;
            boolean at = holding && dx * dx + dy * dy < 80f;
            SceneFx.ellipse(g, rx, ry, at ? 9 : 7, 1f, at ? 0xFFFFFFFF : 0xB0000000 | host.skin.accent() & 0xFFFFFF);
            if (at)
                SceneFx.ellipse(g, rx, ry, 12, 1f, 0x80FFFFFF);
        }
        float hx = handX(), hy = handY();
        SceneFx.item3d(g, host.menu().hammer(), hx - 8f * TOOL_SCALE, hy - 8f * TOOL_SCALE, TOOL_SCALE, angle, hx, hy, true, -18f, 0f);
        // Shock rings across the anvil's face.
        for (int age : rings)
            SceneFx.ellipse(g, hitX(), sy + 86, 6 + age * 5f, 0.4f, Mth.clamp(220 - age * 24, 0, 255) << 24 | 0xFFE8B0);
        fx.draw(g, partial);
        if (flashAlpha > 0.02f)
            g.fill(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1, Mth.clamp((int) (flashAlpha * 255), 0, 255) << 24 | 0xFFE8B0);
        // Words: count, prompt, result.
        if (phase == Phase.BLOWS || phase == Phase.DONE) {
            Component count = Component.literal(blows.size() + " / " + needed);
            g.drawString(font, count, sx + sw / 2 - font.width(count) / 2, sy + 6, host.skin.ink(), true);
        }
        if (phase == Phase.SETUP) {
            int by = sy + sh - BTN_H - 6, x0 = sx + (sw - 4 * BTN_W - 3 * 6) / 2;
            button(g, x0, by, orients > 0 ? Component.translatable("work.feedback.orient." + (orient == 0 ? "none" : "axis"), orient) : Component.translatable("work.feedback.orient.na"), orients > 0);
            button(g, x0 + BTN_W + 6, by, Component.translatable("work.feedback.clamp." + (clamp == 1 ? "firm" : "loose")), true);
            button(g, x0 + 2 * (BTN_W + 6), by, Component.translatable("work.feedback.start"), true);
            button(g, x0 + 3 * (BTN_W + 6), by, Component.translatable("work.feedback.auto_button", items), true);
            Component caption = Component.translatable(hot ? "work.feedback.caption.hot" : "work.feedback.caption.cold");
            g.drawString(font, caption, sx + sw / 2 - font.width(caption) / 2, sy + 8, host.skin.dim(), false);
        } else {
            boolean inWindow = !hot || WorkSession.live(setup(), clock());
            Component hint = Component.translatable(phase == Phase.PULL ? (inWindow ? "work.feedback.hint.pull_now" : "work.feedback.hint.pull")
                    : phase == Phase.BLOWS ? "work.feedback.hint.blow" : phase == Phase.AUTO ? "work.feedback.hint.auto" : "work.feedback.hint.done");
            int hc = phase == Phase.PULL && inWindow ? host.skin.accent() : host.skin.dim();
            g.drawString(font, hint, sx + sw / 2 - font.width(hint) / 2, sy + sh - 14, hc, phase == Phase.PULL && inWindow);
        }
        if (flash > 0 && !flashKey.isEmpty()) {
            Component text = Component.translatable(flashKey);
            g.drawString(font, text, sx + sw / 2 - font.width(text) / 2, sy + 18, host.skin.accent(), true);
        }
        if (phase == Phase.DONE && result != null) {
            Component line = Component.translatable("work.feedback.grade." + Math.min(3, (int) ((1f - result.grade()) * 4f)), 1);
            g.drawString(font, line, sx + sw / 2 - font.width(line) / 2, sy + 30, result.grade() > 0.6f ? host.skin.accent() : host.skin.warn(), true);
        }
    }

    private void button(GuiGraphics g, int x, int y, Component label, boolean active) {
        host.skin.plaque(g, x, y, BTN_W, BTN_H);
        var font = host.font();
        g.drawString(font, label, x + (BTN_W - font.width(label)) / 2, y + 3, active ? host.skin.ink() : host.skin.dim(), false);
    }
}
