// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import java.util.Locale;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.client.ClientTuning;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Says how far a food has been cooked and whether anything live is left in it. The state is synced, so the client reads it itself. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class FoodTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        FoodState state = event.getItemStack().get(FDataComponents.FOOD_STATE.get());
        if (Minecraft.getInstance().level == null)
            return;
        var level = Minecraft.getInstance().level;
        // Which part of a dish it can be, read off the dish types' own roles: by its traits, never by what it is called.
        var located = io.github.soundgoodizerfan.feedback.process.Material.find(
                io.github.soundgoodizerfan.feedback.process.ClientMaterials.get(), io.github.soundgoodizerfan.feedback.process.FoodCut.food(event.getItemStack()));
        if (located.isPresent()) {
            java.util.Map<String, java.util.List<Component>> roles = new java.util.LinkedHashMap<>();
            var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
            data.dishes().forEach((id, type) -> type.sockets().forEach((name, socket) -> {
                if (!name.equals(type.primary()) && io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly.fillFor(socket, data,
                        event.getItemStack(), located.get(), true, false, new int[1]) != null)
                    roles.computeIfAbsent(name, k -> new java.util.ArrayList<>()).add(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).getDescription());
            }));
            // One role asks for different foods in different dishes (a plant is a main in a pie only), so a role not every dish gives it names its dishes.
            if (!roles.isEmpty())
                event.getToolTip().add(Component.translatable("tooltip.feedback.food.dish_part", net.minecraft.network.chat.ComponentUtils.formatList(
                        roles.entrySet().stream().map(e -> {
                            var role = Component.translatable("modular.feedback.role." + e.getKey());
                            boolean everywhere = data.dishes().values().stream().filter(t -> t.sockets().containsKey(e.getKey())).count() == e.getValue().size();
                            return everywhere ? role : role.append(" (").append(net.minecraft.network.chat.ComponentUtils.formatList(e.getValue(), Component.literal(", "))).append(")");
                        }).toList(), Component.literal(", ")))
                        .withStyle(ChatFormatting.DARK_GREEN));
        }
        Cooking.findPerishable(level, event.getItemStack()).ifPresent(entry -> {
            if (!entry.food().actives().isEmpty())
                event.getToolTip().add(Component.translatable("tooltip.feedback.food.carries", entry.food().actives().keySet().stream()
                        .sorted().map(c -> c.startsWith("perk:") ? Component.translatable("perk.feedback." + c.substring(5)) : Component.translatable("compound.feedback." + c)).reduce((a, b) -> a.copy().append(", ").append(b)).orElse(Component.empty()))
                        .withStyle(ChatFormatting.DARK_AQUA));
            // Shift says what each perk does, a line apiece.
            if (net.minecraft.client.gui.screens.Screen.hasControlDown())
                entry.food().actives().keySet().stream().filter(c -> c.startsWith("perk:")).sorted().forEach(c ->
                        event.getToolTip().add(Readout.gloss(Component.translatable("perk.feedback." + c.substring(5)).withStyle(ChatFormatting.DARK_AQUA),
                                "perk.feedback." + c.substring(5) + ".gloss")));
            var cut = event.getItemStack().get(FDataComponents.FOOD_CUT.get());
            if (cut != null)
                event.getToolTip().add(io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu.cutName(cut)
                        .withStyle(cut.ragged() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            var knead = event.getItemStack().get(FDataComponents.FOOD_KNEAD.get());
            if (knead != null)
                event.getToolTip().add(Component.translatable("prep.feedback.knead." + knead.grade())
                        .withStyle(knead.grade() == io.github.soundgoodizerfan.feedback.process.FoodKnead.GLOSSY ? ChatFormatting.GOLD
                                : knead.grade() == io.github.soundgoodizerfan.feedback.process.FoodKnead.GOOD ? ChatFormatting.GRAY : ChatFormatting.RED));
            String shape = event.getItemStack().get(FDataComponents.FOOD_SHAPE.get());
            if (shape != null)
                event.getToolTip().add(Component.translatable("prep.feedback.shape." + shape).withStyle(ChatFormatting.GRAY));
            if (state == null)
                return;
            FoodState now = Cooking.current(event.getItemStack(), entry, level, io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level).value());
            // Spoilage, live germs and burn are what a nibble tells; the tooltip keeps only what the eye sees.
            var doneness = Cooking.doneness(entry, now);
            if (doneness != Cooking.Doneness.CHARRED)
                event.getToolTip().add(Component.translatable(
                        "tooltip.feedback.food." + doneness.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
            if (Cooking.frozen(event.getItemStack(), level))
                event.getToolTip().add(Component.translatable("tooltip.feedback.food.frozen").withStyle(ChatFormatting.AQUA));
            if (now.smoke() > ClientTuning.SMOKE_SHOWN_AT)
                event.getToolTip().add(Component.translatable("tooltip.feedback.food.smoked").withStyle(ChatFormatting.GRAY));
            if (now.salt() > 0f)
                event.getToolTip().add(Component.translatable("tooltip.feedback.food.salted").withStyle(ChatFormatting.GRAY));
        });
        event.getToolTip().addAll(readings(event.getItemStack(), level));
    }

    /**
     * The figures a carried instrument reads off a food's present state: water, live load, toxin. Each is absent without an
     * instrument for it, so the adjectives and hazard lines above stay the only sense; the tooltip and the item-info HUD share this.
     */
    public static java.util.List<Component> readings(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level) {
        java.util.List<Component> out = new java.util.ArrayList<>();
        if (!stack.has(FDataComponents.FOOD_STATE.get()))
            return out;
        Cooking.findPerishable(level, stack).ifPresent(entry -> {
            FoodState now = Cooking.current(stack, entry, level, io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level).value());
            if (Readout.instrumented(Quantity.COOK))
                out.add(Readout.reading(Quantity.COOK, "feedback.readout.cook", Readout.figure(Quantity.COOK, now.cook())));
            if (Readout.instrumented(Quantity.CHAR))
                out.add(Readout.reading(Quantity.CHAR, "feedback.readout.char", Readout.figure(Quantity.CHAR, now.charred())));
            if (Readout.instrumented(Quantity.MOISTURE))
                out.add(Readout.reading(Quantity.MOISTURE, "feedback.readout.moisture", Readout.figure(Quantity.MOISTURE, now.moisture())));
            if (Readout.instrumented(Quantity.PATHOGEN))
                out.add(Readout.reading(Quantity.PATHOGEN, "feedback.readout.pathogen", Readout.figure(Quantity.PATHOGEN, io.github.soundgoodizerfan.feedback.process.Material.Food.qu(now.pathogen()).value())));
            if (Readout.instrumented(Quantity.TOXIN))
                out.add(Readout.reading(Quantity.TOXIN, "feedback.readout.toxin", Readout.figure(Quantity.TOXIN, io.github.soundgoodizerfan.feedback.process.Material.Food.qu(now.toxin()).value())));
        });
        return out;
    }
}
