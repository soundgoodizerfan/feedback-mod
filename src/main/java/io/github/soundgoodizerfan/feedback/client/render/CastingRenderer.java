// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlockEntity;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

/**
 * The casting receivers' contents: the basin's four molds in a 2x2 grid (or its open pool) and the table's one mold in its recess. Each mold
 * draws its melt at fill height, warming from the cold tint of the fluid to the glow colour of the piece's temperature, and once set draws as
 * the solid piece it makes. One translucent buffer per block entity. The glow overlay stays with {@link GlowRenderer}, drawn first.
 */
public final class CastingRenderer {

    private static final float PX = 1f / 16f;
    /** Basin: floor top, the 2x2 mold cells (centres and half size), the depth of an impression and the open pool's deepest surface. */
    private static final float BASIN_FLOOR = 4 * PX, CELL_HALF = 2.5f * PX, MOLD_DEPTH = 1.5f * PX, POOL_MAX_Y = 12 * PX;
    /** Table: the recess floor, its depth to the top surface (y 16) and its half width (12x12 centred). */
    private static final float TABLE_FLOOR = 15 * PX, TABLE_DEPTH = 1 * PX, RECESS_HALF = 6 * PX;
    /** Width of a mold or casting laid in the table recess: three quarters of it, so the sprite sits inside the rim. */
    private static final float TABLE_ITEM = 1.5f * RECESS_HALF;
    private static final float LIFT = 0.004f;

    private CastingRenderer() {
    }

