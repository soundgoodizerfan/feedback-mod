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

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillBuyPayload;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillPools;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTrees;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.TreeHue;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitCasts;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The combat skill screen, opened with K: a full-window glass screen with no pan and no zoom. A strip across the top holds the title, the
 * tree's points and a tab per tree. The middle scrolls vertically: the tree's trunk sits centred in a header row (a root, and the single
 * children it leads through), and under it each limb is one fixed-width panel, the panels packed onto the shortest column. A panel lists its
 * nodes depth first, indented along the first requirement, each a small orb ringed by its state with a glyph (* learned, + ready, ! too dear,
 * - locked), its name, and chips for the combo states it needs and leaves. Gear-granted casts that no node gives sit in a "Worn gear" panel.
 * Hovering a row draws the rows it feeds and the rows that feed it. The bottom bar shows the picked row, the five cast slots and the three
 * modifier sockets; a row is slotted by click, by the cast keys or by dragging it to the slot. The server decides every purchase and every
 * slot; this only asks and draws what the {@link CastState} says.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class SkillTreeScreen extends Screen {

    public static final KeyMapping KEY = new KeyMapping("key.feedback.skills", InputConstants.KEY_K, "key.categories.feedback");

    private static final int STRIP_H = 34, BAR_H = 62, RH = 18, R = 8, IND = 12, PW = 200, GAP = 8, MARGIN = 8, CHIP = 10, TITLE_H = 14;
    private static final int CAST_W = 26, SOCK_W = 38, SLOT_R = 10, BTN_W = 66, SLOTS = CastState.SLOTS, SOCKETS = Modifier.Slot.values().length;
    private static final GuiSkin SKIN = GuiSkin.GLASS;

    private enum State { OWNED, BUYABLE, SHORT, LOCKED }

    /**
     * One line of a panel or the header. {@code key} is the node id, or {@code worn/<cast>}; {@code node} is null for a worn cast. {@code x} and
     * {@code w} are the row's box (the orb sits {@code depth} steps in); {@code parent} is the row index of the first requirement in the same
     * panel, or -1.
     */
    private record Row(String key, SkillTree.Node node, String cast, Modifier mod, Component name, String cut, int x, int y, int w, int nameX,
            int depth, int parent, String tag, int chipsW, FightState need, List<FightState> leaves, ResourceLocation tex, int side) {
    }

    private record Panel(int x, int y, int w, int h, String title) {
    }

    /** A vertical bracket over an exclusive group: x, the first and last member's centre, and the member rows. */
    private record Bracket(int x, int y0, int y1, int[] members) {
    }

    /** One mote of a purchase burst, in content coordinates. */
    private record Spark(float x, float y, float vx, float vy, long born) {
    }

    private final Opening opening = new Opening(SKIN);
    private final GuiStyle.Scroll scroll = new GuiStyle.Scroll();
    private final Map<String, Integer> iconSide = new HashMap<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final Random fx = new Random();

    private int tab;
    /** The screen's hue: eased toward the tab's colour, so switching tabs washes from one to the next. */
    private float[] tint;
    private long tintAt;

    // layout: rebuilt only when the tab, the window, the trees or the worn casts change
    private final List<Row> rows = new ArrayList<>();
    private final List<Panel> panels = new ArrayList<>();
    private final List<Bracket> brackets = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>();
    private int headN, contentH, lastW, lastH, ticks;
    private boolean layoutDirty = true;
    private List<SkillTree> lastTrees = List.of();
    private List<String> worn = List.of();
    /** Per row: the rows it feeds and the rows that feed it, through the combo states. */
    private int[][] feeds = new int[0][], fedBy = new int[0][];
    private State[] st = new State[0];
    private SkillPools shown = SkillPools.EMPTY;

    // the bar
    private final int[] slotCx = new int[SLOTS + SOCKETS];
    private final String[] slotLabel = new String[SLOTS + SOCKETS], slotMove = new String[SLOTS + SOCKETS];
    private final ResourceLocation[] slotTex = new ResourceLocation[SLOTS + SOCKETS];
    private final int[] slotSide = new int[SLOTS + SOCKETS];
    private final Component[] slotTip = new Component[SLOTS + SOCKETS];
    private List<String> lastSlots = List.of(), lastMods = List.of();
    private int infoW;
    private final String[] lineText = new String[5];
    private final int[] lineCol = new int[5];
    private List<FormattedCharSequence> infoTip = List.of();
    private boolean infoCut;

    // picking and dragging
    private String picked;
    private int pickedIdx = -1;
    /** Whether the pick is an owned cast that the next click on a cast slot puts there. */
    private boolean armed;
    private int pressRow = -1, dragRow = -1;
    private double pressX, pressY;
    private int tipFor = -1;
    private List<FormattedCharSequence> tipLines = List.of();
    private String flashKey;
    private long flashAt;

    private SkillTreeScreen() {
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
        Minecraft.getInstance().setScreen(new SkillTreeScreen());
    }

    // --- data -------------------------------------------------------------------------------

    private List<SkillTree> trees() {
        return SkillTrees.get().trees();
    }

    private SkillTree tree() {
        var all = trees();
        return all.isEmpty() ? null : all.get(Math.min(tab, all.size() - 1));
    }

    private SkillPools pools() {
        return SkillPools.of(Minecraft.getInstance().player);
    }

    private static Component treeName(String id) {
        return Component.translatableWithFallback("skill.feedback.tree." + id, id);
    }

    private static Component nodeName(SkillTree t, String id) {
        return Component.translatableWithFallback("skill.feedback.node." + t.tree() + "." + id, id);
    }

    private static Component stateName(FightState s) {
        return Component.translatable("fight_state.feedback." + s.getSerializedName());
    }

    /** The move's name, or its id until the lang has one. */
    private static String moveName(String move) {
        return Component.translatableWithFallback("skill.feedback.move." + move, move).getString();
    }

    /** The casts the player can use that no bought node gives: worn rings, bangles and exo modules. */
    private List<String> wornCasts() {
        var p = minecraft.player;
        SkillPools pl = pools();
        List<String> out = new ArrayList<>();
        for (Casts.Cast c : Casts.ALL) {
            boolean bought = false;
            for (SkillTrees.Unlocker u : SkillTrees.get().unlockers(c.id()))
                bought |= pl.has(u.tree(), u.node().id());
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

    private boolean available(SkillTree t, SkillTree.Node n) {
        SkillPools p = pools();
        return !p.has(t.tree(), n.id()) && n.requires().stream().allMatch(r -> p.has(t.tree(), r)) && rival(t, n) == null;
    }

    /** The owned node that shares {@code n}'s exclusive tag, or null: a variant cannot be bought beside it. */
    private SkillTree.Node rival(SkillTree t, SkillTree.Node n) {
        if (n.exclusive().isEmpty())
            return null;
        SkillPools p = pools();
        for (SkillTree.Node o : t.nodes())
            if (o != n && n.exclusive().equals(o.exclusive()) && p.has(t.tree(), o.id()))
                return o;
        return null;
    }

    private State state(SkillTree t, SkillTree.Node n) {
        SkillPools p = pools();
        if (p.has(t.tree(), n.id()))
            return State.OWNED;
        if (!available(t, n))
            return State.LOCKED;
        return p.points(t.pool()) >= n.cost() ? State.BUYABLE : State.SHORT;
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

    private Component statusText(SkillTree t, SkillTree.Node n, State s) {
        return switch (s) {
            case OWNED -> Component.translatable("screen.feedback.skills.owned");
            case LOCKED -> Component.translatable("screen.feedback.skills.locked", missing(t, n));
            case SHORT -> Component.translatable("screen.feedback.skills.short");
            case BUYABLE -> Component.translatable("screen.feedback.skills.ready");
        };
    }

    private Component missing(SkillTree t, SkillTree.Node n) {
        List<Component> need = new ArrayList<>();
        SkillTree.Node rival = rival(t, n);
        if (rival != null)
            need.add(Component.translatable("screen.feedback.skills.excludes", nodeName(t, rival.id())));
        for (String r : n.requires())
            if (!pools().has(t.tree(), r))
                need.add(Component.translatable("screen.feedback.skills.needs", nodeName(t, r)));
        return ComponentUtils.formatList(need, Component.literal(", "));
    }

    private Component effectText(SkillTree.Effect e) {
        if (e.unlock().isPresent())
            return Component.translatable("skill.feedback.unlock",
                    Component.translatableWithFallback("skill.feedback.move." + e.unlock().get(), e.unlock().get()));
        if (e.modifier().isPresent())
            return Component.translatable("skill.feedback.equip_modifier",
                    Component.translatableWithFallback("skill.feedback.modifier." + e.modifier().get().getSerializedName(), e.modifier().get().getSerializedName()));
        String fig = e.figure().get().getSerializedName();
        return Component.translatableWithFallback("skill.feedback.figure." + fig, fig + " %s",
                String.format(Locale.ROOT, "%+.2f", e.amount()).replaceAll("\\.?0+$", ""));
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

    /** The texture name of the node that unlocks {@code move} (or seats modifier {@code move}), else the move's own name. */
    private String iconName(String move, boolean modifier) {
        for (SkillTree t : trees())
            for (SkillTree.Node n : t.nodes()) {
                boolean hit = modifier ? n.effect().modifier().filter(m -> m.getSerializedName().equals(move)).isPresent()
                        : n.effect().unlock().filter(move::equals).isPresent();
                if (hit && icon(n.id()) > 0)
                    return n.id();
            }
        return move;
    }

    private ResourceLocation tex(String name) {
        return icon(name) > 0 ? Feedback.id("textures/gui/skill/" + name + ".png") : null;
    }

    private static int chipsWidth(FightState need, List<FightState> leaves) {
        int w = need == null ? 0 : CHIP;
        if (!leaves.isEmpty())
            w += (need == null ? 0 : 2) + 7 + leaves.size() * (CHIP + 1) - 1;
        return w;
    }

    /** A row at {@code x, y}; {@code w} 0 sizes it to its content (the header). */
    private Row makeRow(String key, SkillTree.Node n, String cast, Modifier mod, Component name, int x, int y, int w, int depth, int parent) {
        FightState need = n == null ? null : n.needs().orElse(null);
        List<FightState> leaves = n == null ? List.of() : n.leaves();
        String tag = mod == null ? null : Component.translatable("screen.feedback.skills.socket." + mod.slot.name().toLowerCase(Locale.ROOT)).getString();
        int chips = tag != null ? font.width(tag) : chipsWidth(need, leaves);
        String full = name.getString();
        int lead = depth * IND + 2 * R + 4;
        if (w == 0)
            w = Math.min(200, lead + font.width(full) + (chips > 0 ? chips + 8 : 0) + 8);
        int nameX = x + lead;
        String cut = fit(full, x + w - 4 - chips - (chips > 0 ? 4 : 0) - nameX);
        String id = n != null ? n.id() : iconName(cast, false);
        return new Row(key, n, cast, mod, name, cut, x, y, w, nameX, depth, parent, tag, chips, need, leaves, tex(id), icon(id));
    }

    private static int count(Map<String, List<SkillTree.Node>> kids, SkillTree.Node n) {
        int c = 1;
        for (SkillTree.Node k : kids.getOrDefault(n.id(), List.of()))
            c += count(kids, k);
        return c;
    }

    /** One limb, depth first: a row per node, a child under its first requirement. */
    private void addLimb(SkillTree t, Map<String, List<SkillTree.Node>> kids, SkillTree.Node n, int depth, int parent, int x, int w, int[] y) {
        int me = rows.size();
        String unlock = n.effect().unlock().filter(m -> Casts.find(m) != null).orElse(null);
        rows.add(makeRow(n.id(), n, unlock, n.effect().modifier().orElse(null), nodeName(t, n.id()), x, y[0], w, depth, parent));
        y[0] += RH;
        for (SkillTree.Node k : kids.getOrDefault(n.id(), List.of()))
            addLimb(t, kids, k, depth + 1, me, x, w, y);
    }

    private void relayout() {
        layoutDirty = false;
        pressRow = dragRow = -1; // row indices from the old layout
        lastW = width;
        lastH = height;
        lastTrees = trees();
        rows.clear();
        panels.clear();
        brackets.clear();
        index.clear();
        headN = 0;
        contentH = 0;
        int barTop = height - BAR_H, slotsW = SLOTS * CAST_W + 8 + SOCKETS * SOCK_W, slotsLeft = width - 8 - BTN_W - 10 - slotsW;
        infoW = slotsLeft - 20;
        int x = slotsLeft;
        for (int i = 0; i < SLOTS + SOCKETS; i++) {
            if (i == SLOTS)
                x += 8;
            int cell = i < SLOTS ? CAST_W : SOCK_W;
            slotCx[i] = x + cell / 2;
            x += cell;
            slotLabel[i] = fit(i < SLOTS ? CombatKeys.castLabel(i).getString()
                    : Component.translatable("screen.feedback.skills.socket." + Modifier.Slot.values()[i - SLOTS].name().toLowerCase(Locale.ROOT)).getString(), cell - 2);
        }
        SkillTree t = tree();
        if (t == null) {
            scroll.setMax(0);
            return;
        }
        Map<String, List<SkillTree.Node>> kids = new HashMap<>();
        List<SkillTree.Node> roots = new ArrayList<>();
        for (SkillTree.Node n : t.nodes()) {
            String first = n.requires().isEmpty() ? null : n.requires().get(0);
            if (first == null || t.node(first).isEmpty())
                roots.add(n);
            else
                kids.computeIfAbsent(first, k -> new ArrayList<>()).add(n);
        }
        // the header: the roots, and while a lone root has a lone child, that child too
        List<SkillTree.Node> head = new ArrayList<>(roots);
        List<SkillTree.Node> limbs = new ArrayList<>();
        if (roots.size() == 1) {
            SkillTree.Node tail = roots.get(0);
            while (kids.getOrDefault(tail.id(), List.of()).size() == 1) {
                tail = kids.get(tail.id()).get(0);
                head.add(tail);
            }
            limbs.addAll(kids.getOrDefault(tail.id(), List.of()));
        } else
            for (SkillTree.Node r : roots)
                limbs.addAll(kids.getOrDefault(r.id(), List.of()));
        int top = STRIP_H + MARGIN;
        if (!head.isEmpty()) {
            List<Row> hr = new ArrayList<>();
            int total = (head.size() - 1) * 12;
            for (SkillTree.Node n : head) {
                Row r = makeRow(n.id(), n, n.effect().unlock().filter(m -> Casts.find(m) != null).orElse(null), n.effect().modifier().orElse(null),
                        nodeName(t, n.id()), 0, top, 0, 0, -1);
                hr.add(r);
                total += r.w();
            }
            int hx = (width - total) / 2;
            for (Row r : hr) {
                rows.add(new Row(r.key(), r.node(), r.cast(), r.mod(), r.name(), r.cut(), hx, r.y(), r.w(), hx + r.nameX(), 0, -1, r.tag(), r.chipsW(),
                        r.need(), r.leaves(), r.tex(), r.side()));
                hx += r.w() + 12;
            }
            headN = rows.size();
            top += RH + 12;
        }
        // panels, masonry: in order, each on the shortest column
        int[] heights = new int[limbs.size() + (worn.isEmpty() ? 0 : 1)];
        for (int i = 0; i < limbs.size(); i++)
            heights[i] = 2 * 4 + count(kids, limbs.get(i)) * RH;
        if (!worn.isEmpty())
            heights[limbs.size()] = 2 * 4 + TITLE_H + worn.size() * RH;
        int availW = width - 2 * MARGIN - 6, pw = Math.min(PW, availW);
        int cols = Math.max(1, Math.min(Math.max(1, heights.length), (availW + GAP) / (pw + GAP)));
        int x0 = (width - (cols * pw + (cols - 1) * GAP)) / 2;
        int[] colH = new int[cols];
        Arrays.fill(colH, top);
        for (int i = 0; i < heights.length; i++) {
            int c = 0;
            for (int k = 1; k < cols; k++)
                if (colH[k] < colH[c])
                    c = k;
            int px = x0 + c * (pw + GAP), py = colH[c];
            colH[c] += heights[i] + GAP;
            boolean isWorn = i >= limbs.size();
            panels.add(new Panel(px, py, pw, heights[i], isWorn ? Component.translatable("screen.feedback.skills.worn").getString() : null));
            int[] y = {py + 4 + (isWorn ? TITLE_H : 0)};
            int first = rows.size();
            if (isWorn)
                for (String id : worn) {
                    rows.add(makeRow("worn/" + id, null, id, null, Component.literal(moveName(id)), px + 6, y[0], pw - 10, 0, -1));
                    y[0] += RH;
                }
            else
                addLimb(t, kids, limbs.get(i), 0, -1, px + 6, pw - 10, y);
            Map<String, List<Integer>> groups = new HashMap<>();
            for (int k = first; k < rows.size(); k++) {
                Row r = rows.get(k);
                if (r.node() != null && r.node().exclusive().isPresent())
                    groups.computeIfAbsent(r.node().exclusive().get(), g -> new ArrayList<>()).add(k);
            }
            for (List<Integer> grp : groups.values())
                if (grp.size() > 1)
                    brackets.add(new Bracket(px + 2, rows.get(grp.get(0)).y() + RH / 2, rows.get(grp.get(grp.size() - 1)).y() + RH / 2,
                            grp.stream().mapToInt(Integer::intValue).toArray()));
        }
        for (int h : colH)
            contentH = Math.max(contentH, h);
        contentH += MARGIN - GAP;
        for (int i = 0; i < rows.size(); i++)
            index.put(rows.get(i).key(), i);
        scroll.setMax(contentH - (height - BAR_H));
        // the combo links: a row feeds every row that needs a state it leaves
        feeds = new int[rows.size()][];
        fedBy = new int[rows.size()][];
        List<List<Integer>> out = new ArrayList<>(), in = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            out.add(new ArrayList<>());
            in.add(new ArrayList<>());
        }
        for (int i = 0; i < rows.size(); i++)
            for (int j = 0; j < rows.size(); j++)
                if (i != j && rows.get(j).need() != null && rows.get(i).leaves().contains(rows.get(j).need())) {
                    out.get(i).add(j);
                    in.get(j).add(i);
                }
        for (int i = 0; i < rows.size(); i++) {
            feeds[i] = out.get(i).stream().mapToInt(Integer::intValue).toArray();
            fedBy[i] = in.get(i).stream().mapToInt(Integer::intValue).toArray();
        }
        pickedIdx = picked == null ? -1 : index.getOrDefault(picked, -1);
        refreshState();
    }

    private void refreshState() {
        shown = pools();
        tipFor = -1;
        SkillTree t = tree();
        st = new State[rows.size()];
        for (int i = 0; i < st.length; i++)
            st[i] = rows.get(i).node() == null ? State.OWNED : state(t, rows.get(i).node());
        refreshSlots();
        buildInfo();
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
            String icon = what.isEmpty() ? null : iconName(what, sock);
            slotTex[i] = icon == null ? null : tex(icon);
            slotSide[i] = icon == null ? 0 : icon(icon);
            Component label = Component.literal(slotLabel[i] == null ? "" : slotLabel[i]);
            Component name = what.isEmpty() ? Component.translatable("screen.feedback.skills.equip.empty")
                    : sock ? Component.translatableWithFallback("skill.feedback.modifier." + what, what) : Component.literal(moveName(what));
            slotTip[i] = Component.empty().append(label).append(": ").append(name);
        }
    }

    // --- info -------------------------------------------------------------------------------

    private void line(int i, Component c, int colour) {
        String s = c.getString(), cut = fit(s, infoW);
        infoCut |= !s.equals(cut);
        lineText[i] = cut;
        lineCol[i] = colour;
    }

    /** The bar's text for the picked row, cut to fit once; everything uncut goes to the hover tip. */
    private void buildInfo() {
        Arrays.fill(lineText, null);
        infoCut = false;
        infoTip = List.of();
        if (pickedIdx < 0 || pickedIdx >= rows.size()) {
            var hint = font.getSplitter().splitLines(Component.translatable("screen.feedback.skills.hint"), infoW, Style.EMPTY);
            for (int i = 0; i < Math.min(5, hint.size()); i++) {
                lineText[i] = hint.get(i).getString();
                lineCol[i] = SKIN.dim();
            }
            return;
        }
        Row r = rows.get(pickedIdx);
        SkillTree t = tree();
        List<Component> tip = new ArrayList<>();
        List<Component> parts = new ArrayList<>();
        Component desc = Component.empty();
        line(0, r.name(), SKIN.ink());
        if (r.node() != null) {
            State s = st[pickedIdx];
            Component eff = effectText(r.node().effect());
            Component cost = Component.translatable("screen.feedback.skills.cost", r.node().cost()).append(" - ").append(statusText(t, r.node(), s));
            line(1, eff, SKIN.ink());
            line(2, cost, s == State.SHORT || s == State.LOCKED ? SKIN.warn() : SKIN.dim());
            tip.add(eff);
            tip.add(cost);
            r.node().needsFeature().ifPresent(f -> parts.add(Component.translatable("screen.feedback.skills.needs_feature",
                    Component.translatableWithFallback("feature.feedback." + f, f))));
            r.node().needs().ifPresent(n -> parts.add(Component.translatable(r.node().consumes() ? "screen.feedback.skills.combo.uses" : "screen.feedback.skills.combo.needs",
                    stateName(n))));
            if (!r.leaves().isEmpty()) {
                List<Component> names = new ArrayList<>();
                for (FightState l : r.leaves())
                    names.add(stateName(l));
                parts.add(Component.translatable("screen.feedback.skills.combo.leaves", ComponentUtils.formatList(names, Component.literal(", "))));
            }
            desc = r.node().effect().unlock().map(m -> Component.translatableWithFallback("skill.feedback.move." + m + ".desc", ""))
                    .orElse(r.mod() == null ? Component.empty()
                            : Component.translatableWithFallback("skill.feedback.modifier." + r.mod().getSerializedName() + ".desc", ""));
        } else
            desc = Component.translatableWithFallback("skill.feedback.move." + r.cast() + ".desc", "");
        if (r.cast() != null) {
            var c = Casts.find(r.cast());
            if (c != null)
                parts.add(0, Component.translatable("screen.feedback.skills.equip.stamina", Math.round(c.cost())));
            var gear = CombatGear.granting(minecraft.player, Feedback.id(r.cast()));
            if (!gear.isEmpty())
                parts.add(Component.translatable("screen.feedback.skills.equip.gear", gear.getHoverName()));
            int in = lastSlots.indexOf(r.cast());
            if (r.node() == null)
                parts.add(in < 0 ? Component.translatable("screen.feedback.skills.equip.free")
                        : Component.translatable("screen.feedback.skills.equip.in", CombatKeys.castLabel(in)));
        }
        tip.addAll(parts);
        if (!parts.isEmpty())
            line(3, ComponentUtils.formatList(parts, Component.literal(" | ")), SKIN.dim());
        if (!desc.getString().isEmpty()) {
            line(4, desc, SKIN.dim());
            tip.add(desc);
        }
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component c : tip)
            out.addAll(font.split(c, 240));
        infoTip = out;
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
        int bx = width - 8 - BTN_W, by = height - BAR_H;
        SkillTree t = tree();
        if (t == null) {
            addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), width / 2 - 30, height / 2 + 20, 60, 14));
            return;
        }
        List<Component> labels = new ArrayList<>();
        for (SkillTree each : trees())
            labels.add(treeName(each.tree()));
        int tw = Math.min(width - 24, 480);
        addRenderableWidget(GuiStyle.tabs(SKIN, (width - tw) / 2, 17, tw, 14, labels, () -> tab, i -> {
            tab = i;
            picked = null;
            pickedIdx = -1;
            armed = false;
            layoutDirty = true;
            scroll.snap(0);
            rebuildWidgets();
        }));
        if (pickedIdx >= 0) {
            Row r = rows.get(pickedIdx);
            if (r.node() != null && r.mod() != null && st[pickedIdx] == State.OWNED) {
                boolean in = lastMods.contains(r.mod().getSerializedName());
                addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable(in ? "screen.feedback.skills.unequip" : "screen.feedback.skills.equip_button"),
                        b -> PacketDistributor.sendToServer(new CastPayloads.Equip(r.mod().slot.ordinal(), in ? "" : r.mod().getSerializedName())),
                        bx, by + 8, BTN_W, 14, FSounds.UI_STAMP));
            } else if (r.node() != null && st[pickedIdx] != State.OWNED) {
                var buy = GuiStyle.primary(SKIN, Component.translatable("screen.feedback.skills.buy", r.node().cost()),
                        b -> PacketDistributor.sendToServer(new SkillBuyPayload(t.tree(), r.node().id())), bx, by + 8, BTN_W, 14, FSounds.UI_STAMP);
                buy.active = st[pickedIdx] == State.BUYABLE;
                addRenderableWidget(buy);
            }
        }
        addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), bx, by + 32, BTN_W, 14));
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
        if (trees() != lastTrees) {
            layoutDirty = true;
            rebuildWidgets();
            return;
        }
        SkillPools now = pools();
        if (!now.equals(shown)) {
            SkillTree t = tree();
            Row r = pickedIdx < 0 ? null : rows.get(pickedIdx);
            if (t != null && r != null && r.node() != null && now.has(t.tree(), r.key()) && !shown.has(t.tree(), r.key())) {
                flashKey = r.key();
                flashAt = Util.getMillis();
                armed = r.cast() != null;
                GuiSkin.play(FSounds.UI_PUNCH.get(), 1f);
                SKIN.cue(GuiSkin.Cue.FINISH);
                if (!ClientSettings.reduceMotion())
                    for (int i = 0; i < 40; i++) {
                        double a = fx.nextDouble() * Math.PI * 2, sp = 25 + fx.nextDouble() * 100;
                        sparks.add(new Spark(r.x() + R + r.depth() * IND, r.y() + RH / 2f, (float) (Math.cos(a) * sp), (float) (Math.sin(a) * sp), flashAt));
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

    /** White discs and rings baked once per size: one textured quad an orb layer instead of a fill per pixel row. */
    private static final Map<Long, ResourceLocation> SHAPES = new HashMap<>();

    /** The baked shape of outer radius {@code r}; {@code in} is the ring's inner radius, or -1 for a disc. */
    private static ResourceLocation shape(int r, int in) {
        return SHAPES.computeIfAbsent((long) r << 32 | (in & 0xFFFFFFFFL), k -> {
            int size = 2 * r + 1;
            NativeImage img = new NativeImage(size, size, true);
            for (int dy = -r; dy <= r; dy++) {
                int ho = half(r, dy);
                int hi = in >= 0 && Math.abs(dy) < in ? half(in, dy) : -1;
                for (int dx = -ho; dx <= ho; dx++)
                    if (hi < 0 || Math.abs(dx) > hi)
                        img.setPixelRGBA(dx + r, dy + r, 0xFFFFFFFF);
            }
            DynamicTexture tex = new DynamicTexture(img);
            ResourceLocation id = Feedback.id("skill_shape/" + r + "_" + in);
            Minecraft.getInstance().getTextureManager().register(id, tex);
            return id;
        });
    }

    private static void stamp(GuiGraphics g, int r, int in, int color) {
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
        int size = 2 * r + 1;
        g.blit(shape(r, in), -r, -r, size, size, 0, 0, size, size, size, size);
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** A filled disc about the origin. */
    private static void disc(GuiGraphics g, int r, int color) {
        stamp(g, r, -1, color);
    }

    /** A ring about the origin, {@code thick} wide, its outer edge at {@code r}. */
    private static void ring(GuiGraphics g, int r, int thick, int color) {
        stamp(g, r, r - thick, color);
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

    /** The edges of the middle fade to dark so the panels seem to float in deep space. */
    private void vignette(GuiGraphics g, int vy, int vh) {
        int e = 18;
        g.fillGradient(0, vy, width, vy + e, 0xC0000000, 0);
        g.fillGradient(0, vy + vh - e, width, vy + vh, 0, 0xC0000000);
        for (int i = 0; i < e; i++) {
            int al = (int) (0xB0 * (1 - i / (float) e) * (1 - i / (float) e));
            g.fill(i, vy, i + 1, vy + vh, argb(al, 0));
            g.fill(width - i - 1, vy, width - i, vy + vh, argb(al, 0));
        }
    }

    /** Ease the tint toward the tab's colour; frame-rate independent, about a third of a second. */
    private int tint(long now) {
        SkillTree t = tree();
        int goal = t == null ? SKIN.accent() : TreeHue.of(t.pool());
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

    /** One orb at a screen point: halo, ring, icon (or the first letter), and the state's tone. */
    private void orb(GuiGraphics g, int cx, int cy, int r, int thick, State s, boolean sel, boolean hot, float beat, ResourceLocation tex, int side, String letter) {
        int acc = accent(), tone = s == State.SHORT ? SKIN.warn() : s == State.LOCKED ? SKIN.dim() : acc;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (hot || sel || s == State.BUYABLE)
            ring(g, r + 2, 1, 0xFF000000 | mix(0x05070C, tone, hot || sel ? 0.7f : 0.25f + 0.35f * beat));
        disc(g, r, 0xFF05070C);
        disc(g, r - thick, s == State.OWNED ? argb(0xFF, mix(0x0A0C10, acc, 0.22f)) : 0xFF10151C);
        ring(g, r, thick, s == State.BUYABLE ? 0xFF000000 | mix(acc, 0xFFFFFF, beat * 0.5f) : 0xFF000000 | tone);
        if (sel)
            ring(g, r + 3, 1, 0xFF000000 | SKIN.ink());
        int icon = r * 3 / 2;
        if (tex != null && side > 0) {
            g.setColor(1f, 1f, 1f, s == State.LOCKED ? 0.35f : 1f);
            g.blit(tex, -icon / 2, -icon / 2, icon, icon, 0, 0, side, side, side, side);
            g.setColor(1f, 1f, 1f, 1f);
        } else if (!letter.isEmpty()) {
            String ch = letter.substring(0, 1).toUpperCase(Locale.ROOT);
            g.drawString(font, ch, -font.width(ch) / 2, -4, s == State.LOCKED ? SKIN.dim() : SKIN.ink(), false);
        }
        g.pose().popPose();
    }

    /** The state glyph in a small disc on the orb's upper right. */
    private void badge(GuiGraphics g, int cx, int cy, State s) {
        int tone = s == State.SHORT ? SKIN.warn() : s == State.LOCKED ? SKIN.dim() : accent();
        g.pose().pushPose();
        g.pose().translate(cx + R - 2, cy - R + 2, 10);
        disc(g, 4, 0xFF05070C);
        disc(g, 3, 0xFF000000 | tone);
        g.pose().scale(0.75f, 0.75f, 1f);
        String gl = glyph(s);
        g.drawString(font, gl, -font.width(gl) / 2, s == State.OWNED ? -2 : -4, 0xFF05070C, false);
        g.pose().popPose();
    }

    private void chip(GuiGraphics g, int x, int y, FightState s) {
        g.fill(x, y, x + CHIP, y + CHIP, 0xFF000000 | s.colour);
        g.drawCenteredString(font, s.letter, x + CHIP / 2, y + 1, 0xFFFFFFFF);
    }

    // --- render -----------------------------------------------------------------------------

    private boolean inMiddle(double mx, double my) {
        return mx >= 0 && mx < width && my >= STRIP_H && my < height - BAR_H;
    }

    private int rowAt(double mx, double my) {
        if (!inMiddle(mx, my))
            return -1;
        double cy = my + scroll.px();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (mx >= r.x() && mx < r.x() + r.w() && cy >= r.y() && cy < r.y() + RH)
                return i;
        }
        return -1;
    }

    /** The cast slot (0..4) or socket (5..7) under the pointer, else -1. */
    private int slotAt(double mx, double my) {
        if (my < height - BAR_H + 8 || my > height - BAR_H + 48)
            return -1;
        for (int i = 0; i < SLOTS + SOCKETS; i++)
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
        SkillTree t = tree();
        long now = Util.getMillis();
        int vy = STRIP_H, vh = height - STRIP_H - BAR_H, barTop = height - BAR_H;
        if (t == null) {
            g.fill(0, 0, width, height, 0x7005070C);
            g.drawCenteredString(font, Component.translatable("screen.feedback.skills.empty"), width / 2, height / 2 - 10, SKIN.dim());
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        float beat = 0.5f + 0.5f * Mth.sin(now / 420f);
        scroll.update();
        int sy = scroll.px();
        int hover = opening.settled() && dragRow < 0 ? rowAt(mouseX, mouseY) : -1;
        int acc = accent();
        g.enableScissor(0, vy, width, vy + vh);
        g.fill(0, vy, width, vy + vh, 0x7005070C); // translucent: the world shows through
        SKIN.backdrop(g, 0, vy, width, vh, now);
        ambience(g, vy, vh, now, mouseX, mouseY, sy);
        int lo = vy - 2 * RH + sy, hi = vy + vh + RH + sy; // content y range worth drawing
        for (int i = 0; i < panels.size(); i++) {
            Panel p = panels.get(i);
            if (p.y() + p.h() < lo || p.y() > hi)
                continue;
            SKIN.plaque(g, p.x(), p.y() - sy, p.w(), p.h());
            if (p.title() != null)
                g.drawString(font, p.title(), p.x() + 6, p.y() - sy + 6, acc, false);
        }
        for (int i = 0; i < headN - 1; i++) {
            Row a = rows.get(i), b = rows.get(i + 1);
            g.fill(a.x() + a.w() + 1, a.y() - sy + RH / 2, b.x() - 1, a.y() - sy + RH / 2 + 1, st[i] == State.OWNED ? argb(0xFF, acc) : argb(0xA0, SKIN.dim()));
        }
        for (int i = 0; i < brackets.size(); i++) {
            Bracket b = brackets.get(i);
            boolean lit = false;
            for (int m : b.members())
                lit |= st[m] == State.OWNED;
            int c = argb(lit ? 0xE0 : 0x70, lit ? acc : SKIN.dim());
            g.fill(b.x(), b.y0() - sy, b.x() + 1, b.y1() - sy + 1, c);
            g.fill(b.x(), b.y0() - sy, b.x() + 4, b.y0() - sy + 1, c);
            g.fill(b.x(), b.y1() - sy, b.x() + 4, b.y1() - sy + 1, c);
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.y() < lo || r.y() > hi)
                continue;
            int y = r.y() - sy, cy = y + RH / 2, cx = r.x() + r.depth() * IND + R;
            if (r.parent() >= 0) { // the elbow to the parent row
                Row pr = rows.get(r.parent());
                int px = pr.x() + pr.depth() * IND + R, c = st[r.parent()] == State.OWNED ? argb(0xFF, acc) : argb(0xA0, SKIN.dim());
                g.fill(px, pr.y() - sy + RH / 2 + R + 1, px + 1, cy + 1, c);
                g.fill(px, cy, cx - R - 1, cy + 1, c);
            }
            State s = st[i];
            SKIN.row(g, r.x(), y, r.w(), RH, i == pickedIdx, i == hover);
            orb(g, cx, cy, R, 1, s, i == pickedIdx, i == hover, beat, r.tex(), r.side(), r.name().getString());
            badge(g, cx, cy, s);
            g.drawString(font, r.cut(), r.nameX(), cy - 4, s == State.LOCKED ? SKIN.dim() : SKIN.ink(), false);
            int x = r.x() + r.w() - 4 - r.chipsW();
            if (r.tag() != null)
                g.drawString(font, r.tag(), x, cy - 4, SKIN.dim(), false);
            else {
                if (r.need() != null) {
                    chip(g, x, cy - CHIP / 2, r.need());
                    x += CHIP;
                }
                if (!r.leaves().isEmpty()) {
                    x += r.need() != null ? 2 : 0;
                    g.drawString(font, ">", x, cy - 4, SKIN.dim(), false);
                    x += 7;
                    for (int k = 0; k < r.leaves().size(); k++) {
                        chip(g, x, cy - CHIP / 2, r.leaves().get(k));
                        x += CHIP + 1;
                    }
                }
            }
            if (r.key().equals(flashKey))
                flash(g, cx, cy, now, acc);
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
                curve(g, hover, j, rows.get(j).need().colour, sy);
            for (int j : fedBy[hover])
                curve(g, j, hover, rows.get(hover).need().colour, sy);
        }
        vignette(g, vy, vh);
        g.disableScissor();
        SKIN.scrollbar(g, width - 5, vy, vh, contentH - STRIP_H, vh, sy);

        // The top strip and bottom bar are the instrument panel, their edge screws pushed off the window.
        SKIN.panel(g, -4, -4, width + 8, STRIP_H + 4);
        SKIN.panel(g, -4, barTop, width + 8, BAR_H + 4);
        title(g, now);
        g.drawString(font, Component.translatable("screen.feedback.skills.pool", pools().points(t.pool())), 12, 5, acc, false);
        for (int i = 0; i < lineText.length; i++)
            if (lineText[i] != null)
                g.drawString(font, lineText[i], 10, barTop + 8 + i * 10, lineCol[i], false);
        bar(g, mouseX, mouseY, beat);
        super.render(g, mouseX, mouseY, partialTick);
        if (dragRow >= 0) {
            Row r = rows.get(dragRow);
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            orb(g, mouseX, mouseY, R + 2, 2, State.OWNED, true, true, beat, r.tex(), r.side(), r.name().getString());
            g.pose().popPose();
        }
        tips(g, hover, mouseX, mouseY);
    }

    /** The rings and flash a purchase sends out from its row's orb. */
    private void flash(GuiGraphics g, int cx, int cy, long now, int acc) {
        float f = (now - flashAt) / 900f;
        if (f >= 1)
            return;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        for (int rg = 0; rg < 3; rg++) {
            float rf = Mth.clamp(f * 1.4f - rg * 0.18f, 0f, 1f);
            if (rf > 0 && rf < 1)
                ring(g, R + Math.round(rf * (18 + rg * 12)), 2, argb((int) ((1 - rf) * 0xFF), mix(acc, 0xFFFFFF, 1 - rf)));
        }
        disc(g, R, argb((int) ((1 - f) * (1 - f) * 0xB0), 0xFFFFFF));
        g.pose().popPose();
    }

    /**
     * A combo link from row {@code from} to the row {@code to} it feeds, in the shared state's colour: a curve out of the nearer side of one
     * box into the nearer side of the other, a dot at the start and a square on the end.
     */
    private void curve(GuiGraphics g, int from, int to, int rgb, int sy) {
        Row f = rows.get(from), t = rows.get(to);
        int fc = f.x() + f.w() / 2, tc = t.x() + t.w() / 2, sx, ex, sSide, eSide;
        if (tc > fc + 4) {
            sx = f.x() + f.w();
            ex = t.x();
            sSide = 1;
            eSide = -1;
        } else if (tc < fc - 4) {
            sx = f.x();
            ex = t.x() + t.w();
            sSide = -1;
            eSide = 1;
        } else {
            sx = f.x() + f.w();
            ex = t.x() + t.w();
            sSide = eSide = 1;
        }
        int y0 = f.y() - sy + RH / 2, y1 = t.y() - sy + RH / 2;
        float k = Mth.clamp(Math.abs(ex - sx) * 0.5f, 26, 70), c0 = sx + sSide * k, c1 = ex + eSide * k;
        int steps = Mth.clamp((Math.abs(ex - sx) + Math.abs(y1 - y0)) / 2, 12, 160), col = 0xFF000000 | rgb;
        for (int pass = 0; pass < 2; pass++)
            for (int s = 0; s <= steps; s++) {
                float u = s / (float) steps, v = 1 - u;
                int x = Math.round(v * v * v * sx + 3 * v * v * u * c0 + 3 * v * u * u * c1 + u * u * u * ex);
                int y = Math.round((v * v * v + 3 * v * v * u) * y0 + (3 * v * u * u + u * u * u) * y1);
                if (pass == 0)
                    g.fill(x - 1, y - 1, x + 3, y + 3, 0xA0000000);
                else
                    g.fill(x, y, x + 2, y + 2, col);
            }
        g.fill(sx - 3, y0 - 3, sx + 4, y0 + 4, 0xFF000000);
        g.fill(sx - 2, y0 - 2, sx + 3, y0 + 3, col);
        g.fill(ex - 4, y1 - 4, ex + 5, y1 + 5, 0xFF000000);
        g.fill(ex - 3, y1 - 3, ex + 4, y1 + 4, col);
        g.fill(ex - 1, y1 - 1, ex + 2, y1 + 2, 0xFFFFFFFF);
    }

    /** The cast slots and modifier sockets, with their key and socket names beneath. */
    private void bar(GuiGraphics g, int mouseX, int mouseY, float beat) {
        int top = height - BAR_H, cy = top + 22, over = opening.settled() ? slotAt(mouseX, mouseY) : -1;
        Row dragged = dragRow < 0 ? null : rows.get(dragRow);
        String pickedCast = armed && pickedIdx >= 0 ? rows.get(pickedIdx).cast() : null;
        int divide = (slotCx[SLOTS - 1] + CAST_W / 2 + slotCx[SLOTS] - SOCK_W / 2) / 2;
        g.fill(divide, top + 8, divide + 1, top + 46, argb(0x80, SKIN.dim()));
        for (int i = 0; i < SLOTS + SOCKETS; i++) {
            boolean sock = i >= SLOTS, full = !slotMove[i].isEmpty();
            boolean target = dragged != null && (sock ? dragged.mod() != null && dragged.mod().slot.ordinal() == i - SLOTS : dragged.cast() != null && !sock);
            boolean hot = i == over && (dragged == null || target);
            g.pose().pushPose();
            g.pose().translate(slotCx[i], cy, 0);
            if (target || pickedCast != null && !sock)
                ring(g, SLOT_R + 3, 1, argb((int) (0x60 + 0xA0 * beat), accent()));
            g.pose().popPose();
            orb(g, slotCx[i], cy, SLOT_R, 2, full ? State.OWNED : State.LOCKED, pickedCast != null && slotMove[i].equals(pickedCast), hot, beat, slotTex[i], slotSide[i],
                full ? slotMove[i] : "");
            g.drawCenteredString(font, slotLabel[i], slotCx[i], top + 38, full ? SKIN.ink() : SKIN.dim());
        }
    }

    private void tips(GuiGraphics g, int hover, int mouseX, int mouseY) {
        if (!opening.settled() || dragRow >= 0)
            return;
        int slot = slotAt(mouseX, mouseY);
        if (slot >= 0) {
            g.renderTooltip(font, slotTip[slot], mouseX, mouseY);
            return;
        }
        if (infoCut && mouseY >= height - BAR_H && mouseX < infoW + 10) {
            g.renderTooltip(font, infoTip, mouseX, mouseY);
            return;
        }
        if (hover < 0)
            return;
        if (tipFor != hover) {
            tipFor = hover;
            Row r = rows.get(hover);
            SkillTree t = tree();
            tipLines = r.node() == null ? List.of(r.name().getVisualOrderText())
                    : List.of(effectText(r.node().effect()).getVisualOrderText(),
                            statusText(t, r.node(), st[hover]).copy().withStyle(ChatFormatting.GRAY).getVisualOrderText());
        }
        g.renderTooltip(font, tipLines, mouseX, mouseY);
    }

    private void title(GuiGraphics g, long now) {
        String ts = this.title.getString().toUpperCase(Locale.ROOT);
        int tw = font.width(ts), cx = 0, tx = (width - tw) / 2;
        float sweep = now % 3600 / 3600f * (tw + 90) - 45;
        for (int i = 0; i < ts.length(); i++) {
            String ch = ts.substring(i, i + 1);
            float k = Math.max(0f, 1f - Math.abs(cx - sweep) / 20f);
            if (k > 0.2f)
                g.drawString(font, ch, tx + cx, 5, argb((int) (k * 0x50), accent()), false);
            g.drawString(font, ch, tx + cx, 5, 0xFF000000 | mix(SKIN.ink(), 0xFFFFFF, k), false);
            cx += font.width(ch);
        }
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

    private boolean draggable(int row) {
        Row r = rows.get(row);
        return st[row] == State.OWNED && (r.cast() != null || r.mod() != null);
    }

    private void clickRow(int i) {
        Row r = rows.get(i);
        picked = r.key();
        pickedIdx = i;
        armed = r.cast() != null && st[i] == State.OWNED;
        if (r.mod() != null && st[i] == State.OWNED)
            PacketDistributor.sendToServer(new CastPayloads.Equip(r.mod().slot.ordinal(), lastMods.contains(r.mod().getSerializedName()) ? "" : r.mod().getSerializedName()));
        GuiSkin.play(FSounds.UI_DETENT.get(), 1f);
        buildInfo();
        rebuildWidgets();
    }

    private void clickSlot(int s) {
        String cast = armed && pickedIdx >= 0 ? rows.get(pickedIdx).cast() : null;
        if (s < SLOTS) {
            if (cast != null) {
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, slotMove[s].equals(cast) ? "" : cast));
                SKIN.cue(GuiSkin.Cue.SEAT);
            } else if (!slotMove[s].isEmpty())
                PacketDistributor.sendToServer(new CastPayloads.Slot(s, ""));
            armed = false;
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
        return pressRow >= 0;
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
        if (!inMiddle(mouseX, mouseY))
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        scroll.by((float) -scrollY * RH * 2);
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
