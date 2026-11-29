// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.bench.WorkSession;
import io.github.soundgoodizerfan.feedback.net.WorkBeginPayload;
import io.github.soundgoodizerfan.feedback.net.WorkFinishPayload;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Bench work at the smithing table and the anvil (the same in-place panel as {@link ForgePanel}, nothing covers the bench): a set-up row (the
 * piece's orientation and the clamp, both with a default so one click starts), then one <b>pull</b> (click when the stock's glow is in its
 * window) and <b>charged blows</b> (hold left click to charge, let go to strike; the gauge's tick is the metal's sweet spot). Or <b>Auto</b>, a
 * sloppy job that plays a short animation scaled to the stack. The panel only plays: the server replays what it sends and judges it
 * ({@code PartBenchMenu#finishWork}). The grade shown is the same model run here ({@link WorkSession}).
 */
final class StrikePanel implements WorkPanel {

    private enum Phase { NONE, SETUP, PULL, BLOWS, AUTO, DONE }

    private static final int BTN_W = 78, BTN_H = 14;

    private final BenchScreen host;
    private Phase phase = Phase.NONE;
    private boolean stockForm;
    private int index, needed, orient, orients, clamp, items;
    private Material material;
    private int ticks, pullTick = -1;
    /** The stock's heat when the session began: it cools from here on the model's clock, so the live reading must not be re-read. */
    private float startHeat;
    private boolean holding;
    private int held;
    private final List<WorkSession.Blow> blows = new ArrayList<>();
    private WorkSession.Result result;
    private int flash;
    private String flashKey = "";

    private final Gauge heatGauge;
    private final Gauge chargeGauge;

    StrikePanel(BenchScreen host) {
        this.host = host;
        heatGauge = Gauge.of(this::heatFill).lead(() -> inWindow() ? host.skin.accent() : host.skin.warn());
        chargeGauge = Gauge.of(() -> charge() / (float) WorkSession.FULL).mark(() -> sweetNow());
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
        this.phase = Phase.SETUP;
        return true;
    }

    private WorkSession.Setup setup() {
        var level = host.level();
        return new WorkSession.Setup(material, host.menu().strikes(), phase == Phase.SETUP ? host.menu().heat(level) : startHeat, host.menu().hold(), WorkSession.wobble(clamp), WorkSession.cooling(clamp));
    }

    private float heatFill() {
        if (material == null || !WorkSession.hot(material))
            return 1f;
        float min = material.minTemperature().value(), max = material.maxTemperature().value();
        return Mth.clamp((WorkSession.temperatureAt(setup(), clock()) - min) / Math.max(1f, max - min), 0f, 1f);
    }

    /** Ticks since the session began: the blows count from the pull, so the pull's tick is added back. */
    private int clock() {
        return phase == Phase.BLOWS ? Math.max(0, pullTick) + ticks : ticks;
    }

    private boolean inWindow() {
        return material == null || WorkSession.live(setup(), clock());
    }

    private int charge() {
        return Math.min(WorkSession.FULL, held * WorkSession.FULL / WorkSession.CHARGE_TICKS);
    }

    private float sweetNow() {
        return material == null ? -1f : WorkSession.sweet(setup());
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

    @Override
    public void tick() {
        if (phase == Phase.NONE || phase == Phase.SETUP || phase == Phase.DONE)
            return;
        if (flash > 0)
            flash--;
        ticks++;
        if (holding && phase == Phase.BLOWS)
            held = Math.min(WorkSession.CHARGE_TICKS, held + 1);
        if (phase == Phase.PULL && WorkSession.temperatureAt(setup(), ticks) < material.minTemperature().value()) {
            // Cooled out of the window before the click: nothing was struck, the stock stays as it is.
            say("work.feedback.cooled");
            phase = Phase.DONE;
        }
        if (phase == Phase.AUTO) {
            if (ticks % 4 == 0)
                GuiSkin.play(SoundEvents.ANVIL_LAND, 0.9f + (ticks % 8) * 0.02f);
            if (ticks >= WorkSession.autoTicks(items)) {
                PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, List.of(), List.of(), List.of(), items));
                say("work.feedback.auto_done");
                phase = Phase.DONE;
            }
        }
    }

    private void say(String key) {
        flashKey = key;
        flash = 60;
    }

    @Override
    public boolean click(double mx, double my, int button) {
        if (phase == Phase.NONE)
            return false;
        int cx = host.slotCx(), cy = host.slotCy();
        if (phase == Phase.SETUP) {
            if (button != 0)
                return true;
            if (hit(mx, my, cx - BTN_W - 2, cy + 22) && orients > 0) {
                orient = (orient + 1) % (orients + 1);
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, cx + 2, cy + 22)) {
                clamp = 1 - clamp;
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, cx - BTN_W - 2, cy + 40)) {
                begin();
                phase = WorkSession.hot(material) ? Phase.PULL : Phase.BLOWS;
            } else if (hit(mx, my, cx + 2, cy + 40)) {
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
        holding = false;
        int c = charge();
        blows.add(new WorkSession.Blow(ticks, c));
        var setup = setup();
        boolean landed = WorkSession.live(setup, Math.max(0, pullTick) + ticks) && WorkSession.landed(setup, c) > 0;
        float g = WorkSession.blowGrade(setup, c);
        GuiSkin.play(landed ? SoundEvents.ANVIL_LAND : SoundEvents.ANVIL_PLACE, 0.7f + 0.6f * c / WorkSession.FULL);
        host.impact((0.8f + 1.8f * c / WorkSession.FULL) * (landed ? 1f : 0.45f));
        say(!landed ? "work.feedback.blow.cold" : g > 0.7f ? "work.feedback.blow.good" : g > 0.3f ? "work.feedback.blow.fair" : "work.feedback.blow.poor");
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
        return phase == Phase.SETUP && key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN && start0();
    }

    private boolean start0() {
        begin();
        phase = WorkSession.hot(material) ? Phase.PULL : Phase.BLOWS;
        return true;
    }

    /** A glow from dull red through orange to yellow-white, by where the stock is against its window. */
    private int glow(float temperature) {
        float from = Math.max(300f, material.minTemperature().value() - 150f), to = Math.min(1500f, material.minTemperature().value() + 500f);
        float t = Mth.clamp((temperature - from) / Math.max(1f, to - from), 0f, 1f);
        int r = 0x40 + (int) (0xBF * t), gr = (int) (0x90 * t * t), b = (int) (0x50 * t * t * t);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE || material == null)
            return;
        int cx = host.slotCx(), cy = host.slotCy();
        float temp = phase == Phase.SETUP ? host.menu().heat(host.level()) : WorkSession.temperatureAt(setup(), clock());
        g.fill(cx - 14, cy - 14, cx + 14, cy + 14, glow(temp) & 0x00FFFFFF | 0x90000000);
        var font = host.font();
        if (phase == Phase.SETUP) {
            button(g, cx - BTN_W - 2, cy + 22, orients > 0 ? Component.translatable("work.feedback.orient." + (orient == 0 ? "none" : "axis"), orient) : Component.translatable("work.feedback.orient.na"), orients > 0);
            button(g, cx + 2, cy + 22, Component.translatable("work.feedback.clamp." + (clamp == 1 ? "firm" : "loose")), true);
            button(g, cx - BTN_W - 2, cy + 40, Component.translatable("work.feedback.start"), true);
            button(g, cx + 2, cy + 40, Component.translatable("work.feedback.auto_button", items), true);
        } else {
            if (WorkSession.hot(material))
                heatGauge.render(g, host.skin, cx - 26, cy - 16, 6, 32);
            if (phase == Phase.BLOWS || phase == Phase.PULL)
                chargeGauge.render(g, host.skin, cx - 30, cy + 20, 60, 6);
            Component hint = Component.translatable(phase == Phase.PULL ? "work.feedback.hint.pull" : phase == Phase.BLOWS ? "work.feedback.hint.blow" : phase == Phase.AUTO ? "work.feedback.hint.auto" : "work.feedback.hint.done");
            g.drawString(font, hint, cx - font.width(hint) / 2, cy + 30, host.skin.dim(), false);
            if (phase == Phase.BLOWS || phase == Phase.DONE) {
                Component count = Component.literal(blows.size() + "/" + needed);
                g.drawString(font, count, cx + 22, cy - 4, host.skin.ink(), false);
            }
        }
        if (flash > 0 && !flashKey.isEmpty()) {
            Component text = Component.translatable(flashKey);
            g.drawString(font, text, cx - font.width(text) / 2, cy - 30, host.skin.accent(), true);
        }
        if (phase == Phase.DONE && result != null) {
            Component line = Component.translatable("work.feedback.grade." + Math.min(3, (int) ((1f - result.grade()) * 4f)), 1);
            g.drawString(font, line, cx - font.width(line) / 2, cy + 40, result.grade() > 0.6f ? host.skin.accent() : host.skin.warn(), true);
        }
    }

    private void button(GuiGraphics g, int x, int y, Component label, boolean active) {
        host.skin.plaque(g, x, y, BTN_W, BTN_H);
        var font = host.font();
        g.drawString(font, label, x + (BTN_W - font.width(label)) / 2, y + 3, active ? host.skin.ink() : host.skin.dim(), false);
    }
}
