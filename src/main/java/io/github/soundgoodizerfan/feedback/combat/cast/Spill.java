// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.ShowGear;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.potion.PotionFluids;
import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.weapon.FluidStream;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

/** Spill: a measure of the carried liquid whirled out in a ring. It does to what it touches what that liquid does; no liquid block is placed. */
final class Spill {

    private Spill() {
    }

    static boolean act(ServerPlayer p) {
        ItemStack from = ShowGear.liquid(p);
        if (from == null)
            return Casts.refuse(p, "spill_dry");
        boolean oil = Slick.oily(from);
        FluidStack fluid = pour(p, from);
        if (fluid.isEmpty())
            return Casts.refuse(p, "spill_dry");
        ServerLevel lv = p.serverLevel();
        double reach = ShowTuning.SPILL_REACH;
        if (oil)
            Slick.ring(p, fluid, reach * 0.75);
        int mb = fluid.getAmount();
        boolean water = fluid.is(FluidTags.WATER), lava = fluid.is(FluidTags.LAVA);
        List<LivingEntity> hit = Casts.near(p, p.position(), reach);
        for (LivingEntity e : hit) {
            FluidStream.splash(lv, p, e, fluid, mb);
            if (water)
                Weakness.soak(e);
            if (lava)
                e.igniteForSeconds(5);
        }
        if (water) {
            douse(p, lv, reach);
            p.clearFire();
        }
        int rgb = water ? CastFx.ICE : lava ? CastFx.EMBER : PotionFluids.is(fluid) ? PotionSpray.colour(fluid) : CastFx.SHADOW;
        CastFx.pulse(lv, p.position().add(0, 0.4, 0), Vec3.ZERO, rgb, (float) reach, 8);
        CastFx.clip(p, "two_handed_spin", CastFx.TWO, 12, 6);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.sound(lv, p.position(), SoundEvents.BUCKET_EMPTY, 1f, 0.8f);
        Feedback.LOGGER.info("[spill] {} mB over {} bodies", mb, hit.size());
        return true;
    }

    private static void douse(ServerPlayer p, ServerLevel lv, double reach) {
        int r = (int) Math.ceil(reach);
        BlockPos c = p.blockPosition();
        for (BlockPos at : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 2, r)))
            if (lv.getBlockState(at).is(BlockTags.FIRE) && at.getCenter().distanceToSqr(p.position()) <= reach * reach + 1
                    && lv.mayInteract(p, at) && HandlessBreak.allowed(lv, p, List.of(at.immutable())))
                lv.removeBlock(at, false);
    }

    /** Takes a measure out of {@code from}; a vessel that only pours whole, a bucket, is emptied. Costs nothing in creative. */
    private static FluidStack pour(ServerPlayer p, ItemStack from) {
        boolean free = p.getAbilities().instabuild;
        ItemStack vessel = free || from.getCount() > 1 ? from.copyWithCount(1) : from;
        var h = vessel.getCapability(Capabilities.FluidHandler.ITEM);
        if (h == null)
            return FluidStack.EMPTY;
        FluidStack got = h.drain(ShowGear.SPILL_MB, IFluidHandler.FluidAction.EXECUTE);
        if (got.isEmpty())
            got = h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (free || got.isEmpty())
            return got;
        ItemStack left = h.getContainer();
        if (from.getCount() > 1) {
            from.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(p, left);
        } else if (left != from) {
            if (from == p.getMainHandItem())
                p.setItemInHand(InteractionHand.MAIN_HAND, left);
            else if (from == p.getOffhandItem())
                p.setItemInHand(InteractionHand.OFF_HAND, left);
            else if (from == p.getItemBySlot(EquipmentSlot.CHEST))
                p.setItemSlot(EquipmentSlot.CHEST, left);
        }
        return got;
    }
}
