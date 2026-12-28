// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.Arrays;
import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRework;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.treatise.DesignFix;
import io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The write-up of a proven prototype: its parts lie exploded on a drawing sheet, some of them bodges. A click on a bodge opens it; the player
 * holds and drags to draw the new part's thickness while a load presses on it, and lets go. The part sags until it is thick enough to hold,
 * and shoves its neighbours when it is too thick; no line or number marks either. A click on a sound part costs a little. {@link DesignFix}
 * holds the model; the raw picks and thicknesses are the ONE result sent ({@link MinigameScreens#report}), after the last bodge, and the stamp
 * that follows never delays it. Esc before that sends nothing and the specimen stays. The sheet is the subject of the screen, so its colours
 * are local and each part is drawn in its material's colour. Reduce motion stills the loose ends and the load's bob.
 */
final class DesignFixScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final int PW = 236, PH = 214, SW = 220, SH = 152;
    private static final int SHEET = 0, PART = 1, DRAW = 2, SETTLE = 3, DONE = 4;
    private static final int SETTLE_TICKS = 24, DONE_TICKS = 90, MISS_TICKS = 10;
    /** Pixels of drag per unit of thickness, pixels the part is drawn per unit, and the least drag that counts as drawing. */
    private static final float DRAG_PX = 130f, PART_PX = 40f, MIN_DRAW = 0.04f;
    /** The open part's length, drawn in slices this wide, and its neighbours' size (taller than the thickest part, so no edge marks a limit). */
    private static final int LONG = 112, SLICE = 4, SIDE_W = 26, SIDE_H = 64;
    private static final int PAGE = 0xFFEDE3C4, GRID = 0xFFD8CFB0, INK = 0xFF2A2A30, FIXED = 0xFF1F2A5C, TAPE = 0xD8B9A15E,
            PLATE = 0xFF6E6258, WIRE = 0xFF4A3A2A, RUST = 0xFF9A5A2A, IRON = 0xFF8A9098, BAD = 0xFFC2452F, GOOD = 0xFF4FBF5A, MID = 0xFFE0B040;

    private final Opening opening = new Opening(SKIN);
    private final Screen parent;
    private final int containerId;
    private final long seed;
    private final int n;
    private final int[] strong, tough, rgb, order, state, style;
    private final boolean[] bodge;
    private final float[] drawn, loads;
    private final float[] samples;
    private final Specks specks = new Specks(72);
    private final Component title = Component.translatable("gui.feedback.design_fix.title");
    private final Component[] results = new Component[5];
    private List<FormattedCharSequence> sheetHint = List.of(), partHint = List.of();
    private int px, py, sx, sy, ticks, phase = SHEET, open = -1, left, sent, wrong, settle, hold, missAt = -1, missTicks, step;
    private float thick, pressY, partial, sum, finalScore;
    private boolean shoving, reported;
    private long doneAt;

    DesignFixScreen(Screen parent, EngineeringTableMenu menu, MinigameOpenPayload session) {
        super(Component.translatable("gui.feedback.design_fix.title"));
        this.parent = parent;
        this.containerId = session.container();
        this.seed = session.seed();
        // the figures are the server's own, so the picture and the grade cannot differ
        int[][] figures = DesignFix.decode(session.data());
        this.strong = figures[0];
        this.tough = figures[1];
        this.n = strong.length;
        this.rgb = new int[n];
        this.state = new int[n];
        this.style = new int[n];
        this.drawn = new float[n];
        this.loads = new float[n];
        this.order = DesignFix.order(seed, n);
        this.bodge = DesignFix.bodges(seed, n);
        this.samples = new float[n * 2 + ModularTuning.DESIGN_MAX_WRONG];
        var level = Minecraft.getInstance().level;
        var specimen = menu.getSlot(EngineeringTableMenu.slot(EngineeringTableBlockEntity.SPECIMEN)).getItem();
        var parts = EngineeringRework.designParts(specimen);
        for (int i = 0; i < n; i++) {
            int colour = 0xB8BEC6;
            if (level != null && i < parts.size()) {
                var part = parts.get(i);
                var id = part.material(ClientMaterials.on(level), GearData.on(level));
                if (part.fill() != null && part.fill().held().isEmpty())
                    colour = MaterialColors.of(part.fill());
                else if (id != null)
                    colour = MaterialColors.of(id);
            }
            rgb[i] = 0xFF000000 | colour;
            style[i] = DesignFix.style(seed, i);
            loads[i] = DesignFix.load(seed, i);
            left += bodge[i] ? 1 : 0;
        }
        for (int i = 0; i < 5; i++)
            results[i] = Component.translatable("gui.feedback.design_fix.result." + i);
    }

    @Override
    protected void init() {
        opening.start();
        px = (width - PW) / 2;
        py = Math.max(0, (height - PH) / 2);
        sx = px + 8;
        sy = py + 22;
        sheetHint = font.split(Component.translatable("gui.feedback.design_fix.hint.sheet"), PW - 20);
        partHint = font.split(Component.translatable("gui.feedback.design_fix.hint.part"), PW - 20);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int cols() {
        return n <= 3 ? Math.max(1, n) : (n + 1) / 2;
    }

    private int rows() {
        return n <= 3 ? 1 : 2;
    }

    private int cellX(int slot) {
        return sx + (slot % cols()) * (SW / cols()) + SW / cols() / 2;
    }

    private int cellY(int slot) {
        return sy + (slot / cols()) * (SH / rows()) + SH / rows() / 2;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (phase == DONE) {
            hold = 0;
            return true;
        }
        if (!opening.settled() || button != 0)
            return true;
        if (phase == SHEET)
            pick(x, y);
        else if (phase == PART) {
            phase = DRAW;
            pressY = (float) y;
            thick = 0f;
            step = 0;
            shoving = false;
            GuiSkin.play(SoundEvents.BOOK_PAGE_TURN, 1.5f, 0.5f);
        }
        return true;
    }

    private void pick(double x, double y) {
        for (int slot = 0; slot < n; slot++) {
            if (Math.abs(x - cellX(slot)) > 25 || Math.abs(y - cellY(slot)) > 18)
                continue;
            int part = order[slot];
            if (bodge[part] && state[part] == 0) {
                open = part;
                thick = 0f;
                phase = PART;
                GuiSkin.play(SoundEvents.BOOK_PAGE_TURN, 1.1f, 0.9f);
            } else if (!bodge[part]) {
                // a sound part: answered at once, and counted only as far as the server counts
                if (wrong < ModularTuning.DESIGN_MAX_WRONG) {
                    wrong++;
                    samples[sent++] = part;
                }
                missAt = part;
                missTicks = MISS_TICKS;
                GuiSkin.play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.9f);
            } else
                GuiSkin.play(SoundEvents.BOOK_PAGE_TURN, 1.8f, 0.3f);
            return;
        }
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (phase == DRAW && button == 0)
            thick = Math.min(ModularTuning.DESIGN_MAX_THICK, Math.abs((float) y - pressY) / DRAG_PX);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && phase == DRAW) {
            if (thick < MIN_DRAW) {
                thick = 0f;
                phase = PART;
            } else
                commit();
        }
        return super.mouseReleased(x, y, button);
    }

    /** The part is let go: grade it, answer it, and send the one result after the last bodge. */
    private void commit() {
        int part = open;
        int outcome = DesignFix.outcome(thick, strong[part], loads[part]);
        state[part] = outcome == DesignFix.SNAP ? 2 : outcome == DesignFix.JAM ? 3 : 1;
        drawn[part] = thick;
        sum += DesignFix.score(thick, strong[part], loads[part]);
        samples[sent++] = part;
        samples[sent++] = thick;
        phase = SETTLE;
        settle = SETTLE_TICKS;
        int cx = sx + SW / 2, cy = sy + 88;
        if (outcome == DesignFix.RIGHT) {
            GuiSkin.play(SoundEvents.LEVER_CLICK, 1.5f, 0.8f);
            GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.7f);
            specks.burst(cx, cy, 14, 2.4f, 2.0f, 0xFFF0C040, 22, 2);
        } else if (outcome == DesignFix.SNAP) {
            GuiSkin.play(SoundEvents.ITEM_BREAK, 0.9f, 0.9f);
            specks.burst(cx, cy + 8, 16, 2.0f, 1.6f, rgb[part], 24, 2);
        } else {
            GuiSkin.play(SoundEvents.ANVIL_LAND, 1.2f, 0.5f);
            specks.burst(cx - LONG / 2f, cy, 6, 1.2f, 1.6f, BAD, 18, 1);
            specks.burst(cx + LONG / 2f, cy, 6, 1.2f, 1.6f, BAD, 18, 1);
        }
        if (--left <= 0 && !reported) {
            int bodges = 0;
            for (boolean b : bodge)
                bodges += b ? 1 : 0;
            finalScore = DesignFix.total(sum, bodges, wrong);
            reported = true;
            MinigameScreens.report(containerId, Arrays.copyOf(samples, sent));
        }
    }

    /** The final grade 0..4. */
    private int star() {
        return finalScore < 0.3f ? 0 : finalScore < 0.55f ? 1 : finalScore < 0.78f ? 2 : finalScore < 0.92f ? 3 : 4;
    }

    @Override
    public void tick() {
        ticks++;
        if (missTicks > 0)
            missTicks--;
        if (phase == DRAW) {
            // the pencil scratches as the thickness changes, a sagging part creaks as loudly as it bends, and a crowded one grinds
            int now = (int) (thick * 25f);
            if (now != step) {
                step = now;
                GuiSkin.play(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f + thick * 0.5f, 0.12f);
                float sag = DesignFix.sag(thick, DesignFix.need(strong[open], loads[open]), tough[open]);
                if (sag >= 1f)
                    GuiSkin.play(SoundEvents.WOOD_HIT, 0.6f + thick * 0.6f, Math.min(0.8f, sag / 24f));
                boolean crowds = DesignFix.shove(thick, DesignFix.top(strong[open], loads[open])) > 0f;
                if (crowds)
                    GuiSkin.play(SoundEvents.ANVIL_STEP, shoving ? 1.4f : 0.9f, shoving ? 0.3f : 0.8f);
                shoving = crowds;
            }
        } else if (phase == SETTLE && --settle <= 0) {
            if (left > 0)
                phase = SHEET;
            else {
                phase = DONE;
                hold = DONE_TICKS;
                doneAt = Util.getMillis();
                int star = star();
                if (star >= 3) {
                    GuiSkin.play(FSounds.FORGE_FANFARE.get(), 1f);
                    for (int wave = 0; wave < 3; wave++)
                        specks.burst(px + PW / 2f, py + 60, 24, 2.2f + wave * 1.2f, 3.4f, 0xFFD84A, 34, 2);
                } else if (star <= 1)
                    GuiSkin.play(FSounds.FORGE_FAILURE.get(), 1f);
                else
                    GuiSkin.play(SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
            }
        } else if (phase == DONE && --hold <= 0 && !opening.closing())
            opening.close();
        specks.tick(0.14f);
    }

    @Override
    public void onClose() {
        opening.close();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return opening.closing() || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
    }

    private GuiGraphics frameG;
    private final Runnable paintFrame = () -> paint(frameG);

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        if (opening.shut()) {
            Minecraft.getInstance().setScreen(parent);
            return;
        }
        partial = partialTick;
        frameG = g;
        opening.render(g, width, height, px, py, PW, PH, 0f, paintFrame);
    }

    private void paint(GuiGraphics g) {
        SKIN.panel(g, px, py, PW, PH);
        g.drawString(font, title, px + 12, py + 9, SKIN.ink(), false);
        g.fill(sx, sy, sx + SW, sy + SH, PAGE);
        for (int x = sx + 11; x < sx + SW; x += 11)
            g.fill(x, sy, x + 1, sy + SH, GRID);
        for (int y = sy + 11; y < sy + SH; y += 11)
            g.fill(sx, y, sx + SW, y + 1, GRID);
        int wobble = ClientSettings.reduceMotion() ? 0 : Math.round(Mth.sin((ticks + partial) * 0.15f));
        if (phase == PART || phase == DRAW || phase == SETTLE)
            paintPart(g, wobble);
        else
            paintSheet(g, wobble);
        specks.draw(g, partial);
        if (phase == DONE) {
            GuiStyle.stamp(g, results[star()], px + PW / 2f, sy + SH / 2f, Util.getMillis() - doneAt, star() >= 3 ? GOOD : star() >= 2 ? MID : BAD);
            stars(g, px + PW / 2 - 25, sy + SH + 12);
            return;
        }
        int y = sy + SH + 5;
        List<FormattedCharSequence> hint = phase == SHEET ? sheetHint : partHint;
        for (int i = 0; i < hint.size(); i++) {
            g.drawString(font, hint.get(i), px + 10, y, SKIN.ink(), false);
            y += 10;
        }
    }

    private void paintSheet(GuiGraphics g, int wobble) {
        // the exploded sketch's dashed leaders, from each part to the next
        for (int slot = 0; slot + 1 < n; slot++) {
            int ax = cellX(slot), ay = cellY(slot), bx = cellX(slot + 1), by = cellY(slot + 1);
            for (int i = 0; i < 24; i += 2)
                g.fill(ax + (bx - ax) * i / 24, ay + (by - ay) * i / 24, ax + (bx - ax) * i / 24 + 2, ay + (by - ay) * i / 24 + 1, 0x88444450);
        }
        for (int slot = 0; slot < n; slot++) {
            int part = order[slot];
            int shake = missTicks > 0 && missAt == part && !ClientSettings.reduceMotion() ? (missTicks % 2) * 4 - 2 : 0;
            int cx = cellX(slot) + shake, cy = cellY(slot);
            int w = 30 + (part * 7) % 15;
            if (missTicks > 0 && missAt == part)
                g.fill(cx - 25, cy - 18, cx + 25, cy + 18, 0x55C2452F);
            if (state[part] == 0) {
                clean(g, cx, cy, w, 14, rgb[part], INK, !bodge[part]);
                if (bodge[part])
                    bodge(g, cx, cy, w, 14, style[part], wobble);
            } else {
                int h = Mth.clamp(Math.round(drawn[part] * 24f), 4, 28);
                clean(g, cx, cy, w, h, rgb[part], FIXED, true);
                if (state[part] != 1) {
                    for (int i = -12; i <= 12; i++) {
                        g.fill(cx + i, cy + i * 2 / 3, cx + i + 2, cy + i * 2 / 3 + 2, BAD);
                        g.fill(cx + i, cy - i * 2 / 3, cx + i + 2, cy - i * 2 / 3 + 2, BAD);
                    }
                    clean(g, cx + 12, cy + 13, 14, 6, rgb[part], FIXED, false);
                }
            }
        }
    }

    /** A part as a draughtsman would ink it: its colour, a firm outline and, when {@code riveted}, two even rivets. */
    private static void clean(GuiGraphics g, int cx, int cy, int w, int h, int colour, int ink, boolean riveted) {
        int x0 = cx - w / 2, y0 = cy - h / 2;
        g.fill(x0, y0, x0 + w, y0 + h, ink);
        g.fill(x0 + 1, y0 + 1, x0 + w - 1, y0 + h - 1, colour);
        g.fill(x0 + 1, y0 + 1, x0 + w - 1, y0 + 2, 0x55FFFFFF);
        if (riveted) {
            g.fill(x0 + 4, cy - 1, x0 + 6, cy + 1, ink);
            g.fill(x0 + w - 6, cy - 1, x0 + w - 4, cy + 1, ink);
        }
    }

    /** The crude work over a part: rough strokes, nothing labelling it. */
    private static void bodge(GuiGraphics g, int cx, int cy, int w, int h, int style, int wobble) {
        int x0 = cx - w / 2, y0 = cy - h / 2;
        switch (style) {
            case 0 -> { // tape wound round, its end loose
                for (int i = -3; i < h + 3; i++) {
                    int lean = i * w / (4 * h + 1);
                    g.fill(cx - w / 4 + lean, y0 + i, cx - w / 4 + lean + w / 7 + 2, y0 + i + 1, TAPE);
                    g.fill(cx + w / 5 - lean, y0 + i, cx + w / 5 - lean + w / 8 + 2, y0 + i + 1, TAPE);
                }
                g.fill(cx + w / 5, y0 - 5 + wobble, cx + w / 5 + 7, y0 - 3 + wobble, TAPE);
            }
            case 1 -> { // a plate patched on crooked, held by one screw
                int pw = w / 2 + 2;
                for (int i = 0; i < pw; i += 2) {
                    int drop = i * (h / 2 + 2) / pw;
                    g.fill(cx - pw / 2 + i, y0 - 3 + drop, cx - pw / 2 + i + 2, y0 + h - 2 + drop, PLATE);
                    g.fill(cx - pw / 2 + i, y0 - 3 + drop, cx - pw / 2 + i + 2, y0 - 2 + drop, INK);
                }
                g.fill(cx - pw / 2 + 3, cy - 2, cx - pw / 2 + 6, cy + 1, INK);
            }
            case 2 -> { // rivets of whatever was lying about, none in line
                g.fill(x0 + 3, y0 + 1, x0 + 8, y0 + 6, RUST);
                g.fill(cx - 2, y0 + h - 5, cx + 1, y0 + h - 2, IRON);
                g.fill(cx + w / 5, y0 - 2, cx + w / 5 + 4, y0 + 2, INK);
                g.fill(x0 + w - 7, cy, x0 + w - 3, cy + 4, RUST);
                for (int i = 0; i < h; i += 2)
                    g.fill(cx + w / 8 + (i % 4), y0 + i, cx + w / 8 + (i % 4) + 1, y0 + i + 2, INK);
            }
            default -> { // wire twisted round and tied off
                for (int i = 0; i < h + 4; i++) {
                    int lean = i * 6 / (h + 4);
                    for (int k = 0; k < 4; k++)
                        g.fill(cx - 8 + k * 4 + lean, y0 - 2 + i, cx - 7 + k * 4 + lean, y0 - 1 + i, WIRE);
                }
                for (int i = 0; i < 6; i++) {
                    g.fill(cx + 8 + i, y0 - 2 - i + wobble, cx + 9 + i, y0 - 1 - i + wobble, WIRE);
                    g.fill(cx + 8 + i, y0 - 2 - i / 2, cx + 9 + i, y0 - 1 - i / 2, WIRE);
                }
            }
        }
    }

    /** The opened bodge: the part spanning its two neighbours under its load, bowing while thin and shoving them while thick. */
    private void paintPart(GuiGraphics g, int wobble) {
        int part = open, cx = sx + SW / 2, cy = sy + 88, x0 = cx - LONG / 2;
        boolean settled = phase == SETTLE;
        float t = settled ? drawn[part] : thick;
        boolean making = phase == DRAW || settled;
        float bend = making ? DesignFix.sag(t, DesignFix.need(strong[part], loads[part]), tough[part]) : 0f;
        float push = making ? DesignFix.shove(t, DesignFix.top(strong[part], loads[part])) : 0f;
        int h = Math.max(1, Math.round(t * PART_PX));
        boolean snapped = settled && state[part] == 2;
        int jar = settled && state[part] == 3 && settle > SETTLE_TICKS - 8 && !ClientSettings.reduceMotion() ? (settle % 2) * 4 - 2 : 0;
        for (int side = -1; side <= 1; side += 2) {
            int edge = cx + side * (LONG / 2 + SIDE_W / 2);
            for (int i = 0; i < SIDE_H; i += SLICE) {
                // bowed outward most where the part bears on it
                float u = 1f - Math.abs(i + SLICE / 2f - SIDE_H / 2f) / (SIDE_H / 2f);
                int mid = edge + side * Math.round(push * (0.4f + u)) + jar;
                g.fill(mid - SIDE_W / 2, cy - SIDE_H / 2 + i, mid + SIDE_W / 2, cy - SIDE_H / 2 + i + SLICE, IRON);
                g.fill(mid - side * SIDE_W / 2, cy - SIDE_H / 2 + i, mid - side * SIDE_W / 2 + 1, cy - SIDE_H / 2 + i + SLICE, INK);
            }
            if (push > 0f)
                for (int k = -1; k <= 1; k++)
                    g.fill(edge + side * (SIDE_W / 2 + 6) - 3, cy + k * 12, edge + side * (SIDE_W / 2 + 6) + 3, cy + k * 12 + 1, BAD);
        }
        if (!settled) {
            clean(g, cx, cy, LONG, 8, rgb[part], INK, false);
            bodge(g, cx, cy, LONG / 2, 8, style[part], wobble);
        }
        if (making) {
            int ink = settled && state[part] == 1 ? FIXED : INK;
            for (int i = 0; i < LONG; i += SLICE) {
                float u = (i + SLICE / 2f) / LONG * 2f - 1f;
                int off = Math.round(bend * (1f - u * u));
                if (snapped) // broken at the middle, the halves hanging from their ends
                    off = Math.round((1f - Math.abs(u)) * 30f * Math.min(1f, (SETTLE_TICKS - settle + partial) / 8f));
                if (snapped && Math.abs(u) < 0.06f)
                    continue;
                int y = cy - h / 2 + off;
                g.fill(x0 + i, y, x0 + i + SLICE, y + h, rgb[part]);
                g.fill(x0 + i, y, x0 + i + SLICE, y + 1, ink);
                g.fill(x0 + i, y + h - 1, x0 + i + SLICE, y + h, ink);
            }
            if (snapped)
                for (int i = 0; i < 6; i++) {
                    g.fill(cx - 8 - i, cy + 18 + i * 3, cx - 6 - i, cy + 21 + i * 3, BAD);
                    g.fill(cx + 6 + i, cy + 18 + i * 3, cx + 8 + i, cy + 21 + i * 3, BAD);
                }
        }
        // the load: heavier is bigger; it rides on the middle of the part
        float load = loads[part];
        int lw = Math.round(30f * load * load), lh = Math.round(16f * load);
        int top = cy - (making ? h : 8) / 2 + Math.round(snapped ? 24f : bend);
        int bob = making || ClientSettings.reduceMotion() ? 0 : wobble - 2;
        int ly = top - lh + bob;
        g.fill(cx - lw / 2, ly, cx + lw / 2, ly + lh, INK);
        g.fill(cx - lw / 2 + 2, ly + 2, cx + lw / 2 - 2, ly + 4, PLATE);
        g.fill(cx - 3, ly - 4, cx + 3, ly, INK);
    }

    /** Five diamonds, lit by the final grade (one to five). */
    private void stars(GuiGraphics g, int x, int y) {
        int lit = star() + 1;
        for (int i = 0; i < 5; i++) {
            int cx = x + i * 10 + 4;
            int col = i < lit ? 0xFFF0C040 : 0xFF2A2D32;
            for (int r = -3; r <= 3; r++)
                g.fill(cx - (4 - Math.abs(r)) + 1, y + 4 + r, cx + (4 - Math.abs(r)), y + 5 + r, col);
        }
    }
}
