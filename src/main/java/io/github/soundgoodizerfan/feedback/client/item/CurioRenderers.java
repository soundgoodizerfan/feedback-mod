// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.function.Supplier;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Worn combat gear and gloves on the body, placeholder boxes: a bracer on the left forearm, a sash round the waist, the back piece on the back,
 * gloves on both hands. A skinned bracer is not a box: it shows its skin's arm on the left arm ({@link Bracer}, and {@link FirstPerson}
 * for the wearer's own view). Each box is one cube riding a limb of the humanoid model, so it follows
 * sneaking and swings, drawn in the shared grey plate sprite and tinted by the gear's shell material
 * ({@link MaterialColors}, as {@link FormTint} does for items). A non-humanoid wearer draws nothing.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CurioRenderers {

    private static final ResourceLocation TEXTURE = Feedback.id("textures/item/form/plate.png");
    private static final int LEATHER = 0x8F6B3C;

    private CurioRenderers() {
    }

    private static final ResourceLocation PACK_TEXTURE = Feedback.id("textures/entity/pack_worn.png");

    /** A cube on the 64x32 pack sheet: {@code u} picks the stitched-fabric half (0) or the seamed half (32). */
    private static ModelPart fbox(int u, float x, float y, float z, float w, float h, float d) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("p", CubeListBuilder.create().texOffs(u, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("p");
    }

    private static ModelPart box(float x, float y, float z, float w, float h, float d) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("p", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("p");
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (var curio : io.github.soundgoodizerfan.feedback.registry.FModular.CURIOS)
                reg(curio.get(), curio.getId().getPath().endsWith("bracer") ? Bracer::new : ModularCurioRenderer::new);
            reg(io.github.soundgoodizerfan.feedback.registry.FModular.GLOVE.get(), Gloves::new);
            reg(io.github.soundgoodizerfan.feedback.registry.FModular.EXO_GLOVES.get(), Gloves::new);
            reg(io.github.soundgoodizerfan.feedback.registry.FModular.RESPIRATOR.get(), Mask::new);
            reg(io.github.soundgoodizerfan.feedback.registry.FModular.BACKPACK.get(), Packs::new);
            reg(io.github.soundgoodizerfan.feedback.registry.FModular.SPELLBOOK.get(), WornBook::new);
        });
    }

    private static void reg(Item item, Supplier<ICurioRenderer> renderer) {
        CuriosRendererRegistry.register(item, renderer);
    }

    private enum Limb { LEFT_ARM, BODY }

    /** A modular bracer or exo bracer: a skinned one wears its skin's arm ({@link SkinLooks}), any other the boxes of its parts. */
    private static final class Bracer implements ICurioRenderer {
        private final ICurioRenderer boxes = new ModularCurioRenderer();

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
                RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            SkinLooks.Look look = SkinLooks.of(stack);
            if (look == null)
                boxes.render(stack, slot, pose, parent, buffer, light, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
            else if (parent.getModel() instanceof HumanoidModel<?> m)
                drawSkinArm(pose, buffer, m.leftArm, look);
        }
    }

    private static void draw(ModelPart box, ModelPart limb, PoseStack pose, MultiBufferSource buffer, int light, int rgb) {
        draw(box, limb, pose, buffer, light, rgb, TEXTURE);
    }

    private static void draw(ModelPart box, ModelPart limb, PoseStack pose, MultiBufferSource buffer, int light, int rgb, ResourceLocation texture) {
        pose.pushPose();
        limb.translateAndRotate(pose);
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        box.render(pose, vc, light, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
        pose.popPose();
    }

    private static ModelPart rightSheetArm, leftSheetArm;

    /**
     * Vanilla's 4x12x4 arm box for a skin's arm: the base grown 0.3 (off the player's own 0.25 sleeve, which z-fought at 0.25), the
     * outer layer grown 0.55, so it covers the wearer's own left arm and sleeve, slim arms included. A sheet painted for the right arm
     * is read at its right-arm UVs and mirrored; a left arm's box starts a pixel in from its pivot. Pivot is left at zero: the caller
     * rides it on the humanoid model's left arm.
     */
    private static ModelPart armBox(boolean mirrored) {
        if (rightSheetArm == null) {
            rightSheetArm = armBox(true, 40, 16, 40, 32);
            leftSheetArm = armBox(false, 32, 48, 48, 48);
        }
        return mirrored ? rightSheetArm : leftSheetArm;
    }

    private static ModelPart armBox(boolean mirror, int u, int v, int outerU, int outerV) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("p", CubeListBuilder.create()
                .texOffs(u, v).mirror(mirror).addBox(-1f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(0.3f))
                .texOffs(outerU, outerV).addBox(-1f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(0.55f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("p");
    }

    /** Draws a skin's arm in the current pose space, translucent (its sheet has clear pixels), full light, no tint. */
    private static void drawSkinArm(PoseStack pose, MultiBufferSource buffer, ModelPart limb, SkinLooks.Look look) {
        pose.pushPose();
        limb.translateAndRotate(pose);
        armBox(look.mirrored()).render(pose, buffer.getBuffer(RenderType.entityTranslucent(look.arm())), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        pose.popPose();
    }

    /** The look of the skinned bracer {@code who} wears in a curio slot, or null. */
    private static SkinLooks.Look worn(LivingEntity who) {
        return CuriosApi.getCuriosInventory(who).flatMap(inv -> inv.findFirstCurio(s -> SkinLooks.of(s) != null))
                .map(found -> SkinLooks.of(found.stack())).orElse(null);
    }

    /**
     * First person: the skin arm is drawn on the local player's left arm, posed as {@code PlayerRenderer.renderLeftHand} poses the
     * vanilla one. A skin that covers the arm cancels the bare-arm draw; one that does not leaves it to draw beneath. The event only
     * fires for the empty-hand arm, so a held item still renders by its own path.
     */
    @EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
    public static final class FirstPerson {
        @SubscribeEvent
        public static void onArm(RenderArmEvent event) {
            AbstractClientPlayer player = event.getPlayer();
            if (event.getArm() != HumanoidArm.LEFT || player != Minecraft.getInstance().player)
                return;
            SkinLooks.Look look = worn(player);
            if (look == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer r))
                return;
            PlayerModel<AbstractClientPlayer> model = r.getModel();
            model.attackTime = 0f;
            model.crouching = false;
            model.swimAmount = 0f;
            model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
            model.leftArm.xRot = 0f;
            drawSkinArm(event.getPoseStack(), event.getMultiBufferSource(), model.leftArm, look);
            if (look.coversArm())
                event.setCanceled(true);
        }
    }

    /**
     * First person while a playerAnimator clip is playing: the library renders the third-person model in
     * place of the vanilla hand (so {@link RenderArmEvent} never fires) and keeps only layers that are a
     * {@code PlayerItemInHandLayer}, which drops the curio renderer too. This layer is one such, so the skin
     * arm survives the filter; it draws nothing else, and nothing outside that pass (third person is
     * {@link Bracer}'s).
     */
    private static final class FirstPersonSkinLayer extends PlayerItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        FirstPersonSkinLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ItemInHandRenderer items) {
            super(parent, items);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!FirstPersonMode.isFirstPersonPass() || player != Minecraft.getInstance().player)
                return;
            SkinLooks.Look look = worn(player);
            if (look != null)
                drawSkinArm(pose, buffer, getParentModel().leftArm, look);
        }
    }

    @EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Layers {
        @SubscribeEvent
        static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (var skin : event.getSkins())
                if (event.getSkin(skin) instanceof PlayerRenderer r)
                    r.addLayer(new FirstPersonSkinLayer(r, event.getContext().getItemInHandRenderer()));
        }
    }

    /** Draws {@code stack}'s pack standing on the floor at the origin, its pocket towards +z, in a pose turned over as an entity's is. */
    public static void packOnGround(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        Packs.draw(stack, Packs.STILL, pose, buffer, light, true);
    }

    /** One cube of the worn pack: drawn in the colour of the material of {@code role}, scaled by {@code shade}. */
    private record Piece(ModelPart part, String role, float shade) {}

    /**
     * The pack on the back: a body sized by its slots with a lid, a front pocket, shoulder straps and a lining, plus whatever is
     * fitted: frame rods up the sides, a side holster, bottle loops, a bandolier across the chest, a folded pad underneath,
     * and a bedroll on top when one rides the lashing. Cubes are cached by shape and fittings; colours come from the materials.
     */
    private static final class Packs implements ICurioRenderer {
        /** A limb with no pose of its own, for a pack nobody wears. */
        private static final ModelPart STILL = new ModelPart(java.util.List.of(), java.util.Map.of());
        private static final java.util.Map<Integer, java.util.List<Piece>> CACHE = new java.util.HashMap<>();

        private static final String ROLES = "FHBAWRPCQXK";

        /** The socket a pack piece's role letter stands for. */
        private static String socket(String letter) {
            return switch (letter) {
                case "S" -> "shell";
                case "T" -> "strap";
                case "F" -> "pack_frame";
                case "H" -> "holster";
                case "B" -> "bottle_loops";
                case "A" -> "bandolier";
                case "W" -> "hip_belt";
                case "R" -> "lashing";
                case "P" -> "panel";
                case "C" -> "pad";
                case "Q" -> "buckle";
                case "X" -> "fire_patch";
                case "K" -> "lamp_bracket";
                default -> letter;
            };
        }

        private static java.util.List<Piece> build(int slots, int mask, boolean roll, boolean ground) {
            float w = slots <= 9 ? 4 : slots >= 27 ? 8 : 6, h = slots <= 9 ? 4 : slots >= 27 ? 10 : 7, d = slots <= 9 ? 2 : slots >= 27 ? 4 : 3;
            float x = -w / 2, y = slots <= 9 ? 6 : slots >= 27 ? 0 : 3;
            java.util.List<Piece> out = new java.util.ArrayList<>();
            out.add(new Piece(fbox(0, x, y, 2f, w, h, d), "S", 1f));
            out.add(new Piece(fbox(0, x - 0.3f, y - 0.5f, 1.8f, w + 0.6f, 2f, d + 0.4f), "S", 0.75f));
            out.add(new Piece(fbox(0, x + 1f, y + h * 0.45f, 2f + d, w - 2f, h * 0.4f, 0.8f), "S", 0.85f));
            if (ground) {
                // Off the body the straps lie flat against the back of the shell.
                out.add(new Piece(fbox(32, -w / 4 - 0.5f, y + 0.6f, 1.4f, 1f, h - 1f, 0.6f), "T", 1f));
                out.add(new Piece(fbox(32, w / 4 - 0.5f, y + 0.6f, 1.4f, 1f, h - 1f, 0.6f), "T", 1f));
            } else {
                out.add(new Piece(fbox(32, -3.2f, 0f, -2.4f, 1f, 7f, 0.6f), "T", 1f));
                out.add(new Piece(fbox(32, 2.2f, 0f, -2.4f, 1f, 7f, 0.6f), "T", 1f));
            }
            for (int i = 0; i < ROLES.length(); i++) {
                if ((mask & (1 << i)) == 0)
                    continue;
                String r = String.valueOf(ROLES.charAt(i));
                switch (r) {
                    case "F" -> {
                        out.add(new Piece(fbox(32, x - 0.8f, y - 1f, 2f, 0.6f, h + 2f, 0.6f), r, 1f));
                        out.add(new Piece(fbox(32, -x + 0.2f, y - 1f, 2f, 0.6f, h + 2f, 0.6f), r, 1f));
                    }
                    case "H" -> out.add(new Piece(fbox(32, -x, y + 1f, 2.2f, 1.2f, h - 1f, 1.6f), r, 0.8f));
                    case "B" -> {
                        for (int k = 0; k < 3; k++)
                            out.add(new Piece(fbox(32, x - 1.4f, y + 0.5f + k * (h / 3.2f), 2.4f, 1.2f, Math.max(1.2f, h / 4f), 1.2f), r, 0.9f));
                    }
                    case "A" -> out.add(new Piece(ground ? fbox(32, x - 0.2f, y + 1.7f, 1.9f + d, w + 0.4f, 1f, 0.5f)
                            : fbox(32, -4.2f, 3f, -2.7f, 8.4f, 1f, 0.5f), r, 0.9f));
                    case "W" -> out.add(new Piece(ground ? fbox(32, x - 0.4f, y + h - 1.6f, 1.55f, w + 0.8f, 1.2f, d + 0.9f)
                            : fbox(32, -4.3f, 10f, -2.5f, 8.6f, 1.2f, 5f), r, 0.8f));
                    case "P" -> out.add(new Piece(fbox(32, x + 0.5f, y + 0.5f, 1.7f, w - 1f, h - 1f, 0.4f), r, 1f));
                    case "Q" -> out.add(new Piece(ground ? fbox(32, -0.8f, y + h * 0.4f, 1.2f, 1.6f, 1.6f, 0.6f)
                            : fbox(32, -0.8f, 3.5f, -2.9f, 1.6f, 1.6f, 0.6f), r, 1.4f));
                    case "X" -> out.add(new Piece(fbox(32, -x - 0.2f, y + h - 3f, 2.4f, 0.5f, 2.5f, 2.5f), r, 1.2f));
                    case "K" -> {
                        out.add(new Piece(fbox(32, x + 0.5f, y - 1.2f, 2f + d, 1.2f, 1.2f, 1.2f), r, 0.8f));
                        out.add(new Piece(fbox(32, x + 0.7f, y - 3.4f, 2.2f + d, 0.8f, 2.2f, 0.8f), "K", 1.6f));
                    }
                    case "C" -> out.add(new Piece(fbox(32, x + 0.5f, y + h, 2.2f, w - 1f, 0.8f, d + 0.5f), r, 0.9f));
                    default -> { }
                }
            }
            if (roll)
                out.add(new Piece(fbox(32, x - 0.6f, y - 3.2f, 2.2f, w + 1.2f, 3f, 3f), "R", 1f));
            return out;
        }

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
                RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (parent.getModel() instanceof HumanoidModel<?> m)
                draw(stack, m.body, pose, buffer, light, false);
        }

        private static void draw(ItemStack stack, ModelPart limb, PoseStack pose, MultiBufferSource buffer, int light, boolean ground) {
            var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(stack);
            var figures =io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(stack);
            float slots = figures == null ? 18f : figures.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.SLOTS);
            int mask = 0;
            boolean roll = false;
            if (design != null) {
                for (int i = 0; i < Packs.ROLES.length(); i++)
                    if (design.fill(socket(String.valueOf(Packs.ROLES.charAt(i)))) != null)
                        mask |= 1 << i;
                roll = design.fill("lashing") != null
                        && stack.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER,
                                net.minecraft.world.item.component.ItemContainerContents.EMPTY).stream()
                                .anyMatch(s -> s.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularBed);
            }
            int key = (slots <= 9 ? 0 : slots >= 27 ? 2 : 1) | mask << 2 | (roll ? 1 << 14 : 0) | (ground ? 1 << 15 : 0);
            final int fm = mask;
            final boolean fr = roll;
            var pieces = CACHE.computeIfAbsent(key, k -> build((int) slots, fm, fr, ground));
            pose.pushPose();
            if (ground) {
                // Every size of shell ends 10 down the body: stand that foot (or the pad folded under it) on the floor, centred front to back.
                float depth = slots <= 9 ? 2f : slots >= 27 ? 4f : 3f;
                pose.translate(0f, -(10f + (design != null && design.fill("pad") != null ? 0.8f : 0f)) / 16f, -(2f + depth / 2f) / 16f);
            }
            for (Piece p : pieces) {
                var part = design == null ? null : design.fill(socket(p.role()));
                int rgb = part == null ? LEATHER : io.github.soundgoodizerfan.feedback.modular.type.MaterialColors.of(part);
                if (p.role().equals("R"))
                    rgb = 0xB9A58A;
                else if (p.role().equals("K") && p.shade() > 1.5f)
                    rgb = 0xFFD070;
                PartTrace.part(socket(p.role()));
                CurioRenderers.draw(p.part(), limb, pose, buffer, light, shade(rgb, p.shade()), PACK_TEXTURE);
            }
            pose.popPose();
            PartTrace.part(null);
        }

        private static int shade(int rgb, float k) {
            int r = Math.min(255, (int) ((rgb >> 16 & 255) * k)), g = Math.min(255, (int) ((rgb >> 8 & 255) * k)), b = Math.min(255, (int) ((rgb & 255) * k));
            return r << 16 | g << 8 | b;
        }
    }

    /**
     * A worn spellbook: the stack's own 3D book (the models of {@code art/spellbook_model.py}: covers, clasp, ribbons and inlay and all),
     * hung flat on the right hip, further out over a chestplate. Iron's registers its renderer only for its own books. The place on the hip is taken from Iron's Spells 'n Spellbooks'
     * {@code SpellBookCurioRenderer} (All Rights Reserved; reworking allowed for Feedback's Iron's compat).
     */
    private static final class WornBook implements ICurioRenderer {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
                RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(parent.getModel() instanceof HumanoidModel<?> m))
                return;
            boolean armoured = slot.entity() != null && !slot.entity().getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty();
            pose.pushPose();
            m.body.translateAndRotate(pose);
            pose.translate((armoured ? -5.5f : -4.5f) / 16f, 9f / 16f, 0f);
            pose.mulPose(com.mojang.math.Axis.YP.rotation((float) Math.PI));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(175f));
            pose.scale(0.625f, 0.625f, 0.625f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, net.minecraft.world.item.ItemDisplayContext.FIXED, light,
                    OverlayTexture.NO_OVERLAY, pose, buffer, slot.entity() == null ? null : slot.entity().level(), 0);
            pose.popPose();
        }
    }

    /** The one hands slot holds one glove item, drawn on both hands. */
    private static final class Gloves implements ICurioRenderer {
        private ModelPart right, left;

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
                RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(parent.getModel() instanceof HumanoidModel<?> m))
                return;
            if (right == null) {
                right = box(-3.3f, 7f, -2.3f, 4.6f, 3.3f, 4.6f);
                left = box(-1.3f, 7f, -2.3f, 4.6f, 3.3f, 4.6f);
            }
            var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(stack);
            // The table in models/curio/worn.json draws the glove's own pieces, a pair for each arm; the boxes below are the fallback.
            var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(design.type());
            if (type != null && CurioGeo.draws(design.type())) {
                CurioGeo.render(design, type, slot.entity(), m, pose, buffer, light, partialTicks, true,
                        BladeSlide.of(slot.entity(), io.github.soundgoodizerfan.feedback.suit.SuitBlades.out(stack), ageInTicks));
                PartTrace.part(null);
                return;
            }
            var plate = design == null ? null : design.fill("metacarpal");
            if (plate == null && design != null)
                plate = design.fill("body");
            int rgb = plate == null ? LEATHER : io.github.soundgoodizerfan.feedback.modular.type.MaterialColors.of(plate);
            PartTrace.part(design != null && design.fill("metacarpal") != null ? "metacarpal" : "body");
            draw(right, m.rightArm, pose, buffer, light, rgb);
            draw(left, m.leftArm, pose, buffer, light, rgb);
            PartTrace.part(null);
        }
    }

    /** The face slot holds one respirator: a box over the mouth and nose, tinted by the face piece. */
    private static final class Mask implements ICurioRenderer {
        private ModelPart box;

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose,
                RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing, float limbSwingAmount,
                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(parent.getModel() instanceof HumanoidModel<?> m))
                return;
            if (box == null)
                box = box(-3f, -3f, -5f, 6f, 3f, 1.5f);
            var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(stack);
            var face = design == null ? null : design.fill("face_piece");
            int rgb = face == null ? LEATHER : io.github.soundgoodizerfan.feedback.modular.type.MaterialColors.of(face);
            PartTrace.part("face_piece");
            draw(box, m.head, pose, buffer, light, rgb);
            PartTrace.part(null);
        }
    }
}
