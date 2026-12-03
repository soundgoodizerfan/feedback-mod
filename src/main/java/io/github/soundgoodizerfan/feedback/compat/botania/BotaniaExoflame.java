// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.botania;

import java.lang.reflect.Proxy;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.GrantedFlame;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Botania's Exoflame on Feedback's heated blocks: the flower pays its mana for a {@link GrantedFlame}, and the block heats and works by
 * temperature as over any fire. Its cooking boost does nothing, since nothing here counts cook progress.
 *
 * <p>Taken from Botania (Botania License; read at the {@code 1.21.1-porting} commit {@code 21fd12a}), interop only: the capability id
 * {@code botania:exoflame_heatable}, the interface name {@code ExoflameHeatable} and its four method names, answered by a reflective proxy.
 * Rejected: its code and assets, its furnace handler, its burn and cook figures.
 */
final class BotaniaExoflame {

    /** The mana flame's temperature, and how long one payment burns. Invented figures. */
    private static final Tu FLAME = new Tu(900f);
    private static final int TICKS = 200;

    private BotaniaExoflame() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(RegisterCapabilitiesEvent event) {
        if (!ModList.get().isLoaded("botania"))
            return;
        try {
            Class<?> iface = Class.forName("org.violetmoon.botania.api.block.capabilities.ExoflameHeatable");
            // Not createVoid: Botania's context class is Void, and a second type under one id must match it.
            BlockCapability capability = BlockCapability.create(ResourceLocation.fromNamespaceAndPath("botania", "exoflame_heatable"),
                    (Class) iface, Void.class);
            for (BlockEntityType<?> type : new BlockEntityType<?>[]{FBlockEntities.THERMAL_VESSEL.get(), FBlockEntities.HEARTH.get(),
                    FBlockEntities.CRUCIBLE.get(), FBlockEntities.SKILLET.get()})
                event.registerBlockEntity(capability, (BlockEntityType<BlockEntity>) type, (be, context) -> heatable(iface, be));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.warn("botania: could not let the Exoflame heat Feedback blocks", e);
        }
    }

    private static Object heatable(Class<?> iface, BlockEntity be) {
        return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, (proxy, method, args) -> switch (method.getName()) {
            case "canSmelt" -> holdsSomething(be);
            case "getBurnTime" -> GrantedFlame.ticksLeft(be);
            case "boostBurnTime" -> {
                GrantedFlame.add(be, TICKS, FLAME);
                yield null;
            }
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "feedback botania exoflame";
            default -> null;
        });
    }

    /** Whether there is anything in the block to heat, so an idle one costs the flower nothing. */
    private static boolean holdsSomething(BlockEntity be) {
        if (be.getLevel() == null)
            return false;
        IItemHandler items = be.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), null);
        if (items != null)
            for (int slot = 0; slot < items.getSlots(); slot++)
                if (!items.getStackInSlot(slot).isEmpty())
                    return true;
        var tank = be.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), null);
        if (tank != null)
            for (int i = 0; i < tank.getTanks(); i++)
                if (!tank.getFluidInTank(i).isEmpty())
                    return true;
        // A block that shows neither is taken to hold something: wasting mana is better than a flower that never lights it.
        return items == null && tank == null;
    }
}
