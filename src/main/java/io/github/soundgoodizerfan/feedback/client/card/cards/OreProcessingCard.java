// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientThermalProcesses;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.OreLadder;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The ore ladder of one bearing ore, drawn as a chain: the rock, a station slot over an arrow, the crushed ore, the separators over an arrow,
 * the concentrate, and the leach or smelt over an arrow to the liquor or metal. Under each stage a bar of how much of its metal that stage pays,
 * with the ingots one piece gives. Nothing is authored here: the figures are {@link OreLadder}'s and the leach or smelt row is found in the thermal table
 * the client already holds, so a pack's ore appears with no data of its own. A chain with no further stage just ends at the concentrate.
 */
public record OreProcessingCard(ResourceLocation id, Material material) implements CardView {

    private static final int WIDTH = 200, HEIGHT = 96, STAGE_Y = 32, STATION_Y = 12, SPACING = 55, BAR_W = 36;
    private static final int BAR = 0xFF3C7FA8, TRACK = 0xFF8B8B8B, VALUE = 0xFF262626, LABEL = 0xFF7A7A7A;

    /** One card per ore: a material that has a concentrate form is a bearer on the ladder. */
    public static List<OreProcessingCard> cards(Map<ResourceLocation, Material> materials) {
        List<OreProcessingCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.item(id, "concentrate").isPresent())
                out.add(new OreProcessingCard(id, m));
        });
        return out;
    }

    private static float share(Material m) {
        return m.get(MaterialFacets.BEARS).values().stream().max(Float::compare).orElse(1f);
    }

    /** The row that takes this ore's concentrate and does chemistry or smelting to it, if any. */
    private static Optional<ThermalProcess> route(OreProcessingCard card) {
        Optional<ItemStack> concentrate = card.material().stack(card.id(), "concentrate");
        if (concentrate.isEmpty())
            return Optional.empty();
        Optional<ThermalProcess> first = takes(concentrate.get());
        // A sulfide roasts to a calcine first: the card shows the row that leaches it.
        if (first.isPresent() && card.material().stack(card.id(), "calcine").map(c -> ItemStack.isSameItem(c, first.get().result())).orElse(false))
            return takes(first.get().result()).or(() -> first);
        return first;
    }

    private static Optional<ThermalProcess> takes(ItemStack stack) {
        return ClientThermalProcesses.get().stream()
                .filter(p -> p.reaction().isPresent() && !p.inputs().isEmpty() && p.inputs().stream().anyMatch(i -> i.test(stack)))
                .findFirst();
    }

    /** Whether that row leaches into a liquor (tier 3) rather than smelting the concentrate (tier 2's ceiling). */
    private static boolean leaches(Optional<ThermalProcess> row) {
        if (row.isEmpty() || row.get().reaction().get().fluidOutputs().isEmpty())
            return false;
        return !row.get().reaction().get().fluidOutputs().get(0).fluid().getPath().startsWith("molten_");
    }

    private static String ingots(float share, float recovery) {
        return Readout.number(share * OreLadder.ORE_CONTENT * recovery);
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The row of slots under the yields: the tailings, and what the last stage leaves. */
    private static final int LOW_Y = 76;

    /** The yield text ends at the stage's figure line; the low slots reach further when the card has them. */
    @Override
    public int contentHeight() {
        boolean low = material.stack(id, "tailings").isPresent() || route(this).map(r -> !r.result().isEmpty()).orElse(false);
        return low ? LOW_Y + SLOT_END : STAGE_Y + 29 + 9;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.ore_processing");
    }

    private static int stageX(int i) {
        return 1 + i * SPACING;
    }

    /** A station slot over the arrow after stage {@code gap}. */
    private static void station(CardLayout builder, int gap, String key, ItemStack... stations) {
        var slot = builder.addSlot(CardSlot.Role.CATALYST, stageX(gap) + 18 + (SPACING - 18 - 16) / 2, STATION_Y).setStandardSlotBackground()
                .addTooltip(Component.translatable("feedback.jei.ore_processing." + key));
        for (ItemStack s : stations)
            slot.addItemStack(s);
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        Material m = material;
        String[] rungs = {"lump", "crushed", "concentrate"};
        for (int i = 0; i < rungs.length; i++) {
            String form = i == 0 && m.item(id, "lump").isEmpty() ? "raw" : rungs[i];
            builder.addSlot(i == 0 ? CardSlot.Role.INPUT : CardSlot.Role.OUTPUT, stageX(i), STAGE_Y).setStandardSlotBackground()
                    .addItemStacks(m.stack(id, form).map(List::of).orElse(List.of()));
        }
        station(builder, 0, "crush", new ItemStack(FItems.MECHANICAL_HAMMER.get()), new ItemStack(FItems.ROLLING_MILL.get()));
        station(builder, 1, "separate", new ItemStack(FWeapons.MIXER_ITEM.get()), new ItemStack(FModular.ELECTROMAGNET.get()),
                new ItemStack(FItems.OPTICAL_TERMINAL.get()));
        Optional<ThermalProcess> row = route(this);
        if (row.isPresent()) {
            boolean leach = leaches(row);
            station(builder, 2, leach ? "leach" : "smelt", new ItemStack(leach ? FItems.REACTOR.get() : FModular.CRUCIBLE.get()));
            var out = row.get().reaction().get().fluidOutputs();
            if (!out.isEmpty())
                builder.addSlot(CardSlot.Role.OUTPUT, stageX(3), STAGE_Y).setOutputSlotBackground()
                        .addFluidStack(BuiltInRegistries.FLUID.get(out.get(0).fluid()), out.get(0).mb())
                        .setFluidRenderer(Math.max(1, out.get(0).mb()), false, 16, 16);
            if (!row.get().result().isEmpty())
                builder.addSlot(CardSlot.Role.OUTPUT, stageX(3), LOW_Y).setStandardSlotBackground().addItemStack(row.get().result());
        }
        m.stack(id, "tailings").ifPresent(t -> builder.addSlot(CardSlot.Role.OUTPUT, stageX(2), LOW_Y).setOutputSlotBackground().addItemStack(t)
                .addTooltip(Component.translatable("feedback.jei.ore_processing.tailings")));
        return builder.slots();
    }

    private float[] recoveries(boolean leach) {
        return new float[] {OreLadder.MELT, OreLadder.CRUSHED, OreLadder.CONCENTRATE, leach ? OreLadder.LEACH : OreLadder.CONCENTRATE};
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        Optional<ThermalProcess> row = route(this);
        float[] rec = recoveries(leaches(row));
        for (int i = 0; i < (row.isPresent() ? 4 : 3); i++)
            if (mouseX >= stageX(i) && mouseX < stageX(i) + BAR_W && mouseY >= STAGE_Y + 19 && mouseY < STAGE_Y + 38)
                return List.of(Component.translatable("feedback.jei.ore_processing.pays", ingots(share(material), rec[i]), Readout.number(rec[i] * 100f)));
        return List.of();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + id.getNamespace() + "." + id.getPath()).getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        Optional<ThermalProcess> row = route(this);
        float[] rec = recoveries(leaches(row));
        int stages = row.isPresent() ? 4 : 3;
        for (int i = 0; i < stages; i++) {
            if (i < stages - 1 || row.isPresent() && i < 3)
                CardText.arrow(graphics, stageX(i) + 20, STAGE_Y + 8, SPACING - 24);
            // The yield under the stage: a bar of the share of its metal, and the ingots one piece pays.
            graphics.fill(stageX(i), STAGE_Y + 21, stageX(i) + BAR_W, STAGE_Y + 26, TRACK);
            graphics.fill(stageX(i), STAGE_Y + 21, stageX(i) + Math.round(Math.min(1f, rec[i]) * BAR_W), STAGE_Y + 26, BAR);
            String text = ingots(share(material), rec[i]);
            graphics.drawString(font, text, stageX(i), STAGE_Y + 29, VALUE, false);
            graphics.drawString(font, Component.translatable("feedback.jei.ore_processing.ingots"), stageX(i) + font.width(text) + 2, STAGE_Y + 29, LABEL, false);
        }
    }
}
