// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * A photocell behind a pinhole: the light at the face of the block it is put to (once that block has had the click), block light and sky light apart, to the nearest
 * {@link ItemTuning#LIGHT_METER_RESOLUTION} levels.
 */
public class LightMeterItem extends Item implements Mountable {

    private final float resolution, floor;
    private final String key;

    public LightMeterItem(Properties properties) {
        this(properties, ItemTuning.LIGHT_METER_RESOLUTION, 0f, "light_meter");
    }

    /** A light instrument of another make: its step, the faintest it answers to, and its name. */
    public LightMeterItem(Properties properties, float resolution, float floor, String key) {
        super(properties);
        this.resolution = resolution;
        this.floor = floor;
        this.key = key;
    }

    @Override
    public float floor(Quantity quantity) {
        return floor;
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.LIGHT;
    }

    @Override
    public float resolution(Quantity quantity) {
        return resolution;
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument." + key);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null)
            return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        BlockPos at = pos.relative(context.getClickedFace());
        float block = level.getBrightness(LightLayer.BLOCK, at);
        float sky = Math.max(0, level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken());
        Instrument self = Instruments.fitted(stack, this, level);
        float res = self.resolution(Quantity.LIGHT);
        float shownBlock = Math.max(0f, self.shown(Quantity.LIGHT, block)), shownSky = Math.max(0f, self.shown(Quantity.LIGHT, sky));
        io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, pos, self, Component.translatable("feedback.readout.light",
                Instruments.format(shownBlock, res), Instruments.format(shownSky, res)), Quantity.LIGHT, Math.max(shownBlock, shownSky));
        return InteractionResult.SUCCESS;
    }

    // --- mounted --------------------------------------------------------------------------------

    /** The brighter of block light and daylight in the cell in front. It reads a lamp it switches, which is the trap. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        var level = mount.level();
        BlockPos at = mount.ahead();
        return Math.max(level.getBrightness(LightLayer.BLOCK, at), Math.max(0, level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken()));
    }
}
