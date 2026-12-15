// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.prep.DishZones;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepRecipe;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.net.PrepRecipeWritePayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Prep Table's Recipe tab ({@code docs/gui/gui_bench.md}): paper in the slot writes down everything done on the counter
 * as steps ({@link PrepRecipe}), and this tab shows them as a strip along the bottom, in the order they were done. A step can be dragged to a new place,
 * trimmed (its x), or given another material (click it with a food on the cursor); the plan above re-reads the strip, and Write sends the strip as it
 * stands (the server checks it is only those edits of what was recorded) and gets back a blueprint that is the dish the steps make and keeps them. A
 * written recipe in the slot is shown as it is, and the counter ghosts its next step.
 */
final class RecipePanel {

    private static final int MARGIN = 10, MAX_NAME = BlueprintCredit.MAX_TITLE;
    /** The strip: a cell is {@code CELL_W} wide at pitch {@code CELL_DX}, as high as {@code CELL_H}, and {@code SHOWN} fit across. */
    private static final int CELL_W = 34, CELL_DX = 36, CELL_H = 44, SHOWN = 9;
    private static final int PLAN_Y = 42, PLAN_LINES = 9;

    /** A step as the strip holds it: which recorded step it was and the material it has now. */
    private record Entry(int from, String material) { }

    private final PartBenchMenu menu;
    private final GuiSkin skin;
    private final StringBuilder name = new StringBuilder();
    private boolean nameFocus;
    private int left, top;
    private long stampAt;

    private ItemStack lastPaper = ItemStack.EMPTY;
    private List<Entry> plan = new ArrayList<>();
    private int scroll, selected = -1;
    private boolean dragging;
    private final java.util.Map<String, ItemStack> icons = new java.util.HashMap<>();

    RecipePanel(PartBenchMenu menu, GuiSkin skin) {
        this.menu = menu;
        this.skin = skin;
    }

    boolean active() {
        return menu.blueprintTab();
    }

    private Font font() {
        return Minecraft.getInstance().font;
    }

    /** The recording on the paper: the steps as done, or none when the slot holds no recording. */
    private PrepRecipe recorded() {
        ItemStack paper = menu.paper();
        return paper.getOrDefault(FDataComponents.PREP_RECIPE.get(), PrepRecipe.EMPTY);
    }

    /** Whether the paper is unwritten (a recording or blank) and so may be edited and written. */
    private boolean editable() {
        return menu.paper().is(Items.PAPER);
    }

    /** Whether the recording ended in a serve, so it can be written. */
    private boolean writable() {
        PrepRecipe r = recorded();
        return editable() && r.done() && plan.stream().anyMatch(e -> r.steps().get(e.from()).kind() == PrepRecipe.SERVE);
    }

    /** The Write button, placed beside the paper slot; the screen adds it. */
    Button printButton(int left, int top) {
        this.left = left;
        this.top = top;
        return GuiStyle.button(skin, Component.translatable("gui.feedback.recipe.write"), b -> {
            if (writable()) {
                skin.cue(GuiSkin.Cue.FINISH);
                stampAt = System.currentTimeMillis();
                List<PrepRecipe.Edit> edits = new ArrayList<>();
                for (Entry e : plan)
                    edits.add(new PrepRecipe.Edit(e.from(), e.material()));
                PacketDistributor.sendToServer(new PrepRecipeWritePayload(edits, BlueprintCredit.clean(name.toString())));
            } else
                skin.cue(GuiSkin.Cue.REJECT);
        }, left + PartBenchMenu.PAPER_X + 20, top + PartBenchMenu.PAPER_Y, 38, 16);
    }

    /** The strip follows the paper: a new recording starts as the steps were done; a written recipe shows its own, unedited. */
    void tick() {
        ItemStack paper = menu.paper();
        if (ItemStack.isSameItemSameComponents(paper, lastPaper))
            return;
        lastPaper = paper.copy();
        PrepRecipe r = recorded();
        plan = new ArrayList<>();
        for (int i = 0; i < r.steps().size(); i++)
            plan.add(new Entry(i, r.steps().get(i).material()));
        selected = -1;
        scroll = Mth.clamp(scroll, 0, Math.max(0, plan.size() - SHOWN));
        BlueprintCredit credit = BlueprintCredit.of(paper);
        name.setLength(0);
        if (credit != null && credit.titleLine() != null)
            name.append(credit.titleLine().getString());
    }

