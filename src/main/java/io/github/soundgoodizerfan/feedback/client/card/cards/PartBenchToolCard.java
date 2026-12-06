// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * The Tool Table's tool card: one per modular type. Each role is a slot cycling through everything that fits it (a part of every
 * material for a shaped role, every item of a form it takes for stock), a short label and, for stock or a ranged role, a count chip
 * ({@code x1-5}). A role the type may go without is dimmed with an optional chip. The table has six slots and the roles may sit in any
 * of them, which the table chip says on hover; the cell chip says what plating gives. The build patterns of a type collapse into this one
 * card: a role present in only some patterns is optional here.
 * <p>
 * Built from the client's copy of the {@link ModularType}s and the material table, so a pack's own
 * type or material shows with no edit, and no item is named (philosophy 12).
 */
public record PartBenchToolCard(ResourceLocation type) implements CardView {

    /** Rows of slots in a column; a type with more roles than this (a gun) takes a second column. */
    private static final int ROWS = 8, COLUMN = 112, TOP = 14, ROW = 20;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, VALUE_COLOUR = 0xFF262626;

    /** One role as the card shows it: its least and most count over the patterns, and whether the type may go without it. */
    private record Row(String name, ModularType.Role role, int low, int high, boolean optional) {
    }

    private static List<Row> rows(ModularType type) {
        Map<String, int[]> seen = new LinkedHashMap<>();
        var bases = type.baseForms();
        for (String r : type.order()) {
            int lo = Integer.MAX_VALUE, hi = 0;
            boolean absent = false;
            for (var base : bases) {
                Integer n = base.get(r);
                if (n == null)
                    absent = true;
                else {
                    lo = Math.min(lo, n);
                    hi = Math.max(hi, n);
                }
            }
            if (type.ranged(r)) {
                lo = Math.max(1, type.ranges().get(r).get(0));
                hi = type.ranges().get(r).get(1);
                if (hi > 0)
                    seen.put(r, new int[] {lo, hi, absent ? 1 : 0});
            } else if (hi > 0)
                seen.put(r, new int[] {lo, hi, absent ? 1 : 0});
            else if (type.optionals().contains(r))
                seen.put(r, new int[] {1, Math.max(1, type.roles().get(r).bulk()), 1});
        }
        List<Row> out = new ArrayList<>();
        seen.forEach((r, v) -> out.add(new Row(r, type.roles().get(r), v[0], v[1], v[2] == 1 || type.optionals().contains(r))));
        return out;
    }

