// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.soundgoodizerfan.feedback.client.screen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.client.hud.FightPips;
import io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillBuyPayload;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillPools;
import io.github.soundgoodizerfan.feedback.combat.skill.Style;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Styles;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.StyleHue;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitCasts;

import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The combat skill screen, opened with K: the ladders fill the window, and the rest floats over them: the points and a tab per half (defence and
 * offence) at the top, the five cast slots and three modifier sockets at the bottom. A half's four styles are ladders that climb from one centre
 * at the foot, each in its own hue with its name, level and what it is to the player (main style, side pick, closed) under its first rung; what the
 * cap has shut is dimmed. A rung is a level: a small numbered circle where it raises an attribute alone, larger with an icon where it also teaches
 * something (a cast is a square, a modifier a diamond, a skill that is always on a circle), and the slots that take them have the same shapes. A
 * rung's ring and glyph say its state (* learned, + ready, ! too dear, - locked); the fight states a skill needs are chips on its left, those it
 * leaves are chips on its right. A rung shows its name only under the pointer, with arcs to the skills it feeds and from those that feed it. A
 * click slides a panel in from the right that tells all of it; its button buys the style's next level, whichever rung is picked, or equips a
 * learned modifier. Casts from gear that no style gives sit in a "Worn gear" panel on the left. Slots fill by click, by the cast keys or by
 * dragging. The server decides every purchase and every slot; this only asks and draws what the {@link CastState} says.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class StyleScreen extends Screen {

    public static final KeyMapping KEY = new KeyMapping("key.feedback.skills", InputConstants.KEY_K, "key.categories.feedback");

    /** The bands at the top and bottom that float over the ladders: tabs and points, slots and sockets. */
    private static final int TOP = 26, BAR_H = 46, RH = 24, WORN_W = 116, MARGIN = 10, CHIP = 10, TITLE_H = 14;
    /**
     * The widest a style's column, how far a rung stands off its middle (they zigzag), the least and most a rung climbs, the height of the first
     * rung over the centre (the name plates are in it), how far up a branch bends, and the room over the top rung and under the centre.
     */
    private static final int COL_MAX = 110, ZIG = 17, TIER_MIN = 17, TIER_MAX = 30, HUB_TIER = 60, BEND = 44, HEADROOM = TOP + 14, FOOTROOM = BAR_H + 22;
    /** The details panel: its width, its big icon's, and the space round its text. */
    private static final int PANEL_W = 190, BIG = 48, PAD = 9;
    /** The pop-in on a tab switch, in ms: from the first node out to the last, one node's own pop, and the least between two sounds. */
    private static final int POP_SPREAD = 420, POP_MS = 180, POP_GAP = 40;
    /** Orb shapes: what a node is, and what a slot takes. */
    private static final int ROUND = 0, SQUARE = 1, DIAMOND = 2;
    private static final int CAST_W = 26, SOCK_W = 38, SLOT_R = 10, MOD_R = 15, ABOUT_W = 130, SLOTS = CastState.SLOTS, SOCKETS = Modifier.Slot.values().length;
    private static final GuiSkin SKIN = GuiSkin.GLASS;

    private enum State { OWNED, BUYABLE, SHORT, LOCKED }

    /**
     * One rung, or one worn cast ({@code style} null, {@code level} 0, {@code key} {@code worn/<cast>}). {@code x} and {@code y} are the orb's
     * centre in content space and {@code r} its radius; {@code parent} is the row index of the rung under it, or -1; {@code skill} is what it
     * teaches, or null; {@code label} is a worn cast's name cut to its panel; {@code hue} is its style's accent.
     */
    private record Row(String key, Style style, int level, Style.Skill skill, String cast, Modifier mod, Component name, String[] label, int x, int y, int r, int shape,
            int parent, List<FightState> needs, List<FightState> leaves, ResourceLocation tex, int side, int hue) {
    }

    /** The name plate under a style's first rung: {@code root} is the root's row, {@code lines} its name and standing, {@code tip} the whole of it. */
    private record Arm(int root, String[] lines, int w, List<FormattedCharSequence> tip) {
    }

    /** One line of the details panel, {@code gap} pixels under the last, with a fight state's chip before it or null. */
    private record Line(FormattedCharSequence text, int colour, FightState chip, int gap) {
    }

    /** One mote of a purchase burst, in content coordinates. */
    private record Spark(float x, float y, float vx, float vy, long born) {
    }

    private final Opening opening = new Opening(SKIN);
    private final GuiStyle.Scroll scroll = new GuiStyle.Scroll();
    private final Map<String, Integer> iconSide = new HashMap<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final Random fx = new Random();

    /** The half shown, by its ordinal. */
    private int tab;
    /** The screen's hue: eased toward the colour of the half's main style, so switching tabs washes from one to the next. */
    private float[] tint;
    private int tintGoal = SKIN.accent();
    private long tintAt;

    // layout: rebuilt only when the tab, the window, the styles or the worn casts change
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>();
    /** Whether the columns are too narrow for chips beside the orbs: they sit on its lower corners instead. */
    private boolean tight;
    private int wornFrom, lastW, lastH, ticks;
    private boolean layoutDirty = true;
    /** The next layout opens at the foot of the ladders. */
    private boolean toRoot = true;
    private List<Style> lastStyles = List.of();
    private List<String> worn = List.of();
    /** Per row: the rows it feeds and the rows that feed it, through the fight states. */
    private int[][] feeds = new int[0][], fedBy = new int[0][];
    private State[] st = new State[0];
    /** Per row: whether the cap has shut it, so only a respec opens it. */
    private boolean[] shut = new boolean[0];
    private final List<Arm> arms = new ArrayList<>();
    /** Where the centre the ladders climb from is in content space. */
    private int hubX, hubY;
    /** How wide one style's column is, for its name plate. */
    private int columnW;
    private SkillPools shown = SkillPools.EMPTY;

    // the bar
    private final int[] slotCx = new int[SLOTS + SOCKETS];
    private final String[] slotLabel = new String[SLOTS + SOCKETS], slotMove = new String[SLOTS + SOCKETS];
    private final ResourceLocation[] slotTex = new ResourceLocation[SLOTS + SOCKETS];
    private final int[] slotSide = new int[SLOTS + SOCKETS];
    private final Component[] slotTip = new Component[SLOTS + SOCKETS];
    private List<String> lastSlots = List.of(), lastMods = List.of();
    /** How many slots show: the modifier sockets only once some style has a modifier to put there. */
    private int cells = SLOTS;
    /** The half's rule, wrapped, in the bottom left corner. */
    private List<FormattedCharSequence> about = List.of();

    // the details panel
    private final List<Line> info = new ArrayList<>();
    private List<FormattedCharSequence> infoName = List.of();
    private String infoKind = "";
    private final GuiStyle.Scroll infoScroll = new GuiStyle.Scroll();
    /** The panel's one button (Learn, Equip), drawn with it, or null. */
    private AbstractWidget act;
    /** How far out the panel is (0 to 1), and how far the ladders have moved left to keep the picked rung clear of it. */
    private float slide, shift, shiftTo;
    private long easedAt;

    // picking and dragging
    private String picked;
    private int pickedIdx = -1;
    /** Whether the pick is an owned cast that the next click on a cast slot puts there. */
    private boolean armed;
    private int pressRow = -1, dragRow = -1;
    private double pressX, pressY;
    /** The row the panel tells of: the picked one, and the last picked while the panel slides away. */
    private int infoIdx = -1;
    private final String[] hoverName = new String[1];
    private String wornTitle = "";
    private String flashKey;
    private long flashAt;
    /** When the last tab switch began to pop its nodes in (0 for none), when the last pop sounded, and how many nodes were out by then. */
    private long popAt, popSounded;
    private int popped;
    /** The pointer in the space the chips being drawn are in (off the screen where they cannot be pointed at), and the chip found under it this frame. */
    private int chipMx, chipMy;
    private FightState overChip;
    /** What the chip under the pointer says of its node ("Needs pinned"), or null in the panel, which says it beside the chip. */
    private Component overChipSays;

    private StyleScreen() {
        super(Component.translatable("screen.feedback.skills"));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (KEY.consumeClick())
            if (mc.player != null && mc.screen == null)
                open();
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new StyleScreen());
    }

    // --- data -------------------------------------------------------------------------------

    private List<Style> styles() {
        return Styles.get().styles();
    }

    private Style.Half shownHalf() {
        return Style.Half.values()[tab];
    }

    private SkillPools pools() {
        return SkillPools.of(Minecraft.getInstance().player);
    }

    private static Component styleName(String id) {
        return Component.translatableWithFallback("skill.feedback.style." + id, id);
    }

    /** What a rung is called: what it teaches, else its attribute. */
    private static Component rungName(Style.Level l) {
        return l.skill().map(k -> (Component) Component.literal(moveName(k.id())))
                .or(() -> l.modifier().map(m -> Component.translatable("skill.feedback.modifier." + m.getSerializedName())))
                .orElseGet(() -> Component.translatable("skill.feedback.stat." + l.stat().getSerializedName()));
    }

    private static Component stateName(FightState s) {
        return Component.translatable("fight_state.feedback." + s.getSerializedName());
    }

    /** The move's name, or its id until the lang has one. */
    private static String moveName(String move) {
        return Component.translatableWithFallback("skill.feedback.move." + move, move).getString();
    }

    /** The casts the player can use that no learned level gives: worn rings, bangles and exo modules. */
    private List<String> wornCasts() {
        var p = minecraft.player;
        SkillPools pl = pools();
        List<String> out = new ArrayList<>();
        for (Casts.Cast c : Casts.ALL) {
            boolean bought = false;
            for (Styles.Unlocker u : Styles.get().unlockers(c.id()))
                bought |= pl.level(u.style()) >= u.level();
            if (!bought && Skills.owned(p, c.id()))
                out.add(c.id());
        }
        for (String id : JewelCasts.owned(p))
            if (Casts.find(id) != null && !out.contains(id))
                out.add(id);
        for (String id : SuitCasts.owned(p))
            if (!out.contains(id))
                out.add(id);
        return out;
    }

    /** Why the cap has shut level {@code n} of {@code t}, so only a respec opens it; {@code NONE} if it has not. */
    private Skills.Refusal cap(Style t, int n) {
        SkillPools p = pools();
        if (p.level(t) == 0 && Skills.refusal(p, t) == Skills.Refusal.HALF_FULL)
            return Skills.Refusal.HALF_FULL;
        return n > Style.SIDE_LEVEL && Skills.main(p, t.half()).filter(m -> !m.style().equals(t.style())).isPresent() ? Skills.Refusal.MAIN_TAKEN : Skills.Refusal.NONE;
    }

    private State state(Style t, int n) {
        int have = pools().level(t);
        if (n <= have)
            return State.OWNED;
        if (n > have + 1 || cap(t, n) != Skills.Refusal.NONE)
            return State.LOCKED;
        return Skills.refusal(pools(), t) == Skills.Refusal.NONE ? State.BUYABLE : State.SHORT;
    }

    /** The marker that says the state without colour: learned, ready, too dear, out of reach. */
    private static String glyph(State s) {
        return switch (s) {
            case OWNED -> "*";
            case BUYABLE -> "+";
            case SHORT -> "!";
            case LOCKED -> "-";
        };
    }

    private Component statusText(Style t, int n, State s) {
        return switch (s) {
            case OWNED -> Component.translatable("screen.feedback.skills.owned");
            case LOCKED -> switch (cap(t, n)) {
                case HALF_FULL -> Component.translatable("screen.feedback.skills.half_full", Style.STYLES_PER_HALF, halfName(t.half()));
                case MAIN_TAKEN -> Component.translatable("screen.feedback.skills.main_taken", styleName(Skills.main(pools(), t.half()).orElse(t).style()));
                default -> Component.translatable("screen.feedback.skills.needs", n - 1);
            };
            case SHORT -> Component.translatable("screen.feedback.skills.short");
            case BUYABLE -> Component.translatable("screen.feedback.skills.ready");
        };
    }

    private static Component halfName(Style.Half half) {
        return Component.translatable("screen.feedback.skills.half." + half.getSerializedName());
    }

    /** What the player has made of {@code t} in one word: {@code main}, {@code side}, {@code closed}, or {@code open} while it may still be any. */
    private String place(Style t) {
        if (cap(t, 1) == Skills.Refusal.HALF_FULL)
            return "closed";
        return Skills.main(pools(), t.half()).map(m -> m.style().equals(t.style()) ? "main" : "side").orElse("open");
    }

    /** {@link #place} of {@code t}, told in full. */
    private Component standing(Style t) {
        String place = place(t), key = "screen.feedback.skills.standing." + place;
        return switch (place) {
            case "closed" -> Component.translatable(key, Style.STYLES_PER_HALF, halfName(t.half()));
            case "side" -> Component.translatable(key, Style.SIDE_LEVEL);
            case "open" -> Component.translatable(key, Style.SIDE_LEVEL, halfName(t.half()));
            default -> Component.translatable(key, halfName(t.half()));
        };
    }

    // --- layout -----------------------------------------------------------------------------

    /** {@code s}, cut with an ellipsis to {@code w} pixels. */
    private String fit(String s, int w) {
        if (font.width(s) <= w)
            return s;
        return font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "...";
    }

    private int icon(String id) {
        return iconSide.computeIfAbsent(id, k -> {
            var res = Minecraft.getInstance().getResourceManager().getResource(Feedback.id("textures/gui/skill/" + k + ".png"));
            if (res.isEmpty())
                return 0;
            try (var in = res.get().open(); var img = NativeImage.read(in)) {
                return img.getWidth();
            } catch (IOException e) {
                return 0;
            }
        });
    }

    private ResourceLocation tex(String name) {
        return icon(name) > 0 ? Feedback.id("textures/gui/skill/" + name + ".png") : null;
    }

    /** {@code name} in at most two lines of {@code w} pixels, broken between words. */
    private String[] label(String name, int w) {
        String[] words = name.split(" ");
        String top = words[0];
        int i = 1;
        while (i < words.length && font.width(top + " " + words[i]) <= w)
            top += " " + words[i++];
        String rest = String.join(" ", Arrays.copyOfRange(words, i, words.length));
        return rest.isEmpty() ? new String[]{fit(top, w)} : new String[]{fit(top, w), fit(rest, w)};
    }

    private static final String[] NO_LABEL = {};

    private void relayout() {
        layoutDirty = false;
        pressRow = dragRow = infoIdx = -1; // row indices from the old layout
        toRoot |= width != lastW || height != lastH;
        lastW = width;
        lastH = height;
        lastStyles = styles();
        rows.clear();
        index.clear();
        cells = styles().stream().flatMap(o -> o.levels().stream()).anyMatch(l -> l.modifier().isPresent()) ? SLOTS + SOCKETS : SLOTS;
        int slotsW = SLOTS * CAST_W + (cells > SLOTS ? 8 + SOCKETS * SOCK_W : 0), slotsLeft = (width - slotsW) / 2;
        int aboutW = Math.min(ABOUT_W, slotsLeft - 2 * MARGIN); // no room beside the slots: the name plates' tooltips say the rule too
        about = aboutW < 60 ? List.of() : font.split(Component.translatable("screen.feedback.skills.rule." + shownHalf().getSerializedName()), aboutW);
        int x = slotsLeft;
        for (int i = 0; i < cells; i++) {
            if (i == SLOTS)
                x += 8;
            int cell = i < SLOTS ? CAST_W : SOCK_W;
            slotCx[i] = x + cell / 2;
            x += cell;
            slotLabel[i] = fit(i < SLOTS ? CombatKeys.castLabel(i).getString() : socketName(Modifier.Slot.values()[i - SLOTS]).getString(), cell - 2);
        }
        if (styles().isEmpty()) {
            scroll.setMax(0);
            return;
        }
        List<Style> four = styles().stream().filter(t -> t.half() == shownHalf()).toList();
        int left = MARGIN + (worn.isEmpty() ? 0 : WORN_W + MARGIN), room = width - left - MARGIN, avail = height - HEADROOM - FOOTROOM;
        float col = Math.min(COL_MAX, room / (float) Math.max(1, four.size())), step = Mth.clamp((avail - HUB_TIER) / (Style.LEVELS - 1f), TIER_MIN, TIER_MAX);
        int ladderH = Math.round(HUB_TIER + (Style.LEVELS - 1) * step) + HEADROOM + FOOTROOM, wornH = worn.isEmpty() ? 0 : TOP + TITLE_H + worn.size() * RH + 2 * MARGIN + 6 + BAR_H;
        int contentH = Math.max(height, Math.max(ladderH, wornH)), ground = contentH - FOOTROOM - Math.max(0, (height - ladderH) / 2);
        tight = col < 2 * (ZIG + 11 + 2 * CHIP);
        int zig = Math.min(ZIG, Math.round(col / 4)); // in a narrow column the rungs of neighbours would meet
        columnW = Math.round(col);
        hubX = Math.round(left + room / 2f);
        hubY = ground;
        for (int k = 0; k < four.size(); k++) {
            Style t = four.get(k);
            float mid = left + room / 2f + (k - (four.size() - 1) / 2f) * col;
            int hue = mix(SKIN.accent(), StyleHue.of(t.style()), 0.85f);
            for (int n = 1; n <= Style.LEVELS; n++) {
                Style.Level l = t.level(n);
                Style.Skill skill = l.skill().orElse(null);
                Modifier mod = l.modifier().orElse(null);
                String cast = skill != null && Casts.find(skill.id()) != null ? skill.id() : null, icon = skill != null ? skill.id() : mod != null ? mod.getSerializedName() : "";
                rows.add(new Row(t.style() + "/" + n, t, n, skill, cast, mod, rungName(l), NO_LABEL,
                        Math.round(mid + (n % 2 == 0 ? zig : -zig)), Math.round(ground - HUB_TIER - (n - 1) * step),
                        mod != null ? MOD_R : cast != null ? 10 : skill != null ? 10 : 7, mod != null ? DIAMOND : cast != null ? SQUARE : ROUND,
                        n == 1 ? -1 : rows.size() - 1, skill == null ? List.of() : skill.needs(), skill == null ? List.of() : skill.leaves(), icon.isEmpty() ? null : tex(icon), icon.isEmpty() ? 0 : icon(icon), hue));
            }
        }
        wornFrom = rows.size();
        wornTitle = Component.translatable("screen.feedback.skills.worn").getString();
        for (int i = 0; i < worn.size(); i++) {
            String id = worn.get(i);
            Component name = Component.literal(moveName(id));
            rows.add(new Row("worn/" + id, null, 0, null, id, null, name, label(name.getString(), WORN_W - 36), MARGIN + 16,
                    TOP + MARGIN + TITLE_H + 3 + i * RH + RH / 2, 9, SQUARE, -1, List.of(), List.of(), tex(id), icon(id), SKIN.accent()));
        }
        for (int i = 0; i < rows.size(); i++)
            index.put(rows.get(i).key(), i);
        scroll.setMax(contentH - height);
        if (toRoot) {
            scroll.snap(contentH - height);
            toRoot = false;
        }
        // the links: a row feeds every row that needs a state it leaves
        feeds = new int[rows.size()][];
        fedBy = new int[rows.size()][];
        List<Integer> out = new ArrayList<>(), in = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            out.clear();
            in.clear();
            for (int j = 0; j < rows.size(); j++) {
                if (i != j && shared(rows.get(i), rows.get(j)) != null)
                    out.add(j);
                if (i != j && shared(rows.get(j), rows.get(i)) != null)
                    in.add(j);
            }
            feeds[i] = out.stream().mapToInt(Integer::intValue).toArray();
            fedBy[i] = in.stream().mapToInt(Integer::intValue).toArray();
        }
        pickedIdx = picked == null ? -1 : index.getOrDefault(picked, -1);
        infoIdx = pickedIdx;
        aside();
        refreshState();
    }

    /** The state {@code from} leaves that {@code to} needs, or null. */
    private static FightState shared(Row from, Row to) {
        for (FightState s : from.leaves())
            if (to.needs().contains(s))
                return s;
        return null;
    }

    private static Component socketName(Modifier.Slot slot) {
        return Component.translatable("screen.feedback.skills.socket." + slot.name().toLowerCase(Locale.ROOT));
    }

    private void refreshState() {
        shown = pools();
        st = new State[rows.size()];
        shut = new boolean[rows.size()];
        arms.clear();
        for (int i = 0; i < st.length; i++) {
            Row r = rows.get(i);
            st[i] = r.style() == null ? State.OWNED : state(r.style(), r.level());
            if (r.style() == null)
                continue;
            shut[i] = st[i] != State.OWNED && cap(r.style(), r.level()) != Skills.Refusal.NONE;
            if (r.parent() >= 0)
                continue;
            String name = styleName(r.style().style()).getString(), place = place(r.style());
            int level = shown.level(r.style());
            String under = place.equals("open") ? "" : Component.translatable("screen.feedback.skills.place." + place).getString();
            String[] lines = under.isEmpty() ? new String[]{level == 0 ? name : name + " " + level} : new String[]{level == 0 ? name : name + " " + level, under};
            for (int k = 0; k < lines.length; k++)
                lines[k] = fit(lines[k], columnW - 6);
            List<FormattedCharSequence> tip = new ArrayList<>(font.split(Component.translatableWithFallback("skill.feedback.style." + r.style().style() + ".desc", ""), 200));
            tip.addAll(font.split(standing(r.style()), 200));
            arms.add(new Arm(i, lines, Arrays.stream(lines).mapToInt(font::width).max().orElse(0), tip));
        }
        refreshSlots();
        buildInfo();
        tintGoal = Skills.main(shown, shownHalf()).map(m -> StyleHue.of(m.style())).orElse(SKIN.accent());
    }

    /** What sits in each cast slot and socket, with its icon and tooltip. */
    private void refreshSlots() {
        CastState cs = CastState.of(minecraft.player);
        lastSlots = cs.slots();
        lastMods = cs.modifiers();
        for (int i = 0; i < cells; i++) {
            boolean sock = i >= SLOTS;
            String what = sock ? cs.modifier(Modifier.Slot.values()[i - SLOTS]) : cs.slots().get(i);
            slotMove[i] = what;
            String icon = what.isEmpty() ? null : what;
            slotTex[i] = icon == null ? null : tex(icon);
            slotSide[i] = icon == null ? 0 : icon(icon);
            Component label = Component.literal(slotLabel[i] == null ? "" : slotLabel[i]);
            Component name = what.isEmpty() ? Component.translatable("screen.feedback.skills.equip.empty")
                    : sock ? Component.translatableWithFallback("skill.feedback.modifier." + what, what) : Component.literal(moveName(what));
            slotTip[i] = Component.empty().append(label).append(": ").append(name);
        }
    }

    // --- info -------------------------------------------------------------------------------

    /** Adds {@code c} to the panel, wrapped, {@code gap} pixels under what is there; {@code chip} stands before its first line. */
    private void line(Component c, int colour, FightState chip, int gap) {
        for (FormattedCharSequence s : font.split(c, PANEL_W - 2 * PAD - 4 - (chip == null ? 0 : CHIP + 5))) {
            info.add(new Line(s, colour, chip, gap));
            gap = 0;
            chip = null;
        }
    }

    /** The panel's text for the row it tells of: what it is, what it costs, what it needs and leaves, and what it does. */
    private void buildInfo() {
        info.clear();
        if (infoIdx < 0 || infoIdx >= rows.size())
            return;
        Row r = rows.get(infoIdx);
        var c = r.cast() == null ? null : Casts.find(r.cast());
        infoName = font.split(r.name(), PANEL_W - 2 * PAD - BIG - 8);
        String kind = "screen.feedback.skills.kind." + (r.mod() != null ? "modifier" : r.cast() != null ? "cast" : r.skill() == null ? "stat" : "passive");
        infoKind = (r.style() == null ? wornTitle : Component.translatable("screen.feedback.skills.level", styleName(r.style().style()), r.level()).getString())
                + ", " + Component.translatable(kind).getString();
        Component desc = r.mod() != null ? Component.translatable("skill.feedback.modifier." + r.mod().getSerializedName() + ".desc")
                : r.cast() != null || r.skill() != null ? Component.translatableWithFallback("skill.feedback.move." + (r.cast() != null ? r.cast() : r.skill().id()) + ".desc", "") : Component.empty();
        if (r.style() != null) {
            State s = st[infoIdx];
            line(statusText(r.style(), r.level(), s), s == State.SHORT || s == State.LOCKED ? SKIN.warn() : r.hue(), null, 0);
            if (r.mod() != null)
                line(Component.translatable("screen.feedback.skills.socket", socketName(r.mod().slot)), SKIN.dim(), null, 0);
        }
        if (c != null) {
            if (c.cost() > 0)
                line(Component.translatable("screen.feedback.skills.equip.stamina", Math.round(c.cost())), SKIN.dim(), null, 0);
            if (r.skill() != null && c.rearms())
                line(Component.translatable("screen.feedback.skills.rearm." + r.skill().rearm().getSerializedName()), SKIN.dim(), null, 0);
            var gear = CombatGear.granting(minecraft.player, Feedback.id(r.cast()));
            if (!gear.isEmpty())
                line(Component.translatable("screen.feedback.skills.equip.gear", gear.getHoverName()), SKIN.dim(), null, 0);
            int in = lastSlots.indexOf(r.cast());
            if (in >= 0)
                line(Component.translatable("screen.feedback.skills.equip.in", CombatKeys.castLabel(in)), SKIN.dim(), null, 0);
        }
        if (r.skill() != null)
            r.skill().needsFeature().ifPresent(f -> line(Component.translatable("screen.feedback.skills.needs_feature",
                    Component.translatableWithFallback("feature.feedback." + f, f)), SKIN.dim(), null, 0));
        for (int i = 0; i < r.needs().size(); i++)
            line(i > 0 ? Component.translatable("screen.feedback.skills.combo.or_else", stateName(r.needs().get(i)))
                    : Component.translatable(r.skill().consumes() ? "screen.feedback.skills.combo.uses" : "screen.feedback.skills.combo.needs", stateName(r.needs().get(i))),
                    SKIN.ink(), r.needs().get(i), i == 0 ? 5 : 2);
        for (int i = 0; i < r.leaves().size(); i++)
            line(Component.translatable("screen.feedback.skills.combo.leaves", stateName(r.leaves().get(i))), SKIN.ink(), r.leaves().get(i), i == 0 ? 5 : 2);
        if (!desc.getString().isEmpty())
            line(desc, SKIN.ink(), null, 7);
        if (r.style() != null) {
            Style.Level l = r.style().level(r.level());
            String stat = "skill.feedback.stat." + l.stat().getSerializedName();
            float have = Stats.of(minecraft.player, l.stat());
            if (r.skill() != null || r.mod() != null)
                line(Component.translatable("screen.feedback.skills.also", Component.translatable(stat)), r.hue(), null, 7);
            line(Component.translatable(stat + ".desc", l.stat().figure(l.amount())), SKIN.ink(), null, r.skill() != null || r.mod() != null ? 0 : 7);
            line(Component.translatable("screen.feedback.skills.total", l.stat().figure(have)), SKIN.dim(), null, 2);
        }
        if (c != null && st[infoIdx] == State.OWNED)
            line(Component.translatable("screen.feedback.skills.hint"), SKIN.dim(), null, 7);
        int h = 0;
        for (Line l : info)
            h += l.gap() + 10;
        infoScroll.setMax(h - bodyH());
    }

    /** Whether the window has room for a panel of its full height beside the tabs and the slots. */
    private boolean roomy() {
        return width - PANEL_W >= width / 2 + 129;
    }

    private int panelTop() {
        return roomy() ? 0 : TOP;
    }

    private int panelH() {
        return (roomy() ? height : height - BAR_H) - panelTop();
    }

    /** The height of the panel's text: under its head and over its button. */
    private int bodyH() {
        return panelH() - bodyTop() - 28;
    }

    private static int bodyTop() {
        return PAD + BIG + 10;
    }

    /** Opens the panel on row {@code i}, or shuts it with -1. */
    private void pick(int i) {
        pickedIdx = i;
        picked = i < 0 ? null : rows.get(i).key();
        armed = i >= 0 && rows.get(i).cast() != null && st[i] == State.OWNED;
        if (i >= 0) {
            infoIdx = i;
            buildInfo();
            infoScroll.snap(0);
        }
        aside();
        rebuildWidgets();
    }

    /** Moves the ladders as little as keeps the picked rung clear of the panel, and back once nothing is picked. */
    private void aside() {
        if (pickedIdx < 0)
            shiftTo = 0;
        else if (pickedIdx < wornFrom) {
            int x = rows.get(pickedIdx).x();
            shiftTo = Mth.clamp(shiftTo, Math.max(0, x - (width - PANEL_W - 36)), Math.max(0, x - 30));
        }
    }

    // --- widgets ----------------------------------------------------------------------------

    @Override
    protected void init() {
        opening.start();
        List<String> wearing = wornCasts();
        layoutDirty |= !wearing.equals(worn);
        worn = wearing;
        if (layoutDirty || width != lastW || height != lastH)
            relayout();
        act = null;
        if (styles().isEmpty()) {
            addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), width / 2 - 30, height / 2 + 20, 60, 14));
            return;
        }
        tabs();
        if (pickedIdx >= 0) {
            Row r = rows.get(pickedIdx);
            int bx = width - PANEL_W + PAD, by = panelTop() + panelH() - 22, bw = PANEL_W - 2 * PAD;
            if (r.mod() != null && st[pickedIdx] == State.OWNED) {
                boolean in = lastMods.contains(r.mod().getSerializedName());
                act = GuiStyle.primary(SKIN, Component.translatable(in ? "screen.feedback.skills.unequip" : "screen.feedback.skills.equip_button"),
                        b -> PacketDistributor.sendToServer(new CastPayloads.Equip(r.mod().slot.ordinal(), in ? "" : r.mod().getSerializedName())),
                        bx, by, bw, 14, FSounds.UI_STAMP);
            } else if (r.style() != null && pools().level(r.style()) < Style.LEVELS) {
                int next = pools().level(r.style()) + 1; // whichever rung is picked, the one that can be bought is the next
                act = GuiStyle.primary(SKIN, Component.translatable("screen.feedback.skills.buy", next, SkillTuning.cost(next)),
                        b -> PacketDistributor.sendToServer(new SkillBuyPayload(r.style().style(), next)), bx, by, bw, 14, FSounds.UI_STAMP);
                act.active = Skills.refusal(pools(), r.style()) == Skills.Refusal.NONE;
            }
            if (act != null)
                addWidget(act); // the panel draws it
        }
    }

    /** A tab per half; one with learned levels shows how many. */
    private void tabs() {
        List<Component> labels = new ArrayList<>();
        for (Style.Half half : Style.Half.values()) {
            int n = styles().stream().filter(t -> t.half() == half).mapToInt(t -> pools().level(t)).sum();
            labels.add(n == 0 ? halfName(half) : Component.empty().append(halfName(half)).append(" " + n));
        }
        int w = Math.min(width - 24, 250);
        addRenderableWidget(GuiStyle.tabs(SKIN, (width - w) / 2, 6, w, 14, labels, () -> tab, i -> {
            tab = i;
            picked = null;
            pickedIdx = -1;
            armed = false;
            layoutDirty = toRoot = true;
            popAt = ClientSettings.reduceMotion() ? 0 : Util.getMillis();
            popped = 0;
            rebuildWidgets();
        }));
    }

    @Override
    public void tick() {
        if (minecraft.player == null)
            return;
        var cs = CastState.of(minecraft.player);
        if (!cs.slots().equals(lastSlots) || !cs.modifiers().equals(lastMods)) {
            refreshSlots();
            buildInfo();
            rebuildWidgets();
        }
        if (++ticks % 10 == 0 && !wornCasts().equals(worn)) {
            layoutDirty = true;
            rebuildWidgets();
            return;
        }
        if (styles() != lastStyles) {
            layoutDirty = true;
            rebuildWidgets();
            return;
        }
        SkillPools now = pools();
        if (!now.equals(shown)) {
            for (Style t : styles()) {
                Integer rung = now.level(t) > shown.level(t) ? index.get(t.style() + "/" + now.level(t)) : null;
                if (rung == null)
                    continue;
                Row r = rows.get(rung);
                flashKey = r.key();
                flashAt = Util.getMillis();
                if (rung == pickedIdx)
                    armed = r.cast() != null;
                GuiSkin.play(FSounds.UI_PUNCH.get(), 1f);
                SKIN.cue(GuiSkin.Cue.FINISH);
                if (!ClientSettings.reduceMotion())
                    for (int i = 0; i < 40; i++) {
                        double a = fx.nextDouble() * Math.PI * 2, sp = 25 + fx.nextDouble() * 100;
                        sparks.add(new Spark(r.x(), r.y(), (float) (Math.cos(a) * sp), (float) (Math.sin(a) * sp), flashAt));
                    }
            }
            refreshState();
            rebuildWidgets();
        }
    }

    // --- drawing helpers --------------------------------------------------------------------

    private static int argb(int alpha, int rgb) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static int mix(int a, int b, float f) {
        f = Mth.clamp(f, 0f, 1f);
        int r = Math.round(Mth.lerp(f, a >> 16 & 0xFF, b >> 16 & 0xFF));
        int gr = Math.round(Mth.lerp(f, a >> 8 & 0xFF, b >> 8 & 0xFF));
        int bl = Math.round(Mth.lerp(f, a & 0xFF, b & 0xFF));
        return r << 16 | gr << 8 | bl;
    }

    /** A stable pseudo-random 0..1 per index and salt, so ambient motes need no stored state. */
    private static float rnd(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static int half(int r, int dy) {
        return (int) Math.floor(Math.sqrt((r + 0.5) * (r + 0.5) - dy * dy));
    }

    /** Half the width of a shape of radius {@code r} on the pixel row {@code dy}. */
    private static int span(int shape, int r, int dy) {
        return shape == SQUARE ? r : shape == DIAMOND ? r - Math.abs(dy) : half(r, dy);
    }

    /** White shapes and rings baked once per size: one textured quad an orb layer instead of a fill per pixel row. */
    private static final Map<Long, ResourceLocation> SHAPES = new HashMap<>();

    /** The baked {@code shape} of outer radius {@code r}; {@code in} is the ring's inner radius, or -1 for a filled one. */
    private static ResourceLocation shape(int shape, int r, int in) {
        return SHAPES.computeIfAbsent((long) shape << 40 | (long) r << 20 | in + 1, k -> {
            int size = 2 * r + 1;
            NativeImage img = new NativeImage(size, size, true);
            for (int dy = -r; dy <= r; dy++) {
                int ho = span(shape, r, dy), hi = in >= 0 && Math.abs(dy) <= in ? span(shape, in, dy) : -1;
                for (int dx = -ho; dx <= ho; dx++)
                    if (Math.abs(dx) > hi)
                        img.setPixelRGBA(dx + r, dy + r, 0xFFFFFFFF);
            }
            DynamicTexture tex = new DynamicTexture(img);
            ResourceLocation id = Feedback.id("skill_shape/" + shape + "_" + r + "_" + (in + 1));
            Minecraft.getInstance().getTextureManager().register(id, tex);
            return id;
        });
    }

    private static void stamp(GuiGraphics g, int shape, int r, int in, int color) {
        RenderSystem.enableBlend();
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
        int size = 2 * r + 1;
        g.blit(shape(shape, r, in), -r, -r, size, size, 0, 0, size, size, size, size);
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** A filled shape about the origin. */
    private static void disc(GuiGraphics g, int shape, int r, int color) {
        stamp(g, shape, r, -1, color);
    }

    /** An outline about the origin, {@code thick} wide, its outer edge at {@code r}. */
    private static void ring(GuiGraphics g, int shape, int r, int thick, int color) {
        stamp(g, shape, r, r - thick, color);
    }

    /** Slow aurora bands, drifting dust at three depths that shifts with the scroll, and a glow under the cursor. */
    private void ambience(GuiGraphics g, int vy, int vh, long now, int mouseX, int mouseY, int off) {
        float t = now / 1000f;
        int acc = accent();
        for (int b = 0; b < 2; b++) {
            int cy = vy + (int) (vh * (0.35f + 0.25f * b + 0.18f * Mth.sin(t * (0.25f + 0.1f * b) + b * 2f)));
            int hh = 44, tint = mix(acc, 0xA070FF, b * 0.7f);
            g.fillGradient(0, cy - hh, width, cy, argb(0, acc), argb(26, tint));
            g.fillGradient(0, cy, width, cy + hh, argb(26, tint), argb(0, acc));
        }
        for (int i = 0; i < 90; i++) {
            float d = 0.2f + 0.8f * rnd(i, 1);
            float px = Mth.positiveModulo(rnd(i, 2) * width + Mth.sin(t * 0.7f + i) * 4f, width);
            float py = Mth.positiveModulo(rnd(i, 3) * vh - off * d * 0.5f - t * (3 + 11 * d), vh);
            float tw = 0.5f + 0.5f * Mth.sin(t * (1.5f + 3f * rnd(i, 4)) + i * 7f);
            int al = (int) ((50 + 150 * d) * (0.3f + 0.7f * tw));
            int col = mix(acc, 0xFFFFFF, rnd(i, 5) * 0.8f);
            int sx = (int) px, sy = vy + (int) py;
            if (d > 0.75f) {
                g.fill(sx - 1, sy - 1, sx + 2, sy + 2, argb(al / 4, col));
                g.fill(sx, sy, sx + 2, sy + 2, argb(al, col));
            } else
                g.fill(sx, sy, sx + 1, sy + 1, argb(al, col));
        }
        if (inMiddle(mouseX, mouseY))
            for (int r = 30; r > 0; r -= 6)
                g.fill(mouseX - r, mouseY - r, mouseX + r, mouseY + r, argb(5, acc));
    }

    /** The edges fade to dark: the sides a little, the top and bottom over the whole bands the tabs and slots float in. */
    private void vignette(GuiGraphics g) {
        int e = 18;
        g.fillGradient(0, 0, width, TOP + 4, 0xF0000000, 0);
        g.fillGradient(0, height - BAR_H, width, height, 0, 0xF0000000);
        for (int i = 0; i < e; i++) {
            int al = (int) (0xB0 * (1 - i / (float) e) * (1 - i / (float) e));
            g.fill(i, 0, i + 1, height, argb(al, 0));
            g.fill(width - i - 1, 0, width - i, height, argb(al, 0));
        }
    }

    /** Ease the tint toward its goal; frame-rate independent, about a third of a second. */
    private int tint(long now) {
        int goal = tintGoal;
        float[] to = {goal >> 16 & 0xFF, goal >> 8 & 0xFF, goal & 0xFF};
        if (tint == null) {
            tint = to;
        } else {
            float k = 1f - (float) Math.exp(-Math.min(100, now - tintAt) / 90.0);
            for (int i = 0; i < 3; i++)
                tint[i] += (to[i] - tint[i]) * k;
        }
        tintAt = now;
        return Math.round(tint[0]) << 16 | Math.round(tint[1]) << 8 | Math.round(tint[2]);
    }

    /** The accent, pulled toward the tab's colour. */
    private int accent() {
        return tint == null ? SKIN.accent() : mix(SKIN.accent(), Math.round(tint[0]) << 16 | Math.round(tint[1]) << 8 | Math.round(tint[2]), 0.85f);
    }

    /** One orb at a screen point: glow, body, ring, icon (or the first letter), and the state's tone. */
    private void orb(GuiGraphics g, int cx, int cy, int shape, int r, State s, boolean sel, boolean hot, float beat, ResourceLocation tex, int side, String letter, int acc) {
        int tone = s == State.SHORT ? SKIN.warn() : s == State.LOCKED ? mix(SKIN.dim(), acc, 0.45f) : acc; // a locked arm still shows whose it is
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (hot || sel || s == State.BUYABLE || s == State.OWNED) {
            float pulse = hot || sel ? 1f : s == State.BUYABLE ? 0.4f + 0.6f * beat : 0.45f;
            for (int k = 6; k >= 2; k -= 2)
                disc(g, shape, r + k, argb((int) (34 * pulse), tone));
        }
        disc(g, shape, r, 0xFF05070C);
        disc(g, shape, r - 2, s == State.OWNED ? argb(0xFF, mix(0x0A0C10, acc, 0.22f)) : 0xFF10151C);
        ring(g, shape, r, 2, s == State.BUYABLE ? argb(0xFF, mix(acc, 0xFFFFFF, beat * 0.5f)) : argb(0xFF, tone));
        if (sel)
            ring(g, shape, r + 3, 1, argb(0xFF, SKIN.ink()));
        int icon = shape == DIAMOND ? 16 : r * 3 / 2; // modifier icons are drawn for the diamond, pixel for pixel
        if (tex != null && side > 0) {
            RenderSystem.enableBlend();
            g.setColor(1f, 1f, 1f, s == State.LOCKED ? 0.35f : 1f);
            if (icon % 2 == 0)
                g.pose().translate(0.5f, 0.5f, 0); // the box is 2r+1 wide, so its middle is half a pixel in
            g.blit(tex, -icon / 2, -icon / 2, icon, icon, 0, 0, side, side, side, side);
            g.setColor(1f, 1f, 1f, 1f);
        } else if (!letter.isEmpty()) {
            String ch = letter.toUpperCase(Locale.ROOT);
            // width counts a trailing blank pixel
            g.drawString(font, ch, -(font.width(ch) - 1) / 2, -3, s == State.LOCKED ? SKIN.dim() : SKIN.ink(), false);
        }
        g.pose().popPose();
    }

    /** The state glyph in a small disc on the orb's upper right. */
    private void badge(GuiGraphics g, int cx, int cy, int r, State s, int acc) {
        int tone = s == State.SHORT ? SKIN.warn() : s == State.LOCKED ? SKIN.dim() : acc;
        g.pose().pushPose();
        int out = Math.max(7, r * 3 / 4); // clear of the letter on a small attribute node
        g.pose().translate(cx + out, cy - out, 10);
        disc(g, ROUND, 4, 0xFF05070C);
        disc(g, ROUND, 3, argb(0xFF, tone));
        g.pose().scale(0.75f, 0.75f, 1f);
        String gl = glyph(s);
        g.drawString(font, gl, -font.width(gl) / 2, s == State.OWNED ? -2 : -4, 0xFF05070C, false); // the asterisk sits high in its cell
        g.pose().popPose();
    }

    /** {@code lines} centred on {@code x}, ending at {@code bottom}, on a dark plate that keeps them off the links. */
    private void name(GuiGraphics g, String[] lines, int x, int bottom, int colour, int plate) {
        for (int i = 0; i < lines.length; i++) {
            int w = font.width(lines[i]), y = bottom - (lines.length - i) * 9;
            g.fill(x - w / 2 - 1, y - 1, x - w / 2 + w + 1, y + 8, plate);
            g.drawString(font, lines[i], x - w / 2, y, colour, false);
        }
    }

    /** The branch from ({@code ax}, {@code ay}) up to {@code b}: it bends over the first stretch and then climbs straight, lit and travelled by light once what it leaves is learned, faint if {@code b} is shut. */
    private void branch(GuiGraphics g, int ax, int ay, Row b, boolean lit, boolean ready, boolean faint, int sy, int seed, long now) {
        int acc = b.hue(), y0 = ay - sy, y1 = b.y() - sy, bend = Math.min(BEND, y0 - y1), col = lit ? argb(0xFF, acc) : faint ? argb(0x40, SKIN.dim()) : argb(0xA0, mix(SKIN.dim(), acc, 0.45f));
        int steps = Math.max(8, (Math.abs(b.x() - ax) * 3 / 2 + bend) / 2);
        for (int i = 0; i <= steps; i++) {
            float u = i / (float) steps, ease = u * u * (3 - 2 * u);
            int x = Math.round(Mth.lerp(ease, ax, b.x())), y = Math.round(y0 - bend * u);
            if (lit)
                g.fill(x - 2, y - 2, x + 3, y + 3, argb(0x1C, acc));
            g.fill(x - 1, y - 1, x + 1, y + 1, col);
        }
        g.fill(b.x() - 1, y1, b.x() + 1, y0 - bend, col);
        if (!lit || ClientSettings.reduceMotion())
            return;
        float head = Mth.positiveModulo(now / (ready ? 1400f : 2600f) + rnd(seed, 9), 1f) * (y0 - y1), u = Math.min(1f, head / bend), ease = u * u * (3 - 2 * u);
        int x = Math.round(Mth.lerp(ease, ax, b.x())), y = Math.round(y0 - head);
        g.fill(x - 3, y - 3, x + 3, y + 3, argb(0x50, acc));
        g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFFFFFF);
    }

    /** @return whether the pointer is on it */
    private boolean chip(GuiGraphics g, int x, int y, FightState s) {
        boolean over = chipMx >= x - 1 && chipMx <= x + CHIP && chipMy >= y - 1 && chipMy <= y + CHIP;
        if (over) {
            overChip = s;
            overChipSays = null;
        }
        g.fill(x - 1, y - 1, x + CHIP + 1, y + CHIP + 1, 0xFF05070C);
        FightPips.icon(g, s, x + 1, y + 1);
        return over;
    }

    /** From here on chips are hit by a pointer at ({@code mx}, {@code my}), or by none. */
    private void chipPointer(boolean on, int mx, int my) {
        chipMx = on ? mx : Integer.MIN_VALUE;
        chipMy = my;
    }

    // --- render -----------------------------------------------------------------------------

    private boolean inMiddle(double mx, double my) {
        return mx >= 0 && mx < width && my >= TOP && my < height - BAR_H && !overPanel(mx, my);
    }

    private boolean overPanel(double mx, double my) {
        return pickedIdx >= 0 && mx >= width - PANEL_W && my >= panelTop() && my < panelTop() + panelH();
    }

    private int rowAt(double mx, double my) {
        if (!inMiddle(mx, my))
            return -1;
        double cy = my + scroll.px(), tx = mx + Math.round(shift);
        int near = -1;
        double best = Double.MAX_VALUE;
        for (int i = rows.size() - 1; i >= 0; i--) { // the worn panel lies over the ladders
            Row r = rows.get(i);
            if (i >= wornFrom) {
                if (mx >= r.x() - 12 && mx < r.x() + WORN_W - 20 && Math.abs(cy - r.y()) < RH / 2)
                    return i;
                continue;
            }
            double dx = Math.abs(tx - r.x()), dy = Math.abs(cy - r.y()), far = dx * dx + dy * dy;
            if (dx <= r.r() + 3 && dy <= r.r() + 3 && far < best) { // close rungs overlap at their edges: the nearer one is meant
                best = far;
                near = i;
            }
        }
        return near;
    }

    /** The cast slot (0..4) or socket (5..7) under the pointer, else -1. */
    private int slotAt(double mx, double my) {
        if (my < height - BAR_H + 4 || my > height - 2)
            return -1;
        for (int i = 0; i < cells; i++)
            if (Math.abs(mx - slotCx[i]) <= (i < SLOTS ? CAST_W : SOCK_W) / 2)
                return i;
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        opening.render(g, width, height, 0, 0, width, height, 0.3f, () -> {
            // The hue goes down first: the body, panels, text and widgets all draw over it.
            g.fill(0, 0, width, height, argb(34, tint(Util.getMillis())));
            renderBody(g, mouseX, mouseY, partialTick);
        });
    }

    private void renderBody(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        if (lastStyles.isEmpty()) {
            g.fill(0, 0, width, height, 0x7005070C);
            g.drawCenteredString(font, Component.translatable("screen.feedback.skills.empty"), width / 2, height / 2 - 10, SKIN.dim());
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        float beat = 0.5f + 0.5f * Mth.sin(now / 420f);
        scroll.update();
        infoScroll.update();
        float k = ClientSettings.reduceMotion() ? 1f : 1f - (float) Math.exp(-Math.min(100, now - easedAt) / 70.0);
        easedAt = now;
        slide += ((pickedIdx >= 0 ? 1 : 0) - slide) * k;
        shift += (shiftTo - shift) * k;
        int sy = scroll.px(), aside = Math.round(shift);
        int hover = opening.settled() && dragRow < 0 ? rowAt(mouseX, mouseY) : -1;
        boolean point = opening.settled() && dragRow < 0;
        overChip = null;
        chipPointer(point && inMiddle(mouseX, mouseY), mouseX + aside, mouseY);
        int acc = accent();
        g.fill(0, 0, width, height, 0x7005070C); // translucent: the world shows through
        SKIN.backdrop(g, 0, 0, width, height, now);
        ambience(g, 0, height, now, mouseX, mouseY, sy);
        g.pose().pushPose();
        g.pose().translate(-aside, 0, 0);
        for (int i = 0; i < wornFrom; i++) {
            Row r = rows.get(i);
            if (pop(i, now) <= 0)
                continue;
            boolean lit = !shut[i] && (r.parent() < 0 || st[r.parent()] == State.OWNED);
            Row from = r.parent() < 0 ? null : rows.get(r.parent());
            branch(g, from == null ? hubX : from.x(), from == null ? hubY : from.y(), r, lit, lit && st[i] != State.OWNED, shut[i], sy, i, now);
        }
        hub(g, hubX, hubY - sy, acc);
        popSounds(now);
        for (int i = 0; i < wornFrom; i++) {
            float size = pop(i, now);
            if (size <= 0)
                continue;
            Row r = rows.get(i);
            g.pose().pushPose();
            g.pose().translate(r.x(), r.y() - sy, 0);
            g.pose().scale(size, size, 1f);
            g.pose().translate(-r.x(), sy - r.y(), 0);
            node(g, i, hover, beat, sy, now);
            g.pose().popPose();
        }
        for (Arm a : arms) {
            Row r = rows.get(a.root());
            boolean closed = shut[a.root()];
            if (pop(a.root(), now) <= 0)
                continue;
            for (int i = 0; i < a.lines().length; i++) {
                int w = font.width(a.lines()[i]), y = armTop(r) + i * 10 - sy;
                g.fill(r.x() - w / 2 - 2, y - 1, r.x() - w / 2 + w + 1, y + 9, 0xE005070C);
                g.drawString(font, a.lines()[i], r.x() - w / 2, y, closed || i > 0 ? SKIN.dim() : 0xFF000000 | r.hue(), false);
            }
        }
        sparks.removeIf(sp -> now - sp.born() > 1100);
        for (int i = 0; i < sparks.size(); i++) {
            Spark sp = sparks.get(i);
            float age = (now - sp.born()) / 1000f, travel = (1 - (float) Math.exp(-3.2 * age)) / 3.2f;
            int sx = Math.round(sp.x() + sp.vx() * travel), py = Math.round(sp.y() + sp.vy() * travel + 14 * age * age) - sy;
            int al = (int) (255 * Math.max(0f, 1f - age / 1.1f));
            g.fill(sx - 1, py - 1, sx + 2, py + 2, argb(al / 3, acc));
            g.fill(sx, py, sx + 1, py + 1, argb(al, 0xFFFFFF));
        }
        if (hover >= 0) {
            for (int j : feeds[hover])
                arc(g, rows.get(hover), rows.get(j), shared(rows.get(hover), rows.get(j)).colour, sy);
            for (int j : fedBy[hover])
                arc(g, rows.get(j), rows.get(hover), shared(rows.get(j), rows.get(hover)).colour, sy);
            if (hover < wornFrom) {
                Row r = rows.get(hover);
                hoverName[0] = r.level() + ". " + r.name().getString();
                int half = font.width(hoverName[0]) / 2 + 2;
                int right = width - (pickedIdx >= 0 ? PANEL_W : 0);
                name(g, hoverName, Mth.clamp(r.x(), half + aside, right - half + aside), Math.max(TOP + 10, r.y() - sy - r.r() - 2), 0xFFFFFFFF, 0xF005070C);
            }
        }
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // over the centre's item, which draws at 150
        vignette(g);
        chipPointer(point && inMiddle(mouseX, mouseY), mouseX, mouseY);
        if (wornFrom < rows.size()) {
            int py = TOP + MARGIN - sy;
            SKIN.plaque(g, MARGIN, py, WORN_W, TITLE_H + (rows.size() - wornFrom) * RH + 6);
            g.drawString(font, wornTitle, MARGIN + 6, py + 5, acc, false);
            for (int i = wornFrom; i < rows.size(); i++)
                node(g, i, hover, beat, sy, now);
        }
        for (int i = 0; i < about.size(); i++) {
            int y = height - 6 - (about.size() - i) * 10;
            g.fill(MARGIN - 2, y - 1, MARGIN + font.width(about.get(i)) + 1, y + 9, 0x9005070C);
            g.drawString(font, about.get(i), MARGIN, y, SKIN.ink(), false);
        }
        SKIN.scrollbar(g, width - 5, TOP, height - TOP - BAR_H, height + Math.round(scroll.max()), height, sy);
        Component pool = Component.translatable("screen.feedback.skills.pool", pools().points());
        g.fill(MARGIN - 2, 7, MARGIN + font.width(pool) + 2, 19, 0xE005070C); // a scrolled ladder passes under it
        g.drawString(font, pool, MARGIN, 9, acc, false);
        bar(g, mouseX, mouseY, beat);
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().translate(0, 0, 100);
        details(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
        if (dragRow >= 0) {
            Row r = rows.get(dragRow);
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            orb(g, mouseX, mouseY, r.shape(), r.r(), State.OWNED, true, true, beat, r.tex(), r.side(), r.name().getString().substring(0, 1), r.hue());
            g.pose().popPose();
        }
        tips(g, mouseX, mouseY);
    }

    /** How big the rung in row {@code i} is drawn: 1, but after a tab switch nothing until its turn, from the centre outward, then a pop past full size. */
    private float pop(int i, long now) {
        if (popAt == 0 || i >= wornFrom)
            return 1f;
        Row r = rows.get(i);
        float far = (hubY - r.y()) / (float) Math.max(1, hubY - HEADROOM);
        float t = Mth.clamp((now - popAt - far * POP_SPREAD - rnd(i, 11) * 50) / POP_MS, 0f, 1f) - 1;
        return t <= -1 ? 0f : 1 + 2.7f * t * t * t + 1.7f * t * t;
    }

    /** The pops' sound: a rising run of ticks, at most one every {@code POP_GAP} however many nodes come out together. */
    private void popSounds(long now) {
        if (popAt == 0)
            return;
        int out = 0;
        for (int i = 0; i < wornFrom; i++)
            out += pop(i, now) > 0 ? 1 : 0;
        if (out > popped && now - popSounded >= POP_GAP) {
            GuiSkin.play(SoundEvents.ITEM_PICKUP, 0.8f + 0.9f * out / wornFrom, 0.3f);
            popSounded = now;
            popped = out;
        }
        if (now - popAt > 2 * POP_SPREAD)
            popAt = 0;
    }

    /** Row {@code i}: its orb, its chips and badge, and a worn cast's name beside it. */
    private void node(GuiGraphics g, int i, int hover, float beat, int sy, long now) {
        Row r = rows.get(i);
        int cy = r.y() - sy, cx = r.x();
        if (cy < -16 || cy > height + 16)
            return;
        State s = st[i];
        boolean plain = r.style() != null && r.skill() == null && r.mod() == null;
        orb(g, cx, cy, r.shape(), r.r(), s, i == pickedIdx, i == hover, beat, r.tex(), r.side(), plain ? Integer.toString(r.level()) : r.name().getString().substring(0, 1), r.hue());
        if (shut[i] && i != hover && i != pickedIdx) { // out of reach short of a respec: a shadow, no chips
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            disc(g, r.shape(), r.r(), 0xA005070C);
            g.pose().popPose();
            return;
        }
        int chipY = tight ? cy + r.r() - 5 : cy - CHIP / 2;
        for (int k = 0; k < r.needs().size(); k++)
            if (chip(g, cx - r.r() - (tight ? 4 : CHIP + 1), chipY + k * (CHIP + 1), r.needs().get(k))) // any one of them will do, so it names them all
                overChipSays = Component.translatable(r.skill().consumes() ? "screen.feedback.skills.combo.uses" : "screen.feedback.skills.combo.needs",
                        ComponentUtils.formatList(r.needs(), Component.translatable("screen.feedback.skills.combo.or"), StyleScreen::stateName));
        for (int k = 0; k < r.leaves().size(); k++)
            if (chip(g, cx + r.r() + (tight ? 4 - CHIP : 2), chipY + k * (CHIP + 1), r.leaves().get(k)))
                overChipSays = Component.translatable("screen.feedback.skills.combo.leaves", stateName(r.leaves().get(k)));
        if (!plain || s == State.BUYABLE || s == State.SHORT)
            badge(g, cx, cy, r.r(), s, r.hue());
        for (int k = 0; k < r.label().length; k++)
            g.drawString(font, r.label()[k], cx + 16, cy - r.label().length * 9 / 2 + k * 9 + 1, SKIN.ink(), false);
        if (r.key().equals(flashKey))
            flash(g, r, cx, cy, now, r.hue());
    }

    /** The panel that tells all of the picked rung, as far out as {@link #slide}. */
    private void details(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = Math.round(width - PANEL_W * slide), top = panelTop(), mid = PAD + BIG / 2;
        if (infoIdx < 0 || x >= width)
            return;
        Row r = rows.get(infoIdx);
        g.fill(x, top, width, top + panelH(), 0xE005070C); // the glass alone lets the ladders show through the text
        SKIN.panel(g, x, top, PANEL_W, panelH());
        g.pose().pushPose();
        g.pose().translate(x + mid, top + mid, 0);
        disc(g, SQUARE, BIG / 2 + 2, 0xFF05070C);
        ring(g, SQUARE, BIG / 2 + 2, 1, argb(0xFF, r.hue()));
        if (r.tex() != null && r.side() > 0) {
            RenderSystem.enableBlend();
            g.pose().translate(0.5f, 0.5f, 0); // BIG is even, its box odd
            g.blit(r.tex(), -BIG / 2, -BIG / 2, BIG, BIG, 0, 0, r.side(), r.side(), r.side(), r.side());
        } else {
            String ch = r.name().getString().substring(0, 1).toUpperCase(Locale.ROOT);
            g.pose().translate(0.5f, 0.5f, 0);
            g.pose().scale(4f, 4f, 1f);
            g.pose().translate(-(font.width(ch) - 1) / 2f, -3.5f, 0); // the glyph is 7 tall; width counts a blank pixel
            g.drawString(font, ch, 0, 0, SKIN.ink(), false);
        }
        g.pose().popPose();
        int tx = x + PAD + BIG + 8, y = top + mid - (infoName.size() * 10 + 11) / 2;
        for (FormattedCharSequence s : infoName) {
            g.drawString(font, s, tx, y, 0xFF000000 | r.hue(), false);
            y += 10;
        }
        g.drawString(font, infoKind, tx, y + 2, SKIN.dim(), false);

        int by = top + bodyTop(), bh = bodyH();
        chipPointer(opening.settled() && dragRow < 0 && mouseY >= by && mouseY < by + bh, mouseX, mouseY);
        g.enableScissor(x, by, width, by + bh);
        y = by - infoScroll.px();
        for (Line l : info) {
            y += l.gap();
            if (l.chip() != null)
                chip(g, x + PAD + 1, y - 1, l.chip());
            g.drawString(font, l.text(), x + PAD + (l.chip() == null ? 0 : CHIP + 5), y, l.colour(), false);
            y += 10;
        }
        g.disableScissor();
        if (infoScroll.max() > 0)
            SKIN.scrollbar(g, x + PANEL_W - 6, by, bh, bh + Math.round(infoScroll.max()), bh, infoScroll.px());
        if (act != null) {
            act.setX(x + PAD);
            act.render(g, mouseX, mouseY, partialTick);
        }
    }

    /** The rings and flash a purchase sends out from its orb. */
    private void flash(GuiGraphics g, Row r, int cx, int cy, long now, int acc) {
        float f = (now - flashAt) / 900f;
        if (f >= 1)
            return;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        for (int rg = 0; rg < 3; rg++) {
            float rf = Mth.clamp(f * 1.4f - rg * 0.18f, 0f, 1f);
            if (rf > 0 && rf < 1)
                ring(g, r.shape(), r.r() + Math.round(rf * (18 + rg * 12)), 2, argb((int) ((1 - rf) * 0xFF), mix(acc, 0xFFFFFF, 1 - rf)));
        }
        disc(g, r.shape(), r.r(), argb((int) ((1 - f) * (1 - f) * 0xB0), 0xFFFFFF));
        g.pose().popPose();
    }

    /** A link from {@code f} to the node {@code t} it feeds, in the shared state's colour: an arc over the branches, a bead on the fed end. */
    private void arc(GuiGraphics g, Row f, Row t, int rgb, int sy) {
        float dx = t.x() - f.x(), dy = t.y() - f.y(), len = Math.max(1f, Mth.sqrt(dx * dx + dy * dy)), lift = 16 + len * 0.18f;
        float mx = (f.x() + t.x()) / 2f, my = (f.y() + t.y()) / 2f - sy - 2 * lift;
        int steps = Mth.clamp((int) (len / 2), 10, 220), col = argb(0xFF, rgb);
        int x = t.x(), y = t.y() - sy;
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i <= steps; i++) {
                float u = i / (float) steps, v = 1 - u;
                int ax = Math.round(v * v * f.x() + 2 * v * u * mx + u * u * t.x()), ay = Math.round(v * v * (f.y() - sy) + 2 * v * u * my + u * u * (t.y() - sy));
                if (Math.max(Math.abs(ax - f.x()), Math.abs(ay - f.y() + sy)) < f.r() + 3 || Math.max(Math.abs(ax - t.x()), Math.abs(ay - t.y() + sy)) < t.r() + 5)
                    continue; // clear of both orbs
                x = ax;
                y = ay;
                if (pass == 0)
                    g.fill(x - 2, y - 2, x + 2, y + 2, 0xA0000000);
                else
                    g.fill(x - 1, y - 1, x + 1, y + 1, col);
            }
        g.fill(x - 4, y - 4, x + 4, y + 4, 0xFF000000);
        g.fill(x - 3, y - 3, x + 3, y + 3, col);
        g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFFFFFF);
    }

    /** The cast slots and modifier sockets, with their key and socket names beneath. */
    private void bar(GuiGraphics g, int mouseX, int mouseY, float beat) {
        int top = height - BAR_H, cy = top + 17, over = opening.settled() ? slotAt(mouseX, mouseY) : -1;
        Row dragged = dragRow < 0 ? null : rows.get(dragRow);
        String pickedCast = armed && pickedIdx >= 0 ? rows.get(pickedIdx).cast() : null;
        Modifier pickedMod = pickedIdx >= 0 && st[pickedIdx] == State.OWNED ? rows.get(pickedIdx).mod() : null;
        int left = slotCx[0] - CAST_W / 2 - 4, right = slotCx[cells - 1] + (cells > SLOTS ? SOCK_W : CAST_W) / 2 + 4;
        SKIN.plaque(g, left, top + 1, right - left, BAR_H - 3);
        if (cells > SLOTS) {
            int divide = (slotCx[SLOTS - 1] + CAST_W / 2 + slotCx[SLOTS] - SOCK_W / 2) / 2;
            g.fill(divide, top + 6, divide + 1, top + BAR_H - 6, argb(0x80, SKIN.dim()));
        }
        for (int i = 0; i < cells; i++) {
            boolean sock = i >= SLOTS, full = !slotMove[i].isEmpty();
            boolean target = dragged != null && (sock ? dragged.mod() != null && dragged.mod().slot.ordinal() == i - SLOTS : dragged.cast() != null && !sock);
            boolean hot = i == over && (dragged == null || target);
            g.pose().pushPose();
            g.pose().translate(slotCx[i], cy, 0);
            if (target || (sock ? pickedMod != null && pickedMod.slot.ordinal() == i - SLOTS : pickedCast != null))
                ring(g, sock ? DIAMOND : SQUARE, sock ? MOD_R + 2 : SLOT_R + 3, 1, argb((int) (0x60 + 0xA0 * beat), accent()));
            g.pose().popPose();
            orb(g, slotCx[i], cy, sock ? DIAMOND : SQUARE, sock ? MOD_R : SLOT_R, full ? State.OWNED : State.LOCKED, pickedCast != null && slotMove[i].equals(pickedCast), hot, beat, slotTex[i], slotSide[i],
                full ? slotMove[i].substring(0, 1) : "", accent());
            g.drawCenteredString(font, slotLabel[i], slotCx[i], top + 33, full ? SKIN.ink() : SKIN.dim());
        }
    }

    private void tips(GuiGraphics g, int mouseX, int mouseY) {
        if (!opening.settled() || dragRow >= 0)
            return;
        if (overChip != null) {
            List<FormattedCharSequence> tip = new ArrayList<>();
            if (overChipSays != null)
                tip.addAll(font.split(overChipSays, PANEL_W));
            tip.addAll(font.split(Component.translatable("fight_state.feedback." + overChip.getSerializedName() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY), PANEL_W));
            g.renderTooltip(font, tip, mouseX, mouseY);
            return;
        }
        int slot = slotAt(mouseX, mouseY);
        if (slot >= 0)
            g.renderTooltip(font, slotTip[slot], mouseX, mouseY);
        else if (inMiddle(mouseX, mouseY))
            for (Arm a : arms) {
                Row r = rows.get(a.root());
                int y = mouseY + scroll.px() - armTop(r);
                if (Math.abs(mouseX + Math.round(shift) - r.x()) <= a.w() / 2 + 2 && y >= 0 && y < a.lines().length * 10)
                    g.renderTooltip(font, a.tip(), mouseX, mouseY);
            }
    }

    /** Where the plate under the root {@code r} starts, in content space. */
    private static int armTop(Row r) {
        return r.y() + r.r() + 5;
    }

    /** The centre a half's ladders climb from: a shield or crossed swords in a ring, nothing to buy. */
    private void hub(GuiGraphics g, int cx, int cy, int acc) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        for (int k = 6; k >= 2; k -= 2)
            disc(g, ROUND, 13 + k, argb(20, acc));
        disc(g, ROUND, 13, 0xFF05070C);
        ring(g, ROUND, 13, 1, argb(0xFF, acc));
        g.pose().popPose();
        g.blit(shownHalf() == Style.Half.DEFENCE ? HUB_DEFENCE : HUB_OFFENCE, cx - 8, cy - 8, 0, 0, 16, 16, 16, 16);
    }

    private static final ResourceLocation HUB_DEFENCE = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "textures/gui/skill/hub_defence.png"),
            HUB_OFFENCE = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "textures/gui/skill/hub_offence.png");

    /** The dimming is the opening's. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClose() {
        opening.close();
    }

    // --- input ------------------------------------------------------------------------------

    private boolean draggable(int row) {
        Row r = rows.get(row);
        return st[row] == State.OWNED && (r.cast() != null || r.mod() != null);
    }

    private void clickRow(int i) {
        GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
        pick(i == pickedIdx ? -1 : i);
    }

    private void clickSlot(int s) {
        String cast = armed && pickedIdx >= 0 ? rows.get(pickedIdx).cast() : null;
        Modifier mod = pickedIdx >= 0 && st[pickedIdx] == State.OWNED ? rows.get(pickedIdx).mod() : null;
        if (s < SLOTS) {
            if (cast != null) {
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, slotMove[s].equals(cast) ? "" : cast));
                SKIN.cue(GuiSkin.Cue.SEAT);
            } else if (!slotMove[s].isEmpty())
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, ""));
            armed = false;
        } else if (mod != null && mod.slot.ordinal() == s - SLOTS && !slotMove[s].equals(mod.getSerializedName())) {
            PacketDistributor.sendToServer(new CastPayloads.Equip(s - SLOTS, mod.getSerializedName()));
            GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
        } else if (!slotMove[s].isEmpty()) {
            PacketDistributor.sendToServer(new CastPayloads.Equip(s - SLOTS, ""));
            GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!opening.settled())
            return true;
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;
        if (button != 0)
            return false;
        int s = slotAt(mouseX, mouseY);
        if (s >= 0) {
            clickSlot(s);
            return true;
        }
        pressRow = rowAt(mouseX, mouseY);
        pressX = mouseX;
        pressY = mouseY;
        dragRow = -1;
        if (pressRow < 0 && pickedIdx >= 0 && inMiddle(mouseX, mouseY))
            pick(-1);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (pressRow < 0)
            return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        if (dragRow < 0 && Math.abs(mouseX - pressX) + Math.abs(mouseY - pressY) > 3 && draggable(pressRow))
            dragRow = pressRow;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressRow >= 0 && button == 0) {
            int pressed = pressRow, dragged = dragRow;
            pressRow = dragRow = -1;
            if (dragged >= 0) {
                int s = slotAt(mouseX, mouseY);
                Row r = rows.get(dragged);
                if (s >= 0 && s < SLOTS && r.cast() != null) {
                    PacketDistributor.sendToServer(new CastPayloads.Slot(s, r.cast()));
                    SKIN.cue(GuiSkin.Cue.SEAT);
                    armed = false;
                } else if (s >= SLOTS && r.mod() != null && r.mod().slot.ordinal() == s - SLOTS) {
                    PacketDistributor.sendToServer(new CastPayloads.Equip(s - SLOTS, r.mod().getSerializedName()));
                    GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
                }
            } else if (rowAt(mouseX, mouseY) == pressed)
                clickRow(pressed);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overPanel(mouseX, mouseY)) {
            infoScroll.by((float) -scrollY * 20);
            return true;
        }
        if (!inMiddle(mouseX, mouseY))
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        scroll.by((float) -scrollY * BEND);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (KEY.matches(key, scan) && !opening.closing()) {
            onClose();
            return true;
        }
        Row r = pickedIdx < 0 ? null : rows.get(pickedIdx);
        if (r != null && r.cast() != null && st[pickedIdx] == State.OWNED && opening.settled())
            for (int i = 0; i < CombatKeys.CAST.length; i++)
                if (CombatKeys.CAST[i].matches(key, scan)) {
                    PacketDistributor.sendToServer(new CastPayloads.Slot(i, r.cast()));
                    SKIN.cue(GuiSkin.Cue.SEAT);
                    armed = false;
                    return true;
                }
        return opening.closing() || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
