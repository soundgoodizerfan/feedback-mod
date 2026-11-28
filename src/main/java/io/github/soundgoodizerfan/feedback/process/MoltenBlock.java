// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * A molten metal (or glass, or slag) in the world: the one block class for every molten fluid, reading its melting point from its own
 * material file, never a block per metal's code.
 *
 * <p>It is what a breach in a smeltery wall spills, and what a copper bucket sets down. It burns what touches it as a piece at the
 * metal's melting point would ({@link HotContact}, so the band, not the metal's name, sets the damage), lights what can burn beside it,
 * and sets: on water at once, otherwise slowly as random ticks reach it. A set melt is a block of slag; a source drops the metal it held
 * as nuggets (a source is 1000 mB, a metal block 1296, so a block would duplicate 296 mB a cycle through the bucket).
 */
public class MoltenBlock extends LiquidBlock {

    /** A melt's temperature when no material file names its metal (a slag, a glass blend): about a bright orange heat. */
    private static final float UNKNOWN_MELT_TU = 1200f;
    /** Invented: one random tick in this many sets a melt, so a source of average luck sets in a couple of minutes. */
    private static final int SET_ONE_IN = 2;
    /** Invented: chance a random tick lights something beside the melt. */
    private static final int IGNITE_ONE_IN = 3;
    /** A nugget is one sixteenth of an ingot's 144 mB. */
    private static final int NUGGET_MB = 16;
    private static final int SOURCE_MB = 1000;

    private final String fluidName;

    public MoltenBlock(String fluidName, FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
        this.fluidName = fluidName;
    }

    /** The fluid's own lang key, so a lang file needs no second entry per metal. */
    @Override
    public String getDescriptionId() {
        return "fluid." + Feedback.MOD_ID + "." + fluidName;
    }

    /** The material this melt is, by the fluid's name ({@code molten_copper} is {@code copper}); null for a blend nobody has a file for. */
    private net.minecraft.resources.ResourceLocation materialId() {
        return Feedback.id(fluidName.startsWith("molten_") ? fluidName.substring("molten_".length()) : fluidName);
    }

    private float meltTu() {
        var material = MaterialTable.get().materials().get(materialId());
        return material == null ? UNKNOWN_MELT_TU : material.thermal().meltingPoint().map(Tu::value).orElse(UNKNOWN_MELT_TU);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living && level.getGameTime() % 10L == 0L)
            HotContact.burn(living, new Tu(meltTu()));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (io.github.soundgoodizerfan.feedback.registry.FMoltenBlocks.cool(fluidName))
            return;
        if (random.nextInt(IGNITE_ONE_IN) == 0)
            ignite(level, pos, random);
        if (random.nextInt(SET_ONE_IN) == 0)
            set(level, pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel server && !io.github.soundgoodizerfan.feedback.registry.FMoltenBlocks.cool(fluidName) && touchesWater(server, pos))
            set(server, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, fromPos, movedByPiston);
        if (level instanceof ServerLevel server && !io.github.soundgoodizerfan.feedback.registry.FMoltenBlocks.cool(fluidName) && touchesWater(server, pos))
            set(server, pos, state);
    }

    private static boolean touchesWater(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values())
            if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER))
                return true;
        return false;
    }

    /** Lights an air cell beside the melt that touches something flammable, as lava does. */
    private static void ignite(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK))
            return;
        BlockPos cell = pos.relative(Direction.getRandom(random));
        if (!level.getBlockState(cell).isAir())
            return;
        for (Direction d : Direction.values()) {
            BlockPos next = cell.relative(d);
            if (!next.equals(pos) && level.getBlockState(next).isFlammable(level, next, d.getOpposite())) {
                level.setBlockAndUpdate(cell, BaseFireBlock.getState(level, cell));
                return;
            }
        }
    }

    /** Sets the melt into slag; a source also gives back the metal it held, as nuggets. */
    private void set(ServerLevel level, BlockPos pos, BlockState state) {
        boolean source = state.getFluidState().isSource();
        level.setBlockAndUpdate(pos, FBlocks.SLAG.get().defaultBlockState());
        level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.01);
        if (!source)
            return;
        var id = materialId();
        var material = MaterialTable.get().materials().get(id);
        if (material == null)
            return;
        var nugget = material.items(id).get("nugget");
        if (nugget != null)
            Block.popResource(level, pos, new ItemStack(nugget, SOURCE_MB / NUGGET_MB));
    }
}
