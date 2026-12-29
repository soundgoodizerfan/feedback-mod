// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardTools;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringMinigames;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeSamples;
import io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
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
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The Engineering Table's cards: the 3x3 grid and what it makes, the hand tools the work needs (a chip on each says its wear and, for a
 * hammer, the blow it asks), the fasteners (a slot with its count; the quality floor is on its hover), the treatise (a slot with a book
 * badge, so U and R work on it) and a chip for the hand-work game that scores the assembly.
 * <p>
 * Two sources: every {@code feedback:engineering} recipe, and one build of each complex (blueprint) modular type, whose core
 * parts sit in the grid (attachments are fitted on the Fit tab, so they are not here) and whose grid and output cycle in step through
 * the materials that fit. Tool slots cycle every item with the ability, fastener slots every fastener form of every material at or above
 * the floor; both are read when the card is shown, since the materials arrive after the recipe browser starts.
 * <p>
 * {@code type} is empty for a recipe (its {@code grid} is the nine cells, empty ones {@link Ingredient#EMPTY}, and {@code output} the
 * result) and the modular type's id for a generated build (grid and output are made when the card is shown). The cards of a recipe are
 * told apart by {@code id}.
 * <p>
 * {@code prototype} is empty, or the volume a prototype card is built without: the grid is then the type's one design
 * ({@link PrototypeSamples}) or the recipe's own, the output carries the mark, and {@code school} names the volumes still needed.
 */
public record EngineeringCard(ResourceLocation id, boolean generated, List<Ingredient> grid, ItemStack output,
                              List<EngineeringRecipe.Tool> tools, Fasteners.Need need, String school, String minigame, boolean carriesCircuit, String prototype)
        implements CardView {

    public static final String KIND = "feedback:engineering";
    public static final int WIDTH = 168, HEIGHT = 168;
    private static final int TOOLS_Y = 76, ROW = 18, MAX_TOOLS = 4, RIGHT_X = 130, NOTE_X = 44, BUILDS = 40, PROTOTYPE_BUILDS = 16;
    private static final int TITLE_COLOUR = 0xFF3F3F3F;

    /** The grid, the tool and fastener rows under it, the treatise column and the chips beside it: whichever reaches lowest. */
    @Override
    public int contentHeight() {
        int rows = Math.min(tools.size(), MAX_TOOLS) + (need.count() > 0 ? 1 : 0);
        int end = 14 + 3 * ROW;
        if (rows > 0)
            end = Math.max(end, TOOLS_Y + ROW * rows);
        if (!prototype.isEmpty())
            end = Math.max(end, TOOLS_Y + note().size() * Minecraft.getInstance().font.lineHeight);
        return Math.max(Math.max(end, 14 + ROW * treatises().size()), CardChip.bottom(chips()));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EngineeringCard c && c.generated == generated && c.id.equals(id) && c.prototype.equals(prototype);
    }

    @Override
    public int hashCode() {
        return (id.hashCode() * 31 + (generated ? 1 : 0)) * 31 + prototype.hashCode();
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
                        ? EngineeringMinigames.UPSET.toString() : ""), recipe.carriesCircuit(), "");
    }

    /** The cards of every complex type with a build, from the client's copy of the types. */
    public static List<EngineeringCard> generated(Map<ResourceLocation, GearType> types) {
        List<EngineeringCard> out = new ArrayList<>();
        types.forEach((id, type) -> {
            var carried = type.carried();
            if (!carried.has("blueprint") || !carried.get("blueprint").getAsBoolean())
                return;
            out.add(of(id, type, type.school(), ""));
        });
        return out;
    }

    private static EngineeringCard of(ResourceLocation id, GearType type, String school, String prototype) {
        // shortcut: the new type carries no hand-tool list; the card shows no tools until types name them.
        Fasteners.Need need = type.carried().has("fasteners")
                ? Fasteners.Need.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, type.carried().get("fasteners")).result().orElse(NO_FASTENERS)
                : NO_FASTENERS;
        return new EngineeringCard(id, true, List.of(), ItemStack.EMPTY, List.of(), need, school,
                EngineeringMinigames.forType(type, need.count()), false, prototype);
    }

    /** A card for everything a proof set lets a maker build without its volume: the modular types' designs, and {@code recipes} that make the rest. */
    public static List<EngineeringCard> prototypes(List<ProofTable.Proof> proofs, Map<ResourceLocation, GearType> types, List<EngineeringCard> recipes) {
        List<EngineeringCard> out = new ArrayList<>();
        for (ProofTable.Proof proof : proofs) {
            var lacking = School.needs(proof.volume());
            if (lacking.isEmpty())
                continue;
            for (ResourceLocation part : proof.parts()) {
                if (proof.designs().containsKey(part)) {
                    GearType type = types.get(part);
                    if (type != null)
                        out.add(of(part, type, stillNeeded(type.school(), lacking.get(0)), proof.volume()));
                    continue;
                }
                for (EngineeringCard c : recipes)
                    if (!c.generated && BuiltInRegistries.ITEM.getKey(c.output.getItem()).equals(part))
                        out.add(new EngineeringCard(c.id, false, c.grid, PrototypeSamples.mark(c.output, proof.volume()), c.tools, c.need,
                                stillNeeded(c.school, lacking.get(0)), c.minigame, c.carriesCircuit, proof.volume()));
            }
        }
        return out;
    }

    /** The volumes a prototype lacking {@code lacking} asks for: the rest of its own gate, the volume under it and those {@link School#alsoNeeds} names. */
    private static String stillNeeded(String gate, School.Need lacking) {
        Set<School.Need> held = new LinkedHashSet<>(School.needs(gate));
        held.remove(lacking);
        if (lacking.volume() > 1)
            held.addAll(School.needs(lacking.school().id() + ":" + (lacking.volume() - 1)));
        held.addAll(School.needs(lacking.school().alsoNeeds(lacking.volume())));
        return String.join("+", held.stream().map(n -> n.school().id() + ":" + n.volume()).toList());
    }

    private static final Fasteners.Need NO_FASTENERS = new Fasteners.Need(0, 1, List.of(), List.of());

    /** One build of a complex type: its core parts, one to a cell (the grid holds nine), and the item they make. */
    private record Build(List<ItemStack> cells, ItemStack output) {
    }

    /** The builds of a type in step, one per fitting material (the first is the type's own default): grid cell {@code i} cycles the {@code i}th part of each. */
    private static List<Build> builds(ResourceLocation typeId) {
        GearData types = GearData.known();
        GearType type = types.types().get(typeId);
        Map<ResourceLocation, Material> materials = ClientMaterials.get();
        List<Build> out = new ArrayList<>();
        if (type == null)
            return out;
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        ids.add(null);
        for (String role : type.sockets().keySet())
            for (Material.Located l : ToolDesigns.materials(type, role, types, materials))
                if (ids.size() <= BUILDS)
                    ids.add(l.id());
        int size = -1;
        for (ResourceLocation m : ids) {
            var design = m == null ? ToolDesigns.starter(typeId, types, materials) : ToolDesigns.specimen(typeId, m, types, materials);
            if (design.isEmpty())
                continue;
            List<ItemStack> cells = new ArrayList<>();
            for (ItemStack s : ToolDesigns.stacks(design.get(), type, materials))
                for (int i = 0; i < s.getCount() && cells.size() < 9; i++)
                    cells.add(s.copyWithCount(1));
            var built = ToolDesigns.build(design.get(), types, materials);
            if (built.isEmpty() || (size >= 0 && cells.size() != size))
                continue;
            size = cells.size();
            out.add(new Build(cells, built.get()));
        }
        return out;
    }

    // --- slots ----------------------------------------------------------------------------------

    /** The treatises the card's school field asks for. */
    private List<ItemStack> treatises() {
        List<ItemStack> out = new ArrayList<>();
        for (var need : School.needs(school))
            out.add(Treatises.of(need.school(), need.volume()));
        return out;
    }

    @Override
    public List<CardSlot> slots() {
        List<CardSlot> out = new ArrayList<>();
        if (generated && !prototype.isEmpty()) {
            GearData data = GearData.known();
            ProofTable.Proof proof = ProofTable.get().clientEntries().stream().filter(p -> p.volume().equals(prototype)).findFirst().orElse(null);
            List<PrototypeSamples.Sample> samples = proof == null ? List.of() : PrototypeSamples.of(proof, id, data, ClientMaterials.get(), PROTOTYPE_BUILDS);
            int cells = samples.isEmpty() ? 0 : samples.get(0).cells().size();
            for (int i = 0; i < 9; i++) {
                int cell = i;
                out.add(new CardSlot(1 + 18 * (i % 3), 14 + 18 * (i / 3), CardSlot.Role.INPUT, i >= cells ? List.of() : samples.stream().map(s -> s.cells().get(cell)).toList(),
                        List.of(), i >= cells ? List.of() : List.of(proof.designs().get(id).describe(samples.get(0).sockets().get(i), data))));
            }
            out.add(outputSlot(samples.stream().map(PrototypeSamples.Sample::output).toList(), new ItemStack(BuiltInRegistries.ITEM.get(id))));
        } else if (generated) {
            List<Build> builds = builds(id);
            for (int i = 0; i < 9; i++) {
                int cell = i;
                out.add(new CardSlot(1 + 18 * (i % 3), 14 + 18 * (i / 3), CardSlot.Role.INPUT,
                        builds.stream().filter(b -> cell < b.cells().size()).map(b -> b.cells().get(cell)).toList()));
            }
            out.add(new CardSlot(98, 32, CardSlot.Role.OUTPUT, builds.isEmpty() ? List.of(new ItemStack(BuiltInRegistries.ITEM.get(id)))
                    : builds.stream().map(Build::output).toList()));
        } else {
            for (int i = 0; i < 9; i++) {
                Ingredient in = grid.get(i);
                out.add(new CardSlot(1 + 18 * (i % 3), 14 + 18 * (i / 3), CardSlot.Role.INPUT, in.isEmpty() ? List.of()
                        : prototype.isEmpty() ? List.of(in.getItems())
                        : java.util.Arrays.stream(in.getItems()).map(s -> PrototypeSamples.ingredient(s, prototype)).toList()));
            }
            out.add(prototype.isEmpty() ? new CardSlot(98, 32, CardSlot.Role.OUTPUT, List.of(output)) : outputSlot(List.of(output), new ItemStack(output.getItem())));
        }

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
            out.add(new CardSlot(1, y, CardSlot.Role.INPUT, CardTools.fastenerStacks(need.floor(), need.forms()).stream()
                    .map(s -> s.copyWithCount(need.count())).toList(), List.of(), tip));
        }
        int ty = 14;
        for (ItemStack book : treatises()) {
            out.add(new CardSlot(RIGHT_X, ty, CardSlot.Role.CATALYST, List.of(book)));
            ty += ROW;
        }
        return out;
    }

    /** A prototype's output: a recipe lookup on the finished thing finds the card too. */
    private static CardSlot outputSlot(List<ItemStack> made, ItemStack finished) {
        return new CardSlot(98, 32, CardSlot.Role.OUTPUT, made, List.of(), List.of(), 0, List.of(finished));
    }

    // --- chips and drawing ---------------------------------------------------------------------

    private static CardChip.Glyph glyph(String ability) {
        ResourceLocation id = ResourceLocation.tryParse(ability);
        return switch (id == null ? ability : id.getPath()) {
            case "saw" -> CardChip.Glyph.SAW;
            case "file" -> CardChip.Glyph.FILE;
            case "driver" -> CardChip.Glyph.WRENCH;
            default -> CardChip.Glyph.HAMMER;
        };
    }

    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        int y = TOOLS_Y;
        for (int t = 0; t < tools.size() && t < MAX_TOOLS; t++, y += ROW) {
            EngineeringRecipe.Tool tool = tools.get(t);
            List<Component> hover = new ArrayList<>();
            hover.add(Component.literal(abilityName(tool.ability())));
            hover.add(Component.translatable("feedback.jei.engineering.tool_wear", tool.wear()));
            if (tool.hammerStrength() > 0f)
                hover.add(Component.translatable("feedback.jei.engineering.tool_blow", String.format(Locale.ROOT, "%.1f", tool.hammerStrength())));
            out.add(CardChip.icon(glyph(tool.ability()), 22, y + 4, hover));
        }
        for (int i = 0; i < treatises().size(); i++)
            out.add(CardChip.badge(CardChip.Glyph.BOOK, RIGHT_X, 14 + ROW * i, List.of(Component.translatable("feedback.jei.engineering.school", schoolName(school)))));
        int cy = 14 + ROW * Math.max(1, treatises().size()) + 4;
        if (!minigame.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(minigame);
            String path = rl == null ? minigame : rl.getPath();
            out.add(CardChip.icon(CardChip.Glyph.WRENCH, RIGHT_X + 4, cy, List.of(
                    Component.translatable("feedback.jei.engineering.minigame", Component.translatableWithFallback("feedback.jei.engineering.minigame." + path, path)),
                    Component.translatable("feedback.jei.engineering.blueprint"))));
            cy += 12;
        }
        if (carriesCircuit)
            out.add(CardChip.icon(CardChip.Glyph.SOLDERING_IRON, RIGHT_X + 4, cy, List.of(Component.translatable("feedback.jei.engineering.circuit"))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable(prototype.isEmpty() ? "feedback.jei.engineering" : "feedback.prototype").getString().toUpperCase(Locale.ROOT),
                1, 1, TITLE_COLOUR, false);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        arrow(graphics, 66, 32);
        CardChip.drawAll(graphics, chips());
        int y = TOOLS_Y;
        for (var line : note()) {
            graphics.drawString(font, line, NOTE_X, y, TITLE_COLOUR, false);
            y += font.lineHeight;
        }
    }

    /** What a prototype card says under its output: the volume it is built without, and that proving it writes that volume. */
    private List<net.minecraft.util.FormattedCharSequence> note() {
        return prototype.isEmpty() ? List.of() : Minecraft.getInstance().font.split(
                Component.translatable("feedback.jei.engineering.prototype", schoolName(prototype)), WIDTH - NOTE_X - 1);
    }

    /** The recipe arrow: a shaft and a head, 22 by 15 pixels. */
    private static void arrow(GuiGraphics graphics, int x, int y) {
        int colour = 0xFF8B8B8B;
        graphics.fill(x, y + 5, x + 14, y + 10, colour);
        for (int i = 0; i < 8; i++)
            graphics.fill(x + 14 + i, y + i, x + 15 + i, y + 15 - i, colour);
    }

    private static String abilityName(String ability) {
        ResourceLocation id = ResourceLocation.tryParse(ability);
        String path = id == null ? ability : id.getPath();
        return Component.translatableWithFallback("feedback.jei.engineering.ability." + path, path).getString();
    }

    /** The treatise a school field names ({@code "guns:2"}), or "none". */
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
}