    // --- what a step looks like ------------------------------------------------------------------

    private PrepRecipe.Step step(int i) {
        Entry e = plan.get(i);
        PrepRecipe.Step was = recorded().steps().get(e.from());
        return was.withMaterial(e.material());
    }

    private static Component materialName(String material) {
        ResourceLocation id = ResourceLocation.tryParse(material);
        return id == null ? Component.empty() : Component.translatable("material." + id.getNamespace() + "." + id.getPath());
    }

    /** The picture of a material: the item of its first form (its raw one when it has one), kept. */
    private ItemStack icon(String material) {
        return icons.computeIfAbsent(material, m -> {
            ResourceLocation id = ResourceLocation.tryParse(m);
            Material mat = id == null ? null : ClientMaterials.on(Minecraft.getInstance().level).get(id);
            if (mat == null || mat.forms().isEmpty())
                return ItemStack.EMPTY;
            ResourceLocation item = mat.forms().getOrDefault("raw", mat.forms().values().iterator().next());
            return BuiltInRegistries.ITEM.getOptional(item).map(ItemStack::new).orElse(ItemStack.EMPTY);
        });
    }

    /** A step in words: "Cut sliced, beef". */
    private Component words(PrepRecipe.Step s) {
        Component kind = Component.translatable("gui.feedback.recipe.step." + PrepRecipe.WORDS[s.kind()]);
        Component of = switch (s.kind()) {
            case PrepRecipe.CUT -> Component.translatable("prep.feedback.cut.level." + Math.min(2, s.arg())).append(", ").append(materialName(s.material()));
            case PrepRecipe.PLATE -> materialName(s.material()).copy().append(" ").append(zoneName(s.arg()));
            case PrepRecipe.SHAPE -> Component.literal(s.what()).append(", ").append(materialName(s.material()));
            case PrepRecipe.SERVE -> Component.translatable("item." + safe(s.what()));
            default -> materialName(s.material());
        };
        return Component.empty().append(kind).append(": ").append(of);
    }

    private static String safe(String type) {
        ResourceLocation id = ResourceLocation.tryParse(type);
        return id == null ? "" : id.getNamespace() + "." + id.getPath();
    }

    /** The name of zone {@code k} of the dish the recording served. */
    private Component zoneName(int k) {
        var design = recorded().design();
        if (design.isEmpty())
            return Component.empty();
        var type = GearData.on(Minecraft.getInstance().level).dishes().get(design.get().type());
        DishZones zones = DishZones.of(type);
        return k < zones.count() ? Component.translatable("gui.feedback.prep_counter.zone_name." + zones.cells().get(k).name()) : Component.empty();
    }

    // --- layout --------------------------------------------------------------------------------

    private int stripX() {
        return left + MARGIN + 8;
    }

    private int stripY() {
        return top + PartBenchMenu.BOARD_H - CELL_H - 18;
    }

