// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.extraction;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The solvent-extraction column (level 2, stack mode): a feed at the bottom and stages stacked on it. Each stage recovers half of what the
 * one below left, so stage count sets how clean and how complete the plutonium comes out. Never refused: a feed with no stage runs and
 * recovers nothing.
 */
public class ExtractionStructure extends Structure {

    public static final String FEED = "feed", STAGE = "stage";

    public static final RoleRule RULE = new RoleRule(Direction.UP, ExtractionStructure::new, RoleRule.Slot.one(FEED), new RoleRule.Slot(STAGE, 0, Integer.MAX_VALUE));

    @Override
    public void tick(Level level) {
        List<Part> feeds = parts(FEED);
        if (!feeds.isEmpty() && feeds.get(0) instanceof ExtractionFeedBlockEntity feed)
            feed.run(level, count(STAGE));
    }
}
