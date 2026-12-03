// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * A modular staff, and its rod, focus and butt as loose parts, drawn as boxes in the world, the hand and the slot alike: a shaft as long as
 * the rod's axis, the focus's head shape on top, the grip's sleeve round the middle and the butt's piece below. Each piece takes its own
 * material's surface ({@link StaffSurface}), one texel to a model pixel.
 *
 * <p>Drawn through vanilla's {@code builtin/entity} path: {@code ItemRenderer.render} applies the item model's display transforms, moves
 * the origin by minus half a block and hands the stack to the item's renderer, so coordinates here are block model pixels, with the
 * middle of the shaft at (8, 1, 8) as Iron's staves have it.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; reworking allowed for Feedback's Iron's compat): the shaft, pommel and
 * block head of its lightning rod model and its display transforms, and head shapes after its artificer cane, ice staff, blood staff and
 * graybeard staff. Rejected: its textures, and its models as files (a staff here is any length and any material).
 */
public final class StaffRenderer extends BlockEntityWithoutLevelRenderer {

    private static final float PX = 1f / 16f;
    /** The shaft's middle, and its length in pixels: {@code SHAFT_BASE + cm * SHAFT_PER_CM}. */
    private static final float MIDDLE = 1f, SHAFT_BASE = 8f, SHAFT_PER_CM = 0.2f, LENGTH_NOMINAL = 120f;
    /** The longest a thing is drawn in a slot, model pixels before the model's gui scale, and the most a small part is blown up to fill it. */
    private static final float SLOT_LENGTH = 28f, PART_LENGTH = 22f, PART_SCALE_MOST = 3f;

    private static StaffRenderer instance;
    /** Looks already named in the log. */
    private static final Set<String> SEEN = new HashSet<>();

