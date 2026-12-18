// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * What the spectrometer reads on the tooltip of any sample: an alloy's constituents and their shares, an ore's metals and how much of each it
 * bears, each told as finely as the instrument resolves ({@link Readout#figure}); and, with Thaumaturge present, the aspects of the sample the reader has
 * discovered (the compat class names only what the reader's knowledge unmasks). Without the instrument a tooltip shows none of it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SpectrumTooltip {

    private SpectrumTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!Readout.instrumented(Quantity.COMPOSITION) || Minecraft.getInstance().level == null)
            return;
        var materials = ClientMaterials.on(Minecraft.getInstance().level);
        dissolved(event);
        Material.find(materials, event.getItemStack()).ifPresent(found -> {
            Material m = found.material();
            List<Component> lines = new ArrayList<>();
            if (!m.get(MaterialFacets.COMPOSITION).isEmpty())
                lines.add(Readout.reading(Quantity.COMPOSITION, "feedback.readout.makeup", shares(m.get(MaterialFacets.COMPOSITION), materials)));
            else if (!m.get(MaterialFacets.BEARS).isEmpty())
                lines.add(Readout.reading(Quantity.COMPOSITION, "feedback.readout.bears", shares(m.get(MaterialFacets.BEARS), materials)));
            lines.forEach(l -> event.getToolTip().add(l.copy().withStyle(ChatFormatting.GRAY)));
        });
        if (ModList.get().isLoaded("thaumaturge")) {
            try {
                @SuppressWarnings("unchecked")
                List<Component> aspects = (List<Component>) Class.forName("io.github.soundgoodizerfan.feedback.compat.thaumaturge.api.ThaumaturgeSpectrum")
                        .getMethod("known", net.minecraft.world.item.ItemStack.class).invoke(null, event.getItemStack());
                if (!aspects.isEmpty())
                    event.getToolTip().add(Readout.reading(Quantity.COMPOSITION, "feedback.readout.aspects",
                            aspects.stream().reduce((a, b) -> a.copy().append(", ").append(b)).orElse(Component.empty())).copy().withStyle(ChatFormatting.GRAY));
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Thaumaturge's API changed shape: the spectrometer reads makeup only.
            }
        }
    }

    /** A container of a solution: which ions are in it and their shares of everything dissolved, to the spectrometer's resolution. */
    private static void dissolved(ItemTooltipEvent event) {
        net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(event.getItemStack()).ifPresent(fluid -> {
            var ledger = fluid.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SOLUTION.get());
            if (ledger == null || ledger.isEmpty())
                return;
            float total = 0f;
            for (int v : ledger.ions().values())
                total += v;
            Component out = Component.empty();
            boolean first = true;
            for (var e : ledger.ions().entrySet()) {
                if (!first)
                    out = out.copy().append(", ");
                first = false;
                out = out.copy().append(Component.translatable("ion." + e.getKey().getNamespace() + "." + e.getKey().getPath()))
                        .append(" " + Readout.figure(Quantity.COMPOSITION, 100f * e.getValue() / total) + "%");
            }
            event.getToolTip().add(Readout.reading(Quantity.COMPOSITION, "feedback.readout.dissolved", out).copy().withStyle(ChatFormatting.GRAY));
        });
    }

    /** {@code Copper 90%, Tin 10%}: shares of the whole, in the material's own names, to the instrument's resolution. */
    private static Component shares(Map<ResourceLocation, Float> parts, Map<ResourceLocation, Material> materials) {
        float total = 0f;
        for (float v : parts.values())
            total += v;
        Component out = Component.empty();
        boolean first = true;
        for (var e : parts.entrySet()) {
            if (!first)
                out = out.copy().append(", ");
            first = false;
            String shown = Readout.figure(Quantity.COMPOSITION, total <= 0f ? 0f : 100f * e.getValue() / total);
            out = out.copy().append(Material.name(e.getKey())).append(" " + shown + "%");
        }
        return out;
    }
}
