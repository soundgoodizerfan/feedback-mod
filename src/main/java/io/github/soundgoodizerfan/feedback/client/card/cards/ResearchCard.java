// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardFlow;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.net.ResearchSyncPayload;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
/**
 * What starts a research at the Research Table: for a treatise volume the Blank Treatise and the volume before it (held, not used up); for an
 * attunement the kind of offering and whether a potion stands in. Verbs and words, never the board's answers.
 */
public record ResearchCard(School school, int volume, ResourceLocation effect, String grade, String property, boolean reagent, String app, String subject) implements CardView {



    /**
     * One research: a volume ({@code school} set), an attunement ({@code school} and {@code app} null) or an
     * app ({@code app} set, {@code subject} an item id or {@code #tag}).
     */


    private static final int WIDTH = 168, HEIGHT = 96;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    /** Every volume with the types it takes, then every attunement (each is researched into a rite, again for a better one). */
    public static List<ResearchCard> cards(List<ResearchSyncPayload.Entry> first, Map<ResourceLocation, Attunements.Effect> effects) {
        List<ResearchCard> out = new ArrayList<>();
        for (School school : School.values())
            for (int v = 1; v <= school.volumes(); v++)
                out.add(new ResearchCard(school, v, null, "", "", false, null, ""));
        for (var e : effects.values()) {
            String grade = e.target() < 0.35f ? "modest" : e.target() < 0.65f ? "good" : e.target() < 0.85f ? "fine" : "exceptional";
            out.add(new ResearchCard(null, 0, e.id(), grade, e.offering().orElse("hardness"), e.reagent().isPresent(), null, ""));
        }
        for (var e : first)
            if (e.school().equals("app") && e.types().size() == 2)
                out.add(new ResearchCard(null, 0, null, "", "", false, e.types().get(0), e.types().get(1)));
        return out;
    }

    /** The stacks an app's subject can be: the item named, or every item of the tag named. */
    private static List<ItemStack> subjects(String subject) {
        List<ItemStack> out = new ArrayList<>();
        if (subject.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(subject.substring(1));
            if (tag != null)
                BuiltInRegistries.ITEM.getTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, tag))
                        .ifPresent(set -> set.forEach(h -> out.add(new ItemStack(h.value()))));
        } else {
            ResourceLocation id = ResourceLocation.tryParse(subject);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id))
                out.add(new ItemStack(BuiltInRegistries.ITEM.get(id)));
        }
        return out;
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The slot row, then the chips under it. */
    @Override
    public int contentHeight() {
        return Math.max(18 + SLOT_END, CardChip.bottom(chips()));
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
        return Component.translatable("feedback.jei.research");
    }

    @Override
    public List<CardSlot> slots() {
        var card = this;
        CardLayout builder = new CardLayout();

        if (card.app() != null) {
            builder.addSlot(CardSlot.Role.INPUT, 1, 18).setStandardSlotBackground().addItemStack(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.FLOPPY_DISK.get()));
            var subject = builder.addSlot(CardSlot.Role.CATALYST, 51, 18).setStandardSlotBackground();
            for (ItemStack s : subjects(card.subject()))
                subject.addItemStack(s);
            builder.addOutputSlot(143, 18).setOutputSlotBackground().addItemStack(io.github.soundgoodizerfan.feedback.control.computer.ComputerApps.disk(card.app()));
            return builder.slots();
        }
        if (card.school() == null) {
            builder.addSlot(CardSlot.Role.INPUT, 1, 18).setStandardSlotBackground().addItemStack(new ItemStack(FModular.BLANK_RITE.get()));
            if (card.reagent())
                builder.addSlot(CardSlot.Role.CATALYST, 51, 18).setStandardSlotBackground().addItemStacks(io.github.soundgoodizerfan.feedback.client.card.ThermalCard.brews())
                        .addTooltip(Component.translatable("feedback.jei.research.reagent"));
            builder.addOutputSlot(143, 18).setOutputSlotBackground().addItemStack(io.github.soundgoodizerfan.feedback.modular.attunement.Rites.of(card.effect(), 1f));
            return builder.slots();
        }
        builder.addSlot(CardSlot.Role.INPUT, 1, 18).setStandardSlotBackground().addItemStack(new ItemStack(FModular.BLANK_TREATISE.get()));
        if (card.volume() > 1)
            builder.addSlot(CardSlot.Role.CATALYST, 21, 18).setStandardSlotBackground().addItemStack(Treatises.of(card.school(), card.volume() - 1));
        builder.addOutputSlot(143, 18).setOutputSlotBackground().addItemStack(Treatises.of(card.school(), card.volume()));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        String title = card.app() != null ? Component.translatable("item.feedback.app." + card.app()).getString()
                : card.school() == null ? Component.translatable("attunement.feedback." + card.effect().getPath()).getString()
                : Component.translatable(card.school().itemKey(card.volume())).getString();
        CardText.title(graphics, font, title, 1, 1, WIDTH - 2, TITLE_COLOUR);
        int lastX = card.app() != null || card.reagent() ? 51 : card.school() != null && card.volume() > 1 ? 21 : 1;
        int from = lastX + (card.school() != null && card.volume() > 1 ? 30 : 20);
        CardText.arrow(graphics, from, 26, 141 - from - 2);
        CardChip.drawAll(graphics, chips());
    }

    private List<CardChip> chips() {
        CardFlow flow = new CardFlow(1, 42, WIDTH);
        flow.add(CardChip.Glyph.XP, "40", "XPu", Component.translatable("feedback.jei.research.cost"), "feedback.jei.unit.xpu");
        if (school() == null && app() == null) {
            flow.add(CardChip.Glyph.STAR, Component.translatable("gui.feedback.research_table.grade." + grade()).getString(), "",
                    Component.translatable("feedback.jei.research.grade"), null);
            flow.add(CardChip.Glyph.GAUGE, Component.translatable("gui.feedback.research_table.property." + property()).getString(), "",
                    Component.translatable("feedback.jei.research.property"), null);
            if (reagent())
                flow.add(CardChip.Glyph.DROP, Component.translatable("feedback.jei.research.more_ink").getString(), "",
                        Component.translatable("feedback.jei.research.reagent"), null);
        }
        List<CardChip> out = new ArrayList<>(flow.chips());
        if (school() != null && volume() > 1)
            out.add(CardChip.badge(CardChip.Glyph.BOOK, 21, 18, List.of(Component.translatable("feedback.jei.research.held"))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }
}
