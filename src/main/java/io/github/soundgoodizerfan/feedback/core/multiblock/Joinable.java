// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A block entity that joins touching blocks of its kind into one {@link JoinedStructure}. Not a
 * {@link Part}: a part has a role in a stack or a pattern, and the role name would clash with
 * kinds that already have their own (an electric node's role). Call {@link Multiblocks#load} from
 * {@code onLoad} and {@link Multiblocks#remove} from {@code setRemoved}, server side only.
 */
public interface Joinable {

    /** The rule this block joins under; blocks of one kind share one instance. Null when it does not join (now). */
    @Nullable
    JoinRule join();

    @Nullable
    Structure structure();

    void setStructure(@Nullable Structure structure);

    default BlockPos pos() {
        return ((BlockEntity) this).getBlockPos();
    }
}
