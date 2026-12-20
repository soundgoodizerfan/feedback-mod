// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;
import io.github.soundgoodizerfan.feedback.process.AlloyMix;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Matrix4f;

/**
 * A smeltery's pit, drawn from what the entity syncs and nothing it decides:
 * <ul>
 *   <li>the melt: one tile of the fluid's own sprite a block, brightest at the middle and darkening toward the walls where it crusts,
 *       each tile shimmering a little out of step with its neighbours, all warmed toward the glow band;</li>
 *   <li>the charge: a lump for every slot that holds something, sitting at the surface and glowing as hot as the piece is;</li>
 *   <li>the walls: a warm wash over the inside faces and the rim, strongest at the melt line, and the weakest wall block lit
 *       hotter the more it is worn.</li>
 * </ul>
 */
public class SmelteryRenderer implements BlockEntityRenderer<SmelteryControllerBlockEntity> {

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("block/white_concrete");
    private static final int LUMP = 0x8C8C8C;

    public SmelteryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(SmelteryControllerBlockEntity smeltery) {
        if (!smeltery.isFormed())
            return new AABB(smeltery.getBlockPos());
        var lo = smeltery.boxMin();
        var hi = smeltery.boxMax();
        return new AABB(lo.getX() - 1, lo.getY() - 1, lo.getZ() - 1, hi.getX() + 2, hi.getY() + 2, hi.getZ() + 2).minmax(new AABB(smeltery.getBlockPos()));
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(SmelteryControllerBlockEntity smeltery, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!smeltery.isFormed())
            return;
        var pos = smeltery.getBlockPos();
        var lo = smeltery.boxMin();
        var hi = smeltery.boxMax();
        float x0 = lo.getX() - pos.getX(), y0 = lo.getY() - pos.getY(), z0 = lo.getZ() - pos.getZ();
        int width = hi.getX() - lo.getX() + 1, depth = hi.getZ() - lo.getZ() + 1, height = hi.getY() - lo.getY() + 1;
        float time = (smeltery.getLevel() == null ? 0f : smeltery.getLevel().getGameTime()) + partialTick;
        var state = smeltery.getBlockState();
        float glow = state.hasProperty(Incandescence.GLOW) ? state.getValue(Incandescence.GLOW) : 0;
        float heat = glow < 1.5f ? 0f : GlowColours.along(glow);
        int tint = heat <= 0f ? 0 : packed(GlowColours.rgb(heat));
        int lit = heat > 0f ? LightTexture.FULL_BRIGHT : light;

        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite white = atlas.apply(WHITE);
        VertexConsumer quads = buffers.getBuffer(RenderType.translucent());
        Matrix4f m = pose.last().pose();
        float top = y0 + height * Mth.clamp(smeltery.fill(), 0.03f, 1f);

        // Layers and windows come from a cache refreshed once a second of game time: no ledger settle and no block scan per frame.
        Cache cache = cache(smeltery, lo, hi, width, depth, height);
        var layers = cache.layers;
        int cap = Math.max(1, smeltery.getTank().getCapacity());
        if (layers.isEmpty()) {
            var fluid = smeltery.getTank().getFluid();
            if (!fluid.isEmpty())
                layers = List.of(new AlloyMix.Layer(fluid, null));
            cap = 0;
        }
        if (!layers.isEmpty()) {
            int total = 0;
            for (var l : layers)
                total += cap == 0 ? 1 : l.amount();
            float scale = (top - y0) / total;
            float bottom = y0;
            for (int i = 0; i < layers.size(); i++) {
                var l = layers.get(i);
                float next = i == layers.size() - 1 ? top : bottom + (cap == 0 ? 1 : l.amount()) * scale;
                boolean dross = l.fluid().isEmpty();
                var sprite = dross ? white : atlas.apply(IClientFluidTypeExtensions.of(l.fluid().getFluid()).getStillTexture(l.fluid()));
                int rgb = dross ? 0x606060 : IClientFluidTypeExtensions.of(l.fluid().getFluid()).getTintColor(l.fluid()) & 0xFFFFFF;
                if (i == layers.size() - 1)
                    melt(quads, m, sprite, rgb, tint, heat, x0, z0, width, depth, top, time);
                windows(quads, m, sprite, heat <= 0f ? rgb : SkilletRenderer.lerp(rgb, tint, 0.5f), cache.windows, x0, y0, z0, width, depth, bottom, next);
                bottom = next;
            }
        }

        List<ItemStack> charge = smeltery.getContents();
        float lumpY = Math.max(y0, top - 0.1f);
        for (int i = 0; i < charge.size(); i++) {
            if (charge.get(i).isEmpty())
                continue;
            float hot = Mth.clamp((smeltery.slotTemperature(i).value() - 500f) / 1000f, 0f, 1f);
            int rgb = hot <= 0f ? LUMP : SkilletRenderer.lerp(LUMP, packed(GlowColours.rgb(GlowColours.along(hot * 15f))), 0.4f + 0.6f * hot);
            float cx = x0 + (i % width) + 0.5f, cz = z0 + (i / width) + 0.5f;
            if (i / width >= depth)
                break;
            SkilletRenderer.box(quads, m, white, cx - 0.17f, lumpY, cz - 0.17f, cx + 0.17f, lumpY + 0.2f, cz + 0.17f, rgb,
                    hot > 0.2f ? LightTexture.FULL_BRIGHT : lit);
        }

        if (heat > 0f)
            washes(quads, m, white, tint, heat, x0, y0, z0, width, depth, height, top, time, smeltery);
    }

