// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a block is as a smeltery wall: its material's service temperature and conductivity, never its id. A block counts when it is a
 * full cube made of a material whose file gives a service temperature; the smeltery's own drain and controller count and never limit.
 * A block's material is the one whose {@code forms} (or generated forms) name its item, cached per block until the material tables reload.
 */
public final class SmelteryWalls {

    /** The two figures a wall cell contributes: the hottest it holds, and how readily heat passes. */
    public record Wall(float serviceTu, float conductivity) {
    }

    /** Marks a block that is part of a box machine's own wall (a controller, a drain, an oven hatch): it counts as wall and never limits it. */
    public interface Fitting {
    }

    /** A part of the smeltery that stands in the wall and never limits it. */
    private static final Wall OWN = new Wall(Float.MAX_VALUE, SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu());

    private static final Map<Block, Optional<Wall>> CACHE = new HashMap<>();
    private static int generation = -1;

    private SmelteryWalls() {
    }

    @Nullable
    public static Wall of(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof Fitting)
            return OWN;
        if (state.isAir() || !state.isCollisionShapeFullBlock(level, pos))
            return null;
        if (generation != MaterialTable.generation()) {
            CACHE.clear();
            generation = MaterialTable.generation();
        }
        return CACHE.computeIfAbsent(state.getBlock(), SmelteryWalls::figures).orElse(null);
    }

    private static Optional<Wall> figures(Block block) {
        return Material.find(MaterialTable.get().materials(), block.asItem()).flatMap(found -> {
            var thermal = found.material().thermal();
            return thermal.serviceTemperature().map(tu -> new Wall(tu.value(),
                    thermal.conductivity().map(c -> c.workPerTickPerTu()).orElse(SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu())));
        });
    }
}
