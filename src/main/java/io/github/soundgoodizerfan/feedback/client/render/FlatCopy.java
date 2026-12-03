// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A copy of a block's side texture with the contrast taken down, for drawing a small thing in the stuff a block is made of without the
 * block's bold pattern (wooden gun parts, a staff's pieces).
 */
public final class FlatCopy {

    /** Texels across a copy, a block texture's width. */
    public static final int SIZE = 16;
    /** How far each texel is pulled toward the texture's average colour. */
    private static final float FLATTEN = 0.5f;

    private FlatCopy() {
    }

    /** What a block shows on a side: the sprite and the colour its block tints it (0xFFFFFF where it does not). */
    public record Side(TextureAtlasSprite sprite, int tint) {
    }

    /** The north side of the block {@code item} places, or null when it places none. */
    @Nullable
    public static Side side(ResourceLocation item) {
        if (!(BuiltInRegistries.ITEM.get(item) instanceof BlockItem block))
            return null;
        BlockState state = block.getBlock().defaultBlockState();
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var quads = model.getQuads(state, Direction.NORTH, RandomSource.create(0));
        if (quads.isEmpty())
            return new Side(model.getParticleIcon(), 0xFFFFFF);
        BakedQuad quad = quads.get(0);
        int tint = quad.isTinted() ? Minecraft.getInstance().getBlockColors().getColor(state, null, null, quad.getTintIndex()) : -1;
        return new Side(quad.getSprite(), tint == -1 ? 0xFFFFFF : tint & 0xFFFFFF);
    }

    /**
     * The first frame of {@code side} at {@link #SIZE} texels with each channel pulled toward its mean over the texels that show, then
     * multiplied by the block's tint. Alpha is the texture's, or solid where {@code opaque}. The caller owns the image.
     */
    public static NativeImage of(Side side, boolean opaque) {
        TextureAtlasSprite sprite = side.sprite();
        NativeImage from = sprite.contents().getOriginalImage();
        int w = Math.min(SIZE, sprite.contents().width()), h = Math.min(SIZE, sprite.contents().height());
        float[] mean = new float[3];
        int shown = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int c = from.getPixelRGBA(x, y);
                if ((c >>> 24) == 0)
                    continue;
                shown++;
                for (int k = 0; k < 3; k++)
                    mean[k] += c >> (k * 8) & 0xFF;
            }
        for (int k = 0; k < 3; k++)
            mean[k] /= Math.max(1, shown);
        NativeImage out = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) {
                int c = from.getPixelRGBA(x % w, y % h), alpha = opaque ? 255 : c >>> 24, flat = alpha << 24;
                for (int k = 0; k < 3; k++) {
                    // NativeImage packs red in the low byte; the tint packs it in the high one.
                    float ch = (c >>> 24) == 0 ? mean[k] : c >> (k * 8) & 0xFF;
                    float v = (ch + (mean[k] - ch) * FLATTEN) * (side.tint() >> ((2 - k) * 8) & 0xFF) / 255f;
                    flat |= (Math.round(v) & 0xFF) << (k * 8);
                }
                out.setPixelRGBA(x, y, flat);
            }
        return out;
    }
}
