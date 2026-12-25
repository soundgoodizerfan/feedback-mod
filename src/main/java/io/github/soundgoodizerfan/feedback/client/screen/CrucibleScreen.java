// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleMenu;
import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.HeatGlow;
import io.github.soundgoodizerfan.feedback.client.bench.BenchFire;
import io.github.soundgoodizerfan.feedback.client.item.FormTint;
import io.github.soundgoodizerfan.feedback.client.render.GlowColours;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.process.MeltUnits;

import io.github.soundgoodizerfan.feedback.client.gui.Specks;

import io.github.soundgoodizerfan.feedback.machine.vessel.ProcessState;
import io.github.soundgoodizerfan.feedback.registry.FMenus;

import java.util.ArrayList;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The crucible: its two slots, a heat gauge banded like the vessel's (no finer than the glow a smith reads), and the melt in its tank
 * as a fill in the fluid's own colour. Hover the tank for what it holds, broken into blocks, ingots and nuggets
 * ({@link MeltUnits}).
 */
public class CrucibleScreen extends SkinnedScreen<CrucibleMenu> {

    public CrucibleScreen(CrucibleMenu menu, Inventory inventory, Component title) {
        // The smeltery is fireclay brick; the crucible and arc hearth keep the stone hearth.
        super(menu, inventory, title, menu.getType() == FMenus.SMELTERY.get() ? GuiSkin.FIRECLAY : GuiSkin.STONE);
        titleLabelX = 12;
        titleLabelY = 6;
        imageWidth = 176;
        imageHeight = CrucibleMenu.invY(menu.size()) + 58 + 18 + 8;
        inventoryLabelY = CrucibleMenu.invY(menu.size()) - 12;
    }

    /** Sparks off glowing stock and bubbles in a hot melt, panel-relative. */
    private final Specks specks = new Specks(40);
    /** What the vessel is doing, said in the status column: the busiest charge's state, worked out once a tick. */
    private ProcessState status = ProcessState.IDLE;

