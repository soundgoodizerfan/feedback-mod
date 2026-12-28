// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.controller;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.control.data.DataRequest;
import io.github.soundgoodizerfan.feedback.control.data.DataWires;
import io.github.soundgoodizerfan.feedback.control.data.Signals;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.control.feedtape.Compiler;
import io.github.soundgoodizerfan.feedback.control.feedtape.Program;
import io.github.soundgoodizerfan.feedback.control.feedtape.Runtime;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.fitting.SidedFitting;
import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.CardRackFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.EscapementFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.MemoryDrumFitting;
import io.github.soundgoodizerfan.feedback.process.Circuit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.function.BooleanSupplier;

/**
 * The controller's whole behaviour, held apart from any block entity so the mechanical Controller, the Electric Controller, the
 * Computer, robots and suits share it: one medium slot, the upgrades, the circuit, and the Feedtape program the medium carries
 * ({@code control/feedtape}). The host says whether there is motive force ({@code powered}) and supplies the level and change
 * notification; everything else is here. Not itself a {@link DataNode}.
 *
 * <p>Capacity comes from the hardware, never features (Feedtape spec §1, §12): work a tick from the circuit's clock (an Escapement on
 * the mechanical Controller), memory from the Memory Drums and the circuit's memory, program size from the Card Racks.
 */
public class ControllerCore implements Container, Fittable {

    private static final String CARD = "Card";
    private static final String DRUMS = "Drums";
    private static final String RACKS = "Racks";
    private static final String LIBRARY = "Library";
    private static final String ESCAPEMENT = "Escapement";
    private static final String CIRCUIT = "Circuit";
    private static final String ENDERNET = "Endernet";
    private static final String USB_PORT = "UsbPort", COLOUR_SCREEN = "ColourScreen";
    private static final String CLOCK = "Clock";
    private static final String RUN = "Run";

    private ItemStack card = ItemStack.EMPTY;

    /** The circuit in this host's circuit slot (a host that has one: {@link #withCircuitSlot}). It sets the clock rate and the read noise. A built-in circuit ({@link #builtInCircuit}) is required: the host does not run without a live one; a hand-seated one is optional and none still runs, slower and noisier. */
    private ItemStack circuit = ItemStack.EMPTY;
    private boolean circuitSlot, circuitHeater, endernetCapable, circuitBuiltIn, usbCapable, colourCapable;
    /** A host whose program size is something other than the upgrades' (a robot's brain, a vehicle): instructions it may hold. */
    @Nullable
    private java.util.function.IntSupplier sizeCap;
    /** Ticks this host has stood without power (not persisted). */
    private int offTicks;

    /** Fitted upgrades; stateless, so a count or flag per kind is the whole of their persistence. */
    private final List<UpgradeFitting> upgrades = new ArrayList<>();

    /** Ticks this host has been running; the program's clock ({@code sleep}, history). Frozen without power. Persisted. */
    long clock;

    /** The program on the medium, compiled, and the source it came from; null with no medium or a blank one. */
    @Nullable
    private Program program;
    private String programSource = "";
    /** The program running, or null. Rebuilt when the medium or the limits change. */
    @Nullable
    private Runtime runtime;
    /** Saved run state waiting for the first tick after a load. */
    @Nullable
    private byte[] pendingRun;

    /** The block entity hosting this core, or null when a robot carries it. */
    @Nullable
    final BlockEntity host;
    private final java.util.function.Supplier<Level> levelOf;
    private final Runnable changed;
    /** A robot's own channels, answering {@code self}; null on a plain block host. */
    @Nullable
    final Locals locals;
    private final BooleanSupplier powered;
    private final java.util.function.Predicate<ItemStack> takes;
    final FeedtapeHost feedtape = new FeedtapeHost(this);

    /** What a robot or suit answers for {@code self}: a reading, and a write that says whether it was taken. */
    public interface Locals {
        float read(int channel, int argument);

        void write(int channel, boolean on);

        /** Whether these channels are a suit wearer's ({@code WearerChannel}) rather than a robot's. */
        default boolean wearer() {
            return false;
        }
    }

    public ControllerCore(BlockEntity host, BooleanSupplier powered, java.util.function.Predicate<ItemStack> takes) {
        this.host = host;
        this.levelOf = host::getLevel;
        this.changed = host::setChanged;
        this.locals = null;
        this.powered = powered;
        this.takes = takes;
    }

    /** A core in a block entity that also has a robot's own channels (the robot arm): wires read as for any block host, {@code self} goes to {@code locals}. */
    public ControllerCore(BlockEntity host, Locals locals, BooleanSupplier powered, java.util.function.Predicate<ItemStack> takes) {
        this.host = host;
        this.levelOf = host::getLevel;
        this.changed = host::setChanged;
        this.locals = locals;
        this.powered = powered;
        this.takes = takes;
    }

