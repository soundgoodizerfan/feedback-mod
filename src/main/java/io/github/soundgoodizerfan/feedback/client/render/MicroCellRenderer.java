/*
 * Feedback -- a Minecraft technology mod.
 * Copyright (C) 2026 soundgoodizerfan
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Assets under src/main/resources/assets are NOT covered by this licence.
 * See LICENSE-ASSETS.
 */
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroRotor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/**
 * Draws a micro cell ({@code docs/dev/vehicle.md}): every filled voxel is its block's real
 * model, at a quarter of the scale, in the cell's own space -- so Sable's pose for the cell's body
 * carries the drawing exactly as it carries the collision, and the two cannot drift apart.
 *
 * <p>The model's quads are submitted one by one, as vanilla's {@code ModelBlockRenderer.renderModel}
 * does it for a block in the hand, rather than through {@code renderSingleBlock}: that way a face
 * hidden by a full block in the next voxel is not drawn, and each tinted quad gets its own tint
 * index. Lit as the cell is (one light for all its voxels) and shaded by face; no ambient occlusion.
 *
 * <p>A face on the edge of the cell is hidden by the voxel across it in the next cell, read from that
 * cell's entity when the face is drawn. Baking a cell's quads once instead of every frame is the upgrade
 * a chunk mesh would bring.
 *
 * <p>A voxel's texture is a 4 by 4 texel patch, not the whole sprite shrunk ({@link MicroTexels}), so a texel
 * is 1/16 of a block here as everywhere.
 *
 * <p>A rotation voxel whose full-size block is drawn turning (render shape
 * {@code ENTITYBLOCK_ANIMATED}: shaft, cog; not the gearbox, whose box stands still) is turned about
 * its own centre and axis by its rotor's angle, {@link RotatingRenderer}'s transform at quarter scale.
 */
public class MicroCellRenderer implements BlockEntityRenderer<MicroCellBlockEntity> {

    private static final int N = MicroCellBlockEntity.N;

    private final BlockRenderDispatcher blocks;

