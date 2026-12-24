// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Twist;
import io.github.soundgoodizerfan.feedback.modular.enchant.EnchantGame;
import io.github.soundgoodizerfan.feedback.modular.enchant.EnchantMenu;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.enchant.SgaGlyphs;
import io.github.soundgoodizerfan.feedback.modular.enchant.Sigil;
import io.github.soundgoodizerfan.feedback.net.EnchantBeginPayload;
import io.github.soundgoodizerfan.feedback.net.EnchantFinishPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.registry.FModular;

/**
 * The Enchanting Table. Left: the picker, a column per element with its + side over its mirror, each bar filled by what the
 * seated part holds of it; clicking a bar lists that side's effects under it, only those that act on the part. Right: the
 * part's socket (a marching gold ring when a part sits in it) and name, then the <em>pad</em>, where the effect's name is
 * written in the Standard Galactic Alphabet one letter at a time: the letter's stars glow, and holding the left button
 * and dragging the pen through them lights them; lifting the pen finishes the letter. The pen follows the mouse with the
 * part's material as its inertia, and ink runs down in a gauge at the pad's edge. An effect picked from a mirror side
 * draws its guide reversed. The part's heat sits beside the pad; the button under it names what is missing, or the price.
 * A result lands as a stamp with a burst of sparks, and the word stays written until the next Begin.
 *
 * <p>The game ends when the part locks, the word is written, or on Commit; the pen samples go to the server, which
 * replays them. The pen drawn is the same {@link Sigil.Pen} the server runs, so what is shown is what is judged.
 * shortcut: the server reads the part's heat a moment after this side does (the packet's trip), so a start
 * temperature can differ by a degree or two; the replay is the server's, this is only the picture.
 */
public class EnchantScreen extends SkinnedScreen<EnchantMenu> {

    /** Left page: the element picker over the picked side's list. Right page: the showcase (spinning part, its socket, name), the pad, the best-level line, Begin. */
    private static final int LIST_X = 10, LIST_Y = 72, LIST_W = 120, LIST_H = 100, ROW = 16, ROWS = 6;
    private static final int SHOW_X = 140, SHOW_Y = 8, SHOW_W = 156, SHOW_H = 52;
    private static final int SCOPE_X = 140, SCOPE_Y = 74, SCOPE_W = 138, SCOPE_H = 84;
    private static final int HEAT_X = 284, HEAT_W = 10;
    private static final int BEST_Y = 165;
    private static final int BTN_X = 140, BTN_Y = 180, BTN_W = 154;
    private static final int GOLD = 0xF2CC5A, GOLD_HI = 0xF6DD8A, VIOLET = 0x9A6AE0, ROSE = 0xFF6A8A, AMBER = 0xFFB060;
    private static final int PART_NAME_X = 200;
    /** The twist sockets beside the part's: a column per pair, a twist over its flip as an element stands over its mirror, each showing a letter of its name. */
    private static final int TWIST_W = 12, TWIST_STEP = TWIST_W - 1, TWIST_X = 226, TWIST_Y = 30;
    private static final String TWIST_LETTERS = "MSEGPLWHFTDA";
    private static final List<int[][]> TWIST_GLYPHS = TWIST_LETTERS.chars().mapToObj(c -> SgaGlyphs.cells((char) c)).toList();
    /** The picker: top, one bar's width and height, the step between columns; the picked side's name under it. */
    private static final int COL_Y = 24, COL_W = 15, COL_STEP = 17, COL_H = 14, SIDE_Y = 60, OVER = 0xE03030;

    private final List<Attunements.Effect> effects = new ArrayList<>(Attunements.known().values());
    private int chosen = -1;
    private final GuiStyle.RowList list = new GuiStyle.RowList(ROW, ROW * ROWS);
    /** The element side whose effects are listed: {@code 2 * element ordinal + (mirror ? 1 : 0)}. */
    private int group;
    /** The {@link #view} code of the row that counts the side's effects with no rite here. */
    private static final int UNKNOWN = -2;
    /** The rows showing: {@code 2 * index into effects + side} (side 1 = the effect's mirror), or {@link #UNKNOWN}. */
    private final List<Integer> view = new ArrayList<>();
    /** Per element side, how many effects that act on the seated part have a rite here, and how many have none. */
    private final int[] knownIn = new int[AttunementElement.values().length * 2], unknownIn = new int[knownIn.length];
    /** The seated part the view was built for, and its roles. */
    private net.minecraft.world.item.ItemStack viewPart = net.minecraft.world.item.ItemStack.EMPTY;
    private java.util.Map<String, String> partRoles = java.util.Map.of();
    /** The panel's current hue (RGB) and how far it is pulled toward it, eased each frame. */
    private int hueRgb;
    private float hueAmount;
    private Button begin, commit;

    private boolean playing;
    private float startTemperature;
    /** One packed pen sample per tick ({@link Sigil#pack}). */
    private final List<Integer> samples = new ArrayList<>();
    private boolean dragging, flip;
    /** The twists the word will be written with. */
    private java.util.Set<Twist> twists = Twist.NONE;
    private double mouseX, mouseY;
    private Sigil.Pen pen;
    /** The effect's word and its glyph cells, cached so drawing allocates nothing. */
    private String word = "";
    private int[][][] glyphs = new int[0][][];
    /** Lit stars of the current letter (display column + 5 * row), refreshed each tick; accuracy of each finished letter. */
    private final boolean[] lit = new boolean[SgaGlyphs.COLUMNS * SgaGlyphs.ROWS];
    private final float[] accuracy = new float[Math.max(8, ModularTuning.ENCHANT_WORD_MAX)];
    private int markedTicks;
    /** What the last tick sounded for, so each change makes one sound and not one a tick. */
    private boolean wasMarking, wasInWindow, hadPart;
    private String result = "";
    private int resultLevel;
    /** When the result landed (ms, for the stamp) and in motion-clock ticks (for the shake). */
    private long resultAt = -10_000;
    private float shakeAt = Float.NEGATIVE_INFINITY, flareAt = Float.NEGATIVE_INFINITY;
    private final Specks specks = new Specks(96);
    /** Ticks since the screen opened, for the ambient motes over the pad. */
    private int ambient;
    /** First letter of each effect's word, as glyph cells, for the list's gutter (indexed like {@link #effects}). */
    private int[][][] initials;
    private final Gauge ink = Gauge.of(() -> pen == null ? 1f : pen.inkFraction()).vertical().lead(() -> skin.accent());

