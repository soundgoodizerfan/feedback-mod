// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.bimetallic.BimetallicStripBlock;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerBlock;
import io.github.soundgoodizerfan.feedback.control.controller.CreativeControllerBlock;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerBlock;
import io.github.soundgoodizerfan.feedback.control.timer.TimerBlock;
import io.github.soundgoodizerfan.feedback.machine.bellows.BellowsBlock;
import io.github.soundgoodizerfan.feedback.machine.cable.CableBlock;
import io.github.soundgoodizerfan.feedback.machine.cell.GalvanicCellBlock;
import io.github.soundgoodizerfan.feedback.machine.capacitor.LeydenJarBlock;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlock;
import io.github.soundgoodizerfan.feedback.machine.coil.CoilBlock;
import io.github.soundgoodizerfan.feedback.machine.breaker.BreakerBlock;
import io.github.soundgoodizerfan.feedback.machine.breaker.FuseBlock;
import io.github.soundgoodizerfan.feedback.machine.electrolytic.ElectrolyticCellBlock;
import io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlock;
import io.github.soundgoodizerfan.feedback.machine.lamp.LampBlock;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeElectricBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeHeatBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeSourceBlock;
import io.github.soundgoodizerfan.feedback.machine.electrostatic.ElectrostaticGeneratorBlock;
import io.github.soundgoodizerfan.feedback.machine.boiler.BoilerBlock;
import io.github.soundgoodizerfan.feedback.machine.clutch.ClutchBlock;
import io.github.soundgoodizerfan.feedback.machine.overspeedtrip.OverspeedTripBlock;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlock;
import io.github.soundgoodizerfan.feedback.machine.crucible.InsulationBlock;
import io.github.soundgoodizerfan.feedback.machine.damper.DamperBlock;
import io.github.soundgoodizerfan.feedback.machine.firebox.FireboxBlock;
import io.github.soundgoodizerfan.feedback.machine.cog.CogBlock;
import io.github.soundgoodizerfan.feedback.machine.gearbox.GearboxBlock;
import io.github.soundgoodizerfan.feedback.machine.adapter.RotationAdapterBlock;
import io.github.soundgoodizerfan.feedback.machine.bearing.RingGearBlock;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointBlock;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock;
import io.github.soundgoodizerfan.feedback.machine.grindingwheel.GrindingWheelBlock;
import io.github.soundgoodizerfan.feedback.machine.crank.HandCrankBlock;
import io.github.soundgoodizerfan.feedback.machine.drillpress.DrillPressBlock;
import io.github.soundgoodizerfan.feedback.machine.hammer.MechanicalHammerBlock;
import io.github.soundgoodizerfan.feedback.machine.lathe.LatheBlock;
import io.github.soundgoodizerfan.feedback.machine.heatexchanger.HeatExchangerBlock;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlock;
import io.github.soundgoodizerfan.feedback.machine.press.MechanicalPressBlock;
import io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlock;
import io.github.soundgoodizerfan.feedback.machine.pressurevessel.PressureVesselBlock;
import io.github.soundgoodizerfan.feedback.machine.rollingmill.RollingMillBlock;
import io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlock;
import io.github.soundgoodizerfan.feedback.machine.shaft.FlywheelBlock;
import io.github.soundgoodizerfan.feedback.machine.condenser.CondenserBlock;
import io.github.soundgoodizerfan.feedback.machine.pump.PumpBlock;
import io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlock;
import io.github.soundgoodizerfan.feedback.machine.steamturbine.SteamTurbineBlock;
import io.github.soundgoodizerfan.feedback.machine.valve.ValveBlock;
import io.github.soundgoodizerfan.feedback.machine.wiredrawer.WireDrawerBlock;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlock;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselKind;
import io.github.soundgoodizerfan.feedback.machine.waterwheel.WaterWheelBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);

    /** The invisible light a lantern on a worn pack gives; it removes itself unless its wearer still holds it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.modular.part.PackLightBlock> PACK_LIGHT = BLOCKS.register("pack_light",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.PackLightBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .noCollission().noOcclusion().replaceable().air().lightLevel(s -> io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.PACK_LAMP_LEVEL)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    public static final DeferredBlock<ShaftBlock> SHAFT = BLOCKS.register("shaft",
            () -> new ShaftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    /**
     * The obvious first physical upgrade -- a bushed, greased Shaft with a lower Su
     * loss constant. Same block class as {@link #SHAFT}, per {@code CogBlock}'s own precedent for
     * a family that differs only in the figures stamped on it.
     */
    public static final DeferredBlock<ShaftBlock> BEARING = BLOCKS.register("bearing",
            () -> new ShaftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion(),
                    MachineTuning.BEARING_DRAG_SU_PER_RPM, RotationTuning.SHAFT_INERTIA));

    /** A shaft with a heavy rim: inertia, and the drag of carrying it. See {@code FlywheelBlock}. */
    public static final DeferredBlock<FlywheelBlock> FLYWHEEL = BLOCKS.register("flywheel",
            () -> new FlywheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /**
     * Two sizes, one block class. Small meshed with small is 1:1 reversed; large against small
     * doubles the speed and halves the force, and the other way round going the other way.
     */
    public static final DeferredBlock<CogBlock> SMALL_COG = BLOCKS.register("small_cog",
            () -> new CogBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion(),
                    12, 8, 4,
                    MachineTuning.SMALL_COG_DRAG_SU_PER_RPM, MachineTuning.SMALL_COG_INERTIA));

    public static final DeferredBlock<CogBlock> LARGE_COG = BLOCKS.register("large_cog",
            () -> new CogBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion(),
                    // Outline clamped to the block; the model draws the disc wider.
                    24, 8, 4,
                    MachineTuning.LARGE_COG_DRAG_SU_PER_RPM, MachineTuning.LARGE_COG_INERTIA));

    public static final DeferredBlock<GearboxBlock> GEARBOX = BLOCKS.register("gearbox",
            () -> new GearboxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    /** One shaft in, one shaft out that the input drives only while it is the faster; see {@code FreewheelBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.freewheel.FreewheelBlock> FREEWHEEL = BLOCKS.register("freewheel",
            () -> new io.github.soundgoodizerfan.feedback.machine.freewheel.FreewheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion()));

    /** One shaft in, two axles out, sharing the speed by their loads; see {@code DifferentialBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlock> DIFFERENTIAL = BLOCKS.register("differential",
            () -> new io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion()));

    /** The joint between full-size rotation and micro-block rotation; see {@code RotationAdapterBlock}. */
    public static final DeferredBlock<RotationAdapterBlock> ROTATION_ADAPTER = BLOCKS.register("rotation_adapter",
            () -> new RotationAdapterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    /** A face add-on that turns what is in front of it as a Sable body; see {@code RotaryBearingBlock}. */
    public static final DeferredBlock<RotaryBearingBlock> ROTARY_BEARING = BLOCKS.register("rotary_bearing",
            () -> new RotaryBearingBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.vehicle.spring.SpringMountBlock> SPRING_MOUNT =
            BLOCKS.register("spring_mount", () -> new io.github.soundgoodizerfan.feedback.vehicle.spring.SpringMountBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion()));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlock> DRIVE_JOINT =
            BLOCKS.register("drive_joint", () -> new io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion()));

    /** Joints for micro builds (vehicles v2 spec): a ball inside a cone, a rigid lock, a spring slider, a servo piston. */
    public static final DeferredBlock<JointBlock> BALL_JOINT = BLOCKS.register("ball_joint",
            () -> new JointBlock(Joint.Kind.BALL, jointProperties()));
    public static final DeferredBlock<JointBlock> LOCKED_JOINT = BLOCKS.register("locked_joint",
            () -> new JointBlock(Joint.Kind.LOCKED, jointProperties()));
    public static final DeferredBlock<JointBlock> SLIDER_JOINT = BLOCKS.register("slider_joint",
            () -> new JointBlock(Joint.Kind.SLIDER, jointProperties()));
    public static final DeferredBlock<JointBlock> PISTON_JOINT = BLOCKS.register("piston_joint",
            () -> new JointBlock(Joint.Kind.PISTON, jointProperties()));

    private static BlockBehaviour.Properties jointProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion();
    }

    /** A four-step ramp for micro builds; see {@code MicroWedgeBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.vehicle.micro.MicroWedgeBlock> MICRO_WEDGE = BLOCKS.register("micro_wedge",
            () -> new io.github.soundgoodizerfan.feedback.vehicle.micro.MicroWedgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(2.0f).sound(SoundType.STONE).noOcclusion()));

    /** Tire stock made of synthetic rubber: a block whose micro voxels make a wheel's tread; see {@code MicroWheels}. */
    public static final DeferredBlock<net.minecraft.world.level.block.Block> TIRE_RUBBER = BLOCKS.register("tire_rubber",
            () -> new net.minecraft.world.level.block.Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(1.0f).sound(SoundType.WOOL)));

    /** The same, driven at its rim by a cog: hollow; see {@code RingGearBlock}. */
    public static final DeferredBlock<RingGearBlock> RING_GEAR = BLOCKS.register("ring_gear",
            () -> new RingGearBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    /** A ring gear with a large cog's teeth: turns what it carries at half a small ring's speed; see {@code LargeRingGearBlock}. */
    public static final DeferredBlock<RingGearBlock> LARGE_RING_GEAR = BLOCKS.register("large_ring_gear",
            () -> new io.github.soundgoodizerfan.feedback.machine.bearing.LargeRingGearBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.COPPER).noOcclusion()));

    public static final DeferredBlock<HandCrankBlock> HAND_CRANK = BLOCKS.register("hand_crank",
            () -> new HandCrankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<WaterWheelBlock> WATER_WHEEL = BLOCKS.register("water_wheel",
            () -> new WaterWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<CrankLinkageBlock> CRANK_LINKAGE = BLOCKS.register("crank_linkage",
            () -> new CrankLinkageBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<MechanicalHammerBlock> MECHANICAL_HAMMER = BLOCKS.register("mechanical_hammer",
            () -> new MechanicalHammerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.hammer.TiltHammerBlock> TILT_HAMMER = BLOCKS.register("tilt_hammer",
            () -> new io.github.soundgoodizerfan.feedback.machine.hammer.TiltHammerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    /**
     * The hammer's own model, minus the hammer -- continuous force from network RPM instead of
     * discrete blows. See {@code WireDrawerBlockEntity}, {@code RollingMillBlockEntity} and
     * {@code MechanicalPressBlockEntity}; all three sit directly on the network like a Gearbox.
     */
    public static final DeferredBlock<WireDrawerBlock> WIRE_DRAWER = BLOCKS.register("wire_drawer",
            () -> new WireDrawerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<RollingMillBlock> ROLLING_MILL = BLOCKS.register("rolling_mill",
            () -> new RollingMillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<MechanicalPressBlock> MECHANICAL_PRESS = BLOCKS.register("mechanical_press",
            () -> new MechanicalPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Material subtracted rather than moved -- the removal primitive's first machine. See
     * {@code DrillPressBlockEntity}. */
    public static final DeferredBlock<DrillPressBlock> DRILL_PRESS = BLOCKS.register("drill_press",
            () -> new DrillPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Cuts teeth into a plate: a cog of its metal and the chosen tooth count. See {@code GearCutterBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.gearcutter.GearCutterBlock> GEAR_CUTTER = BLOCKS.register("gear_cutter",
            () -> new io.github.soundgoodizerfan.feedback.machine.gearcutter.GearCutterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Same removal primitive as the Drill Press, adding the live-diameter sensor loop and a
     * seated, wearable lathe bit. See {@code LatheBlockEntity}. */
    public static final DeferredBlock<LatheBlock> LATHE = BLOCKS.register("lathe",
            () -> new LatheBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** A bench vice: a thread rod seated as its screw clamps a piece for hand work. See {@code ViceBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.vice.ViceBlock> VICE = BLOCKS.register("vice",
            () -> new io.github.soundgoodizerfan.feedback.machine.vice.ViceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The removal primitive's hardest-hitting machine -- the one route through hardened tool
     * steel, and consumed by correct use rather than only by misuse. See {@code
     * GrindingWheelBlockEntity}. */
    public static final DeferredBlock<GrindingWheelBlock> GRINDING_WHEEL = BLOCKS.register("grinding_wheel",
            () -> new GrindingWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /**
     * The one genuinely new engine piece in the machine shop -- a second transmission type with
     * its own failure character (slip, not stall). See {@code PulleyBlockEntity}. Two sizes, one
     * block class, the same split {@code CogBlock} already uses.
     */
    public static final DeferredBlock<PulleyBlock> SMALL_PULLEY = BLOCKS.register("small_pulley",
            () -> new PulleyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion(),
                    5, 3));

    public static final DeferredBlock<PulleyBlock> LARGE_PULLEY = BLOCKS.register("large_pulley",
            () -> new PulleyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion(),
                    8, 3));

    public static final DeferredBlock<ClutchBlock> CLUTCH = BLOCKS.register("clutch",
            () -> new ClutchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<OverspeedTripBlock> OVERSPEED_TRIP = BLOCKS.register("overspeed_trip",
            () -> new OverspeedTripBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<TimerBlock> TIMER = BLOCKS.register("timer",
            () -> new TimerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<ControllerBlock> CONTROLLER = BLOCKS.register("controller",
            () -> new ControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.control.controller.ElectricControllerBlock> ELECTRIC_CONTROLLER = BLOCKS.register("electric_controller",
            () -> new io.github.soundgoodizerfan.feedback.control.controller.ElectricControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<ProgrammerBlock> ELECTRIC_PROGRAMMER = BLOCKS.register("electric_programmer",
            () -> new ProgrammerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL), true));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.control.computer.ComputerBlock> COMPUTER = BLOCKS.register("computer",
            () -> new io.github.soundgoodizerfan.feedback.control.computer.ComputerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<ProgrammerBlock> PROGRAMMER = BLOCKS.register("programmer",
            () -> new ProgrammerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    // --- beat 2: heat -----------------------------------------------------------------------

    public static final DeferredBlock<FireboxBlock> FIREBOX = BLOCKS.register("firebox",
            () -> new FireboxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(FireboxBlock.LIT) ? 13 : 0)
                    .noOcclusion()));

    /** A brick pan on a fire that keeps the part bench beside it hot (spec 4.2). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.hearth.HearthBlock> HEARTH = BLOCKS.register("hearth",
            () -> new io.github.soundgoodizerfan.feedback.machine.hearth.HearthBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.5f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /** A chest kept cold by ice (food spec 8). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlock> ICE_BOX = BLOCKS.register("ice_box",
            () -> new io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)));

    /** A heat pump that holds an adjacent Ice Box cold (food spec 8). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.refrigeration.RefrigerationUnitBlock> REFRIGERATION_UNIT =
            BLOCKS.register("refrigeration_unit", () -> new io.github.soundgoodizerfan.feedback.machine.refrigeration.RefrigerationUnitBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.5f)
                            .sound(SoundType.METAL)));

    /** A cold head that chills the face it points at, far under ambient. See {@code CryocoolerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cryocooler.CryocoolerBlock> CRYOCOOLER = BLOCKS.register("cryocooler",
            () -> new io.github.soundgoodizerfan.feedback.machine.cryocooler.CryocoolerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    /** A rack that dries food (food spec 8). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.rack.DryingRackBlock> DRYING_RACK = BLOCKS.register("drying_rack",
            () -> new io.github.soundgoodizerfan.feedback.machine.rack.DryingRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    /** A churn: milk in, work the dasher, butter out (food spec 8). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.churn.ChurnBlock> CHURN = BLOCKS.register("churn",
            () -> new io.github.soundgoodizerfan.feedback.machine.churn.ChurnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    /** A pot on a fire that cooks a batch (food spec 5). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlock> STOCKPOT = BLOCKS.register("stockpot",
            () -> new io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Replaces vanilla's brewing stand (VanillaVesselSwap): a pot of water over a fire, brewed on a map. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.potion.BrewingStandBlock> BREWING_STAND = BLOCKS.register("brewing_stand",
            () -> new io.github.soundgoodizerfan.feedback.potion.BrewingStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The note block, built from a noisemaker part (vanilla's is swapped for it, VanillaVesselSwap). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.note.FeedbackNoteBlock> NOTE_BLOCK = BLOCKS.register("note_block",
            () -> new io.github.soundgoodizerfan.feedback.machine.note.FeedbackNoteBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.NOTE_BLOCK)));

    /** The dropper and dispenser, driven by a spring a signal releases (vanilla's are swapped for them, VanillaVesselSwap). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.dropper.SpringDropperBlock> DROPPER = BLOCKS.register("dropper",
            () -> new io.github.soundgoodizerfan.feedback.machine.dropper.SpringDropperBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DROPPER)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.dropper.SpringDispenserBlock> DISPENSER = BLOCKS.register("dispenser",
            () -> new io.github.soundgoodizerfan.feedback.machine.dropper.SpringDispenserBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DISPENSER)));

    /** The hopper with no inventory (vanilla's is swapped for it, VanillaVesselSwap): it carries one item from above to the block it faces and holds nothing. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.hopper.FeedbackHopperBlock> HOPPER = BLOCKS.register("hopper",
            () -> new io.github.soundgoodizerfan.feedback.machine.hopper.FeedbackHopperBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.HOPPER)));

    /** The campfire (vanilla's is swapped for it, VanillaVesselSwap): food on it warms through the thermal system. The vanilla campfire item (hidden from JEI) still places the vanilla block, which swaps. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlock> CAMPFIRE = BLOCKS.register("campfire",
            () -> new io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlock(false,
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CAMPFIRE)));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlock> SOUL_CAMPFIRE = BLOCKS.register("soul_campfire",
            () -> new io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlock(true,
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE)));

    /** A pan on a fire: right-click with food for the cooking minigame (food spec 6). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlock> SKILLET = BLOCKS.register("skillet",
            () -> new io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Thermal -> Steam. See {@link FTuning}'s {@code --- the boiler ---} section for why this
     * is a separate block from {@link #STEAM_ENGINE} rather than one fused machine. */
    public static final DeferredBlock<BoilerBlock> BOILER = BLOCKS.register("boiler",
            () -> new BoilerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Steam back to water, its heat into its own body. */
    public static final DeferredBlock<CondenserBlock> CONDENSER = BLOCKS.register("condenser",
            () -> new CondenserBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.COPPER)));

    /** Rotation moves fluid, back face to front. */
    public static final DeferredBlock<PumpBlock> PUMP = BLOCKS.register("pump",
            () -> new PumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Steam -> rotation. */
    public static final DeferredBlock<SteamEngineBlock> STEAM_ENGINE = BLOCKS.register("steam_engine",
            () -> new SteamEngineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Steam -> rotation at factory scale. */
    public static final DeferredBlock<SteamTurbineBlock> STEAM_TURBINE = BLOCKS.register("steam_turbine",
            () -> new SteamTurbineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /**
     * Two sizes, one block class, and the only difference between them is thermal mass.
     * <p>
     * Everything the slice claims about the pair -- that the small one is twitchy and the large
     * one stubborn, that only the large one can satisfy carburizing's heating-rate limit, that a
     * twenty-tick-old reading is actionable on one and useless on the other -- falls out of that
     * single number. See {@link io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning#CRUCIBLE_SMALL_MASS}.
     */
    public static final DeferredBlock<CrucibleBlock> CRUCIBLE = BLOCKS.register("crucible",
            () -> new CrucibleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW)), VesselTuning.CRUCIBLE_SMALL_MASS));

    /** The arc furnace's hearth: a crucible with four times the mass, six charge slots and a 36-ingot tank. The arc head set on it is the fire. */
    public static final DeferredBlock<CrucibleBlock> ARC_HEARTH = BLOCKS.register("arc_hearth",
            () -> new CrucibleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(4.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW)), MachineTuning.ARC_HEARTH_MASS, MachineTuning.ARC_CHARGE_SLOTS, VesselTuning.ARC_TANK_MB));

    /** Electrodes lowered into the vessel it faces; an EHV sink and a fire. See {@code ArcHeadBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.arc.ArcHeadBlock> ARC_HEAD = BLOCKS.register("arc_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.arc.ArcHeadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));

    /** A plutonium core in an explosive shell, set off by redstone; config-gated and off by default. See {@code FissionDeviceBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.FissionDeviceBlock> FISSION_DEVICE = BLOCKS.register("fission_device",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.FissionDeviceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(5.0f)
                    .sound(SoundType.METAL).noOcclusion()));

    /** A held plasma loop: hydrogen to helium and heat, held by an EHV field. See {@code FusionChamberBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.fusion.FusionChamberBlock> FUSION_CHAMBER = BLOCKS.register("fusion_chamber",
            () -> new io.github.soundgoodizerfan.feedback.machine.fusion.FusionChamberBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(6.0f)
                    .sound(SoundType.METAL).noOcclusion()));

    /** A seat for a Nether Star that heats the vessel it faces and cannot be turned off. See {@code StarBurnerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.starburner.StarBurnerBlock> STAR_BURNER = BLOCKS.register("star_burner",
            () -> new io.github.soundgoodizerfan.feedback.machine.starburner.StarBurnerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(5.0f)
                    .sound(SoundType.METAL).noOcclusion()));

    /** An EHV sink that cuts what is fed to it, with a swappable head and a recipe data stick. See {@code PowerCutterBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cutter.PowerCutterBlock> POWER_CUTTER = BLOCKS.register("power_cutter",
            () -> new io.github.soundgoodizerfan.feedback.machine.cutter.PowerCutterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));

    /** An EHV sink that plays back a recorded hand assembly with its own tools and fasteners. See {@code AutoEngineerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.engineer.AutoEngineerBlock> AUTO_ENGINEER = BLOCKS.register("auto_engineer",
            () -> new io.github.soundgoodizerfan.feedback.machine.engineer.AutoEngineerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));

    /** Eu to Thermal around a crucible: heats the metal in it. See {@code InductionCoilBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.induction.InductionCoilBlock> INDUCTION_COIL = BLOCKS.register("induction_coil",
            () -> new io.github.soundgoodizerfan.feedback.machine.induction.InductionCoilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(3.0f).sound(SoundType.METAL)));
    /** A hob that heats magnetic cookware. See {@code InductionStoveBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.induction.InductionStoveBlock> INDUCTION_STOVE = BLOCKS.register("induction_stove",
            () -> new io.github.soundgoodizerfan.feedback.machine.induction.InductionStoveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));
    /** A coil that brings a held metal piece to its forging window. See {@code PreheatCoilBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.induction.PreheatCoilBlock> PREHEAT_COIL = BLOCKS.register("preheat_coil",
            () -> new io.github.soundgoodizerfan.feedback.machine.induction.PreheatCoilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(3.0f).sound(SoundType.METAL)));

    /** No block entity and no behaviour. A vessel counts these; insulation itself does nothing. */
    public static final DeferredBlock<InsulationBlock> INSULATION = BLOCKS.register("insulation",
            () -> new InsulationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.5f)
                    .sound(SoundType.WOOL)));

    /**
     * Natural graphite, the first deposit (mechanics §9). Soft, so it digs faster than coal ore's
     * 3.0; drops come from its loot table, which names the graphite item.
     */
    public static final DeferredBlock<Block> GRAPHITE_ORE = BLOCKS.register("graphite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0f, 3.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> DEEPSLATE_GRAPHITE_ORE = BLOCKS.register("deepslate_graphite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(3.0f, 3.0f)
                    .sound(SoundType.DEEPSLATE)
                    .requiresCorrectToolForDrops()));

    /** Saltpetre (potassium nitrate), a pale cave-wall crust; drops come from its loot table. */
    public static final DeferredBlock<Block> SALTPETRE_ORE = BLOCKS.register("saltpetre_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0f, 3.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> DEEPSLATE_SALTPETRE_ORE = BLOCKS.register("deepslate_saltpetre_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(3.0f, 3.0f)
                    .sound(SoundType.DEEPSLATE)
                    .requiresCorrectToolForDrops()));

    /** Native sulfur, a Nether deposit in netherrack (no deepslate kind). */
    public static final DeferredBlock<Block> SULFUR_ORE = BLOCKS.register("sulfur_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NETHER)
                    .strength(2.0f, 3.0f)
                    .sound(SoundType.NETHER_ORE)
                    .requiresCorrectToolForDrops()));

    // Vanilla's four overworld metals' ores, replaced wholesale (mechanics §9.6). Strength and
    // sound are the vanilla block's own, so a pickaxe digs them as before; the loot tables
    // mirror vanilla's, and the tool tier is the needs_*_tool tag in FormData.BlockTagsGen.

    /** Coal also drops 0-2 experience, as vanilla's does. */
    public static final DeferredBlock<Block> COAL_ORE = ore("coal_ore", false, true);
    public static final DeferredBlock<Block> DEEPSLATE_COAL_ORE = ore("deepslate_coal_ore", true, true);
    public static final DeferredBlock<Block> IRON_ORE = ore("iron_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_IRON_ORE = ore("deepslate_iron_ore", true, false);
    public static final DeferredBlock<Block> COPPER_ORE = ore("copper_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_COPPER_ORE = ore("deepslate_copper_ore", true, false);
    public static final DeferredBlock<Block> GOLD_ORE = ore("gold_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_GOLD_ORE = ore("deepslate_gold_ore", true, false);

    // Batch 2 (mechanics §9.6): the rest of the overworld's ores and the Nether's two. Experience
    // ranges are vanilla's own.
    public static final DeferredBlock<Block> LAPIS_ORE = ore("lapis_ore", false, xp(2, 5));
    public static final DeferredBlock<Block> DEEPSLATE_LAPIS_ORE = ore("deepslate_lapis_ore", true, xp(2, 5));
    public static final DeferredBlock<Block> DIAMOND_ORE = ore("diamond_ore", false, xp(3, 7));
    public static final DeferredBlock<Block> DEEPSLATE_DIAMOND_ORE = ore("deepslate_diamond_ore", true, xp(3, 7));
    public static final DeferredBlock<Block> EMERALD_ORE = ore("emerald_ore", false, xp(3, 7));
    public static final DeferredBlock<Block> DEEPSLATE_EMERALD_ORE = ore("deepslate_emerald_ore", true, xp(3, 7));

    /**
     * Redstone ore is vanilla's own class (lit when touched or mined, glowing while lit, its
     * experience dropped by the class), so the behaviour is not restated.
     */
    public static final DeferredBlock<Block> REDSTONE_ORE = BLOCKS.register("redstone_ore",
            () -> redstoneOre(false));
    public static final DeferredBlock<Block> DEEPSLATE_REDSTONE_ORE = BLOCKS.register("deepslate_redstone_ore",
            () -> redstoneOre(true));

    /** Nether ores have no deepslate kind: netherrack is their one host. */
    public static final DeferredBlock<Block> NETHER_GOLD_ORE = BLOCKS.register("nether_gold_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(xp(0, 1),
                    BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).strength(3.0f, 3.0f)
                            .sound(SoundType.NETHER_GOLD_ORE).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> NETHER_QUARTZ_ORE = BLOCKS.register("nether_quartz_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(xp(2, 5),
                    BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).strength(3.0f, 3.0f)
                            .sound(SoundType.NETHER_ORE).requiresCorrectToolForDrops()));

    private static net.minecraft.util.valueproviders.UniformInt xp(int min, int max) {
        return net.minecraft.util.valueproviders.UniformInt.of(min, max);
    }

    private static Block redstoneOre(boolean deepslate) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .mapColor(deepslate ? MapColor.DEEPSLATE : MapColor.STONE)
                .strength(deepslate ? 4.5f : 3.0f, 3.0f)
                .requiresCorrectToolForDrops()
                .randomTicks()
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.RedStoneOreBlock.LIT) ? 9 : 0)
                .emissiveRendering((state, level, pos) -> state.getValue(net.minecraft.world.level.block.RedStoneOreBlock.LIT));
        if (deepslate)
            properties.sound(SoundType.DEEPSLATE);
        return new net.minecraft.world.level.block.RedStoneOreBlock(properties);
    }

    // Tin, zinc and lead: stone-tool ores, vanilla-copper strength, raw_<metal> drops.
    public static final DeferredBlock<Block> TIN_ORE = ore("tin_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_TIN_ORE = ore("deepslate_tin_ore", true, false);
    public static final DeferredBlock<Block> ZINC_ORE = ore("zinc_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_ZINC_ORE = ore("deepslate_zinc_ore", true, false);
    public static final DeferredBlock<Block> LEAD_ORE = ore("lead_ore", false, false);
    public static final DeferredBlock<Block> DEEPSLATE_LEAD_ORE = ore("deepslate_lead_ore", true, false);

    // Crystal and clay deposits: one block each, stone host only. Galena and pyrite
    // are the cat's whisker's crystals; kaolinite is the firebrick clay, soft enough to dig by hand.
    public static final DeferredBlock<Block> GALENA_ORE = ore("galena_ore", false, false);
    public static final DeferredBlock<Block> PYRITE_ORE = ore("pyrite_ore", false, false);
    public static final DeferredBlock<Block> KAOLINITE_DEPOSIT = BLOCKS.register("kaolinite_deposit",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0f)
                    .sound(SoundType.GRAVEL)));

    /** The planets' ground: the frozen moon's dust, the acid-cloud world's bleached and rust-stained rock and the crystal world's teal rock (their own noise settings put them on top). */
    public static final DeferredBlock<Block> REGOLITH = BLOCKS.register("regolith",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6f).sound(SoundType.GRAVEL)));
    public static final DeferredBlock<Block> BLEACHED_ROCK = BLOCKS.register("bleached_rock",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0f).sound(SoundType.CALCITE)));
    public static final DeferredBlock<Block> RUST_STAINED_ROCK = BLOCKS.register("rust_stained_rock",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.0f).sound(SoundType.CALCITE)));
    public static final DeferredBlock<Block> CRYSTAL_ROCK = BLOCKS.register("crystal_rock",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_STEM).strength(1.5f).sound(SoundType.AMETHYST)));

    /** The crystal world's spires and the clusters growing on them ({@code worldgen/SpireFeature}). */
    public static final DeferredBlock<Block> MINT_CRYSTAL = BLOCKS.register("mint_crystal",
            () -> new net.minecraft.world.level.block.AmethystBlock(crystal(MapColor.COLOR_LIGHT_GREEN, 3)));
    public static final DeferredBlock<Block> ROSE_CRYSTAL = BLOCKS.register("rose_crystal",
            () -> new net.minecraft.world.level.block.AmethystBlock(crystal(MapColor.COLOR_PINK, 3)));
    public static final DeferredBlock<Block> MINT_CRYSTAL_CLUSTER = BLOCKS.register("mint_crystal_cluster",
            () -> crystalCluster(MapColor.COLOR_LIGHT_GREEN));
    public static final DeferredBlock<Block> ROSE_CRYSTAL_CLUSTER = BLOCKS.register("rose_crystal_cluster",
            () -> crystalCluster(MapColor.COLOR_PINK));

    private static BlockBehaviour.Properties crystal(MapColor colour, int light) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(1.5f).sound(SoundType.AMETHYST).lightLevel(s -> light);
    }

    private static Block crystalCluster(MapColor colour) {
        return new net.minecraft.world.level.block.AmethystClusterBlock(7.0f, 3.0f, crystal(colour, 6).noOcclusion().forceSolidOn()
                .sound(SoundType.AMETHYST_CLUSTER).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }

    /** The frozen moon's surface: nitrogen ice (as on Triton and Pluto), mined whole and melted in a cold vessel into liquid nitrogen. */
    public static final DeferredBlock<Block> NITROGEN_ICE = BLOCKS.register("nitrogen_ice",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(1.5f)
                    .friction(0.98f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.GLASS)));

    // Salt crust left on shallow ocean floors where sea water evaporated over sand; disk feature, ocean biomes only.
    public static final DeferredBlock<Block> SALT_DEPOSIT = BLOCKS.register("salt_deposit",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(0.5f)
                    .sound(SoundType.SAND)));

    // Surface signs of a vein beneath: plants that tolerate the metal, and ground its salts stain.
    // Placed by OreVeinFeature; a flower is a small flower, a stain sits in the feedback:ore_stains tag.
    public static final DeferredBlock<Block> COPPER_FLOWER = indicatorFlower("copper_flower");
    public static final DeferredBlock<Block> ZINC_VIOLET = indicatorFlower("zinc_violet");
    public static final DeferredBlock<Block> RUSTY_SOIL = stain("rusty_soil", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<Block> BLEACHED_SOIL = stain("bleached_soil", MapColor.TERRACOTTA_WHITE);
    public static final DeferredBlock<Block> SOOTY_SOIL = stain("sooty_soil", MapColor.COLOR_BLACK);
    public static final DeferredBlock<Block> BLADDER_CAMPION = indicatorFlower("bladder_campion");

    public static final DeferredBlock<Block> BLACK_SAND = stain("black_sand", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> GOSSAN_RUBBLE = stain("gossan_rubble", MapColor.TERRACOTTA_YELLOW);
    public static final DeferredBlock<Block> TARNISHED_SOIL = stain("tarnished_soil", MapColor.COLOR_BROWN);

    private static DeferredBlock<Block> indicatorFlower(String name) {
        return BLOCKS.register(name, () -> new net.minecraft.world.level.block.FlowerBlock(
                net.minecraft.world.effect.MobEffects.POISON, 8f, BlockBehaviour.Properties.of()
                        .mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                        .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    }

    private static DeferredBlock<Block> stain(String name, MapColor colour) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .mapColor(colour).strength(0.5f).sound(SoundType.GRAVEL)));
    }

    /** A chest lined with lead: it holds radiation in. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.leadchest.LeadChestBlock> LEAD_CHEST =
            BLOCKS.register("lead_chest", () -> new io.github.soundgoodizerfan.feedback.machine.leadchest.LeadChestBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.METAL)));

    /** A box lined with bronze (it throws no spark) that holds loose rounds; village guards fetch rounds from it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.weapon.AmmoCrateBlock> AMMO_CRATE =
            BLOCKS.register("ammo_crate", () -> new io.github.soundgoodizerfan.feedback.weapon.AmmoCrateBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f, 6f).sound(SoundType.WOOD)));

    private static DeferredBlock<Block> ore(String name, boolean deepslate, boolean experience) {
        return ore(name, deepslate, experience ? xp(0, 2) : null);
    }

    /**
     * One vanilla-strength ore block: 3.0 / 3.0 in stone, 4.5 / 3.0 and deepslate's sound in
     * deepslate, tool required for drops. Experience (null for none) only where vanilla drops it.
     */
    private static DeferredBlock<Block> ore(String name, boolean deepslate,
                                            net.minecraft.util.valueproviders.UniformInt experience) {
        return BLOCKS.register(name, () -> {
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                    .mapColor(deepslate ? MapColor.DEEPSLATE : MapColor.STONE)
                    .strength(deepslate ? 4.5f : 3.0f, 3.0f)
                    .requiresCorrectToolForDrops();
            if (deepslate)
                properties.sound(SoundType.DEEPSLATE);
            return experience != null
                    ? new net.minecraft.world.level.block.DropExperienceBlock(experience, properties)
                    : new Block(properties);
        });
    }

    /**
     * The conductor, of any metal: one block, the material in its block
     * entity. Its figures come from that material's file.
     */
    public static final DeferredBlock<CableBlock> CABLE = BLOCKS.register("cable",
            () -> new CableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .noCollission()));

    /** A post of live wire you cannot walk through. Cable's block entity. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cable.FenceBlock> FENCE = BLOCKS.register("fence",
            () -> new io.github.soundgoodizerfan.feedback.machine.cable.FenceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    /** Zinc against copper: the first chemical-to-electrical boundary. Voltage is read from the electrodes' materials. */
    public static final DeferredBlock<GalvanicCellBlock> GALVANIC_CELL = BLOCKS.register("galvanic_cell",
            () -> new GalvanicCellBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion(), Feedback.id("zinc"), Feedback.id("copper")));

    /** Two legs of different metals between a hot side and a cold side: a trickle of LV from a temperature difference. See {@code ThermoelectricGeneratorBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermoelectricGeneratorBlock> THERMOELECTRIC_GENERATOR =
            BLOCKS.register("thermoelectric_generator",
                    () -> new io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermoelectricGeneratorBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(1.5f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** The first electrical consumer. See {@code ElectromagnetBlockEntity}. */
    public static final DeferredBlock<ElectromagnetBlock> ELECTROMAGNET = BLOCKS.register("electromagnet",
            () -> new ElectromagnetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The glowstone lamp (replaces the vanilla redstone lamp). See {@code LampBlockEntity}. */
    public static final DeferredBlock<LampBlock> LAMP = BLOCKS.register("lamp",
            () -> new LampBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.3f)
                    .sound(SoundType.GLASS)));

    /** Eu to chemistry: electrorefining. See {@code ElectrolyticCellBlockEntity}. */
    public static final DeferredBlock<ElectrolyticCellBlock> ELECTROLYTIC_CELL = BLOCKS.register("electrolytic_cell",
            () -> new ElectrolyticCellBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.STONE)));

    /** Water into hydrogen and oxygen; see {@code machine/electrolyser}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.electrolyser.ElectrolyserBlock> ELECTROLYSER = BLOCKS.register("electrolyser",
            () -> new io.github.soundgoodizerfan.feedback.machine.electrolyser.ElectrolyserBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.METAL)));

    /** Mechanical to Eu and back: a modular motor or dynamo on a shaft. See {@code DynamotorBlockEntity}. */
    public static final DeferredBlock<DynamotorBlock> DYNAMOTOR = BLOCKS.register("dynamotor",
            () -> new DynamotorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Eu to Thermal: a heating element built from a wire (a modular block). See {@code CoilBlockEntity}. */
    public static final DeferredBlock<CoilBlock> HEATING_COIL = BLOCKS.register("heating_coil",
            () -> new CoilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.METAL)));

    /** Electricity's stop: opens a line, arcs under load, trips. See {@code BreakerBlockEntity}. */
    public static final DeferredBlock<BreakerBlock> BREAKER = BLOCKS.register("breaker",
            () -> new BreakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Redstone coherer: a spark welds it into a wire, a tap frees it. See {@code CohererBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.detector.CohererBlock> COHERER = BLOCKS.register("coherer",
            () -> new io.github.soundgoodizerfan.feedback.machine.detector.CohererBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(1.0f)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));

    /** Cat's-whisker detector. See {@code WhiskerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.detector.WhiskerBlock> WHISKER = BLOCKS.register("whisker",
            () -> new io.github.soundgoodizerfan.feedback.machine.detector.WhiskerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.0f)
                    .sound(SoundType.METAL)));

    /** Boards reflowed in a batch on a fire. See {@code ReflowOvenBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.oven.ReflowOvenBlock> REFLOW_OVEN = BLOCKS.register("reflow_oven",
            () -> new io.github.soundgoodizerfan.feedback.machine.oven.ReflowOvenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.5f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /** A tile of a screen a Feedtape program writes text to. See {@code PhosphorDisplayBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlock> PHOSPHOR_DISPLAY = BLOCKS.register("phosphor_display",
            () -> new io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5f)
                    .sound(SoundType.GLASS)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 3)));

    /** Shows a cable's current on a phosphor screen. See {@code OscilloscopeBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlock> OSCILLOSCOPE = BLOCKS.register("oscilloscope",
            () -> new io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Contacts moved by an adjacent electromagnet. See {@code RelayBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.relay.RelayBlock> RELAY = BLOCKS.register("relay",
            () -> new io.github.soundgoodizerfan.feedback.machine.relay.RelayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** A holder for one sacrificial fine wire. See {@code FuseBlockEntity}. */
    public static final DeferredBlock<FuseBlock> FUSE = BLOCKS.register("fuse",
            () -> new FuseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    /** Holds charge and gives it back in a burst. See {@code LeydenJarBlockEntity}. */
    public static final DeferredBlock<LeydenJarBlock> LEYDEN_JAR = BLOCKS.register("leyden_jar",
            () -> new LeydenJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.5f)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));

    /** A lead-acid battery. See {@code BatteryBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlock> BATTERY = BLOCKS.register("battery",
            () -> new io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5f)
                    .sound(SoundType.METAL)));

    /** Charges the suit its wearer stands in. See {@code GantryBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.gantry.GantryBlock> CHARGING_GANTRY =
            BLOCKS.register("charging_gantry", () -> new io.github.soundgoodizerfan.feedback.machine.gantry.GantryBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    /** The base end of a robot radio link; see {@code robot/RobotMastBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotMastBlock> ROBOT_MAST =
            BLOCKS.register("robot_mast", () -> new io.github.soundgoodizerfan.feedback.robot.RobotMastBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0f).sound(SoundType.COPPER).noOcclusion()));

    /** The loudspeaker: plays a band's relayed sound aloud while powered; see {@code radio/LoudspeakerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.radio.LoudspeakerBlock> LOUDSPEAKER =
            BLOCKS.register("loudspeaker", () -> new io.github.soundgoodizerfan.feedback.radio.LoudspeakerBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    /** The job board a fleet shares over radio; see {@code robot/RobotBoardBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotBoardBlock> ROBOT_BOARD =
            BLOCKS.register("robot_board", () -> new io.github.soundgoodizerfan.feedback.robot.RobotBoardBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5f).sound(SoundType.COPPER).noOcclusion()));

    /** A robot arm on a mount, run off a line; see {@code robot/RobotArmBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotArmBlock> ROBOT_ARM =
            BLOCKS.register("robot_arm", () -> new io.github.soundgoodizerfan.feedback.robot.RobotArmBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5f).sound(SoundType.COPPER).noOcclusion()));

    /** A landmark that wipes a robot's dead-reckoning error; see {@code robot/RobotEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotBeaconBlock> ROBOT_BEACON =
            BLOCKS.register("robot_beacon", () -> new io.github.soundgoodizerfan.feedback.robot.RobotBeaconBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0f).sound(SoundType.COPPER).noOcclusion()));

    /** Charges the robot standing on it off a wire. See {@code robot/RobotDockBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotDockBlock> ROBOT_DOCK =
            BLOCKS.register("robot_dock", () -> new io.github.soundgoodizerfan.feedback.robot.RobotDockBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0f).sound(SoundType.COPPER), false));

    /** Feeds a tethered robot off a wire. See {@code robot/RobotDockBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.robot.RobotDockBlock> ROBOT_REEL =
            BLOCKS.register("robot_reel", () -> new io.github.soundgoodizerfan.feedback.robot.RobotDockBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0f).sound(SoundType.COPPER).noOcclusion(), true));

    /** From a Thaumaturge essentia store to a Feedback gas. See {@code EssentiaAdapterBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.essentiaadapter.EssentiaAdapterBlock> ESSENTIA_ADAPTER =
            BLOCKS.register("essentia_adapter", () -> new io.github.soundgoodizerfan.feedback.machine.essentiaadapter.EssentiaAdapterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(1.5f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** A tap on a Thaumaturge vis relay network that gives current. See {@code VisTapBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.vistap.VisTapBlock> VIS_TAP =
            BLOCKS.register("vis_tap", () -> new io.github.soundgoodizerfan.feedback.machine.vistap.VisTapBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(1.5f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** The one fitting from a line to another mod's Forge Energy. See {@code EnergyFittingBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.energyfitting.EnergyFittingBlock> ENERGY_FITTING =
            BLOCKS.register("energy_fitting", () -> new io.github.soundgoodizerfan.feedback.machine.energyfitting.EnergyFittingBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(1.5f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** Charges a battery off a wire. See {@code ChargerBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.charger.ChargerBlock> CHARGER =
            BLOCKS.register("charger", () -> new io.github.soundgoodizerfan.feedback.machine.charger.ChargerBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(1.0f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** Fast-charges the battery beside it. See {@code RectifierBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.rectifier.RectifierBlock> RECTIFIER =
            BLOCKS.register("rectifier", () -> new io.github.soundgoodizerfan.feedback.machine.rectifier.RectifierBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .strength(1.5f)
                            .sound(SoundType.METAL)));

    /** Input side of a solid-state converter: steps a line's voltage by a named ratio. See {@code ConverterBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.converter.ConverterBlock> CONVERTER =
            BLOCKS.register("converter", () -> new io.github.soundgoodizerfan.feedback.machine.converter.ConverterBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5f).sound(SoundType.METAL)));

    /** Output side of a solid-state converter, set against the converter block. See {@code ConverterTapBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.converter.ConverterTapBlock> CONVERTER_TAP =
            BLOCKS.register("converter_tap", () -> new io.github.soundgoodizerfan.feedback.machine.converter.ConverterTapBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5f).sound(SoundType.METAL)));

    /** Finned aluminium that sheds a converter's heat. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.converter.HeatsinkBlock> HEATSINK =
            BLOCKS.register("heatsink", () -> new io.github.soundgoodizerfan.feedback.machine.converter.HeatsinkBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.METAL)));

    /** A brick tank of molten salt that stores heat for a boiler (grid spec 2.3). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.thermalstore.ThermalStoreBlock> THERMAL_STORE =
            BLOCKS.register("thermal_store", () -> new io.github.soundgoodizerfan.feedback.machine.thermalstore.ThermalStoreBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE)));

    /** A hand-turned pulse source. Holds no charge. */
    public static final DeferredBlock<ElectrostaticGeneratorBlock> ELECTROSTATIC_GENERATOR =
            BLOCKS.register("electrostatic_generator",
                    () -> new ElectrostaticGeneratorBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(1.5f)
                            .sound(SoundType.COPPER)
                            .noOcclusion()));

    /** A swivel mount whose plate throws the sun at a block. See {@code SolarMirrorBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.solar.SolarMirrorBlock> SOLAR_MIRROR = BLOCKS.register("solar_mirror",
            () -> new io.github.soundgoodizerfan.feedback.machine.solar.SolarMirrorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The Bellows' opposite -- a vent, stacked against a crucible the same way insulation is. */
    public static final DeferredBlock<DamperBlock> DAMPER = BLOCKS.register("damper",
            () -> new DamperBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** A manual or controller-driven cutoff on an air line -- {@code Switchable}/{@code Blown},
     * nothing new. See {@code ValveBlockEntity}. */
    public static final DeferredBlock<ValveBlock> VALVE = BLOCKS.register("valve",
            () -> new ValveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** A valve a spring opens at the spring material's transition temperature. See {@code ThermalValveBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.valve.ThermalValveBlock> THERMAL_VALVE = BLOCKS.register("thermal_valve",
            () -> new io.github.soundgoodizerfan.feedback.machine.valve.ThermalValveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The data-to-redstone converter: a controller switches it, it powers vanilla redstone. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneEmitterBlock> REDSTONE_EMITTER = BLOCKS.register("redstone_emitter",
            () -> new io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneEmitterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    /** The redstone-to-data converter: a program reads the redstone strength reaching it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneReceiverBlock> REDSTONE_RECEIVER = BLOCKS.register("redstone_receiver",
            () -> new io.github.soundgoodizerfan.feedback.machine.redstone.RedstoneReceiverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    public static final DeferredBlock<BellowsBlock> BELLOWS = BLOCKS.register("bellows",
            () -> new BellowsBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    /** The Bellows worked by hand: no shaft, one squeeze a right-click. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlock> HAND_BELLOWS = BLOCKS.register("hand_bellows",
            () -> new io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<BimetallicStripBlock> BIMETALLIC_STRIP = BLOCKS.register("bimetallic_strip",
            () -> new BimetallicStripBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    /**
     * An independent block, not a reworked vanilla one -- see {@code ThermalVesselBlockEntity}'s
     * class doc for why. Same strength/sound as vanilla's own furnace family; the texture is
     * vanilla's too (all art is placeholder), only the block and everything behind it are ours.
     */
    public static final DeferredBlock<ThermalVesselBlock> FURNACE = BLOCKS.register("furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.FURNACE));

    public static final DeferredBlock<ThermalVesselBlock> SMOKER = BLOCKS.register("smoker",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.SMOKER));

    public static final DeferredBlock<ThermalVesselBlock> BLAST_FURNACE = BLOCKS.register("blast_furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.BLAST_FURNACE));

    /** The steel Blast Furnace: {@code VesselKind.IMPROVED_BLAST_FURNACE}. */
    public static final DeferredBlock<ThermalVesselBlock> IMPROVED_BLAST_FURNACE = BLOCKS.register("improved_blast_furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.IMPROVED_BLAST_FURNACE));

    /** The steel-tier upgrade to the plain Furnace's mediocrity -- steadier, lower-loss, and the
     * one appliance-family vessel that actually carries a thermowell. See {@code
     * VesselTuning#IMPROVED_FURNACE_MASS}. */
    public static final DeferredBlock<ThermalVesselBlock> IMPROVED_FURNACE = BLOCKS.register("improved_furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.IMPROVED_FURNACE));

    /** Cheap, brick-built, and hard-gated well under steel's floor -- see {@code
     * VesselTuning#KILN_CEILING_TU}. */
    public static final DeferredBlock<ThermalVesselBlock> KILN = BLOCKS.register("kiln",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(3.5f)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.KILN));

    /** A high-mass appliance route to a controlled slow cool -- see {@code
     * VesselTuning#ANNEALING_FURNACE_CEILING_TU} for why it cannot instead ruin the batch. */
    public static final DeferredBlock<ThermalVesselBlock> ANNEALING_FURNACE = BLOCKS.register("annealing_furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.ANNEALING_FURNACE));

    /** Cast iron and an oxidiser, stirred by a shaft in a reverberatory hearth: the mid-game road to wrought iron (docs/dev/machine.md). */
    public static final DeferredBlock<ThermalVesselBlock> PUDDLING_FURNACE = BLOCKS.register("puddling_furnace",
            () -> new ThermalVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> Math.max(state.getValue(ThermalVesselBlock.LIT) ? 13 : 0, state.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))),
                    VesselKind.PUDDLING_FURNACE));

    public static final DeferredBlock<HeatExchangerBlock> HEAT_EXCHANGER = BLOCKS.register("heat_exchanger",
            () -> new HeatExchangerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0f)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<PressureVesselBlock> PRESSURE_VESSEL = BLOCKS.register("pressure_vessel",
            () -> new PressureVesselBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));

    /**
     * A controller that needs no power -- a development cheat like {@code DebugHelmetItem}, not
     * real content. See {@code FItems.CREATIVE_CONTROLLER} for why it stays out of the mod's tab.
     */
    public static final DeferredBlock<CreativeControllerBlock> CREATIVE_CONTROLLER = BLOCKS.register("creative_controller", // machine-ok: creative-only, no recipe; its page is the Creative tab
            () -> new CreativeControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(1.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** A development cheat: a shelf that stands in for a perfect library round an Enchanting Table (see {@code Rites.scan}). */
    public static final DeferredBlock<Block> DEBUG_SHELF = BLOCKS.register("debug_shelf",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0f)
                    .sound(SoundType.CHISELED_BOOKSHELF)));

    /** Creative sources, one per energy type -- operator tab only. See {@code CreativeSource}. */
    public static final DeferredBlock<CreativeSourceBlock> CREATIVE_HEAT = BLOCKS.register("creative_heat", // machine-ok: creative-only, no recipe to explain
            () -> new io.github.soundgoodizerfan.feedback.machine.creative.CreativeHeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.FIRE)
                    .strength(-1f, 3600000f)
                    .sound(SoundType.METAL)));
    /** Prints the heat reaching it and from where. See {@code HeatProbeBlock}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.creative.HeatProbeBlock> HEAT_PROBE = BLOCKS.register("heat_probe",
            () -> new io.github.soundgoodizerfan.feedback.machine.creative.HeatProbeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(-1f, 3600000f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<CreativeSourceBlock> CREATIVE_ROTATION = BLOCKS.register("creative_rotation", // machine-ok: creative-only, no recipe to explain
            () -> new io.github.soundgoodizerfan.feedback.machine.creative.CreativeRotationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()   // its model is a cabinet with shaft ends, open underneath: without this the world below it culls and shows the void
                    .strength(-1f, 3600000f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<CreativeSourceBlock> CREATIVE_XP = creativeSource("creative_xp",
            io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity::new, MapColor.EMERALD);
    /** One slot for an XP container, on the XP network; see {@code core/xp}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.CrystalHolderBlock> CRYSTAL_HOLDER = BLOCKS.register("crystal_holder",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.CrystalHolderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.0f)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()));
    /** Four XP containers wired as one node (roadmap X7). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.CrystalBankBlock> CRYSTAL_BANK = BLOCKS.register("crystal_bank",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.CrystalBankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.5f)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()));
    /** The sculk culture (roadmap 6.8): a living dish on the XP wire, the death-eating tap, the relay and the vibration sensor. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.sculk.CultureDishBlock> CULTURE_DISH = BLOCKS.register("culture_dish",
            () -> new io.github.soundgoodizerfan.feedback.machine.sculk.CultureDishBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(1.0f)
                    .sound(SoundType.SCULK)
                    .noOcclusion()));
    /** A node that harvests a ripe Culture Dish beside it for experience from the run (roadmap X7). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.sculk.SculkGrowerBlock> SCULK_GROWER = BLOCKS.register("sculk_grower",
            () -> new io.github.soundgoodizerfan.feedback.machine.sculk.SculkGrowerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(1.5f)
                    .sound(SoundType.SCULK)
                    .noOcclusion()));
    /** The creeper pen (roadmap 6.6): a cage a leashed creeper is put into. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.creeper.CreeperPenBlock> CREEPER_PEN = BLOCKS.register("creeper_pen",
            () -> new io.github.soundgoodizerfan.feedback.machine.creeper.CreeperPenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.sculk.CatalystTapBlock> CATALYST_TAP = BLOCKS.register("catalyst_tap",
            () -> new io.github.soundgoodizerfan.feedback.machine.sculk.CatalystTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(2.0f)
                    .sound(SoundType.SCULK_CATALYST)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock> ORB_ABSORBER = BLOCKS.register("orb_absorber",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion(),
                    io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock.Kind.ORB));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock> ORE_TAP = BLOCKS.register("ore_tap",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.LAPIS)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion(),
                    io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock.Kind.ORE));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock> TRADE_TAP = BLOCKS.register("trade_tap",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.EMERALD)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion(),
                    io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock.Kind.TRADE));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock> SMELTER_TAP = BLOCKS.register("smelter_tap",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion(),
                    io.github.soundgoodizerfan.feedback.machine.xp.XpTapBlock.Kind.SMELTER));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.DisenchantStoneBlock> DISENCHANT_STONE = BLOCKS.register("disenchant_stone",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.DisenchantStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.5f)
                    .sound(SoundType.STONE)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.sculk.SculkRelayBlock> SCULK_RELAY = BLOCKS.register("sculk_relay",
            () -> new io.github.soundgoodizerfan.feedback.machine.sculk.SculkRelayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(2.0f)
                    .sound(SoundType.SCULK)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlock> SPELL_RECEIVER = BLOCKS.register("spell_receiver",
            () -> new io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlock> ORDER_READER = BLOCKS.register("order_reader",
            () -> new io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(1.5f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.source.SourceHearthBlock> SOURCE_HEARTH = BLOCKS.register("source_hearth",
            () -> new io.github.soundgoodizerfan.feedback.machine.source.SourceHearthBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 10 : 0)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.brazier.BindingBrazierBlock> BINDING_BRAZIER = BLOCKS.register("binding_brazier",
            () -> new io.github.soundgoodizerfan.feedback.machine.brazier.BindingBrazierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 14 : 0)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaCollectorBlock> AMPERELLIA_COLLECTOR = BLOCKS.register("amperellia_collector",
            () -> new io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaCollectorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(1.5f)
                    .sound(SoundType.COPPER)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaBlock> AMPERELLIA = BLOCKS.register("amperellia",
            () -> new io.github.soundgoodizerfan.feedback.machine.mana.AmperelliaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .offsetType(net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.XZ)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    /** Carries XP between holders; the material rides on the item. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.xp.XpWireBlock> XP_WIRE = BLOCKS.register("xp_wire",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpWireBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.5f)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()));
    /** A slab of a diamagnetic material that a powered electromagnet below makes slick and, in a vehicle body, lifts; the material rides on the item. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateBlock> LEVITATION_PLATE = BLOCKS.register("levitation_plate",
            () -> new io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** A box of hydrogen-absorbing metal that soaks gas from a pipe and gives it back when heated. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.hydride.HydrideBedBlock> HYDRIDE_BED = BLOCKS.register("hydride_bed",
            () -> new io.github.soundgoodizerfan.feedback.machine.hydride.HydrideBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<CreativeSourceBlock> CREATIVE_ELECTRIC = creativeSource("creative_electric",
            CreativeElectricBlockEntity::new, MapColor.GOLD);

    // --- petrochemistry, phase 1 ---------------------------------------------------------------

    public static final DeferredBlock<CreativeSourceBlock> CREATIVE_FLUID = BLOCKS.register("creative_fluid", // machine-ok: creative-only, no recipe to explain
            () -> new io.github.soundgoodizerfan.feedback.machine.creative.CreativeFluidBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER)
                    .strength(-1f, 3600000f)
                    .sound(SoundType.METAL), io.github.soundgoodizerfan.feedback.machine.creative.CreativeFluidBlockEntity::new));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBaseBlock> DERRICK_BASE = BLOCKS.register("derrick_base",
            () -> new io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBaseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.derrick.DerrickCasingBlock> DERRICK_CASING = BLOCKS.register("derrick_casing",
            () -> new io.github.soundgoodizerfan.feedback.machine.derrick.DerrickCasingBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** The runner at the bottom of a dam stack: a rotation source whose power is the head above it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.dam.TurbineHouseBlock> TURBINE_HOUSE = BLOCKS.register("turbine_house",
            () -> new io.github.soundgoodizerfan.feedback.machine.dam.TurbineHouseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).noOcclusion()));
    /** One length of penstock: every block of it is a block of head. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock> PENSTOCK = BLOCKS.register("penstock",
            () -> new io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion(), io.github.soundgoodizerfan.feedback.machine.dam.DamStructure.PENSTOCK, () -> io.github.soundgoodizerfan.feedback.machine.dam.DamStructure.RULE, false));
    /** A magnet coil of the fusion ring: coils joined round a chamber set its field. */
    public static final DeferredBlock<Block> FIELD_COIL = BLOCKS.register("field_coil",
            () -> new io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeLook.Plain(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));
    /** The intake at the top of a penstock: it needs water against it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock> DAM_INTAKE = BLOCKS.register("dam_intake",
            () -> new io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion(), io.github.soundgoodizerfan.feedback.machine.dam.DamStructure.INTAKE, () -> io.github.soundgoodizerfan.feedback.machine.dam.DamStructure.RULE, false));
    /** The basin of a cooling tower: set in any wall, the open-topped room behind it is the tower. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.coolingtower.CoolingTowerBlock> COOLING_TOWER = BLOCKS.register("cooling_tower",
            () -> new io.github.soundgoodizerfan.feedback.machine.coolingtower.CoolingTowerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL)));
    /** The hearth of a shaft furnace: ore, fuel and lining in, the metal out. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.shaftfurnace.HearthBlock> FURNACE_HEARTH = BLOCKS.register("furnace_hearth",
            () -> new io.github.soundgoodizerfan.feedback.machine.shaftfurnace.HearthBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5f).sound(SoundType.STONE)));
    /** The bosh of a shaft furnace, over the hearth: where the tuyeres blow. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock> FURNACE_BOSH = BLOCKS.register("furnace_bosh",
            () -> new io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE), io.github.soundgoodizerfan.feedback.machine.shaftfurnace.ShaftFurnaceStructure.BOSH, () -> io.github.soundgoodizerfan.feedback.machine.shaftfurnace.ShaftFurnaceStructure.RULE, false));
    /** One course of a shaft furnace's shaft: more courses, more time for the burden in the rising gas. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock> FURNACE_SHAFT = BLOCKS.register("furnace_shaft",
            () -> new io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE), io.github.soundgoodizerfan.feedback.machine.shaftfurnace.ShaftFurnaceStructure.SHAFT, () -> io.github.soundgoodizerfan.feedback.machine.shaftfurnace.ShaftFurnaceStructure.RULE, false));
    /** A furnace tuyere: set in the side of any course, blown by a bellows against it or by hydrogen from a pipe. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.shaftfurnace.TuyereBlock> TUYERE = BLOCKS.register("tuyere",
            () -> new io.github.soundgoodizerfan.feedback.machine.shaftfurnace.TuyereBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0f).sound(SoundType.METAL)));
    /** One rotor stage of a multistage turbine: a steam engine on a shaft that works on cooler steam and takes the previous stage's exhaust. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.turbinestage.TurbineStageBlock> TURBINE_STAGE = BLOCKS.register("turbine_stage",
            () -> new io.github.soundgoodizerfan.feedback.machine.turbinestage.TurbineStageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).noOcclusion()));
    /** The bottom of a solvent-extraction column: spent rods and acid in, plutonium out. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionFeedBlock> EXTRACTION_FEED = BLOCKS.register("extraction_feed",
            () -> new io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionFeedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0f).sound(SoundType.METAL)));
    /** One stage of an extraction column, stacked on the feed: each recovers half of what the one below left. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock> EXTRACTION_STAGE = BLOCKS.register("extraction_stage",
            () -> new io.github.soundgoodizerfan.feedback.machine.stackpart.StackPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL), io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionStructure.STAGE, () -> io.github.soundgoodizerfan.feedback.machine.extraction.ExtractionStructure.RULE, false));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.derrick.WellheadBlock> WELLHEAD = BLOCKS.register("wellhead",
            () -> new io.github.soundgoodizerfan.feedback.machine.derrick.WellheadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.ReactorCoreBlock> REACTOR_CORE = BLOCKS.register("reactor_core",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.ReactorCoreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(5.0f, 8.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.FuelChannelBlock> FUEL_CHANNEL = BLOCKS.register("fuel_channel",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.FuelChannelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.ControlAssemblyBlock> CONTROL_ASSEMBLY = BLOCKS.register("control_assembly",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.ControlAssemblyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.CoolantPortBlock> COOLANT_PORT = BLOCKS.register("coolant_port",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.CoolantPortBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(5.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<Block> COOLANT_CHANNEL = BLOCKS.register("coolant_channel",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<Block> NEUTRON_REFLECTOR = BLOCKS.register("neutron_reflector",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.StarSeatBlock> STAR_SEAT = BLOCKS.register("star_seat",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.StarSeatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(5.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.SpentFuelPoolBlock> SPENT_FUEL_POOL = BLOCKS.register("spent_fuel_pool",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.SpentFuelPoolBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE).strength(5.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<Block> SCRAM_TRIP = BLOCKS.register("scram_trip",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> GRAPHITE_MODERATOR = BLOCKS.register("graphite_moderator",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock> IMPACT_PENDULUM = BLOCKS.register("impact_pendulum",
            () -> new io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 6.0f).sound(SoundType.METAL).noOcclusion(),
                    io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock.Kind.PENDULUM));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock> STRIKE_POST = BLOCKS.register("strike_post",
            () -> new io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0f, 6.0f).sound(SoundType.WOOD).noOcclusion(),
                    io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock.Kind.POST));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.combat.tether.SheaveBlock> SHEAVE = BLOCKS.register("sheave",
            () -> new io.github.soundgoodizerfan.feedback.combat.tether.SheaveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 4.0f).sound(SoundType.METAL).noOcclusion().noCollission()));
    /** A dish set down, to be plated by hand and eaten a helping at a time ({@code machine/feast}); no item, any dish container places it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.feast.FeastBlock> FEAST = BLOCKS.register("feast", // machine-ok: placed by setting a dish down, never held as an item
            () -> new io.github.soundgoodizerfan.feedback.machine.feast.FeastBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3f).sound(SoundType.STONE).noOcclusion().dynamicShape().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    /** A spike driven into a block face; a grapple ties a fixed line between two ({@code combat/tether/FixedLines}). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.combat.tether.PitonBlock> PITON = BLOCKS.register("piton",
            () -> new io.github.soundgoodizerfan.feedback.combat.tether.PitonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 4.0f).sound(SoundType.METAL).noOcclusion().noCollission()));
    /** A war pick driven into a wall; see {@code combat/tether/PlantedPickBlock}. No item: it is the tool, planted. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlock> PLANTED_PICK = BLOCKS.register("planted_pick", // machine-ok: placed by driving a thrown pick into a block, never held as an item
            () -> new io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 4.0f).sound(SoundType.METAL).noOcclusion().noLootTable()));
    /** A drum on a shaft that draws in a fixed line tied to it; see {@code machine/winch/WinchBlockEntity}. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.winch.WinchBlock> WINCH = BLOCKS.register("winch",
            () -> new io.github.soundgoodizerfan.feedback.machine.winch.WinchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 6.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.weapon.ShockCapsuleBlock> SHOCK_CAPSULE =BLOCKS.register("shock_capsule",
            () -> new io.github.soundgoodizerfan.feedback.weapon.ShockCapsuleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f, 1.0f).sound(SoundType.METAL)));
    /** A plate that sheds a touching vessel's heat whatever the air: the way out in a vacuum ({@code core/thermal/AirCoupling}). */
    /** A wall valve that lets air from a pipe into the cabin it opens on ({@code space/Cabin}). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.space.AirValveBlock> AIR_VALVE = BLOCKS.register("air_valve",
            () -> new io.github.soundgoodizerfan.feedback.space.AirValveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 5.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> RADIATOR_PANEL = BLOCKS.register("radiator_panel",
            () -> new net.minecraft.world.level.block.Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 4.0f).sound(SoundType.METAL)));
    /** A plutonium sphere in a bound demon's shell: critical beside living bodies and reflectors (Occultism interop). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.compat.occultism.DemonCoreBlock> DEMON_CORE = BLOCKS.register("demon_core",
            () -> new io.github.soundgoodizerfan.feedback.compat.occultism.DemonCoreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.CoreSlagBlock> CORE_SLAG = BLOCKS.register("core_slag",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.CoreSlagBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(2.0f, 3.0f).sound(SoundType.NETHER_BRICKS).requiresCorrectToolForDrops()));
    /** Bricks made for smelteries: a wall block of the {@code smeltery_brick} material, a poor conductor, so a wall of them keeps its heat. */
    public static final DeferredBlock<Block> SMELTERY_BRICKS = BLOCKS.registerSimpleBlock("smeltery_bricks",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops());

    /** The block set into a smeltery's wall: it finds the cavity behind it and is the vessel (see {@code machine/smeltery}). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlock> SMELTERY_CONTROLLER = BLOCKS.register("smeltery_controller",
            () -> new io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(3.5f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))));

    /** A spout set into a smeltery's wall: open, it pours the melt into the basin or handler below its face. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlock> SMELTERY_FAUCET = BLOCKS.register("smeltery_faucet",
            () -> new io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryFaucetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(3.5f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));

    /** A wall block that gives the smeltery's melt to the faucet set against its outer face (see {@code machine/smeltery}). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryDrainBlock> SMELTERY_DRAIN = BLOCKS.register("smeltery_drain",
            () -> new io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryDrainBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(3.5f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));

    /** The block set into a coke oven's wall: it finds the closed box behind its face and is the vessel (see {@code machine/cokeoven}). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenControllerBlock> COKE_OVEN_CONTROLLER = BLOCKS.register("coke_oven_controller",
            () -> new io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(3.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))));

    /** A wall block that hands a coke oven's charge to a hopper or belt. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlock> COKE_OVEN_HATCH = BLOCKS.register("coke_oven_hatch",
            () -> new io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(3.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops(), false));

    /** A wall block that hands what a coke oven's charge gave off (tar) to a pipe. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlock> COKE_OVEN_TAP = BLOCKS.register("coke_oven_tap",
            () -> new io.github.soundgoodizerfan.feedback.machine.cokeoven.CokeOvenPortBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(3.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops(), true));

    /** What a spilled melt sets into ({@code process/MoltenBlock}): inert, no value. */
    public static final DeferredBlock<Block> SLAG = BLOCKS.registerSimpleBlock("slag_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5f, 3.0f).sound(SoundType.NETHER_BRICKS).requiresCorrectToolForDrops());
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.derrick.MagmaHeadBlock> MAGMA_HEAD = BLOCKS.register("magma_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.derrick.MagmaHeadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.geology.SeepBlock> SEEP = BLOCKS.register("seep",
            () -> new io.github.soundgoodizerfan.feedback.geology.SeepBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(0.2f)
                    .sound(SoundType.MUD)
                    .noCollission()
                    .noOcclusion()
                    .randomTicks()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.geology.EchoSeepBlock> ECHO_SEEP = BLOCKS.register("echo_seep",
            () -> new io.github.soundgoodizerfan.feedback.geology.EchoSeepBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(0.2f)
                    .sound(SoundType.SCULK)
                    .noCollission()
                    .noOcclusion()
                    .randomTicks()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.geology.SoulSeepBlock> SOUL_SEEP = BLOCKS.register("soul_seep",
            () -> new io.github.soundgoodizerfan.feedback.geology.SoulSeepBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.2f)
                    .sound(SoundType.MUD)
                    .noCollission()
                    .noOcclusion()
                    .randomTicks()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.geology.NitrogenSeepBlock> NITROGEN_SEEP = BLOCKS.register("nitrogen_seep",
            () -> new io.github.soundgoodizerfan.feedback.geology.NitrogenSeepBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.2f)
                    .sound(SoundType.GLASS)
                    .noCollission()
                    .noOcclusion()
                    .randomTicks()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.geology.CrudePoolBlock> CRUDE_POOL = BLOCKS.register("crude_pool",
            () -> new io.github.soundgoodizerfan.feedback.geology.CrudePoolBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(0.1f)
                    .sound(SoundType.MUD)
                    .noCollission()
                    .noOcclusion()
                    .replaceable()
                    .randomTicks()));
    /** One mold on a table: pressed from a pattern into a clay blank, or set round it in metal; takes a pour like the basin. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlock> CASTING_TABLE = BLOCKS.register("casting_table",
            () -> new io.github.soundgoodizerfan.feedback.machine.casttable.CastingTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlock> CASTING_BASIN = BLOCKS.register("casting_basin",
            () -> new io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW))));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.column.ReboilerBlock> REBOILER = BLOCKS.register("reboiler",
            () -> new io.github.soundgoodizerfan.feedback.machine.column.ReboilerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.column.TrayBlock> TRAY = BLOCKS.register("tray",
            () -> new io.github.soundgoodizerfan.feedback.machine.column.TrayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.reactor.ReactorBlock> REACTOR = BLOCKS.register("reactor",
            () -> new io.github.soundgoodizerfan.feedback.machine.reactor.ReactorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.turbine.GasTurbineBlock> GAS_TURBINE = BLOCKS.register("gas_turbine",
            () -> new io.github.soundgoodizerfan.feedback.machine.turbine.GasTurbineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.flare.FlareBlock> FLARE = BLOCKS.register("flare",
            () -> new io.github.soundgoodizerfan.feedback.machine.flare.FlareBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 12 : 0)));

    /** A traffic camera on a steel pole, found in the world (worldgen/BlockCameraFeature), never crafted. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraBlock> BLOCK_CAMERA = BLOCKS.register("block_camera",
            () -> new io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** One length of the pole under a Block Camera. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraPoleBlock> CAMERA_POLE = BLOCKS.register("camera_pole",
            () -> new io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraPoleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** The piston: a cylinder built from parts. Vanilla's pistons are swapped for it. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonBlock> MODULAR_PISTON = BLOCKS.register("piston",
            () -> new io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    /** A piston's head or a length of its rod; only ever placed by the piston. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonHeadBlock> MODULAR_PISTON_HEAD = BLOCKS.register("piston_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonHeadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1f, 3600000f)
                    .sound(SoundType.METAL)
                    .noLootTable()
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.compressor.CompressorBlock> COMPRESSOR = BLOCKS.register("compressor",
            () -> new io.github.soundgoodizerfan.feedback.machine.compressor.CompressorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** Shaft-driven vacuum pump on a heated chamber; dries potion bottles to salts. */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.dryer.DryerBlock> VACUUM_DRYER = BLOCKS.register("vacuum_dryer",
            () -> new io.github.soundgoodizerfan.feedback.machine.dryer.DryerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.thresher.ThresherBlock> THRESHER = BLOCKS.register("thresher",
            () -> new io.github.soundgoodizerfan.feedback.machine.thresher.ThresherBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.gastank.GasTankBlock> GAS_TANK = BLOCKS.register("gas_tank",
            () -> new io.github.soundgoodizerfan.feedback.machine.gastank.GasTankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.burner.BurnerBlock> BURNER = BLOCKS.register("burner",
            () -> new io.github.soundgoodizerfan.feedback.machine.burner.BurnerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 13 : 0)));

    private static DeferredBlock<CreativeSourceBlock> creativeSource(String name,
            java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.entity.BlockEntity> entity, MapColor color) {
        return BLOCKS.register(name, () -> new CreativeSourceBlock(BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(-1f, 3600000f)
                .sound(SoundType.METAL), entity));
    }

    // --- pneumatic tubes, pods, ender ports (item logistics spec 4, 6) -------------------------------

    private static BlockBehaviour.Properties tubeProps() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f).sound(SoundType.METAL).noOcclusion();
    }

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock> TUBE = BLOCKS.register("tube",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock(tubeProps(), io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock.Kind.STANDARD));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock> LINED_TUBE = BLOCKS.register("lined_tube",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock(tubeProps(), io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock.Kind.LINED));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock> WIDE_TUBE = BLOCKS.register("wide_tube",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock(tubeProps(), io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock.Kind.WIDE));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock> EVACUATED_TUBE = BLOCKS.register("evacuated_tube",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock(tubeProps(), io.github.soundgoodizerfan.feedback.machine.tube.TubeBlock.Kind.EVACUATED));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlock> TUBE_JUNCTION = BLOCKS.register("tube_junction",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlock(tubeProps(), false));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlock> PROGRAMMED_JUNCTION = BLOCKS.register("programmed_junction",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.JunctionBlock(tubeProps(), true));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlock> TUBE_STATION = BLOCKS.register("tube_station",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion(), false));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlock> SORTING_STATION = BLOCKS.register("sorting_station",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL), true));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.VacuumPumpBlock> VACUUM_PUMP = BLOCKS.register("vacuum_pump",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.VacuumPumpBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.centrifuge.GasCentrifugeBlock> GAS_CENTRIFUGE = BLOCKS.register("gas_centrifuge",
            () -> new io.github.soundgoodizerfan.feedback.machine.centrifuge.GasCentrifugeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.LinearMotorBlock> LINEAR_MOTOR = BLOCKS.register("linear_motor",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.LinearMotorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.tube.AirSourceBlock> CREATIVE_AIR = BLOCKS.register("creative_air",
            () -> new io.github.soundgoodizerfan.feedback.machine.tube.AirSourceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER).strength(-1f, 3600000f).sound(SoundType.METAL),
                    io.github.soundgoodizerfan.feedback.machine.tube.AirSourceBlockEntity::new));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.ender.EnderPortBlock> ENDER_PORT = BLOCKS.register("ender_port",
            () -> new io.github.soundgoodizerfan.feedback.machine.ender.EnderPortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(4.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlock> DATA_PORT = BLOCKS.register("data_port",
            () -> new io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(4.0f).sound(SoundType.METAL)));

    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.optical.OpticalTerminalBlock> OPTICAL_TERMINAL = BLOCKS.register("optical_terminal",
            () -> new io.github.soundgoodizerfan.feedback.machine.optical.OpticalTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.laser.LaserBlock> LASER = BLOCKS.register("laser",
            () -> new io.github.soundgoodizerfan.feedback.machine.laser.LaserBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.rub.RubGeneratorBlock> RUB_GENERATOR = BLOCKS.register("rub_generator",
            () -> new io.github.soundgoodizerfan.feedback.machine.rub.RubGeneratorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.scrubber.EssentiaVentBlock> ESSENTIA_VENT = BLOCKS.register("essentia_vent",
            () -> new io.github.soundgoodizerfan.feedback.machine.scrubber.EssentiaVentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.scrubber.ScrubbingBedBlock> SCRUBBING_BED = BLOCKS.register("scrubbing_bed",
            () -> new io.github.soundgoodizerfan.feedback.machine.scrubber.ScrubbingBedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    private FBlocks() {
    }

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
