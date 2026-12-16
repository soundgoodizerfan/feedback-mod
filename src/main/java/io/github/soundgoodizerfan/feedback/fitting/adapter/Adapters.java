// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.adapter;

import java.util.EnumMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.machine.coil.CoilBlockEntity;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * The adapter fittings on one machine: at most one a face, each the fitting item as it was mounted and, on the server, the electrical
 * node it stands for. The node is an ordinary block entity of the part it was made from (a Heating Coil, a motor), never placed in the
 * world: it shares the host's position, joins the line only across its own face ({@link ElectricNode#mountFace}) and is stepped by the
 * run's resolve, so the part keeps its own figures, heat and wear. Held by {@link AdaptedBlockEntity}, which every host is.
 */
public final class Adapters {

    private static final String KEY = "Adapters";

    private static final class Mounted {
        final ItemStack stack;
        /** The node's saved state while it is not live. */
        CompoundTag state;
        ElectricNode node;

        Mounted(ItemStack stack, CompoundTag state) {
            this.stack = stack;
            this.state = state;
        }
    }

    private final AdaptedBlockEntity host;
    private final Map<Direction, Mounted> mounts = new EnumMap<>(Direction.class);
    private boolean live;

    public Adapters(AdaptedBlockEntity host) {
        this.host = host;
    }

    public boolean isEmpty() {
        return mounts.isEmpty();
    }

    /** The fitting item on {@code side}, or empty. */
    public ItemStack at(Direction side) {
        Mounted m = mounts.get(side);
        return m == null ? ItemStack.EMPTY : m.stack;
    }

    /** The electric ports of the live fittings. */
    public java.util.List<io.github.soundgoodizerfan.feedback.core.electric.ElectricPort> ports() {
        java.util.List<io.github.soundgoodizerfan.feedback.core.electric.ElectricPort> out = new java.util.ArrayList<>(mounts.size());
        for (Mounted m : mounts.values())
            if (m.node != null)
                out.add(m.node.electricPort());
        return out;
    }

    /** The live node of the fitting on {@code side}, or null (nothing there, or the client). */
    public ElectricNode node(Direction side) {
        Mounted m = mounts.get(side);
        return m == null ? null : m.node;
    }

    public Iterable<Direction> sides() {
        return mounts.keySet();
    }

    /** Mounts one of {@code stack} on a free face. Server side. */
    public void mount(Direction side, ItemStack stack) {
        Mounted m = new Mounted(stack.copyWithCount(1), null);
        mounts.put(side, m);
        if (live)
            start(side, m);
        host.sync();
    }

    /** Takes the fitting off {@code side} and gives it back with its part's state on it, or empty. Server side. */
    public ItemStack remove(Direction side) {
        Mounted m = mounts.remove(side);
        if (m == null)
            return ItemStack.EMPTY;
        ItemStack out = pickUp(m);
        if (m.node != null)
            m.node.setRemoved();
        host.sync();
        return out;
    }

    private static ItemStack pickUp(Mounted m) {
        ItemStack out = m.stack.copy();
        if (m.node != null)
            out.applyComponents(m.node.collectComponents());
        return out;
    }

    /** The hottest element fitted, in Tu, or negative infinity with none: a source of heat for the host alone. */
    public float elementTu() {
        float best = Float.NEGATIVE_INFINITY;
        for (Mounted m : mounts.values())
            if (m.node instanceof CoilBlockEntity coil)
                best = Math.max(best, coil.getTemperature().value());
        return best;
    }

    /** The host came into a server level: bring each node up. */
    public void start() {
        if (host.getLevel() == null || host.getLevel().isClientSide)
            return;
        live = true;
        mounts.forEach(this::start);
    }

    private void start(Direction side, Mounted m) {
        if (!(m.stack.getItem() instanceof AdapterFittingItem item)) {
            Feedback.LOGGER.warn("adapter: {} on {} at {} is no fitting", m.stack, side, host.getBlockPos());
            return;
        }
        m.node = item.createNode(host, side, m.stack);
        m.node.mount(side);
        m.node.setLevel(host.getLevel());
        if (m.state != null)
            m.node.loadWithComponents(m.state, host.getLevel().registryAccess());
        m.node.onLoad();
        Feedback.LOGGER.debug("adapter: {} up on {} of {}", m.stack.getItem(), side, host.getBlockPos());
    }

    /** The host is leaving: {@code unload} keeps the fittings with the chunk, else the block was removed and its run closes up. */
    public void stop(boolean unload) {
        live = false;
        for (Mounted m : mounts.values()) {
            if (m.node == null)
                continue;
            if (unload)
                m.node.onChunkUnloaded();
            m.node.setRemoved();
        }
    }

    /** Every fitting as it comes off, for a host that was broken. */
    public java.util.List<ItemStack> drops() {
        return mounts.values().stream().map(Adapters::pickUp).toList();
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (mounts.isEmpty())
            return;
        ListTag list = new ListTag();
        mounts.forEach((side, m) -> {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Side", side.get3DDataValue());
            entry.put("Item", m.stack.save(registries));
            CompoundTag state = m.node != null ? m.node.saveWithoutMetadata(registries) : m.state;
            if (state != null)
                entry.put("State", state);
            list.add(entry);
        });
        tag.put(KEY, list);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        // A client update replaces the list; a server load runs before the nodes are started.
        mounts.clear();
        for (Tag t : tag.getList(KEY, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            ItemStack.parse(registries, entry.getCompound("Item")).ifPresent(stack -> mounts.put(Direction.from3DDataValue(entry.getInt("Side")),
                    new Mounted(stack, entry.contains("State") ? entry.getCompound("State") : null)));
        }
    }
}