    /** A core carried by a robot: it has no block entity; {@code locals} answers the robot's own channels. */
    public ControllerCore(java.util.function.Supplier<Level> level, Runnable changed, Locals locals, BooleanSupplier powered,
            java.util.function.Predicate<ItemStack> takes) {
        this.host = null;
        this.levelOf = level;
        this.changed = changed;
        this.locals = locals;
        this.powered = powered;
        this.takes = takes;
    }

    Level level() {
        return levelOf.get();
    }

    /**
     * Gives this host the circuit slot: its work a tick then follows its circuit's clock rate (the base rate with none) and it reads
     * sensors through its noise. A host with no slot (a robot, the arm) and the mechanical Controller ({@link #mechanical}) work at the mechanical rate; one with no slot reads
     * true. {@code heater}: the host has power for a tube's heater and warms the circuit it holds with it, which it pays for ({@link #heaterAmps}).
     */
    public ControllerCore withCircuitSlot(boolean heater) {
        circuitSlot = true;
        circuitHeater = heater;
        return this;
    }

    /**
     * The circuit is built into the host by its engineering recipe ({@code circuit_stack} on the item) and cannot be fitted or taken by hand;
     * the host does not run without a live one. Call after {@link #withCircuitSlot}.
     */
    /** The shaft-driven Controller: its work a tick is the mechanical rate (doubled by an Escapement) whatever circuit it reads through (spec §12). */
    public ControllerCore mechanical() {
        mechanical = true;
        return this;
    }

    private boolean mechanical;

    public ControllerCore builtInCircuit() {
        circuitBuiltIn = true;
        return this;
    }

    public boolean circuitBuiltIn() {
        return circuitBuiltIn;
    }

    /** Loads the circuit the item carried (the {@code circuit_stack} component), as the block is placed. */
    public void circuitFromComponents(@Nullable ItemStack built) {
        circuit = built == null ? ItemStack.EMPTY : built.copy();
    }

