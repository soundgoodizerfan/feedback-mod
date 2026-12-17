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

    void bounds() {
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (Part p : members) {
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

    public Part leader() {
        return members.get(0);
    }

    public boolean leads(Part p) {
        return !members.isEmpty() && members.get(0) == p;
    }

    public int size() {
        return members.size();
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
    public List<Part> bottom() {
        List<Part> out = new ArrayList<>();
        for (Part p : members)
            if (p.pos().getY() == min.getY())
                out.add(p);
        return out;
    }

    /** Spreads the pool evenly over the members; a broken member's share is lost with it. */
    public void release() {
        if (members.size() < 2 || !(leader() instanceof Pooled lead))
            return;
        int n = members.size();
        List<? extends FluidTank> pool = lead.pooledTanks();
        for (int i = 0; i < pool.size(); i++) {
            FluidTank held = pool.get(i);
            int each = held.getFluidAmount() / n;
            for (Part p : members)
                if (p != lead && p instanceof Pooled m && each > 0) {
                    FluidStack share = held.drain(each, IFluidHandler.FluidAction.EXECUTE);
                    m.pooledTanks().get(i).fill(share, IFluidHandler.FluidAction.EXECUTE);
                }
        }
        float tu = lead.pooledTemperature();
        for (Part p : members)
            if (p instanceof Pooled m)
                m.setPooledTemperature(tu);
        for (int i = 0; i < pool.size(); i++)
            pool.get(i).setCapacity(base(lead, i));
    }

    /** The one-block capacity of tank {@code i}, read off a non-leader of the kind, or the leader's own when alone. */
    private int base(Pooled lead, int i) {
        for (Part p : members)
            if (p != lead && p instanceof Pooled m)
                return m.pooledTanks().get(i).getCapacity();
        return lead.pooledTanks().get(i).getCapacity();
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
        List<? extends FluidTank> pool = lead.pooledTanks();
        for (int i = 0; i < pool.size(); i++) {
            int cap = 0;
            for (Part p : members)
                if (p instanceof Pooled m)
                    cap += m.pooledTanks().get(i).getCapacity();
            FluidTank into = pool.get(i);
            into.setCapacity(cap);
            for (Part p : members)
                if (p != lead && p instanceof Pooled m) {
                    FluidTank from = m.pooledTanks().get(i);
                    FluidStack taken = from.drain(from.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
                    if (!taken.isEmpty())
                        into.fill(taken, IFluidHandler.FluidAction.EXECUTE);
                }
        }
        float sum = 0f;
        int n = 0;
        for (Part p : members)
            if (p instanceof Pooled m && !Float.isNaN(m.pooledTemperature())) {
                sum += m.pooledTemperature();
                n++;
            }
        if (n > 0)
            for (Part p : members)
                if (p instanceof Pooled m)
                    m.setPooledTemperature(sum / n);
    }
}
