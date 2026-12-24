// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.render.FlatCopy;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the crystal set into a sourcelink in the side texture of its material's block (a material with no block takes amethyst's facets in
 * its own colour), and the resonant link's shaft with the crystal turning on it. The body is the block model. A crystal at work shines in the link's colour at full
 * brightness; a cracked one wears the cracks of a block being broken.
 */
final class SourcelinkRenderer<T extends CrystalSourcelinkBlockEntity> implements BlockEntityRenderer<T> {

    private static final ModelResourceLocation SHAFT = ModelResourceLocation.standalone(Feedback.id("block/resonant_sourcelink_shaft"));
    private static final ResourceLocation CRACKS = ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_4.png");
    private static final ResourceLocation FACETS = ResourceLocation.withDefaultNamespace("amethyst_block");
    /** The mean grey of {@link #FACETS}. */
    private static final float FACETS_GREY = 141f;

    /** Boxes in sixteenths: x0 y0 z0 x1 y1 z1. */
    private static final float[][] LOW = gem(5, 9), HIGH = gem(7, 8),
            WHEEL = {{4, 6, 5, 12, 10, 11}, {5, 6, 4, 11, 10, 12}, {5, 5, 5, 11, 11, 11}};

    // shortcut: textures live until the game closes, so a resource-pack reload keeps the old look; clear MADE on reload if that matters.
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();

    private final float[][] boxes;
    private final int glow;

    private SourcelinkRenderer(float[][] boxes, int glow) {
        this.boxes = boxes;
        this.glow = glow;
    }

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Sourcelinks.THERMAL_ENTITY.get(), context -> new SourcelinkRenderer<>(LOW, 0xFF963C));
            event.registerBlockEntityRenderer(Sourcelinks.RADIANT_ENTITY.get(), context -> new SourcelinkRenderer<>(HIGH, 0x5AFF3C));
            event.registerBlockEntityRenderer(Sourcelinks.RESONANT_ENTITY.get(), context -> new SourcelinkRenderer<>(WHEEL, 0xC8AAFF));
        });
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(SHAFT));
    }

    private static float[][] gem(float y, float height) {
        return new float[][]{{5, y + 2, 5, 11, y + height - 2, 11}, {6, y, 6, 10, y + height, 10}};
    }

    @Override
    public void render(T link, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        if (link instanceof ResonantSourcelinkBlockEntity resonant) {
            pose.translate(0.5f, 0f, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(resonant.angle(partialTick)));
            pose.translate(-0.5f, 0f, -0.5f);
            var minecraft = Minecraft.getInstance();
            minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                    buffers.getBuffer(RenderTypeHelper.getEntityRenderType(RenderType.solid(), false)), null, minecraft.getModelManager().getModel(SHAFT),
                    1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.solid());
        }
        Material.Located made = link.crystal().isEmpty() ? null : Material.find(ClientMaterials.get(), link.crystal()).orElse(null);
        if (made != null) {
            BlockState state = link.getBlockState();
            boolean lit = state.getValue(CrystalSourcelinkBlock.LIT);
            boolean cracked = state.getValue(CrystalSourcelinkBlock.CRYSTAL) == CrystalSourcelinkBlock.Crystal.CRACKED;
            ResourceLocation texture = MADE.computeIfAbsent(made.id() + "|" + made.form() + "|" + (lit ? glow : 0) + "|" + cracked,
                    key -> make(made, lit ? glow : 0, cracked));
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (float[] box : boxes)
                for (Direction face : Direction.values())
                    face(out, pose.last(), box, face, lit ? LightTexture.FULL_BRIGHT : light, overlay);
        }
        pose.popPose();
    }

    /** One face of {@code box}, each texel where a full block would have it, so one texel is one sixteenth. */
    private static void face(VertexConsumer out, PoseStack.Pose pose, float[] box, Direction face, int light, int overlay) {
        for (int i = 0; i < 4; i++) {
            int across = i == 1 || i == 2 ? 3 : 0, up = i >= 2 ? 3 : 0, far = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 3 : 0;
            float x = box[face.getAxis() == Direction.Axis.X ? far : across];
            float y = box[1 + (face.getAxis() == Direction.Axis.Y ? far : up)];
            float z = box[2 + switch (face.getAxis()) {
                case X -> across;
                case Y -> up;
                case Z -> far;
            }];
            float u = face.getAxis() == Direction.Axis.X ? z : x, v = face.getAxis() == Direction.Axis.Y ? z : 16f - y;
            out.addVertex(pose, x / 16f, y / 16f, z / 16f).setColor(0xFFFFFFFF).setUv(u / 16f, v / 16f).setOverlay(overlay).setLight(light)
                    .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
        }
    }

    private static ResourceLocation make(Material.Located made, int glow, boolean cracked) {
        ResourceLocation block = FlatCopy.blockOf(made.material(), made.form());
        FlatCopy.Side side = block == null ? null : FlatCopy.side(block);
        int plain = side == null ? MaterialColors.of(made.id()) : 0;
        NativeImage image = FlatCopy.of(side == null ? FlatCopy.side(FACETS) : side, true, 0f);
        try (NativeImage cracks = cracked ? cracks() : null) {
            for (int y = 0; y < FlatCopy.SIZE; y++)
                for (int x = 0; x < FlatCopy.SIZE; x++) {
                    int c = image.getPixelRGBA(x, y);
                    // NativeImage packs red in the low byte.
                    float[] rgb = {c & 0xFF, c >> 8 & 0xFF, c >> 16 & 0xFF};
                    float grey = (rgb[0] + rgb[1] + rgb[2]) / 3f, bright = Math.max(rgb[0], Math.max(rgb[1], rgb[2])) / 255f;
                    boolean crack = cracks != null
                            && cracks.getPixelRGBA(x * cracks.getWidth() / FlatCopy.SIZE, y * cracks.getHeight() / FlatCopy.SIZE) >>> 24 > 25;
                    int texel = 0xFF000000;
                    for (int k = 0; k < 3; k++) {
                        int shift = 16 - 8 * k;
                        float value = side == null ? (plain >> shift & 0xFF) * grey / FACETS_GREY : rgb[k];
                        if (glow != 0)
                            value = (value * 0.35f + (glow >> shift & 0xFF) * 0.65f) * (0.45f + 0.75f * bright);
                        if (crack)
                            value *= 0.3f;
                        texel |= Math.clamp(Math.round(value), 0, 255) << 8 * k;
                    }
                    image.setPixelRGBA(x, y, texel);
                }
        }
        ResourceLocation id = Feedback.id("sourcelink_crystal/" + MADE.size());
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        Feedback.LOGGER.info("[sourcelink] crystal of {} ({}): block {}, glow {}, cracked {}", made.id(), made.form(), block, Integer.toHexString(glow), cracked);
        return id;
    }

    private static NativeImage cracks() {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(CRACKS)) {
            return NativeImage.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("missing " + CRACKS, e);
        }
    }
}
