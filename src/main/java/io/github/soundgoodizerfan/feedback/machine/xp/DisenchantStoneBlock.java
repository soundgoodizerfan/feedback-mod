// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.xp;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.xp.XpTuning;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.core.xp.XpNode;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The grindstone's cousin for attunements: held to it, a part loses one attunement against the stone and gives back a
 * share of what the session cost ({@link XpTuning#UNATTUNE_REFUND}) as XP, into an XP run beside the stone if it has room
 * and as orbs if not. The part keeps its flaws. Not a free lunch: the refund is half the price, and the stone takes the
 * lowest-named attunement first, so choosing which one goes is not offered. An assembled tool works too: the stone
 * takes the lowest-named attunement across all its parts and the tool is baked again.
 */
public class DisenchantStoneBlock extends Block {

    public DisenchantStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        String key = made == null ? null : made.attuned().keySet().stream()
                .min(Comparator.naturalOrder()).orElse(null);
        // An assembled tool: the lowest-named attunement across its parts goes, from the first part carrying it.
        GearBuild design = key == null ? ModularStacks.build(stack) : null;
        GearBuild.Fill holder = null;
        String holderSocket = null;
        if (design != null) {
            for (var e : design.sockets().entrySet())
                for (GearBuild.Fill p : e.getValue())
                    for (String k : p.attuned().keySet())
                        if (key == null || k.compareTo(key) < 0) {
                            key = k;
                            holder = p;
                            holderSocket = e.getKey();
                        }
        }
        if (key == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        if (holder != null) {
            Map<String, Float> kept = new HashMap<>(holder.attuned());
            kept.remove(key);
            kept.remove(key + io.github.soundgoodizerfan.feedback.modular.attunement.Twist.SUFFIX);
            final GearBuild.Fill held = holder;
            stack.set(FModular.BUILD.get(), design.with(holderSocket, design.sockets().get(holderSocket).stream()
                    .map(p -> p == held ? held.withAttuned(kept) : p).toList()));
            ModularStacks.rebake(stack);
        } else {
            Map<String, Float> kept = new HashMap<>(made.attuned());
            kept.remove(key);
            kept.remove(key + io.github.soundgoodizerfan.feedback.modular.attunement.Twist.SUFFIX);
            ItemStack one = stack.copyWithCount(1);
            one.set(FModular.FILL.get(), made.withAttuned(kept));
            stack.shrink(1);
            if (stack.isEmpty())
                player.setItemInHand(hand, one);
            else net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, one);
        }
        int refund = Math.max(1, Math.round(ModularTuning.ENCHANT_XP_COST.value() * XpTuning.UNATTUNE_REFUND));
        int left = refund;
        for (Direction d : Direction.values())
            if (left > 0 && level.getBlockEntity(pos.relative(d)) instanceof XpNode node && node.network() != null)
                left -= node.network().inject(left);
        if (left > 0 && level instanceof ServerLevel server)
            ExperienceOrb.award(server, Vec3.atCenterOf(pos).add(0, 0.6, 0), left);
        player.displayClientMessage(Component.translatable("message.feedback.disenchant_stone"), true);
        return ItemInteractionResult.CONSUME;
    }
}