    /** The surface a faucet's stream lands on, in block units from the receiver's origin; NaN where it is not a Feedback receiver. */
    public static float surfaceY(BlockEntity be) {
        var level = be.getLevel();
        if (level == null)
            return Float.NaN;
        if (be instanceof CastingBasinBlockEntity basin) {
            float top = BASIN_FLOOR;
            boolean molds = false;
            for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++) {
                var mold = basin.getItem(i);
                if (mold.getItem() instanceof MoldItem) {
                    molds = true;
                    top = Math.max(top, BASIN_FLOOR + MOLD_DEPTH * fill(mold));
                }
            }
            return molds ? top : poolY(basin);
        }
        if (be instanceof CastingTableBlockEntity table) {
            var slot = table.slot();
            return slot.getItem() instanceof MoldItem ? TABLE_FLOOR + TABLE_DEPTH * fill(slot) : TABLE_FLOOR + LIFT;
        }
        return Float.NaN;
    }

    private static float fill(ItemStack mold) {
        int cap = MoldItem.capacity(mold);
        return cap <= 0 ? 0f : Mth.clamp(MoldItem.contentOf(mold).getAmount() / (float) cap, 0f, 1f);
    }

    private static float poolY(CastingBasinBlockEntity basin) {
        float f = Mth.clamp(basin.pool().getAmount() / (float) MachineTuning.BASIN_POOL_MB, 0f, 1f);
        return BASIN_FLOOR + (POOL_MAX_Y - BASIN_FLOOR) * Math.max(f, 0.05f);
    }

    // --- basin ---------------------------------------------------------------------------------

    public static class Basin implements BlockEntityRenderer<CastingBasinBlockEntity> {
        private final GlowRenderer<CastingBasinBlockEntity> glow;

        public Basin(BlockEntityRendererProvider.Context context) {
            glow = new GlowRenderer<>(context);
        }

        @Override
        public void render(CastingBasinBlockEntity basin, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            glow.render(basin, partialTick, pose, buffers, light, overlay);
            var level = basin.getLevel();
            if (level == null)
                return;
            var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
            VertexConsumer quads = null;
            boolean molds = false;
            for (int i = 0; i < CastingBasinBlockEntity.SLOTS; i++) {
                ItemStack mold = basin.getItem(i);
                if (!(mold.getItem() instanceof MoldItem))
                    continue;
                molds = true;
                float cx = (5 + (i & 1) * 6) * PX, cz = (5 + (i >> 1) * 6) * PX;
                flatItem(mold, cx, BASIN_FLOOR + LIFT, cz, 6 * PX, pose, buffers, light, level);
                var content = MoldItem.contentOf(mold);
                if (content.isEmpty())
                    continue;
                if (MoldItem.isSet(mold, level)) {
                    var made = MoldItem.casting(mold).map(c -> c.result()).orElse(ItemStack.EMPTY);
                    if (!made.isEmpty()) {
                        flatItem(made, cx, BASIN_FLOOR + 3 * LIFT, cz, 6 * PX, pose, buffers, light, level);
                        continue;
                    }
                }
                if (quads == null)
                    quads = buffers.getBuffer(RenderType.translucent());
                float tu = ItemHeat.get(mold, level).value();
                liquid(quads, pose.last().pose(), atlas, content.copy(), tu, cx - CELL_HALF, cz - CELL_HALF, cx + CELL_HALF, cz + CELL_HALF,
                        BASIN_FLOOR + 2 * LIFT + MOLD_DEPTH * fill(mold), light);
            }
            if (molds || basin.pool().isEmpty())
                return;
            FluidStack pool = basin.pool();
            float tu = basin.getTemperature().value();
            var melt = CastingTable.get().melt(pool);
            if (melt.isPresent() && pool.getAmount() >= MachineTuning.BASIN_POOL_MB && tu <= melt.get().freezing().value()) {
                var items = melt.get().material().items(melt.get().id());
                var block = items.get("block");
                if (block instanceof BlockItem) {
                    pose.pushPose();
                    pose.translate(0.5, BASIN_FLOOR, 0.5);
                    pose.scale(0.75f, 0.75f, 0.75f);
                    pose.translate(0, 0.5, 0);
                    Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(block), ItemDisplayContext.NONE, light, overlay,
                            pose, buffers, level, 0);
                    pose.popPose();
                    return;
                }
            }
            quads = buffers.getBuffer(RenderType.translucent());
            liquid(quads, pose.last().pose(), atlas, pool, tu, 2 * PX + LIFT, 2 * PX + LIFT, 14 * PX - LIFT, 14 * PX - LIFT, poolY(basin), light);
        }
    }

    // --- table ---------------------------------------------------------------------------------

    public static class Table implements BlockEntityRenderer<CastingTableBlockEntity> {
        private final GlowRenderer<CastingTableBlockEntity> glow;

        public Table(BlockEntityRendererProvider.Context context) {
            glow = new GlowRenderer<>(context);
        }

        @Override
        public void render(CastingTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            glow.render(table, partialTick, pose, buffers, light, overlay);
            var level = table.getLevel();
            ItemStack slot = table.slot();
            if (level == null || slot.isEmpty())
                return;
            flatItem(slot, 0.5f, TABLE_FLOOR + LIFT, 0.5f, TABLE_ITEM, pose, buffers, light, level);
            if (!(slot.getItem() instanceof MoldItem))
                return;
            var content = MoldItem.contentOf(slot);
            if (content.isEmpty())
                return;
            if (MoldItem.isSet(slot, level)) {
                var made = MoldItem.casting(slot).map(c -> c.result()).orElse(ItemStack.EMPTY);
                if (!made.isEmpty()) {
                    flatItem(made, 0.5f, TABLE_FLOOR + 3 * LIFT, 0.5f, TABLE_ITEM, pose, buffers, light, level);
                    return;
                }
            }
            var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
            float h = Math.max(fill(slot), 0.1f);
            liquid(buffers.getBuffer(RenderType.translucent()), pose.last().pose(), atlas, content.copy(), ItemHeat.get(slot, level).value(),
                    0.5f - RECESS_HALF + 0.5f * PX, 0.5f - RECESS_HALF + 0.5f * PX, 0.5f + RECESS_HALF - 0.5f * PX, 0.5f + RECESS_HALF - 0.5f * PX,
                    TABLE_FLOOR + 2 * LIFT + (TABLE_DEPTH - 2 * LIFT) * h, light);
        }
    }

    // --- drawing ------------------------------------------------------------------------------

    /** An item laid flat, {@code width} blocks across, its centre at (cx, y, cz). FIXED draws a sprite at half size, hence the doubling. */
    private static void flatItem(ItemStack stack, float cx, float y, float cz, float width, PoseStack pose, MultiBufferSource buffers, int light,
                                 net.minecraft.world.level.Level level) {
        pose.pushPose();
        pose.translate(cx, y, cz);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90f));
        pose.scale(2f * width, 2f * width, 2f * width);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                pose, buffers, level, 0);
        pose.popPose();
    }

    /** One surface quad of {@code fluid}: its own colour where cold, the glow colour of {@code tu} where hot, full bright while glowing. */
    private static void liquid(VertexConsumer c, Matrix4f m, java.util.function.Function<net.minecraft.resources.ResourceLocation, TextureAtlasSprite> atlas,
                               FluidStack fluid, float tu, float x0, float z0, float x1, float z1, float y, int light) {
        var ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite s = atlas.apply(ext.getStillTexture(fluid));
        int rgb = GlowColours.heated(ext.getTintColor(fluid) & 0xFFFFFF, tu);
        int lit = Incandescence.light(tu) > 0 ? LightTexture.FULL_BRIGHT : light;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
        c.addVertex(m, x0, y, z0).setColor(r, g, b, 242).setUv(u0, v0).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, x0, y, z1).setColor(r, g, b, 242).setUv(u0, v1).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, x1, y, z1).setColor(r, g, b, 242).setUv(u1, v1).setLight(lit).setNormal(0f, 1f, 0f);
        c.addVertex(m, x1, y, z0).setColor(r, g, b, 242).setUv(u1, v0).setLight(lit).setNormal(0f, 1f, 0f);
    }
}