    public EnchantScreen(EnchantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.MYSTIC);
        imageWidth = EnchantMenu.W;
        imageHeight = EnchantMenu.H;
        titleLabelX = 10;
        titleLabelY = 10;
        inventoryLabelY = 10000; // the list column sits where the label would be
        rebuildList();
    }

    /** Whether the list shows the infusion tab's one row (the screen follows {@code menu.infusing()} each tick). */
    private boolean shownInfusing;

    /** The list for the tab showing: every attunement by name, or the one word "infusion". */
    private void rebuildList() {
        effects.clear();
        shownInfusing = menu.infusing();
        if (shownInfusing)
            effects.add(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.EFFECT);
        else {
            effects.addAll(Attunements.known().values());
            effects.sort(Comparator.<Attunements.Effect, Integer>comparing(e -> e.element().ordinal()).thenComparing(e -> labelOf(e).getString()));
        }
        initials = new int[effects.size()][][];
        for (int i = 0; i < initials.length; i++) {
            String w = Sigil.word(effects.get(i));
            initials[i] = w.isEmpty() ? new int[0][] : SgaGlyphs.cells(w.charAt(0));
        }
        chosen = shownInfusing ? 0 : -1;
        word = chosen < 0 ? "" : Sigil.word(effects.get(chosen));
        glyphs = new int[word.length()][][];
        for (int k = 0; k < word.length(); k++)
            glyphs[k] = SgaGlyphs.cells(word.charAt(k));
        flip = false;
        twists = Twist.NONE;
        pen = null;
        playing = false;
        dragging = false;
        result = "";
        rebuildView();
    }

    /** Whether a side of an effect does anything on the seated part; with no part seated, whether it does anything at all. */
    private boolean acts(Attunements.Effect e, boolean mirror) {
        if (!menu.vessel().isEmpty())
            return menu.vessel().stream().anyMatch(w -> w.effect().id().equals(e.id()) && w.mirror() == mirror);
        return e.writes(mirror) && (partRoles.isEmpty() || partRoles.entrySet().stream().anyMatch(r -> e.on(r.getKey(), r.getValue(), mirror) != null));
    }

    /** The rows to draw: the infusion tab's one row, otherwise the picked side's effects that act on the seated part and have a rite here, then one row counting those with none. */
    private void rebuildView() {
        viewPart = menu.part().copy();
        partRoles = shownInfusing ? java.util.Map.of() : menu.roles();
        view.clear();
        java.util.Arrays.fill(knownIn, 0);
        java.util.Arrays.fill(unknownIn, 0);
        if (shownInfusing) {
            view.add(0);
            return;
        }
        for (int code = 0; code < effects.size() * 2; code++) {
            Attunements.Effect e = effects.get(code >> 1);
            if (!acts(e, (code & 1) == 1))
                continue;
            int side = e.element().ordinal() * 2 + (code & 1);
            (known(e) ? knownIn : unknownIn)[side]++;
            if (side == group && known(e))
                view.add(code);
        }
        view.sort(Comparator.comparing(c -> labelOf(effects.get(c >> 1), (c & 1) == 1).getString()));
        if (unknownIn[group] > 0)
            view.add(UNKNOWN);
        // A part the picked effect does nothing on puts the pick down.
        if (!playing && effect() != null && !acts(effect(), flip))
            pick(-1, false);
        if (!playing && !twists.stream().allMatch(this::takes))
            twists = Twist.NONE;
    }

    /** Whether the hovered row is an effect's mirror, which flips what the tooltip shows by default. */
    private boolean hoverMirror;

    /** The side the tooltip shows: the hovered group's, flipped while Shift is held. */
    private boolean wantMirror() {
        return hoverMirror != Screen.hasShiftDown();
    }

    @Override
    protected void init() {
        super.init();
        begin = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.enchant.begin"), b -> begin(),
                leftPos + BTN_X, topPos + BTN_Y, BTN_W, 14, FSounds.UI_STAMP::get));
        commit = addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.enchant.commit"), b -> finish(),
                leftPos + BTN_X, topPos + BTN_Y, BTN_W, 14));
        commit.visible = false;
        // With Apothic Enchanting the table has a second tab, Infusion, with its own seat and the word of the same name.
        if (io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.available())
            addRenderableWidget(GuiStyle.tabs(skin, leftPos + LIST_X, topPos + 177, LIST_W, 14,
                    List.of(Component.translatable("gui.feedback.enchant.tab.attune"), Component.translatable("gui.feedback.enchant.tab.infusion")),
                    () -> menu.infusing() ? 1 : 0, i -> {
                        if (i != (menu.infusing() ? 1 : 0) && !playing)
                            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                    }));
        // An Enchanting Table of the Raven: three dials for the room, left of the inventory, each sent to the server when moved.
        if (menu.library().room().raven()) {
            var room = menu.library().room();
            dials[0] = room.eterna();
            dials[1] = room.quanta();
            dials[2] = room.arcana();
            for (int i = 0; i < 3; i++) {
                final int d = i;
                addRenderableWidget(GuiStyle.slider(skin, leftPos + 8, topPos + 208 + i * 24, 58, 0, 100, 1,
                        () -> dials[d], v -> {
                            dials[d] = (int) v;
                            net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                                    new io.github.soundgoodizerfan.feedback.net.RavenDialPayload(menu.containerId, dials[0], dials[1], dials[2]));
                        }));
            }
        }
    }

    private final int[] dials = new int[3];

    private Attunements.Effect effect() {
        return chosen < 0 || chosen >= effects.size() ? null : effects.get(chosen);
    }

    /** Whether this effect can be attempted here: a starter, or one with a rite on a shelf by the table. */
    private boolean known(Attunements.Effect e) {
        return menu.library().top(e) > 0;
    }

    /** Whether the picked word takes this twist on the seated part. */
    private boolean takes(Twist t) {
        return effect() != null && !menu.infusing() && menu.takes(t, effect(), flip);
    }

    /** The key of a twist's own line: a machine meets it another way than a holder does. */
    private String twistKey(Twist t, String line) {
        String key = "gui.feedback.enchant.twist." + t.id() + "." + line;
        return menu.machine(effect(), flip) && net.minecraft.locale.Language.getInstance().has(key + ".machine") ? key + ".machine" : key;
    }

    /** The twist whose socket is under the pointer, or null; only a picked word has sockets. */
    private Twist twistAt(double mx, double my) {
        if (effect() == null || menu.infusing() || !over(mx, my, TWIST_X, TWIST_Y, Twist.ALL.size() / 2 * TWIST_STEP, 2 * TWIST_STEP))
            return null;
        return Twist.ALL.get((int) (mx - leftPos - TWIST_X) / TWIST_STEP * 2 + (int) (my - topPos - TWIST_Y) / TWIST_STEP);
    }

    /** Whether the part has no room for level 1 of this side of the effect. */
    private boolean noRoom(Attunements.Effect e, boolean mirror) {
        return menu.material() != null && (menu.full(e.id()) || menu.fit(e, mirror ? -1 : 1, Twist.NONE) == 0);
    }

    /** The chosen effect has no rite here: no guide on the pad, no description. */
    private boolean blind() {
        Attunements.Effect e = effect();
        return e != null && !known(e);
    }

    private static Component labelOf(Attunements.Effect e) {
        return labelOf(e, false);
    }

    private static Component labelOf(Attunements.Effect e, boolean mirror) {
        return Component.translatable("attunement.feedback." + e.id().getPath() + (mirror ? ".mirror" : ""));
    }

    /** One tooltip entry: a role group's line on one side of an effect. {@code lead} names the group, {@code exact} the roles (shown on Ctrl). */
    private record Entry(boolean mirror, Component lead, Component exact, Component what, boolean cast) {}

    private Object entryTypes;
    private java.util.Map<String, String> entryPart;
    private final java.util.Map<net.minecraft.resources.ResourceLocation, List<Entry>> entryCache = new java.util.HashMap<>();
    /** The effect row the tooltip was last drawn for (-1 when none) and the entry it shows. */
    private int hoverRow = -1;
    private int entryIdx;

    /** The effect's entries: its side's groups first, then the mirror's. Cached until the types or the seated part change. */
    private List<Entry> entries(Attunements.Effect e) {
        var types = GearData.known();
        if (types != entryTypes || !menu.roles().equals(entryPart)) {
            entryCache.clear();
            entryTypes = types;
            entryPart = java.util.Map.copyOf(menu.roles());
        }
        return entryCache.computeIfAbsent(e.id(), k -> {
            List<Entry> out = new ArrayList<>();
            if (e.writes(false))
                roleLines(out, false, e.roles(), menu.roles());
            if (e.hasMirror())
                roleLines(out, true, e.mirror(), menu.roles());
            return out;
        });
    }

    private boolean lastShift;

    /** The entries the tooltip steps through: the plain side, or the mirror's while Shift is held. An effect with only one side shows it either way. */
    private List<Entry> visible(Attunements.Effect e) {
        List<Entry> all = entries(e);
        boolean shift = wantMirror();
        List<Entry> side = all.stream().filter(x -> x.mirror() == shift).toList();
        return side.isEmpty() ? all : side;
    }

    /** The tooltip of one effect: its name, what it loads, and the one entry the arrow keys have reached. */
    private List<Component> effectLines(Attunements.Effect e) {
        List<Component> lines = new ArrayList<>();
        if (wantMirror() != lastShift) {
            lastShift = wantMirror();
            entryIdx = 0;
        }
        List<Entry> all = visible(e);
        entryIdx = all.isEmpty() ? 0 : Mth.clamp(entryIdx, 0, all.size() - 1);
        Entry en = all.isEmpty() ? null : all.get(entryIdx);
        boolean mirror = en != null && en.mirror();
        lines.add(labelOf(e, mirror).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!mirror)
            e.reagent().ifPresent(r -> lines.add(Component.translatable("gui.feedback.enchant.effect.reagent",
                    io.github.soundgoodizerfan.feedback.potion.PotionEffects.name(r)).withStyle(ChatFormatting.GRAY)));
        else if (e.writes(false))
            lines.add(Component.translatable("gui.feedback.enchant.effect.mirror", labelOf(e)).withStyle(ChatFormatting.GRAY));
        if (e.writes(false) || mirror)
            lines.add(Component.translatable("gui.feedback.enchant.effect.element", e.element().label(mirror)).withStyle(ChatFormatting.GRAY));
        menu.vessel().stream().filter(w -> w.effect().id().equals(e.id()))
                .forEach(w -> lines.add(Component.translatable("gui.feedback.enchant.effect.vessel", w.enchantment().value().description())
                        .withStyle(ChatFormatting.GOLD)));
        if (en == null || !menu.vessel().isEmpty())
            return lines;
        boolean ctrl = Screen.hasControlDown();
        lines.add((ctrl ? en.exact() : en.lead()).copy().withStyle(ChatFormatting.GOLD).append(" ").append(en.what().copy().withStyle(ChatFormatting.WHITE)));
        if (ctrl && en.cast())
            lines.add(Component.translatable("gui.feedback.enchant.cast_cost").withStyle(ChatFormatting.GRAY));
        else if (!ctrl && (en.cast() || !en.exact().getString().equals(en.lead().getString())))
            lines.add(Component.translatable("gui.feedback.enchant.ctrl").withStyle(ChatFormatting.DARK_GRAY));
        if (e.hasMirror() && e.writes(false))
            lines.add(Component.translatable(Screen.hasShiftDown() ? "gui.feedback.enchant.shift_off" : "gui.feedback.enchant.shift").withStyle(ChatFormatting.DARK_GRAY));
        if (all.size() > 1)
            lines.add(Component.translatable("gui.feedback.enchant.entry", entryIdx + 1, all.size()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        // Left (263) and right (262) step the hovered effect's entries. Screen.keyPressed would only move widget focus with them, after this;
        // NeoForge's ScreenEvent.KeyPressed.Pre (JEI's overlay) runs before the screen and may take the key first.
        if (key == 262 || key == 263) {
            Attunements.Effect e = hoverRow >= 0 && hoverRow < effects.size() ? effects.get(hoverRow) : null;
            int n = e == null || !known(e) ? 0 : visible(e).size();
            Feedback.LOGGER.info("[attune-tooltip] {} arrow reached the screen: hovered row {}, {} entries", key == 262 ? "right" : "left", hoverRow, n);
            if (n > 1) {
                entryIdx = Math.floorMod(entryIdx + (key == 262 ? 1 : -1), n);
                Feedback.LOGGER.info("[attune-tooltip] stepped to entry {}/{} of {}", entryIdx + 1, n, e.id());
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    private static final String DESC = "tooltip.feedback.attuned.desc.";
    private static final List<String> BUCKETS = List.of("worn", "pack", "machine", "bed", "meal", "vessel", "charge", "held");
    private static Object bucketsFor;
    private static final java.util.Map<String, String> BUCKET_CACHE = new java.util.HashMap<>();

    /** Where a role sits: the group of types it is a role of, for telling a worn plate from a machine housing. Worn and pack share a body. */
    private static String bucket(String role) {
        var types = GearData.known();
        if (bucketsFor != types) {
            bucketsFor = types;
            BUCKET_CACHE.clear();
        }
        return BUCKET_CACHE.computeIfAbsent(role, r -> {
            java.util.Set<String> seen = new java.util.HashSet<>();
            types.types().values().forEach(t -> {
                if (!t.sockets().containsKey(r))
                    return;
                seen.add(switch (t.behaviour()) {
                    case "armour", "held_module", "glove" -> "worn";
                    case "backpack" -> "pack";
                    case "bed" -> "bed";
                    case "vessel" -> "vessel";
                    case "charge" -> "charge";
                    case "cell", "belt", "engine", "gearbox", "propeller", "pressure", "block", "tube", "element", "machine", "head" -> "machine";
                    default -> "held";
                });
            });
            // a dish's sockets are the meal's
            if (GearData.known().dishes().values().stream().anyMatch(t -> t.sockets().containsKey(r)))
                seen.add("meal");
            return BUCKETS.stream().filter(seen::contains).findFirst().orElse("held");
        });
    }

    private static final List<String> GROUPS = List.of("jewel", "weapon", "tool", "armor", "machine", "vehicle", "container", "electrical", "bed", "meal");

    /** What a modular type is: from its family, and for placed blocks from the figures it shows (current: electrical; thrust: vehicle). */
    private static String groupOf(GearType t) {
        List<String> show = new ArrayList<>();
        if (t.carried().has("measures") && t.carried().getAsJsonObject("measures").has("show"))
            t.carried().getAsJsonObject("measures").getAsJsonArray("show").forEach(x -> show.add(x.getAsString()));
        boolean amps = show.stream().anyMatch(x -> x.equals("block.Amps") || x.equals("block.Ampacity") || x.equals("block.StoresEu") || x.equals("block.AnodeEu"));
        boolean thrust = show.stream().anyMatch(x -> x.equals("block.Force") || x.equals("block.TipLimit"));
        return switch (t.behaviour()) {
            case "jewel", "ornament", "accessory" -> "jewel";
            case "bow", "crossbow", "ranged", "staff", "charge" -> "weapon";
            case "armour", "shield", "glove", "respirator", "held_module" -> "armor";
            case "backpack", "vessel" -> "container";
            case "propeller" -> "vehicle";
            case "cell", "machine" -> "electrical";
            case "bed" -> "bed";
            case "belt", "engine", "gearbox", "pressure", "block", "tube", "element", "robot", "head" -> thrust ? "vehicle" : amps ? "electrical" : "machine";
            default -> "tool";
        };
    }

    /** The attunement class of a socket ({@code working_face}, {@code housing}, {@code mount}): the class word its parts answer to, or empty. */
    private static String cls(GearType.Socket socket) {
        for (String c : Attunements.CLASSES)
            for (GearPart part : GearData.known().parts().values())
                if (part.answers().contains(socket.wants().word()) && part.answers().contains(c))
                    return c;
        return "";
    }

    /** The group a set of roles is mostly in: every role of every type that is one of the set votes for the type's group; a tie goes to the earlier group. */
    private static String group(java.util.Collection<String> names) {
        java.util.Map<String, Integer> votes = new java.util.HashMap<>();
        GearData.known().types().values().forEach(t -> t.sockets().forEach((name, r) -> {
            String cls = cls(r);
            if (names.contains(name) || (!cls.isEmpty() && names.contains(Attunements.CLASS_KEY + cls)))
                votes.merge(groupOf(t), 1, Integer::sum);
        }));
        return GROUPS.stream().max(Comparator.comparingInt((String g) -> votes.getOrDefault(g, 0)).thenComparing(g -> -GROUPS.indexOf(g))).orElse("tool");
    }

    /** The description key a kind has on a role: the role's own, else its group's, else the kind's. Roles with different keys read on different lines. */
    private static String descKey(String kind, String role) {
        net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
        for (String k : new String[] {DESC + kind + "." + role, DESC + kind + "." + bucket(role)})
            if (lang.has(k))
                return k;
        return DESC + kind;
    }

    /** One line per distinct behaviour and description, naming every role that has it; "anything" when it covers every non-gun role. */
    private static void roleLines(List<Entry> out, boolean mirror, java.util.Map<String, Attunements.Behaviour> roles, java.util.Map<String, String> part) {
        record Group(Attunements.Behaviour b, String key) {}
        java.util.Map<Group, java.util.List<String>> byBehaviour = new java.util.LinkedHashMap<>();
        new TreeMap<>(roles).forEach((role, b) -> byBehaviour.computeIfAbsent(new Group(new Attunements.Behaviour(b.kind(), b.flaw(), Twist.Reach.NONE, false), descKey(b.kind(), role)), k -> new ArrayList<>()).add(role));
        byBehaviour.forEach((g, names) -> {
            // A part in the slot: only the roles it fills, named as they are ("On a head:"), nothing for the rest.
            java.util.List<String> mine = part.entrySet().stream()
                    .filter(r -> names.contains(r.getKey()) || (!r.getValue().isEmpty() && names.contains(Attunements.CLASS_KEY + r.getValue())))
                    .map(java.util.Map.Entry::getKey).sorted().toList();
            if (!part.isEmpty() && mine.isEmpty())
                return;
            Attunements.Behaviour b = g.b();
            MutableComponent what = Component.translatable(g.key());
            if (b.flaw() != 0)
                what.append(Component.translatable(b.flaw() > 0 ? "gui.feedback.enchant.effect.brittle" : "gui.feedback.enchant.effect.tough"));
            // The "On a ...:" lead in the skin's gold, the description in white, so the two read apart.
            // "Anything": the roles cover every role of every non-gun type they appear in (a charge's casing is no tool part).
            // A type's roles are keyed by pattern letter; the row names them by role name.
            // A row key `class:<c>` stands for every role declaring that class: it counts as covering them and prints as the class.
            java.util.Set<String> all = new java.util.HashSet<>();
            java.util.Set<String> covered = new java.util.HashSet<>(names);
            GearData.known().types().values().stream().filter(type -> !(type.behaviour().equals("ranged") && type.sockets().containsKey("barrel")))
                    .forEach(type -> type.sockets().forEach((rName, r) -> {
                        String rCls = cls(r);
                        boolean byClass = !rCls.isEmpty() && names.contains(Attunements.CLASS_KEY + rCls);
                        if (byClass)
                            covered.add(rName);
                        if (byClass || names.contains(rName))
                            type.sockets().keySet().forEach(all::add);
                    }));
            java.util.List<String> missing = all.stream().filter(n -> !covered.contains(n)).sorted().toList();
            java.util.function.Function<java.util.Collection<String>, String> joined = c -> c.stream()
                    .map(n -> Component.translatable(n.startsWith(Attunements.CLASS_KEY)
                            ? "modular.feedback.roleclass." + n.substring(Attunements.CLASS_KEY.length()) : "modular.feedback.role." + n).getString())
                    .collect(java.util.stream.Collectors.joining("/"));
            MutableComponent exact = !part.isEmpty() ? Component.translatable("gui.feedback.enchant.effect.role", joined.apply(mine))
                    : missing.isEmpty() ? Component.translatable("gui.feedback.enchant.effect.any")
                    : missing.size() * 3 <= names.size() ? Component.translatable("gui.feedback.enchant.effect.but", joined.apply(missing))
                    : Component.translatable("gui.feedback.enchant.effect.role", joined.apply(names));
            // The group the roles are mostly in, named; "anything" stays as it is. Ctrl shows the exact roles.
            Component lead = part.isEmpty() && missing.isEmpty() ? exact : Component.translatable("gui.feedback.enchant.group." + group(names));
            out.add(new Entry(mirror, lead, exact, what, b.kind().startsWith("cast_")));
        });
        // A kind's `.also.<n>` lines are its other contexts ("As a machine head: ..."): a line of their own, once per kind.
        net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
        // With a part in the slot they show only for a part that is a machine's.
        if (!part.isEmpty() && part.keySet().stream().noneMatch(r -> bucket(r).equals("machine")))
            return;
        roles.values().stream().map(Attunements.Behaviour::kind).distinct().forEach(kind -> {
            for (int n = 1; lang.has(DESC + kind + ".also." + n); n++) {
                String text = lang.getOrDefault(DESC + kind + ".also." + n);
                int colon = text.indexOf(": ");
                Component lead = Component.literal(colon < 0 ? "" : text.substring(0, colon + 1));
                out.add(new Entry(mirror, lead, lead, Component.literal(colon < 0 ? text : text.substring(colon + 2)), false));
            }
        });
    }

    /** What the picked side of the effect does on this part, from the first role the part could fill that it acts on; null when nothing. */
    private Component behaviour(Attunements.Effect e) {
        for (var role : new TreeMap<>(partRoles).entrySet()) {
            Attunements.Behaviour b = e.on(role.getKey(), role.getValue(), flip);
            if (b != null)
                return Component.translatable(descKey(b.kind(), role.getKey()));
        }
        return null;
    }

    private GearBuild.Fill made() {
        return menu.part().get(FModular.FILL.get());
    }

    private boolean owned(Attunements.Effect e) {
        GearBuild.Fill m = made();
        return m != null && m.attuned().containsKey(e.key());
    }

    private Material.Attuning attuning() {
        return menu.attuning();
    }

    /** The part's heat now, or at this tick of the game being played. */
    private float heat() {
        Material.Attuning p = attuning();
        if (playing)
            return EnchantGame.heat(p, startTemperature, samples.size());
        float held = ItemHeat.get(menu.part(), minecraft.level).value();
        return p == null ? held : EnchantGame.start(p, held);
    }

    /** What a session would cost now: from the part's heat when it is seated, else the full price. */
    private int cost() {
        if (menu.infusing())
            return Math.max(1, menu.infusionCost());
        Material.Attuning p = attuning();
        int base = p == null ? ModularTuning.ENCHANT_XP_COST.value() : EnchantGame.cost(p, playing ? startTemperature : heat());
        Attunements.Effect e = effect();
        float grain = e == null || menu.material() == null ? 0f : menu.worstGrain(e);
        return Math.max(1, Math.round(base * menu.library().costFactor() * EnchantGame.costScale(grain)));
    }

    private String why() {
        Material.Attuning p = attuning();
        if (menu.infusing()) {
            return switch (menu.infusionState()) {
                case EnchantMenu.INF_EMPTY -> "inf_put";
                case EnchantMenu.INF_NONE -> "inf_none";
                case EnchantMenu.INF_WEAK -> "inf_weak";
                default -> "ready";
            };
        }
        if (effects.isEmpty())
            return "none";
        if (p == null)
            return "put";
        Attunements.Effect e = effect();
        if (e == null)
            return "pick";
        if (!known(e))
            return "no_rite";
        if (noRoom(e, flip))
            return "no_room";
        if (!twists.isEmpty() && menu.fit(e, flip ? -1 : 1, twists) == 0)
            return "no_twist_room";
        return "ready";
    }

    /** Whether the player's own experience covers the price; an XP run or source beside the table may pay where this is false, so it never shuts Begin. */
    private boolean paid() {
        return minecraft.player != null && (minecraft.player.isCreative()
                || io.github.soundgoodizerfan.feedback.modular.research.Researching.points(minecraft.player) >= cost());
    }

    private Component price() {
        return Component.translatable("feedback.unit.xpu", Readout.figure(Quantity.EXPERIENCE, cost()));
    }

    private void pick(int i, boolean mirror) {
        if (i == chosen && mirror == flip)
            return;
        chosen = i;
        flip = mirror;
        twists = Twist.NONE;
        Attunements.Effect e = effect();
        word = e == null ? "" : Sigil.word(e);
        glyphs = new int[word.length()][][];
        for (int k = 0; k < word.length(); k++)
            glyphs[k] = SgaGlyphs.cells(word.charAt(k));
        pen = null;
        result = "";
        if (i < 0)
            return;
        Material m = menu.material();
        skin.cue(GuiSkin.Cue.SEAT, m == null ? null : m.kind().orElse(null), 1f);
    }

    private void begin() {
        Attunements.Effect e = effect();
        if (e == null || playing || !why().equals("ready"))
            return;
        startTemperature = heat();
        samples.clear();
        pen = new Sigil.Pen(attuning(), startTemperature, word);
        java.util.Arrays.fill(lit, false);
        java.util.Arrays.fill(accuracy, 0f);
        markedTicks = 0;
        wasMarking = false;
        wasInWindow = EnchantGame.held(attuning(), startTemperature) || startTemperature <= attuning().temperature().value();
        result = "";
        resultAt = -10_000;
        playing = true;
        skin.cue(GuiSkin.Cue.START);
        PacketDistributor.sendToServer(new EnchantBeginPayload(menu.containerId, e.id()));
    }

    private void finish() {
        Attunements.Effect e = effect();
        Material m = menu.material();
        if (!playing || e == null || m == null)
            return;
        playing = false;
        dragging = false;
        Sigil.Result r = pen.result();
        for (int i = 0; i < word.length(); i++)
            accuracy[i] = Math.max(pen.letterAccuracy(i, false), pen.letterAccuracy(i, true));
        EnchantGame.Verdict v = EnchantGame.judge(e, Math.max(1, menu.library().top(e)),
                menu.library().bandFactor() * EnchantGame.bandScale(menu.grain(e, r.negative())), r.accuracy(), r.negative(), r.reached());
        resultLevel = v.none() ? 0 : menu.fit(e, v.level(), twists);
        if (resultLevel == 0)
            v = new EnchantGame.Verdict(0, 0);
        result = v.none() ? "screen.feedback.enchant.result.none" : v.flaw() > 0 ? "screen.feedback.enchant.result.flawed"
                : "screen.feedback.enchant.result.clean";
        resultAt = net.minecraft.Util.getMillis();
        GuiSkin.play((v.none() ? FSounds.ENCHANT_FIZZ : v.flaw() > 0 ? FSounds.ENCHANT_FLAW : FSounds.ENCHANT_TAKE).get(), 1f);
        float cx = leftPos + SCOPE_X + SCOPE_W / 2f, cy = topPos + SCOPE_Y + SCOPE_H / 2f;
        if (v.none()) {
            shakeAt = GuiStyle.time();
            specks.burst(cx, cy, 12, 1.4f, 0.6f, 0x6A5A8C, 30, 2);
        } else {
            int rgb = v.flaw() > 0 ? AMBER : GOLD_HI;
            specks.burst(cx, cy, 20 + 10 * Math.abs(v.level()), 2.4f, 3.2f, rgb, 34, 2);
            specks.burst(cx, cy, 10, 1.2f, 1.8f, 0xFFFFFF, 40, 1);
            // The discharge: the book flares, the whole panel thumps, and the chime rises with the level taken.
            flareAt = GuiStyle.time();
            impact(v.flaw() > 0 ? 1.2f : 2f + Math.min(3, Math.abs(v.level())) * 0.6f);
            GuiSkin.play(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9f + 0.12f * Math.min(4, Math.abs(v.level())));
        }
        PacketDistributor.sendToServer(new EnchantFinishPayload(menu.containerId, e.id(), Twist.bits(twists), startTemperature, List.copyOf(samples)));
    }

    /** Panel-absolute px of a pad position in cell units. */
    private float padX(float cx) {
        return leftPos + SCOPE_X + 1 + Sigil.ORIGIN_X + cx * Sigil.CELL;
    }

    private float padY(float cy) {
        return topPos + SCOPE_Y + 1 + Sigil.ORIGIN_Y + cy * Sigil.CELL;
    }

    private int slotX(int i) {
        return leftPos + SCOPE_X + 1 + 3 + i / 4 * 14;
    }

    private int slotY(int i) {
        return topPos + SCOPE_Y + 1 + 3 + i % 4 * 18;
    }

    /** The guide cell's display column: reversed for a mirror. */
    private int col(int[] cell) {
        return flip ? SgaGlyphs.COLUMNS - 1 - cell[0] : cell[0];
    }

    private void refreshLit() {
        java.util.Arrays.fill(lit, false);
        if (pen == null || pen.done())
            return;
        float r2 = pen.reach() * pen.reach();
        for (int[] c : glyphs[pen.letter()])
            for (int k = 0; k < pen.points(); k++) {
                if (pen.pointLetter(k) != pen.letter())
                    continue;
                float dx = pen.pointX(k) - (col(c) + 0.5f), dy = pen.pointY(k) - (c[1] + 0.5f);
                if (dx * dx + dy * dy <= r2) {
                    lit[col(c) + SgaGlyphs.COLUMNS * c[1]] = true;
                    break;
                }
            }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.infusing() != shownInfusing)
            rebuildList();
        else if (!net.minecraft.world.item.ItemStack.isSameItemSameComponents(viewPart, menu.part()))
            rebuildView();
        specks.tick(0.03f);
        boolean has = !menu.part().isEmpty();
        if (has && !hadPart) {
            Material m = menu.material();
            skin.cue(GuiSkin.Cue.SEAT, m == null ? null : m.kind().orElse(null), 1f);
        }
        hadPart = has;
        if (!playing && !ClientSettings.reduceMotion() && ++ambient % 3 == 0) {
            java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
            boolean ready = why().equals("ready");
            specks.spawn(leftPos + SCOPE_X + 6 + r.nextFloat() * (SCOPE_W - 12), topPos + SCOPE_Y + SCOPE_H - 6,
                    (r.nextFloat() - 0.5f) * 0.3f, -0.35f - r.nextFloat() * 0.3f, ready ? GOLD_HI : VIOLET, 40, 1);
        }
        String why = why();
        begin.visible = !playing;
        begin.active = !playing && why.equals("ready");
        begin.setMessage(begin.active ? Component.translatable("gui.feedback.enchant.begin_for", price()) : Component.translatable("gui.feedback.enchant.need." + why));
        commit.visible = playing;
        if (!playing) {
            if (!has) {
                result = "";
                pen = null;
            }
            return;
        }
        Material.Attuning p = attuning();
        if (p == null || !has || pen == null) { // the part was taken out: the game is off
            playing = false;
            dragging = false;
            pen = null;
            return;
        }
        float prevX = pen.penX(), prevY = pen.penY();
        int x = Mth.clamp((int) Math.round((mouseX - leftPos - SCOPE_X - 1) / Sigil.PAD_W * 255), 0, 255);
        int y = Mth.clamp((int) Math.round((mouseY - topPos - SCOPE_Y - 1) / Sigil.PAD_H * 255), 0, 255);
        int sample = Sigil.pack(x, y, dragging);
        samples.add(sample);
        pen.tick(sample);
        boolean quiet = ClientSettings.reduceMotion();
        float hx = padX(pen.penX()), hy = padY(pen.penY());
        float speed = (float) Math.hypot(pen.penX() - prevX, pen.penY() - prevY);
        boolean window = !EnchantGame.held(p, startTemperature) && EnchantGame.live(p, startTemperature, samples.size() - 1);
        if (window && !wasInWindow)
            GuiSkin.play(FSounds.ENCHANT_WINDOW.get(), 1f);
        wasInWindow = window;
        if (pen.marking()) {
            if (!wasMarking)
                GuiSkin.play(FSounds.ENCHANT_ENGAGE.get(), 1f);
            if (++markedTicks % 5 == 0)
                GuiSkin.play(FSounds.ENCHANT_TONE.get(), 0.7f + Math.min(1f, speed));
            if (!quiet)
                specks.burst(hx, hy, 1, 0.5f, 0.5f, GOLD, 14, 1);
        }
        wasMarking = pen.marking();
        int done = pen.finishedLetter();
        if (done >= 0) {
            accuracy[done] = Math.max(pen.letterAccuracy(done, false), pen.letterAccuracy(done, true));
            if (!quiet)
                for (int[] c : glyphs[done]) {
                    float cx = padX(col(c) + 0.5f), cy = padY(c[1] + 0.5f);
                    specks.spawn(cx, cy, (slotX(done) + col(c) * 2 - cx) / 18f, (slotY(done) + c[1] * 2 - cy) / 18f, GOLD_HI, 18, 2);
                }
            GuiSkin.play(FSounds.ENCHANT_TONE.get(), 0.8f + 0.12f * done);
            GuiSkin.play((accuracy[done] >= 0.75f ? FSounds.ENCHANT_BAND : FSounds.ENCHANT_FLAW).get(), 1f);
        }
        refreshLit();
        if (EnchantGame.locked(p, startTemperature, samples.size()) || samples.size() >= ModularTuning.ENCHANT_MAX_TICKS || pen.done())
            finish();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (!ClientSettings.reduceMotion())
            specks.draw(g, partialTick);
        float flare = (GuiStyle.time() - flareAt) / 12f;
        if (flare >= 0f && flare < 1f && !ClientSettings.reduceMotion()) { // a short warm flash over the book
            g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, (int) ((1f - flare) * (1f - flare) * 0x50) << 24 | 0xFFE8A0);
        }
        long age = net.minecraft.Util.getMillis() - resultAt;
        if (!result.isEmpty() && age < 1600) {
            String key = resultLevel == 0 ? "none" : result.endsWith("flawed") ? "flawed" : "clean";
            GuiStyle.stamp(g, Component.translatable("screen.feedback.enchant.stamp." + key, Math.abs(resultLevel)),
                    leftPos + SCOPE_X + SCOPE_W / 2f, topPos + SCOPE_Y + SCOPE_H / 2f, age,
                    resultLevel == 0 ? ROSE : key.equals("flawed") ? AMBER : GOLD);
        }
    }

    private boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }

    /** The {@link #view} code of the row under the pointer, or -1. */
    private int rowAt(double mx, double my) {
        if (!over(mx, my, LIST_X + 1, LIST_Y + 2, LIST_W - 6, ROW * ROWS))
            return -1;
        int v = list.rowAt(my, topPos + LIST_Y + 2);
        return v >= 0 && v < view.size() ? view.get(v) : -1;
    }

    /** The element side whose picker bar is under the pointer (numbered as {@link #group}), or -1. */
    private int barAt(double mx, double my) {
        if (menu.infusing() || !over(mx, my, LIST_X, COL_Y, COL_STEP * AttunementElement.values().length, COL_H * 2 + 1))
            return -1;
        return (int) (mx - leftPos - LIST_X) / COL_STEP * 2 + (my >= topPos + COL_Y + COL_H ? 1 : 0);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (over(mx, my, LIST_X, LIST_Y, LIST_W, LIST_H) && view.size() > ROWS) {
            list.wheel(scrollY);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (settled() && button == 0) {
            Twist socket = twistAt(mx, my);
            if (socket != null) {
                var then = socket.toggle(twists);
                if (playing || !takes(socket) || then.equals(twists))
                    skin.cue(GuiSkin.Cue.REJECT);
                else {
                    twists = then;
                    skin.cue(GuiSkin.Cue.SEAT);
                }
                return true;
            }
            int bar = barAt(mx, my), row = rowAt(mx, my);
            if (bar >= 0 || row >= 0) {
                if (playing)
                    skin.cue(GuiSkin.Cue.REJECT);
                else if (row >= 0)
                    pick(row >> 1, (row & 1) == 1);
                else if (bar != group) {
                    group = bar;
                    list.snapTo(0);
                    rebuildView();
                    skin.cue(GuiSkin.Cue.SEAT);
                }
                return true;
            }
            if (playing && over(mx, my, SCOPE_X, SCOPE_Y, SCOPE_W, SCOPE_H)) {
                dragging = true;
                mouseX = mx;
                mouseY = my;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        mouseX = mx;
        mouseY = my;
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        mouseX = mx;
        mouseY = my;
        if (dragging)
            return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    /**
     * The picker: seven columns in element order, each a + bar rising over a mirror bar falling, filled by how much of the seated
     * part's capacity is used. A side with an effect to write here has a bright rim; the listed side has a pale one.
     */
    private void columns(GuiGraphics g, int mx, int my) {
        Material m = menu.material();
        if (menu.infusing())
            return;
        var materials = ClientMaterials.on(minecraft.level);
        int[] load = m == null || !menu.vessel().isEmpty() ? null : AttunementField.single(menu.held(), m, materials).load();
        int hovered = playing ? -1 : barAt(mx, my);
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                int side = element.ordinal() * 2 + (mirror ? 1 : 0), rgb = element.colour(mirror);
                int x = leftPos + LIST_X + element.ordinal() * COL_STEP, top = topPos + COL_Y + (mirror ? COL_H + 1 : 0);
                g.fill(x, top, x + COL_W, top + COL_H, (side == hovered ? 0x70 : knownIn[side] > 0 ? 0x48 : 0x20) << 24 | rgb);
                if (load != null) {
                    int used = load[AttunementField.side(element, mirror)], cap = AttunementField.capacity(m, element, mirror, materials);
                    int fill = used <= 0 ? 0 : used >= cap ? COL_H : Math.max(1, Math.round(COL_H * used / (float) cap));
                    g.fill(x, mirror ? top : top + COL_H - fill, x + COL_W, mirror ? top + fill : top + COL_H, 0xFF000000 | (used > cap ? OVER : rgb));
                }
                if (side == group || knownIn[side] > 0)
                    g.renderOutline(x, top, COL_W, COL_H, 0xFF000000 | (side == group ? skin.ink() : rgb));
            }
    }

    /** The twist sockets: the picked ones filled and bright, those that mean nothing on this part dim. */
    private void sockets(GuiGraphics g, int mx, int my) {
        if (effect() == null || menu.infusing())
            return;
        Twist hovered = playing ? null : twistAt(mx, my);
        for (int pass = 0; pass < 2; pass++) // the picked ones last, so a neighbour's edge never crosses theirs
            for (int i = 0; i < Twist.ALL.size(); i++) {
                Twist t = Twist.ALL.get(i);
                boolean picked = twists.contains(t), open = takes(t);
                if (picked != (pass == 1))
                    continue;
                int x = leftPos + TWIST_X + i / 2 * TWIST_STEP, y = topPos + TWIST_Y + i % 2 * TWIST_STEP;
                g.fill(x, y, x + TWIST_W, y + TWIST_W, picked ? 0x70000000 | GOLD : open && t == hovered ? 0x50000000 | VIOLET : 0x40000000);
                g.renderOutline(x, y, TWIST_W, TWIST_W, 0xFF000000 | (picked ? GOLD_HI : skin.trim()));
                int colour = !open ? 0x50000000 | skin.dim() & 0xFFFFFF : 0xFF000000 | (picked ? GOLD_HI : skin.ink());
                for (int[] c : TWIST_GLYPHS.get(i))
                    g.fill(x + 3 + c[0], y + 3 + c[1], x + 4 + c[0], y + 4 + c[1], colour);
            }
    }

    private static void pip(GuiGraphics g, int cx, int cy, int colour) {
        g.fill(cx, cy - 2, cx + 1, cy + 3, colour);
        g.fill(cx - 2, cy, cx + 3, cy + 1, colour);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, colour);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        // The panel's violet is pulled toward the chosen effect's element colour, fading between effects (snapping with reduce motion).
        var tintEffect = effect();
        boolean tinted = tintEffect != null && !menu.infusing();
        if (tinted) {
            int target = tintEffect.element().colour(flip);
            hueRgb = hueAmount < 0.05f || ClientSettings.reduceMotion() ? target : GuiSkin.lerp(hueRgb, target, 0.15f) & 0xFFFFFF;
        }
        hueAmount = ClientSettings.reduceMotion() ? (tinted ? 1f : 0f) : Mth.lerp(0.15f, hueAmount, tinted ? 1f : 0f);
        GuiSkin.panelHue = hueRgb;
        GuiSkin.panelHueAmount = hueAmount;
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        GuiSkin.panelHueAmount = 0f;
        inventory(g, EnchantMenu.INV_X, EnchantMenu.INV_Y);
        if (menu.infusing()) {
            int iy = topPos + 206;
            g.drawString(font, Component.translatable("gui.feedback.enchant.infusion.needs", menu.infusionEterna()), leftPos + 244, iy, skin.ink(), false);
            g.drawString(font, Component.translatable("gui.feedback.enchant.infusion.has", menu.library().room().eterna()), leftPos + 244, iy + 10, skin.dim(), false);
            g.drawString(font, Component.translatable("gui.feedback.enchant.infusion.cost", menu.infusionCost()), leftPos + 244, iy + 20, skin.accent(), false);
        }
        // The Apothic room, as a stack of lines in the free corner (a raven table shows its dials instead, and its Clues only).
        var room = menu.library().room();
        if (room.eterna() + room.quanta() + room.arcana() > 0 || room.clues() > 1 || room.raven()) {
            int ry = topPos + 206;
            if (!room.raven()) {
                g.drawString(font, Component.translatable("gui.feedback.enchant.dial.eterna").getString() + " " + room.eterna(), leftPos + 244, ry, skin.ink(), false);
                g.drawString(font, Component.translatable("gui.feedback.enchant.dial.quanta").getString() + " " + room.quanta(), leftPos + 244, ry + 10, skin.ink(), false);
                g.drawString(font, Component.translatable("gui.feedback.enchant.dial.arcana").getString() + " " + room.arcana(), leftPos + 244, ry + 20, skin.ink(), false);
                ry += 30;
            }
            g.drawString(font, Component.translatable("gui.feedback.enchant.clues", room.clues()), leftPos + 244, ry, skin.dim(), false);
            // Each clue past the first shows one more thing about the chosen effect before Begin: its judging band, then the level it can reach here.
            var chosenEffect = effect();
            if (chosenEffect != null && !blind()) {
                if (room.clues() >= 2)
                    g.drawString(font, Component.translatable("gui.feedback.enchant.clue_band", Math.round(chosenEffect.target() * 100)), leftPos + 244, ry + 10, skin.accent(), false);
                if (room.clues() >= 3)
                    g.drawString(font, Component.translatable("gui.feedback.enchant.clue_level", menu.library().top(chosenEffect)), leftPos + 244, ry + 20, skin.accent(), false);
            }
        }
        if (menu.library().room().raven())
            for (int i = 0; i < 3; i++)
                g.drawString(font, Component.translatable("gui.feedback.enchant.dial." + new String[] {"eterna", "quanta", "arcana"}[i]).getString() + " " + dials[i],
                        leftPos + 8, topPos + 199 + i * 24, skin.ink(), false);
        float t = GuiStyle.time();
        Attunements.Effect e = effect();
        Material.Attuning p = attuning();

        showcase(g, t);
        skin.slot(g, leftPos + EnchantMenu.PART_X, topPos + EnchantMenu.PART_Y);
        if (menu.infusing())
            skin.slot(g, leftPos + EnchantMenu.PART_X + 40, topPos + EnchantMenu.PART_Y);
        // The socket: a gold ring marches round a part that is seated, faster while it is being worked.
        if (!menu.part().isEmpty()) {
            int x0 = leftPos + EnchantMenu.PART_X - 3, y0 = topPos + EnchantMenu.PART_Y - 3;
            if (ClientSettings.reduceMotion())
                GuiStyle.perimeter(g, x0, y0, x0 + 22, y0 + 22, 0, 84, skin.accent());
            else
                for (int k = 0; k < 84; k += 12)
                    GuiStyle.perimeter(g, x0, y0, x0 + 22, y0 + 22, (int) (t * (playing ? 1.6f : 0.5f)) + k, 6, skin.accent());
        }
        columns(g, mx, my);
        sockets(g, mx, my);

        // The effect list.
        int lx = leftPos + LIST_X, ly = topPos + LIST_Y;
        skin.inset(g, lx, ly, LIST_W, LIST_H);
        list.size(view.size());
        list.update(skin);
        list.begin(g, lx + 1, ly + 2, LIST_W - 6);
        for (int r = 0; r < list.drawn(); r++) {
            int vi = list.first() + r;
            int ry = ly + 2 + r * ROW - list.offset(), rx = lx + 1, rw = LIST_W - 6;
            if (view.get(vi) == UNKNOWN) {
                g.drawString(font, Component.translatable("gui.feedback.enchant.unknown", unknownIn[group]), rx + 4 + SgaGlyphs.COLUMNS * 2 + 5, ry + 4, skin.dim(), false);
                continue;
            }
            int idx = view.get(vi) >> 1;
            boolean mirror = (view.get(vi) & 1) == 1;
            Attunements.Effect row = effects.get(idx);
            boolean picked = idx == chosen && mirror == flip;
            skin.row(g, rx, ry, rw, ROW, picked, !playing && over(mx, my, LIST_X + 1, ry - topPos, rw, ROW));
            int colour = picked ? skin.accent() : noRoom(row, mirror) ? skin.dim() : skin.ink();
            for (int[] c : initials[idx]) {
                int gx = rx + 4 + (mirror ? SgaGlyphs.COLUMNS - 1 - c[0] : c[0]) * 2;
                g.fill(gx, ry + 1 + c[1] * 2, gx + 2, ry + 3 + c[1] * 2, 0xFF000000 | colour);
            }
            g.drawString(font, font.plainSubstrByWidth(labelOf(row, mirror).getString(), rw - 27), rx + 4 + SgaGlyphs.COLUMNS * 2 + 5, ry + 4, colour, false);
            if (owned(row))
                pip(g, rx + rw - 6, ry + ROW / 2, skin.accent());
        }
        list.end(g);
        list.bar(g, skin, lx + LIST_W - 4, ly + 2, ROW * ROWS);
        if (view.isEmpty())
            paragraph(g, Component.translatable("gui.feedback.enchant.side_empty"), lx + 6, ly + 8, LIST_W - 12, skin.dim());

        pad(g, t, e, p, mx, my);

        // Heat bar: the attuning window on it, the part's heat marked.
        int hx = leftPos + HEAT_X, hy = topPos + SCOPE_Y;
        skin.inset(g, hx - 1, hy, HEAT_W + 2, SCOPE_H);
        if (p != null) {
            int top = hy + 1, h = SCOPE_H - 2;
            float lo = p.lock().value() - 20f, hi = Math.max(playing ? startTemperature : heat(), p.temperature().value()) + 20f;
            int wTop = top + Math.round((1f - (p.temperature().value() - lo) / (hi - lo)) * h);
            int wBottom = top + Math.round((1f - (p.lock().value() - lo) / (hi - lo)) * h);
            g.fill(hx, top, hx + HEAT_W, wTop, 0x30FF6A4A);
            g.fillGradient(hx, wTop, hx + HEAT_W, wBottom, 0x70F2CC5A, 0x30F2CC5A);
            g.fill(hx, wBottom, hx + HEAT_W, top + h, 0x302A4AA0);
            int y = top + Math.round((1f - Mth.clamp((heat() - lo) / (hi - lo), 0f, 1f)) * h);
            int beat = ClientSettings.reduceMotion() ? 0x20 : (int) (0x28 + 0x18 * Mth.sin(t * 0.2f));
            g.fillGradient(hx - 2, y - 7, hx + HEAT_W + 2, y, 0x00F2CC5A, beat << 24 | GOLD);
            g.fillGradient(hx - 2, y, hx + HEAT_W + 2, y + 7, beat << 24 | GOLD, 0x00F2CC5A);
            g.fill(hx - 2, y - 1, hx + HEAT_W + 2, y + 1, skin.ink());
        }

        // Begin, once nothing stands in its way: a gold ring marches round it.
        if (begin != null && begin.visible && begin.active && !ClientSettings.reduceMotion()) {
            int bx = leftPos + BTN_X - 2, by = topPos + BTN_Y - 2;
            for (int k = 0; k < 348; k += 29)
                GuiStyle.perimeter(g, bx, by, bx + BTN_W + 4, by + 18, (int) (t * 0.8f) + k, 10, skin.accent());
        }
    }

    /**
     * The showcase: a sunken box with the seated part turning large in a halo, tinted by its heat (cold violet, hot gold);
     * an empty box shows a dim ghost ring. The real slot sits beside it, so clicks and tooltips are vanilla's.
     */
    private void showcase(GuiGraphics g, float t) {
        int x = leftPos + SHOW_X, y = topPos + SHOW_Y;
        skin.inset(g, x, y, SHOW_W, SHOW_H);
        int cx = x + 30, cy = y + SHOW_H / 2;
        boolean has = !menu.part().isEmpty();
        boolean quiet = ClientSettings.reduceMotion();
        float breath = quiet ? 0.5f : 0.5f + 0.5f * Mth.sin(t * 0.06f);
        Material.Attuning p = attuning();
        // Heat decides the tint: 0 at the part's lock, 1 at its attuning temperature and above.
        float warm = p == null ? 0f : Mth.clamp((heat() - p.lock().value()) / Math.max(1f, p.temperature().value() - p.lock().value()), 0f, 1f);
        int tint = GuiSkin.lerp(VIOLET, GOLD, warm);
        if (has) {
            for (int i = 0; i < 5; i++) {
                int r = 26 - i * 5;
                g.fill(cx - r, cy - r, cx + r, cy + r, (int) (0x0A + 0x08 * breath + (playing ? 4 : 0)) << 24 | tint);
            }
            GuiStyle.spinItem(g, menu.part(), cx, cy, 2.8f, true);
        } else {
            for (int k = 0; k < 24; k += 4)
                GuiStyle.perimeter(g, cx - 14, cy - 14, cx + 14, cy + 14, (int) (t * 0.2f) + k * 4, 5, 0x50FFFFFF & (skin.dim() | 0xFF000000));
        }
    }

    /** The pad's floor: a glow that breathes (gold once Begin is open, violet before) and a field of twinkling stars. */
    private void backdrop(GuiGraphics g, float t, int x, int y, int w, int h) {
        boolean ready = why().equals("ready"), quiet = ClientSettings.reduceMotion();
        int tint = ready ? GOLD : VIOLET;
        float breath = quiet ? 0.5f : 0.5f + 0.5f * Mth.sin(t * 0.05f);
        int cx = x + w / 2, cy = y + h / 2;
        for (int i = 0; i < 6; i++) {
            int a = (int) ((playing ? 0x05 : 0x04 + 0x04 * breath) + (ready ? 2 : 0));
            g.fill(cx - (w / 2 - 4) + i * 10, cy - (h / 2 - 2) + i * 6, cx + (w / 2 - 4) - i * 10, cy + (h / 2 - 2) - i * 6, a << 24 | tint);
        }
        for (int k = 0; k < 22; k++) {
            int sx = x + 3 + k * 47 % (w - 6), sy = y + 3 + k * 29 % (h - 6);
            int a = quiet ? 0x30 : (int) (0x30 + 0x30 * Mth.sin(t * 0.06f + k * 1.7f));
            g.fill(sx, sy, sx + 1, sy + 1, Math.max(a, 8) << 24 | GOLD_HI);
        }
    }

    /** A glyph's lit cells as {@code cell}-px squares from (x, y), reversed for a mirror. */
    private void glyph(GuiGraphics g, int[][] cells, int x, int y, int cell, int colour) {
        for (int[] c : cells)
            g.fill(x + col(c) * cell, y + c[1] * cell, x + col(c) * cell + cell, y + c[1] * cell + cell, colour);
    }

    /** The pad: the letter's stars, the pen's trail and head, written letters, ink, and the word or hint when idle. */
    private void pad(GuiGraphics g, float t, Attunements.Effect e, Material.Attuning p, int mx, int my) {
        int sx = leftPos + SCOPE_X + GuiStyle.shake(shakeAt, 2), sy = topPos + SCOPE_Y;
        int ix = sx + 1, iw = SCOPE_W - 2, iy = sy + 1, ih = SCOPE_H - 2;
        skin.inset(g, sx, sy, SCOPE_W, SCOPE_H);
        backdrop(g, t, sx + 1, sy + 1, SCOPE_W - 2, SCOPE_H - 2);
        boolean session = pen != null && (playing || !result.isEmpty());
        if (playing && pen != null) {
            if (!pen.done() && !blind()) {
                int pulse = ClientSettings.reduceMotion() ? 0 : (int) (0x10 * Mth.sin(t * 0.15f));
                for (int[] c : glyphs[pen.letter()]) {
                    int cx = ix + Math.round(Sigil.ORIGIN_X + (col(c) + 0.5f) * Sigil.CELL), cy = iy + Math.round(Sigil.ORIGIN_Y + (c[1] + 0.5f) * Sigil.CELL);
                    boolean on = lit[col(c) + SgaGlyphs.COLUMNS * c[1]];
                    g.fill(cx - 5, cy - 5, cx + 6, cy + 6, (on ? 0x30 : 0x18) << 24 | (on ? GOLD : VIOLET));
                    g.fill(cx - 3, cy - 3, cx + 4, cy + 4, on ? 0xE0000000 | GOLD_HI : (0x40 + pulse) << 24 | VIOLET);
                }
            }
            int px = Integer.MIN_VALUE, py = 0;
            for (int k = 0; k < pen.points(); k++) {
                if (pen.pointLetter(k) != pen.letter()) {
                    px = Integer.MIN_VALUE;
                    continue;
                }
                int x = Math.round(padX(pen.pointX(k))), y = Math.round(padY(pen.pointY(k)));
                g.fill(x, y - 1, x + 1, y + 2, 0x20F6DD8A);
                if (px != Integer.MIN_VALUE)
                    GuiStyle.line(g, px, py, x, y, skin.accent());
                px = x;
                py = y;
            }
            int hx = Math.round(padX(pen.penX())), hy = Math.round(padY(pen.penY()));
            g.fill(hx - 3, hy - 3, hx + 4, hy + 4, (pen.marking() ? 0x50 : 0x28) << 24 | (pen.marking() ? GOLD_HI : VIOLET));
            g.fill(hx - 1, hy - 1, hx + 2, hy + 2, pen.marking() ? 0xFFFFFFFF : skin.ink());
            // Written letters, small in the left margin.
            for (int i = 0; i < pen.letter() && i < glyphs.length && !blind(); i++)
                glyph(g, glyphs[i], slotX(i) + (sx - leftPos - SCOPE_X), slotY(i), 2, 0xFF000000 | (accuracy[i] >= 0.75f ? GOLD : skin.dim()));
            ink.render(g, skin, ix + iw - 9, iy + 3, 5, ih - 6);
            if (!pen.reached() && !dragging)
                paragraph(g, Component.translatable("gui.feedback.enchant.stars_hint"), ix + 4, iy + ih - 11 - 10, iw - 20, lerpHint(t));
            return;
        }
        // Idle or finished: the whole word, readable; coloured by accuracy once written.
        if (!word.isEmpty() && !blind()) {
            int cell = 4;
            while (cell > 2 && word.length() * (SgaGlyphs.COLUMNS * cell + 4) - 4 > iw - 8)
                cell--;
            int step = SgaGlyphs.COLUMNS * cell + 4;
            int wx = ix + (iw - (word.length() * step - 4)) / 2, wy = iy + 8;
            for (int i = 0; i < glyphs.length; i++) {
                // A slow wave of light runs along the word while it idles.
                float wave = session || ClientSettings.reduceMotion() ? 0f : (float) Math.pow(Math.max(0f, Mth.sin(t * 0.07f - i * 0.9f)), 4);
                int base = !session ? skin.ink() : accuracy[i] >= 0.75f ? GOLD : skin.dim();
                int halo = (int) (0x14 + 0x30 * wave);
                for (int[] c : glyphs[i])
                    g.fill(wx + i * step + col(c) * cell - 1, wy + c[1] * cell - 1, wx + i * step + col(c) * cell + cell + 1, wy + c[1] * cell + cell + 1, halo << 24 | VIOLET);
                glyph(g, glyphs[i], wx + i * step, wy, cell, 0xFF000000 | GuiSkin.lerp(base, GOLD_HI, wave));
            }
        }
        if (session && !result.isEmpty()) {
            g.drawString(font, Component.translatable(result, Math.abs(resultLevel)), ix + 4, iy + ih - 11, skin.accent(), false);
        } else if (e != null && !blind()) {
            // What this will do on this part, before anything is spent; as much as fits, the row's tooltip has it whole.
            Component does = behaviour(e);
            if (does != null)
                for (Twist on : twists)
                    does = Component.translatable(twistKey(on, "says"), does);
            List<FormattedCharSequence> lines = does == null ? List.of()
                    : font.split(Component.literal(org.apache.commons.lang3.StringUtils.capitalize(does.getString())), iw - 12);
            for (int i = 0; i < Math.min(4, lines.size()); i++)
                g.drawString(font, lines.get(i), ix + 6, iy + 41 + i * 10, skin.ink(), false);
        }
    }

    /** The hint breathes between dim and accent, so the eye finds it. */
    private int lerpHint(float t) {
        return ClientSettings.reduceMotion() ? skin.accent() : GuiSkin.lerp(skin.dim(), skin.accent(), 0.5f + 0.5f * Mth.sin(t * 0.12f));
    }

    private int paragraph(GuiGraphics g, Component c, int x, int y, int w, int colour) {
        for (FormattedCharSequence line : font.split(c, w)) {
            g.drawString(font, line, x, y, colour, false);
            y += 10;
        }
        return y;
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);
        int before = hoverRow;
        hoverRow = -1;
        if (hoveredSlot != null)
            return;
        Twist socket = playing ? null : twistAt(mouseX, mouseY);
        if (socket != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.feedback.enchant.twist." + socket.id()).withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.translatable(twistKey(socket, "tip")));
            boolean full = takes(socket) && socket.toggle(twists).equals(twists);
            lines.add(takes(socket) && !full ? Component.translatable("gui.feedback.enchant.twist.load").withStyle(ChatFormatting.GRAY)
                    : Component.translatable(menu.part().isEmpty() ? "gui.feedback.enchant.state.put"
                            : "gui.feedback.enchant.twist." + (full ? "full" : menu.refusal(socket, effect(), flip))).withStyle(ChatFormatting.RED));
            wrapped(g, lines, mouseX, mouseY);
            return;
        }
        int row = rowAt(mouseX, mouseY);
        if (row >> 1 != before)
            entryIdx = 0;
        if (row >= 0) {
            hoverRow = row >> 1;
            hoverMirror = (row & 1) == 1;
            Attunements.Effect e = effects.get(hoverRow);
            List<Component> lines = effectLines(e);
            if (owned(e))
                lines.add(Component.translatable("gui.feedback.enchant.owned").withStyle(ChatFormatting.YELLOW));
            if (noRoom(e, hoverMirror))
                lines.add(Component.translatable("gui.feedback.enchant.state.no_room").withStyle(ChatFormatting.RED));
            wrapped(g, lines, mouseX, mouseY);
            return;
        }
        int bar = barAt(mouseX, mouseY);
        if (row == UNKNOWN)
            wrapped(g, List.of(Component.translatable("gui.feedback.enchant.unknown_tip")), mouseX, mouseY);
        else if (bar >= 0) {
            AttunementElement element = AttunementElement.values()[bar >> 1];
            boolean mirror = (bar & 1) == 1;
            List<Component> lines = new ArrayList<>();
            lines.add(element.label(mirror).copy().withColor(element.colour(mirror)));
            if (menu.material() != null && menu.vessel().isEmpty()) {
                var materials = ClientMaterials.on(minecraft.level);
                lines.add(Component.translatable("gui.feedback.enchant.side_load",
                        AttunementField.single(menu.held(), menu.material(), materials).load()[AttunementField.side(element, mirror)],
                        AttunementField.capacity(menu.material(), element, mirror, materials)).withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("gui.feedback.enchant.side_count", knownIn[bar], unknownIn[bar]).withStyle(ChatFormatting.GRAY));
            wrapped(g, lines, mouseX, mouseY);
        } else if (!playing && over(mouseX, mouseY, BTN_X, BTN_Y, BTN_W, 14)) {
            String why = why();
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.feedback.enchant.state." + why));
            if (why.equals("ready") && !paid())
                lines.add(Component.translatable("gui.feedback.enchant.unpaid_tip").withStyle(ChatFormatting.RED));
            int off = Math.round((1f - menu.library().costFactor()) * 100f);
            if (off > 0)
                lines.add(Component.translatable("gui.feedback.enchant.room", off).withStyle(ChatFormatting.GRAY));
            wrapped(g, lines, mouseX, mouseY);
        } else if (effect() == null && over(mouseX, mouseY, SCOPE_X, SCOPE_Y, SCOPE_W, SCOPE_H)) // never over a word: it would hide what is read or written
            wrapped(g, List.of(Component.translatable("gui.feedback.enchant.tip.gauge")), mouseX, mouseY);
        else if (over(mouseX, mouseY, HEAT_X - 1, SCOPE_Y, HEAT_W + 2, SCOPE_H)) {
            Material.Attuning p = attuning();
            wrapped(g, List.of(p == null ? Component.translatable("gui.feedback.enchant.tip.heat")
                    : Component.translatable("gui.feedback.enchant.heat." + (EnchantGame.held(p, playing ? startTemperature : heat()) ? "cold" : "hot"))), mouseX, mouseY);
        }
    }

    /** A tooltip wrapped to a readable width. */
    private void wrapped(GuiGraphics g, List<Component> lines, int mouseX, int mouseY) {
        g.renderTooltip(font, lines.stream().flatMap(l -> font.split(l, 220).stream()).toList(), mouseX, mouseY);
    }

    /** The best level the picked side can reach here (the rite's, or what the seated part takes if lower), and the part's grain for it when it has one. */
    private Component best(Attunements.Effect e) {
        int top = menu.library().top(e);
        MutableComponent line = Component.translatable("gui.feedback.enchant.best", Math.abs(menu.fit(e, flip ? -top : top, twists)));
        float grain = menu.grain(e, flip);
        if (Math.abs(grain) >= ModularTuning.ATTUNE_GRAIN_WITH)
            line.append(Component.translatable("gui.feedback.enchant.grain." + (grain > 0 ? "with" : "against")));
        return line;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        if (!menu.part().isEmpty())
            g.drawString(font, font.plainSubstrByWidth(menu.part().getHoverName().getString(), SHOW_X + SHOW_W - 200 - 4), PART_NAME_X, 13, skin.ink(), false);
        if (!menu.infusing()) {
            AttunementElement side = AttunementElement.values()[group >> 1];
            g.drawString(font, side.label((group & 1) == 1), LIST_X + 1, SIDE_Y, 0xFF000000 | side.colour((group & 1) == 1), false);
        }
        Attunements.Effect e = effect();
        if (e != null)
            g.drawString(font, font.plainSubstrByWidth(labelOf(e, flip).getString(), SCOPE_W - 4), SCOPE_X + 2, SCOPE_Y - 11, skin.accent(), false);
        // One line under the pad: too little experience, else what the best word would give.
        boolean ready = why().equals("ready");
        if (!playing && ready && !paid())
            g.drawString(font, Component.translatable("gui.feedback.enchant.unpaid"), SCOPE_X + 2, BEST_Y, skin.warn(), false);
        else if (ready && !menu.infusing())
            g.drawString(font, best(e), SCOPE_X + 2, BEST_Y, skin.dim(), false);
        g.drawString(font, Component.translatable("gui.feedback.enchant.heat"), HEAT_X + HEAT_W / 2 - font.width(Component.translatable("gui.feedback.enchant.heat")) / 2,
                SCOPE_Y - 11, skin.dim(), false);
    }
}
