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
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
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
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.registry.FModular;
/**
 * The Engineering Table's tool card: one per modular type. A role is a slot cycling through everything that fits it (a part of every material
 * for a shaped role, every item of a form it takes for stock) with its name and, under the name, a chip: the count ({@code x1-5}) or
 * the optional mark. At most {@link #MAX_SLOTS} roles take a slot, required ones first; an optional role has a slot (dimmed) only when the type has
 * three or fewer of them, else the optional roles, and any required ones past the slots, are a scrolling list of names under the slots
 * (the wheel scrolls it). The table has six slots and the roles may sit in any of them, which the table chip says on hover; the cell chip
 * says what plating gives. The build patterns of a type collapse into this one card: a role present in only some patterns is optional here.
 * <p>
 * Built from the client's copy of the {@link GearType}s and the material table, so a pack's own
 * type or material shows with no edit, and no item is named (philosophy 12).
 *
 * @param scroll the list's first visible line, held in a cell so the viewer can move it.
 */
public record PartBenchToolCard(ResourceLocation type, int[] scroll) implements CardView {

    public PartBenchToolCard(ResourceLocation type) {
        this(type, new int[1]);
    }

    private static final int MAX_SLOTS = 6, COLUMN = 76, TOP = 14, ROW = 18, LIST_LINES = 3, LINE = 10, TEXT_W = 54;
    private static final int WIDTH = 2 * COLUMN + 24, LIST_Y = TOP + ROW * (MAX_SLOTS / 2) + 4;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, VALUE_COLOUR = 0xFF262626;

    /** One role as the card shows it: its least and most count over the patterns, and whether the type may go without it. */
    private record Row(String name, GearType.Socket role, int low, int high, boolean optional) {
    }

    private record Plan(List<Row> slots, List<Row> list) {
    }

    private static List<Row> rows(GearType type) {
        List<Row> out = new ArrayList<>();
        type.sockets().forEach((name, socket) -> {
            if (socket.max() > 0)
                out.add(new Row(name, socket, Math.max(1, socket.min()), socket.max(), socket.optional()));
        });
        return out;
    }

    /** Which roles take a slot and which are named in the list. */
    private static Plan plan(GearType type) {
        List<Row> required = new ArrayList<>(), optional = new ArrayList<>(), slots = new ArrayList<>(), list = new ArrayList<>();
        for (Row r : rows(type))
            (r.optional() ? optional : required).add(r);
        for (Row r : required)
            (slots.size() < MAX_SLOTS ? slots : list).add(r);
        if (optional.size() <= 3 && slots.size() + optional.size() <= MAX_SLOTS)
            slots.addAll(optional);
        else
            list.addAll(optional);
        return new Plan(slots, list);
    }

