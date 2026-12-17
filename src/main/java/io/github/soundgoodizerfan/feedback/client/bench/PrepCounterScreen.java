// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.FolderTabs;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.gui.ToolCursor;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.bench.Station;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.DishZones;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepRecipe;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Prep Table's counter ({@code docs/gui/gui_bench.md}): one hands-on screen in the blueprint table's family. A tool strip
 * (the knife, hands, ladle and pinch) turns the pointer into the tool; the board holds up to six pieces of food, laid there by dragging from the
 * tray of foods the player carries; a container zone holds the centre slot, the foods plated to it and the roles they fill; a serve plaque
 * lights when the plate makes a dish; and a live sheet beside the counter says, in words, what the dish is so far. The server decides every move
 * ({@link PrepCounter}, by menu buttons); the screen sends intents and draws what the menu holds.
 *
 * <p>While a piece lies on the board its grade stays hidden: the board, the sheet and the piece's tooltip say how finely it is cut and that it
 * was kneaded, never how well. The grade comes out when the piece goes back to the inventory (the server says it then) or when the dish is served
 * ({@link PrepReveal}).
 *
 * <p>Input: the pointer drags pieces while no tool is held (left drag moves a stack, right drag one item). A drag lives only between a press
 * and its release, on this screen, with a snapshot of its source; a resize, a tab change, a close, the cursor picking something up or the
 * source changing cancels it, so nothing is ever left half-moved. Esc puts down a tool, before it closes anything.
 */
public final class PrepCounterScreen extends SkinnedScreen<PartBenchMenu> {

    // The layout, in panel pixels (the panel is PartBenchMenu.W x H = 360 x 272). docs/gui/gui_bench.md has the table.
    static final int STRIP_X = 8, STRIP_Y = 16, TOOL_W = 24, TOOL_H = 16, TOOL_GAP = 2;
    static final int BOARD_X = 8, BOARD_Y = 36, BOARD_W = 152, BOARD_H = 100;
    static final int CELL_X = 3, CELL_Y = 4, CELL_W = 46, CELL_H = 44, CELL_DX = 50, CELL_DY = 48, COLS = 3;
    static final int ZONE_X = 166, ZONE_Y = 36, ZONE_W = 92, ZONE_H = 100;
    static final int TYPE_X = 170, TYPE_Y = 40, TYPE_W = 84, TYPE_H = 14;
    static final int CENTRE_X = 204, CENTRE_PART_Y = 58, CENTRE_STOCK_Y = 78;
    /** The plate map: the container's zones ({@link DishZones}) drawn in an 84 x 56 box under the centre slot. */
    static final int MAP_X = 170, MAP_Y = 78;
    static final int SHEET_X = 264, SHEET_Y = 16, SHEET_W = 88, SHEET_H = 112, SHEET_ROWS = 10;
    static final int TRAY_X = 8, TRAY_Y = 144, TRAY_W = 240, TRAY_H = 22, TRAY_CELLS = 13, TRAY_DX = 18;
    static final int SLOT_Y = 142, KNIFE_X = 264, SEASON_X = 286, CARD_X = 308;
    static final int SERVE_X = 8, SERVE_Y = 196, SERVE_W = 84, SERVE_H = 20;
    /** The play area the cut takes over: the board and the container zone together (below the strip). */
    static final int SCENE_X = 8, SCENE_Y = 36, SCENE_W = 250, SCENE_H = 100;

    private enum Tool { NONE, KNIFE, HANDS, LADLE, PINCH }

    /** A drag in flight: from a tray food (menu slot {@code from}) or a board piece (cell {@code from}). */
    private static final class Drag {
        final boolean tray;
        final int from, button;
        final boolean one;
        final ItemStack shown, snapshot;
        /** For a piece: the roles it could fill on the plate (empty when none, or when there is no container); a zone must take one. */
        final Set<String> roles;
        boolean moved;

        Drag(boolean tray, int from, int button, ItemStack shown, ItemStack snapshot, Set<String> roles) {
            this.tray = tray;
            this.from = from;
            this.button = button;
            this.one = tray && button == 1;
            this.shown = shown;
            this.snapshot = snapshot;
            this.roles = roles;
        }
    }

    private final Station st = Station.PREP;
    private final PrepCutPanel cut = new PrepCutPanel(this);
    private final KneadPanel knead = new KneadPanel(this);
    private final PourPanel pour = new PourPanel(this);
    private final PrepReveal reveal = new PrepReveal();
    private final RecipePanel blueprint;
    private final BenchFan fan = new BenchFan();
    private final Button[] toolButtons = new Button[4];
    private Button serveButton, printButton, cardButton;
    private AbstractWidget typePicker;
    private float partial;

    private Tool tool = Tool.NONE;
    private Drag drag;
    private double dragX, dragY;
    private int lastTab = -1;

    // What the screen has worked out from the menu, rebuilt when the contents change.
    private int readKey = Integer.MIN_VALUE;
    private List<Integer> tray = List.of();
    private int trayScroll;
    private DishZones zones = DishZones.NONE;
    private float[] warmth = new float[ModularAssembly.DISH_SLOTS];
    private List<Component> missing = List.of();
    private List<FormattedCharSequence> sheet = List.of();
    private int[] sheetColours = new int[0];
    private int sheetScroll;
    private List<PartBenchShaping.Option> options = List.of();
    private final Map<Integer, Component> whyNot = new java.util.HashMap<>();

    // Serving: the plate as it was when Serve was pressed (the server empties it), and the dish count that tells the reveal to play.
    private List<ItemStack> platedAtServe = List.of();
    private int servePendingTicks, lastServed;

    /** The next step of the written recipe in the paper slot that the counter has not reached, or null. */
    private PrepRecipe.Step replay;

    private float shakeAt = Float.NEGATIVE_INFINITY;
    private Slot centre;

