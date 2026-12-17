// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.dam;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;

import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;

/**
 * The dam and penstock (level 2, stack mode): a turbine house at the bottom, penstock lengths over it and an intake on top. Power is the head,
 * the blocks from the intake down to the house; two sources make endless water, so volume is no limit and a taller penstock is the only way to
 * more. An intake with no water against it gives nothing. Never refused.
 */
public class DamStructure extends Structure {

    public static final String HOUSE = "house", PENSTOCK = "penstock", INTAKE = "intake";

    public static final RoleRule RULE = new RoleRule(Direction.UP, DamStructure::new, RoleRule.Slot.one(HOUSE),
            new RoleRule.Slot(PENSTOCK, 0, Integer.MAX_VALUE), new RoleRule.Slot(INTAKE, 0, 1));

    @Override
    public void tick(Level level) {
        List<Part> houses = parts(HOUSE);
        if (houses.isEmpty() || !(houses.get(0) instanceof TurbineHouseBlockEntity house))
            return;
        boolean wet = false;
        for (Part intake : parts(INTAKE))
            for (Direction d : Direction.values())
                if (d != Direction.DOWN && level.getFluidState(intake.pos().relative(d)).is(FluidTags.WATER))
                    wet = true;
        // Head: the blocks from the house up to the intake (a house alone with no intake has none).
        house.feed(parts(INTAKE).isEmpty() ? 0 : count(PENSTOCK) + 1, wet);
    }
}