    /**
     * What fits a role, from the shared model: the standard part of every material for a shaped
     * role (every kind of head for a twin's), {@code count} items of each fitting stock for a raw one.
     */
    public static List<ItemStack> stacks(GearType type, String socket, int count, Map<ResourceLocation, Material> materials) {
        List<ItemStack> out = new ArrayList<>();
        GearData data = GearData.known();
        GearType.Want wants = type.sockets().get(socket).wants();
        for (var e : data.parts().entrySet()) {
            GearPart part = e.getValue();
            if (part.item().isEmpty() || !wants.answeredBy(part) || part.materials().isEmpty())
                continue;
            ResourceLocation item = ResourceLocation.tryParse(part.item());
            if (item == null || !BuiltInRegistries.ITEM.containsKey(item))
                continue;
            String variant = part.variants().isEmpty() ? "" : part.variants().getFirst().name();
            String first = part.materials().keySet().iterator().next();
            // A part standing in for the socket's own is cut from its own stock.
            var standIn = wants.names(part) ? null : ToolDesigns.shapes(type.sockets().get(socket), data).stream().filter(o -> o.partId().equals(e.getKey())).findFirst().orElse(null);
            for (Material.Located l : standIn == null ? ToolDesigns.materials(type, socket, data, materials) : ToolDesigns.materials(type, socket, standIn, materials)) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(item));
                stack.set(FModular.FILL.get(), new GearBuild.Fill(e.getKey(), variant, Map.of(first, l.id()), l.form(), 1, Map.of(), 1f, 0));
                out.add(stack);
            }
        }
        if (out.isEmpty())
            for (Material.Located l : ToolDesigns.materials(type, socket, data, materials))
                l.material().stockStack(l.id(), l.form(), count).ifPresent(out::add);
        return out;
    }

    /** Every tool card is this size, so JEI shows them in one frame. */
    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = LIST_Y + LIST_LINES * LINE + 1;

    /** The list of the roles that have no slot starts under the rows of slots this tool has. */
    private static int listY(Plan plan) {
        return TOP + ROW * ((plan.slots().size() + 1) / 2) + 4;
    }

    /** The slot rows (and the two chips beside them), then the list's lines when there is one. */
    @Override
    public int contentHeight() {
        GearType type = GearData.known().any(this.type);
        if (type == null)
            return HEIGHT_PX;
        Plan plan = plan(type);
        int end = Math.max(TOP + ROW * ((plan.slots().size() + 1) / 2), CardChip.bottom(chips(type, plan)));
        if (!plan.list().isEmpty())
            end = Math.max(end, listY(plan) + Math.min(LIST_LINES, plan.list().size()) * LINE + 1);
        return end;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT_PX;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.tool_table_tool");
    }

    private static int colX(int i) {
        return 1 + i % 2 * COLUMN;
    }

    private static int rowY(int i) {
        return TOP + ROW * (i / 2);
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        GearType type = GearData.known().any(this.type);
        if (type == null)
            return builder.slots();
        Map<ResourceLocation, Material> materials = ClientMaterials.get();
        List<Row> rows = plan(type).slots();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            builder.addInputSlot(colX(i), rowY(i)).setStandardSlotBackground()
                    .addItemStacks(stacks(type, r.name(), type.behaviour().equals("dish") ? 1 : r.high(), materials))
                    .addTooltip(Component.translatable("modular.feedback.role." + r.name()).withStyle(net.minecraft.ChatFormatting.GOLD))
                    .addTooltip(Component.translatable("feedback.jei.tool_table_tool.fits").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        var output = builder.addOutputSlot(WIDTH - 18, 1).setStandardSlotBackground()
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(this.type)));
        if (io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(this.type)) {
            String fine = io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.fineCounts(rows(type).stream()
                    .collect(java.util.stream.Collectors.toMap(Row::name, Row::high, (a, b) -> a, LinkedHashMap::new))).entrySet().stream()
                    .map(r -> Component.translatable("modular.feedback.role." + r.getKey()).getString()
                            + (r.getValue() > 1 && type.sockets().get(r.getKey()).wants().word().isEmpty() ? " x" + r.getValue() : ""))
                    .collect(java.util.stream.Collectors.joining(", "));
            output.addTooltip(Component.translatable("feedback.jei.tool_table_tool.fine", fine).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        return builder.slots();
    }

    /** How many go in, or empty for one. A dish names no number: its container's volume is the limit. */
    private static String count(GearType type, Row r) {
        return !type.behaviour().equals("dish") && r.high() > 1 && (r.role().max() > r.role().min() || r.role().wants().word().isEmpty())
                ? "x" + (r.low() == r.high() ? String.valueOf(r.high()) : r.low() + "-" + r.high()) : "";
    }

    private static CardChip mark(GearType type, Row r, int x, int y, String text) {
        return r.optional()
                ? CardChip.prefix(CardChip.Glyph.OPTIONAL, x, y, text, "", List.of(Component.translatable("feedback.jei.tool_table_tool.optional_chip")), List.of())
                : CardChip.prefix(CardChip.Glyph.WEIGHT, x, y, text, "", List.of(Component.translatable("feedback.jei.tool_table_tool.count_chip")), List.of());
    }

    private int firstLine(Plan plan) {
        return Math.max(0, Math.min(scroll[0], plan.list().size() - LIST_LINES));
    }

    private List<CardChip> chips(GearType type, Plan plan) {
        List<CardChip> out = new ArrayList<>();
        for (int i = 0; i < plan.slots().size(); i++) {
            Row r = plan.slots().get(i);
            String count = count(type, r);
            if (r.optional() || !count.isEmpty())
                out.add(mark(type, r, colX(i) + 20, rowY(i) + 9, count));
        }
        int first = firstLine(plan);
        for (int i = first; i < Math.min(plan.list().size(), first + LIST_LINES); i++) {
            Row r = plan.list().get(i);
            String count = count(type, r);
            out.add(mark(type, r, 1, listY(plan) + (i - first) * LINE,
                    Component.translatable("modular.feedback.role." + r.name()).getString() + (count.isEmpty() ? "" : " " + count)));
        }
        int cx = WIDTH - 14;
        boolean dish = GearData.known().dishes().containsKey(this.type);
        out.add(CardChip.icon(CardChip.Glyph.TABLE, cx, 22, List.of(Component.translatable(dish ? "feedback.jei.tool_table_tool.dish" : "feedback.jei.tool_table_tool.slots"))));
        if (!dish)
            out.add(CardChip.icon(CardChip.Glyph.CELL, cx, 34, List.of(Component.translatable("feedback.jei.modular.coat"))));
        return out;
    }

    @Override
    public int[] scrollArea() {
        GearType type = GearData.known().any(this.type);
        return type == null || plan(type).list().size() <= LIST_LINES ? null : new int[] {0, listY(plan(type)), WIDTH, LIST_LINES * LINE};
    }

    @Override
    public boolean scrolled(int direction) {
        GearType type = GearData.known().any(this.type);
        if (type == null)
            return false;
        scroll[0] = Math.max(0, Math.min(plan(type).list().size() - LIST_LINES, scroll[0] + direction));
        return true;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        GearType type = GearData.known().any(this.type);
        return type == null ? List.of() : CardChip.hover(chips(type, plan(type)), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        GearType type = GearData.known().any(this.type);
        if (type == null)
            return;
        Font font = Minecraft.getInstance().font;
        Plan plan = plan(type);
        CardText.title(graphics, font, BuiltInRegistries.ITEM.get(this.type).getDescription().getString().toUpperCase(Locale.ROOT),
                1, 1, WIDTH - 22, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 20, 12, 0x40000000);
        for (int i = 0; i < plan.slots().size(); i++) {
            Row r = plan.slots().get(i);
            int x = colX(i), y = rowY(i);
            CardText.title(graphics, font, Component.translatable("modular.feedback.role." + r.name()).getString(), x + 20, y + 1, TEXT_W, VALUE_COLOUR);
        }
        if (!plan.list().isEmpty()) {
            int listY = listY(plan);
            graphics.fill(1, listY - 3, WIDTH - 20, listY - 2, 0x40000000);
            int more = plan.list().size() - LIST_LINES;
            if (more > 0) {
                int track = LIST_LINES * LINE, thumb = Math.max(4, track * LIST_LINES / plan.list().size());
                int at = listY + (track - thumb) * firstLine(plan) / more;
                graphics.fill(WIDTH - 4, listY, WIDTH - 2, listY + track, 0xFFB5B5B5);
                graphics.fill(WIDTH - 4, at, WIDTH - 2, at + thumb, 0xFF6B6B6B);
            }
        }
        CardChip.drawAll(graphics, chips(type, plan));
    }
}