    /**
     * What fits a role, from the shared model: the standard part of every material for a shaped
     * role (every kind of head for a twin's), {@code count} items of each fitting stock for a raw one.
     */
    public static List<ItemStack> stacks(ModularType.Role role, int count, Map<ResourceLocation, Material> materials) {
        List<ItemStack> out = new ArrayList<>();
        if (ToolDesigns.shaped(role)) {
            for (PartBenchShaping.Option o : ToolDesigns.shapes(role, ModularTypes.known()))
                if (o.variant().name().isEmpty())
                    for (Material.Located l : ToolDesigns.materials(role, o, materials)) {
                        ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(o.shaping().item()));
                        part.set(FDataComponents.MADE_OF.get(), new MadeOf(l.id(), l.form(), o.cells()));
                        out.add(part);
                    }
            return out;
        }
        for (Material.Located l : ToolDesigns.materials(role, null, materials))
            l.material().stockStack(l.id(), l.form(), count).ifPresent(out::add);
        return out;
    }

    private int width(int rows) {
        return rows > ROWS ? 2 * COLUMN + 26 : COLUMN + 38;
    }

    private int height(int rows) {
        return TOP + ROW * Math.min(ROWS, Math.max(rows, 2)) + 2;
    }

    private int count() {
        ModularType type = ModularTypes.known(this.type);
        return type == null ? 0 : rows(type).size();
    }

    // The card is sized from its role count; the viewer asks for the size once the types are in.
    public static final int WIDTH_PX = 250, HEIGHT_PX = 176;

    @Override
    public int width() {
        return width(count());
    }

    @Override
    public int height() {
        return height(count());
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.tool_table_tool");
    }

    private static int colX(int rows, int i) {
        return 1 + (rows > ROWS ? i / ROWS * COLUMN : 0);
    }

    private static int rowY(int i) {
        return TOP + ROW * (i % ROWS);
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        ModularType type = ModularTypes.known(this.type);
        if (type == null)
            return builder.slots();
        Map<ResourceLocation, Material> materials = ClientMaterials.get();
        List<Row> rows = rows(type);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            builder.addInputSlot(colX(rows.size(), i), rowY(i)).setStandardSlotBackground()
                    .addItemStacks(stacks(r.role(), r.high(), materials))
                    .addTooltip(Component.translatable("modular.feedback.role." + r.role().name()).withStyle(net.minecraft.ChatFormatting.GOLD))
                    .addTooltip(Component.translatable("feedback.jei.tool_table_tool.fits").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        var output = builder.addOutputSlot(width(rows.size()) - 25, 1).setOutputSlotBackground()
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(this.type)));
        if (io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(this.type)) {
            String fine = io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.fineCounts(rows.stream()
                    .collect(java.util.stream.Collectors.toMap(Row::name, Row::high, (a, b) -> a, LinkedHashMap::new))).entrySet().stream()
                    .map(r -> Component.translatable("modular.feedback.role." + type.roles().get(r.getKey()).name()).getString()
                            + (r.getValue() > 1 && !ToolDesigns.shaped(type.roles().get(r.getKey())) ? " x" + r.getValue() : ""))
                    .collect(java.util.stream.Collectors.joining(", "));
            output.addTooltip(Component.translatable("feedback.jei.tool_table_tool.fine", fine).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        return builder.slots();
    }

    private List<CardChip> chips(ModularType type) {
        List<Row> rows = rows(type);
        List<CardChip> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int x = colX(rows.size(), i), y = rowY(i);
            String count = r.high() > 1 && (!ToolDesigns.shaped(r.role()) || type.ranged(r.name()))
                    ? "x" + (r.low() == r.high() ? String.valueOf(r.high()) : r.low() + "-" + r.high()) : "";
            if (r.optional())
                out.add(CardChip.prefix(CardChip.Glyph.OPTIONAL, x + 74, y + 4, count, "",
                        List.of(Component.translatable("feedback.jei.tool_table_tool.optional_chip")), List.of()));
            else if (!count.isEmpty())
                out.add(CardChip.prefix(CardChip.Glyph.WEIGHT, x + 74, y + 4, count, "",
                        List.of(Component.translatable("feedback.jei.tool_table_tool.count_chip")), List.of()));
        }
        int cx = width(rows.size()) - 22;
        boolean dish = type.family() == ModularType.Family.DISH;
        out.add(CardChip.icon(CardChip.Glyph.TABLE, cx, 22, List.of(Component.translatable(dish ? "feedback.jei.tool_table_tool.dish" : "feedback.jei.tool_table_tool.slots"))));
        if (!dish)
            out.add(CardChip.icon(CardChip.Glyph.CELL, cx, 34, List.of(Component.translatable("feedback.jei.modular.coat"))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        ModularType type = ModularTypes.known(this.type);
        return type == null ? List.of() : CardChip.hover(chips(type), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        ModularType type = ModularTypes.known(this.type);
        if (type == null)
            return;
        Font font = Minecraft.getInstance().font;
        List<Row> rows = rows(type);
        int w = width(rows.size());
        CardText.title(graphics, font, BuiltInRegistries.ITEM.get(this.type).getDescription().getString().toUpperCase(Locale.ROOT),
                1, 1, w - 30, TITLE_COLOUR);
        graphics.fill(1, 11, w - 28, 12, 0x40000000);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int x = colX(rows.size(), i), y = rowY(i);
            CardText.title(graphics, font, Component.translatable("modular.feedback.role." + r.role().name()).getString(), x + 22, y + 4, 50, VALUE_COLOUR);
            if (r.optional()) {
                graphics.pose().pushPose();
                graphics.pose().translate(0f, 0f, 250f);
                graphics.fill(x - 1, y - 1, x + 17, y + 17, 0x90C6C6C6);
                graphics.pose().popPose();
            }
        }
        CardChip.drawAll(graphics, chips(type));
    }
}
