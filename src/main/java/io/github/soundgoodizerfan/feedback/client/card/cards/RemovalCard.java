// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.WorkCard;
import io.github.soundgoodizerfan.feedback.process.Removal;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
/**
 * {@link DeformationCategory}'s own shape, for the removal family -- a separate category rather
 * than a second entry in that one, because turning/drilling/grinding subtract material and
 * deformation moves it, and {@code CLAUDE.md} treats that as a real physical difference, not a
 * cosmetic one. See {@link Removal}'s own class doc for the fuller account of why this category
 * did not exist until now.
 *
 * <h2>The icon is the waste, not a machine</h2>
 * Three machines answer for this category (Drill Press, Lathe, Grinding Wheel -- see
 * {@code FeedbackJeiPlugin#registerRecipeCatalysts}), and none of them is "the" removal machine.
 * Swarf ({@link the generated {@code feedback:steel_swarf}}; todo id:swarf-family-name) is what every one of them actually produces, so it names the family
 * without picking a favourite -- the same reasoning that keeps {@code Operation}'s values named
 * after the action rather than the block.
 *
 * <h2>Operation is a row now, not just a category name</h2>
 * {@link DeformationCategory}'s own doc used to argue the operation name belongs on the category
 * tab and not the card, since "the card is about copper." That was wrong the moment two machines
 * could answer the same category (as they now both can) -- a player looking at a list of removal
 * cards has no way to tell a Lathe recipe from a Grinding Wheel one without this row. Both
 * categories print it now.
 */
public record RemovalCard(Removal recipe) implements CardView {


    public static final int WIDTH_PX = WorkCard.WIDTH, HEIGHT_PX = WorkCard.HEIGHT;

    @Override
    public int width() {
        return WorkCard.WIDTH;
    }

    @Override
    public int height() {
        return WorkCard.HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.material_removal");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        WorkCard.slots(builder, recipe.input(), recipe.operation(), recipe.result());
        if (!recipe.swarf().isEmpty())
            builder.addOutputSlot(WorkCard.byproductX(), WorkCard.byproductY()).setOutputSlotBackground().addItemStack(recipe.swarf());
        return builder.slots();
    }

    private java.util.List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        return WorkCard.chips(recipe.work(), recipe.hardness(), "feedback.jei.tool_must_beat", null);
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        WorkCard.draw(graphics, recipe.result(), chips());
    }
}
