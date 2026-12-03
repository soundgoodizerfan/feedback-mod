// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.thermoelectric;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Two wires of different metals joined at a tip: a temperature reading with no power. How finely it reads is the pair's Seebeck gap
 * and the top of its scale the weaker wire's service temperature, both baked onto the stack by the Blueprint Table. It sends its
 * scale's share on channel 0, in bands.
 */
public class ThermocoupleProbeItem extends MountedInstrumentItem implements Modular {

    private static final float GAP_PER_BAND = 5f;
    private static final int MIN_BANDS = 2, MAX_BANDS = 16;

    public ThermocoupleProbeItem(Properties properties) {
        super(properties);
    }

    private static float figure(ItemStack stack, String key) {
        CompoundTag figs = stack.get(FDataComponents.BLOCK_FIGURES.get());
        return figs == null ? 0f : figs.getFloat(key);
    }

    /** The steps its scale is cut into. */
    public static int bands(ItemStack stack) {
        return Math.max(MIN_BANDS, Math.min(MAX_BANDS, Math.round(figure(stack, "Gap") / GAP_PER_BAND)));
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return false;
    }

    @Override
    public float resolution(Quantity quantity) {
        return 1f;
    }

    @Override
    public boolean channelled() {
        return true;
    }

    @Override
    public boolean mountsOn(Mount mount) {
        ThermalBody body = mount.find(ThermalBody.class);
        return body == null || body.hasThermowell();
    }

    @Override
    protected boolean claims(Mount mount) {
        return mount.find(ThermalBody.class) != null;
    }

    @Override
    public float channel(Mount mount, int channel) {
        float service = figure(mount.stack(), "ServiceTu");
        if (service <= 0f || figure(mount.stack(), "Gap") <= 0f)
            return 0f;
        ThermalBody body = mount.find(ThermalBody.class);
        float temperature = body != null ? body.getTemperature().value() : HeatSource.at(mount.level(), mount.ahead()).value();
        int bands = bands(mount.stack());
        return Math.round(Math.max(0f, Math.min(1f, temperature / service)) * bands) / (float) bands;
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularStacks.name(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModularTooltip.add(stack, tooltip);
        CompoundTag figs = stack.get(FDataComponents.BLOCK_FIGURES.get());
        if (figs != null)
            for (String key : figs.getAllKeys())
                if (!key.startsWith("_"))
                    tooltip.add(Component.translatable("figure.feedback.block." + key, String.format(java.util.Locale.ROOT, "%.3g", figs.getFloat(key))));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        ModularStacks.tick(stack, level);
    }
}
