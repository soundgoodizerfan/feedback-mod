// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.occultism;

import io.github.soundgoodizerfan.feedback.core.hazard.RadiationEmitter;
import io.github.soundgoodizerfan.feedback.machine.reactor.CoreSlagBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A plutonium sphere in a bound demon's shell. Alone it multiplies neutrons below criticality and idles with a small dose; every living
 * body within reach reflects some back (water in a body), and so does each neutron reflector block against it. Once the multiplication
 * reaches one the core flashes: a lethal burst of dose, then it is spent slag. Invented figures, tuned so a crowd or two reflectors set it off.
 */
public class DemonCoreBlockEntity extends BlockEntity implements RadiationEmitter {

    private static final float BASE_K = 0.5f, BODY_K = 0.05f, REFLECTOR_K = 0.15f;
    private static final int BODY_CAP = 12, BODY_REACH = 4, CHECK_TICKS = 10;
    /** Dose rate at idle, divided by (1 - k): the subcritical multiplication of the source. */
    private static final float IDLE_RU = 8f, FLASH_RU = 4000f;

    private float k = BASE_K;

    public DemonCoreBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.DEMON_CORE.get(), pos, state);
    }

    public void tick(Level level) {
        if (!(level instanceof ServerLevel server) || server.getGameTime() % CHECK_TICKS != 0)
            return;
        int bodies = Math.min(BODY_CAP, server.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(BODY_REACH)).size());
        int reflectors = 0;
        for (Direction d : Direction.values())
            if (server.getBlockState(worldPosition.relative(d)).is(FBlocks.NEUTRON_REFLECTOR.get()))
                reflectors++;
        k = BASE_K + BODY_K * bodies + REFLECTOR_K * reflectors;
        if (k >= 1f)
            flash(server);
    }

    private void flash(ServerLevel server) {
        server.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 4f, 0.6f);
        server.setBlock(worldPosition, FBlocks.CORE_SLAG.get().defaultBlockState(), 3);
        if (server.getBlockEntity(worldPosition) instanceof CoreSlagBlockEntity slag)
            slag.stamp(FLASH_RU, server.getGameTime());
    }

    @Override
    public float radiationRu() {
        return IDLE_RU / Math.max(0.05f, 1f - k);
    }
}
