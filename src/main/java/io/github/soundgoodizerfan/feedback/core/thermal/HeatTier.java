// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * How hot a plain block (one with no block entity, so it cannot be a {@link HeatSource}) burns. Which block is in which tier is data:
 * the block tag {@code feedback:heat/<tier>} and, for what flows, the fluid tag of the same name, so a pack adds a block by adding a line.
 * The heat reaches only what stands on it, through {@link #below}; a block entity that pushes heat to its sides is a {@link HeatSource}.
 * The same tiers answer "is this burning hot" for contact and ignition ({@link #isHot}), so one list says what is hot.
 */
public enum HeatTier {
    /** Rock hot through but with no flame: magma. Under a campfire, over a smouldering fire. */
    GLOWING("glowing", new Tu(600f)),
    /** Open fire, as hot as a campfire. */
    FLAME("flame", FTuning.FIRE_TU_CAMPFIRE),
    /** A blue flame, as hot as a soul campfire. */
    BLUE_FLAME("blue_flame", io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.FIRE_TU_SOUL_CAMPFIRE),
    /** Melt that does not cool: lava. */
    MOLTEN("molten", ThermalTuning.FIRE_TU_LAVA);

    private final Tu tu;
    private final TagKey<Block> blocks;
    private final TagKey<Fluid> fluids;

    HeatTier(String id, Tu tu) {
        this.tu = tu;
        this.blocks = TagKey.create(Registries.BLOCK, Feedback.id("heat/" + id));
        this.fluids = TagKey.create(Registries.FLUID, Feedback.id("heat/" + id));
    }

    public Tu tu() {
        return tu;
    }

    /** The hottest tier {@code state} (and the fluid in it) belongs to, or null for a block that is not a fire. */
    public static HeatTier of(BlockState state, FluidState fluid) {
        for (int i = values().length - 1; i >= 0; i--) {
            HeatTier t = values()[i];
            if (state.is(t.blocks) || fluid.is(t.fluids))
                return t;
        }
        return null;
    }

    /** What burns under {@code pos}: the tier of the block there, or null. */
    public static HeatTier below(Level level, BlockPos pos) {
        BlockPos under = pos.below();
        return of(level.getBlockState(under), level.getFluidState(under));
    }

    /** Whether the block {@code state} is in any tier: it burns what touches it and lights a gas. */
    public static boolean isHot(BlockState state) {
        return of(state, state.getFluidState()) != null;
    }
}
