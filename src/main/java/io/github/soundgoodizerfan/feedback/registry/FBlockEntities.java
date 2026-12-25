// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.bimetallic.BimetallicStripBlockEntity;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.controller.CreativeControllerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.timer.TimerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.bellows.BellowsBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.boiler.BoilerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.cable.CableBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.cell.GalvanicCellBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.capacitor.LeydenJarBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.coil.CoilBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.breaker.BreakerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.breaker.FuseBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.electrolytic.ElectrolyticCellBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.lamp.LampBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeElectricBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeHeatBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeRotationBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.electrostatic.ElectrostaticGeneratorBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.clutch.ClutchBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.overspeedtrip.OverspeedTripBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.damper.DamperBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.firebox.FireboxBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.cog.CogBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.crank.HandCrankBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.drillpress.DrillPressBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.gearbox.GearboxBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.adapter.RotationAdapterBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.grindingwheel.GrindingWheelBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.hammer.MechanicalHammerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.lathe.LatheBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.heatexchanger.HeatExchangerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.press.MechanicalPressBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.pressurevessel.PressureVesselBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.rollingmill.RollingMillBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.condenser.CondenserBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.pump.PumpBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.steamturbine.SteamTurbineBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.valve.ValveBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.wiredrawer.WireDrawerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlock;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselKind;
import io.github.soundgoodizerfan.feedback.machine.waterwheel.WaterWheelBlockEntity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);

    /** One type for the Shaft and the Bearing -- the difference is entirely in the block. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShaftBlockEntity>> SHAFT =
            BLOCK_ENTITIES.register("shaft", () -> BlockEntityType.Builder
                    .of(ShaftBlockEntity::new, FBlocks.SHAFT.get(), FBlocks.BEARING.get(), FBlocks.FLYWHEEL.get())
                    .build(null));

    /** One type for both cog sizes: the difference is entirely in the block, not in the state. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CogBlockEntity>> COG =
            BLOCK_ENTITIES.register("cog", () -> BlockEntityType.Builder
                    .of(CogBlockEntity::new, FBlocks.SMALL_COG.get(), FBlocks.LARGE_COG.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GearboxBlockEntity>> GEARBOX =
            BLOCK_ENTITIES.register("gearbox", () -> BlockEntityType.Builder
                    .of(GearboxBlockEntity::new, FBlocks.GEARBOX.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.freewheel.FreewheelBlockEntity>> FREEWHEEL =
            BLOCK_ENTITIES.register("freewheel", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.freewheel.FreewheelBlockEntity::new, FBlocks.FREEWHEEL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlockEntity>> DIFFERENTIAL =
            BLOCK_ENTITIES.register("differential", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlockEntity::new, FBlocks.DIFFERENTIAL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RotationAdapterBlockEntity>> ROTATION_ADAPTER =
            BLOCK_ENTITIES.register("rotation_adapter", () -> BlockEntityType.Builder
                    .of(RotationAdapterBlockEntity::new, FBlocks.ROTATION_ADAPTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RotaryBearingBlockEntity>> ROTARY_BEARING =
            BLOCK_ENTITIES.register("rotary_bearing", () -> BlockEntityType.Builder
                    .of(RotaryBearingBlockEntity::new, FBlocks.ROTARY_BEARING.get(), FBlocks.RING_GEAR.get(), FBlocks.LARGE_RING_GEAR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.vehicle.spring.SpringMountBlockEntity>> SPRING_MOUNT =
            BLOCK_ENTITIES.register("spring_mount", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.vehicle.spring.SpringMountBlockEntity::new, FBlocks.SPRING_MOUNT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlockEntity>> DRIVE_JOINT =
            BLOCK_ENTITIES.register("drive_joint", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlockEntity::new, FBlocks.DRIVE_JOINT.get())
                    .build(null));

    /** The ball, locked, slider and piston joints placed in coarsespace; in finespace they are voxels and need none. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.bearing.JointBlockEntity>> JOINT =
            BLOCK_ENTITIES.register("joint", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.bearing.JointBlockEntity::new, FBlocks.BALL_JOINT.get(),
                            FBlocks.LOCKED_JOINT.get(), FBlocks.SLIDER_JOINT.get(), FBlocks.PISTON_JOINT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HandCrankBlockEntity>> HAND_CRANK =
            BLOCK_ENTITIES.register("hand_crank", () -> BlockEntityType.Builder
                    .of(HandCrankBlockEntity::new, FBlocks.HAND_CRANK.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterWheelBlockEntity>> WATER_WHEEL =
            BLOCK_ENTITIES.register("water_wheel", () -> BlockEntityType.Builder
                    .of(WaterWheelBlockEntity::new, FBlocks.WATER_WHEEL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrankLinkageBlockEntity>> CRANK_LINKAGE =
            BLOCK_ENTITIES.register("crank_linkage", () -> BlockEntityType.Builder
                    .of(CrankLinkageBlockEntity::new, FBlocks.CRANK_LINKAGE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalHammerBlockEntity>> MECHANICAL_HAMMER =
            BLOCK_ENTITIES.register("mechanical_hammer", () -> BlockEntityType.Builder
                    .of(MechanicalHammerBlockEntity::new, FBlocks.MECHANICAL_HAMMER.get(), FBlocks.TILT_HAMMER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WireDrawerBlockEntity>> WIRE_DRAWER =
            BLOCK_ENTITIES.register("wire_drawer", () -> BlockEntityType.Builder
                    .of(WireDrawerBlockEntity::new, FBlocks.WIRE_DRAWER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RollingMillBlockEntity>> ROLLING_MILL =
            BLOCK_ENTITIES.register("rolling_mill", () -> BlockEntityType.Builder
                    .of(RollingMillBlockEntity::new, FBlocks.ROLLING_MILL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalPressBlockEntity>> MECHANICAL_PRESS =
            BLOCK_ENTITIES.register("mechanical_press", () -> BlockEntityType.Builder
                    .of(MechanicalPressBlockEntity::new, FBlocks.MECHANICAL_PRESS.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.gearcutter.GearCutterBlockEntity>> GEAR_CUTTER =
            BLOCK_ENTITIES.register("gear_cutter", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.gearcutter.GearCutterBlockEntity::new, FBlocks.GEAR_CUTTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrillPressBlockEntity>> DRILL_PRESS =
            BLOCK_ENTITIES.register("drill_press", () -> BlockEntityType.Builder
                    .of(DrillPressBlockEntity::new, FBlocks.DRILL_PRESS.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LatheBlockEntity>> LATHE =
            BLOCK_ENTITIES.register("lathe", () -> BlockEntityType.Builder
                    .of(LatheBlockEntity::new, FBlocks.LATHE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.vice.ViceBlockEntity>> VICE =
            BLOCK_ENTITIES.register("vice", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.vice.ViceBlockEntity::new, FBlocks.VICE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrindingWheelBlockEntity>> GRINDING_WHEEL =
            BLOCK_ENTITIES.register("grinding_wheel", () -> BlockEntityType.Builder
                    .of(GrindingWheelBlockEntity::new, FBlocks.GRINDING_WHEEL.get())
                    .build(null));

    /** One type for both pulley sizes, same as the cogs. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PulleyBlockEntity>> PULLEY =
            BLOCK_ENTITIES.register("pulley", () -> BlockEntityType.Builder
                    .of(PulleyBlockEntity::new, FBlocks.SMALL_PULLEY.get(), FBlocks.LARGE_PULLEY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ClutchBlockEntity>> CLUTCH =
            BLOCK_ENTITIES.register("clutch", () -> BlockEntityType.Builder
                    .of(ClutchBlockEntity::new, FBlocks.CLUTCH.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OverspeedTripBlockEntity>> OVERSPEED_TRIP =
            BLOCK_ENTITIES.register("overspeed_trip", () -> BlockEntityType.Builder
                    .of(OverspeedTripBlockEntity::new, FBlocks.OVERSPEED_TRIP.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimerBlockEntity>> TIMER =
            BLOCK_ENTITIES.register("timer", () -> BlockEntityType.Builder
                    .of(TimerBlockEntity::new, FBlocks.TIMER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ControllerBlockEntity>> CONTROLLER =
            BLOCK_ENTITIES.register("controller", () -> BlockEntityType.Builder
                    .of(ControllerBlockEntity::new, FBlocks.CONTROLLER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.control.controller.ElectricControllerBlockEntity>> ELECTRIC_CONTROLLER =
            BLOCK_ENTITIES.register("electric_controller", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.control.controller.ElectricControllerBlockEntity::new, FBlocks.ELECTRIC_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity>> COMPUTER =
            BLOCK_ENTITIES.register("computer", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity::new, FBlocks.COMPUTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProgrammerBlockEntity>> PROGRAMMER =
            BLOCK_ENTITIES.register("programmer", () -> BlockEntityType.Builder
                    .of(ProgrammerBlockEntity::new, FBlocks.PROGRAMMER.get(), FBlocks.ELECTRIC_PROGRAMMER.get(), FBlocks.COMPUTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FireboxBlockEntity>> FIREBOX =
            BLOCK_ENTITIES.register("firebox", () -> BlockEntityType.Builder
                    .of(FireboxBlockEntity::new, FBlocks.FIREBOX.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.hearth.HearthBlockEntity>> HEARTH =
            BLOCK_ENTITIES.register("hearth", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.hearth.HearthBlockEntity::new, FBlocks.HEARTH.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlockEntity>> STOCKPOT =
            BLOCK_ENTITIES.register("stockpot", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlockEntity::new, FBlocks.STOCKPOT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity>> BREWING_STAND =
            BLOCK_ENTITIES.register("brewing_stand", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity::new, FBlocks.BREWING_STAND.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlockEntity>> ICE_BOX =
            BLOCK_ENTITIES.register("ice_box", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlockEntity::new, FBlocks.ICE_BOX.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.rack.DryingRackBlockEntity>> DRYING_RACK =
            BLOCK_ENTITIES.register("drying_rack", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.rack.DryingRackBlockEntity::new, FBlocks.DRYING_RACK.get())
                    .build(null));

    /** One type for both crucible sizes, for the same reason the cogs share one: size is the block. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrucibleBlockEntity>> CRUCIBLE =
            BLOCK_ENTITIES.register("crucible", () -> BlockEntityType.Builder
                    .of(CrucibleBlockEntity::new, FBlocks.CRUCIBLE.get(), FBlocks.ARC_HEARTH.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlockEntity>> SMELTERY =
            BLOCK_ENTITIES.register("smeltery", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlockEntity::new, FBlocks.SMELTERY_CONTROLLER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenControllerBlockEntity>> COKE_OVEN =
            BLOCK_ENTITIES.register("coke_oven", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenControllerBlockEntity::new, FBlocks.COKE_OVEN_CONTROLLER.get())
                    .build(null));

    /** One type for the hatch and the tap: which it is, is the block. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlockEntity>> COKE_OVEN_PORT =
            BLOCK_ENTITIES.register("coke_oven_port", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlockEntity::new, FBlocks.COKE_OVEN_HATCH.get(), FBlocks.COKE_OVEN_TAP.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlockEntity>> SMELTERY_FAUCET =
            BLOCK_ENTITIES.register("smeltery_faucet", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlockEntity::new, FBlocks.SMELTERY_FAUCET.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.fusion.FusionChamberBlockEntity>> FUSION_CHAMBER =
            BLOCK_ENTITIES.register("fusion_chamber", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.fusion.FusionChamberBlockEntity::new, FBlocks.FUSION_CHAMBER.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.starburner.StarBurnerBlockEntity>> STAR_BURNER =
            BLOCK_ENTITIES.register("star_burner", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.starburner.StarBurnerBlockEntity::new, FBlocks.STAR_BURNER.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.arc.ArcHeadBlockEntity>> ARC_HEAD =
            BLOCK_ENTITIES.register("arc_head", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.arc.ArcHeadBlockEntity::new, FBlocks.ARC_HEAD.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.cutter.PowerCutterBlockEntity>> POWER_CUTTER =
            BLOCK_ENTITIES.register("power_cutter", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.cutter.PowerCutterBlockEntity::new, FBlocks.POWER_CUTTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.engineer.AutoEngineerBlockEntity>> AUTO_ENGINEER =
            BLOCK_ENTITIES.register("auto_engineer", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.engineer.AutoEngineerBlockEntity::new, FBlocks.AUTO_ENGINEER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.cryocooler.CryocoolerBlockEntity>> CRYOCOOLER =
            BLOCK_ENTITIES.register("cryocooler", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.cryocooler.CryocoolerBlockEntity::new, FBlocks.CRYOCOOLER.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.induction.InductionCoilBlockEntity>> INDUCTION_COIL =
            BLOCK_ENTITIES.register("induction_coil", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.induction.InductionCoilBlockEntity::new, FBlocks.INDUCTION_COIL.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.induction.InductionStoveBlockEntity>> INDUCTION_STOVE =
            BLOCK_ENTITIES.register("induction_stove", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.induction.InductionStoveBlockEntity::new, FBlocks.INDUCTION_STOVE.get())
                    .build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.induction.PreheatCoilBlockEntity>> PREHEAT_COIL =
            BLOCK_ENTITIES.register("preheat_coil", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.induction.PreheatCoilBlockEntity::new, FBlocks.PREHEAT_COIL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ValveBlockEntity>> VALVE =
            BLOCK_ENTITIES.register("valve", () -> BlockEntityType.Builder
                    .of(ValveBlockEntity::new, FBlocks.VALVE.get(), FBlocks.THERMAL_VALVE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneEmitterBlockEntity>> REDSTONE_EMITTER =
            BLOCK_ENTITIES.register("redstone_emitter", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneEmitterBlockEntity::new, FBlocks.REDSTONE_EMITTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneReceiverBlockEntity>> REDSTONE_RECEIVER =
            BLOCK_ENTITIES.register("redstone_receiver", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneReceiverBlockEntity::new, FBlocks.REDSTONE_RECEIVER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BellowsBlockEntity>> BELLOWS =
            BLOCK_ENTITIES.register("bellows", () -> BlockEntityType.Builder
                    .of(BellowsBlockEntity::new, FBlocks.BELLOWS.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlockEntity>> HAND_BELLOWS =
            BLOCK_ENTITIES.register("hand_bellows", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlockEntity::new, FBlocks.HAND_BELLOWS.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BimetallicStripBlockEntity>> BIMETALLIC_STRIP =
            BLOCK_ENTITIES.register("bimetallic_strip", () -> BlockEntityType.Builder
                    .of(BimetallicStripBlockEntity::new, FBlocks.BIMETALLIC_STRIP.get())
                    .build(null));

    /** Slice 4's conductor -- see {@code CableBlockEntity}. One type serves every metal's cable. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CableBlockEntity>> CABLE =
            BLOCK_ENTITIES.register("cable", () -> BlockEntityType.Builder
                    .of(CableBlockEntity::new, FBlocks.CABLE.get(), FBlocks.FENCE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GalvanicCellBlockEntity>> GALVANIC_CELL =
            BLOCK_ENTITIES.register("galvanic_cell", () -> BlockEntityType.Builder
                    .of(GalvanicCellBlockEntity::new, FBlocks.GALVANIC_CELL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermoelectricGeneratorBlockEntity>> THERMOELECTRIC_GENERATOR =
            BLOCK_ENTITIES.register("thermoelectric_generator", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermoelectricGeneratorBlockEntity::new, FBlocks.THERMOELECTRIC_GENERATOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.leadchest.LeadChestBlockEntity>> LEAD_CHEST =
            BLOCK_ENTITIES.register("lead_chest", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.leadchest.LeadChestBlockEntity::new, FBlocks.LEAD_CHEST.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.weapon.AmmoCrateBlockEntity>> AMMO_CRATE =
            BLOCK_ENTITIES.register("ammo_crate", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.weapon.AmmoCrateBlockEntity::new, FBlocks.AMMO_CRATE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LeydenJarBlockEntity>> LEYDEN_JAR =
            BLOCK_ENTITIES.register("leyden_jar", () -> BlockEntityType.Builder
                    .of(LeydenJarBlockEntity::new, FBlocks.LEYDEN_JAR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity>> BATTERY =
            BLOCK_ENTITIES.register("battery", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity::new, FBlocks.BATTERY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.refrigeration.RefrigerationUnitBlockEntity>> REFRIGERATION_UNIT =
            BLOCK_ENTITIES.register("refrigeration_unit", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.refrigeration.RefrigerationUnitBlockEntity::new, FBlocks.REFRIGERATION_UNIT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.robot.RobotDockBlockEntity>> ROBOT_DOCK =
            BLOCK_ENTITIES.register("robot_dock", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.robot.RobotDockBlockEntity::new, FBlocks.ROBOT_DOCK.get(), FBlocks.ROBOT_REEL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.radio.LoudspeakerBlockEntity>> LOUDSPEAKER =
            BLOCK_ENTITIES.register("loudspeaker", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.radio.LoudspeakerBlockEntity::new, FBlocks.LOUDSPEAKER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.robot.RobotMastBlockEntity>> ROBOT_MAST =
            BLOCK_ENTITIES.register("robot_mast", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.robot.RobotMastBlockEntity::new, FBlocks.ROBOT_MAST.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.robot.RobotBoardBlockEntity>> ROBOT_BOARD =
            BLOCK_ENTITIES.register("robot_board", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.robot.RobotBoardBlockEntity::new, FBlocks.ROBOT_BOARD.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.robot.RobotArmBlockEntity>> ROBOT_ARM =
            BLOCK_ENTITIES.register("robot_arm", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.robot.RobotArmBlockEntity::new, FBlocks.ROBOT_ARM.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.essentiaadapter.EssentiaAdapterBlockEntity>> ESSENTIA_ADAPTER =
            BLOCK_ENTITIES.register("essentia_adapter", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.essentiaadapter.EssentiaAdapterBlockEntity::new, FBlocks.ESSENTIA_ADAPTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.vistap.VisTapBlockEntity>> VIS_TAP =
            BLOCK_ENTITIES.register("vis_tap", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.vistap.VisTapBlockEntity::new, FBlocks.VIS_TAP.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.energyfitting.EnergyFittingBlockEntity>> ENERGY_FITTING =
            BLOCK_ENTITIES.register("energy_fitting", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.energyfitting.EnergyFittingBlockEntity::new, FBlocks.ENERGY_FITTING.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.charger.ChargerBlockEntity>> CHARGER =
            BLOCK_ENTITIES.register("charger", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.charger.ChargerBlockEntity::new, FBlocks.CHARGER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.gantry.GantryBlockEntity>> GANTRY =
            BLOCK_ENTITIES.register("charging_gantry", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.gantry.GantryBlockEntity::new, FBlocks.CHARGING_GANTRY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.rectifier.RectifierBlockEntity>> RECTIFIER =
            BLOCK_ENTITIES.register("rectifier", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.rectifier.RectifierBlockEntity::new, FBlocks.RECTIFIER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.converter.ConverterBlockEntity>> CONVERTER =
            BLOCK_ENTITIES.register("converter", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.converter.ConverterBlockEntity::new, FBlocks.CONVERTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.converter.ConverterTapBlockEntity>> CONVERTER_TAP =
            BLOCK_ENTITIES.register("converter_tap", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.converter.ConverterTapBlockEntity::new, FBlocks.CONVERTER_TAP.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.thermalstore.ThermalStoreBlockEntity>> THERMAL_STORE =
            BLOCK_ENTITIES.register("thermal_store", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.thermalstore.ThermalStoreBlockEntity::new, FBlocks.THERMAL_STORE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DynamotorBlockEntity>> DYNAMOTOR =
            BLOCK_ENTITIES.register("dynamotor", () -> BlockEntityType.Builder
                    .of(DynamotorBlockEntity::new, FBlocks.DYNAMOTOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoilBlockEntity>> COIL =
            BLOCK_ENTITIES.register("coil", () -> BlockEntityType.Builder
                    .of(CoilBlockEntity::new, FBlocks.HEATING_COIL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BreakerBlockEntity>> BREAKER =
            BLOCK_ENTITIES.register("breaker", () -> BlockEntityType.Builder
                    .of(BreakerBlockEntity::new, FBlocks.BREAKER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.detector.CohererBlockEntity>> COHERER =
            BLOCK_ENTITIES.register("coherer", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.detector.CohererBlockEntity::new, FBlocks.COHERER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.winch.WinchBlockEntity>> WINCH =
            BLOCK_ENTITIES.register("winch", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.winch.WinchBlockEntity::new, FBlocks.WINCH.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity>> FEAST =
            BLOCK_ENTITIES.register("feast", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity::new, FBlocks.FEAST.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.combat.tether.SheaveBlockEntity>> SHEAVE =
            BLOCK_ENTITIES.register("sheave", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.combat.tether.SheaveBlockEntity::new, FBlocks.SHEAVE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.combat.tether.PitonBlockEntity>> PITON =
            BLOCK_ENTITIES.register("piton", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.combat.tether.PitonBlockEntity::new, FBlocks.PITON.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlockEntity>> PLANTED_PICK =
            BLOCK_ENTITIES.register("planted_pick", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlockEntity::new, FBlocks.PLANTED_PICK.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.detector.WhiskerBlockEntity>> WHISKER =
            BLOCK_ENTITIES.register("whisker", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.detector.WhiskerBlockEntity::new, FBlocks.WHISKER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.oven.ReflowOvenBlockEntity>> REFLOW_OVEN =
            BLOCK_ENTITIES.register("reflow_oven", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.oven.ReflowOvenBlockEntity::new, FBlocks.REFLOW_OVEN.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlockEntity>> PHOSPHOR_DISPLAY =
            BLOCK_ENTITIES.register("phosphor_display", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlockEntity::new, FBlocks.PHOSPHOR_DISPLAY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlockEntity>> OSCILLOSCOPE =
            BLOCK_ENTITIES.register("oscilloscope", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlockEntity::new, FBlocks.OSCILLOSCOPE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.relay.RelayBlockEntity>> RELAY =
            BLOCK_ENTITIES.register("relay", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.relay.RelayBlockEntity::new, FBlocks.RELAY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuseBlockEntity>> FUSE =
            BLOCK_ENTITIES.register("fuse", () -> BlockEntityType.Builder
                    .of(FuseBlockEntity::new, FBlocks.FUSE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectromagnetBlockEntity>> ELECTROMAGNET =
            BLOCK_ENTITIES.register("electromagnet", () -> BlockEntityType.Builder
                    .of(ElectromagnetBlockEntity::new, FBlocks.ELECTROMAGNET.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LampBlockEntity>> LAMP =
            BLOCK_ENTITIES.register("lamp", () -> BlockEntityType.Builder
                    .of(LampBlockEntity::new, FBlocks.LAMP.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.electrolyser.ElectrolyserBlockEntity>> ELECTROLYSER =
            BLOCK_ENTITIES.register("electrolyser", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.electrolyser.ElectrolyserBlockEntity::new, FBlocks.ELECTROLYSER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectrolyticCellBlockEntity>> ELECTROLYTIC_CELL =
            BLOCK_ENTITIES.register("electrolytic_cell", () -> BlockEntityType.Builder
                    .of(ElectrolyticCellBlockEntity::new, FBlocks.ELECTROLYTIC_CELL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectrostaticGeneratorBlockEntity>>
            ELECTROSTATIC_GENERATOR = BLOCK_ENTITIES.register("electrostatic_generator", () -> BlockEntityType.Builder
                    .of(ElectrostaticGeneratorBlockEntity::new, FBlocks.ELECTROSTATIC_GENERATOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.solar.SolarMirrorBlockEntity>> SOLAR_MIRROR =
            BLOCK_ENTITIES.register("solar_mirror", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.solar.SolarMirrorBlockEntity::new, FBlocks.SOLAR_MIRROR.get())
                    .build(null));

    /** The Bellows' opposite -- see {@code DamperBlockEntity}'s own doc. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DamperBlockEntity>> DAMPER =
            BLOCK_ENTITIES.register("damper", () -> BlockEntityType.Builder
                    .of(DamperBlockEntity::new, FBlocks.DAMPER.get())
                    .build(null));

    /** Thermal -> Steam. See {@code FTuning}'s {@code --- the boiler ---} section for why this
     * is not the same block as {@link #STEAM_ENGINE}. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BoilerBlockEntity>> BOILER =
            BLOCK_ENTITIES.register("boiler", () -> BlockEntityType.Builder
                    .of(BoilerBlockEntity::new, FBlocks.BOILER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CondenserBlockEntity>> CONDENSER =
            BLOCK_ENTITIES.register("condenser", () -> BlockEntityType.Builder
                    .of(CondenserBlockEntity::new, FBlocks.CONDENSER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PumpBlockEntity>> PUMP =
            BLOCK_ENTITIES.register("pump", () -> BlockEntityType.Builder
                    .of(PumpBlockEntity::new, FBlocks.PUMP.get())
                    .build(null));

    /** Steam -> rotation. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteamEngineBlockEntity>> STEAM_ENGINE =
            BLOCK_ENTITIES.register("steam_engine", () -> BlockEntityType.Builder
                    .of(SteamEngineBlockEntity::new, FBlocks.STEAM_ENGINE.get())
                    .build(null));

    /** Steam -> rotation at factory scale. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteamTurbineBlockEntity>> STEAM_TURBINE =
            BLOCK_ENTITIES.register("steam_turbine", () -> BlockEntityType.Builder
                    .of(SteamTurbineBlockEntity::new, FBlocks.STEAM_TURBINE.get())
                    .build(null));

    /**
     * One type for all three vessels -- {@link VesselKind} is read off the block at the
     * position, not the type, the same way the crucible's two sizes share one type.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ThermalVesselBlockEntity>> THERMAL_VESSEL =
            BLOCK_ENTITIES.register("thermal_vessel", () -> BlockEntityType.Builder
                    .of((pos, state) -> new ThermalVesselBlockEntity(pos, state,
                                    state.getBlock() instanceof ThermalVesselBlock block
                                            ? block.getKind() : VesselKind.FURNACE),
                            FBlocks.FURNACE.get(), FBlocks.SMOKER.get(), FBlocks.BLAST_FURNACE.get(),
                            FBlocks.KILN.get(), FBlocks.ANNEALING_FURNACE.get(), FBlocks.IMPROVED_FURNACE.get(), FBlocks.IMPROVED_BLAST_FURNACE.get(),
                            FBlocks.PUDDLING_FURNACE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeatExchangerBlockEntity>> HEAT_EXCHANGER =
            BLOCK_ENTITIES.register("heat_exchanger", () -> BlockEntityType.Builder
                    .of(HeatExchangerBlockEntity::new, FBlocks.HEAT_EXCHANGER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PressureVesselBlockEntity>> PRESSURE_VESSEL =
            BLOCK_ENTITIES.register("pressure_vessel", () -> BlockEntityType.Builder
                    .of(PressureVesselBlockEntity::new, FBlocks.PRESSURE_VESSEL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeControllerBlockEntity>> CREATIVE_CONTROLLER =
            BLOCK_ENTITIES.register("creative_controller", () -> BlockEntityType.Builder
                    .of(CreativeControllerBlockEntity::new, FBlocks.CREATIVE_CONTROLLER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeHeatBlockEntity>> CREATIVE_HEAT =
            BLOCK_ENTITIES.register("creative_heat", () -> BlockEntityType.Builder
                    .of(CreativeHeatBlockEntity::new, FBlocks.CREATIVE_HEAT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity>> CREATIVE_XP =
            BLOCK_ENTITIES.register("creative_xp", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity::new, FBlocks.CREATIVE_XP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeRotationBlockEntity>> CREATIVE_ROTATION =
            BLOCK_ENTITIES.register("creative_rotation", () -> BlockEntityType.Builder
                    .of(CreativeRotationBlockEntity::new, FBlocks.CREATIVE_ROTATION.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeElectricBlockEntity>> CREATIVE_ELECTRIC =
            BLOCK_ENTITIES.register("creative_electric", () -> BlockEntityType.Builder
                    .of(CreativeElectricBlockEntity::new, FBlocks.CREATIVE_ELECTRIC.get()).build(null));

    // --- petrochemistry, phase 1 ---
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.xp.CrystalHolderBlockEntity>> CRYSTAL_HOLDER =
            BLOCK_ENTITIES.register("crystal_holder", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.xp.CrystalHolderBlockEntity::new, FBlocks.CRYSTAL_HOLDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.xp.CrystalBankBlockEntity>> CRYSTAL_BANK =
            BLOCK_ENTITIES.register("crystal_bank", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.xp.CrystalBankBlockEntity::new, FBlocks.CRYSTAL_BANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.creeper.CreeperPenBlockEntity>> CREEPER_PEN =
            BLOCK_ENTITIES.register("creeper_pen", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.creeper.CreeperPenBlockEntity::new, FBlocks.CREEPER_PEN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.sculk.CultureDishBlockEntity>> CULTURE_DISH =
            BLOCK_ENTITIES.register("culture_dish", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.sculk.CultureDishBlockEntity::new, FBlocks.CULTURE_DISH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.sculk.SculkGrowerBlockEntity>> SCULK_GROWER =
            BLOCK_ENTITIES.register("sculk_grower", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.sculk.SculkGrowerBlockEntity::new, FBlocks.SCULK_GROWER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlockEntity>> XP_TAP =
            BLOCK_ENTITIES.register("xp_tap", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlockEntity::new, FBlocks.ORB_ABSORBER.get(), FBlocks.ORE_TAP.get(),
                            FBlocks.TRADE_TAP.get(), FBlocks.SMELTER_TAP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.sculk.CatalystTapBlockEntity>> CATALYST_TAP =
            BLOCK_ENTITIES.register("catalyst_tap", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.sculk.CatalystTapBlockEntity::new, FBlocks.CATALYST_TAP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.sculk.SculkRelayBlockEntity>> SCULK_RELAY =
            BLOCK_ENTITIES.register("sculk_relay", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.sculk.SculkRelayBlockEntity::new, FBlocks.SCULK_RELAY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlockEntity>> SPELL_RECEIVER =
            BLOCK_ENTITIES.register("spell_receiver", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlockEntity::new, FBlocks.SPELL_RECEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlockEntity>> ORDER_READER =
            BLOCK_ENTITIES.register("order_reader", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlockEntity::new, FBlocks.ORDER_READER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.source.SourceHearthBlockEntity>> SOURCE_HEARTH =
            BLOCK_ENTITIES.register("source_hearth", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.source.SourceHearthBlockEntity::new, FBlocks.SOURCE_HEARTH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.brazier.BindingBrazierBlockEntity>> BINDING_BRAZIER =
            BLOCK_ENTITIES.register("binding_brazier", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.brazier.BindingBrazierBlockEntity::new, FBlocks.BINDING_BRAZIER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaCollectorBlockEntity>> AMPERELLIA_COLLECTOR =
            BLOCK_ENTITIES.register("amperellia_collector", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaCollectorBlockEntity::new, FBlocks.AMPERELLIA_COLLECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaBlockEntity>> AMPERELLIA =
            BLOCK_ENTITIES.register("amperellia", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaBlockEntity::new, FBlocks.AMPERELLIA.get()).build(null));
    /**
     * The campfires' own type: vanilla's builds a plain CampfireBlockEntity when a saved chunk loads, which is no heat source. It also takes
     * foreign campfires by tag: {@code BlockEntityTypeAddBlocksEvent} refuses a block that is not a subclass of ours.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlockEntity>> CAMPFIRE =
            BLOCK_ENTITIES.register("campfire", () -> new BlockEntityType<>(
                    io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlockEntity::new,
                    java.util.Set.of(FBlocks.CAMPFIRE.get(), FBlocks.SOUL_CAMPFIRE.get()), null) {
                @Override
                public boolean isValid(net.minecraft.world.level.block.state.BlockState state) {
                    return super.isValid(state) || state.is(io.github.soundgoodizerfan.feedback.compat.ForeignCampfires.TAG);
                }
            });
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity>> SKILLET =
            BLOCK_ENTITIES.register("skillet", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity::new, FBlocks.SKILLET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.xp.XpWireBlockEntity>> XP_WIRE =
            BLOCK_ENTITIES.register("xp_wire", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.xp.XpWireBlockEntity::new, FBlocks.XP_WIRE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateBlockEntity>> LEVITATION_PLATE =
            BLOCK_ENTITIES.register("levitation_plate", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateBlockEntity::new, FBlocks.LEVITATION_PLATE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.hydride.HydrideBedBlockEntity>> HYDRIDE_BED =
            BLOCK_ENTITIES.register("hydride_bed", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.hydride.HydrideBedBlockEntity::new, FBlocks.HYDRIDE_BED.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.pipe.PipeBlockEntity>> PIPE =
            BLOCK_ENTITIES.register("pipe", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.pipe.PipeBlockEntity::new, FormItems.all().stream()
                            .filter(g -> g.form().equals("pipe")).map(g -> (net.minecraft.world.level.block.Block) g.block().get())
                            .toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.creative.CreativeFluidBlockEntity>> CREATIVE_FLUID =
            BLOCK_ENTITIES.register("creative_fluid", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.creative.CreativeFluidBlockEntity::new, FBlocks.CREATIVE_FLUID.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBaseBlockEntity>> DERRICK_BASE =
            BLOCK_ENTITIES.register("derrick_base", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBaseBlockEntity::new, FBlocks.DERRICK_BASE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.derrick.DerrickCasingBlockEntity>> DERRICK_CASING =
            BLOCK_ENTITIES.register("derrick_casing", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.derrick.DerrickCasingBlockEntity::new, FBlocks.DERRICK_CASING.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.turbinestage.TurbineStageBlockEntity>> TURBINE_STAGE =
            BLOCK_ENTITIES.register("turbine_stage", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.turbinestage.TurbineStageBlockEntity::new, FBlocks.TURBINE_STAGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.shaftfurnace.HearthBlockEntity>> FURNACE_HEARTH =
            BLOCK_ENTITIES.register("furnace_hearth", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.shaftfurnace.HearthBlockEntity::new, FBlocks.FURNACE_HEARTH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.shaftfurnace.TuyereBlockEntity>> TUYERE =
            BLOCK_ENTITIES.register("tuyere", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.shaftfurnace.TuyereBlockEntity::new, FBlocks.TUYERE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.coolingtower.CoolingTowerBlockEntity>> COOLING_TOWER =
            BLOCK_ENTITIES.register("cooling_tower", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.coolingtower.CoolingTowerBlockEntity::new, FBlocks.COOLING_TOWER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.dam.TurbineHouseBlockEntity>> TURBINE_HOUSE =
            BLOCK_ENTITIES.register("turbine_house", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.dam.TurbineHouseBlockEntity::new, FBlocks.TURBINE_HOUSE.get()).build(null));
    /** Stateless stack parts: a block whose role, rule and faces are all its own block's (extraction stage, penstock, furnace courses). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlockEntity>> STACK_PART =
            BLOCK_ENTITIES.register("stack_part", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlockEntity::new, FBlocks.EXTRACTION_STAGE.get(), FBlocks.FURNACE_BOSH.get(), FBlocks.FURNACE_SHAFT.get(), FBlocks.PENSTOCK.get(), FBlocks.DAM_INTAKE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionFeedBlockEntity>> EXTRACTION_FEED =
            BLOCK_ENTITIES.register("extraction_feed", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionFeedBlockEntity::new, FBlocks.EXTRACTION_FEED.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.space.AirValveBlockEntity>> AIR_VALVE =
            BLOCK_ENTITIES.register("air_valve", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.space.AirValveBlockEntity::new, FBlocks.AIR_VALVE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.CoolantPortBlockEntity>> COOLANT_PORT =
            BLOCK_ENTITIES.register("coolant_port", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.CoolantPortBlockEntity::new, FBlocks.COOLANT_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.StarSeatBlockEntity>> STAR_SEAT =
            BLOCK_ENTITIES.register("star_seat", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.StarSeatBlockEntity::new, FBlocks.STAR_SEAT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.SpentFuelPoolBlockEntity>> SPENT_FUEL_POOL =
            BLOCK_ENTITIES.register("spent_fuel_pool", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.SpentFuelPoolBlockEntity::new, FBlocks.SPENT_FUEL_POOL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.centrifuge.GasCentrifugeBlockEntity>> GAS_CENTRIFUGE =
            BLOCK_ENTITIES.register("gas_centrifuge", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.centrifuge.GasCentrifugeBlockEntity::new, FBlocks.GAS_CENTRIFUGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.ReactorCoreBlockEntity>> REACTOR_CORE =
            BLOCK_ENTITIES.register("reactor_core", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.ReactorCoreBlockEntity::new, FBlocks.REACTOR_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.FuelChannelBlockEntity>> FUEL_CHANNEL =
            BLOCK_ENTITIES.register("fuel_channel", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.FuelChannelBlockEntity::new, FBlocks.FUEL_CHANNEL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.ControlAssemblyBlockEntity>> CONTROL_ASSEMBLY =
            BLOCK_ENTITIES.register("control_assembly", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.ControlAssemblyBlockEntity::new, FBlocks.CONTROL_ASSEMBLY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.compat.occultism.DemonCoreBlockEntity>> DEMON_CORE =
            BLOCK_ENTITIES.register("demon_core", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.compat.occultism.DemonCoreBlockEntity::new, FBlocks.DEMON_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.CoreSlagBlockEntity>> CORE_SLAG =
            BLOCK_ENTITIES.register("core_slag", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.CoreSlagBlockEntity::new, FBlocks.CORE_SLAG.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.derrick.MagmaHeadBlockEntity>> MAGMA_HEAD =
            BLOCK_ENTITIES.register("magma_head", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.derrick.MagmaHeadBlockEntity::new, FBlocks.MAGMA_HEAD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.derrick.WellheadBlockEntity>> WELLHEAD =
            BLOCK_ENTITIES.register("wellhead", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.derrick.WellheadBlockEntity::new, FBlocks.WELLHEAD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlockEntity>> CASTING_TABLE =
            BLOCK_ENTITIES.register("casting_table", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlockEntity::new, FBlocks.CASTING_TABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryDrainBlockEntity>> SMELTERY_DRAIN =
            BLOCK_ENTITIES.register("smeltery_drain", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryDrainBlockEntity::new, FBlocks.SMELTERY_DRAIN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity>> CASTING_BASIN =
            BLOCK_ENTITIES.register("casting_basin", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity::new, FBlocks.CASTING_BASIN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.column.ReboilerBlockEntity>> REBOILER =
            BLOCK_ENTITIES.register("reboiler", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.column.ReboilerBlockEntity::new, FBlocks.REBOILER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.column.TrayBlockEntity>> TRAY =
            BLOCK_ENTITIES.register("tray", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.column.TrayBlockEntity::new, FBlocks.TRAY.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.reactor.ReactorBlockEntity>> REACTOR =
            BLOCK_ENTITIES.register("reactor", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.reactor.ReactorBlockEntity::new, FBlocks.REACTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.turbine.GasTurbineBlockEntity>> GAS_TURBINE =
            BLOCK_ENTITIES.register("gas_turbine", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.turbine.GasTurbineBlockEntity::new, FBlocks.GAS_TURBINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraBlockEntity>> BLOCK_CAMERA =
            BLOCK_ENTITIES.register("block_camera", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraBlockEntity::new, FBlocks.BLOCK_CAMERA.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.flare.FlareBlockEntity>> FLARE =
            BLOCK_ENTITIES.register("flare", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.flare.FlareBlockEntity::new, FBlocks.FLARE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.note.NoteBlockEntity>> NOTE_BLOCK =
            BLOCK_ENTITIES.register("note_block", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.note.NoteBlockEntity::new, FBlocks.NOTE_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonBlockEntity>> MODULAR_PISTON =
            BLOCK_ENTITIES.register("piston", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonBlockEntity::new, FBlocks.MODULAR_PISTON.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.compressor.CompressorBlockEntity>> COMPRESSOR =
            BLOCK_ENTITIES.register("compressor", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.compressor.CompressorBlockEntity::new, FBlocks.COMPRESSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.thresher.ThresherBlockEntity>> THRESHER =
            BLOCK_ENTITIES.register("thresher", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.thresher.ThresherBlockEntity::new, FBlocks.THRESHER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.dryer.DryerBlockEntity>> VACUUM_DRYER =
            BLOCK_ENTITIES.register("vacuum_dryer", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.dryer.DryerBlockEntity::new, FBlocks.VACUUM_DRYER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.gastank.GasTankBlockEntity>> GAS_TANK =
            BLOCK_ENTITIES.register("gas_tank", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.gastank.GasTankBlockEntity::new, FBlocks.GAS_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.burner.BurnerBlockEntity>> BURNER =
            BLOCK_ENTITIES.register("burner", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.burner.BurnerBlockEntity::new, FBlocks.BURNER.get()).build(null));

    private FBlockEntities() {
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.TubeBlockEntity>> TUBE =
            BLOCK_ENTITIES.register("tube", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.TubeBlockEntity::new, FBlocks.TUBE.get(), FBlocks.LINED_TUBE.get(), FBlocks.WIDE_TUBE.get(), FBlocks.EVACUATED_TUBE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlockEntity>> TUBE_JUNCTION =
            BLOCK_ENTITIES.register("tube_junction", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlockEntity::new, FBlocks.TUBE_JUNCTION.get(), FBlocks.PROGRAMMED_JUNCTION.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlockEntity>> TUBE_STATION =
            BLOCK_ENTITIES.register("tube_station", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlockEntity::new, FBlocks.TUBE_STATION.get(), FBlocks.SORTING_STATION.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.VacuumPumpBlockEntity>> VACUUM_PUMP =
            BLOCK_ENTITIES.register("vacuum_pump", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.VacuumPumpBlockEntity::new, FBlocks.VACUUM_PUMP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.LinearMotorBlockEntity>> LINEAR_MOTOR =
            BLOCK_ENTITIES.register("linear_motor", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.LinearMotorBlockEntity::new, FBlocks.LINEAR_MOTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.tube.AirSourceBlockEntity>> CREATIVE_AIR =
            BLOCK_ENTITIES.register("creative_air", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.tube.AirSourceBlockEntity::new, FBlocks.CREATIVE_AIR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.ender.EnderPortBlockEntity>> ENDER_PORT =
            BLOCK_ENTITIES.register("ender_port", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.ender.EnderPortBlockEntity::new, FBlocks.ENDER_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.optical.OpticalTerminalBlockEntity>> OPTICAL_TERMINAL =
            BLOCK_ENTITIES.register("optical_terminal", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.optical.OpticalTerminalBlockEntity::new, FBlocks.OPTICAL_TERMINAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.laser.LaserBlockEntity>> LASER =
            BLOCK_ENTITIES.register("laser", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.laser.LaserBlockEntity::new, FBlocks.LASER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.rub.RubGeneratorBlockEntity>> RUB_GENERATOR =
            BLOCK_ENTITIES.register("rub_generator", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.rub.RubGeneratorBlockEntity::new, FBlocks.RUB_GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.scrubber.EssentiaVentBlockEntity>> ESSENTIA_VENT =
            BLOCK_ENTITIES.register("essentia_vent", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.scrubber.EssentiaVentBlockEntity::new, FBlocks.ESSENTIA_VENT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.scrubber.ScrubbingBedBlockEntity>> SCRUBBING_BED =
            BLOCK_ENTITIES.register("scrubbing_bed", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.scrubber.ScrubbingBedBlockEntity::new, FBlocks.SCRUBBING_BED.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlockEntity>> DATA_PORT =
            BLOCK_ENTITIES.register("data_port", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlockEntity::new, FBlocks.DATA_PORT.get()).build(null));

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
