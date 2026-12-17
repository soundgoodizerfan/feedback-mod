// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.client.card.CardAnchors;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.unit.Unit;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * A material's own stats, straight off its {@code material/*.json}, split into domain tabs (mechanical, thermal, chemical, electrical).
 * A material has a card in a tab only when it has a figure that matters there; a figure that is moot for it (wood chars before it
 * melts) is left off. Each figure is a {@link CardScale} bar with its number and vanilla anchors (oak, stone, iron, diamond; a campfire
 * and lava for heat); the figures with no scale to sit on (a kind, a perk, a food share) are plain rows below the bars. The slot is
 * every item made of the material (a "uses" lookup on any of them lands here).
 */
public record MaterialStatsCard(ResourceLocation id, Material material, Domain domain) implements CardView {

    public enum Domain {
        MECHANICAL("mechanical", 150), THERMAL("thermal", 150), CHEMICAL("chemical", 215), ELECTRICAL("electrical", 70);

        public final String key;
        public final int height;

        Domain(String key, int height) {
            this.key = key;
            this.height = height;
        }
    }

    /** One reading: the raw figure (which places it on its scale), its number as printed, its unit and the hover key of that unit. */
    private record Reading(float raw, String number, String unit, String unitHover) {
    }

    /** A figure drawn as a bar: its key, how to read it off a material, whether heat anchors or material anchors go on its scale. */
    private record Fig(String key, Function<Material, Reading> read, boolean heat, boolean linear) {
    }

    private static final int WIDTH = 176, ROWS_TOP = 18, ROW_HEIGHT = 11, LABEL_W = 60, BAR_X = 64, BAR_W = 58;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;
    /** The vanilla materials a figure is read against: wood, stone, iron, diamond. */
    private static final List<String> ANCHORS = List.of("oak", "stone", "iron", "diamond");

    // --- readings -------------------------------------------------------------------------------

    private static Reading unit(Optional<? extends Unit> u) {
        return u.filter(v -> v.raw() > 0f).map(MaterialStatsCard::unit).orElse(null);
    }

    private static Reading unit(Unit u) {
        if (u.raw() <= 0f)
            return null;
        String shown = Units.figure(u).getString();
        int space = shown.indexOf(' ');
        return new Reading(u.raw(), space < 0 ? shown : shown.substring(0, space), space < 0 ? "" : shown.substring(space + 1), u.unitKey() + ".hover");
    }

    private static Reading number(Optional<? extends Number> v) {
        return v.filter(n -> n.floatValue() > 0f).map(n -> new Reading(n.floatValue(), Readout.number(n.floatValue()), "", "")).orElse(null);
    }

    private static Reading ppm(Optional<Float> v) {
        return v.filter(n -> n != 0f).map(n -> new Reading(Math.abs(n * 1e6f), Readout.number(n * 1e6f), "ppm/Tu", "feedback.jei.unit.ppm")).orElse(null);
    }

    /** Wood chars, food scorches, a foam burns before it melts: a melting or boiling point it would never reach is left off. */
    private static boolean moot(Material m) {
        float melt = m.thermal().meltingPoint().map(t -> t.value()).orElse(0f);
        if (melt <= 0f)
            return true;
        if (m.thermal().oxidationTemperature().filter(t -> t.value() > 0f && t.value() < melt).isPresent())
            return true;
        if (m.get(MaterialFacets.COMBUSTION).flatMap(c -> c.flashPoint()).filter(t -> t.value() > 0f && t.value() < melt).isPresent())
            return true;
        return m.get(MaterialFacets.FOOD).filter(f -> f.charTemperature().filter(t -> t.value() > 0f && t.value() < melt).isPresent()).isPresent();
    }

