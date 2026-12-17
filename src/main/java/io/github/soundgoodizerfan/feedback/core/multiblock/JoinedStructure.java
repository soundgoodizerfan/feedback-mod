// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Join mode's structure: a full cuboid of one kind of block. The first member (lowest, then
 * north-west) is the leader and the only one that runs the machine, over the whole cuboid; the
 * others only report their faces and hold nothing of the pool. Geometry is what a machine reads:
 * {@link #footprint}, {@link #height}, {@link #exposed} (faces touching air or another block, not a
 * member), the square-cube law's surface.
 */
public class JoinedStructure extends Structure {

    BlockPos min = BlockPos.ZERO, max = BlockPos.ZERO;
    /** Every block of the cuboid, in order (lowest, then north-west first); {@link #members} holds the ones that are also {@link Part}s. */
    final List<Joinable> cells = new ArrayList<>();

    public List<Joinable> cells() {
        return cells;
    }

    void bounds() {
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (Joinable p : cells) {
            BlockPos b = p.pos();
            x0 = Math.min(x0, b.getX());
            y0 = Math.min(y0, b.getY());
            z0 = Math.min(z0, b.getZ());
            x1 = Math.max(x1, b.getX());
            y1 = Math.max(y1, b.getY());
            z1 = Math.max(z1, b.getZ());
        }
        min = new BlockPos(x0, y0, z0);
        max = new BlockPos(x1, y1, z1);
    }

    public Joinable leader() {
        return cells.get(0);
    }

    public boolean leads(Joinable p) {
        return !cells.isEmpty() && cells.get(0) == p;
    }

    public int size() {
        return cells.size();
    }

    public int width() {
        return max.getX() - min.getX() + 1;
    }

    public int depth() {
        return max.getZ() - min.getZ() + 1;
    }

    public int height() {
        return max.getY() - min.getY() + 1;
    }

    /** Members in the bottom layer: the heated area of a boiler. */
    public int footprint() {
        return width() * depth();
    }

    /** Faces of the cuboid that touch something other than a member: the surface heat leaks through. */
    public int exposed() {
        return 2 * (width() * depth() + width() * height() + depth() * height());
    }

    /** The members standing in the lowest layer. */
    public List<Joinable> bottom() {
        List<Joinable> out = new ArrayList<>();
        for (Joinable p : cells)
            if (p.pos().getY() == min.getY())
                out.add(p);
        return out;
    }

    /** Spreads the pool over the members by capacity; a broken member's share is lost with it. */
    public void release() {
        if (cells.size() < 2 || !(leader() instanceof Pooled lead))
            return;
        float poolAmount = lead.pooledAmount(), weight = 0f;
        for (Joinable p : cells)
            if (p instanceof Pooled m)
                weight += m.pooledWeight();
        if (poolAmount != 0f && weight > 0f) {
            for (Joinable p : cells)
                if (p != lead && p instanceof Pooled m)
                    m.setPooledAmount(poolAmount * m.pooledWeight() / weight);
            lead.setPooledAmount(poolAmount * lead.pooledWeight() / weight);
        }
        List<? extends FluidTank> pool = lead.pooledTanks();
        for (int i = 0; i < pool.size(); i++) {
            FluidTank held = pool.get(i);
            long total = held.getCapacity();
            int amount = held.getFluidAmount();
            for (Joinable p : cells)
                if (p != lead && p instanceof Pooled m && amount > 0) {
                    int share = (int) (amount * (long) m.baseCapacity(i) / Math.max(1L, total));
                    if (share > 0)
                        m.pooledTanks().get(i).fill(held.drain(share, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                }
            held.setCapacity(lead.baseCapacity(i));
        }
        float tu = lead.pooledTemperature();
        for (Joinable p : cells)
            if (p instanceof Pooled m)
                m.setPooledTemperature(tu);
    }

    /**
     * Gathers every member's tanks and heat into the leader (grown to the summed capacity). Heat is
     * the mean of the members: one block's heat and mass are equal, so the sum of heat is conserved.
     * shortcut: a tank holding a different fluid than the leader's is emptied into nothing; upgrade when two fluid-different joined tanks matter.
     */
    @Override
    public void merge(Collection<Structure> old) {
        if (!(leader() instanceof Pooled lead))
            return;
        float total = 0f;
        for (Joinable p : cells)
            if (p instanceof Pooled m) {
                total += m.pooledAmount();
                if (p != lead)
                    m.setPooledAmount(0f);
            }
        lead.setPooledAmount(total);
        List<? extends FluidTank> pool = lead.pooledTanks();
        for (int i = 0; i < pool.size(); i++) {
            int cap = 0;
            for (Joinable p : cells)
                if (p instanceof Pooled m)
                    cap += m.baseCapacity(i);
            FluidTank into = pool.get(i);
            into.setCapacity(cap);
            for (Joinable p : cells)
                if (p != lead && p instanceof Pooled m) {
                    FluidTank from = m.pooledTanks().get(i);
                    FluidStack taken = from.drain(from.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
                    if (!taken.isEmpty())
                        into.fill(taken, IFluidHandler.FluidAction.EXECUTE);
                }
        }
        float sum = 0f;
        int n = 0;
        for (Joinable p : cells)
            if (p instanceof Pooled m && !Float.isNaN(m.pooledTemperature())) {
                sum += m.pooledTemperature();
                n++;
            }
        if (n > 0)
            for (Joinable p : cells)
                if (p instanceof Pooled m)
                    m.setPooledTemperature(sum / n);
    }
}
