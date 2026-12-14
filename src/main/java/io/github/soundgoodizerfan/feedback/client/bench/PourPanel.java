// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.client.item.ModularClient;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload;
import io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Prep Table's finish, played in place over the counter's worktop on the finished dish in the centre slot: the dish is drawn (its container, and
 * its foods laid in it) and the seasoning in the seasoning slot goes on it by the way it is made ({@link PrepWork#mode}): a liquid is poured with the
 * ladle (hold the button, let go at the marks; the food's viscosity sets the speed, {@link PrepWork#flow}, the server's own function), a powder is
 * shaken with the pinch (sweep side to side, Done when dusted), and a vegetal one is placed piece by piece with the pinch (left-click lays a piece,
 * right-click lifts the nearest). One packet goes when the pour is let go or Done is pressed; the cloth, the music and the fanfare that tell how it
 * went are {@link PrepReveal}'s, over the dish's zone. Esc, or the dish or the seasoning changing, before that tells the server to let go.
 */
final class PourPanel implements PiecePanel {

    private static final int RIM_Y = 64, SLICE_RX = 7, SLICE_RY = 4, SWEEP_PX = 14, GRAINS_PER_STROKE = 4, BTN_W = 70, BTN_H = 14, HINT_W = 58;
    /** The glaze of the ceramic (screen-local: the dish is the subject of this panel). */
    private static final int CERAMIC = 0xFFD9C7A0;
    private enum Phase { NONE, PLAY }

    private final PrepCounterScreen host;
    private Phase phase = Phase.NONE;
    private ItemStack food = ItemStack.EMPTY, dish = ItemStack.EMPTY, seasoning = ItemStack.EMPTY;
    private ItemStack[] laid = new ItemStack[0];
    private int[] half = new int[0];
    private boolean bowl;
    private int rgb, mode;
    private float flow, thick;
    /** Shake: sweeps made, where the shaker is, the sweep under way; grains lie where they fell. Place: the pieces laid, in 0..1000 marks. */
    private int strokes, shakerX, lastX = Integer.MIN_VALUE, dir, lastStroke = -99, grains, held, soundGap, ticks, mouseX, mouseY;
    private float travel, slosh;
    private final int[] grainX = new int[ModularTuning.SHAKE_MAX_STROKES * GRAINS_PER_STROKE], grainY = new int[ModularTuning.SHAKE_MAX_STROKES * GRAINS_PER_STROKE];
    private final List<Integer> pieces = new ArrayList<>();
    private boolean pouring;
    private Specks specks = new Specks(64);
    private List<FormattedCharSequence> hint = List.of();
    private int hintFor = -1;
    private Component word;
    private int wordClass = -1;

    PourPanel(PrepCounterScreen host) {
        this.host = host;
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    /** The finish is played on the centre dish, not on a board cell. */
    @Override
    public int piece() {
        return -1;
    }

    // --- start and end -------------------------------------------------------------------------------

    /** Begin the finish of the dish in the centre with the seasoning beside it and tell the server; false if that is not a dish this seasoning can go on. */
    boolean start() {
        if (phase != Phase.NONE)
            return false;
        var menu = host.menu();
        var level = host.level();
        ItemStack season = menu.season().copyWithCount(1);
        GearBuild design = DishBake.buildOf(menu.work());
        GearData data = GearData.known();
        GearType type = design == null ? null : data.dishes().get(design.type());
        Optional<Material.Located> what = Material.find(ClientMaterials.on(level), season);
        if (what.isEmpty() || type == null || !menu.preparable(level, PrepCounter.KIND_POUR, PrepCounter.CENTRE))
            return false;
        // The foods lie in the container in layer order; their icons are the items their materials come as.
        List<ItemStack> foods = new ArrayList<>();
        for (String socket : ModularClient.layered(type))
            for (GearBuild.Fill p : design.sockets().getOrDefault(socket, List.of())) {
                Material m = socket.equals(type.primary()) ? null : ClientMaterials.on(level).get(p.material());
                ResourceLocation item = m == null ? null : m.forms().get(p.form());
                if (item != null)
                    BuiltInRegistries.ITEM.getOptional(item).ifPresent(i -> foods.add(new ItemStack(i)));
            }
        GearBuild.Fill container = design.fill(type.primary());
        String shape = container == null ? "" : DishBake.shell(type, type.primary(), container, data) ? container.part().getPath() : "plate"; // a flatbread lies flat, like a plate
        PacketDistributor.sendToServer(new PrepareBeginPayload(menu.containerId, PrepCounter.KIND_POUR, PrepCounter.CENTRE));
        Feedback.LOGGER.debug("prep counter: finish begins on the centre dish, mode {}", PrepWork.mode(what.get().material()));
        food = season;
        dish = menu.work().copy();
        seasoning = menu.season().copy();
        laid = foods.toArray(new ItemStack[0]);
        rgb = MaterialColors.of(what.get().id());
        flow = PrepWork.flow(what.get().material());
        mode = PrepWork.mode(what.get().material());
        thick = (float) Math.log10(Math.max(1f, what.get().material().molten().viscosity().orElse(1f)));
        bowl = !shape.contains("plate") && !shape.contains("skewer");
        // Bowl: deep and curved; plate: wide and flat; skewer: a stick the foods are strung on.
        half = new int[bowl ? 26 : shape.contains("plate") ? 6 : 3];
        int top = bowl ? 58 : shape.contains("plate") ? 84 : 88, bottom = bowl ? 24 : shape.contains("plate") ? 66 : 88;
        for (int i = 0; i < half.length; i++) {
            float t = (float) i / half.length;
            half[i] = Math.round(top + (bottom - top) * t * t);
        }
        strokes = held = grains = soundGap = ticks = 0;
        lastX = Integer.MIN_VALUE;
        dir = 0;
        lastStroke = -99;
        travel = slosh = 0f;
        pieces.clear();
        pouring = false;
        shakerX = cx();
        specks = new Specks(64);
        hintFor = -1;
        wordClass = -1;
        phase = Phase.PLAY;
        return true;
    }

    /** Any exit before the packet: the play is dropped and the server lets go of the dish. */
    @Override
    public void close() {
        if (phase == Phase.PLAY) {
            PacketDistributor.sendToServer(new PrepareBeginPayload(host.menu().containerId, PrepCounter.CANCEL, PrepCounter.CENTRE));
            Feedback.LOGGER.debug("prep counter: finish on the centre dish cancelled");
        }
        pouring = false;
        phase = Phase.NONE;
    }

    /** The packet goes now; the result is known, but the player is told by the reveal over the zone. */
    private void lock() {
        if (phase != Phase.PLAY)
            return;
        pouring = false;
        PacketDistributor.sendToServer(new PrepareFinishPayload(host.menu().containerId, PrepCounter.KIND_POUR,
                mode == PrepWork.PLACE ? List.copyOf(pieces) : List.of(), mode == PrepWork.SHAKE ? strokes : mode == PrepWork.PLACE ? 0 : held));
        float strength = strengthNow();
        Feedback.LOGGER.debug("prep counter: finish sent, mode {}, class {}", mode, PrepWork.pourClass(strength));
        phase = Phase.NONE;
        host.finishDone(mode, strength);
    }

    // --- geometry ------------------------------------------------------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }
    /** The dish sits right of centre so the hint column on the left stays clear of its rim and rings. */
    private int cx() { return sx() + sw() / 2 + 20; }
    private int rimY() { return sy() + RIM_Y; }
    private int foodY() { return rimY() - (bowl ? 10 : 15); }
    private int doneX() { return sx() + sw() - BTN_W - 10; }
    private int doneY() { return sy() + sh() - BTN_H - 4; }

    private boolean overDone(double x, double y) {
        return x >= doneX() && x < doneX() + BTN_W && y >= doneY() && y < doneY() + BTN_H;
    }

    private boolean overScene(double x, double y) {
        return x >= sx() && x < sx() + sw() && y >= sy() && y < sy() + sh();
    }

    /** The strength so far, the figure the server will grade the same input to. */
    private float strengthNow() {
        return mode == PrepWork.SHAKE ? PrepWork.shaken(strokes)
                : mode == PrepWork.PLACE ? PrepWork.placed(pieces) : PrepWork.strength(PrepWork.poured(held, flow));
    }

    /** How much of the dish the sauce covers now, as drawn: 1 is the whole surface; the held ticks so far plus the part of a tick under way. */
    private float coverage(float partial) {
        return Math.min(1.15f, (PrepWork.poured(held, flow) + (pouring ? flow * partial : 0f)) / ModularTuning.POUR_FULL);
    }

    // --- play ----------------------------------------------------------------------------------------

    @Override
    public boolean click(double x, double y, int button) {
        if (phase != Phase.PLAY)
            return false;
        if (button == 0 && mode != PrepWork.POUR && overDone(x, y)) {
            finishNow();
            return true;
        }
        if (!overScene(x, y))
            return true;
        if (mode == PrepWork.PLACE) {
            place(x, button);
            return true;
        }
        if (button == 0) {
            pouring = true;
            if (mode == PrepWork.SHAKE)
                lastX = (int) x;
            else
                GuiSkin.play(SoundEvents.BOTTLE_EMPTY, 1.2f - thick * 0.15f);
        }
        return true;
    }

    /** Left-click lays a piece where it was aimed, right-click lifts the nearest. */
    private void place(double x, int button) {
        int reach = half[0], mark = Mth.clamp(Math.round((float) (x - (cx() - reach)) / (2 * reach) * PrepWork.LINE), 0, PrepWork.LINE);
        if (button == 0 && pieces.size() < ModularTuning.PLACE_MAX) {
            pieces.add(mark);
            specks.burst(pieceX(mark), foodY() + 2, 4, 0.6f, 1.2f, rgb, 14, 2);
            GuiSkin.play(SoundEvents.GRASS_PLACE, 1.3f + pieces.size() * 0.04f);
        } else if (button == 1 && !pieces.isEmpty()) {
            int near = 0;
            for (int i = 1; i < pieces.size(); i++)
                if (Math.abs(pieces.get(i) - mark) < Math.abs(pieces.get(near) - mark))
                    near = i;
            pieces.remove(near);
            GuiSkin.play(host.skin.click(), 0.8f);
        }
    }

    private int pieceX(int mark) {
        return cx() - half[0] + mark * 2 * half[0] / PrepWork.LINE;
    }

    /** Done (or Enter): lock what has been laid or shaken so far; nothing yet, nothing to lock. */
    private void finishNow() {
        if (phase != Phase.PLAY || (mode == PrepWork.PLACE ? pieces.isEmpty() : strokes == 0))
            return;
        lock();
    }

    @Override
    public boolean release(double x, double y, int button) {
        if (phase != Phase.PLAY || button != 0 || !pouring)
            return false;
        letGo();
        return true;
    }

    private void letGo() {
        pouring = false;
        if (mode == PrepWork.POUR && held > 0 || mode == PrepWork.SHAKE && strokes >= ModularTuning.SHAKE_MAX_STROKES)
            lock();
    }

    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase != Phase.PLAY)
            return false;
        if (key == InputConstants.KEY_ESCAPE)
            close();
        else if (mode != PrepWork.POUR && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER))
            finishNow();
        return true;
    }

    /** Shake: the shaker follows the mouse over the dish, and a sweep back and forth drops a pinch. */
    @Override
    public void move(double mx, double my) {
        mouseX = (int) mx;
        mouseY = (int) my;
        if (phase != Phase.PLAY || mode != PrepWork.SHAKE || !pouring)
            return;
        int x = (int) mx, dx = x - lastX;
        lastX = x;
        shakerX = Mth.clamp(x, cx() - half[0], cx() + half[0]);
        if (dx == 0)
            return;
        int sign = dx > 0 ? 1 : -1;
        if (sign == dir)
            travel += Math.abs(dx);
        else {
            if (travel >= SWEEP_PX && ticks - lastStroke >= ModularTuning.SHAKE_TICKS_PER_STROKE)
                stroke();
            dir = sign;
            travel = Math.abs(dx);
        }
    }

    private void stroke() {
        lastStroke = ticks;
        strokes++;
        int reach = half[0];
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        for (int i = 0; i < GRAINS_PER_STROKE && grains < grainX.length; i++, grains++) {
            grainX[grains] = Mth.clamp(shakerX + r.nextInt(-12, 13), cx() - reach + 3, cx() + reach - 3);
            grainY[grains] = foodY() + 1 + r.nextInt(7);
        }
        specks.burst(shakerX, sy() + 18, 3, 0.3f, 0.8f, rgb, 18, 2);
        GuiSkin.play(SoundEvents.GRAVEL_STEP, 1.8f + r.nextFloat() * 0.3f);
        if (strokes >= ModularTuning.SHAKE_MAX_STROKES)
            letGo();
    }

    @Override
    public void tick() {
        if (phase != Phase.PLAY)
            return;
        // The dish or the seasoning changed under the play (taken out, swapped): let go.
        var menu = host.menu();
        if (!ItemStack.isSameItemSameComponents(menu.work(), dish) || !ItemStack.isSameItemSameComponents(menu.season(), seasoning)
                || !menu.getCarried().isEmpty()) {
            close();
            return;
        }
        ticks++;
        float lvl = PrepWork.poured(held, flow);
        int cx = cx(), foodY = foodY(), rimY = rimY();
        if (mode == PrepWork.POUR && pouring) {
            held++;
            if (thick < 1.5f) {
                specks.burst(cx, foodY, 2, 1.8f, 2.6f, rgb, 14, 2);
                slosh = Math.min(3f, slosh + 0.5f);
            } else {
                specks.burst(cx, foodY, 1, 0.5f, 0.9f, rgb, 22, 3);
                slosh = Math.min(2f, slosh + 0.15f);
            }
            if (lvl > ModularTuning.POUR_FULL) {
                // Over the rim: it runs down both sides of the container.
                specks.spawn(cx - half[0], rimY + 2, -0.8f, 0.4f, rgb, 24, 3);
                specks.spawn(cx + half[0], rimY + 2, 0.8f, 0.4f, rgb, 24, 3);
            }
            if (--soundGap <= 0) {
                soundGap = thick < 1.5f ? 3 : 6;
                float pitch = Mth.clamp(1.7f - thick * 0.25f, 0.6f, 1.7f);
                GuiSkin.play(thick < 1.5f ? SoundEvents.GENERIC_SPLASH : SoundEvents.HONEY_BLOCK_SLIDE, pitch);
            }
            if (held >= ModularTuning.POUR_MAX_TICKS)
                letGo();
        }
        slosh *= 0.9f;
        specks.tick(thick < 1.5f ? 0.22f : 0.1f);
    }

    // --- drawing -------------------------------------------------------------------------------------

    @Override
    public void overlay(GuiGraphics g) {
        if (phase != Phase.PLAY)
            return;
        float partial = host.partial();
        var font = host.font();
        var skin = host.skin;
        int sx = sx(), sy = sy(), sw = sw();
        host.worktop(g, true);
        dish(g, partial);
        if (hintFor != sw) {
            hintFor = sw;
            hint = font.split(Component.translatable(mode == PrepWork.SHAKE ? "gui.feedback.prep_pour.hint_shake"
                    : mode == PrepWork.PLACE ? "gui.feedback.prep_pour.hint_place" : "gui.feedback.prep_pour.hint"), HINT_W);
        }
        int hy = sy + 6;
        for (var l : hint) {
            g.drawString(font, l, sx + 6, hy, PrepCounterScreen.WOOD_INK, false);
            hy += 9;
        }
        if ((mode == PrepWork.SHAKE ? strokes > 0 : mode == PrepWork.PLACE ? !pieces.isEmpty() : held > 0)) {
            float strength = strengthNow();
            int cls = PrepWork.pourClass(strength);
            if (cls != wordClass) {
                wordClass = cls;
                word = io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu.finishName(mode, strength);
            }
            g.drawString(font, word, sx + sw - 8 - font.width(word), sy + 6, PrepCounterScreen.WOOD_ACCENT, false);
        }
        if (mode != PrepWork.POUR) {
            skin.plaque(g, doneX(), doneY(), BTN_W, BTN_H);
            Component done = Component.translatable("gui.feedback.prep_cut.done");
            g.drawString(font, done, doneX() + (BTN_W - font.width(done)) / 2, doneY() + 3, skin.accent(), false);
        }
        specks.draw(g, partial);
    }

    /** A slice seen at a slant: an ink-edged ellipse, its body, and a pale glint on the upper rim. */
    private static void disc(GuiGraphics g, int x, int y, int rx, int ry, int edge, int body, int glint) {
        for (int dy = -ry; dy <= ry; dy++) {
            int w = Math.round(rx * Mth.sqrt(1f - (float) (dy * dy) / ((ry + 1) * (ry + 1))));
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, edge);
            if (dy > -ry && dy < ry)
                g.fill(x - w + 1, y + dy, x + w, y + dy + 1, dy < -ry / 2 ? glint : body);
        }
    }

    /** The outline of {@link #disc}, dashed: a place to put a slice. */
    private static void ring(GuiGraphics g, int x, int y, int rx, int ry, int color) {
        for (int dy = -ry; dy <= ry; dy++) {
            int w = Math.round(rx * Mth.sqrt(1f - (float) (dy * dy) / ((ry + 1) * (ry + 1))));
            if ((dy & 1) == 0) {
                g.fill(x - w, y + dy, x - w + 1, y + dy + 1, color);
                g.fill(x + w, y + dy, x + w + 1, y + dy + 1, color);
            }
            if (dy == -ry || dy == ry)
                for (int d = -w; d <= w; d += 2)
                    g.fill(x + d, y + dy, x + d + 1, y + dy + 1, color);
        }
    }

    /** The dish with its foods in it, the seasoning tipped over it, the stream, and the sauce coating the dish as it is poured. */
    private void dish(GuiGraphics g, float partial) {
        int fill = 0xFF000000 | rgb, cx = cx(), rimY = rimY(), foodY = foodY(), sy = sy();
        int reach = half[0], n = laid.length;
        int ink = PrepCounterScreen.WOOD_INK, accent = PrepCounterScreen.WOOD_ACCENT;
        // The foods, laid left to right across the container, under its rim.
        for (int i = 0; i < n; i++)
            g.renderItem(laid[i], cx - reach + (i + 1) * 2 * reach / (n + 1) - 8, foodY);
        // The container: a silhouette row by row, ink at the edges and ceramic between.
        for (int i = 0; i < half.length; i++) {
            g.fill(cx - half[i], rimY + i, cx + half[i], rimY + i + 1, ink);
            g.fill(cx - half[i] + 2, rimY + i, cx + half[i] - 2, rimY + i + 1, CERAMIC);
        }
        // The coat: grows out from where the stream lands, a thin film for thin sauce, a fat dome for thick.
        float cover = coverage(partial);
        int cw = Math.round(Math.min(cover, 1f) * reach), ct = Math.round(Mth.clamp(2f + thick * 1.5f, 2f, 8f));
        int sway = Math.round(Mth.sin((ticks + partial) * 0.9f) * slosh);
        if (mode == PrepWork.POUR && cw > 0) {
            g.fill(cx - cw, foodY + sway / 2, cx + cw, foodY + ct + sway / 2, fill);
            g.fill(cx - cw, foodY + sway / 2, cx + cw, foodY + 1 + sway / 2, 0xFF000000 | GuiSkin.lerp(fill, 0xFFFFFFFF, 0.35f));
            if (thick >= 1.5f)
                g.fill(cx - cw / 2, foodY + ct, cx + cw / 2, foodY + ct + 3, fill);
        }
        // The marks to stop at: the extent the coat should reach, bracketed over the dish so it reads across the stream.
        if (mode == PrepWork.POUR) {
            int mark = Math.round((float) ModularTuning.POUR_TARGET / ModularTuning.POUR_FULL * reach);
            for (int x = cx - mark; x < cx + mark; x += 4)
                g.fill(x, foodY - 8, Math.min(x + 2, cx + mark), foodY - 7, accent);
            g.fill(cx - mark, foodY - 8, cx - mark + 1, foodY + 14, accent);
            g.fill(cx + mark - 1, foodY - 8, cx + mark, foodY + 14, accent);
        }
        if (mode == PrepWork.SHAKE) {
            // The shaker: its icon follows the mouse, tipped and rattling while held; grains lie where they fell.
            for (int i = 0; i < grains; i++)
                g.fill(grainX[i], grainY[i], grainX[i] + 2, grainY[i] + 2, fill);
            g.renderItem(food, shakerX - 8, sy + 12 + (pouring ? Math.round(Mth.sin((ticks + partial) * 2.2f) * 2f) : 0));
        } else if (mode == PrepWork.PLACE) {
            // The rings are where an even laying puts the target number of pieces; the pointer ghosts where the next would land.
            for (int k = 1; k <= ModularTuning.PLACE_TARGET; k++) {
                int ring = pieceX(k * PrepWork.LINE / (ModularTuning.PLACE_TARGET + 1));
                ring(g, ring, foodY + 5, SLICE_RX + 2, SLICE_RY + 2, accent);
            }
            if (pieces.size() < ModularTuning.PLACE_MAX && Math.abs(mouseX - cx) <= half[0] && Math.abs(mouseY - (foodY + 5)) <= 22)
                disc(g, pieceX(Mth.clamp(Math.round((float) (mouseX - (cx - half[0])) / (2 * half[0]) * PrepWork.LINE), 0, PrepWork.LINE)),
                        foodY + 5, SLICE_RX, SLICE_RY, 0x60000000 | rgb, 0x60000000 | rgb, 0x30FFFFFF);
            int edge = 0xFF000000 | GuiSkin.lerp(fill, 0xFF000000, 0.5f), light = 0x80FFFFFF;
            for (int m : pieces)
                disc(g, pieceX(m), foodY + 5, SLICE_RX, SLICE_RY, edge, fill, light);
        } else
            // The pourer: the seasoning's icon, tipped over the dish.
            g.renderItem(food, cx - 8, sy + 6 + (pouring ? 2 : 0));
        if (mode == PrepWork.POUR && pouring) {
            // Thin: a fine fast stream; thick: a fat slow ribbon that swings and lands in a pool.
            int w = Math.round(Mth.clamp(2f + thick * 1.5f, 2f, 8f)), y0 = sy + 24;
            for (int y = y0; y < foodY; y += 3) {
                int x = cx + Math.round(Mth.sin(y * 0.18f + (ticks + partial) * (thick < 1.5f ? 1.6f : 0.4f)) * (thick < 1.5f ? 0.8f : 1.8f));
                g.fill(x - w / 2, y, x - w / 2 + w, Math.min(y + 3, foodY), fill);
                g.fill(x - w / 2, y, x - w / 2 + 1, Math.min(y + 3, foodY), 0x60FFFFFF);
            }
        }
    }
}
