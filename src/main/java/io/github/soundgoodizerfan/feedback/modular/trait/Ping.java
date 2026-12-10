// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.net.PingPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ping! The prospector's pick: right click taps the rock and outlines, through the stone and to the wielder alone, every
 * ore within {@code range_per_stick} blocks (default 4) for each stick of the haft, for {@code seconds} (default 6), and
 * the hidden water, lava and hollows nearby. It is an instrument: it reads and never mines faster. Cost:
 * {@code cooldown_ticks} (default 200) between pings and {@code wear} (default 4) per ping. Ore is a block tag and a
 * liquid its fluid's, never an id; {@code max_found} (default 64) nearest ores and {@code max_hidden} (default 48)
 * nearest hazards are sent.
 */
public final class Ping implements ModularTrait {

    /** What a hidden place holds, as the client colours it. */
    public static final int WATER = 0, LAVA = 1, HOLLOW = 2;
    /** Open air this close to the wielder is the room they stand in. */
    private static final double OWN_ROOM = 4;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack weapon, Params params) {
        if (!(player instanceof ServerPlayer sp) || player.getCooldowns().isOnCooldown(weapon.getItem()))
            return InteractionResultHolder.pass(weapon);
        // A longer haft is a longer sounding rod: the range is so many blocks for each stick of it.
        var design = ModularStacks.build(weapon);
        var haft = design == null ? null : design.fill("haft");
        int range = (int) (params.get("range_per_stick", 4) * (haft == null ? 1 : Math.max(1, haft.count())));
        BlockPos centre = player.blockPosition();
        List<BlockPos> ores = new ArrayList<>();
        List<PingPayload.Hidden> hidden = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-range, -range, -range), centre.offset(range, range, range))) {
            double d = pos.distSqr(centre);
            if (d > (double) range * range)
                continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(Tags.Blocks.ORES))
                ores.add(pos.immutable());
            else if (state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA))
                hidden.add(new PingPayload.Hidden(pos.immutable(), LAVA));
            else if (state.getFluidState().is(net.minecraft.tags.FluidTags.WATER))
                hidden.add(new PingPayload.Hidden(pos.immutable(), WATER));
            else if (state.isAir() && d > OWN_ROOM * OWN_ROOM && !level.canSeeSky(pos)
                    && level.getBlockState(pos.below()).isSolidRender(level, pos.below()))
                hidden.add(new PingPayload.Hidden(pos.immutable(), HOLLOW));
        }
        ores.sort(Comparator.comparingDouble(p -> p.distSqr(centre)));
        hidden.sort(Comparator.comparingDouble(h -> h.pos().distSqr(centre)));
        ores = ores.subList(0, Math.min(ores.size(), (int) params.get("max_found", 64)));
        hidden = hidden.subList(0, Math.min(hidden.size(), (int) params.get("max_hidden", 48)));

        PacketDistributor.sendToPlayer(sp, new PingPayload(List.copyOf(ores), List.copyOf(hidden),
                (int) (params.get("seconds", 6) * FTuning.TICKS_PER_SECOND)));
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 0.6f);
        player.getCooldowns().addCooldown(weapon.getItem(), (int) params.get("cooldown_ticks", 200));
        weapon.hurtAndBreak(ModularStacks.cap(weapon, (int) params.get("wear", 4)), sp, EquipmentSlot.MAINHAND);
        return InteractionResultHolder.sidedSuccess(weapon, level.isClientSide);
    }
}
