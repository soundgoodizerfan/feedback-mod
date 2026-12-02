// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.mana;

import io.github.soundgoodizerfan.feedback.compat.botania.BotaniaMana;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws {@link ManaTuning#MANA_PER_SPARK} mana from the nearest Botania pool within {@link ManaTuning#POOL_REACH} blocks every
 * {@link ManaTuning#SPARK_EVERY} ticks and throws it as a spark at a Spark Collector touching it. It does not need a collector: with none,
 * or with one that cannot take the spark, the mana is simply spent (Botania's own functional flowers draw the same way). Without Botania it
 * does nothing. It is a Feedback block rather than a Botania flower subclass, so it needs no Botania type at compile time and has no
 * Botania binding tool: it finds its pool itself.
 */
public class AmperelliaBlockEntity extends BlockEntity {

    private BlockPos pool;

    public AmperelliaBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.AMPERELLIA.get(), pos, state);
    }

    public void tickServer() {
        if (!(level instanceof ServerLevel server) || !BotaniaMana.present() || level.getGameTime() % ManaTuning.SPARK_EVERY != 0)
            return;
        BlockEntity p = pool == null ? null : level.getBlockEntity(pool);
        if (!BotaniaMana.isPool(p)) {
            p = BotaniaMana.nearestPool(level, worldPosition, ManaTuning.POOL_REACH);
            pool = p == null ? null : p.getBlockPos();
        }
        if (p == null)
            return;
        int mana = BotaniaMana.draw(p, ManaTuning.MANA_PER_SPARK);
        if (mana <= 0)
            return;
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof AmperelliaCollectorBlockEntity c) {
                boolean caught = c.receiveSpark(mana);
                server.sendParticles(caught ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6,
                        worldPosition.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
                return;
            }
        }
    }
}
