// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintChecklist;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprintItem;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularModifiers;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.GunTooltip;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * A blueprint as a recipe card (a cooking recipe, not a crafting one): its title and credit, then the parts to make with their materials,
 * shapes and axis values, then the nominal figures the drawing comes to. Opened by right-clicking a blueprint; read from the design the stack carries, so nothing goes to the server.
 */
public class BlueprintCardScreen extends Screen {

    private static final int MAX_W = 520, ROW_H = 11;
    /** A part row's text starts this far right of its number and box. */
    private static final int BOX_W = 38;
    private static final int HELD = 0xFF2E7D32;
    private static final GuiSkin SKIN = GuiSkin.BLUEPRINT;

    private final Opening opening = new Opening(SKIN);
    private final Component heading;
    private final Component credit;
    private final List<BlueprintChecklist.Row> rows;
    private final List<Component> nominal;
    private final List<Line> lines = new java.util.ArrayList<>();
    private int w, h, visibleRows;
    private final GuiStyle.RowList list = new GuiStyle.RowList(ROW_H, 1);

    private BlueprintCardScreen(ItemStack sheet, ModularDesign design) {
        super(Component.translatable("screen.feedback.blueprint_card"));
        BlueprintCredit c = BlueprintCredit.of(sheet);
        Component typeName = Component.translatable("item." + design.type().getNamespace() + "." + design.type().getPath());
        heading = c != null && c.titleLine() != null ? c.titleLine() : typeName;
        credit = c == null ? null : c.line();
        rows = BlueprintChecklist.rows(design, held(), ClientMaterials.get(), ModularTypes.known());
        nominal = nominal(sheet, design);
    }

    /** One wrapped line of the card; a part row's carries its row, and its number and box on the first line. */
    private record Line(net.minecraft.util.FormattedCharSequence text, int color, int indent, String mark, BlueprintChecklist.Row row) {}

    /** What the drawing comes to: its edge, its words, and the figures it bakes to if made exactly. */
    private static List<Component> nominal(ItemStack sheet, ModularDesign design) {
        List<Component> out = new java.util.ArrayList<>();
        out.add(Component.translatable("tooltip.feedback.modular.edge." + design.edge().getSerializedName()));
        ModularType type = ModularTypes.known(design.type());
        ModularFigures figures = ModularStacks.figures(sheet);
        if (type == null)
            return out;
        if (figures == null) {
            BenchUses.of(design, type).stream().filter(u -> !u.id().startsWith(ModularMeasures.AXIS)).forEach(u -> out.add(u.line()));
            return out;
        }
        ModularModifiers.of(design, type, figures).forEach(m -> out.add(m.line()));
        GunSpec gun = GunSpec.of(design, type, ClientMaterials.get()).orElse(null);
        GunFigures shot = gun == null ? null : GunFigures.of(figures);
        if (shot != null) {
            out.add(GunTooltip.build(gun));
            GunTooltip.fittings(gun).ifPresent(out::add);
            out.addAll(GunTooltip.figures(shot));
        } else {
            out.addAll(ModularBlueprintItem.figures(figures, type, design, false));
        }
        // The family's own numbers, as the Blueprint Table lists them; the axes are on the part rows.
        BenchUses.of(design, type).stream().filter(u -> !u.id().startsWith(ModularMeasures.AXIS)).forEach(u -> out.add(u.line()));
        return out;
    }

    /** What the player carries, ticked against the drawing. */
    private static List<ItemStack> held() {
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : p.getInventory().items;
    }

    /** Opens the card of {@code sheet} if it holds a design. */
    public static void open(ItemStack sheet) {
        ModularDesign design = ModularStacks.design(sheet);
        if (design != null)
            Minecraft.getInstance().setScreen(new BlueprintCardScreen(sheet, design));
    }

    /** Sized to the window: as wide as it allows, and as tall as the wrapped card needs. */
    private void size() {
        w = Math.min(width - 24, MAX_W);
        wrap(w - 28);
        visibleRows = Math.max(3, Math.min(lines.size(), (height - 82) / ROW_H));
        h = 62 + visibleRows * ROW_H;
        list.view(visibleRows * ROW_H);
        list.size(lines.size());
    }

    /** Wraps every entry to {@code textW}, so nothing on the card has to slide. */
    private void wrap(int textW) {
        lines.clear();
        for (int i = 0; i < rows.size(); i++) {
            BlueprintChecklist.Row row = rows.get(i);
            int color = row.held() ? HELD : SKIN.ink();
            String mark = (i + 1) + ". " + (row.held() ? "[x]" : "[ ]");
            for (var part : font.split(row.text(), textW - BOX_W)) {
                lines.add(new Line(part, color, BOX_W, mark, row));
                mark = null;
            }
        }
        add(Component.translatable("gui.feedback.blueprint_card.nominal"), textW, SKIN.dim());
        nominal.forEach(entry -> add(entry, textW, SKIN.ink()));
    }

    private void add(Component entry, int textW, int color) {
        for (var part : font.split(entry, textW))
            lines.add(new Line(part, color, 0, null, null));
    }

    private int left() {
        return (width - w) / 2;
    }

    private int top() {
        return (height - h) / 2;
    }

    @Override
    protected void init() {
        size();
        opening.start();
        addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), left() + w - 70, top() + h - 22, 60, 14));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        int x = left(), y = top();
        opening.render(g, width, height, x, y, w, h, () -> {
            SKIN.panel(g, x, y, w, h);
            g.drawString(font, heading, x + (w - font.width(heading)) / 2, y + 10, SKIN.ink(), false);
            if (credit != null)
                g.drawString(font, credit, x + (w - font.width(credit)) / 2, y + 21, SKIN.dim(), false);
            SKIN.inset(g, x + 8, y + 34, w - 16, h - 60);
            BlueprintChecklist.Row[] tipRow = {null};
            list.update(SKIN);
            list.begin(g, x + 9, y + 39, w - 18);
            for (int r = 0; r < list.drawn(); r++) {
                Line line = lines.get(list.first() + r);
                int ry = y + 39 + r * ROW_H - list.offset();
                if (line.mark() != null)
                    g.drawString(font, line.mark(), x + 13, ry, line.color(), false);
                g.drawString(font, line.text(), x + 13 + line.indent(), ry, line.color(), false);
                if (line.row() != null && mouseX >= x + 13 && mouseX < x + w - 15 && mouseY >= ry && mouseY < ry + ROW_H
                        && mouseY >= y + 36 && mouseY < y + 36 + visibleRows * ROW_H + 4)
                    tipRow[0] = line.row();
            }
            list.end(g);
            list.bar(g, SKIN, x + w - 12, y + 36, visibleRows * ROW_H + 4);
            g.drawString(font, Component.translatable("gui.feedback.blueprint_card.hint"), x + 10, y + h - 19, SKIN.dim(), false);
            super.render(g, mouseX, mouseY, partialTick);
            if (tipRow[0] != null)
                g.renderTooltip(font, Component.translatable(tipRow[0].held()
                        ? "gui.feedback.blueprint_card.have" : "gui.feedback.blueprint_card.missing"), mouseX, mouseY);
        });
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        list.wheel(scrollY);
        return true;
    }

    /** The dimming is the opening's. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClose() {
        opening.close();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return !opening.settled() || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return opening.closing() || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
