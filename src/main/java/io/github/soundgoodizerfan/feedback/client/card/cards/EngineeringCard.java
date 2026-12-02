// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardTools;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringMinigames;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * The Engineering Table's cards: the 3x3 grid and what it makes, then below it the hand tools the work needs (each with its wear
 * and, for a hammer, the blow it asks), the fasteners (how many, and the quality the work is built for), the school whose treatise
 * must be held, and the hand-work game that scores the assembly.
 * <p>
 * Two sources: every {@code feedback:engineering} recipe, and one default build of each complex (blueprint) modular type, whose core
 * parts sit in the grid (attachments are fitted on the Fit tab, so they are not here). Tool slots cycle every item with the ability,
 * fastener slots every fastener form of every material at or above the floor; both are read when the card is shown, since the
 * materials arrive after the recipe browser starts.
 * <p>
 * {@code type} is empty for a recipe (its {@code grid} is the nine cells, empty ones {@link Ingredient#EMPTY}, and {@code output} the
 * result) and the modular type's id for a generated build (grid and output are made when the card is shown). The cards of a recipe are
 * told apart by {@code id}.
 */
public record EngineeringCard(ResourceLocation id, boolean generated, List<Ingredient> grid, ItemStack output,
                              List<EngineeringRecipe.Tool> tools, Fasteners.Need need, String school, String minigame, boolean carriesCircuit)
        implements CardView {

    public static final String KIND = "feedback:engineering";
    public static final int WIDTH = 168, HEIGHT = 250;
    private static final int TOOLS_Y = 76, ROW = 18, MAX_TOOLS = 4;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    @Override
    public boolean equals(Object o) {
        return o instanceof EngineeringCard c && c.generated == generated && c.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode() * 31 + (generated ? 1 : 0);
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
        return Component.translatable("feedback.jei.engineering");
    }

    // --- cards ----------------------------------------------------------------------------------

    /** A card for a recipe. */
    public static EngineeringCard of(ResourceLocation id, EngineeringRecipe recipe) {
        List<Ingredient> cells = new ArrayList<>();
        for (int i = 0; i < 9; i++)
            cells.add(Ingredient.EMPTY);
        var pattern = recipe.pattern();
        if (pattern.isPresent()) {
            int w = pattern.get().width(), h = pattern.get().height();
            for (int y = 0; y < h && y < 3; y++)
                for (int x = 0; x < w && x < 3; x++)
                    cells.set(y * 3 + x, pattern.get().ingredients().get(y * w + x));
        } else {
            int i = 0;
            for (Ingredient in : recipe.getIngredients())
                if (i < 9)
                    cells.set(i++, in);
        }
        return new EngineeringCard(id, false, cells, recipe.getResultItem(null), recipe.tools(), recipe.fasteners(), recipe.school(),
                recipe.minigame().orElse(recipe.fasteners().count() > 0 && EngineeringMinigames.rivetsOnly(recipe.fasteners())
                        ? EngineeringMinigames.UPSET.toString() : ""), recipe.carriesCircuit());
    }

    /** The cards of every complex type with a build, from the client's copy of the types. */
    public static List<EngineeringCard> generated(Map<ResourceLocation, ModularType> types) {
        List<EngineeringCard> out = new ArrayList<>();
        types.forEach((id, type) -> {
            if (type.face() || !type.blueprint() || type.family() == ModularType.Family.DISH || type.patterns().isEmpty())
                return;
            List<EngineeringRecipe.Tool> tools = new ArrayList<>();
            for (String t : type.tools())
                tools.add(new EngineeringRecipe.Tool(t, 1, 0f));
            out.add(new EngineeringCard(id, true, List.of(), ItemStack.EMPTY, tools, type.fasteners(), type.school(),
                    EngineeringMinigames.forType(type, type.fasteners().count()), false));
        });
        return out;
    }

    /** The default build of a complex type: its core parts, one to a cell (the grid holds nine), and the item they make. */
    private record Build(List<List<ItemStack>> cells, ItemStack output) {
    }

    private static Build build(ResourceLocation typeId) {
        var types = ModularTypes.known();
        ModularType type = types.get(typeId);
        Map<ResourceLocation, Material> materials = ClientMaterials.get();
        List<List<ItemStack>> cells = new ArrayList<>();
        ItemStack output = new ItemStack(BuiltInRegistries.ITEM.get(typeId));
        if (type == null)
            return new Build(cells, output);
        var design = ToolDesigns.starter(typeId, types, materials);
        if (design.isPresent()) {
            for (ItemStack s : ToolDesigns.stacks(design.get(), type, materials))
                for (int i = 0; i < s.getCount() && cells.size() < 9; i++)
                    cells.add(List.of(s.copyWithCount(1)));
            var built = ToolDesigns.build(design.get(), types, materials);
            if (built.isPresent())
                output = built.get();
        }
        return new Build(cells, output);
    }

    // --- slots ----------------------------------------------------------------------------------

    @Override
    public List<CardSlot> slots() {
        List<CardSlot> out = new ArrayList<>();
        ItemStack result = output;
        if (generated) {
            Build b = build(id);
            for (int i = 0; i < 9; i++)
                out.add(new CardSlot(1 + 18 * (i % 3), 14 + 18 * (i / 3), CardSlot.Role.INPUT, i < b.cells().size() ? b.cells().get(i) : List.of()));
            result = b.output();
        } else {
            for (int i = 0; i < 9; i++) {
                Ingredient in = grid.get(i);
                out.add(new CardSlot(1 + 18 * (i % 3), 14 + 18 * (i / 3), CardSlot.Role.INPUT, in.isEmpty() ? List.of() : List.of(in.getItems())));
            }
        }
        out.add(new CardSlot(98, 32, CardSlot.Role.OUTPUT, List.of(result)));

        int y = TOOLS_Y;
        for (int t = 0; t < tools.size() && t < MAX_TOOLS; t++, y += ROW) {
            ItemAbility ability = ToolAbilities.byName(tools.get(t).ability());
            out.add(new CardSlot(1, y, CardSlot.Role.CATALYST, ability == null ? List.of() : CardTools.toolStacks(ability)));
        }
        if (need.count() > 0) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.translatable("feedback.jei.engineering.fastener_tip", need.count(), need.floor()));
            if (!need.forms().isEmpty())
                tip.add(Component.translatable("feedback.jei.engineering.fastener_forms", String.join(", ",
                        need.forms().stream().map(f -> f.replace('_', ' ')).toList())));
            out.add(new CardSlot(1, y, CardSlot.Role.INPUT, CardTools.fastenerStacks(need.floor(), need.forms()), List.of(), tip));
        }
        return out;
    }

    // --- drawing --------------------------------------------------------------------------------

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("feedback.jei.engineering").getString().toUpperCase(Locale.ROOT),
                1, 1, TITLE_COLOUR, false);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        arrow(graphics, 66, 32);

        int y = TOOLS_Y;
        for (int t = 0; t < tools.size() && t < MAX_TOOLS; t++, y += ROW) {
            EngineeringRecipe.Tool tool = tools.get(t);
            String name = abilityName(tool.ability());
            Component line = tool.hammerStrength() > 0f
                    ? Component.translatable("feedback.jei.engineering.tool_strength", name, tool.wear(), String.format(Locale.ROOT, "%.1f", tool.hammerStrength()))
                    : Component.translatable("feedback.jei.engineering.tool", name, tool.wear());
            besideSlot(graphics, font, line, y);
        }
        if (need.count() > 0) {
            besideSlot(graphics, font, Component.translatable("feedback.jei.engineering.fasteners",
                    Component.translatable("gui.feedback.engineering.label.fasteners"), need.count(), need.floor()), y);
            y += ROW + 2;
        }
        y = note(graphics, font, y, Component.translatable("feedback.jei.engineering.school", schoolName(school)), VALUE_COLOUR);
        if (carriesCircuit)
            y = note(graphics, font, y, Component.translatable("feedback.jei.engineering.circuit"), VALUE_COLOUR);
        y = note(graphics, font, y, minigame(minigame), VALUE_COLOUR);
        if (!minigame.isEmpty())
            y = note(graphics, font, y, Component.translatable("feedback.jei.engineering.blueprint"), LABEL_COLOUR);
        if (generated)
            note(graphics, font, y, Component.translatable("feedback.jei.engineering.default_build"), LABEL_COLOUR);
    }

    /** The recipe arrow: a shaft and a head, 22 by 15 pixels. */
    private static void arrow(GuiGraphics graphics, int x, int y) {
        int colour = 0xFF8B8B8B;
        graphics.fill(x, y + 5, x + 14, y + 10, colour);
        for (int i = 0; i < 8; i++)
            graphics.fill(x + 14 + i, y + i, x + 15 + i, y + 15 - i, colour);
    }

    /** The words beside a tool or fixings slot whose top is at {@code y}: one line centred on it, or two that fill its height. */
    private static void besideSlot(GuiGraphics graphics, Font font, Component text, int y) {
        var lines = font.split(text, WIDTH - 23);
        for (int i = 0; i < lines.size() && i < 2; i++)
            graphics.drawString(font, lines.get(i), 22, y + (lines.size() > 1 ? i * 9 : 5), VALUE_COLOUR, false);
    }

    private static int note(GuiGraphics graphics, Font font, int y, Component text, int colour) {
        graphics.drawWordWrap(font, text, 1, y, WIDTH - 2, colour);
        return y + 10 * font.split(text, WIDTH - 2).size() + 1;
    }

    private static String abilityName(String ability) {
        ResourceLocation id = ResourceLocation.tryParse(ability);
        String path = id == null ? ability : id.getPath();
        return Component.translatableWithFallback("feedback.jei.engineering.ability." + path, path).getString();
    }

    /** The treatise a school field names ({@code "weapons:2"}), or "none". */
    private static Component schoolName(String field) {
        var needs = School.needs(field);
        if (needs.isEmpty())
            return Component.translatable("feedback.jei.engineering.none");
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < needs.size(); i++) {
            if (i > 0)
                out.append(Component.literal(" + "));
            out.append(Treatises.of(needs.get(i).school(), needs.get(i).volume()).getHoverName());
        }
        return out;
    }

    private static Component minigame(String id) {
        if (id.isEmpty())
            return Component.translatable("feedback.jei.engineering.minigame.none");
        ResourceLocation rl = ResourceLocation.tryParse(id);
        String path = rl == null ? id : rl.getPath();
        return Component.translatable("feedback.jei.engineering.minigame",
                Component.translatableWithFallback("feedback.jei.engineering.minigame." + path, path));
    }
}