    /** Puts the circuit on the dropped item so it travels with the host. */
    public void circuitToComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        if (!circuit.isEmpty())
            components.set(FDataComponents.CIRCUIT_STACK.get(), new io.github.soundgoodizerfan.feedback.process.BuiltCircuit(circuit.copy()));
    }

    /** Lets this host take an endernet upgrade (an electric host: both ends of a pair need power). */
    public ControllerCore withEndernet() {
        endernetCapable = true;
        return this;
    }

    /** Lets this host take a USB port upgrade (a Computer: its bays then take USB Drives). */
    public ControllerCore withUsb() {
        usbCapable = true;
        return this;
    }

    public ControllerCore withColour() {
        colourCapable = true;
        return this;
    }

    /** Whether a colour screen is fitted. */
    public boolean colourScreen() {
        return upgrades.stream().anyMatch(io.github.soundgoodizerfan.feedback.fitting.upgrade.ColourScreenFitting.class::isInstance);
    }

    /** Whether a USB port is fitted. */
    public boolean usbPort() {
        return upgrades.stream().anyMatch(io.github.soundgoodizerfan.feedback.fitting.upgrade.UsbPortFitting.class::isInstance);
    }

    /** The pair id of the fitted endernet upgrade, or null for none. */
    @Nullable
    public java.util.UUID endernetPair() {
        for (UpgradeFitting u : upgrades)
            if (u instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.EndernetFitting e)
                return e.pair();
        return null;
    }

    /** Sets the program size this host holds from {@code cap} instead of the Card Racks (a robot's brain decides); a negative answer leaves the Card Racks in charge. */
    public ControllerCore sizeCap(java.util.function.IntSupplier cap) {
        sizeCap = cap;
        return this;
    }

    public boolean hasCircuitSlot() {
        return circuitSlot;
    }

    /** The circuit held, as a stack (empty for none). */
    public ItemStack circuit() {
        return circuit;
    }

    /** Whether a stack may go in the circuit slot: a circuit item, and the slot empty. */
    public boolean canFitCircuit(ItemStack stack) {
        return circuitSlot && !circuitBuiltIn && circuit.isEmpty() && stack.getItem() instanceof io.github.soundgoodizerfan.feedback.item.CircuitItem;
    }

    public void fitCircuit(ItemStack stack) {
        circuit = stack;
        limitsChanged();
    }

    /** Whether the circuit can come out (a built-in one cannot). Memory it gave is lost; a program that no longer fits stops. */
    public boolean canTakeCircuit() {
        return !circuitBuiltIn;
    }

    public ItemStack takeCircuit() {
        ItemStack out = circuit;
        circuit = ItemStack.EMPTY;
        limitsChanged();
        return out;
    }

    /** Amps the circuit's tube heater wants from a line of {@code packetEu}: its standing power over the packet. 0 with none, with a host that has no heater. */
    public float heaterAmps(float packetEu) {
        if (!circuitHeater || circuit.isEmpty() || packetEu <= 0f)
            return 0f;
        return Circuit.of(circuit).heaterPower() / packetEu;
    }

    /** Program steps a second the held circuit gives at its warmth now. */
    public float clockRate() {
        return Circuit.of(circuit, level()).clockRate();
    }

    /** What the sensor reads multiply by: noise of the circuit at its warmth now, or 1 for none. */
    private float readNoise() {
        Circuit c = Circuit.of(circuit, level());
        return c.noise() * (1f - io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_STABLE_SAMPLING * c.stability());
    }

    /** How strongly the held circuit's lattice holds a reading against noise; 0 with none. */
    float adaptation() {
        return circuitSlot ? Circuit.of(circuit, level()).adaptation() : 0f;
    }

    /** The gain of the held circuit at its warmth: 0 with none or a host with no slot. */
    public float gain() {
        return circuitSlot ? Circuit.of(circuit, level()).gain() : 0f;
    }

    /** Channels the fitted endernet upgrade can be tuned to: one with no circuit, more for what a resonator on the circuit separates, never over the cap. */
    public int endernetChannels() {
        return Math.min(ControlTuning.ENDERNET_MAX_CHANNELS, Math.max(ControlTuning.ENDERNET_CHANNELS, circuitSlot ? Circuit.of(circuit).selectivity() : 0));
    }

    private int tunedChannel = 1, tunedAddress;

    /** The channel the endernet upgrade is tuned to, 1 to {@link #endernetChannels}. */
    public int endernetChannel() {
        return Math.max(1, Math.min(tunedChannel, endernetChannels()));
    }

    /** The upgrade's address, 0 for none. */
    public int endernetAddress() {
        return tunedAddress;
    }

    /** Steps the tuned channel by {@code delta}, wrapping within the channels the circuit allows. */
    public void tuneChannel(int delta) {
        int n = endernetChannels();
        tunedChannel = Math.floorMod(endernetChannel() - 1 + Integer.signum(delta), n) + 1;
    }

    /** Steps the address by {@code delta}, wrapping between 0 (none) and {@link ControlTuning#ENDERNET_ADDRESS_MAX}. */
    public void tuneAddress(int delta) {
        tunedAddress = Math.floorMod(tunedAddress + Integer.signum(delta), ControlTuning.ENDERNET_ADDRESS_MAX + 1);
    }

    /** A quantity read through this host's circuit: jittered by its noise; a two-state or zero reading carries none. */
    private float jitter(float value) {
        if (!circuitSlot || value == 0f || value == 1f || level() == null)
            return value;
        return value * (1f + (level().random.nextFloat() * 2f - 1f) * readNoise() * ControlTuning.CONTROLLER_READ_JITTER);
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** Whether this host takes the medium at all: a mechanical Controller takes the Punch Card only. */
    public boolean takesMedium(ItemStack stack) {
        return takes.test(stack);
    }

    // --- capacity -------------------------------------------------------------------------------

    /** The Library Rack fitted here, or null. */
    @Nullable
    public io.github.soundgoodizerfan.feedback.fitting.upgrade.LibraryRackFitting libraryRack() {
        for (UpgradeFitting u : upgrades)
            if (u instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.LibraryRackFitting rack)
                return rack;
        return null;
    }

    /** Puts a saved Function Card into the Library Rack; false with no rack, a full one, or a blank card. */
    public boolean addLibraryCard(ItemStack card) {
        var rack = libraryRack();
        if (rack == null || rack.full() || card.getOrDefault(FDataComponents.PROGRAM.get(), "").isEmpty())
            return false;
        rack.cards().add(card);
        library = null;
        setChanged();
        return true;
    }

    /** Takes the last Function Card out of the Library Rack, or empty. */
    public ItemStack takeLibraryCard() {
        var rack = libraryRack();
        if (rack == null || rack.cards().isEmpty())
            return ItemStack.EMPTY;
        ItemStack taken = rack.cards().remove(rack.cards().size() - 1);
        library = null;
        setChanged();
        return taken;
    }

    /** The library texts this host's program is compiled with, or null when they must be gathered again. */
    @Nullable
    private List<String> library;
    private List<String> compiledLibrary = List.of();

    /**
     * Library texts (spec §12): the Function Cards in this host's Library Rack, then for each linked controller with a rack its
     * cards and its program's {@code global function}s. Gathered when a card moves and at every rebind, not every tick.
     */
    private List<String> gatherLibrary() {
        List<String> out = new ArrayList<>();
        var own = libraryRack();
        if (own != null)
            own.cards().forEach(c -> out.add(c.getOrDefault(FDataComponents.PROGRAM.get(), "")));
        for (DataRequest.Candidate c : bindings()) {
            if (!(c.node() instanceof ControllerHost other) || other.core() == this)
                continue;
            var rack = other.core().libraryRack();
            if (rack == null)
                continue;
            rack.cards().forEach(card -> out.add(card.getOrDefault(FDataComponents.PROGRAM.get(), "")));
            out.addAll(Compiler.exports(other.core().programSource));
        }
        return out;
    }

    private long count(Class<? extends UpgradeFitting> kind) {
        return upgrades.stream().filter(kind::isInstance).count();
    }

    /** Work a tick and memory cells (spec §12). */
    public Runtime.Limits limits() {
        int ops;
        if (circuitSlot && !mechanical)
            ops = Math.round(clockRate() * ControlTuning.OPS_PER_CLOCK_STEP);
        else
            ops = count(EscapementFitting.class) > 0 ? ControlTuning.ESCAPEMENT_OPS : ControlTuning.MECHANICAL_OPS;
        int memory = ControlTuning.MEMORY_BASE_CELLS + (int) count(MemoryDrumFitting.class) * ControlTuning.MEMORY_DRUM_CELLS
                + (circuitSlot ? Circuit.of(circuit).memory() * ControlTuning.CIRCUIT_MEMORY_CELLS : 0);
        return new Runtime.Limits(Math.max(1, ops), memory);
    }

    /** Instructions a program here may hold: the Card Racks', or what the host decides (a robot's brain, a vehicle). */
    public int programSize() {
        int cap = sizeCap == null ? -1 : sizeCap.getAsInt();
        return cap >= 0 ? cap : ControlTuning.PROGRAM_BASE_OPS + (int) count(CardRackFitting.class) * ControlTuning.CARD_RACK_OPS;
    }

    /** The largest program any host holds: a fully racked Controller. */
    public static final int MAX_PROGRAM_SIZE = ControlTuning.PROGRAM_BASE_OPS + ControlTuning.CARD_RACK_MAX * ControlTuning.CARD_RACK_OPS;

    /** What a circuit seated here makes of the program size on a vehicle: the base and a share per element (the autopilot's brain). */
    public int vehicleSize() {
        return Math.min(MAX_PROGRAM_SIZE, ControlTuning.VEHICLE_PROGRAM_BASE
                + ControlTuning.VEHICLE_PROGRAM_PER_ELEMENT * Math.max(0, circuitSlot ? Circuit.of(circuit).elements() : 0));
    }

    /**
     * Why {@code stack} may not go in (a lang key tail), or empty if it may. A program with errors still goes in (spec §12: the host
     * refuses to run it and shows why); one too big for this host's Card Racks does not.
     */
    public Optional<String> refusalFor(ItemStack stack) {
        String source = stack.getOrDefault(FDataComponents.PROGRAM.get(), "");
        if (source.isEmpty())
            return Optional.empty();
        return Compiler.compile(source, Compiler.Limits.NONE).size > programSize() ? Optional.of("program_too_big") : Optional.empty();
    }

    // --- running --------------------------------------------------------------------------------

    /** The compiled program on the medium, or null for none. */
    @Nullable
    public Program program() {
        return program;
    }

    /** The running program, or null. */
    @Nullable
    public Runtime runtime() {
        return runtime;
    }

    /** The top-level variables of the running program and their values as text; for a monitor. */
    public Map<String, String> globals() {
        return runtime == null ? Map.of() : runtime.globals();
    }

    /** Whether the slot's program has run to its end with nothing stopping it. */
    public boolean succeeded() {
        return runtime != null && runtime.finished() && !runtime.stopped();
    }

    /** The program's messages: its {@code print} lines and why code stopped; the first compile error when it cannot run. */
    public List<Runtime.Line> lines() {
        if (runtime != null)
            return runtime.lines();
        if (program != null && !program.runnable()) {
            var d = program.firstError();
            return List.of(new Runtime.Line(d.key(), d.arg(), d.line()));
        }
        return List.of();
    }

    public void tickServer() {
        Level level = level();
        if (level == null || level.isClientSide)
            return;
        if (!powered.getAsBoolean()) {
            offTicks++;
            return; // no motive force, no switching -- outputs, variables and timers hold
        }
        if (offTicks > 0) {
            if (circuitSlot && offTicks > io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_HOLD_GRACE_TICKS && forgetsUnpowered())
                restart();
            offTicks = 0;
        }
        clock++;
        if (circuitSlot) {
            if (!circuit.isEmpty() && clock % ControlTuning.CIRCUIT_HEAT_EVERY_TICKS == 0) {
                if (circuitHeater)
                    Circuit.warm(circuit, level, ControlTuning.CIRCUIT_HEAT_EVERY_TICKS, 1f);
                if (clock % 20 == 0)
                    Circuit.scorch(circuit, level);
            }
            if (circuitBuiltIn && !Circuit.of(circuit).live())
                return; // a host that thinks through its built-in circuit does not run without a live one
        }
        ensureRuntime();
        if (runtime == null && jobs.isEmpty())
            return;
        Runtime.Limits limits = limits();
        if (circuitSlot) {
            // An unsteady clock wanders: the work this tick moves by the circuit's clock jitter, less for a steadier (resonator) one.
            float rate = clockRate();
            float wobble = rate >= io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_MAX_STEPS_PER_SECOND ? 0f
                    : (level.random.nextFloat() * 2f - 1f) * io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_CLOCK_JITTER
                            * (1f - Circuit.of(circuit, level).stability());
            limits = new Runtime.Limits(Math.max(1, Math.round(limits.opsPerTick() * (1f + wobble))), limits.memory());
        }
        // the tick's work is divided evenly among the programs running
        int running = (running() ? 1 : 0) + (int) jobs.stream().filter(j -> !j.rt.finished()).count();
        limits = new Runtime.Limits(Math.max(1, limits.opsPerTick() / Math.max(1, running)), limits.memory());
        if (runtime != null) {
            runtime.limits(limits);
            if (locals != null)
                runtime.readingsChanged(); // a body's channels are not published: its conditions look every tick
            runtime.tick();
        }
        tickJobs(limits);
        setChanged();
    }

    // --- background programs (the Computer's shell) ----------------------------------------------

    /** One program a shell started beside the card's (a Computer has none): its own runtime and host (links, history), its own task. */
    public static final class Job {
        public final int id;
        public final String name;
        final Runtime rt;
        final FeedtapeHost host;
        /** Printed lines nobody has taken yet. */
        final java.util.ArrayList<String> out = new java.util.ArrayList<>();
        boolean reported;

        Job(int id, String name, Runtime rt, FeedtapeHost host) {
            this.id = id;
            this.name = name;
            this.rt = rt;
            this.host = host;
        }

        public boolean finished() {
            return rt.finished();
        }

        @Nullable
        public Runtime.Line stopReason() {
            return rt.stopReason();
        }
    }

    private final List<Job> jobs = new java.util.ArrayList<>();
    private int nextJob = 1;
    private java.util.function.Consumer<net.minecraft.network.chat.Component> jobSay = c -> { };

    /** Told each line a background program prints and why one stopped; the Computer puts them in its Terminal. */
    public void jobSay(java.util.function.Consumer<net.minecraft.network.chat.Component> sink) {
        this.jobSay = sink;
    }

    public List<Job> jobs() {
        return jobs;
    }

    /** The job numbered {@code id}, or the first one when {@code id} is 0 or none has that number; null when there is no job. */
    @Nullable
    public Job jobOrFirst(int id) {
        for (Job j : jobs)
            if (j.id == id)
                return j;
        return id <= 0 && !jobs.isEmpty() ? jobs.get(0) : null;
    }

    /** The top-level variables of a job and their values as text; for a monitor. */
    public Map<String, String> jobGlobals(int id) {
        Job j = jobOrFirst(id);
        return j == null ? Map.of() : j.rt.globals();
    }

    /** A job's messages: its {@code print} lines and why it stopped. */
    public List<Runtime.Line> jobLines(int id) {
        Job j = jobOrFirst(id);
        return j == null ? List.of() : j.rt.lines();
    }

    /** Programs running: the slot's and the jobs'. */
    public int programsRunning() {
        return (running() ? 1 : 0) + (int) jobs.stream().filter(j -> !j.rt.finished()).count();
    }

    /** The result of {@link #startJob}: the job, or a lang key tail (under {@code gui.feedback.stash.err.}) saying why not. */
    public record Started(@Nullable Job job, @Nullable String error) {
    }

    /** Starts {@code source} as a job with {@code args} as its {@code argv}; every slot taken, a program that does not compile or is too big for this host fail. */
    public Started startJob(String name, String source, List<String> args) {
        jobs.removeIf(j -> j.finished() && j.reported);
        if (source.isEmpty())
            return new Started(null, "not_program");
        if (programsRunning() >= ControlTuning.PROGRAM_SLOTS)
            return new Started(null, "busy");
        if (library == null)
            library = gatherLibrary();
        Program p = Compiler.compile(source, new Compiler.Limits(programSize(), libraryRack() != null), library);
        if (!p.runnable())
            return new Started(null, "refused");
        FeedtapeHost h = new FeedtapeHost(this);
        Runtime rt = new Runtime(p, h, limits());
        h.own = rt;
        rt.args(args);
        Job job = new Job(nextJob++, name, rt, h);
        rt.printSink(text -> {
            for (String l : text.split("\n", -1))
                job.out.add(l);
        });
        jobs.add(job);
        return new Started(job, null);
    }

    /** Runs a job on its own, ahead of the clock, for up to {@code ticks} ticks or until it finishes: a shell waiting on a program in the foreground. */
    public void runJobNow(Job job, int ticks) {
        Runtime.Limits share = limits();
        for (int i = 0; i < ticks && !job.rt.finished(); i++) {
            job.host.skew++;
            job.rt.limits(share);
            job.rt.readingsChanged();
            job.rt.tick();
        }
    }

    /** The lines the job printed since last asked, taken out of it. */
    public List<String> takeOutput(Job job) {
        List<String> out = new java.util.ArrayList<>(job.out);
        job.out.clear();
        return out;
    }

    /** Ends a job; false if there is none by that number. */
    public boolean stopJob(int id) {
        for (Job j : jobs)
            if (j.id == id) {
                j.host.reset();
                jobs.remove(j);
                return true;
            }
        return false;
    }

    private void tickJobs(Runtime.Limits share) {
        for (Job j : new java.util.ArrayList<>(jobs)) {
            if (!j.rt.finished()) {
                j.rt.limits(share);
                if (locals != null)
                    j.rt.readingsChanged();
                j.rt.tick();
            }
            for (String l : takeOutput(j))
                jobSay.accept(net.minecraft.network.chat.Component.literal("[" + j.id + "] " + l));
            if (j.rt.finished() && !j.reported) {
                j.reported = true;
                j.host.reset();
                var why = j.rt.stopReason();
                jobSay.accept(why == null
                        ? net.minecraft.network.chat.Component.translatable("gui.feedback.stash.job_done", j.id, j.name)
                        : net.minecraft.network.chat.Component.translatable("gui.feedback.stash.job_stopped", j.id, j.name,
                                net.minecraft.network.chat.Component.translatable(io.github.soundgoodizerfan.feedback.control.feedtape.Diag.PREFIX + why.key(), why.text())));
            }
        }
        jobs.removeIf(j -> j.finished() && j.reported);
    }

    /** A circuit whose lattice does not hold unpowered forgets the program's state after a long dark. */
    private boolean forgetsUnpowered() {
        Circuit c = Circuit.of(circuit);
        return c.memory() > 0 && !c.line().holds();
    }

    /** Compiles the medium's program when it changed, and starts it (resuming saved state after a load). */
    private void ensureRuntime() {
        String source = card.getOrDefault(FDataComponents.PROGRAM.get(), "");
        if (library == null) {
            library = gatherLibrary();
            if (program != null && !library.equals(compiledLibrary)) {
                // A library function changed under the program: it starts afresh (spec §12).
                program = null;
                pendingRun = null;
                dropRuntime();
            }
        }
        if (program == null || !source.equals(programSource)) {
            programSource = source;
            compiledLibrary = library;
            program = source.isEmpty() ? null
                    : Compiler.compile(source, new Compiler.Limits(programSize(), libraryRack() != null), library);
            dropRuntime();
        }
        if (runtime != null || program == null || !program.runnable())
            return;
        runtime = new Runtime(program, feedtape, limits());
        if (pendingRun != null) {
            try {
                runtime.load(new java.io.DataInputStream(new java.io.ByteArrayInputStream(pendingRun)));
            } catch (RuntimeException ignored) {
                // A damaged save starts the program afresh.
            }
            pendingRun = null;
            feedtape.resubscribe(runtime);
        }
    }

    private void dropRuntime() {
        runtime = null;
        feedtape.reset();
    }

    /** Starts the program from its first line, its state cleared (spec §10.1: editing or restarting clears it). */
    public void restart() {
        program = null;
        pendingRun = null;
        dropRuntime();
        setChanged();
    }

    private void limitsChanged() {
        library = null;
        // Program size may have changed: compile again; the run state is kept (it is the same program).
        if (runtime != null && pendingRun == null)
            pendingRun = saveRun();
        program = null;
        dropRuntime();
        setChanged();
    }

    /** Told (key, argument) when the program switches something; the Computer's console listens. Never null. */
    java.util.function.BiConsumer<String, String> events = (key, arg) -> { };

    public void events(java.util.function.BiConsumer<String, String> events) {
        this.events = events;
    }

    // --- binding --------------------------------------------------------------------------------

    /** The data nodes this host reaches by links, as the resolver sees them; rebuilt when any link changes or every {@link #REBIND_TICKS}. */
    private List<DataRequest.Candidate> bound = List.of();
    private int boundEpoch = -1;
    private long boundAt = Long.MIN_VALUE / 2;

    private static final int REBIND_TICKS = 40;

    /** The color this host gave its link to {@code ref}, or {@link DataRequest#ANY}; kept in {@link DataLinkStore} so clients see it too. */
    public int colorOf(DataNodeRef ref) {
        return host instanceof DataNode self ? DataLinkStore.colorOf(level(), self.getNodeRef(), ref) : DataRequest.ANY;
    }

    /** Sets the link color of a node bound here ({@link DataRequest#ANY} clears it). */
    public void setColor(DataNodeRef ref, int color) {
        if (host instanceof DataNode self)
            DataLinkStore.setColor(level(), self.getNodeRef(), ref, color);
    }

    /** How many nodes may link to this host: a base, and more for each Card Rack fitted. */
    public int maxLinks() {
        return ControlTuning.CONTROLLER_BASE_LINKS + ControlTuning.CARD_RACK_LINKS * (int) count(CardRackFitting.class);
    }

    /** The nodes this host is bound to, each with its link color and what it declares. */
    public List<DataRequest.Candidate> bindings() {
        Level level = level();
        if (level == null || !(host instanceof DataNode self))
            return List.of();
        long now = level.getGameTime();
        if (boundEpoch != DataLinkStore.epoch() || now - boundAt >= REBIND_TICKS) {
            List<DataRequest.Candidate> found = new ArrayList<>();
            for (DataNode node : DataWires.reachable(self)) {
                DataNodeRef ref = node.getNodeRef();
                found.add(new DataRequest.Candidate(node, ref, colorOf(ref), node.dataSpec()));
            }
            // An instrument mounted on the host itself is bound with no wire.
            for (var mount : io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore.on(level, self.getNodePos()))
                if (found.stream().noneMatch(c -> c.ref().equals(mount.getNodeRef())))
                    found.add(new DataRequest.Candidate(mount, mount.getNodeRef(), colorOf(mount.getNodeRef()), mount.dataSpec()));
            bound = found;
            boundEpoch = DataLinkStore.epoch();
            boundAt = now;
            feedtape.rebound();
            jobs.forEach(j -> j.host.rebound());
            library = null;
        }
        return bound;
    }

    /** One channel of a linked device as the shell shows it: its unit ("-" for none) and whether the shell may write it. */
    public record DeviceChannel(String name, String unit, boolean writable) {
    }

    /** The devices linked to this host under the names its program uses, with their channels; for the shell's {@code /dev}. */
    public Map<String, List<DeviceChannel>> devices() {
        bindings();
        return feedtape.devices();
    }

    /** A channel's reading as text, quantised to its instrument; null when the device is gone or reads nothing. */
    @Nullable
    public String readDevice(String device, String channel) {
        bindings();
        return feedtape.readChannel(device, channel);
    }

    /** Writes a channel; null when done, else a lang key tail saying why not. */
    @Nullable
    public String writeDevice(String device, String channel, String value) {
        bindings();
        return feedtape.writeChannel(device, channel, value);
    }

    /** What the program calls each linked device (Feedtape spec §12); server only. */
    public Map<DataNodeRef, String> linkNames() {
        return feedtape.namesByRef();
    }

    /** This host's own node ref, or null for a host that is no data node (a robot). */
    @Nullable
    DataNodeRef selfRef() {
        return host instanceof DataNode self ? self.getNodeRef() : null;
    }

    /**
     * One node's reading of {@code signal} as a program takes it: read noise, and (on an electric host) only down a wire, no path of
     * links no reading, poor wire rounding it. NaN when nothing arrives. Also what the Computer's attached list uses.
     */
    public float readOne(DataNode node, net.minecraft.resources.ResourceLocation signal, int channel) {
        if (!node.isNodeValid())
            return Float.NaN;
        float reading = node.readSignal(signal, channel);
        // Nothing there to read (a gauge with no pressure to find, a figure too faint) is no reading, never a zero.
        if (Float.isNaN(reading))
            return Float.NaN;
        if (!Signals.isBoolean(signal))
            reading = jitter(reading);
        if (host instanceof DataNode self && !onHost(self, node)) {
            var wire = DataWires.reach(self, node);
            if (wire.isEmpty())
                return Float.NaN;
            reading = DataWires.deliver(reading, wire.get());
        }
        return reading;
    }

    private static boolean onHost(DataNode self, DataNode node) {
        return node instanceof io.github.soundgoodizerfan.feedback.fitting.mount.Mount && node.getNodePos().equals(self.getNodePos());
    }

    // --- Container (one medium slot) ----------------------------------------------------------

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return card.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return card;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = card.split(count);
        if (!result.isEmpty())
            cardChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = card;
        card = ItemStack.EMPTY;
        cardChanged();
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        card = stack;
        card.limitSize(getMaxStackSize(card));
        cardChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return card.isEmpty() && takes.test(stack) && refusalFor(stack).isEmpty();
    }

    /** A new medium is a new program: it starts from its first line. */
    private void cardChanged() {
        restart();
    }

    @Override
    public boolean stillValid(Player player) {
        return host == null || Container.stillValidBlockEntity(host, player);
    }

    @Override
    public void clearContent() {
        card = ItemStack.EMPTY;
        cardChanged();
    }

    // --- Fittable (upgrades only) -------------------------------------------------------------

    @Nullable
    @Override
    public SidedFitting getSidedFitting(Direction side) {
        return null;
    }

    @Override
    public void setSidedFitting(Direction side, @Nullable SidedFitting fitting) {
    }

    @Override
    public boolean canMount(SidedFitting fitting, Direction side) {
        return false;
    }

    @Override
    public boolean canAdd(UpgradeFitting upgrade) {
        long same = upgrades.stream().filter(u -> u.getClass() == upgrade.getClass()).count();
        if (upgrade instanceof MemoryDrumFitting)
            return same < ControlTuning.MEMORY_DRUM_MAX;
        if (upgrade instanceof CardRackFitting)
            return same < ControlTuning.CARD_RACK_MAX;
        if (upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.LibraryRackFitting)
            return same < 1;
        if (upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.EndernetFitting)
            return endernetCapable && same < 1;
        if (upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.UsbPortFitting)
            return usbCapable && same < 1;
        if (upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.ColourScreenFitting)
            return colourCapable && same < 1;
        return upgrade instanceof EscapementFitting && same < 1;
    }

    /** Refused while the inserted program would no longer fit the Card Racks left. */
    @Override
    public boolean canRemove(UpgradeFitting upgrade) {
        if (!(upgrade instanceof CardRackFitting) || program == null)
            return true;
        return program.size <= programSize() - ControlTuning.CARD_RACK_OPS;
    }

    @Override
    public List<UpgradeFitting> getUpgrades() {
        return upgrades;
    }

    @Override
    public boolean addUpgrade(UpgradeFitting upgrade) {
        boolean added = upgrades.add(upgrade);
        if (added)
            limitsChanged();
        return added;
    }

    @Override
    public void removeUpgrade(UpgradeFitting upgrade) {
        if (upgrades.remove(upgrade))
            limitsChanged();
    }

    // --- persistence --------------------------------------------------------------------------

    @Nullable
    private byte[] saveRun() {
        if (runtime == null)
            return pendingRun;
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            runtime.save(new java.io.DataOutputStream(bytes));
            return bytes.toByteArray();
        } catch (java.io.IOException e) {
            return null;
        }
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (!card.isEmpty())
            tag.put(CARD, card.save(registries, new CompoundTag()));
        if (!circuit.isEmpty())
            tag.put(CIRCUIT, circuit.save(registries, new CompoundTag()));
        tag.putLong(CLOCK, clock);
        byte[] run = saveRun();
        if (run != null)
            tag.putByteArray(RUN, run);
        tag.putInt(DRUMS, (int) count(MemoryDrumFitting.class));
        tag.putInt(RACKS, (int) count(CardRackFitting.class));
        tag.putBoolean(ESCAPEMENT, count(EscapementFitting.class) > 0);
        var rack = libraryRack();
        if (rack != null) {
            net.minecraft.nbt.ListTag cards = new net.minecraft.nbt.ListTag();
            rack.cards().forEach(c -> cards.add(c.save(registries, new CompoundTag())));
            tag.put(LIBRARY, cards);
        }
        tag.putBoolean(USB_PORT, usbPort());
        tag.putBoolean(COLOUR_SCREEN, colourScreen());
        java.util.UUID pair = endernetPair();
        if (pair != null) {
            tag.putUUID(ENDERNET, pair);
            tag.putInt(ENDERNET + "Channel", tunedChannel);
            tag.putInt(ENDERNET + "Address", tunedAddress);
        }
    }

    /** The stacks a saved core holds: its card, its circuit and its library's cards. */
    public static java.util.List<ItemStack> stored(CompoundTag tag, HolderLookup.Provider registries) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        out.add(ItemStack.parseOptional(registries, tag.getCompound(CARD)));
        out.add(ItemStack.parseOptional(registries, tag.getCompound(CIRCUIT)));
        for (net.minecraft.nbt.Tag t : tag.getList(LIBRARY, net.minecraft.nbt.Tag.TAG_COMPOUND))
            out.add(ItemStack.parseOptional(registries, (CompoundTag) t));
        return out;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        card = tag.contains(CARD)
                ? ItemStack.parse(registries, tag.getCompound(CARD)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        circuit = tag.contains(CIRCUIT)
                ? ItemStack.parse(registries, tag.getCompound(CIRCUIT)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        clock = tag.getLong(CLOCK);
        boundEpoch = -1;
        upgrades.clear();
        for (int i = 0; i < Math.min(tag.getInt(DRUMS), ControlTuning.MEMORY_DRUM_MAX); i++)
            upgrades.add(new MemoryDrumFitting());
        for (int i = 0; i < Math.min(tag.getInt(RACKS), ControlTuning.CARD_RACK_MAX); i++)
            upgrades.add(new CardRackFitting());
        if (tag.getBoolean(ESCAPEMENT))
            upgrades.add(new EscapementFitting());
        if (tag.contains(LIBRARY)) {
            var rack = new io.github.soundgoodizerfan.feedback.fitting.upgrade.LibraryRackFitting();
            for (net.minecraft.nbt.Tag t : tag.getList(LIBRARY, net.minecraft.nbt.Tag.TAG_COMPOUND))
                ItemStack.parse(registries, t).ifPresent(rack.cards()::add);
            upgrades.add(rack);
        }
        library = null;
        if (colourCapable && tag.getBoolean(COLOUR_SCREEN))
            upgrades.add(new io.github.soundgoodizerfan.feedback.fitting.upgrade.ColourScreenFitting());
        if (usbCapable && tag.getBoolean(USB_PORT))
            upgrades.add(new io.github.soundgoodizerfan.feedback.fitting.upgrade.UsbPortFitting());
        if (endernetCapable && tag.hasUUID(ENDERNET)) {
            upgrades.add(new io.github.soundgoodizerfan.feedback.fitting.upgrade.EndernetFitting(tag.getUUID(ENDERNET)));
            tunedChannel = Math.max(1, tag.getInt(ENDERNET + "Channel"));
            tunedAddress = Math.max(0, Math.min(ControlTuning.ENDERNET_ADDRESS_MAX, tag.getInt(ENDERNET + "Address")));
        }
        program = null;
        dropRuntime();
        pendingRun = tag.contains(RUN) ? tag.getByteArray(RUN) : null;
    }

    /** Whether the program's running state is a step the host's player sees as running (for a lamp or a screen). */
    public boolean running() {
        return runtime != null && !runtime.stopped();
    }
}
