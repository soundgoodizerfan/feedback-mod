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
import io.github.soundgoodizerfan.feedback.client.item.StaffSurface.Tile;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.registry.FModular;

/**
 * A modular staff, and its rod, focus and butt as loose parts, drawn as boxes in the world, the hand and the slot alike: a shaft as long as
 * the rod's axis, the focus's head shape on top (its frame round its core), the grip's sleeve round the middle between bands, with a cord
 * and charm hanging from it, and the butt's piece below. Each piece takes its own material's surface ({@link StaffSurface}), one texel to
 * a model pixel.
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

    /** The width of the lit and shaded rim on a face, and the light of the rim, the face and the shaded edge. */
    private static final float RIM = 0.28f, LIT = 1f, FACE = 0.88f, SHADED = 0.62f;
    /** How far the glow round a shining core stands off it, and how strong it is. */
    private static final float HALO = 0.35f;
    private static final int HALO_ALPHA = 0x38;
    /** The cord: its size in texels, which is pixels, how far off the shaft's axis it hangs and the turn of its plane. */
    private static final float CORD_WIDE = 3f, CORD_LONG = 8f, CORD_OFF = 0.45f, CORD_TURN = 35f;

    /**
     * One piece to draw: what it is made of and the shape it is laid in.
     *
     * @param core the material of a focus's core, set in the frame of {@code material}; the same for a piece of one material.
     */
    private record Piece(ResourceLocation material, String form, ResourceLocation core, String coreForm, String variant, float length) {

        static Piece of(ResourceLocation material, String form, @Nullable GearBuild.Fill fill, String variant, float length) {
            ResourceLocation core = fill == null ? null : fill.materials().get("core");
            // shortcut: a fill carries one form, so the core is cut in the frame's form; fix when a fill records a form per material.
            return new Piece(material, form, core == null ? material : core, form, variant, length);
        }
    }

    /** Where the drawing goes: the vertices of one stack in one frame. */
    private record Brush(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (io.github.soundgoodizerfan.feedback.client.combat.StaffSpin.hides(stack, context))
            return;
        io.github.soundgoodizerfan.feedback.client.render.AttunedGlint.pass(buffers, stack.hasFoil(),
                source -> draw(stack, context, new Brush(pose, source, light, overlay)));
    }

    private static void draw(ItemStack stack, ItemDisplayContext context, Brush brush) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        GearBuild design = ModularStacks.build(stack);
        GearData data = GearData.known();
        for (var entry : data.types().entrySet()) {
            GearType type = entry.getValue();
            if (!type.behaviour().equals("staff"))
                continue;
            if (entry.getKey().equals(item)) {
                whole(brush, context, type, design);
                return;
            }
            for (var socket : type.sockets().entrySet()) {
                GearPart part = data.parts().get(Feedback.id(socket.getValue().wants().word()));
                if (part != null && part.item().equals(item.toString()) || part != null && part.item().equals(item.getPath())) {
                    loose(brush, context, type, socket.getKey(), stack.get(FModular.FILL.get()));
                    return;
                }
            }
        }
    }

    /** The piece the design has in the role named {@code name}; the type's default for a bare staff's required role, else null. */
    @Nullable
    private static Piece piece(GearType type, @Nullable GearBuild design, String name) {
        GearType.Socket socket = type.sockets().get(name);
        if (socket == null)
            return null;
        GearData data = GearData.known();
        if (design == null) {
            ResourceLocation material = defaultOf(type, name);
            return material == null || socket.optional() ? null : Piece.of(material, "", null, "", LENGTH_NOMINAL);
        }
        GearBuild.Fill part = design.fill(name);
        if (part == null)
            return null;
        var view = GearBake.View.of(part, data);
        float length = name.equals("rod") && view != null ? view.axis("length") : LENGTH_NOMINAL;
        return Piece.of(GearBake.main(part, data), part.form(), part, part.variant(), length);
    }

    /** The material a bare staff's socket is drawn in: the type's {@code carry.defaults}. */
    @Nullable
    private static ResourceLocation defaultOf(GearType type, String socket) {
        var defaults = type.carried().has("defaults") ? type.carried().getAsJsonObject("defaults") : null;
        return defaults == null || !defaults.has(socket) ? null : ResourceLocation.parse(defaults.get(socket).getAsString());
    }

    private static void whole(Brush b, ItemDisplayContext context, GearType type, @Nullable GearBuild design) {
        Piece rod = piece(type, design, "rod"), grip = piece(type, design, "grip"), top = piece(type, design, "focus"), foot = piece(type, design, "butt");
        if (rod == null)
            return;
        float shaft = SHAFT_BASE + rod.length() * SHAFT_PER_CM, low = MIDDLE - shaft / 2, high = MIDDLE + shaft / 2;
        // Either end takes either piece: a focus stands off its end, a butt caps it.
        boolean topFocus = top != null && MagicGear.isFocus(design.fill("focus"), GearData.known()),
                footFocus = foot != null && MagicGear.isFocus(design.fill("butt"), GearData.known());
        float lowest = low - (footFocus ? headHeight(foot.variant()) : buttDepth(foot)),
                highest = top == null ? high : high + (topFocus ? headHeight(top.variant()) : buttDepth(top));
        if (SEEN.add("staff " + context + " " + rod + top + topFocus + grip + foot + footFocus))
            Feedback.LOGGER.info("[staff] draw in {}: shaft {} px, y {} to {}, rod {}, top {} (focus {}), grip {}, bottom {} (focus {})", context, shaft,
                    lowest, highest, rod, top, topFocus, grip, foot, footFocus);
        b.pose().pushPose();
        if (context == ItemDisplayContext.GUI)
            fit(b.pose(), lowest, highest, SLOT_LENGTH, 1f);
        PartTrace.part("rod");
        shaft(b, rod, low, high);
        if (grip != null) {
            PartTrace.part("grip");
            float from = Math.max(low + 1, -1), to = Math.min(high - 2, 9);
            box(b, surface(grip, Tile.GRIP), 7.2f, from, 7.2f, 8.8f, to, 8.8f);
            // Bands at both ends of the grip and under the head, in a butt's metal, else a focus frame's.
            Piece fitting = foot != null && !footFocus ? foot : top != null ? top : foot != null ? foot : rod;
            for (float y : new float[]{from - 0.6f, to, high - 1.2f})
                box(b, surface(fitting, Tile.FITTING), 7.1f, y, 7.1f, 8.9f, y + 0.6f, 8.9f);
            cord(b, grip, topFocus ? top : footFocus ? foot : grip, to);
        }
        PartTrace.part("focus");
        if (topFocus)
            head(b, top, high);
        else if (top != null) {
            turned(b, high);
            butt(b, top, high);
            b.pose().popPose();
        }
        PartTrace.part(foot != null ? "butt" : "rod");
        if (footFocus) {
            turned(b, low);
            head(b, foot, low);
            b.pose().popPose();
        } else if (foot != null)
            butt(b, foot, low);
        else
            box(b, surface(rod, Tile.ROD), 7, low - 1, 7, 9, low, 9);
        PartTrace.part(null);
        b.pose().popPose();
    }

    /** Pushes a frame turned end over end about the shaft's axis at height {@code y}: what is made for one end, drawn on the other. The caller pops it. */
    private static void turned(Brush b, float y) {
        b.pose().pushPose();
        b.pose().translate(8 * PX, y * PX, 8 * PX);
        b.pose().mulPose(Axis.XP.rotationDegrees(180));
        b.pose().translate(-8 * PX, -y * PX, -8 * PX);
    }

    /** A cord hanging from the grip's top band at height {@code y}, with a charm of the focus's core on it: two flat cut-outs. */
    private static void cord(Brush b, Piece grip, Piece charm, float y) {
        around(b, 0, CORD_TURN);
        float[] from = {CORD_OFF, y - CORD_LONG, 0}, to = {CORD_OFF + CORD_WIDE, y, 0};
        for (StaffSurface.Surface s : new StaffSurface.Surface[]{surface(grip, Tile.CORD),
                StaffSurface.of(charm.core(), charm.coreForm(), Tile.CHARM)}) {
            VertexConsumer out = vertices(b, RenderType.entityCutoutNoCull(s.texture()));
            quad(b, out, from, to, 2, 0, 1, 0f, 1, new float[]{0, 0}, 0xFFFFFFFF, b.light());
        }
        b.pose().popPose();
    }

    /** A rod, focus or butt on its own, set about the shaft's middle so it sits where a staff would. */
    private static void loose(Brush b, ItemDisplayContext context, GearType type, String name, @Nullable GearBuild.Fill made) {
        ResourceLocation material = made != null ? GearBake.main(made, GearData.known()) : defaultOf(type, name);
        if (material == null)
            return;
        float length = made == null ? LENGTH_NOMINAL : made.axes().getOrDefault("length", LENGTH_NOMINAL);
        Piece piece = Piece.of(material, made == null ? "" : made.form(), made,
                made == null ? "" : made.variant(), length);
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

    private static StaffSurface.Surface surface(Piece piece, Tile tile) {
        return StaffSurface.of(piece.material(), piece.form(), tile);
    }

    private static void shaft(Brush b, Piece rod, float low, float high) {
        box(b, surface(rod, Tile.ROD), 7.5f, low, 7.5f, 8.5f, high, 8.5f);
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

    /** The focus's head, standing on the shaft tip at height {@code y}: a frame, and the core it holds. */
    private static void head(Brush b, Piece focus, float y) {
        StaffSurface.Surface s = surface(focus, Tile.FITTING), core = StaffSurface.of(focus.core(), focus.coreForm(), Tile.FOCUS);
        switch (focus.variant()) {
            case "cage_head" -> {
                box(b, s, 6.5f, y, 6.5f, 9.5f, y + 1, 9.5f);
                for (float x : new float[]{6.5f, 9.1f})
                    for (float z : new float[]{6.5f, 9.1f})
                        box(b, s, x, y + 1, z, x + 0.4f, y + 5, z + 0.4f);
                core(b, core, 7.25f, y + 2, 7.25f, 8.75f, y + 4, 8.75f);
                box(b, s, 6.5f, y + 5, 6.5f, 9.5f, y + 6, 9.5f);
            }
            case "braced_head" -> {
                box(b, s, 7, y, 7, 9, y + 1, 9);
                core(b, core, 7.2f, y + 1, 7.2f, 8.8f, y + 6, 8.8f);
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
                core(b, core, 7.2f, y + 2, 7.2f, 8.8f, y + 3.6f, 8.8f);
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
                core(b, core, 7.5f, y + 1.5f, 7.5f, 8.5f, y + 3, 8.5f);
                for (int fin = 0; fin < 3; fin++) {
                    around(b, y, fin * 120);
                    box(b, core, 0, 1, -0.2f, 2.8f, 5.5f, 0.2f, core.lit() ? LightTexture.FULL_BRIGHT : b.light());
                    b.pose().popPose();
                }
            }
            default -> {
                box(b, s, 7, y - 1, 7, 9, y, 9);
                core(b, core, 6.5f, y, 6.5f, 9.5f, y + 3, 9.5f);
                // Caps of the frame on the block's eight corners.
                for (float x : new float[]{6.4f, 9f})
                    for (float z : new float[]{6.4f, 9f})
                        for (float low : new float[]{y - 0.05f, y + 2.45f})
                            box(b, s, x, low, z, x + 0.6f, low + 0.6f, z + 0.6f);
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
        StaffSurface.Surface s = surface(butt, Tile.FITTING);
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
        box(b, s, x0, y0, z0, x1, y1, z1, b.light());
    }

    /** A focus's core: where its stuff shines it is drawn at full light inside a faint glow. */
    private static void core(Brush b, StaffSurface.Surface s, float x0, float y0, float z0, float x1, float y1, float z1) {
        box(b, s, x0, y0, z0, x1, y1, z1, s.lit() ? LightTexture.FULL_BRIGHT : b.light());
        if (!s.lit())
            return;
        VertexConsumer out = vertices(b, RenderType.entityTranslucentEmissive(s.texture()));
        float[] from = {x0 - HALO, y0 - HALO, z0 - HALO}, to = {x1 + HALO, y1 + HALO, z1 + HALO};
        for (int axis = 0; axis < 3; axis++) {
            int u = axis == 0 ? 2 : 0, v = axis == 1 ? 2 : 1;
            for (int sign : new int[]{-1, 1})
                quad(b, out, from, to, axis, u, v, sign < 0 ? from[axis] : to[axis], sign, new float[]{0, 0},
                        HALO_ALPHA << 24 | 0xFFFFFF, LightTexture.FULL_BRIGHT);
        }
    }

    private static void box(Brush b, StaffSurface.Surface s, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        VertexConsumer out = vertices(b,
                s.translucent() ? RenderType.entityTranslucent(s.texture()) : RenderType.entityCutoutNoCull(s.texture()));
        float[] from = {x0, y0, z0}, to = {x1, y1, z1};
        for (int axis = 0; axis < 3; axis++) {
            // The two axes a face spans: upright faces run their texture up the y axis, so a grain follows the shaft.
            int u = axis == 0 ? 2 : 0, v = axis == 1 ? 2 : 1;
            face(b, out, from, to, axis, u, v, from[axis], -1, light);
            face(b, out, from, to, axis, u, v, to[axis], 1, light);
        }
    }

    private static VertexConsumer vertices(Brush b, RenderType kind) {
        return b.buffers().getBuffer(kind);
    }

    /** One face of a box: cut where it runs past the texture, and along a thin rim lit at the top and left, shaded at the bottom and right. */
    private static void face(Brush b, VertexConsumer out, float[] from, float[] to, int axis, int u, int v, float at, int sign, int light) {
        // Whether the low end of u is on the viewer's left, looking at this face from outside.
        boolean lowLeft = axis == 2 ? sign > 0 : axis == 0 && sign < 0;
        for (float a = from[u]; a < to[u] - 1.0e-3f; a += 16) {
            float width = Math.min(16, to[u] - a);
            for (float c = from[v]; c < to[v] - 1.0e-3f; c += 16) {
                float height = Math.min(16, to[v] - c);
                float u0 = start(a, width), v0 = start(c, height);
                float[] us = cuts(a, a + width, from[u], to[u]), vs = cuts(c, c + height, from[v], to[v]);
                for (int i = 0; i + 1 < us.length; i++)
                    for (int j = 0; j + 1 < vs.length; j++) {
                        float midU = (us[i] + us[i + 1]) / 2, midV = (vs[j] + vs[j + 1]) / 2;
                        boolean rimU = to[u] - from[u] > 0.9f, rimV = to[v] - from[v] > 0.9f;
                        boolean lowU = rimU && midU < from[u] + RIM, highU = rimU && midU > to[u] - RIM;
                        boolean top = rimV && midV > to[v] - RIM, bottom = rimV && midV < from[v] + RIM;
                        float shade = top || (lowLeft ? lowU : highU) ? LIT : bottom || lowU || highU ? SHADED : FACE;
                        int grey = Math.round(255 * shade);
                        float[] lo = new float[3], hi = new float[3];
                        lo[u] = us[i];
                        hi[u] = us[i + 1];
                        lo[v] = vs[j];
                        hi[v] = vs[j + 1];
                        quad(b, out, lo, hi, axis, u, v, at, sign, new float[]{u0 + us[i] - a, v0 + c + height - vs[j + 1]},
                                0xFF000000 | grey * 0x010101, light);
                    }
            }
        }
    }

    /** The stretch {@code a} to {@code z} of a face spanning {@code from} to {@code to}, split at the inner edges of the face's rim. */
    private static float[] cuts(float a, float z, float from, float to) {
        float[] out = new float[4];
        int n = 0;
        out[n++] = a;
        if (to - from > 0.9f)
            for (float cut : new float[]{from + RIM, to - RIM})
                if (cut > a && cut < z)
                    out[n++] = cut;
        out[n++] = z;
        return java.util.Arrays.copyOf(out, n);
    }

    /** A rectangle across axes {@code u} and {@code v} at {@code at} on {@code axis}; {@code uv} is the texel at its low-u, high-v corner. */
    private static void quad(Brush b, VertexConsumer out, float[] lo, float[] hi, int axis, int u, int v, float at, int sign, float[] uv,
                             int colour, int light) {
        PoseStack.Pose pose = b.pose().last();
        float nx = axis == 0 ? sign : 0, ny = axis == 1 ? sign : 0, nz = axis == 2 ? sign : 0;
        for (int[] corner : new int[][]{{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
            float[] p = new float[3];
            p[axis] = at;
            p[u] = corner[0] == 0 ? lo[u] : hi[u];
            p[v] = corner[1] == 0 ? lo[v] : hi[v];
            out.addVertex(pose, p[0] * PX, p[1] * PX, p[2] * PX).setColor(colour)
                    .setUv((uv[0] + p[u] - lo[u]) * PX, (uv[1] + hi[v] - p[v]) * PX)
                    .setOverlay(b.overlay()).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    /** Where in the texture a stretch of {@code span} pixels starting at {@code at} begins: by its place, never running off the edge. */
    private static float start(float at, float span) {
        return Math.min(Math.floorMod((int) Math.floor(at), 16), 16 - span);
    }
}
