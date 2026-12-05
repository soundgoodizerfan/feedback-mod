// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Sponge (Brine: takes water in) and Shed (Oleum: turns it away). A tool in the main hand or a boot with {@code sponge} slowly drinks the
 * water source it touches: the one it points at, or the one the wearer stands in, at most one block a second. With {@code shed}, water and
 * lava flow back from the holder: the cells around the holder's feet and head, as far as the level, are kept clear of fluid. The
 * checks run every few ticks and do nothing without a part that carries the kind.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpongeKinds {

    /** Ticks between drinks, and between sweeps of the shed cells. [OPEN] until played */
    private static final int DRINK_EVERY = 20, SWEEP_EVERY = 5;
    /** Reach of a held sponge, and the most cells out a shed holds fluid back. [OPEN] until played */
    private static final double REACH = 4.0;
    private static final int SHED_MOST = 3;

    private SpongeKinds() {
    }

    private static int level(Player player, String kind) {
        return TideKinds.level(player.getMainHandItem(), kind) + TideKinds.level(player.getItemBySlot(EquipmentSlot.FEET), kind);
    }

    private static boolean drink(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.WATER) && state.getFluidState().isSource()) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide || player.isSpectator())
            return;
        if (player.tickCount % DRINK_EVERY == 0 && level(player, "sponge") > 0) {
            HitResult hit = player.pick(REACH, 0f, true);
            if (!(hit instanceof BlockHitResult block && drink(level, block.getBlockPos()))
                    && !drink(level, player.blockPosition()))
                drink(level, BlockPos.containing(player.getEyePosition()));
        }
        if (player.tickCount % SWEEP_EVERY == 0) {
            int shed = Math.min(SHED_MOST, level(player, "shed"));
            if (shed > 0) {
                BlockPos at = player.blockPosition();
                for (int dx = -shed; dx <= shed; dx++)
                    for (int dz = -shed; dz <= shed; dz++)
                        for (int dy = 0; dy <= 1; dy++) {
                            BlockPos pos = at.offset(dx, dy, dz);
                            BlockState state = level.getBlockState(pos);
                            if (state.getBlock() instanceof LiquidBlock && !state.getFluidState().isEmpty())
                                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        }
            }
        }
    }
}
