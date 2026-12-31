// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.item.ItemTuning;
import io.github.soundgoodizerfan.feedback.process.Operation;
import com.mojang.serialization.Codec;

import io.github.soundgoodizerfan.feedback.Feedback;

import io.github.soundgoodizerfan.feedback.process.Plating;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FDataComponents {

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Feedback.MOD_ID);

    /**
     * Cumulative mechanical work beaten into this stack, in Wu.
     * <p>
     * Lives on the item rather than in the machine, so a half-worked ingot stays half-worked when
     * it is carried out, dropped, or put in a chest. Philosophy 9: material carries its own
     * history between machines, and the gap between two machines is part of the process.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WORK =
            COMPONENTS.register("work", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Which of its readings a many-moded instrument (a flight or bearing sensor) sends. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> INSTRUMENT_MODE =
            COMPONENTS.register("instrument_mode", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** An instrument sold as a reference standard (the cartographer's standards stall): it reads at the truth tier. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CALIBRATED =
            COMPONENTS.register("calibrated", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

        /** The machine a reach probe is linked to and the reach it stated. Absent: not linked. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.ReachProbeItem.Link>> REACH =
            COMPONENTS.register("reach", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.ReachProbeItem.Link>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.ReachProbeItem.Link.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.ReachProbeItem.Link.STREAM).build());

    /**
     * A fluid stack's temperature in Tu: the stamp a tank, pipe or handler carries
     * with the fluid, so steam arrives as hot as it left. Absent reads as ambient. Not an energy
     * and not a quantity of heat: a state, like an item's.
     */
    /** A crude's grade, riding on the fluid stack like its temperature: see {@code CrudeGrade}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.geology.CrudeGrade>> CRUDE_GRADE =
            COMPONENTS.register("crude_grade", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.geology.CrudeGrade>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.geology.CrudeGrade.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.geology.CrudeGrade.STREAM_CODEC)
                    .build());

    /** What a {@code feedback:solution} has dissolved in it, by ion ({@code IonLedger}); riding on the fluid stack like a crude's grade. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.IonLedger>> SOLUTION =
            COMPONENTS.register("solution", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.IonLedger>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.IonLedger.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.IonLedger.STREAM_CODEC)
                    .build());

    /** What went into a gunpowder stack, as its charge figures ({@code Powder}); absent reads the material's own. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.weapon.Powder>> POWDER =
            COMPONENTS.register("powder", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.weapon.Powder>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.weapon.Powder.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.weapon.Powder.STREAM_CODEC)
                    .build());

    /** The acid and alcohol an {@code feedback:ester} is made of ({@code acid_id|alcohol_id}), riding on the fluid stack; it names the fluid. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ESTER =
            COMPONENTS.register("ester", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** The salt in water drawn from the sea (0 to 1, the share of the sea's own), riding on the fluid stack like a crude's grade; fresh water carries none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> SALINITY =
            COMPONENTS.register("salinity", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.floatRange(0f, 1f))
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** What a catalyst bed has lost, on the bed item itself (activity is one minus the three): coke burns off with an oxidiser, poison needs a reducing sweep, sinter never comes back. Fouled by feed and misuse, not time. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> BED_COKE = bedLoss("bed_coke");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> BED_POISON = bedLoss("bed_poison");
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> BED_SINTER = bedLoss("bed_sinter");

    private static DeferredHolder<DataComponentType<?>, DataComponentType<Float>> bedLoss(String name) {
        return COMPONENTS.register(name, () -> DataComponentType.<Float>builder()
                .persistent(Codec.FLOAT)
                .networkSynchronized(ByteBufCodecs.FLOAT)
                .build());
    }

    /** The charge a creeper sac holds, in charge units: what the pen grew, as sheared. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CREEPER_CHARGE = bedLoss("creeper_charge");

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> FLUID_TEMPERATURE =
            COMPONENTS.register("fluid_temperature", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** Charge a Charge-attuned tool has built from its blows, in blows' worth (roster 16). Never above what its level holds. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CHARGE_STORED =
            COMPONENTS.register("charge_stored", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** What a Reservoir-attuned tool holds: its container, with the level it stands at (roster 15, progression roadmap L2). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.core.xp.XpStore>> XP_STORE =
            COMPONENTS.register("xp_store", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.core.xp.XpStore>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.core.xp.XpStore.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.core.xp.XpStore.STREAM_CODEC)
                    .build());

    /** a dynamotor's figures (frame, winding, core and housing baked) and state (condition, temperature, jacket water), carried by the item and the block alike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> DYNAMOTOR =
            COMPONENTS.register("dynamotor", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** The attribute modifiers a converted foreign item (an Iron's Spells robe) gave its wearer, still granted by the converted piece ({@code compat/irons}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemAttributeModifiers>> CARRIED_ATTRIBUTES =
            COMPONENTS.register("carried_attributes", () -> DataComponentType.<net.minecraft.world.item.component.ItemAttributeModifiers>builder()
                    .persistent(net.minecraft.world.item.component.ItemAttributeModifiers.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemAttributeModifiers.STREAM_CODEC)
                    .build());

    /** The named figures a modular block was baked to (a heat exchanger's conductance, a water wheel's capacity), carried by the item and the block alike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> BLOCK_FIGURES =
            COMPONENTS.register("block_figures", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** What a broken warehouse rack keeps on its shelves ({@code logistics/store/RackStock}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> RACK_STOCK =
            COMPONENTS.register("rack_stock", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** A pressure vessel's baked figures (room, danger and critical pressure, weight), carried by the item and the block alike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> PRESSURE_VESSEL =
            COMPONENTS.register("pressure_vessel", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** A battery's physical state (charge, water, acid, condition, cell figures), carried by the item and the block alike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> BATTERY =
            COMPONENTS.register("battery", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** A worn powered suit's memory on its chestplate: heat, which abilities are on, whether heat has cut it out. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.suit.SuitState>> SUIT =
            COMPONENTS.register("suit", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.suit.SuitState>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.suit.SuitState.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.suit.SuitState.STREAM_CODEC)
                    .build());

    /** What an exo bracer remembers: its switches and its Deadman setting. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.suit.WristState>> WRIST =
            COMPONENTS.register("wrist", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.suit.WristState>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.suit.WristState.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.suit.WristState.STREAM_CODEC)
                    .build());

    /** A conveyor belt's band (material, grip, heat limit, cleat) and condition, carried by the item and the block alike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> BELT =
            COMPONENTS.register("belt", () -> DataComponentType.<net.minecraft.nbt.CompoundTag>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    /** Eu a jar baton holds, drawn from a Leyden jar and spent whole on one hit. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> BATON_EU =
            COMPONENTS.register("baton_eu", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** The band of the jar the baton's charge came from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.core.unit.VoltageBand>> BATON_BAND =
            COMPONENTS.register("baton_band", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.core.unit.VoltageBand>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.STREAM_CODEC)
                    .build());

    /**
     * Wu this workpiece needs before it becomes the next thing.
     * <p>
     * Stored on the stack next to {@link #WORK} so the two travel together. That is what lets a
     * tooltip say "nearly there" without the client knowing the deformation table, and it is the
     * same pair the calipers will eventually report as {@code 16 / 20 Wu}.
     */
    /** Cold draw and roll steps taken since the piece was last annealed (process/WorkHardening). Absent means none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STRAIN =
            COMPONENTS.register("strain", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Work done over work required on a pressed or ground form ({@link io.github.soundgoodizerfan.feedback.process.WorkLedger}); absent means 1. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> WORK_RATIO =
            COMPONENTS.register("work_ratio", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** Cycles of draw-to-the-limit-then-anneal a textured filament has been through. Absent means none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TEXTURE =
            COMPONENTS.register("texture", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WORK_REQUIRED =
            COMPONENTS.register("work_required", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /**
     * Which {@link io.github.soundgoodizerfan.feedback.process.Operation} {@link #WORK} was
     * accrued under.
     * <p>
     * A blow and a draw are physically different actions on the material, so progress does not
     * carry between them. If a workpiece switches operation mid-way, {@code Deforming} forfeits
     * whatever {@link #WORK} it was holding rather than crediting it toward the new operation's
     * entry -- the honest reading of "you cannot half-hammer something, then finish it by
     * drawing."
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Operation>> WORK_OPERATION =
            COMPONENTS.register("work_operation", () -> DataComponentType.<Operation>builder()
                    // Persisted by name: ordinals shift whenever the enum does (REMOVE's split
                    // into TURN/DRILL/GRIND already did once). Older saves held an int; those read
                    // as BLOW, which at worst forfeits one workpiece's partial progress.
                    .persistent(Codec.withAlternative(Operation.CODEC, Codec.INT.xmap(i -> Operation.BLOW, op -> 0)))
                    .networkSynchronized(Operation.STREAM_CODEC)
                    .build());

    /**
     * How sound a physical tool bit still is, 1 down to whatever floor the tool defines --
     * {@code Wearing}'s condition figure, but living on the bit item itself rather than on a
     * machine block. The Lathe's tool bit is the second thing in the mod that wears (the Hammer's
     * head is the first, and lives as a plain field since a Hammer is not a swappable component);
     * the bit is a physical, replaceable part per philosophy 5, so its condition has to travel
     * with the item, not with whichever Lathe it happens to be mounted in.
     */
    // Also carried by a mined machine block (hammer, pulley, shop machines), so its wear survives
    // being picked up -- the same figure, on the item that is the machine.
    /** The one operation a recipe data stick holds -- see {@code item/RecordedCut}. Absent means blank. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.RecordedCut>> RECORDED_CUT =
            COMPONENTS.register("recorded_cut", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.RecordedCut>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.RecordedCut.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.RecordedCut.STREAM_CODEC)
                    .build());
    /** The one hand assembly a recipe data stick holds when recorded at the Engineering Table -- see {@code item/RecordedAssembly}. Absent means none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.RecordedAssembly>> RECORDED_ASSEMBLY =
            COMPONENTS.register("recorded_assembly", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.RecordedAssembly>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.RecordedAssembly.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.RecordedAssembly.STREAM_CODEC)
                    .build());

    /** How much of a galvanic cell's anode is left, 0 to 1: a mined cell keeps what it has eaten. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> ANODE_REMAINING =
            COMPONENTS.register("anode_remaining", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** The most condition a welded part can be mended to, 1 as built; each arc weld lowers it ({@code ItemTuning#WELDER_MAX_STEP}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> MAX_CONDITION =
            COMPONENTS.register("max_condition", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** Set on a drop that came out of a dark cell's radiation kill: it gives off a little radiation until the stack is gone. */
    /** An exo glove's mantis blades are out (set when the cast draws them, removed when they go back); not saved, so a reload finds them in. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BLADES_OUT =
            COMPONENTS.register("blades_out", () -> DataComponentType.<Boolean>builder()
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CONTAMINATED =
            COMPONENTS.register("contaminated", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> TOOL_CONDITION =
            COMPONENTS.register("tool_condition", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /**
     * The temperature this stack was last set to, in Tu -- not its temperature now.
     *
     * <h3>Why a stamp and not a reading</h3>
     * Paired with {@link #HEATED_AT}, and the pair is the whole of how a workpiece cools in a
     * chest nobody is ticking. See {@link io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat}: the
     * current figure is computed from these two whenever it is asked for, so no code anywhere has
     * to remember to cool anything. Read this field directly and you will get a number that was
     * true some minutes ago.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> TEMPERATURE =
            COMPONENTS.register("temperature", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());

    /** The workpiece a hand tool holds while its use is held ({@code item/HandWork}); absent when the tool is idle. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.ItemStack>> HAND_WORK =
            COMPONENTS.register("hand_work", () -> DataComponentType.<net.minecraft.world.item.ItemStack>builder()
                    .persistent(net.minecraft.world.item.ItemStack.CODEC)
                    .networkSynchronized(net.minecraft.world.item.ItemStack.STREAM_CODEC)
                    .build());

    /** The vice whose clamped piece a hand tool is working while its use is held ({@code item/HandWork}); absent when the tool is idle or works a piece in the other hand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.BlockPos>> HAND_VICE =
            COMPONENTS.register("hand_vice", () -> DataComponentType.<net.minecraft.core.BlockPos>builder()
                    .persistent(net.minecraft.core.BlockPos.CODEC)
                    .networkSynchronized(net.minecraft.core.BlockPos.STREAM_CODEC)
                    .build());

    /** The die family a die-stock ingot clamped in the vice is marked to be hand-cut into ({@code bullet} for a bullet die); {@code process/DieCutting}. Absent: unmarked. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DIE_CUT =
            COMPONENTS.register("die_cut", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** Which job a Data Connector's use does; chosen by sneak-scroll. Absent is link. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.DataConnectorMode>> DATA_CONNECTOR_MODE =
            COMPONENTS.register("data_connector_mode", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.DataConnectorMode>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.DataConnectorMode.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.DataConnectorMode.STREAM_CODEC)
                    .build());

    /** How far a hot loose stack has cooked: see {@link io.github.soundgoodizerfan.feedback.process.LooseCooking}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.LooseCook>> LOOSE_COOK =
            COMPONENTS.register("loose_cook", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.LooseCook>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.LooseCook.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.LooseCook.STREAM_CODEC)
                    .build());

    /** The game tick {@link #TEMPERATURE} was stamped on. Meaningless without it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> HEATED_AT =
            COMPONENTS.register("heated_at", () -> DataComponentType.<Long>builder()
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG)
                    .build());

    /**
     * What a mold is currently holding -- see {@code MoldItem}. Absent or empty means the mold
     * is empty; the mold's own {@link #TEMPERATURE}/{@link #HEATED_AT} pair (it is a workpiece
     * like any other) says whether its contents have cooled enough to cast.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> MOLTEN_CONTENT =
            COMPONENTS.register("molten_content", () -> DataComponentType.<SimpleFluidContent>builder()
                    .persistent(SimpleFluidContent.CODEC)
                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                    .build());

    /** The cavity a pressed or metal mold carries ({@link io.github.soundgoodizerfan.feedback.process.Impression}): the shape it casts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Impression>> MOLD_IMPRESSION =
            COMPONENTS.register("mold_impression", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Impression>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Impression.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Impression.STREAM_CODEC)
                    .build());

    /** The air a respirator's cylinder holds: a fluid content like the bucket's, its capacity the cylinder's baked {@code AIR_CAPACITY}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> RESPIRATOR_AIR =
            COMPONENTS.register("respirator_air", () -> DataComponentType.<SimpleFluidContent>builder()
                    .persistent(SimpleFluidContent.CODEC)
                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                    .build());

    /** What a fluid caster's tank holds (species, mB, and the Tu stamp on the stack), its capacity the tank's baked {@code CASTER_CAPACITY}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> CASTER_CONTENT =
            COMPONENTS.register("caster_content", () -> DataComponentType.<SimpleFluidContent>builder()
                    .persistent(SimpleFluidContent.CODEC)
                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                    .build());

    /** The gauge pressure of a fluid caster's tank, Pu: state on the stack, never a stat. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CASTER_PRESSURE = bedLoss("caster_pressure");

    /** A fluid caster's pilot flame switched off by its wielder: state on the stack (absent means lit). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CASTER_PILOT_OFF =
            COMPONENTS.register("caster_pilot_off", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    /** What a copper bucket holds -- see {@code CopperBucketItem}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> BUCKET_CONTENT =
            COMPONENTS.register("bucket_content", () -> DataComponentType.<SimpleFluidContent>builder()
                    .persistent(SimpleFluidContent.CODEC)
                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC)
                    .build());

    /**
     * A medium's Feedtape program, as source text (spec §12: the stored form is the text only; a host compiles it).
     * Absent on a blank medium.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PROGRAM =
            COMPONENTS.register("program", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /**
     * The files a medium holds beside its printed program or app: a list of {@code ComputerFile} saves (folders nest inside them), at most
     * the medium's capacity ({@code ComputerFiles.capacity}). Absent when there are none.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<net.minecraft.nbt.CompoundTag>>> MEDIUM_FILES =
            COMPONENTS.register("medium_files", () -> DataComponentType.<java.util.List<net.minecraft.nbt.CompoundTag>>builder()
                    .persistent(net.minecraft.nbt.CompoundTag.CODEC.listOf())
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.COMPOUND_TAG.apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    /** The internal disk a Computer carries as an item: only the id, never the files ({@code control/computer/ComputerStore}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.UUID>> COMPUTER_DISK =
            COMPONENTS.register("computer_disk", () -> DataComponentType.<java.util.UUID>builder()
                    .persistent(net.minecraft.core.UUIDUtil.CODEC)
                    .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC)
                    .build());

    /**
     * An app on a medium (a Floppy Disk): the id of a Computer app that runs while the disk sits in one of its drive bays
     * ({@code control/computer/ComputerApps}). A disk with an app is not a program medium.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> APP =
            COMPONENTS.register("app", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** Kills on a Kill Counter's drums ({@code combat/hit/KillCounter}); absent is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> KILLS =
            COMPONENTS.register("kills", () -> DataComponentType.<Integer>builder()
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** A coat electroplated onto the item -- see {@code process/Plating}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Plating>> PLATING =
            COMPONENTS.register("plating", () -> DataComponentType.<Plating>builder()
                    .persistent(Plating.CODEC)
                    .networkSynchronized(Plating.STREAM_CODEC)
                    .build());

    /** A hoop shrunk onto a part ({@code modular/item/ShrinkFits}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.ShrinkFit>> SHRINK_FIT =
            COMPONENTS.register("shrink_fit", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.ShrinkFit>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.ShrinkFit.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.ShrinkFit.STREAM_CODEC)
                    .build());

    /** The temperature swing a two-metal join is in ({@code modular/item/BondStrain}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.HeatCycle>> HEAT_CYCLE =
            COMPONENTS.register("heat_cycle", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.HeatCycle>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.HeatCycle.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.HeatCycle.STREAM_CODEC)
                    .build());

    /** A substrate with traces and joints. See {@code process/Board}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Board>> BOARD =
            COMPONENTS.register("board", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Board>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Board.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Board.STREAM_CODEC)
                    .build());

    /** The focus a spell gun's soul channeler holds ({@code weapon/spell/SpellGuns}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> SPELL_FOCUS =
            COMPONENTS.register("spell_focus", () -> DataComponentType.<net.minecraft.world.item.component.ItemContainerContents>builder()
                    .persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC)
                    .build());

    /** The tank or container a spell focus was sneak-cast on ({@code compat/magic/UtilityWorks}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> SPELL_MARK =
            COMPONENTS.register("spell_mark", () -> DataComponentType.<net.minecraft.core.GlobalPos>builder()
                    .persistent(net.minecraft.core.GlobalPos.CODEC)
                    .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC)
                    .build());

    /** The properties of a soldered circuit. See {@code process/Circuit}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Circuit>> CIRCUIT =
            COMPONENTS.register("circuit", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Circuit>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Circuit.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Circuit.STREAM_CODEC)
                    .build());

    /**
     * The whole circuit item built into a machine item by an engineering recipe ({@code carries_circuit}): the host block entity loads it
     * into its circuit slot on placing and the dropped item carries it again, so the circuit's warmth and traces go with the machine.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.BuiltCircuit>> CIRCUIT_STACK =
            COMPONENTS.register("circuit_stack", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.BuiltCircuit>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.BuiltCircuit.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.BuiltCircuit.STREAM_CODEC)
                    .build());

    /** A sealed vacuum tube's finished figures; absent is a tube not yet evacuated. See {@code process/Tube}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Tube>> TUBE =
            COMPONENTS.register("tube", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Tube>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Tube.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Tube.STREAM_CODEC)
                    .build());

    /** A finished amethyst resonator or sculk lattice's kind, character and figures. See {@code process/Element}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Element>> ELEMENT =
            COMPONENTS.register("element", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Element>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Element.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Element.STREAM_CODEC)
                    .build());

    /** The metal and tooth count of a cut cog. See {@code machine/cog/CogSpec}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.machine.cog.CogSpec>> COG =
            COMPONENTS.register("cog", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.machine.cog.CogSpec>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.machine.cog.CogSpec.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.machine.cog.CogSpec.STREAM_CODEC)
                    .build());

    /** How far a crystal plate is ground; absent is the first cut. See {@code process/Cut}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.Cut>> CUT =
            COMPONENTS.register("cut", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.Cut>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Cut.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Cut.STREAM_CODEC)
                    .build());

    /** How sound a mass probe's crystal still is, 0-1; absent is as new. See {@code item/MassProbeItem}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> PROBE_CONDITION =
            COMPONENTS.register("probe_condition", () -> DataComponentType.<Float>builder()
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());


    /** The two metals a bimetallic strip is bonded from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.control.bimetallic.Bimetal>> BIMETAL =
            COMPONENTS.register("bimetal", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.control.bimetallic.Bimetal>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.control.bimetallic.Bimetal.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.control.bimetallic.Bimetal.STREAM_CODEC)
                    .build());

    /** The liquid and the glass a liquid thermometer is built of. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.LiquidThermometer>> LIQUID_THERMOMETER =
            COMPONENTS.register("liquid_thermometer", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.LiquidThermometer>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.LiquidThermometer.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.LiquidThermometer.STREAM_CODEC)
                    .build());

    /** A recipe card's kinds, target and cuisine -- see {@code modular/prep/DishCard}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.prep.DishCard>> DISH_CARD =
            COMPONENTS.register("dish_card", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.prep.DishCard>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.prep.DishCard.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.prep.DishCard.STREAM_CODEC)
                    .build());

    /** The voltage band the insulation on a cable holds off; absent on a bare one -- see {@code machine/cable/CableBlockEntity}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.core.unit.VoltageBand>> INSULATION =
            COMPONENTS.register("insulation", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.core.unit.VoltageBand>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.STREAM_CODEC)
                    .build());

    /** A cable's gauge (area multiplier step); absent means standard -- see {@code machine/cable/CableGauge}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.machine.cable.CableGauge>> CABLE_GAUGE =
            COMPONENTS.register("cable_gauge", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.machine.cable.CableGauge>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.STREAM_CODEC)
                    .build());

    /** The one item a pair of tongs holds between its jaws, with its own heat stamp -- see {@code item/TongsItem}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.ItemStack>> TONGS_HELD =
            COMPONENTS.register("tongs_held", () -> DataComponentType.<net.minecraft.world.item.ItemStack>builder()
                    .persistent(net.minecraft.world.item.ItemStack.CODEC)
                    .networkSynchronized(net.minecraft.world.item.ItemStack.STREAM_CODEC)
                    .build());

    /** Set on a hand tool while its use is held on a piece in the tongs of the other hand ({@code item/HandWork}); the piece itself stays in the tongs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HAND_TONGS =
            COMPONENTS.register("hand_tongs", () -> DataComponentType.<Boolean>builder()
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
                    .build());

    /** What a pair of tongs is made of: arms and grip, both materials -- see {@code item/Tongs}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.Tongs>> TONGS =
            COMPONENTS.register("tongs", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.Tongs>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.Tongs.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.Tongs.STREAM_CODEC)
                    .build());

    /** Fittings on a grapple, a bit set (see {@code GrappleHook.ROPE}, {@code WINCH}, {@code BARB}). */
    /** The material a grapple's line is made of (a metal's wire, say); absent is wool's. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> GRAPPLE_LINE =
            COMPONENTS.register("grapple_line", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                    .build());

    /** The skin a found build wears ({@code modular/item/Skins}): a name and a look over it, nothing it does. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> SKIN =
            COMPONENTS.register("skin", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                    .build());

    /** The block a mote was cut from -- see {@code vehicle/micro/MoteItem}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> MOTE =
            COMPONENTS.register("mote", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                    .build());

    /** The metal wound into a Slider Joint's spring; absent is the stock band. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> SLIDER_SPRING =
            COMPONENTS.register("slider_spring", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GRAPPLE_FITTINGS =
            COMPONENTS.register("grapple_fittings", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** The piton a grapple has been used on first, waiting for the second end of a fixed line ({@code combat/tether/FixedLines}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.BlockPos>> GRAPPLE_TIE =
            COMPONENTS.register("grapple_tie", () -> DataComponentType.<net.minecraft.core.BlockPos>builder()
                    .persistent(net.minecraft.core.BlockPos.CODEC)
                    .networkSynchronized(net.minecraft.core.BlockPos.STREAM_CODEC)
                    .build());

    /** Technique ids a worn curio grants; queried through {@code CombatGear.grants}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<net.minecraft.resources.ResourceLocation>>> GRANTS =
            COMPONENTS.register("grants", () -> DataComponentType.<java.util.List<net.minecraft.resources.ResourceLocation>>builder()
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC.listOf())
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC
                            .apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    /** A cooked, cooking or spoiling food's state -- see {@code process/FoodState}. Absent is fresh and raw by its material. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.FoodState>> FOOD_STATE =
            COMPONENTS.register("food_state", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.FoodState>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.FoodState.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.FoodState.STREAM_CODEC)
                    .build());

    /** A rite: the attunement it names and the quality of its notes -- see {@code modular/attunement/Rites}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.attunement.Rites.Rite>> RITE =
            COMPONENTS.register("rite", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.attunement.Rites.Rite>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.attunement.Rites.Rite.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.attunement.Rites.Rite.STREAM_CODEC)
                    .build());
    /** A bottle of potion's state -- see {@code potion/PotionState}. Absent is a dud draught. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.potion.PotionState>> POTION_STATE =
            COMPONENTS.register("potion_state", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.potion.PotionState>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.potion.PotionState.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.potion.PotionState.STREAM_CODEC)
                    .build());

    /** A tool's soak in a potion -- see {@code potion/Imbue}. Absent is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.potion.Imbue>> IMBUE =
            COMPONENTS.register("imbue", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.potion.Imbue>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.potion.Imbue.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.potion.Imbue.STREAM_CODEC)
                    .build());

    /** A sticky or springy stuff spread on gear -- see {@code potion/Smear}. Absent is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.potion.Smear>> SMEAR =
            COMPONENTS.register("smear", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.potion.Smear>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.potion.Smear.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.potion.Smear.STREAM_CODEC)
                    .build());

    /** A potion laced into a meal or dish -- see {@code potion/Lacing}. Absent is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.potion.Lacing>> LACING =
            COMPONENTS.register("lacing", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.potion.Lacing>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.potion.Lacing.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.potion.Lacing.STREAM_CODEC)
                    .build());

    /** How far a plant is crushed in the brewing stand's grinding bowl, 0..1 (absent is whole); the stand reads it as surface. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CRUSHED_FRACTION =
            COMPONENTS.register("crushed_fraction", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.floatRange(0f, 1f))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT)
                    .build());

    /** The dish a lidded pot carries and when it was shut: see {@code LiddedPotItem}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.LiddedPotItem.LiddedDish>> LIDDED =
            COMPONENTS.register("lidded", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.LiddedPotItem.LiddedDish>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.LiddedPotItem.LiddedDish.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.LiddedPotItem.LiddedDish.STREAM_CODEC)
                    .build());

    /** The name rule a named food or dish answers to (the key under {@code food.feedback.name.}): what a dish codex records on eating it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FOOD_DISH =
            COMPONENTS.register("food_dish", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** The dishes a codex has recorded, by name rule. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<String>>> DISH_CODEX =
            COMPONENTS.register("dish_codex", () -> DataComponentType.<java.util.List<String>>builder()
                    .persistent(com.mojang.serialization.Codec.STRING.listOf())
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8
                            .apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    /** How a food was last cooked (a skillet fries, a vessel boils, a kiln bakes, a campfire roasts): a fact a food name may test. Absent when it has not been cooked. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FOOD_METHOD =
            COMPONENTS.register("food_method", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** Which food a slice is a piece of, and how it was cut -- see {@code process/FoodCut}. Absent is whole. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.FoodCut>> FOOD_CUT =
            COMPONENTS.register("food_cut", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.FoodCut>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.FoodCut.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.FoodCut.STREAM_CODEC)
                    .build());

    /** What a dish was baked to before spoilage -- see {@code process/DishFigures}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.DishFigures>> DISH_FIGURES =
            COMPONENTS.register("dish_figures", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.DishFigures>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.DishFigures.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.DishFigures.STREAM_CODEC)
                    .build());

    /** The other mod's food a dish was made from -- see {@code process/HostDish}. Absent is a dish of our own. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.HostDish>> HOST_DISH =
            COMPONENTS.register("host_dish", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.HostDish>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.HostDish.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.HostDish.STREAM_CODEC)
                    .build());

    /** How a dough was kneaded at the Prep Table -- see {@code process/FoodKnead}. Absent is unkneaded. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.FoodKnead>> FOOD_KNEAD =
            COMPONENTS.register("food_knead", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.FoodKnead>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.FoodKnead.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.FoodKnead.STREAM_CODEC)
                    .build());

    /** The shape a dough was laid in at the Prep Table's Parts tab (loaf, flat, roll): a bread part's variant. Absent is unshaped, a loaf. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FOOD_SHAPE =
            COMPONENTS.register("food_shape", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** A ladled meal's dish and what is live in it -- see {@code item/Meal}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.Meal>> MEAL =
            COMPONENTS.register("meal", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.Meal>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.Meal.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.Meal.STREAM_CODEC)
                    .build());

    /** What a jar holds and how far canning has taken it -- see {@code item/Canned}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.Canned>> CANNED =
            COMPONENTS.register("canned", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.Canned>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.Canned.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.Canned.STREAM_CODEC)
                    .build());

    /** The sauce in a sauce bottle and how much is left -- see {@code item/SauceBottle}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.SauceBottle>> SAUCE_BOTTLE =
            COMPONENTS.register("sauce_bottle", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.SauceBottle>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.SauceBottle.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.SauceBottle.STREAM_CODEC)
                    .build());

    /** The song and metal of a record stamper -- see {@code process/RecordGroove}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.process.RecordGroove>> RECORD_GROOVE =
            COMPONENTS.register("record_groove", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.process.RecordGroove>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.RecordGroove.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.RecordGroove.STREAM_CODEC)
                    .build());

    private FDataComponents() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
