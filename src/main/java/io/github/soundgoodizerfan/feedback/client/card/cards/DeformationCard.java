// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.card.WorkCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
/**
 * A process card: what mechanical deformation does to one material, stated in exact units.
 *
 * <h2>A spec sheet, not a recipe</h2>
 * Every figure here is a <em>requirement</em>, and philosophy 10 says requirements are free and
 * exact. A player may read that copper wants 14 Wu on their first day, own nothing, and still fail
 * repeatedly -- knowing the target and knowing where you are are different problems, and only the
 * second is for sale. So the card prints figures without apology.
 *
 * <h2>Why the card looks like this</h2>
 * It deliberately does not look like a crafting recipe. There is no arrow implying a machine that
 * performs a transformation on request, because no such machine exists: the hammer applies force to
 * whatever is in front of it and this table describes how the <em>material</em> answers. Labelled
 * rows read as a handbook entry for a material, which is what it is.
 * <p>
 * <b>Corrected: the operation name used to live only on the category tab, on the theory that "the
 * card is about copper; mechanical deformation is the shelf it sits on."</b> That held while
 * {@link FItems#MECHANICAL_HAMMER} was the only catalyst this category had. It stopped holding the
 * moment the Wire Drawer, Rolling Mill and Mechanical Press all started publishing into the same
 * category -- a player looking at a list of cards had no way to tell a hammer's blow recipe from a
 * wire drawer's draw recipe, because both are "mechanical deformation" and neither said which
 * machine wants it. The operation is now a row on every card (see {@link #draw}), and {@link
 * RemovalCategory} was given the identical row from the start for the same reason.
 */
public record DeformationCard(Deformation recipe) implements CardView {


    public static final int WIDTH_PX = WorkCard.WIDTH, HEIGHT_PX = WorkCard.TALL + ReachCard.HEIGHT;

    private boolean windowed() {
        return recipe.minTemperature().value() > 0 || recipe.maxTemperature().value() < Float.MAX_VALUE;
    }

    /** Two chips, or three and the reach block when the work has a temperature window. */
    @Override
    public int contentHeight() {
        return windowed() ? WorkCard.TALL + ReachCard.HEIGHT : WorkCard.HEIGHT;
    }

    @Override
    public int width() {
        return WorkCard.WIDTH;
    }

    @Override
    public int height() {
        return WorkCard.TALL + ReachCard.HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.mechanical_deformation");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        WorkCard.slots(builder, recipe.input(), recipe.operation(), recipe.result());
        // What the work drives out of the piece (a bloom's slag) is a second output.
        if (!recipe.byproduct().isEmpty())
            builder.addOutputSlot(WorkCard.byproductX(), WorkCard.byproductY()).setOutputSlotBackground().addItemStack(recipe.byproduct());
        // A step that only a particular die makes shows that die.
        if (!recipe.die().isEmpty())
            builder.addSlot(CardSlot.Role.CATALYST, 62, WorkCard.byproductY()).setStandardSlotBackground()
                    .addItemStack(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .get(io.github.soundgoodizerfan.feedback.Feedback.id(recipe.die()))));
        return builder.slots();
    }

    private List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        boolean floor = recipe.minTemperature().value() > 0, ceiling = recipe.maxTemperature().value() < Float.MAX_VALUE;
        String min = Readout.number(recipe.minTemperature().value()), max = Readout.number(recipe.maxTemperature().value());
        String window = floor && ceiling ? min + "-" + max : floor ? ">= " + min : ceiling ? "<= " + max : null;
        return WorkCard.chips(recipe.work(), recipe.hardness(), "feedback.jei.hardness", window);
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        WorkCard.draw(graphics, recipe.result(), chips());
        if (recipe.minTemperature().value() > 0 || recipe.maxTemperature().value() < Float.MAX_VALUE)
            ReachCard.draw(graphics, WorkCard.WIDTH, WorkCard.TALL, io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE, 0xFF7A7A7A, 0xFF262626);
    }
}
