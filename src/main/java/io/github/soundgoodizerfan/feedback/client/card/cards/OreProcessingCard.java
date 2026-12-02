// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientThermalProcesses;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.OreLadder;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * The ore ladder of one bearing ore (spec: staged ore processing): four tiers from the raw rock down, each with what you do, the machine,
 * and the ingots of metal one piece pays at that stage. Nothing is authored here: the figures are {@link OreLadder}'s and the leach or
 * smelt row is found in the thermal table the client already holds, so a pack's ore appears with no data of its own.
 */
public record OreProcessingCard(ResourceLocation id, Material material) implements CardView {





    private static final int WIDTH = 200, HEIGHT = 148, TIER = 32, TOP = 16, TEXT_X = 22, TEXT_W = WIDTH - 22 - 20;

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
        return m.bears().values().stream().max(Float::compare).orElse(1f);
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

    /** Draws {@code text} wrapped to the room between the slot column and the right-hand slots; returns the y below it. */
    private static int line(GuiGraphics graphics, Font font, int y, Component text, int colour) {
        for (var part : font.split(text, TEXT_W)) {
            graphics.drawString(font, part, TEXT_X, y, colour, false);
            y += 10;
        }
        return y;
    }

    private static String ingots(float share, float recovery) {
        return Readout.number(share * OreLadder.ORE_CONTENT * recovery);
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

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

    @Override
    public List<CardSlot> slots() {
        var card = this;
        CardLayout builder = new CardLayout();

        Material m = card.material();
        ResourceLocation id = card.id();
        String[] rungs = {"lump", "crushed", "concentrate"};
        for (int i = 0; i < rungs.length; i++) {
            String form = i == 0 && m.item(id, "lump").isEmpty() ? "raw" : rungs[i];
            int y = TOP + i * TIER;
            builder.addSlot(i == 0 ? CardSlot.Role.INPUT : CardSlot.Role.OUTPUT, 1, y)
                    .addItemStacks(m.stack(id, form).map(List::of).orElse(List.of()));
        }
        Optional<ThermalProcess> row = route(card);
        if (row.isPresent()) {
            var out = row.get().reaction().get().fluidOutputs();
            if (!out.isEmpty())
                builder.addSlot(CardSlot.Role.OUTPUT, 1, TOP + 3 * TIER)
                        .addFluidStack(BuiltInRegistries.FLUID.get(out.get(0).fluid()), out.get(0).mb())
                        .setFluidRenderer(Math.max(1, out.get(0).mb()), false, 16, 16);
            if (!row.get().result().isEmpty())
                builder.addSlot(CardSlot.Role.OUTPUT, WIDTH - 17, TOP + 3 * TIER).addItemStack(row.get().result());
        }
        m.stack(id, "tailings").ifPresent(t -> builder.addSlot(CardSlot.Role.OUTPUT, WIDTH - 17, TOP + 2 * TIER).addItemStack(t));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + card.id().getNamespace() + "." + card.id().getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        graphics.fill(1, 12, WIDTH - 1, 13, 0x40000000);
        float share = share(card.material());
        Optional<ThermalProcess> row = route(card);
        boolean leach = leaches(row);
        float last = leach ? OreLadder.LEACH : OreLadder.CONCENTRATE;
        float[] recoveries = {OreLadder.MELT, OreLadder.CRUSHED, OreLadder.CONCENTRATE, last};
        String[] keys = {"melt", "crush", "separate", leach ? "leach" : row.isPresent() ? "smelt" : "none"};
        for (int i = 0; i < 4; i++) {
            int y = TOP + i * TIER + 1;
            int below = line(graphics, font, y, Component.translatable("feedback.jei.ore_processing." + keys[i]), 0xFF262626);
            if (i < 3 || row.isPresent())
                line(graphics, font, below, Component.translatable("feedback.jei.ore_processing.pays", ingots(share, recoveries[i]),
                        Readout.number(recoveries[i] * 100f)), 0xFF7A7A7A);
        }
    }
}
