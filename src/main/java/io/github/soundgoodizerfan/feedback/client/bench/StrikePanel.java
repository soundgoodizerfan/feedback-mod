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
 * Bench work at the smithing table and the anvil, as a scene that fills the work area: the stock glowing on an anvil, the real hammer lifting
 * as it charges and falling on release, a tall heat thermometer on the left and a tall charge bar on the right with the metal's sweet spot as
 * a band. A set-up row (the piece's orientation, the clamp) with a default so one click starts; then one <b>pull</b> (click when the glow is in
 * the window), then <b>charged blows</b> (hold to charge, let go to strike); or <b>Auto</b>, a sloppy job with an animation scaled to the stack.
 * The panel only plays: the server replays what it sends ({@code PartBenchMenu#finishWork}); the grade shown is the same model run here
 * ({@link WorkSession}).
 */
final class StrikePanel implements WorkPanel {

    private enum Phase { NONE, SETUP, PULL, BLOWS, AUTO, DONE }

    private static final int BTN_W = 70, BTN_H = 14, SLAM_TICKS = 5, RAISED = 38, REST = -32;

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
    private int held, slam, slamCharge;
    private boolean slamLanded;
    private float slamFrom = REST;
    private final List<WorkSession.Blow> blows = new ArrayList<>();
    private WorkSession.Result result;
    private int flash;
    private String flashKey = "";
    private int shown;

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
        this.slam = 0;
        this.held = 0;
        this.blows.clear();
        this.result = null;
        this.flash = 0;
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
    private float pieceX() { return sx() + sw() / 2f - 18; }
    private float pieceY() { return sy() + 66; }

    /** The hammer's angle now, clockwise degrees: lifting as it charges, falling after a release. */
    private float angle(float partial) {
        if (holding && phase == Phase.BLOWS) {
            float c = Mth.clamp((held + partial) / WorkSession.CHARGE_TICKS, 0f, 1f);
            return Mth.lerp(c * c * (3f - 2f * c), REST, RAISED);
        }
        if (slam > 0) {
            float t = Mth.clamp((SLAM_TICKS - slam + partial) / SLAM_TICKS, 0f, 1f);
            return Mth.lerp(t * t, slamFrom, REST);
        }
        return REST;
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        fx.tick();
        if (flash > 0)
            flash--;
        if (slam > 0 && --slam == 0)
            impact();
        if (phase == Phase.SETUP || phase == Phase.DONE)
            return;
        ticks++;
        if (holding && phase == Phase.BLOWS) {
            held = Math.min(WorkSession.CHARGE_TICKS, held + 1);
            if (held % 3 == 0)
                GuiSkin.play(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f + 1.3f * charge() / WorkSession.FULL);
        }
        if (phase == Phase.PULL && WorkSession.temperatureAt(setup(), ticks) < material.minTemperature().value()) {
            // Cooled out of the window before the click: nothing was struck, the stock stays as it is.
            say("work.feedback.cooled");
            phase = Phase.DONE;
        }
        if (phase == Phase.AUTO) {
            // The hammer works by itself, evenly and not very well.
            if (ticks % 6 == 0 && slam == 0) {
                slamFrom = RAISED - 10;
                slam = SLAM_TICKS;
                slamCharge = 50;
                slamLanded = true;
            }
            if (ticks >= WorkSession.autoTicks(items)) {
                PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, List.of(), List.of(), List.of(), items));
                say("work.feedback.auto_done");
                phase = Phase.DONE;
            }
        }
    }

    /** The hammer has landed: the ring of the anvil, sparks off the piece, the whole bench shaking with the blow. */
    private void impact() {
        float c = slamCharge / (float) WorkSession.FULL;
        if (!slamLanded) {
            GuiSkin.play(SoundEvents.ANVIL_PLACE, 1.4f);
            fx.burst(pieceX(), pieceY(), 4, 1.2f, -Mth.HALF_PI, 1.2f, 0.15f, 14, 2, 0x707070, 0x504040);
            host.impact(0.5f);
            return;
        }
        GuiSkin.play(SoundEvents.ANVIL_LAND, 0.7f + 0.6f * c);
        host.impact(0.8f + 1.8f * c);
        int n = 10 + Math.round(36 * c);
        fx.burst(pieceX(), pieceY() - 4, n, 3f + 3f * c, -Mth.HALF_PI, 1.3f, 0.22f, 22, 2, 0xFFFFFF, 0xFFE070, 0xFFA030, 0xE06020);
        fx.burst(pieceX(), pieceY() - 4, n / 3, 1.6f, -Mth.HALF_PI, 1.5f, 0.12f, 30, 3, 0xFFB060, 0xC05010);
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
            fx.burst(pieceX(), pieceY(), 14, 2f, -Mth.HALF_PI, 1.4f, 0.15f, 16, 2, 0xFFE070, 0xFFA030);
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
        float raisedNow = angle(0f);
        holding = false;
        int c = charge();
        blows.add(new WorkSession.Blow(ticks, c));
        var setup = setup();
        slamLanded = WorkSession.live(setup, Math.max(0, pullTick) + ticks) && WorkSession.landed(setup, c) > 0;
        slamCharge = c;
        slamFrom = raisedNow;
        slam = SLAM_TICKS;
        float g = WorkSession.blowGrade(setup, c);
        say(!slamLanded ? "work.feedback.blow.cold" : g > 0.7f ? "work.feedback.blow.good" : g > 0.3f ? "work.feedback.blow.fair" : "work.feedback.blow.poor");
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
            t = 0.15f;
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
        // The fire behind the work: the hotter the piece, the higher and whiter it climbs.
        float heat = WorkSession.hot(material) ? Mth.clamp((temp - material.minTemperature().value() + 150f) / 600f, 0f, 1f) : 0.15f;
        g.fillGradient(sx + 1, sy + Math.round(sh * (1f - 0.55f * heat)), sx + sw - 1, sy + sh - 1, 0x00000000, 0x70000000 | glow);
        // Anvil, piece, hammer.
        float px = pieceX(), py = pieceY();
        SceneFx.item(g, new ItemStack(FModular.ANVIL_ITEM.get()), px, sy + 114, 6f, 0f, px, sy + 114);
        for (int r = 3; r >= 1; r--)
            g.fill(Math.round(px - 14 - r * 4), Math.round(py - 12 - r * 3), Math.round(px + 14 + r * 4), Math.round(py + 12 + r * 3), (0x18 + 0x10 * (4 - r)) << 24 | glow);
        SceneFx.item(g, host.menu().centreStack().copyWithCount(1), px, py, 3.2f, 0f, px, py);
        ItemStack hammer = host.menu().hammer();
        float pivotX = px + 79, pivotY = py + 21;
        SceneFx.item(g, hammer, pivotX - 40f, pivotY - 40f, 5f, angle(partial), pivotX, pivotY, true);
        fx.draw(g, partial);
        // Heat thermometer (left) and charge bar (right), tall.
        int barY = sy + 14, barH = sh - 36;
        if (WorkSession.hot(material)) {
            float lo = Math.max(0f, material.minTemperature().value() - 250f), hi = material.maxTemperature().value() + 150f;
            SceneFx.vbar(g, host.skin, sx + 16, barY, 10, barH, (temp - lo) / (hi - lo), (material.minTemperature().value() - lo) / (hi - lo),
                    (material.maxTemperature().value() - lo) / (hi - lo), glow | 0x300000, ticks);
            Component heatLabel = Component.translatable("work.feedback.bar.heat");
            g.drawString(font, heatLabel, sx + 21 - font.width(heatLabel) / 2, barY - 11, host.skin.dim(), false);
        } else {
            Component cold = Component.translatable("work.feedback.bar.cold");
            g.drawString(font, cold, sx + 8, barY, host.skin.dim(), false);
        }
        if (phase == Phase.BLOWS || phase == Phase.PULL || slam > 0 || phase == Phase.DONE) {
            float sweet = WorkSession.sweet(setup());
            int chargeNow = phase == Phase.BLOWS && holding ? charge() : 0;
            SceneFx.vbar(g, host.skin, sx + sw - 28, barY, 14, barH, chargeNow / (float) WorkSession.FULL, Math.max(0f, sweet - 0.22f),
                    Math.min(1f, sweet + 0.22f), 0xE0A030, ticks);
            Component chargeLabel = Component.translatable("work.feedback.bar.charge");
            g.drawString(font, chargeLabel, sx + sw - 21 - font.width(chargeLabel) / 2, barY - 11, host.skin.dim(), false);
        }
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
        } else {
            boolean inWindow = !WorkSession.hot(material) || WorkSession.live(setup(), clock());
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