    /** The melt's side faces behind every see-through wall cell (wall block that does not occlude), for the band {@code b0..b1}. */
    private static void windows(VertexConsumer c, Matrix4f m, TextureAtlasSprite sprite, int rgb, int[] windows, float x0, float y0, float z0,
                                int width, int depth, float b0, float b1) {
        float in = 0.01f;
        for (int w : windows) {
            int side = w >> 16, a = w >> 8 & 255, yi = w & 255;
            float lo = Math.max(b0, y0 + yi), hi = Math.min(b1, y0 + yi + 1);
            if (hi <= lo)
                continue;
            switch (side) {
                case 0 -> wall(c, m, sprite, true, x0 + in, z0 + a, z0 + a + 1, lo, hi, rgb, 0.95f);
                case 1 -> wall(c, m, sprite, true, x0 + width - in, z0 + a, z0 + a + 1, lo, hi, rgb, 0.95f);
                case 2 -> wall(c, m, sprite, false, z0 + in, x0 + a, x0 + a + 1, lo, hi, rgb, 0.95f);
                default -> wall(c, m, sprite, false, z0 + depth - in, x0 + a, x0 + a + 1, lo, hi, rgb, 0.95f);
            }
        }
    }

    private static final java.util.Map<SmelteryControllerBlockEntity, Cache> CACHE = new java.util.WeakHashMap<>();

    private record Cache(long time, List<AlloyMix.Layer> layers, int[] windows) {
    }

    private static Cache cache(SmelteryControllerBlockEntity s, BlockPos lo, BlockPos hi, int width, int depth, int height) {
        var level = s.getLevel();
        long now = level == null ? 0 : level.getGameTime();
        Cache c = CACHE.get(s);
        if (c != null && now - c.time < 20 && now >= c.time)
            return c;
        int[] out = new int[2 * (width + depth) * height];
        int n = 0;
        var at = new BlockPos.MutableBlockPos();
        if (level != null)
            for (int yi = 0; yi < height; yi++) {
                for (int a = 0; a < depth; a++) {
                    if (!level.getBlockState(at.set(lo.getX() - 1, lo.getY() + yi, lo.getZ() + a)).canOcclude())
                        out[n++] = a << 8 | yi;
                    if (!level.getBlockState(at.set(hi.getX() + 1, lo.getY() + yi, lo.getZ() + a)).canOcclude())
                        out[n++] = 1 << 16 | a << 8 | yi;
                }
                for (int a = 0; a < width; a++) {
                    if (!level.getBlockState(at.set(lo.getX() + a, lo.getY() + yi, lo.getZ() - 1)).canOcclude())
                        out[n++] = 2 << 16 | a << 8 | yi;
                    if (!level.getBlockState(at.set(lo.getX() + a, lo.getY() + yi, hi.getZ() + 1)).canOcclude())
                        out[n++] = 3 << 16 | a << 8 | yi;
                }
            }
        c = new Cache(now, s.meltLayers(), java.util.Arrays.copyOf(out, n));
        CACHE.put(s, c);
        return c;
    }

