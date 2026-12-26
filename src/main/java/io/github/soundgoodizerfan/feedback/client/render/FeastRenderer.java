// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.item.ModularClient;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlock;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Draws a placed dish. A bowl, a crock, a plate and a skewer are their own models ({@code scripts/feast_models.py}) in their material's
 * colour, and each food laid is one too: whole, the shape its material names or its kind's; cut, the shape its slice is drawn as. A bowl and a
 * crock are filled with the food there is most of to a level that rises with each food laid and falls with each helping, the foods lying in
 * it. Any other dish is its item laid flat, smaller as helpings are eaten.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FeastRenderer implements BlockEntityRenderer<FeastBlockEntity> {

    private static final ModelResourceLocation BOWL = MovingParts.part("feast_bowl"), WOODEN_BOWL = MovingParts.part("feast_bowl_wood"),
            CROCK = MovingParts.part("feast_crock"), PLATE = MovingParts.part("feast_plate"), SKEWER = MovingParts.part("feast_skewer"),
            WOODEN_SKEWER = MovingParts.part("feast_skewer_wood"), FILL = MovingParts.part("feast_fill"), PIECE = MovingParts.part("feast_piece"),
            CHUNK = MovingParts.part("feast_chunk"), PINCH = MovingParts.part("feast_pinch"), PINCH_PLATE = MovingParts.part("feast_pinch_plate"),
            PINCH_SKEWER = MovingParts.part("feast_pinch_skewer");

    /** The shapes a cut food lies in, and those a whole one may name ({@code Material.Food.shape}). */
    private static final Map<String, ModelResourceLocation> SLICES = parts("feast_slice_", "round", "meat", "fish", "wedge", "bread", "mince"),
            WHOLE = parts("feast_whole_", "cube", "cabbage", "chorus", "stemmed", "pumpkin", "tomato", "root", "bulb", "onion", "pepper", "lump", "ginger", "slab", "bird", "egg", "fish", "loaf",
                    "disc", "cake", "nest", "heap", "cob", "berries", "mushroom", "brick", "sausage", "sheet");

    /** In sixteenths: a vessel's floor, and how high a full one is filled, a little under its rim. */
    private static final float FLOOR = 2f, BOWL_FULL = 5f, CROCK_FULL = 9f;
    /** How much of the way up the first food reaches, and how many foods fill it. */
    private static final float FIRST = 0.4f, FULL_AT = 4f;
    /** Where foods lie about the middle, in sixteenths, and how far each is turned, in degrees. */
    private static final float[][] ON_PLATE = {{-3, -2.8f, 12}, {2.8f, 2.6f, -15}, {-2.8f, 2.8f, -10}, {2.8f, -2.6f, 8}},
            IN_BOWL = {{-1.8f, -1.8f, 14}, {1.8f, 1.8f, -18}, {-1.8f, 1.8f, -10}, {1.8f, -1.8f, 9}};
    /** The second four foods of a plate lie on the first: how high, how much nearer the middle, and how much further turned. */
    private static final float UPPER = 3f, INWARD = 0.55f, TURNED = 40f;
    /** How far a food of size 1 lies in the stew. */
    private static final float SUNK = 1.5f;
    /** Each food lies this much higher than the last, or two whose tops are level would flicker where they cross. Eight lifts stay under the
     * quarter of a sixteenth that scaled foods may differ by. */
    private static final float LIFT = 0.032f;
    /** A slice of a fruit or a vegetable is modelled half as wide again as the whole one. */
    private static final float PLANT_SLICE = 2 / 3f;
    private static final int ON_SKEWER = 4;

    /** One food laid: its model, the colours of its outside and its inside, and its size. */
    private record Piece(ModelResourceLocation model, int outside, int inside, float size) {
    }

    /** What is drawn of one dish: worked out once for a stack, since a changed dish is a new one. */
    private record Look(Map<ResourceLocation, Material> materials, FeastBlockEntity.Vessel kind, ModelResourceLocation vessel, int clay, int lead, Piece[] foods, int pinch) {
    }

    private static final Map<ItemStack, Look> LOOKS = new WeakHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Direction[] FACES = Arrays.copyOf(Direction.values(), 7); // the last, null, asks for the faces no neighbour hides

    public FeastRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static Map<String, ModelResourceLocation> parts(String prefix, String... names) {
        Map<String, ModelResourceLocation> out = new HashMap<>();
        for (String name : names)
            out.put(name, MovingParts.part(prefix + name));
        return out;
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : List.of(BOWL, WOODEN_BOWL, CROCK, PLATE, SKEWER, WOODEN_SKEWER, FILL, PIECE, CHUNK, PINCH, PINCH_PLATE, PINCH_SKEWER))
            event.register(id);
        SLICES.values().forEach(event::register);
        WHOLE.values().forEach(event::register);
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
        pose.mulPose(Axis.YN.rotationDegrees(feast.getBlockState().getValue(FeastBlock.FACING).getOpposite().toYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(90));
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
        switch (look.kind()) {
            case PLATE -> {
                lay(look, left, 2 * ON_PLATE.length, ON_PLATE, FLOOR, 0, pose, buffer, light, overlay);
                pinch(look, PINCH_PLATE, 0, pose, buffer, light, overlay);
            }
            case SKEWER -> skewer(look, left, pose, buffer, light, overlay);
            default -> {
                float full = look.kind() == FeastBlockEntity.Vessel.CROCK ? CROCK_FULL : BOWL_FULL;
                float top = FLOOR + (full - FLOOR) * (FIRST + (1 - FIRST) * Math.min(1f, laid / FULL_AT)) * feast.share();
                part(pose, buffer, FILL, look.lead(), 0, top - 1, 0, light, overlay);
                lay(look, left, IN_BOWL.length, IN_BOWL, top, SUNK, pose, buffer, light, overlay);
                pinch(look, PINCH, top - 0.5f, pose, buffer, light, overlay);
            }
        }
    }

    /** The last {@code most} of the foods left, each in its spot, the first four on {@code floor}, sunk in it by their size, and the rest on them. */
    private static void lay(Look look, int left, int most, float[][] spots, float floor, float sunk, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        int first = Math.max(0, left - most);
        for (int i = first; i < left; i++) {
            int at = i - first;
            float[] spot = spots[at % spots.length];
            boolean upper = at >= spots.length;
            // A food alone lies in the middle, and stays there as it is eaten.
            float in = look.foods().length == 1 ? 0 : upper ? INWARD : 1;
            pose.pushPose();
            float size = look.foods()[i].size();
            pose.translate(0.5f + spot[0] * in / 16f, (floor - sunk * size + (upper ? UPPER : 0) + LIFT * (at + 1)) / 16f, 0.5f + spot[1] * in / 16f);
            pose.mulPose(Axis.YP.rotationDegrees(spot[2] + (upper ? TURNED : 0)));
            pose.scale(size, size, size);
            pose.translate(-0.5f, 0, -0.5f);
            draw(look.foods()[i], pose, buffer, light, overlay);
            pose.popPose();
        }
    }

    private static void skewer(Look look, int left, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        int first = Math.max(0, left - ON_SKEWER);
        boolean satay = look.foods()[0].model() == PIECE;
        for (int i = first; i < left; i++) {
            int at = i - first;
            // Threaded chunks sit on the stick; a satay's lie to either side of it in turn.
            part(pose, buffer, look.foods()[i].model(), look.foods()[i].inside(), 2 + 3 * at, satay ? 0.5f : 0, satay ? at % 2 == 0 ? 6.5f : 5.5f : 6, light, overlay);
        }
        pinch(look, PINCH_SKEWER, satay ? -1 : -0.5f, pose, buffer, light, overlay);
    }

    private static void pinch(Look look, ModelResourceLocation grains, float y, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (look.pinch() >= 0)
            part(pose, buffer, grains, look.pinch(), 0, y, 0, light, overlay);
    }

    /** One model moved by sixteenths. */
    private static void part(PoseStack pose, MultiBufferSource buffer, ModelResourceLocation id, int rgb, float x, float y, float z, int light, int overlay) {
        pose.pushPose();
        pose.translate(x / 16f, y / 16f, z / 16f);
        MovingParts.draw(pose, buffer, id, rgb, light, overlay);
        pose.popPose();
    }

    /** A food in its two colours: tint 0 its outside, 1 its inside, and a face with no tint (a leaf, a bone) its own. */
    private static void draw(Piece food, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(food.model());
        VertexConsumer out = buffer.getBuffer(RenderTypeHelper.getEntityRenderType(RenderType.solid(), false));
        for (Direction face : FACES)
            for (BakedQuad quad : model.getQuads(null, face, RANDOM)) {
                int rgb = quad.getTintIndex() == 0 ? food.outside() : quad.getTintIndex() == 1 ? food.inside() : 0xFFFFFF;
                out.putBulkData(pose.last(), quad, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f, light, overlay);
            }
    }

    private static Look look(FeastBlockEntity feast) {
        Map<ResourceLocation, Material> materials = ClientMaterials.known();
        GearBuild.Fill container = feast.container();
        Material clay = materials.get(container.material());
        boolean wood = clay != null && clay.traits().contains(Material.Trait.WOODY);
        FeastBlockEntity.Vessel kind = feast.vessel();
        ModelResourceLocation vessel = switch (kind) {
            case CROCK -> CROCK;
            case PLATE -> PLATE;
            case SKEWER -> wood ? WOODEN_SKEWER : SKEWER;
            default -> wood ? WOODEN_BOWL : BOWL;
        };
        GearBuild build = DishBake.buildOf(feast.dish());
        List<GearBuild.Fill> leading = build == null ? List.of() : DishBake.leading(build, GearData.known(), materials);
        int lead = leading.isEmpty() ? 0xFFFFFF : ModularClient.cutColour(leading.get(0));
        List<Piece> pieces = new ArrayList<>();
        int pinch = -1;
        for (GearBuild.Fill f : build == null ? List.<GearBuild.Fill>of() : DishBake.foods(build)) {
            Material m = materials.get(f.material());
            if (m == null)
                continue;
            if (DishBake.pinch(m)) {
                pinch = MaterialColors.of(f);
                continue;
            }
            // Poured in, it is what the rest lies in.
            if (DishBake.liquid(m)) {
                if (!DishBake.coat(f, m))
                    lead = ModularClient.cutColour(f);
                continue;
            }
            ModelResourceLocation model = kind == FeastBlockEntity.Vessel.SKEWER ? container.variant().equals("satay_stick") ? PIECE : CHUNK : shape(f, m);
            Piece piece = new Piece(model, ModularClient.laidColour(f, m, false), ModularClient.laidColour(f, m, true), size(f, m, model));
            for (int i = 0; i < f.count(); i++)
                pieces.add(piece);
        }
        return new Look(materials, kind, vessel, MaterialColors.of(container), lead, pieces.toArray(Piece[]::new), pinch);
    }

    /** How large a food is laid: a heap of mince and a sausage are the same of any food. */
    private static float size(GearBuild.Fill f, Material m, ModelResourceLocation model) {
        if (model == SLICES.get("mince") || f.form().equals("rod"))
            return 1f;
        float scale = m.get(MaterialFacets.FOOD).map(Material.Food::scale).orElse(1f);
        return model == SLICES.get("round") || model == SLICES.get("wedge") ? scale * PLANT_SLICE : scale;
    }

    /** The model of a food as it was laid: whole, cut or packed into a sausage. */
    private static ModelResourceLocation shape(GearBuild.Fill f, Material m) {
        int cut = Math.round(f.state(DishBake.CUT, 0f));
        Material.Kind kind = m.kind().orElse(null);
        if (cut >= FoodCut.MINCED)
            return SLICES.get("mince");
        if (cut == FoodCut.SLICED)
            return SLICES.get(kind == null ? "round" : switch (kind) {
                case ANIMAL -> "meat";
                case SEAFOOD -> "fish";
                case FRUIT -> "wedge";
                case DOUGH -> "bread";
                default -> "round";
            });
        if (f.form().equals("rod"))
            return WHOLE.get("sausage");
        String named = m.get(MaterialFacets.FOOD).flatMap(Material.Food::shape).orElse("");
        // A melon is laid as the slice it already is.
        if (named.equals("wedge"))
            return SLICES.get("wedge");
        return WHOLE.getOrDefault(named, WHOLE.get(kind == null ? "cube" : switch (kind) {
            case ANIMAL -> "slab";
            case SEAFOOD -> "fish";
            case DOUGH -> "loaf";
            case GRAIN -> "heap";
            case DAIRY -> "brick";
            case FUNGUS -> "mushroom";
            default -> "cube";
        }));
    }
}
