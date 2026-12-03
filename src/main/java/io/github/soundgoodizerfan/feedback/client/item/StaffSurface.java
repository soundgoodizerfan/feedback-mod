// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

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
 * The surface a staff's piece is drawn in: a contrast-limited copy ({@link FlatCopy}) of the block form of its material ({@code block},
 * else its planks, else its log), tinted where the block is. A material with no block form is guessed by its kind: a metal's block face,
 * planks, glass or a gem block greyed and tinted in the material's colour, else a plain grain in it.
 */
final class StaffSurface {

    /** The texture, and whether it is seen through. */
    record Surface(ResourceLocation texture, boolean translucent) {
    }

    /** The least alpha of a see-through piece: glass's own texture is all but invisible on something a pixel across. */
    private static final int GLASS_ALPHA = 150;

    // shortcut: copies live until the game closes, so a resource or datapack reload keeps the old look; clear MADE on reload if that matters.
    private static final Map<String, Surface> MADE = new HashMap<>();

    private StaffSurface() {
    }

    /** The surface of {@code material}; {@code form} is the item form it was shaped from, which names a wood's species. */
    static Surface of(ResourceLocation material, String form) {
        return MADE.computeIfAbsent(material + "|" + form, k -> make(material, form));
    }

    private static Surface make(ResourceLocation id, String form) {
        Material m = ClientMaterials.get().get(id);
        boolean glass = m != null && m.kind().filter(k -> k == Material.Kind.GLASS).isPresent();
        ResourceLocation block = m == null ? null : block(m, form);
        FlatCopy.Side side = block == null ? null : FlatCopy.side(block);
        NativeImage image;
        String from;
        if (side != null) {
            image = FlatCopy.of(side, !glass);
            from = "block " + block;
        } else {
            String guess = m == null ? null : guess(m);
            side = guess == null ? null : FlatCopy.side(ResourceLocation.withDefaultNamespace(guess));
            image = side == null ? grain(id) : FlatCopy.of(side, !glass);
            tint(image, MaterialColors.of(id));
            from = "guess " + (side == null ? "grain" : guess);
        }
        if (glass)
            floor(image, GLASS_ALPHA);
        ResourceLocation texture = Feedback.id("staff_surface/" + id.getNamespace() + "/" + id.getPath() + "/"
                + form.replaceAll("[^a-z0-9_]", "_"));
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
        Feedback.LOGGER.info("[staff] surface of {} ({}): {}, block tint {}", id, form, from,
                side == null ? "none" : Integer.toHexString(side.tint()));
        return new Surface(texture, glass);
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

    /** The vanilla block whose face stands in for a material with none of its own, or null for the plain grain. */
    @Nullable
    private static String guess(Material m) {
        if (m.kind().isEmpty())
            return null;
        return switch (m.kind().get()) {
            case METAL, METALLOID, POLYMER -> "iron_block";
            case GLASS -> "glass";
            case CRYSTAL -> "diamond_block";
            case ORGANIC -> m.forms().containsKey("stick") ? "oak_planks" : null;
            default -> null;
        };
    }

    private static NativeImage grain(ResourceLocation id) {
        Random random = new Random(id.hashCode());
        NativeImage out = new NativeImage(FlatCopy.SIZE, FlatCopy.SIZE, false);
        for (int y = 0; y < FlatCopy.SIZE; y++)
            for (int x = 0; x < FlatCopy.SIZE; x++) {
                int v = 190 + random.nextInt(50);
                out.setPixelRGBA(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
        return out;
    }

    /** Greys {@code image} to full brightness at its mean and multiplies it by {@code rgb}. */
    private static void tint(NativeImage image, int rgb) {
        float total = 0;
        for (int y = 0; y < FlatCopy.SIZE; y++)
            for (int x = 0; x < FlatCopy.SIZE; x++)
                total += light(image.getPixelRGBA(x, y));
        float mean = Math.max(1f, total / (FlatCopy.SIZE * FlatCopy.SIZE));
        for (int y = 0; y < FlatCopy.SIZE; y++)
            for (int x = 0; x < FlatCopy.SIZE; x++) {
                int c = image.getPixelRGBA(x, y);
                float v = light(c) / mean;
                int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * v)), g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * v)),
                        b = Math.min(255, Math.round((rgb & 0xFF) * v));
                image.setPixelRGBA(x, y, c & 0xFF000000 | b << 16 | g << 8 | r);
            }
    }

    private static float light(int abgr) {
        return ((abgr & 0xFF) + (abgr >> 8 & 0xFF) + (abgr >> 16 & 0xFF)) / 3f;
    }

    private static void floor(NativeImage image, int alpha) {
        for (int y = 0; y < FlatCopy.SIZE; y++)
            for (int x = 0; x < FlatCopy.SIZE; x++) {
                int c = image.getPixelRGBA(x, y);
                if (c >>> 24 < alpha)
                    image.setPixelRGBA(x, y, c & 0x00FFFFFF | alpha << 24);
            }
    }
}
