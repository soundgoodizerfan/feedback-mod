// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.CardAnchors;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardFlow;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.logistics.sort.SortProperty;
import io.github.soundgoodizerfan.feedback.logistics.sort.SortReader;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.process.OreLadder;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What each separator reads of a material: a magnet chip (pulled, ignored or pushed), the Curie point on a heat strip, a spark and flame test chip
 * with its verdict, and for an ore a row per method, each a station slot with a share bar (what a pass reports to the concentrate) and the host
 * rock as a slot. One card per material that any separator can tell apart; the slot is every item that is it.
 */
public record SeparationCard(ResourceLocation id, Material material) implements CardView {

    /** A plain material has the chips and the Curie strip; an ore adds its host rock and a row per method, so it is a tab of its own. */
    private static final int WIDTH = 150, ORE_WIDTH = 168, PLAIN_HEIGHT = 58, ORE_HEIGHT = 138;
    private static final int STRIP_Y = 46, HOST_Y = 60, ROWS_Y = 84, ROW = 18, BAR_X = 22, BAR_W = 90;
    private static final int TRACK = 0xFF8B8B8B, GREY = 0xFFB0B0B0, BAR = 0xFF3C7FA8, CRUSHED = 0xFF262626, LABEL = 0xFF7A7A7A, VALUE = 0xFF262626;

