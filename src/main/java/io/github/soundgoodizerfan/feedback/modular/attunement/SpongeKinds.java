// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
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
 * checks run every few ticks and do nothing without a part that carries the kind. A source block shed is only held back, as frost walker's
 * ice is: it is remembered and put back once the holder has gone beyond reach of it or no longer carries the kind (and on server stop);
 * flowing fluid is simply pushed back.
 *
 * <p>shortcut: a crash leaves the held-back sources missing; upgrade with a saved list swept on load.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpongeKinds {

    /** Ticks between drinks, and between sweeps of the shed cells. [OPEN] until played */
    private static final int DRINK_EVERY = 20, SWEEP_EVERY = 5;
    /** Reach of a held sponge, and the most cells out a shed holds fluid back. [OPEN] until played */
    private static final double REACH = 4.0;
    private static final int SHED_MOST = 3;

    private record Held(BlockState state, UUID owner) {
    }

    /** Source blocks shed, by dimension: put back when their holder has moved on. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, Held>> HELD = new HashMap<>();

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
            int shed = Math.min(SHED_MOST, level(player, "fluid_shed"));
            if (shed > 0) {
                BlockPos at = player.blockPosition();
                for (int dx = -shed; dx <= shed; dx++)
                    for (int dz = -shed; dz <= shed; dz++)
                        for (int dy = 0; dy <= 1; dy++) {
                            BlockPos pos = at.offset(dx, dy, dz);
                            BlockState state = level.getBlockState(pos);
                            if (!(state.getBlock() instanceof LiquidBlock) || state.getFluidState().isEmpty())
                                continue;
                            if (state.getFluidState().isSource())
                                HELD.computeIfAbsent(level.dimension(), k -> new HashMap<>()).putIfAbsent(pos.immutable(), new Held(state, player.getUUID()));
                            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        }
            }
        }
    }

    /** Put back every held source whose holder is gone, has moved beyond reach of it or no longer carries a shed part. */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SWEEP_EVERY != 0)
            return;
        Map<BlockPos, Held> held = HELD.get(level.dimension());
        if (held == null)
            return;
        Map<UUID, Integer> carrying = new HashMap<>();
        for (Iterator<Map.Entry<BlockPos, Held>> it = held.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, Held> e = it.next();
            Player owner = level.getPlayerByUUID(e.getValue().owner());
            int shed = owner == null ? 0 : carrying.computeIfAbsent(owner.getUUID(), k -> Math.min(SHED_MOST, level(owner, "fluid_shed")));
            double reach = shed + 2.0;
            if (shed > 0 && owner.distanceToSqr(e.getKey().getX() + 0.5, e.getKey().getY() + 0.5, e.getKey().getZ() + 0.5) <= reach * reach)
                continue;
            restore(level, e.getKey(), e.getValue());
            it.remove();
        }
    }

    private static void restore(ServerLevel level, BlockPos pos, Held held) {
        BlockState now = level.getBlockState(pos);
        if (now.isAir() || now.getBlock() instanceof LiquidBlock)
            level.setBlockAndUpdate(pos, held.state());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Map<BlockPos, Held> held = HELD.remove(level.dimension());
            if (held != null)
                held.forEach((pos, h) -> restore(level, pos, h));
        }
    }
}
