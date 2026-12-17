// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.turbinestage;

import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Multistage turbine (level 2, stack mode along the shaft): rotor stages in a row, each pulling the previous stage's exhaust. One rule
 * per axis, since a stage lies along whichever axis its shaft runs. The structure ticks the wear once per level tick; the work each
 * stage does is its own (it is a steam engine on the shaft).
 */
public class TurbineStageStructure extends Structure {

    public static final String STAGE = "stage";

    public static final RoleRule X = new RoleRule(Direction.EAST, TurbineStageStructure::new, RoleRule.Slot.many(STAGE)),
            Y = new RoleRule(Direction.UP, TurbineStageStructure::new, RoleRule.Slot.many(STAGE)),
            Z = new RoleRule(Direction.SOUTH, TurbineStageStructure::new, RoleRule.Slot.many(STAGE));

    public static RoleRule of(Direction.Axis axis) {
        return switch (axis) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    public void tick(Level level) {
        for (Part p : members())
            if (p instanceof TurbineStageBlockEntity stage)
                stage.wear();
    }
}
