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





    private static final int WIDTH = 168, HEIGHT = 150;
    private static final int LABEL_COLOUR = 0xFF3F3F3F, NOTE_COLOUR = 0xFF7A7A7A;
    private static final int[] ROWS = {2, 26, 50, 74};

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

        // 1 grind: brick on a grinding wheel.
        builder.addSlot(CardSlot.Role.INPUT, 64, ROWS[0]).setStandardSlotBackground().addItemStack(c.brick());
        builder.addSlot(CardSlot.Role.CATALYST, 84, ROWS[0]).setStandardSlotBackground().addItemStack(new ItemStack(FItems.GRINDING_WHEEL.get()));
        builder.addSlot(CardSlot.Role.OUTPUT, 144, ROWS[0]).setOutputSlotBackground().addItemStack(c.substrate());
        // 2 traces: substrate and redstone dust in a crafting grid.
        builder.addSlot(CardSlot.Role.INPUT, 64, ROWS[1]).setStandardSlotBackground().addItemStack(c.substrate());
        builder.addSlot(CardSlot.Role.INPUT, 84, ROWS[1]).setStandardSlotBackground().addItemStack(c.dust());
        builder.addSlot(CardSlot.Role.OUTPUT, 144, ROWS[1]).setOutputSlotBackground().addItemStack(c.board());
        // 3 mount and paste: a board, a coherer, a solder ingot (two grid crafts).
        builder.addSlot(CardSlot.Role.INPUT, 64, ROWS[2]).setStandardSlotBackground().addItemStack(c.board());
        builder.addSlot(CardSlot.Role.INPUT, 84, ROWS[2]).setStandardSlotBackground().addItemStack(c.coherer());
        builder.addSlot(CardSlot.Role.INPUT, 104, ROWS[2]).setStandardSlotBackground().addItemStacks(c.solders());
        builder.addSlot(CardSlot.Role.OUTPUT, 144, ROWS[2]).setOutputSlotBackground().addItemStack(c.pasted());
        // 4 solder: the pasted board under a hot iron, or in an oven.
        builder.addSlot(CardSlot.Role.INPUT, 64, ROWS[3]).setStandardSlotBackground().addItemStack(c.pasted());
        builder.addSlot(CardSlot.Role.CATALYST, 84, ROWS[3]).setStandardSlotBackground()
                .addItemStacks(List.of(new ItemStack(FItems.SOLDERING_IRON.get()), new ItemStack(FItems.REFLOW_OVEN.get())));
        builder.addSlot(CardSlot.Role.OUTPUT, 144, ROWS[3]).setOutputSlotBackground().addItemStack(c.circuit());
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < ROWS.length; i++) {
            // The step's words keep left of the first slot, on two lines when long.
            var words = font.split(Component.translatable("feedback.jei.circuit_chain.step" + (i + 1)), 61);
            for (int line = 0; line < words.size() && line < 2; line++)
                graphics.drawString(font, words.get(line), 1, ROWS[i] + (words.size() > 1 ? line * 9 : 5), LABEL_COLOUR, false);
            graphics.drawString(font, "->", 126, ROWS[i] + 5, NOTE_COLOUR, false);
        }
        int y = CardText.wrap(graphics, font, Component.translatable("feedback.jei.circuit_chain.note1"), 1, 98, WIDTH - 2, NOTE_COLOUR);
        CardText.wrap(graphics, font, Component.translatable("feedback.jei.circuit_chain.note2"), 1, y, WIDTH - 2, NOTE_COLOUR);
    }
}
