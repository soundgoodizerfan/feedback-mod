// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.unit.Unit;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FItems;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A material's own stats, straight off its {@code material/*.json}: nothing derived, nothing
 * rolled up. The slot is every item made of it (a "uses" lookup on any of them lands here); a
 * stat the file leaves out is left off the card.
 */
public class MaterialStatsCategory implements IRecipeCategory<MaterialStatsCategory.Card> {

    /**
     * One material's card: its stats, or ({@code attuning}) the second card of what it holds of each element. Equality is the record's, so
     * a republish of an unchanged table keeps its cards.
     */
    public record Card(ResourceLocation id, Material material, boolean attuning) {
    }

    static final RecipeType<Card> TYPE = RecipeType.create("feedback", "material_stats", Card.class);

    private static final int WIDTH = 168, HEIGHT = 220, ROWS_TOP = 28, ROW_HEIGHT = 9, MAX_ROWS = 21;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private final IDrawable icon;

    public MaterialStatsCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(FItems.CALIPERS.get()));
    }

    /** Only materials with an item to point at get a card: one of its own, or another mod's that is it. */
    public static List<Card> cards(Map<ResourceLocation, Material> materials) {
        List<Card> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (!m.shownStacks(id).isEmpty()) {
                out.add(new Card(id, m, false));
                out.add(new Card(id, m, true));
            }
        });
        return out;
    }

    @Override
    public RecipeType<Card> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.material_stats");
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

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Card card, IFocusGroup focuses) {
        // Other mods' items that are this material (their tagged brass ingot, an accepted cluster): right-clicking one lands here too.
        List<ItemStack> items = card.material().shownStacks(card.id());
        builder.addInputSlot(WIDTH - 19, 1).setStandardSlotBackground()
                .addItemStacks(items);
    }

    /** The rows {@code card} shows. */
    private static List<String[]> shown(Card card) {
        if (!card.attuning())
            return rows(card.material()).stream().limit(MAX_ROWS).toList();
        var materials = ClientMaterials.get();
        List<String[]> rows = new ArrayList<>();
        for (AttunementElement element : AttunementElement.values())
            rows.add(new String[] {"attuning_" + element.getSerializedName(), AttunementField.capacity(card.material(), element, false, materials)
                    + " / " + AttunementField.capacity(card.material(), element, true, materials)});
        return rows;
    }

    private static void add(List<String[]> rows, String key, Optional<? extends Unit> unit) {
        unit.filter(u -> u.raw() > 0f).ifPresent(u -> row(rows, key, u.raw(), Units.figure(u).getString()));
    }

    private static void number(List<String[]> rows, String key, Optional<? extends Number> value) {
        value.filter(v -> v.floatValue() > 0f).ifPresent(v -> row(rows, key, v.floatValue(), Readout.number(v.floatValue())));
    }

    /** A banded row gets the band word beside the figure; the third cell is the raw figure, for the Shift gloss on hover. */
    private static void row(List<String[]> rows, String key, float raw, String shown) {
        int i = Readout.bandIndex(key, raw);
        if (i < 0)
            rows.add(new String[] {key, shown});
        else
            rows.add(new String[] {key, shown + " (" + Component.translatable("feedback.band." + i).getString() + ")", Float.toString(raw)});
    }

    /** Label key suffix and printed value, in display order. */
    static List<String[]> rows(Material m) {
        List<String[]> rows = new ArrayList<>();
        m.kind().ifPresent(k -> rows.add(new String[] {"kind", Component.translatable("feedback.jei.kind." + k.getSerializedName()).getString()}));
        row(rows, "hardness", m.hardness().raw(), Units.figure(m.hardness()).getString());
        if (m.density().raw() > 0f)
            row(rows, "density", m.density().raw(), Units.figure(m.density()).getString());
        var t = m.thermal();
        add(rows, "melting_point", t.meltingPoint());
        add(rows, "boiling_point", t.boilingPoint());
        add(rows, "anneal", t.annealTemperature());
        add(rows, "service", t.serviceTemperature());
        add(rows, "shock_limit", t.shockLimit());
        t.expansion().filter(v -> v != 0f).ifPresent(v -> row(rows, "expansion", v, Readout.number(v * 1e6f) + " millionths per Tu"));
        add(rows, "oxidation", t.oxidationTemperature());
        add(rows, "thermal_conductivity", t.conductivity());
        add(rows, "cooling_rate", t.coolingRate());
        add(rows, "specific_heat", t.specificHeat());
        add(rows, "latent_fusion", t.latentHeatFusion());
        add(rows, "latent_vaporisation", t.latentHeatVaporisation());
        number(rows, "toxicity", m.toxicity());
        number(rows, "attenuation", m.attenuation());
        number(rows, "corrosivity", m.corrosivity());
        number(rows, "ph", m.ph());
        number(rows, "shear_thickening", m.molten().shearThickening());
        var mech = m.mechanical();
        add(rows, "toughness", mech.toughness());
        number(rows, "ductility", mech.ductility());
        add(rows, "yield", mech.yieldStrength());
        number(rows, "friction", mech.friction());
        number(rows, "abrasiveness", mech.abrasiveness());
        number(rows, "permeability", mech.permeability());
        number(rows, "crush_energy", mech.crushEnergy());
        if (mech.hardenable())
            rows.add(new String[] {"hardenable", Component.translatable("feedback.jei.material.yes").getString()});
        number(rows, "electrical_conductivity", m.electrical().conductivity());
        number(rows, "corrosion", m.corrosionResistance());
        m.combustion().ifPresent(c -> {
            add(rows, "flame", c.flameTemperature());
            add(rows, "flash_point", c.flashPoint());
            number(rows, "burn_ticks", c.burnTicks());
            number(rows, "oxygen_fraction", Optional.of(c.oxygenFraction()));
        });
        m.xpStore().ifPresent(x -> {
            number(rows, "xp_top_level", Optional.of(x.topLevel()));
            number(rows, "xp_capacitance", Optional.of(x.capacitance()));
            number(rows, "xp_conductance", Optional.of(x.conductance()));
            number(rows, "xp_leak", Optional.of(x.leak()));
        });
        m.propellant().ifPresent(p -> add(rows, "ignition", Optional.of(p.ignitionTemperature())));
        m.catalyst().ifPresent(c -> number(rows, "catalyst_activity", Optional.of(c.activity())));
        m.perks().forEach((perk, level) -> rows.add(new String[] {"perk:" + perk.getSerializedName(), String.valueOf(level)}));
        m.food().ifPresent(f -> {
            share(rows, "moisture", f.moisture());
            share(rows, "fat", f.fat());
            share(rows, "fibre", f.fibre());
            qu(rows, "pathogen", f.pathogen());
            qu(rows, "toxin", f.toxin());
            add(rows, "char", f.charTemperature());
            if (f.shelf() > 1f)
                rows.add(new String[] {"shelf", "x" + Readout.number(f.shelf())});
            f.compounds().forEach((id, amount) -> {
                if (amount > 0f)
                    rows.add(new String[] {"compound:" + id, Units.figure(Material.Food.qu(amount)).getString()});
            });
            f.perks().forEach((id, potency) -> {
                if (potency > 0f)
                    rows.add(new String[] {"fperk:" + id, Units.figure(Material.Food.qu(potency)).getString()});
            });
        });
        return rows;
    }

    /** A food strength as the Qu it stands for; a zero is left off. */
    private static void qu(List<String[]> rows, String key, float strength) {
        if (strength > 0f)
            rows.add(new String[] {key, Units.figure(Material.Food.qu(strength)).getString()});
    }

    /** A 0-1 fraction as a percentage; a zero is left off, since it says nothing about this material. */
    private static void share(List<String[]> rows, String key, float fraction) {
        if (fraction > 0f)
            rows.add(new String[] {key, Math.round(fraction * 100f) + "%"});
    }

    private static Component label(String key) {
        if (key.startsWith("compound:"))
            return Component.translatable("compound.feedback." + key.substring("compound:".length()));
        if (key.startsWith("fperk:"))
            return Component.translatable("perk.feedback." + key.substring("fperk:".length()));
        if (key.startsWith("perk:"))
            return Component.translatable("feedback.jei.perk." + key.substring("perk:".length()));
        return Component.translatable("feedback.jei.material." + key);
    }

    /** One plain sentence on what a row means, shown when the label is hovered. */
    private static Component tip(String key) {
        if (key.startsWith("compound:"))
            return Component.translatable("feedback.jei.compound." + key.substring("compound:".length()) + ".tip");
        if (key.startsWith("fperk:"))
            return Component.translatable("perk.feedback." + key.substring("fperk:".length()) + ".gloss");
        if (key.startsWith("perk:"))
            return Component.translatable("feedback.jei.perk." + key.substring("perk:".length()) + ".tip");
        return Component.translatable("feedback.jei.material." + key + ".tip");
    }

    @Override
    public List<Component> getTooltipStrings(Card card, IRecipeSlotsView slots, double mouseX, double mouseY) {
        int row = (int) Math.floor((mouseY - ROWS_TOP) / ROW_HEIGHT);
        List<String[]> rows = shown(card);
        if (mouseY < ROWS_TOP || row < 0 || row >= rows.size() || mouseX < 1 || mouseX > WIDTH)
            return List.of();
        String[] r = rows.get(row);
        if (r[0].equals("kind") && mouseX >= WIDTH - 1 - Minecraft.getInstance().font.width(r[1])) {
            // The value is the kind itself: say why it matters rather than what a "kind" is.
            return card.material().kind().map(k -> List.<Component>of(
                    Component.translatable("feedback.jei.kind." + k.getSerializedName() + ".tip"))).orElse(List.of());
        }
        if (r[0].startsWith("compound:") || r[0].startsWith("fperk:") || r[0].equals("pathogen") || r[0].equals("toxin"))
            return List.of(tip(r[0]), Component.translatable("feedback.jei.material.qu_note").withStyle(net.minecraft.ChatFormatting.GRAY));
        return r.length > 2 ? List.of(tip(r[0]), Readout.rating(r[0], Float.parseFloat(r[2]), "")) : List.of(tip(r[0]));
    }

    @Override
    public void draw(Card card, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        // Short of the material's slot.
        CardText.title(graphics, font, Component.translatable("material." + card.id().getNamespace() + "." + card.id().getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 22, TITLE_COLOUR);
        graphics.fill(1, 22, WIDTH - 1, 23, 0x40000000);
        int y = ROWS_TOP;
        // shortcut: MAX_ROWS rows fit the card; a material with more stats loses the tail, widen HEIGHT if one does.
        for (String[] row : shown(card)) {
            // Value hugs the right edge so a long label has the whole row; one that still would not fit is cut short.
            int valueWidth = font.width(row[1]);
            CardText.title(graphics, font, label(row[0]).getString(), 1, y, WIDTH - valueWidth - 6, LABEL_COLOUR);
            graphics.drawString(font, row[1], WIDTH - 1 - valueWidth, y, VALUE_COLOUR, false);
            y += ROW_HEIGHT;
        }
    }
}
