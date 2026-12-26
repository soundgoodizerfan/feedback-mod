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
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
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
 * it. A sauce lies over each food it touches, following its model, and alone it fills the bowl. A pie, a flatbread, a loaf and a sandwich are eaten
 * with their container, so they are built of quarters and each helping takes one or more away. A pot's serving is its bowl, filled. Any other food is its item laid
 * flat, smaller as helpings are eaten.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FeastRenderer implements BlockEntityRenderer<FeastBlockEntity> {

    private static final ModelResourceLocation BOWL = MovingParts.part("feast_bowl"), WOODEN_BOWL = MovingParts.part("feast_bowl_wood"),
            CROCK = MovingParts.part("feast_crock"), PLATE = MovingParts.part("feast_plate"), SKEWER = MovingParts.part("feast_skewer"),
            WOODEN_SKEWER = MovingParts.part("feast_skewer_wood"), FILL = MovingParts.part("feast_fill"), PIECE = MovingParts.part("feast_piece"),
            CHUNK = MovingParts.part("feast_chunk"), PINCH = MovingParts.part("feast_pinch"), PINCH_PLATE = MovingParts.part("feast_pinch_plate"),
            PINCH_SKEWER = MovingParts.part("feast_pinch_skewer"), STEW = MovingParts.part("feast_stew"), PIE = MovingParts.part("feast_pie"),
            PIE_FILL = MovingParts.part("feast_pie_fill"), PIE_BITS = MovingParts.part("feast_pie_bits"), PIE_CLOSED = MovingParts.part("feast_pie_closed"),
            PIE_LATTICE = MovingParts.part("feast_pie_lattice"), FLATBREAD = MovingParts.part("feast_flatbread"), SLICE = MovingParts.part("feast_bread"),
            LAYER_A = MovingParts.part("feast_layer_a"), LAYER_B = MovingParts.part("feast_layer_b"), LOAF = MovingParts.part("feast_loaf"),
            LOAF_END = MovingParts.part("feast_loaf_end"), LOAF_BITS = MovingParts.part("feast_loaf_bits"), LOAF_BITS_B = MovingParts.part("feast_loaf_bits_b"), ROLL = MovingParts.part("feast_roll"),
            ROLL_END = MovingParts.part("feast_roll_end");

    /** The doughs' models before they are baked. */
    private static final Map<ModelResourceLocation, ModelResourceLocation> RAW = Map.of(PIE, MovingParts.part("feast_pie_raw"), PIE_CLOSED, MovingParts.part("feast_pie_closed_raw"),
            PIE_LATTICE, MovingParts.part("feast_pie_lattice_raw"), FLATBREAD, MovingParts.part("feast_flatbread_raw"), LOAF, MovingParts.part("feast_loaf_raw"),
            LOAF_END, MovingParts.part("feast_loaf_end_raw"), ROLL, MovingParts.part("feast_roll_raw"), ROLL_END, MovingParts.part("feast_roll_end_raw"));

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
    /** How many foods a skewer and a sandwich show: the last ones laid. */
    private static final int ON_SKEWER = 4, LAYERS = 4;
    /** Which quarter of a flatbread ({@link #quarter}) each spot is on, and the spot on the quarter eaten last. */
    private static final int[] QUARTER_OF = {3, 1, 0, 2};
    private static final int LAST_LEFT = 2;
    /** What the inside of a bread leans to from its crust's colour, and the wood of a pot serving's bowl. */
    private static final int PALE_CRUMB = 0xFFF2CE, OAK = 0xB8945F;

    private static final ResourceLocation SAUCE = Feedback.id("block/feast_sauce"), DRIP = Feedback.id("block/feast_sauce_drip");
    /** In sixteenths: how thick a sauce lies on a food, and one too thick to pour; how far it stands out from the sides, and how far down it runs. */
    private static final float POURED = 0.5f, DOLLOP = 1f, OVER = 0.25f, RUNS = 4f;

    /** One food laid: its model, the colours of its outside and its inside, its size, and the sauce on it, if any. */
    private record Piece(ModelResourceLocation model, int outside, int inside, float size, Sauce sauce) {
    }

    /** A sauce over one food: its colour and the slabs it lies in, each {@code x0, y0, z0, x1, y1, z1} in the food model's own sixteenths. */
    private record Sauce(int rgb, List<float[]> slabs) {
    }

    /**
     * What is drawn of one dish: worked out once for a stack, since a changed dish is a new one. {@code vessel} is null for one eaten with its
     * container, {@code poured} is how many servings of sauce it holds and {@code lid} what closes it, or null.
     * {@code raw} is a dough not half baked yet, which has none of the browned marks.
     */
    private record Look(Map<ResourceLocation, Material> materials, FeastBlockEntity.Vessel kind, ModelResourceLocation vessel, int clay, int lead, Piece[] foods, int pinch, float poured,
                        ModelResourceLocation lid, boolean raw) {

        ModelResourceLocation dough(ModelResourceLocation id) {
            return raw ? RAW.getOrDefault(id, id) : id;
        }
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
        for (ModelResourceLocation id : List.of(BOWL, WOODEN_BOWL, CROCK, PLATE, SKEWER, WOODEN_SKEWER, FILL, PIECE, CHUNK, PINCH, PINCH_PLATE, PINCH_SKEWER, STEW,
                PIE, PIE_FILL, PIE_BITS, PIE_CLOSED, PIE_LATTICE, FLATBREAD, SLICE, LAYER_A, LAYER_B, LOAF, LOAF_END, LOAF_BITS, LOAF_BITS_B, ROLL, ROLL_END))
            event.register(id);
        RAW.values().forEach(event::register);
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
        if (look.vessel() == null) {
            bread(look, feast.quarters(), pose, buffer, light, overlay);
            return;
        }
        MovingParts.draw(pose, buffer, look.vessel(), look.clay(), light, overlay);
        if (look.kind() == FeastBlockEntity.Vessel.SERVING) {
            float under = FLOOR + (BOWL_FULL - FLOOR) * feast.share() - 1;
            part(pose, buffer, FILL, look.lead(), 0, under, 0, light, overlay);
            for (Piece bits : look.foods()) {
                pose.translate(0, under / 16f, 0);
                draw(bits, pose, buffer, light, overlay);
            }
            return;
        }
        int laid = look.foods().length, left = (int) Math.ceil(laid * feast.share());
        boolean deep = look.kind() == FeastBlockEntity.Vessel.BOWL || look.kind() == FeastBlockEntity.Vessel.CROCK;
        // Sauce alone fills a bowl as foods would.
        if (left == 0 && !(deep && look.poured() > 0 && feast.share() > 0))
            return;
        switch (look.kind()) {
            case PLATE -> {
                lay(look, left, 2 * ON_PLATE.length, ON_PLATE, FLOOR, 0, 4, pose, buffer, light, overlay);
                pinch(look, PINCH_PLATE, 0, pose, buffer, light, overlay);
            }
            case SKEWER -> skewer(look, left, pose, buffer, light, overlay);
            default -> {
                float full = look.kind() == FeastBlockEntity.Vessel.CROCK ? CROCK_FULL : BOWL_FULL;
                float top = FLOOR + (full - FLOOR) * (FIRST + (1 - FIRST) * Math.min(1f, (laid == 0 ? look.poured() : laid) / FULL_AT)) * feast.share();
                part(pose, buffer, FILL, look.lead(), 0, top - 1, 0, light, overlay);
                lay(look, left, IN_BOWL.length, IN_BOWL, top, SUNK, 4, pose, buffer, light, overlay);
                pinch(look, PINCH, top - 0.5f, pose, buffer, light, overlay);
            }
        }
    }

    /** A dish eaten with its container, {@code left} quarters of it: a pie, a flatbread and a sandwich by its corners, a loaf and a roll by its length. */
    private static void bread(Look look, int left, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Piece[] foods = look.foods();
        int laid = foods.length, crust = look.clay(), crumb = blend(crust, PALE_CRUMB);
        boolean filled = laid > 0 || look.poured() > 0;
        float open = 0; // how high grains on it lie
        for (int k = 0; k < left; k++) {
            // Each place shows two of the foods in turn.
            Piece one = laid == 0 ? null : foods[2 * k % laid], two = laid == 0 ? null : foods[(2 * k + 1) % laid];
            switch (look.kind()) {
                case PIE -> {
                    quarter(look.dough(PIE), crust, crumb, k, 0, pose, buffer, light, overlay);
                    if (filled)
                        quarter(PIE_FILL, look.lead(), look.lead(), k, 0, pose, buffer, light, overlay);
                    if (laid > 0 && look.lid() != PIE_CLOSED)
                        quarter(PIE_BITS, one.inside(), two.inside(), k, 0, pose, buffer, light, overlay);
                    if (look.lid() != null)
                        quarter(look.dough(look.lid()), crust, crumb, k, 0, pose, buffer, light, overlay);
                    open = 3;
                }
                case FLATBREAD -> {
                    quarter(look.dough(FLATBREAD), crust, crumb, k, 0, pose, buffer, light, overlay);
                    open = 1;
                }
                case SANDWICH -> {
                    quarter(SLICE, crust, crumb, k, 0, pose, buffer, light, overlay);
                    int first = Math.max(0, laid - LAYERS);
                    for (int i = first; i < laid; i++)
                        quarter((i - first) % 2 == 0 ? LAYER_A : LAYER_B, foods[i].inside(), foods[i].inside(), k, 2 + i - first, pose, buffer, light, overlay);
                    if (look.lid() != null)
                        quarter(look.lid(), crust, crumb, k, 2 + laid - first, pose, buffer, light, overlay);
                    open = 2 + laid - first;
                }
                case LOAF -> {
                    turned(look.dough(k % 3 == 0 ? LOAF_END : LOAF),crust, crumb, k > 1 ? 180 : 0, 0, pose, buffer, light, overlay);
                    if (laid > 0)
                        along(k % 2 == 0 ? LOAF_BITS : LOAF_BITS_B, one.inside(), two.inside(), 3 * k, pose, buffer, light, overlay);
                }
                default -> along(look.dough(k % 2 == 0 ? ROLL_END : ROLL), crust, look.lead(), k > 1 ? 6 : 0, pose, buffer, light, overlay);
            }
        }
        if (look.kind() == FeastBlockEntity.Vessel.FLATBREAD)
            lay(look, laid, 2 * ON_PLATE.length, ON_PLATE, 1, 0, left, pose, buffer, light, overlay);
        if (open > 0 && look.lid() == null && left == 4)
            pinch(look, PINCH, open, pose, buffer, light, overlay);
    }

    /** One corner of a dish, {@code k} from 0: the back west one, then round to the front west one, which is drawn as the model lies. */
    private static void quarter(ModelResourceLocation id, int outside, int inside, int k, float y, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        turned(id, outside, inside, 90 * (k + 1), y, pose, buffer, light, overlay);
    }

    /** A model turned about the middle of the block and lifted by sixteenths. */
    private static void turned(ModelResourceLocation id, int outside, int inside, float degrees, float y, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5f, y / 16f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        pose.translate(-0.5f, 0, -0.5f);
        draw(id, outside, inside, pose, buffer, light, overlay);
        pose.popPose();
    }

    /** A model moved east by sixteenths. */
    private static void along(ModelResourceLocation id, int outside, int inside, float x, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(x / 16f, 0, 0);
        draw(id, outside, inside, pose, buffer, light, overlay);
        pose.popPose();
    }

    /** {@code rgb} four tenths of the way to {@code to}. */
    private static int blend(int rgb, int to) {
        return FastColor.ARGB32.lerp(0.4f, rgb, to);
    }

    /**
     * The last {@code most} of the foods left, each in its spot, the first four on {@code floor}, sunk in it by their size, and the rest on them.
     * Only those on the {@code quarters} of the dish that are left ({@link #quarter}) are drawn.
     */
    private static void lay(Look look, int left, int most, float[][] spots, float floor, float sunk, int quarters, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        int first = Math.max(0, left - most);
        boolean alone = look.foods().length == 1;
        for (int i = first; i < left; i++) {
            int at = i - first;
            // A food alone lies in the middle, and stays there as it is eaten, or on what is left of its bread.
            int place = alone && quarters < 4 ? LAST_LEFT : at % spots.length;
            if (QUARTER_OF[place] >= quarters)
                continue;
            float[] spot = spots[place];
            boolean upper = at >= spots.length;
            float in = alone && quarters == 4 ? 0 : upper ? INWARD : 1;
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
            float x = 2 + 3 * at, y = satay ? 0.5f : 0, z = satay ? at % 2 == 0 ? 6.5f : 5.5f : 6;
            part(pose, buffer, look.foods()[i].model(), look.foods()[i].inside(), x, y, z, light, overlay);
            pose.pushPose();
            pose.translate(x / 16f, y / 16f, z / 16f);
            sauce(look.foods()[i].sauce(), pose, buffer, light, overlay);
            pose.popPose();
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
        draw(food.model(), food.outside(), food.inside(), pose, buffer, light, overlay);
        sauce(food.sauce(), pose, buffer, light, overlay);
    }

    private static void draw(ModelResourceLocation id, int outside, int inside, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        VertexConsumer out = buffer.getBuffer(RenderTypeHelper.getEntityRenderType(RenderType.solid(), false));
        for (Direction face : FACES)
            for (BakedQuad quad : model.getQuads(null, face, RANDOM)) {
                int rgb = quad.getTintIndex() == 0 ? outside : quad.getTintIndex() == 1 ? inside : 0xFFFFFF;
                out.putBulkData(pose.last(), quad, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f, light, overlay);
            }
    }

    /** A sauce over a food: a slab on each of its tops, its sides running down in drips. Each texel is looked up by where it lies, so slabs that meet match. */
    private static void sauce(Sauce sauce, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (sauce == null)
            return;
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite top = atlas.apply(SAUCE), drip = atlas.apply(DRIP);
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
        int rgb = 0xFF000000 | sauce.rgb();
        PoseStack.Pose at = pose.last();
        for (float[] s : sauce.slabs()) {
            float x0 = s[0], y0 = s[1], z0 = s[2], x1 = s[3], y1 = s[4], z1 = s[5], down = y1 - y0;
            float[][] up = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
            for (float[] c : up)
                vertex(out, at, c[0], y1, c[1], top, c[0], c[1], rgb, light, overlay, 0, 1, 0);
            // From the left of whoever looks at the side to its right: down the left edge, up the right.
            float[][][] sides = {{{x1, z0}, {x0, z0}, {0, -1}}, {{x0, z1}, {x1, z1}, {0, 1}}, {{x0, z0}, {x0, z1}, {-1, 0}}, {{x1, z1}, {x1, z0}, {1, 0}}};
            for (float[][] side : sides) {
                float[] a = side[0], b = side[1], n = side[2];
                float ua = n[0] == 0 ? a[0] : a[1], ub = n[0] == 0 ? b[0] : b[1];
                vertex(out, at, a[0], y1, a[1], drip, ua, 0, rgb, light, overlay, n[0], 0, n[1]);
                vertex(out, at, a[0], y0, a[1], drip, ua, down, rgb, light, overlay, n[0], 0, n[1]);
                vertex(out, at, b[0], y0, b[1], drip, ub, down, rgb, light, overlay, n[0], 0, n[1]);
                vertex(out, at, b[0], y1, b[1], drip, ub, 0, rgb, light, overlay, n[0], 0, n[1]);
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose at, float x, float y, float z, TextureAtlasSprite sprite, float u, float v, int rgb,
                               int light, int overlay, float nx, float ny, float nz) {
        out.addVertex(at, x / 16f, y / 16f, z / 16f).setColor(rgb).setUv(sprite.getU(Math.clamp(u / 16f, 0f, 1f)), sprite.getV(Math.clamp(v / 16f, 0f, 1f)))
                .setOverlay(overlay).setLight(light).setNormal(at, nx, ny, nz);
    }

    /** Where a sauce {@code thick} lies on a food's model: on each top at least two across within one of the highest, its own leaves and bones aside. */
    private static List<float[]> slabs(ModelResourceLocation id, float thick) {
        List<float[]> tops = new ArrayList<>();
        float highest = 0f, lowest = 16f;
        for (Direction face : FACES)
            for (BakedQuad quad : Minecraft.getInstance().getModelManager().getModel(id).getQuads(null, face, RANDOM)) {
                float[] s = {16f, 16f, 16f, 0f, 0f, 0f};
                int[] raw = quad.getVertices();
                for (int v = 0; v < 4; v++)
                    for (int i = 0; i < 3; i++) {
                        float c = Float.intBitsToFloat(raw[v * raw.length / 4 + i]) * 16f;
                        s[i] = Math.min(s[i], c);
                        s[i + 3] = Math.max(s[i + 3], c);
                    }
                lowest = Math.min(lowest, s[1]);
                if (quad.getDirection() != Direction.UP || !quad.isTinted() || Math.min(s[3] - s[0], s[5] - s[2]) < 1.99f)
                    continue;
                tops.add(s);
                highest = Math.max(highest, s[4]);
            }
        List<float[]> out = new ArrayList<>();
        for (float[] s : tops)
            if (s[4] >= highest - 1.01f)
                out.add(new float[] {s[0] - OVER, Math.max(lowest, s[4] + thick - RUNS), s[2] - OVER, s[3] + OVER, s[4] + thick, s[5] + OVER});
        return out;
    }

    private static Look look(FeastBlockEntity feast) {
        Map<ResourceLocation, Material> materials = ClientMaterials.known();
        FeastBlockEntity.Vessel kind = feast.vessel();
        if (kind == FeastBlockEntity.Vessel.SERVING) {
            int[] in = ModularClient.servingColours(feast.dish());
            Piece[] bits = in.length == 1 ? new Piece[0] : new Piece[] {new Piece(STEW, in[1], in[2], 1f, null)};
            return new Look(materials, kind, WOODEN_BOWL, OAK, in[0], bits, -1, 0f, null, false);
        }
        GearBuild.Fill container = feast.container();
        Material clay = materials.get(container.material());
        boolean wood = clay != null && clay.traits().contains(Material.Trait.WOODY);
        ModelResourceLocation vessel = switch (kind) {
            case CROCK -> CROCK;
            case PLATE -> PLATE;
            case SKEWER -> wood ? WOODEN_SKEWER : SKEWER;
            case PIE, FLATBREAD, ROLL, LOAF, SANDWICH -> null;
            default -> wood ? WOODEN_BOWL : BOWL;
        };
        GearBuild build = DishBake.buildOf(feast.dish());
        GearBuild.Fill closing = build == null ? null : DishBake.lid(container, DishBake.foods(build), materials);
        ModelResourceLocation lid = closing == null ? null : kind == FeastBlockEntity.Vessel.SANDWICH ? SLICE : closing.variant().equals("lattice") ? PIE_LATTICE : PIE_CLOSED;
        List<GearBuild.Fill> leading = build == null ? List.of() : DishBake.leading(build, GearData.known(), materials);
        int lead = leading.isEmpty() ? 0xFFFFFF : ModularClient.cutColour(leading.get(0));
        List<Piece> pieces = new ArrayList<>();
        int pinch = -1;
        float poured = 0f;
        // The sauce over everything, and by food a dollop too thick to spread past the one it was put on.
        GearBuild.Fill over = null;
        Map<Integer, GearBuild.Fill> dollops = new HashMap<>();
        for (GearBuild.Fill f : build == null ? List.<GearBuild.Fill>of() : DishBake.foods(build)) {
            Material m = materials.get(f.material());
            if (m == null || f == closing)
                continue;
            if (DishBake.pinch(m)) {
                pinch = MaterialColors.of(f);
                continue;
            }
            // Poured in, it is what the rest lies in.
            if (DishBake.liquid(m)) {
                if (!DishBake.coat(f, m))
                    lead = ModularClient.cutColour(f);
                else if (kind == FeastBlockEntity.Vessel.SANDWICH) {
                    // Spread, it is one of the layers.
                    int rgb = ModularClient.sauceColour(f);
                    pieces.add(new Piece(LAYER_A, rgb, rgb, 1f, null));
                } else {
                    poured += DishBake.amount(f);
                    if (f.state(DishBake.SAUCE_HOLD, 0f) <= VesselTuning.POT_DIP_HOLD)
                        over = f;
                    else
                        dollops.put(pieces.size() - 1, f);
                }
                continue;
            }
            ModelResourceLocation model = kind == FeastBlockEntity.Vessel.SKEWER ? container.variant().equals("satay_stick") ? PIECE : CHUNK : shape(f, m);
            Piece piece = new Piece(model, ModularClient.laidColour(f, m, false), ModularClient.laidColour(f, m, true), size(f, m, model), null);
            for (int i = 0; i < f.count(); i++)
                pieces.add(piece);
        }
        for (int i = 0; i < pieces.size(); i++) {
            GearBuild.Fill on = dollops.getOrDefault(i, over);
            Piece p = pieces.get(i);
            if (on != null)
                pieces.set(i, new Piece(p.model(), p.outside(), p.inside(), p.size(),
                        new Sauce(ModularClient.sauceColour(on), slabs(p.model(), dollops.containsKey(i) ? DOLLOP : POURED))));
        }
        // A pie's filling is as its sauce made it.
        if (over != null && kind == FeastBlockEntity.Vessel.PIE)
            lead = ModularClient.sauceColour(over);
        // A pie and a loaf brown as the dish bakes; any other dough is as it was laid.
        FoodState state = feast.dish().get(FDataComponents.FOOD_STATE.get());
        float cook = container.form().equals("cooked") ? 1f
                : state != null && (kind == FeastBlockEntity.Vessel.PIE || kind == FeastBlockEntity.Vessel.LOAF) ? Math.clamp(state.cook(), 0f, 1f) : 0f;
        int colour = MaterialColors.of(container);
        if (vessel == null && clay != null) {
            int laid = ModularClient.laidColour(container, clay, false);
            colour = FastColor.ARGB32.lerp(cook, laid, clay.get(MaterialFacets.FOOD).flatMap(Material.Food::roasted).orElse(laid));
        }
        return new Look(materials, kind, vessel, colour, lead, pieces.toArray(Piece[]::new), pinch, poured, lid, cook < 0.5f);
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