    private static final Map<Domain, List<Fig>> FIGS = Map.of(
            Domain.MECHANICAL, List.of(
                    new Fig("hardness", m -> unit(m.hardness()), false, false),
                    new Fig("toughness", m -> unit(m.mechanical().toughness()), false, false),
                    new Fig("yield", m -> unit(m.mechanical().yieldStrength()), false, false),
                    new Fig("density", m -> unit(m.density()), false, false),
                    new Fig("friction", m -> number(m.mechanical().friction()), false, false),
                    new Fig("abrasiveness", m -> number(m.mechanical().abrasiveness()), false, false)),
            Domain.THERMAL, List.of(
                    new Fig("melting_point", m -> moot(m) ? null : unit(m.thermal().meltingPoint()), true, false),
                    new Fig("boiling_point", m -> moot(m) ? null : unit(m.thermal().boilingPoint()), true, false),
                    new Fig("anneal", m -> unit(m.thermal().annealTemperature()), true, false),
                    new Fig("service", m -> unit(m.thermal().serviceTemperature()), true, false),
                    new Fig("shock_limit", m -> unit(m.thermal().shockLimit()), false, false),
                    new Fig("thermal_conductivity", m -> unit(m.thermal().conductivity()), false, false),
                    new Fig("cooling_rate", m -> unit(m.thermal().coolingRate()), false, false),
                    new Fig("specific_heat", m -> unit(m.thermal().specificHeat()), false, false),
                    new Fig("latent_fusion", m -> moot(m) ? null : unit(m.thermal().latentHeatFusion()), false, false),
                    new Fig("latent_vaporisation", m -> moot(m) ? null : unit(m.thermal().latentHeatVaporisation()), false, false),
                    new Fig("expansion", m -> ppm(m.thermal().expansion()), false, false)),
            Domain.CHEMICAL, List.of(
                    new Fig("oxidation", m -> unit(m.thermal().oxidationTemperature()), true, false),
                    new Fig("flame", m -> m.get(MaterialFacets.COMBUSTION).map(c -> unit(c.flameTemperature())).orElse(null), true, false),
                    new Fig("flash_point", m -> m.get(MaterialFacets.COMBUSTION).map(c -> unit(c.flashPoint())).orElse(null), true, false),
                    new Fig("ignition", m -> m.propellant().map(p -> unit(p.ignitionTemperature())).orElse(null), true, false),
                    new Fig("corrosion", m -> number(m.corrosionResistance()), false, true),
                    new Fig("ph", m -> number(m.get(MaterialFacets.PH)), false, true)),
            Domain.ELECTRICAL, List.of(
                    new Fig("electrical_conductivity", m -> number(m.electrical().conductivity()), false, false)));

    /** Keys of the plain rows each tab carries: what has no scale to sit on. */
    private static final Map<Domain, List<String>> TEXT = Map.of(
            Domain.MECHANICAL, List.of("ductility", "permeability", "crush_energy", "hardenable"),
            Domain.THERMAL, List.of(),
            Domain.CHEMICAL, List.of("toxicity", "attenuation", "corrosivity", "shear_thickening", "burn_ticks", "oxygen_fraction", "catalyst_activity",
                    "xp_top_level", "xp_capacitance", "xp_conductance", "xp_leak", "moisture", "fat", "fibre", "pathogen", "toxin", "char", "shelf"),
            Domain.ELECTRICAL, List.of());

    // --- cards ----------------------------------------------------------------------------------

