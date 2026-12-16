// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The hand's side of mounted instruments: sneak-use with one mounts it; an empty hand reads the one on a carrier's face, and
 * sneaking steps its mode or reads it on any block. Also keeps the store: samples, broken hosts, chunk sync, and the world events
 * the listening instruments want.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class InstrumentEvents {

    private InstrumentEvents() {
    }

    /** Whether nothing else already sits on this face: a mounted instrument, a sided fitting or an energy adapter. */
    public static boolean faceFree(Level level, BlockPos pos, Direction face) {
        if (InstrumentStore.get(level, pos, face) != null)
            return false;
        var be = level.getBlockEntity(pos);
        if (be instanceof Fittable fittable && fittable.hasSidedFitting(face))
            return false;
        return !(be instanceof AdaptedBlockEntity node) || node.adapters().at(face).isEmpty();
    }

    @SubscribeEvent
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Direction face = event.getFace();
        if (face == null || player.isSpectator())
            return;
        ItemStack stack = event.getItemStack();
        if (player.isSecondaryUseActive() && stack.getItem() instanceof Mountable instrument) {
            mount(event, player, stack, instrument, face);
            return;
        }
        if (stack.getItem() instanceof Mountable instrument && instrument.samplePeriod() == 0
                && event.getLevel().getBlockEntity(event.getPos()) instanceof SensorSeat) {
            event.setUseItem(net.neoforged.neoforge.common.util.TriState.FALSE);
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
            return;
        Level level = event.getLevel();
        Mount mount = InstrumentStore.get(level, event.getPos(), face);
        if (mount == null)
            return;
        boolean sneaking = player.isShiftKeyDown();
        if (!sneaking && !level.getBlockState(event.getPos()).is(FTags.INSTRUMENT_CARRIERS))
            return;
        if (!level.isClientSide) {
            if (sneaking && mount.instrument().cycleMode(mount, player))
                InstrumentStore.touched(mount);
            else if (sneaking || !mount.instrument().opens(mount, player))
                AimPayloads.report(player, event.getPos(), mount.readValue());
        }
        done(event);
    }

    private static void mount(PlayerInteractEvent.RightClickBlock event, Player player, ItemStack stack, Mountable instrument, Direction face) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!player.mayUseItemAt(pos, face, stack) || !faceFree(level, pos, face))
            return;
        Mount candidate = Mount.probe(level, pos, face, stack, player.getDirection());
        if (instrument.worldReader() && !candidate.onCarrier()) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable("message.feedback.instrument.needs_carrier"), true);
            done(event);
            return;
        }
        if (!instrument.mountsOn(candidate)) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable("message.feedback.instrument.refused"), true);
            done(event);
            return;
        }
        if (level instanceof ServerLevel server) {
            InstrumentStore.mount(server, pos, face, stack, player.getDirection());
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7f, 1.2f);
            if (!player.getAbilities().instabuild)
                stack.shrink(1);
        }
        done(event);
    }

    private static void done(PlayerInteractEvent.RightClickBlock event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level)
            InstrumentStore.dropAll(level, event.getPos());
    }

    @SubscribeEvent
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level)
            InstrumentStore.tick(level);
    }

    @SubscribeEvent
    private static void onGameEvent(VanillaGameEvent event) {
        if (event.getLevel() instanceof ServerLevel level)
            InstrumentStore.listening(level, (mount, listener) -> listener.heard(mount, event.getVanillaEvent(), event.getContext(), event.getEventPosition()));
    }

    @SubscribeEvent
    private static void onChunkSent(ChunkWatchEvent.Sent event) {
        if (event.getLevel() instanceof ServerLevel level)
            InstrumentStore.sendChunk(event.getPlayer(), level, event.getPos());
    }

    @SubscribeEvent
    private static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide())
            InstrumentStore.forgetClientChunk(event.getChunk().getPos());
    }

    @SubscribeEvent
    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide())
            InstrumentStore.clearClient();
    }
}
