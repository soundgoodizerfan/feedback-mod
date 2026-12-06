// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * The worn look of a modular curio: a few boxes on the limbs of the humanoid model, shaped by the type, the main
 * part's variant and its axes, each tinted by the material of the part it shows. Head things sit outside a helmet,
 * body things outside a chestplate and its belts, wrist things outside a cuff; a type with two slots takes the left
 * side for the first and the right for the second. Placeholder boxes on the shared grey plate sprite.
 */
final class ModularCurioRenderer implements ICurioRenderer {

    private static final ResourceLocation TEXTURE = Feedback.id("textures/item/form/plate.png");

    private enum Limb { HEAD, BODY, LEFT_ARM, RIGHT_ARM }

    /** One box on a limb, in that limb's model pixels, showing the part of {@code role}. */
    private record Box(Limb limb, String role, float x, float y, float z, float w, float h, float d) {}

    private final Map<Box, ModelPart> baked = new HashMap<>();

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
            RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> m))
            return;
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null)
            return;
        if (CurioGeo.draws(design.type())) {
            CurioGeo.render(design, type, slot.entity(), m, pose, buffer, light);
            return;
        }
        for (Box box : boxes(design, type, slot.index() % 2 == 0)) {
            ModularDesign.Part part = design.part(box.role());
            if (part == null)
                continue;
            ModelPart limb = switch (box.limb()) {
                case HEAD -> m.head;
                case BODY -> m.body;
                case LEFT_ARM -> m.leftArm;
                case RIGHT_ARM -> m.rightArm;
            };
            pose.pushPose();
            limb.translateAndRotate(pose);
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            baked.computeIfAbsent(box, ModularCurioRenderer::bake).render(pose, vc, light, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | MaterialColors.of(part.material()));
            pose.popPose();
        }
    }

    private static ModelPart bake(Box b) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("p", CubeListBuilder.create().texOffs(0, 0).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d()), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("p");
    }

    private static List<Box> boxes(ModularDesign design, ModularType type, boolean first) {
        List<Box> out = new ArrayList<>();
        String key = type.primary();
        ModularDesign.Part main = design.part(key);
        ModularType.Role role = type.roles().get(key);
        if (main == null || role == null)
            return out;
        String shape = role.variant(main).map(ModularType.Variant::name).orElse("");
        Limb arm = first ? Limb.LEFT_ARM : Limb.RIGHT_ARM;
        // the arm box runs from x -1 (left) or -3 (right), four wide; wrist things clear a cuff by a pixel and a bit
        float ax = first ? -2.3f : -4.3f;
        switch (design.type().getPath()) {
            case "waist_belt" -> {
                float h = Math.max(0.8f, role.axis(main, "band_width") / 4f);
                ring(out, Limb.BODY, key, -5f, 10.5f - h / 2f, -3.2f, 10f, h, 6.4f);
                out.add(new Box(Limb.BODY, "K", -1.2f, 9.6f, -3.7f, 2.4f, 1.8f, 0.5f));
                float tail = role.axis(main, "tail") / 8f;
                if (tail > 0f || shape.equals("knotted_sash"))
                    out.add(new Box(Limb.BODY, key, 2f, 11f, -3.5f, 1.2f, Math.max(2f, tail), 0.3f));
                if (shape.equals("double_band"))
                    ring(out, Limb.BODY, key, -5.1f, 8.2f, -3.3f, 10.2f, 0.8f, 6.6f);
            }
            case "bracer" -> {
                float h = shape.equals("cuff") ? 3f : role.axis(main, "bracer_length") / 3f;
                float flare = role.axis(main, "flare") / 4f;
                if (shape.equals("splinted"))
                    for (int i = 0; i < 4; i++)
                        out.add(new Box(arm, key, ax + (i % 2) * 5.6f, 9f - h, -2.4f + (i / 2) * 3.8f, 1f, h, 1f));
                else
                    ring(out, arm, key, ax, 9f - h, -3.2f, 6.6f, h, 6.4f);
                if (flare > 0f)
                    ring(out, arm, key, ax - flare, 9f - h, -3.2f - flare, 6.6f + 2 * flare, 0.8f, 6.4f + 2 * flare);
                ring(out, arm, "T", ax - 0.1f, 8f, -3.3f, 6.8f, 0.6f, 6.6f);
            }
            case "back_plate" -> {
                float t = Math.max(0.4f, role.axis(main, "thickness") / 8f);
                float w = role.axis(main, "span") / 4.5f;
                switch (shape) {
                    case "kite_slab" -> {
                        out.add(new Box(Limb.BODY, key, -w / 2f, 1f, 3.3f, w, 5f, t));
                        out.add(new Box(Limb.BODY, key, -w / 4f, 6f, 3.3f, w / 2f, 4f, t));
                    }
                    case "segmented_slab" -> {
                        for (int i = 0; i < 4; i++)
                            out.add(new Box(Limb.BODY, key, -w / 2f, 1f + i * 2.4f, 3.3f + (i % 2) * 0.2f, w, 2.2f, t));
                    }
                    case "spine_slab" -> out.add(new Box(Limb.BODY, key, -1.2f, 0.5f, 3.3f, 2.4f, 11f, t));
                    default -> out.add(new Box(Limb.BODY, key, -w / 2f, 5f - w / 2f, 3.3f, w, w, t));
                }
                out.add(new Box(Limb.BODY, "H", -3.5f, 0f, -3.1f, 1f, 8f, 0.2f));
                out.add(new Box(Limb.BODY, "H", 2.5f, 0f, -3.1f, 1f, 8f, 0.2f));
            }
            case "cloak" -> {
                float len = role.axis(main, "cloak_length") / 5.5f;
                float w = 6f + role.axis(main, "flare") / 24f;
                switch (shape) {
                    case "full_cloak" -> {
                        out.add(new Box(Limb.BODY, key, -w / 2f, -0.3f, 3.6f, w, len, 0.5f));
                        out.add(new Box(Limb.BODY, key, -w / 2f - 0.5f, -0.3f, -1f, 0.5f, len, 4.6f));
                        out.add(new Box(Limb.BODY, key, w / 2f, -0.3f, -1f, 0.5f, len, 4.6f));
                    }
                    case "half_cape" -> out.add(new Box(Limb.BODY, key, 0f, -0.3f, 3.6f, w / 2f, len * 0.7f, 0.5f));
                    case "split_cape" -> {
                        out.add(new Box(Limb.BODY, key, -w / 2f, -0.3f, 3.6f, w / 2f - 0.5f, len, 0.5f));
                        out.add(new Box(Limb.BODY, key, 0.5f, -0.3f, 3.6f, w / 2f - 0.5f, len, 0.5f));
                    }
                    case "ragged_cape" -> {
                        for (int i = 0; i < 4; i++)
                            out.add(new Box(Limb.BODY, key, -w / 2f + i * w / 4f, -0.3f, 3.6f, w / 4f, len * (i % 2 == 0 ? 1f : 0.75f), 0.5f));
                    }
                    default -> out.add(new Box(Limb.BODY, key, -w / 2f, -0.3f, 3.6f, w, len, 0.5f));
                }
                out.add(new Box(Limb.BODY, "K", -4f, -0.2f, -3.5f, 1.5f, 1.5f, 0.6f));
                out.add(new Box(Limb.BODY, "K", 2.5f, -0.2f, -3.5f, 1.5f, 1.5f, 0.6f));
            }
            case "scarf" -> {
                float len = role.axis(main, "scarf_length") / 20f;
                ring(out, Limb.BODY, key, -4.8f, -1f, -3.4f, 9.6f, 2f, 6.8f);
                switch (shape) {
                    case "neckerchief" -> out.add(new Box(Limb.BODY, key, -2f, 1f, -3.6f, 4f, 2.5f, 0.3f));
                    case "long_scarf" -> out.add(new Box(Limb.BODY, key, 1f, 0f, 3.5f, 2.5f, len, 0.4f));
                    case "fringed_scarf" -> {
                        out.add(new Box(Limb.BODY, key, -3f, 1f, -3.6f, 2f, len / 2f, 0.3f));
                        out.add(new Box(Limb.BODY, key, 1f, 1f, -3.6f, 2f, len / 2f, 0.3f));
                    }
                    default -> out.add(new Box(Limb.BODY, key, 0.5f, 1f, -3.6f, 2.2f, len / 3f, 0.3f));
                }
            }
            case "spectacles" -> {
                if (shape.equals("visor_band"))
                    out.add(new Box(Limb.HEAD, "L", -4.4f, -5f, -5.4f, 8.8f, 1.6f, 0.3f));
                else {
                    out.add(new Box(Limb.HEAD, "L", 0.6f, -5f, -5.4f, 2.4f, 1.8f, 0.3f));
                    if (!shape.equals("monocle"))
                        out.add(new Box(Limb.HEAD, "L", -3f, -5f, -5.4f, 2.4f, 1.8f, 0.3f));
                }
                out.add(new Box(Limb.HEAD, key, -4.9f, -4.6f, -5.2f, 9.8f, 0.4f, 0.2f));
                if (shape.equals("pair_frame") || shape.isEmpty()) {
                    out.add(new Box(Limb.HEAD, key, -5.1f, -4.6f, -5.2f, 0.2f, 0.4f, 6f));
                    out.add(new Box(Limb.HEAD, key, 4.9f, -4.6f, -5.2f, 0.2f, 0.4f, 6f));
                }
            }
            case "quiver" -> {
                float room = 1.8f + role.axis(main, "quiver_capacity") / 4f;
                switch (shape) {
                    case "hip_bag" -> out.add(new Box(Limb.BODY, key, -room / 2f, 8f, 3.4f, room, 4f, 2.2f));
                    case "bolt_box" -> out.add(new Box(Limb.BODY, key, -room / 2f - 0.5f, 3f, 3.4f, room + 1f, 5f, room));
                    default -> {
                        out.add(new Box(Limb.BODY, key, -3.5f, 1f, 3.4f, room, 9f, room));
                        out.add(new Box(Limb.BODY, "T", -3.5f, -0.5f, 3.6f, 0.5f, 1.5f, 0.5f));
                    }
                }
                out.add(new Box(Limb.BODY, "T", 2.5f, 0f, -3.15f, 1f, 9f, 0.2f));
            }
            case "instrument" -> {
                ring(out, arm, "B", ax, 8f, -3.2f, 6.6f, 0.6f, 6.4f);
                float x = first ? 4.3f : -5.3f;
                out.add(new Box(arm, key, x, 6.8f, -1.4f, 1f, 2.8f, 2.8f));
                out.add(new Box(arm, "D", first ? 5.3f : -5.5f, 7.4f, -0.8f, 0.2f, 1.6f, 1.6f));
            }
            case "pendant" -> {
                float drop = 3f;
                var chain = type.roles().get("C");
                ModularDesign.Part c = design.part("C");
                if (chain != null && c != null)
                    drop = chain.axis(c, "chain_length") / 15f;
                if (shape.equals("torc"))
                    ring(out, Limb.BODY, key, -4.7f, -0.6f, -3.3f, 9.4f, 0.9f, 6.6f);
                else {
                    out.add(new Box(Limb.BODY, "C", -2f, 0f, -3.45f, 0.4f, drop, 0.2f));
                    out.add(new Box(Limb.BODY, "C", 1.6f, 0f, -3.45f, 0.4f, drop, 0.2f));
                    float size = shape.equals("medallion") ? 3.2f : 2f;
                    out.add(new Box(Limb.BODY, key, -size / 2f, drop - 0.2f, -3.6f, size, size, 0.4f));
                }
                stone(out, design, type, "G", Limb.BODY, 0f, (shape.equals("torc") ? 0f : drop + 0.8f), -3.9f);
            }
            case "circlet" -> {
                float h = Math.max(0.6f, role.axis(main, "crown_height") / 3f);
                int points = Math.round(role.axis(main, "points"));
                float y = shape.equals("floating_halo") ? -12f : -7.4f;
                ring(out, Limb.HEAD, key, -5.1f, y, -5.1f, 10.2f, 0.8f, 10.2f);
                if (shape.equals("tiara"))
                    out.add(new Box(Limb.HEAD, key, -1.5f, y - h, -5.1f, 3f, h, 0.4f));
                if (shape.equals("pointed_crown") || shape.equals("laurel"))
                    for (int i = 0; i < points; i++) {
                        double a = 2 * Math.PI * i / points;
                        float px = (float) Math.sin(a) * 4.6f, pz = (float) -Math.cos(a) * 4.6f;
                        out.add(new Box(Limb.HEAD, key, px - 0.5f, y - h, pz - 0.5f, 1f, h, 1f));
                    }
                stone(out, design, type, "G", Limb.HEAD, 0f, y + 0.4f, -5.4f);
            }
            case "mask" -> {
                if (shape.equals("bandana")) {
                    // Below the eyes only: a flap over nose and mouth, its point under the chin, tied round and knotted behind.
                    out.add(new Box(Limb.HEAD, key, -4.2f, -3f, -4.5f, 8.4f, 3f, 0.3f));
                    out.add(new Box(Limb.HEAD, key, -2f, 0f, -4.5f, 4f, 1.2f, 0.3f));
                    ring(out, Limb.HEAD, "T", -4.25f, -3f, -4.25f, 8.5f, 0.5f, 8.5f);
                    out.add(new Box(Limb.HEAD, "T", -1f, -3.3f, 4.25f, 2f, 1.5f, 0.8f));
                    out.add(new Box(Limb.HEAD, "P", -2f, -1.6f, -4.7f, 4f, 0.5f, 0.15f));
                    break;
                }
                float h = 2f + role.axis(main, "coverage") / 100f * 6f;
                float top = shape.equals("half_mask") ? -6f : -h - 0.3f;
                out.add(new Box(Limb.HEAD, key, -4.2f, Math.min(top, -6f), -5.5f, 8.4f, shape.equals("half_mask") ? 3f : h, 0.4f));
                if (shape.equals("beaked_mask"))
                    out.add(new Box(Limb.HEAD, key, -1f, -4f, -8.5f, 2f, 2f, 3f));
                if (shape.equals("horned_mask")) {
                    out.add(new Box(Limb.HEAD, key, -4f, -10f, -5.5f, 1.2f, 3f, 1f));
                    out.add(new Box(Limb.HEAD, key, 2.8f, -10f, -5.5f, 1.2f, 3f, 1f));
                }
                ring(out, Limb.HEAD, "T", -5.05f, -4.5f, -5.05f, 10.1f, 0.4f, 10.1f);
                out.add(new Box(Limb.HEAD, "P", -3f, -4.6f, -5.7f, 1.5f, 0.5f, 0.15f));
                out.add(new Box(Limb.HEAD, "P", 1.5f, -4.6f, -5.7f, 1.5f, 0.5f, 0.15f));
            }
            case "ring" -> {
                float w = Math.max(0.3f, role.axis(main, "ring_width") / 8f);
                float x = first ? 3.1f : -3.5f;
                out.add(new Box(arm, key, x, 8.8f, -1.9f, 0.4f, w, 1.2f));
                stone(out, design, type, "G", arm, first ? 3.7f : -3.7f, 9f, -1.3f);
            }
            case "bangle" -> {
                float t = Math.max(0.4f, role.axis(main, "thickness") / 7f);
                ring(out, arm, key, ax, 7.4f, -3.2f, 6.6f, shape.equals("hinged_cuff") ? t + 1f : t, 6.4f);
                stone(out, design, type, "G", arm, first ? 4.5f : -4.5f, 7.6f, 0f);
            }
            case "bead_strand" -> {
                ring(out, arm, "R", ax + 0.2f, 8.4f, -3f, 6.2f, 0.3f, 6f);
                String[] beads = {"V", "W", "X", "Y", "Z"};
                for (int i = 0; i < beads.length; i++)
                    out.add(new Box(arm, beads[i], first ? 3.9f : -5.1f, 8f, -2.8f + i * 1.15f, 1.1f, 1.1f, 1.1f));
                out.add(new Box(arm, key, ax + 2.8f, 8f, -3.5f, 1f, 1f, 0.5f));
            }
            case "charm" -> {
                float size = 1f + role.axis(main, "stone_size") / 20f;
                float x = first ? 3f : -3f;
                out.add(new Box(Limb.BODY, "C", x, 10.5f, -3.5f, 0.3f, 2f, 0.2f));
                out.add(new Box(Limb.BODY, key, x - size / 2f, 12.3f, -3.8f, size, shape.equals("fang") ? size * 1.8f : size, 0.6f));
            }
            case "head_ornament" -> {
                float len = role.axis(main, "crest_length") / 2.5f;
                float out2 = role.axis(main, "spread") / 20f;
                float curl = role.axis(main, "curl") / 4f;
                switch (shape) {
                    case "animal_ears" -> pair(out, key, 2f + out2 / 2f, -8.2f, -1f, 2.4f, 3f, 1f);
                    case "antlers" -> {
                        pair(out, key, 2f + out2, -5.2f - len, -0.5f, 0.8f, len, 0.8f);
                        pair(out, key, 3f + out2, -5.2f - len * 0.7f, -0.5f, len * 0.5f, 0.8f, 0.8f);
                    }
                    case "feather_crest" -> {
                        for (int i = 0; i < 4; i++)
                            out.add(new Box(Limb.HEAD, key, -0.5f, -8.8f - len * (1f - i * 0.15f), -3f + i * 2f, 1f, len * (1f - i * 0.15f), 1.5f));
                    }
                    case "ribbon" -> {
                        out.add(new Box(Limb.HEAD, key, -4f - out2, -10.5f, 0f, 8f + 2 * out2, 1.8f, 0.6f));
                        out.add(new Box(Limb.HEAD, key, -1f, -10f, 0.1f, 2f, 1.2f, 1f));
                    }
                    case "flower_pin" -> out.add(new Box(Limb.HEAD, key, 4.8f, -7f, -3f, 1.2f, 2.4f, 2.4f));
                    default -> {
                        pair(out, key, 2.2f + out2 / 2f, -5.2f - len, -2f, 1.4f, len, 1.4f);
                        if (curl > 0f)
                            pair(out, key, 2.2f + out2 / 2f, -5.2f - len, -2f - curl, 1.2f, 1.2f, curl);
                    }
                }
            }
            case "back_ornament" -> {
                float span = role.axis(main, "span") / 6f;
                float len = role.axis(main, "ornament_length") / 6f;
                String cover = design.part("C") != null ? "C" : key;
                switch (shape) {
                    case "wing_frame" -> {
                        out.add(new Box(Limb.BODY, key, -span - 1f, 1f, 3.8f, span, 0.8f, 0.8f));
                        out.add(new Box(Limb.BODY, key, 1f, 1f, 3.8f, span, 0.8f, 0.8f));
                        out.add(new Box(Limb.BODY, cover, -span - 1f, 1.8f, 4f, span * 0.9f, len / 2f, 0.4f));
                        out.add(new Box(Limb.BODY, cover, 1f + span * 0.1f, 1.8f, 4f, span * 0.9f, len / 2f, 0.4f));
                    }
                    case "tail" -> {
                        out.add(new Box(Limb.BODY, key, -0.6f, 10f, 3f, 1.2f, 1.2f, len / 2f));
                        out.add(new Box(Limb.BODY, cover, -1f, 10f - len / 4f, 3f + len / 2f, 2f, len / 4f + 1.2f, 2f));
                    }
                    case "back_ring" -> ring(out, Limb.BODY, key, -span / 2f, -4f, 4f, span, 0.8f, 0.8f);
                    default -> {
                        out.add(new Box(Limb.BODY, key, -0.4f, 8f - len, 3.6f, 0.8f, len, 0.8f));
                        out.add(new Box(Limb.BODY, key, -span / 2f, 8f - len, 3.6f, span, 0.6f, 0.6f));
                        out.add(new Box(Limb.BODY, cover, -span / 2f, 8.6f - len, 3.9f, span, len * 0.6f, 0.3f));
                    }
                }
            }
            default -> { }
        }
        // the accent edges the top of the first box in its own material
        if (!out.isEmpty() && design.part("A") != null) {
            Box b = out.get(0);
            out.add(new Box(b.limb(), "A", b.x() - 0.1f, b.y() - 0.1f, b.z() - 0.1f, b.w() + 0.2f, 0.35f, b.d() + 0.2f));
        }
        return out;
    }

    /** A hollow band: front, back and the two sides, {@code h} high, round the rectangle given. */
    private static void ring(List<Box> out, Limb limb, String role, float x, float y, float z, float w, float h, float d) {
        float t = 0.35f;
        out.add(new Box(limb, role, x, y, z, w, h, t));
        out.add(new Box(limb, role, x, y, z + d - t, w, h, t));
        out.add(new Box(limb, role, x, y, z + t, t, h, d - 2 * t));
        out.add(new Box(limb, role, x + w - t, y, z + t, t, h, d - 2 * t));
    }

    /** A set stone centred on a point, sized by its size axis; nothing when the role is empty. */
    private static void stone(List<Box> out, ModularDesign design, ModularType type, String key, Limb limb, float x, float y, float z) {
        ModularDesign.Part p = design.part(key);
        ModularType.Role r = type.roles().get(key);
        if (p == null || r == null)
            return;
        float s = Math.max(0.5f, 0.4f + r.axis(p, "stone_size") / 10f);
        out.add(new Box(limb, key, x - s / 2f, y - s / 2f, z - 0.25f, s, s, 0.5f));
    }

    /** The same box on both sides of the head: {@code x} is how far out its inner edge sits. */
    private static void pair(List<Box> out, String role, float x, float y, float z, float w, float h, float d) {
        out.add(new Box(Limb.HEAD, role, x, y, z, w, h, d));
        out.add(new Box(Limb.HEAD, role, -x - w, y, z, w, h, d));
    }
}
