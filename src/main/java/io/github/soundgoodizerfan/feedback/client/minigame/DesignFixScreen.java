// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRework;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.treatise.DesignFix;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * The write-up of a proven prototype: pairs of fixes fall onto its drawing, which is full of bodges, and four alike that touch clear ({@link DesignFix}
 * holds the rules). The drawing is cut into the prototype's own parts, each in its material's colour, and a part with no bodge left is inked in. The
 * movement keys and the arrows both play it: sideways moves, up turns, down hurries, jump drops; T is the test run. The screen keeps the falling pair
 * and the pace; it sends only where each pair came to rest and when a test run was used, once, when the play ends or the player stops it
 * ({@link MinigameScreens#report}). Esc before that sends nothing and the specimen stays. The sheet is the subject of the screen, so its colours are
 * local.
 */
final class DesignFixScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final int PW = 240, PH = 222, CELL = 12, BX = 14, BY = 25, RX = 124, RW = 102;
    private static final int FALLING = 0, FLASH = 1, DROPPING = 2, DONE = 3;
    private static final int FLASH_TICKS = 7, DONE_TICKS = 90;
    /** Ticks a held sideways key waits before it repeats, and between repeats; and how often a move may keep a landed pair loose. */
    private static final int REPEAT_AFTER = 5, REPEAT_EVERY = 2, SLIDES = 10;
    private static final int PAGE = 0xFFEDE3C4, GRID = 0xFFD8CFB0, INK = 0xFF2A2A30, BAD = 0xFFC2452F, GOOD = 0xFF4FBF5A, MID = 0xFFE0B040, VEIL = 0xF4EDE3C4, FADED = 0xFF6A6458;
    private static final int[] HUES = { 0xFFE3AD35, 0xFF4F9FD0, 0xFFCF5038, 0xFF6FBF5A };
    /** The notes a chain climbs: D# major pentatonic, which fits every chord of a tune in D#, in semitones from the bell's own F#. */
    private static final int[] CHIMES = { -3, -1, 1, 4, 6, 9, 11 };
    private static final int SPARK = 0xFFFFE08A;
    /** The slimeball fix is vanilla's own slimeball, on a cell of slime. */
    private static final ItemStack SLIMEBALL = new ItemStack(net.minecraft.world.item.Items.SLIME_BALL);
    /** The tiles: columns by kind, rows by what the cell holds ({@code DesignFix.BODGE} first). */
    private static final ResourceLocation TILES = ResourceLocation.fromNamespaceAndPath("feedback", "textures/gui/design_fix.png");
    private static final int TW = CELL * DesignFix.KINDS, TH = CELL * 7;

    private final Opening opening = new Opening(SKIN);
    private final Screen parent;
    private final int containerId;
    private final ItemStack specimen;
    private final DesignFix game;
    private final float[] samples = new float[ModularTuning.DESIGN_MAX_PAIRS + 2];
    private final Specks specks = new Specks(160);
    /** Smoke off a prototype that is giving way, which rises where {@link #specks} fall. */
    private final Specks fumes = new Specks(80);
    private final Juice juice = new Juice();
    private final Tutorial tutorial = new Tutorial("design_fix", "gui.feedback.design_fix.tutorial", 10);
    private final Component[] results = new Component[5], keys = new Component[4];
    private final String[] counts = new String[DesignFix.KINDS];
    private List<FormattedCharSequence> name = List.of(), ending = List.of();
    private Component pairs = Component.empty(), inked = Component.empty();
    private Button stop, test;
    private final int[] rest = new int[2], tints;
    private final Component[] partNames;
    private final boolean[] done;
    private int sent, restOf = -1, rattling, stage, danger;
    private boolean fresh, cleared;
    /** The trouble shown, easing after {@link PuzzleMusic#danger}, and how dark it is around the sheet. */
    private float heat, dark;
    private int rattleX, rattleY;
    private int px, py, phase = FALLING, x, y, turn, gravity, landed, slides, wait, lines, streak, hold;
    /** The sideways key held (-1, 0 or 1) with the ticks it has been, and whether the pair is being hurried. */
    private int held, heldTicks;
    private boolean hurried, reported;
    private long doneAt;

    DesignFixScreen(Screen parent, EngineeringTableMenu menu, MinigameOpenPayload session) {
        this(parent, menu.getSlot(EngineeringTableMenu.slot(EngineeringTableBlockEntity.SPECIMEN)).getItem().copy(), session);
    }

    DesignFixScreen(Screen parent, ItemStack specimen, MinigameOpenPayload session) {
        super(Component.translatable("gui.feedback.design_fix.title"));
        this.parent = parent;
        this.containerId = session.container();
        this.specimen = specimen;
        // the figures and the seed are the server's own, so the sheet and the grade cannot differ
        DesignFix.Params params = DesignFix.Params.decode(session.data());
        this.game = new DesignFix(params == null ? new DesignFix.Params(List.of(50), 50, 50, 0) : params, session.seed());
        List<EngineeringRework.DesignPart> parts = EngineeringRework.designParts(specimen);
        int n = game.params.parts();
        tints = new int[n];
        partNames = new Component[n];
        done = new boolean[n];
        var materials = ClientMaterials.on(Minecraft.getInstance().level);
        for (int i = 0; i < n; i++) {
            EngineeringRework.DesignPart part = i < parts.size() ? parts.get(i) : new EngineeringRework.DesignPart("", null, ItemStack.EMPTY);
            ResourceLocation material = part.material(materials, GearData.known());
            tints[i] = part.fill() != null && part.fill().held().isEmpty() ? MaterialColors.of(part.fill()) : material == null ? 0x9A9488 : MaterialColors.of(material);
            partNames[i] = part.name();
        }
        for (int i = 0; i < results.length; i++)
            results[i] = Component.translatable("gui.feedback.design_fix.result." + i);
        recount();
        next();
    }

    @Override
    protected void init() {
        opening.start();
        if (phase != DONE)
            PuzzleMusic.start();
        px = (width - PW) / 2;
        py = Math.max(0, (height - PH) / 2);
        name = font.split(specimen.isEmpty() ? title : specimen.getHoverName(), RW - 24);
        var options = Minecraft.getInstance().options;
        keys[0] = Component.translatable("gui.feedback.design_fix.key.move", options.keyLeft.getTranslatedKeyMessage(), options.keyRight.getTranslatedKeyMessage());
        keys[1] = Component.translatable("gui.feedback.design_fix.key.turn", options.keyUp.getTranslatedKeyMessage());
        keys[2] = Component.translatable("gui.feedback.design_fix.key.hurry", options.keyDown.getTranslatedKeyMessage());
        keys[3] = Component.translatable("gui.feedback.design_fix.key.drop", options.keyJump.getTranslatedKeyMessage());
        stop = addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.feedback.design_fix.stop"), b -> finish(), px + RX, py + 194, RW, 18));
        stop.active = phase != DONE;
        test = addRenderableWidget(GuiStyle.button(SKIN, Component.empty(), b -> test(), px + RX, py + 172, RW, 18));
        recount();
        addRenderableWidget(tutorial.button(SKIN, px + PW - 40, py + 6));
        tutorial.init(font, PW - 52);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean paused() {
        return !opening.settled() || tutorial.showing();
    }

    private void recount() {
        for (int k = 0; k < counts.length; k++)
            counts[k] = Integer.toString(game.left[k]);
        pairs = Component.translatable("gui.feedback.design_fix.pairs", game.pairsLeft());
        if (test != null) {
            test.setMessage(Component.translatable("gui.feedback.design_fix.test", game.rattlesLeft()));
            test.active = phase != DONE && game.rattlesLeft() > 0;
        }
        for (int i = 0; i < done.length; i++)
            if (!done[i] && game.inked(i)) {
                done[i] = true;
                inked = Component.translatable("gui.feedback.design_fix.inked.part", partNames[i]);
                GuiSkin.play(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.1f, 1f);
            }
        if (inked.getString().isEmpty())
            inked = Component.translatable("gui.feedback.design_fix.inked", game.inkedParts(), done.length);
    }

    /** Brings the next pair in at the top. */
    private void next() {
        x = DesignFix.SPAWN_X;
        y = DesignFix.SPAWN_Y;
        turn = gravity = landed = slides = 0;
        hurried = false;
        phase = FALLING;
    }

    // --- the falling pair -------------------------------------------------------------------------

    private void shift(int by) {
        if (!game.fits(x + by, y, turn))
            return;
        x += by;
        moved();
        GuiSkin.play(SoundEvents.UI_BUTTON_CLICK.value(), 1.7f, 0.12f);
    }

    private void turn(int by) {
        int to = game.turned(x, y, turn, by);
        if (to < 0) {
            GuiSkin.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 0.15f);
            return;
        }
        x = DesignFix.placeX(to);
        turn = DesignFix.placeTurn(to);
        moved();
        GuiSkin.play(SoundEvents.LEVER_CLICK, 1.8f, 0.25f);
    }

    /** A pair moved after it landed is loose again for a while, but not for ever. */
    private void moved() {
        if (landed > 0 && slides < SLIDES) {
            slides++;
            landed = 0;
        }
    }

    private int restingY() {
        int to = y;
        while (game.fits(x, to + 1, turn))
            to++;
        return to;
    }

    private void set() {
        int place = DesignFix.place(x, y, turn);
        samples[sent++] = place;
        int used = game.used();
        game.set(place);
        streak = 0;
        restOf = -1;
        fresh = true;
        GuiSkin.play(SoundEvents.METAL_PLACE, 1.3f, 0.5f);
        for (int half = 0; half < 2; half++)
            switch (game.half(used, half)) {
                case DesignFix.SOLDER -> GuiSkin.play(SoundEvents.LAVA_POP, 1.5f, 0.6f);
                case DesignFix.SLIME -> GuiSkin.play(SoundEvents.SLIME_BLOCK_PLACE, 1.2f, 0.7f);
                default -> {
                }
            }
        phase = DROPPING;
        wait = 1;
    }

    /** The test run: the prototype is fired up and everything loose on the sheet runs into the gaps. The pair in the air stays in the air. */
    private void test() {
        if (phase != FALLING || paused() || !game.rattle())
            return;
        samples[sent++] = DesignFix.RATTLE;
        streak = 0;
        restOf = -1;
        rattling = 16;
        GuiSkin.play(SoundEvents.PISTON_EXTEND, 0.7f, 0.8f);
        GuiSkin.play(SoundEvents.IRON_GOLEM_DAMAGE, 0.8f, 0.6f);
        inked = Component.translatable("gui.feedback.design_fix.testing");
        phase = DROPPING;
        wait = 6;
        recount();
    }

    /** Sparks where a weld that has just landed takes hold of what is beside it. */
    private void sparks() {
        fresh = false;
        for (int half = 0; half < 2; half++) {
            int at = game.pairAt(half), cx = at % DesignFix.W, cy = at / DesignFix.W;
            if (game.kind(cx, cy) != DesignFix.WELD || game.what(cx, cy) != DesignFix.LOOSE)
                continue;
            boolean took = false;
            for (int side = 0; side < 4; side++) {
                int sx = side == 0 ? -1 : side == 1 ? 1 : 0, sy = side == 2 ? -1 : side == 3 ? 1 : 0;
                if (cx + sx < 0 || cx + sx >= DesignFix.W || cy + sy < 0 || cy + sy >= DesignFix.H || game.what(cx + sx, cy + sy) == 0)
                    continue;
                took = true;
                specks.burst(px + BX + cx * CELL + 6f + sx * 6f, py + BY + cy * CELL + 6f + sy * 6f, 5, 1.2f, 1f, SPARK, 14, 1);
            }
            if (took)
                GuiSkin.play(SoundEvents.FIRECHARGE_USE, 1.9f, 0.25f);
        }
    }

    /** Nothing moves: looks for groups; none, and the pair is done with. */
    private void resolve() {
        if (fresh)
            sparks();
        stage = PuzzleMusic.stage(cleared, game.bodgesLeft(), game.params.bodges());
        danger = PuzzleMusic.danger(game.top());
        lines = game.mark();
        if (lines > 0) {
            phase = FLASH;
            wait = FLASH_TICKS;
            return;
        }
        recount();
        if (game.settle() == DesignFix.PLAYING) {
            // after a test run the pair that was in the air falls on, if the sheet left it room
            if (sent > 0 && samples[sent - 1] == DesignFix.RATTLE && game.fits(x, y, turn)) {
                phase = FALLING;
                landed = 0;
            } else
                next();
        } else
            finish();
    }

    private void clear() {
        int bodges = 0, riveted = 0;
        for (int cy = 0; cy < DesignFix.H; cy++)
            for (int cx = 0; cx < DesignFix.W; cx++)
                if (game.marked(cx, cy)) {
                    int what = game.what(cx, cy);
                    bodges += what == DesignFix.BODGE ? 1 : 0;
                    riveted += what == DesignFix.RIVETED ? 1 : 0;
                    specks.burst(px + BX + cx * CELL + CELL / 2f, py + BY + cy * CELL + CELL / 2f, what == DesignFix.BODGE ? 9 : 4, 1.5f, 1.8f,
                            what == DesignFix.RIVETED ? 0xFF6C737B : HUES[game.kind(cx, cy)], 22, 2);
                }
        game.clear(lines);
        cleared = true;
        recount();
        GuiSkin.note(SoundEvents.NOTE_BLOCK_BELL.value(), (float) Math.pow(2, CHIMES[Math.min(streak, CHIMES.length - 1)] / 12.0), 0.6f);
        GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.5f);
        if (bodges > 0)
            GuiSkin.play(SoundEvents.ANVIL_USE, Juice.climb(1.5f, streak), 0.25f);
        if (riveted > 0)
            GuiSkin.play(SoundEvents.CHAIN_BREAK, 0.8f, 0.9f);
        if (streak + lines > 1)
            juice.shake(2);
        streak += lines;
        phase = DROPPING;
        wait = 2;
    }

    /** The play is over, or stopped: its places go to the server, once. */
    private void finish() {
        if (reported)
            return;
        reported = true;
        phase = DONE;
        PuzzleMusic.end();
        hold = DONE_TICKS;
        doneAt = Util.getMillis();
        stop.active = test.active = false;
        ending = font.split(Component.translatable("gui.feedback.design_fix.end." + game.state()), RW);
        if (containerId != MinigameScreens.PRACTICE)
            MinigameScreens.report(containerId, java.util.Arrays.copyOf(samples, sent));
        int star = star();
        if (star >= 3) {
            GuiSkin.play(FSounds.FORGE_FANFARE.get(), 1f);
            for (int wave = 0; wave < 3; wave++)
                specks.burst(px + BX + 48f, py + 80, 24, 2.2f + wave * 1.2f, 3.4f, 0xFFD84A, 34, 2);
        } else if (star <= 1)
            GuiSkin.play(FSounds.FORGE_FAILURE.get(), 1f);
        else
            GuiSkin.play(SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
    }

    /** The final grade 0..4. */
    private int star() {
        float score = game.score();
        return score < 0.3f ? 0 : score < 0.55f ? 1 : score < 0.78f ? 2 : score < 0.92f ? 3 : 4;
    }

    @Override
    public void tick() {
        specks.tick(0.14f);
        PuzzleMusic.tick(stage, danger);
        trouble();
        juice.tick();
        if (rattling > 0 && --rattling % 3 == 0)
            juice.shake(3);
        if (phase == DONE) {
            if (--hold <= 0 && !opening.closing())
                opening.close();
            return;
        }
        if (paused())
            return;
        if (phase == FLASH) {
            if (--wait <= 0)
                clear();
        } else if (phase == DROPPING) {
            if (--wait <= 0) {
                wait = 2;
                if (!game.fall()) {
                    if (streak > 0)
                        GuiSkin.play(SoundEvents.METAL_PLACE, 1.6f, 0.3f);
                    resolve();
                }
            }
        } else
            fallTick();
    }

    /** The prototype giving way as the pile climbs, a step with each player the band loses: smoke, then sparks, then all but the sheet goes dark. */
    private void trouble() {
        int bad = PuzzleMusic.danger();
        heat += (bad - heat) * 0.25f;
        dark += ((bad >= 3 ? 1f : 0f) - dark) * 0.15f;
        fumes.tick(-0.03f);
        boolean still = ClientSettings.reduceMotion();
        var random = ThreadLocalRandom.current();
        rattleX = still || bad == 0 ? 0 : random.nextInt(-1, 2) * (bad + 1) / 2;
        rattleY = still || bad == 0 ? 0 : random.nextInt(-1, 2) * (bad + 1) / 2;
        if (still || bad == 0)
            return;
        float left = px + BX - 2, top = py + BY - 2, w = DesignFix.W * CELL + 4, h = DesignFix.H * CELL + 4;
        if (random.nextInt(4) < bad) {
            int grey = 0x50 + random.nextInt(0x40);
            fumes.spawn(px + RX + 4 + random.nextFloat() * 10f, py + BY + 2, random.nextFloat() * 0.6f - 0.3f, -0.4f, 0xFF000000 | grey * 0x010101, 24, 2);
            fumes.spawn(left + random.nextFloat() * w, top, random.nextFloat() * 0.6f - 0.3f, -0.3f, 0xFF000000 | grey * 0x010101, 20, 2);
        }
        if (bad >= 2 && random.nextInt(bad >= 3 ? 5 : 9) == 0)
            specks.burst(random.nextBoolean() ? left : left + w, top + random.nextFloat() * h, 6, 1.6f, 1.6f, random.nextInt(3) == 0 ? 0xFFFFFFFF : SPARK, 14, 1);
    }

    private void fallTick() {
        if (held != 0 && ++heldTicks >= REPEAT_AFTER && (heldTicks - REPEAT_AFTER) % REPEAT_EVERY == 0)
            shift(held);
        if (!game.fits(x, y + 1, turn)) {
            gravity = 0;
            if (++landed >= (hurried ? 3 : game.params.slideTicks()))
                set();
            return;
        }
        landed = 0;
        if (++gravity >= (hurried ? 1 : game.params.fallTicks(game.used()))) {
            gravity = 0;
            y++;
        }
    }

    // --- input ------------------------------------------------------------------------------------

    private static boolean is(KeyMapping mapping, int arrow, int key, int scan) {
        return key == arrow || mapping.matches(key, scan);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (opening.closing())
            return true;
        if (key == InputConstants.KEY_ESCAPE)
            return super.keyPressed(key, scan, modifiers);
        if (phase == DONE) {
            hold = 0;
            return true;
        }
        if (tutorial.showing()) {
            if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN)
                tutorial.click();
            return true;
        }
        var options = Minecraft.getInstance().options;
        int side = is(options.keyLeft, InputConstants.KEY_LEFT, key, scan) ? -1 : is(options.keyRight, InputConstants.KEY_RIGHT, key, scan) ? 1 : 0;
        if (side != 0) {
            // the system repeats a held key by itself; the screen keeps its own time
            if (held != side) {
                held = side;
                heldTicks = 0;
                if (phase == FALLING && !paused())
                    shift(side);
            }
            return true;
        }
        if (phase != FALLING || paused())
            return true;
        if (is(options.keyDown, InputConstants.KEY_DOWN, key, scan))
            hurried = true;
        else if (is(options.keyUp, InputConstants.KEY_UP, key, scan))
            turn(1);
        else if (key == InputConstants.KEY_Z)
            turn(3);
        else if (key == InputConstants.KEY_T)
            test();
        else if (options.keyJump.matches(key, scan)) {
            y = restingY();
            juice.shake(1);
            set();
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        var options = Minecraft.getInstance().options;
        if (held == -1 && is(options.keyLeft, InputConstants.KEY_LEFT, key, scan) || held == 1 && is(options.keyRight, InputConstants.KEY_RIGHT, key, scan))
            held = 0;
        if (is(options.keyDown, InputConstants.KEY_DOWN, key, scan))
            hurried = false;
        return super.keyReleased(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!opening.settled())
            return true;
        if (phase == DONE) {
            hold = 0;
            return true;
        }
        if (tutorial.click())
            return true;
        super.mouseClicked(mx, my, button);
        setFocused(null); // a focused button would take the jump key
        return true;
    }

    @Override
    public void onClose() {
        opening.close();
        PuzzleMusic.end();
    }

    @Override
    public void removed() {
        PuzzleMusic.end();
    }

    // --- the picture ------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            Minecraft.getInstance().setScreen(parent);
            return;
        }
        opening.render(g, width, height, px, py, PW, PH, 0f, () -> {
            SKIN.panel(g, px, py, PW, PH);
            g.drawString(font, title, px + 24, py + 9, SKIN.ink(), false);
            g.pose().pushPose();
            g.pose().translate(juice.dx(), juice.dy(), 0);
            sheet(g, px + BX, py + BY);
            g.pose().popPose();
            side(g, px + RX, py + BY);
            g.drawString(font, inked, px + BX, py + BY + DesignFix.H * CELL + 8, SKIN.ink(), false);
            super.render(g, mx, my, partial);
            fumes.draw(g, partial);
            specks.draw(g, partial);
            gloom(g);
            g.pose().pushPose();
            g.pose().translate(0, 0, 245); // over the dark, or it would be put out just when it matters
            alarm(g, px + BX - 3, py + BY - 3, DesignFix.W * CELL + 6, DesignFix.H * CELL + 6);
            g.pose().popPose();
            if (phase == DONE)
                GuiStyle.stamp(g, results[star()], px + BX + 48, py + 90, Util.getMillis() - doneAt, star() >= 3 ? GOOD : star() >= 2 ? MID : BAD);
            // items and the pair draw high, so the window goes over them
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            tutorial.draw(g, font, px + 14, py + 26, PW - 28, VEIL, INK, BAD, INK, FADED);
            g.pose().popPose();
        });
    }

    /** A red glow round the sheet that swells on the beat; steady under reduce motion. */
    private void alarm(GuiGraphics g, int x0, int y0, int w, int h) {
        if (heat < 0.05f)
            return;
        float strength = heat / 3f * (0.45f + 0.55f * (ClientSettings.reduceMotion() ? 0.5f : PuzzleMusic.pulse()));
        for (int ring = 0; ring < 9; ring++) {
            int alpha = (int) (230f * strength * (9 - ring) / 9f);
            if (alpha > 3) // an alpha near nothing draws solid
                g.renderOutline(x0 - ring, y0 - ring, w + ring * 2, h + ring * 2, alpha << 24 | 0xE02818);
        }
    }

    /** At the worst everything but the sheet and the pairs to come goes dark. */
    private void gloom(GuiGraphics g) {
        int alpha = (int) (0xB0 * dark);
        if (alpha <= 3)
            return;
        int ink = alpha << 24 | 0x080408, x0 = px + BX - 2, x1 = px + BX + DesignFix.W * CELL + 2, y0 = py + BY - 2, y1 = py + BY + DesignFix.H * CELL + 2;
        int n0 = py + BY + 24, n1 = py + BY + 40;
        g.pose().pushPose();
        g.pose().translate(0, 0, 240); // over the specimen's icon, under the how-to window
        g.fill(0, 0, width, y0, ink);
        g.fill(0, y1, width, height, ink);
        g.fill(0, y0, x0, y1, ink);
        g.fill(x1, y0, px + RX - 2, y1, ink);
        g.fill(px + RX - 2, y0, width, n0, ink);
        g.fill(px + RX - 2, n1, width, y1, ink);
        g.fill(px + RX + RW + 3, n0, width, n1, ink);
        g.pose().popPose();
    }

    private void sheet(GuiGraphics g, int x0, int y0) {
        int w = DesignFix.W * CELL, h = DesignFix.H * CELL;
        g.fill(x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, INK);
        g.fill(x0, y0, x0 + w, y0 + h, PAGE);
        for (int cy = 0; cy < DesignFix.H; cy++)
            for (int cx = 0; cx < DesignFix.W; cx++) {
                int part = game.part(cx, cy);
                if (part >= 0)
                    g.fill(x0 + cx * CELL, y0 + cy * CELL, x0 + (cx + 1) * CELL, y0 + (cy + 1) * CELL, (done[part] ? 0xA0000000 : 0x58000000) | tints[part]);
            }
        for (int i = 1; i < DesignFix.W; i++)
            g.fill(x0 + i * CELL, y0, x0 + i * CELL + 1, y0 + h, GRID);
        for (int i = 1; i < DesignFix.H; i++)
            g.fill(x0, y0 + i * CELL, x0 + w, y0 + i * CELL + 1, GRID);
        outlines(g, x0, y0);
        boolean flash = phase == FLASH && (ClientSettings.reduceMotion() || wait / 2 % 2 == 1);
        for (int cy = 0; cy < DesignFix.H; cy++)
            for (int cx = 0; cx < DesignFix.W; cx++) {
                int what = game.what(cx, cy);
                if (what == 0)
                    continue;
                int tx = x0 + cx * CELL, ty = y0 + cy * CELL;
                tile(g, game.kind(cx, cy), what, tx, ty);
                if (what == DesignFix.LOOSE && game.hangs(cx, cy))
                    grip(g, cx, cy, tx, ty);
                if (flash && game.marked(cx, cy))
                    g.fill(tx, ty, tx + CELL, ty + CELL, 0xB0FFFFFF);
            }
        if (phase != FALLING)
            return;
        int down = restingY(), place = DesignFix.place(x, down, turn);
        if (place != restOf) {
            game.preview(place, rest);
            restOf = place;
        }
        for (int half = 0; half < 2; half++) {
            int kind = game.half(game.used(), half), cx = DesignFix.halfX(x, turn, half), cy = DesignFix.halfY(y, turn, half);
            if (rest[half] != cy * DesignFix.W + cx) // where it ends up, solder run and all
                g.renderOutline(x0 + rest[half] % DesignFix.W * CELL + 1, y0 + rest[half] / DesignFix.W * CELL + 1, CELL - 2, CELL - 2, HUES[kind]);
        }
        for (int half = 0; half < 2; half++)
            tile(g, game.half(game.used(), half), half(turn, half), x0 + DesignFix.halfX(x, turn, half) * CELL, y0 + DesignFix.halfY(y, turn, half) * CELL);
    }

    /** The parts' outlines: thin until the part is fixed, then inked in. */
    private void outlines(GuiGraphics g, int x0, int y0) {
        for (int cy = 0; cy < DesignFix.H; cy++)
            for (int cx = 0; cx < DesignFix.W; cx++) {
                int part = game.part(cx, cy);
                if (part < 0)
                    continue;
                int tx = x0 + cx * CELL, ty = y0 + cy * CELL, thick = done[part] ? 2 : 1, ink = done[part] ? INK : 0x90403A30;
                if (cx == 0 || game.part(cx - 1, cy) != part)
                    g.fill(tx, ty, tx + thick, ty + CELL, ink);
                if (cx == DesignFix.W - 1 || game.part(cx + 1, cy) != part)
                    g.fill(tx + CELL - thick, ty, tx + CELL, ty + CELL, ink);
                if (cy == 0 || game.part(cx, cy - 1) != part)
                    g.fill(tx, ty, tx + CELL, ty + thick, ink);
                if (cy == DesignFix.H - 1 || game.part(cx, cy + 1) != part)
                    g.fill(tx, ty + CELL - thick, tx + CELL, ty + CELL, ink);
            }
    }

    /** Bright beads where a hanging weld or slimeball holds on. */
    private void grip(GuiGraphics g, int cx, int cy, int tx, int ty) {
        int bead = game.kind(cx, cy) == DesignFix.SLIME ? 0xFFB8F0A0 : SPARK;
        if (cx > 0 && game.what(cx - 1, cy) != 0)
            g.fill(tx - 1, ty + 3, tx + 1, ty + 9, bead);
        if (cx < DesignFix.W - 1 && game.what(cx + 1, cy) != 0)
            g.fill(tx + CELL - 1, ty + 3, tx + CELL + 1, ty + 9, bead);
        if (cy > 0 && game.what(cx, cy - 1) != 0)
            g.fill(tx + 3, ty - 1, tx + 9, ty + 1, bead);
    }

    /** What half {@code half} of a pair at a turn is drawn as. */
    private static int half(int turn, int half) {
        int first = switch (turn) {
            case 0 -> DesignFix.TO_RIGHT;
            case 1 -> DesignFix.TO_BELOW;
            case 2 -> DesignFix.TO_LEFT;
            default -> DesignFix.TO_ABOVE;
        };
        return half == 0 ? first : first ^ 1;
    }

    private static void tile(GuiGraphics g, int kind, int what, int x, int y) {
        if (kind == DesignFix.SLIME) {
            g.fill(x, y, x + CELL, y + CELL, 0xFF2F5A2A);
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xFF9ADB84);
            g.pose().pushPose();
            g.pose().translate(x + 1, y + 1, -100);
            g.pose().scale(0.625f, 0.625f, 1f);
            g.renderItem(SLIMEBALL, 0, 0);
            g.pose().popPose();
            return;
        }
        g.blit(TILES, x, y, kind * CELL, (what - 1) * CELL, CELL, CELL, TW, TH);
    }

    /** Beside the sheet: what is being written up, the next pair, what clears what with the bodges left, and the keys or how it ended. */
    private void side(GuiGraphics g, int x0, int y0) {
        SKIN.slot(g, x0, y0);
        g.renderItem(specimen, x0 + 1 + rattleX, y0 + 1 + rattleY);
        for (int i = 0; i < Math.min(2, name.size()); i++)
            g.drawString(font, name.get(i), x0 + 23, y0 + (name.size() > 1 ? 0 : 5) + i * 10, SKIN.ink(), false);
        g.drawString(font, Component.translatable("gui.feedback.design_fix.next"), x0, y0 + 28, SKIN.ink(), false);
        int from = game.used() + (phase == DONE || phase == DROPPING || phase == FLASH ? 0 : 1);
        for (int i = 0; i < game.params.ahead() && phase != DONE && from + i < game.params.pairs(); i++) {
            tile(g, game.half(from + i, 0), DesignFix.TO_RIGHT, x0 + 27 + i * 26, y0 + 26);
            tile(g, game.half(from + i, 1), DesignFix.TO_LEFT, x0 + 27 + i * 26 + CELL, y0 + 26);
        }
        g.fill(x0, y0 + 43, x0 + RW, y0 + 89, INK);
        g.fill(x0 + 1, y0 + 44, x0 + RW - 1, y0 + 88, PAGE);
        for (int k = 0; k < DesignFix.KINDS; k++) {
            int ty = y0 + 46 + k * 14;
            tile(g, k, DesignFix.LOOSE, x0 + 5, ty);
            g.drawString(font, Component.translatable("gui.feedback.design_fix.fixes"), x0 + 22, ty + 2, INK, false);
            tile(g, k, DesignFix.BODGE, x0 + 60, ty);
            g.drawString(font, counts[k], x0 + 80, ty + 2, game.left[k] == 0 ? FADED : INK, false);
        }
        g.drawString(font, pairs, x0, y0 + 93, SKIN.ink(), false);
        if (phase == DONE) {
            for (int i = 0; i < ending.size(); i++)
                g.drawString(font, ending.get(i), x0, y0 + 106 + i * 10, SKIN.ink(), false);
            stars(g, x0, y0 + 130);
        } else
            for (int i = 0; i < keys.length; i++)
                g.drawString(font, keys[i], x0, y0 + 105 + i * 10, SKIN.ink(), false);
    }

    /** Five diamonds, lit by the final grade (one to five). */
    private void stars(GuiGraphics g, int x0, int y0) {
        int lit = star() + 1;
        for (int i = 0; i < 5; i++) {
            int cx = x0 + i * 10 + 4;
            int colour = i < lit ? 0xFFF0C040 : 0xFF2A2D32;
            for (int r = -3; r <= 3; r++)
                g.fill(cx - (4 - Math.abs(r)) + 1, y0 + 4 + r, cx + (4 - Math.abs(r)), y0 + 5 + r, colour);
        }
    }
}