    /** Only materials with an item to point at get a card, in a tab only when something there matters to them. */
    public static List<MaterialStatsCard> cards(Map<ResourceLocation, Material> materials, Domain domain) {
        List<MaterialStatsCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (!m.shownStacks(id).isEmpty() && (!bars(m, domain).isEmpty() || !plain(m, domain).isEmpty()))
                out.add(new MaterialStatsCard(id, m, domain));
        });
        return out;
    }

    /** The mechanical tab, for the guide's old name for this kind. */
    public static List<MaterialStatsCard> cards(Map<ResourceLocation, Material> materials) {
        return cards(materials, Domain.MECHANICAL);
    }

    private record Bar(Fig fig, Reading reading) {
    }

    private static List<Bar> bars(Material m, Domain domain) {
        List<Bar> out = new ArrayList<>();
        for (Fig f : FIGS.get(domain)) {
            Reading r = f.read().apply(m);
            if (r != null)
                out.add(new Bar(f, r));
        }
        return out;
    }

    /** The plain rows of a tab: key and printed value. Words are free; a number is printed with no band beside it. */
    private static List<String[]> plain(Material m, Domain domain) {
        List<String[]> out = new ArrayList<>();
        if (domain == Domain.ELECTRICAL) {
            m.electrical().insulation().ifPresent(b -> out.add(new String[] {"insulation", Component.translatable(b.key()).getString()}));
            return out;
        }
        List<String> keys = TEXT.get(domain);
        for (String[] row : oldRows(m))
            if (keys.contains(row[0]) || (domain == Domain.CHEMICAL && (row[0].startsWith("compound:") || row[0].startsWith("fperk:") || row[0].startsWith("perk:"))))
                out.add(new String[] {row[0], row[1]});
        // The kind heads the chemical tab, but a material with nothing else to say there has no card for it.
        if (domain == Domain.CHEMICAL && (!out.isEmpty() || !bars(m, domain).isEmpty()))
            m.kind().ifPresent(k -> out.add(0, new String[] {"kind", Component.translatable("feedback.jei.kind." + k.getSerializedName()).getString()}));
        return out;
    }

    /** The free-standing rows, as the card always printed them (food shares, perks, XP, catalysts), without bands. */
    private static List<String[]> oldRows(Material m) {
        List<String[]> rows = new ArrayList<>();
        txt(rows, "ductility", m.mechanical().ductility());
        txt(rows, "permeability", m.mechanical().permeability());
        txt(rows, "crush_energy", m.mechanical().crushEnergy());
        if (m.mechanical().hardenable())
            rows.add(new String[] {"hardenable", Component.translatable("feedback.jei.material.yes").getString()});
        txt(rows, "toxicity", m.get(MaterialFacets.TOXICITY));
        txt(rows, "attenuation", m.get(MaterialFacets.ATTENUATION));
        txt(rows, "corrosivity", m.get(MaterialFacets.CORROSIVITY));
        txt(rows, "shear_thickening", m.molten().shearThickening());
        m.get(MaterialFacets.COMBUSTION).ifPresent(c -> {
            txt(rows, "burn_ticks", c.burnTicks());
            txt(rows, "oxygen_fraction", Optional.of(c.oxygenFraction()));
        });
        m.xpStore().ifPresent(x -> {
            txt(rows, "xp_top_level", Optional.of(x.topLevel()));
            txt(rows, "xp_capacitance", Optional.of(x.capacitance()));
            txt(rows, "xp_conductance", Optional.of(x.conductance()));
            txt(rows, "xp_leak", Optional.of(x.leak()));
        });
        m.get(MaterialFacets.CATALYST).ifPresent(c -> txt(rows, "catalyst_activity", Optional.of(c.activity())));
        m.get(MaterialFacets.PERKS).forEach((perk, level) -> rows.add(new String[] {"perk:" + perk.getSerializedName(), String.valueOf(level)}));
        m.get(MaterialFacets.FOOD).ifPresent(f -> {
            share(rows, "moisture", f.moisture());
            share(rows, "fat", f.fat());
            share(rows, "fibre", f.fibre());
            qu(rows, "pathogen", f.pathogen());
            qu(rows, "toxin", f.toxin());
            f.charTemperature().filter(t -> t.value() > 0f).ifPresent(t -> rows.add(new String[] {"char", Units.figure(t).getString()}));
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

    private static void txt(List<String[]> rows, String key, Optional<? extends Number> v) {
        v.filter(n -> n.floatValue() > 0f).ifPresent(n -> rows.add(new String[] {key, Readout.number(n.floatValue())}));
    }

    private static void qu(List<String[]> rows, String key, float strength) {
        if (strength > 0f)
            rows.add(new String[] {key, Units.figure(Material.Food.qu(strength)).getString()});
    }

    private static void share(List<String[]> rows, String key, float fraction) {
        if (fraction > 0f)
            rows.add(new String[] {key, Math.round(fraction * 100f) + "%"});
    }

    // --- scales ---------------------------------------------------------------------------------

    private static final Map<String, float[]> RANGES = new java.util.HashMap<>();
    private static Object rangesFor;

    /** The least and most of a figure over every loaded material, so a new mod's material widens the bar. */
    private static float[] range(Fig fig) {
        var materials = ClientMaterials.get();
        if (rangesFor != materials) {
            RANGES.clear();
            rangesFor = materials;
        }
        return RANGES.computeIfAbsent(fig.key(), k -> {
            float lo = Float.MAX_VALUE, hi = 0f;
            for (Material m : materials.values()) {
                Reading r = fig.read().apply(m);
                if (r != null && r.raw() > 0f) {
                    lo = Math.min(lo, r.raw());
                    hi = Math.max(hi, r.raw());
                }
            }
            return lo > hi ? new float[] {1f, 10f} : new float[] {lo, hi};
        });
    }

    private static Component name(String id) {
        return Component.translatable("material.feedback." + id);
    }

    private CardScale scale(Bar bar, int y) {
        Fig fig = bar.fig();
        float[] r = range(fig);
        List<CardScale.Mark> ticks = new ArrayList<>();
        List<Component> words = new ArrayList<>();
        words.add(Component.translatable("feedback.jei.material." + fig.key()).append(": " + bar.reading().number() + (bar.reading().unit().isEmpty() ? "" : " " + bar.reading().unit())));
        if (fig.heat())
            ticks.addAll(CardAnchors.heat());
        else if (!fig.linear()) {
            var materials = ClientMaterials.get();
            Map<Float, String> seen = new java.util.TreeMap<>();
            for (String a : ANCHORS) {
                Material am = materials.get(ResourceLocation.fromNamespaceAndPath("feedback", a));
                Reading ar = am == null ? null : fig.read().apply(am);
                if (ar != null && seen.putIfAbsent(ar.raw(), a) == null)
                    ticks.add(new CardScale.Mark(ar.raw(), Component.translatable("feedback.jei.anchor.material", name(a), ar.number() + (ar.unit().isEmpty() ? "" : " " + ar.unit()))));
            }
            // Anchor words come first: the nearest vanilla material, then a consequence.
            Map.Entry<Float, String> near = null;
            for (var e : seen.entrySet())
                if (near == null || Math.abs(e.getKey() - bar.reading().raw()) < Math.abs(near.getKey() - bar.reading().raw()))
                    near = e;
            if (near != null) {
                float ratio = bar.reading().raw() / near.getKey();
                words.add(Component.translatable(ratio > 1.25f ? "feedback.jei.anchor.above" : ratio < 0.8f ? "feedback.jei.anchor.below" : "feedback.jei.anchor.about", name(near.getValue())));
            }
        } else if (fig.key().equals("ph"))
            ticks.add(new CardScale.Mark(7f, Component.translatable("feedback.jei.anchor.ph_water")));
        words.add(Component.translatable("feedback.jei.material." + fig.key() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY));
        CardScale s = CardScale.auto(BAR_X, y + 1, BAR_W, r[0], r[1], ticks, bar.reading().raw(), bar.reading().number(), bar.reading().unit(), words,
                bar.reading().unitHover().isEmpty() ? List.of() : unitHover(bar.reading()));
        return fig.linear() ? s.linear() : s;
    }

    private static List<Component> unitHover(Reading r) {
        if (r.unitHover().equals("feedback.unit.tu.hover"))
            return CardAnchors.unitTu();
        return List.of(Component.translatable(r.unitHover()));
    }

    // --- view -----------------------------------------------------------------------------------

    public static final int WIDTH_PX = WIDTH;

    /**
     * A JEI category has one size, so the tab is as tall as its tallest card among the loaded materials; the
     * domain's fixed height stands in only before materials are synced.
     */
    public static int heightPx(Domain domain) {
        var materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        if (heightsFor != materials) {
            HEIGHTS.clear();
            heightsFor = materials;
        }
        return HEIGHTS.computeIfAbsent(domain, d -> {
            int tallest = 0;
            for (MaterialStatsCard card : cards(materials, d))
                tallest = Math.max(tallest, card.contentHeight());
            return tallest > 0 ? tallest : d.height;
        });
    }

    /** Heights are measured once per material table; a card asks every frame. */
    private static final Map<Domain, Integer> HEIGHTS = new java.util.EnumMap<>(Domain.class);
    private static Object heightsFor;

    /** Where {@link #draw} ends: the bars, the gap, the plain rows, and a little margin. */
    @Override
    public int contentHeight() {
        int plain = plain(material, domain).size();
        return ROWS_TOP + ROW_HEIGHT * bars(material, domain).size() + (plain > 0 ? 3 + ROW_HEIGHT * plain : 0) + 2;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return heightPx(domain);
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.material_stats." + domain.key);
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

    private static Component tip(String key) {
        if (key.startsWith("compound:"))
            return Component.translatable("feedback.jei.compound." + key.substring("compound:".length()) + ".tip");
        if (key.startsWith("fperk:"))
            return Component.translatable("perk.feedback." + key.substring("fperk:".length()) + ".gloss");
        if (key.startsWith("perk:"))
            return Component.translatable("feedback.jei.perk." + key.substring("perk:".length()) + ".tip");
        return Component.translatable("feedback.jei.material." + key + ".tip");
    }

    private List<CardScale> scales() {
        List<CardScale> out = new ArrayList<>();
        int y = ROWS_TOP;
        for (Bar b : bars(material, domain)) {
            out.add(scale(b, y));
            y += ROW_HEIGHT;
        }
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<CardScale> scales = scales();
        List<Component> bar = CardScale.hover(scales, mouseX, mouseY);
        if (!bar.isEmpty())
            return bar;
        List<Bar> bars = bars(material, domain);
        int row = Math.floorDiv(mouseY - ROWS_TOP, ROW_HEIGHT);
        if (mouseY >= ROWS_TOP && row >= 0 && row < bars.size() && mouseX < BAR_X)
            return List.of(tip(bars.get(row).fig().key()));
        List<String[]> plain = plain(material, domain);
        int p = Math.floorDiv(mouseY - (ROWS_TOP + ROW_HEIGHT * bars.size() + 3), ROW_HEIGHT);
        if (p >= 0 && p < plain.size() && mouseY >= ROWS_TOP + ROW_HEIGHT * bars.size() + 3) {
            String key = plain.get(p)[0];
            if (key.equals("kind") && material.kind().isPresent())
                return List.of(Component.translatable("feedback.jei.kind." + material.kind().get().getSerializedName() + ".tip"));
            if (key.startsWith("compound:") || key.startsWith("fperk:") || key.equals("pathogen") || key.equals("toxin"))
                return List.of(tip(key), Component.translatable("feedback.jei.material.qu_note").withStyle(net.minecraft.ChatFormatting.GRAY));
            return List.of(tip(key));
        }
        return List.of();
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        // Other mods' items that are this material (their tagged brass ingot, an accepted cluster): right-clicking one lands here too.
        builder.addInputSlot(WIDTH - 19, 1).setStandardSlotBackground().addItemStacks(material.shownStacks(id));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable("material." + id.getNamespace() + "." + id.getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 22, TITLE_COLOUR);
        graphics.fill(1, 12, WIDTH - 1, 13, 0x40000000);
        List<Bar> bars = bars(material, domain);
        int y = ROWS_TOP;
        for (Bar b : bars) {
            CardText.title(graphics, font, label(b.fig().key()).getString(), 1, y, LABEL_W, LABEL_COLOUR);
            scale(b, y).draw(graphics);
            y += ROW_HEIGHT;
        }
        y += 3;
        for (String[] row : plain(material, domain)) {
            int valueWidth = font.width(row[1]);
            CardText.title(graphics, font, label(row[0]).getString(), 1, y, WIDTH - valueWidth - 6, LABEL_COLOUR);
            graphics.drawString(font, row[1], WIDTH - 1 - valueWidth, y, VALUE_COLOUR, false);
            y += ROW_HEIGHT;
        }
    }
}
