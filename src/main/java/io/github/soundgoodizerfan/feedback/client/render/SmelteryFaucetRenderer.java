// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlock;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlockEntity;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

/**
 * The faucet's pour: a thin stream (3 px) from the spout down to the receiver's surface, the fluid's flowing sprite at one texel a
 * sixteenth (three texels across, never squashed or stretched) running downward, tinted by heat and full bright; a splash of the still
 * sprite spreads where it lands, with a few client-side lava sparks. Drawn only while the entity's synced {@code pouring} fluid is set.
 */
public class SmelteryFaucetRenderer implements BlockEntityRenderer<SmelteryFaucetBlockEntity> {

    private static final float PX = 1f / 16f, HALF = 1.5f * PX, SPLASH = 5f;
    /** The spout: the floor's top (y 6) at the lip (z 10), so 1.5 px off the block centre toward the facing, 2 px past the back wall. */
    private static final float SPOUT_Y = 6 * PX, SPOUT_OUT = 1.5f * PX;
    private static final Map<SmelteryFaucetBlockEntity, Long> LAST_SPARK = new WeakHashMap<>();

    public SmelteryFaucetRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(SmelteryFaucetBlockEntity faucet) {
        return new AABB(faucet.getBlockPos()).expandTowards(0, -1, 0).inflate(0.25);
    }

    @Override
    public void render(SmelteryFaucetBlockEntity faucet, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var fluid = faucet.pouring();
        var level = faucet.getLevel();
        if (fluid == Fluids.EMPTY || level == null)
            return;
        Direction out = faucet.getBlockState().getValue(SmelteryFaucetBlock.FACING);
        float cx = 0.5f + out.getStepX() * SPOUT_OUT, cz = 0.5f + out.getStepZ() * SPOUT_OUT;

        // Where it lands: a Feedback receiver's fill height, else the top of the block below, else the bottom of that block.
        var below = faucet.getBlockPos().below();
        var receiver = level.getBlockEntity(below);
        float surface = receiver == null ? Float.NaN : CastingRenderer.surfaceY(receiver);
        if (Float.isNaN(surface)) {
            var shape = level.getBlockState(below).getCollisionShape(level, below, CollisionContext.empty());
            surface = shape.isEmpty() ? 0f : (float) shape.max(Direction.Axis.Y);
        }
        float bottom = -1f + surface;
        if (bottom >= SPOUT_Y)
            return;

        var stack = new FluidStack(fluid, 1000);
        var ext = IClientFluidTypeExtensions.of(fluid);
        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        var sprite = atlas.apply(ext.getFlowingTexture(stack));
        var still = atlas.apply(ext.getStillTexture(stack));
        // A pour is above its freezing point: the glow colour of that point is the coolest it can look.
        float tu = CastingTable.get().melt(stack).map(melt -> melt.freezing().value()).orElse(0f);
        int rgb = GlowColours.heated(ext.getTintColor(stack) & 0xFFFFFF, tu);
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;

        VertexConsumer c = buffers.getBuffer(RenderType.translucent());
        Matrix4f m = pose.last().pose();
        int lit = LightTexture.FULL_BRIGHT;
        // Three texels across (the column is 3 px), and the sprite runs down the column a texel per sixteenth, scrolling as it falls.
        // A quad cannot wrap inside the atlas, so the column is cut where the scrolled sprite wraps.
        float u0 = sprite.getU(6f / 16f), u1 = sprite.getU(9f / 16f);
        float scroll = ((level.getGameTime() % 16) + partialTick) / 16f; // one sprite length a 16 ticks, downward
        float top = SPOUT_Y;
        while (top > bottom + 1e-4f) {
            float at = ((-top - scroll) % 1f + 1f) % 1f; // v grows down the column; minus the scroll so the pattern falls
            float run = Math.min(top - bottom, 1f - at);
            float v0 = sprite.getV(at), v1 = sprite.getV(at + run);
            float lo = top - run;
            // Four faces round the column; each faces outward.
            face(c, m, cx - HALF, cz - HALF, cx + HALF, cz - HALF, lo, top, r, g, b, u0, u1, v0, v1, lit, 0f, -1f);
            face(c, m, cx + HALF, cz + HALF, cx - HALF, cz + HALF, lo, top, r, g, b, u0, u1, v0, v1, lit, 0f, 1f);
            face(c, m, cx - HALF, cz + HALF, cx - HALF, cz - HALF, lo, top, r, g, b, u0, u1, v0, v1, lit, -1f, 0f);
            face(c, m, cx + HALF, cz - HALF, cx + HALF, cz + HALF, lo, top, r, g, b, u0, u1, v0, v1, lit, 1f, 0f);
            top = lo;
        }
        // The splash: a 5 px disc of the still sprite (five texels) just above the surface where the stream lands.
        float s = SPLASH * PX / 2f, y = bottom + 0.005f;
        float su0 = still.getU(5.5f / 16f), su1 = still.getU(10.5f / 16f), sv0 = still.getV(5.5f / 16f), sv1 = still.getV(10.5f / 16f);
        c.addVertex(m, cx - s, y, cz - s).setColor(r, g, b, 242).setUv(su0, sv0).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, cx - s, y, cz + s).setColor(r, g, b, 242).setUv(su0, sv1).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, cx + s, y, cz + s).setColor(r, g, b, 242).setUv(su1, sv1).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, cx + s, y, cz - s).setColor(r, g, b, 242).setUv(su1, sv0).setLight(lit).setNormal(0f, 1f, 0f);

        // Splash sparks: one every fifth tick, on the client only. Lava sparks fall back; flames would drift up blocks above the pour.
        long now = level.getGameTime();
        Long last = LAST_SPARK.get(faucet);
        if (now % 5 == 0 && (last == null || last != now)) {
            LAST_SPARK.put(faucet, now);
            var at = faucet.getBlockPos();
            level.addParticle(ParticleTypes.LAVA, at.getX() + cx, at.getY() + bottom + 0.02, at.getZ() + cz, 0, 0, 0);
        }
    }

    private static void face(VertexConsumer c, Matrix4f m, float xa, float za, float xb, float zb, float y0, float y1, int r, int g, int b,
                             float u0, float u1, float v0, float v1, int light, float nx, float nz) {
        c.addVertex(m, xa, y0, za).setColor(r, g, b, 242).setUv(u0, v1).setLight(light).setNormal(nx, 0f, nz);
        c.addVertex(m, xa, y1, za).setColor(r, g, b, 242).setUv(u0, v0).setLight(light).setNormal(nx, 0f, nz);
        c.addVertex(m, xb, y1, zb).setColor(r, g, b, 242).setUv(u1, v0).setLight(light).setNormal(nx, 0f, nz);
        c.addVertex(m, xb, y0, zb).setColor(r, g, b, 242).setUv(u1, v1).setLight(light).setNormal(nx, 0f, nz);
    }
}
