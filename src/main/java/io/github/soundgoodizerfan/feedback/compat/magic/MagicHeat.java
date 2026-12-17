// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Spell heat through the thermal model, never a recipe swap: thermal bodies and loose or stored stacks warm toward a flame (or cool toward
 * the room) by a dose of work, and cook, melt or spoil as hot things do on their own.
 */
public final class MagicHeat {

    private MagicHeat() {
    }

    /** Heats what lies in the pool at {@code at} toward {@code flame} with {@code work}, shared among the things found. */
    public static void pool(Work w, Vec3 at, double radius, Tu flame, float work) {
        List<BlockPos> bodies = new ArrayList<>();
        BlockPos centre = BlockPos.containing(at);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -1, -r), centre.offset(r, 1, r)))
            if (pos.distToCenterSqr(at.x, at.y, at.z) <= radius * radius && w.level().getBlockEntity(pos) != null)
                bodies.add(pos.immutable());
        List<ItemEntity> drops = w.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(radius));
        int targets = bodies.size() + drops.size();
        if (targets == 0)
            return;
        float share = work / targets;
        for (ItemEntity drop : drops)
            drop(w, drop, flame.value(), share);
        for (BlockPos pos : bodies)
            block(w, pos, flame.value(), share);
    }

    /** Heats the one thing at {@code pos}, or the loose stacks about {@code at}, or burns the body struck. */
    public static void at(Work w, Vec3 at, BlockPos pos, LivingEntity struck, Tu flame, float work) {
        if (struck != null) {
            HotContact.burn(struck, new Tu(flame.value()));
            return;
        }
        List<ItemEntity> drops = w.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(0.8));
        float share = work / (drops.size() + 1);
        for (ItemEntity drop : drops)
            drop(w, drop, flame.value(), share);
        block(w, pos, flame.value(), share);
        w.level().sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.01);
    }

    /** Rapidly cools the one thing there: a hot piece of a metal that hardens on a quench does so; fire goes out. */
    public static void quench(Work w, Vec3 at, BlockPos pos, LivingEntity struck, float work) {
        if (struck != null) {
            struck.clearFire();
            struck.setTicksFrozen(Math.min(struck.getTicksRequiredToFreeze() * 2, struck.getTicksFrozen() + 80));
        }
        float room = AmbientTable.at(w.level(), pos).value();
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(1.0))) {
            ItemStack stack = drop.getItem();
            float now = ItemHeat.get(stack, w.level()).value();
            if (now <= room)
                continue;
            var row = ThermalProcessTable.get().findQuench(stack);
            if (row.isPresent() && now >= row.get().minTemperature().value())
                drop.setItem(row.get().result().copyWithCount(stack.getCount()));
            else {
                ItemStack cooled = stack.copy();
                ItemHeat.clear(cooled);
                drop.setItem(cooled);
            }
        }
        BlockEntity be = w.level().getBlockEntity(pos);
        if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) != null)
            block(w, pos, room, work);
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1)))
            if (w.level().getBlockState(near).is(BlockTags.FIRE))
                w.level().removeBlock(near, false);
        if (w.griefing() && w.level().getBlockState(pos).is(Blocks.MAGMA_BLOCK))
            w.level().setBlockAndUpdate(pos, Blocks.NETHERRACK.defaultBlockState());
        w.level().sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 12, 0.3, 0.2, 0.3, 0.02);
        w.level().playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private static void drop(Work w, ItemEntity drop, float flame, float work) {
        ItemStack stack = drop.getItem().copy();
        if (warm(w, stack, flame, work))
            drop.setItem(stack);
    }

    private static void block(Work w, BlockPos pos, float flame, float work) {
        BlockEntity be = w.level().getBlockEntity(pos);
        if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body) {
            float now = body.getTemperature().value();
            if (now == flame)
                return;
            float mass = Math.max(1f, body.getThermalMass().workPerTu());
            float gain = Math.min(Math.abs(flame - now), work / mass);
            Heat.warm(body.host(), (flame > now ? gain : -gain) * mass);
            be.setChanged();
            return;
        }
        if (be == null || w.level().getBlockState(pos).is(io.github.soundgoodizerfan.feedback.registry.FTags.NO_HEAT_PUSH))
            return;
        IItemHandler items = w.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (items == null || w.caster() instanceof net.minecraft.world.entity.player.Player p && !w.level().mayInteract(p, pos))
            return;
        int held = 0;
        for (int slot = 0; slot < items.getSlots(); slot++)
            if (!items.getStackInSlot(slot).isEmpty())
                held++;
        for (int slot = 0; slot < items.getSlots(); slot++)
            if (!items.getStackInSlot(slot).isEmpty() && warm(w, items.getStackInSlot(slot), flame, work / held))
                be.setChanged();
    }

    private static boolean warm(Work w, ItemStack stack, float flame, float work) {
        float now = ItemHeat.get(stack, w.level()).value();
        if (now >= flame)
            return false;
        float gain = work / (MagicTuning.LOOSE_MASS + MagicTuning.LOOSE_MASS_PER_ITEM * stack.getCount());
        ItemHeat.set(stack, new Tu(Math.min(flame, now + gain)), w.level());
        return true;
    }
}
