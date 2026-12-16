// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import net.minecraft.world.phys.Vec3;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A lens that gathers a hot thing's glow onto a sensor, so a vessel can be read from across the
 * room instead of with a probe through the door. It reads the temperature of whatever
 * {@link ThermalBody} it is aimed at, sealed or not, finer than the thermometer; the price is
 * that it needs a lens and a clear line of sight.
 */
public class PyrometerItem extends Item implements Mountable {

    public PyrometerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.TEMPERATURE;
    }

    @Override
    public float resolution(Quantity quantity) {
        return ItemTuning.PYROMETER_RESOLUTION_TU.value();
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.pyrometer");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
            return InteractionResultHolder.success(stack);
        var from = player.getEyePosition();
        var to = from.add(player.getLookAngle().scale(ItemTuning.PYROMETER_RANGE_BLOCKS));
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK && io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(hit.getBlockPos())) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body) {
            Instrument self = Instruments.fitted(stack, this, level);
            float shown = self.shown(Quantity.TEMPERATURE, body.getTemperature().value());
            io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, hit.getBlockPos(), self, Component.translatable("feedback.readout.tu", Math.round(shown)),
                    Quantity.TEMPERATURE, shown);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    // --- mounted --------------------------------------------------------------------------------

    /** Mounted, it aims out of the face and reads the first hot thing along that line. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        var face = mount.face();
        Vec3 from = Vec3.atCenterOf(mount.pos()).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.51));
        Vec3 to = from.add(Vec3.atLowerCornerOf(face.getNormal()).scale(ItemTuning.PYROMETER_RANGE_BLOCKS));
        BlockHitResult hit = mount.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK && io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(mount.level().getBlockEntity(hit.getBlockPos())) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body
                ? body.getTemperature().value() : Float.NaN;
    }
}
