// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
/**
 * The Weapon tab: one card per material, a sword of that material in the default build (the build the Engineering Table makes with no
 * blueprint). Four figures, each a {@link CardScale} against the swords of the vanilla anchors (wood, stone, iron, diamond) and the
 * range over every sword the loaded materials make: damage, swing speed, edge and parry. A chip beside each says what raises or
 * lowers it. Sword only: no other reference builds.
 */
public record WeaponCard(ResourceLocation id, Material material, ItemStack sword, float damage, float swing, float edge, float parry, int window)
        implements CardView {

    private static final ResourceLocation BLADE = Feedback.id("blade"), HAFTED = Feedback.id("hafted_tool");
    private static final int WIDTH = 176, HEIGHT = 92, ROW = 18, TOP = 20, BAR_X = 22, BAR_W = 70;
    private static final int TITLE_COLOUR = 0xFF3F3F3F;
    private static final List<String> ANCHORS = List.of("oak", "stone", "iron", "diamond");

    /** The four figures in print order: key, glyph. */
    private static final String[] KEYS = {"damage", "swing", "edge", "parry"};
    private static final CardChip.Glyph[] GLYPHS = {CardChip.Glyph.HAMMER, CardChip.Glyph.CLOCK, CardChip.Glyph.FILE, CardChip.Glyph.ANVIL};

    private float value(int i) {
        return new float[] {damage, swing, edge, parry}[i];
    }

    /** A sword of {@code material} in the default build, or empty when the material cannot be made into one. */
    private static java.util.Optional<WeaponCard> of(ResourceLocation id, Material material, GearData types,
                                                     Map<ResourceLocation, Material> materials) {
        if (!types.types().containsKey(HAFTED) || !types.parts().containsKey(BLADE))
            return java.util.Optional.empty();
        try {
            // shortcut: a sword is the hafted type with a blade in its head socket, in the blade's own first shape.
            return ToolDesigns.specimen(HAFTED, id, types, materials)
                    .map(d -> d.with("head", List.of(new GearBuild.Fill(BLADE, types.parts().get(BLADE).variants().isEmpty() ? ""
                            : types.parts().get(BLADE).variants().getFirst().name(),
                            Map.of(types.parts().get(BLADE).materials().keySet().iterator().next(), id), "ingot", 1, Map.of(), 1f, 0))))
                    .flatMap(d -> ToolDesigns.build(d, types, materials))
                    .filter(s -> ModularStacks.figures(s) != null)
                    .map(s -> {
                        ModularFigures f = ModularStacks.figures(s);
                        var parry = ParryTuning.profile(f.get(Fig.MASS), f.get(Fig.REACH), f.get(Fig.BALANCE));
                        return new WeaponCard(id, material, s, f.get(Fig.DAMAGE), f.get(Fig.ATTACK_SPEED), f.get(Fig.BITE),
                                parry.rating() / ParryTuning.WORK_PER_DAMAGE / 2f /* Work -> damage points -> hearts (2 points each) */, parry.window());
                    });
        } catch (RuntimeException e) {
            return java.util.Optional.empty();
        }
    }

    private static List<WeaponCard> all = List.of();
    private static Object allFor;

    /** One card per material that makes a sword; built once per material table, since each is a bake. */
    public static List<WeaponCard> cards(Map<ResourceLocation, Material> materials) {
        var types = GearData.known();
        if (allFor == materials && !all.isEmpty())
            return all;
        List<WeaponCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (!m.shownStacks(id).isEmpty())
                of(id, m, types, materials).ifPresent(out::add);
        });
        allFor = materials;
        all = out;
        return out;
    }

    private static CardScale scale(WeaponCard card, int i, int y) {
        List<WeaponCard> all = cards(ClientMaterials.get());
        float lo = Float.MAX_VALUE, hi = 0f;
        for (WeaponCard c : all) {
            float v = c.value(i);
            if (v > 0f) {
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
        }
        if (lo > hi) {
            lo = 1f;
            hi = 10f;
        }
        List<CardScale.Mark> ticks = new ArrayList<>();
        Map<Float, String> seen = new java.util.TreeMap<>();
        for (String a : ANCHORS)
            for (WeaponCard c : all)
                if (c.id().getPath().equals(a) && c.value(i) > 0f && seen.putIfAbsent(c.value(i), a) == null)
                    ticks.add(new CardScale.Mark(c.value(i), Component.translatable("feedback.jei.anchor.sword",
                            Component.translatable("material.feedback." + a), Readout.number(c.value(i)))));
        List<Component> words = new ArrayList<>();
        words.add(Component.translatable("feedback.jei.weapon." + KEYS[i] + ".name", Readout.number(card.value(i))));
        Map.Entry<Float, String> near = null;
        for (var e : seen.entrySet())
            if (near == null || Math.abs(e.getKey() - card.value(i)) < Math.abs(near.getKey() - card.value(i)))
                near = e;
        if (near != null) {
            float ratio = card.value(i) / near.getKey();
            words.add(Component.translatable(ratio > 1.25f ? "feedback.jei.weapon.above" : ratio < 0.8f ? "feedback.jei.weapon.below" : "feedback.jei.weapon.about",
                    Component.translatable("material.feedback." + near.getValue())));
        }
        if (i == 3)
            words.add(Component.translatable("feedback.jei.weapon.parry.window", card.window()));
        return CardScale.auto(BAR_X, y + 1, BAR_W, lo, hi, ticks, card.value(i), Readout.number(card.value(i)), "", words, List.of());
    }

    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        for (int i = 0; i < KEYS.length; i++)
            out.add(CardChip.icon(GLYPHS[i], 1, TOP + ROW * i, List.of(Component.translatable("feedback.jei.weapon." + KEYS[i] + ".what"),
                    Component.translatable("feedback.jei.weapon." + KEYS[i] + ".drivers").withStyle(net.minecraft.ChatFormatting.GRAY))));
        return out;
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The last bar sits at {@code TOP + ROW * 3 + 3}; its number is a line of text starting a pixel above it. */
    @Override
    public int contentHeight() {
        return TOP + ROW * (KEYS.length - 1) + 3 + 8;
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
        return Component.translatable("feedback.jei.weapon");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addInputSlot(WIDTH - 41, 1).setStandardSlotBackground().addItemStacks(material.shownStacks(id));
        builder.addOutputSlot(WIDTH - 19, 1).setOutputSlotBackground().addItemStack(sword);
        return builder.slots();
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        for (int i = 0; i < KEYS.length; i++) {
            List<Component> h = scale(this, i, TOP + ROW * i + 2).hoverAt(mouseX, mouseY);
            if (!h.isEmpty())
                return h;
        }
        return List.of();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable("material." + id.getNamespace() + "." + id.getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 44, TITLE_COLOUR);
        graphics.fill(1, 18, WIDTH - 1, 19, 0x40000000);
        for (int i = 0; i < KEYS.length; i++)
            scale(this, i, TOP + ROW * i + 2).draw(graphics);
        CardChip.drawAll(graphics, chips());
    }
}
