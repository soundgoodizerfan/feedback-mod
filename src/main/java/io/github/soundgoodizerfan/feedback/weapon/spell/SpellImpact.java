// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where a spell-carrying round came down.
 *
 * @param entity    the body struck, or null.
 * @param block     the block struck, or null (a body, or a shell that burst in the air).
 * @param face      the face of {@code block} struck, or null.
 * @param direction the way the round was going, unit length.
 */
public record SpellImpact(ServerLevel level, Vec3 at, @Nullable Entity entity, @Nullable BlockPos block, @Nullable Direction face,
                          Vec3 direction) {

    /** The impact as vanilla's hit result; a burst in the air is a hit on the air it burst in. */
    public HitResult hitResult() {
        if (entity != null)
            return new EntityHitResult(entity, at);
        if (block != null)
            return new BlockHitResult(at, face == null ? Direction.UP : face, block, false);
        return new BlockHitResult(at, Direction.UP, BlockPos.containing(at), false);
    }
}
