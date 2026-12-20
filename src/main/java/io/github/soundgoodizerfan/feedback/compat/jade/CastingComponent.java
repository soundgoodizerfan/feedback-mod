// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.tooltip.CastState;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlockEntity;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.process.MeltUnits;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * The casting basin and casting table in words: what the pool and each mold hold (as blocks, ingots and nuggets) and whether it is
 * molten, setting or set. Both block entities sync to the client, so this reads them there; the temperature figure is added only
 * with an instrument ({@link CastState#reading}).
 */
public class CastingComponent implements IBlockComponentProvider {

    public static final CastingComponent INSTANCE = new CastingComponent();

    /** Peaks seen while looking, keyed by block and slot; a short look starts a piece's bar at its current heat. */
    private static final CastState COOLING = new CastState();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        long key = accessor.getPosition().asLong() * 8;
        if (accessor.getBlockEntity() instanceof CastingBasinBlockEntity basin) {
            var pool = basin.pool();
            if (!pool.isEmpty())
                line(tooltip, pool.getFluid(), pool.getAmount(), COOLING, key + 7, basin.getTemperature().value(), false);
            else
                COOLING.clear(key + 7);
            for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++)
                mold(tooltip, accessor, basin.getItem(i), key + i);
        } else if (accessor.getBlockEntity() instanceof CastingTableBlockEntity table)
            mold(tooltip, accessor, table.slot(), key);
    }

    private static void mold(ITooltip tooltip, BlockAccessor accessor, ItemStack mold, long key) {
        var content = MoldItem.contentOf(mold).copy();
        if (content.isEmpty()) {
            COOLING.clear(key);
            return;
        }
        float tu = mold.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.TEMPERATURE.get())
                ? ItemHeat.get(mold, accessor.getLevel()).value() : 0f;
        line(tooltip, content.getFluid(), content.getAmount(), COOLING, key, tu, MoldItem.isSet(mold, accessor.getLevel()));
    }

    private static void line(ITooltip tooltip, Fluid fluid, int mb, CastState cooling, long key, float tu, boolean set) {
        var point = CastState.setPoint(fluid);
        var phase = point.map(p -> CastState.phase(cooling.left(key, tu, p), set)).orElse(set ? CastState.Phase.SET : CastState.Phase.MOLTEN);
        tooltip.add(Component.translatable("jade.feedback.casting.holds", new net.neoforged.neoforge.fluids.FluidStack(fluid, 1).getHoverName(),
                MeltUnits.of(fluid, mb), CastState.reading(phase, tu)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("casting");
    }
}