    public MicroCellRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(MicroCellBlockEntity cell, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        Level level = cell.getLevel();
        if (level == null || cell.isEmpty())
            return;
        for (var e : cell.springEnds().int2ObjectEntrySet()) {
            var end = e.getValue();
            end.tick();
            SpringRenderer.draw(end, partialTick, poseStack, buffers, light, overlay);
            // A drive shaft's rod: a shaft's width at a voxel's scale, turning with the voxel.
            int voxel = e.getIntKey() & (MicroCellBlockEntity.VOXELS - 1);
            var joint = cell.get(voxel);
            var rotor = cell.rotor(voxel);
            if (joint != null && rotor != null && io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.takesRod(joint.getBlock())
                    && joint.getBlock() instanceof io.github.soundgoodizerfan.feedback.core.rotation.Rotatable block) {
                var axis = block.getRotationAxis(joint);
                DriveShaftRenderer.draw(end, cell.weld(voxel) < 0 ? 0.125 : 0.125 / N,new org.joml.Vector3d(axis == Direction.Axis.X ? 1 : 0, axis == Direction.Axis.Y ? 1 : 0, axis == Direction.Axis.Z ? 1 : 0),
                        rotor.angle(level.getGameTime(), partialTick), partialTick, poseStack, buffers, light, overlay);
            }
        }
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        RandomSource random = RandomSource.create();
        float s = 1f / N;
        // A belt: two lines from this pulley to the midpoint between the pulleys; the far end draws the other half.
        for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
            var far = cell.belt(i);
            // A belt to a pulley block is drawn by that block's renderer, through the world.
            if (far == null || far.index() == -1)
                continue;
            float ax = (i & 3) * s + s / 2, ay = (i >> 2 & 3) * s + s / 2, az = (i >> 4) * s + s / 2;
            int j = far.index();
            float bx = (far.pos().getX() - cell.getBlockPos().getX()) + (j & 3) * s + s / 2;
            float by = (far.pos().getY() - cell.getBlockPos().getY()) + (j >> 2 & 3) * s + s / 2;
            float bz = (far.pos().getZ() - cell.getBlockPos().getZ()) + (j >> 4) * s + s / 2;
            VertexConsumer belt = buffers.getBuffer(RenderType.lines());
            bx = (ax + bx) / 2;
            by = (ay + by) / 2;
            bz = (az + bz) / 2;
            float dx = bx - ax, dy = by - ay, dz = bz - az, len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-4f)
                continue;
            for (int side = -1; side <= 1; side += 2) {
                float ox = side * s * 0.15f;
                belt.addVertex(poseStack.last(), ax + ox, ay, az).setColor(40, 30, 25, 255).setNormal(poseStack.last(), dx / len, dy / len, dz / len);
                belt.addVertex(poseStack.last(), bx + ox, by, bz).setColor(40, 30, 25, 255).setNormal(poseStack.last(), dx / len, dy / len, dz / len);
            }
        }
        // With a Data Connector in hand, the voxels a card can set are outlined in the cell's own space, so they ride the body.
        var player = Minecraft.getInstance().player;
        if (player != null && DataNodeRenderer.holding(player)) {
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++)
                if (io.github.soundgoodizerfan.feedback.vehicle.micro.VoxelNode.settable(cell.get(i))) {
                    float x = (i & 3) * s, y = (i >> 2 & 3) * s, z = (i >> 4) * s;
                    net.minecraft.client.renderer.LevelRenderer.renderLineBox(poseStack, lines, x, y, z, x + s, y + s, z + s, 0.4f, 0.8f, 1f, 1f);
                }
        }
        // A hosted machine's own renderer draws it at a voxel's scale and place; one that fails is skipped, never allowed to crash the frame.
        var dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
            var machine = cell.hosted(i);
            if (machine == null)
                continue;
            var renderer = dispatcher.getRenderer(machine);
            if (renderer == null)
                continue;
            poseStack.pushPose();
            poseStack.translate((i & 3) * s, (i >> 2 & 3) * s, (i >> 4) * s);
            poseStack.scale(s, s, s);
            try {
                renderer.render(machine, partialTick, poseStack, buffers, light, overlay);
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("feedback.micro").warn("[feedback] a hosted machine's renderer failed: {}", e.toString());
            }
            poseStack.popPose();
        }
        // A tire fitted to a finespace hub: round, about the voxel's axle, beyond the voxel.
        for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
            BlockState hub = cell.get(i);
            // A full-size hub (negative weld id) draws its own tire below, at full radius.
            if (hub == null || cell.weld(i) < 0 || !(hub.getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock block))
                continue;
            var tire = io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock.tire(hub);
            if (tire == null)
                continue;
            poseStack.pushPose();
            poseStack.translate((i & 3) * s + s / 2, (i >> 2 & 3) * s + s / 2, (i >> 4) * s + s / 2);
            double radius = block.radius(true);
            TireMesh.draw(poseStack, buffers, hub.getValue(io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock.AXIS), radius,
                    Math.min(0.125, radius * 0.5), TireHubRenderer.colour(tire), light);
            poseStack.popPose();
        }
        for (int z = 0; z < N; z++)
            for (int y = 0; y < N; y++)
                for (int x = 0; x < N; x++) {
                    BlockState state = cell.get(x, y, z);
                    if (state == null)
                        continue;
                    // A hosted machine whose block is drawn by its renderer (not by a model) has no model quads of its own to draw here.
                    if (state.getRenderShape() != RenderShape.MODEL && cell.hosted(MicroCellBlockEntity.index(x, y, z)) != null)
                        continue;
                    // A full-size part at a quarter step: its core voxel draws the whole block from the part's min corner, its others nothing.
                    if (cell.weld(MicroCellBlockEntity.index(x, y, z)) < 0) {
                        var at = io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.voxel(cell.getBlockPos(), MicroCellBlockEntity.index(x, y, z));
                        var min = io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.min(level, at);
                        var core = io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.core(min, state);
                        if (core.equals(at)) {
                            var facing = io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.facing(state);
                            var home = cell;
                            poseStack.pushPose();
                            poseStack.translate((x + min.getX() - at.getX()) * s, (y + min.getY() - at.getY()) * s, (z + min.getZ() - at.getZ()) * s);
                            if (state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock)
                                BearingCaps.voxel(cell, home == null ? null : home.bearing(io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.index(core)),
                                        facing, partialTick, poseStack, buffers, light, overlay);
                            BakedModel whole = blocks.getBlockModel(state);
                            wireTint = 0;
                            // A shaft, cog, pulley, joint or hub turns about its axle with its core voxel's rotor.
                            int at0 = io.github.soundgoodizerfan.feedback.vehicle.micro.BigParts.index(core);
                            MicroRotor turning = home.rotor(at0);
                            if (turning != null && (state.getBlock() instanceof net.minecraft.world.level.block.RotatedPillarBlock
                                    || state.getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock
                                    || state.getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlock)) {
                                poseStack.translate(0.5f, 0.5f, 0.5f);
                                poseStack.mulPose((switch (facing.getAxis()) {
                                    case X -> Axis.XP;
                                    case Y -> Axis.YP;
                                    case Z -> Axis.ZP;
                                }).rotationDegrees(turning.angle(level.getGameTime(), partialTick)));
                                poseStack.translate(-0.5f, -0.5f, -0.5f);
                            }
                            // A hub wears the core's tire at full radius.
                            if (state.getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock hub) {
                                poseStack.translate(0.5f, 0.5f, 0.5f);
                                BlockState fitted = home.get(at0);
                                var tire = fitted == null ? null : io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock.tire(fitted);
                                if (tire != null)
                                    TireMesh.draw(poseStack, buffers, facing.getAxis(), hub.radius(false), Math.min(0.5, hub.radius(false) * 0.5),
                                            TireHubRenderer.colour(tire), light);
                                poseStack.translate(-0.5f, -0.5f, -0.5f);
                            }
                            for (RenderType type : whole.getRenderTypes(state, random, ModelData.EMPTY)) {
                                VertexConsumer out = buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false));
                                for (Direction side : Direction.values()) {
                                    random.setSeed(42L);
                                    draw(out, poseStack.last(), colors, level, cell.getBlockPos(), state, whole.getQuads(state, side, random, ModelData.EMPTY, type), light, overlay);
                                }
                                random.setSeed(42L);
                                draw(out, poseStack.last(), colors, level, cell.getBlockPos(), state, whole.getQuads(state, null, random, ModelData.EMPTY, type), light, overlay);
                            }
                            poseStack.popPose();
                        }
                        continue;
                    }
                    poseStack.pushPose();
                    poseStack.translate(x * s, y * s, z * s);
                    poseStack.scale(s, s, s);
                    MicroRotor rotor = cell.rotor(MicroCellBlockEntity.index(x, y, z));
                    if (rotor != null && state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.gearbox.GearboxBlock) {
                        // A gearbox's box stands; its stubs turn, as full size.
                        SpinningParts.gearbox(poseStack, buffers, light, overlay, rotor.angle(level.getGameTime(), partialTick), new int[]{x, y, z});
                        poseStack.popPose();
                        continue;
                    }
                    // A machine with moving parts: they are drawn here, and its still body with the other models below.
                    if (MachinePartsRenderer.draws(state))
                        MachinePartsRenderer.parts(poseStack, buffers, state,
                                rotor == null ? 0f : rotor.angle(level.getGameTime(), partialTick), 0xFFFFFF, light, overlay, new int[]{x, y, z});
                    if (rotor != null && state.getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED
                            && state.getBlock() instanceof Rotatable rotatable) {
                        poseStack.translate(0.5f, 0.5f, 0.5f);
                        poseStack.mulPose((switch (rotatable.getRotationAxis(state)) {
                            case X -> Axis.XP;
                            case Y -> Axis.YP;
                            case Z -> Axis.ZP;
                        }).rotationDegrees(rotor.angle(level.getGameTime(), partialTick)));
                        poseStack.translate(-0.5f, -0.5f, -0.5f);
                    }
                    if (state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock) {
                        BearingCaps.voxel(cell, cell.bearing(MicroCellBlockEntity.index(x, y, z)),
                                state.getValue(io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock.FACING),
                                partialTick, poseStack, buffers, light, overlay);
                        poseStack.popPose();
                        continue;
                    }
                    BakedModel model = blocks.getBlockModel(state);
                    // A wire voxel wears its conductor's colour: the cable's tint reads a block entity at a position, and a voxel has none there.
                    wireTint = cell.hosted(MicroCellBlockEntity.index(x, y, z)) instanceof io.github.soundgoodizerfan.feedback.machine.cable.CableBlockEntity wire
                            && wire.material() != null ? 0xFF000000 | io.github.soundgoodizerfan.feedback.modular.type.MaterialColors.of(wire.material()) : 0;
                    BlockState skin = cell.skin(MicroCellBlockEntity.index(x, y, z));
                    Look look = skin == null ? null : looks.computeIfAbsent(skin, k -> lookOf(k, random));
                    for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                        VertexConsumer out = buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false));
                        for (Direction side : Direction.values())
                            if (!hidden(cell, state, x, y, z, side)) {
                                random.setSeed(42L);
                                draw(out, poseStack.last(), colors, level, cell.getBlockPos(), skin != null ? skin : state,
                                        reskinned(MicroTexels.fit(model.getQuads(state, side, random, ModelData.EMPTY, type), x, y, z, N), look), light, overlay);
                            }
                        random.setSeed(42L);
                        draw(out, poseStack.last(), colors, level, cell.getBlockPos(), skin != null ? skin : state,
                                reskinned(MicroTexels.fit(model.getQuads(state, null, random, ModelData.EMPTY, type), x, y, z, N), look), light, overlay);
                    }
                    poseStack.popPose();
                }
    }

    /** What a skinned wedge wears on each of its six faces: the block's own sprite there and the tint index it asks for. */
    private record Look(TextureAtlasSprite[] sprite, int[] tint) {
    }

    private final java.util.Map<BlockState, Look> looks = new java.util.HashMap<>();

    /** The look of {@code skin}, read face by face from its model (a horizontal face with no quad takes the north one's; none at all, its particle). */
    private Look lookOf(BlockState skin, RandomSource random) {
        BakedModel model = blocks.getBlockModel(skin);
        TextureAtlasSprite[] sprites = new TextureAtlasSprite[6];
        int[] tints = new int[6];
        for (Direction d : Direction.values()) {
            random.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(skin, d, random, ModelData.EMPTY, null);
            if (quads.isEmpty() && d.getAxis().isHorizontal()) {
                random.setSeed(42L);
                quads = model.getQuads(skin, Direction.NORTH, random, ModelData.EMPTY, null);
            }
            sprites[d.ordinal()] = quads.isEmpty() ? model.getParticleIcon(ModelData.EMPTY) : quads.get(0).getSprite();
            tints[d.ordinal()] = quads.isEmpty() ? -1 : quads.get(0).getTintIndex();
        }
        return new Look(sprites, tints);
    }

    /** {@code quads} with their texture swapped for {@code to}, each corner's coordinates carried across the new sprite. */
    private static List<BakedQuad> reskinned(List<BakedQuad> quads, Look look) {
        if (look == null || quads.isEmpty())
            return quads;
        List<BakedQuad> out = new java.util.ArrayList<>(quads.size());
        for (BakedQuad q : quads) {
            TextureAtlasSprite from = q.getSprite();
            TextureAtlasSprite to = look.sprite()[q.getDirection().ordinal()];
            int[] v = q.getVertices().clone();
            float du = from.getU1() - from.getU0(), dv = from.getV1() - from.getV0();
            for (int k = 0; k < 4; k++) {
                float fu = du == 0 ? 0 : (Float.intBitsToFloat(v[k * 8 + 4]) - from.getU0()) / du;
                float fv = dv == 0 ? 0 : (Float.intBitsToFloat(v[k * 8 + 5]) - from.getV0()) / dv;
                v[k * 8 + 4] = Float.floatToRawIntBits(to.getU0() + (to.getU1() - to.getU0()) * fu);
                v[k * 8 + 5] = Float.floatToRawIntBits(to.getV0() + (to.getV1() - to.getV0()) * fv);
            }
            out.add(new BakedQuad(v, look.tint()[q.getDirection().ordinal()], q.getDirection(), to, q.isShade(), q.hasAmbientOcclusion()));
        }
        return out;
    }

    /** The colour the voxel being drawn wears whatever its block's tint says (a wire voxel's conductor), or 0 for none. */
    private static int wireTint;

    private static void draw(VertexConsumer out, PoseStack.Pose pose, BlockColors colors, Level level, BlockPos pos,
                             BlockState state, List<BakedQuad> quads, int light, int overlay) {
        for (BakedQuad quad : quads) {
            float r = 1f, g = 1f, b = 1f;
            if (quad.isTinted()) {
                int tint = wireTint != 0 ? wireTint : colors.getColor(state, level, pos, quad.getTintIndex());
                r = (tint >> 16 & 255) / 255f;
                g = (tint >> 8 & 255) / 255f;
                b = (tint & 255) / 255f;
            }
            out.putBulkData(pose, quad, r, g, b, 1f, light, overlay);
        }
    }

    /**
     * True if the voxel across {@code side} is in this cell and hides this one's face on that side:
     * a block whose face there is whole and opaque, or one that is its own like (glass in glass).
     */
    private static boolean hidden(MicroCellBlockEntity cell, BlockState state, int x, int y, int z, Direction side) {
        int nx = x + side.getStepX(), ny = y + side.getStepY(), nz = z + side.getStepZ();
        BlockState next;
        if (nx < 0 || ny < 0 || nz < 0 || nx >= N || ny >= N || nz >= N) {
            // On the cell's edge: the voxel across it is in the next cell, if that is one; else the block there hides the face if it is opaque and whole.
            if (cell.getLevel() == null)
                return false;
            BlockPos beside = cell.getBlockPos().relative(side);
            if (!(cell.getLevel().getBlockEntity(beside) instanceof MicroCellBlockEntity other)) {
                BlockState block = cell.getLevel().getBlockState(beside);
                return block.canOcclude() && block.getRenderShape() == RenderShape.MODEL
                        && Block.isFaceFull(block.getOcclusionShape(cell.getLevel(), beside), side.getOpposite());
            }
            int at = MicroCellBlockEntity.index(Math.floorMod(nx, N), Math.floorMod(ny, N), Math.floorMod(nz, N));
            // A hosted machine is drawn by its own renderer and may not fill its voxel: it hides nothing.
            if (other.hosted(at) != null)
                return false;
            next = other.get(at);
        } else {
            // A hosted machine is drawn by its own renderer and may not fill its voxel: it hides nothing.
            if (cell.hosted(MicroCellBlockEntity.index(nx, ny, nz)) != null)
                return false;
            next = cell.get(nx, ny, nz);
        }
        return next != null && (state.skipRendering(next, side)
                || next.canOcclude() && Block.isFaceFull(next.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), side.getOpposite()));
    }

    /**
     * The voxels are drawn inside the cell, but Sable poses the cell as part of a body, so the
     * frustum test gets a block of margin rather than the cell's own box.
     * shortcut: sized by eye, not checked against a rotated body in game; tighten if cells draw when off screen.
     */
    @Override
    public AABB getRenderBoundingBox(MicroCellBlockEntity cell) {
        return new AABB(cell.getBlockPos()).inflate(cell.springEnds().isEmpty() ? 1 : 10);
    }
}
