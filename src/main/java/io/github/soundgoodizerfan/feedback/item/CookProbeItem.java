// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Cooking;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A spike pushed into a piece of food: it reads how far the food has cooked, how much of it has charred and how much water is left, to a step
 * of {@link ItemTuning#COOK_PROBE_RESOLUTION}. Carried, it adds the same lines to a food's tooltip ({@code FoodTooltip.readings}); used on a
 * skillet or a campfire it reads every piece on it at once. Read-only.
 */
public class CookProbeItem extends Item implements Instrument {

    public CookProbeItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.COOK || quantity == Quantity.CHAR || quantity == Quantity.MOISTURE;
    }

    @Override
    public float resolution(Quantity quantity) {
        return ItemTuning.COOK_PROBE_RESOLUTION;
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.cook_probe");
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null)
            return InteractionResult.PASS;
        List<ItemStack> pieces = new ArrayList<>();
        var be = level.getBlockEntity(context.getClickedPos());
        if (be instanceof SkilletBlockEntity pan) {
            for (int i = 0; i < SkilletBlockEntity.SLOTS; i++)
                pieces.add(pan.piece(i));
        } else if (be instanceof FeedbackCampfireBlockEntity fire)
            pieces.addAll(fire.getItems());
        else
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            Instrument self = Instruments.fitted(stack, this, level);
            List<Component> lines = new ArrayList<>();
            for (ItemStack piece : pieces) {
                if (piece.isEmpty())
                    continue;
                Cooking.findPerishable(level, piece).ifPresent(entry -> {
                    var now = Cooking.current(piece, entry, level, AmbientTable.at(level).value());
                    lines.add(Component.translatable("feedback.readout.cook_probe", piece.getHoverName(),
                            Instruments.format(self.shown(Quantity.COOK, now.cook()) * 100f, self.resolution(Quantity.COOK) * 100f),
                            Instruments.format(self.shown(Quantity.CHAR, now.charred()) * 100f, self.resolution(Quantity.CHAR) * 100f),
                            Instruments.format(self.shown(Quantity.MOISTURE, now.moisture()) * 100f, self.resolution(Quantity.MOISTURE) * 100f)));
                });
            }
            io.github.soundgoodizerfan.feedback.net.AimPayloads.read(player, context.getClickedPos(), self,
                    lines.isEmpty() ? Component.translatable("feedback.readout.cook_probe.none") : Component.empty().append(joined(lines)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component joined(List<Component> lines) {
        var out = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0)
                out.append(Component.literal("; "));
            out.append(lines.get(i));
        }
        return out;
    }
}
