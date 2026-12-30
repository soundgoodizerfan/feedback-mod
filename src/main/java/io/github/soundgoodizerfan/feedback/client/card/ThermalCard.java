// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;

import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.Dip;
import io.github.soundgoodizerfan.feedback.process.FormType;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The one layout of the Thermal Process category: inputs down the left, outputs down the right,
 * a title, and label/value rows beneath. Melts, reactions, boils, quenches, dips, electrolysis,
 * freezes and fired coats are all rows of {@code thermal_process}; they differ in which slots fill
 * and which rows print, never in the shape of the card.
 */
public final class ThermalCard {

    public static final int HEIGHT = 140;
    private static final int WIDTH = 168, MAX_ROWS = 3, TOP = 14, VALUE_X = 72;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626, SPOIL_COLOUR = 0xFF8A2B12;

    private ThermalCard() {
    }

    /** Fills slots column by column: {@code index} counts slots already placed on that side. */
    private static final class Side {
        final CardLayout builder;
        final CardSlot.Role role;
        final boolean right;
        int n;

        Side(CardLayout builder, CardSlot.Role role, boolean right) {
            this.builder = builder;
            this.role = role;
            this.right = right;
        }

        private CardLayout.Slot next() {
            int col = n / MAX_ROWS, row = n++ % MAX_ROWS;
            int x = right ? WIDTH - 19 - 18 * col : 1 + 18 * col;
            var slot = builder.addSlot(role, x, TOP + 18 * row);
            return role == CardSlot.Role.OUTPUT ? slot.setOutputSlotBackground() : slot.setStandardSlotBackground();
        }

        void item(Ingredient ingredient) {
            next().addIngredients(ingredient);
        }

        /** One slot that cycles through {@code stacks}. */
        void items(List<ItemStack> stacks) {
            next().addItemStacks(stacks);
        }

        void item(ItemStack stack) {
            if (!stack.isEmpty())
                next().addItemStack(stack);
        }

        void fluid(net.minecraft.world.level.material.Fluid fluid, int mb) {
            next().addFluidStack(fluid, mb).setFluidRenderer(Math.max(1, mb), false, 16, 16);
        }

        /** One slot that cycles through {@code fluids}: a tag input shows every fluid that satisfies it. */
        void fluids(List<net.minecraft.world.level.material.Fluid> fluids, int mb) {
            var slot = next();
            for (var f : fluids)
                slot.addFluidStack(f, mb);
            slot.setFluidRenderer(Math.max(1, mb), false, 16, 16);
        }

        void fluid(FluidStack stack) {
            if (!stack.isEmpty())
                fluid(stack.getFluid(), stack.getAmount());
        }

        void fluid(ResourceLocation id, int mb) {
            fluid(BuiltInRegistries.FLUID.get(id), mb);
        }
    }

