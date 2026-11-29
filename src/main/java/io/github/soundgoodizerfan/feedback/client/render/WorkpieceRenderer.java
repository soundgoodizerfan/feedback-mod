// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.machine.ShopMachineBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The machine-shop machines' workpiece, lying on top of the machine -- {@link
 * MechanicalHammerRenderer}'s reason, six more times: a part-worked piece is meant to be readable
 * by eye. Also draws the data-node overlay, since the Lathe is a node and has only this renderer.
 */
public class WorkpieceRenderer<T extends ShopMachineBlockEntity> implements BlockEntityRenderer<T> {

    private final ItemRenderer itemRenderer;

    public WorkpieceRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    /** Whether a seated head is shown as its icon at the corner; a renderer that draws the head in place says no. */
    protected boolean showsHead() {
        return true;
    }

    @Override
    public void render(T machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // A seated roll, die, bit or wheel shows at the corner, so the machine reads as headed (the Hammer's and Press's heads stay inside).
        if (showsHead() && machine instanceof io.github.soundgoodizerfan.feedback.machine.HeadedShopMachineBlockEntity headed
                &&headed.getHead().get().getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead) {
            pose.pushPose();
            pose.translate(0.2f, machine.workpieceSurface() + 0.05f, 0.2f);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.3f, 0.3f, 0.3f);
            itemRenderer.renderStatic(headed.getHead().get(), ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                    machine.getLevel(), 0);
            pose.popPose();
        }
        // The lathe's carriage screw lies along the rail in front of the cutting bit; its own item model carries the metal tint and the thread form.
        if (machine instanceof io.github.soundgoodizerfan.feedback.machine.lathe.LatheBlockEntity lathe && !lathe.getScrew().isEmpty()) {
            pose.pushPose();
            pose.translate(0.59f, 0.86f, 0.66f);
            pose.mulPose(Axis.ZP.rotationDegrees(-45)); // the rod sprite runs along its diagonal; turn it level
            pose.scale(0.4f, 0.4f, 0.4f);
            itemRenderer.renderStatic(lathe.getScrew(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, machine.getLevel(), 0);
            pose.popPose();
        }
        ItemStack workpiece = machine.getWorkpiece();
        if (workpiece.isEmpty())
            return;
        pose.pushPose();
        pose.translate(0.5f, machine.workpieceSurface(), 0.5f);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.5f, 0.5f, 0.5f);
        itemRenderer.renderStatic(workpiece, ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                machine.getLevel(), 0);
        pose.popPose();
    }
}
