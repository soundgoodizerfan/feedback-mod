// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The Tool Table's tool cards: one per form of each type -- which roles it has and how many of
 * each -- as a slot per role, cycling through everything that fits it (a part of every material
 * for a shaped role, every item of a form it takes for stock). There is no grid: the table has six
 * slots and the roles may sit in any of them, so the card says what goes in, not where.
 * Below, what the pattern leaves out: the set-in tip or studs, a binding, regrinding the edge at a
 * grindstone, and plating.
 * <p>
 * Built from the client's copy of the {@link ModularType}s and the material table, so a pack's own
 * type or material shows with no edit, and no item is named (philosophy 12).
 */
public class PartBenchToolCategory implements IRecipeCategory<PartBenchToolCategory.Card> {

    static final RecipeType<Card> TYPE = RecipeType.create("feedback", "tool_table_tool", Card.class);

    /** One form of one type. */
    public record Card(ResourceLocation type, int form) {
    }

    private static final int WIDTH = 232, HEIGHT = 302;
    /** Rows of slots in a column; a type with more roles than this (a gun) takes a second column. */
    private static final int ROWS = 8;

    /** The output slot's top, in the top right corner; the words under the roles start below it. */
    private static final int OUTPUT_Y = 18, UNDER_OUTPUT = OUTPUT_Y + 24;

    private static int column(Map<String, Integer> roles, int i) {
        return roles.size() > ROWS ? i / ROWS * 84 : 0;
    }
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private final IDrawable icon;

    public PartBenchToolCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE));
    }

    @Override
    public RecipeType<Card> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.tool_table_tool");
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

    /** The roles the form itself has, in the type's order, and how many of each: {@link ToolDesigns}' own answer. Optional parts are a line of text, not slots. */
    private static Map<String, Integer> roles(ModularType type, int form) {
        return ToolDesigns.counts(type, form, java.util.Set.of(), java.util.Map.of());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Card card, IFocusGroup focuses) {
        ModularType type = ModularTypes.known(card.type());
        if (type == null)
            return;
        Map<ResourceLocation, Material> materials = ClientMaterials.get();
        int i = 0;
        Map<String, Integer> roles = roles(type, card.form());
        for (Map.Entry<String, Integer> r : roles.entrySet()) {
            builder.addInputSlot(1 + column(roles, i), 14 + 20 * (i % ROWS)).setStandardSlotBackground()
                    .addItemStacks(stacks(type.roles().get(r.getKey()), r.getValue(), materials));
            i++;
        }
        builder.addOutputSlot(WIDTH - 25, OUTPUT_Y).setOutputSlotBackground()
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(card.type())));
    }

    /**
     * What fits a role, from the shared model: the standard part of every material for a shaped
     * role (every kind of head for a twin's), {@code count} items of each fitting stock for a raw one.
     */
    static List<ItemStack> stacks(ModularType.Role role, int count, Map<ResourceLocation, Material> materials) {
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

    @Override
    public void draw(Card card, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        ModularType type = ModularTypes.known(card.type());
        if (type == null)
            return;
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, BuiltInRegistries.ITEM.get(card.type()).getDescription().getString().toUpperCase(Locale.ROOT),
                1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        Map<String, Integer> roles = roles(type, card.form());
        int i = 0;
        for (Map.Entry<String, Integer> r : roles.entrySet()) {
            ModularType.Role role = type.roles().get(r.getKey());
            String line = Component.translatable("modular.feedback.role." + role.name()).getString()
                    + (r.getValue() > 1 && !ToolDesigns.shaped(role) ? " x" + r.getValue() : "");
            if (roles.size() > ROWS)
                line = font.plainSubstrByWidth(line, 56);
            graphics.drawString(font, line, 24 + column(roles, i), 19 + 20 * (i % ROWS), VALUE_COLOUR, false);
            i++;
        }
        int y = Math.max(UNDER_OUTPUT, 20 + 20 * Math.min(ROWS, roles.size()) - 2);
        boolean dish = type.family() == ModularType.Family.DISH;
        y = note(graphics, font, y, dish ? "feedback.jei.tool_table_tool.dish" : "feedback.jei.tool_table_tool.slots");
        if (dish)
            return;
        String extras = type.optionals().stream().filter(r -> !roles.containsKey(r))
                .map(r -> Component.translatable("modular.feedback.role." + type.roles().get(r).name()).getString())
                .collect(java.util.stream.Collectors.joining(", "));
        if (!extras.isEmpty())
            y = note(graphics, font, y, Component.translatable("feedback.jei.tool_table_tool.optional", extras));
        if (roles.keySet().stream().anyMatch(r -> type.roles().get(r).set()))
            y = note(graphics, font, y, "feedback.jei.modular.studs");
        else if (type.family() != ModularType.Family.ARMOUR && type.roles().values().stream().anyMatch(ModularType.Role::set))
            y = note(graphics, font, y, "feedback.jei.modular.tip");
        if (type.roles().values().stream().anyMatch(r -> r.name().equals("binding")))
            y = note(graphics, font, y, "feedback.jei.modular.binding");
        if (type.edged())
            y = note(graphics, font, y, "feedback.jei.modular.grind");
        y = note(graphics, font, y, "feedback.jei.modular.coat");
        // A type a cell hosts may be drawn fine on a blueprint: the same machine from a quarter of the parts, placed only in finespace.
        if (io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(card.type())) {
            String fine = io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.fineCounts(roles).entrySet().stream()
                    .map(r -> Component.translatable("modular.feedback.role." + type.roles().get(r.getKey()).name()).getString()
                            + (r.getValue() > 1 && !ToolDesigns.shaped(type.roles().get(r.getKey())) ? " x" + r.getValue() : ""))
                    .collect(java.util.stream.Collectors.joining(", "));
            note(graphics, font, y, Component.translatable("feedback.jei.tool_table_tool.fine", fine));
        }
    }

    private static int note(GuiGraphics graphics, Font font, int y, String key) {
        return note(graphics, font, y, Component.translatable(key));
    }

    private static int note(GuiGraphics graphics, Font font, int y, Component text) {
        graphics.drawWordWrap(font, text, 1, y, WIDTH - 2, LABEL_COLOUR);
        return y + 10 * font.split(text, WIDTH - 2).size() + 2;
    }
}
