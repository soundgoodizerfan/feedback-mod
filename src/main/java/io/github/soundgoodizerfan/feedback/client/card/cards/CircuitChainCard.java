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





    private static final int WIDTH = 168, HEIGHT = 62;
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

        // One row: brick, substrate, board, pasted board, circuit; what each step needs sits over its arrow.
        builder.addSlot(CardSlot.Role.INPUT, item(0), ITEM_Y).setStandardSlotBackground().addItemStack(c.brick());
        builder.addSlot(CardSlot.Role.OUTPUT, item(1), ITEM_Y).setOutputSlotBackground().addItemStack(c.substrate());
        builder.addSlot(CardSlot.Role.OUTPUT, item(2), ITEM_Y).setOutputSlotBackground().addItemStack(c.board());
        builder.addSlot(CardSlot.Role.OUTPUT, item(3), ITEM_Y).setOutputSlotBackground().addItemStack(c.pasted());
        builder.addSlot(CardSlot.Role.OUTPUT, item(4), ITEM_Y).setOutputSlotBackground().addItemStack(c.circuit());
        // 1 grind: a grinding wheel.
        builder.addSlot(CardSlot.Role.CATALYST, over(0), STATION_Y).setStandardSlotBackground().addItemStack(new ItemStack(FItems.GRINDING_WHEEL.get()));
        // 2 traces: redstone dust laid on the substrate.
        builder.addSlot(CardSlot.Role.INPUT, over(1), STATION_Y).setStandardSlotBackground().addItemStack(c.dust());
        // 3 mount and paste: a coherer and a solder ingot; the cheapest solder is the first the slot shows.
        builder.addSlot(CardSlot.Role.INPUT, over(2), STATION_Y).setStandardSlotBackground().addItemStack(c.coherer());
        builder.addSlot(CardSlot.Role.INPUT, over(2), STATION_Y + 18).setStandardSlotBackground().addItemStacks(c.solders())
                .addTooltip(Component.translatable("feedback.jei.circuit_chain.cheapest"));
        // 4 solder: a hot iron, or an oven.
        builder.addSlot(CardSlot.Role.CATALYST, over(3), STATION_Y).setStandardSlotBackground()
                .addItemStacks(List.of(new ItemStack(FItems.SOLDERING_IRON.get()), new ItemStack(FItems.REFLOW_OVEN.get())));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < 4; i++) {
            CardText.arrow(graphics, item(i) + 19, ITEM_Y + 8, GAP - 22);
            graphics.drawString(font, String.valueOf(i + 1), item(i) + 19, ITEM_Y - 3, NOTE_COLOUR, false);
        }
    }

    /** Which step's words a point is over: the numbered arrows. */
    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        for (int i = 0; i < 4; i++)
            if (mouseX >= item(i) + 18 && mouseX < item(i + 1) - 1 && mouseY >= ITEM_Y - 4 && mouseY < ITEM_Y + 14)
                return List.of(Component.translatable("feedback.jei.circuit_chain.step" + (i + 1)));
        return List.of();
    }

    private static final int ITEM_Y = 40, STATION_Y = 2, GAP = 34;

    private static int item(int i) {
        return 1 + i * GAP;
    }

    /** A station slot centred over the arrow after item {@code i}. */
    private static int over(int i) {
        return item(i) + 18 + (GAP - 18 - 16) / 2;
    }
}