    public static List<SeparationCard> cards(Map<ResourceLocation, Material> materials) {
        List<SeparationCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.separation().magnetic() || m.separation().diamagnetism() > 0f || m.separation().reflectivity().isPresent() && !m.shownStacks(id).isEmpty())
                out.add(new SeparationCard(id, m));
        });
        return out;
    }

    public static List<SeparationCard> plain(Map<ResourceLocation, Material> materials) {
        return cards(materials).stream().filter(c -> !c.ore()).toList();
    }

    public static List<SeparationCard> ores(Map<ResourceLocation, Material> materials) {
        return cards(materials).stream().filter(SeparationCard::ore).toList();
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = PLAIN_HEIGHT, ORE_WIDTH_PX = ORE_WIDTH, ORE_HEIGHT_PX = ORE_HEIGHT;

    /** The chips and the Curie strip (a chip sits on it); an ore adds the host slot and a row per method. */
    @Override
    public int contentHeight() {
        int end = Math.max(CardChip.bottom(chips()), 1 + SLOT_END);
        if (ore())
            end = Math.max(end, ROWS_Y + ROW * (OreLadder.Mode.values().length - 1) + SLOT_END);
        return end;
    }

    @Override
    public int width() {
        return ore() ? ORE_WIDTH : WIDTH;
    }

    @Override
    public int height() {
        return ore() ? ORE_HEIGHT : PLAIN_HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable(ore() ? "feedback.jei.separation_ore" : "feedback.jei.separation");
    }

    private static ItemStack station(OreLadder.Mode mode) {
        return new ItemStack(switch (mode) {
            case GRAVITY -> FWeapons.MIXER_ITEM.get();
            case MAGNETIC -> FModular.ELECTROMAGNET.get();
            case OPTICAL -> FItems.OPTICAL_TERMINAL.get();
        });
    }

    private boolean ore() {
        return material.item(id, "concentrate").isPresent();
    }

    private java.util.Optional<Material> gangue() {
        return OreLadder.gangueOf(material, MaterialIngredient.materialsNow());
    }

    private float share(OreLadder.Mode mode, String form) {
        return gangue().map(g -> OreLadder.share(mode, material, g, form)).orElse(0f);
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addInputSlot(width() - 19, 1).setStandardSlotBackground().addItemStacks(material.shownStacks(id));
        if (ore()) {
            ResourceLocation host = material.separation().gangue().orElse(OreLadder.DEFAULT_GANGUE);
            var hostMaterial = MaterialIngredient.materialsNow().get(host);
            if (hostMaterial != null && !hostMaterial.shownStacks(host).isEmpty())
                builder.addSlot(CardSlot.Role.CATALYST, 1, HOST_Y).setStandardSlotBackground().addItemStacks(hostMaterial.shownStacks(host))
                        .addTooltip(Component.translatable("feedback.jei.separation.gangue"));
            OreLadder.Mode[] modes = OreLadder.Mode.values();
            for (int i = 0; i < modes.length; i++)
                builder.addSlot(CardSlot.Role.CATALYST, 1, ROWS_Y + ROW * i).setStandardSlotBackground().addItemStack(station(modes[i]))
                        .addTooltip(Component.translatable("feedback.jei.separation.ore." + modes[i].key()));
        }
        return builder.slots();
    }

    private List<CardChip> chips() {
        var sep = material.separation();
        CardFlow flow = new CardFlow(1, 14, width() - 22);
        if (sep.magnetic())
            flow.add(CardChip.Glyph.MAGNET, Component.translatable("feedback.jei.separation.pulled").getString() + " " + Readout.number(sep.magnetism() * 100f), "% iron",
                    Component.translatable("feedback.jei.separation.pulled.tip"), "feedback.jei.separation.iron.tip");
        else if (sep.diamagnetism() > 0f)
            flow.add(CardChip.Glyph.MAGNET, Component.translatable("feedback.jei.separation.pushed").getString() + " " + Readout.number(sep.diamagnetism() * 100f), "% bismuth",
                    Component.translatable("feedback.jei.separation.pushed.tip"), "feedback.jei.separation.bismuth.tip");
        else
            flow.add(CardChip.Glyph.MAGNET, Component.translatable("feedback.jei.separation.ignored").getString(), "", Component.translatable("feedback.jei.separation.ignored.tip"), null);
        var r = SortReader.of(material);
        String verdict = r.tell() >= 1f ? "clear" : r.tell() > 0.3f ? "muddy" : "fooled";
        flow.add(CardChip.Glyph.SPARK, Component.translatable("feedback.jei.separation.verdict." + verdict).getString(), "",
                Component.translatable("feedback.jei.separation.kind_test." + verdict), null);
        flow.add(CardChip.Glyph.WEIGHT, Readout.number(material.density().muPerMb()), "Mu/mB", Component.translatable("feedback.jei.separation.density.tip"), "feedback.unit.density.hover");
        if (sep.reflectivity().isPresent())
            flow.add(CardChip.Glyph.EYE, Readout.number(sep.reflectivity().get()), "", Component.translatable("feedback.jei.separation.reflectivity.tip"), null);
        List<Component> bands = new ArrayList<>(List.of(Component.translatable("feedback.jei.separation.sorts_as")));
        for (SortProperty p : new SortProperty[] {SortProperty.REFLECTIVITY, SortProperty.DENSITY, SortProperty.HARDNESS, SortProperty.KIND})
            bands.add(Component.translatable("feedback.sort.band." + SortReader.bandOf(r, p).key()));
        flow.add(CardChip.Glyph.TABLE, "", "", bands, null);
        List<CardChip> out = new ArrayList<>(flow.chips());
        if (sep.magnetic() && sep.curieTemperature().isPresent())
            out.add(CardChip.icon(CardChip.Glyph.THERMOMETER, 1, STRIP_Y - 1, List.of(Component.translatable("feedback.jei.separation.curie.tip"))));
        if (ore())
            out.add(CardChip.icon(CardChip.Glyph.CELL, 21, HOST_Y + 4, List.of(Component.translatable("feedback.jei.separation.gangue"))));
        return out;
    }

    private CardScale curie() {
        float tu = material.separation().curieTemperature().get().value();
        return CardScale.auto(12, STRIP_Y, 80, 0f, ThermalTuning.FIRE_TU_LAVA.value() * 1.25f, CardAnchors.heat(), tu, Readout.number(tu), "Tu",
                List.of(Component.translatable("feedback.jei.separation.curie.tip")), CardAnchors.unitTu());
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        if (material.separation().magnetic() && material.separation().curieTemperature().isPresent()) {
            List<Component> strip = curie().hoverAt(mouseX, mouseY);
            if (!strip.isEmpty())
                return strip;
        }
        if (ore()) {
            OreLadder.Mode[] modes = OreLadder.Mode.values();
            for (int i = 0; i < modes.length; i++) {
                int y = ROWS_Y + ROW * i;
                if (mouseX >= BAR_X && mouseX <= width() && mouseY >= y && mouseY < y + 16)
                    return List.of(share(modes[i], "dust") <= 0f ? Component.translatable("feedback.jei.separation.ore.none")
                            : Component.translatable("feedback.jei.separation.ore.share", Math.round(share(modes[i], "dust") * 100f), Math.round(share(modes[i], "crushed") * 100f)));
            }
        }
        return List.of();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable("material." + id.getNamespace() + "." + id.getPath()).getString().toUpperCase(Locale.ROOT),
                1, 1, width() - 22, 0xFF3F3F3F);
        if (material.separation().magnetic() && material.separation().curieTemperature().isPresent())
            curie().draw(graphics);
        if (ore()) {
            graphics.fill(1, ROWS_Y - 4, width() - 1, ROWS_Y - 3, 0x40000000);
            for (int i = 0; i < OreLadder.Mode.values().length; i++) {
                var mode = OreLadder.Mode.values()[i];
                int y = ROWS_Y + ROW * i;
                float dust = share(mode, "dust"), crushed = share(mode, "crushed");
                graphics.fill(BAR_X, y + 5, BAR_X + BAR_W, y + 11, dust <= 0f ? GREY : TRACK);
                if (dust > 0f) {
                    graphics.fill(BAR_X, y + 5, BAR_X + Math.round(Math.min(1f, dust) * BAR_W), y + 11, BAR);
                    graphics.fill(BAR_X + Math.round(Math.min(1f, crushed) * BAR_W), y + 3, BAR_X + Math.round(Math.min(1f, crushed) * BAR_W) + 1, y + 13, CRUSHED);
                    String text = Math.round(dust * 100f) + "%";
                    graphics.drawString(font, text, BAR_X + BAR_W + 3, y + 4, VALUE, false);
                    graphics.drawString(font, Component.translatable("feedback.jei.separation.a_pass"), BAR_X + BAR_W + 3 + font.width(text) + 2, y + 4, LABEL, false);
                }
            }
        }
        CardChip.drawAll(graphics, chips());
    }
}
