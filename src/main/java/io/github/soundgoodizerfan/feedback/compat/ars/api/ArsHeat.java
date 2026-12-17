// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.List;

import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.util.BlockUtil;
import com.hollingsworth.arsnouveau.api.util.SpellUtil;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentPierce;

import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What the Smelt glyph does in this world: a dose of heat from a spell flame, shared among what it strikes. Thermal bodies and loose or
 * stored items warm toward the flame and no further, and cook as hot things do ({@code process/LooseCooking}); a mob is burnt, ice melts,
 * what burns catches. Sensitive leaves blocks and mobs alone and heats dropped items. Inverted, the dose is taken out instead.
 * Replaces Ars's recipe swap from its {@code EffectResolveEvent.Pre} ({@link ArsHooks}).
 */
final class ArsHeat {

    private ArsHeat() {
    }

    static void resolve(Level level, LivingEntity shooter, HitResult hit, SpellStats stats, boolean chill) {
        double amp = stats.getAmpMultiplier();
        int reach = (int) Math.round(stats.getAoeMultiplier()) + stats.getBuffCount(AugmentPierce.INSTANCE);
        float flame = chill
                ? Math.max(0f, AmbientTable.at(level, hit.getLocation() == null ? shooter.blockPosition() : BlockPos.containing(hit.getLocation())).value() - ArsTuning.scaled(amp, ArsTuning.CHILL_TU.value()))
                : Math.min(ArsTuning.HEAT_FLAME_MAX_TU.value(),
                        amp >= 0 ? ArsTuning.HEAT_FLAME_TU.value() + ArsTuning.HEAT_FLAME_PER_AMP_TU.value() * (float) amp
                                : ArsTuning.scaled(amp, ArsTuning.HEAT_FLAME_TU.value()));
        BlockPos at;
        List<BlockPos> blocks = new ArrayList<>();
        LivingEntity mob = null;
        if (hit instanceof BlockHitResult block) {
            at = block.getBlockPos();
            if (!stats.isSensitive())
                for (BlockPos pos : SpellUtil.calcAOEBlocks(shooter, at, block, stats))
                    if (heats(level, pos, flame, chill))
                        blocks.add(pos.immutable());
        } else if (hit instanceof EntityHitResult entity) {
            at = entity.getEntity().blockPosition();
            if (!stats.isSensitive() && entity.getEntity() instanceof LivingEntity living && ArsInvert.fair(level, shooter, living))
                mob = living;
        } else
            return;
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1 + reach));
        int targets = blocks.size() + drops.size() + (mob == null ? 0 : 1);
        if (targets == 0)
            return;
        float work = ArsTuning.scaled(amp, ArsTuning.HEAT_WORK) / targets;
        if (mob != null) {
            if (chill) {
                mob.clearFire();
                mob.setTicksFrozen(Math.min(mob.getTicksRequiredToFreeze() * 2, mob.getTicksFrozen() + Math.round(work / 10f)));
            } else
                HotContact.burn(mob, new Tu(flame));
        }
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem().copy();
            if (warm(stack, flame, work, level, chill))
                drop.setItem(stack);
        }
        BlockHitResult face = hit instanceof BlockHitResult block ? block : null;
        for (BlockPos pos : blocks)
            block(level, shooter, pos, face, flame, work, chill);
    }

    private static boolean heats(Level level, BlockPos pos, float flame, boolean chill) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir())
            return false;
        BlockEntity be = level.getBlockEntity(pos);
        // A skillet, a stockpot and their like cook what lies in them by their own count.
        if (be != null && !(io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) != null) && state.is(FTags.NO_HEAT_PUSH))
            return false;
        if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) != null || be != null && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) != null)
            return true;
        if (chill)
            return state.getFluidState().is(FluidTags.WATER) && state.getFluidState().isSource() || state.is(BlockTags.FIRE);
        return state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.ignitedByLava() && flame >= ArsTuning.IGNITION_TU.value();
    }

    private static void block(Level level, LivingEntity shooter, BlockPos pos, BlockHitResult face, float flame, float work, boolean chill) {
        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body) {
            float now = body.getTemperature().value();
            if (chill ? now > flame : now < flame) {
                float mass = Math.max(1f, body.getThermalMass().workPerTu());
                float gain = Math.min(Math.abs(flame - now), work / mass);
                Heat.warm(body.host(), (chill ? -gain : gain) * mass);
                be.setChanged();
            }
            return;
        }
        if (be != null) {
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
            if (items == null || !BlockUtil.destroyRespectsClaim(shooter, level, pos))
                return;
            int held = 0;
            for (int slot = 0; slot < items.getSlots(); slot++)
                if (!items.getStackInSlot(slot).isEmpty())
                    held++;
            boolean changed = false;
            for (int slot = 0; slot < items.getSlots(); slot++)
                if (!items.getStackInSlot(slot).isEmpty())
                    changed |= warm(items.getStackInSlot(slot), flame, work / held, level, chill);
            if (changed)
                be.setChanged();
            return;
        }
        if (!BlockUtil.destroyRespectsClaim(shooter, level, pos))
            return;
        if (chill) {
            if (state.is(BlockTags.FIRE))
                level.removeBlock(pos, false);
            else
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
        } else if (state.is(BlockTags.ICE)) {
            if (level.dimensionType().ultraWarm())
                level.removeBlock(pos, false);
            else
                level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        } else if (state.is(BlockTags.SNOW))
            level.removeBlock(pos, false);
        else if (face != null) {
            BlockPos beside = pos.relative(face.getDirection());
            if (level.getBlockState(beside).isAir() && BaseFireBlock.canBePlacedAt(level, beside, face.getDirection()))
                level.setBlockAndUpdate(beside, BaseFireBlock.getState(level, beside));
        }
    }

    /** Moves a loose or stored stack toward {@code flame} by the temperature {@code work} is worth to it. */
    private static boolean warm(ItemStack stack, float flame, float work, Level level, boolean chill) {
        float now = ItemHeat.get(stack, level).value();
        if (chill ? now <= Math.max(flame, AmbientTable.at(level).value()) : now >= flame)
            return false;
        float gain = work / (ArsTuning.LOOSE_MASS + ArsTuning.LOOSE_MASS_PER_ITEM * stack.getCount());
        ItemHeat.set(stack, new Tu(chill ? Math.max(Math.max(flame, AmbientTable.at(level).value()), now - gain) : Math.min(flame, now + gain)), level);
        return true;
    }
}
