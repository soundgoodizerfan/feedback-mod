// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A thermometer whose column is a chosen liquid in a chosen glass. It is the metal-foil thermometer in every way it is held and mounted, but
 * its step and its range are its own: see {@link LiquidThermometer}. Past either end of the column it gives no number, and a coarser
 * thermometer in the pack is read instead; it never breaks.
 */
public class LiquidThermometerItem extends ThermometerItem {

    public LiquidThermometerItem(Properties properties) {
        super(properties);
    }

    @Override
    public Instrument bind(ItemStack stack) {
        return new Bound(this, stack.getOrDefault(FDataComponents.LIQUID_THERMOMETER.get(), LiquidThermometer.DEFAULT));
    }

    /** The thermometer with its column fixed: the figures the stack was built with. */
    private record Bound(LiquidThermometerItem base, LiquidThermometer column) implements Instrument {
        @Override
        public boolean canRead(Quantity quantity) {
            return base.canRead(quantity);
        }

        @Override
        public float resolution(Quantity quantity) {
            return (float) column.resolution(MaterialIngredient.materialsNow()).orElse(ItemTuning.THERMOMETER_RESOLUTION_TU.value());
        }

        @Override
        public boolean covers(Quantity quantity, float truth) {
            return !Float.isNaN(truth) && column.covers(MaterialIngredient.materialsNow(), truth);
        }

        @Override
        public Component label() {
            return base.label();
        }
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.liquid_thermometer");
    }

    /** The liquid and glass, and the range and step that pair gives: the maker's own note on what was built. */
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        LiquidThermometer column = stack.getOrDefault(FDataComponents.LIQUID_THERMOMETER.get(), LiquidThermometer.DEFAULT);
        Map<ResourceLocation, Material> materials = MaterialIngredient.materialsNow();
        tooltip.add(Component.translatable("tooltip.feedback.liquid_thermometer", Material.name(column.liquid()), Material.name(column.glass()))
                .withStyle(ChatFormatting.GRAY));
        if (column.buildable(materials))
            tooltip.add(Component.translatable("tooltip.feedback.liquid_thermometer.range",
                    Instruments.sig((float) column.low(materials).getAsDouble(), 4), Instruments.sig((float) column.high(materials).getAsDouble(), 4),
                    Instruments.sig((float) column.resolution(materials).getAsDouble(), 3)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
