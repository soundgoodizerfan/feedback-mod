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
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.StyleHue;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitCasts;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The combat styles, opened with K, in two tabs.
 *
 * <p><b>Styles</b>: all eight at once, defence on the left and offence on the right, a row each. A row has the style's name and level, a + that
 * spends one level on it, what that next level gives, and along its foot a ladder of twenty rungs, lit as far as it is climbed, with a mark on
 * each rung that teaches something. A rung tells all of its level under the pointer. The levels left to spend and the way to the next one stand
 * at the bottom. What the cap has shut is dimmed and says why.
 *
 * <p><b>Equip</b>: all the player has learned, by kind (casts, modifiers, what is always on, casts from worn gear), with what a known skill
 * and the gear in use open beside the skill it comes from, a panel on the right that
 * tells all of the picked one, and the five cast slots and three modifier sockets at the bottom. A shape says what goes where: a square is a
 * cast, a diamond a modifier, a circle is always on. Slots fill by click, by the cast keys or by dragging.
 *
 * <p>The server decides every level and every slot; this only asks and draws what the {@link SkillPools} and {@link CastState} say.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class StyleScreen extends Screen {

    public static final KeyMapping KEY = new KeyMapping("key.feedback.skills", InputConstants.KEY_K, "key.categories.feedback");

    private static final int STYLES = 0, EQUIP = 1;
    /** The bands over and under the middle: the tabs; the slots; the levels left. */
    private static final int TOP = 26, BAR_H = 46, FOOT = 34, MARGIN = 10, CHIP = 10;
    /** A style's row: the most it is high and wide, the gap under it, its + button, and the least and most its ladder is high. */
    private static final int ROW_MAX = 76, ROW_W = 330, GAP = 3, PLUS = 16, LADDER = 9, LADDER_ICONS = 20;
    /** An emblem and its socket, the narrowest row that has room for one, and a rung with a skill's icon in it. */
    private static final int EMBLEM = 24, SOCKET = 30, EMBLEM_ROW = 280, CELL = 18;
    /** The details panel: the widest it is, its big icon, and the space round its text. */
    private static final int PANEL_MAX = 190, BIG = 48, PAD = 9;
    /** A learned skill's cell on the equip tab, and a group's title. */
    private static final int CELL_W = 104, CELL_H = 30, TITLE_H = 14;
    private static final int ROUND = 0, SQUARE = 1, DIAMOND = 2;
    private static final int CAST_W = 26, SOCK_W = 38, SLOT_R = 10, MOD_R = 15, TIP_W = 210, SLOTS = CastState.SLOTS, SOCKETS = Modifier.Slot.values().length;
    private static final int FLASH_MS = 900;
    private static final GuiSkin SKIN = GuiSkin.GLASS;

    /** One line of text at a colour. */
    private record Text(String text, int colour) {
    }

    /** One style's row on the styles tab: {@code textX} is where what it gives next starts, {@code shut} whether the cap keeps it from its next level. */
    private record Climb(Style style, int hue, int x, int y, int w, int h, int textX, int level, boolean shut, int[] rungs, int ladderH, List<Text> under, List<Text> next,
            List<FormattedCharSequence> tip) {
        int ladderY() {
            return y + h - ladderH() - 4;
        }

        /** The left edge of rung {@code n}, from 0. */
        int rungX(int n) {
            return rungs[n];
        }

        /** Whether the rungs are big enough for icons. */
        boolean icons() {
            return ladderH == LADDER_ICONS;
        }
    }

    /** One learned skill or modifier, or a worn cast ({@code style} null), on the equip tab. {@code x} and {@code y} are its orb's centre in content space. */
    private record Row(String key, Style style, int level, Style.Skill skill, String cast, Modifier mod, Component name, String[] label, int x, int y, int r, int shape,
            List<FightState> needs, List<FightState> leaves, ResourceLocation tex, int side, int hue) {
    }

    /** A group's title on the equip tab. */
    private record Head(String text, int y) {
    }

    /** One line of the details panel, {@code gap} pixels under the last, with a fight state's chip before it or null. */
    private record Line(FormattedCharSequence text, int colour, FightState chip, int gap) {
    }

    private final Opening opening = new Opening(SKIN);
    private final GuiStyle.Scroll scroll = new GuiStyle.Scroll(), infoScroll = new GuiStyle.Scroll();
    private final Map<String, Integer> iconSide = new HashMap<>();
    private int tab = STYLES, ticks;

    // what the last layout was made from
    private List<Style> lastStyles = List.of();
    private SkillPools shown = SkillPools.EMPTY;
    private List<String> worn = List.of(), opened = List.of(), lastSlots = List.of(), lastMods = List.of();

    private final List<Climb> climbs = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final List<Head> heads = new ArrayList<>();
    private int cellW;
    /** Where the styles tab's block of rows starts, how wide one half of it is, and where the levels left stand under it. */
    private int blockX, blockY, colW, footY;
    /** The line under the levels left: {@link #footLine}. */
    private Component foot = Component.empty();

    // the bar
    private final int[] slotCx = new int[SLOTS + SOCKETS];
    private final String[] slotLabel = new String[SLOTS + SOCKETS], slotMove = new String[SLOTS + SOCKETS];
    private final ResourceLocation[] slotTex = new ResourceLocation[SLOTS + SOCKETS];
    private final int[] slotHue = new int[SLOTS + SOCKETS];
    private final int[] slotSide = new int[SLOTS + SOCKETS];
    private final Component[] slotTip = new Component[SLOTS + SOCKETS];

    // the details panel
    private final List<Line> info = new ArrayList<>();
    private List<FormattedCharSequence> infoName = List.of();
    private String infoKind = "";
    /** The panel's one button (Equip), or null. */
    private AbstractWidget act;

    // picking and dragging
    private String picked;
    private int pickedIdx = -1;
    /** Whether the pick is a cast that the next click on a cast slot puts there. */
    private boolean armed;
    private int pressRow = -1, dragRow = -1;
    private double pressX, pressY;

    /** The style that was climbed last, and when: its new rung flashes. */
    private String flashStyle;
    private long flashAt;
    /** The pointer the chips are hit by, off the screen where they cannot be, and the chip found under it this frame. */
    private int chipMx, chipMy;
    private FightState overChip;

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

    private SkillPools pools() {
        return SkillPools.of(Minecraft.getInstance().player);
    }

    private static Component styleName(String id) {
        return Component.translatableWithFallback("skill.feedback.style." + id, id);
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
            if (Styles.get().unlockers(c.id()).stream().anyMatch(u -> u.from().isPresent()))
                continue; // an opened cast is listed by openedSkills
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

    /** The skills a known one opens whose gear is there now. */
    private List<String> openedSkills() {
        return Styles.get().opened().stream().map(u -> u.skill().id()).filter(id -> Skills.unlocked(minecraft.player, id)).distinct().toList();
    }

    /** Why the cap has shut level {@code n} of {@code t}, so only a respec opens it; {@code NONE} if it has not. */
    private Skills.Refusal cap(Style t, int n) {
        SkillPools p = pools();
        if (p.level(t) == 0 && Skills.refusal(p, t) == Skills.Refusal.HALF_FULL)
            return Skills.Refusal.HALF_FULL;
        return n > Style.SIDE_LEVEL && Skills.main(p, t.half()).filter(m -> !m.style().equals(t.style())).isPresent() ? Skills.Refusal.MAIN_TAKEN : Skills.Refusal.NONE;
    }

    private static Component halfName(Style.Half half) {
        return Component.translatable("screen.feedback.skills.half." + half.getSerializedName());
    }

    private static String modName(Modifier m) {
        return Component.translatable("skill.feedback.modifier." + m.getSerializedName()).getString();
    }

    /** What a level teaches besides its attribute, or null. */
    private static String teaches(Style.Level l) {
        return l.skill().map(k -> moveName(k.id())).or(() -> l.modifier().map(StyleScreen::modName)).orElse(null);
    }

    /** What a level's attribute does, in a few words with its amount. */
    private static String raises(Style.Level l) {
        return Component.translatable("skill.feedback.stat." + l.stat().getSerializedName() + ".short", l.stat().figure(l.amount())).getString();
    }

    private static int hue(Style t) {
        return mix(SKIN.accent(), StyleHue.of(t.style()), 0.85f);
    }

    /** Why the cap keeps {@code t} from level {@code n}, which it does. */
    private Component why(Style t, int n) {
        return cap(t, n) == Skills.Refusal.HALF_FULL ? Component.translatable("screen.feedback.skills.half_full", Style.STYLES_PER_HALF, halfName(t.half()))
                : Component.translatable("screen.feedback.skills.main_taken", styleName(Skills.main(pools(), t.half()).orElse(t).style()));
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
            var res = Minecraft.getInstance().getResourceManager().getResource(symbol(k) ? symbolTex(k) : Feedback.id("textures/gui/skill/" + k + ".png"));
            if (res.isEmpty())
                return 0;
            try (var in = res.get().open(); var img = NativeImage.read(in)) {
                return img.getWidth();
            } catch (IOException e) {
                return 0;
            }
        });
    }

    /** A skill's symbol (white, tinted here), or the painted icon of a modifier or a style; null without either. */
    private ResourceLocation tex(String name) {
        return icon(name) == 0 ? null : symbol(name) ? symbolTex(name) : Feedback.id("textures/gui/skill/" + name + ".png");
    }

    private final Map<String, Boolean> symbols = new HashMap<>();

    private boolean symbol(String name) {
        return symbols.computeIfAbsent(name, k -> Minecraft.getInstance().getResourceManager().getResource(symbolTex(k)).isPresent());
    }

    private static ResourceLocation symbolTex(String name) {
        return Feedback.id("textures/gui/symbol/" + name + ".png");
    }

    /** Draws an icon {@code size} pixels square: a symbol in {@code hue}, a painted icon in its own colours, both at {@code light}. */
    private static void picture(GuiGraphics g, ResourceLocation tex, int x, int y, int size, int side, int hue, float light) {
        boolean tint = tex.getPath().startsWith("textures/gui/symbol/");
        RenderSystem.enableBlend();
        g.setColor(light * (tint ? (hue >> 16 & 0xFF) / 255f : 1f), light * (tint ? (hue >> 8 & 0xFF) / 255f : 1f), light * (tint ? (hue & 0xFF) / 255f : 1f), 1f);
        g.blit(tex, x, y, size, size, 0, 0, side, side, side, side);
        g.setColor(1f, 1f, 1f, 1f);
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

    /** Lays out both tabs from what the player has now. */
    private void relayout() {
        pressRow = dragRow = -1; // row indices from the old layout
        shown = pools();
        lastStyles = styles();
        worn = wornCasts();
        opened = openedSkills();
        layClimbs();
        layRows();
        laySlots();
        pickedIdx = -1;
        for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).key().equals(picked))
                pickedIdx = i;
        if (pickedIdx < 0)
            picked = null;
        armed &= pickedIdx >= 0;
        refreshSlots();
        buildInfo();
    }

    /** The style of {@code half} the player leans on: the one climbed furthest, null while none is or two are level. */
    private Style lead(Style.Half half) {
        Style best = null;
        boolean tied = false;
        for (Style t : styles()) {
            if (t.half() != half || shown.level(t) == 0)
                continue;
            int by = best == null ? 1 : shown.level(t) - shown.level(best);
            tied = by == 0 || tied && by < 0;
            if (by > 0)
                best = t;
        }
        return tied ? null : best;
    }

    /** The name of the player's pair of styles and how it plays, or the rule of the cap until there is a pair. */
    private Component footLine() {
        Style d = lead(Style.Half.DEFENCE), o = lead(Style.Half.OFFENCE);
        if (d == null || o == null)
            return Component.literal(fit(Component.translatable("screen.feedback.skills.rule", Style.LEVELS, Style.SIDE_LEVEL).getString(), width - 2 * MARGIN));
        String pair = "skill.feedback.pair." + d.style() + "_" + o.style();
        String name = Component.translatable(pair).getString();
        return Component.empty().append(Component.literal(name).withColor(SKIN.ink() & 0xFFFFFF))
                .append(fit(": " + Component.translatable(pair + ".desc").getString(), width - 2 * MARGIN - font.width(name)));
    }

    private void layClimbs() {
        climbs.clear();
        foot = footLine();
        int nameW = 0;
        for (Style t : styles())
            nameW = Math.max(nameW, font.width(styleName(t.style())));
        for (String place : new String[]{"main", "side", "closed"})
            nameW = Math.max(nameW, font.width(Component.translatable("screen.feedback.skills.place." + place)));
        colW = Math.min(ROW_W, (width - 3 * MARGIN) / 2);
        int pitch = Math.min(ROW_MAX + GAP, (height - FOOT - TOP - 11) / 4), tall = 11 + 4 * pitch + FOOT;
        blockX = (width - 2 * colW - MARGIN) / 2;
        blockY = TOP + (height - TOP - tall) / 2;
        footY = blockY + 11 + 4 * pitch;
        for (Style.Half half : Style.Half.values()) {
            List<Style> four = styles().stream().filter(t -> t.half() == half).toList();
            int x = blockX + half.ordinal() * (colW + MARGIN);
            for (int i = 0; i < four.size(); i++)
                climbs.add(climb(four.get(i), x, blockY + 11 + i * pitch, colW, pitch - GAP, x + 6 + (colW >= EMBLEM_ROW ? SOCKET + 6 : 0) + nameW + 6 + PLUS + 8));
        }
    }

    private Climb climb(Style t, int x, int y, int w, int h, int textX) {
        int level = shown.level(t), hue = hue(t), room = x + w - 6 - textX;
        int taught = (int) t.levels().stream().filter(l -> teaches(l) != null).count(), plain = Style.LEVELS - taught, inner = w - 14; // the last rung's own width beside it
        boolean icons = h >= LADDER_ICONS + 38 && inner >= taught * CELL + plain * 6;
        int high = icons ? LADDER_ICONS : LADDER, most = Math.max(1, (h - high - 7) / 10);
        int[] rungs = new int[Style.LEVELS + 1];
        rungs[0] = x + 6;
        for (int n = 1, k = 0; n <= Style.LEVELS; n++) // rungs that teach are as wide as an icon, the others share what is left
            rungs[n] = !icons ? x + 6 + inner * n / Style.LEVELS
                    : rungs[n - 1] + (teaches(t.level(n)) != null ? CELL : (inner - taught * CELL) * ++k / plain - (inner - taught * CELL) * (k - 1) / plain);
        boolean top = level >= Style.LEVELS, shut = !top && cap(t, level + 1) != Skills.Refusal.NONE;
        List<Text> next = new ArrayList<>(), under = new ArrayList<>();
        List<Component> whole = new ArrayList<>();
        if (top)
            whole.add(Component.translatable("screen.feedback.skills.top"));
        else if (shut)
            whole.add(why(t, level + 1));
        if (!whole.isEmpty()) {
            for (String s : wrap(whole.get(0).getString(), room, most))
                next.add(new Text(s, SKIN.dim()));
        } else {
            Style.Level l = t.level(level + 1);
            Component gives = Component.translatable("screen.feedback.skills.gives", level + 1);
            String skill = teaches(l), stat = raises(l);
            whole.add(gives);
            if (skill != null) {
                next.add(new Text(skill, 0xFF000000 | hue));
                whole.add(Component.literal(skill));
            }
            next.add(new Text(stat, SKIN.ink()));
            whole.add(Component.literal(stat));
            for (int n = level + 2; n <= Style.LEVELS && cap(t, n) == Skills.Refusal.NONE; n++)
                if (teaches(t.level(n)) != null) {
                    Component then = Component.translatable("screen.feedback.skills.then", teaches(t.level(n)), n);
                    next.add(new Text(then.getString(), SKIN.dim()));
                    whole.add(then);
                    break;
                }
            if (next.size() < most) // the first to go where a row is low: the + beside it says as much
                next.add(0, new Text(gives.getString(), SKIN.dim()));
            while (next.size() > most)
                next.remove(next.size() - 1);
            next.replaceAll(s -> new Text(fit(s.text(), room), s.colour()));
        }
        String place = cap(t, 1) == Skills.Refusal.HALF_FULL ? "closed" : Skills.main(shown, t.half()).map(m -> m.style().equals(t.style()) ? "main" : level > 0 ? "side" : "").orElse("");
        under.add(new Text(styleName(t.style()).getString(), shut && level == 0 ? SKIN.dim() : 0xFF000000 | hue));
        if (!place.equals("closed"))
            under.add(new Text(Component.translatable("screen.feedback.skills.at", level).getString(), SKIN.ink()));
        if (!place.isEmpty() && under.size() < most)
            under.add(new Text(Component.translatable("screen.feedback.skills.place." + place).getString(), SKIN.dim()));
        List<FormattedCharSequence> tip = new ArrayList<>(font.split(Component.translatable("skill.feedback.style." + t.style() + ".desc").withStyle(ChatFormatting.GRAY), TIP_W));
        for (Component c : whole)
            tip.addAll(font.split(c, TIP_W));
        if (shut)
            tip.addAll(font.split(Component.translatable("screen.feedback.skills.unlearn").withStyle(ChatFormatting.GRAY), TIP_W));
        if (!top && !shut && shown.free() <= 0)
            tip.addAll(font.split(Component.translatable("screen.feedback.skills.none_left").withStyle(ChatFormatting.GRAY), TIP_W));
        return new Climb(t, hue, x, y, w, h, textX, level, shut, rungs, high, under, next, tip);
    }

    /** {@code s} broken between words into at most {@code most} lines of {@code w} pixels, the last cut to fit. */
    private List<String> wrap(String s, int w, int most) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : s.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || font.width(longer) <= w || out.size() == most - 1)
                line = longer;
            else {
                out.add(line);
                line = word;
            }
        }
        out.add(line);
        out.replaceAll(l -> fit(l, w));
        return out;
    }

    private int panelW() {
        return Math.min(PANEL_MAX, width * 2 / 5);
    }

    private void layRows() {
        rows.clear();
        heads.clear();
        int room = width - panelW() - 2 * MARGIN, cols = Math.max(1, room / CELL_W);
        cellW = room / cols;
        List<Row> casts = new ArrayList<>(), mods = new ArrayList<>(), always = new ArrayList<>(), gear = new ArrayList<>();
        List<String> unplaced = new ArrayList<>(opened);
        for (Style t : styles())
            for (int n = 1; n <= Math.min(Style.LEVELS, shown.level(t)); n++) {
                Style.Level l = t.level(n);
                if (l.modifier().isPresent()) {
                    Modifier m = l.modifier().get();
                    mods.add(row(t.style() + "/" + n, t, n, null, null, m, modName(m), m.getSerializedName(), hue(t)));
                }
                if (l.skill().isPresent()) {
                    Style.Skill k = l.skill().get();
                    boolean cast = Casts.find(k.id()) != null;
                    (cast ? casts : always).add(row(t.style() + "/" + n, t, n, k, cast ? k.id() : null, null, moveName(k.id()), k.id(), hue(t)));
                    layOpened(k, t, n, unplaced, casts, always, gear);
                }
            }
        for (String id : worn)
            // a skill some style teaches keeps that style's colour and its fight states, but no level: the player has none of it
            gear.add(Styles.get().unlockers(id).stream().findFirst()
                    .map(u -> row("worn/" + id, null, 0, u.skill(), id, null, moveName(id), id, hue(u.style())))
                    .orElseGet(() -> row("worn/" + id, null, 0, null, id, null, moveName(id), id, SKIN.accent())));
        // opened from a skill no climbed level teaches: one that worn gear gives
        for (Styles.Unlocker u : Styles.get().opened())
            if (unplaced.remove(u.skill().id()))
                gear.add(openedRow(u.skill(), null, 0, hue(u.style())));
        int y = TOP + 6;
        y = group("screen.feedback.skills.group.casts", casts, cols, y);
        y = group("screen.feedback.skills.group.modifiers", mods, cols, y);
        y = group("screen.feedback.skills.group.always", always, cols, y);
        y = group("screen.feedback.skills.group.gear", gear, cols, y);
        scroll.setMax(Math.max(0, y - (height - BAR_H)));
    }

    /** Adds what {@code parent} opens, and what that opens in turn, taking each from {@code unplaced}. What is there only while its gear is goes under gear. */
    private void layOpened(Style.Skill parent, Style t, int level, List<String> unplaced, List<Row> casts, List<Row> always, List<Row> gear) {
        for (Style.Skill k : parent.opens()) {
            if (unplaced.remove(k.id()))
                (k.needsFeature().isPresent() ? gear : Casts.find(k.id()) != null ? casts : always).add(openedRow(k, t, level, hue(t)));
            layOpened(k, t, level, unplaced, casts, always, gear);
        }
    }

    private Row openedRow(Style.Skill k, Style t, int level, int hue) {
        return row("opened/" + k.id(), t, level, k, Casts.find(k.id()) != null ? k.id() : null, null, moveName(k.id()), k.id(), hue);
    }

    private Row row(String key, Style t, int level, Style.Skill k, String cast, Modifier m, String name, String icon, int hue) {
        int r = m != null ? MOD_R - 3 : 10;
        return new Row(key, t, level, k, cast, m, Component.literal(name), label(name, cellW - 36), 0, 0, r, m != null ? DIAMOND : cast != null ? SQUARE : ROUND,
                k == null ? List.of() : k.needs(), k == null ? List.of() : k.leaves(), tex(icon), icon(icon), hue);
    }

    /** Places a group from {@code y} down and adds it to the rows. @return where the next begins. */
    private int group(String title, List<Row> group, int cols, int y) {
        if (group.isEmpty())
            return y;
        heads.add(new Head(Component.translatable(title).getString(), y));
        y += TITLE_H;
        for (int i = 0; i < group.size(); i++) {
            Row r = group.get(i);
            rows.add(new Row(r.key(), r.style(), r.level(), r.skill(), r.cast(), r.mod(), r.name(), r.label(), MARGIN + i % cols * cellW + 15, y + i / cols * CELL_H + CELL_H / 2, r.r(), r.shape(),
                    r.needs(), r.leaves(), r.tex(), r.side(), r.hue()));
        }
        return y + (group.size() + cols - 1) / cols * CELL_H + 6;
    }

    private void laySlots() {
        int x = (width - SLOTS * CAST_W - 8 - SOCKETS * SOCK_W) / 2;
        for (int i = 0; i < SLOTS + SOCKETS; i++) {
            if (i == SLOTS)
                x += 8;
            int cell = i < SLOTS ? CAST_W : SOCK_W;
            slotCx[i] = x + cell / 2;
            x += cell;
            slotLabel[i] = fit(i < SLOTS ? CombatKeys.castLabel(i).getString() : socketName(Modifier.Slot.values()[i - SLOTS]).getString(), cell - 2);
        }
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

    /** What sits in each cast slot and socket, with its icon and tooltip. */
    private void refreshSlots() {
        CastState cs = CastState.of(minecraft.player);
        lastSlots = cs.slots();
        lastMods = cs.modifiers();
        for (int i = 0; i < SLOTS + SOCKETS; i++) {
            boolean sock = i >= SLOTS;
            String what = sock ? cs.modifier(Modifier.Slot.values()[i - SLOTS]) : cs.slots().get(i);
            slotMove[i] = what;
            String icon = what.isEmpty() ? null : what;
            slotTex[i] = icon == null ? null : tex(icon);
            slotSide[i] = icon == null ? 0 : icon(icon);
            slotHue[i] = StyleHue.ofTechnique(what, SKIN.accent());
            Component label = Component.literal(slotLabel[i] == null ? "" : slotLabel[i]);
            Component name = what.isEmpty() ? Component.translatable("screen.feedback.skills.equip.empty")
                    : sock ? Component.translatableWithFallback("skill.feedback.modifier." + what, what) : Component.literal(moveName(what));
            slotTip[i] = Component.empty().append(label).append(": ").append(name);
        }
    }

    // --- the panel --------------------------------------------------------------------------

    /** Adds {@code c} to the panel, wrapped, {@code gap} pixels under what is there; {@code chip} stands before its first line. */
    private void line(Component c, int colour, FightState chip, int gap) {
        for (FormattedCharSequence s : font.split(c, panelW() - 2 * PAD - 4 - (chip == null ? 0 : CHIP + 5))) {
            info.add(new Line(s, colour, chip, gap));
            gap = 0;
            chip = null;
        }
    }

    /** The panel's text for the picked row: what it is, what it costs, what it needs and leaves, and what it does. */
    private void buildInfo() {
        info.clear();
        if (pickedIdx < 0) {
            infoScroll.setMax(0);
            return;
        }
        Row r = rows.get(pickedIdx);
        var c = r.cast() == null ? null : Casts.find(r.cast());
        infoName = font.split(r.name(), panelW() - 2 * PAD - BIG - 8);
        String kind = Component.translatable("screen.feedback.skills.kind." + (r.mod() != null ? "modifier" : r.cast() != null ? "cast" : "passive")).getString();
        infoKind = fit((r.style() == null ? Component.translatable("screen.feedback.skills.group.gear").getString()
                : Component.translatable("screen.feedback.skills.level", styleName(r.style().style()), r.level()).getString()) + ", " + kind, panelW() - 2 * PAD - BIG - 8);
        if (r.mod() != null)
            line(Component.translatable("screen.feedback.skills.socket", socketName(r.mod().slot)), SKIN.dim(), null, 0);
        if (c != null) {
            if (c.cost() > 0)
                line(Component.translatable("screen.feedback.skills.equip.stamina", Math.round(c.cost())), SKIN.dim(), null, 0);
            if (r.skill() != null && c.rearms())
                line(Component.translatable("screen.feedback.skills.rearm." + r.skill().rearm().getSerializedName()), SKIN.dim(), null, 0);
            var gear = CombatGear.granting(minecraft.player, Feedback.id(r.cast()));
            var lender = Skills.lender(minecraft.player, r.cast());
            if (!lender.isEmpty())
                line(Component.translatable("screen.feedback.skills.equip.lent", lender.getHoverName()), SKIN.dim(), null, 0);
            else if (!gear.isEmpty())
                line(Component.translatable("screen.feedback.skills.equip.gear", gear.getHoverName()), SKIN.dim(), null, 0);
            int in = lastSlots.indexOf(r.cast());
            if (in >= 0)
                line(Component.translatable("screen.feedback.skills.equip.in", CombatKeys.castLabel(in)), SKIN.dim(), null, 0);
        }
        if (r.skill() != null)
            Styles.get().unlockers(r.skill().id()).stream().flatMap(u -> u.from().stream()).findFirst().ifPresent(parent ->
                    line(Component.translatable("screen.feedback.skills.opened_from", moveName(parent)), SKIN.dim(), null, 0));
        if (r.skill() != null)
            r.skill().needsFeature().ifPresent(f -> line(Component.translatable("screen.feedback.skills.needs_feature",
                    Component.translatableWithFallback("feature.feedback." + f, f)), SKIN.dim(), null, 0));
        for (int i = 0; i < r.needs().size(); i++)
            line(i > 0 ? Component.translatable("screen.feedback.skills.combo.or_else", stateName(r.needs().get(i)))
                    : Component.translatable(r.skill().consumes() ? "screen.feedback.skills.combo.uses" : "screen.feedback.skills.combo.needs", stateName(r.needs().get(i))),
                    SKIN.ink(), r.needs().get(i), i == 0 ? 5 : 2);
        for (int i = 0; i < r.leaves().size(); i++)
            line(Component.translatable("screen.feedback.skills.combo.leaves", stateName(r.leaves().get(i))), SKIN.ink(), r.leaves().get(i), i == 0 ? 5 : 2);
        Component desc = desc(r.mod(), r.cast() != null ? r.cast() : r.skill() == null ? "" : r.skill().id());
        if (!desc.getString().isEmpty())
            line(desc, SKIN.ink(), null, 7);
        if (c != null)
            line(Component.translatable("screen.feedback.skills.hint"), SKIN.dim(), null, 7);
        int h = 0;
        for (Line l : info)
            h += l.gap() + 10;
        infoScroll.setMax(h - bodyH());
    }

    private static Component desc(Modifier m, String move) {
        return m != null ? Component.translatable("skill.feedback.modifier." + m.getSerializedName() + ".desc")
                : Component.translatableWithFallback("skill.feedback.move." + move + ".desc", "");
    }

    private int panelH() {
        return height - BAR_H - TOP;
    }

    /** The height of the panel's text: under its head and over its button. */
    private int bodyH() {
        return panelH() - bodyTop() - 28;
    }

    private static int bodyTop() {
        return PAD + BIG + 8;
    }

    /** Picks row {@code i}, or nothing with -1. */
    private void pick(int i) {
        pickedIdx = i;
        picked = i < 0 ? null : rows.get(i).key();
        armed = i >= 0 && rows.get(i).cast() != null;
        buildInfo();
        infoScroll.snap(0);
        rebuildWidgets();
    }

    // --- widgets ----------------------------------------------------------------------------

    @Override
    protected void init() {
        opening.start();
        relayout();
        act = null;
        if (styles().isEmpty()) {
            addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), width / 2 - 30, height / 2 + 20, 60, 14));
            return;
        }
        int w = Math.min(width - 24, 200);
        addRenderableWidget(GuiStyle.tabs(SKIN, (width - w) / 2, 6, w, 14, List.of(Component.translatable("screen.feedback.skills.tab.styles"), Component.translatable("screen.feedback.skills.tab.equip")),
                () -> tab, this::show));
        if (tab == EQUIP)
            addRenderableWidget(hudButton((width - w) / 2));
        if (tab == STYLES) {
            for (Climb c : climbs) {
                if (c.level() >= Style.LEVELS || c.shut())
                    continue;
                int next = c.level() + 1;
                AbstractWidget plus = GuiStyle.primary(SKIN, Component.literal("+"), b -> PacketDistributor.sendToServer(new SkillBuyPayload(c.style().style(), next)),
                        c.textX() - 8 - PLUS, c.y() + (c.h() - c.ladderH() - 4 - PLUS) / 2, PLUS, PLUS, FSounds.UI_STAMP);
                plus.active = shown.free() > 0;
                addRenderableWidget(plus);
            }
        } else if (pickedIdx >= 0 && rows.get(pickedIdx).mod() != null) {
            Modifier m = rows.get(pickedIdx).mod();
            boolean in = lastMods.contains(m.getSerializedName());
            act = addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable(in ? "screen.feedback.skills.unequip" : "screen.feedback.skills.equip_button"),
                    b -> PacketDistributor.sendToServer(new CastPayloads.Equip(m.slot.ordinal(), in ? "" : m.getSerializedName())),
                    width - panelW() + PAD, TOP + panelH() - 22, panelW() - 2 * PAD, 14, FSounds.UI_STAMP));
        }
    }

    /** The cast HUD's layout, top right in {@code room} pixels: a press takes the next one. The name alone where the whole label does not fit. */
    private AbstractWidget hudButton(int room) {
        var layout = ClientSettings.castLayout();
        String key = "screen.feedback.skills.hud." + layout.name().toLowerCase(Locale.ROOT);
        Component name = Component.translatable(key), label = Component.translatable("screen.feedback.skills.hud", name);
        int most = room - 2 * MARGIN;
        if (font.width(label) + 8 > most)
            label = name;
        int w = Math.min(most, font.width(label) + 12);
        var b = GuiStyle.button(SKIN, label, p -> {
            var all = ClientSettings.CastLayout.values();
            ClientSettings.castLayout(all[(layout.ordinal() + 1) % all.length]);
            rebuildWidgets();
        }, width - MARGIN - w, 6, w, 14);
        b.setTooltip(Tooltip.create(Component.translatable(key + ".tip")));
        return b;
    }

    private void show(int next) {
        tab = next;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        if (minecraft.player == null)
            return;
        var cs = CastState.of(minecraft.player);
        SkillPools now = pools();
        for (Style t : lastStyles)
            if (now.level(t) > shown.level(t)) {
                flashStyle = t.style();
                flashAt = Util.getMillis();
                GuiSkin.play(FSounds.UI_PUNCH.get(), 1f);
                SKIN.cue(GuiSkin.Cue.FINISH);
            }
        if (!now.equals(shown) || styles() != lastStyles || !cs.slots().equals(lastSlots) || !cs.modifiers().equals(lastMods) || ++ticks % 10 == 0 && (!wornCasts().equals(worn) || !openedSkills().equals(opened)))
            rebuildWidgets();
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
        int acc = SKIN.accent();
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
        if (mouseY >= TOP && mouseY < height - FOOT)
            for (int r = 30; r > 0; r -= 6)
                g.fill(mouseX - r, mouseY - r, mouseX + r, mouseY + r, argb(5, acc));
    }

    /** One orb at a screen point: glow, body, ring, and an icon (a symbol in {@code hue}) or the first letter; dim if {@code full} is not. */
    private void orb(GuiGraphics g, int cx, int cy, int shape, int r, boolean full, boolean sel, boolean hot, ResourceLocation tex, int side, String letter, int acc, int hue) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (full || hot || sel)
            for (int k = 6; k >= 2; k -= 2)
                disc(g, shape, r + k, argb(hot || sel ? 34 : 15, acc));
        disc(g, shape, r, 0xFF05070C);
        disc(g, shape, r - 2, full ? argb(0xFF, mix(0x0A0C10, acc, 0.22f)) : 0xFF10151C);
        ring(g, shape, r, 2, argb(0xFF, full ? acc : mix(SKIN.dim(), acc, 0.45f)));
        if (sel)
            ring(g, shape, r + 3, 1, argb(0xFF, SKIN.ink()));
        int icon = 16; // pixel for pixel
        if (tex != null && side > 0) {
            g.pose().translate(0.5f, 0.5f, 0); // the box is 2r+1 wide, so its middle is half a pixel in
            picture(g, tex, -icon / 2, -icon / 2, icon, side, hue, 1f);
        } else if (!letter.isEmpty()) {
            String ch = letter.substring(0, 1).toUpperCase(Locale.ROOT);
            g.drawString(font, ch, -(font.width(ch) - 1) / 2, -3, full ? SKIN.ink() : SKIN.dim(), false); // width counts a trailing blank pixel
        }
        g.pose().popPose();
    }

    /** A fight state's icon on a dark plate. */
    private void chip(GuiGraphics g, int x, int y, FightState s) {
        if (chipMx >= x - 1 && chipMx <= x + CHIP && chipMy >= y - 1 && chipMy <= y + CHIP)
            overChip = s;
        g.fill(x - 1, y - 1, x + CHIP + 1, y + CHIP + 1, 0xFF05070C);
        FightPips.icon(g, s, x + 1, y + 1);
    }

    // --- render -----------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        opening.render(g, width, height, 0, 0, width, height, 0.3f, () -> renderBody(g, mouseX, mouseY, partialTick));
    }

    private void renderBody(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        g.fill(0, 0, width, height, 0x9005070C); // translucent: the world shows through
        SKIN.backdrop(g, 0, 0, width, height, now);
        if (lastStyles.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("screen.feedback.skills.empty"), width / 2, height / 2 - 10, SKIN.dim());
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        ambience(g, 0, height, now, mouseX, mouseY, 0);
        overChip = null;
        if (tab == STYLES)
            styles(g, mouseX, mouseY, now);
        else
            equip(g, mouseX, mouseY, now);
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (dragRow >= 0) {
            Row r = rows.get(dragRow);
            orb(g, mouseX, mouseY, r.shape(), r.r(), true, true, true, r.tex(), r.side(), r.name().getString(), r.hue(), r.hue());
        } else if (opening.settled())
            tips(g, mouseX, mouseY);
        g.pose().popPose();
    }

    // --- the styles tab ---------------------------------------------------------------------

    private void styles(GuiGraphics g, int mouseX, int mouseY, long now) {
        for (Style.Half half : Style.Half.values())
            g.drawString(font, halfName(half), blockX + half.ordinal() * (colW + MARGIN) + 2, blockY, SKIN.accent(), false);
        for (Climb c : climbs)
            climb(g, c, mouseX, mouseY, now);
        int top = footY + 3, w = Math.min(160, width - 2 * MARGIN);
        g.fillGradient(0, height - FOOT - 10, width, height, 0, 0xE0000000); // the hotbar shows through the glass here
        g.drawCenteredString(font, Component.translatable("screen.feedback.skills.left", shown.free()), width / 2, top, shown.free() > 0 ? 0xFF000000 | StyleHue.POINTS : SKIN.ink());
        SKIN.bar(g, (width - w) / 2, top + 12, w, 3, shown.toNext(), -1);
        g.drawCenteredString(font, foot, width / 2, top + 21, SKIN.dim());
    }

    private void climb(GuiGraphics g, Climb c, int mouseX, int mouseY, long now) {
        boolean away = c.shut() && c.level() == 0;
        int tint = away ? mix(0x20242C, SKIN.dim(), 0.45f) : mix(SKIN.dim(), c.hue(), c.level() > 0 ? 1f : 0.45f);
        g.fill(c.x() + 1, c.y() + 1, c.x() + c.w() - 1, c.y() + c.h() - 1, 0xE00B0E16);
        g.fillGradient(c.x() + 2, c.y() + 2, c.x() + c.w() - 2, c.y() + c.h() / 2, argb(c.level() > 0 ? 0x38 : 0x18, c.hue()), argb(0, c.hue()));
        sprite(g, "frame", c.x(), c.y(), c.w(), c.h(), tint);
        if (over(c, mouseX, mouseY))
            SKIN.row(g, c.x(), c.y(), c.w(), c.h(), false, true);
        int mid = c.y() + (c.h() - c.ladderH() - 4) / 2 + 1, y = mid - c.under().size() * 5, left = c.x() + 6;
        ResourceLocation emblem = c.w() >= EMBLEM_ROW ? tex("style_" + c.style().style()) : null;
        if (emblem != null) {
            sprite(g, "socket", left, mid - SOCKET / 2, SOCKET, SOCKET, tint);
            float lit = away ? 0.35f : 1f;
            g.setColor(lit, lit, lit, 1f);
            g.blit(emblem, left + (SOCKET - EMBLEM) / 2, mid - EMBLEM / 2, 0, 0, EMBLEM, EMBLEM, EMBLEM, EMBLEM);
            g.setColor(1f, 1f, 1f, 1f);
        }
        if (c.w() >= EMBLEM_ROW)
            left += SOCKET + 6;
        for (Text t : c.under()) {
            g.drawString(font, t.text(), left, y, t.colour(), false);
            y += 10;
        }
        y = mid - c.next().size() * 5;
        for (Text t : c.next()) {
            g.drawString(font, t.text(), c.textX(), y, t.colour(), false);
            y += 10;
        }
        ladder(g, c, rungAt(c, mouseX, mouseY), now);
    }

    /** A grey piece of the screen's own art, tinted. */
    private static void sprite(GuiGraphics g, String name, int x, int y, int w, int h, int tint) {
        RenderSystem.enableBlend();
        g.setColor((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 1f);
        g.blitSprite(Feedback.id("style/" + name), x, y, w, h);
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** The style's ladder lying along the foot of its row: two rails and a rung a level, lit as far as it is climbed, with the icon of what each rung teaches. */
    private void ladder(GuiGraphics g, Climb c, int hover, long now) {
        int y = c.ladderY(), high = c.ladderH(), x0 = c.rungX(0), x1 = c.rungX(Style.LEVELS), climbed = c.rungX(c.level());
        int off = mix(0x10141C, SKIN.dim(), 0.55f), on = c.hue();
        float f = c.style().style().equals(flashStyle) ? 1 - (now - flashAt) / (float) FLASH_MS : 0;
        float beat = ClientSettings.reduceMotion() ? 0.5f : 0.5f + 0.5f * Mth.sin(now / 420f);
        g.fill(x0, y, x1 + 2, y + high, 0xFF0A0C12);
        for (int n = 1; n <= Style.LEVELS; n++) {
            int a = c.rungX(n - 1) + 2, b = c.rungX(n);
            boolean have = n <= c.level(), next = n == c.level() + 1 && !c.shut() && shown.free() > 0, closed = !have && cap(c.style(), n) != Skills.Refusal.NONE;
            if (have)
                g.fill(a, y + 2, b, y + high - 2, argb(0x70, c.hue()));
            Style.Level gives = c.style().level(n);
            String id = gives.skill().map(Style.Skill::id).or(() -> gives.modifier().map(Modifier::getSerializedName)).orElse(null);
            if (id != null && c.icons())
                rungIcon(g, c, id, gives.modifier().isPresent(), a, y + 2, have ? 1f : next ? 0.6f + 0.2f * beat : closed ? 0.18f : 0.42f);
            else if (id != null) { // something to learn here
                int cx = (a + b) / 2;
                g.fill(cx - 1, y + high / 2 - 1, cx + 2, y + high / 2 + 2, have ? 0xFFFFFFFF : argb(0xFF, closed ? off : mix(SKIN.dim(), c.hue(), 0.6f)));
            }
            if (next)
                g.renderOutline(a, y + 2, b - a, high - 4, argb((int) (0x50 + 0x90 * beat), c.hue()));
            if (n == c.level() && f > 0)
                g.fill(a, y, b, y + high, argb((int) (0xFF * f), 0xFFFFFF));
            if (n == hover)
                g.fill(a, y + 2, b, y + high - 2, 0x40FFFFFF);
            sprite(g, "rung", b, y, 2, high, have ? on : off);
        }
        sprite(g, "rung", x0, y, 2, high, c.level() > 0 ? on : off);
        for (int rail : new int[]{y, y + high - 2}) {
            if (climbed < x1)
                sprite(g, "rail", climbed + 2, rail, x1 - climbed, 2, off);
            if (climbed > x0)
                sprite(g, "rail", x0, rail, climbed - x0 + 2, 2, on);
        }
    }

    /** What a rung teaches: its icon at {@code light}, or its first letter until it has one. A modifier's icon has no ground of its own. */
    private void rungIcon(GuiGraphics g, Climb c, String id, boolean modifier, int x, int y, float light) {
        ResourceLocation tex = tex(id);
        if (tex != null) {
            if (!modifier)
                g.fill(x, y, x + 16, y + 16, argb((int) (0xE0 * light), 0x05070C)); // a symbol is lost on a rung lit in its own colour
            picture(g, tex, x, y, 16, icon(id), c.hue(), light);
        } else {
            String ch = (modifier ? Component.translatable("skill.feedback.modifier." + id).getString() : moveName(id)).substring(0, 1);
            g.drawString(font, ch, x + (17 - font.width(ch)) / 2, y + 4, 0xFF000000 | mix(0x10141C, c.hue(), light), false);
        }
    }

    private static boolean over(Climb c, double mx, double my) {
        return mx >= c.x() && mx < c.x() + c.w() && my >= c.y() && my < c.y() + c.h();
    }

    /** The level whose rung is under the pointer, or 0. */
    private static int rungAt(Climb c, double mx, double my) {
        if (my < c.ladderY() - 2 || my >= c.ladderY() + c.ladderH() + 3)
            return 0;
        for (int n = 1; n <= Style.LEVELS; n++)
            if (mx > c.rungX(n - 1) && mx <= c.rungX(n))
                return n;
        return 0;
    }

    /** All that level {@code n} of {@code t} gives. */
    private List<FormattedCharSequence> rungTip(Style t, int n) {
        Style.Level l = t.level(n);
        List<FormattedCharSequence> tip = new ArrayList<>(font.split(Component.translatable("screen.feedback.skills.level", styleName(t.style()), n).withColor(hue(t)), TIP_W));
        if (n <= shown.level(t))
            tip.addAll(font.split(Component.translatable("screen.feedback.skills.owned").withStyle(ChatFormatting.GRAY), TIP_W));
        else if (cap(t, n) != Skills.Refusal.NONE)
            tip.addAll(font.split(((net.minecraft.network.chat.MutableComponent) why(t, n)).withStyle(ChatFormatting.GRAY), TIP_W));
        String teaches = teaches(l);
        if (teaches != null) {
            String kind = l.modifier().isPresent() ? "modifier" : Casts.find(l.skill().get().id()) != null ? "cast" : "passive";
            tip.addAll(font.split(Component.literal(teaches + ", ").append(Component.translatable("screen.feedback.skills.kind." + kind)), TIP_W));
            tip.addAll(font.split(((net.minecraft.network.chat.MutableComponent) desc(l.modifier().orElse(null), l.skill().map(Style.Skill::id).orElse(""))).withStyle(ChatFormatting.GRAY), TIP_W));
        }
        String stat = "skill.feedback.stat." + l.stat().getSerializedName();
        tip.addAll(font.split(Component.translatable(stat), TIP_W));
        tip.addAll(font.split(Component.translatable(stat + ".desc", l.stat().figure(l.amount())).withStyle(ChatFormatting.GRAY), TIP_W));
        float have = Stats.of(minecraft.player, l.stat());
        if (have > 0)
            tip.addAll(font.split(Component.translatable("screen.feedback.skills.total", Component.translatable(stat + ".short", l.stat().figure(have))).withStyle(ChatFormatting.DARK_GRAY), TIP_W));
        return tip;
    }

    // --- the equip tab ----------------------------------------------------------------------

    private void equip(GuiGraphics g, int mouseX, int mouseY, long now) {
        scroll.update();
        infoScroll.update();
        float beat = 0.5f + 0.5f * Mth.sin(now / 420f);
        int sy = scroll.px(), split = width - panelW(), hover = opening.settled() && dragRow < 0 ? rowAt(mouseX, mouseY) : -1;
        if (rows.isEmpty())
            g.drawCenteredString(font, fit(Component.translatable("screen.feedback.skills.nothing").getString(), split - 2 * MARGIN), split / 2, (TOP + height - BAR_H) / 2 - 4, SKIN.dim());
        g.enableScissor(0, TOP, split, height - BAR_H);
        for (Head h : heads)
            g.drawString(font, h.text(), MARGIN, h.y() - sy + 2, SKIN.accent(), false);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int cy = r.y() - sy;
            if (cy < TOP - CELL_H || cy > height - BAR_H + CELL_H)
                continue;
            orb(g, r.x(), cy, r.shape(), r.r(), true, i == pickedIdx, i == hover, r.tex(), r.side(), r.name().getString(), r.hue(), r.hue());
            FightState link = hover < 0 || hover == i ? null : shared(rows.get(hover), r) != null ? shared(rows.get(hover), r) : shared(r, rows.get(hover));
            if (link != null) { // one sets the other up, through this state
                g.pose().pushPose();
                g.pose().translate(r.x(), cy, 0);
                ring(g, r.shape(), r.r() + 3, 1, argb(0xFF, link.colour));
                g.pose().popPose();
            }
            for (int k = 0; k < r.label().length; k++)
                g.drawString(font, r.label()[k], r.x() + 18, cy - r.label().length * 9 / 2 + k * 9 + 1, i == pickedIdx || i == hover ? 0xFF000000 | r.hue() : SKIN.ink(), false);
        }
        g.disableScissor();
        SKIN.scrollbar(g, split - 6, TOP, height - TOP - BAR_H, height - TOP - BAR_H + Math.round(scroll.max()), height - TOP - BAR_H, sy);
        details(g, mouseX, mouseY);
        bar(g, mouseX, mouseY, beat);
    }

    /** The panel that tells all of the picked row. */
    private void details(GuiGraphics g, int mouseX, int mouseY) {
        int w = panelW(), x = width - w, mid = PAD + BIG / 2;
        g.fill(x, 0, width, TOP, 0xE005070C); // the game's effect icons lie behind the layout button
        g.fill(x, TOP, width, TOP + panelH(), 0xB005070C); // the glass alone lets the world show through the text
        SKIN.panel(g, x, TOP, w, panelH());
        if (pickedIdx < 0) {
            int y = TOP + PAD;
            for (FormattedCharSequence s : font.split(Component.translatable("screen.feedback.skills.pick"), w - 2 * PAD)) {
                g.drawString(font, s, x + PAD, y, SKIN.dim(), false);
                y += 10;
            }
            return;
        }
        Row r = rows.get(pickedIdx);
        g.pose().pushPose();
        g.pose().translate(x + mid, TOP + mid, 0);
        disc(g, SQUARE, BIG / 2 + 2, 0xFF05070C);
        ring(g, SQUARE, BIG / 2 + 2, 1, argb(0xFF, r.hue()));
        g.pose().translate(0.5f, 0.5f, 0); // BIG is even, its box odd
        if (r.tex() != null && r.side() > 0) {
            picture(g, r.tex(), -BIG / 2, -BIG / 2, BIG, r.side(), r.hue(), 1f);
        } else {
            String ch = r.name().getString().substring(0, 1).toUpperCase(Locale.ROOT);
            g.pose().scale(4f, 4f, 1f);
            g.pose().translate(-(font.width(ch) - 1) / 2f, -3.5f, 0); // the glyph is 7 tall; width counts a blank pixel
            g.drawString(font, ch, 0, 0, SKIN.ink(), false);
        }
        g.pose().popPose();
        int tx = x + PAD + BIG + 8, y = TOP + mid - (infoName.size() * 10 + 11) / 2;
        for (FormattedCharSequence s : infoName) {
            g.drawString(font, s, tx, y, 0xFF000000 | r.hue(), false);
            y += 10;
        }
        g.drawString(font, infoKind, tx, y + 2, SKIN.dim(), false);
        int by = TOP + bodyTop(), bh = bodyH();
        chipMx = opening.settled() && dragRow < 0 && mouseY >= by && mouseY < by + bh ? mouseX : Integer.MIN_VALUE;
        chipMy = mouseY;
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
            SKIN.scrollbar(g, width - 6, by, bh, bh + Math.round(infoScroll.max()), bh, infoScroll.px());
    }

    /** The cast slots and modifier sockets, with their key and socket names beneath. */
    private void bar(GuiGraphics g, int mouseX, int mouseY, float beat) {
        int top = height - BAR_H, cy = top + 17, over = opening.settled() ? slotAt(mouseX, mouseY) : -1, last = SLOTS + SOCKETS - 1;
        Row take = dragRow >= 0 ? rows.get(dragRow) : pickedIdx >= 0 ? rows.get(pickedIdx) : null;
        SKIN.plaque(g, slotCx[0] - CAST_W / 2 - 4, top + 1, slotCx[last] - slotCx[0] + (CAST_W + SOCK_W) / 2 + 8, BAR_H - 3);
        int divide = (slotCx[SLOTS - 1] + CAST_W / 2 + slotCx[SLOTS] - SOCK_W / 2) / 2;
        g.fill(divide, top + 6, divide + 1, top + BAR_H - 6, argb(0x80, SKIN.dim()));
        for (int i = 0; i <= last; i++) {
            boolean sock = i >= SLOTS, full = !slotMove[i].isEmpty();
            boolean target = take != null && (sock ? take.mod() != null && take.mod().slot.ordinal() == i - SLOTS : take.cast() != null && (dragRow >= 0 || armed));
            if (target) {
                g.pose().pushPose();
                g.pose().translate(slotCx[i], cy, 0);
                ring(g, sock ? DIAMOND : SQUARE, sock ? MOD_R + 2 : SLOT_R + 3, 1, argb((int) (0x60 + 0xA0 * beat), SKIN.accent()));
                g.pose().popPose();
            }
            orb(g, slotCx[i], cy, sock ? DIAMOND : SQUARE, sock ? MOD_R : SLOT_R, full, false, i == over && (dragRow < 0 || target), slotTex[i], slotSide[i], slotMove[i], SKIN.accent(), slotHue[i]);
            g.drawCenteredString(font, slotLabel[i], slotCx[i], top + 33, full ? SKIN.ink() : SKIN.dim());
        }
    }

    private void tips(GuiGraphics g, int mouseX, int mouseY) {
        if (tab == STYLES) {
            for (Climb c : climbs)
                if (over(c, mouseX, mouseY)) {
                    int n = rungAt(c, mouseX, mouseY);
                    g.renderTooltip(font, n > 0 ? rungTip(c.style(), n) : c.tip(), mouseX, mouseY);
                }
            return;
        }
        int slot = slotAt(mouseX, mouseY);
        if (overChip != null)
            g.renderTooltip(font, font.split(Component.translatable("fight_state.feedback." + overChip.getSerializedName() + ".tip").withStyle(ChatFormatting.GRAY), TIP_W), mouseX, mouseY);
        else if (slot >= 0)
            g.renderTooltip(font, slotTip[slot], mouseX, mouseY);
    }

    /** The dimming is the opening's. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClose() {
        opening.close();
    }

    // --- input ------------------------------------------------------------------------------

    /** The learned skill under the pointer on the equip tab, or -1. */
    private int rowAt(double mx, double my) {
        if (tab != EQUIP || my < TOP || my >= height - BAR_H || mx >= width - panelW())
            return -1;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (mx >= r.x() - 15 && mx < r.x() - 15 + cellW && Math.abs(my + scroll.px() - r.y()) < CELL_H / 2)
                return i;
        }
        return -1;
    }

    /** The cast slot (0..4) or socket (5..7) under the pointer on the equip tab, else -1. */
    private int slotAt(double mx, double my) {
        if (tab != EQUIP || my < height - BAR_H + 4 || my > height - 2)
            return -1;
        for (int i = 0; i < SLOTS + SOCKETS; i++)
            if (Math.abs(mx - slotCx[i]) <= (i < SLOTS ? CAST_W : SOCK_W) / 2)
                return i;
        return -1;
    }

    private void clickSlot(int s) {
        Row r = pickedIdx < 0 ? null : rows.get(pickedIdx);
        if (s < SLOTS) {
            if (armed && r != null && r.cast() != null) {
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, slotMove[s].equals(r.cast()) ? "" : r.cast()));
                SKIN.cue(GuiSkin.Cue.SEAT);
            } else if (!slotMove[s].isEmpty())
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, ""));
            armed = false;
            return;
        }
        boolean fits = r != null && r.mod() != null && r.mod().slot.ordinal() == s - SLOTS && !slotMove[s].equals(r.mod().getSerializedName());
        if (!fits && slotMove[s].isEmpty())
            return;
        PacketDistributor.sendToServer(new CastPayloads.Equip(s - SLOTS, fits ? r.mod().getSerializedName() : ""));
        GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!opening.settled())
            return true;
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;
        if (button != 0)
            return false;
        if (tab == STYLES) {
            for (Climb c : climbs) {
                int n = over(c, mouseX, mouseY) ? rungAt(c, mouseX, mouseY) : 0;
                if (n > 0 && n <= c.level() && teaches(c.style().level(n)) != null) { // learned: on to where it is equipped
                    GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
                    picked = c.style().style() + "/" + n;
                    armed = c.style().level(n).skill().filter(k -> Casts.find(k.id()) != null).isPresent();
                    infoScroll.snap(0);
                    show(EQUIP);
                    return true;
                }
            }
            return true;
        }
        int s = slotAt(mouseX, mouseY);
        if (s >= 0) {
            clickSlot(s);
            return true;
        }
        pressRow = rowAt(mouseX, mouseY);
        pressX = mouseX;
        pressY = mouseY;
        dragRow = -1;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (pressRow < 0)
            return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        Row r = rows.get(pressRow);
        if (dragRow < 0 && Math.abs(mouseX - pressX) + Math.abs(mouseY - pressY) > 3 && (r.cast() != null || r.mod() != null))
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
            } else if (rowAt(mouseX, mouseY) == pressed) {
                GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
                pick(pressed == pickedIdx ? -1 : pressed);
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab != EQUIP)
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        (mouseX >= width - panelW() ? infoScroll : scroll).by((float) -scrollY * 20);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (KEY.matches(key, scan) && !opening.closing()) {
            onClose();
            return true;
        }
        Row r = pickedIdx < 0 ? null : rows.get(pickedIdx);
        if (tab == EQUIP && r != null && r.cast() != null && opening.settled())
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
