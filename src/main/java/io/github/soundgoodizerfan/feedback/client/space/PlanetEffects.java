// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.space;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * The sky of a destination world: {@link PlanetSky} replaces vanilla's, vanilla clouds drift over the acid world alone, and the
 * distant fog is the dome's own horizon colour. One instance per world, named by {@code effects} in its dimension type as
 * {@code feedback:acid_cloud}, {@code feedback:frozen_moon} or {@code feedback:crystal}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlanetEffects extends DimensionSpecialEffects {
    private static final float ACID_CLOUD_HEIGHT = 192f;
    /** The acid world's fog starts and ends at these shares of the render distance. */
    private static final float ACID_FOG_NEAR = 0.08f, ACID_FOG_FAR = 0.85f;

    private final PlanetSky.Look look;

    private PlanetEffects(PlanetSky.Look look) {
        super(look == PlanetSky.Look.ACID ? ACID_CLOUD_HEIGHT : Float.NaN, true, SkyType.NORMAL, false, false);
        this.look = look;
    }

    /** Thickens the acid world's air: terrain greys out well before the render distance. */
    @EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
    public static final class Haze {
        @SubscribeEvent
        public static void onFog(ViewportEvent.RenderFog event) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null || event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
                    || !(level.effects() instanceof PlanetEffects effects) || effects.look != PlanetSky.Look.ACID)
                return;
            float far = event.getFarPlaneDistance();
            event.setNearPlaneDistance(far * ACID_FOG_NEAR);
            event.setFarPlaneDistance(far * ACID_FOG_FAR);
            event.setCanceled(true);
        }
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