    /** Every brewed potion there is, one stack each: an imbuing soak takes any of them. */
    public static List<ItemStack> brews() {
        List<ItemStack> out = new ArrayList<>();
        for (var potion : BuiltInRegistries.POTION.holders().toList())
            if (!potion.value().getEffects().isEmpty())
                out.add(net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, potion));
        return out.isEmpty() ? List.of(new ItemStack(net.minecraft.world.item.Items.POTION)) : out;
    }

    /**
     * The slots: inputs left, outputs right, and between them one vessel slot cycling every container that reaches the row's heat (a
     * catalyst slot, so looking up the uses of a vessel finds exactly the cards that show it).
     */
    public static void layout(CardLayout builder, ThermalProcess p) {
        fill(builder, p);
        var containers = ThermalContainers.of(p);
        if (containers.isEmpty())
            return;
        var built = builder.slots();
        long ins = built.stream().filter(s -> s.role() == CardSlot.Role.INPUT).count(), outs = built.stream().filter(s -> s.role() == CardSlot.Role.OUTPUT).count();
        boolean twoRows = ins > 1 || outs > 1 || built.stream().anyMatch(s -> s.role() == CardSlot.Role.CATALYST);
        var vessel = builder.addSlot(CardSlot.Role.CATALYST, WIDTH / 2 - 9, TOP + (twoRows ? 18 : 0)).setStandardSlotBackground()
                .addTooltip(Component.translatable("feedback.jei.thermal.vessel"));
        for (var container : containers)
            vessel.addItemStack(new ItemStack(container));
    }

    private static void fill(CardLayout builder, ThermalProcess p) {
        Side in = new Side(builder, CardSlot.Role.INPUT, false);
        Side out = new Side(builder, CardSlot.Role.OUTPUT, true);
        if (p.dip().isPresent()) {
            Dip d = p.dip().get();
            in.item(d.input());
            if (d.imbue().isPresent())
                in.items(brews());
            else
                for (var f : d.fluid().getFluids().length > 0 ? new FluidStack[]{d.fluid().getFluids()[0]} : new FluidStack[0])
                    in.fluid(f);
            if (d.hasFluidResult())
                out.fluid(d.resultFluid());
            else if (d.coat().isPresent())
                out.item(d.input());
            else
                out.item(d.result());
            return;
        }
        if (p.electrolysis().isPresent()) {
            var e = p.electrolysis().get();
            var feeds = e.feed().getStacks();
            if (feeds.length > 0)
                in.fluid(feeds[0].getFluid(), FTuning.BUCKET_MB);
            e.item().ifPresent(in::item);
            // The input is drawn as 1000 mB of feed, so a no-solute row's per-unit figures are shown for that litre.
            int scale = e.item().isPresent() ? 1 : FTuning.BUCKET_MB;
            e.residue().ifPresent(r -> out.fluid(r.fluid(), Math.max(1, r.mb() * scale / r.per())));
            e.products().forEach(pr -> out.fluid(pr.fluid(), pr.mb() * scale));
            e.deposit().ifPresent(d -> out.item(d.stack()));
            return;
        }
        if (p.freeze().isPresent()) {
            var c = p.freeze().get();
            var fluids = c.fluid().getFluids();
            if (fluids.length > 0)
                in.fluid(fluids[0]);
            out.item(c.result());
            return;
        }
        if (p.phase().isPresent()) {
            var phase = p.phase().get();
            var liquids = phase.liquid().getStacks();
            if (liquids.length > 0)
                in.fluid(liquids[0].getFluid(), FTuning.BUCKET_MB);
            // The gas is an input too, so a lookup of its uses finds the condensing; the condensate is always an output.
            var gases = phase.gas().getStacks();
            if (gases.length > 0)
                in.fluid(gases[0].getFluid(), FTuning.BUCKET_MB);
            out.fluid(phase.gasFluid(), FTuning.BUCKET_MB);
            out.fluid(phase.liquidFluid(), FTuning.BUCKET_MB);
            phase.residue().ifPresent(residue -> out.fluid(residue, FTuning.BUCKET_MB));
            return;
        }
        for (Ingredient input : p.inputs())
            if (p.takes() > 1)
                in.items(java.util.Arrays.stream(input.getItems()).map(stack -> stack.copyWithCount(p.takes())).toList());
            else
                in.item(input);
        var reaction = p.reaction();
        for (var a : reaction.map(ThermalProcess.Reaction::fluidInputs).orElse(List.of()))
            in.fluids(a.fluids(), a.mb());
        reaction.flatMap(ThermalProcess.Reaction::catalyst).ifPresent(tag ->
                builder.addSlot(CardSlot.Role.CATALYST, WIDTH / 2 - 9, TOP).setStandardSlotBackground()
                        .addItemStacks(java.util.stream.StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(tag).spliterator(), false)
                                .map(h -> new ItemStack(h.value())).toList()));
        if (p.fire().isPresent() && !p.inputs().isEmpty())
            out.item(p.inputs().get(0)); // the part comes out carrying the coat; the slot shows the parts that can
        else
            out.item(p.result());
        for (var extra : reaction.map(ThermalProcess.Reaction::byproducts).orElse(List.of()))
            out.item(extra.stack());
        for (var a : reaction.map(ThermalProcess.Reaction::fluidOutputs).orElse(List.of()))
            out.fluid(a.fluid(), a.mb());
        out.fluid(p.resultFluid());
    }

    private record Row(String label, String value, int colour) {
    }

    /**
     * The form on display in a form-agnostic row: of the input slots whose ingredient spans more than one form (the others are fuel
     * or reagent), the displayed item of the coarsest, which is the one that sets the hold. Null for any other row.
     */
    private static FormType.Shown shownForm(ThermalProcess p, List<CardSlot> slots) {
        if (!p.agnostic() || !p.hasHold())
            return null;
        FormType.Shown best = null;
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            if (slot.role() != CardSlot.Role.INPUT)
                continue;
            long forms = slot.items().stream().map(s -> FormType.shown(s).form()).filter(f -> !f.isEmpty()).distinct().count();
            if (forms < 2)
                continue;
            var shown = java.util.Optional.of(CardDisplay.shown(slots, i)).filter(s -> !s.isEmpty()).map(FormType::shown);
            if (shown.isPresent() && !shown.get().form().isEmpty() && (best == null || shown.get().grain() > best.grain()))
                best = shown.get();
        }
        return best;
    }

    /** The strip, the chips and the first free y under them, for one row. */
    private record Figures(CardScale strip, CardScale coatStrip, List<CardChip> chips, int end) {
    }

    /** Chips stacked down, three to a column, then the next column. */
    private static final class Flow {
        final CardFlow flow;
        List<CardChip> out;
        int y;

        Flow(int y) {
            this.y = y;
            flow = new CardFlow(1, y, WIDTH);
            out = flow.chips();
        }

        void add(CardChip.Glyph glyph, String text, String unit, Component hover, String unitKey) {
            flow.add(glyph, text, unit, hover, unitKey);
        }

        int end() {
            return out.isEmpty() ? y : flow.end();
        }
    }

    private static Figures figures(ThermalProcess p, FormType.Shown shown, int y0) {
        Flow flow = new Flow(y0);
        CardScale strip = null, coatStrip = null;
        float lo = 0f, hi = Float.MAX_VALUE;
        boolean windowed = false;
        if (p.dip().isPresent()) {
            Dip d = p.dip().get();
            if (d.imbue().isPresent()) {
                flow.add(CardChip.Glyph.SPARK, String.valueOf(d.imbue().get().hits()), "hits",
                        Component.translatable("feedback.jei.dip.imbue.hits", d.imbue().get().hits()), null);
            } else {
                lo = d.minTemperature().value() > -Float.MAX_VALUE ? d.minTemperature().value() : 0f;
                hi = d.maxTemperature().value();
                windowed = d.minTemperature().value() > -Float.MAX_VALUE || hi < Float.MAX_VALUE;
            }
        } else if (p.electrolysis().isEmpty() && p.freeze().isEmpty() && p.phase().isEmpty() && !p.quench()) {
            lo = p.minTemperature().value();
            hi = p.maxTemperature().value();
            windowed = true;
        }
        int y = y0;
        List<CardChip> chips = new ArrayList<>();
        if (windowed) {
            boolean open = hi >= Float.MAX_VALUE;
            float top = Math.max(ThermalTuning.FIRE_TU_LAVA.value() * 1.25f, open ? lo * 1.3f : hi * 1.1f);
            List<CardScale.Mark> ticks = new ArrayList<>(CardAnchors.heat());
            if (p.dip().isEmpty())
                ticks.add(new CardScale.Mark(p.optimalTemperature().value(), Component.translatable("feedback.jei.thermal.best", Math.round(p.optimalTemperature().value()))));
            List<CardScale.Mark> limits = new ArrayList<>();
            if (p.spoilTemperature().value() < Float.MAX_VALUE)
                limits.add(new CardScale.Mark(p.spoilTemperature().value(), Component.translatable("feedback.jei.thermal.spoils", Math.round(p.spoilTemperature().value()))));
            String number = open ? Readout.number(lo) + "+" : Readout.number(lo) + "-" + Readout.number(hi);
            strip = CardScale.auto(12, y + 1, 70, 0f, top, ticks, Float.NaN, number, "Tu",
                    List.of(Component.translatable("feedback.jei.thermal.window")), CardAnchors.unitTu()).withBand(lo, open ? top : hi, limits);
            chips.add(CardChip.icon(CardChip.Glyph.THERMOMETER, 1, y, List.of(Component.translatable("feedback.jei.thermal.window"))));
            y += 12;
        }
        if (p.dip().isPresent() && p.dip().get().coat().isPresent()) {
            float thick = p.dip().get().coat().get().thickness(), spall = io.github.soundgoodizerfan.feedback.machine.MachineTuning.PLATING_SPALLS_ABOVE_QU;
            coatStrip = new CardScale(12, y + 1, 70, 0f, spall * 1.25f, false, List.of(),
                    List.of(new CardScale.Mark(spall, Component.translatable("feedback.jei.dip.overrun", Readout.number(spall)))),
                    Float.NaN, Float.NaN, thick, Readout.number(thick), "Qu", List.of(Component.translatable("feedback.jei.dip.coat", Readout.number(thick))),
                    List.of(Component.translatable("feedback.jei.unit.qu")));
            chips.add(CardChip.icon(CardChip.Glyph.DROP, 1, y, List.of(Component.translatable("feedback.jei.dip.coat", Readout.number(thick)))));
            y += 12;
        }
        flow.y = y;
        flow.flow.moveTo(y);
        if (p.fire().isPresent())
            flow.add(CardChip.Glyph.DROP, Readout.number(p.fire().get().thickness()), "Qu",
                    Component.translatable(p.fire().get().carbon() ? "feedback.jei.fire.output.carbon" : "feedback.jei.fire.output", Readout.number(p.fire().get().thickness())), "feedback.jei.unit.qu");
        if (windowed && p.dip().isEmpty()) {
            if (p.hasHold()) {
                int ticks = Math.round(shown == null ? p.requiredTpu() : p.requiredAt(shown.grain()));
                flow.add(CardChip.Glyph.CLOCK, Readout.number(ticks / FTuning.TICKS_PER_SECOND), "s",
                        shown == null ? Component.translatable("feedback.jei.thermal.hold", ticks)
                                : Component.translatable("feedback.jei.thermal.hold.form", ticks, shown.form().replace('_', ' ')), "feedback.jei.unit.s");
            }
            if (p.maxRateTuPerTick().tuPerTick() < Float.MAX_VALUE)
                flow.add(CardChip.Glyph.GAUGE, Readout.number(p.maxRateTuPerTick().tuPerTick()), "Tu/t",
                        Component.translatable("feedback.jei.thermal.rate"), "feedback.jei.unit.tu_rate");
            var r = p.reaction();
            if (r.isPresent() && r.get().minPu().isPresent())
                flow.add(CardChip.Glyph.GAUGE, Readout.number(r.get().minPu().get().value())
                        + (r.get().optimalPu().isPresent() ? " (" + Readout.number(r.get().optimalPu().get().value()) + ")" : ""), "Pu",
                        Component.translatable("feedback.jei.thermal.pressure"), "feedback.jei.unit.pu");
            if (r.isPresent() && r.get().heat().isPresent())
                flow.add(CardChip.Glyph.FLAME, Readout.number(r.get().heat().get()), "Tu/t",
                        Component.translatable("feedback.jei.thermal.reaction_heat"), "feedback.jei.unit.tu_rate");
            p.rabble().ifPresent(b -> flow.add(CardChip.Glyph.WRENCH, Readout.number(b.minRpm()) + "-" + Readout.number(b.maxRpm()), "RPM",
                    Component.translatable("feedback.jei.thermal.rabble"), "feedback.jei.unit.rpm"));
            if (r.isPresent() && r.get().medium().isPresent())
                flow.add(CardChip.Glyph.FLASK, fluidName(r.get().medium().get().fluid()) + " " + r.get().medium().get().mb(), "mB",
                        Component.translatable("feedback.jei.thermal.medium"), null);
            if (r.isPresent() && r.get().light() > 0)
                flow.add(CardChip.Glyph.SPARK, Integer.toString(r.get().light()), "",
                        Component.translatable("feedback.jei.thermal.light", r.get().light()), null);
            if (p.airless())
                flow.add(CardChip.Glyph.LOCK, "", "", Component.translatable("feedback.jei.thermal.airless"), null);
            p.atmosphere().ifPresent(a -> flow.add(CardChip.Glyph.FLASK,
                    new FluidStack(BuiltInRegistries.FLUID.get(a.fluid()), a.mb()).getHoverName().getString() + " " + a.mb(), "mB",
                    Component.translatable("feedback.jei.thermal.atmosphere"), null));
        }
        chips.addAll(flow.out);
        return new Figures(strip, coatStrip, chips, flow.end());
    }

    private static int slotsBottom(List<CardSlot> slots) {
        int bottom = TOP + 18;
        for (CardSlot s : slots)
            bottom = Math.max(bottom, s.y() + 18);
        return bottom + 4;
    }

    public static List<Component> tooltipAt(ThermalProcess p, List<CardSlot> slots, int mouseX, int mouseY) {
        Figures f = figures(p, shownForm(p, slots), slotsBottom(slots));
        List<Component> chip = CardChip.hover(f.chips, mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        for (CardScale s : new CardScale[] {f.strip, f.coatStrip}) {
            List<Component> h = s == null ? List.of() : s.hoverAt(mouseX, mouseY);
            if (!h.isEmpty())
                return h;
        }
        return List.of();
    }

    public static void draw(ThermalProcess p, List<CardSlot> slots, GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, title(p).toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        // Inputs, an arrow, the vessel, an arrow, outputs: the row's whole recipe in one line.
        CardSlot vessel = null;
        for (CardSlot s : slots)
            if (s.role() == CardSlot.Role.CATALYST && s.x() == WIDTH / 2 - 9 && !ThermalContainers.of(p).isEmpty())
                vessel = s;
        int arrowY = vessel != null ? vessel.y() + 8 : TOP + 8;
        CardText.arrow(graphics, 58, arrowY, vessel != null ? 14 : 50);
        if (vessel != null)
            CardText.arrow(graphics, WIDTH / 2 + 12, arrowY, 14);
        int y = slotsBottom(slots);
        Figures f = figures(p, shownForm(p, slots), y);
        if (f.strip != null)
            f.strip.draw(graphics);
        if (f.coatStrip != null)
            f.coatStrip.draw(graphics);
        CardChip.drawAll(graphics, f.chips);
        rowsEnd(graphics, p, slots, f.end);
    }

    /** True while {@link #contentHeight} runs: a reach block is counted whether or not a machine is linked now. */
    private static boolean measuring;

    /** Where the card's drawing ends: the figures, then every row, with the linked machine's reach rows counted. */
    public static int contentHeight(ThermalProcess p, List<CardSlot> slots) {
        measuring = true;
        try {
            return rowsEnd(null, p, slots, figures(p, shownForm(p, slots), slotsBottom(slots)).end);
        } finally {
            measuring = false;
        }
    }

    /** Draws the rows from {@code y} (nothing when {@code graphics} is null) and returns the y under the last. */
    private static int rowsEnd(GuiGraphics graphics, ThermalProcess p, List<CardSlot> slots, int y) {
        Font font = Minecraft.getInstance().font;
        for (Row r : rows(p, shownForm(p, slots))) {
            if (r.value.isEmpty()) {
                y = CardText.wrap(graphics, font, Component.literal(r.label), 1, y, WIDTH - 2, LABEL_COLOUR);
                continue;
            }
            if (graphics != null)
                graphics.drawString(font, r.label, 1, y, LABEL_COLOUR, false);
            // A label wider than its column pushes the value to the next line.
            if (font.width(r.label) >= VALUE_X - 1)
                y += CardText.LINE;
            y = CardText.wrap(graphics, font, Component.literal(r.value), VALUE_X, y, WIDTH - VALUE_X - 1, r.colour);
        }
        return y;
    }

    private static String t(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    private static String fluidName(ResourceLocation id) {
        return BuiltInRegistries.FLUID.get(id).getFluidType().getDescription().getString();
    }

    private static String title(ThermalProcess p) {
        if (p.dip().isPresent()) {
            Dip d = p.dip().get();
            if (d.imbue().isPresent())
                return t("feedback.jei.dip.imbue");
            if (d.coat().isPresent())
                return t("feedback.jei.dip.coat", Readout.number(d.coat().get().thickness()));
            return (d.hasFluidResult() ? d.resultFluid().getHoverName() : d.result().getHoverName()).getString();
        }
        if (p.electrolysis().isPresent())
            return t("feedback.jei.electrolysis");
        if (p.freeze().isPresent())
            return p.freeze().get().result().getHoverName().getString();
        if (p.phase().isPresent())
            return fluidName(p.phase().get().gasFluid());
        if (p.fire().isPresent())
            return t("feedback.jei.fire.title", io.github.soundgoodizerfan.feedback.process.Material.name(p.fire().get().metal()));
        var outs = p.reaction().map(ThermalProcess.Reaction::fluidOutputs).orElse(List.of());
        if (!outs.isEmpty())
            return new FluidStack(BuiltInRegistries.FLUID.get(outs.get(0).fluid()), 1).getHoverName().getString();
        if (!p.resultFluid().isEmpty())
            return p.resultFluid().getHoverName().getString();
        return p.result().isEmpty() ? t("feedback.jei.reaction") : p.result().getHoverName().getString();
    }

    private static List<Row> rows(ThermalProcess p, FormType.Shown shown) {
        List<Row> rows = new ArrayList<>();
        if (p.dip().isPresent()) {
            Dip d = p.dip().get();
            return rows; // a dip is chips and a strip; see content()
        }
        if (p.electrolysis().isPresent()) {
            var e = p.electrolysis().get();
            rows.add(new Row(t("feedback.jei.electrolysis.band"), net.minecraft.network.chat.Component.translatable(e.band().key()).getString(), VALUE_COLOUR));
            if (e.minTemperature() > 0f)
                rows.add(new Row(t("feedback.jei.electrolysis.hot", Readout.number(e.minTemperature())), "", VALUE_COLOUR));
            for (var side : io.github.soundgoodizerfan.feedback.process.Electrolysis.Electrode.values()) {
                String names = e.products().stream().filter(pr -> pr.electrode() == side)
                        .map(pr -> fluidName(pr.fluid())).distinct().collect(java.util.stream.Collectors.joining(", "));
                if (!names.isEmpty())
                    rows.add(new Row(t("feedback.jei.electrolysis." + side.getSerializedName()), names, VALUE_COLOUR));
            }
            e.residue().ifPresent(r -> rows.add(new Row(t("feedback.jei.electrolysis.residue"), fluidName(r.fluid()), VALUE_COLOUR)));
            e.deposit().ifPresent(d -> rows.add(new Row(t("feedback.jei.electrolysis.plates"),
                    d.stack().getHoverName().getString() + " / " + d.units() + " mB", VALUE_COLOUR)));
            return rows;
        }
        if (p.freeze().isPresent()) {
            var c = p.freeze().get();
            rows.add(new Row(t("feedback.jei.mold"), c.result().getHoverName().getString(), VALUE_COLOUR));
            rows.add(new Row(t("feedback.jei.solid_at"), "<= " + Readout.number(c.solidifyTemperature().value()) + " Tu", VALUE_COLOUR));
            rows.add(new Row(t("feedback.jei.amount"), c.fluid().amount() + " mB", VALUE_COLOUR));
            return rows;
        }
        if (p.phase().isPresent()) {
            rows.add(new Row(t("feedback.jei.phase_change.boil"), Readout.number(p.minTemperature().value()) + " Tu", VALUE_COLOUR));
            reach(rows, io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE);
            rows.add(new Row(t("feedback.jei.phase_change.condense"), fluidName(p.phase().get().liquidFluid()), VALUE_COLOUR));
            return rows;
        }
        if (p.quench()) {
            rows.add(new Row(t("feedback.jei.quench.from"), Readout.number(p.minTemperature().value()) + "+ Tu", VALUE_COLOUR));
            rows.add(new Row(t("feedback.jei.quench.into"), p.medium().map(ThermalCard::fluidName).orElseGet(() -> t("feedback.jei.quench.water")), VALUE_COLOUR));
            return rows;
        }
        // The figures are the strip and the chips (content()); only what the linked machine reaches stays words.
        reach(rows, io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE);
        var r = p.reaction();
        if (r.isPresent() && r.get().minPu().isPresent())
            reach(rows, io.github.soundgoodizerfan.feedback.instrument.Quantity.PRESSURE);
        if (p.rabble().isPresent())
            reach(rows, io.github.soundgoodizerfan.feedback.instrument.Quantity.SPEED);
        return rows;
    }

    /**
     * The linked machine's reach set beside a requirement of that quantity (philosophy 6): what it reaches, printed exactly (an equipment
     * spec), and how finely the player's best instrument reads the requirement, in words when none is carried. Never a verdict.
     */
    private static void reach(List<Row> rows, io.github.soundgoodizerfan.feedback.instrument.Quantity quantity) {
        var machine = io.github.soundgoodizerfan.feedback.client.LinkedMachine.current();
        String unit = switch (quantity) {
            case PRESSURE -> "Pu";
            case SPEED -> "RPM";
            default -> "Tu";
        };
        if (machine == null && measuring) {
            // Which machine is linked is not known when the tab is sized: room for the longest case (a name that pushes its value down a line).
            rows.add(new Row("Cupola furnace body", t("feedback.jei.reach." + unit.toLowerCase(Locale.ROOT), "0000.0"), VALUE_COLOUR));
            rows.add(new Row(t("feedback.jei.reach.reading"), t("feedback.jei.reach.step", "0.001", unit, "Precision thermometer"), VALUE_COLOUR));
            return;
        }
        if (machine == null || machine.of(quantity) >= Float.MAX_VALUE)
            return;
        rows.add(new Row(machine.name().getString(), t("feedback.jei.reach." + unit.toLowerCase(Locale.ROOT), Readout.number(machine.of(quantity))), VALUE_COLOUR));
        var instrument = io.github.soundgoodizerfan.feedback.instrument.Instruments.reading(Minecraft.getInstance().player, quantity);
        rows.add(new Row(t("feedback.jei.reach.reading"), instrument == null ? t("feedback.jei.reach.by_eye")
                : instrument.resolution(quantity) <= 0f ? t("feedback.jei.reach.exact", instrument.label().getString())
                : t("feedback.jei.reach.step", Readout.number(instrument.resolution(quantity)), unit, instrument.label().getString()),
                VALUE_COLOUR));
    }
}
