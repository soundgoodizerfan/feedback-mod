// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.sensor;

import io.github.soundgoodizerfan.feedback.combat.tether.FixedLines;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * What a banded sensor looks at. Every reading is a fraction from 0 to 1 cut into a few bands, the cheap sensor's coarseness.
 */
public enum SensorKind {

    /** A crop's growth: the block's {@code age} state over its largest age. Reads by property, so any crop with an age works. */
    RIPENESS("ripeness_probe") {
        @Override
        float read(Mount mount, SensorItem item) {
            var state = mount.subjectState();
            IntegerProperty age = age(mount);
            if (age == null)
                return 0f;
            int max = age.getPossibleValues().stream().max(Integer::compare).orElse(1);
            return band(state.getValue(age) / (float) max, item.bands(mount.stack(), 4));
        }

        @Override
        boolean claims(Mount mount) {
            return age(mount) != null;
        }
    },
    /** A creature or a dropped item standing in the cell in front. */
    PRESENCE("presence_plate") {
        @Override
        float read(Mount mount, SensorItem item) {
            AABB box = new AABB(mount.ahead());
            return mount.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity || e instanceof ItemEntity).isEmpty() ? 0f : 1f;
        }
    },
    /** How full the inventory or tank is. */
    FILL("fill_gauge") {
        @Override
        float read(Mount mount, SensorItem item) {
            var level = mount.level();
            BlockPos at = mount.subject();
            Direction side = side(mount);
            var items = level.getCapability(Capabilities.ItemHandler.BLOCK, at, side);
            if (items != null && items.getSlots() > 0) {
                float filled = 0f;
                for (int i = 0; i < items.getSlots(); i++) {
                    var stack = items.getStackInSlot(i);
                    if (!stack.isEmpty())
                        filled += stack.getCount() / (float) Math.min(items.getSlotLimit(i), stack.getMaxStackSize());
                }
                return band(filled / items.getSlots(), item.bands(mount.stack(), 8));
            }
            var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, at, side);
            if (fluids != null && fluids.getTanks() > 0) {
                float have = 0f, cap = 0f;
                for (int i = 0; i < fluids.getTanks(); i++) {
                    have += fluids.getFluidInTank(i).getAmount();
                    cap += fluids.getTankCapacity(i);
                }
                return cap <= 0f ? 0f : band(have / cap, item.bands(mount.stack(), 8));
            }
            return 0f;
        }

        @Override
        boolean claims(Mount mount) {
            Direction side = side(mount);
            return mount.level().getCapability(Capabilities.ItemHandler.BLOCK, mount.subject(), side) != null
                    || mount.level().getCapability(Capabilities.FluidHandler.BLOCK, mount.subject(), side) != null;
        }
    },
    /**
     * How taut a fixed line is that runs through the cell in front or the block itself: the load hanging on it over what its material
     * is rated for, in bands, 0 for a slack line or none. A line that is over its rating reads full, and is already straining
     * ({@code FixedLines}).
     */
    TENSION("tension_gauge") {
        @Override
        float read(Mount mount, SensorItem item) {
            return band(Math.max(FixedLines.tensionAt(mount.level(), mount.ahead()), FixedLines.tensionAt(mount.level(), mount.pos())),
                    item.bands(mount.stack(), 6));
        }
    },
    /** A change in the watched block's state: high for a short time after it, and a tick late. The observer's role. */
    OBSERVER("observer") {
        @Override
        float read(Mount mount, SensorItem item) {
            SensorItem.Seen seen = mount.memory(SensorItem.Seen.class);
            return seen != null && seen.pulse > 0 ? 1f : 0f;
        }
    };

    /** How long an observer's pulse stays high. */
    public static final int PULSE_TICKS = 10;

    private final String id;

    SensorKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    abstract float read(Mount mount, SensorItem item);

    /** Whether the clicked block has the figure, so a carried reading comes before the block's own use. */
    boolean claims(Mount mount) {
        return false;
    }

    private static IntegerProperty age(Mount mount) {
        for (var property : mount.subjectState().getProperties())
            if (property instanceof IntegerProperty age && property.getName().equals("age"))
                return age;
        return null;
    }

    /** The face of the read block the instrument looks in through. */
    private static Direction side(Mount mount) {
        return mount.subject().equals(mount.pos()) ? mount.face() : mount.face().getOpposite();
    }

    /** Rounds a 0-1 fraction to {@code steps} equal bands. */
    static float band(float fraction, int steps) {
        return Math.round(Math.max(0f, Math.min(1f, fraction)) * steps) / (float) steps;
    }
}
