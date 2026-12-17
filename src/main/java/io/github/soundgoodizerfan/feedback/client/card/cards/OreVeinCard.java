// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardDepth;
import io.github.soundgoodizerfan.feedback.client.card.CardFlow;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientTable;
import io.github.soundgoodizerfan.feedback.worldgen.OreVein;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * An ore vein card: a cross-section drawn as nested rings (scatter outermost, then rim, cap and core), each ring with its ore slot; a depth
 * strip with sea level and the deepslate line; a rarity of one to four pips; chips for size, richness, province, dimension and biomes; the veins it is
 * found with and the outcrops that show it as slots. Output slots, so looking up an ore shows where it is found.
 */
public record OreVeinCard(OreVein vein) implements CardView {

    private static final int WIDTH = 168, HEIGHT = 124, PIC = 26, PIC_Y = 14, RINGS_X = 58, DEPTH_X = 152, DEPTH_H = 52, CHIPS_Y = 70, SLOTS_Y = 104;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626, TRACK = 0xFF8B8B8B;
    private static final int[] RING_COLOURS = {0xFFB5482E, 0xFFD9A441, 0xFF7E9B52, 0xFF6F8FBF, 0xFF9A7BBF, 0xFF7A7A7A};

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The cross-section and its slots, the chips under them, and the companion and outcrop row when the vein has either. */
    @Override
    public int contentHeight() {
        int end = Math.max(PIC_Y + 18 * Math.min(3, ores(vein).size()), CardChip.bottom(chips()));
        if (!vein.companions().isEmpty() || !vein.indicators().isEmpty())
            end = Math.max(end, SLOTS_Y + SLOT_END);
        return end;
    }

