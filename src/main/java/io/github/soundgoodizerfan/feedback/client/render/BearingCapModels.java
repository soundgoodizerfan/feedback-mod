// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The Rotary Bearing's two parts as models of their own: the housing, which stands, and the cap (the wide
 * plate on the front) that turns with the body it holds. {@link MicroCellRenderer} draws a hinge voxel from them.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BearingCapModels {

    public static final ModelResourceLocation HOUSING = ModelResourceLocation.standalone(Feedback.id("block/rotary_bearing_housing"));
    public static final ModelResourceLocation CAP = ModelResourceLocation.standalone(Feedback.id("block/rotary_bearing_cap"));

    private BearingCapModels() {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(HOUSING);
        event.register(CAP);
    }
}
