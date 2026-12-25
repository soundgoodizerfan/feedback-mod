// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardDisplay;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardTools;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.item.FormItem;
import io.github.soundgoodizerfan.feedback.modular.bench.Station;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.process.FormShape;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.resources.ResourceLocation;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
/**
 * The part benches' part card: one per part shape. The stock slot cycles every material the shape can be made of, with the stock's
 * count on it; the tool slot cycles in step (a hammer for metal, an axe for wood, a saw for stone) and the part slot beside it. A flame
 * badge sits on stock that must be worked hot. A forged shape is played at the table, which the card leaves to the table.
 */
public record PartBenchPartCard(PartBenchShaping.Option option) implements CardView {

    private static final int WIDTH = 150, HEIGHT = 56;
    private static final int TITLE_COLOUR = 0xFF3F3F3F;
    /** Pieces the mince on a card was cut into: any number does, as long as they add up to one whole food. */
    private static final int MINCE_PIECES = 4;
    private static final int STOCK_Y = 18, TOOL_X = 40, STATION_X = 60, PART_X = WIDTH - 25;

    /** One material's row of the card: its stock, the tool and table that work it, the part it makes and whether it is worked hot. */
    private record Entry(ItemStack stock, ItemStack tool, ItemStack station, ItemStack part, boolean hot) {
    }

    /** Rows are made once per material table; the cards of every shape ask for them. */
    private static final Map<PartBenchShaping.Option, List<Entry>> ENTRIES = new IdentityHashMap<>();
    private static Object entriesFor;

    private static ItemStack first(List<ItemStack> list) {
        return list.isEmpty() ? ItemStack.EMPTY : list.get(0);
    }

    private List<Entry> entries() {
        if (entriesFor != ClientMaterials.get()) {
            ENTRIES.clear();
            entriesFor = ClientMaterials.get();
        }
        List<Entry> cached = ENTRIES.get(option);
        if (cached != null)
            return cached;
        List<Entry> out = new ArrayList<>();
        ItemStack hammer = first(CardTools.toolStacks(ToolAbilities.HAMMER)), axe = first(CardTools.toolStacks(ItemAbilities.AXE_DIG)),
                saw = first(CardTools.toolStacks(ToolAbilities.SAW));
        ItemStack knife = CardTools.templateTools(ClientMaterials.get()).stream().filter(PartBenchBlockEntity::isKnife).findFirst().orElse(ItemStack.EMPTY);
        ClientMaterials.get().forEach((id, m) -> {
            // Same trait gate as PartBenchShaping.check: a food shape takes only dough (kneadable).
            if (!option.admits(m))
                return;
            // A shape packed from mince (a sausage): the raw food as it comes off the knife, and the material's own item out.
            if (BuiltInRegistries.ITEM.get(option.item()) instanceof FormItem form) {
                if (PartBenchShaping.takes(Station.PREP, option, new Material.Located(id, m, PartBenchShaping.MINCED)))
                    m.stack(id, "raw").ifPresent(raw -> out.add(new Entry(FoodCut.mince(FoodCut.slice(raw, 1, MINCE_PIECES, FoodCut.EVEN), FoodCut.EVEN),
                            knife, new ItemStack(FModular.PREP_TABLE_ITEM.get()), new ItemStack(m.item(id, form.form()).orElseThrow()), false)));
                return;
            }
            m.stockForms(id).stream()
                    .filter(f -> option.stock().stream().anyMatch(s -> FormShape.fits(s, f)))
                    .filter(f -> option.stockMb(1f) % FormItems.volume(f) == 0)
                    .findFirst().ifPresent(f -> m.stockStack(id, f, option.stockMb(1f) / FormItems.volume(f)).ifPresent(stock -> {
                        ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(option.item()));
                        part.set(FModular.FILL.get(), new GearBuild.Fill(option.partId(), option.variant().name(),
                                Map.of(option.part().materials().keySet().iterator().next(), id), f, 1, Map.of(), 1f, 0));
                        boolean metal = m.kind().filter(k -> k == Material.Kind.METAL).isPresent() || m.minTemperature().value() > 0f;
                        boolean organic = m.kind().filter(k -> k == Material.Kind.ORGANIC).isPresent();
                        boolean food = PartBenchShaping.foodShape(option);
                        ItemStack tool = food ? knife : metal ? hammer : organic ? axe : saw;
                        // The table follows the same split as the tool, so the card never shows a smithing hammer on wood.
                        ItemStack station = new ItemStack(food ? FModular.PREP_TABLE_ITEM.get() : metal ? FModular.SMITHING_TABLE_ITEM.get()
                                : organic ? FModular.WOODWORKING_TABLE_ITEM.get() : FModular.STONECUTTER_ITEM.get());
                        out.add(new Entry(stock, tool.isEmpty() ? hammer : tool, station, part, m.minTemperature().value() > 0f));
                    }));
        });
        ENTRIES.put(option, out);
        return out;
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    @Override
    public int contentHeight() {
        return STOCK_Y + SLOT_END;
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
        return Component.translatable("feedback.jei.tool_table_part");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        List<Entry> entries = entries();
        builder.addInputSlot(1, STOCK_Y).setStandardSlotBackground().addItemStacks(entries.stream().map(Entry::stock).toList());
        builder.addSlot(CardSlot.Role.CATALYST, TOOL_X, STOCK_Y).setStandardSlotBackground().addItemStacks(entries.stream().map(Entry::tool).toList());
        builder.addSlot(CardSlot.Role.CATALYST, STATION_X, STOCK_Y).setStandardSlotBackground().addItemStacks(entries.stream().map(Entry::station).toList());
        var out = builder.addOutputSlot(PART_X, STOCK_Y).setOutputSlotBackground().addItemStacks(entries.stream().map(Entry::part).toList());
        if (!option.choices().isEmpty())
            out.addTooltip(Component.translatable("feedback.jei.tool_table_part.slots", java.util.stream.Stream.concat(java.util.stream.Stream.of(option.part().materials().keySet().iterator().next()), option.choices().stream().map(java.util.Map.Entry::getKey))
                    .map(sl -> Component.translatable("modular.feedback.slot." + sl).getString()).collect(java.util.stream.Collectors.joining(", "))));
        return builder.slots();
    }

    /** The flame badge, only while the stock on show is worked hot. */
    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        List<CardSlot> slots = CardDisplay.slots(this);
        if (!slots.isEmpty() && !slots.get(0).items().isEmpty()) {
            ItemStack shown = CardDisplay.shown(slots, 0);
            for (Entry e : entries())
                if (ItemStack.isSameItemSameComponents(e.stock(), shown)) {
                    if (e.hot())
                        out.add(CardChip.badge(CardChip.Glyph.FLAME, 1, STOCK_Y, List.of(Component.translatable("feedback.jei.tool_table_part.hot"))));
                    break;
                }
        }
        if (option.forged())
            out.add(CardChip.icon(CardChip.Glyph.ANVIL, 29, STOCK_Y + 4, List.of(Component.translatable("feedback.jei.tool_table_part.forged"))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, option.label().getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        CardText.arrow(graphics, STATION_X + 21, STOCK_Y + 8, PART_X - STATION_X - 25);
        CardChip.drawAll(graphics, chips());
    }
}
