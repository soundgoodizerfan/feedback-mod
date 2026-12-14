// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import io.github.soundgoodizerfan.feedback.modular.blueprint.BoardTree;
import io.github.soundgoodizerfan.feedback.modular.type.BuildNames;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprintItem;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularModifiers;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.client.gun.GunPreview;
import io.github.soundgoodizerfan.feedback.modular.blueprint.FigureReach;
import io.github.soundgoodizerfan.feedback.modular.blueprint.MaterialChoice;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.weapon.GunDesignation;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.ColourPicker;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Layout;
import io.github.soundgoodizerfan.feedback.client.gui.SkinPopup;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;

/**
 * The Blueprint Table: a drafting board. The design is drawn as an exploded assembly of its own parts in a
 * roomy pan-and-zoom panel, and everything it offers comes from {@link ToolDesigns}, the same model the Tool
 * Table makes things from, so a drawing is exactly what the Tool Table would accept and the figures are the
 * ones of the item it would make (spec 6, 4.2: the blueprint predicts, instruments measure). Heat and flaws are
 * not drawn: a flaw is what forging adds. The printed paper, the menu and the payload are unchanged.
 *
 * <h2>The sheet</h2>
 * <ul>
 * <li><b>Drawer</b> (top): the types as icons, scrolled by the wheel; the search button opens the long list.</li>
 * <li><b>Canvas</b>: each part a node placed where the type's {@code patterns} picture puts its letter (the
 * pattern is a small drawing of the item); parts no pattern lays (the optional ones) sit in a tray beside or
 * under it, the ones that can be added as dashed slots. A link joins letters that touch in the pattern, drawn
 * by the design's {@code JOINT} figure (thick and cool with margin, amber near the limit, thin dashed red past
 * it). A drawing that cannot be made shows the failing link in red with the reason beside it. Drag to pan,
 * wheel to zoom about the pointer, click a part to select it, click a dashed slot to add one, the corner mark
 * to take one off. Qualities are chips along the bottom edge.</li>
 * <li><b>Part panel</b> (bottom left): the selected part's material swatches and shape thumbnails. A material
 * item carried on the cursor paints any part it is clicked on; the sample slot sets the selected part once.</li>
 * <li><b>Figures</b> (bottom right): one bar per figure and per quantity a family gives (words as text rows) with a tick for the first drawing; the arrow says it
 * has moved. Shift prints the figure. Hovering a row lights the parts that changed it ({@link #traceFor}).
 * Hovering a swatch, a shape or a part with a material in hand shows the would-be figures as a ghost mark.
 * Pinned drafts (up to three) add their own coloured tick to every bar.</li>
 * </ul>
 * Layout, icons and predictions are worked out when an edit is made ({@link #refresh}), never per frame.
 */
public final class BlueprintBoard {

    /** What the board needs from whatever shows it: the stack on the cursor, and word that the selected part changed or that a sample slot is wanted. */
    public interface Host {
        ItemStack carried();

        /** The selected part changed, so a sample meant for the old one should go back (the table clears its slot). */
        void selectionChanged();

        /** Whether a sample slot is wanted for the selected part (the table's), which it shows only while one is selected. */
        void sampleWanted(boolean wanted);

        /** Whether the board offers only food: dish types (and every one of them), no treatise needed. The Prep Table's Blueprint tab says yes. */
        default boolean foodOnly() {
            return false;
        }

        /** The schools whose treatise the player holds here, one bit each; the board offers only types it can draw. */
        default int schools() {
            net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
            return player == null ? 0 : io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.mask(player);
        }
    }

    /** The smallest the board is laid out at (a host with more room passes it through {@link #resize}), and the height it starts at. */
    static final int MIN_W = 440, MIN_H = 248, DEFAULT_H = 292;

    private final Host host;
    private final GuiSkin skin;
    private final net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
    /** Where the board's top-left is on the screen; set by the host before it draws or forwards input. */
    private int ox, oy;
    private final List<AbstractWidget> widgets = new ArrayList<>();
    /** The drawing's cosmetic colour (a pulse gun's beam), set by the picker, printed with the design. */
    private int colour = GearBuild.DEFAULT_COLOUR;
    /** The drawing is a fine build: a quarter of the parts, a machine for finespace (only types a cell hosts). */
    private boolean fine;
    private ColourPicker picker;
    /** Each widget's place relative to the board's top-left, so a move of the board (a window dragged or scrolled) moves them. */
    private final List<int[]> widgetAt = new ArrayList<>();


    // geometry, relative to the board's top-left; worked out from the board's size by layout()
    private static final int MARGIN = 8, GAP = 4, BAR_H = 16, SPINE_W = 112, CARD_W = 184, STRIP_H = 78, SPINE_ROW = 20, FIG_COL = 150;
    /** The board's size now. */
    private int width = MIN_W, height = DEFAULT_H;
    /** The structure spine down the left, and the figures strip under the drawing. */
    private Layout.Rect spine = new Layout.Rect(8, 24, SPINE_W, 260), strip = new Layout.Rect(124, 210, 240, 74);
    /** No part picked: the part card has nothing to say, so the drawing takes its room. */
    private boolean panelsHidden;
    private Layout.Rect canvas = new Layout.Rect(124, 24, 300, 180), call = new Layout.Rect(428, 24, CARD_W, 260), res = new Layout.Rect(124, 210, 300, 74);
    private Layout.Rect searchBtn = new Layout.Rect(8, 4, 56, 16),
            pinsArea = new Layout.Rect(278, 4, 48, 16), pinBtn = new Layout.Rect(326, 4, 26, 16);
    /** A node's size and the distance between nodes, in drawing units. */
    private static final float NODE = 34, PITCH = 52;
    private static final int ROW_H = 10, LABEL_W = 50, BAR_W = 62;
    private static final int SWATCH = 18, SWATCH_PITCH = 20, THUMB = 22, THUMB_PITCH = 24;
    private static final float MIN_ZOOM = 0.4f, MAX_ZOOM = 3.0f;
    private static final int MAX_PINS = 3;
    /** A design of more drawn parts than this folds the type's groups into clusters. */
    /** The series colours of the pinned drafts: data marks on the bars, not text. */
    private static final int[] PIN_COLOURS = {0xFFF2C14E, 0xFF7FE0B0, 0xFFE08FE8};

    /** A part (or a slot for one) on the canvas, at a place in drawing units. */
    private record Node(String key, String role, boolean ghost, float x, float y, ItemStack icon, boolean faint) {
        Node(String key, String role, boolean ghost, float x, float y, ItemStack icon) {
            this(key, role, ghost, x, y, icon, false);
        }
    }

    /** A link between two nodes, and the pairs of parts it stands for (several where a closed group's members join the same node). */
    private record Link(int a, int b, List<String[]> pairs) {
    }

    /** Where a drawing fails: the roles at fault (none for the whole drawing) and why. */
    private record Fault(List<String> roles, Component reason) {
    }

    /** Everything about an edit that can be put back: a pinned draft. */
    private record Draft(ResourceLocation type, int form, Set<String> extras, Map<String, Integer> sizes, Map<String, Integer> shape,
                         Map<String, ResourceLocation> material, Edge edge, String selected, Map<String, Float> axes, boolean fine) {
    }

    private record Pin(Draft draft, ModularFigures figures, GearBuild design) {
    }

    /** One row of the figure panel: a figure ({@code fig}) or a number a family gives ({@code use}); {@code id} is its measure id. */
    private record Row(String id, Fig fig, BenchUses.Use use) {
    }

    private List<ResourceLocation> types;
    private final List<ItemStack> typeIcons = new ArrayList<>();
    /** The schools the types were last cut to; the list is rebuilt when the host says otherwise. */
    private int schoolsSeen;
    private int type;
    private int form;
    private final Set<String> extras = new LinkedHashSet<>();
    /** The size of each ranged part (a charge's filler), beside the pattern: a part with a count is one part. */
    private final Map<String, Integer> sizes = new HashMap<>();
    /** The window that opens over the sheet to pick a type by name. */
    private final TypeGrid typeGrid;
    /** The part whose swatches and shapes are shown; null picks the first. */
    private String selected;
    private Edge edge = Edge.STANDARD;
    /** Per role letter, which of its shapes is drawn and which material (by id; absent is the type's default). */
    private final Map<String, Integer> shape = new HashMap<>();
    private final Map<String, ResourceLocation> matId = new HashMap<>();
    /** Per part, which of its slots the swatches paint (0 is the part's main material). A later slot's material is kept in {@link #matId} under {@code role#slot}. */
    private final Map<String, Integer> slotSel = new HashMap<>();
    /** The {@code role#slot} keys of optional slots the sheet leaves empty (a barrel with no jacket). */
    private final Set<String> slotOff = new java.util.HashSet<>();

    /** The key a slot of {@code role} is drawn under, in the material maps and the swatch lists. */
    private static String slotKey(String role, String slot) {
        return role + "#" + slot;
    }

    /** The role a material key is of: a slot key's role, else the key itself. */
    private static String baseOf(String key) {
        int i = key.indexOf('#');
        return i < 0 ? key : key.substring(0, i);
    }

    /** The slots of the part drawn for {@code role}, none when it is of one material. */
    private List<String> slotsOf(String role) {
        PartBenchShaping.Option o = role == null ? null : shapeOf(role);
        GearPart part = o == null ? null : o.part();
        return part == null || part.materials().size() < 2 ? List.of() : List.copyOf(part.materials().keySet());
    }

    /** The key the swatches act on for the selected part: the part's own, or its chosen slot's. */
    private String matKey(String role) {
        List<String> slots = slotsOf(role);
        int i = Math.min(slotSel.getOrDefault(role, 0), slots.size() - 1);
        return i <= 0 ? role : slotKey(role, slots.get(i));
    }
    /** The scalar the drawing sets on a part, keyed {@code role:name} (an engine's bore, a gear's ratio); absent is the role's default. */
    private final Map<String, Float> axisVals = new HashMap<>();
    /** What the sample slot held when last read, so a sample sets its material once. */
    private ItemStack seen = ItemStack.EMPTY;
    /** The paper last seen, so only a blueprint newly put in is opened. */
    private ItemStack lastPaper = ItemStack.EMPTY;

    // --- worked out by refresh() -----------------------------------------------------------------
    private Optional<GearBuild> baked = Optional.empty();
    private Optional<ModularFigures> figures = Optional.empty();
    private List<Fig> shown = List.of();
    private List<ModularModifiers.Modifier> modifiers = List.of();
    private List<String> chipText = List.of();
    /** The numbers beside the bars that the type lists for the picked part (its measures), and every one the build has. */
    private List<BenchUses.Use> uses = List.of();
    private List<BenchUses.Use> allUses = List.of();
    /** The one list the figure panel scrolls and sorts by: the figures, then the numbers under them, then the words (see {@link BenchRows#text}). */
    private List<Row> listed = List.of();
    /** What a full bar is per use id (grown as the figures' are), the first drawing's value per id, and each pin's values (by pin). */
    private final Map<String, Float> useTops = new HashMap<>();
    private Map<String, Float> referenceUses = Map.of();
    private final Map<Pin, Map<String, Float>> pinUses = new java.util.IdentityHashMap<>();
    /** The ghost's value per use id, and what each ablated design gives (per part), filled when the pointer rests on a part or a use row. */
    private Map<String, Float> ghostUseVals = Map.of();
    private Map<String, Map<String, Float>> ablationUses;
    /** The measures the swatches of the picked part may be sorted by; null for any listed. */
    private Set<String> sortKeys;
    /** The part the lists above were cut for. */
    private String listedRole;
    private List<Fault> faults = List.of();
    private final Map<String, ItemStack> icons = new HashMap<>();
    private List<Node> nodes = List.of();
    /** The spine's rows: every drawn part, then every part that could still be fitted (a ghost row). */
    private List<Node> spineRows = List.of();
    private int hoverSpine = -1, spineScroll;
    private final Map<String, Integer> nodeOf = new HashMap<>();
    /** Pairs of node indices that touch in the pattern. */
    private List<Link> links = List.of();
    /** Per link: the joint figure of its worst pair (1 is its limit) and that pair. */
    private float[] linkValue = new float[0];
    private String[][] linkWorst = new String[0][];
    /** The part whose slots are fanned open round it (a gun's attachments live on the part they fit), or null. */
    /** What the drawn gun is called (revolver, assault rifle...), or empty. */
    private Component designation = Component.empty();
    private String fanFor;
    /** An attachment's role to the role it fits, from the type's board joins; empty for a type that lays its parts flat. */
    private Map<String, String> parentOf = Map.of();
    /** Roles that still have an attachment to offer: they wear a plus. */
    private Set<String> fannable = Set.of();
    /** Whether the pointer moved the canvas since the button went down: a click that did not closes the fan. */
    private boolean dragged;
    private float boundsX0, boundsY0, boundsX1, boundsY1;
    private boolean refit = true;
    /** The first drawing of this type or blueprint, which later swaps are compared with. */
    private Optional<ModularFigures> reference = Optional.empty();
    private Optional<GearBuild> referenceDesign = Optional.empty();
    private boolean fresh = true;
    /** Per figure, what a full bar is: set from the first drawing and grown when a figure outruns it. */
    private final float[] tops = new float[Fig.values().length];
    private final Map<String, List<Material.Located>> materialLists = new HashMap<>();
    private Map<ResourceLocation, Material> listedFor;
    /** Every material for a part, the ones that fit first, narrowed by the search; and which of them fit. */
    private final Map<String, List<Material.Located>> swatchLists = new HashMap<>();
    private final Map<String, Set<ResourceLocation>> fitSets = new HashMap<>();
    private String query = "";
    private net.minecraft.client.gui.components.EditBox searchBox;

    // --- view state ------------------------------------------------------------------------------
    private double camX, camY;
    private float zoom = 1;
    private boolean panning;
    /** The drawing closed up into the finished item (the Assemble control), how far it has closed (0 parts apart, 1 the item), and the item's turn. */
    private boolean assembled;
    private float asmEase, asmYaw = 90f, asmPitch = 10f, asmLast;
    private boolean spinning;
    /** When a part last shook (rejected), slid in (fitted) or folded (changed shape), by role, in {@link GuiStyle#time()} ticks. */
    private final Map<String, Float> shakeAt = new HashMap<>(), appearAt = new HashMap<>(), foldAt = new HashMap<>();
    /** The joints that were past their limit on the last measure, so a new one sounds once. */
    private final Set<String> overJoints = new HashSet<>();
    /** The callout drawing of the design (the item big in the middle, each part pointed out), or null when only the schematic can be shown; and the turn of a 3D one. */
    private ExplodedPlan plan;
    private boolean hadPlan;
    private float viewYaw = 90f, viewPitch = 10f;
    /** Where an arrow-key turn is heading; the view eases to it while {@link #turning}, and a drag or a new type cancels it. */
    private float goalYaw, goalPitch;
    private boolean turning;
    private long turnNanos;
    /** The type whose plan the view was last started for. */
    private String shownType = "";
    /** Half the picture's side in drawing units, and the screen box of the picture and the point of each part last drawn (for hits). */
    private static final float PIC = 56;
    private final Map<String, float[]> spotScreen = new HashMap<>();
    /** A fresh MODEL plan seats its callout boxes once it has been drawn and so has marks ({@code reseatDue} runs it after the frame). */
    private boolean reseat, reseatDue;
    private float[] picBox = new float[4];
    /** When the picked part last changed, for the ring that closes on it. */
    private float selectAt = -100f;
    private final Map<String, Float> barShown = new HashMap<>();
    /** The picked part's dimension lines against the picture, the one being dragged (null when none), and where on its handle it was taken. */
    private final DimLines dims = new DimLines();
    private DimLines.Line dragLine;
    /** The widget a press landed on, which gets the drag and the release that follow. */
    private AbstractWidget grabbed;
    private double grabX, grabY;
    private int figScroll, kindScroll;
    /** The swatch grid's scroll in pixels: where it is going and where it is now (it eases). */
    private final GuiStyle.Scroll swatchScroll = new GuiStyle.Scroll();
    private final Map<String, Long> flashes = new HashMap<>();
    private long stampAt;
    private final List<Pin> pins = new ArrayList<>();
    /** Where this board is kept between openings ({@link BlueprintDrafts}): this world's file, dishes apart from the rest. */
    private final java.nio.file.Path draftFile = BlueprintDrafts.here();
    private final String bucket;
    /** A saved sheet whose type is not offered yet (the treatises held arrive after the screen opens); null once it is back or drawn over. */
    private CompoundTag pendingSheet;

    // --- hover, set every frame in renderBg ------------------------------------------------------
    private int hoverLink = -1, hoverNode = -1, hoverSwatch = -1, hoverShape = -1, hoverKind = -1, hoverRow = -1, hoverChip = -1, hoverFault = -1;
    private boolean hoverCorner;
    /** The would-be drawing under a swatch, a shape or a carried material, as its parts and its figures. */
    private String ghostRole;
    private ResourceLocation ghostMat;
    private int ghostShape = -1;
    private Optional<ModularFigures> ghost = Optional.empty();
    private final Map<String, Optional<ModularFigures>> ghosts = new HashMap<>();
    /** The parts that changed from the first drawing, and what each does to a figure: filled on first hover of a bar. */
    private Map<String, ModularFigures> ablation;
    private String traceFor;
    /** The measure id (a figure's or a use's) the material swatches are sorted by (highest first), picked by clicking its row; null keeps the list's own order. */
    private String sortId;
    /** Whether the sort puts the lowest first (the second click on the same bar). */
    private boolean sortLeast;
    /** The would-be uses lines of a part in a material and shape, worked out once per edit. */
    private final Map<String, List<BenchUses.Use>> ghostUses = new HashMap<>();
    private final Map<String, Float> trace = new HashMap<>();
    private final Map<Fig, String> labels = new java.util.EnumMap<>(Fig.class);

    public BlueprintBoard(Host host, GuiSkin skin) {
        this.host = host;
        this.skin = skin;
        typeGrid = new TypeGrid(skin);
        cutTypes();
        arrange();
        selectType(0);
        bucket = host.foodOnly() ? "food" : "general";
        boolean fresh0 = BlueprintDrafts.get(draftFile, bucket).isEmpty();
        recall();
        refresh();
        if (fresh0 && !host.foodOnly())
            openPicker();
    }

    /** The drawable types the player may draw: those with no school, and those of a school whose treatise is held. */
    private void cutTypes() {
        schoolsSeen = host.schools();
        shapeLists.clear();
        types = host.foodOnly() ? ToolDesigns.drawable(GearData.known().dishes()) : ToolDesigns.drawable(GearData.known()).stream()
                .filter(id -> io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.draws(schoolsSeen, GearData.known().types().get(id))).toList();
        typeIcons.clear();
        for (ResourceLocation id : types)
            typeIcons.add(new ItemStack(BuiltInRegistries.ITEM.get(id)));
    }

    /** Re-cuts the type list when the treatises held have changed; the type being drawn stays if it is still allowed, else the first. */
    void syncSchools() {
        if (host.schools() == schoolsSeen)
            return;
        ResourceLocation current = types.isEmpty() ? null : types.get(type);
        cutTypes();
        int at = current == null ? -1 : types.indexOf(current);
        if (at >= 0) {
            type = at;
        } else
            selectType(0);
        if (pendingSheet != null && applySheet(pendingSheet)) {
            pendingSheet = null;
            refresh();
            build();
        }
    }

    /** Puts the board's top-left at (x, y) on the screen. */
    public void origin(int x, int y) {
        ox = x;
        oy = y;
        for (int i = 0; i < widgets.size(); i++)
            widgets.get(i).setPosition(ox + widgetAt.get(i)[0], oy + widgetAt.get(i)[1]);
    }

    /** The board's width and height now. */
    int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /**
     * Lays the board out for a {@code w} x {@code h} area (never below {@link #MIN_W} x {@link #MIN_H}) and rebuilds its controls.
     * Extra width widens the part panel and the figures panel together and the drawer shows more types; extra height goes to the canvas.
     * Controls are anchored to the board, so they follow {@link #origin} and every resize.
     */
    public void resize(int w, int h) {
        w = Math.max(MIN_W, w);
        h = Math.max(MIN_H, h);
        if (w == width && h == height)
            return;
        width = w;
        height = h;
        arrange();
        if (!nodes.isEmpty())
            fitCamera(); // the sheet was framed for a canvas that was not laid out yet
        build();
    }

    private void arrange() {
        Layout.Rect all = new Layout.Rect(0, 0, width, height);
        // the toolbar runs from the right edge: pin, the pinned drafts; the type button sits at the left
        Layout.Rect bar = all.top(BAR_H + 4).inset(MARGIN, 4, MARGIN, 0).top(BAR_H);
        Layout.Flow right = Layout.Flow.rowFromRight(bar, 0);
        pinBtn = right.next(26, BAR_H);
        pinsArea = new Layout.Rect(pinBtn.x() - MAX_PINS * 16, bar.y(), MAX_PINS * 16, BAR_H);
        right.next(MAX_PINS * 16, BAR_H);
        searchBtn = new Layout.Rect(MARGIN, bar.y(), 56, BAR_H);
        Layout.Rect body = all.inset(MARGIN, 24, MARGIN, 4);
        spine = body.left(SPINE_W);
        Layout.Rect rest = body.afterLeft(SPINE_W + GAP);
        // the figures strip runs under the drawing and the card; the card opens on the right only while a part is picked
        res = rest.bottom(STRIP_H);
        strip = res;
        Layout.Rect above = rest.beforeBottom(STRIP_H + GAP);
        call = panelsHidden ? new Layout.Rect(above.right(), above.y(), 0, above.h()) : above.right(CARD_W);
        canvas = panelsHidden ? above : above.beforeRight(CARD_W + GAP);
    }

    private GearType current() {
        return types.isEmpty() ? null : GearData.known().any(types.get(type));
    }

    private boolean edged() {
        GearType t = current();
        return t != null && t.edged();
    }

    // --- what is on the sheet ---------------------------------------------------------------------

    /** What is drawn and how many of each: every socket that is not optional, the optional ones the sheet has on, a ranged one at its chosen size. */
    private Map<String, Integer> counts() {
        GearType t = current();
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        if (t == null)
            return out;
        t.sockets().forEach((name, s) -> {
            if (s.wants().held() || s.optional() && !extras.contains(name))
                return;
            out.put(name, ranged(s) ? Math.max(s.min(), Math.min(s.max(), sizes.getOrDefault(name, Math.max(1, s.min())))) : Math.max(1, s.min()));
        });
        return out;
    }

    /** The old GUN family: a ranged type with no tank, piston or seat. */
    private static boolean isGun(GearType t) {
        return t.behaviour().equals("ranged") && !t.sockets().containsKey("tank") && !t.sockets().containsKey("piston") && !t.sockets().containsKey("seat");
    }

    private static boolean isElectricGun(GearType t) {
        return t.behaviour().equals("ranged") && t.sockets().containsKey("seat");
    }

    private static boolean ranged(GearType.Socket s) {
        return s.min() != s.max();
    }

