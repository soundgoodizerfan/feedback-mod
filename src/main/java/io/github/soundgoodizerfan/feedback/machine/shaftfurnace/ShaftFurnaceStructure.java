// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaftfurnace;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The shaft furnace (level 3, stack mode): a hearth, a bosh and shaft courses stacked up, with tuyeres set in the sides anywhere and blown by
 * bellows. Height is the choice: the burden spends longer in the rising gas the more courses stand over the bosh. Never refused.
 */
public class ShaftFurnaceStructure extends Structure {

    public static final String HEARTH = "hearth", BOSH = "bosh", SHAFT = "shaft", TUYERE = "tuyere";

    public static final RoleRule RULE = new RoleRule(Direction.UP, ShaftFurnaceStructure::new, RoleRule.Slot.one(HEARTH),
            RoleRule.Slot.one(BOSH), RoleRule.Slot.many(SHAFT)).satellite(TUYERE);

    @Override
    public void tick(Level level) {
        List<Part> hearths = parts(HEARTH);
        if (!hearths.isEmpty() && hearths.get(0) instanceof HearthBlockEntity hearth)
            hearth.run(level, this);
    }
}
