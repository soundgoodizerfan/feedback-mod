// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinMenu;
import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.HeatGlow;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.client.item.FormTint;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import io.github.soundgoodizerfan.feedback.client.tooltip.CastState;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.process.MeltUnits;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Casting Basin: the open pool on the left, where the melt arrives, one tick to the ingot; the molds in a column to its right, the
 * first at the top filling first, each with its molten/setting/set word and cool-down bar beside it. Fireclay ({@link GuiSkin#FIRECLAY}).
 */
public class CastingBasinScreen extends SkinnedScreen<CastingBasinMenu> {

    private static final int GAUGE_X = 12, GAUGE_Y = CastingBasinMenu.SLOT_Y, GAUGE_W = 22,
            GAUGE_H = CastingBasinBlockEntity.SLOTS * CastingBasinMenu.SLOT_STEP - 2;

    private final Gauge pool = Gauge.of(() -> menu.poolMb() / (float) MachineTuning.BASIN_POOL_MB).liquid(menu::poolFluid).ticks(9).vertical();

    /** Sparks and steam over the molds (panel-relative), and when each mold last gained ingots, for the ring that runs across a bar as it sets. */
    private final Specks specks = new Specks(40);
    private final float[] setAt = new float[CastingBasinBlockEntity.SLOTS];
    private final int[] had = new int[CastingBasinBlockEntity.SLOTS];

    /** The heat of the stack in {@code slot}: its stamped temperature, or 0 for none. */
    private float heatOf(int slot) {
        ItemStack stack = menu.getSlot(slot).getItem();
        var level = Minecraft.getInstance().level;
        return stack.isEmpty() || level == null || !stack.has(FDataComponents.TEMPERATURE.get()) ? 0f : ItemHeat.get(stack, level).value();
    }

    /** Each mold's and the pool's peak temperature since it was poured, for the cool-down bars. */
    private final CastState cooling = new CastState();
    private static final long POOL_KEY = 100;

    /** A mold's or the pool's cool-down: the share of the bar left, the phase and the temperature; null when there is nothing poured. */
    private record Cool(float left, CastState.Phase phase, float tu) {
    }

    private Cool coolOf(int slot) {
        ItemStack mold = menu.getSlot(slot).getItem();
        var fluid = MoldItem.contentOf(mold).copy();
        var level = Minecraft.getInstance().level;
        var point = fluid.isEmpty() || level == null ? java.util.Optional.<Float>empty() : CastState.setPoint(fluid.getFluid());
        if (point.isEmpty()) {
            cooling.clear(slot);
            return null;
        }
        float tu = heatOf(slot), left = cooling.left(slot, tu, point.get());
        return new Cool(left, CastState.phase(left, MoldItem.isSet(mold, level)), tu);
    }

    private Cool poolCool() {
        var point = menu.poolMb() <= 0 ? java.util.Optional.<Float>empty() : CastState.setPoint(menu.poolFluid());
        if (point.isEmpty()) {
            cooling.clear(POOL_KEY);
            return null;
        }
        float left = cooling.left(POOL_KEY, menu.poolTu(), point.get());
        return new Cool(left, CastState.phase(left, false), menu.poolTu());
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = super.getTooltipFromContainerItem(stack);
        Cool cool = hoveredSlot != null && hoveredSlot.index < CastingBasinBlockEntity.SLOTS ? coolOf(hoveredSlot.index) : null;
        if (cool != null) {
            lines = new ArrayList<>(lines);
            lines.add(1, CastState.reading(cool.phase(), cool.tu()));
        }
        return lines;
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);
        if (mouseX < leftPos + GAUGE_X || mouseX >= leftPos + GAUGE_X + GAUGE_W || mouseY < topPos + GAUGE_Y || mouseY >= topPos + GAUGE_Y + GAUGE_H)
            return;
        Cool cool = poolCool();
        List<Component> lines = new ArrayList<>();
        lines.add(cool == null ? Component.translatable("tooltip.feedback.crucible.empty")
                : Component.translatable("tooltip.feedback.crucible.holds", new net.neoforged.neoforge.fluids.FluidStack(menu.poolFluid(), 1).getHoverName(),
                        MeltUnits.of(menu.poolFluid(), menu.poolMb())));
        if (cool != null)
            lines.add(CastState.reading(cool.phase(), cool.tu()));
        g.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        specks.tick(0f);
        for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++) {
            int count = menu.getSlot(i).getItem().getCount();
            if (count > had[i]) { // a bar has just set: a ring runs across it and a small clink rings
                setAt[i] = GuiStyle.time();
                skin.cue(GuiSkin.Cue.SEAT);
            }
            had[i] = count;
            float tu = heatOf(i);
            int sx = CastingBasinMenu.SLOT_X, sy = CastingBasinMenu.SLOT_Y + i * CastingBasinMenu.SLOT_STEP;
            if (FormTint.glowing(menu.getSlot(i).getItem()))
                HeatGlow.embers(specks, sx, sy, tu);
            if (tu >= 100f)
                HeatGlow.steam(specks, sx, sy);
        }
    }

    public CastingBasinScreen(CastingBasinMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.FIRECLAY);
        imageWidth = 176;
        imageHeight = CastingBasinMenu.INVENTORY_Y + 82;
        inventoryLabelY = CastingBasinMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        skin.heat(menu.poolTu());
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++)
        {
            int sx = leftPos + CastingBasinMenu.SLOT_X, sy = topPos + CastingBasinMenu.SLOT_Y + i * CastingBasinMenu.SLOT_STEP;
            skin.slot(g, sx, sy);
            if (FormTint.glowing(menu.getSlot(i).getItem())) // a hot ingot glows in its well
                HeatGlow.slot(g, sx, sy, heatOf(i));
        }
        inventory(g, CastingBasinMenu.INVENTORY_X, CastingBasinMenu.INVENTORY_Y);
        pool.render(g, skin, leftPos + GAUGE_X, topPos + GAUGE_Y, GAUGE_W, GAUGE_H);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        specks.draw(g, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++) { // the set: one bright ring across the bar
            float age = (GuiStyle.time() - setAt[i]) / 9f;
            if (age >= 0f && age < 1f)
                GuiStyle.ring(g, CastingBasinMenu.SLOT_X + 8, CastingBasinMenu.SLOT_Y + i * CastingBasinMenu.SLOT_STEP + 8, 5 + Math.round(age * 9f), 1,
                        (int) ((1f - age) * 0xC0) << 24 | 0xFFF0C0);
        }
        for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++)
            word(g, coolOf(i), CastingBasinMenu.SLOT_X + 22, CastingBasinMenu.SLOT_Y + i * CastingBasinMenu.SLOT_STEP + 1, 48);
        word(g, poolCool(), GAUGE_X + GAUGE_W + 4, GAUGE_Y, 32);
        g.drawString(font, Component.translatable("gui.feedback.casting_basin.molds"), CastingBasinMenu.SLOT_X - 1, GAUGE_Y - 9, skin.dim(), false);
        g.drawString(font, Component.translatable("gui.feedback.casting_basin.pool"), GAUGE_X, GAUGE_Y - 9, skin.dim(), false);
    }

    /** The word for a cool-down at ({@code x}, {@code y}), with the draining bar {@code w} wide under it. */
    private void word(GuiGraphics g, Cool cool, int x, int y, int w) {
        if (cool == null)
            return;
        Component word = cool.phase().word();
        g.drawString(font, word, x, y, cool.phase() == CastState.Phase.SET ? skin.dim() : skin.ink(), false);
        skin.bar(g, x, y + 10, w, 3, cool.left(), CastState.SETTING_AT);
    }
}
