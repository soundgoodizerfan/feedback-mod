// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cell;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Joinable;
import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;

import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;

import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The continuous source of slice 4: a band from its electrode pair and a small
 * current, and it is a curiosity rather than a supply (roadmap, slice 4).
 *
 * <h2>The band is the pairing, in steps</h2>
 * Each electrode's {@code electrode_potential} is read from its material file and only the
 * magnitude of the gap matters: a close pair is LV, a wide pair MV, and cells in series (a pack) raise it
 * a band per {@link ElectricMachineTuning#GALVANIC_CELLS_PER_BAND}, like a voltaic pile. No potential is held or shown. A cell whose electrodes lack the figure, or are the same
 * metal, holds nothing: a material without the figure is a cell that does nothing, not one that guesses.
 *
 * <h2>It eats its anode</h2>
 * A real cell consumes its anode (user ruling, 2026-10-23). The current it supplies spends
 * {@link ElectricMachineTuning#GALVANIC_ANODE_EU} Eu of a full anode, and a spent cell holds no
 * voltage. An ingot of the anode metal used on the block restores part of it, so the running cost is
 * a real item. The remaining anode travels with the mined block.
 */
public class GalvanicCellBlockEntity extends ElectricNode implements Joinable, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    @Override
    public FigureStore figures() {
        return figures;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private float anode = 1f;
    /** The nobility gap of the pair as built, from the baked design, or of the block's own pair when none was baked; cached against the material generation. */
    private int figuresGeneration = -1;
    private float gap;

    private final FigureStore figures = new FigureStore();

    public GalvanicCellBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.GALVANIC_CELL.get(), pos, state);
    }

    // --- joined: a bank of cells ------------------------------------------------------------

    private static final JoinRule JOIN = JoinRule.all(ElectricMachineTuning.GALVANIC_MAX_CELLS, JoinedStructure::new);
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
        if (this.structure != structure) {
            this.structure = structure;
            bankAt = -1L;
            // The run re-reads who the source is: the first cell of a bank is the bank's one source.
            if (level != null && !level.isClientSide)
                io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator.rebuildFrom(level, worldPosition);
        }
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

    private JoinedStructure joined() {
        return structure instanceof JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    /** Whether this cell is the one the bank answers through, the first of it (a lone cell is its own). */
    private boolean leads() {
        JoinedStructure j = joined();
        return j == null || j.leads(this);
    }

    private java.util.List<GalvanicCellBlockEntity> cells() {
        JoinedStructure j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<GalvanicCellBlockEntity>();
        for (Joinable c : j.cells())
            if (c instanceof GalvanicCellBlockEntity b)
                out.add(b);
        return out;
    }

    public boolean reversed() {
        return getBlockState().hasProperty(GalvanicCellBlock.REVERSED) && getBlockState().getValue(GalvanicCellBlock.REVERSED);
    }

    /** This cell's own electrode gap (0 when it holds nothing: unpaired, same metal, or its anode spent). */
    private float ownGap() {
        if (figuresGeneration != MaterialTable.generation()) {
            figuresGeneration = MaterialTable.generation();
            gap = figures.get("Gap", -1f);
            if (gap < 0f) {
                gap = 0f;
                if (getBlockState().getBlock() instanceof GalvanicCellBlock block) {
                    var materials = MaterialTable.get().materials();
                    Material anode = materials.get(block.anode());
                    Material cathode = materials.get(block.cathode());
                    if (anode != null && cathode != null
                            && anode.electrical().electrodePotential().isPresent()
                            && cathode.electrical().electrodePotential().isPresent())
                        gap = Math.abs(cathode.electrical().electrodePotential().get() - anode.electrical().electrodePotential().get());
                }
            }
        }
        return anode <= 0f ? 0f : gap;
    }

    /** A stack (one column of the bank, bottom to top): its summed signed gap, and the current its weakest cell passes. A reversed cell subtracts. */
    private record Column(java.util.List<GalvanicCellBlockEntity> cells, float gap, float amps) {
        boolean live() {
            return gap > 0f && amps > 0f;
        }
    }

    private long bankAt = -1L;
    private java.util.List<Column> bank = java.util.List.of();

    /** The bank's columns, read once a tick: every vertical stack is one series string, and the strings stand in parallel. */
    private java.util.List<Column> columns() {
        long now = level == null ? 0L : level.getGameTime();
        if (bankAt == now)
            return bank;
        bankAt = now;
        var byColumn = new java.util.TreeMap<Long, java.util.List<GalvanicCellBlockEntity>>();
        for (GalvanicCellBlockEntity c : cells())
            byColumn.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(c.worldPosition.getX(), c.worldPosition.getZ()), k -> new java.util.ArrayList<>()).add(c);
        var out = new java.util.ArrayList<Column>();
        for (var stack : byColumn.values()) {
            float sum = 0f, amps = Float.MAX_VALUE;
            for (GalvanicCellBlockEntity c : stack) {
                sum += c.reversed() ? -c.ownGap() : c.ownGap();
                amps = Math.min(amps, c.anode <= 0f ? 0f : c.figures.get("Supply", ElectricMachineTuning.GALVANIC_CELL_AMPS)
                        * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, c.worldPosition));
            }
            out.add(new Column(stack, sum, amps));
        }
        bank = out;
        return out;
    }

    /** The bank's voltage: the mean of its live strings. Mismatched strings are not refused, they drain the stronger into the weaker ({@link #tickServer}). */
    private float bankGap() {
        float sum = 0f;
        int n = 0;
        for (Column c : columns())
            if (c.live()) {
                sum += c.gap();
                n++;
            }
        return n == 0 ? 0f : sum / n;
    }

    /** The one source a bank is to the electric network: this cell if it is the first, else nothing. */
    @Override
    public Role role() {
        return Role.SOURCE;
    }

    @Override
    public VoltageBand sourceBand() {
        return leads() ? ElectricMachineTuning.galvanicBand(bankGap()) : null;
    }

    /** The band a lone cell of this one's pair would be: what its packet is when its anode wears. */
    private VoltageBand ownBand() {
        VoltageBand b = ElectricMachineTuning.galvanicBand(gap);
        return b == null ? VoltageBand.LV : b;
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        super.onResolved(band, eu, amps, wanted, blocked);
        if (!leads() || amps <= 0f)
            return;
        // The current splits over the live strings by what each can pass; every cell in a string carries all of that string's current, a reversed one included (its anode still wears).
        float total = 0f;
        for (Column c : columns())
            if (c.live())
                total += c.amps();
        if (total <= 0f)
            return;
        for (Column c : columns())
            if (c.live())
                for (GalvanicCellBlockEntity cell : c.cells())
                    cell.wear(amps * c.amps() / total * ElectricRules.packetEu(cell.ownBand()) / cell.figures.get("AnodeEu", ElectricMachineTuning.GALVANIC_ANODE_EU));
    }

    private void wear(float share) {
        if (share > 0f && anode > 0f) {
            anode = Math.max(0f, anode - share);
            setChanged();
        }
    }

    /** Mismatched strings in a bank run a current between them with no load: each string over the bank's mean wears its anodes in proportion to how far over. */
    public void tickServer() {
        if (level == null || level.getGameTime() % 20 != 0 || !leads())
            return;
        if (getAmps() > 0f && level instanceof net.minecraft.server.level.ServerLevel server) {
            boolean drives = drivesMachine(getRun()), gone = false;
            for (GalvanicCellBlockEntity c : cells()) {
                if (drives)
                    io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, c.worldPosition, 20);
                gone |= io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, c.worldPosition, 20);
            }
            if (gone)
                return;
        }
        if (joined() == null)
            return;
        float mean = bankGap();
        var cols = columns();
        if (cols.stream().filter(Column::live).count() < 2)
            return;
        for (Column c : cols)
            if (c.live() && c.gap() > mean + 1e-4f)
                for (GalvanicCellBlockEntity cell : c.cells())
                    cell.wear((c.gap() - mean) * ElectricMachineTuning.GALVANIC_CIRCULATION_PER_TICK * 20f);
    }

    /** Whether something on {@code run} other than a store is drawing: what "running a machine" means. */
    public static boolean drivesMachine(io.github.soundgoodizerfan.feedback.core.electric.ElectricRun run) {
        if (run == null)
            return false;
        for (int i = 0; i < run.size(); i++) {
            var m = run.member(i);
            if (m.role() != Role.SINK || m.wantedAmps() <= 0f)
                continue;
            Object host = m instanceof io.github.soundgoodizerfan.feedback.core.electric.ElectricPort p ? p.host() : m;
            if (!(host instanceof io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity
                    || host instanceof io.github.soundgoodizerfan.feedback.machine.capacitor.LeydenJarBlockEntity))
                return true;
        }
        return false;
    }

    /** How much of the anode is left, 0 to 1. */
    public float getAnode() {
        return anode;
    }

    /** Feeds an anode ingot in; false when the anode is already whole. */
    public boolean refill() {
        if (anode >= 1f)
            return false;
        anode = Math.min(1f, anode + ElectricMachineTuning.GALVANIC_ANODE_PER_INGOT);
        setChanged();
        return true;
    }

    @Override
    public float sourceAmps() {
        if (!leads())
            return 0f;
        float sum = 0f;
        for (Column c : columns())
            if (c.live())
                sum += c.amps();
        return sum;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        tag.putFloat("Anode", anode);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        anode = tag.contains("Anode") ? tag.getFloat("Anode") : 1f;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get()), input.get(io.github.soundgoodizerfan.feedback.registry.FModular.FIGURES.get()));
        anode = input.getOrDefault(FDataComponents.ANODE_REMAINING.get(), 1f);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
        if (anode < 1f)
            components.set(FDataComponents.ANODE_REMAINING.get(), anode);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Anode");
    }
}