    @Override
    protected void containerTick() {
        super.containerTick();
        specks.tick(0f);
        status = ProcessState.IDLE;
        for (int slot = 0; slot < menu.size() && status != ProcessState.MELTING; slot++)
            if (menu.exists(slot) && menu.slotState(slot) != ProcessState.IDLE)
                status = menu.slotState(slot);
        int tu = menu.temperatureTu();
        for (int slot = 0; slot < menu.size(); slot++)
            if (FormTint.glowing(menu.getSlot(slot).getItem()))
                HeatGlow.embers(specks, CrucibleMenu.slotX(slot, menu.size()), CrucibleMenu.slotY(slot, menu.size()),
                        menu.getSlot(slot).getItem());
        if (menu.tankMb() > 0 && tu >= 480) {
            int h = Math.round(CrucibleMenu.gaugeH(menu.size()) * (float) (menu.tankMb() / (double) menu.tankCapacity()));
            HeatGlow.bubble(specks, CrucibleMenu.TANK_X, CrucibleMenu.gaugeY(menu.size()) + CrucibleMenu.gaugeH(menu.size()) - h, CrucibleMenu.TANK_W, h,
                    IClientFluidTypeExtensions.of(menu.tankFluid()).getTintColor() & 0xFFFFFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        int labelY = CrucibleMenu.gaugeY(menu.size()) - CrucibleMenu.LABEL_H + 1;
        Component heat = Component.translatable("gui.feedback.crucible.heat"), melt = Component.translatable("gui.feedback.crucible.melt");
        // Heat ends at its narrow gauge's right edge, so it clears Melt centred over the tank.
        graphics.drawString(font, heat, CrucibleMenu.HEAT_X + CrucibleMenu.GAUGE_W - font.width(heat), labelY, skin.dim(), false);
        graphics.drawString(font, melt, CrucibleMenu.TANK_X + CrucibleMenu.TANK_W / 2 - font.width(melt) / 2, labelY, skin.dim(), false);
        // The status, in the label row over the slots: what the charge is doing, or why it is not; nothing when the vessel is empty.
        Component said = status == ProcessState.IDLE ? (menu.tankMb() > 0 ? Component.translatable("gui.feedback.crucible.holding") : null) : status.label();
        if (said != null) {
            int colour = status == ProcessState.MELTING ? skin.accent()
                    : status == ProcessState.IDLE ? skin.ink() : skin.warn();
            var line = font.split(said, CrucibleMenu.HEAT_X - CrucibleMenu.SLOTS_X - 8).getFirst();
            graphics.drawString(font, line, CrucibleMenu.SLOTS_X, labelY, colour, false);
        }
        specks.draw(graphics, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int top = topPos + CrucibleMenu.GAUGE_Y;
        if (settled() && menu.scrolls() && mouseX >= leftPos && mouseX < leftPos + CrucibleMenu.HEAT_X && mouseY >= top
                && mouseY < top + CrucibleMenu.VISIBLE_ROWS * CrucibleMenu.SLOT_PX) {
            int row = Mth.clamp(menu.row() - (int) Math.signum(scrollY), 0, menu.rows() - CrucibleMenu.VISIBLE_ROWS);
            if (row != menu.row())
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = super.getTooltipFromContainerItem(stack);
        if (hoveredSlot != null && hoveredSlot.index < menu.size() && menu.slotState(hoveredSlot.index) != ProcessState.IDLE) {
            lines = new ArrayList<>(lines);
            lines.add(1, menu.slotState(hoveredSlot.index).label().copy().withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }

    private int band() {
        int tu = menu.temperatureTu();
        return tu >= (int) ThermalTuning.MAX_VISIBLE_TU.value() ? ThermalVesselScreen.BAND_COLORS.length - 1 : ThermalVesselScreen.firstBandAbove(tu);
    }

    /** A thin layer still shows and can be hovered: no layer is drawn under this many pixels. */
    private static final int MIN_LAYER_PX = 4;

    /**
     * The pixel height of each settled layer, bottom first, 0 past the last. Each is its share of the tank, but never under
     * {@link #MIN_LAYER_PX}; the rest shrink to pay for it.
     */
    private int[] layerPx() {
        int total = CrucibleMenu.gaugeH(menu.size()) - 2, n = 0, pinned = 0;
        float free = 0;
        float[] nominal = new float[CrucibleMenu.MAX_LAYERS];
        for (int layer = 0; layer < CrucibleMenu.MAX_LAYERS && menu.layerMb(layer) > 0; layer++, n++) {
            nominal[layer] = total * menu.layerMb(layer) / (float) menu.tankCapacity();
            if (nominal[layer] < MIN_LAYER_PX)
                pinned++;
            else
                free += nominal[layer];
        }
        float scale = free <= 0 ? 1f : Math.min(1f, (total - pinned * MIN_LAYER_PX) / free);
        int[] px = new int[CrucibleMenu.MAX_LAYERS];
        for (int layer = 0; layer < n; layer++)
            px[layer] = nominal[layer] < MIN_LAYER_PX ? MIN_LAYER_PX : Math.max(MIN_LAYER_PX, Math.round(nominal[layer] * scale));
        return px;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        menu.showHeat(minecraft.level);
        skin.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        float tu = menu.temperatureTu();
        skin.heat(tu);
        // The chamber's own light, drawn first so it bleeds past the gauges' edge.
        BenchFire.halo(graphics, leftPos + CrucibleMenu.HEAT_X - 2, topPos + CrucibleMenu.gaugeY(menu.size()) - 2,
                CrucibleMenu.TANK_X + CrucibleMenu.TANK_W - CrucibleMenu.HEAT_X + 4, CrucibleMenu.gaugeH(menu.size()) + 4, tu * HeatGlow.pulse());
        if (menu.scrolls())
            scrollbar(graphics, leftPos + CrucibleMenu.SCROLL_X, topPos + CrucibleMenu.GAUGE_Y, CrucibleMenu.VISIBLE_ROWS * CrucibleMenu.SLOT_PX - 2,
                    menu.rows(), CrucibleMenu.VISIBLE_ROWS, menu.row());
        for (int slot = 0; slot < menu.size(); slot++) {
            if (!menu.exists(slot))
                continue;
            int sx = leftPos + CrucibleMenu.slotX(slot, menu.size()), sy = topPos + CrucibleMenu.slotY(slot, menu.size());
            skin.slot(graphics, sx, sy);
            if (FormTint.glowing(menu.getSlot(slot).getItem()))
                HeatGlow.slot(graphics, sx, sy, menu.getSlot(slot).getItem());
        }

        int band = band();
        Gauge.of(() -> (band + 1f) / ThermalVesselScreen.BAND_COLORS.length).lead(() -> ThermalVesselScreen.BAND_COLORS[band])
                .ticks(ThermalVesselScreen.BAND_COLORS.length).vertical()
                .render(graphics, skin, leftPos + CrucibleMenu.HEAT_X, topPos + CrucibleMenu.gaugeY(menu.size()), CrucibleMenu.GAUGE_W, CrucibleMenu.gaugeH(menu.size()));

        var fluid = menu.tankFluid();
        // The melt shines toward the glow colour as hot as the chamber is, flickering with the fire.
        int colour = GlowColours.heated(IClientFluidTypeExtensions.of(fluid).getTintColor() & 0xFFFFFF, tu * HeatGlow.pulse()) | 0xFF000000;
        Gauge.of(() -> menu.tankMb() / (double) menu.tankCapacity()).liquid(menu::tankFluid).lead(() -> colour).vertical()
                .render(graphics, skin, leftPos + CrucibleMenu.TANK_X, topPos + CrucibleMenu.gaugeY(menu.size()), CrucibleMenu.TANK_W, CrucibleMenu.gaugeH(menu.size()));
        // A melt in layers: each drawn in its own colour, bottom first, over the gauge.
        int floor = topPos + CrucibleMenu.gaugeY(menu.size()) + CrucibleMenu.gaugeH(menu.size()) - 1, under = 0;
        int[] px = layerPx();
        for (int layer = 0; layer < CrucibleMenu.MAX_LAYERS && px[layer] > 0; layer++) {
            int from = under;
            under += px[layer];
            var metal = menu.layerFluid(layer);
            int tint = metal == net.minecraft.world.level.material.Fluids.EMPTY ? 0x606060
                    : IClientFluidTypeExtensions.of(metal).getTintColor() & 0xFFFFFF;
            graphics.fill(leftPos + CrucibleMenu.TANK_X + 1, floor - under, leftPos + CrucibleMenu.TANK_X + CrucibleMenu.TANK_W - 1, floor - from,
                    GlowColours.heated(tint, tu * HeatGlow.pulse()) | 0xFF000000);
        }
        inventory(graphics, 8, CrucibleMenu.invY(menu.size()));
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.index < menu.size() && menu.exists(hoveredSlot.index) && !menu.getCarried().isEmpty()) {
            var hint = meltHint(menu.getCarried());
            if (!hint.isEmpty())
                graphics.renderComponentTooltip(font, hint, mouseX, mouseY);
            return;
        }
        if (hoveredSlot != null && hoveredSlot.hasItem())
            return;
        int top = topPos + CrucibleMenu.gaugeY(menu.size()), bottom = top + CrucibleMenu.gaugeH(menu.size());
        if (mouseY < top || mouseY >= bottom)
            return;
        if (mouseX >= leftPos + CrucibleMenu.HEAT_X && mouseX < leftPos + CrucibleMenu.HEAT_X + CrucibleMenu.GAUGE_W)
            graphics.renderTooltip(font, List.of(Readout.temperatureReading(new Tu(menu.temperatureTu()))), Optional.empty(), mouseX, mouseY);
        else if (mouseX >= leftPos + CrucibleMenu.TANK_X && mouseX < leftPos + CrucibleMenu.TANK_X + CrucibleMenu.TANK_W) {
            Component line = menu.tankMb() <= 0 ? Component.translatable("tooltip.feedback.crucible.empty")
                    : Component.translatable("tooltip.feedback.crucible.holds", new FluidStack(menu.tankFluid(), 1).getHoverName(),
                            MeltUnits.of(menu.tankFluid(), menu.tankMb()));
            List<Component> lines = new java.util.ArrayList<>();
            if (menu.layerMb(0) <= 0)
                lines.add(line);
            else {
                lines.add(Component.translatable("tooltip.feedback.crucible.layers"));
                for (int layer = CrucibleMenu.MAX_LAYERS - 1; layer >= 0; layer--)
                    if (menu.layerMb(layer) > 0)
                        lines.add(Component.translatable("tooltip.feedback.crucible.layer",
                                menu.layerFluid(layer) == net.minecraft.world.level.material.Fluids.EMPTY
                                        ? Component.translatable("tooltip.feedback.crucible.dross")
                                        : new FluidStack(menu.layerFluid(layer), 1).getHoverName(),
                                MeltUnits.of(menu.layerFluid(layer), menu.layerMb(layer))));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    /** Whether a carried item melts at the vessel's temperature, in words, with both figures when an instrument is carried; nothing for an item with no melting point. */
    private List<Component> meltHint(ItemStack carried) {
        var point = MaterialIngredient.locate(carried).flatMap(l -> l.material().thermal().meltingPoint());
        if (point.isEmpty())
            return List.of();
        boolean melts = menu.temperatureTu() >= point.get().value();
        List<Component> lines = new ArrayList<>();
        lines.add(Readout.gloss(Component.translatable(melts ? "tooltip.feedback.crucible.will_melt" : "tooltip.feedback.crucible.too_cold")
                .withStyle(melts ? ChatFormatting.GOLD : ChatFormatting.GRAY), melts ? "feedback.gloss.melt.will" : "feedback.gloss.melt.too_cold"));
        if (Readout.instrumented(Quantity.TEMPERATURE, menu.temperatureTu()) && Readout.instrumented(Quantity.TEMPERATURE, point.get().value()))
            lines.add(Component.translatable("tooltip.feedback.crucible.melt_figures", Readout.temperatureReading(point.get()),
                    Readout.temperatureReading(new Tu(menu.temperatureTu()))).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