    private StaffRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** Lets the staff and its parts draw through this renderer. */
    public static final class Extension implements IClientItemExtensions {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (instance == null)
                instance = new StaffRenderer();
            return instance;
        }
    }

    /** One piece to draw: what it is made of and the shape it is laid in. */
    private record Piece(ResourceLocation material, String form, String variant, float length) {
    }

    /** Where the drawing goes: the vertices of one stack in one frame. */
    private record Brush(PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean foil) {
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Brush brush = new Brush(pose, buffers, light, overlay, stack.hasFoil());
        ModularDesign design = ModularStacks.design(stack);
        for (var entry : ModularTypes.known().entrySet()) {
            ModularType type = entry.getValue();
            if (type.family() != ModularType.Family.STAFF)
                continue;
            if (entry.getKey().equals(item)) {
                whole(brush, context, type, design);
                return;
            }
            for (Map.Entry<String, ModularType.Role> role : type.roles().entrySet())
                if (role.getValue().part().filter(p -> p.item().equals(item)).isPresent()) {
                    loose(brush, context, type, role.getKey(), stack.get(FDataComponents.MADE_OF.get()));
                    return;
                }
        }
    }

    /** The piece the design has in the role named {@code name}; the type's default for a bare staff's required role, else null. */
    @Nullable
    private static Piece piece(ModularType type, @Nullable ModularDesign design, String name) {
        for (var role : type.roles().entrySet()) {
            if (!role.getValue().name().equals(name))
                continue;
            if (design == null) {
                ResourceLocation material = type.defaults().get(role.getKey());
                return material == null || !type.required().contains(role.getKey()) ? null : new Piece(material, "", "", LENGTH_NOMINAL);
            }
            ModularDesign.Part part = design.part(role.getKey());
            if (part == null)
                return null;
            float length = name.equals("rod") ? role.getValue().axis(part, "length") : LENGTH_NOMINAL;
            return new Piece(part.material(), part.form(), part.variant(), length);
        }
        return null;
    }

    private static void whole(Brush b, ItemDisplayContext context, ModularType type, @Nullable ModularDesign design) {
        Piece rod = piece(type, design, "rod"), focus = piece(type, design, "focus"), grip = piece(type, design, "grip"),
                butt = piece(type, design, "butt");
        if (rod == null)
            return;
        float shaft = SHAFT_BASE + rod.length() * SHAFT_PER_CM, low = MIDDLE - shaft / 2, high = MIDDLE + shaft / 2;
        float bottom = low - buttDepth(butt), top = focus == null ? high : high + headHeight(focus.variant());
        if (SEEN.add("staff " + context + " " + rod + focus + grip + butt))
            Feedback.LOGGER.info("[staff] draw in {}: shaft {} px, y {} to {}, rod {}, focus {}, grip {}, butt {}", context, shaft, bottom, top,
                    rod, focus, grip, butt);
        b.pose().pushPose();
        if (context == ItemDisplayContext.GUI)
            fit(b.pose(), bottom, top, SLOT_LENGTH, 1f);
        shaft(b, rod, low, high);
        if (grip != null) {
            float from = Math.max(low + 1, -1), to = Math.min(high - 2, 9);
            box(b, surface(grip), 7.2f, from, 7.2f, 8.8f, to, 8.8f);
        }
        if (focus != null)
            head(b, focus, high);
        if (butt != null)
            butt(b, butt, low);
        else
            box(b, surface(rod), 7, low - 1, 7, 9, low, 9);
        b.pose().popPose();
    }

    /** A rod, focus or butt on its own, set about the shaft's middle so it sits where a staff would. */
    private static void loose(Brush b, ItemDisplayContext context, ModularType type, String letter, @Nullable MadeOf made) {
        String name = type.roles().get(letter).name();
        ResourceLocation material = made != null ? made.material() : type.defaults().get(letter);
        if (material == null)
            return;
        float length = made == null ? LENGTH_NOMINAL : made.measures().axes().getOrDefault("length", LENGTH_NOMINAL);
        Piece piece = new Piece(material, made == null ? "" : made.stock(), made == null ? "" : made.variant(), length);
        float from, to;
        switch (name) {
            case "rod" -> {
                float shaft = SHAFT_BASE + length * SHAFT_PER_CM;
                from = -shaft / 2;
                to = shaft / 2;
            }
            case "focus" -> {
                from = 0;
                to = headHeight(piece.variant());
            }
            default -> {
                from = -buttDepth(piece);
                to = 0;
            }
        }
        if (SEEN.add("part " + context + " " + name + piece))
            Feedback.LOGGER.info("[staff] draw loose {} in {}: {}", name, context, piece);
        float base = MIDDLE - (from + to) / 2;
        b.pose().pushPose();
        if (context == ItemDisplayContext.GUI)
            fit(b.pose(), base + from, base + to, name.equals("rod") ? SLOT_LENGTH : PART_LENGTH, name.equals("rod") ? 1f : PART_SCALE_MOST);
        switch (name) {
            case "rod" -> shaft(b, piece, base + from, base + to);
            case "focus" -> head(b, piece, base);
            default -> butt(b, piece, base);
        }
        b.pose().popPose();
    }

    /** Centres the span {@code from} to {@code to} in a slot and scales it to {@code length} pixels, by no more than {@code most}. */
    private static void fit(PoseStack pose, float from, float to, float length, float most) {
        float scale = Math.min(most, length / Math.max(1f, to - from));
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.scale(scale, scale, scale);
        pose.translate(-0.5f, -(from + to) / 2 * PX, -0.5f);
    }

    private static StaffSurface.Surface surface(Piece piece) {
        return StaffSurface.of(piece.material(), piece.form());
    }

    private static void shaft(Brush b, Piece rod, float low, float high) {
        box(b, surface(rod), 7.5f, low, 7.5f, 8.5f, high, 8.5f);
    }

    private static float headHeight(String variant) {
        return switch (variant) {
            case "cage_head", "braced_head" -> 6f;
            case "pronged_head" -> 6f;
            case "fin_head" -> 5.5f;
            default -> 3f;
        };
    }

    private static float buttDepth(@Nullable Piece butt) {
        if (butt == null)
            return 1f;
        return butt.variant().equals("butt_weight") ? 3f : 4f;
    }

    /** The focus's head, standing on the shaft tip at height {@code y}. */
    private static void head(Brush b, Piece focus, float y) {
        StaffSurface.Surface s = surface(focus);
        switch (focus.variant()) {
            case "cage_head" -> {
                box(b, s, 6.5f, y, 6.5f, 9.5f, y + 1, 9.5f);
                for (float x : new float[]{6.5f, 9.1f})
                    for (float z : new float[]{6.5f, 9.1f})
                        box(b, s, x, y + 1, z, x + 0.4f, y + 5, z + 0.4f);
                box(b, s, 7.25f, y + 2, 7.25f, 8.75f, y + 4, 8.75f);
                box(b, s, 6.5f, y + 5, 6.5f, 9.5f, y + 6, 9.5f);
            }
            case "braced_head" -> {
                box(b, s, 7, y, 7, 9, y + 1, 9);
                box(b, s, 7.2f, y + 1, 7.2f, 8.8f, y + 6, 8.8f);
                // Four braces set out from the collar and leaning in on the crystal.
                for (int side = 0; side < 4; side++) {
                    around(b, y, side * 90);
                    b.pose().translate(2 * PX, 0, 0);
                    b.pose().mulPose(Axis.ZP.rotationDegrees(25));
                    box(b, s, -0.25f, 0, -0.25f, 0.25f, 4, 0.25f);
                    b.pose().popPose();
                }
            }
            case "pronged_head" -> {
                box(b, s, 7, y, 7, 9, y + 0.8f, 9);
                box(b, s, 7.2f, y + 2, 7.2f, 8.8f, y + 3.6f, 8.8f);
                // Four blades, each curving out and back up over the core in two lengths.
                for (int side = 0; side < 4; side++) {
                    around(b, y + 0.5f, side * 90);
                    b.pose().translate(0.7f * PX, 0, 0);
                    b.pose().mulPose(Axis.ZP.rotationDegrees(-35));
                    box(b, s, -0.3f, 0, -0.6f, 0.3f, 3, 0.6f);
                    b.pose().translate(0, 3 * PX, 0);
                    b.pose().mulPose(Axis.ZP.rotationDegrees(60));
                    box(b, s, -0.25f, -0.1f, -0.4f, 0.25f, 3.2f, 0.4f);
                    b.pose().popPose();
                }
            }
            case "fin_head" -> {
                box(b, s, 6.75f, y, 6.75f, 9.25f, y + 1.5f, 9.25f);
                box(b, s, 7.5f, y + 1.5f, 7.5f, 8.5f, y + 3, 8.5f);
                for (int fin = 0; fin < 3; fin++) {
                    around(b, y, fin * 120);
                    box(b, s, 0, 1, -0.2f, 2.8f, 5.5f, 0.2f);
                    b.pose().popPose();
                }
            }
            default -> {
                box(b, s, 7, y - 1, 7, 9, y, 9);
                box(b, s, 6.5f, y, 6.5f, 9.5f, y + 3, 9.5f);
            }
        }
    }

    /** Pushes a frame with its origin on the shaft's axis at height {@code y}, turned {@code degrees} about it. The caller pops it. */
    private static void around(Brush b, float y, float degrees) {
        b.pose().pushPose();
        b.pose().translate(8 * PX, y * PX, 8 * PX);
        b.pose().mulPose(Axis.YP.rotationDegrees(degrees));
    }

    /** The butt's piece, hanging from the shaft's bottom end at height {@code y}. */
    private static void butt(Brush b, Piece butt, float y) {
        StaffSurface.Surface s = surface(butt);
        if (butt.variant().equals("butt_weight")) {
            box(b, s, 6.25f, y - 3, 6.25f, 9.75f, y, 9.75f);
            return;
        }
        box(b, s, 7.25f, y - 1, 7.25f, 8.75f, y, 8.75f);
        box(b, s, 7.5f, y - 2.5f, 7.5f, 8.5f, y - 1, 8.5f);
        box(b, s, 7.7f, y - 4, 7.7f, 8.3f, y - 2.5f, 8.3f);
    }

    /** A box in model pixels, every face wrapped at a texel a pixel and cut where it runs past the texture. */
    private static void box(Brush b, StaffSurface.Surface s, float x0, float y0, float z0, float x1, float y1, float z1) {
        RenderType kind = s.translucent() ? RenderType.entityTranslucent(s.texture()) : RenderType.entityCutoutNoCull(s.texture());
        VertexConsumer out = ItemRenderer.getFoilBufferDirect(b.buffers(), kind, true, b.foil());
        float[] from = {x0, y0, z0}, to = {x1, y1, z1};
        for (int axis = 0; axis < 3; axis++) {
            // The two axes a face spans: upright faces run their texture up the y axis, so a grain follows the shaft.
            int u = axis == 0 ? 2 : 0, v = axis == 1 ? 2 : 1;
            face(b, out, from, to, axis, u, v, from[axis], -1);
            face(b, out, from, to, axis, u, v, to[axis], 1);
        }
    }

    private static void face(Brush b, VertexConsumer out, float[] from, float[] to, int axis, int u, int v, float at, int sign) {
        PoseStack.Pose pose = b.pose().last();
        float nx = axis == 0 ? sign : 0, ny = axis == 1 ? sign : 0, nz = axis == 2 ? sign : 0;
        for (float a = from[u]; a < to[u] - 1.0e-3f; a += 16) {
            float width = Math.min(16, to[u] - a);
            for (float c = from[v]; c < to[v] - 1.0e-3f; c += 16) {
                float height = Math.min(16, to[v] - c);
                float u0 = start(a, width), v0 = start(c, height);
                for (int[] corner : new int[][]{{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    float[] p = new float[3];
                    p[axis] = at;
                    p[u] = a + corner[0] * width;
                    p[v] = c + corner[1] * height;
                    out.addVertex(pose, p[0] * PX, p[1] * PX, p[2] * PX).setColor(0xFFFFFFFF)
                            .setUv((u0 + corner[0] * width) * PX, (v0 + (1 - corner[1]) * height) * PX)
                            .setOverlay(b.overlay()).setLight(b.light()).setNormal(pose, nx, ny, nz);
                }
            }
        }
    }

    /** Where in the texture a stretch of {@code span} pixels starting at {@code at} begins: by its place, never running off the edge. */
    private static float start(float at, float span) {
        return Math.min(Math.floorMod((int) Math.floor(at), 16), 16 - span);
    }
}
