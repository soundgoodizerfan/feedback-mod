// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Other mods' campfires built on the vanilla campfire block, run as Feedback campfires: they keep their block and look. Which ones is the
 * block tag {@code feedback:foreign_campfires}; {@code mixin/CampfireTakeoverMixin} does the swap and the campfire entity type accepts them.
 */
public final class ForeignCampfires {

    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK, Feedback.id("foreign_campfires"));

    private ForeignCampfires() {
    }
}