    private static ItemStack stack(ResourceLocation id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    /** Core first, then cap, rim and each scatter ore, in the order the slots are drawn. */
    private static List<ResourceLocation> ores(OreVein v) {
        List<ResourceLocation> out = new ArrayList<>();
        out.add(v.ore());
        v.layers().cap().ifPresent(z -> out.add(z.ore()));
        v.layers().rim().ifPresent(z -> out.add(z.ore()));
        v.layers().scatter().forEach(z -> out.add(z.ore()));
        return out;
    }

    private static List<String> layerNames(OreVein v) {
        List<String> out = new ArrayList<>();
        out.add("core");
        v.layers().cap().ifPresent(z -> out.add("cap"));
        v.layers().rim().ifPresent(z -> out.add("rim"));
        v.layers().scatter().forEach(z -> out.add("scatter"));
        return out;
    }

    /** The share of its dimension's slots this vein takes, from the weights the server synced: the constant the rarity word comes from. */
    private static double share(OreVein vein) {
        int total = 0;
        for (OreVein other : io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get().clientEntries())
            if (!java.util.Collections.disjoint(other.dimensions(), vein.dimensions()))
                total += other.weight();
        return total <= 0 ? 0 : 100.0 * vein.weight() / total;
    }

    private static int pips(double share) {
        return share < 1.0 ? 1 : share < 2.0 ? 2 : share < 3.5 ? 3 : 4;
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
        return Component.translatable("feedback.jei.ore_vein");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        List<ResourceLocation> ores = ores(vein);
        List<String> names = layerNames(vein);
        for (int i = 0; i < ores.size(); i++)
            builder.addOutputSlot(RINGS_X + 6 + (i / 3) * 40, PIC_Y + (i % 3) * 18).setOutputSlotBackground().addItemStack(stack(ores.get(i)))
                    .addTooltip(Component.translatable("feedback.jei.ore_vein." + names.get(i)));
        // What it is found with: the veins it comes alongside.
        int[] placed = {0};
        for (var companion : vein.companions())
            io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get().clientEntries().stream().filter(v -> v.id().filter(companion.vein()::equals).isPresent()).findFirst()
                    .ifPresent(v -> builder.addSlot(CardSlot.Role.CATALYST, 12 + 18 * placed[0]++, SLOTS_Y)
                            .setStandardSlotBackground().addItemStack(stack(v.ore())));
        List<ResourceLocation> signs = vein.indicators();
        for (int i = 0; i < signs.size(); i++)
            builder.addOutputSlot(WIDTH - 19 - (signs.size() - 1 - i) * 18, SLOTS_Y).setOutputSlotBackground().addItemStack(stack(signs.get(i)));
        return builder.slots();
    }

    private List<CardChip> chips() {
        CardFlow flow = new CardFlow(1, CHIPS_Y, WIDTH).skip(26);
        flow.add(CardChip.Glyph.DRILL, vein.minY() + ".." + vein.maxY(), "Y", List.of(Component.translatable("feedback.jei.ore_vein.depth.tip"),
                Component.translatable(vein.triangle() ? "feedback.jei.ore_vein.depth.mid" : "feedback.jei.ore_vein.depth.flat")), "feedback.jei.unit.y");
        flow.add(CardChip.Glyph.GAUGE, vein.radius() + "x" + vein.thickness(), "blocks", Component.translatable("feedback.jei.ore_vein.size.tip", vein.radius(), vein.thickness()), null);
        flow.add(CardChip.Glyph.CELL, Readout.number(vein.density() * 100f), "%", Component.translatable("feedback.jei.ore_vein.density.tip"), null);
        if (vein.province().isPresent())
            flow.add(CardChip.Glyph.GLOBE, Component.translatable("feedback.ore_province." + vein.province().get()).getString(), "",
                    Component.translatable("feedback.jei.ore_vein.province.tip"), null);
        List<Component> dims = new ArrayList<>(List.of(Component.translatable("feedback.jei.ore_vein.dimension.tip")));
        vein.dimensions().forEach(d -> dims.add(Component.literal(d.getPath())));
        flow.add(CardChip.Glyph.GLOBE, "", "", dims, null);
        if (!vein.biomeWeights().isEmpty()) {
            List<Component> biomes = new ArrayList<>(List.of(Component.translatable("feedback.jei.ore_vein.biomes.tip")));
            for (OreVein.BiomeWeight bw : vein.biomeWeights())
                biomes.add(Component.literal(bw.biome().location().getPath() + " x" + Readout.number(bw.factor())));
            if (vein.biomeDefault() != 1f)
                biomes.add(Component.translatable("feedback.jei.ore_vein.biomes.else", Readout.number(vein.biomeDefault())));
            flow.add(CardChip.Glyph.LEAF, "", "", biomes, null);
        }
        List<CardChip> out = new ArrayList<>(flow.chips());
        if (!vein.companions().isEmpty())
            out.add(CardChip.icon(CardChip.Glyph.STAR, 1, SLOTS_Y + 4, List.of(Component.translatable("feedback.jei.ore_vein.companions"))));
        if (!vein.indicators().isEmpty())
            out.add(CardChip.icon(CardChip.Glyph.EYE, WIDTH - 19 - vein.indicators().size() * 18 - 2, SLOTS_Y + 4, List.of(Component.translatable("feedback.jei.ore_vein.outcrop.tip"))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        double share = share(vein);
        if (mouseX >= 1 && mouseX < 25 && mouseY >= CHIPS_Y - 1 && mouseY <= CHIPS_Y + 8)
            return List.of(Component.translatable("feedback.jei.ore_vein.rarity." + new String[] {"very_rare", "rare", "uncommon", "common"}[pips(share) - 1]),
                    Component.translatable("feedback.jei.ore_vein.rarity.tip", Readout.number((float) share)));
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        return CardDepth.hover(DEPTH_X, PIC_Y, DEPTH_H, vein.minY(), vein.maxY(), mouseX, mouseY, Component.translatable("feedback.jei.ore_vein.depth.tip"));
    }

    private static void disc(GuiGraphics graphics, int cx, int cy, int r, int colour) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            graphics.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, colour);
        }
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        CardText.title(graphics, font, stack(vein.ore()).getHoverName().getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        // The cross-section: outermost ring first so each inner one paints over it; a ring's colour is the swatch beside its slot.
        int n = ores(vein).size(), cx = 1 + PIC, cy = PIC_Y + PIC;
        for (int k = n - 1; k >= 0; k--)
            disc(graphics, cx, cy, Math.max(3, PIC * (n - k) / n), RING_COLOURS[k % RING_COLOURS.length]);
        for (int i = 0; i < n; i++)
            graphics.fill(RINGS_X + (i / 3) * 40, PIC_Y + (i % 3) * 18 + 6, RINGS_X + 4 + (i / 3) * 40, PIC_Y + (i % 3) * 18 + 10, RING_COLOURS[i % RING_COLOURS.length]);
        // Depth: a vertical strip with the vein's band and the world's marks.
        CardDepth.draw(graphics, DEPTH_X, PIC_Y, DEPTH_H, vein.minY(), vein.maxY());
        // Rarity: one to four pips.
        int pips = pips(share(vein));
        for (int i = 0; i < 4; i++)
            graphics.fill(1 + i * 6, CHIPS_Y + 2, 5 + i * 6, CHIPS_Y + 6, i < pips ? VALUE_COLOUR : TRACK);
        CardChip.drawAll(graphics, chips());
    }
}
