// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.item.ModularClient;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlock;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Draws a placed dish. A bowl and a crock are their own models ({@code scripts/feast_models.py}) in their material's colour, filled with the
 * food there is most of to a level that rises with each food laid and falls with each helping, the last few foods laid lying on it as cuts.
 * Any other dish is its item laid flat, smaller as helpings are eaten.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FeastRenderer implements BlockEntityRenderer<FeastBlockEntity> {

    private static final ModelResourceLocation BOWL = MovingParts.part("feast_bowl"), WOODEN_BOWL = MovingParts.part("feast_bowl_wood"),
            CROCK = MovingParts.part("feast_crock"), FILL = MovingParts.part("feast_fill"), PIECE = MovingParts.part("feast_piece"),
            PINCH = MovingParts.part("feast_pinch");

    /** In sixteenths: a vessel's floor, and how high a full one is filled, a little under its rim. */
    private static final float FLOOR = 2f, BOWL_FULL = 5f, CROCK_FULL = 9f;
    /** How much of the way up the first food reaches, and how many foods fill it. */
    private static final float FIRST = 0.4f, FULL_AT = 4f;
    /** Where the cuts lie, in sixteenths; the fifth food laid lies where the first did, and hides it. */
    private static final int[][] SPOTS = {{4, 4}, {9, 8}, {4, 9}, {8, 4}};

    /** What is drawn of one dish: worked out once for a stack, since a changed dish is a new one. */
    private record Look(Map<ResourceLocation, Material> materials, ModelResourceLocation vessel, int clay, float full, int lead, int[] foods, int pinch) {
    }

    private static final Map<ItemStack, Look> LOOKS = new WeakHashMap<>();

    public FeastRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : List.of(BOWL, WOODEN_BOWL, CROCK, FILL, PIECE, PINCH))
            event.register(id);
    }

    @Override
    public void render(FeastBlockEntity feast, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (feast.dish().isEmpty() || feast.getLevel() == null)
            return;
        pose.pushPose();
        if (feast.vessel() == FeastBlockEntity.Vessel.NONE)
            flat(feast, pose, buffer, light, overlay);
        else
            vessel(feast, pose, buffer, light, overlay);
        pose.popPose();
    }

    private static void flat(FeastBlockEntity feast, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        float size = 0.6f * feast.share() + 0.4f;
        pose.translate(0.5, 0.05, 0.5);
        // The top of the picture points away from the front, so whoever set it down sees it upright.
        pose.mulPose(com.mojang.math.Axis.YN.rotationDegrees(feast.getBlockState().getValue(FeastBlock.FACING).getOpposite().toYRot()));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(feast.dish(), ItemDisplayContext.FIXED, light, overlay, pose, buffer,
                feast.getLevel(), (int) feast.getBlockPos().asLong());
    }

    private static void vessel(FeastBlockEntity feast, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Look look = LOOKS.get(feast.dish());
        if (look == null || look.materials() != ClientMaterials.known()) {
            look = look(feast);
            LOOKS.put(feast.dish(), look);
        }
        MovingParts.face(pose, feast.getBlockState().getValue(FeastBlock.FACING));
        MovingParts.draw(pose, buffer, look.vessel(), look.clay(), light, overlay);
        int laid = look.foods().length, left = (int) Math.ceil(laid * feast.share());
        if (left == 0)
            return;
        float top = FLOOR + (look.full() - FLOOR) * (FIRST + (1 - FIRST) * Math.min(1f, laid / FULL_AT)) * feast.share();
        part(pose, buffer, FILL, look.lead(), 0, top - 1, 0, light, overlay);
        for (int i = Math.max(0, left - SPOTS.length); i < left; i++) {
            int[] at = SPOTS[i % SPOTS.length];
            part(pose, buffer, PIECE, look.foods()[i], at[0], top - 1, at[1], light, overlay);
        }
        if (look.pinch() >= 0)
            part(pose, buffer, PINCH, look.pinch(), 0, top - 0.5f, 0, light, overlay);
    }

    /** One model moved by sixteenths. */
    private static void part(PoseStack pose, MultiBufferSource buffer, ModelResourceLocation id, int rgb, float x, float y, float z, int light, int overlay) {
        pose.pushPose();
        pose.translate(x / 16f, y / 16f, z / 16f);
        MovingParts.draw(pose, buffer, id, rgb, light, overlay);
        pose.popPose();
    }

    private static Look look(FeastBlockEntity feast) {
        Map<ResourceLocation, Material> materials = ClientMaterials.known();
        GearBuild.Fill container = feast.container();
        Material clay = materials.get(container.material());
        boolean crock = feast.vessel() == FeastBlockEntity.Vessel.CROCK;
        ModelResourceLocation model = crock ? CROCK : clay != null && clay.traits().contains(Material.Trait.WOODY) ? WOODEN_BOWL : BOWL;
        GearBuild build = DishBake.buildOf(feast.dish());
        List<GearBuild.Fill> foods = build == null ? List.of() : DishBake.foods(build);
        List<GearBuild.Fill> leading = build == null ? List.of() : DishBake.leading(build, GearData.known(), materials);
        java.util.stream.IntStream.Builder pieces = java.util.stream.IntStream.builder();
        int pinch = -1;
        for (GearBuild.Fill f : foods) {
            Material m = materials.get(f.material());
            if (m != null && DishBake.pinch(m))
                pinch = MaterialColors.of(f);
            else
                for (int i = 0; i < f.count(); i++)
                    pieces.add(ModularClient.cutColour(f));
        }
        return new Look(materials, model, MaterialColors.of(container), crock ? CROCK_FULL : BOWL_FULL,
                leading.isEmpty() ? 0xFFFFFF : ModularClient.cutColour(leading.get(0)), pieces.build().toArray(), pinch);
    }
}
