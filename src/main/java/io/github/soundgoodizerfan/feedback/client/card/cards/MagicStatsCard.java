// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/**
 * What a material is to magic: a bar for each element pair, split where the material leans (the element's colour from the left, the
 * mirror's from the right, a null pair crossed out), then its mana figures and the spell school it lends best.
 */
public record MagicStatsCard(ResourceLocation id, Material material) implements CardView {

    public static final int WIDTH_PX = 168, HEIGHT_PX = 200;

    private static final int NAME_TOP = 22, ROWS_TOP = 34, ROW = 19, BAR_DROP = 9, BAR = 7;
    private static final int FOOT_TOP = ROWS_TOP + 7 * ROW + 2, LINE = 9;
    private static final int TITLE = 0xFF3F3F3F, INK = 0xFF262626, EDGE = 0xFF1E1E1E, EMPTY = 0xFFE8E8E8;

    /** Only materials with an item to point at get a card. */
    public static List<MagicStatsCard> cards(Map<ResourceLocation, Material> materials) {
        List<MagicStatsCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (!m.shownStacks(id).isEmpty())
                out.add(new MagicStatsCard(id, m));
        });
        return out;
    }

    /** The footer's lines: mana capacity and flow, and the school when Iron's Spells is loaded. */
    @Override
    public int contentHeight() {
        return FOOT_TOP + LINE * (ModList.get().isLoaded("irons_spellbooks") ? 3 : 2);
    }

    @Override
    public int width() {
        return WIDTH_PX;
    }

    @Override
    public int height() {
        return HEIGHT_PX;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.magic_stats");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addInputSlot(WIDTH_PX / 2 - 8, 2).setStandardSlotBackground().addItemStacks(material.shownStacks(id));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        var materials = ClientMaterials.get();
        String name = font.plainSubstrByWidth(Component.translatable("material." + id.getNamespace() + "." + id.getPath()).getString()
                .toUpperCase(Locale.ROOT), WIDTH_PX - 2);
        graphics.drawString(font, name, (WIDTH_PX - font.width(name)) / 2, NAME_TOP, TITLE, false);
        int y = ROWS_TOP;
        for (AttunementElement element : AttunementElement.values()) {
            graphics.drawString(font, element.label(false), 1, y, INK, false);
            Component mirror = element.label(true);
            graphics.drawString(font, mirror, WIDTH_PX - 1 - font.width(mirror), y, INK, false);
            bar(graphics, y + BAR_DROP, element, AttunementField.isNull(material, element, materials), AttunementField.lean(material, element, materials));
            for (ResourceLocation anchor : ANCHORS) {
                Material m = materials.get(anchor);
                if (m != null && !AttunementField.isNull(m, element, materials))
                    graphics.fill(tickX(AttunementField.lean(m, element, materials)), y + BAR_DROP + BAR + 1, tickX(AttunementField.lean(m, element, materials)) + 1, y + BAR_DROP + BAR + 4, INK);
            }
            y += ROW;
        }
        int line = FOOT_TOP;
        for (Component text : foot(materials)) {
            CardText.title(graphics, font, text.getString(), 1, line, WIDTH_PX - 2, INK);
            line += LINE;
        }
    }

    private static void bar(GuiGraphics graphics, int top, AttunementElement element, boolean none, float lean) {
        int left = 1, right = WIDTH_PX - 1;
        graphics.fill(left, top, right, top + BAR, EDGE);
        int inner = right - left - 2;
        if (none) {
            graphics.fill(left + 1, top + 1, right - 1, top + BAR - 1, EMPTY);
            for (int x = 0; x < inner; x++) {
                int drop = Math.round(x * (BAR - 3) / (float) (inner - 1));
                graphics.fill(left + 1 + x, top + 1 + drop, left + 2 + x, top + 2 + drop, EDGE);
                graphics.fill(left + 1 + x, top + BAR - 2 - drop, left + 2 + x, top + BAR - 1 - drop, EDGE);
            }
            return;
        }
        int split = left + 1 + Math.round(inner * (lean + 1f) / 2f);
        graphics.fill(left + 1, top + 1, split, top + BAR - 1, 0xFF000000 | element.colour(false));
        graphics.fill(split, top + 1, right - 1, top + BAR - 1, 0xFF000000 | element.colour(true));
        int mark = Math.min(right - 2, Math.max(left + 1, split));
        graphics.fill(mark, top, mark + 1, top + BAR + 1, EDGE);
    }

    private List<Component> foot(Map<ResourceLocation, Material> materials) {
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("feedback.jei.magic_stats.mana_capacity", Math.round(AttunementField.manaCapacity(material, materials))));
        out.add(Component.translatable("feedback.jei.magic_stats.mana_flow", Math.round(AttunementField.manaFlow(material, materials))));
        if (ModList.get().isLoaded("irons_spellbooks")) {
            String school = MagicGear.bestSchool(material, materials);
            out.add(MagicGear.lends(material, school, materials)
                    ? Component.translatable("feedback.jei.magic_stats.school", Component.translatable(
                            "gui.feedback.blueprint_table.magic." + school.substring(school.indexOf(':') + 1) + ".label"))
                    : Component.translatable("feedback.jei.magic_stats.school.none"));
        }
        return out;
    }

    /** Vanilla things the player knows, read against each bar by their own lean: a wood, a stone, iron and diamond. */
    private static final List<ResourceLocation> ANCHORS = List.of(ResourceLocation.fromNamespaceAndPath("feedback", "birch"),
            ResourceLocation.fromNamespaceAndPath("feedback", "granite"), ResourceLocation.fromNamespaceAndPath("feedback", "iron"),
            ResourceLocation.fromNamespaceAndPath("feedback", "diamond"));

    private static int tickX(float lean) {
        return 2 + Math.round((WIDTH_PX - 5) * (lean + 1f) / 2f);
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        var all = ClientMaterials.get();
        // The unit hovers: what mana capacity and flow measure, against iron and diamond.
        int footRow = Math.floorDiv(mouseY - FOOT_TOP, LINE);
        if (footRow >= 0 && footRow < 2 && mouseY >= FOOT_TOP) {
            Material iron = all.get(ANCHORS.get(2)), diamond = all.get(ANCHORS.get(3));
            if (iron != null && diamond != null)
                return List.of(footRow == 0
                        ? Component.translatable("feedback.jei.magic_stats.mana_capacity.tip", Math.round(AttunementField.manaCapacity(iron, all)), Math.round(AttunementField.manaCapacity(diamond, all)))
                        : Component.translatable("feedback.jei.magic_stats.mana_flow.tip", Math.round(AttunementField.manaFlow(iron, all)), Math.round(AttunementField.manaFlow(diamond, all))));
        }
        int rowAt = Math.floorDiv(mouseY - ROWS_TOP, ROW), into = mouseY - ROWS_TOP - rowAt * ROW;
        if (rowAt >= 0 && rowAt < AttunementElement.values().length && into >= BAR_DROP + BAR && into <= BAR_DROP + BAR + 5)
            for (ResourceLocation anchor : ANCHORS) {
                Material m = all.get(anchor);
                AttunementElement e = AttunementElement.values()[rowAt];
                if (m != null && !AttunementField.isNull(m, e, all) && Math.abs(mouseX - tickX(AttunementField.lean(m, e, all))) <= 1)
                    return List.of(Component.translatable("feedback.jei.anchor.mark", Component.translatable("material." + anchor.getNamespace() + "." + anchor.getPath())));
            }
        int row = Math.floorDiv(mouseY - ROWS_TOP, ROW);
        if (row < 0 || row >= AttunementElement.values().length || mouseX < 1 || mouseX >= WIDTH_PX)
            return List.of();
        AttunementElement element = AttunementElement.values()[row];
        Component tip = Component.translatable("feedback.jei.material.attuning_" + element.getSerializedName() + ".tip")
                .withStyle(ChatFormatting.GRAY);
        if (AttunementField.isNull(material, element, ClientMaterials.get()))
            return List.of(Component.translatable("feedback.jei.magic_stats.null"), tip);
        var materials = ClientMaterials.get();
        int value = Math.round(100f * AttunementField.lean(material, element, materials));
        Component side = value == 0 ? Component.translatable("feedback.jei.magic_stats.middle")
                : Component.translatable("feedback.jei.magic_stats.lean", element.label(value < 0), Math.abs(value));
        return List.of(side, Component.translatable("feedback.jei.magic_stats.holds", element.label(false),
                AttunementField.capacity(material, element, false, materials), element.label(true),
                AttunementField.capacity(material, element, true, materials)), tip);
    }
}
