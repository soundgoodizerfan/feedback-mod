// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.process.Board;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.process.Soldering;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * The whole way to a first Basic Electronic Circuit on one page: grind, lay traces, mount and paste,
 * solder. Every slot is a real JEI ingredient, so a click on any item opens that item's own recipes
 * (the grinding card, the coherer's craft, the alloy card). The cheapest route is the one drawn: a
 * printed board, a coherer, the narrowest solder. Built from the loaded materials, like
 * {@link SolderingCategory}.
 */
public record CircuitChainCard(ItemStack brick, ItemStack substrate, ItemStack dust, ItemStack board, ItemStack coherer,
                       List<ItemStack> solders, ItemStack pasted, ItemStack circuit) implements CardView {





    private static final int WIDTH = 136, HEIGHT = 80;
    private static final int LABEL_COLOUR = 0xFF3F3F3F, NOTE_COLOUR = 0xFF7A7A7A;

    /** One card, or none if the table has no substrate, paste or solder to build it from. */
    public static List<CircuitChainCard> cards(Map<ResourceLocation, Material> materials) {
        ResourceLocation substrate = null, paste = null;
        List<ResourceLocation> solders = new ArrayList<>();
        for (var e : materials.entrySet()) {
            Material m = e.getValue();
            if (m.item(e.getKey(), "substrate").isPresent() && m.item(e.getKey(), "brick").isPresent()
                    && (substrate == null || e.getKey().equals(Feedback.id("brick"))))
                substrate = e.getKey();
            if (paste == null && m.traits().contains(Material.Trait.PASTE) && m.item(e.getKey(), "dust").isPresent())
                paste = e.getKey();
            if (Soldering.alloy(m).isPresent() && m.item(e.getKey(), "ingot").isPresent())
                solders.add(e.getKey());
        }
        List<CircuitChainCard> out = new ArrayList<>();
        if (substrate == null || paste == null || solders.isEmpty())
            return out;
        // The narrowest window first: the cheapest solder is the one the page shows being pasted.
        solders.sort(Comparator.comparingDouble(s -> Soldering.alloy(materials.get(s)).get().window()));
        Soldering.Alloy alloy = Soldering.alloy(materials.get(solders.get(0))).get();
        ItemStack coherer = new ItemStack(FItems.COHERER.get());
        Board.Part part = new Board.Part(Board.Kind.COHERER, 1f);
        Board bare = new Board(Board.Trace.PRINTED, paste, substrate, Optional.empty(), Board.Joint.NONE, List.of());
        Board pasted = bare.mounted(part).pasted(solders.get(0));
        ItemStack circuit = Soldering.finish(board(pasted), materials, alloy.liquidus() + alloy.window() / 2f, ProcessTuning.SOLDER_DWELL_TICKS);
        List<ItemStack> ingots = new ArrayList<>();
        for (ResourceLocation s : solders)
            ingots.add(materials.get(s).stack(s, "ingot").get());
        out.add(new CircuitChainCard(materials.get(substrate).stack(substrate, "brick").get(), materials.get(substrate).stack(substrate, "substrate").get(),
                materials.get(paste).stack(paste, "dust").get(), board(bare), coherer, ingots, board(pasted), circuit));
        return out;
    }

    private static ItemStack board(Board board) {
        ItemStack stack = new ItemStack(FItems.TRACE_BOARD.get());
        stack.set(FDataComponents.BOARD.get(), board);
        return stack;
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    @Override
    public int contentHeight() {
        return rowY(3) + SLOT_END;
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
        return Component.translatable("feedback.jei.circuit_chain");
    }

    @Override
    public List<CardSlot> slots() {
        var c = this;
        CardLayout builder = new CardLayout();

        // Four small recipes, one line each: inputs, then the station (none for work by hand), then what comes out.
        row(builder, 0, List.of(List.of(c.brick())), List.of(new ItemStack(FItems.GRINDING_WHEEL.get())), c.substrate());
        row(builder, 1, List.of(List.of(c.substrate()), List.of(c.dust())), List.of(), c.board());
        // the cheapest solder is the first the slot shows
        row(builder, 2, List.of(List.of(c.board()), List.of(c.coherer()), c.solders()), List.of(), c.pasted());
        row(builder, 3, List.of(List.of(c.pasted())), List.of(new ItemStack(FItems.SOLDERING_IRON.get()), new ItemStack(FItems.REFLOW_OVEN.get())), c.circuit());
        return builder.slots();
    }

    private static void row(CardLayout builder, int step, List<List<ItemStack>> inputs, List<ItemStack> station, ItemStack out) {
        int y = rowY(step);
        for (int i = 0; i < inputs.size(); i++) {
            var slot = builder.addInputSlot(LAST_INPUT_X - 20 * (inputs.size() - 1 - i), y).setStandardSlotBackground().addItemStacks(inputs.get(i));
            if (inputs.get(i).size() > 1)
                slot.addTooltip(Component.translatable("feedback.jei.circuit_chain.cheapest"));
        }
        if (!station.isEmpty())
            builder.addSlot(CardSlot.Role.CATALYST, STATION_X, y).setStandardSlotBackground().addItemStacks(station);
        builder.addOutputSlot(OUT_X, y).setStandardSlotBackground().addItemStack(out);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < 4; i++) {
            int y = rowY(i) + 8;
            if (hasStation(i)) {
                CardText.arrow(graphics, LAST_INPUT_X + 20, y, 14);
                CardText.arrow(graphics, STATION_X + 20, y, 14);
            } else
                CardText.arrow(graphics, LAST_INPUT_X + 20, y, OUT_X - LAST_INPUT_X - 22);
        }
    }

    private static boolean hasStation(int step) {
        return step == 0 || step == 3;
    }

    /** Which step's words a point is over: the arrows. */
    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        for (int i = 0; i < 4; i++)
            if (mouseX >= LAST_INPUT_X + 18 && mouseX < OUT_X - 1 && mouseY >= rowY(i) + 2 && mouseY < rowY(i) + 14
                    && !(hasStation(i) && mouseX >= STATION_X - 1 && mouseX < STATION_X + 17))
                return List.of(Component.translatable("feedback.jei.circuit_chain.step" + (i + 1)));
        return List.of();
    }

    private static final int LAST_INPUT_X = 41, STATION_X = 80, OUT_X = 116;

    private static int rowY(int i) {
        return 1 + i * 20;
    }
}
