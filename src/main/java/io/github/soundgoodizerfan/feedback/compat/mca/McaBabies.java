// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.RowDone;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * MCA's {@code MixinAbstractFurnaceBlockEntity} fires the {@code baby_smelted} (and Sirben) advancement criteria when a furnace finishes the joke
 * smelting of a baby, and no longer sees Feedback's vessels. Here a vessel finishing the smelting row of a male baby does the same for each player
 * within a screen's reach. Taken: the two criteria objects ({@code CriterionMCA}) and their {@code trigger(player, count)}. Rejected: the mixin.
 */
final class McaBabies implements RowDone {

    private static final double NEAR = 24;
    private boolean logged;

    @Override
    public void done(Level level, BlockPos vessel, ItemStack first, ThermalProcess row) {
        if (!(level instanceof ServerLevel server) || !BuiltInRegistries.ITEM.getKey(first.getItem()).getNamespace().equals(McaCompat.MOD_ID))
            return;
        String path = BuiltInRegistries.ITEM.getKey(first.getItem()).getPath();
        // The smelting recipes (baby to cooked beef) fire it; the smoking ones (baby to charcoal) never did.
        if (!row.result().is(net.minecraft.world.item.Items.COOKED_BEEF))
            return;
        boolean sirben = path.equals("sirben_baby_boy");
        if (!sirben && !path.equals("baby_boy"))
            return;
        for (ServerPlayer p : server.players())
            if (p.blockPosition().distSqr(vessel) <= NEAR * NEAR) {
                trigger("BABY_SMELTED", p);
                if (sirben)
                    trigger("BABY_SIRBEN_SMELTED", p);
            }
    }

    private void trigger(String criterion, ServerPlayer p) {
        try {
            Field f = Class.forName("net.conczin.mca.registry.CriterionMCA").getField(criterion);
            Object c = f.get(null);
            Method m = c.getClass().getMethod("trigger", ServerPlayer.class, int.class);
            m.invoke(c, p, 1);
            if (!logged) {
                logged = true;
                Feedback.LOGGER.info("mca compat: {} fired for a baby finished in a vessel", criterion);
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("mca compat: {} could not be fired: {}", criterion, e.toString());
        }
    }
}
