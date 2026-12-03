// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.render.FlatCopy;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Wooden gun parts drawn with their own wood: the side of the material's log block (bark), copied
 * once per log into a texture of its own with the contrast taken down ({@link FlatCopy}), so a stock reads as timber
 * without the log's bold stripes. Any wood a datapack gives a {@code *_log} form works with no art.
 */
final class GunWood {

    /** Texels across the copy, a block texture's width. */
    static final int SIZE = FlatCopy.SIZE;

    /** Log item id to its copy's texture id; absent from the map until first asked. */
    private static final Map<ResourceLocation, ResourceLocation> MADE = new HashMap<>();

    private GunWood() {
    }

    /**
     * The bark texture for a part of {@code material} shaped from {@code form}: the log of the form's
     * species if the material has one (an {@code oak_planks} part takes {@code oak_log}), else the
     * material's first log. Null when the material has no log.
     */
    static ResourceLocation texture(Material material, String form) {
        if (material == null)
            return null;
        ResourceLocation log = null;
        int cut = form.lastIndexOf('_');
        if (cut > 0)
            log = material.forms().get(form.substring(0, cut) + "_log");
        if (log == null)
            log = material.forms().get("oak_log");
        if (log == null)
            log = material.forms().keySet().stream().sorted()
                    .filter(k -> k.endsWith("_log") && !k.startsWith("stripped")).findFirst()
                    .map(material.forms()::get).orElse(null);
        if (log == null)
            return null;
        // shortcut: copies live until the game closes, so a resource-pack reload keeps the old bark; clear MADE on reload if that matters.
        if (!MADE.containsKey(log))
            MADE.put(log, copy(log));
        return MADE.get(log);
    }

    private static ResourceLocation copy(ResourceLocation log) {
        FlatCopy.Side side = FlatCopy.side(log);
        if (side == null)
            return null;
        ResourceLocation id = Feedback.id("gun_wood/" + log.getNamespace() + "/" + log.getPath());
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(FlatCopy.of(side, true)));
        return id;
    }
}
