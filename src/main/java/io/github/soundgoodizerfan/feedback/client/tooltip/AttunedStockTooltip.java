// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** A part's elemental capacities; and raw stock the enchanting table attuned (a rod, a grip) is not a {@link ModularPartItem}, so it names its attunements here. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class AttunedStockTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        MadeOf made = event.getItemStack().get(FDataComponents.MADE_OF.get());
        if (made == null)
            return;
        boolean shaped = event.getItemStack().getItem() instanceof ModularPartItem;
        if (!shaped)
            ModularPartItem.attuned(made, event.getToolTip());
        // Capacities are a part's: a shaped part, a cutter head, or stock the table has stamped.
        if (shaped || event.getItemStack().getItem() instanceof CutterHeadItem || !made.measures().attuned().isEmpty())
            capacities(made, event);
    }

    /** One line per element side the part holds much of or has loaded; with Shift, all of them. */
    private static void capacities(MadeOf made, ItemTooltipEvent event) {
        var materials = MaterialIngredient.materialsNow();
        Material material = materials.get(made.material());
        if (material == null)
            return;
        int[] load = AttunementField.single(made.measures().attuned(), material, materials).load();
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                int held = AttunementField.capacity(material, element, mirror, materials);
                if (Screen.hasControlDown() || held >= ModularTuning.ATTUNE_LISTED || load[AttunementField.side(element, mirror)] > 0)
                    event.getToolTip().add(Component.translatable("tooltip.feedback.part.capacity", element.label(mirror), held)
                            .withStyle(ChatFormatting.DARK_AQUA));
            }
    }
}