    /** The surface: a tile a block of the fluid's sprite, brighter in the middle, crusted dark by the walls, shimmering out of step. */
    private static void melt(VertexConsumer c, Matrix4f m, TextureAtlasSprite sprite, int rgb, int tint, float heat, float x0, float z0,
                             int width, int depth, float y, float time) {
        float cxm = width / 2f, czm = depth / 2f;
        for (int ix = 0; ix < width; ix++)
            for (int iz = 0; iz < depth; iz++) {
                float dx = (ix + 0.5f - cxm) / Math.max(1f, cxm), dz = (iz + 0.5f - czm) / Math.max(1f, czm);
                float edge = Mth.clamp((float) Math.sqrt(dx * dx + dz * dz), 0f, 1f);
                float shimmer = 0.07f * Mth.sin(time * 0.09f + ix * 1.7f + iz * 2.3f);
                // Hot melt is bright at the middle; a cool one crusts toward the walls.
                float k = Mth.clamp(1.12f - 0.4f * edge * (1.2f - 0.6f * heat) + shimmer, 0.45f, 1.25f);
                int colour = SkilletRenderer.shade(heat <= 0f ? rgb : SkilletRenderer.lerp(rgb, tint, 0.5f), Math.min(k, 1f));
                flat(c, m, sprite, x0 + ix, z0 + iz, x0 + ix + 1, z0 + iz + 1, y, colour, 0.95f, LightTexture.FULL_BRIGHT);
            }
    }

