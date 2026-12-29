// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.pressurevessel;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Joinable;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.fluid.FluidTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.item.Canned;
import io.github.soundgoodizerfan.feedback.process.Canning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sealed tank of compressed air, fed by a Bellows exactly the way a Firebox or a self-fired
 * vessel already is -- see {@link Blown}. Air here does not multiply a flame; it accumulates, and
 * enough of it explodes.
 *
 * <h2>Amount and volume, not a stored Pu</h2>
 * {@code amount} is air in {@link Mb}, the unit {@link Blown#addAir} takes, and
 * {@link PetrochemTuning#PRESSURE_VESSEL_VOLUME} is fixed per block. {@link #getPressure()} divides them
 * on read, never stored -- the same discipline {@code ItemHeat} and {@code Heat.equilibrium}
 * already use for a derived figure, and directly {@code PressureTier}/{@code IAirHandler}'s own
 * shape (PneumaticCraft: Repressurized, GPL-3.0 -- see {@code THIRD-PARTY-LICENSES.md}).
 *
 * <h2>No identity check on the compressor either</h2>
 * A Bellows aimed at this finds it the same way it finds a Firebox or a self-fired vessel: by
 * scanning its six neighbours for anything that implements {@link Blown} and handing over air.
 * Nothing here knows it is being fed by a Bellows specifically, and nothing about the Bellows knows
 * it is feeding a Pressure Vessel rather than a fire -- philosophy 12 applied to an actuator
 * instead of a sorter.
 *
 * <h2>Canning</h2>
 * Pressure raises the boiling point, so jars in here can get hotter than plain boiling: the contents
 * relax toward the lesser of the fire below and {@code POT_BOIL_TU + CANNING_BOIL_PER_PU * Pu}. Held at
 * {@code CANNING_STERILE_TU} the jars seal; kept hot after that they go to mush (food spec 8). The
 * jars change nothing about the pressure ladder below.
 */
public class PressureVesselBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.multiblock.Pooled, io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody, Blown, io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder, io.github.soundgoodizerfan.feedback.machine.Reachable {

    private static final String AMOUNT = "Amount";

    private static final String TEMPERATURE = "Temperature";

    private float amount;
    private final io.github.soundgoodizerfan.feedback.machine.ShellFit hoop = new io.github.soundgoodizerfan.feedback.machine.ShellFit();
    /** What the shell was built to: the room inside (mB), and the pressures (Pu) it risks and gives way at. Baked by {@code ModularBake#tank}. */
    private float volume = PetrochemTuning.PRESSURE_VESSEL_VOLUME.value();
    private float danger = FluidTuning.PRESSURE_VESSEL_DANGER_PU.value();
    private float critical = FluidTuning.PRESSURE_VESSEL_CRITICAL_PU.value();
    /** mB a relief valve vents a tick near the danger line; 0 with none. */
    private float relief;
    /** How sound the shell is, 1 as built: it wears above the danger line and gives way at a lower pressure as it does ({@code MachineKinds#vessel}). */
    private float condition = 1f;
    /** The design it was built from, kept so the broken block drops the same item. */
    private GearBuild design;
    private ModularFigures figures;
    /** One temperature for everything inside, relaxing toward the fire or the boiling point, whichever is lower. */
    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private final NonNullList<ItemStack> jars = NonNullList.withSize(PetrochemTuning.CANNING_SLOTS, ItemStack.EMPTY);

    public PressureVesselBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.PRESSURE_VESSEL.get(), pos, state);
    }

    @Override
    public void addAir(Mb air) {
        PressureVesselBlockEntity lead = lead();
        lead.amount = Math.max(0, lead.amount + air.value());
        lead.setChanged();
    }

    /** One pressure for the whole joined vessel: all the air over all the room. */
    @Override
    public Pu getPressure() {
        return new Pu(lead().amount / volume());
    }

    @Override
    public Reach reach() {
        return Reach.pressure(danger() );
    }

    /** What the lines are multiplied by now: the shell's condition, and any hoop on it. */
    private float lines() {
        return io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(condition) * hoop.lines(design, temperature);
    }

    // --- joined ----------------------------------------------------------------------------

    private static final JoinRule JOIN = JoinRule.all(VesselTuning.JOINED_MAX_BLOCKS, JoinedStructure::new);
    private Structure structure;

    @Override
    public JoinRule join() {
        return JOIN;
    }

    @Override
    public Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        Multiblocks.remove(this);
        super.setRemoved();
    }

    @Override
    public float pooledAmount() {
        return amount;
    }

    @Override
    public void setPooledAmount(float amount) {
        this.amount = amount;
    }

    @Override
    public float pooledWeight() {
        return volume;
    }

    private JoinedStructure joined() {
        return structure instanceof JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private PressureVesselBlockEntity lead() {
        JoinedStructure j = joined();
        return j != null && j.leader() instanceof PressureVesselBlockEntity b ? b : this;
    }

    private java.util.List<PressureVesselBlockEntity> members() {
        JoinedStructure j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<PressureVesselBlockEntity>();
        for (Joinable p : j.cells())
            if (p instanceof PressureVesselBlockEntity b)
                out.add(b);
        return out;
    }

    private float volume() {
        float sum = 0f;
        for (PressureVesselBlockEntity m : members())
            sum += m.volume;
        return sum;
    }

    /** The joined vessel bursts as one, at the line of its weakest member. */
    private float danger() {
        float weakest = Float.MAX_VALUE;
        for (PressureVesselBlockEntity m : members())
            weakest = Math.min(weakest, m.danger * m.lines());
        return weakest * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition);
    }

    private float critical() {
        float weakest = Float.MAX_VALUE;
        for (PressureVesselBlockEntity m : members())
            weakest = Math.min(weakest, m.critical * m.lines());
        return weakest * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition);
    }

    private float relief() {
        float sum = 0f;
        for (PressureVesselBlockEntity m : members())
            sum += m.relief;
        return sum;
    }

    private float worstCondition() {
        float worst = 1f;
        for (PressureVesselBlockEntity m : members())
            worst = Math.min(worst, m.condition);
        return worst;
    }

    private void setCondition(float to) {
        float by = to - worstCondition();
        for (PressureVesselBlockEntity m : members()) {
            m.condition = Math.max(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.BOND_CONDITION_FLOOR, Math.min(1f, m.condition + by));
            m.setChanged();
        }
    }

    private final io.github.soundgoodizerfan.feedback.core.thermal.Catchup offline = new io.github.soundgoodizerfan.feedback.core.thermal.Catchup();

    /** Ticks it has held near its relief line; transient. */
    private int heldTicks;

    public void tickServer() {
        if (level != null)
            io.github.soundgoodizerfan.feedback.core.thermal.Catchup.resume(offline, this, level, worldPosition);
        if (level == null || level.isClientSide)
            return;

        if (lead() == this) {
            // Air leaks through the faces that touch no other member (square-cube law).
            JoinedStructure j = joined();
            if (amount > 0) {
                amount = Math.max(0, amount - PetrochemTuning.PRESSURE_VESSEL_LEAK_PER_TICK.value() * (j == null ? 1f : j.exposed() / 6f));
                setChanged();
            }

            // A relief valve opens near the danger line and lets air out faster than a pump usually puts it in.
            if (relief() > 0 && amount > 0 && getPressure().value() > danger() * PetrochemTuning.RELIEF_OPENS_AT) {
                amount = Math.max(0, amount - relief());
                setChanged();
            }
        }

        canningTick();
        if (lead() != this)
            return;

        if (level.getGameTime() % 20 == 0) {
            float lost = hoop.work(design, temperature, getPressure().value() / danger());
            if (lost > 0f)
                setCondition(worstCondition() - lost);
        }
        float before = worstCondition();
        float after = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, design, before,
                getPressure().value(), danger(), critical());
        if (after != before)
            setCondition(after);

        // a prototype: holding near its relief line proves it, and one worn out goes up
        heldTicks = getPressure().value() >= 0.9f * danger() * PetrochemTuning.RELIEF_OPENS_AT ? heldTicks + 1 : 0;
        if (level.getGameTime() % 20 == 0 && amount > 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
            if (heldTicks >= 200)
                io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20)) {
                level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 2.0f, Level.ExplosionInteraction.BLOCK);
                return;
            }
        }

        // Read from PneumaticCraft: Repressurized's MachineAirHandler#addAir (GPL-3.0) -- risk
        // climbs linearly across the danger-to-critical band, and critical itself is certain
        // rather than merely likely. This is philosophy 7's Hazard tier, and philosophy 15's named
        // GregTech-boiler precedent, both landing on Feedback's own equipment rather than staying
        // an open item -- see FluidTuning#PRESSURE_VESSEL_DANGER_PU. The ladder itself is shared with
        // the boiler: see PressureBurst.
        if (PressureBurst.fails(getPressure(), new Pu(danger()),
                new Pu(critical()), level.random)) {
            amount = 0;
            setChanged();
            Level level = this.level;
            // Energy is pressure times volume: the blast grows with the cube root of the blocks, and the whole vessel goes.
            var all = members();
            for (PressureVesselBlockEntity m : all)
                if (m != this)
                    level.removeBlock(m.worldPosition, false);
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, 2.0f * (float) Math.cbrt(all.size()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.blastShare(design), Level.ExplosionInteraction.BLOCK);
        }
    }

    private void canningTick() {
        // Nothing in it to cook: look once a second and take the missed ticks in one step, not a heat lookup every tick.
        boolean empty = jarCount() == 0;
        if (empty && level.getGameTime() % 20 != 0)
            return;
        float target = Math.min(HeatSource.at(level, worldPosition).value(),
                FTuning.POT_BOIL_TU.value() + PetrochemTuning.CANNING_BOIL_PER_PU * getPressure().value());
        var room = io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition);
        var fire = new io.github.soundgoodizerfan.feedback.core.unit.Tu(target);
        if (empty)
            io.github.soundgoodizerfan.feedback.core.thermal.Heat.relax(this, fire, room, true, 20L, FIT.contact());
        else
            io.github.soundgoodizerfan.feedback.core.thermal.Heat.tick(this, fire, room, true, FIT.contact());
        // Per second, not per tick: nothing on an item is touched every tick.
        if (level.getGameTime() % 20 != 0 || temperature < PetrochemTuning.CANNING_STERILISE_TU.value())
            return;
        boolean changed = false;
        for (int i = 0; i < jars.size(); i++) {
            Canned can = jars.get(i).get(FDataComponents.CANNED.get());
            if (can == null)
                continue;
            if (!can.sealed()) {
                float sterile = can.sterile() + 20f / PetrochemTuning.CANNING_STERILE_TICKS;
                can = sterile >= 1f ? Canning.seal(can, level) : new Canned(can.food(), sterile, false, can.mush());
            } else if (can.mush() < 1f) {
                can = new Canned(can.food(), 1f, true, Math.min(1f, can.mush() + 20f / PetrochemTuning.CANNING_MUSH_TICKS));
            } else
                continue;
            jars.get(i).set(FDataComponents.CANNED.get(), can);
            Canning.refresh(jars.get(i));
            changed = true;
        }
        if (changed)
            setChanged();
    }

    private static final io.github.soundgoodizerfan.feedback.process.Cookware.Fit FIT =
            io.github.soundgoodizerfan.feedback.process.Cookware.fit(null, MachineTuning.POT_RELAX_PER_TICK);

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Tu getTemperature() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Tu(temperature);
    }

    @Override
    public void setTemperature(io.github.soundgoodizerfan.feedback.core.unit.Tu tu) {
        temperature = tu.value();
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.ThermalMass getThermalMass() {
        return FIT.mass();
    }

    public float temperature() {
        return temperature;
    }

    /** The jars as {sealed, still sealing, gone to mush}; the sealing ones' least progress is {@link #leastSterile}. */
    public int[] jarStates() {
        int sealed = 0, sealing = 0, mush = 0;
        for (ItemStack s : jars) {
            Canned can = s.get(FDataComponents.CANNED.get());
            if (can == null)
                continue;
            if (!can.sealed())
                sealing++;
            else
                sealed++;
            if (can.mush() >= FTuning.CANNING_MUSH_SHOWN_AT)
                mush++;
        }
        return new int[] { sealed, sealing, mush };
    }

    /** The furthest-behind unsealed jar's sterilising progress, 0 to 1, or -1 when none is waiting to seal. */
    public float leastSterile() {
        float least = -1f;
        for (ItemStack s : jars) {
            Canned can = s.get(FDataComponents.CANNED.get());
            if (can != null && !can.sealed())
                least = least < 0f ? can.sterile() : Math.min(least, can.sterile());
        }
        return least;
    }

    public int jarCount() {
        int n = 0;
        for (ItemStack s : jars)
            if (!s.isEmpty())
                n++;
        return n;
    }

    /** Put one jar in; false if full. */
    public boolean addJar(ItemStack one) {
        for (int i = 0; i < jars.size(); i++)
            if (jars.get(i).isEmpty()) {
                jars.set(i, one);
                setChanged();
                return true;
            }
        return false;
    }

    /** Take the last jar put in, or empty. */
    public ItemStack takeJar() {
        for (int i = jars.size() - 1; i >= 0; i--)
            if (!jars.get(i).isEmpty()) {
                ItemStack out = jars.get(i);
                jars.set(i, ItemStack.EMPTY);
                setChanged();
                return out;
            }
        return ItemStack.EMPTY;
    }

    public void dropJars() {
        for (ItemStack s : jars)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
    }

    // --- persistence --------------------------------------------------------------------------

    /** The shell's figures, as the item carries them ({@code FDataComponents.PRESSURE_VESSEL}) and the block saves them. */
    private CompoundTag writeFigures(CompoundTag tag) {
        tag.putFloat("Volume", volume);
        tag.putFloat("Danger", danger);
        tag.putFloat("Critical", critical);
        tag.putFloat("Relief", relief);
        tag.putFloat("Condition", condition);
        return tag;
    }

    private void readFigures(CompoundTag tag) {
        volume = tag.contains("Volume") ? Math.max(1f, tag.getFloat("Volume")) : volume;
        danger = tag.contains("Danger") ? tag.getFloat("Danger") : danger;
        critical = tag.contains("Critical") ? tag.getFloat("Critical") : critical;
        relief = tag.contains("Relief") ? tag.getFloat("Relief") : relief;
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CompoundTag state = input.get(FDataComponents.PRESSURE_VESSEL.get());
        if (state != null)
            readFigures(state);
        design = input.get(FModular.BUILD.get());
        hoop.set(input.get(FDataComponents.SHRINK_FIT.get()), input.get(FDataComponents.HEAT_CYCLE.get()));
        figures = input.get(FModular.FIGURES.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(FDataComponents.PRESSURE_VESSEL.get(), writeFigures(new CompoundTag()));
        hoop.collect(components);
        if (design != null)
            components.set(FModular.BUILD.get(), design);
        if (figures != null)
            components.set(FModular.FIGURES.get(), figures);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        offline.save(tag, level);
        tag.putFloat(AMOUNT, amount);
        writeFigures(tag);
        hoop.save(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (design != null)
            GearBuild.CODEC.encodeStart(ops, design).result().ifPresent(t -> tag.put("Design", t));
        if (figures != null)
            ModularFigures.CODEC.encodeStart(ops, figures).result().ifPresent(t -> tag.put("Figures", t));
        tag.putFloat(TEMPERATURE, temperature);
        ContainerHelper.saveAllItems(tag, jars, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        offline.load(tag);
        amount = tag.getFloat(AMOUNT);
        readFigures(tag);
        hoop.load(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        design = tag.contains("Design") ? GearBuild.CODEC.parse(ops, tag.get("Design")).result().orElse(null) : null;
        figures = tag.contains("Figures") ? ModularFigures.CODEC.parse(ops, tag.get("Figures")).result().orElse(null) : null;
        temperature = tag.contains(TEMPERATURE) ? tag.getFloat(TEMPERATURE) : ThermalTuning.AMBIENT_TU.value();
        jars.clear();
        ContainerHelper.loadAllItems(tag, jars, registries);
    }
}
