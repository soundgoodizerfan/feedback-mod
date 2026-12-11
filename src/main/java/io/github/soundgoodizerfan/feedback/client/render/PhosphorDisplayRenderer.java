// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlockEntity;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Phosphor Display screen's text from its origin tile, across every tile of the screen: a fixed grid of
 * {@code COLS x ROWS} character cells per tile, each glyph centred in its cell, full bright in the screen's colour. Other tiles
 * draw nothing. Works in a frame where the face looks south (viewer's right is +x, up is +y), turned to the block's facing.
 */
public class PhosphorDisplayRenderer implements BlockEntityRenderer<PhosphorDisplayBlockEntity> {

    /** Font units per block: a cell is {@code UNITS / COLS} wide (a glyph is up to 6) and {@code UNITS / ROWS} tall (a glyph is 8). */
    private static final float UNITS = 96f;
    private static final float CELL_W = UNITS / PhosphorDisplayBlockEntity.COLS, CELL_H = UNITS / PhosphorDisplayBlockEntity.ROWS;

    private final Font font;

    public PhosphorDisplayRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    public void render(PhosphorDisplayBlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (tile.getLevel() == null)
            return;
        PhosphorDisplayBlockEntity.Screen screen = tile.screen();
        if (!screen.origin().equals(tile.getBlockPos()))
            return;
        List<String> rows = tile.rows();
        if (rows.isEmpty())
            return;
        pose.pushPose();
        pose.translate(0.5f, 0f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-screen.facing().toYRot()));
        pose.translate(-0.5f, screen.height(), 0.502f);
        pose.scale(1f / UNITS, -1f / UNITS, 1f / UNITS);
        int color = 0xFF000000 | tile.color();
        for (int r = 0; r < Math.min(rows.size(), screen.rows()); r++) {
            String line = rows.get(r);
            for (int c = 0; c < Math.min(line.length(), screen.cols()); c++) {
                char ch = line.charAt(c);
                if (ch == ' ')
                    continue;
                String glyph = String.valueOf(ch);
                float x = c * CELL_W + (CELL_W - font.width(glyph)) / 2f;
                font.drawInBatch(glyph, x, r * CELL_H + (CELL_H - 8f) / 2f, color, false, pose.last().pose(), buffer,
                        Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            }
        }
        pose.popPose();
    }

    /** A screen draws past its own tile. */
    @Override
    public AABB getRenderBoundingBox(PhosphorDisplayBlockEntity tile) {
        int n = PhosphorDisplayBlockEntity.MAX_TILES;
        return new AABB(tile.getBlockPos()).inflate(n);
    }
}