    /** One tile of {@code sprite}, UVs over the whole of it: unlike {@code SkilletRenderer.quad}, which maps by position over one block. */
    private static void flat(VertexConsumer c, Matrix4f m, TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y, int rgb,
                             float alpha, int light) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a = (int) (Mth.clamp(alpha, 0f, 1f) * 255f);
        c.addVertex(m, x0, y, z0).setColor(r, g, b, a).setUv(s.getU0(), s.getV0()).setLight(light).setNormal(0f, 1f, 0f);
        c.addVertex(m, x0, y, z1).setColor(r, g, b, a).setUv(s.getU0(), s.getV1()).setLight(light).setNormal(0f, 1f, 0f);
        c.addVertex(m, x1, y, z1).setColor(r, g, b, a).setUv(s.getU1(), s.getV1()).setLight(light).setNormal(0f, 1f, 0f);
        c.addVertex(m, x1, y, z0).setColor(r, g, b, a).setUv(s.getU1(), s.getV0()).setLight(light).setNormal(0f, 1f, 0f);
    }

    /** A vertical plane at constant x (along z) or z (along x), drawn both ways so it shows from the pit and from outside. */
    private static void wall(VertexConsumer c, Matrix4f m, TextureAtlasSprite s, boolean constX, float at, float a0, float a1, float y0, float y1,
                             int rgb, float alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, al = (int) (Mth.clamp(alpha, 0f, 1f) * 255f);
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
        for (int side = 0; side < 2; side++) {
            float n = side == 0 ? 1f : -1f;
            float p0 = side == 0 ? a0 : a1, p1 = side == 0 ? a1 : a0;
            if (constX) {
                c.addVertex(m, at, y0, p0).setColor(r, g, b, al).setUv(u0, v1).setLight(LightTexture.FULL_BRIGHT).setNormal(n, 0f, 0f);
                c.addVertex(m, at, y1, p0).setColor(r, g, b, al).setUv(u0, v0).setLight(LightTexture.FULL_BRIGHT).setNormal(n, 0f, 0f);
                c.addVertex(m, at, y1, p1).setColor(r, g, b, al).setUv(u1, v0).setLight(LightTexture.FULL_BRIGHT).setNormal(n, 0f, 0f);
                c.addVertex(m, at, y0, p1).setColor(r, g, b, al).setUv(u1, v1).setLight(LightTexture.FULL_BRIGHT).setNormal(n, 0f, 0f);
            } else {
                c.addVertex(m, p0, y0, at).setColor(r, g, b, al).setUv(u0, v1).setLight(LightTexture.FULL_BRIGHT).setNormal(0f, 0f, n);
                c.addVertex(m, p0, y1, at).setColor(r, g, b, al).setUv(u0, v0).setLight(LightTexture.FULL_BRIGHT).setNormal(0f, 0f, n);
                c.addVertex(m, p1, y1, at).setColor(r, g, b, al).setUv(u1, v0).setLight(LightTexture.FULL_BRIGHT).setNormal(0f, 0f, n);
                c.addVertex(m, p1, y0, at).setColor(r, g, b, al).setUv(u1, v1).setLight(LightTexture.FULL_BRIGHT).setNormal(0f, 0f, n);
            }
        }
    }

    /** The heat in the masonry: a wash up each wall that fades above the melt line, a warm rim, and the weak block lit by its wear. */
    private static void washes(VertexConsumer c, Matrix4f m, TextureAtlasSprite white, int tint, float heat, float x0, float y0, float z0,
                               int width, int depth, int height, float top, float time, SmelteryControllerBlockEntity smeltery) {
        float e = 0.004f;
        float base = 0.1f + 0.3f * heat;
        float x1 = x0 + width, z1 = z0 + depth, y1 = y0 + height;
        for (int layer = 0; layer < height; layer++) {
            float ly0 = y0 + layer, ly1 = ly0 + 1f;
            // Strongest at and under the melt line, fading a block above it.
            float near = Mth.clamp(1f - (ly0 - top) / 1.5f, 0.2f, 1f);
            float a = base * near;
            wall(c, m, white, true, x0 + e, z0, z1, ly0, ly1, tint, a);
            wall(c, m, white, true, x1 - e, z0, z1, ly0, ly1, tint, a);
            wall(c, m, white, false, z0 + e, x0, x1, ly0, ly1, tint, a);
            wall(c, m, white, false, z1 - e, x0, x1, ly0, ly1, tint, a);
        }
        flat(c, m, white, x0, z0, x1, z1, y0 + e, tint, base, LightTexture.FULL_BRIGHT);
        // The rim: the ring of wall tops round the pit.
        float rim = base * 0.7f;
        flat(c, m, white, x0 - 1f, z0 - 1f, x1 + 1f, z0, y1 + e, tint, rim, LightTexture.FULL_BRIGHT);
        flat(c, m, white, x0 - 1f, z1, x1 + 1f, z1 + 1f, y1 + e, tint, rim, LightTexture.FULL_BRIGHT);
        flat(c, m, white, x0 - 1f, z0, x0, z1, y1 + e, tint, rim, LightTexture.FULL_BRIGHT);
        flat(c, m, white, x1, z0, x1 + 1f, z1, y1 + e, tint, rim, LightTexture.FULL_BRIGHT);

        // The weak block: lit white-hot as its condition falls, and pulsing when it is nearly gone.
        BlockPos weak = smeltery.limitingBlock();
        float worn = 1f - smeltery.wallCondition();
        if (weak == null || worn < 0.05f)
            return;
        BlockPos at = smeltery.getBlockPos();
        float wx = weak.getX() - at.getX(), wy = weak.getY() - at.getY(), wz = weak.getZ() - at.getZ();
        float pulse = worn > 0.6f ? 0.75f + 0.25f * Mth.sin(time * 0.4f) : 1f;
        float a = Mth.clamp(0.25f + 0.7f * worn, 0f, 1f) * pulse;
        int hot = SkilletRenderer.lerp(tint, 0xFFF0D0, 0.5f);
        if (weak.getX() < smeltery.boxMin().getX())
            wall(c, m, white, true, wx + 1f + e, wz, wz + 1f, wy, wy + 1f, hot, a);
        else if (weak.getX() > smeltery.boxMax().getX())
            wall(c, m, white, true, wx - e, wz, wz + 1f, wy, wy + 1f, hot, a);
        else if (weak.getZ() < smeltery.boxMin().getZ())
            wall(c, m, white, false, wz + 1f + e, wx, wx + 1f, wy, wy + 1f, hot, a);
        else if (weak.getZ() > smeltery.boxMax().getZ())
            wall(c, m, white, false, wz - e, wx, wx + 1f, wy, wy + 1f, hot, a);
        else
            flat(c, m, white, wx, wz, wx + 1f, wz + 1f, wy + 1f + e, hot, a, LightTexture.FULL_BRIGHT);
    }

    private static int packed(float[] rgb) {
        return (int) (rgb[0] * 255f) << 16 | (int) (rgb[1] * 255f) << 8 | (int) (rgb[2] * 255f);
    }
}
