// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.vessel;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Contents;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.hazard.Vapour;
import io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.geology.CrudeGrade;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.fitting.SidedFitting;
import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.CrucibleLidFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.RefractoryLiningFitting;
import io.github.soundgoodizerfan.feedback.process.AlloyMix;
import io.github.soundgoodizerfan.feedback.process.Failure;
import io.github.soundgoodizerfan.feedback.process.MoltenVessel;
import io.github.soundgoodizerfan.feedback.process.PhaseChange;
import io.github.soundgoodizerfan.feedback.process.ProcessRun;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.Mixture;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The thermal vessel: everything that carries heat and holds things, once. A furnace, a kiln, a crucible and anything built like them
 * are this class with their own stats and their own way of being heated; none of them is "the one that melts metal". A vessel melts
 * metal because it carries heat and has a tank, so every vessel does, however well.
 *
 * <p>Here: temperature and its rate of change, the held items' thermal process (the band, the hold, the melt, the ruin, an atmosphere),
 * the fluid tank over an {@link AlloyMix} ledger (what a melt pours into, so metals alloy in any vessel), the boil-off of anything liquid
 * the phase rows boil, sensors and upgrades, and their persistence. A subclass says which stacks are the process's
 * ({@link #processSlots}), whether the air is shut out ({@link #airlessRun}), what its vapour does ({@link #vent}), and how it is
 * heated (its own tick, calling {@link #runProcess} and {@link #boilOff}).
 *
 * <p>The tank is a view of the ledger only while a melt is in it. A vessel's tank may hold a foreign fluid too (a crude, a gas for an
 * atmosphere); a melt then stays solid rather than mixing into it.
 */
public abstract class ThermalVesselCore extends io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity implements ThermalBody, MoltenVessel, Fittable, io.github.soundgoodizerfan.feedback.process.CookingHolder {

    /** What a Cook Probe reads: the charge, unless the vessel is shut (a crucible under a shut lid). */
    @Override
    public List<ItemStack> cookingPieces() {
        return this instanceof io.github.soundgoodizerfan.feedback.machine.crucible.ChargeVessel cv && cv.isClosed() ? List.of() : processSlots();
    }

    /** One slot per face, a sensor or an adapter, never both. Indexed by {@link Direction#get3DDataValue()}. */
    protected final SidedFitting[] fittings = new SidedFitting[Direction.values().length];
    /** At most one of each kind; the only concrete one so far is a {@link RefractoryLiningFitting}. */
    protected final List<UpgradeFitting> upgrades = new ArrayList<>();

    protected final io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank tank =
            new io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank(tankCapacity(), this::tankTakes, this::sync);
    /** Every fluid poured in as a melt, by amount; {@link AlloyMix#resolve} is what the tank shows and a mold can drain. */
    protected final AlloyMix alloy = new AlloyMix();
    private boolean ledgerOwned;

    /** Held as a primitive and wrapped at the accessor: a {@link Tu} field would outlive its method and could not be scalar-replaced. */
    protected float temperature = ThermalTuning.AMBIENT_TU.value();
    /** How fast it moved last tick. A process may care about that as well as how hot it got. */
    protected float lastDelta;
    /**
     * Heat (Tu) a melt still has to take out of the vessel: the latent heat is drawn a share a tick instead of in one step.
     * shortcut: not saved, a reload forgets what was owed; save it if a melt's cooling ever has to survive an unload.
     */
    private float meltDebt;
    /** Whether the run finishing now was a villager's load ({@link VillagerLoad}): set just before its product is placed. */
    private boolean villagers;
    private float temperatureLastTick = Float.NaN;
    protected float currentTpu;
    /** Progress of each held stack's own one-input row (cooking, a single melt), alongside the whole contents' {@link #currentTpu}. */
    private float[] slotTpu = new float[0];
    /** What {@link #currentTpu} is progress towards; a different match starts from zero. Null after a load. */
    @Nullable
    protected ThermalProcess currentProcess;
    private float boilOwed;

    protected ThermalVesselCore(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        tank.setBlender(this::blendIons);
    }

    // --- what a subclass says -------------------------------------------------------------------

    /** The stacks the thermal process works on, in order; results are placed back into them. */
    protected abstract List<ItemStack> processSlots();

    /** Whether the vessel hides its glow (insulation round it); a vessel with a wall of its own overrides this. */
    protected boolean darkened() {
        return false;
    }

    /**
     * A vessel hot enough glows, empty or full, (spec incandescence): the band of its temperature sets a real block light level, moved only
     * when the band changes. Call at the end of a tick, after any state change of its own.
     */
    protected void glow() {
        if (level == null)
            return;
        io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.apply(this,
                !darkened() ? io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.light(temperature) : 0);
    }

    /**
     * How fast the rabble turns, in RPM: zero for a vessel with none. A row that names a rabble band only advances while this is inside
     * it, so such a row runs in a vessel with a shaft and nowhere else.
     */
    protected float rabbleRpm() {
        return 0f;
    }

    /**
     * Whether the process is held with no air to react with: a sealed chamber with no air blowing in (charcoal, sintering), or a vessel
     * standing where there is no oxygen at all (the Gap, the End's thin air), where nothing grows oxide scale and fine metal does not burn off.
     */
    protected boolean airlessRun() {
        return noOxygenHere();
    }

    /**
     * How many pieces of the slot's stack one finished hold converts. One by default: a vessel works through a stack a piece at a time.
     * A chamber that is heated through the whole charge at once (the coke oven) answers the whole stack, and mass slows its heating.
     */
    protected int batchSize(ThermalProcess process, ItemStack held) {
        return 1;
    }

    /** Whether the air where the vessel stands holds no oxygen (hard vacuum). */
    protected boolean noOxygenHere() {
        return level != null && (!io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable.oxygen(level)
                || io.github.soundgoodizerfan.feedback.core.hazard.Shroud.covers(level, worldPosition));
    }

    /** The tank's size, in mB. Read while the base is constructed, so it names a constant and no field. */
    protected int tankCapacity() {
        return VesselTuning.VESSEL_TANK_CAPACITY_MB;
    }

    /** Whether the tank takes this fluid at all (a boiler takes water); every fluid by default. */
    protected boolean tankTakes(FluidStack stack) {
        return true;
    }

    private float chargeLoad;
    /** Game time {@link #chargeLoad} was worked out at; -1 for never (not {@code Long.MIN_VALUE}: taking that from the time overflows). */
    private long chargeLoadAt = -1L;

    /**
     * Work to warm everything the vessel holds by one Tu: each held stack and each fluid in the tank, as {@link Contents#mass} weighs it.
     * Added to the body's own thermal mass, so a full crucible is slower to heat than an empty one. Recomputed every
     * {@code CHARGE_LOAD_INTERVAL} ticks.
     */
    protected final float chargeWorkPerTu() {
        long now = level == null ? 0 : level.getGameTime();
        if (chargeLoadAt >= 0L && now >= chargeLoadAt && now - chargeLoadAt < CHARGE_LOAD_INTERVAL)
            return chargeLoad;
        float total = 0f;
        for (ItemStack stack : processSlots())
            total += Contents.mass(stack).workPerTu();
        if (alloy.amount() > 0) {
            for (var part : alloy.content().entrySet())
                total += Contents.mass(new FluidStack(part.getKey(), part.getValue())).workPerTu();
        } else
            total += Contents.mass(tank.getFluid()).workPerTu();
        chargeLoad = total;
        chargeLoadAt = now;
        return total;
    }

    private static final int CHARGE_LOAD_INTERVAL = 10;

    /** What each slot's stack weighed thermally when the last run ended: anything over it was loaded from outside since. Not saved: a reload starts even. */
    private float[] slotLoad = new float[0];

    /**
     * What was laid in since the last run takes its heat from the vessel (or gives it, if hotter): they meet at their mean by thermal mass.
     * A new stack comes at the heat {@link #soakStart} read off it; pieces added to a stack already here carry no stamp, so they come at the room's.
     */
    private void admitCharge(List<ItemStack> contents) {
        if (level == null || slotLoad.length != contents.size())
            return;
        float work = 0f;
        for (int slot = 0; slot < slotLoad.length; slot++) {
            float added = Contents.mass(contents.get(slot)).workPerTu() - slotLoad[slot];
            if (added > 0f)
                work += added * ((slotLoad[slot] <= 0f && slot < soakFrom.length ? soakFrom[slot] : AmbientTable.at(level).value()) - temperature);
        }
        if (work == 0f)
            return;
        // The new pieces count in the mass they settle against, so it is weighed afresh.
        chargeLoadAt = -1L;
        float before = temperature;
        temperature += work / Math.max(1f, getThermalMass().workPerTu());
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("Charge laid in vessel at {}: {} to {} Tu", worldPosition, before, temperature);
    }

    private void noteLoads(List<ItemStack> contents) {
        if (slotLoad.length != contents.size())
            slotLoad = new float[contents.size()];
        for (int slot = 0; slot < slotLoad.length; slot++)
            slotLoad[slot] = Contents.mass(contents.get(slot)).workPerTu();
    }

    /** What melting {@code mB} of {@code first}'s material takes out of the vessel, in Work: its latent heat of fusion at {@link VesselTuning#FUSION_LATENT_SCALE}. */
    private float fusionWork(ItemStack first, int mB) {
        return io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(first).map(l ->
                l.material().thermal().latentHeatFusion().map(h -> h.workPerMu()).orElse(0f)
                        * mB * l.material().density().muPerMb() * VesselTuning.FUSION_LATENT_SCALE).orElse(0f);
    }

    /** What melting {@code mB} of {@code first} takes out of the vessel, in Tu of this vessel. */
    private float fusionCost(ItemStack first, int mB) {
        return fusionWork(first, mB) / Math.max(1f, getThermalMass().workPerTu());
    }

    /** How many mB of {@code cut} to boil this tick, given the share-of-the-tank figure {@code wanted}; a boiler spends the heat it has instead. */
    protected int boilAmount(PhaseChange cut, float wanted) {
        return (int) wanted;
    }

    /** What boiling {@code mB} of {@code cut} takes out of the vessel, in Work: paid by {@link Contents#pay}, as every phase change is. */
    protected float boilWork(PhaseChange cut, int mB) {
        return mB * cut.latent();
    }

    /** How much smoke the vessel gives a cooking food (a smoker's); none by default. */
    protected float smoke() {
        return 0f;
    }

    /** What each held piece did on the last run, for the readouts. */
    private ProcessState[] states = new ProcessState[0];

    /** A melting hold that wants latent heat this tick: settled together once every slot has asked, so the fire's heat is shared. */
    private record Claim(ThermalProcess process, List<ItemStack> contents, int slot, float suitability, float wanted) {
    }

    private final List<Claim> claims = new ArrayList<>();

    /** What the piece in {@code slot} is doing. */
    public ProcessState slotState(int slot) {
        return slot < 0 || slot >= states.length || states[slot] == null ? ProcessState.IDLE : states[slot];
    }

    /** Marks a slot, or every slot a whole-contents row uses (slot -1). */
    private void mark(ThermalProcess process, int slot, ProcessState state) {
        if (slot >= 0) {
            if (slot < states.length)
                states[slot] = state;
            return;
        }
        int[] used = ThermalProcessTable.match(process.inputs(), processSlots());
        if (used != null)
            for (int u : used)
                if (u < states.length)
                    states[u] = state;
    }

    private float[] soakFrom = new float[0];
    private long[] soakAt = new long[0];

    private void soakSized(int n) {
        if (soakFrom.length < n) {
            soakFrom = java.util.Arrays.copyOf(soakFrom, n);
            soakAt = java.util.Arrays.copyOf(soakAt, n);
        }
    }

    /** Remember what a piece laid in this slot is at right now, then drop its stale stamp so it stacks like an unheated one. */
    protected final void soakStart(int slot, ItemStack stack) {
        if (level == null || slot < 0 || stack.isEmpty())
            return;
        // A click that adds to a stack hands back the same stack, grown: what was here already keeps its heat, admitCharge warms the rest.
        List<ItemStack> held = processSlots();
        if (slot < held.size() && held.get(slot) == stack)
            return;
        soakSized(slot + 1);
        soakFrom[slot] = ItemHeat.get(stack, level).value();
        soakAt[slot] = level.getGameTime();
        // All of it is new to the vessel, whatever the slot held before.
        if (slot < slotLoad.length)
            slotLoad[slot] = 0f;
        ItemHeat.enter(stack, level);
    }

    /** What the item in a slot is at: the vessel's temperature, less the part of the gap it has not yet soaked up since it was laid in. */
    @Override
    public Tu slotTemperature(int slot) {
        if (level == null || slot < 0 || slot >= soakFrom.length)
            return new Tu(temperature);
        float dt = Math.max(0L, level.getGameTime() - soakAt[slot]);
        // A heavy piece takes longer to come to the vessel's heat: the share closed a tick is the vessel's grip over the piece's own mass.
        List<ItemStack> held = processSlots();
        float piece = slot < held.size() ? Contents.mass(held.get(slot)).workPerTu() : 0f;
        float rate = piece <= 0f ? VesselTuning.CRUCIBLE_SOAK_PER_TICK
                : Math.min(1f, VesselTuning.CRUCIBLE_SOAK_PER_TICK * VesselTuning.CRUCIBLE_SOAK_REF_MASS.workPerTu() / piece);
        return new Tu(temperature + (soakFrom[slot] - temperature) * (float) Math.exp(-rate * dt));
    }

    /** One held stack for a readout: its name, what it is at, and what it is doing. */
    public record Held(net.minecraft.network.chat.Component name, Tu temperature, ProcessState state) {
    }

    public List<Held> heldReadings() {
        List<Held> out = new java.util.ArrayList<>();
        List<ItemStack> held = processSlots();
        for (int i = 0; i < held.size(); i++)
            if (!held.get(i).isEmpty())
                out.add(new Held(held.get(i).getHoverName(), slotTemperature(i), slotState(i)));
        return out;
    }

    /** Whether the slot's hold has begun: a piece added to a slot already part-way through its hold would ride its progress. */
    protected final boolean started(int slot) {
        return slot >= 0 && slot < slotTpu.length && slotTpu[slot] > 0f;
    }

    /** A slot's progress belongs to what was in it, not to whatever arrives next. */
    protected final void resetSlot(int slot) {
        if (slot >= 0 && slot < slotTpu.length)
            slotTpu[slot] = 0f;
    }

    /** Where {@code mB} of {@code change}'s vapour goes when a liquid boils: out of the open top by default. */
    protected void vent(PhaseChange change, int mB, float at) {
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, 1, 0.15, 0.05, 0.15, 0.02);
            if (server.getGameTime() % 10 == 0)
                server.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.2f, 1.6f);
        }
    }

    // --- thermal ----------------------------------------------------------------------------------

    @Override
    public Tu getTemperature() {
        return new Tu(temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        temperature = tu.value();
    }

    /** How fast the body warmed over the last tick, in Tu a second; negative while it cools. */
    public float warmingPerSecond() {
        return lastDelta * 20f;
    }

    /**
     * The rate is the temperature's actual change since last tick, not {@code Heat.tick}'s own figure: a heat exchanger moves heat in
     * its own tick, and that cooling has to count toward the rate limit and toward a cooling-only process like any other.
     */
    protected void measureDelta() {
        if (meltDebt > 0f) {
            // The debt is Work; it is drawn over the next ticks in steps of a Tu or a share of what is left, never below the room.
            float mass = Math.max(1f, getThermalMass().workPerTu());
            float owedTu = meltDebt / mass;
            float step = Math.min(owedTu, Math.max(VesselTuning.MELT_DRAW_MIN_TU, owedTu * VesselTuning.MELT_DRAW_SHARE));
            float drop = Math.min(step, Math.max(0f, temperature - AmbientTable.at(level, worldPosition).value()));
            Contents.pay(this, drop * mass);
            meltDebt -= step * mass;
        }
        lastDelta = Float.isNaN(temperatureLastTick) ? 0f : temperature - temperatureLastTick;
        temperatureLastTick = temperature;
    }

    // --- the tank -------------------------------------------------------------------------------

    /**
     * A solution (or stock acid, base, brine) poured onto a different one is summed into one: the ledgers add, the ion grid settles,
     * the liquid left stays in the tank, a gas goes up as a fume and a solid falls out above the vessel. Not for a vessel holding a melt.
     */
    private int blendIons(io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank into, FluidStack incoming, boolean execute) {
        var table = io.github.soundgoodizerfan.feedback.process.IonTable.get();
        FluidStack held = into.getFluid();
        if (level == null || alloy.amount() > 0 || !table.isIonic(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(held.getFluid()))
                || !table.isIonic(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(incoming.getFluid())))
            return -1;
        int take = Math.min(incoming.getAmount(), into.getCapacity() - held.getAmount());
        if (take <= 0 || !execute)
            return Math.max(take, 0);
        float tu = io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.merge(into.temperature().value(), held.getAmount(),
                io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.of(incoming).value(), take);
        settleIons(java.util.List.of(held.copy(), io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.bare(incoming).copyWithAmount(take)), tu, true);
        return take;
    }

    /** Once a second a hot solution boils down: water leaves as steam, what no longer stays dissolved crystallises out above the vessel. */
    protected void boilDownIons() {
        if (level == null || level.isClientSide || level.getGameTime() % 20 != 0 || alloy.amount() > 0 || tank.isEmpty()
                || temperature < io.github.soundgoodizerfan.feedback.process.IonGrid.BOIL_TU
                || !net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(tank.getFluid().getFluid()).equals(io.github.soundgoodizerfan.feedback.process.IonMixing.SOLUTION))
            return;
        settleIons(java.util.List.of(tank.getFluid().copy()), tank.temperature().value(), false);
    }

    private void settleIons(java.util.List<FluidStack> held, float tu, boolean always) {
        var plan = always ? io.github.soundgoodizerfan.feedback.process.IonMixing.merge(held, tu)
                : io.github.soundgoodizerfan.feedback.process.IonMixing.mix(held, tu);
        if (plan.isEmpty())
            return;
        java.util.List<FluidStack> fluids = new ArrayList<>(plan.get().fluids());
        // The liquid left is the last one the plan lists; every other fluid is a gas or a spill that goes up.
        FluidStack liquid = fluids.isEmpty() ? FluidStack.EMPTY : fluids.remove(fluids.size() - 1);
        tank.replace(liquid, tu);
        for (FluidStack lost : fluids)
            io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud.vent(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), lost);
        for (net.minecraft.world.item.ItemStack solid : plan.get().items())
            net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), solid);
    }

    @Override
    public FluidTank getTank() {
        return tank;
    }

    /** Keeps the ledger in step with what a mold just took out of the tank. */
    @Override
    public void onDrained(FluidStack drained) {
        alloy.remove(drained.getFluid(), drained.getAmount(), freeFall());
        refreshTank();
    }

    /** The settled layers of the melt, bottom first; empty unless it stands in two or more. A layer no row names is an empty fluid with an amount of 1 or more. */
    public java.util.List<io.github.soundgoodizerfan.feedback.process.AlloyMix.Layer> meltLayers() {
        var layers = alloy.layers(freeFall());
        return layers.size() > 1 ? layers : java.util.List.of();
    }

    /** What an outlet {@code at} mB up the tank would take from a layered melt, up to {@code max}, at the melt's heat. */
    public FluidStack meltAt(int at, int max) {
        FluidStack layer = alloy.at(at, freeFall());
        return layer.isEmpty() ? layer
                : io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.stamp(layer.copyWithAmount(Math.min(max, layer.getAmount())), tank.temperature().value());
    }

    /** Millibuckets the ledger can still take. */
    public int freeSpace() {
        return tank.getCapacity() - alloy.amount();
    }

    /** Whether a melt can pour in: the tank is empty or already the ledger's, not a foreign fluid. */
    protected boolean takesMelt() {
        return alloy.amount() > 0 || tank.isEmpty();
    }

    @Override
    public int addMolten(FluidStack stack) {
        if (!takesMelt())
            return 0;
        int amount = Math.min(stack.getAmount(), tank.getCapacity() - alloy.amount());
        if (amount > 0)
            onPour(stack.getFluid(), pourTemperature(stack.getFluid()));
        alloy.add(stack.getFluid(), amount);
        refreshTank();
        return amount;
    }

    /**
     * The temperature a molten metal pours at: its metal's melting point (a melt is poured as it melts), 0 for a fluid that is not a
     * {@code molten_<metal>} or whose metal has none.
     */
    private static float pourTemperature(net.minecraft.world.level.material.Fluid fluid) {
        var id = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid);
        if (!id.getPath().startsWith("molten_"))
            return 0f;
        var metal = MaterialTable.get().materials().get(id.withPath(id.getPath().substring("molten_".length())));
        return metal == null ? 0f : metal.thermal().meltingPoint().map(t -> t.value()).orElse(0f);
    }

    /**
     * A melt is about to pour in at {@code pourTu}. A vessel with a wall of a rated material (glass, ceramic) overrides this to take the thermal
     * shock of the jump between that and its own temperature; the default takes none.
     */
    protected void onPour(net.minecraft.world.level.material.Fluid fluid, float pourTu) {
    }

    /** Whether nothing sinks here: the vessel stands in the Gap. */
    protected boolean freeFall() {
        return level != null && level.dimension().equals(io.github.soundgoodizerfan.feedback.space.SpaceTravel.GAP);
    }

    /** The tank shows what the ledger resolves to; a vessel whose ledger is empty leaves a foreign fluid in the tank alone. */
    protected void refreshTank() {
        if (alloy.amount() > 0) {
            tank.setFluid(alloy.top(freeFall()));
            ledgerOwned = true;
        } else if (ledgerOwned) {
            tank.setFluid(FluidStack.EMPTY);
            ledgerOwned = false;
        }
    }

    /** Every molten fluid held: the ledger's metals, else what the tank shows. */
    public java.util.Set<net.minecraft.world.level.material.Fluid> moltenFluids() {
        if (alloy.amount() > 0)
            return alloy.content().keySet();
        FluidStack shown = tank.getFluid();
        return shown.isEmpty() ? java.util.Set.of() : java.util.Set.of(shown.getFluid());
    }

    /** Whether the tank's contents are the ledger's. */
    protected boolean ledgerHeld() {
        return alloy.amount() > 0;
    }

    // --- the process ----------------------------------------------------------------------------

    /**
     * Runs everything held: the one row the whole contents satisfy (a steel needing two inputs), then each stack the row does not use on its
     * own, in parallel: a food through its cook, char and dry ladder, any other as the one-input row it takes (an authored row, or a cooking
     * recipe as a row). Returns the whole-contents row, if any.
     */
    protected final Optional<ThermalProcess> runProcess() {
        List<ItemStack> contents = processSlots();
        if (slotTpu.length != contents.size())
            slotTpu = new float[contents.size()];
        states = new ProcessState[contents.size()];
        claims.clear();
        admitCharge(contents);
        // An empty vessel has nothing to match and nothing to run; most vessels in the world sit empty, and each would otherwise search every row every tick.
        if (contents.stream().allMatch(ItemStack::isEmpty)) {
            currentTpu = 0f;
            currentProcess = null;
            java.util.Arrays.fill(slotTpu, 0f);
            noteLoads(contents);
            return Optional.empty();
        }
        Optional<ThermalProcess> maybe = ThermalProcessTable.get().find(contents, airlessRun());
        int[] used = null;
        if (maybe.isEmpty()) {
            currentTpu = 0f;
            currentProcess = null;
        } else {
            ThermalProcess process = maybe.get();
            if (currentProcess != null && !currentProcess.equals(process))
                currentTpu = 0f;
            currentProcess = process;
            used = ThermalProcessTable.match(process.inputs(), contents);
            // A row of one input is its slot's own work, on the slot's own timer: which slot the match lands on changes as others empty.
            if (used != null && used.length == 1) {
                currentTpu = 0f;
                advance(process, contents.subList(used[0], used[0] + 1), used[0]);
            } else
                advance(process, contents, -1);
        }
        for (int slot = 0; slot < contents.size() && level != null; slot++) {
            boolean taken = false;
            if (used != null)
                for (int u : used)
                    taken |= u == slot;
            if (!taken)
                runSlot(contents, slot);
        }
        settleClaims();
        noteLoads(contents);
        return maybe;
    }

    /**
     * Shares the heat above each melt's melting point among every melting hold, in proportion to what each asks. The highest-melting
     * hold is served first, since it has the least heat to draw on; holds of one melting point get the same fraction of their ask.
     */
    private void settleClaims() {
        claims.sort(java.util.Comparator.comparingDouble((Claim c) -> c.process().minTemperature().value()).reversed());
        float asked = 0f;
        for (Claim c : claims)
            asked += c.wanted();
        for (Claim c : claims) {
            float headroom = Math.max(0f, temperature - c.process().minTemperature().value() - VesselTuning.MELT_PLATEAU_TU);
            float share = asked > 0f ? Math.min(1f, headroom / asked) : 0f;
            asked -= c.wanted();
            // At the plateau the melt waits (no progress, no decay) until the fire lifts the vessel again.
            if (share <= 0f) {
                mark(c.process(), c.slot(), ProcessState.NEEDS_HEAT);
                continue;
            }
            temperature -= c.wanted() * share;
            hold(c.process(), c.contents(), c.slot(), c.suitability() * share);
        }
        claims.clear();
    }

    private void runSlot(List<ItemStack> contents, int slot) {
        ItemStack input = contents.get(slot);
        if (input.isEmpty()) {
            slotTpu[slot] = 0f;
            return;
        }
        // A fine combustible dust in an open vessel past its ignition point flashes: the stack is gone and the air above it catches.
        if (io.github.soundgoodizerfan.feedback.process.DustHazard.ignites(input, temperature, airlessRun())) {
            input.setCount(0);
            contents.set(slot, ItemStack.EMPTY);
            net.minecraft.core.BlockPos above = worldPosition.above();
            if (level.getBlockState(above).isAir())
                level.setBlockAndUpdate(above, net.minecraft.world.level.block.BaseFireBlock.getState(level, above));
            sync();
            return;
        }
        // A coat that is not a metal burns off a piece in an open vessel past its oxidation temperature.
        if (!airlessRun())
            io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.coatBurn(input, temperature);
        // Grit stirred into a melt: stock of a material some melt row names as dispersed joins the ledger as a suspended solid, a piece at a time.
        if (alloy.amount() > 0 && level.getGameTime() % 10 == 0 && takesMelt()
                && !io.github.soundgoodizerfan.feedback.process.MixtureTable.get().dispersed().isEmpty()) {
            var located = Material.find(MaterialTable.get().materials(), input);
            if (located.isPresent() && io.github.soundgoodizerfan.feedback.process.MixtureTable.get().dispersed().contains(located.get().id())) {
                int mb = io.github.soundgoodizerfan.feedback.registry.FormItems.volume(located.get().form());
                if (mb <= tank.getCapacity() - alloy.amount()) {
                    alloy.addSolid(located.get().id(), mb);
                    input.shrink(1);
                    cleanEmpties(contents);
                    refreshTank();
                    sync();
                    return;
                }
            }
        }
        // A plain dip (wash dirt to clay, wet wheat to dough) works on a stack sitting in the vessel the same as one held to it; a coat or imbue needs a hand. It runs before the food ladder: a bath is a deliberate act, and a food in a bath that has a dip for it is dipped, not cooked.
        var dip = ThermalProcessTable.get().findDip(tank.getFluid(), input, new Tu(temperature));
        if (dip.isPresent() && dip.get().coat().isEmpty() && (!dip.get().hasFluidResult() || takesMelt())) {
            FluidStack drawn = tank.drain(dip.get().fluid().amount(), IFluidHandler.FluidAction.EXECUTE);
            onDrained(drawn);
            input.shrink(1);
            if (dip.get().hasFluidResult())
                addMolten(dip.get().resultFluid().copy());
            else
                placeHot(dip.get().result().copy());
            cleanEmpties(contents);
            return;
        }
        // Food is a material, not a recipe: the ladder takes it past done to dried and charred (food spec 4.3).
        var food = io.github.soundgoodizerfan.feedback.process.Cooking.findCookable(level, input);
        if (food.isPresent()) {
            ItemStack cooked = io.github.soundgoodizerfan.feedback.process.CookCredit.tick(this, input, food.get(), new Tu(temperature), smoke(), "boiled");
            contents.set(slot, cooked);
            slotTpu[slot] = 0f;
            if (temperature > food.get().charTemperature().value())
                states[slot] = ProcessState.CHARRING;
            else if (io.github.soundgoodizerfan.feedback.process.Cooking.current(cooked, food.get(), level,
                    io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value()).cook() < 1f)
                states[slot] = temperature > io.github.soundgoodizerfan.feedback.core.FTuning.FOOD_COOK_TU.value()
                        ? ProcessState.COOKING : ProcessState.NEEDS_HEAT;
            // The food finished into another item (dough to bread): it stacks with a batch of that already held, if a little apart.
            if (cooked.getItem() != input.getItem()) {
                float env = io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value();
                for (int other = 0; other < contents.size(); other++)
                    if (other != slot && io.github.soundgoodizerfan.feedback.process.FoodEvents.mergeNear(contents.get(other), cooked, level, env)) {
                        contents.set(slot, ItemStack.EMPTY);
                        slotTpu[slot] = 0f;
                        break;
                    }
            }
            return;
        }
        var row = ThermalProcessTable.get().findSingle(level, input, new Tu(temperature), airlessRun());
        if (row.isEmpty()) {
            slotTpu[slot] = 0f;
            return;
        }
        advance(row.get(), contents.subList(slot, slot + 1), slot);
    }

    private float tpuOf(int slot) {
        return slot < 0 ? currentTpu : slotTpu[slot];
    }

    private void setTpu(int slot, float value) {
        if (slot < 0)
            currentTpu = value;
        else
            slotTpu[slot] = value;
    }

    private void advance(ThermalProcess process, List<ItemStack> contents, int slot) {
        Tu tu = new Tu(temperature);

        // Overrun. The vessel did not stop, so the batch kept getting hotter, so it is ruined the instant it passes the line.
        if (process.spoilsAt(tu)) {
            spoil(process, contents, slot);
            return;
        }

        // Tempering's shape: in-band is not enough, the body has to be cooling to count. A flat or rising tick pauses the hold.
        if (process.requireCooling() && lastDelta >= 0) {
            mark(process, slot, ProcessState.NEEDS_COOLING);
            return;
        }

        ProcessState working = process.hasFluidResult() ? ProcessState.MELTING : ProcessState.HEATING;
        if (process.requiredTpu() <= 0f) {
            // A melt: min_temperature is the whole requirement, in band completes it outright.
            if (process.inBand(tu)) {
                mark(process, slot, working);
                complete(process, contents, slot);
            } else
                mark(process, slot, outOfBand(process, tu));
            return;
        }

        // Outside the band, or changing too fast to trust in either direction, TPu decays rather than resetting outright.
        float inBand = process.suitability(tu);
        float suitability = ProcessRun.limited(process, inBand, lastDelta);
        ProcessState state = inBand <= 0f ? outOfBand(process, tu) : suitability <= 0f ? ProcessState.TOO_FAST : working;
        // A charge that wants stirring crusts when the rabble stalls or races: nothing advances, and the hold decays.
        if (process.rabble().isPresent() && !process.rabble().get().holds(rabbleRpm())) {
            if (suitability > 0f)
                state = ProcessState.NEEDS_STIRRING;
            suitability = 0f;
        }
        mark(process, slot, state);
        float required = process.requiredFor(contents);
        // A melting piece takes its latent heat from the vessel as its hold climbs: it asks here and is paid in settleClaims.
        // It asks for no more than the hold has left, so a piece pays its latent heat once.
        float step = Math.min(suitability, required - tpuOf(slot));
        if (step > 0f && process.hasFluidResult()) {
            float wanted = meltCostTu(process, contents) * step / required;
            if (wanted > 0f) {
                claims.add(new Claim(process, contents, slot, step, wanted));
                return;
            }
        }
        hold(process, contents, slot, suitability);
    }

    private static ProcessState outOfBand(ThermalProcess process, Tu tu) {
        return tu.value() >= process.maxTemperature().value() ? ProcessState.TOO_HOT : ProcessState.NEEDS_HEAT;
    }

    private void hold(ThermalProcess process, List<ItemStack> contents, int slot, float suitability) {
        setTpu(slot, ProcessRun.hold(tpuOf(slot), suitability));
        if (suitability <= 0f)
            return;
        // A form-agnostic row asks less of a finer form: the hold is read from what is actually held.
        if (tpuOf(slot) < process.requiredFor(contents))
            return;

        complete(process, contents, slot);
    }

    /** What a melt of {@code first} pours: the row's volume (a whole made part the volume it holds, less a remelt's loss), less what a dust burns off in air. */
    private FluidStack meltPour(ThermalProcess process, ItemStack first) {
        float burnt = io.github.soundgoodizerfan.feedback.process.DustHazard.burnOff(first, temperature, airlessRun());
        int poured = process.resultFluid().getAmount();
        if (first.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem
                && first.has(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get()))
            poured = Math.round(io.github.soundgoodizerfan.feedback.modular.bench.Filing.volumeMb(first, level == null
                    ? io.github.soundgoodizerfan.feedback.modular.schema.GearData.known() : io.github.soundgoodizerfan.feedback.modular.schema.GearData.on(level))
                    * (1f - io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.PART_REMELT_LOSS));
        return process.resultFluid().copyWithAmount(Math.round(poured * (1f - burnt)));
    }

    /** The whole latent heat of the melt {@code process} is running on {@code contents}, in Tu of this vessel. */
    private float meltCostTu(ThermalProcess process, List<ItemStack> contents) {
        int[] used = ThermalProcessTable.match(process.inputs(), contents);
        if (used == null || used.length == 0)
            return 0f;
        ItemStack first = contents.get(used[0]);
        return fusionCost(first, meltPour(process, first).getAmount());
    }

    private void complete(ThermalProcess process, List<ItemStack> contents, int slot) {
        int[] assignment = ThermalProcessTable.match(process.inputs(), contents);
        if (assignment == null)
            return;
        // A melt into a tank holding a foreign fluid has nowhere to go: it stays solid rather than being destroyed.
        if (process.hasFluidResult() && !takesMelt())
            return;
        ItemStack first = assignment.length > 0 ? contents.get(assignment[0]).copy() : ItemStack.EMPTY;
        // A batch is one input converted piece for piece: a row that spends a gas or fires a coat stays a piece at a time.
        int batch = slot >= 0 && assignment.length == 1 && process.atmosphere().isEmpty() && process.fire().isEmpty()
                ? Math.max(1, Math.min(first.getCount(), batchSize(process, first))) : 1;
        // A row that takes several pieces for one result (two logs, one hard charcoal) takes whole sets: a vessel that works a piece at a time
        // still takes a set, and an odd piece over stays in the slot, never deleted. Fewer than a set held: it waits.
        int takes = process.takes();
        if (takes > 1) {
            batch = Math.min(first.getCount(), Math.max(batch, takes));
            if (batch < takes)
                return;
            batch -= batch % takes;
        }
        int units = batch / takes;
        villagers = fromVillager(slot, assignment);
        for (int held : assignment)
            contents.get(held).shrink(batch);
        cleanEmpties(contents);

        // A fine form is worse to hold: a toxic dust finishing open to the air throws up its fume.
        int dustFume = io.github.soundgoodizerfan.feedback.process.DustHazard.fume(first, airlessRun());
        if (dustFume > 0)
            io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud.release(level,
                    net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), dustFume);

        // A row that wants a gas spends it when it is there; without it the batch comes out as the row's ruin.
        // A sibling row (same result and hold, another gas: sintering in nitrogen or in argon) is the same batch under another atmosphere.
        boolean gassed = process.atmosphere().map(own -> {
            FluidStack held = tank.getFluid();
            var candidates = new ArrayList<ThermalProcess.Amount>();
            candidates.add(own);
            ThermalProcessTable.get().entries().stream()
                    .filter(p -> p != process && p.atmosphere().isPresent() && ItemStack.isSameItem(p.result(), process.result())
                            && p.requiredTpu() == process.requiredTpu())
                    .forEach(p -> candidates.add(p.atmosphere().get()));
            for (ThermalProcess.Amount a : candidates)
                if (!held.isEmpty() && BuiltInRegistries.FLUID.getKey(held.getFluid()).equals(a.fluid()) && held.getAmount() >= a.mb()) {
                    tank.drain(a.mb(), IFluidHandler.FluidAction.EXECUTE);
                    return true;
                }
            return false;
        }).orElse(true);

        if (!gassed) {
            placeHot(Failure.ruined(process, first));
            // A toxic material heated without its gas gives off its fume (osmium powder oxidising to the tetroxide in air).
            Material.find(MaterialTable.get().materials(), first).ifPresent(l ->
                    io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud.release(level,
                            net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), io.github.soundgoodizerfan.feedback.core.hazard.Fumes.level(l.material())));
        }
        else if (process.hasFluidResult()) {
            // Whatever will not fit is lost: a full vessel melting more metal spills it. A full vessel stuck on a bad ratio
            // spills its own mix in proportion to make room, so the metal that corrects the ratio always gets in.
            // A metal dust melting in air above its oxidation point loses a share to oxide.
            FluidStack result = meltPour(process, first);
            result.setAmount(result.getAmount() * units);
            int overflow = alloy.amount() + result.getAmount() - tank.getCapacity();
            if (overflow > 0 && alloy.top(freeFall()).isEmpty())
                alloy.remove(Math.min(overflow, alloy.amount()));
            alloy.add(result.getFluid(), Math.min(result.getAmount(), tank.getCapacity() - alloy.amount()));
            // A melt with a hold has paid its latent heat tick by tick (advance); one with none owes it now, drawn over the next ticks.
            if (process.requiredTpu() <= 0f)
                meltDebt += fusionWork(first, result.getAmount());
            refreshTank();
            // A melt may also leave a solid behind (the slag of smelting an ore): its item result is that byproduct.
            placeHot(batched(process.result(), units));
        } else if (process.fire().isPresent())
            placeHot(io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.fired(first, process.fire().get()));
        else
            placeHot(batched(process.result(), units));

        bankedXp = Math.min(VesselTuning.VESSEL_XP_BANK_MAX, bankedXp
                + io.github.soundgoodizerfan.feedback.process.VanillaFallback.xpOf(process));
        io.github.soundgoodizerfan.feedback.process.RowDone.fire(level, worldPosition, first, process);
        setTpu(slot, 0f);
        sync();
    }

    private void spoil(ThermalProcess process, List<ItemStack> contents, int slot) {
        int[] assignment = ThermalProcessTable.match(process.inputs(), contents);
        if (assignment == null)
            return;
        ItemStack first = assignment.length > 0 ? contents.get(assignment[0]).copy() : ItemStack.EMPTY;
        int batch = slot >= 0 && assignment.length == 1 ? Math.max(1, Math.min(first.getCount(), batchSize(process, first))) : 1;
        villagers = fromVillager(slot, assignment);
        for (int held : assignment)
            contents.get(held).shrink(batch);
        cleanEmpties(contents);
        placeHot(batched(Failure.ruined(process, first), batch));
        setTpu(slot, 0f);
        sync();
        io.github.soundgoodizerfan.feedback.core.Awards.near(level, worldPosition, "progress/joke/overdone");
    }

    /** Whether everything a run takes was loaded by a villager, so what it makes is theirs too, whichever slot it lands in. */
    private boolean fromVillager(int slot, int[] assignment) {
        if (slot >= 0)
            return VillagerLoad.is(this, slot);
        for (int held : assignment)
            if (!VillagerLoad.is(this, held))
                return false;
        return assignment.length > 0;
    }

    /** {@code one} made {@code times} over, as many stacks' worth as the result's own stack size allows (the rest is lost, as a full vessel loses a melt). */
    private static ItemStack batched(ItemStack one, int times) {
        ItemStack out = one.copy();
        if (!out.isEmpty() && times > 1)
            out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * times));
        return out;
    }

    private void placeHot(ItemStack stack) {
        if (stack.isEmpty())
            return;
        if (level != null)
            ItemHeat.setHeld(stack, new Tu(temperature), level);
        place(stack);
    }

    /** Into the first free or stackable slot, or dropped if somehow none. */
    protected void place(ItemStack stack) {
        List<ItemStack> contents = processSlots();
        // A food a little apart from one already held (dough of slightly different age) stacks with it, before any free slot is used.
        if (level != null)
            for (ItemStack existing : contents)
                if (!existing.isEmpty() && io.github.soundgoodizerfan.feedback.process.FoodEvents.mergeNear(existing, stack, level,
                        io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value()))
                    return;
        for (int slot = 0; slot < contents.size(); slot++) {
            ItemStack existing = contents.get(slot);
            if (existing.isEmpty()) {
                // Held products read the vessel's heat and are stamped as they leave (see removeItem), so the stamp placeHot just put on is dropped here.
                soakStart(slot, stack);
                contents.set(slot, stack);
                if (villagers)
                    VillagerLoad.mark(this, slot);
                else
                    VillagerLoad.clear(this, slot);
                return;
            }
            if (sameApartFromHeat(existing, stack)
                    && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
                existing.grow(stack.getCount());
                if (!villagers)
                    VillagerLoad.clear(this, slot);
                return;
            }
        }
        if (level != null)
            net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), stack);
    }

    /** A product stamped at the vessel's heat this tick differs from the batch beside it only by that stamp, which a held stack does not carry. */
    private static boolean sameApartFromHeat(ItemStack held, ItemStack product) {
        ItemStack bare = product.copy();
        ItemHeat.clear(bare);
        return ItemStack.isSameItemSameComponents(held, bare);
    }

    private static void cleanEmpties(List<ItemStack> contents) {
        for (int slot = 0; slot < contents.size(); slot++)
            if (contents.get(slot).isEmpty())
                contents.set(slot, ItemStack.EMPTY);
    }

    /** How much vapour a boil can send on right now, in mB; a vessel with a vapour tank says what is left of it. Open ones vent without limit. */
    protected int vapourRoom() {
        return Integer.MAX_VALUE;
    }

    /**
     * Whatever liquid the phase rows boil, held at or past its boiling point, boils: a share of it a tick leaves as vapour
     * ({@link #vent}) and each mB takes its latent heat out of the vessel. A pure liquid is the plain case; a crude, whose rows carry a
     * {@code light_share}, boils that share of its grade's light fraction and is left heavier. Names no fluid. A vessel holding anything
     * that gives off fumes lets them out whether or not anything boils.
     */
    protected final void boilOff() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server))
            return;
        FluidStack shown = tank.getFluid();
        if (!shown.isEmpty()) {
            FluidStack hot = FluidHeat.stamp(shown, temperature);
            Vapour.source(server, worldPosition, Vapour.potency(hot), 20, Vapour.burnTicks(hot) / 4, false);
        }
        if (alloy.amount() > 0) {
            for (var e : new ArrayList<>(alloy.content().entrySet())) {
                var change = ThermalProcessTable.get().boiling(new FluidStack(e.getKey(), e.getValue()));
                if (change.isEmpty()) {
                    if (boilMetal(server, e.getKey(), e.getValue()))
                        return;
                    continue;
                }
                if (change.get().lightShare().isPresent() || temperature < change.get().boil().value())
                    continue;
                float want = e.getValue() * VesselTuning.VESSEL_BOIL_PER_TICK + boilOwed;
                int amount = alloy.take(e.getKey(), Math.min(Math.max(1, boilAmount(change.get(), want)), vapourRoom()));
                boilOwed = want - (int) want;
                if (amount <= 0)
                    continue;
                float at = temperature;
                Contents.pay(this, boilWork(change.get(), amount));
                refreshTank();
                vent(change.get(), amount, at);
                sync();
                return;
            }
            return;
        }
        // A fluid the ledger does not hold (a crude in a furnace's tank): its grade rides on the stack.
        FluidStack held = tank.getFluid();
        if (held.isEmpty())
            return;
        releaseXp(server, held);
        for (PhaseChange cut : ThermalProcessTable.get().phases()) {
            if (!cut.boils(held) || temperature < cut.boil().value())
                continue;
            var grade = CrudeGrade.of(held);
            float light = cut.lightShare().isPresent() ? grade.lightFraction() : 1f;
            float want = held.getAmount() * light * cut.lightShare().orElse(1f) * VesselTuning.VESSEL_BOIL_PER_TICK + boilOwed;
            int amount = Math.min(Math.min(boilAmount(cut, want), tank.getFluidAmount()), vapourRoom());
            boilOwed = want - (int) want;
            if (amount <= 0)
                continue;
            int before = tank.getFluidAmount();
            float at = temperature;
            float salinity = held.getOrDefault(FDataComponents.SALINITY.get(), 0f);
            tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
            Contents.pay(this, boilWork(cut, amount));
            // The water that leaves as vapour leaves its salt behind: a crust, a salt item for each SALT_MB_PER_ITEM of sea boiled.
            if (salinity > 0f) {
                saltOwed += amount * salinity / VesselTuning.SALT_MB_PER_ITEM;
                int crust = (int) saltOwed;
                if (crust > 0) {
                    saltOwed -= crust;
                    net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                            new net.minecraft.world.item.ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.SALT.get(), crust));
                }
                setChanged();
            }
            // The lights drawn off are no longer in the feed.
            if (cut.lightShare().isPresent() && !tank.isEmpty() && before > amount)
                tank.getFluid().set(FDataComponents.CRUDE_GRADE.get(), grade.withLightsDrawn(light, before, amount));
            // A crude boiled down past its last light cut is the same residue a column leaves.
            if (cut.lightShare().isPresent() && !tank.isEmpty()
                    && CrudeGrade.of(tank.getFluid()).lightFraction() < io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning.COLUMN_SPENT_LIGHTS)
                tank.setFluid(PhaseChange.bottoms(tank.getFluid()));
            vent(cut, amount, at);
            return;
        }
    }

    /**
     * A crude that carries experience ({@link CrudeGrade#xp}, the Deep Dark's echo crude) held hot lets it go: a share of its points a tick goes into the
     * bank a Smelter Tap drains. A bank already full spills the rest as orbs: heated too long with no tap, the experience is wasted on the floor.
     */
    private void releaseXp(net.minecraft.server.level.ServerLevel server, FluidStack held) {
        CrudeGrade grade = CrudeGrade.of(held);
        if (grade.xp() <= 0f || temperature < VesselTuning.XP_RELEASE_TU)
            return;
        float perMb = grade.xp() * VesselTuning.XP_RELEASE_PER_TICK;
        float points = perMb * held.getAmount();
        float kept = Math.min(points, VesselTuning.VESSEL_XP_BANK_MAX - bankedXp);
        bankedXp += kept;
        if (points - kept >= 1f)
            net.minecraft.world.entity.ExperienceOrb.award(server, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), (int) (points - kept));
        tank.getFluid().set(FDataComponents.CRUDE_GRADE.get(), grade.withXpReleased(perMb));
        setChanged();
    }

    /**
     * A molten metal held past its material's {@code boiling_point} boils off the bath: a share of it a tick leaves as a fume, so a
     * volatile metal (zinc, lead, tin) is lost and the alloy's ratio drifts. Read off the material, so any metal with a boiling point
     * does it, and the fume dose is the material's {@code toxic} perk with a floor of one (metal fume is a hazard). Returns whether
     * anything boiled.
     */
    private boolean boilMetal(net.minecraft.server.level.ServerLevel server, net.minecraft.world.level.material.Fluid fluid, int held) {
        var materials = MaterialTable.get().materials();
        var id = Mixture.fluidMaterial(materials, fluid);
        if (id.isEmpty())
            return false;
        var material = materials.get(id.get());
        var boiling = material.thermal().boilingPoint();
        if (boiling.isEmpty() || temperature < boiling.get().value())
            return false;
        float want = held * VesselTuning.VESSEL_BOIL_PER_TICK + boilOwed;
        int amount = alloy.take(fluid, Math.max(1, (int) want));
        boilOwed = want - (int) want;
        if (amount <= 0)
            return false;
        temperature -= amount * VesselTuning.METAL_BOIL_COOLING_TU_PER_MB;
        refreshTank();
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                worldPosition.getZ() + 0.5, 1, 0.15, 0.05, 0.15, 0.02);
        io.github.soundgoodizerfan.feedback.core.hazard.Fumes.release(server, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition),
                Math.max(1, io.github.soundgoodizerfan.feedback.core.hazard.Fumes.level(material)));
        sync();
        return true;
    }

    // --- fitting --------------------------------------------------------------------------------

    @Override
    public SidedFitting getSidedFitting(Direction side) {
        return fittings[side.get3DDataValue()];
    }

    @Override
    public void setSidedFitting(Direction side, SidedFitting fitting) {
        fittings[side.get3DDataValue()] = fitting;
        sync();
    }

    /** A vessel folds an upgrade's added mass into its thermal mass, one of each kind. */
    @Override
    public boolean canAdd(UpgradeFitting upgrade) {
        if (upgrade instanceof CrucibleLidFitting && !takesLid())
            return false;
        return upgrades.stream().noneMatch(held -> held.getClass() == upgrade.getClass());
    }

    /** Whether a plate lid may be fitted on this vessel: only the crucible says yes. */
    protected boolean takesLid() {
        return false;
    }

    /** The fitted lid, or none. */
    @javax.annotation.Nullable
    public final CrucibleLidFitting lid() {
        for (UpgradeFitting u : upgrades)
            if (u instanceof CrucibleLidFitting lid)
                return lid;
        return null;
    }

    @Override
    public List<UpgradeFitting> getUpgrades() {
        return upgrades;
    }

    @Override
    public boolean addUpgrade(UpgradeFitting upgrade) {
        boolean added = upgrades.add(upgrade);
        if (added)
            sync();
        return added;
    }

    @Override
    public void removeUpgrade(UpgradeFitting upgrade) {
        if (upgrades.remove(upgrade))
            sync();
    }

    /** Experience a vanilla cooking recipe banked here, in points; a Smelter Tap drains it, a broken vessel spills it. */
    private float bankedXp;

    /** Salt a boiled sea left that is not yet a whole item, in items. */
    private float saltOwed;

    /** Points banked, whole. */
    public int bankedXp() {
        return (int) bankedXp;
    }

    /** Takes up to {@code wanted} whole points out of the bank; the points that came. */
    public int drainXp(int wanted) {
        int took = Math.min(wanted, (int) bankedXp);
        if (took > 0) {
            bankedXp -= took;
            setChanged();
        }
        return took;
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // --- persistence ----------------------------------------------------------------------------

    /** Temperature, process progress, the ledger and the lining: what every vessel keeps. */
    protected void saveCore(CompoundTag tag) {
        tag.putFloat("Temperature", temperature);
        tag.putFloat("CurrentTpu", currentTpu);
        tag.putFloat("BankedXp", bankedXp);
        tag.putFloat("SaltOwed", saltOwed);
        for (int i = 0; i < slotTpu.length; i++)
            tag.putFloat("SlotTpu" + i, slotTpu[i]);
        int[] bits = new int[soakFrom.length];
        for (int i = 0; i < bits.length; i++)
            bits[i] = Float.floatToIntBits(soakFrom[i]);
        tag.putIntArray("SoakFrom", bits);
        tag.putLongArray("SoakAt", soakAt);
        alloy.writeNbt(tag);
        // One concrete UpgradeFitting, stateless: a flag is its whole persistence.
        tag.putBoolean("Lining", upgrades.stream().anyMatch(RefractoryLiningFitting.class::isInstance));
        CrucibleLidFitting lid = lid();
        if (lid != null) {
            tag.putString("LidMaterial", lid.material().toString());
            tag.putBoolean("LidOpen", lid.isOpen());
            tag.putFloat("LidCondition", lid.condition());
        }
    }

    protected void loadCore(CompoundTag tag) {
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        currentTpu = tag.getFloat("CurrentTpu");
        bankedXp = tag.getFloat("BankedXp");
        saltOwed = tag.getFloat("SaltOwed");
        List<ItemStack> held = processSlots();
        slotTpu = new float[held.size()];
        for (int i = 0; i < slotTpu.length; i++)
            slotTpu[i] = tag.getFloat("SlotTpu" + i);
        int[] bits = tag.getIntArray("SoakFrom");
        long[] at = tag.getLongArray("SoakAt");
        int n = Math.min(bits.length, at.length);
        soakFrom = new float[n];
        soakAt = Arrays.copyOf(at, n);
        for (int i = 0; i < n; i++)
            soakFrom[i] = Float.intBitsToFloat(bits[i]);
        alloy.readNbt(tag);
        ledgerOwned = false;
        refreshTank();
        upgrades.clear();
        if (tag.getBoolean("Lining"))
            upgrades.add(new RefractoryLiningFitting());
        if (tag.contains("LidMaterial")) {
            CrucibleLidFitting lid = new CrucibleLidFitting(net.minecraft.resources.ResourceLocation.parse(tag.getString("LidMaterial")));
            lid.setOpen(tag.getBoolean("LidOpen"));
            lid.setCondition(tag.getFloat("LidCondition"));
            upgrades.add(lid);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
