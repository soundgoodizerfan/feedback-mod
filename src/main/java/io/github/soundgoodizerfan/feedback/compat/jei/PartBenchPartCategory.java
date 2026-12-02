// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The Tool Table's part cards: stock and a hand hammer in, a part out. One card per shape -- the
 * standard one, each laid variant (drawn as its cell diagram) and each forged variant, which says
 * it is forged and shows no rhythm (the pattern is played at the table, not read here). The
 * material rides on the stack, so the stock slot cycles through everything the part can be made of,
 * in the number of cells the shape has, and the part slot cycles beside it.
 */
public class PartBenchPartCategory implements IRecipeCategory<PartBenchShaping.Option> {

    static final RecipeType<PartBenchShaping.Option> TYPE = RecipeType.create("feedback", "tool_table_part", PartBenchShaping.Option.class);

    private static final int WIDTH = 192, HEIGHT = 150;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;
    private static final int CELL = 10;

    private final IDrawable icon;

    public PartBenchPartCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(FModular.SMITHING_TABLE_ITEM.get()));
    }

    @Override
    public RecipeType<PartBenchShaping.Option> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.tool_table_part");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    /** Whether the part belongs to a dish, which is shaped at the Prep Table: a knife where the other tables take a hammer. */
    private static boolean kitchen(PartBenchShaping.Option option) {
        var type = io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known().get(option.type());
        return type != null && type.family() == io.github.soundgoodizerfan.feedback.modular.type.ModularType.Family.DISH;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PartBenchShaping.Option option, IFocusGroup focuses) {
        List<ItemStack> stock = new ArrayList<>(), parts = new ArrayList<>();
        ClientMaterials.get().forEach((id, m) -> {
            // Same trait gate as PartBenchShaping.check: a food shape takes only dough (kneadable).
            if (MaterialNeeds.hasAll(m, option.shaping().traits()))
                m.stockForms(id).stream()
                        .filter(f -> ModularType.fits(option.shaping().stock(), f))
                        .filter(f -> option.stockMb(1f) % FormItems.volume(f) == 0)
                        .findFirst().ifPresent(f -> m.stockStack(id, f, option.stockMb(1f) / FormItems.volume(f)).ifPresent(s -> {
                            stock.add(s);
                            ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(option.shaping().item()));
                            part.set(FDataComponents.MADE_OF.get(), new MadeOf(id, f, option.cells(), option.variant().name()));
                            parts.add(part);
                        }));
        });
        builder.addInputSlot(1, 14).setStandardSlotBackground().addItemStacks(stock);
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 34).setStandardSlotBackground()
                .addItemStacks(kitchen(option) ? FeedbackJeiPlugin.templateTools(ClientMaterials.get()).stream()
                        .filter(io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity::isKnife).toList()
                        : EngineeringCategory.toolStacks(io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.HAMMER));
        builder.addOutputSlot(WIDTH - 25, 34).setOutputSlotBackground().addItemStacks(parts);
    }

    @Override
    public void draw(PartBenchShaping.Option option, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, option.label().getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        graphics.drawString(font, Component.translatable("feedback.jei.tool_table_part.stock", option.cells()), 24, 19, VALUE_COLOUR, false);
        // Two lines when long, short of the output slot.
        var hammer = font.split(Component.translatable(kitchen(option) ? "feedback.jei.tool_table_part.knife"
                : "feedback.jei.tool_table_part.hammer"), 115);
        for (int i = 0; i < hammer.size() && i < 2; i++)
            graphics.drawString(font, hammer.get(i), 24, 35 + (hammer.size() > 1 ? i * 9 : 4), VALUE_COLOUR, false);
        int y = 56;
        if (!option.shaping().choices().isEmpty())
            y = CardText.wrap(graphics, font, Component.translatable("feedback.jei.tool_table_part.slots", java.util.stream.Stream.concat(java.util.stream.Stream.of(option.shaping().slots().get(0)), option.shaping().choices().stream())
                    .map(sl -> Component.translatable("modular.feedback.slot." + sl.name()).getString()).collect(java.util.stream.Collectors.joining(", "))),
                    1, y, WIDTH - 2, LABEL_COLOUR) + 2;
        if (option.forged()) {
            CardText.wrap(graphics, font, Component.translatable("feedback.jei.tool_table_part.forged"), 1, y, WIDTH - 2, LABEL_COLOUR);
            return;
        }
        // The part's size: one square a cell of stock, rows as even as they go.
        int n = Math.max(1, option.cells());
        int perRow = n <= 3 ? n : (int) Math.ceil(Math.sqrt(n));
        for (int i = 0; i < n; i++) {
            int px = 120 + i % perRow * CELL;
            int py = 14 + i / perRow * CELL;
            graphics.fill(px, py, px + CELL - 1, py + CELL - 1, 0x30000000);
        }
        CardText.wrap(graphics, font, Component.translatable("feedback.jei.tool_table_part.note"), 1, y, WIDTH - 2, LABEL_COLOUR);
    }
}
