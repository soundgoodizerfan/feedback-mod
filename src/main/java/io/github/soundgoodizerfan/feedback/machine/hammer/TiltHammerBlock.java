// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.hammer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A wooden helve rocking on posts over a cobblestone anvil, with a cast iron head fixed to its end. The same machine as the
 * Mechanical Hammer (the same block entity, linkage and cam), with one difference: the head is cast into the beam, so it is
 * seated when the block is placed, no head can be put in, and the head cannot be taken out. It wears and is welded like any head.
 */
public class TiltHammerBlock extends MechanicalHammerBlock {

    /** The metal the head is cast in: a bar of it, cast in the head mould, needs no forging. */
    private static final ResourceLocation HEAD_METAL = Feedback.id("cast_iron");

    /** Mirrors models/block/tilt_hammer.json (and scripts/art_slice_thermo.py) plus the head at rest: slab, two posts, log beam, head, rod. */
    private static final int[][] BOXES = {{0, 0, 0, 16, 3, 16}, {1, 3, 7, 3, 12, 9}, {13, 3, 7, 15, 12, 9}, {0, 12, 6, 16, 15, 10},
            {3, 6, 4, 13, 12, 12}, {7, 12, 7, 9, 16, 9}};
    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = shape();

    private static net.minecraft.world.phys.shapes.VoxelShape shape() {
        net.minecraft.world.phys.shapes.VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
        for (int[] b : BOXES)
            s = net.minecraft.world.phys.shapes.Shapes.or(s, net.minecraft.world.level.block.Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        return s;
    }

    public TiltHammerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState state,
                                                                  net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                                                                  net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPE;
    }

    @Override
    boolean fixedHead() {
        return true;
    }

    /** The head this hammer comes with: a loose hammer head part of {@link #HEAD_METAL}, or empty while the tables are not loaded. */
    static ItemStack castHead() {
        var starter = ToolDesigns.starter(Feedback.id("hand_hammer"), ModularTypes.known(), FormItems.materials());
        var part = starter.map(d -> d.part("H"));
        if (part.isEmpty() || part.get() == null || !FormItems.materials().containsKey(HEAD_METAL))
            return ItemStack.EMPTY;
        ModularDesign.Part p = part.get();
        ItemStack head = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Feedback.id("head_blank")));
        head.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.MADE_OF.get(),
                new io.github.soundgoodizerfan.feedback.process.MadeOf(HEAD_METAL, p.form(), p.count(), p.variant(), p.flaw(), p.measures()));
        return head;
    }
}