    public PrepCounterScreen(PartBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.valueOf(Station.PREP.skin()));
        imageWidth = PartBenchMenu.W;
        imageHeight = PartBenchMenu.H;
        titleLabelX = 10;
        titleLabelY = 5;
        inventoryLabelX = PartBenchMenu.INV_X;
        inventoryLabelY = PartBenchMenu.INV_Y - 11;
        blueprint = new RecipePanel(menu, skin);
        lastServed = menu.served();
    }

    // What the cut panel may ask of the screen.
    PartBenchMenu menu() {
        return menu;
    }

    net.minecraft.client.gui.Font font() {
        return font;
    }

    float partial() {
        return partial;
    }

    net.minecraft.world.level.Level level() {
        return Minecraft.getInstance().level;
    }

    int sceneX() {
        return leftPos + SCENE_X;
    }

    int sceneY() {
        return topPos + SCENE_Y;
    }

    int sceneW() {
        return SCENE_W;
    }

    int sceneH() {
        return SCENE_H;
    }

    /** The hand game being played (the cut or the knead on a board piece, the finish on the centre dish), or null. */
    private PiecePanel playing() {
        return cut.busy() ? cut : knead.busy() ? knead : pour.busy() ? pour : null;
    }

    /** The cell being worked, or -1. */
    private int playingPiece() {
        PiecePanel p = playing();
        return p == null ? -1 : p.piece();
    }

    private void closePanels() {
        cut.close();
        knead.close();
        pour.close();
    }

    private void press(int id) {
        if (Minecraft.getInstance().gameMode != null)
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    /** The piece as the counter draws it and names it: no stamped name and no work components, so neither can give a grade away. */
    static ItemStack clean(ItemStack stack) {
        ItemStack c = stack.copyWithCount(Math.max(1, stack.getCount()));
        c.remove(DataComponents.ITEM_NAME);
        c.remove(FDataComponents.FOOD_CUT.get());
        c.remove(FDataComponents.FOOD_KNEAD.get());
        return c;
    }

    // --- set up ------------------------------------------------------------------------------

    @Override
    protected void init() {
        super.init();
        // A resize rebuilds everything: nothing in flight survives it (the server is told to let go of a cut).
        cancelDrag();
        closePanels();
        folderTabs(st.tabs().stream().map(t -> new FolderTabs.Def(Component.translatable(t.key()))).toList(), menu::tab,
                i -> press(PartBenchMenu.BTN_TAB + i));
        Tool[] order = {Tool.KNIFE, Tool.HANDS, Tool.LADLE, Tool.PINCH};
        for (int i = 0; i < order.length; i++) {
            Tool t = order[i];
            toolButtons[i] = addRenderableWidget(GuiStyle.button(skin, Component.empty(), b -> pickTool(t),
                    leftPos + STRIP_X + i * (TOOL_W + TOOL_GAP), topPos + STRIP_Y, TOOL_W, TOOL_H));
        }
        serveButton = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.prep_counter.serve"), b -> serve(),
                leftPos + SERVE_X, topPos + SERVE_Y, SERVE_W, SERVE_H, skin::click));
        typePicker = addRenderableWidget(GuiStyle.stepper(skin, leftPos + TYPE_X, topPos + TYPE_Y, TYPE_W, TYPE_H, "<", ">", this::typeName, d -> {
            List<Integer> ok = menu.pickableTypes(level());
            if (ok.isEmpty())
                return;
            int at = Math.max(0, ok.indexOf(menu.typePicked(level())));
            press(PartBenchMenu.BTN_TYPE + ok.get(Math.floorMod(at + d, ok.size())));
        }, true, null));
        printButton = addRenderableWidget(blueprint.printButton(leftPos, topPos));
        cardButton = addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.recipe.write_card"), b -> {
            skin.cue(GuiSkin.Cue.FINISH);
            press(PartBenchMenu.BTN_WRITE_CARD);
        }, leftPos + PartBenchMenu.INV_X - 70, topPos + PartBenchMenu.PAPER_Y - 4, 64, 16));
        placeSlots();
        readKey = Integer.MIN_VALUE;
        updateWidgets();
    }

    /** The menu's slots are laid out for the old bench; the counter puts the ones it uses where its own layout wants them. */
    private void placeSlots() {
        move(menu.getSlot(PartBenchMenu.HAMMER), KNIFE_X, SLOT_Y);
        move(menu.getSlot(PartBenchMenu.PLAN), SEASON_X, SLOT_Y);
        move(menu.getSlot(PartBenchMenu.EXTRA + 1), CARD_X, SLOT_Y);
        move(menu.getSlot(PartBenchMenu.OUT), -1000, -1000);
    }

    private static void move(Slot s, int x, int y) {
        s.x = x;
        s.y = y;
    }

    private Slot centreSlot() {
        if (centre == null)
            for (Slot s : menu.slots)
                if (s.getContainerSlot() == io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity.TOOL) {
                    centre = s;
                    break;
                }
        return centre;
    }

    /** The centre slot sits at the zone's middle while stock is being shaped (the choices fan round it), and up at the top once a container is in. */
    private void seatCentre() {
        PartBenchMenu.Centre c = menu.centre(level());
        boolean up = c == PartBenchMenu.Centre.PART || c == PartBenchMenu.Centre.TOOL;
        move(centreSlot(), CENTRE_X, up ? CENTRE_PART_Y : CENTRE_STOCK_Y);
    }

    /** Parks the main inventory's slots off screen while the Recipe tab's board is up (the hotbar's row stays, under the board), and puts them back after. */
    private void seatInventory() {
        boolean away = drafting();
        for (Slot s : menu.slots) {
            if (!(s.container instanceof Inventory))
                continue;
            int i = s.getContainerSlot();
            if (i < 9 || i > 35)
                continue;
            s.x = away ? -1000 : PartBenchMenu.INV_X + (i - 9) % 9 * 18;
            s.y = away ? -1000 : PartBenchMenu.INV_Y + (i - 9) / 9 * 18;
        }
    }

    private boolean drafting() {
        return blueprint.active();
    }

    private String typeName() {
        var level = level();
        List<ResourceLocation> types = level == null ? List.of() : menu.dishTypes(level);
        return types.isEmpty() ? "" : PartPresenter.name(types.get(menu.typePicked(level))).getString();
    }

    private void pickTool(Tool t) {
        if (t == Tool.KNIFE && !menu.hasHammer()) {
            skin.cue(GuiSkin.Cue.REJECT);
            shakeAt = GuiStyle.time();
            return;
        }
        Component why = t == Tool.LADLE || t == Tool.PINCH ? finishWhy(t) : null;
        if (why != null) {
            refuse(why);
            return;
        }
        tool = tool == t ? Tool.NONE : t;
        skin.cue(GuiSkin.Cue.STAGE);
        Feedback.LOGGER.debug("prep counter: tool {}", tool);
    }

    /**
     * Why {@code t} (the ladle or the pinch) cannot finish a dish now, or null when it can: no finished dish in the centre, the dish already finished,
     * no seasoning, or the seasoning is the other tool's (a liquid is poured with the ladle; a powder or a vegetal one goes on with the pinch).
     */
    private Component finishWhy(Tool t) {
        var level = level();
        ItemStack dish = menu.work();
        if (!PartBenchMenu.isDish(dish))
            return Component.translatable("gui.feedback.prep_counter.finish.no_dish");
        if (PartBenchMenu.finished(level, dish))
            return Component.translatable("gui.feedback.prep_counter.finish.done");
        if (!PartBenchMenu.isSeasoning(level, menu.season()))
            return Component.translatable("gui.feedback.prep_counter.finish.no_seasoning");
        var what = io.github.soundgoodizerfan.feedback.process.Material.find(ClientMaterials.on(level), menu.season());
        boolean liquid = what.isPresent() && io.github.soundgoodizerfan.feedback.modular.prep.PrepWork.mode(what.get().material()) == io.github.soundgoodizerfan.feedback.modular.prep.PrepWork.POUR;
        if (t == Tool.LADLE && !liquid)
            return Component.translatable("gui.feedback.prep_counter.finish.use_pinch");
        if (t == Tool.PINCH && liquid)
            return Component.translatable("gui.feedback.prep_counter.finish.use_ladle");
        return null;
    }

    /** The finish was let go: the dish is judged under the cloth over its zone, and the tool goes down (the dish is finished). */
    void finishDone(int mode, float strength) {
        tool = Tool.NONE;
        reveal.startPour(io.github.soundgoodizerfan.feedback.modular.prep.PrepWork.pourClass(strength), PartBenchMenu.finishName(mode, strength));
    }

    private void serve() {
        if (!menu.canServe()) {
            skin.cue(GuiSkin.Cue.REJECT);
            shakeAt = GuiStyle.time();
            say(serveWhy());
            return;
        }
        List<ItemStack> plated = new ArrayList<>();
        for (ItemStack s : menu.assembly())
            if (!s.isEmpty())
                plated.add(s.copy());
        platedAtServe = plated;
        servePendingTicks = 60;
        Feedback.LOGGER.debug("prep counter: serve pressed with {} plated foods", plated.size());
        press(PartBenchMenu.BTN_SERVE);
    }

    // --- tick ----------------------------------------------------------------------------------

    @Override
    protected void containerTick() {
        super.containerTick();
        if (level() == null)
            return;
        if (lastTab != menu.tab()) {
            // A new tab starts clean: no tool, nothing in the hand, no game running.
            lastTab = menu.tab();
            cancelDrag();
            closePanels();
            tool = Tool.NONE;
        }
        if (options.isEmpty() || readKey == Integer.MIN_VALUE)
            options = PartBenchShaping.options(menu.shapes(level()));
        read();
        cut.tick();
        knead.tick();
        pour.tick();
        reveal.tick();
        menu.setScene(playing() != null);
        seatInventory();
        seatCentre();
        if (tool == Tool.KNIFE && !menu.hasHammer())
            tool = Tool.NONE;
        // The cut is on a piece: if that piece is gone, or the cursor took something, let go.
        PiecePanel play = playing();
        if (play != null && (play.piece() >= 0 && menu.piece(play.piece()).isEmpty() || !menu.getCarried().isEmpty()))
            play.close();
        if (drag != null && !dragStillGood())
            cancelDrag();
        if (blueprintOpen())
            blueprint.tick();
        // The server counted a dish: play the reveal over the plate as it was.
        int served = menu.served();
        if (served != lastServed) {
            lastServed = served;
            if (servePendingTicks > 0 && PrepReveal.worth(platedAtServe))
                reveal.start(platedAtServe);
            servePendingTicks = 0;
        } else if (servePendingTicks > 0 && --servePendingTicks == 0)
            platedAtServe = List.of();
        updateWidgets();
    }

    private boolean blueprintOpen() {
        return drafting();
    }

    private void updateWidgets() {
        if (serveButton == null || level() == null)
            return;
        boolean drafting = drafting(), busy = playing() != null;
        for (Button b : toolButtons)
            b.visible = !drafting;
        toolButtons[0].active = menu.hasHammer() && !busy;
        toolButtons[1].active = !busy;
        toolButtons[2].active = toolButtons[3].active = !busy;
        serveButton.visible = !drafting;
        serveButton.active = menu.canServe() && !busy && !reveal.active();
        typePicker.visible = !drafting && !busy && menu.mode() == PartBenchMenu.MODE_ASSEMBLE;
        printButton.visible = drafting;
        cardButton.visible = drafting;
    }

    /** Rebuild what is derived from the menu when its contents change: the tray, the roles, the sheet and the shape choices. */
    private void read() {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < menu.slots.size(); i++)
            all.add(menu.getSlot(i).getItem());
        int key = Objects.hash(menu.mode(), menu.tab(), menu.typePicked(level()), PartBenchMenu.contentsHash(all), GearData.generation(),
                ClientMaterials.get().size(), menu.treatiseMask(level()), menu.canServe(), menu.hasHammer(), nameHidden());
        if (key == readKey)
            return;
        readKey = key;
        buildTray();
        buildPlate();
        ItemStack paper = menu.paper();
        replay = paper.is(io.github.soundgoodizerfan.feedback.registry.FModular.BLUEPRINT.get())
                ? PrepGhost.next(menu, level(), paper.getOrDefault(FDataComponents.PREP_RECIPE.get(), PrepRecipe.EMPTY)) : null;
        buildSheet();
        buildFan();
        sheetScroll = Mth.clamp(sheetScroll, 0, Math.max(0, sheet.size() - SHEET_ROWS));
        trayScroll = Mth.clamp(trayScroll, 0, Math.max(0, tray.size() - TRAY_CELLS));
    }

    private void buildTray() {
        List<Integer> out = new ArrayList<>();
        for (int s = menu.inv(); s < menu.slots.size(); s++)
            if (PrepCounter.laysDown(level(), menu.getSlot(s).getItem()))
                out.add(s);
        tray = out;
    }

    private GearType pickedType() {
        Map<ResourceLocation, GearType> types = menu.assemblyTypes(level());
        return types.isEmpty() ? null : types.values().iterator().next();
    }

    /**
     * The plate as it lies: the picked type's zones, what each plated piece will be warmed to by its neighbours, and which roles still need a food
     * (the container is the centre slot, the finish is poured on later). Each plated piece takes the first of the roles its zone takes that still
     * has room, as the server's search would place it.
     */
    private void buildPlate() {
        zones = DishZones.NONE;
        missing = List.of();
        java.util.Arrays.fill(warmth, ThermalTuning.AMBIENT_TU.value());
        GearType type = pickedType();
        if (type == null || menu.centre(level()) != PartBenchMenu.Centre.PART)
            return;
        zones = menu.zones(level());
        var materials = ClientMaterials.on(level());
        var data = GearData.on(level());
        var types = menu.assemblyTypes(level());
        String finish = DishBake.finish(type);
        Map<String, Integer> filled = new java.util.LinkedHashMap<>();
        List<ItemStack> parts = menu.parts();
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet())
            if (!e.getKey().equals(finish) && !e.getKey().equals("container"))
                filled.put(e.getKey(), 0);
        List<ItemStack> asm = menu.assembly();
        for (int k = 0; k < asm.size(); k++) {
            if (asm.get(k).isEmpty())
                continue;
            List<ItemStack> others = new ArrayList<>(parts);
            others.remove(asm.get(k));
            Set<String> can = new java.util.LinkedHashSet<>(ModularAssembly.rolesFor(others, asm.get(k), materials, data, types));
            if (zones.any() && k < zones.count())
                can.retainAll(zones.cells().get(k).roles());
            for (String r : filled.keySet())
                if (can.contains(r) && filled.get(r) < type.sockets().get(r).max()) {
                    filled.merge(r, 1, Integer::sum);
                    break;
                }
        }
        List<Component> need = new ArrayList<>();
        for (Map.Entry<String, Integer> e : filled.entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            if (!socket.optional() && e.getValue() < socket.min())
                need.add(Component.translatable("modular.feedback.role." + e.getKey()));
        }
        missing = need;
        if (zones.any()) {
            // Warmth walks the touching pairs, as the dish will when it is made.
            List<Integer> at = new ArrayList<>();
            List<Float> heat = new ArrayList<>();
            for (int k = 0; k < asm.size() && k < zones.count(); k++)
                if (!asm.get(k).isEmpty()) {
                    at.add(k);
                    var st = asm.get(k).get(FDataComponents.FOOD_STATE.get());
                    heat.add(st == null ? ThermalTuning.AMBIENT_TU.value() : st.tempTu());
                }
            int[] zone = at.stream().mapToInt(Integer::intValue).toArray();
            float[] values = new float[zone.length];
            for (int i = 0; i < values.length; i++)
                values[i] = heat.get(i);
            float[] after = DishZones.exchange(values, zones.pairs(zone, new boolean[zone.length], rolledNow()), ModularTuning.MIGRATION);
            for (int i = 0; i < zone.length; i++)
                warmth[zone[i]] = after[i];
        }
    }

    /** Whether the container in the centre folds the zones together (a wrap rolled up). */
    private boolean rolledNow() {
        var fill = menu.centreStack().get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
        if (fill == null)
            return false;
        String laid = menu.centreStack().getOrDefault(FDataComponents.FOOD_SHAPE.get(), "");
        return zones.rolledBy(laid.isEmpty() ? fill.variant() : laid);
    }

    /** Whether the dish's name is still under the cloth: from the serve being sent until the cloth lifts. */
    private boolean nameHidden() {
        return reveal.covered() || servePendingTicks > 0 && PrepReveal.worth(platedAtServe);
    }

    /** The live sheet: the dish so far, its pieces with their work, and what is missing. Words only; a piece's grade is not among them. */
    private void buildSheet() {
        List<FormattedCharSequence> lines = new ArrayList<>();
        List<Integer> colours = new ArrayList<>();
        PartBenchMenu.Centre c = menu.centre(level());
        GearType type = pickedType();
        if (c == PartBenchMenu.Centre.TOOL) {
            add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.made"), skin.accent());
            // Under the cloth the dish has no name yet.
            if (nameHidden())
                add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.judging"), skin.dim());
            else
                add(lines, colours, menu.centreStack().copyWithCount(1).getHoverName(), skin.ink());
        } else if (c == PartBenchMenu.Centre.PART && type != null) {
            List<ResourceLocation> ids = menu.dishTypes(level());
            add(lines, colours, PartPresenter.name(ids.get(menu.typePicked(level()))), skin.accent());
            add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.on_plate"), skin.dim());
            boolean any = false;
            for (ItemStack s : menu.assembly())
                if (!s.isEmpty()) {
                    any = true;
                    add(lines, colours, pieceLine(s), skin.ink());
                }
            if (!any)
                add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.nothing"), skin.dim());
            if (!menu.hasHammer())
                add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.need_knife"), skin.warn());
            if (!missing.isEmpty()) {
                add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.missing"), skin.dim());
                add(lines, colours, join(missing), skin.warn());
            } else if (any && menu.canServe())
                add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.ready"), skin.accent());
        } else
            add(lines, colours, Component.translatable("gui.feedback.prep_counter.sheet.no_container"), skin.dim());
        sheet = lines;
        sheetColours = colours.stream().mapToInt(Integer::intValue).toArray();
    }

    private void add(List<FormattedCharSequence> lines, List<Integer> colours, Component text, int colour) {
        for (FormattedCharSequence l : font.split(text, SHEET_W - 12)) {
            lines.add(l);
            colours.add(colour);
        }
    }

    private static Component join(List<Component> parts) {
        var out = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0)
                out.append(", ");
            out.append(parts.get(i));
        }
        return out;
    }

    /** "Potato (sliced)": the plain name and the work done, never how well. */
    private Component pieceLine(ItemStack s) {
        Component work = work(s);
        var out = Component.empty().append(clean(s).getHoverName());
        if (work != null)
            out.append(" (").append(work).append(")");
        return out;
    }

    /** How a piece was worked, as words that do not give its grade away: the cut's fineness, and "kneaded"; null for a piece nobody worked. */
    private static Component work(ItemStack s) {
        FoodCut cut = s.get(FDataComponents.FOOD_CUT.get());
        FoodKnead knead = s.get(FDataComponents.FOOD_KNEAD.get());
        Component c = cut == null || cut.level() == 0 ? null : Component.translatable("prep.feedback.cut.level." + cut.level());
        Component k = knead == null ? null : Component.translatable("gui.feedback.prep_counter.work.kneaded");
        return c == null ? k : k == null ? c : Component.empty().append(c).append(", ").append(k);
    }

    // The shape choices for stock in the centre.
    private void buildFan() {
        whyNot.clear();
        List<BenchFan.Node> list = new ArrayList<>();
        var level = level();
        Optional<Material.Located> stuff = menu.stuff(level);
        if (menu.centre(level) == PartBenchMenu.Centre.STOCK && stuff.isPresent()) {
            int have = menu.centreStack().getCount() * io.github.soundgoodizerfan.feedback.registry.FormItems.volume(stuff.get().form());
            java.util.Set<String> unlocked = menu.unlocked(level);
            for (int i = 0; i < options.size(); i++) {
                PartBenchShaping.Option o = options.get(i);
                if (o.forged() || !PartBenchShaping.takes(menu.station(), o, stuff.get()) || !unlocked.contains(PartBenchShaping.key(o)))
                    continue;
                BenchFan.Node n = new BenchFan.Node(BenchFan.Kind.SHAPE, BenchScreen.partIcon(o, stuff.get()), o.label(), "", PartBenchMenu.BTN_SHAPE_HERE + i, 0, i);
                Component why = null;
                var stock = PartBenchShaping.check(menu.station(), o, menu.stock(), ClientMaterials.on(level), level, 1f);
                if (!menu.hasHammer())
                    why = Component.translatable("gui.feedback.prep_table.status.no_hammer");
                else if (have < o.stockMb(1f))
                    why = Component.translatable("gui.feedback.bench.short", o.cells());
                else if (stock.isEmpty() || !PartBenchShaping.strongEnough(menu.station(), o, stock.get(), menu.strikes()))
                    why = Component.translatable("gui.feedback.tool_table.status." + PartBenchShaping.refusal(menu.station(), o, menu.stock(),
                            ClientMaterials.on(level), level, 1f, menu.strikes()));
                if (why != null) {
                    n.faint = n.struck = true;
                    whyNot.put(i, why);
                }
                list.add(n);
            }
        }
        fan.set(list, true, ZONE_W / 2, ZONE_H / 2);
    }

    // --- places on the screen --------------------------------------------------------------------

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean overBoard(double mx, double my) {
        return in(mx, my, leftPos + BOARD_X, topPos + BOARD_Y, BOARD_W, BOARD_H);
    }

    private boolean overZone(double mx, double my) {
        return in(mx, my, leftPos + ZONE_X, topPos + ZONE_Y, ZONE_W, ZONE_H);
    }

    private boolean overTray(double mx, double my) {
        return in(mx, my, leftPos + TRAY_X, topPos + TRAY_Y, TRAY_W, TRAY_H);
    }

    private boolean overInventory(double mx, double my) {
        return in(mx, my, leftPos + PartBenchMenu.INV_X, topPos + PartBenchMenu.INV_Y, 9 * 18, 4 * 18 + 4);
    }

    private boolean overSheet(double mx, double my) {
        return in(mx, my, leftPos + SHEET_X, topPos + SHEET_Y, SHEET_W, SHEET_H);
    }

    /** The board cell under the pointer, or -1 (the cell's own rectangle, not the gaps between). */
    private int cellAt(double mx, double my) {
        for (int i = 0; i < PrepTableBlockEntity.BOARD_SLOTS; i++)
            if (in(mx, my, cellX(i), cellY(i), CELL_W, CELL_H))
                return i;
        return -1;
    }

    private int cellX(int i) {
        return leftPos + BOARD_X + CELL_X + i % COLS * CELL_DX;
    }

    private int cellY(int i) {
        return topPos + BOARD_Y + CELL_Y + i / COLS * CELL_DY;
    }

    /** The tray's visible cell under the pointer (an index into {@link #tray}), or -1. */
    private int trayAt(double mx, double my) {
        for (int i = 0; i < TRAY_CELLS; i++)
            if (trayScroll + i < tray.size() && in(mx, my, leftPos + TRAY_X + 2 + i * TRAY_DX, topPos + TRAY_Y + 2, 18, 18))
                return trayScroll + i;
        return -1;
    }

    /** The zone under the pointer (its cell in the plate map), or -1; always -1 with no container in the centre. */
    private int zoneAt(double mx, double my) {
        if (menu.centre(level()) != PartBenchMenu.Centre.PART || !zones.any())
            return -1;
        return zones.at(mx - leftPos - MAP_X, my - topPos - MAP_Y);
    }

    /** The zone under the pointer when a piece lies on it, else -1. */
    private int platedAt(double mx, double my) {
        int k = zoneAt(mx, my);
        return k >= 0 && k < ModularAssembly.DISH_SLOTS && !menu.assembly().get(k).isEmpty() ? k : -1;
    }

    /**
     * The zone a piece dropped at the pointer is aimed at, or -1 with the reason said: a type with a map needs a zone under the pointer that
     * takes the piece; one with none plates anywhere (zone 0).
     */
    private int aimZone(double mx, double my, ItemStack food) {
        if (!menu.hasHammer()) {
            refuse(Component.translatable("gui.feedback.prep_counter.serve.no_knife"));
            return -1;
        }
        if (!zones.any()) {
            if (menu.zoneRolesFor(level(), 0, food).isEmpty()) {
                refuse(Component.translatable("gui.feedback.prep_counter.plate.no_fit"));
                return -1;
            }
            return 0;
        }
        int k = zoneAt(mx, my);
        if (k < 0) {
            refuse(Component.translatable("gui.feedback.prep_counter.zone.aim"));
            return -1;
        }
        if (k >= ModularAssembly.DISH_SLOTS || !menu.assembly().get(k).isEmpty()) {
            refuse(Component.translatable("gui.feedback.prep_counter.zone.taken"));
            return -1;
        }
        if (menu.zoneRolesFor(level(), k, food).isEmpty()) {
            boolean elsewhere = !ModularAssembly.rolesFor(menu.parts(), food.copyWithCount(1), ClientMaterials.on(level()), GearData.on(level()),
                    menu.assemblyTypes(level())).isEmpty();
            refuse(Component.translatable(elsewhere ? "gui.feedback.prep_counter.zone.not_here" : "gui.feedback.prep_counter.plate.no_fit"));
            return -1;
        }
        return k;
    }

    private int toolAt(double mx, double my) {
        for (int i = 0; i < toolButtons.length; i++)
            if (toolButtons[i].visible && toolButtons[i].isMouseOver(mx, my))
                return i;
        return -1;
    }

    private boolean isOverWidget(double mx, double my) {
        for (var c : children())
            if (c instanceof AbstractWidget w && w.visible && w.isMouseOver(mx, my))
                return true;
        return false;
    }

    private int fanCx() {
        return leftPos + ZONE_X + ZONE_W / 2;
    }

    private int fanCy() {
        return topPos + ZONE_Y + ZONE_H / 2;
    }

    // --- drags -------------------------------------------------------------------------------------

    private void cancelDrag() {
        if (drag != null)
            Feedback.LOGGER.debug("prep counter: drag from {} {} cancelled", drag.tray ? "slot" : "cell", drag.from);
        drag = null;
    }

    /** Whether the stack a drag began on is still there as it was: the slot or the cell holds what it held, and the cursor is empty. */
    private boolean dragStillGood() {
        if (!settled() || closing() || !menu.getCarried().isEmpty())
            return false;
        ItemStack now = drag.tray ? (drag.from < menu.slots.size() ? menu.getSlot(drag.from).getItem() : ItemStack.EMPTY) : menu.piece(drag.from);
        return ItemStack.matches(now, drag.snapshot) && (drag.tray || playingPiece() != drag.from);
    }

    private void startDrag(boolean fromTray, int from, int button, ItemStack stack) {
        Set<String> can = Set.of();
        if (menu.centre(level()) == PartBenchMenu.Centre.PART)
            can = ModularAssembly.rolesFor(menu.parts(), stack.copyWithCount(1), ClientMaterials.on(level()), GearData.on(level()), menu.assemblyTypes(level()));
        ItemStack shown = fromTray && button == 1 ? stack.copyWithCount(1) : stack.copy();
        drag = new Drag(fromTray, from, button, shown, stack.copy(), can);
        dragX = 0;
        dragY = 0;
        Feedback.LOGGER.debug("prep counter: drag starts from {} {} ({}x {})", fromTray ? "slot" : "cell", from, stack.getCount(), stack.getItem());
    }

    private void drop(double mx, double my) {
        Drag d = drag;
        drag = null;
        if (d == null || !d.moved || !settled() || closing() || !menu.getCarried().isEmpty())
            return;
        ItemStack now = d.tray ? menu.getSlot(d.from).getItem() : menu.piece(d.from);
        if (!ItemStack.matches(now, d.snapshot))
            return;
        if (d.tray) {
            int cell = cellAt(mx, my);
            if (cell < 0 && !overBoard(mx, my)) {
                if (overZone(mx, my))
                    toZone(d, mx, my);
                return;
            }
            int target = cell < 0 ? PrepCounter.ANYWHERE : cell;
            if (!boardTakes(d.shown, target)) {
                refuse(Component.translatable("gui.feedback.prep_counter.no_room"));
                return;
            }
            Feedback.LOGGER.debug("prep counter: lay slot {} -> cell {} ({})", d.from, target, d.one ? "one" : "stack");
            press((d.one ? PartBenchMenu.BTN_LAY_ONE : PartBenchMenu.BTN_LAY) + d.from * 8 + target);
            skin.cue(GuiSkin.Cue.SEAT);
            return;
        }
        int to = cellAt(mx, my);
        if (to >= 0 && to != d.from) {
            Feedback.LOGGER.debug("prep counter: move cell {} -> {}", d.from, to);
            press(PartBenchMenu.BTN_MOVE_CELL + d.from * 8 + to);
            skin.cue(GuiSkin.Cue.SEAT);
            return;
        }
        if (overZone(mx, my)) {
            if (menu.centre(level()) == PartBenchMenu.Centre.EMPTY && menu.canSeat(level(), d.shown)) {
                Feedback.LOGGER.debug("prep counter: seat cell {} as the container", d.from);
                press(PartBenchMenu.BTN_SEAT_CELL + d.from);
                skin.cue(GuiSkin.Cue.STAGE);
            } else if (menu.centre(level()) != PartBenchMenu.Centre.PART) {
                refuse(Component.translatable("gui.feedback.prep_counter.plate.no_container"));
            } else {
                int zone = aimZone(mx, my, d.shown);
                if (zone >= 0) {
                    Feedback.LOGGER.debug("prep counter: plate cell {} on zone {}", d.from, zone);
                    press(PartBenchMenu.BTN_PLATE + d.from + 8 * zone);
                    skin.cue(GuiSkin.Cue.STAGE);
                }
            }
        } else if (overTray(mx, my) || overInventory(mx, my)) {
            Feedback.LOGGER.debug("prep counter: return cell {}", d.from);
            press(PartBenchMenu.BTN_RETURN + d.from);
            skin.cue(GuiSkin.Cue.ABORT);
        }
    }

    /** A tray food dropped on the container zone: it starts the container when the centre is empty, else one is plated straight from the inventory. */
    private void toZone(Drag d, double mx, double my) {
        PartBenchMenu.Centre c = menu.centre(level());
        if (c == PartBenchMenu.Centre.EMPTY) {
            if (!menu.canSeat(level(), d.shown)) {
                refuse(Component.translatable("gui.feedback.prep_counter.zone.no_seat"));
                return;
            }
        } else if (c == PartBenchMenu.Centre.PART) {
            int zone = aimZone(mx, my, d.shown);
            if (zone < 0)
                return;
            Feedback.LOGGER.debug("prep counter: slot {} to zone {}", d.from, zone);
            press(PartBenchMenu.BTN_TO_ZONE + (d.from * 2 + (d.one ? 1 : 0)) * 8 + zone);
            skin.cue(GuiSkin.Cue.STAGE);
            return;
        } else {
            refuse(Component.translatable("gui.feedback.prep_counter.zone.busy"));
            return;
        }
        Feedback.LOGGER.debug("prep counter: slot {} to the zone ({})", d.from, c);
        press(PartBenchMenu.BTN_TO_ZONE + (d.from * 2 + (d.one ? 1 : 0)) * 8);
        skin.cue(GuiSkin.Cue.STAGE);
    }

    /** The stack on the cursor laid on the board: left lays it all, right lays one. The server reads its own cursor, never the client's. */
    private void layCarried(int cell, boolean one) {
        ItemStack carried = menu.getCarried();
        if (!PrepCounter.laysDown(level(), carried)) {
            refuse(Component.translatable("gui.feedback.prep_counter.board.only_food"));
            return;
        }
        int target = cell < 0 ? PrepCounter.ANYWHERE : cell;
        if (!boardTakes(carried.copyWithCount(1), target)) {
            refuse(Component.translatable("gui.feedback.prep_counter.no_room"));
            return;
        }
        Feedback.LOGGER.debug("prep counter: lay carried -> cell {} ({})", target, one ? "one" : "stack");
        press(PartBenchMenu.BTN_LAY_CARRIED + (one ? 8 : 0) + target);
        skin.cue(GuiSkin.Cue.SEAT);
    }

    /** The cursor's stack clicked on the zone's empty area: a food is plated when a container is there, anything else is a click on the centre slot. */
    private void zoneCarried(int button, double mx, double my) {
        ItemStack carried = menu.getCarried();
        if (menu.centre(level()) == PartBenchMenu.Centre.PART && PrepCounter.laysDown(level(), carried)) {
            int zone = aimZone(mx, my, carried);
            if (zone >= 0) {
                Feedback.LOGGER.debug("prep counter: plate one from the cursor on zone {}", zone);
                press(PartBenchMenu.BTN_ZONE_CARRIED + 1 + 2 * zone);
                skin.cue(GuiSkin.Cue.STAGE);
            }
            return;
        }
        Feedback.LOGGER.debug("prep counter: cursor click on the centre slot");
        if (Minecraft.getInstance().gameMode != null && Minecraft.getInstance().player != null)
            Minecraft.getInstance().gameMode.handleInventoryMouseClick(menu.containerId, centreSlot().index, button,
                    net.minecraft.world.inventory.ClickType.PICKUP, Minecraft.getInstance().player);
    }

    /** Whether {@code target} (a cell, or anywhere) has room for the stack, as the server will count it. */
    private boolean boardTakes(ItemStack stack, int target) {
        for (int c = 0; c < PrepTableBlockEntity.BOARD_SLOTS; c++) {
            if (target != PrepCounter.ANYWHERE && target != c)
                continue;
            ItemStack in = menu.piece(c);
            if (playingPiece() == c)
                continue;
            if (in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() < in.getMaxStackSize())
                return true;
        }
        return false;
    }

    private void refuse(Component why) {
        Feedback.LOGGER.debug("prep counter: refused: {}", why.getString());
        skin.cue(GuiSkin.Cue.REJECT);
        shakeAt = GuiStyle.time();
        say(why);
    }

    // --- input ---------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!settled() || closing())
            return true;
        if (reveal.active()) {
            reveal.skip();
            return true;
        }
        PiecePanel play = playing();
        if (play != null)
            return play.click(mx, my, button);
        if (drafting())
            return blueprint.mouseClicked(mx, my, button) || super.mouseClicked(mx, my, button);
        if ((tool == Tool.LADLE || tool == Tool.PINCH) && button == 0 && menu.getCarried().isEmpty() && overZone(mx, my) && !isOverWidget(mx, my)) {
            Component why = finishWhy(tool);
            if (why != null)
                refuse(why);
            else if (pour.start())
                skin.cue(GuiSkin.Cue.START);
            else
                refuse(Component.translatable("gui.feedback.prep_counter.finish.no_dish"));
            return true;
        }
        Slot over = hoveredSlot;
        boolean control = over != null && over.isActive() || isOverWidget(mx, my);
        if (!control && !menu.getCarried().isEmpty() && (button == 0 || button == 1)) {
            int cell = cellAt(mx, my);
            if (cell >= 0 || overBoard(mx, my)) {
                layCarried(cell, button == 1);
                return true;
            }
            if (overZone(mx, my) && platedAt(mx, my) < 0 && (menu.centre(level()) != PartBenchMenu.Centre.STOCK || fan.at(mx, my, fanCx(), fanCy()) == null)) {
                zoneCarried(button, mx, my);
                return true;
            }
        }
        if (!control && menu.getCarried().isEmpty()) {
            if (button == 0 || button == 1) {
                int t = trayAt(mx, my);
                if (t >= 0) {
                    ToolCursor.release();
                    startDrag(true, tray.get(t), button, menu.getSlot(tray.get(t)).getItem());
                    return true;
                }
            }
            int cell = cellAt(mx, my);
            if (cell >= 0 && !menu.piece(cell).isEmpty()) {
                if (tool == Tool.KNIFE && button == 0) {
                    if (cut.start(cell))
                        skin.cue(GuiSkin.Cue.START);
                    else
                        refuse(Component.translatable("gui.feedback.prep_counter.cut.bad"));
                    return true;
                }
                if (tool == Tool.HANDS && button == 0) {
                    if (knead.start(cell))
                        skin.cue(GuiSkin.Cue.START);
                    else
                        refuse(Component.translatable("gui.feedback.prep_counter.knead.bad"));
                    return true;
                }
                if (tool == Tool.NONE && button == 0) {
                    startDrag(false, cell, button, menu.piece(cell));
                    return true;
                }
                return true;
            }
            int plated = platedAt(mx, my);
            if (plated >= 0 && button == 0) {
                Feedback.LOGGER.debug("prep counter: take back plated food {}", plated);
                press(PartBenchMenu.BTN_TAKE_BACK + plated);
                skin.cue(GuiSkin.Cue.ABORT);
                return true;
            }
            if (menu.centre(level()) == PartBenchMenu.Centre.STOCK && overZone(mx, my) && button == 0) {
                BenchFan.Node n = fan.at(mx, my, fanCx(), fanCy());
                if (n != null) {
                    shape(n);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void shape(BenchFan.Node n) {
        Component why = whyNot.get(n.index);
        if (n.faint || why != null) {
            refuse(why == null ? Component.translatable("gui.feedback.tool_table.list.nothing") : why);
            return;
        }
        Feedback.LOGGER.debug("prep counter: shape {} here", n.index);
        press(n.action);
        skin.cue(GuiSkin.Cue.FINISH);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        PiecePanel play = playing();
        if (play != null)
            play.move(mx, my);
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        PiecePanel held = playing();
        if (held != null)
            held.move(mx, my);
        if (drag != null && button == drag.button) {
            dragX = mx;
            dragY = my;
            drag.moved = true;
            return true;
        }
        if (drafting())
            return settled() && blueprint.mouseDragged(mx, my, button, dx, dy) || super.mouseDragged(mx, my, button, dx, dy);
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (drag != null && button == drag.button) {
            drop(mx, my);
            return true;
        }
        PiecePanel play = playing();
        if (play != null && play.release(mx, my, button))
            return true;
        if (drafting())
            blueprint.mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!settled() || closing())
            return true;
        if (drafting())
            return blueprint.mouseScrolled(mx, my, scrollY) || super.mouseScrolled(mx, my, scrollX, scrollY);
        if (overTray(mx, my) && tray.size() > TRAY_CELLS) {
            trayScroll = Mth.clamp(trayScroll - (int) Math.signum(scrollY) * 2, 0, tray.size() - TRAY_CELLS);
            return true;
        }
        if (overSheet(mx, my)) {
            sheetScroll = Mth.clamp(sheetScroll - (int) Math.signum(scrollY), 0, Math.max(0, sheet.size() - SHEET_ROWS));
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (settled() && !closing()) {
            if (key == InputConstants.KEY_ESCAPE) {
                // Esc undoes the nearest thing first: the reveal, a cut in play, a drag, a held tool; only then does it close the screen.
                if (reveal.active()) {
                    reveal.skip();
                    return true;
                }
                if (playing() != null)
                    return playing().key(key, scan, modifiers);
                if (drag != null) {
                    cancelDrag();
                    return true;
                }
                if (tool != Tool.NONE && !drafting()) {
                    tool = Tool.NONE;
                    skin.cue(GuiSkin.Cue.ABORT);
                    return true;
                }
            } else if (playing() != null && playing().key(key, scan, modifiers))
                return true;
            if (drafting() && blueprint.keyPressed(key, scan, modifiers))
                return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return drafting() && blueprint.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    // --- drawing -------------------------------------------------------------------------------------

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        partial = partialTick;
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        if (drafting()) {
            blueprint.draw(g, leftPos, topPos, mouseX, mouseY, partialTick);
            Slot paper = menu.getSlot(PartBenchMenu.EXTRA);
            skin.slot(g, leftPos + paper.x, topPos + paper.y);
            for (int c = 0; c < 9; c++)
                skin.slot(g, leftPos + PartBenchMenu.INV_X + c * 18, topPos + PartBenchMenu.INV_Y + 58);
            return;
        }
        drawBoard(g, mouseX, mouseY);
        drawZone(g, mouseX, mouseY);
        drawTray(g, mouseX, mouseY);
        drawSheet(g);
        for (int i = 0; i < menu.inv(); i++) {
            Slot s = menu.getSlot(i);
            if (s.isActive() && s.x >= 0)
                skin.slot(g, leftPos + s.x, topPos + s.y);
        }
        inventory(g, PartBenchMenu.INV_X, PartBenchMenu.INV_Y);
        drawReplay(g);
        ghost(g, PartBenchMenu.HAMMER, new ItemStack(Items.IRON_SWORD), "knife");
        ghost(g, PartBenchMenu.PLAN, new ItemStack(Items.SUGAR), "seasoning");
        ghost(g, PartBenchMenu.EXTRA + 1, new ItemStack(Items.PAPER), "card");
    }

    /** An empty tool slot: a faint picture of what goes there and its name under it. */
    private void ghost(GuiGraphics g, int slot, ItemStack icon, String word) {
        Slot s = menu.getSlot(slot);
        if (!s.isActive() || s.hasItem() || s.x < 0)
            return;
        int x = leftPos + s.x, y = topPos + s.y;
        g.setColor(1f, 1f, 1f, 0.3f);
        g.renderItem(icon, x, y);
        g.setColor(1f, 1f, 1f, 1f);
        Component name = Component.translatable("gui.feedback.prep_counter.slot." + word);
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 20, 0);
        g.pose().scale(0.6f, 0.6f, 1f);
        g.drawString(font, name, -font.width(name) / 2, 0, skin.dim(), false);
        g.pose().popPose();
    }

    private void drawBoard(GuiGraphics g, int mx, int my) {
        worktop(g);
        boolean empty = true;
        int hot = drag != null && drag.moved ? cellAt(mx, my) : -1;
        if (drag != null && !drag.tray && hot == drag.from)
            hot = -1;
        for (int i = 0; i < PrepTableBlockEntity.BOARD_SLOTS; i++) {
            int x = cellX(i), y = cellY(i);
            ItemStack s = menu.piece(i);
            boolean lifted = drag != null && !drag.tray && drag.from == i && drag.moved;
            boolean target = drag != null && drag.moved && (hot == i || drag.tray && hot < 0 && overBoard(mx, my));
            g.fill(x, y, x + CELL_W, y + CELL_H, 0x28000000);
            g.renderOutline(x, y, CELL_W, CELL_H, target ? 0xE0000000 | skin.accent() & 0xFFFFFF : 0x50301C0C);
            if (s.isEmpty() || lifted)
                continue;
            empty = false;
            boolean tooled = (tool == Tool.KNIFE || tool == Tool.HANDS) && in(mx, my, x, y, CELL_W, CELL_H) && playing() == null;
            skin.row(g, x + 1, y + 1, CELL_W - 2, CELL_H - 2, playingPiece() == i, tooled || in(mx, my, x, y, CELL_W, CELL_H) && tool == Tool.NONE);
            piece(g, s, x + (CELL_W - 32) / 2, y + 3);
            Component w = work(s);
            if (w != null) {
                String text = font.plainSubstrByWidth(w.getString(), CELL_W - 4);
                g.drawString(font, text, x + (CELL_W - font.width(text)) / 2, y + CELL_H - 9, skin.ink(), false);
            }
        }
        if (empty && !(drag != null && drag.moved) && playing() == null) {
            int ty = topPos + BOARD_Y + 30;
            for (FormattedCharSequence l : font.split(Component.translatable("gui.feedback.prep_counter.board.empty"), BOARD_W - 20)) {
                g.drawString(font, l, leftPos + BOARD_X + (BOARD_W - font.width(l)) / 2, ty, 0xFF3A2612, false);
                ty += 10;
            }
        }
    }

    // The counter's own look, code-drawn (art backlog: "Prep counter"): wood tones are subjects of this screen, not skin colours.
    /** Text on the wood: dark brown for words, a deep red-brown for what the game is saying. */
    static final int WOOD_INK = 0xFF2E1B0B, WOOD_ACCENT = 0xFF7A1F0A;
    private static final int WOOD_TOP = 0xFF4F3822, WOOD_TOP_LINE = 0xFF402C1A, WOOD_TOP_HI = 0xFF5F442A, BOARD_WOOD = 0xFF9B7241,
            BOARD_GRAIN = 0xFF8A6335, BOARD_EDGE = 0xFF4A3119, BOARD_HI = 0xFFB08653, RIM = 0xFFDDD6C0, RIM_SHADE = 0xFFB3AB93;

    /** The worktop under board and zone, and on it the cutting board (a lighter slab with grain, a bevelled edge and a handle). */
    private void worktop(GuiGraphics g) {
        worktop(g, false);
    }

    /** As above; {@code wide} lays the board across the whole scene, the surface the three hand games are played on. */
    void worktop(GuiGraphics g, boolean wide) {
        int sx = leftPos + SCENE_X, sy = topPos + SCENE_Y;
        g.fill(sx, sy, sx + SCENE_W, sy + SCENE_H, WOOD_TOP);
        for (int y = 9; y < SCENE_H; y += 10)
            g.fill(sx, sy + y, sx + SCENE_W, sy + y + 1, WOOD_TOP_LINE);
        for (int y = 0; y < SCENE_H; y += 10)
            g.fill(sx, sy + y, sx + SCENE_W, sy + y + 1, WOOD_TOP_HI);
        g.renderOutline(sx, sy, SCENE_W, SCENE_H, 0xFF2A1C10);
        int bx = leftPos + BOARD_X + 1, by = topPos + BOARD_Y + 1, bw = wide ? SCENE_W - 2 : BOARD_W - 2, bh = BOARD_H - 2;
        g.fill(bx + 1, by + 2, bx + bw + 1, by + bh + 2, 0x60000000);
        g.fill(bx, by, bx + bw, by + bh, BOARD_EDGE);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, BOARD_WOOD);
        for (int y = 5; y < bh - 2; y += 7)
            g.fill(bx + 2 + y % 5, by + y, bx + bw - 2 - y % 3 * 4, by + y + 1, BOARD_GRAIN);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + 2, BOARD_HI);
        g.fill(bx + 1, by + 1, bx + 2, by + bh - 1, BOARD_HI);
    }

    /** A board piece: its item at twice the size, its count in the corner, and marks across it for how finely it is cut (a stand-in look). */
    private void piece(GuiGraphics g, ItemStack s, int x, int y) {
        ItemStack look = clean(s).copyWithCount(1);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(2f, 2f, 1f);
        g.renderItem(look, 0, 0);
        g.pose().popPose();
        FoodCut cut = s.get(FDataComponents.FOOD_CUT.get());
        if (cut != null && cut.level() > 0)
            for (int k = 1; k <= cut.level() * 2 + 1; k++)
                g.fill(x + k * 32 / (cut.level() * 2 + 2), y + 2, x + k * 32 / (cut.level() * 2 + 2) + 1, y + 30, 0x70000000 | skin.dim() & 0xFFFFFF);
        if (s.getCount() > 1) {
            String n = Integer.toString(s.getCount());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(font, n, x + 33 - font.width(n), y + 24, skin.ink(), true);
            g.pose().popPose();
        }
    }

    private void drawZone(GuiGraphics g, int mx, int my) {
        // A place a dish sits: a plate's rim round the dark well that holds the centre, the roles and the foods plated.
        int zx = leftPos + ZONE_X, zy = topPos + ZONE_Y;
        g.fill(zx + 1, zy + 2, zx + ZONE_W + 1, zy + ZONE_H + 2, 0x60000000);
        g.fill(zx, zy, zx + ZONE_W, zy + ZONE_H, RIM);
        g.renderOutline(zx + 1, zy + 1, ZONE_W - 2, ZONE_H - 2, RIM_SHADE);
        skin.inset(g, zx + 4, zy + 4, ZONE_W - 8, ZONE_H - 8);
        var level = level();
        PartBenchMenu.Centre c = menu.centre(level);
        boolean carrying = drag != null && drag.moved && (!drag.tray || c == PartBenchMenu.Centre.PART);
        if (carrying && overZone(mx, my) && !drag.roles.isEmpty())
            g.renderOutline(leftPos + ZONE_X + 1, topPos + ZONE_Y + 1, ZONE_W - 2, ZONE_H - 2, 0xA0000000 | skin.accent() & 0xFFFFFF);
        if (c == PartBenchMenu.Centre.STOCK) {
            int shake = GuiStyle.shake(shakeAt, 2);
            fan.draw(g, skin, font, leftPos + ZONE_X, topPos + ZONE_Y, ZONE_W, ZONE_H, fanCx(), fanCy(), leftPos + CENTRE_X + 8, topPos + CENTRE_STOCK_Y + 8,
                    playing() != null ? -9999 : mx, my, shake, 1f);
            if (fan.isEmpty())
                text(g, Component.translatable("gui.feedback.tool_table.list.nothing"), topPos + ZONE_Y + 8);
        } else if (c == PartBenchMenu.Centre.EMPTY) {
            text(g, Component.translatable("gui.feedback.prep_counter.zone.empty"), topPos + ZONE_Y + 62);
        } else if (c == PartBenchMenu.Centre.TOOL) {
            text(g, Component.translatable("gui.feedback.prep_counter.zone.made"), topPos + ZONE_Y + 44);
        } else if (c == PartBenchMenu.Centre.PART) {
            drawMap(g, mx, my, carrying);
        }
    }

    /**
     * The plate as a map: the picked type's zones as cells in the zone's well, a piece on each in its cell. While a piece is carried the cells that
     * take it light and the rest dim; a hovered cell shows what it touches with lines to its neighbours.
     */
    private void drawMap(GuiGraphics g, int mx, int my, boolean carrying) {
        if (!zones.any())
            return;
        int ox = leftPos + MAP_X, oy = topPos + MAP_Y;
        int hover = zoneAt(mx, my);
        boolean rolled = rolledNow();
        // what touches what, behind the cells: for the hovered cell, or every pair faintly while a piece is carried
        for (int[] pair : zones.adjacent()) {
            boolean hot = hover >= 0 && (pair[0] == hover || pair[1] == hover);
            if (!hot && !carrying)
                continue;
            DishZones.Cell a = zones.cells().get(pair[0]), b = zones.cells().get(pair[1]);
            line(g, ox + a.x() + a.w() / 2, oy + a.y() + a.h() / 2, ox + b.x() + b.w() / 2, oy + b.y() + b.h() / 2,
                    (hot ? 0xB0000000 : 0x50000000) | skin.accent() & 0xFFFFFF);
        }
        if (rolled && hover >= 0)
            for (int i = 0; i < zones.count(); i++)
                if (i != hover) {
                    DishZones.Cell a = zones.cells().get(hover), b = zones.cells().get(i);
                    line(g, ox + a.x() + a.w() / 2, oy + a.y() + a.h() / 2, ox + b.x() + b.w() / 2, oy + b.y() + b.h() / 2, 0x60000000 | skin.accent() & 0xFFFFFF);
                }
        List<ItemStack> plated = menu.assembly();
        for (int i = 0; i < zones.count(); i++) {
            DishZones.Cell cell = zones.cells().get(i);
            ItemStack s = i < plated.size() ? plated.get(i) : ItemStack.EMPTY;
            int x = ox + cell.x(), y = oy + cell.y();
            boolean takes = carrying && s.isEmpty() && cell.roles().stream().anyMatch(drag.roles::contains);
            boolean struck = carrying && !takes;
            int edge = takes ? 0xFF000000 | skin.accent() & 0xFFFFFF : 0x60000000 | skin.dim() & 0xFFFFFF;
            // a round cell loses its corners; a flat one is a square
            g.fill(x + (cell.round() ? 1 : 0), y, x + cell.w() - (cell.round() ? 1 : 0), y + cell.h(), struck ? 0x30000000 : 0x50000000);
            if (cell.round())
                g.fill(x, y + 1, x + cell.w(), y + cell.h() - 1, struck ? 0x30000000 : 0x50000000);
            g.renderOutline(x, y, cell.w(), cell.h(), edge);
            if (i == hover && !carrying)
                g.fill(x + 1, y + 1, x + cell.w() - 1, y + cell.h() - 1, 0x30FFFFFF);
            if (!s.isEmpty()) {
                g.renderItem(clean(s).copyWithCount(1), x + (cell.w() - 16) / 2, y + (cell.h() - 16) / 2);
                if (warmth[i] >= ThermalTuning.AMBIENT_TU.value() + 15f)
                    g.fill(x + cell.w() - 4, y + 1, x + cell.w() - 1, y + 4, 0xFFD2603C);
            }
        }
    }

    /** A one pixel line between two points, by stepping (the map's lines are short and mostly straight). */
    private static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int colour) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i += 2)
            g.fill(x0 + (x1 - x0) * i / Math.max(1, n), y0 + (y1 - y0) * i / Math.max(1, n), x0 + (x1 - x0) * i / Math.max(1, n) + 1,
                    y0 + (y1 - y0) * i / Math.max(1, n) + 1, colour);
    }

    /**
     * The next step of the written recipe, drawn as a faint outline where it is done: the centre slot, the tray's foods of its material, the tool,
     * the board piece, the plate-map cell or the serve plaque. A hint only; nothing is locked.
     */
    private void drawReplay(GuiGraphics g) {
        if (replay == null || playing() != null || reveal.active())
            return;
        int edge = 0xC0000000 | skin.accent() & 0xFFFFFF;
        var level = level();
        switch (replay.kind()) {
            case PrepRecipe.SEAT, PrepRecipe.SHAPE -> {
                Slot c = centreSlot();
                g.renderOutline(leftPos + c.x - 2, topPos + c.y - 2, 20, 20, edge);
            }
            case PrepRecipe.LAY -> {
                for (int i = 0; i < TRAY_CELLS; i++)
                    if (trayScroll + i < tray.size() && PrepGhost.about(menu.getSlot(tray.get(trayScroll + i)).getItem(), replay, level))
                        g.renderOutline(leftPos + TRAY_X + 2 + i * TRAY_DX, topPos + TRAY_Y + 2, 18, 18, edge);
            }
            case PrepRecipe.CUT, PrepRecipe.KNEAD, PrepRecipe.PLATE -> {
                for (int c = 0; c < PrepTableBlockEntity.BOARD_SLOTS; c++)
                    if (PrepGhost.about(menu.piece(c), replay, level))
                        g.renderOutline(cellX(c), cellY(c), CELL_W, CELL_H, edge);
                if (replay.kind() == PrepRecipe.PLATE && zones.any() && replay.arg() < zones.count()) {
                    DishZones.Cell cell = zones.cells().get(replay.arg());
                    g.renderOutline(leftPos + MAP_X + cell.x() - 1, topPos + MAP_Y + cell.y() - 1, cell.w() + 2, cell.h() + 2, edge);
                } else if (replay.kind() != PrepRecipe.PLATE) {
                    Button b = toolButtons[replay.kind() == PrepRecipe.CUT ? 0 : 1];
                    g.renderOutline(b.getX() - 1, b.getY() - 1, b.getWidth() + 2, b.getHeight() + 2, edge);
                }
            }
            case PrepRecipe.SERVE -> g.renderOutline(serveButton.getX() - 1, serveButton.getY() - 1, serveButton.getWidth() + 2, serveButton.getHeight() + 2, edge);
            case PrepRecipe.FINISH -> {
                Button b = toolButtons[replay.arg() == io.github.soundgoodizerfan.feedback.modular.prep.PrepWork.POUR ? 2 : 3];
                g.renderOutline(b.getX() - 1, b.getY() - 1, b.getWidth() + 2, b.getHeight() + 2, edge);
            }
            default -> { }
        }
    }

    /** Centred wrapped dim text in the zone, from {@code y}. */
    private void text(GuiGraphics g, Component text, int y) {
        if (playing() != null || reveal.active())
            return;
        for (FormattedCharSequence l : font.split(text, ZONE_W - 12)) {
            g.drawString(font, l, leftPos + ZONE_X + (ZONE_W - font.width(l)) / 2, y, skin.dim(), false);
            y += 10;
        }
    }

    private void drawTray(GuiGraphics g, int mx, int my) {
        skin.inset(g, leftPos + TRAY_X, topPos + TRAY_Y, TRAY_W, TRAY_H);
        for (int i = 0; i < TRAY_CELLS; i++) {
            int x = leftPos + TRAY_X + 3 + i * TRAY_DX, y = topPos + TRAY_Y + 3;
            if (!tray.isEmpty())
                skin.slot(g, x, y);
            int t = trayScroll + i;
            if (t >= tray.size())
                continue;
            ItemStack s = menu.getSlot(tray.get(t)).getItem();
            boolean lifted = drag != null && drag.tray && drag.from == tray.get(t) && drag.moved;
            if (lifted)
                continue;
            // A recipe card in its slot dims the foods it does not name (display only: any food can still be laid).
            boolean named = menu.fitsCard(s, ClientMaterials.on(level()));
            if (!named)
                g.setColor(1f, 1f, 1f, 0.4f);
            g.renderItem(s, x, y);
            g.setColor(1f, 1f, 1f, 1f);
            g.renderItemDecorations(font, s, x, y);
        }
        if (tray.isEmpty()) {
            Component none = Component.translatable("gui.feedback.prep_counter.tray.empty");
            g.drawString(font, none, leftPos + TRAY_X + (TRAY_W - font.width(none)) / 2, topPos + TRAY_Y + 7, skin.dim(), false);
        }
        if (tray.size() > TRAY_CELLS)
            skin.scrollbar(g, leftPos + TRAY_X + TRAY_W - 3, topPos + TRAY_Y + 2, TRAY_H - 4, tray.size(), TRAY_CELLS, trayScroll);
    }

    private void drawSheet(GuiGraphics g) {
        skin.inset(g, leftPos + SHEET_X, topPos + SHEET_Y, SHEET_W, SHEET_H);
        for (int i = 0; i < SHEET_ROWS && sheetScroll + i < sheet.size(); i++)
            g.drawString(font, sheet.get(sheetScroll + i), leftPos + SHEET_X + 5, topPos + SHEET_Y + 5 + i * 10, sheetColours[sheetScroll + i], false);
        skin.scrollbar(g, leftPos + SHEET_X + SHEET_W - 4, topPos + SHEET_Y + 4, SHEET_H - 8, sheet.size(), SHEET_ROWS, sheetScroll);
    }

    /** The strip's hint and the tool icons over their buttons; the title and inventory label as every bench draws them. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (drafting())
            return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.drawString(font, title, titleLabelX, titleLabelY, skin.ink(), false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, skin.dim(), false);
        g.pose().popPose();
    }

    private Component stripHint() {
        if (replay != null && tool == Tool.NONE) {
            Component next = Component.translatable("gui.feedback.recipe.step." + PrepRecipe.WORDS[replay.kind()]);
            if (replay.rest() > 0)
                return Component.translatable("gui.feedback.prep_counter.hint.next_rest", next);
            return Component.translatable("gui.feedback.prep_counter.hint.next", next);
        }
        return Component.translatable(tool == Tool.KNIFE ? "gui.feedback.prep_counter.hint.knife" : tool == Tool.HANDS ? "gui.feedback.prep_counter.hint.hands"
                : tool == Tool.LADLE ? "gui.feedback.prep_counter.hint.ladle" : tool == Tool.PINCH ? "gui.feedback.prep_counter.hint.pinch" : "gui.feedback.prep_counter.hint.none");
    }

    private ItemStack toolIcon(int i) {
        return switch (i) {
            case 0 -> menu.hammer().isEmpty() ? new ItemStack(Items.IRON_SWORD) : menu.hammer();
            case 1 -> new ItemStack(Items.WHEAT);
            case 2 -> new ItemStack(Items.BOWL);
            default -> new ItemStack(Items.SUGAR);
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        partial = partialTick;
        // While a drag is held the pointer is where the drag last saw it (the same place in play; it is what a held shot of the devtool draws).
        if (drag != null && drag.moved) {
            mouseX = (int) dragX;
            mouseY = (int) dragY;
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (!settled()) {
            ToolCursor.release();
            return;
        }
        if (drafting()) {
            ToolCursor.release();
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            blueprint.overlay(g, mouseX, mouseY);
            g.pose().popPose();
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        for (int i = 0; i < toolButtons.length; i++) {
            Button b = toolButtons[i];
            ItemStack icon = toolIcon(i);
            if (!b.active)
                g.setColor(1f, 1f, 1f, 0.4f);
            g.renderItem(icon, b.getX() + (TOOL_W - 16) / 2, b.getY());
            g.setColor(1f, 1f, 1f, 1f);
            if (tool.ordinal() == i + 1)
                g.renderOutline(b.getX(), b.getY(), TOOL_W, TOOL_H, 0xFF000000 | skin.accent());
            // A finishing tool that does not suit what is on the counter is struck out; its tooltip says why.
            if (i >= 2 && b.active && finishWhy(i == 2 ? Tool.LADLE : Tool.PINCH) != null) {
                g.fill(b.getX() + 4, b.getY() + 2, b.getX() + TOOL_W - 4, b.getY() + 3, 0xC0000000 | skin.warn() & 0xFFFFFF);
                GuiStyle.line(g, b.getX() + 5, b.getY() + TOOL_H - 2, b.getX() + TOOL_W - 5, b.getY() + 2, 0xE0000000 | skin.warn() & 0xFFFFFF);
            }
        }
        // The hint, in absolute pixels: the marquee clips with a scissor, which ignores the pose.
        int hintX = leftPos + STRIP_X + 4 * (TOOL_W + TOOL_GAP) + 6;
        GuiStyle.marquee(g, font, stripHint(), hintX, topPos + STRIP_Y + 4, leftPos + SHEET_X - 6 - hintX, tool == Tool.NONE ? skin.dim() : skin.ink());
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (playing() != null)
            playing().overlay(g);
        reveal.draw(g, skin, font, leftPos + ZONE_X, topPos + ZONE_Y, ZONE_W, ZONE_H, partialTick, leftPos + SCENE_X, topPos + SCENE_Y, SCENE_W, SCENE_H);
        g.pose().popPose();
        if (drag != null && drag.moved) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 450);
            g.renderItem(clean(drag.shown), mouseX - 8, mouseY - 8);
            g.renderItemDecorations(font, drag.shown, mouseX - 8, mouseY - 8);
            g.pose().popPose();
        }
        boolean finishing = tool == Tool.LADLE || tool == Tool.PINCH;
        boolean work = tool != Tool.NONE && !closing() && drag == null && playing() == null && !reveal.active()
                && (finishing ? overZone(mouseX, mouseY) : overBoard(mouseX, mouseY)) && hoveredSlot == null && !isOverWidget(mouseX, mouseY);
        if (work)
            ToolCursor.hold(g, tool == Tool.KNIFE ? menu.hammer() : toolIcon(tool.ordinal() - 1), mouseX, mouseY);
        else
            ToolCursor.release();
    }

    // --- tooltips -----------------------------------------------------------------------------------

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        if (drafting()) {
            if (blueprint.popupActive())
                return;
            super.renderTooltip(g, mx, my);
            if (hoveredSlot == null || !hoveredSlot.hasItem())
                blueprint.tooltip(g, mx, my);
            return;
        }
        if (playing() != null || reveal.active() || drag != null && drag.moved)
            return;
        List<Component> lines = new ArrayList<>();
        int t = toolAt(mx, my);
        if (t >= 0) {
            lines = toolTip(t);
        } else if (serveButton.visible && serveButton.isMouseOver(mx, my)) {
            lines.add(menu.canServe() ? Component.translatable("gui.feedback.prep_counter.serve.ready") : serveWhy());
        } else if (hoveredSlot != null && hoveredSlot.isActive() && !hoveredSlot.hasItem() && slotTip(hoveredSlot) != null) {
            g.renderTooltip(font, font.split(slotTip(hoveredSlot), 190), mx, my);
            return;
        } else if (hoveredSlot == null) {
            int tr = trayAt(mx, my), cell = cellAt(mx, my), plated = platedAt(mx, my), zone = zoneAt(mx, my);
            if (tr >= 0) {
                g.renderTooltip(font, menu.getSlot(tray.get(tr)).getItem(), mx, my);
                return;
            } else if (cell >= 0 && !menu.piece(cell).isEmpty()) {
                ItemStack s = menu.piece(cell);
                lines.add(Component.empty().append(clean(s).getHoverName()).append(s.getCount() > 1 ? " x" + s.getCount() : ""));
                Component w = work(s);
                if (w != null)
                    lines.add(w.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.feedback.prep_counter.piece.tip").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            } else if (plated >= 0) {
                ItemStack s = menu.assembly().get(plated);
                lines.add(clean(s).getHoverName());
                Component w = work(s);
                if (w != null)
                    lines.add(w.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
                if (warmth[plated] >= ThermalTuning.AMBIENT_TU.value() + 15f)
                    lines.add(Component.translatable("gui.feedback.prep_counter.zone.warm").withStyle(net.minecraft.ChatFormatting.GOLD));
                lines.add(Component.translatable("gui.feedback.prep_counter.plated.tip").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            } else if (zone >= 0) {
                DishZones.Cell zc = zones.cells().get(zone);
                lines.add(Component.translatable("gui.feedback.prep_counter.zone_name." + zc.name()));
                List<Component> takes = new ArrayList<>();
                for (String r : zc.roles())
                    takes.add(Component.translatable("modular.feedback.role." + r));
                lines.add(Component.translatable("gui.feedback.prep_counter.zone.takes", join(takes)).withStyle(net.minecraft.ChatFormatting.GRAY));
                List<Component> near = new ArrayList<>();
                for (int n : zones.neighbours(zone, rolledNow()))
                    near.add(Component.translatable("gui.feedback.prep_counter.zone_name." + zones.cells().get(n).name()));
                if (!near.isEmpty())
                    lines.add(Component.translatable("gui.feedback.prep_counter.zone.touches", join(near)).withStyle(net.minecraft.ChatFormatting.GRAY));
            } else if (menu.centre(level()) == PartBenchMenu.Centre.STOCK && overZone(mx, my)) {
                BenchFan.Node n = fan.over();
                if (n != null) {
                    lines.add(n.label);
                    Component why = whyNot.get(n.index);
                    if (why != null)
                        lines.add(why.copy().withStyle(net.minecraft.ChatFormatting.RED));
                    else
                        lines.addAll(PartPresenter.describe(options.get(n.index)));
                }
            }
        }
        if (!lines.isEmpty()) {
            List<FormattedCharSequence> split = new ArrayList<>();
            for (Component c : lines)
                split.addAll(font.split(c, 190));
            g.pose().pushPose();
            g.pose().translate(0, 0, 1000);
            g.renderTooltip(font, split, mx, my);
            g.pose().popPose();
            return;
        }
        super.renderTooltip(g, mx, my);
    }

    private List<Component> toolTip(int i) {
        String[] names = {"knife", "hands", "ladle", "pinch"};
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("gui.feedback.prep_counter.tool." + names[i]));
        if (i == 0)
            out.add(Component.translatable(menu.hasHammer() ? (tool == Tool.KNIFE ? "gui.feedback.prep_counter.tool.down" : "gui.feedback.prep_counter.tool.knife.tip")
                    : "gui.feedback.prep_counter.serve.no_knife").withStyle(net.minecraft.ChatFormatting.GRAY));
        else if (i == 1)
            out.add(Component.translatable(tool == Tool.HANDS ? "gui.feedback.prep_counter.tool.down" : "gui.feedback.prep_counter.tool.hands.tip")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        else {
            Tool t = i == 2 ? Tool.LADLE : Tool.PINCH;
            Component why = finishWhy(t);
            out.add((why != null ? why : Component.translatable(tool == t ? "gui.feedback.prep_counter.tool.down" : "gui.feedback.prep_counter.tool." + names[i] + ".tip"))
                    .copy().withStyle(why != null ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GRAY));
        }
        return out;
    }

    /** Why Serve is dark: what the plate lacks, first thing first. */
    private Component serveWhy() {
        PartBenchMenu.Centre c = menu.centre(level());
        if (c != PartBenchMenu.Centre.PART)
            return Component.translatable("gui.feedback.prep_counter.serve.no_container");
        if (!menu.hasHammer())
            return Component.translatable("gui.feedback.prep_counter.serve.no_knife");
        if (menu.parts().size() < 2)
            return Component.translatable("gui.feedback.prep_counter.serve.empty");
        return Component.translatable("gui.feedback.prep_counter.serve.missing", missing.isEmpty() ? Component.translatable("gui.feedback.prep_counter.serve.nothing_fits") : join(missing));
    }

    /** What an empty slot of the counter takes (the knife, the seasoning, the card, the ingredient, the centre). */
    private Component slotTip(Slot s) {
        int i = s.index;
        if (i == PartBenchMenu.HAMMER)
            return Component.translatable("gui.feedback.tool_table.tip." + st.tip("hammer"));
        if (i == PartBenchMenu.TOOL)
            return Component.translatable("gui.feedback.tool_table.tip." + st.tip("centre"));
        if (i == PartBenchMenu.PLAN)
            return Component.translatable("gui.feedback.tool_table.tip." + st.tip("plan"));
        if (i == PartBenchMenu.EXTRA + 1)
            return Component.translatable("gui.feedback.prep_counter.tip.card");
        return null;
    }

    @Override
    public void removed() {
        ToolCursor.release();
        cancelDrag();
        closePanels();
        reveal.stop();
        super.removed();
    }
}
