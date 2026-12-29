// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedLayers;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedSolids;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;

import org.joml.Vector3f;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The hafted tool drawn as a stack of layers (haft, parts, heads) the {@link HaftedLayers} layout places, each a 16x16 grey sprite from
 * {@code textures/item/hafted/} moved by whole texels and tinted by its part's material (the tint index is the role's place in the type's
 * order, as {@link ModularClient} tints). A build whose haft or head has no layer files falls through to the whole-tool models of the item
 * model's overrides, so the layers can land a batch at a time. The geometry is built once per distinct layout and kept.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HaftedModel {

    private HaftedModel() {
    }

    private static final ResourceLocation ITEM = Feedback.id("hafted_tool");

    @SubscribeEvent
    public static void wrap(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation key = ModelResourceLocation.inventory(ITEM);
        BakedModel base = event.getModels().get(key);
        if (base != null)
            event.getModels().put(key, new Layered(base));
    }

    /**
     * The icon of {@code design} as the model draws it, one texel per canvas position with the role that owns it (a head's letter, a
     * part's letter), or null when the build has no haft or lacks layer files: what the Blueprint Table's drawing reads to find where each part is.
     */
    public static HaftedLayers.Icon icon(GearBuild design, GearType type) {
        HaftedLayers.Sprites known = new Resolver(null).known;
        return HaftedLayers.icon(HaftedLayers.full(design, type, known), known);
    }

    static final class Layered extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        Layered(BakedModel base) {
            super(base);
            this.overrides = new Resolver(base);
        }

        Layered(BakedModel base, ItemOverrides overrides) {
            super(base);
            this.overrides = overrides;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }

    /**
     * The tool at two sizes: in a screen the icon, squeezed into its slot whole, and everywhere in the world (in hand, on the ground, in a
     * frame) the tool at its true size, where a longer haft or blade takes up more space at the same texel size.
     */
    static final class BySize extends BakedModelWrapper<BakedModel> {
        private final BakedModel held;

        BySize(BakedModel slot, BakedModel held) {
            super(slot);
            this.held = held;
        }

        @Override
        public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context, com.mojang.blaze3d.vertex.PoseStack pose, boolean leftHand) {
            return (context == net.minecraft.world.item.ItemDisplayContext.GUI ? originalModel : held).applyTransform(context, pose, leftHand);
        }
    }

    static class Resolver extends ItemOverrides {
        final BakedModel base;
        private final Map<String, TextureAtlasSprite> sprites = new HashMap<>();
        private final Map<String, int[]> bounds = new HashMap<>();
        final Map<List<HaftedLayers.Placement>, BakedModel> built = new HashMap<>();
        final Map<HaftedLayers.Icon, BakedModel> icons = new HashMap<>();
        final Map<List<BakedModel>, BakedModel> bySize = new HashMap<>();
        // The finished model per design, so a hotbar of tools costs one hash lookup each per frame, not a re-plan and re-flatten. Empty = no layer files, use the whole-tool fallback.
        // Keyed by the design without its live state (the layer plan never reads wear, so a head wearing down is the same model), and held to the
        // last BY_DESIGN_LIMIT used. A resource reload bakes new Resolvers, which drop the lot; a gear data reload empties it here.
        private static final int BY_DESIGN_LIMIT = 256;
        private final Map<GearBuild, java.util.Optional<BakedModel>> byDesign = new java.util.LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<GearBuild, java.util.Optional<BakedModel>> eldest) {
                return size() > BY_DESIGN_LIMIT;
            }
        };
        private int dataGeneration = -1;
        private static final io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<GearBuild> UNWORN =
                new io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<>("Hafted plan key");

        Resolver(BakedModel base) {
            this.base = base;
        }

        /** {@code design} with every fill's live state (wear, spent) cleared: what the layer plan is a function of. */
        private static GearBuild unworn(GearBuild design) {
            boolean stateful = design.sockets().values().stream().anyMatch(l -> l.stream().anyMatch(f -> !f.state().isEmpty()));
            if (!stateful)
                return design;
            return UNWORN.get(design, 0L, null, null, d -> {
                Map<String, List<GearBuild.Fill>> sockets = new java.util.LinkedHashMap<>();
                d.sockets().forEach((socket, fills) -> sockets.put(socket, fills.stream().map(f -> f.state().isEmpty() ? f : f.withState(Map.of())).toList()));
                return new GearBuild(d.type(), sockets, d.edge(), d.colour(), d.fine());
            });
        }

        private TextureAtlasSprite sprite(String file) {
            return sprites.computeIfAbsent(file, f -> Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .getSprite(Feedback.id("item/hafted/" + f)));
        }

        final HaftedLayers.Sprites known = new HaftedLayers.Sprites() {
            @Override
            public boolean has(String file) {
                return !sprite(file).contents().name().equals(MissingTextureAtlasSprite.getLocation());
            }

            @Override
            public int lum(String file, int x, int y) {
                var c = sprite(file).contents();
                if (c.isTransparent(0, x, y))
                    return -1;
                int abgr = c.getOriginalImage().getPixelRGBA(x, y);
                return (abgr & 0xFF) + (abgr >> 8 & 0xFF) + (abgr >> 16 & 0xFF);
            }

            @Override
            public int[] bounds(String file) {
                return bounds.computeIfAbsent(file, f -> {
                    var c = sprite(f).contents();
                    int x0 = c.width(), y0 = c.height(), x1 = -1, y1 = -1;
                    for (int y = 0; y < c.height(); y++)
                        for (int x = 0; x < c.width(); x++)
                            if (!c.isTransparent(0, x, y)) {
                                x0 = Math.min(x0, x);
                                y0 = Math.min(y0, y);
                                x1 = Math.max(x1, x);
                                y1 = Math.max(y1, y);
                            }
                    return x1 < 0 ? null : new int[] {x0, y0, x1, y1};
                });
            }
        };

        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
            GearBuild design = ModularStacks.build(stack);
            GearType type = design == null ? null : GearData.known().types().get(design.type());
            if (type != null) {
                if (dataGeneration != GearData.generation()) {
                    byDesign.clear();
                    dataGeneration = GearData.generation();
                }
                var cached = byDesign.computeIfAbsent(unworn(design), d -> {
                    HaftedLayers.Plan plan = HaftedLayers.plan(d, type);
                    HaftedLayers.Icon icon = plan == null ? null : HaftedLayers.icon(HaftedLayers.full(plan, known), known);
                    if (icon == null)
                        return java.util.Optional.empty();
                    Feedback.LOGGER.debug("Hafted model built: {}, icon canvas {}", plan, icon.size());
                    java.util.function.ToIntFunction<String> tintOf = tints(type);
                    BakedModel slot = icons.computeIfAbsent(icon, i -> bake(i, tintOf));
                    BakedModel held = built.computeIfAbsent(HaftedLayers.full(plan, known, SolidHeads.INSTANCE), l -> bake(l, tintOf));
                    return java.util.Optional.of(bySize.computeIfAbsent(List.of(slot, held), k -> new BySize(slot, held)));
                });
                if (cached.isPresent())
                    return cached.get();
            }
            return base.getOverrides().resolve(base, stack, level, entity, seed);
        }

        private static final int PAD = HaftedLayers.PAD, GRID = HaftedLayers.GRID;

        private final Map<ResourceLocation, TextureAtlasSprite> solidSprites = new HashMap<>();

        /**
         * One face of a 3D head as a baked quad: the vertex data built directly (a turned box has no axis to hand a block-model element), with
         * the face's own normal so the item lighting shades it as it lies, counter-clockwise from outside, and the texels' uv pulled in a hair so
         * nearest sampling never picks up a neighbour. A glowing box is full-bright.
         */
        private BakedQuad solidQuad(HaftedSolids.Def def, HaftedSolids.Quad q, int tint) {
            ResourceLocation tex = Feedback.id(def.texture());
            TextureAtlasSprite sprite = solidSprites.computeIfAbsent(tex, t -> {
                TextureAtlasSprite s = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(t);
                if (s.contents().name().equals(MissingTextureAtlasSprite.getLocation()))
                    Feedback.LOGGER.error("Hafted 3D head texture {} is not on the block atlas", t);
                return s;
            });
            int[] data = new int[32];
            float cu = (q.uv()[0] + q.uv()[2] + q.uv()[4] + q.uv()[6]) / 4f, cv = (q.uv()[1] + q.uv()[3] + q.uv()[5] + q.uv()[7]) / 4f;
            int nx = ((byte) Math.round(q.normal()[0] * 127)) & 0xFF, ny = ((byte) Math.round(q.normal()[1] * 127)) & 0xFF, nz = ((byte) Math.round(q.normal()[2] * 127)) & 0xFF;
            for (int i = 0; i < 4; i++) {
                float u = q.uv()[i * 2] + Math.signum(cu - q.uv()[i * 2]) * 0.02f, v = q.uv()[i * 2 + 1] + Math.signum(cv - q.uv()[i * 2 + 1]) * 0.02f;
                data[i * 8] = Float.floatToRawIntBits(q.pos()[i * 3] / 16f);
                data[i * 8 + 1] = Float.floatToRawIntBits(q.pos()[i * 3 + 1] / 16f);
                data[i * 8 + 2] = Float.floatToRawIntBits(q.pos()[i * 3 + 2] / 16f);
                data[i * 8 + 3] = -1;
                data[i * 8 + 4] = Float.floatToRawIntBits(sprite.getU(u / def.width()));
                data[i * 8 + 5] = Float.floatToRawIntBits(sprite.getV(v / def.height()));
                data[i * 8 + 7] = nx | (ny << 8) | (nz << 16);
            }
            BakedQuad quad = new BakedQuad(data, tint, FaceBakery.calculateFacing(data), sprite, true);
            if (q.glow())
                QuadTransformers.settingMaxEmissivity().processInPlace(quad);
            return quad;
        }

        /** A role's tint index in {@code type}: layer roles are the old mount letters (H, S, B...), the index is the place of the socket a letter names. */
        private static java.util.function.ToIntFunction<String> tints(GearType type) {
            List<String> order = List.copyOf(type.sockets().keySet());
            return role -> Math.max(0, order.indexOf(HaftedLayers.socketOf(type, role)));
        }

        /** A slot's icon as a model: its canvas squeezed to the block's face, whatever its size; {@code tintOf} gives a role's tint index. */
        BakedModel bake(HaftedLayers.Icon icon, java.util.function.ToIntFunction<String> tintOf) {
            return bake(icon.texels(), List.of(), (float) HaftedLayers.SIZE / icon.size(), icon.particle(), tintOf);
        }

        /** The layers as one model at its true size; {@code tintOf} gives a role's tint index. */
        BakedModel bake(List<HaftedLayers.Placement> layers, java.util.function.ToIntFunction<String> tintOf) {
            // The flattened tool is HaftedLayers' (the offline sheet draws the same list): one texel per canvas position.
            // A head with a 3D file (HaftedSolids) is drawn as its boxes; the flat texels it covers outright are left out.
            List<HaftedLayers.SolidHead> solidHeads = HaftedLayers.solidHeads(layers);
            return bake(HaftedSolids.uncovered(HaftedLayers.flatten(layers, known), solidHeads, SolidHeads::get), solidHeads, 1f,
                    layers.stream().filter(p -> !HaftedLayers.isSolid(p)).findFirst().get().file(), tintOf);
        }

        /** Texels and 3D heads as one model, each texel {@code s} units wide from the canvas's upper left. */
        private BakedModel bake(List<HaftedLayers.Texel> texels, List<HaftedLayers.SolidHead> solidHeads, float s, String particle, java.util.function.ToIntFunction<String> tintOf) {
            SimpleBakedModel.Builder out = new SimpleBakedModel.Builder(false, false, false, base.getTransforms(), ItemOverrides.EMPTY);
            int n = GRID;
            // How deep the slab is at each canvas position, 0 for none: a texel's side shows wherever its neighbour is shallower.
            float[] deep = new float[n * n];
            for (HaftedLayers.Texel t : texels)
                deep[t.x() + PAD + (t.y() + PAD) * n] = t.depth();
            List<BlockElement> elements = new ArrayList<>();
            for (HaftedLayers.Texel t : texels) {
                int x = t.x() + PAD, y = t.y() + PAD, cx = t.x(), cy = t.y();
                int tint = t.ownColour() ? -1 : tintOf.applyAsInt(t.role());
                String tex = Feedback.id("item/hafted/" + t.file()).toString();
                // UV of this texel in its own sprite, pulled in a hair so nearest sampling never picks up the neighbour.
                float u0 = t.ux() + 0.01f, v0 = t.uy() + 0.01f, u1 = u0 + 0.98f, v1 = v0 + 0.98f;
                Map<net.minecraft.core.Direction, BlockElementFace> faces = new java.util.EnumMap<>(net.minecraft.core.Direction.class);
                faces.put(net.minecraft.core.Direction.SOUTH, new BlockElementFace(null, tint, tex, new BlockFaceUV(new float[] {u0, v0, u1, v1}, 0)));
                faces.put(net.minecraft.core.Direction.NORTH, new BlockElementFace(null, tint, tex, new BlockFaceUV(new float[] {u1, v0, u0, v1}, 0)));
                BlockFaceUV edge = new BlockFaceUV(new float[] {u0, v0, u1, v1}, 0);
                if (x == 0 || deep[x - 1 + y * n] < t.depth())
                    faces.put(net.minecraft.core.Direction.WEST, new BlockElementFace(null, tint, tex, edge));
                if (x == n - 1 || deep[x + 1 + y * n] < t.depth())
                    faces.put(net.minecraft.core.Direction.EAST, new BlockElementFace(null, tint, tex, edge));
                if (y == 0 || deep[x + (y - 1) * n] < t.depth())
                    faces.put(net.minecraft.core.Direction.UP, new BlockElementFace(null, tint, tex, edge));
                if (y == n - 1 || deep[x + (y + 1) * n] < t.depth())
                    faces.put(net.minecraft.core.Direction.DOWN, new BlockElementFace(null, tint, tex, edge));
                float half = t.depth() * s / 2;
                elements.add(new BlockElement(new Vector3f(cx * s, 16 - (cy + 1) * s, 8f - half), new Vector3f((cx + 1) * s, 16 - cy * s, 8f + half), faces, null, true));
            }
            for (BakedQuad q : UnbakedGeometryHelper.bakeElements(elements, m -> sprite(m.texture().getPath().substring("item/hafted/".length())),
                    BlockModelRotation.X0_Y0))
                out.addUnculledFace(q);
            for (HaftedLayers.SolidHead head : solidHeads) {
                HaftedSolids.Def def = SolidHeads.get(head.name());
                if (def != null)
                    for (HaftedSolids.Quad q : HaftedSolids.quads(def, head))
                        out.addUnculledFace(solidQuad(def, q, q.role().isEmpty() ? -1 : tintOf.applyAsInt(q.role())));
            }
            return out.particle(sprite(particle)).build();
        }
    }
}
