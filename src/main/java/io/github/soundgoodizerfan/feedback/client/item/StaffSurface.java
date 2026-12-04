// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.NativeImage;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.render.FlatCopy;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * The surface a staff's piece is drawn in: a grey staff tile ({@code textures/item/staff/}), each of its five greys one step of a ramp
 * built round the colour of the material. That colour is the mean of the block form of the material ({@code block}, else its planks, else
 * its log), tinted where the block is, so a wood keeps its species; a material with no block form uses its {@link MaterialColors} one.
 */
final class StaffSurface {

    /** What is being surfaced; each names its tiles. */
    enum Tile {
        ROD, GRIP, FITTING, FOCUS, CORD, CHARM
    }

    /**
     * @param translucent whether it is seen through.
     * @param lit         whether a core of this stuff shines of itself: anything but a metal.
     */
    record Surface(ResourceLocation texture, boolean translucent, boolean lit) {
    }

    /** The least alpha of a see-through piece: glass is all but invisible on something a pixel across. */
    private static final int GLASS_ALPHA = 170;
    /** The grey of the darkest step in a tile, and the grey between steps. */
    private static final int GREY_FIRST = 40, GREY_STEP = 50;

    // shortcut: surfaces live until the game closes, so a resource or datapack reload keeps the old look; clear MADE on reload if that matters.
    private static final Map<String, Surface> MADE = new HashMap<>();

    private StaffSurface() {
    }

    /** The {@code tile} surface of {@code material}; {@code form} is the item form it was shaped from, which names a wood's species. */
    static Surface of(ResourceLocation material, String form, Tile tile) {
        return MADE.computeIfAbsent(material + "|" + form + "|" + tile, k -> make(material, form, tile));
    }

    private static Surface make(ResourceLocation id, String form, Tile tile) {
        Material m = ClientMaterials.get().get(id);
        Material.Kind kind = m == null ? null : m.kind().orElse(null);
        boolean glass = kind == Material.Kind.GLASS;
        boolean metal = kind == Material.Kind.METAL || kind == Material.Kind.METALLOID;
        String name = switch (tile) {
            case ROD -> metal || kind == Material.Kind.POLYMER ? "rod_metal" : "rod_wood";
            case FOCUS -> metal ? "focus_metal" : "focus_gem";
            default -> tile.name().toLowerCase(Locale.ROOT);
        };
        int base = colour(id, m, form);
        int[] ramp = ramp(base);
        NativeImage image = read(Feedback.id("textures/item/staff/" + name + ".png"));
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getPixelRGBA(x, y), alpha = c >>> 24;
                if (alpha == 0)
                    continue;
                int step = Math.clamp(Math.round(((c & 0xFF) - GREY_FIRST) / (float) GREY_STEP), 0, ramp.length - 1), rgb = ramp[step];
                if (glass)
                    alpha = GLASS_ALPHA;
                // NativeImage packs red in the low byte.
                image.setPixelRGBA(x, y, alpha << 24 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF);
            }
        ResourceLocation texture = Feedback.id("staff_surface/" + id.getNamespace() + "/" + id.getPath() + "/"
                + form.replaceAll("[^a-z0-9_]", "_") + "/" + tile.name().toLowerCase(Locale.ROOT));
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
        Feedback.LOGGER.info("[staff] surface of {} ({}): tile {}, colour {}", id, form, name, Integer.toHexString(base));
        return new Surface(texture, glass, !metal && kind != Material.Kind.ORGANIC && kind != Material.Kind.POLYMER);
    }

    private static NativeImage read(ResourceLocation tile) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(tile)) {
            return NativeImage.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("missing staff tile " + tile, e);
        }
    }

    /** Five steps, darkest first, round {@code base}: the shadows deeper and richer, the lights drawn toward white. */
    private static int[] ramp(int base) {
        return new int[]{shade(base, 0.34f, 0f), shade(base, 0.58f, 0f), shade(base, 0.9f, 0f), shade(base, 1.08f, 0.22f),
                shade(base, 1.15f, 0.65f)};
    }

    private static int shade(int rgb, float value, float white) {
        float[] c = {rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF};
        float grey = (c[0] + c[1] + c[2]) / 3f;
        int out = 0;
        for (float channel : c) {
            float rich = grey + (channel - grey) * (value < 1f ? 1.25f : 1.1f);
            float v = rich * value;
            v += (255 - v) * white;
            out = out << 8 | Math.clamp(Math.round(v), 0, 255);
        }
        return out;
    }

    private static int colour(ResourceLocation id, @Nullable Material m, String form) {
        ResourceLocation block = m == null ? null : block(m, form);
        FlatCopy.Side side = block == null ? null : FlatCopy.side(block);
        if (side == null)
            return MaterialColors.of(id);
        // The flat copy pulls every texel halfway to the mean, so the mean of the copy is the block's.
        try (NativeImage copy = FlatCopy.of(side, true)) {
            long r = 0, g = 0, b = 0;
            int n = FlatCopy.SIZE * FlatCopy.SIZE;
            for (int y = 0; y < FlatCopy.SIZE; y++)
                for (int x = 0; x < FlatCopy.SIZE; x++) {
                    int c = copy.getPixelRGBA(x, y);
                    r += c & 0xFF;
                    g += c >> 8 & 0xFF;
                    b += c >> 16 & 0xFF;
                }
            // A see-through block's own colour is mostly air; its material colour says what it is.
            if (m.kind().filter(k -> k == Material.Kind.GLASS).isPresent())
                return MaterialColors.of(id);
            return (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
        }
    }

    @Nullable
    private static ResourceLocation block(Material m, String form) {
        ResourceLocation block = placeable(m.forms().get("block"));
        // A wood: the planks of the species the piece was shaped from, else any it has.
        int cut = form.lastIndexOf('_');
        for (String suffix : new String[]{"planks", "log"}) {
            if (block == null && cut > 0)
                block = placeable(m.forms().get(form.substring(0, cut) + "_" + suffix));
            if (block == null)
                block = m.forms().keySet().stream().sorted()
                        .filter(k -> (k.equals(suffix) || k.endsWith("_" + suffix)) && !k.startsWith("stripped"))
                        .map(k -> placeable(m.forms().get(k))).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        }
        return block;
    }

    @Nullable
    private static ResourceLocation placeable(@Nullable ResourceLocation item) {
        return item != null && BuiltInRegistries.ITEM.get(item) instanceof net.minecraft.world.item.BlockItem ? item : null;
    }
}
