// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardAnchors;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardDisplay;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.process.Board;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.process.Soldering;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * Soldering is an operation, not a recipe, so this card is the rule written out per board job (a printed trace, an etched wire): a
 * pasted board in, the solder, and the soldered circuit out; the solder slot cycles the solders in step with the board. A temperature
 * strip follows the solder on show: the good-joint window as a green band and the limits past which the trace lifts as red marks.
 * Exact, because they are requirements (philosophy 10). The hand iron (a chip) and the Reflow Oven (a slot) differ in what reaching
 * the window costs, not in the window.
 */
public record SolderingCard(Board.Trace trace, List<Entry> entries) implements CardView {

    /** One board on the card: the pasted board, its solder, the circuit it comes out as, and the figures the joint is graded against. */
    public record Entry(ItemStack board, ItemStack solder, ItemStack circuit, float liquidus, float window, float traceLimit, float substrateLimit,
                        Component traceName) {
    }

    private static final int WIDTH = 168, HEIGHT = 84 + ReachCard.HEIGHT, STRIP_Y = 58, STRIP_W = 96;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    /** One card per board job; the cycle is every solder over every substrate (and, for an etched board, every fine wire). */
    public static List<SolderingCard> cards(Map<ResourceLocation, Material> materials) {
        List<ResourceLocation> substrates = new ArrayList<>();
        List<ResourceLocation> wires = new ArrayList<>();
        ResourceLocation paste = null;
        for (var e : materials.entrySet()) {
            Material m = e.getValue();
            if (m.item(e.getKey(), "substrate").isPresent())
                substrates.add(e.getKey());
            if (m.item(e.getKey(), "fine_wire").isPresent())
                wires.add(e.getKey());
            if (paste == null && m.traits().contains(Material.Trait.PASTE))
                paste = e.getKey();
        }
        List<SolderingCard> out = new ArrayList<>();
        if (substrates.isEmpty() || paste == null)
            return out;
        List<Entry> printed = new ArrayList<>(), etched = new ArrayList<>();
        for (var e : materials.entrySet()) {
            Optional<Soldering.Alloy> alloy = Soldering.alloy(e.getValue());
            Optional<ItemStack> ingot = e.getValue().stack(e.getKey(), "ingot");
            if (alloy.isEmpty() || ingot.isEmpty())
                continue;
            for (ResourceLocation substrate : substrates) {
                Board pasted = new Board(Board.Trace.PRINTED, paste, substrate, Optional.of(e.getKey()), Board.Joint.NONE, List.of());
                printed.add(entry(pasted, ingot.get(), alloy.get(), materials, Component.translatable("feedback.jei.soldering.printed")));
                for (ResourceLocation wire : wires) {
                    Board board = new Board(Board.Trace.ETCHED, wire, substrate, Optional.of(e.getKey()), Board.Joint.NONE, List.of());
                    etched.add(entry(board, ingot.get(), alloy.get(), materials, Component.translatable("feedback.jei.soldering.etched")));
                }
            }
        }
        if (!printed.isEmpty())
            out.add(new SolderingCard(Board.Trace.PRINTED, printed));
        if (!etched.isEmpty())
            out.add(new SolderingCard(Board.Trace.ETCHED, etched));
        return out;
    }

    private static Entry entry(Board pasted, ItemStack solder, Soldering.Alloy alloy, Map<ResourceLocation, Material> materials, Component traceName) {
        // A board with a part mounted comes out of the same joint as a circuit.
        ItemStack circuit = Soldering.finish(board(pasted.mounted(new Board.Part(Board.Kind.RELAY, 1f))), materials,
                alloy.liquidus() + alloy.window() / 2f, ProcessTuning.SOLDER_DWELL_TICKS);
        Material substrate = materials.get(pasted.substrate());
        float substrateLimit = substrate == null ? Float.MAX_VALUE : substrate.thermal().serviceTemperature().map(t -> t.value()).orElse(Float.MAX_VALUE);
        float traceLimit = Float.MAX_VALUE;
        if (pasted.trace() == Board.Trace.PRINTED)
            traceLimit = ProcessTuning.PRINTED_TRACE_LIMIT_TU;
        else {
            Material wire = materials.get(pasted.traceMaterial());
            if (wire != null)
                traceLimit = wire.thermal().serviceTemperature().map(t -> t.value()).orElse(traceLimit);
        }
        return new Entry(board(pasted), solder, circuit, alloy.liquidus(), alloy.window(), traceLimit, substrateLimit, traceName);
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
        return Component.translatable("feedback.jei.soldering");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addSlot(CardSlot.Role.INPUT, 1, 14).setStandardSlotBackground().addItemStacks(entries.stream().map(Entry::board).toList());
        builder.addSlot(CardSlot.Role.INPUT, 1, 32).setStandardSlotBackground().addItemStacks(entries.stream().map(Entry::solder).toList());
        builder.addSlot(CardSlot.Role.CATALYST, 44, 32).setStandardSlotBackground().addItemStack(new ItemStack(FItems.REFLOW_OVEN.get()));
        builder.addSlot(CardSlot.Role.OUTPUT, WIDTH - 25, 23).setOutputSlotBackground().addItemStacks(entries.stream().map(Entry::circuit).toList());
        return builder.slots();
    }

