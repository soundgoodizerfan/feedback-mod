// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import java.util.List;

import io.github.soundgoodizerfan.feedback.machine.boiler.BoilerFluidHandler;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleItemHandler;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceItemHandler;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * What the mod's blocks expose to other blocks. One place to look, like the registries beside it.
 * <p>
 * Not a {@code DeferredRegister} -- capabilities are attached on an event rather than registered
 * -- but the reason for gathering them here is the same. A machine that can be piped into is a
 * fact about the mod, not a detail of one block entity.
 */
public class FCapabilities {

    private FCapabilities() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(FCapabilities::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Every side, no filtering. A hammer has one anvil and it faces the room; which side a
        // hopper approaches from is not a fact the machine has any way to care about.
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack(
                FDataComponents.BUCKET_CONTENT, stack, io.github.soundgoodizerfan.feedback.item.CopperBucketItem.CAPACITY_MB),
                FItems.COPPER_BUCKET.get(), FItems.BRICK_BUCKET.get());
        // A vanilla-style bucket of one fluid: the stock bucket wrapper (it only auto-registers for the exact BucketItem class).
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper(stack),
                FluidBuckets.all().toArray(net.minecraft.world.level.ItemLike[]::new));
        // A respirator's cylinder: air only, as much as the baked cylinder holds.
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> {
            var f = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(stack);
            int capacity = f == null ? 0 : (int) f.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.AIR_CAPACITY);
            return new net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack(
                    FDataComponents.RESPIRATOR_AIR, stack, capacity) {
                @Override
                public boolean isFluidValid(int tank, net.neoforged.neoforge.fluids.FluidStack fluid) {
                    return fluid.getFluid() == FFluids.source("air").get();
                }
            };
        }, FModular.RESPIRATOR.get());
        // A fluid caster's tank: any fluid (the walls decide what it survives), as much as the baked tank holds; a fill leaves the gauge pressure as it was.
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> {
            var f = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(stack);
            int capacity = f == null ? 0 : (int) f.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.CASTER_CAPACITY);
            // A tank that lets two potions of one brew run together at different stamps; anything else follows the stock rule.
            return new io.github.soundgoodizerfan.feedback.potion.PotionFluids.MergingTank(FDataComponents.CASTER_CONTENT, stack, capacity);
        }, FModular.CASTER.get());
        // A potion bottle is one bottle of potion fluid (it drains and is left a glass bottle); an empty glass bottle fills with one.
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new io.github.soundgoodizerfan.feedback.potion.PotionFluids.Full(stack),
                FItems.POTION.get());
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new io.github.soundgoodizerfan.feedback.potion.PotionFluids.Empty(stack),
                net.minecraft.world.item.Items.GLASS_BOTTLE);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.LEAD_CHEST.get(),
                (chest, side) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(chest));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.AMMO_CRATE.get(),
                (crate, side) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(crate));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.POWER_CUTTER.get(),
                (cutter, side) -> new io.github.soundgoodizerfan.feedback.machine.cutter.CutterItemHandler(cutter));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.POWER_CUTTER.get(), (cutter, side) -> cutter.waterPort());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.FUSION_CHAMBER.get(), (chamber, side) -> chamber.port());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.AUTO_ENGINEER.get(),
                (engineer, side) -> new io.github.soundgoodizerfan.feedback.machine.engineer.EngineerItemHandler(engineer));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.MECHANICAL_HAMMER.get(),
                (hammer, side) -> new WorkpieceItemHandler(hammer));
        // The press's tank: the oil it squeezed out, drain only.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.MECHANICAL_PRESS.get(), (press, side) -> press.face());
        // The machine shop, for the same reason: a hopper is a second machine racing the first.
        for (var type : List.of(FBlockEntities.MECHANICAL_PRESS, FBlockEntities.ROLLING_MILL,
                FBlockEntities.WIRE_DRAWER, FBlockEntities.LATHE, FBlockEntities.DRILL_PRESS, FBlockEntities.GEAR_CUTTER,
                FBlockEntities.GRINDING_WHEEL))
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(),
                    (machine, side) -> new WorkpieceItemHandler(machine));

        // Same argument, and the same deliberate hole in it: an extractor takes whatever is in
        // the vessel, finished or not. A hopper under a crucible is a second machine racing the
        // first rather than a sensor that knows when the steel is ready.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.CRUCIBLE.get(),
                (crucible, side) -> new CrucibleItemHandler(crucible));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.SMELTERY.get(),
                (smeltery, side) -> new CrucibleItemHandler(smeltery));
        // The coke oven's hatch: whole stacks in and out, and no completion signal, like the crucible's.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.COKE_OVEN_PORT.get(),
                (port, side) -> port.isTap() ? null : new io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenItemHandler(port));

        // The Mixer's ports: pour and fill in, take the drawn output, never the drum -- a hopper learns nothing of how mixed it is.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ENTITY.get(), (mixer, side) -> mixer.itemPort());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ENTITY.get(), (mixer, side) -> mixer.fluidPort());

        // Both sides of the thermal-to-rotation bridge, so a bucket, a hopper, or a future pipe
        // already works against either block without either of them knowing the other exists --
        // see FTuning's "--- the boiler ---" section.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.FIREBOX.get(), (box, side) -> box.oxygenHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.GAS_CENTRIFUGE.get(), (c, side) -> c.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.AIR_VALVE.get(), (valve, side) -> valve.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.COOLANT_PORT.get(), (port, side) -> port.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.ENGINE_ENTITY.get(), (engine, side) -> engine.coolantHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.SPENT_FUEL_POOL.get(), (pool, side) -> pool.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.BOILER.get(),
                (boiler, side) -> new BoilerFluidHandler(boiler));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.STEAM_ENGINE.get(),
                (engine, side) -> engine.getInput());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.STEAM_TURBINE.get(),
                (turbine, side) -> turbine.getInput());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.TURBINE_STAGE.get(),
                (stage, side) -> stage.getInput());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.EXTRACTION_FEED.get(), (feed, side) -> feed.acid());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.EXTRACTION_FEED.get(), (feed, side) -> feed.items());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.FURNACE_HEARTH.get(), (hearth, side) -> hearth.items());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.TUYERE.get(), (tuyere, side) -> tuyere.handler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.COOLING_TOWER.get(), (tower, side) -> tower.handler());
        // A melt fills and drains through the vessel's alloy ledger (MeltFace); the arc hearth keeps its own face.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.CRUCIBLE.get(),
                (vessel, side) -> vessel.isArcHearth() ? new io.github.soundgoodizerfan.feedback.machine.crucible.HearthFluidFace(vessel)
                        : new io.github.soundgoodizerfan.feedback.machine.vessel.MeltFace(vessel));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.SMELTERY.get(),
                (smeltery, side) -> new io.github.soundgoodizerfan.feedback.machine.vessel.MeltFace(smeltery));
        // The coke oven's tap: drain only, what the charge gave off.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.COKE_OVEN_PORT.get(),
                (port, side) -> port.isTap() ? new io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenTapHandler(port) : null);
        // The vessel's own face: crude in, the vapour above it out (spec 3.4); a melt is still readable through it.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.THERMAL_VESSEL.get(),
                (vessel, side) -> new io.github.soundgoodizerfan.feedback.machine.vessel.VesselFluidHandler(vessel));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.BATTERY.get(),
                (battery, side) -> battery.fluids);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.DYNAMOTOR.get(),
                (machine, side) -> machine.isJacketed() ? machine.fluids : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.REBOILER.get(),
                (reboiler, side) -> reboiler.getHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.TRAY.get(),
                (tray, side) -> tray.getDrawPort());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.REACTOR.get(),
                (reactor, side) -> reactor.getHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.ENGINE_ENTITY.get(),
                (engine, side) -> engine.getFuel());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.GAS_TURBINE.get(),
                (turbine, side) -> turbine.getFuel());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.FLARE.get(),
                (flare, side) -> flare.getGas());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.GAS_TANK.get(),
                (tank, side) -> tank.getPort());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.HYDRIDE_BED.get(),
                (bed, side) -> bed.getPort());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.BURNER.get(),
                (burner, side) -> burner.getFuel());
        // A finespace cell answers for the machines it hosts (a pipe or a hopper finds a machine by the block entity at a position).
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.MICRO_CELL_ENTITY.get(),
                (cell, side) -> cell.hostedCapability(Capabilities.FluidHandler.BLOCK, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FVehicles.MICRO_CELL_ENTITY.get(),
                (cell, side) -> cell.hostedCapability(Capabilities.ItemHandler.BLOCK, side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.THRUSTER_ENTITY.get(),
                (thruster, side) -> thruster.getFuel());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.JET_ENTITY.get(),
                (jet, side) -> jet.getFuel());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.GAS_CELL_ENTITY.get(), (cell, side) -> cell.getTank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FVehicles.BALLAST_TANK_ENTITY.get(), (tank, side) -> tank.getTank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.TUBE.get(), (tube, side) -> tube.getHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.TUBE_JUNCTION.get(), (tube, side) -> tube.getHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.TUBE_STATION.get(), (station, side) -> station.getHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.ENDER_PORT.get(), (port, side) -> port.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.ENDER_PORT.get(), (port, side) -> port.getFluidHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.DATA_PORT.get(), (port, side) -> port.getFluidHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.PIPE.get(),
                (pipe, side) -> pipe.getHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.CREATIVE_FLUID.get(),
                (source, side) -> source.getHandler());
        // And the way back: an engine's exhaust into a condenser, its water out to a pump.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.CONDENSER.get(),
                (condenser, side) -> condenser.getFluidHandler());
        // A valve on a fluid line: see ValveBlockEntity -- a cutoff holding nothing, one way.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.VALVE.get(),
                (valve, side) -> valve.getFluidLine(side));
        // The water electrolyser: water in at the sides, oxygen out of the front and hydrogen out of the back.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.ELECTROLYSER.get(),
                (electrolyser, side) -> side == null ? null : electrolyser.port(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FBlockEntities.ELECTROLYSER.get(),
                (electrolyser, side) -> electrolyser.itemPort(side));
        // The electrolytic cell's water, by bucket or pipe; draining it takes dissolved metal along.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FBlockEntities.ELECTROLYTIC_CELL.get(),
                (cell, side) -> cell.getFluidHandler());
    }
}
