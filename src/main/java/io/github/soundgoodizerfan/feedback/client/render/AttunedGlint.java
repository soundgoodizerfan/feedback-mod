// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The glint of an attuned stack, tinted. Vanilla's glint is a purple texture, so it cannot be tinted: ours is a grey one, and each colour
 * gets its own copy of the glint render types, whose texturing state sets the shader's colour modulator while it draws.
 * {@link #tint} is the colour of the stack being drawn ({@code ItemRendererMixin}); 0 draws vanilla's glint.
 */
public final class AttunedGlint extends RenderType {

    private static final ResourceLocation TEXTURE = Feedback.id("textures/misc/attuned_glint.png");

    /** 0xRRGGBB of the stack being drawn, 0 for none. Render thread only. */
    public static int tint;

    private static final Map<Integer, RenderType> GLINT = new HashMap<>(), TRANSLUCENT = new HashMap<>();

    private static boolean loggedNoFixed;

    private AttunedGlint() {
        super("", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 0, false, false, () -> {
        }, () -> {
        });
    }

    /** The tinted copy of {@code vanilla} (glint or glint translucent) for the stack being drawn, or {@code vanilla} when it has no tint. */
    public static RenderType of(RenderType vanilla, boolean translucent) {
        if (tint == 0)
            return vanilla;
        // 5 bits a channel: the averages of a few elements are few, and the cache stays small
        int key = tint & 0xF8F8F8;
        RenderType kind = (translucent ? TRANSLUCENT : GLINT).computeIfAbsent(key, k -> create(k, translucent));
        // As vanilla's glints have: without its own buffer the item's own texture would end this one's batch while both are drawn to (a shield, a staff, a gun).
        var fixed = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource().fixedBuffers;
        // Iris (in the level) and ImmediatelyFast have sources with an immutable empty map; they batch by render type themselves.
        if (fixed != it.unimi.dsi.fastutil.objects.Object2ObjectSortedMaps.EMPTY_MAP)
            fixed.computeIfAbsent(kind, k -> new com.mojang.blaze3d.vertex.ByteBufferBuilder(k.bufferSize()));
        else if (!loggedNoFixed) {
            loggedNoFixed = true;
            Feedback.LOGGER.debug("Attuned glint: buffer source takes no fixed buffers, using it as it is");
        }
        return kind;
    }

    /**
     * Draws a custom item renderer's model, then again into the glint. Never one {@code VertexMultiConsumer} over both: not every buffer
     * source gives the glint its own buffer, and asking for the model's ends the glint's ("Not building!").
     */
    public static void pass(MultiBufferSource buffers, boolean foil, Consumer<MultiBufferSource> model) {
        model.accept(buffers);
        if (!foil)
            return;
        VertexConsumer glint = buffers.getBuffer(of(RenderType.glint(), false));
        if (!loggedPass) {
            loggedPass = true;
            Feedback.LOGGER.info("Glint drawn as its own pass, buffer source {}", buffers.getClass().getName());
        }
        model.accept(kind -> glint);
    }

    private static boolean loggedPass;

    private static RenderType create(int rgb, boolean translucent) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        TexturingStateShard tinted = new TexturingStateShard("feedback_attuned_glint", () -> {
            setupGlintTexturing(8.0F);
            RenderSystem.setShaderColor(r, g, b, 1f);
        }, () -> {
            RenderSystem.resetTextureMatrix();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        });
        return RenderType.create("feedback_attuned_glint" + (translucent ? "_translucent_" : "_") + Integer.toHexString(rgb),
                DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 1536,
                CompositeState.builder()
                        .setShaderState(translucent ? RENDERTYPE_GLINT_TRANSLUCENT_SHADER : RENDERTYPE_GLINT_SHADER)
                        .setTextureState(new TextureStateShard(TEXTURE, true, false))
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)
                        .setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(tinted)
                        .createCompositeState(false));
    }
}
