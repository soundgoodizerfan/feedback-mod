// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Throwing hot metal in water.
 *
 * <h2>Why this is an event on a dropped item and not a machine</h2>
 * Because that is what quenching is. There was a version of this with a quench tank block in it,
 * and the tank added nothing except a place to stand -- the interesting decision is entirely in
 * <em>whether the ingot is still hot enough when it lands</em>, and that decision is the walk
 * from the crucible, which already exists. A block would have been a container for a mechanic
 * that does not need one, and philosophy 3 cuts mechanics that are real, well-precedented and
 * have no choice inside them.
 * <p>
 * The consequence is better than the block would have been: the player quenches by throwing the
 * ingot, anywhere, into any water. It is the most physical action in the mod and it needed no
 * machinery at all.
 *
 * <h2>What it teaches</h2>
 * The same ingot at the same final temperature is a different item depending on how it got there.
 * Nothing about the end state distinguishes the two. That is philosophy 8's history-sensitivity
 * and the first requirement in the slice that cannot be satisfied by getting a number right --
 * and it is real metallurgy, which is the point of §2: the mod did not invent this rule, it
 * noticed it.
 * <p>
 * Missing the window costs nothing but the trip. A cold ingot in water is a cold ingot.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class Quenching {

    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item))
            return;

        Level level = item.level();
        if (level.isClientSide || !item.isInWater())
            return;

        ItemStack stack = item.getItem();
        // Cheapest check first: the overwhelming majority of dropped items were never heated, and
        // this listener sees every ticking entity in the world.
        if (!stack.has(FDataComponents.TEMPERATURE.get()))
            return;

        float tu = ItemHeat.get(stack, level).value();

        Optional<ThermalProcess> maybe = ThermalProcessTable.get().findQuench(stack);
        // A piece of an additive that is in the bath too (an aqueous spirit crystal) lowers the window for this dunk and is spent.
        float eased = maybe.isPresent() && tu < maybe.get().minTemperature().value() ? spendQuenchAdditive(level, item, maybe.get().minTemperature().value() - tu) : 0f;
        if (maybe.isPresent() && tu + eased >= maybe.get().minTemperature().value()) {
            ItemStack hardened = maybe.get().result().copyWithCount(stack.getCount());
            item.setItem(hardened);
        } else {
            // Not quenchable, or it cooled on the way. The heat is gone either way -- water does
            // not care whether anything useful happened. A copy set back, not a mutation in place,
            // so the entity's synced data notices and clients see the change.
            ItemStack cooled = stack.copy();
            ItemHeat.clear(cooled);
            item.setItem(cooled);
        }

        // A stamp that has long since cooled to the room makes no steam.
        if (tu > AmbientTable.at(level).value())
            hiss(level, item, tu);
    }

    /**
     * Looks for an additive item (a material with a {@code quench} figure) floating in the same bath within a block of {@code workpiece}
     * and spends one if its figure covers {@code shortfall} Tu. Returns the Tu it eased, or 0 when none was there or none was enough.
     */
    private static float spendQuenchAdditive(Level level, ItemEntity workpiece, float shortfall) {
        for (ItemEntity near : level.getEntitiesOfClass(ItemEntity.class, workpiece.getBoundingBox().inflate(1.0), e -> e != workpiece && e.isInWater())) {
            float ease = io.github.soundgoodizerfan.feedback.process.Material.find(MaterialTable.get().materials(), near.getItem().getItem())
                    .map(l -> l.material().additiveOrNone().quench()).orElse(0f);
            if (ease >= shortfall) {
                ItemStack rest = near.getItem().copy();
                rest.shrink(1);
                if (rest.isEmpty())
                    near.discard();
                else
                    near.setItem(rest);
                return ease;
            }
        }
        return 0f;
    }

    /**
     * Quenching in a fluid that has no world block (soul oil): hot stock in hand on any tank holding it.
     * The tank loses {@link ProcessTuning#QUENCH_TANK_MB} of the oil to the dunk. Water stays a thrown item.
     */
    @SubscribeEvent
    public static void onTankQuench(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        ItemStack stack = event.getItemStack();
        if (level.isClientSide || !stack.has(FDataComponents.TEMPERATURE.get()))
            return;
        var tank = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, event.getPos(), event.getFace());
        if (tank == null || tank.getTanks() == 0)
            return;
        var held = tank.getFluidInTank(0);
        for (int i = 1; held.isEmpty() && i < tank.getTanks(); i++)
            held = tank.getFluidInTank(i);
        if (held.getAmount() < ProcessTuning.QUENCH_TANK_MB)
            return;
        var medium = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(held.getFluid());
        Optional<ThermalProcess> row = ThermalProcessTable.get().findQuench(stack, medium);
        if (row.isEmpty())
            return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        float tu = ItemHeat.get(stack, level).value();
        ItemStack out = tu >= row.get().minTemperature().value() ? row.get().result().copyWithCount(stack.getCount()) : stack.copy();
        if (out == stack || ItemStack.isSameItemSameComponents(out, stack))
            ItemHeat.clear(out);
        var drain = new net.neoforged.neoforge.fluids.FluidStack(held.getFluid(), ProcessTuning.QUENCH_TANK_MB);
        tank.drain(drain, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        event.getEntity().setItemInHand(event.getHand(), out);
        if (tu > AmbientTable.at(level).value() && level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.LARGE_SMOKE, event.getPos().getX() + 0.5, event.getPos().getY() + 1.0, event.getPos().getZ() + 0.5,
                    (int) Math.min(24, tu / 60f), 0.2, 0.1, 0.2, 0.01);
        level.playSound(null, event.getPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.2f);
    }

    private static void hiss(Level level, ItemEntity item, float tu) {
        level.playSound(null, item.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 2.0f);
        if (level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.LARGE_SMOKE,
                    item.getX(), item.getY() + 0.2, item.getZ(),
                    (int) Math.min(24, tu / 60f), 0.2, 0.1, 0.2, 0.01);
    }
}
