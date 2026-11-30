// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.combat.tether.FixedLines;
import io.github.soundgoodizerfan.feedback.combat.tether.GrappleHook;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import java.util.List;

/**
 * The utility knife: a use cuts what holds. Aimed at someone near, it frees them; else it frees the wielder: ropes and
 * hooks on the body, a lead, the webs about it. Aimed at a fixed line's anchor it cuts the line. Costs {@code wear}.
 */
public final class CordCutter implements ModularTrait {

    private static final double REACH = 3.5;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack knife, Params params) {
        var from = player.getEyePosition();
        var to = from.add(player.getLookAngle().scale(REACH));
        EntityHitResult aimed = ProjectileUtil.getEntityHitResult(level, player, from, to, player.getBoundingBox().expandTowards(player.getLookAngle().scale(REACH)).inflate(1),
                e -> e instanceof LivingEntity && e.isAlive());
        LivingEntity held = aimed != null ? (LivingEntity) aimed.getEntity() : player;
        if (level.isClientSide)
            return InteractionResultHolder.pass(knife);
        boolean cut = false;
        if (held.hasData(FCombat.TETHERS) && !held.getData(FCombat.TETHERS).all().isEmpty()) {
            List.copyOf(held.getData(FCombat.TETHERS).all()).forEach(t -> Tethers.remove(held, t.sourceId()));
            cut = true;
        }
        for (GrappleHook hook : level.getEntitiesOfClass(GrappleHook.class, held.getBoundingBox().inflate(ModularTuning.CORD_REACH),
                h -> h.getOwner() != player)) {
            hook.release();
            cut = true;
        }
        if (held instanceof Mob mob && mob.isLeashed()) {
            mob.dropLeash(true, true);
            cut = true;
        }
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(held.getBoundingBox().getMinPosition()),
                BlockPos.containing(held.getBoundingBox().getMaxPosition())))
            if (level.getBlockState(pos).is(Blocks.COBWEB) && player.mayInteract(level, pos)) {
                level.destroyBlock(pos, true, player);
                cut = true;
            }
        BlockHitResult block = level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (block.getType() == HitResult.Type.BLOCK && level.getBlockEntity(block.getBlockPos()) instanceof io.github.soundgoodizerfan.feedback.combat.tether.LineHost host
                && host.partner() != null) {
            FixedLines.cut(level, block.getBlockPos());
            cut = true;
        }
        if (!cut)
            return InteractionResultHolder.pass(knife);
        level.playSound(null, held.blockPosition(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1f, 1.3f);
        knife.hurtAndBreak(ModularStacks.cap(knife, (int) params.get("wear", 1)), player, LivingEntity.getSlotForHand(hand));
        return InteractionResultHolder.consume(knife);
    }
}
