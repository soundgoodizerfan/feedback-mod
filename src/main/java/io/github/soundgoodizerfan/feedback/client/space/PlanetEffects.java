// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.space;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;

/**
 * The sky of a destination world: {@link PlanetSky} replaces vanilla's, no vanilla cloud layer (the decks are part of the sky), and the
 * distant fog is the dome's own horizon colour. One instance per world, named by {@code effects} in its dimension type as
 * {@code feedback:acid_cloud}, {@code feedback:frozen_moon} or {@code feedback:crystal}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlanetEffects extends DimensionSpecialEffects {
    private final PlanetSky.Look look;

    private PlanetEffects(PlanetSky.Look look) {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
        this.look = look;
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Feedback.id("acid_cloud"), new PlanetEffects(PlanetSky.Look.ACID));
        event.register(Feedback.id("frozen_moon"), new PlanetEffects(PlanetSky.Look.MOON));
        event.register(Feedback.id("crystal"), new PlanetEffects(PlanetSky.Look.CRYSTAL));
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
            Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        PlanetSky.render(look, level, modelViewMatrix, ticks + partialTick, partialTick);
        return true;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
        return look.fog(brightness);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