    /** The roles drawn, in the type's order. */
    private List<String> rows() {
        GearType t = current();
        if (t == null)
            return List.of();
        if (rowsCache == null) {
            Map<String, Integer> counts = counts();
            rowsCache = t.sockets().keySet().stream().filter(counts::containsKey).toList();
        }
        return rowsCache;
    }

    /** {@link #rows} and {@link #choice(String)} worked out once: every node, hover and panel asks each frame. Dropped by {@link #dirty} on any edit. */
    private List<String> rowsCache;
    /** The options that could stand in for the selected part, worked out in {@link #build}. */
    private List<String> swapKeys = List.of();
    private final Map<String, Optional<Material.Located>> choiceCache = new HashMap<>();

    private void dirty() {
        rowsCache = null;
        choiceCache.clear();
    }

    /** The selected part: the one picked if it is still drawn; the only one when there is one; else none. */
    private String sel() {
        List<String> rows = rows();
        // With several parts and none picked, nothing is selected: the part panel and the stat sheet step aside.
        if (selected == null || !rows.contains(selected))
            selected = rows.size() == 1 ? rows.get(0) : null;
        return selected;
    }

    private Component roleName(String role) {
        return Component.translatable("modular.feedback.role." + role);
    }

    /** What a part is for: its own line in the lang file, if it has one. */
    private List<Component> roleTip(String role) {
        String name = role;
        List<Component> out = new ArrayList<>();
        out.add(roleName(role));
        if (I18n.exists("modular.feedback.role." + name + ".tip"))
            out.add(Component.translatable("modular.feedback.role." + name + ".tip"));
        out.addAll(RoleNeeds.lines(current().sockets().get(role), shapeOf(role)));
        return out;
    }

    // --- options: the form is never chosen, it follows from the parts added -----------------------------
    // An option is a key: an optional part's role letter, or "role:count" for an entry that is in some
    // forms of the type and not others (a gun's slide, bolt or cylinder; a handle of two). The sheet is
    // the options on; adding, removing or swapping one is allowed when some form has exactly that set.

    private static boolean pair(String key) {
        return key.indexOf(':') >= 0;
    }

    private static String roleOf(String key) {
        return pair(key) ? key.substring(0, key.indexOf(':')) : key;
    }

    private GearType derivedFor;
    private List<Map<String, Integer>> forms = List.of();
    private List<Set<String>> varied = List.of();
    private List<String> keys = List.of();

    /** The type's forms and what varies in each, worked out once per type: the sheet asks every frame, and a charge has seventy-two forms. */
    private void derive() {
        GearType t = current();
        if (t == derivedFor)
            return;
        derivedFor = t;
        // shortcut: a type has one form now (sockets are required, optional or ranged); the alternate-form swaps are gone, restore if a type needs them.
        forms = t == null ? List.of() : List.of(Map.of());
        varied = new ArrayList<>(List.of(new LinkedHashSet<String>()));
        keys = t == null ? List.of() : t.sockets().entrySet().stream().filter(e -> e.getValue().optional()).map(Map.Entry::getKey).toList();
    }

    private Set<String> varying(int i) {
        derive();
        return varied.get(i);
    }

    /** Every option the sheet has on. */
    private Set<String> now() {
        derive();
        Set<String> out = new LinkedHashSet<>(varying(Math.floorMod(form, forms.size())));
        out.addAll(extras);
        return out;
    }

    private int formFor(Set<String> target) {
        Set<String> want = new LinkedHashSet<>();
        target.stream().filter(BlueprintBoard::pair).forEach(want::add);
        derive();
        for (int i = 0; i < forms.size(); i++)
            if (varying(i).equals(want))
                return i;
        return -1;
    }

    private boolean feasible(Set<String> target) {
        return formFor(target) >= 0;
    }

    /** Turn the sheet to exactly {@code target}, if some form has it. */
    private void set(Set<String> target) {
        int f = formFor(target);
        if (f < 0)
            return;
        form = f;
        extras.clear();
        target.stream().filter(k -> !pair(k)).forEach(extras::add);
        dirty();
    }

    private List<String> allKeys() {
        derive();
        return keys.stream().filter(k -> roleHeld(roleOf(k))).toList();
    }

    /** Whether the volume {@code gate} names ({@code robotics:1}) is held; an empty gate is always met. */
    private boolean schoolHeld(String gate) {
        return io.github.soundgoodizerfan.feedback.modular.treatise.School.met(schoolsSeen, gate);
    }

    /** Whether the treatise volume a role asks for ({@link GearType.Socket#school}) is held; a role with none is always offered. */
    private boolean roleHeld(String role) {
        GearType t = current();
        GearType.Socket r = t == null ? null : t.sockets().get(role);
        return r == null || io.github.soundgoodizerfan.feedback.modular.treatise.School.met(schoolsSeen, r.school());
    }

    /** The parts that can be added now. */
    private List<String> offered() {
        if (current() == null)
            return List.of();
        Set<String> cur = now();
        return allKeys().stream().filter(k -> !cur.contains(k)).filter(k -> {
            Set<String> s = new LinkedHashSet<>(cur);
            s.add(k);
            return feasible(s);
        }).toList();
    }

    private boolean removable(String key) {
        Set<String> s = now();
        s.remove(key);
        return feasible(s);
    }

    /** The options that could stand in for {@code role} as it is now: each makes a sheet some form has (a gun's slide for a bolt). Empty for a part every build has. */
    private List<String> swaps(String role) {
        // shortcut: no alternate forms to swap between, so no swaps.
        if (true)
            return List.of();
        String key = role == null ? null : keyOf(role);
        if (key == null || !hasMaterials(role))
            return List.of();
        Set<String> base = now();
        base.remove(key);
        return allKeys().stream().filter(k -> !roleOf(k).equals(role) && !base.contains(k)).filter(k -> {
            Set<String> s = new LinkedHashSet<>(base);
            s.add(k);
            return feasible(s);
        }).toList();
    }

    private Component swapLabel(String key) {
        return Component.translatable("gui.feedback.blueprint_table.swap", roleName(roleOf(key)));
    }

    /** Takes {@code role} off and puts option {@code to} on in its place, the material carried over where the new part takes it. */
    private void swap(String role, String to) {
        GuiSkin.play(skin.click(), 1f);
        change(() -> {
            ResourceLocation mat = matId.get(role);
            Set<String> on = now();
            on.remove(keyOf(role));
            on.add(to);
            set(on);
            String next = roleOf(to);
            if (mat != null && materials(next).stream().anyMatch(l -> l.id().equals(mat)))
                matId.put(next, mat);
            selected = next;
            fanFor = null;
        });
    }

    /** The option a drawn role is, or null for a part every build of the type has. */
    private String keyOf(String role) {
        Set<String> cur = now();
        if (cur.contains(role))
            return role;
        String k = role + ":" + counts().getOrDefault(role, 1);
        return cur.contains(k) ? k : null;
    }

    private boolean drawn(String role) {
        return counts().containsKey(role);
    }


    private void selectType(int index) {
        type = types.isEmpty() ? 0 : Math.floorMod(index, types.size());
        fresh = true;
        refit = true;
        selected = null;
        form = 0;
        swatchScroll.snap(0);
        figScroll = 0;
        extras.clear();
        fanFor = null;
        sizes.clear();
        shape.clear();
        matId.clear();
        slotSel.clear();
        slotOff.clear();
        axisVals.clear();
        colour = GearBuild.DEFAULT_COLOUR;
        fine = false;
        clearLists();
        flashes.clear();
    }

    /** Open a blueprint: its type, form and extras, and each part's shape and material where it is a choice. */
    private void open(GearBuild design) {
        int index = types.indexOf(design.type());
        GearType t = index < 0 ? null : GearData.known().any(design.type());
        if (t == null)
            return;
        selectType(index);
        design.sockets().forEach((socket, fills) -> {
            if (t.sockets().get(socket) != null && t.sockets().get(socket).optional())
                extras.add(socket);
            if (!fills.isEmpty() && ranged(t.sockets().get(socket)))
                sizes.put(socket, fills.size() == 1 ? fills.get(0).count() : fills.size());
        });
        edge = design.edge();
        colour = design.colour();
        fine = design.fine();
        design.sockets().forEach((role, fills) -> {
            if (fills.isEmpty())
                return;
            GearBuild.Fill p = fills.get(0);
            List<PartBenchShaping.Option> options = shapes(role);
            for (int i = 0; i < options.size(); i++)
                if (options.get(i).variant().name().equals(p.variant()) && options.get(i).partId().equals(p.part()))
                    shape.put(role, i);
            if (shape.containsKey(role))
                options.get(shape.get(role)).part().materials().forEach((n, sl) -> {
                    if (sl.optional() && !p.materials().containsKey(n))
                        slotOff.add(slotKey(role, n));
                });
            matId.put(role, GearBake.main(p, GearData.known()));
            p.materials().forEach((n, id) -> matId.put(slotKey(role, n), id));
            p.axes().forEach((k, v) -> axisVals.put(role + ":" + k, v));
        });
        dirty();
    }

    /** Per role: its shapes, worked out once (the list walks every type, and every node asks several times a frame). */
    private final Map<String, List<PartBenchShaping.Option>> shapeLists = new HashMap<>();

    private List<PartBenchShaping.Option> shapes(String role) {
        GearType t = current();
        return t == null ? List.of() : shapeLists.computeIfAbsent(baseOf(role), r -> ToolDesigns.shapes(t.sockets().get(r), GearData.known()).stream()
                .filter(o -> schoolHeld(o.variant().school())).toList());
    }

    private int shapeIndex(String role) {
        int n = shapes(role).size();
        int forced = forcedShape(baseOf(role));
        return n == 0 ? 0 : forced >= 0 ? forced : Math.floorMod(shape.getOrDefault(baseOf(role), 0), n);
    }

    /**
     * The shape a part must take while an optional socket is off, from the type's {@code carry.without} ({@code socket: {role: variant}}): a belt with no
     * buckle is a knotted sash, as only that holds itself shut. -1 when none applies. The player's own pick comes back when the socket is on again.
     */
    private int forcedShape(String role) {
        GearType t = current();
        if (t == null || !t.carried().has("without"))
            return -1;
        Set<String> on = now();
        for (var e : t.carried().getAsJsonObject("without").entrySet()) {
            if (on.contains(e.getKey()) || !e.getValue().getAsJsonObject().has(role))
                continue;
            String variant = e.getValue().getAsJsonObject().get(role).getAsString();
            List<PartBenchShaping.Option> all = shapes(role);
            for (int i = 0; i < all.size(); i++)
                if (all.get(i).variant().name().equals(variant))
                    return i;
        }
        return -1;
    }

    private PartBenchShaping.Option shapeAt(String role, int index) {
        List<PartBenchShaping.Option> s = shapes(role);
        return s.isEmpty() ? null : s.get(Math.floorMod(index, s.size()));
    }

    /** The kinds of part a role's shapes are of (an axe head, a pickaxe head...), in shape order; one entry means no kind to choose. */
    private List<net.minecraft.resources.ResourceLocation> kinds(String role) {
        return kindLists.computeIfAbsent(role, r -> shapes(r).stream().map(o -> o.item()).distinct().toList());
    }

    private final Map<String, List<net.minecraft.resources.ResourceLocation>> kindLists = new HashMap<>();

    private boolean kindRow(String role) {
        return kinds(role).size() > 1;
    }

    /** The kind the drawn shape is of. */
    private int kindIndex(String role) {
        List<PartBenchShaping.Option> all = shapes(role);
        return all.isEmpty() ? 0 : Math.max(0, kinds(role).indexOf(all.get(shapeIndex(role)).item()));
    }

    /** The shapes (indices into {@link #shapes}) the variant rows show: those of the drawn kind, or all when there is no kind to choose. */
    private List<Integer> variants(String role) {
        List<PartBenchShaping.Option> all = shapes(role);
        List<Integer> out = new ArrayList<>();
        net.minecraft.resources.ResourceLocation kind = kindRow(role) ? kinds(role).get(kindIndex(role)) : null;
        for (int i = 0; i < all.size(); i++)
            if (kind == null || all.get(i).item().equals(kind))
                out.add(i);
        return out;
    }

    private int thumbsPerRow() {
        return Math.max(1, (call.w() - 8) / THUMB_PITCH);
    }

    private PartBenchShaping.Option shapeOf(String role) {
        int forced = forcedShape(baseOf(role));
        return shapeAt(role, forced >= 0 ? forced : shape.getOrDefault(role, 0));
    }

    /** The materials a role can be drawn in with shape {@code shapeIdx}, grouped by kind: worked out once per type and shape. */
    private List<Material.Located> materials(String role, int shapeIdx) {
        GearType t = current();
        if (t == null)
            return List.of();
        Map<ResourceLocation, Material> all = ClientMaterials.get();
        if (all != listedFor) {
            clearLists();
            listedFor = all;
        }
        return materialLists.computeIfAbsent(role + "|" + shapeIdx, k -> {
            String base = baseOf(role);
            PartBenchShaping.Option at = shapeAt(base, shapeIdx);
            // A slot after the first is drawn in what its own stock forms and traits take, not the part's role.
            GearPart atPart = at == null ? null : at.part();
            List<Material.Located> slotted = base.equals(role) || atPart == null ? null
                    : java.util.Optional.ofNullable(atPart.materials().get(role.substring(base.length() + 1))).map(sl -> ToolDesigns.slotMaterials(sl, all).stream()
                            // A battery's electrode is one that states a potential or cell figures; the rest would only fail to print.
                            .filter(l -> !t.behaviour().equals("cell") || ModularBake.isElectrode(l.material())).toList()).orElse(List.of());
            List<Material.Located> out = new ArrayList<>(slotted != null ? slotted : ToolDesigns.materials(t, role, at, all));
            out.sort(java.util.Comparator.<Material.Located>comparingInt(l -> l.material().kind().map(Enum::ordinal).orElse(99))
                    .thenComparing(l -> l.id().toString()));
            return List.copyOf(out);
        });
    }

    private void clearLists() {
        dirty();
        shapeLists.clear();
        kindLists.clear();
        materialLists.clear();
        swatchLists.clear();
        fitSets.clear();
    }