    private int cellAt(double mx, double my) {
        for (int i = 0; i < SHOWN; i++)
            if (scroll + i < plan.size() && in(mx, my, stripX() + i * CELL_DX, stripY(), CELL_W, CELL_H))
                return scroll + i;
        return -1;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // --- drawing -------------------------------------------------------------------------------

    void draw(GuiGraphics g, int left, int top, int mx, int my, float partial) {
        this.left = left;
        this.top = top;
        Font font = font();
        g.drawString(font, Component.translatable("gui.feedback.recipe.title"), left + MARGIN, top + 9, skin.ink(), false);
        int nx = left + 82, nw = PartBenchMenu.W - 82 - MARGIN;
        skin.inset(g, nx, top + 5, nw, 14);
        String shown = name.toString();
        if (shown.isEmpty() && !nameFocus)
            g.drawString(font, Component.translatable("gui.feedback.recipe.name_hint"), nx + 4, top + 9, skin.dim(), false);
        else
            g.drawString(font, shown + (nameFocus && System.currentTimeMillis() / 400 % 2 == 0 ? "_" : ""), nx + 4, top + 9, skin.ink(), false);
        PrepRecipe r = recorded();
        // the status: what the paper is doing
        Component status = menu.paper().isEmpty() ? Component.translatable("gui.feedback.recipe.no_paper")
                : !editable() ? Component.translatable(r.steps().isEmpty() ? "gui.feedback.recipe.not_paper" : "gui.feedback.recipe.written_note")
                : r.steps().isEmpty() ? Component.translatable("gui.feedback.recipe.recording_empty")
                : r.done() ? Component.translatable("gui.feedback.recipe.done") : Component.translatable("gui.feedback.recipe.recording");
        g.drawString(font, status, left + MARGIN, top + 26, r.done() || !editable() ? skin.accent() : skin.dim(), false);
        drawPlan(g, font, r);
        drawStrip(g, font, r, mx, my);
        if (!menu.paper().isEmpty() && editable() && !writable() && !plan.isEmpty())
            g.drawString(font, Component.translatable("gui.feedback.recipe.incomplete"), left + MARGIN, top + PartBenchMenu.BOARD_H - 10, skin.warn(), false);
    }

    /** The plan: what the steps as they stand make, one line each, so a trim or a new material shows at once. */
    private void drawPlan(GuiGraphics g, Font font, PrepRecipe r) {
        if (plan.isEmpty())
            return;
        skin.inset(g, left + MARGIN - 3, top + PLAN_Y - 3, PartBenchMenu.W - 2 * MARGIN + 6, PLAN_LINES * 10 + 6);
        int y = top + PLAN_Y, rests = 0, lines = 0;
        for (int i = 0; i < plan.size() && lines < PLAN_LINES; i++) {
            PrepRecipe.Step s = step(i);
            if (s.rest() > 0)
                rests++;
            if (s.kind() == PrepRecipe.SEAT || s.kind() == PrepRecipe.SHAPE || s.kind() == PrepRecipe.PLATE || s.kind() == PrepRecipe.SERVE) {
                g.drawString(font, font.plainSubstrByWidth(words(s).getString(), PartBenchMenu.W - 2 * MARGIN - 4), left + MARGIN, y, skin.ink(), false);
                y += 10;
                lines++;
            }
        }
        if (rests > 0 && lines < PLAN_LINES)
            g.drawString(font, Component.translatable("gui.feedback.recipe.rests", rests), left + MARGIN, y, skin.dim(), false);
    }

    private void drawStrip(GuiGraphics g, Font font, PrepRecipe r, int mx, int my) {
        int y = stripY();
        skin.inset(g, stripX() - 10, y - 3, SHOWN * CELL_DX + 18, CELL_H + 6);
        if (plan.isEmpty()) {
            g.drawString(font, Component.translatable("gui.feedback.recipe.strip_empty"), stripX(), y + 18, skin.dim(), false);
            return;
        }
        if (scroll > 0)
            g.drawString(font, "<", stripX() - 8, y + 18, skin.ink(), false);
        if (scroll + SHOWN < plan.size())
            g.drawString(font, ">", stripX() + SHOWN * CELL_DX - 2, y + 18, skin.ink(), false);
        for (int i = 0; i < SHOWN && scroll + i < plan.size(); i++) {
            int at = scroll + i, x = stripX() + i * CELL_DX;
            PrepRecipe.Step s = step(at);
            boolean over = in(mx, my, x, y, CELL_W, CELL_H), on = at == selected;
            skin.row(g, x, y, CELL_W, CELL_H, on, over);
            // the step's word, scaled to fit the cell
            g.pose().pushPose();
            g.pose().translate(x + 3, y + 4, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            String word = font.plainSubstrByWidth(Component.translatable("gui.feedback.recipe.step." + PrepRecipe.WORDS[s.kind()]).getString(), 40);
            g.drawString(font, word, 0, 0, skin.ink(), false);
            g.pose().popPose();
            ItemStack pic = icon(s.material());
            if (!pic.isEmpty())
                g.renderItem(pic, x + (CELL_W - 16) / 2, y + 16);
            // a number a step carries: the cut level, the zone's place
            if (s.kind() == PrepRecipe.CUT || s.kind() == PrepRecipe.PLATE)
                g.drawString(font, Integer.toString(s.kind() == PrepRecipe.CUT ? s.arg() : s.arg() + 1), x + 4, y + CELL_H - 11, skin.dim(), false);
            // a wait before it: one bar for a rest, two for a long one
            for (int b = 0; b < s.rest(); b++)
                g.fill(x - 2 + b * 2, y + 6, x - 1 + b * 2, y + CELL_H - 6, 0xFF000000 | skin.accent() & 0xFFFFFF);
            if (editable())
                g.drawString(font, "x", x + CELL_W - 8, y + 3, skin.warn(), false);
        }
    }

    void overlay(GuiGraphics g, int mx, int my) {
        if (stampAt > 0)
            GuiStyle.stamp(g, Component.translatable("gui.feedback.recipe.written"), left + PartBenchMenu.W / 2f, top + 120f,
                    System.currentTimeMillis() - stampAt, skin.accent() & 0xFFFFFF);
    }

    boolean popupActive() {
        return false;
    }

    void tooltip(GuiGraphics g, int mx, int my) {
        int i = cellAt(mx, my);
        if (i < 0)
            return;
        PrepRecipe.Step s = step(i);
        List<Component> lines = new ArrayList<>();
        lines.add(words(s));
        if (s.rest() > 0)
            lines.add(Component.translatable("gui.feedback.recipe.rest." + s.rest()).withStyle(net.minecraft.ChatFormatting.GRAY));
        if (editable())
            lines.add(Component.translatable(s.material().isEmpty() ? "gui.feedback.recipe.tip.fixed" : "gui.feedback.recipe.tip.step").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        List<net.minecraft.util.FormattedCharSequence> split = new ArrayList<>();
        for (Component c : lines)
            split.addAll(font().split(c, 190));
        g.renderTooltip(font(), split, mx, my);
    }

    // --- input ---------------------------------------------------------------------------------

    boolean mouseClicked(double mx, double my, int button) {
        nameFocus = in(mx, my, left + 82, top + 5, PartBenchMenu.W - 82 - MARGIN, 14);
        if (nameFocus)
            return true;
        int i = cellAt(mx, my);
        if (i < 0) {
            if (in(mx, my, stripX() - 10, stripY(), 10, CELL_H) && scroll > 0)
                scroll--;
            else if (in(mx, my, stripX() + SHOWN * CELL_DX - 4, stripY(), 12, CELL_H) && scroll + SHOWN < plan.size())
                scroll++;
            return false;
        }
        if (!editable()) {
            return true;
        }
        int x = stripX() + (i - scroll) * CELL_DX;
        // trim: the x in the cell's corner
        if (in(mx, my, x + CELL_W - 10, stripY(), 10, 10)) {
            skin.cue(GuiSkin.Cue.REJECT);
            plan.remove(i);
            selected = -1;
            scroll = Mth.clamp(scroll, 0, Math.max(0, plan.size() - SHOWN));
            return true;
        }
        // a food on the cursor gives the step its material
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            Optional<Material.Located> what = Material.find(ClientMaterials.on(Minecraft.getInstance().level), carried);
            if (what.isPresent() && !step(i).material().isEmpty()) {
                skin.cue(GuiSkin.Cue.SEAT, null, 1f);
                plan.set(i, new Entry(plan.get(i).from(), what.get().id().toString()));
            } else
                skin.cue(GuiSkin.Cue.REJECT);
            return true;
        }
        selected = i;
        dragging = true;
        GuiSkin.play(skin.click(), 1f);
        return true;
    }

    /** A selected step dragged over another takes its place. */
    boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging || selected < 0)
            return false;
        int over = cellAt(mx, my);
        if (over >= 0 && over != selected) {
            Entry moved = plan.remove(selected);
            plan.add(over, moved);
            selected = over;
        }
        return true;
    }

    boolean mouseReleased(double mx, double my, int button) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    boolean mouseScrolled(double mx, double my, double scrollY) {
        if (!in(mx, my, stripX() - 10, stripY() - 3, SHOWN * CELL_DX + 18, CELL_H + 6))
            return false;
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, plan.size() - SHOWN));
        return true;
    }

    boolean keyPressed(int key, int scan, int modifiers) {
        if (!nameFocus)
            return false;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && name.length() > 0)
            name.setLength(name.length() - 1);
        else if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)
            nameFocus = false;
        return true;
    }

    boolean charTyped(char c, int modifiers) {
        if (!nameFocus || c < 32 || name.length() >= MAX_NAME)
            return false;
        name.append(c);
        return true;
    }
}