    /** The entry whose board slot 0 shows now. */
    private Optional<Entry> shown() {
        List<CardSlot> slots = CardDisplay.slots(this);
        if (slots.isEmpty() || slots.get(0).items().isEmpty())
            return Optional.empty();
        ItemStack board = CardDisplay.shown(slots, 0);
        // The solder slot cycles in step; JEI may show them out of step, so find the solder on show too.
        ItemStack solder = CardDisplay.shown(slots, 1);
        for (Entry e : entries)
            if (ItemStack.isSameItemSameComponents(e.board(), board) && ItemStack.isSameItemSameComponents(e.solder(), solder))
                return Optional.of(e);
        for (Entry e : entries)
            if (ItemStack.isSameItemSameComponents(e.board(), board))
                return Optional.of(e);
        return Optional.empty();
    }

    private static String tu(float value) {
        return String.valueOf(Math.round(value));
    }

    private Optional<CardScale> strip() {
        return shown().map(e -> {
            float low = e.liquidus(), high = e.liquidus() + e.window();
            List<CardScale.Mark> marks = new ArrayList<>();
            float trace = e.traceLimit(), substrate = e.substrateLimit();
            if (trace < Float.MAX_VALUE && substrate < Float.MAX_VALUE && Math.round(trace) == Math.round(substrate))
                marks.add(new CardScale.Mark(trace, Component.translatable("feedback.jei.soldering.lift_both", e.traceName(), tu(trace))));
            else {
                if (trace < Float.MAX_VALUE)
                    marks.add(new CardScale.Mark(trace, Component.translatable("feedback.jei.soldering.lift_trace", e.traceName(), tu(trace))));
                if (substrate < Float.MAX_VALUE)
                    marks.add(new CardScale.Mark(substrate, Component.translatable("feedback.jei.soldering.lift_substrate", tu(substrate))));
            }
            CardScale base = CardScale.auto(1, STRIP_Y, STRIP_W, low, high, CardAnchors.heat(), Float.NaN, tu(low) + "-" + tu(high), "Tu",
                    List.of(Component.translatable("feedback.jei.soldering.window", tu(low), tu(high))), CardAnchors.unitTu());
            return base.withBand(low, high, marks);
        });
    }

    private List<CardChip> chips() {
        return List.of(
                CardChip.icon(CardChip.Glyph.SOLDERING_IRON, 24, 36, List.of(Component.translatable("feedback.jei.soldering.iron"))),
                CardChip.prefix(CardChip.Glyph.CLOCK, 1, 72, String.valueOf(ProcessTuning.SOLDER_DWELL_TICKS / 20), "s",
                        List.of(Component.translatable("feedback.jei.soldering.dwell", ProcessTuning.SOLDER_DWELL_TICKS)), List.of(Component.translatable("feedback.jei.unit.s"))));
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        return strip().map(s -> s.hoverAt(mouseX, mouseY)).orElse(List.of());
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        Component title = Component.translatable(trace == Board.Trace.PRINTED ? "feedback.jei.soldering.printed" : "feedback.jei.soldering.etched");
        CardText.title(graphics, font, title.getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        // The hand iron's arrow: board and solder to the circuit.
        graphics.fill(70, 28, 84, 33, 0xFF8B8B8B);
        for (int i = 0; i < 8; i++)
            graphics.fill(84 + i, 24 + i, 85 + i, 37 - i, 0xFF8B8B8B);
        strip().ifPresent(s -> s.draw(graphics));
        CardChip.drawAll(graphics, chips());
        ReachCard.draw(graphics, WIDTH, 84, io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE, LABEL_COLOUR, VALUE_COLOUR);
    }
}