    private boolean matches(Material.Located l) {
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty() || materialLabel(l).getString().toLowerCase(java.util.Locale.ROOT).contains(q))
            return true;
        return l.material().kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT).contains(q)).orElse(false)
                || l.material().traits().stream().anyMatch(tr -> tr.getSerializedName().contains(q));
    }

    /** What the part panel lists: the materials that fit the part, narrowed by the search. */
    private List<Material.Located> swatches(String role) {
        List<Material.Located> fit = materials(role);
        String key = role + "|" + shapeIndex(role);
        return swatchLists.computeIfAbsent(key, k -> {
            Set<ResourceLocation> ids = new java.util.HashSet<>();
            fit.forEach(l -> ids.add(l.id()));
            fitSets.put(k, ids);
            List<Material.Located> out = new ArrayList<>(fit.stream().filter(this::matches).toList());
            if (sortId != null) {
                int shape = shapeIndex(role);
                String by = sortId;
                Fig fig = ModularMeasures.fig(by).orElse(null);
                // The number (a figure, or a line of the family) the whole design would show with each material in this part; a material with none goes last.
                Map<ResourceLocation, Float> would = new HashMap<>();
                for (Material.Located l : out)
                    would.put(l.id(), fig != null ? ghostOf(role, l.id(), shape).map(f -> f.get(fig)).orElse(null)
                            : ghostUsesOf(role, l.id(), shape).stream().filter(u -> by.equals(u.id())).map(BenchUses.Use::value)
                                    .filter(v -> !Float.isNaN(v)).findFirst().orElse(null));
                java.util.Comparator<Float> order = sortLeast ? java.util.Comparator.naturalOrder() : java.util.Comparator.reverseOrder();
                out.sort(java.util.Comparator.comparing((Material.Located l) -> would.get(l.id()), java.util.Comparator.nullsLast(order)));
            }
            return List.copyOf(out);
        });
    }

    /** Whether the part has one material to take, so there is nothing to pick. */
    private boolean onlyOne(String role) {
        return materials(role).size() <= 1;
    }

    /** Whether the part takes {@code l}. */
    private boolean usable(String role, Material.Located l) {
        swatches(role);
        Set<ResourceLocation> ids = fitSets.get(role + "|" + shapeIndex(role));
        return ids != null && ids.contains(l.id());
    }

    private List<Material.Located> materials(String role) {
        return materials(role, shapeIndex(role));
    }

    /**
     * The material drawn for {@code role} with shape {@code shapeIdx}, by the one shared order ({@link MaterialChoice}): the one chosen if it still fits
     * (a later slot with none of its own follows its part's), else the part's or type's named default, else the commonest ordinary material, and the
     * first of the list only when nothing else is there.
     */
    private Optional<Material.Located> choice(String role, int shapeIdx) {
        List<Material.Located> c = materials(role, shapeIdx);
        ResourceLocation chosen = matId.get(role);
        if (chosen == null && role.contains("#"))
            chosen = choice(baseOf(role)).map(Material.Located::id).orElse(null);
        String base = baseOf(role);
        PartBenchShaping.Option at = shapeAt(base, shapeIdx);
        GearType.Socket socket = current().sockets().get(base);
        GearPart part = at != null ? at.part() : socket == null ? null : ToolDesigns.stockPart(socket).orElse(null);
        return MaterialChoice.pick(GearData.known(), current(), role, part, c, chosen).map(MaterialChoice.Pick::material);
    }

    private Optional<Material.Located> choice(String role) {
        materials(role); // drops the caches if the materials were reloaded
        return choiceCache.computeIfAbsent(role, r -> choice(r, shapeIndex(r)));
    }

    /** The type picker's choices: grouped under a heading each (tools, weapons, wearables, technology, food), a heading's types in name order. */
    private List<SkinPopup.Entry<Integer>> typeEntries() {
        String[] heads = {"tools", "weapons", "wearables", "technology", "food"};
        return IntStream.range(0, types.size())
                .mapToObj(i -> new SkinPopup.Entry<>(i, typeName(i), List.<Component>of(),
                        Component.translatable("gui.feedback.blueprint_table.cat." + heads[categoryOf(types.get(i))]).getString()))
                .sorted(java.util.Comparator.<SkinPopup.Entry<Integer>>comparingInt(e -> java.util.Arrays.asList(heads).indexOf(
                        categoryKeyOf(e.group(), heads))).thenComparing(e -> e.label().getString())).toList();
    }

    /** Opens the type picker over the whole board. */
    void openPicker() {
        List<TypeGrid.Tile> tiles = typeEntries().stream()
                .map(e -> new TypeGrid.Tile(e.value(), typeIcons.get(e.value()), e.label(), e.group())).toList();
        typeGrid.open(tiles, type, i -> change(() -> selectType(i)));
    }

    private static String categoryKeyOf(String shown, String[] heads) {
        for (String h : heads)
            if (Component.translatable("gui.feedback.blueprint_table.cat." + h).getString().equals(shown))
                return h;
        return heads[0];
    }

    /** Which heading a type is listed under: 0 tools, 1 weapons, 2 wearables, 3 technology, 4 food. */
    private static int categoryOf(ResourceLocation id) {
        GearType t = GearData.known().any(id);
        if (t == null)
            return 0;
        return switch (t.behaviour()) {
            case "bow", "crossbow", "shield", "ranged" -> 1;
            case "armour", "glove", "respirator", "backpack", "bed", "accessory", "jewel", "ornament" -> 2;
            case "cell", "machine", "belt", "engine", "gearbox", "propeller", "pressure", "block", "tube", "element", "head", "vessel", "charge" -> 3;
            default -> 0;
        };
    }

    /** The part {@code role} gets from a material and a shape, as the bench would make it. */
    private GearBuild.Fill partOf(String role, Material.Located material, PartBenchShaping.Option shape, int count) {
        return ToolDesigns.part(role, current().sockets().get(role), material, shape, count);
    }

    /** The drawing's title: the type's name, or for the hafted plan what the drawn build is called (a pulaski, a steel hatchet). */
    private Component titleBlock(int type) {
        GearType t = current();
        if (t != null && t.behaviour().equals("swung") && baked != null && baked.isPresent())
            return ModularStacks.headedName(baked.get(), t, GearData.known(), typeName(type));
        return typeName(type);
    }

    private Component typeName(int i) {
        ResourceLocation id = types.get(Math.floorMod(i, types.size()));
        return Component.translatable("item." + id.getNamespace() + "." + id.getPath());
    }

    private static Component materialLabel(Material.Located l) {
        return Component.translatable("material." + l.id().getNamespace() + "." + l.id().getPath());
    }

    private String materialName(String role) {
        return choice(role).map(l -> materialLabel(l)).orElse(Component.translatable("gui.feedback.blueprint_table.nothing_fits")).getString();
    }

    /** What is drawn, as a design, with {@code ovRole} taken in the given material and shape instead; empty while a role has no material that fits it. */
    private Optional<GearBuild> design(String ovRole, ResourceLocation ovMat, int ovShape) {
        GearType t = current();
        if (t == null)
            return Optional.empty();
        Map<String, Integer> counts = counts();
        Map<String, List<GearBuild.Fill>> sockets = new java.util.LinkedHashMap<>();
        for (String role : t.sockets().keySet()) {
            if (!counts.containsKey(role))
                continue;
            boolean ov = role.equals(ovRole);
            int si = ov ? ovShape : shapeIndex(role);
            Optional<Material.Located> c;
            if (ov && ovMat != null)
                c = materials(role, si).stream().filter(l -> l.id().equals(ovMat)).findFirst();
            else
                c = choice(role, si);
            if (c.isEmpty())
                return Optional.empty();
            GearBuild.Fill made = partOf(role,c.get(), shapeAt(role, si), counts.get(role));
            Map<String, Float> axes = new HashMap<>();
            for (String name : GearBake.View.of(made, GearData.known()).axes().keySet())
                axes.put(name, axisValue(role, name, made));
            GearBuild.Fill full = axes.isEmpty() ? made : new GearBuild.Fill(made.part(), made.variant(), made.materials(), made.form(), made.count(), axes,
                    made.aimed(), made.work(), made.flaw(), made.attuned(), made.state(), made.dye(), made.held());
            // A drawing pins every slot's material: the ones after the first that differ from the part's own ride on the part.
            Map<String, ResourceLocation> slots = new HashMap<>(full.materials());
            GearPart part = shapeAt(role, si) == null ? null : shapeAt(role, si).part();
            List<String> picks = part == null ? List.of() : List.copyOf(part.materials().keySet());
            for (int i = 1; i < picks.size(); i++) {
                String name = picks.get(i);
                String sk = slotKey(role, name);
                if (slotOff.contains(sk)) {
                    slots.remove(name);
                    continue;
                }
                (sk.equals(ovRole) && ovMat != null ? materials(sk, si).stream().filter(l -> l.id().equals(ovMat)).findFirst() : choice(sk, si))
                        .ifPresent(l -> slots.put(name, l.id()));
            }
            sockets.put(role, List.of(full.withMaterials(slots)));
        }
        return Optional.of(new GearBuild(types.get(type), sockets, edged() ? edge : Edge.STANDARD, colour, fine));
    }

    /** The scalars of {@code role} the sheet shows now: those whose {@code when} the shape in use meets, in name order. */
    private List<Map.Entry<String, GearAxis>> axesOf(String role) {
        GearType t = current();
        if (t == null || role == null || t.sockets().get(role) == null)
            return List.of();
        PartBenchShaping.Option o = shapeOf(role);
        GearPart part = o == null ? null : o.part();
        if (part == null)
            return List.of();
        // A hafted face carries the axes of the head kind drawn (edge length, head size), not the plan role's own.
        Map<String, GearAxis> axes = GearBake.axes(part, java.util.Optional.ofNullable(o.variant()).filter(v -> !v.name().isEmpty()), null);
        return axes.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .filter(e -> e.getValue().when().isEmpty() || gateValue(role, o, e.getValue().when()) >= e.getValue().atLeast())
                .toList();
    }

    /** What an axis's {@code when} reads: the shape's param of that name, else the role's own axis of that name (a count that gates the rows after it). */
    private float gateValue(String role, PartBenchShaping.Option o, String name) {
        if (o != null && o.variant().params().containsKey(name))
            return o.variant().params().get(name);
        // The standard shape is the base variant: it has the base's params (a beam lens's splitter) though it is listed without a name.
        GearPart part = o == null ? null : o.part();
        if (part != null && part.params().containsKey(name))
            return part.params().get(name);
        GearAxis a = part == null ? null : part.axes().get(name);
        Optional<Material.Located> c = choice(role);
        return a == null || c.isEmpty() ? 0f : axisValue(role, name, partOf(role,c.get(), o, 1));
    }

    /** What the drawing has {@code name} of {@code role} at: the sheet's own setting, else the shape's nominal, else the role's default. */
    private float axisValue(String role, String name, GearBuild.Fill made) {
        Float set = axisVals.get(role + ":" + name);
        if (set != null)
            return set;
        return GearBake.View.of(made, GearData.known()).axis(name);
    }

    /**
     * Cut the figure bars and the numbers under them to what the type's measures say matters, the picked part's first, and the sort keys
     * to what that part moves. Worked out on an edit and when the picked part changes.
     */
    private void relist() {
        GearType t = current();
        String picked = sel();
        String role = picked == null ? null : baseOf(picked);
        listedRole = picked;
        GearBuild d = baked.orElse(null);
        shown = figures.map(f -> ModularMeasures.figs(t, role, d, f)).orElse(List.of());
        List<String> ids = ModularMeasures.show(t, role, d);
        if (ids.isEmpty())
            uses = allUses.stream().filter(u -> !u.id().startsWith(ModularMeasures.AXIS)).toList();
        else {
            List<BenchUses.Use> cut = new ArrayList<>();
            for (String id : ids)
                allUses.stream().filter(u -> u.id().equals(id)).forEach(cut::add);
            uses = cut;
        }
        if (shown.isEmpty() && uses.isEmpty()) {
            shown = figures.map(ModularBlueprintItem::present).orElse(List.of());
            uses = allUses.stream().filter(u -> !u.id().startsWith(ModularMeasures.AXIS)).toList();
        }
        sortKeys = ModularMeasures.sortKeys(t, role, d);
        // what the part moves is read from the bake: its figures lead the list, and only they (with the numbers a family gives) sort the swatches
        Set<Fig> reach = role == null ? Set.of() : FigureReach.touchedBy(types.get(type), role, GearData.known(), ClientMaterials.get());
        if (!reach.isEmpty()) {
            List<Fig> lead = new ArrayList<>(shown.stream().filter(reach::contains).toList());
            lead.addAll(shown.stream().filter(f -> !reach.contains(f)).toList());
            shown = lead;
            if (sortKeys != null) {
                Set<String> cut = new LinkedHashSet<>(sortKeys);
                cut.removeIf(id -> ModularMeasures.fig(id).filter(f -> !reach.contains(f)).isPresent());
                if (cut.stream().anyMatch(id -> ModularMeasures.fig(id).isPresent()) || !sortKeys.stream().anyMatch(id -> ModularMeasures.fig(id).isPresent()))
                    sortKeys = cut;
            }
        }
        List<Row> all = new ArrayList<>();
        for (Fig f : shown)
            all.add(new Row(ModularMeasures.id(f), f, null));
        for (BenchUses.Use u : uses)
            if (!BenchRows.text(u.id()))
                all.add(new Row(u.id(), null, u));
        for (BenchUses.Use u : uses)
            if (BenchRows.text(u.id()))
                all.add(new Row(u.id(), null, u));
        listed = List.copyOf(all);
        if (sortId != null && (listed.stream().noneMatch(r -> sortId.equals(r.id())) || !sorts(sortId)))
            sortId = null;
        swatchLists.clear();
        figScroll = 0;
    }

    /** Whether the picked part's swatches may be sorted by {@code id}. */
    private boolean sorts(String id) {
        return sortKeys == null || sortKeys.contains(id);
    }

    // --- worked out on an edit, never per frame -----------------------------------------------------

    /** Lay the drawing out, bake it, and work out everything the frame draws from it. */
    private void refresh() {
        GearType t = current();
        ghosts.clear();
        ghostUses.clear();
        swatchLists.clear(); // a sorted list follows the other parts' figures
        ghostRole = null;
        ghost = Optional.empty();
        ghostUseVals = Map.of();
        ablation = null;
        ablationUses = null;
        pinUses.clear();
        traceFor = null;
        trace.clear();
        icons.clear();
        movesCache.clear();
        variantIcons.clear();
        materialIcons.clear();
        dirty();
        shapeLists.clear(); // roles differ per type
        layout();
        Optional<GearBuild> design = design(null, null, 0);
        baked = design;
        dims.reset();
        plan = design.isPresent() && t != null ? ExplodedPlan.of(t, design.get()) : null;
        if (plan != null) {
            assembled = false;
            reseat = plan.kind == ExplodedPlan.Kind.MODEL;
            callouts();
        }
        if ((plan != null) != hadPlan) {
            hadPlan = plan != null;
            refit = true; // the picture and its boxes frame differently from the schematic
        }
        designation = design.flatMap(d -> t != null && isGun(t)
                        ? GunSpec.of(d, t, ClientMaterials.get()).flatMap(spec -> GunDesignation.of(t, spec,
                                ModularTraits.allOf(d, t).stream().map(ModularTraits.Active::id).collect(java.util.stream.Collectors.toSet())))
                                .<Component>map(n -> Component.translatable("gun.feedback.designation." + n))
                        // Any other type with named builds (armour, blades, shields, bows, the electric gun): the first rule that holds.
                        : t != null && BuildNames.names(t)
                        ? BuildNames.designation(d, t).<Component>map(n -> Component.translatable("armour.feedback.designation." + n.name()))
                        : Optional.<Component>empty())
                .orElse(Component.empty());
        measureLinks();
        soundJoints();
        figures = design.flatMap(d -> ToolDesigns.predict(d, GearData.known(), ClientMaterials.get()));
        allUses = design.map(d -> BenchUses.of(d, t)).orElse(List.of());
        modifiers = design.isPresent() && figures.isPresent() ? ModularModifiers.of(design.get(), t, figures.get()) : List.of();
        chipText = modifiers.stream().map(m -> m.name().getString()).toList();
        relist();
        if (design.isPresent())
            for (var socket : design.get().sockets().entrySet()) {
                GearBuild.Fill p = socket.getValue().get(0);
                List<ItemStack> made = ToolDesigns.items(p, t.sockets().get(socket.getKey()), ClientMaterials.get(), cost(p));
                if (!made.isEmpty())
                    icons.put(socket.getKey(), made.get(0));
            }
        if (fresh && figures.isPresent()) {
            reference = figures;
            referenceDesign = design;
            fresh = false;
            for (Fig f : Fig.values())
                tops[f.ordinal()] = Math.max(figures.get().get(f), 0f) * 2.5f;
            useTops.clear();
            referenceUses = useValues(allUses);
            for (BenchUses.Use u : allUses)
                useTops.put(u.id(), Math.max(u.value(), 0f) * 2.5f);
        }
        for (BenchUses.Use u : allUses)
            if (!Float.isNaN(u.value()))
                useTops.merge(u.id(), Math.max(u.value(), 0f) * (referenceUses.containsKey(u.id()) ? 1.25f : 2.5f), Math::max);
        if (figures.isPresent())
            for (Fig f : Fig.values())
                tops[f.ordinal()] = Math.max(tops[f.ordinal()], figures.get().get(f) * 1.25f);
        faults = faultsOf(design);
        if (refit) {
            fitCamera();
            refit = false;
        }
    }

    private List<Fault> faultsOf(Optional<GearBuild> design) {
        GearType t = current();
        List<Fault> out = new ArrayList<>();
        if (t == null)
            return out;
        if (design.isEmpty()) {
            for (String role : rows())
                if (choice(role).isEmpty())
                    out.add(new Fault(List.of(role), Component.translatable("gui.feedback.blueprint_table.nothing_fits")));
            return out;
        }
        if (figures.isPresent())
            return out;
        List<String> lacking = t.sockets().entrySet().stream().filter(e -> !e.getValue().optional() && !e.getValue().wants().held()
                && design.get().fill(e.getKey()) == null).map(Map.Entry::getKey).toList();
        if (!lacking.isEmpty()) {
            out.add(new Fault(lacking, Component.translatable("gui.feedback.blueprint_table.missing_required")));
            return out;
        }
        if (ModularBake.needsHaft(design.get(), t)) {
            out.add(new Fault(List.of("S"), Component.translatable("gui.feedback.blueprint_table.needs_haft")));
            return out;
        }
        if (isElectricGun(t)) {
            // A big seat on a handgun frame, or a hold or pump charge on a seat that fires more than one shot a pull.
            String why = io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec.fault(design.get(), t);
            if (why != null) {
                List<String> parts = new ArrayList<>(List.of("seat"));
                parts.add(why.equals("pulse_seat_frame") ? "receiver" : "fire_control");
                if (why.equals("pulse_charge_seat"))
                    parts.add("pump");
                parts.removeIf(r -> design.get().fill(r) == null);
                out.add(new Fault(parts, Component.translatable("message.feedback.blueprint_table.fault." + why)));
                return out;
            }
        }
        if (t.behaviour().equals("ranged") && t.sockets().containsKey("tank")) {
            // The parts are all there but the tank's metal states no yield strength, so its walls hold no pressure.
            out.add(new Fault(List.of("tank"), Component.translatable("message.feedback.blueprint_table.fault.caster_tank")));
            return out;
        }
        if (isGun(t)) {
            List<GunSpec.Fault> found = GunSpec.faults(design.get(), t, ClientMaterials.get());
            for (GunSpec.Fault f : found)
                out.add(new Fault(f.roles(), Component.translatable("message.feedback.blueprint_table.fault." + f.reason())));
            if (!found.isEmpty())
                return out;
            // The physics accepts the parts but the print still fails: say whether the table would not read them back or the bake has no figures.
            if (GunSpec.of(design.get(), t, ClientMaterials.get()).isPresent()) {
                boolean read = ToolDesigns.make(design.get(), GearData.known(), ClientMaterials.get()).isPresent();
                out.add(new Fault(List.of(), Component.translatable(read ? "message.feedback.blueprint_table.cannot_print_gun_bake"
                        : "message.feedback.blueprint_table.cannot_print_gun_read")));
                return out;
            }
        }
        out.add(new Fault(List.of(), Component.translatable(isGun(t)
                ? "message.feedback.blueprint_table.cannot_print_gun" : "message.feedback.blueprint_table.cannot_print")));
        return out;
    }

    /**
     * Place the parts. The type's pattern is a small picture of the item, so a letter sits at the centre of its cells; the
     * type's {@code board} layout places the parts no pattern lays, and what neither places (a drawn part, the slots for
     * parts that could be added) goes to a tray: under a wide picture, beside a tall one. A big design folds each of the
     * type's groups into one cluster node that a click opens.
     */
    private void layout() {
        GearType t = current();
        nodeOf.clear();
        if (t == null) {
            nodes = List.of();
            links = List.of();
            return;
        }
        // shortcut: the type's pattern picture is gone, so the root sits at the origin and every other socket hangs off the socket it is on.
        int cols = 1, prow = 1;
        Map<String, float[]> at = new LinkedHashMap<>();
        // A type whose board says what each part fits on hangs those parts off their parent instead of laying them flat.
        Map<String, List<String>> kidsOf = new LinkedHashMap<>();
        Map<String, String> parents = new HashMap<>();
        t.sockets().forEach((name, s) -> {
            if (s.on().isEmpty())
                at.put(name, new float[]{0, 0, 1});
            else {
                parents.put(name, s.on());
                kidsOf.computeIfAbsent(s.on(), k -> new ArrayList<>()).add(name);
            }
        });
        parentOf = parents;
        boolean attach = !parents.isEmpty();
        List<String> rows = rows();
        Set<String> cur = now();
        fannable = attach ? allKeys().stream().filter(k -> !cur.contains(k)).map(k -> parents.get(roleOf(k))).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet()) : Set.of();
        if (fanFor != null && !rows.contains(fanFor))
            fanFor = null;
        List<String> fanKeys = attach ? childKeys(fanFor) : List.of();
        if (attach) {
            Map<String, float[]> memo = new HashMap<>();
            Map<String, Integer> sides = new HashMap<>();
            List<String> want = new ArrayList<>(rows);
            fanKeys.forEach(k -> want.add(roleOf(k)));
            for (String role : want)
                if (parents.containsKey(role)) {
                    float[] px = attachedPos(role, at, kidsOf, memo, sides);
                    if (px != null)
                        at.put(role, new float[]{px[0] / PITCH, px[1] / PITCH, 1});
                }
        }
        List<Node> out = new ArrayList<>();
        List<String> tray = new ArrayList<>();
        for (String role : rows) {
            float[] a = at.get(role);
            if (a == null) {
                tray.add(role);
                continue;
            }
            nodeOf.put(role, out.size());
            out.add(new Node(role, role, false, a[0] / a[2] * PITCH, a[1] / a[2] * PITCH, ItemStack.EMPTY));
        }
        boolean wide = cols >= prow;
        int trayCols = wide ? Math.max(4, cols) : Math.max(3, prow);
        int placed = 0;
        for (int pass = 0; pass < 2; pass++) {
            List<String> keys = pass == 0 ? tray : attach
                    ? java.util.stream.Stream.concat(offered().stream().filter(k -> !parents.containsKey(roleOf(k))), fanKeys.stream()).toList()
                    : offered();
            for (String k : keys) {
                String role = roleOf(k);
                float[] a = pass == 1 ? at.get(role) : null;
                float x, y;
                if (a != null) { // a slot sits where the part would
                    x = a[0] / a[2] * PITCH;
                    y = a[1] / a[2] * PITCH;
                } else {
                    if (wide) {
                        x = placed % trayCols * PITCH;
                        y = (prow - 1) * PITCH + 30 + placed / trayCols * PITCH;
                    } else {
                        x = (cols - 1) * PITCH + 30 + placed / trayCols * PITCH;
                        y = placed % trayCols * PITCH;
                    }
                    placed++;
                }
                List<PartBenchShaping.Option> offers = pass == 1 ? shapes(role) : List.of();
                ItemStack icon = offers.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(offers.get(0).item()));
                if (pass == 0)
                    nodeOf.put(role, out.size());
                boolean faint = pass == 1 && attach && parents.containsKey(role) && (!feasibleWith(k));
                out.add(new Node(k, role, pass == 1, x, y, icon, faint));
            }
        }
        nodes = List.copyOf(out);
        List<Link> ls = new ArrayList<>();
        parents.forEach((child, parent) -> link(ls, child, parent));
        links = List.copyOf(ls);
        nodes = tidy(nodes, links, parents);
        boundsX0 = boundsY0 = Float.MAX_VALUE;
        boundsX1 = boundsY1 = -Float.MAX_VALUE;
        for (Node n : nodes) {
            boundsX0 = Math.min(boundsX0, n.x - NODE / 2);
            boundsY0 = Math.min(boundsY0, n.y - NODE / 2);
            boundsX1 = Math.max(boundsX1, n.x + NODE / 2);
            boundsY1 = Math.max(boundsY1, n.y + NODE / 2 + 10);
        }
        if (nodes.isEmpty())
            boundsX0 = boundsY0 = boundsX1 = boundsY1 = 0;
        // the spine lists every fitted part and every part still to be fitted, whether or not the drawing has it fanned open
        List<Node> rowsOut = new ArrayList<>();
        for (Node n : nodes)
            if (!n.ghost)
                rowsOut.add(n);
        for (String k : allKeys())
            if (!cur.contains(k)) {
                String role = roleOf(k);
                List<PartBenchShaping.Option> offers = shapes(role);
                ItemStack icon = offers.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(offers.get(0).item()));
                rowsOut.add(new Node(k, role, true, 0, 0, icon, attach && parents.containsKey(role) && !feasibleWith(k)));
            }
        spineRows = List.copyOf(rowsOut);
    }

    /**
     * Re-seat every node on the tree grid ({@link BoardTree}) so none can overlap: the links are the tree's edges, and an empty slot
     * hangs off the part it fits (the board's parent) or else the nearest drawn part. The seed places only decide left from right.
     */
    private static List<Node> tidy(List<Node> in, List<Link> links, Map<String, String> parents) {
        int n = in.size();
        if (n == 0)
            return in;
        float[] sx = new float[n], sy = new float[n];
        int[] hint = new int[n];
        List<int[]> edges = new ArrayList<>();
        for (Link l : links)
            edges.add(new int[]{l.a, l.b});
        for (int i = 0; i < n; i++) {
            Node a = in.get(i);
            sx[i] = a.x;
            sy[i] = a.y;
            hint[i] = -1;
        }
        for (int i = 0; i < n; i++) {
            Node a = in.get(i);
            if (!a.ghost)
                continue;
            String parent = parents.get(a.role);
            float best = Float.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                Node b = in.get(j);
                if (b.ghost)
                    continue;
                if (b.role.equals(parent)) {
                    hint[i] = j;
                    break;
                }
                float d = (a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y);
                if (d < best) {
                    best = d;
                    hint[i] = j;
                }
            }
        }
        float[][] at = BoardTree.place(n, edges, hint, sx, sy);
        List<Node> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Node a = in.get(i);
            out.add(new Node(a.key, a.role, a.ghost, at[i][0], at[i][1], a.icon, a.faint));
        }
        return List.copyOf(out);
    }

    /** Where an attachment sits, in canvas units: on a ring round its parent, on one side of the row, its slot fixed by its place among its siblings. */
    private float[] attachedPos(String role, Map<String, float[]> at, Map<String, List<String>> kidsOf, Map<String, float[]> memo, Map<String, Integer> sides) {
        float[] done = memo.get(role);
        if (done != null)
            return done;
        String parent = parentOf.get(role);
        float[] out;
        if (parent == null) {
            float[] a = at.get(role);
            out = a == null ? null : new float[]{a[0] / a[2] * PITCH, a[1] / a[2] * PITCH};
        } else {
            float[] pp = attachedPos(parent, at, kidsOf, memo, sides);
            if (pp == null)
                return null;
            int k = kidsOf.get(parent).indexOf(role);
            boolean top = !parentOf.containsKey(parent);
            int side = top ? (k % 2 == 0 ? -1 : 1) : sides.getOrDefault(parent, -1);
            sides.put(role, side);
            float[] off = slot(top ? k / 2 : k, side);
            out = new float[]{pp[0] + off[0], pp[1] + off[1]};
        }
        if (out != null)
            memo.put(role, out);
        return out;
    }

    /** Slot {@code j} on one side ({@code -1} up, {@code 1} down) of a part: straight out first, then wider rings of 3, 5, 7 round it. */
    private static float[] slot(int j, int side) {
        int[] caps = {1, 3, 5, 7, 9};
        int left = j;
        for (int ring = 0; ring < caps.length; ring++) {
            if (left < caps[ring]) {
                float radius = 44 + 32 * ring, a = (left - (caps[ring] - 1) / 2f) * (30f / radius);
                return new float[]{Mth.sin(a) * radius, side * Mth.cos(a) * radius};
            }
            left -= caps[ring];
        }
        return new float[]{0, side * 220f};
    }

    /** The keys of the attachments that fit {@code parentRole} and are not fitted yet, the ones that cannot go on now included. */
    private List<String> childKeys(String parentRole) {
        if (parentRole == null)
            return List.of();
        Set<String> cur = now();
        return allKeys().stream().filter(k -> !cur.contains(k)).filter(k -> parentRole.equals(parentOf.get(roleOf(k)))).toList();
    }

    /** Whether the sheet would still be one some form has with {@code key} added. */
    private boolean feasibleWith(String key) {
        Set<String> s = new LinkedHashSet<>(now());
        s.add(key);
        return feasible(s);
    }

    /** Whether a part belongs to the open fan: the part itself, what is fitted to it, and the slots round it. */
    private boolean inFan(Node n) {
        return fanFor == null || n.role.equals(fanFor) || fanFor.equals(parentOf.get(n.role));
    }

    /** Joins two drawn parts' nodes (nothing for a part not drawn, or two parts folded into one node); a pair already joined adds its pair of parts. */
    private void link(List<Link> out, String a, String b) {
        Integer ia = nodeOf.get(a), ib = nodeOf.get(b);
        if (a.equals(b) || ia == null || ib == null || ia.equals(ib))
            return;
        for (Link l : out)
            if (l.a == ia && l.b == ib || l.a == ib && l.b == ia) {
                if (l.pairs.stream().noneMatch(p -> p[0].equals(a) && p[1].equals(b) || p[0].equals(b) && p[1].equals(a)))
                    l.pairs.add(new String[]{a, b});
                return;
            }
        List<String[]> pairs = new ArrayList<>();
        pairs.add(new String[]{a, b});
        out.add(new Link(ia, ib, pairs));
    }

    /**
     * Seats the parts round the picture: each drawn part's box on the side its mark lies on, in the order of the marks down the picture,
     * so no leader crosses another; a side of more than five parts takes a second column. Empty slots stay where the schematic put them
     * (the spine offers them).
     */
    private void callouts() {
        List<Node> drawn = new ArrayList<>();
        for (Node n : nodes)
            if (!n.ghost)
                drawn.add(n);
        List<float[]> at = new ArrayList<>();
        for (Node n : drawn) {
            float[] p = plan.project(n.role, viewYaw, viewPitch);
            at.add(p == null ? new float[]{0, 0, 1} : new float[]{p[0], p[1], 0});
        }
        Map<String, float[]> seat = new HashMap<>();
        float edge = PIC + NODE / 2 + 16, col = NODE + 12;
        for (int side = 0; side < 2; side++) {
            final int sd = side;
            List<Integer> mine = new ArrayList<>();
            for (int i = 0; i < drawn.size(); i++) {
                float[] p = at.get(i);
                boolean left = p[2] == 1 ? i % 2 == 0 : p[0] < 0;
                if (left == (sd == 0))
                    mine.add(i);
            }
            mine.sort(java.util.Comparator.comparingDouble(i -> at.get(i)[1]));
            int perCol = 5, cols = Math.max(1, (mine.size() + perCol - 1) / perCol);
            for (int c = 0; c < cols; c++) {
                List<Integer> part = mine.subList(c * perCol, Math.min(mine.size(), (c + 1) * perCol));
                float pitch = NODE + 14, last = -Float.MAX_VALUE;
                float[] ys = new float[part.size()];
                for (int k = 0; k < ys.length; k++) {
                    ys[k] = Math.max(at.get(part.get(k))[1] * PIC, last + pitch);
                    last = ys[k];
                }
                float want = 0, got = 0;
                for (int k = 0; k < ys.length; k++) {
                    want += at.get(part.get(k))[1] * PIC;
                    got += ys[k];
                }
                float shift = ys.length == 0 ? 0 : (want - got) / ys.length;
                for (int k = 0; k < ys.length; k++)
                    seat.put(drawn.get(part.get(k)).role, new float[]{(sd == 0 ? -1 : 1) * (edge + c * col), ys[k] + shift});
            }
        }
        List<Node> out = new ArrayList<>();
        for (Node n : nodes) {
            float[] s = seat.get(n.role);
            out.add(n.ghost || s == null ? n : new Node(n.key, n.role, false, s[0], s[1], n.icon, n.faint));
        }
        nodes = List.copyOf(out);
        boundsX0 = boundsY0 = Float.MAX_VALUE;
        boundsX1 = boundsY1 = -Float.MAX_VALUE;
        for (Node n : nodes)
            if (!n.ghost) {
                boundsX0 = Math.min(boundsX0, n.x - NODE / 2);
                boundsY0 = Math.min(boundsY0, n.y - NODE / 2);
                boundsX1 = Math.max(boundsX1, n.x + NODE / 2);
                boundsY1 = Math.max(boundsY1, n.y + NODE / 2 + 10);
            }
        boundsX0 = Math.min(boundsX0, -PIC);
        boundsX1 = Math.max(boundsX1, PIC);
        boundsY0 = Math.min(boundsY0, -PIC);
        boundsY1 = Math.max(boundsY1, PIC);
    }

    /** One low tone, higher the further over, when an edit pushes a joint past its limit; a joint already over stays quiet. */
    private void soundJoints() {
        Set<String> over = new HashSet<>();
        float worst = 0;
        boolean fresh = false;
        for (int i = 0; i < links.size() && i < linkValue.length; i++)
            if (linkValue[i] > 1f && linkWorst[i] != null) {
                String id = linkWorst[i][0] + ">" + linkWorst[i][1];
                over.add(id);
                if (!overJoints.contains(id)) {
                    fresh = true;
                    worst = Math.max(worst, linkValue[i] - 1f);
                }
            }
        overJoints.clear();
        overJoints.addAll(over);
        if (fresh && !this.fresh)
            skin.cue(GuiSkin.Cue.REJECT, null, 1f + Math.min(0.5f, worst));
    }

    /** The joint figure of every link, each from the two parts it joins ({@link ModularBake#joints}); a link of several pairs reads its worst. */
    private void measureLinks() {
        linkValue = new float[links.size()];
        linkWorst = new String[links.size()][];
        GearType t = current();
        if (t == null || baked.isEmpty())
            return;
        List<String[]> flat = new ArrayList<>();
        for (Link l : links)
            flat.addAll(l.pairs);
        float[] v = ModularBake.joints(baked.get(), t, ClientMaterials.get(), flat);
        int k = 0;
        for (int i = 0; i < links.size(); i++) {
            linkValue[i] = -1;
            for (String[] pair : links.get(i).pairs) {
                if (v[k] > linkValue[i]) {
                    linkValue[i] = v[k];
                    linkWorst[i] = pair;
                }
                k++;
            }
        }
    }

    /** Frame the drawn parts (not the empty slots) in the canvas. */
    private void fitCamera() {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (Node n : nodes) {
            if (n.ghost)
                continue;
            x0 = Math.min(x0, n.x - NODE / 2);
            y0 = Math.min(y0, n.y - NODE / 2);
            x1 = Math.max(x1, n.x + NODE / 2);
            y1 = Math.max(y1, n.y + NODE / 2 + 10);
        }
        if (plan != null && x0 <= x1) {
            x0 = Math.min(x0, -PIC);
            x1 = Math.max(x1, PIC);
            y0 = Math.min(y0, -PIC);
            y1 = Math.max(y1, PIC);
        }
        if (x0 > x1) {
            camX = camY = 0;
            zoom = 1;
            return;
        }
        zoom = Mth.clamp(Math.min((canvas.w() - 24) / (x1 - x0), (canvas.h() - 34) / (y1 - y0)), MIN_ZOOM, 2.6f);
        camX = (x0 + x1) / 2;
        camY = (y0 + y1) / 2 + 6 / zoom;
    }

    private void clampCamera() {
        camX = Mth.clamp(camX, boundsX0 - 40, boundsX1 + 40);
        camY = Mth.clamp(camY, boundsY0 - 40, boundsY1 + 40);
    }

    // --- view maths -------------------------------------------------------------------------------

    /** How far apart the parts sit: 1 exploded, drawing in as the item is assembled. */
    private float spread() {
        return 1f - 0.75f * asmEase;
    }

    private float centreX() {
        return ox + canvas.x() + canvas.w() / 2f;
    }

    private float centreY() {
        return oy + canvas.y() + canvas.h() / 2f;
    }

    private int screenX(float wx) {
        return Math.round(centreX() + (float) (wx - camX) * zoom * spread());
    }

    private int screenY(float wy) {
        return Math.round(centreY() + (float) (wy - camY) * zoom * spread());
    }

    private boolean overCanvas(double mx, double my) {
        return mx >= ox + canvas.x() && mx < ox + canvas.x() + canvas.w() && my >= oy + canvas.y() && my < oy + canvas.y() + canvas.h();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int nodeAt(double mx, double my) {
        if (!overCanvas(mx, my) || asmEase > 0.5f)
            return -1;
        float half = NODE * zoom / 2 + 1;
        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node n = nodes.get(i);
            if (plan != null && n.ghost)
                continue; // the spine offers the empty slots when the picture has the room
            if (Math.abs(mx - screenX(n.x)) <= half && Math.abs(my - screenY(n.y)) <= half)
                return i;
        }
        return -1;
    }

    // --- links ---------------------------------------------------------------------------------------

    /** The link the pointer is on, or -1. */
    private int linkAt(double mx, double my) {
        int best = -1;
        double bestD = 4;
        if (plan != null) {
            for (int i = 0; i < pinScreen.length; i++)
                if (pinScreen[i] != null && Math.hypot(mx - pinScreen[i][0], my - pinScreen[i][1]) < 6)
                    return i;
            return -1;
        }
        for (int i = 0; i < links.size(); i++) {
            Node a = nodes.get(links.get(i).a), b = nodes.get(links.get(i).b);
            double ax = screenX(a.x), ay = screenY(a.y), dx = screenX(b.x) - ax, dy = screenY(b.y) - ay, len2 = dx * dx + dy * dy;
            if (len2 == 0)
                continue;
            double u = Mth.clamp(((mx - ax) * dx + (my - ay) * dy) / len2, 0, 1);
            double d = Math.hypot(mx - (ax + u * dx), my - (ay + u * dy));
            if (d < bestD && u > 0.15 && u < 0.85) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    // --- widgets ----------------------------------------------------------------------------------

    /** The part panel has two pages: 0 the part's shape and sizes, 1 its material (search and swatches). */
    private int page;

    private boolean hasMaterials(String role) {
        return slotsOf(role).size() > 1 || !onlyOne(matKey(role));
    }

    private boolean matPage(String role) {
        return page == 1 && role != null && hasMaterials(role);
    }

    /** A scalar's row: its name and figure, in its unit. */
    private String axisLabel(String role, String name, GearAxis dim) {
        Optional<Material.Located> c = choice(role);
        float v = c.isEmpty() ? dim.def() : axisValue(role, name, partOf(role,c.get(), shapeOf(role), 1));
        String unit = dim.unit().isEmpty() ? "" : " " + (I18n.exists("modular.feedback.unit." + dim.unit())
                ? I18n.get("modular.feedback.unit." + dim.unit()) : dim.unit());
        String figure = (dim.grain() < 1f ? String.format(java.util.Locale.ROOT, "%.2f", v) : String.valueOf(Math.round(v))) + unit;
        // A banded axis leads with the band's word, the figure in brackets: the word is what the player reads the part by.
        GearAxis.Band band = dim.band(v);
        String word = band == null || !I18n.exists("modular.feedback.band." + band.name()) ? "" : I18n.get("modular.feedback.band." + band.name());
        return I18n.get("modular.feedback.axis." + name) + ": " + (word.isEmpty() ? figure : word + " (" + figure + ")");
    }

    private static final int SEARCH_H = 14, TABS_W = 96, STEP_PITCH = 15, SLIDER_PITCH = 13;
    /** The height the open row's controls take: a count row, the edge, then for each of the part's scalars a stepper and a slider under it. */
    private int stepperHeight(String role) {
        GearType t = current();
        return STEP_PITCH * ((ranged(t.sockets().get(role)) ? 1 : 0) + (edged() && role.equals(t.wearing()) ? 1 : 0))
                + (STEP_PITCH + SLIDER_PITCH) * axesOf(role).size();
    }

    private int swatchTop(String role) {
        return oy + call.y() + 15 + (slotsOf(role).size() > 1 ? 15 : 0) + SEARCH_H;
    }

    /** Height of a head-kind tab standing on the variant box. */
    private static final int TAB_H = 20;
    /** A variant row: the render box and its pitch; the drawn variant's row grows by its description and the part's steppers. */
    private static final int ROW_BOX = 24, ROW_PITCH = 26;

    private record RowBox(int idx, int y, int h) { }

    /** The list's scroll in pixels: where it is going, where it is now, and how far it can go. Both ease, so a scroll glides. */
    private final GuiStyle.Scroll rowScroll = new GuiStyle.Scroll();
    /** Each row's height as drawn, easing toward {@link #rowHeight}, so a row opens and shuts by growing. */
    private final Map<Integer, Float> rowNow = new HashMap<>();
    private String rowKey = "";
    private final List<AbstractWidget> rowSteppers = new ArrayList<>();
    /** Each row control's offset down from the top of the open row's controls (they have different heights). */
    private final List<Integer> rowDy = new ArrayList<>();
    private boolean followShape = true;
    private List<RowBox> rowBoxes = List.of();
    private final Map<String, String> movesCache = new HashMap<>();
    private final Map<String, ItemStack> variantIcons = new HashMap<>();

    private int rowW() {
        return call.w() - 8 - 5;
    }

    /** The shape page's variant rows: those of the drawn kind, or one row (-1) for a part with no shapes to choose. */
    private List<Integer> rowIdx(String role) {
        List<Integer> vs = variants(role);
        return vs.isEmpty() ? List.of(-1) : vs;
    }

    private boolean rowSelected(String role, int idx) {
        return idx < 0 || idx == shapeIndex(role);
    }

    /** Whether the drawn variant's row is open: showing its description and the part's steppers. A right click shuts it (and opens it again). */
    private boolean shapeShut;
    private static final int DESC_INDENT = 6;

    private List<net.minecraft.util.FormattedCharSequence> fullDesc(String role, int idx) {
        if (idx < 0 || idx >= shapes(role).size())
            return List.of();
        List<Component> all = PartPresenter.describe(shapes(role).get(idx));
        List<net.minecraft.util.FormattedCharSequence> out = new ArrayList<>();
        for (Component c : all.subList(1, all.size()))
            out.addAll(font.split(c, rowW() - ROW_BOX - 10 - DESC_INDENT));
        return out;
    }

    /** The description as far as the list has room for it: the steppers always fit, the text gives way and ends in an ellipsis. */
    private List<net.minecraft.util.FormattedCharSequence> descLines(String role, int idx) {
        List<net.minecraft.util.FormattedCharSequence> all = fullDesc(role, idx);
        int n = stepperHeight(role);
        int room = listBottom() - listTop(role) - 13 - 2 - (n > 0 ? n + 2 : 0);
        int max = Math.max(1, room / 9);
        if (all.size() <= max)
            return all;
        List<net.minecraft.util.FormattedCharSequence> out = new ArrayList<>(all.subList(0, max));
        out.set(max - 1, net.minecraft.util.FormattedCharSequence.composite(out.get(max - 1), net.minecraft.util.FormattedCharSequence.forward("...", net.minecraft.network.chat.Style.EMPTY)));
        return out;
    }

    private boolean rowOpen(String role, int idx) {
        return !shapeShut && rowSelected(role, idx);
    }

    private int rowHeight(String role, int idx) {
        if (!rowOpen(role, idx))
            return ROW_PITCH;
        int n = stepperHeight(role);
        return Math.max(ROW_PITCH, 13 + 9 * descLines(role, idx).size() + 2) + (n > 0 ? n + 2 : 0);
    }

    /** The figures that differ between this part's variants, in the order they differ most: what the shape moves in the whole. */
    private String moves(String role) {
        return movesCache.computeIfAbsent(role + "|" + shapeIndex(role), k -> {
            List<Integer> vs = variants(role);
            Optional<Material.Located> mat = choice(role);
            if (vs.size() < 2 || mat.isEmpty())
                return "";
            List<ModularFigures> made = new ArrayList<>();
            for (int i : vs)
                ghostOf(role, mat.get().id(), i).ifPresent(made::add);
            if (made.size() < 2)
                return "";
            Map<Fig, Float> spread = new HashMap<>();
            for (Fig f : shown) {
                float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
                for (ModularFigures m : made) {
                    lo = Math.min(lo, m.get(f));
                    hi = Math.max(hi, m.get(f));
                }
                float rel = (hi - lo) / Math.max(1e-6f, Math.max(Math.abs(hi), Math.abs(lo)));
                if (rel > 0.02f)
                    spread.put(f, rel);
            }
            return spread.entrySet().stream().sorted(Map.Entry.<Fig, Float>comparingByValue().reversed()).limit(4)
                    .map(e -> label(e.getKey())).collect(java.util.stream.Collectors.joining(", "));
        });
    }

    private int movesH(String role) {
        return moves(role).isEmpty() ? 0 : 11;
    }

    private int kindsTop(String role) {
        return oy + call.y() + 15 + movesH(role);
    }

    private int listTop(String role) {
        return kindsTop(role) + (kindRow(role) ? TAB_H + 3 : 0) + 1;
    }

    private int listBottom() {
        return oy + call.y() + call.h() - 4;
    }

    /**
     * Works out the rows showing, every frame: each row's height and the scroll ease toward where the drawn variant and the wheel want them, so
     * rows grow and shut and the list glides. After an edit the scroll first moves to keep the drawn variant's row in view.
     */
    private void layoutRows(String role) {
        List<Integer> idxs = rowIdx(role);
        int top = listTop(role), room = listBottom() - top;
        String key = role + "|" + idxs.hashCode();
        boolean fresh = !key.equals(rowKey);
        float total = 0, selTop = 0, selH = 0;
        for (int idx : idxs) {
            int h = rowHeight(role, idx);
            if (rowSelected(role, idx)) {
                selTop = total;
                selH = h;
            }
            total += h;
        }
        rowScroll.setMax(total - room);
        if (fresh) {
            rowKey = key;
            rowNow.clear();
            rowScroll.snap(0);
        }
        if (followShape) {
            followShape = false;
            if (selTop < rowScroll.target())
                rowScroll.to(selTop);
            else if (selTop + selH > rowScroll.target() + room)
                rowScroll.to(Math.min(selTop, selTop + selH - room));
        }
        float scroll = rowScroll.update();
        for (int idx : idxs) {
            int h = rowHeight(role, idx);
            rowNow.put(idx, fresh || !rowNow.containsKey(idx) ? h : GuiStyle.ease(rowNow.get(idx), h, rowScroll.k()));
        }
        List<RowBox> out = new ArrayList<>();
        float y = top - scroll;
        for (int idx : idxs) {
            int h = Math.round(rowNow.get(idx));
            if (y + h > top && y < top + room)
                out.add(new RowBox(idx, Math.round(y), h));
            y += h;
        }
        rowBoxes = out;
        placeSteppers(role);
    }

    /** The open row's steppers follow it as it grows and scrolls; one shows only once its row has grown to hold it, and inside the list. */
    private void placeSteppers(String role) {
        RowBox open = rowBoxes.stream().filter(b -> rowOpen(role, b.idx())).findFirst().orElse(null);
        int base = open == null ? 0 : Math.max(ROW_PITCH, 13 + 9 * descLines(role, open.idx()).size() + 2);
        for (int i = 0; i < rowSteppers.size(); i++) {
            AbstractWidget w = rowSteppers.get(i);
            int y = open == null ? 0 : open.y() + base + 1 + rowDy.get(i);
            w.setY(y);
            w.visible = open != null && y >= listTop(role) && y + w.getHeight() <= listBottom() + 1 && y + w.getHeight() <= open.y() + open.h();
        }
    }

    private final Map<String, ItemStack> materialIcons = new HashMap<>();

    /** The part in material {@code l} (its drawn shape) as its item, for a swatch; empty for a slot's material, which has no item of its own. */
    private ItemStack materialIcon(String role, Material.Located l) {
        if (role.contains("#") || current() == null || !current().sockets().containsKey(role))
            return ItemStack.EMPTY;
        return materialIcons.computeIfAbsent(role + "|" + shapeIndex(role) + "|" + l.id(), k -> {
            GearBuild.Fill part = partOf(role,l, shapeOf(role), counts().getOrDefault(role, 1));
            List<ItemStack> made = ToolDesigns.items(part, current().sockets().get(role), ClientMaterials.get(), part.count());
            return made.isEmpty() ? ItemStack.EMPTY : made.get(0);
        });
    }

    /** The part in material {@code mat} and variant {@code idx} as its item, for the row's render box. */
    private ItemStack variantIcon(String role, int idx) {
        Optional<Material.Located> c = choice(role);
        if (c.isEmpty())
            return ItemStack.EMPTY;
        return variantIcons.computeIfAbsent(role + "|" + idx + "|" + c.get().id(), k -> {
            GearType t = current();
            GearBuild.Fill part = partOf(role,c.get(), idx < 0 ? shapeOf(role) : shapeAt(role, idx), counts().getOrDefault(role, 1));
            List<ItemStack> made = ToolDesigns.items(part, t.sockets().get(role), ClientMaterials.get(), part.count());
            return made.isEmpty() ? ItemStack.EMPTY : made.get(0);
        });
    }

    /** How far the swatch grid can scroll, in pixels. */
    private float swatchMax(String role) {
        int total = (swatches(matKey(role)).size() + swatchCols() - 1) / swatchCols();
        return Math.max(0, (total - swatchRows(role)) * SWATCH_PITCH);
    }

    private int swatchCols() {
        return (call.w() - 8) / SWATCH_PITCH;
    }

    private int swatchRows(String role) {
        return matPage(role) ? Math.max(1, (oy + call.y() + call.h() - 3 - swatchTop(role)) / SWATCH_PITCH) : 0;
    }

    /** Makes the board's controls (again after any edit that changes which are needed). */
    public void build() {
        remember();
        widgets.clear();
        widgetAt.clear();
        searchBox = null;
        picker = null;
        GearType t = current();
        widgetAdd(GuiStyle.button(skin, Component.translatable("gui.feedback.blueprint_table.types"), b -> openPicker(), ox + searchBtn.x(), oy + searchBtn.y(), searchBtn.w(), searchBtn.h()));
        for (int i = 0; i < pins.size(); i++) {
            int pin = i;
            widgetAdd(GuiStyle.button(skin, Component.literal(String.valueOf(i + 1)), b -> {
                if (shiftDown())
                    pins.remove(pin);
                else
                    restore(pins.get(pin).draft());
                build();
            }, ox + pinsArea.x() + i * 16, oy + pinsArea.y(), 14, BAR_H));
        }
        widgetAdd(GuiStyle.button(skin, Component.translatable("gui.feedback.blueprint_table.pin"), b -> {
            if (figures.isEmpty()) {
                skin.cue(GuiSkin.Cue.REJECT);
                return;
            }
            if (pins.size() >= MAX_PINS)
                pins.remove(0);
            pins.add(new Pin(capture(), figures.get(), baked.get()));
            skin.cue(GuiSkin.Cue.SEAT, null, 1.1f);
            build();
        }, ox + pinBtn.x(), oy + pinBtn.y(), pinBtn.w(), pinBtn.h()));
        // A pulse gun's beam colour: a swatch and a hex entry at the canvas's top right.
        if (t != null && plan == null)
            widgetAdd(GuiStyle.toggle(skin, Component.translatable("gui.feedback.blueprint_table.assemble"), () -> assembled, b -> {
                assembled = !assembled;
                skin.cue(GuiSkin.Cue.STAGE);
            }, ox + canvas.x() + canvas.w() - 82, oy + canvas.y() + 4, 78));
        if (t != null && isElectricGun(t))
            picker = widgetAdd(new ColourPicker(skin, font, ox + canvas.x() + canvas.w() - 82, oy + canvas.y() + 22, 78,
                    Component.translatable("gui.feedback.blueprint_table.beam_colour"), () -> colour, v -> {
                    colour = v;
                    remember();
                }));
        // A type a cell hosts may be drawn as a fine build: a quarter of the parts, placed only in finespace.
        if (t != null && finable())
            widgetAdd(GuiStyle.toggle(skin, Component.translatable("gui.feedback.blueprint_table.fine"), () -> fine, b -> change(() -> fine = !fine),
                    ox + canvas.x() + canvas.w() - 82, oy + canvas.y() + 22, 78));
        String role = t == null ? null : sel();
        swapKeys = swaps(role);
        host.sampleWanted(role != null);
        if (role == null)
            return;
        if (!hasMaterials(role))
            page = 0;
        else
            widgetAdd(GuiStyle.tabs(skin, ox + call.x() + call.w() - 4 - TABS_W, oy + call.y() + 1, TABS_W, 13,
                    List.of(Component.translatable("gui.feedback.blueprint_table.page.shape"), Component.translatable("gui.feedback.blueprint_table.page.material")),
                    () -> page, i -> {
                        page = i;
                        swatchScroll.snap(0);
                        build();
                    }));
        // Swap buttons sit left of the page tabs, right to left.
        int bx = ox + call.x() + call.w() - 4 - TABS_W - 4;
        for (String k : swapKeys) {
            int w = font.width(swapLabel(k)) + 8;
            bx -= w;
            widgetAdd(GuiStyle.button(skin, swapLabel(k), b -> swap(role, k), bx, oy + call.y() + 1, w, 13));
            bx -= 2;
        }
        boolean mat = matPage(role);
        int y = oy + call.y() + 15;
        int x = ox + call.x() + 4;
        if (mat) {
            buildMaterials(role, x, y);
            return;
        }
        rowSteppers.clear();
        rowDy.clear();
        layoutRows(role);
        if (!rowOpen(role, shapeIndex(role)) && !(shapes(role).isEmpty() && !shapeShut))
            return;
        int y2 = 0, w = rowW();
        if (ranged(t.sockets().get(role))) {
            int lo = Math.max(1, t.sockets().get(role).min()), hi = t.sockets().get(role).max();
            rowSteppers.add(widgetAdd(GuiStyle.stepper(skin, x, y2, w, 14, "<", ">",
                    () -> roleName(role).getString() + " x" + counts().getOrDefault(role, lo),
                    dir -> change(() -> sizes.put(role, lo + Math.floorMod(counts().get(role) - lo + dir, hi - lo + 1))), false, null)));
            rowDy.add(y2);
            y2 += STEP_PITCH;
        }
        if (edged() && role.equals(t.wearing())) {
            rowSteppers.add(widgetAdd(GuiStyle.stepper(skin, x, y2, w, 14, "<", ">",
                    () -> Component.translatable("tooltip.feedback.modular.edge." + edge.getSerializedName()).getString(),
                    dir -> change(() -> edge = edge.step(dir)), false, null)));
            rowDy.add(y2);
            y2 += STEP_PITCH;
        }
        Optional<Material.Located> axisMat = choice(role);
        for (Map.Entry<String, GearAxis> d : axesOf(role)) {
            String name = d.getKey();
            GearAxis dim = d.getValue();
            rowSteppers.add(widgetAdd(GuiStyle.stepper(skin, x, y2, w, 14, "<", ">", () -> axisLabel(role, name, dim),
                    dir -> stepAxis(role, name, dim, dir), false, null)));
            rowDy.add(y2);
            y2 += STEP_PITCH;
            // The whole range of the axis as a bar, the value marked: drag or click to set it (the stepper keeps the grain-by-grain entry).
            GearAxis lim = dim.limit(axisMat.map(Material.Located::id).orElse(null));
            rowSteppers.add(widgetAdd(GuiStyle.slider(skin, x, y2, w, lim.min(), Math.max(lim.max(), lim.min() + dim.grain()), dim.grain(),
                    () -> choice(role).isEmpty() ? dim.def() : axisValue(role, name, partOf(role, choice(role).get(), shapeOf(role), 1)),
                    v -> setAxis(role, name, dim, (float) v, false))));
            rowDy.add(y2);
            y2 += SLIDER_PITCH;
        }
    }

    /** One grain along an axis of {@code role}, up or down: what the stepper does. */
    private void stepAxis(String role, String name, GearAxis dim, int dir) {
        float now = axisValue(role, name, partOf(role, choice(role).orElseThrow(), shapeOf(role), 1));
        setAxis(role, name, dim, now + dir * dim.grain(), false);
    }

    /**
     * Sets an axis of {@code role} to the grain nearest {@code v}, within the axis's range (an axis whose most is the material's ends where the
     * picked one's does): the stepper, the slider and a dimension line all go through here, so they share the undo step and the detent sound.
     * From a {@code pointer} drag a value already held changes nothing (a drag reports every pointer move) and a change sounds the detent; the
     * stepper and the slider sound their own.
     */
    private void setAxis(String role, String name, GearAxis dim, float v, boolean pointer) {
        Optional<Material.Located> c = choice(role);
        if (c.isEmpty())
            return;
        GearAxis lim = dim.limit(c.get().id());
        float next = lim.clamp(lim.min() + Math.round((v - lim.min()) / dim.grain()) * dim.grain());
        float now = axisValue(role, name, partOf(role, c.get(), shapeOf(role), 1));
        if (pointer) {
            if (Math.abs(next - now) < dim.grain() * 0.01f)
                return;
            skin.cue(GuiSkin.Cue.SEAT, null, next >= now ? 1.1f : 0.9f);
        }
        change(() -> axisVals.put(role + ":" + name, next));
    }

    /** The material page's controls: the slot picker when the part has several, and the search box over the swatches. */
    private void buildMaterials(String role, int x, int y) {
        List<String> slots = slotsOf(role);
        if (slots.size() > 1) {
            // One picker per slot: the stepper picks which slot the swatches below paint; an optional slot also has a switch to leave it empty.
            String shown = slots.get(Math.min(slotSel.getOrDefault(role, 0), slots.size() - 1));
            GearPart sp = shapeOf(role) == null ? null : shapeOf(role).part();
            boolean optional = sp != null && sp.materials().get(shown) != null && sp.materials().get(shown).optional() && !shown.equals(slots.get(0));
            String offKey = slotKey(role, shown);
            if (optional)
                widgetAdd(GuiStyle.toggle(skin, Component.translatable("gui.feedback.blueprint_table.slot_off"), () -> slotOff.contains(offKey), b -> change(() -> {
                    if (!slotOff.remove(offKey))
                        slotOff.add(offKey);
                }), x + call.w() - 8 - 44, y, 44));
            widgetAdd(GuiStyle.stepper(skin, x, y, call.w() - 8 - (optional ? 46 : 0), 14, "<", ">",
                    () -> I18n.get("modular.feedback.slot." + slots.get(Math.min(slotSel.getOrDefault(role, 0), slots.size() - 1))),
                    dir -> change(() -> {
                        slotSel.put(role, Math.floorMod(slotSel.getOrDefault(role, 0) + dir, slots.size()));
                        swatchScroll.snap(0);
                    }), false, null));
            y += 15;
        }
        searchBox = new net.minecraft.client.gui.components.EditBox(font, x + 2, swatchTop(role) - SEARCH_H + 3, call.w() - 8 - 4, 9,
                Component.translatable("gui.feedback.popup.search"));
        searchBox.setBordered(false);
        searchBox.setTextColor(skin.ink());
        searchBox.setHint(Component.translatable("gui.feedback.popup.search").withColor(skin.dim()));
        searchBox.setValue(query);
        searchBox.visible = !onlyOne(matKey(role));
        searchBox.setResponder(v -> {
            query = v;
            swatchLists.clear();
            swatchScroll.snap(0);
        });
        widgetAdd(searchBox);
    }

    private <T extends AbstractWidget> T widgetAdd(T widget) {
        widgets.add(widget);
        widgetAt.add(new int[] {widget.getX() - ox, widget.getY() - oy});
        return widget;
    }

    private static boolean shiftDown() {
        return net.minecraft.client.gui.screens.Screen.hasShiftDown();
    }

    // --- drafts -----------------------------------------------------------------------------------

    private Draft capture() {
        return new Draft(types.get(type), form, Set.copyOf(extras), Map.copyOf(sizes), Map.copyOf(shape), Map.copyOf(matId), edge, selected, Map.copyOf(axisVals), fine);
    }

    private void restore(Draft d) {
        if (!types.contains(d.type())) {
            skin.cue(GuiSkin.Cue.REJECT);
            return;
        }
        change(() -> apply(d));
    }

    private void apply(Draft d) {
        selectType(types.indexOf(d.type()));
        form = d.form();
        extras.addAll(d.extras());
        sizes.putAll(d.sizes());
        shape.putAll(d.shape());
        matId.putAll(d.material());
        axisVals.putAll(d.axes());
        edge = d.edge();
        fine = d.fine();
        selected = d.selected();
        refit = true;
    }

    // --- kept between openings --------------------------------------------------------------------

    /** Notes the sheet, the pins and the paper last opened, for the next board opened in this world. */
    private void remember() {
        if (types.isEmpty())
            return;
        CompoundTag board = new CompoundTag();
        if (pendingSheet != null)
            board.put("sheet", pendingSheet);
        else {
            CompoundTag sheet = save(capture());
            sheet.putInt("colour", colour);
            board.put("sheet", sheet);
        }
        ListTag list = new ListTag();
        for (Pin pin : pins)
            GearBuild.CODEC.encodeStart(ops(), pin.design()).resultOrPartial(Feedback.LOGGER::warn).ifPresent(design -> {
                CompoundTag t = save(pin.draft());
                t.put("design", design);
                list.add(t);
            });
        board.put("pins", list);
        if (!lastPaper.isEmpty())
            board.put("paper", lastPaper.save(registries()));
        BlueprintDrafts.put(draftFile, bucket, board);
    }

    private void recall() {
        CompoundTag board = BlueprintDrafts.get(draftFile, bucket);
        if (board.isEmpty())
            return;
        for (Tag tag : board.getList("pins", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) tag;
            Draft draft = load(t);
            if (draft == null || pins.size() >= MAX_PINS)
                continue;
            GearBuild.CODEC.parse(ops(), t.get("design")).resultOrPartial(Feedback.LOGGER::warn)
                    .ifPresent(design -> ToolDesigns.predict(design, GearData.known(), ClientMaterials.get())
                            .ifPresent(f -> pins.add(new Pin(draft, f, design))));
        }
        if (board.contains("paper"))
            lastPaper = ItemStack.parseOptional(registries(), board.getCompound("paper"));
        CompoundTag sheet = board.getCompound("sheet");
        if (!sheet.isEmpty() && !applySheet(sheet))
            pendingSheet = sheet;
        Feedback.LOGGER.debug("Blueprint board '{}' recalled: {} pins, sheet {} {}", bucket, pins.size(), sheet.getString("type"),
                pendingSheet == null ? "restored" : "waiting for its type");
    }

    /** Puts a saved sheet back; false while its type is not offered. */
    private boolean applySheet(CompoundTag sheet) {
        Draft d = load(sheet);
        if (d == null || !types.contains(d.type()))
            return false;
        apply(d);
        colour = sheet.getInt("colour");
        dirty();
        return true;
    }

    private static net.minecraft.core.HolderLookup.Provider registries() {
        return net.minecraft.client.Minecraft.getInstance().level.registryAccess();
    }

    private static com.mojang.serialization.DynamicOps<Tag> ops() {
        return registries().createSerializationContext(NbtOps.INSTANCE);
    }

    private static CompoundTag save(Draft d) {
        CompoundTag t = new CompoundTag();
        t.putString("type", d.type().toString());
        t.putInt("form", d.form());
        ListTag extra = new ListTag();
        d.extras().stream().sorted().forEach(e -> extra.add(StringTag.valueOf(e)));
        t.put("extras", extra);
        t.put("sizes", saveMap(d.sizes(), (m, k, v) -> m.putInt(k, v)));
        t.put("shape", saveMap(d.shape(), (m, k, v) -> m.putInt(k, v)));
        t.put("material", saveMap(d.material(), (m, k, v) -> m.putString(k, v.toString())));
        t.put("axes", saveMap(d.axes(), (m, k, v) -> m.putFloat(k, v)));
        t.putString("edge", d.edge().getSerializedName());
        if (d.selected() != null)
            t.putString("selected", d.selected());
        t.putBoolean("fine", d.fine());
        return t;
    }

    private interface Put<V> {
        void put(CompoundTag into, String key, V value);
    }

    private static <V> CompoundTag saveMap(Map<String, V> map, Put<V> put) {
        CompoundTag t = new CompoundTag();
        map.forEach((k, v) -> put.put(t, k, v));
        return t;
    }

    private static <V> Map<String, V> loadMap(CompoundTag t, java.util.function.BiFunction<CompoundTag, String, V> get) {
        Map<String, V> out = new HashMap<>();
        for (String k : t.getAllKeys())
            out.put(k, get.apply(t, k));
        return out;
    }

    private static Draft load(CompoundTag t) {
        ResourceLocation type = ResourceLocation.tryParse(t.getString("type"));
        if (type == null || t.getString("type").isEmpty())
            return null;
        Set<String> extra = new LinkedHashSet<>();
        t.getList("extras", Tag.TAG_STRING).forEach(e -> extra.add(e.getAsString()));
        Map<String, ResourceLocation> material = loadMap(t.getCompound("material"), (m, k) -> ResourceLocation.parse(m.getString(k)));
        Edge edge = java.util.Arrays.stream(Edge.values()).filter(e -> e.getSerializedName().equals(t.getString("edge")))
                .findFirst().orElse(Edge.STANDARD);
        return new Draft(type, t.getInt("form"), extra, loadMap(t.getCompound("sizes"), CompoundTag::getInt),
                loadMap(t.getCompound("shape"), CompoundTag::getInt), material, edge,
                t.contains("selected") ? t.getString("selected") : null, loadMap(t.getCompound("axes"), CompoundTag::getFloat), t.getBoolean("fine"));
    }

    /** Make an edit and rebuild the sheet; if it changed which part is selected, the sample meant another part, so it goes back to the player. */
    private void change(Runnable edit) {
        String before = String.valueOf(sel());
        int type0 = type;
        pendingSheet = null;
        edit.run();
        dirty(); // the edit may have changed what sel() reads just below
        if (type != type0 || !before.equals(String.valueOf(sel()))) {
            swatchScroll.snap(0);
            rowScroll.to(0);
            shapeShut = false;
            selectAt = GuiStyle.time();
            host.selectionChanged();
        }
        followShape = true;
        refresh();
        build();
    }

    /** Put {@code located} into {@code role} with the sound and flash of material meeting part. */
    private void paint(String role, Material.Located located) {
        if (located.id().equals(choice(role).map(Material.Located::id).orElse(null)))
            return;
        change(() -> {
            matId.put(role, located.id());
            selected = baseOf(role);
        });
        skin.cue(GuiSkin.Cue.SEAT, located.material().kind().orElse(null), 1f);
        flashes.put(baseOf(role), System.currentTimeMillis());
    }

    // --- input ------------------------------------------------------------------------------------

    /** What goes over everything the table draws: the type picker, and the gun's turning drawer. */
    public void drawOverlay(GuiGraphics g, int mouseX, int mouseY) {
        // Above the callout drawing's marks and leaders, which sit at z 400 to clear the item sprites.
        g.pose().pushPose();
        g.pose().translate(0, 0, 450);
        typeGrid.render(g, font, ox, oy, width, height, mouseX, mouseY);
        g.pose().popPose();
    }

    boolean popupActive() {
        return typeGrid.active();
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!typeGrid.active() && picker != null && picker.typing() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            picker.keyPressed(key, scan, modifiers);
            return true;
        }
        if (!typeGrid.active() && searchBox != null && searchBox.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            searchBox.keyPressed(key, scan, modifiers);
            return true;
        }
        if (!typeGrid.active() && plan != null && plan.kind == ExplodedPlan.Kind.MODEL) {
            // Arrow keys turn the model a quarter at a time, as the faces of a cube round it: left/right to the next side, up/down to top or underside.
            int dYaw = key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -90 : key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT ? 90 : 0;
            int dPitch = key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP ? 90 : key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? -90 : 0;
            if (dYaw != 0 || dPitch != 0) {
                float fromYaw = turning ? goalYaw : viewYaw, fromPitch = turning ? goalPitch : viewPitch;
                goalYaw = Math.round(fromYaw / 90f) * 90f + dYaw;
                goalPitch = Mth.clamp(Math.round(fromPitch / 90f) * 90f + dPitch, -90f, 90f);
                turning = true;
                turnNanos = System.nanoTime();
                Feedback.LOGGER.debug("blueprint view turn to yaw {} pitch {}", goalYaw, goalPitch);
                return true;
            }
        }
        return typeGrid.keyPressed(key, scan, modifiers);
    }

    public boolean charTyped(char c, int modifiers) {
        if (!typeGrid.active() && picker != null && picker.typing())
            return picker.charTyped(c, modifiers);
        if (!typeGrid.active() && searchBox != null && searchBox.isFocused())
            return searchBox.charTyped(c, modifiers);
        return typeGrid.charTyped(c, modifiers);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (picker != null && !picker.isMouseOver(mx, my))
            picker.blur();
        if (typeGrid.mouseClicked(mx, my, button))
            return true;
        boolean onWidget = widgets.stream().anyMatch(c -> c.visible && c.isMouseOver(mx, my));
        if (!onWidget && current() != null) {
            String role = sel();
            if (button == 0 && hoverSwatch >= 0 && role != null) {
                List<Material.Located> mats = swatches(matKey(role));
                if (hoverSwatch < mats.size()) {
                    if (usable(matKey(role), mats.get(hoverSwatch)))
                        paint(matKey(role), mats.get(hoverSwatch));
                    else
                        skin.cue(GuiSkin.Cue.REJECT);
                    return true;
                }
            }
            if (button == 0 && hoverKind >= 0 && role != null) {
                net.minecraft.resources.ResourceLocation kind = kinds(role).get(hoverKind);
                List<PartBenchShaping.Option> all = shapes(role);
                String keep = shapeOf(role) == null ? "" : shapeOf(role).variant().name();
                int pick = -1;
                for (int i = 0; i < all.size(); i++)
                    if (all.get(i).item().equals(kind) && (pick < 0 || all.get(i).variant().name().equals(keep) && !all.get(pick).variant().name().equals(keep)))
                        pick = i;
                if (pick >= 0)
                    pickShape(role, pick);
                return true;
            }
            if (button == 0 && hoverRow >= 0 && hoverRow < listed.size() && sorts(listed.get(hoverRow).id())) {
                String k = listed.get(hoverRow).id();
                if (!k.equals(sortId)) {
                    sortId = k;
                    sortLeast = false;
                } else if (!sortLeast)
                    sortLeast = true;
                else
                    sortId = null;
                swatchLists.clear();
                swatchScroll.snap(0);
                GuiSkin.play(skin.click(), 1f);
                return true;
            }
            if (button == 1 && role != null && !matPage(role) && in(mx, my, ox + call.x(), listTop(role), call.w(), listBottom() - listTop(role))) {
                GuiSkin.play(skin.click(), 0.9f);
                shapeShut = !shapeShut;
                followShape = true;
                build();
                return true;
            }
            if (button == 0 && hoverShape >= 0 && role != null) {
                shapeShut = false;
                pickShape(role, hoverShape);
                return true;
            }
            int row = spineAt(mx, my);
            if (button == 0 && row >= 0) {
                hoverCorner = !spineRows.get(row).ghost && mx >= ox + spine.right() - 14;
                clickNode(spineRows.get(row), false);
                return true;
            }
            if (button == 0 && sel() != null && overCanvas(mx, my)) {
                // A dimension line is taken before the picture is: grabbing it never turns the model (spinning is only set below).
                DimLines.Line line = dims.at(mx, my);
                if (line != null) {
                    dragLine = line;
                    grabX = mx - line.bx;
                    grabY = my - line.by;
                    GuiSkin.play(skin.click(), 1.1f);
                    return true;
                }
            }
            if (overCanvas(mx, my) && asmEase > 0.5f) {
                spinning = true;
                return true;
            }
            if (overCanvas(mx, my)) {
                int n = nodeAt(mx, my);
                if (n >= 0 && button == 0) {
                    clickNode(nodes.get(n), true);
                    return true;
                }
                String onPicture = button == 0 ? imageRoleAt(mx, my) : null;
                if (onPicture != null && nodeOf.containsKey(onPicture)) {
                    clickNode(nodes.get(nodeOf.get(onPicture)), true);
                    return true;
                }
                if (plan != null && plan.kind == ExplodedPlan.Kind.MODEL && overPicture(mx, my)) {
                    spinning = true; // a model is turned by hand; its marks follow
                    return true;
                }
                panning = true;
                dragged = false;
                return true;
            }
        }
        for (int i = widgets.size() - 1; i >= 0; i--) {
            AbstractWidget wd = widgets.get(i);
            if (wd.visible && wd.active && wd.isMouseOver(mx, my) && wd.mouseClicked(mx, my, button)) {
                if (searchBox != null)
                    searchBox.setFocused(wd == searchBox);
                grabbed = wd; // the board's widgets are not the screen's children, so it carries a drag (a slider's) to the one taken
                return true;
            }
        }
        if (searchBox != null)
            searchBox.setFocused(false);
        return false;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (grabbed != null)
            return grabbed.mouseDragged(mx, my, button, dx, dy) || true;
        if (dragLine != null) {
            DimLines.Line line = dragLine;
            for (DimLines.Line l : dims.lines())
                if (l.role.equals(dragLine.role) && l.axis.equals(dragLine.axis))
                    line = l;
            if (sel() != null && sel().equals(line.role))
                setAxis(line.role, line.axis, line.dim, DimLines.valueAt(line, mx, my, grabX, grabY), true);
            return true;
        }
        if (spinning) {
            boolean model = plan != null && plan.kind == ExplodedPlan.Kind.MODEL && asmEase <= 0.5f;
            float yaw = (model ? viewYaw : asmYaw) + (float) dx * 0.7f, pitch = Mth.clamp((model ? viewPitch : asmPitch) + (float) dy * 0.7f, -89f, 89f);
            if (model) {
                turning = false;
                viewYaw = yaw;
                viewPitch = pitch;
            } else {
                asmYaw = yaw;
                asmPitch = pitch;
            }
            return true;
        }
        if (panning) {
            dragged = true;
            camX -= dx / zoom;
            camY -= dy / zoom;
            clampCamera();
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        spinning = false;
        dragLine = null;
        if (grabbed != null) {
            grabbed.mouseReleased(mx, my, button);
            grabbed = null;
        }
        // A click on bare canvas, not a drag, puts the fan away.
        if (panning && !dragged && (fanFor != null || selected != null))
            change(() -> {
                fanFor = null;
                selected = null;
            });
        boolean was = panning;
        panning = false;
        return was;
    }

    /** A click on a part or an empty slot of the drawing, from the canvas or the spine: add it, paint it, remove it, or pick it. */
    private void clickNode(Node node, boolean fan) {
        ItemStack carried = host.carried();
        if (node.ghost && node.faint) {
            skin.cue(GuiSkin.Cue.REJECT);
            shakeAt.put(node.role, GuiStyle.time());
        } else if (node.ghost) {
            skin.cue(GuiSkin.Cue.SEAT);
            appearAt.put(node.role, GuiStyle.time());
            change(() -> {
                Set<String> on = now();
                on.add(node.key);
                set(on);
                selected = node.role;
            });
        } else if (!carried.isEmpty()) {
            Optional<Material.Located> named = Material.find(ClientMaterials.get(), carried);
            Optional<Material.Located> fit = named.flatMap(m -> materials(node.role).stream().filter(l -> l.id().equals(m.id())).findFirst());
            if (fit.isPresent())
                paint(node.role, fit.get());
            else {
                skin.cue(GuiSkin.Cue.REJECT);
                shakeAt.put(node.role, GuiStyle.time());
            }
        } else if (hoverCorner && keyOf(node.role) != null && removable(keyOf(node.role))) {
            String key = keyOf(node.role);
            GuiSkin.play(skin.click(), 1f);
            change(() -> {
                Set<String> rest = now();
                rest.remove(key);
                set(rest);
            });
        } else {
            // the click's pitch follows the part's material, so a wooden part knocks lower than a metal one rings
            GuiSkin.play(skin.click(), GuiSkin.kindPitch(choice(node.role).flatMap(l -> l.material().kind()).orElse(null)));
            change(() -> {
                selected = node.role;
                fanFor = fan && fannable.contains(node.role) && !node.role.equals(fanFor) ? node.role : null;
            });
        }
    }

    /** Draws shape {@code pick} for {@code role}. */
    private void pickShape(String role, int pick) {
        GuiSkin.play(skin.click(), 1f);
        foldAt.put(role, GuiStyle.time());
        change(() -> {
            if (forcedShape(baseOf(role)) < 0)
                shape.put(role, pick);
            // A long or machine gun frame takes a stock, so fit one as the frame is picked.
            GearType gt = current();
            PartBenchShaping.Option o = shapeAt(role, pick);
            if (gt != null && isGun(gt) && role.equals("receiver") && o != null
                    && !o.variant().name().equals("handgun") && gt.sockets().containsKey("stock"))
                extras.add("stock");
        });
    }

    public boolean mouseScrolled(double mx, double my, double scrollY) {
        if (typeGrid.mouseScrolled(scrollY))
            return true;
        if (current() == null)
            return false;
        int dir = (int) -Math.signum(scrollY);
        if (spine.contains(mx - ox, my - oy)) {
            spineScroll = Mth.clamp(spineScroll + dir, 0, Math.max(0, spineRows.size() - spineVisible()));
            return true;
        }
        if (overCanvas(mx, my)) {
            float old = zoom;
            double wx = camX + (mx - centreX()) / old, wy = camY + (my - centreY()) / old;
            zoom = (float) Mth.clamp(old * Math.pow(1.15, scrollY), MIN_ZOOM, MAX_ZOOM);
            camX = wx - (mx - centreX()) / zoom;
            camY = wy - (my - centreY()) / zoom;
            clampCamera();
            return true;
        }
        String role = sel();
        if (role != null && !matPage(role) && kindRow(role) && in(mx, my, ox + call.x() + 4, kindsTop(role), thumbsPerRow() * THUMB_PITCH, TAB_H)) {
            kindScroll = Mth.clamp(kindScroll + dir, 0, Math.max(0, kinds(role).size() - thumbsPerRow()));
            return true;
        }
        if (role != null && !matPage(role) && in(mx, my, ox + call.x(), listTop(role), call.w(), listBottom() - listTop(role))) {
            rowScroll.by(dir * 20);
            return true;
        }
        if (role != null && in(mx, my, ox + call.x(), swatchTop(role), call.w(), swatchRows(role) * SWATCH_PITCH)) {
            swatchScroll.setMax(swatchMax(role));
            swatchScroll.by(dir * SWATCH_PITCH);
            return true;
        }
        if (in(mx, my, ox + res.x(), oy + res.y(), res.w(), res.h())) {
            figScroll = Mth.clamp(figScroll + dir, 0, Math.max(0, listed.size() - figRows()));
            return true;
        }
        return false;
    }

    // --- samples and paper ------------------------------------------------------------------------

    /** A sample put in the slot sets the selected part's material, once: the swatches can change it after. */
    void applySample(ItemStack sample) {
        if (ItemStack.isSameItemSameComponents(sample, seen))
            return;
        seen = sample.copy();
        String role = sel();
        if (sample.isEmpty() || role == null)
            return;
        Optional<Material.Located> named = Material.find(ClientMaterials.get(), sample);
        if (named.isEmpty()) {
            skin.cue(GuiSkin.Cue.REJECT);
            return;
        }
        materials(role).stream().filter(l -> l.id().equals(named.get().id())).findFirst().ifPresent(l -> paint(role, l));
    }

    /** A blueprint put in the paper slot opens on the sheet. */
    void openPaper(ItemStack paper) {
        if (ItemStack.isSameItemSameComponents(paper, lastPaper))
            return;
        GearBuild design = ModularStacks.build(paper);
        lastPaper = paper.copy();
        if (design != null) {
            List<GearBuild> variants = paper.getOrDefault(FModular.VARIANTS.get(), List.of());
            change(() -> {
                pins.clear();
                for (GearBuild v : variants) { // each pinned draft is opened on the sheet to be captured, then the paper's own is
                    open(v);
                    Optional<ModularFigures> f = ToolDesigns.predict(v, GearData.known(), ClientMaterials.get());
                    if (f.isPresent() && pins.size() < MAX_PINS)
                        pins.add(new Pin(capture(), f.get(), v));
                }
                open(design);
            });
        }
    }

    // --- steps: the Prep Table's recipe screen drives the board's model without drawing the board --------------

    /** The types the board offers, and the one drawn. */
    List<ResourceLocation> stepTypes() {
        return types;
    }

    int stepType() {
        return type;
    }

    void stepSetType(int index) {
        change(() -> selectType(index));
    }

    /** The parts drawn now, in the type's order. */
    List<String> stepRoles() {
        return rows();
    }

    /** The option keys that can still be added, the ones that cannot go on with what is drawn included. */
    List<String> stepAddable() {
        Set<String> on = now();
        return allKeys().stream().filter(k -> !on.contains(k)).filter(k -> feasibleWith(on, k)).toList();
    }

    private boolean feasibleWith(Set<String> on, String key) {
        Set<String> t = new LinkedHashSet<>(on);
        t.add(key);
        return feasible(t);
    }

    void stepAdd(String key) {
        change(() -> {
            Set<String> on = now();
            on.add(key);
            set(on);
        });
    }

    boolean stepRemovable(String role) {
        String key = keyOf(role);
        return key != null && removable(key);
    }

    void stepRemove(String role) {
        String key = keyOf(role);
        if (key != null && removable(key))
            change(() -> {
                Set<String> rest = now();
                rest.remove(key);
                set(rest);
            });
    }

    Component stepRoleName(String role) {
        return roleName(role);
    }

    Component stepKeyName(String key) {
        return roleName(roleOf(key));
    }

    List<Material.Located> stepMaterials(String role) {
        return materials(role);
    }

    Optional<Material.Located> stepChoice(String role) {
        return choice(role);
    }

    void stepPaint(String role, Material.Located located) {
        paint(role, located);
    }

    static Component stepMaterialName(Material.Located located) {
        return materialLabel(located);
    }

    /** What would be printed: the drawing, if it can be made, and the pinned drafts of the same type. */
    Optional<GearBuild> drawing() {
        return baked.isPresent() && figures.isPresent() ? baked.map(d -> new GearBuild(d.type(), d.sockets(), d.edge(), colour, fine && finable())) : Optional.empty();
    }

    /** Whether the type on the board is one a cell hosts, so its drawing may be a fine build. */
    private boolean finable() {
        return !types.isEmpty() && io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(types.get(type));
    }

    /** What a part costs on the bench: its count, or a quarter of it (up to one) for a fine build. */
    private int cost(GearBuild.Fill p) {
        return fine && finable() ? Math.max(1, (p.count() + 3) / 4) : p.count();
    }

    List<GearBuild> pinnedDesigns() {
        return baked.isEmpty() ? List.of() : pins.stream().filter(p -> p.design().type().equals(baked.get().type()))
                .map(p -> p.design().withFine(p.draft().fine() && finable())).toList();
    }

    /** The selected part's name, or null; the host shows a sample slot while there is one. */
    boolean hasSelection() {
        return current() != null && sel() != null;
    }

    float centreXAbs() {
        return centreX();
    }

    float centreYAbs() {
        return centreY();
    }

    // --- drawing ----------------------------------------------------------------------------------

    private static int alpha(int colour, int a) {
        return a << 24 | colour & 0xFFFFFF;
    }

    /** Columns of figure rows the strip holds across, and rows down each. */
    private int figCols() {
        return Math.max(1, (res.w() - 4) / FIG_COL);
    }

    private int figPerCol() {
        return Math.max(1, (res.h() - 10) / ROW_H);
    }

    /** Figure rows visible at once. */
    private int figRows() {
        return figCols() * figPerCol();
    }

    /** Which things the pointer is over; set once per frame, read by the drawing and the tooltips. */
    private void updateHover(int mx, int my) {
        if (figures.isPresent() && !Objects.equals(sel(), listedRole))
            relist();
        hoverNode = hoverSwatch = hoverShape = hoverKind = hoverRow = hoverChip = hoverFault = hoverLink = -1;
        hoverCorner = false;
        hoverSpine = -1;
        if (current() == null)
            return;
        hoverSpine = spineAt(mx, my);
        if (hoverSpine >= 0)
            hoverCorner = !spineRows.get(hoverSpine).ghost && mx >= ox + spine.right() - 14;
        if (overCanvas(mx, my)) {
            hoverNode = nodeAt(mx, my);
            if (hoverNode >= 0 && !nodes.get(hoverNode).ghost) {
                Node n = nodes.get(hoverNode);
                int half = Math.round(NODE * zoom / 2);
                hoverCorner = mx >= screenX(n.x) + half - 7 && my <= screenY(n.y) - half + 7;
            }
            if (hoverNode < 0)
                hoverLink = linkAt(mx, my);
            if (hoverNode < 0 && hoverLink < 0) {
                String r = imageRoleAt(mx, my);
                if (r != null && nodeOf.containsKey(r))
                    hoverNode = nodeOf.get(r);
            }
            if (hoverNode < 0) {
                int cy = oy + canvas.y() + canvas.h() - 13, x = ox + canvas.x() + 4;
                for (int i = 0; i < chipText.size(); i++) {
                    int w = font.width(chipText.get(i)) + 6;
                    if (in(mx, my, x, cy, w, 11))
                        hoverChip = i;
                    x += w + 3;
                }
                for (int i = 0; i < faults.size() && hoverChip < 0; i++)
                    if (faultAnchor(faults.get(i)) != null) {
                        int[] a = faultAnchor(faults.get(i));
                        if (Math.abs(mx - a[0]) < 14 && Math.abs(my - a[1]) < 10)
                            hoverFault = i;
                    }
            }
        }
        String role = sel();
        if (role != null) {
            List<Material.Located> mats = swatches(matKey(role));
            int sx = ox + call.x() + 4, sy = swatchTop(role), cols = swatchCols(), rows = swatchRows(role);
            if (in(mx, my, sx, sy, cols * SWATCH_PITCH, rows * SWATCH_PITCH)) {
                int i = (swatchScroll.px() + (my - sy)) / SWATCH_PITCH * cols + (mx - sx) / SWATCH_PITCH;
                hoverSwatch = i < mats.size() ? i : -1;
            }
            if (!matPage(role)) {
                layoutRows(role);
                int per = thumbsPerRow();
                if (kindRow(role) && in(mx, my, sx, kindsTop(role), per * THUMB_PITCH, TAB_H)) {
                    int i = kindScroll + (mx - sx) / THUMB_PITCH;
                    hoverKind = i < kinds(role).size() ? i : -1;
                } else
                    for (RowBox b : rowBoxes)
                        if (b.idx() >= 0 && my >= listTop(role) && my < listBottom() && in(mx, my, sx, b.y(), rowW(), b.h()))
                            hoverShape = b.idx();
            }
        }
        if (in(mx, my, ox + res.x() + 2, oy + res.y() + 5, res.w() - 4, figPerCol() * ROW_H)) {
            int colW = (res.w() - 4) / figCols();
            int col = Math.min(figCols() - 1, (mx - ox - res.x() - 2) / colW);
            int i = figScroll + col * figPerCol() + (my - oy - res.y() - 5) / ROW_H;
            hoverRow = i < listed.size() ? i : -1;
        }
        updateGhost();
    }

    /** What the pointer would do if it clicked: a swatch, a shape, or a carried material over a part. */
    private void updateGhost() {
        String role = sel();
        String gr = null;
        ResourceLocation gm = null;
        int gs = -1;
        if (hoverSwatch >= 0 && role != null && matKey(role).equals(role) && hoverSwatch < swatches(role).size() && usable(role, swatches(role).get(hoverSwatch))) {
            gr = role;
            gm = swatches(role).get(hoverSwatch).id();
            gs = shapeIndex(role);
        } else if (hoverShape >= 0 && role != null) {
            gr = role;
            gm = choice(role).map(Material.Located::id).orElse(null);
            gs = hoverShape;
        } else if (hoverNode >= 0 && !nodes.get(hoverNode).ghost && !host.carried().isEmpty()) {
            Optional<Material.Located> named = Material.find(ClientMaterials.get(), host.carried());
            if (named.isPresent()) {
                gr = nodes.get(hoverNode).role;
                gm = named.get().id();
                gs = shapeIndex(gr);
            }
        }
        if (Objects.equals(gr, ghostRole) && Objects.equals(gm, ghostMat) && gs == ghostShape)
            return;
        ghostRole = gr;
        ghostMat = gm;
        ghostShape = gs;
        if (gr == null || gm == null) {
            ghost = Optional.empty();
            ghostUseVals = Map.of();
            return;
        }
        String r = gr;
        ResourceLocation m = gm;
        int s = gs;
        ghost = ghostOf(r, m, s);
        ghostUseVals = useValues(ghostUsesOf(r, m, s));
    }

    private List<BenchUses.Use> ghostUsesOf(String role, ResourceLocation mat, int shape) {
        return ghostUses.computeIfAbsent(role + "|" + mat + "|" + shape, k -> design(role, mat, shape).map(d -> BenchUses.of(d, current())).orElse(List.of()));
    }

    /** The figures {@code role} in material {@code mat} and shape {@code shape} would give the drawing, worked out once per edit. */
    private Optional<ModularFigures> ghostOf(String role, ResourceLocation mat, int shape) {
        return ghosts.computeIfAbsent(role + "|" + mat + "|" + shape, k -> design(role, mat, shape)
                .flatMap(d -> ToolDesigns.figuresOf(d, GearData.known(), ClientMaterials.get())
                        .or(() -> ToolDesigns.predict(d, GearData.known(), ClientMaterials.get()))));
    }

    /** Draws the board and its controls; the host has drawn whatever it stands on. */
    public void drawBoard(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        syncSchools();
        GearType t = current();
        if (t == null)
            return;
        String role = sel();
        boolean hide = role == null;
        if (hide != panelsHidden) {
            panelsHidden = hide;
            arrange();
            if (plan != null)
                fitCamera(); // the picture is framed whole in the room the card leaves
            build();
        }
        updateHover(mouseX, mouseY);
        drawCanvas(g, mouseX, mouseY);
        drawSpine(g);
        if (!panelsHidden)
            drawParts(g, role);
        drawFigures(g);
        for (AbstractWidget widget : widgets)
            if (widget.visible)
                widget.render(g, mouseX, mouseY, partialTick);
    }

    private boolean canRemove(String role) {
        String key = keyOf(role);
        return key != null && removable(key);
    }

    /** The spine row under a point, or -1. */
    private int spineAt(double mx, double my) {
        if (!spine.contains(mx - ox, my - oy))
            return -1;
        int i = spineScroll + (int) (my - oy - spine.y() - 2) / SPINE_ROW;
        return i >= spineScroll && i < spineRows.size() && i < spineScroll + spineVisible() ? i : -1;
    }

    /** Rows the spine shows at once. */
    private int spineVisible() {
        return Math.max(1, (spine.h() - 4) / SPINE_ROW);
    }

    /** The spine: the type's parts in a list, the picked one lit, and the parts still to be fitted dimmed at the foot. */
    /** Sideways offset of a part that was just rejected: a few pixels, dying out over ten ticks. */
    private float shakeDx(String role) {
        Float at = shakeAt.get(role);
        float age = at == null ? 99 : GuiStyle.time() - at;
        return age >= 10 || ClientSettings.reduceMotion() ? 0 : Mth.sin(age * 1.9f) * 3f * (1f - age / 10f);
    }

    /** How far a part still has to slide in after being fitted, 1 at first and 0 once it sits. */
    private float appearLeft(String role) {
        Float at = appearAt.get(role);
        float age = at == null ? 99 : GuiStyle.time() - at;
        return age >= 8 || ClientSettings.reduceMotion() ? 0 : 1f - GuiStyle.easeOut(age / 8f);
    }

    /** Width factor of a part's icon while it folds to its new shape: 1, closing to 0 and opening again over six ticks. */
    private float foldScale(String role) {
        Float at = foldAt.get(role);
        float age = at == null ? 99 : GuiStyle.time() - at;
        return age >= 6 || ClientSettings.reduceMotion() ? 1f : Math.max(0.05f, Math.abs(Mth.cos(age / 6f * Mth.PI)));
    }

    private void drawSpine(GuiGraphics g) {
        int x = ox + spine.x(), y = oy + spine.y(), vis = spineVisible();
        skin.inset(g, x, y, spine.w(), spine.h());
        spineScroll = Mth.clamp(spineScroll, 0, Math.max(0, spineRows.size() - vis));
        boolean scrolls = spineRows.size() > vis;
        int rowW = spine.w() - 4 - (scrolls ? 5 : 0);
        for (int i = 0; i < vis && spineScroll + i < spineRows.size(); i++) {
            int idx = spineScroll + i;
            Node n = spineRows.get(idx);
            int ry = y + 2 + i * SPINE_ROW;
            g.pose().pushPose();
            g.pose().translate(shakeDx(n.role), 0, 0);
            boolean picked = !n.ghost && n.role.equals(sel()), hot = idx == hoverSpine;
            skin.row(g, x + 2, ry, rowW, SPINE_ROW - 1, picked, hot);
            ItemStack icon = n.ghost ? n.icon : icons.getOrDefault(n.role, ItemStack.EMPTY);
            int rgb = n.ghost ? 0x808080 : choice(n.role).map(l -> MaterialColors.of(l.id())).orElse(0x808080);
            if (!icon.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 4, ry + 1, 0);
                g.pose().scale(0.75f, 0.75f, 1f);
                g.renderItem(icon, 0, 0);
                g.pose().popPose();
                if (n.ghost)
                    g.fill(x + 4, ry + 1, x + 16, ry + 13, alpha(skin.dim(), 0x90));
            }
            if (!n.ghost)
                g.fill(x + 4, ry + SPINE_ROW - 5, x + 16, ry + SPINE_ROW - 3, 0xFF000000 | rgb);
            boolean bad = !n.ghost && faults.stream().anyMatch(f -> f.roles().contains(n.role));
            int tint = bad || n.ghost && n.faint ? skin.warn() : picked ? skin.accent() : n.ghost ? skin.dim() : skin.ink();
            fit(g, (n.ghost ? "+ " : "") + roleName(n.role).getString(), x + 19, ry + 6, rowW - 18 - (canRemove(n.role) ? 8 : 0), tint);
            if (!n.ghost && (hot || picked) && canRemove(n.role))
                g.drawString(font, "x", x + 2 + rowW - 8, ry + 6, hot && hoverCorner ? skin.warn() : skin.dim(), false);
            if (bad)
                g.renderOutline(x + 2, ry, rowW, SPINE_ROW - 1, skin.warn());
            g.pose().popPose();
        }
        if (scrolls)
            skin.scrollbar(g, x + spine.w() - 6, y + 2, vis * SPINE_ROW, spineRows.size(), vis, spineScroll);
    }

    private void drawCanvas(GuiGraphics g, int mx, int my) {
        int x0 = ox + canvas.x(), y0 = oy + canvas.y();
        skin.inset(g, x0, y0, canvas.w(), canvas.h());
        g.enableScissor(x0 + 1, y0 + 1, x0 + canvas.w() - 1, y0 + canvas.h() - 1);
        // faint ruled grid that moves with the drawing
        float step = 40 * zoom;
        int grid = alpha(skin.ink(), 0x12 + (ClientSettings.reduceMotion() ? 0 : Math.round(Mth.sin(GuiStyle.time() * 0.04f) * 4f)));
        for (float gx = centreX() + (float) ((Math.floor(camX / 40) * 40 - camX) * zoom) - step * 20; gx < x0 + canvas.w(); gx += step)
            if (gx > x0)
                g.fill((int) gx, y0 + 1, (int) gx + 1, y0 + canvas.h() - 1, grid);
        for (float gy = centreY() + (float) ((Math.floor(camY / 40) * 40 - camY) * zoom) - step * 20; gy < y0 + canvas.h(); gy += step)
            if (gy > y0)
                g.fill(x0 + 1, (int) gy, x0 + canvas.w() - 1, (int) gy + 1, grid);
        float time = GuiStyle.time();
        boolean still = ClientSettings.reduceMotion();
        int half = Math.round(NODE * zoom / 2);
        float goal = assembled ? 1f : 0f;
        asmEase = still ? goal : GuiStyle.ease(asmEase, goal, 0.16f);
        boolean item = asmEase > 0.5f;
        if (item && baked.isPresent()) {
            // the parts have closed up: the finished item turns on the sheet (drag to turn it by hand)
            if (!spinning)
                asmYaw += still ? 0f : (time - asmLast) * 1.4f;
            asmLast = time;
            float size = Math.min(canvas.w(), canvas.h()) * 0.6f * GuiStyle.easeOut((asmEase - 0.5f) / 0.5f);
            io.github.soundgoodizerfan.feedback.client.gun.GunPreview.drawStack(g, io.github.soundgoodizerfan.feedback.client.gun.GunPreview.stackOf(baked.get()),
                    centreX(), centreY() + 4, size, asmYaw, asmPitch, 200f);
        } else
            asmLast = time;
        if (plan != null && !item)
            drawPicture(g, time, still, mx, my);
        // links, under the nodes, each by its own joint figure
        for (int i = 0; i < links.size() && !item && plan == null; i++) {
            Link l = links.get(i);
            Node a = nodes.get(l.a), b = nodes.get(l.b);
            boolean bad = faults.stream().anyMatch(f -> f.roles().size() == 2 && l.pairs.stream().anyMatch(p -> f.roles().contains(p[0]) && f.roles().contains(p[1])));
            if (bad)
                continue; // drawn with the faults
            float joint = linkValue[i];
            int th = joint < 0.7f ? 3 : joint <= 1f ? 2 : 1;
            int colour = joint > 1f ? skin.warn() : joint > 0.7f ? skin.accent() : alpha(skin.ink(), 0xC0);
            segment(g, a, b, half + 2, Math.max(1, Math.round(th * Math.max(1f, zoom))) + (i == hoverLink ? 1 : 0), colour, joint > 1f, time, still);
        }
        // a pair that does not work together: a red dashed link whether or not the pattern joins them
        for (Fault f : faults)
            if (!item && plan == null && f.roles().size() == 2 && nodeOf.containsKey(f.roles().get(0)) && nodeOf.containsKey(f.roles().get(1))
                    && !nodeOf.get(f.roles().get(0)).equals(nodeOf.get(f.roles().get(1))))
                segment(g, nodes.get(nodeOf.get(f.roles().get(0))), nodes.get(nodeOf.get(f.roles().get(1))), half + 2,
                        Math.max(2, Math.round(2 * zoom)), skin.warn(), true, time, still);
        for (int i = 0; i < nodes.size() && !item; i++)
            drawNode(g, i, half, time, still);
        for (int fi = 0; fi < faults.size(); fi++) {
            Fault f = faults.get(fi);
            int[] a = item ? null : faultAnchor(f);
            if (a == null)
                continue;
            // a pulsing mark on the drawing; the reason opens on hover, or while one of its parts is picked
            int pulse = still ? 0 : Math.round(Mth.sin(time * 0.25f + fi));
            g.fill(a[0] - 3 - pulse, a[1] - 1, a[0] + 4 + pulse, a[1] + 1, skin.warn());
            g.fill(a[0] - 1, a[1] - 3 - pulse, a[0] + 2, a[1] + 4 + pulse, skin.warn());
            if (fi == hoverFault || sel() != null && f.roles().contains(sel())) {
                String text = f.reason().getString();
                int w = Math.min(font.width(text), 150) + 6;
                skin.plaque(g, a[0] - w / 2, a[1] + 6, w, 11);
                fit(g, text, a[0] - w / 2 + 3, a[1] + 8, w - 6, skin.warn());
            }
        }
        // the type's name as the drawing's title block, and the qualities as stamped chips
        Component title = titleBlock(type);
        g.drawString(font, title, x0 + 5, y0 + 4, skin.ink(), false);
        if (!designation.getString().isEmpty())
            g.drawString(font, designation, x0 + 5 + font.width(title) + 6, y0 + 4, skin.accent(), false);
        int cx = x0 + 4, cy = y0 + canvas.h() - 13;
        for (int i = 0; i < chipText.size(); i++) {
            int w = font.width(chipText.get(i)) + 6;
            if (cx + w > x0 + canvas.w() - 4)
                break;
            skin.plaque(g, cx, cy, w, 11);
            if (i == hoverChip)
                skin.row(g, cx, cy, w, 11, false, true);
            g.drawString(font, chipText.get(i), cx + 3, cy + 2, skin.ink(), false);
            cx += w + 3;
        }
        g.disableScissor();
    }

    /** Joint pins' screen places, last drawn, by link; null where a link's two parts have no marks. */
    private float[][] pinScreen = new float[0][];

    /**
     * The callout drawing: the finished item big in the middle, a mark where each part is, a line from each mark to the part's box,
     * and a pin on each joint between two marked parts coloured by how near its limit it is.
     */
    private void drawPicture(GuiGraphics g, float time, boolean still, int mx, int my) {
        float cx = screenX(0), cy = screenY(0), side = PIC * 2 * zoom * spread();
        picBox = new float[]{cx - side / 2, cy - side / 2, side};
        spotScreen.clear();
        String picked = sel();
        g.renderOutline(Math.round(cx - side / 2) - 2, Math.round(cy - side / 2) - 2, Math.round(side) + 4, Math.round(side) + 4, alpha(skin.ink(), 0x28));
        if (plan.kind == ExplodedPlan.Kind.FLAT) {
            g.pose().pushPose();
            g.pose().translate(cx - side / 2, cy - side / 2, 0);
            g.pose().scale(side / 16f, side / 16f, 1);
            g.renderItem(plan.stack, 0, 0);
            g.pose().popPose();
            // an item is drawn with depth, so everything laid over it goes well in front
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            String hot = hoverNode >= 0 ? nodes.get(hoverNode).role : null;
            for (String role : new String[]{picked, hot})
                if (role != null)
                    for (int[] c : plan.cellsOf(role)) {
                        int px = Math.round(cx - side / 2 + c[0] * side / 16f), py = Math.round(cy - side / 2 + c[1] * side / 16f);
                        g.fill(px, py, Math.round(cx - side / 2 + (c[0] + 1) * side / 16f), Math.round(cy - side / 2 + (c[1] + 1) * side / 16f),
                                alpha(role.equals(picked) ? skin.accent() : skin.ink(), role.equals(picked) ? 0x50 : 0x30));
                    }
            g.pose().popPose();
            for (var e : plan.spots.entrySet())
                spotScreen.put(e.getKey(), new float[]{cx - side / 2 + e.getValue()[0] * side, cy - side / 2 + e.getValue()[1] * side});
        } else {
            // A held item that reads face-on (a shield, a book) starts turned that way; turning it by hand is kept across edits of the same type.
            if (!plan.type.equals(shownType)) {
                shownType = plan.type;
                if (!Float.isNaN(plan.yaw)) {
                    viewYaw = plan.yaw;
                    viewPitch = plan.pitch;
                    turning = false;
                }
            }
            if (turning) {
                // Quick ease (most of the way in about a tenth of a second), by wall clock so frame rate does not change it.
                long now = System.nanoTime();
                float k = 1f - (float) Math.exp(-(now - turnNanos) / 1e9 * 22.0);
                turnNanos = now;
                viewYaw += (goalYaw - viewYaw) * k;
                viewPitch += (goalPitch - viewPitch) * k;
                if (Math.abs(goalYaw - viewYaw) < 0.2f && Math.abs(goalPitch - viewPitch) < 0.2f) {
                    viewYaw = goalYaw;
                    viewPitch = goalPitch;
                    turning = false;
                }
            }
            // The same draw the marks tool makes: the marks are read off the geometry this very draw puts on screen.
            plan.draw(g, cx, cy, side, viewYaw, viewPitch);
            for (String role : plan.trace.drawn())
                spotScreen.put(role, plan.markOf(role));
            if (reseat && plan.marked()) {
                reseat = false;
                reseatDue = true;
            }
        }
        updateDims(g, cx, cy, side);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        int half = Math.round(NODE * zoom / 2);
        for (Node n : nodes) {
            if (n.ghost)
                continue;
            int sx = screenX(n.x), sy = screenY(n.y);
            float[] spot = spotScreen.get(n.role);
            boolean bad = faults.stream().anyMatch(f -> f.roles().contains(n.role));
            boolean isPicked = n.role.equals(picked), isHot = hoverNode >= 0 && nodes.get(hoverNode).role.equals(n.role);
            int colour = bad ? skin.warn() : isPicked ? skin.accent() : isHot ? skin.ink() : alpha(skin.ink(), 0x90);
            int fromX = sx + (sx < cx ? half : -half);
            float tx = spot != null ? spot[0] : Mth.clamp(sx, cx - side / 2, cx + side / 2), ty = spot != null ? spot[1] : Mth.clamp(sy, cy - side / 2, cy + side / 2);
            GuiStyle.line(g, fromX, sy, Math.round(tx), Math.round(ty), colour);
            if (spot != null) {
                int r = 3 + (isPicked || isHot ? 1 : 0);
                GuiStyle.ring(g, Math.round(tx), Math.round(ty), r + 1, 1, 0xD0081018); // a dark rim so the mark reads on a light part
                GuiStyle.ring(g, Math.round(tx), Math.round(ty), r, 1, colour | 0xFF000000);
                if (isPicked)
                    g.fill(Math.round(tx) - 1, Math.round(ty) - 1, Math.round(tx) + 2, Math.round(ty) + 2, skin.accent());
            }
        }
        DimLines.Line hot = dragLine;
        if (hot == null && !spinning && !panning && overCanvas(mx, my))
            hot = dims.at(mx, my);
        else if (hot != null)
            for (DimLines.Line l : dims.lines())
                if (l.role.equals(dragLine.role) && l.axis.equals(dragLine.axis))
                    hot = l;
        dims.draw(g, font, skin, hot);
        pinScreen = new float[links.size()][];
        for (int i = 0; i < links.size(); i++) {
            String[] pair = linkWorst[i];
            float[] a = pair == null ? null : spotScreen.get(pair[0]), b = pair == null ? null : spotScreen.get(pair[1]);
            if (a == null || b == null)
                continue;
            float px = (a[0] + b[0]) / 2, py = (a[1] + b[1]) / 2;
            pinScreen[i] = new float[]{px, py};
            float joint = linkValue[i];
            int colour = joint > 1f ? skin.warn() : joint > 0.7f ? skin.accent() : alpha(skin.ink(), 0xC0);
            int r = i == hoverLink ? 4 : 3;
            for (int d = -r; d <= r; d++) {
                int w = r - Math.abs(d);
                g.fill(Math.round(px) - w, Math.round(py) + d, Math.round(px) + w + 1, Math.round(py) + d + 1, colour);
            }
            if (joint > 1f && !still && (int) (time * 0.2f) % 2 == 0)
                GuiStyle.ring(g, Math.round(px), Math.round(py), r + 2, 1, alpha(skin.warn(), 0x90));
        }
        g.pose().popPose();
        if (reseatDue) {
            reseatDue = false;
            callouts();
        }
    }

    /**
     * The picked part's dimension lines for this frame ({@link DimLines}): one per axis that visibly moves the part, with their labels seated
     * clear of the part boxes. Not while a part has no axes, nothing is picked or the picture is not on show.
     */
    private void updateDims(GuiGraphics g, float cx, float cy, float side) {
        String role = sel();
        GearType t = current();
        if (role == null || t == null || plan == null) {
            dims.update(g, t, plan, null, List.of(), null, null, null, cx, cy, side, viewYaw, viewPitch, true);
            return;
        }
        Optional<Material.Located> mat = choice(role);
        dims.update(g, t, plan, role, mat.isEmpty() ? List.of() : axesOf(role), this::designWithAxis, mat.map(Material.Located::id).orElse(null),
                (name, dim) -> axisValue(role, name, partOf(role, mat.get(), shapeOf(role), 1)), cx, cy, side, viewYaw, viewPitch, false);
        for (DimLines.Line l : dims.lines()) {
            String unit = l.dim.unit().isEmpty() ? "" : " " + (I18n.exists("modular.feedback.unit." + l.dim.unit()) ? I18n.get("modular.feedback.unit." + l.dim.unit()) : l.dim.unit());
            String figure = (l.dim.grain() < 1f ? String.format(java.util.Locale.ROOT, "%.2f", l.value) : String.valueOf(Math.round(l.value))) + unit;
            l.label = I18n.get("modular.feedback.axis." + l.axis) + " " + figure;
            l.shortLabel = figure;
        }
        int half = Math.round(NODE * zoom / 2);
        List<int[]> avoid = new ArrayList<>();
        for (Node n : nodes)
            if (!n.ghost)
                avoid.add(new int[]{screenX(n.x) - half - 2, screenY(n.y) - half - 2, 2 * half + 4, 2 * half + 14});
        dims.placeLabels(font, avoid, new int[]{ox + canvas.x() + 1, oy + canvas.y() + 1, canvas.w() - 2, canvas.h() - 2});
    }

    /** The drawing with {@code axis} of {@code role} set to {@code value} and every other choice as it is, for the dimension lines' probes. */
    private Optional<GearBuild> designWithAxis(String role, String axis, float value) {
        String key = role + ":" + axis;
        Float was = axisVals.get(key);
        axisVals.put(key, value);
        try {
            return design(null, null, 0);
        } finally {
            if (was == null)
                axisVals.remove(key);
            else
                axisVals.put(key, was);
        }
    }

    /** The part the picture shows under the pointer: the one owning the sprite texel (a flat picture), or the part whose drawn geometry is frontmost under the pointer (a model). */
    private String imageRoleAt(double mx, double my) {
        if (plan == null || asmEase > 0.5f || picBox[2] <= 0)
            return null;
        if (plan.kind == ExplodedPlan.Kind.FLAT)
            return plan.roleAt((float) ((mx - picBox[0]) / picBox[2]), (float) ((my - picBox[1]) / picBox[2]));
        return plan.partAt(mx, my);
    }

    private boolean overPicture(double mx, double my) {
        return plan != null && asmEase <= 0.5f && picBox[2] > 0 && mx >= picBox[0] && mx < picBox[0] + picBox[2] && my >= picBox[1] && my < picBox[1] + picBox[2];
    }

    /** Where a fault's mark and reason go on screen, or null if it has no part on the canvas. */
    private int[] faultAnchor(Fault f) {
        if (f.roles().isEmpty())
            return null;
        if (plan != null) {
            float[] p = spotScreen.get(f.roles().get(0)), q = f.roles().size() > 1 ? spotScreen.get(f.roles().get(1)) : p;
            if (p != null && q != null)
                return new int[]{Math.round((p[0] + q[0]) / 2), Math.round((p[1] + q[1]) / 2)};
        }
        Integer a = nodeOf.get(f.roles().get(0)), b = f.roles().size() > 1 ? nodeOf.get(f.roles().get(1)) : a;
        if (a == null || b == null)
            return null;
        float wx = (nodes.get(a).x + nodes.get(b).x) / 2, wy = (nodes.get(a).y + nodes.get(b).y) / 2;
        return new int[]{screenX(wx), screenY(wy) + (f.roles().size() > 1 ? 0 : Math.round(NODE * zoom / 2) + 10)};
    }

    /** A link between the edges of two nodes, solid or dashed. */
    private void segment(GuiGraphics g, Node a, Node b, int trim, int th, int colour, boolean dashed, float time, boolean still) {
        float ax = screenX(a.x), ay = screenY(a.y), bx = screenX(b.x), by = screenY(b.y);
        float dx = bx - ax, dy = by - ay, len = Mth.sqrt(dx * dx + dy * dy);
        if (len <= trim * 2)
            return;
        float ux = dx / len, uy = dy / len;
        int x0 = Math.round(ax + ux * trim), y0 = Math.round(ay + uy * trim), x1 = Math.round(bx - ux * trim), y1 = Math.round(by - uy * trim);
        int h = th / 2;
        if (!dashed) {
            if (x0 == x1)
                g.fill(x0 - h, Math.min(y0, y1), x0 - h + th, Math.max(y0, y1) + 1, colour);
            else if (y0 == y1)
                g.fill(Math.min(x0, x1), y0 - h, Math.max(x0, x1) + 1, y0 - h + th, colour);
            else
                for (int o = 0; o < th; o++)
                    GuiStyle.line(g, x0, y0 + o - h, x1, y1 + o - h, colour);
            return;
        }
        int steps = Math.max(1, (int) ((len - trim * 2) / 6));
        int phase = still ? 0 : (int) (time * 0.3f) % 2;
        for (int i = phase; i < steps; i += 2) {
            int sx = x0 + (x1 - x0) * i / steps, sy = y0 + (y1 - y0) * i / steps;
            int ex = x0 + (x1 - x0) * (i + 1) / steps, ey = y0 + (y1 - y0) * (i + 1) / steps;
            for (int o = 0; o < th; o++)
                GuiStyle.line(g, sx, sy + o - h, ex, ey + o - h, colour);
        }
    }

    /** A part or slot, dimmed when a fan is open and it is not part of it, wearing a plus when it has attachments left to fit. */
    private void drawNode(GuiGraphics g, int i, int half, float time, boolean still) {
        Node n = nodes.get(i);
        drawNodeBody(g, i, half, time, still);
        int sx = screenX(n.x), sy = screenY(n.y);
        if (!n.ghost && fannable.contains(n.role)) {
            boolean open = n.role.equals(fanFor);
            g.drawString(font, open ? "-" : "+", sx + half - 5, sy + half - 9, open ? skin.accent() : skin.ink(), false);
        }
        String picked = sel();
        if (!n.ghost && picked != null && !n.role.equals(picked))
            g.fill(sx - half, sy - half, sx + half, sy + half, 0x40101828);
        else if (!n.ghost && n.role.equals(picked) && !still) {
            // a ring closes on the part as it is picked
            float age = time - selectAt;
            if (age >= 0 && age < 7)
                GuiStyle.ring(g, sx, sy, half + Math.round((1f - age / 7f) * 9), 1, alpha(skin.accent(), (int) (0xE0 * (1f - age / 7f))));
        }
        if (!inFan(n))
            g.fill(sx - half - 1, sy - half - 1, sx + half + 1, sy + half + 1, 0xA0101010);
        else if (n.ghost && n.faint)
            g.fill(sx - half, sy - half, sx + half, sy + half, 0x90101010);
    }

    private void drawNodeBody(GuiGraphics g, int i, int half, float time, boolean still) {
        Node n = nodes.get(i);
        int sx = screenX(n.x) + Math.round(shakeDx(n.role) * zoom + appearLeft(n.role) * (n.x < 0 ? -30 : 30) * zoom),
                sy = screenY(n.y) + (still ? 0 : Math.round(Mth.sin(time * 0.07f + i * 1.7f) * 1.2f * zoom));
        if (sx < ox + canvas.x() - half - 20 || sx > ox + canvas.x() + canvas.w() + half + 20 || sy < oy + canvas.y() - half - 20 || sy > oy + canvas.y() + canvas.h() + half + 20)
            return;
        boolean hot = i == hoverNode, picked = !n.ghost && n.role.equals(sel());
        if (n.ghost) {
            Integer pi = nodeOf.get(parentOf.get(n.role));
            if (pi != null)
                segment(g, nodes.get(pi), n, half + 2, 1, alpha(skin.dim(), 0x90), true, time, still);
            int colour = hot ? skin.ink() : skin.dim();
            for (int from = 0; from < 8 * half; from += 8)
                GuiStyle.perimeter(g, sx - half, sy - half, sx + half, sy + half, from, 4, colour);
            if (!n.icon.isEmpty()) {
                pose(g, n.icon, sx, sy, half);
                g.fill(sx - half + 1, sy - half + 1, sx + half, sy + half, alpha(skin.dim(), hot ? 0x50 : 0x90));
            }
            g.drawCenteredString(font, "+", sx, sy - 4, colour);
            if (hot || zoom >= 1.2f)
                nodeLabel(g, roleName(n.role), sx, sy + half + 2, hot ? skin.ink() : skin.dim());
            return;
        }
        skin.plaque(g, sx - half, sy - half, 2 * half, 2 * half);
        Optional<Material.Located> c = choice(n.role);
        int rgb = c.map(l -> MaterialColors.of(l.id())).orElse(0x808080);
        ItemStack icon = icons.getOrDefault(n.role, ItemStack.EMPTY);
        if (icon.isEmpty())
            g.fill(sx - half + 3, sy - half + 3, sx + half - 3, sy + half - 5, 0xFF000000 | rgb);
        else
            pose(g, icon, sx, sy - 1, half, foldScale(n.role));
        g.fill(sx - half + 2, sy + half - 3, sx + half - 2, sy + half - 1, 0xFF000000 | rgb);
        boolean bad = faults.stream().anyMatch(f -> f.roles().contains(n.role));
        if (bad)
            g.renderOutline(sx - half - 1, sy - half - 1, 2 * half + 2, 2 * half + 2, skin.warn());
        else if (picked)
            g.renderOutline(sx - half - 2, sy - half - 2, 2 * half + 4, 2 * half + 4, skin.accent());
        else if (hot)
            g.renderOutline(sx - half - 1, sy - half - 1, 2 * half + 2, 2 * half + 2, skin.ink());
        Float w = trace.get(n.role);
        if (w != null && w > 0.05f)
            g.renderOutline(sx - half - 3, sy - half - 3, 2 * half + 6, 2 * half + 6, alpha(skin.accent(), (int) (0x40 + 0xBF * w)));
        Long flash = flashes.get(n.role);
        if (flash != null && !still) {
            long age = System.currentTimeMillis() - flash;
            if (age < 400)
                GuiStyle.ring(g, sx, sy, half + (int) (age / 20), 1, alpha(0xFF000000 | rgb, (int) (0xC0 * (1 - age / 400f))));
        }
        if ((hot || picked) && keyOf(n.role) != null && removable(keyOf(n.role)))
            g.drawString(font, "x", sx + half - 6, sy - half + 1, hot && hoverCorner ? skin.warn() : skin.dim(), false);
        if (zoom >= 0.7f || hot || picked)
            nodeLabel(g, roleName(n.role), sx, sy + half + 2, picked ? skin.accent() : skin.dim());
    }

    /** Role name under a node, shrunk to fit the node pitch so neighbours' labels never overlap. */
    private void nodeLabel(GuiGraphics g, Component text, int cx, int y, int colour) {
        float room = PITCH * zoom - 4;
        float k = Math.min(1f, room / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(k, k, 1f);
        g.drawString(font, text, -font.width(text) / 2, 0, colour, false);
        g.pose().popPose();
    }

    /** {@code stack} filling a node of half-size {@code half} at (cx, cy). */
    private static void pose(GuiGraphics g, ItemStack stack, int cx, int cy, int half) {
        pose(g, stack, cx, cy, half, 1f);
    }

    private static void pose(GuiGraphics g, ItemStack stack, int cx, int cy, int half, float width) {
        float s = Math.max(0.4f, (2 * half - 8) / 16f);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(s * width, s, 1);
        g.renderItem(stack, -8, -8);
        g.pose().popPose();
    }

    private void drawParts(GuiGraphics g, String role) {
        int x = ox + call.x(), y = oy + call.y();
        skin.inset(g, x, y, call.w(), call.h());
        if (role == null) {
            g.drawWordWrap(font, Component.translatable("gui.feedback.blueprint_table.pick_part"), x + 5, y + 4, call.w() - 10, skin.dim());
            return;
        }
        GearType t = current();
        String mk = matKey(role);
        List<Material.Located> mats = swatches(mk);
        Optional<Material.Located> now = choice(mk);
        boolean single = onlyOne(mk) || !matPage(role);
        if (!single)
            skin.inset(g, x + 4, swatchTop(role) - SEARCH_H + 1, call.w() - 8, SEARCH_H - 3);
        g.drawString(font, roleName(role), x + 5, y + 4, skin.ink(), false);
        String name = materialName(mk);
        if (!hasMaterials(role)) {
            int nw = Math.min(font.width(name), 110);
            fit(g, name, x + call.w() - 5 - nw, y + 4, 110, skin.dim());
        } else {
            // The material's name sits between the part's name and the page tabs.
            int nx = x + 5 + font.width(roleName(role)) + 8, room = x + call.w() - 4 - TABS_W - 4 - nx;
            for (String k : swapKeys)
                room -= font.width(swapLabel(k)) + 10;
            if (room >= 24)
                fit(g, name, nx, y + 4, room, skin.dim());
        }
        int sx = x + 4, sy = swatchTop(role), cols = swatchCols(), rows = swatchRows(role);
        swatchScroll.setMax(swatchMax(role));
        swatchScroll.update();
        float max = swatchScroll.max();
        int shift = swatchScroll.px();
        if (!single)
            g.enableScissor(sx - 2, sy, x + call.w() - 4, sy + rows * SWATCH_PITCH);
        for (int r = single ? 0 : shift / SWATCH_PITCH; r <= (single ? -1 : (shift + rows * SWATCH_PITCH - 1) / SWATCH_PITCH); r++)
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                if (i >= mats.size())
                    break;
                int px = sx + c * SWATCH_PITCH, py = sy + r * SWATCH_PITCH - shift;
                Material.Located l = mats.get(i);
                boolean fits = usable(mk, l);
                ItemStack icon = materialIcon(mk, l);
                if (icon.isEmpty())
                    g.fill(px, py, px + SWATCH, py + SWATCH, 0xFF000000 | MaterialColors.of(l.id()));
                else {
                    g.fill(px, py, px + SWATCH, py + SWATCH, alpha(skin.ink(), 0x14));
                    GuiStyle.spinItem(g, icon, px + SWATCH / 2f, py + SWATCH / 2f, 1f, i == hoverSwatch);
                }
                if (!fits) {
                    g.fill(px, py, px + SWATCH, py + SWATCH, 0xB0202020);
                    g.drawCenteredString(font, "x", px + SWATCH / 2 + 1, py + (SWATCH - 8) / 2 + 1, skin.warn());
                }
                boolean on = now.isPresent() && now.get().id().equals(l.id());
                g.renderOutline(px - (on ? 1 : 0), py - (on ? 1 : 0), SWATCH + (on ? 2 : 0), SWATCH + (on ? 2 : 0),
                        on ? skin.accent() : i == hoverSwatch ? skin.ink() : alpha(skin.ink(), 0x40));
            }
        if (!single) {
            g.disableScissor();
            if (max > 0)
                skin.scrollbar(g, x + call.w() - 4, sy, rows * SWATCH_PITCH, Math.round(max) + rows * SWATCH_PITCH, rows * SWATCH_PITCH, shift);
        }
        if (!matPage(role))
            drawVariants(g, role, sx, now.map(l -> MaterialColors.of(l.id())).orElse(0x808080));
    }

    /** The shape page: what the shape moves in the whole, the head kinds as tabs, then a row per variant with the drawn one open. */
    private void drawVariants(GuiGraphics g, String role, int sx, int rgb) {
        List<PartBenchShaping.Option> options = shapes(role);
        String moves = moves(role);
        if (!moves.isEmpty())
        {
            // The words after the label slide when they are too long, so none is cut off.
            String lead = I18n.get("gui.feedback.blueprint_table.moves") + " ";
            g.drawString(font, lead, sx, oy + call.y() + 16, skin.dim(), false);
            GuiStyle.marquee(g, font, Component.literal(moves), sx + font.width(lead), oy + call.y() + 16, call.w() - 12 - font.width(lead), skin.dim());
        }
        int per = thumbsPerRow(), ty = kindsTop(role);
        if (kindRow(role)) {
            List<net.minecraft.resources.ResourceLocation> ks = kinds(role);
            int sel = kindIndex(role);
            // Keep the drawn kind in view; its variants sit in a box the kind tabs stand on, the drawn kind's tab joined to it.
            if (sel < kindScroll)
                kindScroll = sel;
            else if (sel >= kindScroll + per)
                kindScroll = sel - per + 1;
            kindScroll = Mth.clamp(kindScroll, 0, Math.max(0, ks.size() - per));
            skin.plaque(g, sx - 2, ty + TAB_H, call.w() - 4, listBottom() + 2 - (ty + TAB_H));
            for (int i = 0; i < per && kindScroll + i < ks.size(); i++) {
                int k = kindScroll + i, px = sx + i * THUMB_PITCH;
                skin.plaqueTab(g, px, ty, THUMB, TAB_H, k == sel, k == hoverKind);
                if (!headIcon(g, ks.get(k), "", px + THUMB / 2, ty + TAB_H / 2 + (k == sel ? 0 : 1), rgb))
                    for (PartBenchShaping.Option o : options)
                        if (o.item().equals(ks.get(k))) {
                            thumb(g, o, px, ty - 1, rgb);
                            break;
                        }
            }
            if (kindScroll > 0)
                g.drawString(font, "<", sx - 3, ty + 6, skin.dim(), false);
            if (kindScroll + per < ks.size())
                g.drawString(font, ">", sx + per * THUMB_PITCH - 3, ty + 6, skin.dim(), false);
        }
        g.enableScissor(sx - 1, listTop(role), sx + rowW() + 1, listBottom() + 1);
        for (RowBox b : rowBoxes) {
            // Each row draws inside its own current height, so a row that is growing reveals its text as it opens.
            g.enableScissor(sx - 1, Math.max(b.y(), listTop(role)), sx + rowW() + 1, Math.min(b.y() + b.h(), listBottom() + 1));
            boolean drawn = rowSelected(role, b.idx()), hot = b.idx() == hoverShape;
            skin.row(g, sx, b.y(), rowW(), b.h(), drawn, hot);
            skin.inset(g, sx + 2, b.y() + 1, ROW_BOX, ROW_BOX);
            int cx = sx + 2 + ROW_BOX / 2, cy = b.y() + 1 + ROW_BOX / 2;
            ItemStack icon = variantIcon(role, b.idx());
            if (!icon.isEmpty()) {
                GuiStyle.spinItem(g, icon, cx, cy, 1.3f, drawn || hot);
            } else if (b.idx() >= 0)
                thumb(g, options.get(b.idx()), sx + 3, b.y() + 2, rgb);
            Component name = b.idx() < 0 ? roleName(role) : options.get(b.idx()).label();
            fit(g, name.getString(), sx + ROW_BOX + 6, b.y() + 4, rowW() - ROW_BOX - 10, drawn ? skin.accent() : skin.ink());
            if (b.h() > ROW_PITCH + 1) {
                int ly = b.y() + 14;
                for (net.minecraft.util.FormattedCharSequence line : descLines(role, b.idx())) {
                    g.drawString(font, line, sx + ROW_BOX + 6 + DESC_INDENT, ly, skin.dim(), false);
                    ly += 9;
                }
            }
            g.disableScissor();
        }
        g.disableScissor();
        if (rowScroll.max() > 0)
            skin.scrollbar(g, sx + rowW() + 1, listTop(role), listBottom() - listTop(role), Math.round(rowScroll.max()) + listBottom() - listTop(role), listBottom() - listTop(role), rowScroll.px());
    }

    /**
     * A head kind's own layer sprites (the variant's if it has files, else the standard head), tinted by the material and centred on
     * (cx, cy), as the tool draws it; false when the kind has no layer files, so the caller falls back to the cell thumbnail.
     */
    private boolean headIcon(GuiGraphics g, net.minecraft.resources.ResourceLocation kind, String variant, int cx, int cy, int rgb) {
        Optional<String> file = io.github.soundgoodizerfan.feedback.modular.type.HaftedLayers.kindFile(kind.getPath());
        if (file.isEmpty())
            return false;
        var atlas = net.minecraft.client.Minecraft.getInstance().getModelManager().getAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
        List<net.minecraft.client.renderer.texture.TextureAtlasSprite> cuts = new ArrayList<>(3);
        for (String stem : variant.isEmpty() ? List.of(file.get()) : List.of(file.get() + "_" + variant, file.get())) {
            for (String cut : List.of("_back", "_mid", "_front")) {
                var sp = atlas.getSprite(io.github.soundgoodizerfan.feedback.Feedback.id("item/hafted/head_" + stem + cut));
                if (!sp.contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()))
                    cuts.add(sp);
            }
            if (!cuts.isEmpty())
                break;
        }
        if (cuts.isEmpty())
            return false;
        int x0 = 16, y0 = 16, x1 = -1, y1 = -1;
        for (var sp : cuts)
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++)
                    if (!sp.contents().isTransparent(0, x, y)) {
                        x0 = Math.min(x0, x);
                        y0 = Math.min(y0, y);
                        x1 = Math.max(x1, x);
                        y1 = Math.max(y1, y);
                    }
        if (x1 < 0)
            return false;
        int ox = cx - (x0 + x1 + 1) / 2, oy = cy - (y0 + y1 + 1) / 2;
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f);
        for (var sp : cuts)
            g.blit(ox, oy, 0, 16, 16, sp);
        g.setColor(1f, 1f, 1f, 1f);
        return true;
    }

    /** A shape's thumbnail: one square a cell of stock, as even a grid as it goes, and a mark if it is forged. */
    private void thumb(GuiGraphics g, PartBenchShaping.Option o, int px, int py, int rgb) {
        int n = Math.max(1, o.cells());
        int perRow = n <= 3 ? n : (int) Math.ceil(Math.sqrt(n)), gridRows = (n + perRow - 1) / perRow;
        int cell = Math.max(1, Math.min(3, (THUMB - 4) / Math.max(perRow, gridRows)));
        int ox = px + (THUMB - perRow * cell) / 2, oy = py + (THUMB - gridRows * cell) / 2;
        for (int c = 0; c < n; c++)
            g.fill(ox + c % perRow * cell, oy + c / perRow * cell, ox + (c % perRow + 1) * cell, oy + (c / perRow + 1) * cell, 0xFF000000 | rgb);
        if (o.forged())
            g.fill(px + THUMB - 5, py + 2, px + THUMB - 2, py + 5, skin.accent());
    }

    /** What a figure is; a family with its own line (key {@code .tip.<family>}) reads that instead of the generic tip. */
    private List<Component> figureTip(Fig f) {
        List<Component> out = new ArrayList<>(ModularBlueprintItem.explain(f));
        GearType t = current();
        String key = "modular.feedback.fig." + f.name().toLowerCase(java.util.Locale.ROOT) + ".tip." + (t == null ? "" : t.behaviour());
        if (t != null && I18n.exists(key))
            out.set(1, Component.translatable(key).withStyle(net.minecraft.ChatFormatting.GRAY));
        return out;
    }

    private String label(Fig f) {
        return labels.computeIfAbsent(f, k -> Component.translatable("modular.feedback.fig." + k.name().toLowerCase(java.util.Locale.ROOT))
                .getString().split(",", 2)[0]);
    }

    private float fill(Fig f, float v) {
        float top = f == Fig.JOINT ? 2f : tops[f.ordinal()];
        return top <= 0 ? 0 : Mth.clamp(v / top, 0f, 1f);
    }

    private void drawFigures(GuiGraphics g) {
        int x = ox + res.x(), y = oy + res.y();
        skin.inset(g, x, y, res.w(), res.h());
        if (figures.isEmpty()) {
            int ty = y + 5;
            for (Fault f : faults)
                for (net.minecraft.util.FormattedCharSequence line : font.split(f.reason(), res.w() - 10)) {
                    g.drawString(font, line, x + 5, ty, skin.warn(), false);
                    ty += 10;
                }
            return;
        }
        ModularFigures cur = figures.get();
        int top = y + 5;
        int count = listed.size();
        figScroll = Mth.clamp(figScroll, 0, Math.max(0, count - figRows()));
        boolean shift = net.minecraft.client.gui.screens.Screen.hasShiftDown();
        int cols = figCols(), per = figPerCol(), cw = (res.w() - 4) / cols;
        for (int r = 0; r < figRows() && figScroll + r < count; r++) {
            Row row = listed.get(figScroll + r);
            int ry = top + r % per * ROW_H;
            int xc = ox + res.x() + r / per * cw, bx = xc + 4 + LABEL_W + 4;
            String id = row.id();
            skin.row(g, xc + 2, ry - 1, cw - 7, ROW_H, false, figScroll + r == hoverRow);
            boolean pair = row.use() != null && MagicUses.pair(id);
            if (!pair)
                fit(g, row.fig() != null ? label(row.fig()) : BenchRows.label(row.use()), xc + 5, ry + 1, LABEL_W,
                        id.equals(sortId) ? skin.accent() : sorts(id) ? skin.ink() : skin.dim());
            float v = row.fig() != null ? cur.get(row.fig()) : row.use().value();
            Float was = row.fig() != null ? reference.map(rf -> rf.get(row.fig())).orElse(null) : referenceUses.get(id);
            if (row.use() != null && BenchRows.text(id)) {
                // a word, a rank or a yes/no: printed, with the would-be word in the accent and the arrow when it moved
                Float gv = ghostUseVals.get(id);
                String word = BenchRows.word(row.use());
                int wordW = cw - (bx - xc) - 14;
                boolean differs = gv != null && gv != v;
                String shown = differs ? ghostWord(row.use(), gv) : word;
                // a pair names both its sides ("Ember/Stasis: +1.5"), which the label column is too narrow for: the row is one line
                if (pair)
                    fit(g, MagicUses.pairName(id) + ": " + shown, xc + 5, ry + 1, cw - 20, differs ? skin.accent() : id.equals(sortId) ? skin.accent() : skin.ink());
                else
                    fit(g, shown, bx, ry + 1, wordW, differs ? skin.accent() : skin.ink());
                if (id.equals(traceFor))
                    g.renderOutline(bx - 2, ry, wordW + 2, 9, alpha(skin.accent(), 0xA0));
                if (was != null && was != v)
                    g.drawString(font, v > was ? "\u25B2" : "\u25BC", xc + cw - 13, ry + 1, skin.accent(), false);
                continue;
            }
            if (shift) {
                g.drawString(font, row.fig() != null ? PartPresenter.num(v) : BenchRows.readout(row.use()), bx, ry + 1, skin.ink(), false);
                continue;
            }
            Fn fill = row.fig() != null ? val -> fill(row.fig(), val) : val -> useFill(id, val);
            skin.bar(g, bx, ry + 2, BAR_W, 5, barEase(id, fill.at(v)), row.fig() == Fig.JOINT ? 0.5f : -1f);
            if (was != null) {
                int rx = bx + Math.round(fill.at(was) * BAR_W);
                g.fill(rx, ry, rx + 1, ry + 9, skin.ink());
            }
            for (int p = 0; p < pins.size(); p++)
                if (pins.get(p).draft().type().equals(types.get(type))) {
                    Float pv = row.fig() != null ? Float.valueOf(pins.get(p).figures().get(row.fig())) : pinUsesOf(pins.get(p)).get(id);
                    if (pv == null)
                        continue;
                    int px = bx + Math.round(fill.at(pv) * BAR_W);
                    g.fill(px, ry + 1, px + 2, ry + 8, PIN_COLOURS[p % PIN_COLOURS.length]);
                }
            Float gv = row.fig() != null ? ghost.map(gf -> gf.get(row.fig())).orElse(null) : ghostUseVals.get(id);
            if (gv != null) {
                int gx = bx + Math.round(fill.at(gv) * BAR_W), cx = bx + Math.round(fill.at(v) * BAR_W);
                if (gx != cx)
                    g.fill(Math.min(gx, cx), ry + 3, Math.max(gx, cx), ry + 6, alpha(skin.accent(), 0x90));
                g.fill(gx - 1, ry, gx + 1, ry + 9, skin.accent());
            }
            if (id.equals(traceFor))
                g.renderOutline(bx - 1, ry + 1, BAR_W + 2, 7, alpha(skin.accent(), 0xA0));
            if (was != null) {
                float share = was == 0 ? (v == 0 ? 0 : 1) : (v - was) / Math.abs(was);
                if (Math.abs(share) > 0.01f)
                    g.drawString(font, share > 0 ? "\u25B2" : "\u25BC", xc + cw - 13, ry + 1, skin.accent(), false);
            }
        }
        skin.scrollbar(g, ox + res.x() + res.w() - 4, top, per * ROW_H, count, figRows(), figScroll);
        // the parts that changed a hovered row, found once per row
        String hf = hoverRow >= 0 ? listed.get(hoverRow).id() : null;
        if (!java.util.Objects.equals(hf, traceFor)) {
            traceFor = hf;
            traceParts(hf);
        }
    }

    /** A bar's shown fill, settling on the figure instead of jumping to it. */
    private float barEase(String id, float target) {
        float now = barShown.getOrDefault(id, target);
        now = ClientSettings.reduceMotion() || Math.abs(target - now) < 0.004f ? target : now + (target - now) * 0.22f;
        barShown.put(id, now);
        return now;
    }

    private interface Fn {
        float at(float v);
    }

    /** What share of a full bar {@code v} is for use {@code id}: against a fixed whole where the id has one, else the first drawing's scale. */
    private float useFill(String id, float v) {
        float top = BenchRows.fixedTop(id);
        if (Float.isNaN(top))
            top = useTops.getOrDefault(id, 0f);
        return top <= 0 || Float.isNaN(v) ? 0 : Mth.clamp(v / top, 0f, 1f);
    }

    /** The values of a list of uses, by id. */
    private static Map<String, Float> useValues(List<BenchUses.Use> list) {
        Map<String, Float> out = new HashMap<>();
        for (BenchUses.Use u : list)
            if (!Float.isNaN(u.value()))
                out.putIfAbsent(u.id(), u.value());
        return out;
    }

    /** What a pinned draft's lines were, worked out once per edit. */
    private Map<String, Float> pinUsesOf(Pin pin) {
        return pinUses.computeIfAbsent(pin, k -> {
            GearType pt = GearData.known().any(pin.design().type());
            return pt == null ? Map.of() : useValues(BenchUses.of(pin.design(), pt));
        });
    }

    /** The word a would-be value of a text row reads as. */
    private static String ghostWord(BenchUses.Use u, float value) {
        return BenchRows.word(new BenchUses.Use(u.id(), u.line(), value));
    }

    /** Which parts, changed from the first drawing, moved the row {@code id} (a figure or a use): each put back alone and the value compared (cached per drawing). */
    private void traceParts(String id) {
        trace.clear();
        if (id == null || figures.isEmpty() || baked.isEmpty() || referenceDesign.isEmpty())
            return;
        Fig fig = ModularMeasures.fig(id).orElse(null);
        if (fig != null && ablation == null) {
            ablation = new HashMap<>();
            int tried = 0;
            for (var socket : baked.get().sockets().entrySet()) {
                GearBuild.Fill p = socket.getValue().get(0);
                GearBuild.Fill was = referenceDesign.get().fill(socket.getKey());
                if (was == null || was.equals(p) || ++tried > 6)
                    continue;
                ToolDesigns.predict(baked.get().with(socket.getKey(), List.of(was)), GearData.known(), ClientMaterials.get()).ifPresent(f -> ablation.put(socket.getKey(), f));
            }
        }
        if (fig == null && ablationUses == null) {
            ablationUses = new HashMap<>();
            int tried = 0;
            for (var socket : baked.get().sockets().entrySet()) {
                GearBuild.Fill p = socket.getValue().get(0);
                GearBuild.Fill was = referenceDesign.get().fill(socket.getKey());
                if (was == null || was.equals(p) || ++tried > 6)
                    continue;
                ablationUses.put(socket.getKey(), useValues(BenchUses.of(baked.get().with(socket.getKey(), List.of(was)), current())));
            }
        }
        float now = 0;
        if (fig != null)
            now = figures.get().get(fig);
        else {
            Float cur = useValues(allUses).get(id);
            if (cur == null)
                return;
            now = cur;
        }
        float max = 0;
        if (fig != null)
            for (Map.Entry<String, ModularFigures> e : ablation.entrySet()) {
                float d = Math.abs(now - e.getValue().get(fig));
                trace.put(e.getKey(), d);
                max = Math.max(max, d);
            }
        else
            for (Map.Entry<String, Map<String, Float>> e : ablationUses.entrySet()) {
                Float was = e.getValue().get(id);
                float d = Math.abs(now - (was == null ? 0 : was));
                trace.put(e.getKey(), d);
                max = Math.max(max, d);
            }
        if (max <= 0) {
            trace.clear();
            return;
        }
        float m = max;
        trace.replaceAll((k, d) -> d / m);
    }

    private void fit(GuiGraphics g, String s, int x, int y, int w, int colour) {
        g.drawString(font, font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "...", x, y, colour, false);
    }

    /** Hovering says what a thing is: a part, a swatch, a figure, a chip, a fault, a type. */
    public void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (typeGrid.active())
            return;
        List<Component> lines = hoverLines(mouseX, mouseY);
        if (lines != null && !lines.isEmpty())
            g.renderTooltip(font, lines.stream().flatMap(c -> font.split(c, 190).stream()).toList(), mouseX, mouseY);
    }

    private List<Component> hoverLines(int mx, int my) {
        GearType t = current();
        if (t == null)
            return null;
        if (in(mx, my, ox + searchBtn.x(), oy + searchBtn.y(), searchBtn.w(), searchBtn.h()))
            return List.of(Component.translatable("gui.feedback.blueprint_table.search"));
        if (in(mx, my, ox + pinBtn.x(), oy + pinBtn.y(), pinBtn.w(), pinBtn.h()))
            return List.of(Component.translatable("gui.feedback.blueprint_table.pin.tip"));
        if (in(mx, my, ox + pinsArea.x(), oy + pinsArea.y(), pins.size() * 16, BAR_H))
            return List.of(Component.translatable("gui.feedback.blueprint_table.unpin"));
        if (hoverFault >= 0)
            return List.of(faults.get(hoverFault).reason());
        if (hoverChip >= 0)
            return List.of(modifiers.get(hoverChip).line());
        if (hoverLink >= 0 && hoverNode < 0 && linkWorst[hoverLink] != null) {
            String[] pair = linkWorst[hoverLink];
            return List.of(Component.translatable("gui.feedback.blueprint_table.joint", roleName(pair[0]), roleName(pair[1]),
                    Math.round(linkValue[hoverLink] * 100)));
        }
        if (hoverNode >= 0 || hoverSpine >= 0) {
            Node n = hoverNode >= 0 ? nodes.get(hoverNode) : spineRows.get(hoverSpine);
            if (n.ghost) {
                List<Component> out = new ArrayList<>(roleTip(n.role));
                out.set(0, Component.translatable("gui.feedback.blueprint_table.add_tip", roleName(n.role)));
                if (n.faint)
                    out.add(Component.translatable("gui.feedback.blueprint_table.conflict").withStyle(net.minecraft.ChatFormatting.RED));
                return out;
            }
            if (hoverCorner && keyOf(n.role) != null && removable(keyOf(n.role)))
                return List.of(Component.translatable("gui.feedback.blueprint_table.remove"));
            List<Component> out = new ArrayList<>(roleTip(n.role));
            out.add(Component.literal(materialName(n.role)));
            for (Fault f : faults)
                if (f.roles().contains(n.role))
                    out.add(f.reason());
            return out;
        }
        if (hoverSwatch >= 0 && sel() != null)
        {
            Material.Located l = swatches(matKey(sel())).get(hoverSwatch);
            List<Component> card = new ArrayList<>();
            card.add(materialLabel(l));
            l.material().kind().ifPresent(k -> card.add(Component.literal(k.name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.GRAY)));
            if (!usable(matKey(sel()), l)) {
                card.add(Component.translatable("gui.feedback.blueprint_table.unfit").withStyle(net.minecraft.ChatFormatting.RED));
                return card;
            }
            // What the whole design would do with it: the figures it moves, most first.
            if (ghost.isPresent() && figures.isPresent()) {
                Map<Fig, Float> change = new HashMap<>();
                for (Fig f : shown) {
                    float now = figures.get().get(f), then = ghost.get().get(f);
                    float rel = (then - now) / Math.max(1e-6f, Math.max(Math.abs(now), Math.abs(then)));
                    if (Math.abs(rel) > 0.02f)
                        change.put(f, rel);
                }
                change.entrySet().stream().sorted((a, b) -> Float.compare(Math.abs(b.getValue()), Math.abs(a.getValue()))).limit(6)
                        .forEach(e -> card.add(Component.literal((e.getValue() > 0 ? "\u25B2 " : "\u25BC ") + label(e.getKey()))
                                .withStyle(e.getValue() > 0 ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED)));
            }
            return card;
        }
        if (hoverKind >= 0 && sel() != null) {
            net.minecraft.resources.ResourceLocation k = kinds(sel()).get(hoverKind);
            return List.of(Component.translatable("item." + k.getNamespace() + "." + k.getPath()));
        }
        if (hoverShape >= 0 && sel() != null && (hoverShape != shapeIndex(sel()) || shapeShut || fullDesc(sel(), hoverShape).size() > descLines(sel(), hoverShape).size()))
            return PartPresenter.describe(shapes(sel()).get(hoverShape));
        if (hoverRow >= 0 && hoverRow < listed.size()) {
            Row row = listed.get(hoverRow);
            if (row.use() != null) {
                List<Component> out = new ArrayList<>();
                out.add(row.use().line());
                out.addAll(row.use().tip());
                out.add(Component.translatable("gui.feedback.blueprint_table.rows.hint").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                return out;
            }
            Fig f = row.fig();
            List<Component> out = figureTip(f);
            if (net.minecraft.client.gui.screens.Screen.hasShiftDown() && reference.isPresent() && figures.isPresent())
                out.add(FigureCompare.line(f, reference.get().get(f), figures.get().get(f)));
            else
                out.add(Component.translatable("gui.feedback.blueprint_table.rows.hint").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            return out;
        }
        return null;
    }
}
